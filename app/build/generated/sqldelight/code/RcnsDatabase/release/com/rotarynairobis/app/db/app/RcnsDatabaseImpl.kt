package com.rotarynairobis.app.db.app

import app.cash.sqldelight.TransacterImpl
import app.cash.sqldelight.db.AfterVersion
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import com.rotarynairobis.app.db.RcnsDatabase
import com.rotarynairobis.app.db.RcnsDatabaseQueries
import kotlin.Long
import kotlin.Unit
import kotlin.reflect.KClass

internal val KClass<RcnsDatabase>.schema: SqlSchema<QueryResult.Value<Unit>>
  get() = RcnsDatabaseImpl.Schema

internal fun KClass<RcnsDatabase>.newInstance(driver: SqlDriver): RcnsDatabase =
    RcnsDatabaseImpl(driver)

private class RcnsDatabaseImpl(
  driver: SqlDriver,
) : TransacterImpl(driver), RcnsDatabase {
  override val rcnsDatabaseQueries: RcnsDatabaseQueries = RcnsDatabaseQueries(driver)

  public object Schema : SqlSchema<QueryResult.Value<Unit>> {
    override val version: Long
      get() = 1

    override fun create(driver: SqlDriver): QueryResult.Value<Unit> {
      driver.execute(null, """
          |CREATE TABLE IF NOT EXISTS media_facts (
          |    tx_id INTEGER PRIMARY KEY AUTOINCREMENT,
          |    file_name TEXT NOT NULL,
          |    type TEXT,
          |    snippet TEXT,
          |    raw_data TEXT,
          |    is_retraction INTEGER DEFAULT 0,
          |    created_at TEXT DEFAULT CURRENT_TIMESTAMP
          |)
          """.trimMargin(), 0)
      driver.execute(null, """
          |CREATE TABLE IF NOT EXISTS posts_facts (
          |    tx_id INTEGER PRIMARY KEY AUTOINCREMENT,
          |    id INTEGER NOT NULL,
          |    text TEXT,
          |    account TEXT,
          |    photos_json TEXT,
          |    hashtags_json TEXT,
          |    is_retraction INTEGER DEFAULT 0,
          |    created_at TEXT DEFAULT CURRENT_TIMESTAMP
          |)
          """.trimMargin(), 0)
      driver.execute(null, """
          |CREATE TABLE IF NOT EXISTS telegram_raw_facts (
          |    tx_id INTEGER PRIMARY KEY AUTOINCREMENT,
          |    update_id INTEGER UNIQUE NOT NULL,
          |    raw_json TEXT NOT NULL,
          |    created_at TEXT DEFAULT CURRENT_TIMESTAMP
          |)
          """.trimMargin(), 0)
      driver.execute(null, """
          |CREATE VIEW media AS
          |SELECT tx_id, file_name, type, snippet, raw_data
          |FROM (
          |    SELECT *, ROW_NUMBER() OVER(PARTITION BY file_name ORDER BY tx_id DESC) AS rn
          |    FROM media_facts
          |)
          |WHERE rn = 1 AND is_retraction = 0
          """.trimMargin(), 0)
      driver.execute(null, """
          |CREATE VIEW posts AS
          |SELECT id, text, account, photos_json, hashtags_json, created_at
          |FROM (
          |    SELECT *, ROW_NUMBER() OVER(PARTITION BY id ORDER BY tx_id DESC) AS rn
          |    FROM posts_facts
          |)
          |WHERE rn = 1 AND is_retraction = 0
          """.trimMargin(), 0)
      driver.execute(null,
          "CREATE INDEX IF NOT EXISTS idx_media_facts_entity ON media_facts(file_name, tx_id DESC)",
          0)
      driver.execute(null,
          "CREATE INDEX IF NOT EXISTS idx_posts_facts_entity ON posts_facts(id, tx_id DESC)", 0)
      driver.execute(null, "CREATE INDEX IF NOT EXISTS idx_media_facts_type ON media_facts(type)",
          0)
      driver.execute(null,
          "CREATE INDEX IF NOT EXISTS idx_posts_facts_account ON posts_facts(account)", 0)
      driver.execute(null,
          "CREATE INDEX IF NOT EXISTS idx_telegram_raw_update_id ON telegram_raw_facts(update_id)",
          0)
      return QueryResult.Unit
    }

    override fun migrate(
      driver: SqlDriver,
      oldVersion: Long,
      newVersion: Long,
      vararg callbacks: AfterVersion,
    ): QueryResult.Value<Unit> = QueryResult.Unit
  }
}
