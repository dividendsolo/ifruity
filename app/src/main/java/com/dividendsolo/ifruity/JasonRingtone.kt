package com.dividendsolo.ifruity

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.IOException

/** Installs the bundled "Jason" sound as a phone ringtone and makes it the default for calls. */
object JasonRingtone {

    private const val FILE_NAME = "iFruity Jason.mp3"
    private const val MIME = "audio/mpeg"

    /** Needs "Modify system settings" access and, before Android 10, storage permission. */
    fun setAsDefault(context: Context) {
        val uri = find(context) ?: install(context)
        RingtoneManager.setActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE, uri)
    }

    private fun legacyFile() = File(
        @Suppress("DEPRECATION")
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_RINGTONES), FILE_NAME)

    /** The copy made by an earlier call, so repeated use doesn't pile up duplicates. */
    private fun find(context: Context): Uri? {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val (where, args) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "${MediaStore.MediaColumns.RELATIVE_PATH}=? AND ${MediaStore.MediaColumns.DISPLAY_NAME}=?" to
                arrayOf("${Environment.DIRECTORY_RINGTONES}/", FILE_NAME)
        } else {
            if (!legacyFile().exists()) return null
            @Suppress("DEPRECATION")
            "${MediaStore.MediaColumns.DATA}=?" to arrayOf(legacyFile().path)
        }
        return context.contentResolver.query(
            collection, arrayOf(MediaStore.MediaColumns._ID), where, args, null
        )?.use { if (it.moveToFirst()) ContentUris.withAppendedId(collection, it.getLong(0)) else null }
    }

    private fun install(context: Context): Uri {
        val resolver = context.contentResolver
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, FILE_NAME)
            put(MediaStore.MediaColumns.TITLE, "Jason")
            put(MediaStore.MediaColumns.MIME_TYPE, MIME)
            put(MediaStore.Audio.Media.IS_RINGTONE, true)
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val file = legacyFile()
            file.parentFile?.mkdirs()
            context.resources.openRawResource(R.raw.jason).use { input ->
                file.outputStream().use { input.copyTo(it) }
            }
            @Suppress("DEPRECATION")
            values.put(MediaStore.MediaColumns.DATA, file.path)
            return resolver.insert(collection, values) ?: throw IOException("Couldn't add ringtone")
        }

        values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_RINGTONES)
        values.put(MediaStore.MediaColumns.IS_PENDING, 1)
        val uri = resolver.insert(collection, values) ?: throw IOException("Couldn't add ringtone")
        try {
            val output = resolver.openOutputStream(uri) ?: throw IOException("Couldn't write ringtone")
            output.use { out ->
                context.resources.openRawResource(R.raw.jason).use { it.copyTo(out) }
            }
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        return uri
    }
}
