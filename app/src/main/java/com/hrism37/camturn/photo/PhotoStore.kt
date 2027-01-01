package com.hrism37.camturn.photo

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.util.Size
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedPhoto(
    val uri: Uri,
    val thumbnail: Bitmap?,
)

object PhotoStore {
    /**
     * Copies the CameraX JPEG into the system gallery and returns its content URI.
     * The temporary capture file is always removed.
     */
    fun save(context: Context, file: File): SavedPhoto {
        val resolver = context.contentResolver
        val now = System.currentTimeMillis()
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date(now))
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "CAMTURN_$stamp.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/CamTurn",
            )
            put(MediaStore.Images.Media.DATE_TAKEN, now)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("无法创建相册文件")

        try {
            val output = resolver.openOutputStream(uri)
                ?: throw IOException("无法写入相册")
            output.use { target ->
                file.inputStream().use { source ->
                    source.copyTo(target)
                }
            }

            val completed = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, completed, null, null)

            // A missing thumbnail must not fail a photo that was saved correctly.
            val thumbnail = runCatching {
                resolver.loadThumbnail(uri, Size(256, 256), null)
            }.getOrNull()

            return SavedPhoto(uri = uri, thumbnail = thumbnail)
        } catch (error: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw error
        } finally {
            runCatching { file.delete() }
        }
    }
}
