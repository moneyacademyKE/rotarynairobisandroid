package com.rotarynairobis.app.db

import kotlin.Long
import kotlin.String

public data class Media_facts(
  public val tx_id: Long,
  public val file_name: String,
  public val type: String?,
  public val snippet: String?,
  public val raw_data: String?,
  public val is_retraction: Long?,
  public val created_at: String?,
)
