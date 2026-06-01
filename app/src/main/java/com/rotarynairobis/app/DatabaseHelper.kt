package com.rotarynairobis.app

import android.content.Context
import java.io.FileOutputStream
import java.io.IOException

object DatabaseHelper {
    const val DATABASE_NAME = "rcns.db"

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
}
