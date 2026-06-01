package com.rotarynairobis.app.db

import app.cash.sqldelight.Query
import app.cash.sqldelight.TransacterImpl
import app.cash.sqldelight.db.SqlDriver
import kotlin.Any
import kotlin.Long
import kotlin.String

public class RcnsDatabaseQueries(
  driver: SqlDriver,
) : TransacterImpl(driver) {
  public fun <T : Any> getTwitterEvents(mapper: (
    id: Long,
    text: String,
    account: String?,
    photos_json: String?,
    hashtags_json: String?,
    created_at: String?,
    snippet: String?,
    type: String?,
    file_name: String,
  ) -> T): Query<T> = Query(-1_497_352_403, arrayOf("posts_facts", "media_facts"), driver,
      "RcnsDatabase.sq", "getTwitterEvents", """
  |SELECT DISTINCT p.id, p.text, p.account, p.photos_json, p.hashtags_json, p.created_at, m.snippet, m.type, m.file_name AS file_name
  |FROM posts p, json_each(p.photos_json)
  |JOIN media m ON m.file_name = json_each.value
  |WHERE m.type = 'EVENT_POSTER' 
  |  AND p.text IS NOT NULL 
  |  AND p.text != '' 
  |  AND p.text NOT LIKE 'Legacy media archive%'
  |ORDER BY p.created_at DESC, p.id DESC
  """.trimMargin()) { cursor ->
    mapper(
      cursor.getLong(0)!!,
      cursor.getString(1)!!,
      cursor.getString(2),
      cursor.getString(3),
      cursor.getString(4),
      cursor.getString(5),
      cursor.getString(6),
      cursor.getString(7),
      cursor.getString(8)!!
    )
  }

  public fun getTwitterEvents(): Query<GetTwitterEvents> = getTwitterEvents { id, text, account,
      photos_json, hashtags_json, created_at, snippet, type, file_name ->
    GetTwitterEvents(
      id,
      text,
      account,
      photos_json,
      hashtags_json,
      created_at,
      snippet,
      type,
      file_name
    )
  }

  public fun <T : Any> getInstagramPhotos(mapper: (
    id: Long,
    text: String?,
    account: String?,
    photos_json: String?,
    hashtags_json: String?,
    created_at: String?,
    photo_src: String,
  ) -> T): Query<T> = Query(-1_284_922_284, arrayOf("posts_facts", "media_facts"), driver,
      "RcnsDatabase.sq", "getInstagramPhotos", """
  |SELECT DISTINCT p.id, p.text, p.account, p.photos_json, p.hashtags_json, p.created_at, m.file_name AS photo_src
  |FROM posts p, json_each(p.photos_json)
  |JOIN media m ON m.file_name = json_each.value
  |WHERE m.type = 'PHOTO'
  |ORDER BY p.created_at DESC, p.id DESC
  """.trimMargin()) { cursor ->
    mapper(
      cursor.getLong(0)!!,
      cursor.getString(1),
      cursor.getString(2),
      cursor.getString(3),
      cursor.getString(4),
      cursor.getString(5),
      cursor.getString(6)!!
    )
  }

  public fun getInstagramPhotos(): Query<GetInstagramPhotos> = getInstagramPhotos { id, text,
      account, photos_json, hashtags_json, created_at, photo_src ->
    GetInstagramPhotos(
      id,
      text,
      account,
      photos_json,
      hashtags_json,
      created_at,
      photo_src
    )
  }

  public fun <T : Any> getEventPosters(mapper: (
    id: Long,
    text: String?,
    account: String?,
    photos_json: String?,
    hashtags_json: String?,
    created_at: String?,
    file_name: String,
  ) -> T): Query<T> = Query(1_490_629_355, arrayOf("posts_facts", "media_facts"), driver,
      "RcnsDatabase.sq", "getEventPosters", """
  |SELECT DISTINCT p.id, p.text, p.account, p.photos_json, p.hashtags_json, p.created_at, m.file_name AS file_name
  |FROM posts p, json_each(p.photos_json)
  |JOIN media m ON m.file_name = json_each.value
  |WHERE m.type = 'EVENT_POSTER'
  |ORDER BY p.created_at DESC, p.id DESC
  """.trimMargin()) { cursor ->
    mapper(
      cursor.getLong(0)!!,
      cursor.getString(1),
      cursor.getString(2),
      cursor.getString(3),
      cursor.getString(4),
      cursor.getString(5),
      cursor.getString(6)!!
    )
  }

  public fun getEventPosters(): Query<GetEventPosters> = getEventPosters { id, text, account,
      photos_json, hashtags_json, created_at, file_name ->
    GetEventPosters(
      id,
      text,
      account,
      photos_json,
      hashtags_json,
      created_at,
      file_name
    )
  }

  public fun <T : Any> getBirthdays(mapper: (
    id: Long,
    text: String?,
    account: String?,
    photos_json: String?,
    hashtags_json: String?,
    created_at: String?,
    file_name: String,
  ) -> T): Query<T> = Query(-970_156_073, arrayOf("posts_facts", "media_facts"), driver,
      "RcnsDatabase.sq", "getBirthdays", """
  |SELECT DISTINCT p.id, p.text, p.account, p.photos_json, p.hashtags_json, p.created_at, m.file_name AS file_name
  |FROM posts p, json_each(p.photos_json)
  |JOIN media m ON m.file_name = json_each.value
  |WHERE m.type = 'BIRTHDAY'
  |ORDER BY p.created_at DESC, p.id DESC
  """.trimMargin()) { cursor ->
    mapper(
      cursor.getLong(0)!!,
      cursor.getString(1),
      cursor.getString(2),
      cursor.getString(3),
      cursor.getString(4),
      cursor.getString(5),
      cursor.getString(6)!!
    )
  }

  public fun getBirthdays(): Query<GetBirthdays> = getBirthdays { id, text, account, photos_json,
      hashtags_json, created_at, file_name ->
    GetBirthdays(
      id,
      text,
      account,
      photos_json,
      hashtags_json,
      created_at,
      file_name
    )
  }

  public fun <T : Any> getRecaps(mapper: (
    id: Long,
    text: String?,
    account: String?,
    photos_json: String?,
    hashtags_json: String?,
    created_at: String?,
    file_name: String,
  ) -> T): Query<T> = Query(12_426_483, arrayOf("posts_facts", "media_facts"), driver,
      "RcnsDatabase.sq", "getRecaps", """
  |SELECT DISTINCT p.id, p.text, p.account, p.photos_json, p.hashtags_json, p.created_at, m.file_name AS file_name
  |FROM posts p, json_each(p.photos_json)
  |JOIN media m ON m.file_name = json_each.value
  |WHERE m.type = 'EVENT_RECAP'
  |ORDER BY p.created_at DESC, p.id DESC
  """.trimMargin()) { cursor ->
    mapper(
      cursor.getLong(0)!!,
      cursor.getString(1),
      cursor.getString(2),
      cursor.getString(3),
      cursor.getString(4),
      cursor.getString(5),
      cursor.getString(6)!!
    )
  }

  public fun getRecaps(): Query<GetRecaps> = getRecaps { id, text, account, photos_json,
      hashtags_json, created_at, file_name ->
    GetRecaps(
      id,
      text,
      account,
      photos_json,
      hashtags_json,
      created_at,
      file_name
    )
  }

  public fun <T : Any> getAllPosts(mapper: (
    id: Long,
    text: String?,
    account: String?,
    photos_json: String?,
    hashtags_json: String?,
    created_at: String?,
  ) -> T): Query<T> = Query(1_653_438_545, arrayOf("posts_facts"), driver, "RcnsDatabase.sq",
      "getAllPosts", """
  |SELECT id, text, account, photos_json, hashtags_json, created_at
  |FROM posts
  |ORDER BY created_at DESC, id DESC
  """.trimMargin()) { cursor ->
    mapper(
      cursor.getLong(0)!!,
      cursor.getString(1),
      cursor.getString(2),
      cursor.getString(3),
      cursor.getString(4),
      cursor.getString(5)
    )
  }

  public fun getAllPosts(): Query<Posts> = getAllPosts { id, text, account, photos_json,
      hashtags_json, created_at ->
    Posts(
      id,
      text,
      account,
      photos_json,
      hashtags_json,
      created_at
    )
  }
}
