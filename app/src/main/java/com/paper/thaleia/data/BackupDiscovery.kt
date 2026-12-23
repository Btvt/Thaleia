package com.paper.thaleia.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import java.io.IOException

data class FoundBackup(
    val uri: Uri,
    val name: String,
)

/** Finds exported Thaleia backups that stay in Downloads after the app is uninstalled. */
interface BackupDiscovery {
    fun findLatest(): FoundBackup?
    fun read(backup: FoundBackup): String?
    fun delete(backup: FoundBackup): Boolean
}

class AndroidBackupDiscovery(private val context: Context) : BackupDiscovery {
    private val resolver = context.applicationContext.contentResolver

    override fun findLatest(): FoundBackup? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return try {
            val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val projection = arrayOf(
                MediaStore.Downloads._ID,
                MediaStore.Downloads.DISPLAY_NAME,
                MediaStore.Downloads.DATE_MODIFIED,
            )
            var best: FoundBackup? = null
            var bestTime = Long.MIN_VALUE
            resolver.query(
                collection,
                projection,
                "${MediaStore.Downloads.DISPLAY_NAME} LIKE ?",
                arrayOf("$BACKUP_PREFIX%"),
                "${MediaStore.Downloads.DATE_MODIFIED} DESC",
            )?.use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID)
                val nameIndex = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
                val timeIndex = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DATE_MODIFIED)
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIndex) ?: continue
                    if (!BACKUP_NAME_PATTERN.matches(name)) continue
                    val modified = cursor.getLong(timeIndex)
                    if (modified > bestTime) {
                        bestTime = modified
                        best = FoundBackup(
                            uri = ContentUris.withAppendedId(collection, cursor.getLong(idIndex)),
                            name = name,
                        )
                    }
                }
            }
            best
        } catch (_: Exception) {
            null
        }
    }

    override fun read(backup: FoundBackup): String? = try {
        resolver.openInputStream(backup.uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
    } catch (_: Exception) {
        null
    }

    override fun delete(backup: FoundBackup): Boolean {
        if (backup.uri.authority?.startsWith("media") != true) {
            try {
                if (DocumentsContract.deleteDocument(resolver, backup.uri)) return true
            } catch (_: Exception) {
            }
        }
        return try {
            resolver.delete(backup.uri, null, null) > 0
        } catch (_: SecurityException) {
            false
        } catch (_: IOException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    private companion object {
        const val BACKUP_PREFIX = "thaleia-backup-"
        val BACKUP_NAME_PATTERN = Regex("^thaleia-backup-.+\\.(json|thaleia)$")
    }
}
