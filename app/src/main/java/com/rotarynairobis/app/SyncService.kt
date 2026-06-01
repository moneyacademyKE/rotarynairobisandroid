package com.rotarynairobis.app

import android.content.Context
import com.rotarynairobis.app.db.RcnsDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object SyncService {
    private const val SYNC_URL = "https://rotarynairobis.com/api/sync"

    // Load static files checking local storage first, then assets
    fun loadJsonData(context: Context, fileName: String): String {
        val file = File(context.filesDir, fileName)
        return if (file.exists()) {
            try {
                file.readText()
            } catch (e: Exception) {
                e.printStackTrace()
                context.assets.open(fileName).bufferedReader().use { it.readText() }
            }
        } else {
            context.assets.open(fileName).bufferedReader().use { it.readText() }
        }
    }

    internal fun JSONObject.optNullableString(key: String): String? {
        if (this.isNull(key)) return null
        return this.opt(key)?.toString()
    }

    internal fun JSONObject.optRetraction(key: String): Long {
        if (this.isNull(key)) return 0L
        val value = this.opt(key)
        if (value is Boolean) {
            return if (value) 1L else 0L
        }
        if (value is Number) {
            return value.toLong()
        }
        return 0L
    }

    fun buildSyncUrl(
        baseUrl: String,
        postsTxId: Long,
        mediaTxId: Long,
        since: String?,
        includeStatic: Boolean
    ): String {
        val builder = StringBuilder(baseUrl)
        builder.append("?posts_tx_id=").append(postsTxId)
        builder.append("&media_tx_id=").append(mediaTxId)
        if (!since.isNullOrEmpty()) {
            builder.append("&since=").append(java.net.URLEncoder.encode(since, "UTF-8"))
        }
        builder.append("&include_static=").append(includeStatic)
        return builder.toString()
    }

    suspend fun performSync(
        context: Context,
        database: RcnsDatabase,
        since: String? = null,
        includeStatic: Boolean = true,
        baseUrl: String = SYNC_URL
    ): Result<SyncSummary> = withContext(Dispatchers.IO) {
        try {
            val queries = database.rcnsDatabaseQueries
            val currentPostsTxId = queries.getMaxPostsTxId().executeAsOne()
            val currentMediaTxId = queries.getMaxMediaTxId().executeAsOne()

            val urlString = buildSyncUrl(baseUrl, currentPostsTxId, currentMediaTxId, since, includeStatic)
            val url = URL(urlString)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.connect()

            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext Result.failure(Exception("Sync server returned response code $responseCode"))
            }

            val responseString = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(responseString)

            val facts = json.getJSONObject("facts")
            val posts = facts.getJSONArray("posts")
            val media = facts.getJSONArray("media")

            // Atomic database transactions to insert new facts
            queries.transaction {
                for (i in 0 until posts.length()) {
                    val p = posts.getJSONObject(i)
                    queries.insertPostFact(
                        id = p.getLong("id"),
                        text = p.optNullableString("text"),
                        account = p.optNullableString("account"),
                        photos_json = p.optNullableString("photos_json"),
                        hashtags_json = p.optNullableString("hashtags_json"),
                        is_retraction = p.optRetraction("is_retraction"),
                        created_at = p.optNullableString("created_at")
                    )
                }

                for (i in 0 until media.length()) {
                    val m = media.getJSONObject(i)
                    queries.insertMediaFact(
                        file_name = m.getString("file_name"),
                        type = m.optNullableString("type"),
                        snippet = m.optNullableString("snippet"),
                        raw_data = m.optNullableString("raw_data"),
                        is_retraction = m.optRetraction("is_retraction"),
                        created_at = m.optNullableString("created_at")
                    )
                }
            }

            // Save static configs locally if present in the sync payload
            val staticData = json.optJSONObject("static")
            if (staticData != null) {
                val rotaryBasics = staticData.optJSONObject("rotaryBasics")
                if (rotaryBasics != null) {
                    File(context.filesDir, "rotary-basics.json").writeText(rotaryBasics.toString())
                }
                val rcnsProfile = staticData.optJSONObject("rcnsProfile")
                if (rcnsProfile != null) {
                    File(context.filesDir, "rcns-profile.json").writeText(rcnsProfile.toString())
                }
                val riHistory = staticData.optJSONObject("riHistory")
                if (riHistory != null) {
                    File(context.filesDir, "ri-history.json").writeText(riHistory.toString())
                }
            }

            val meta = json.getJSONObject("meta")
            val summary = SyncSummary(
                postsSynced = posts.length(),
                mediaSynced = media.length(),
                latestPostsTxId = meta.getLong("latest_posts_tx_id"),
                latestMediaTxId = meta.getLong("latest_media_tx_id")
            )

            // Persist the last sync timestamp in shared preferences
            try {
                val sharedPrefs = context.getSharedPreferences("rcns_sync_prefs", Context.MODE_PRIVATE)
                val nowStr = java.time.Instant.now().toString()
                sharedPrefs.edit().putString("last_sync_timestamp", nowStr).apply()
            } catch (e: Exception) {
                e.printStackTrace()
            }

            Result.success(summary)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

}

data class SyncSummary(
    val postsSynced: Int,
    val mediaSynced: Int,
    val latestPostsTxId: Long,
    val latestMediaTxId: Long
)
