package com.rotarynairobis.app.db

import kotlin.Long
import kotlin.String

public data class Telegram_raw_facts(
  public val tx_id: Long,
  public val update_id: Long,
  public val raw_json: String,
  public val created_at: String?,
)
