package com.paper.thaleia.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

/** Stores imported profile photos as small PNG files inside app-private storage. */
class ProfileAvatarStore(context: Context) {
    private val directory = File(context.applicationContext.filesDir, DIRECTORY_NAME)

    fun fileFor(fileName: String): File = File(directory, fileName)

    fun load(fileName: String?): Bitmap? {
        if (fileName.isNullOrBlank()) return null
        val file = fileFor(fileName)
        if (!file.isFile) return null
        return try {
            BitmapFactory.decodeFile(file.path)
        } catch (_: Exception) {
            null
        }
    }

    fun save(fileName: String, bitmap: Bitmap) {
        if (!directory.exists()) directory.mkdirs()
        val file = fileFor(fileName)
        val temp = File(directory, "$fileName.tmp")
        try {
            temp.outputStream().use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            if (file.exists()) file.delete()
            if (!temp.renameTo(file)) temp.delete()
        } catch (_: Exception) {
            temp.delete()
        }
    }

    fun delete(fileName: String?) {
        if (fileName.isNullOrBlank()) return
        fileFor(fileName).delete()
    }

    companion object {
        private const val DIRECTORY_NAME = "profile_avatars"

        fun photoFileNameFor(profileId: String): String = "$profileId.png"
    }
}
