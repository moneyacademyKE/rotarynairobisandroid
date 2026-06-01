package com.rotarynairobis.app

import android.content.Context
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.rotarynairobis.app.db.RcnsDatabase
import java.io.FileOutputStream
import java.io.IOException

object DatabaseHelper {
    const val DATABASE_NAME = "rcns.db"

    @Volatile
    private var database: RcnsDatabase? = null

    fun copyDatabaseIfNeeded(context: Context) {
        val dbPath = context.getDatabasePath(DATABASE_NAME)
        if (!dbPath.exists()) {
            dbPath.parentFile?.mkdirs()
            try {
                context.assets.open("databases/$DATABASE_NAME").use { inputStream ->
                    FileOutputStream(dbPath).use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
            } catch (e: IOException) {
                e.printStackTrace()
                throw RuntimeException("Error copying database from assets", e)
            }
        }
    }

    fun getDatabase(context: Context): RcnsDatabase {
        return database ?: synchronized(this) {
            database ?: run {
                val appContext = context.applicationContext
                copyDatabaseIfNeeded(appContext)
                val driver = AndroidSqliteDriver(
                    schema = RcnsDatabase.Schema,
                    context = appContext,
                    name = DATABASE_NAME
                )
                RcnsDatabase(driver).also { database = it }
            }
        }
    }
}

