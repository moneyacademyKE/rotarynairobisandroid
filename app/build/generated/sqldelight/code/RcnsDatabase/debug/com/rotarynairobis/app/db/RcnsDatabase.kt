package com.rotarynairobis.app.db

import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import com.rotarynairobis.app.db.app.newInstance
import com.rotarynairobis.app.db.app.schema
import kotlin.Unit

public interface RcnsDatabase : Transacter {
  public val rcnsDatabaseQueries: RcnsDatabaseQueries

  public companion object {
    public val Schema: SqlSchema<QueryResult.Value<Unit>>
      get() = RcnsDatabase::class.schema

    public operator fun invoke(driver: SqlDriver): RcnsDatabase =
        RcnsDatabase::class.newInstance(driver)
  }
}
