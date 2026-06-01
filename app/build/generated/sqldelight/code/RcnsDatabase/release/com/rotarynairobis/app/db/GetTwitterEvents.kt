package com.rotarynairobis.app.db

import kotlin.Long
import kotlin.String

public data class GetTwitterEvents(
  public val id: Long,
  public val text: String,
  public val account: String?,
  public val photos_json: String?,
  public val hashtags_json: String?,
  public val created_at: String?,
  public val snippet: String?,
  public val type: String?,
  public val file_name: String,
)
