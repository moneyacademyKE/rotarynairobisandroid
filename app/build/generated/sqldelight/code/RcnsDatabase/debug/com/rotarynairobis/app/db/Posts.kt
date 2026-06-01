package com.rotarynairobis.app.db

import kotlin.Long
import kotlin.String

public data class Posts(
  public val id: Long,
  public val text: String?,
  public val account: String?,
  public val photos_json: String?,
  public val hashtags_json: String?,
  public val created_at: String?,
)
