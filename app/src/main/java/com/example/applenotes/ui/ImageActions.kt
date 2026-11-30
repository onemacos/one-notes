package com.example.applenotes.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

/**
 * Copy / save / share for images and drawings shown in a note — the same
 * actions iCloud.com offers on an attachment. Files are written to the app's
 * cache and exposed through our FileProvider; nothing leaves the device
 * unless the user picks a target.
 */
internal object ImageActions {

    private fun extensionAndMime(bytes: ByteArray): Pair<String, String> {
        fun at(i: Int) = if (i < bytes.size) bytes[i].toInt() and 0xFF else -1
        return when {
            at(0) == 0x89 && at(1) == 0x50 && at(2) == 0x4E && at(3) == 0x47 -> "png" to "image/png"
            at(0) == 0xFF && at(1) == 0xD8 -> "jpg" to "image/jpeg"
            at(0) == 0x47 && at(1) == 0x49 && at(2) == 0x46 -> "gif" to "image/gif"
            at(8) == 0x57 && at(9) == 0x45 && at(10) == 0x42 && at(11) == 0x50 -> "webp" to "image/webp"
            at(4) == 0x66 && at(5) == 0x74 && at(6) == 0x79 && at(7) == 0x70 -> "heic" to "image/heic"
            else -> "png" to "image/png"
        }
    }

    private fun cacheUri(context: Context, bytes: ByteArray): Pair<Uri, String> {
        val (ext, mime) = extensionAndMime(bytes)
        val dir = File(context.cacheDir, "shared_images").apply { mkdirs() }
        // One file at a time is enough; overwrite so the cache doesn't grow.
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "Notes One ${System.currentTimeMillis()}.$ext")
        file.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return uri to mime
    }

    fun copy(context: Context, bytes: ByteArray) = runCatching {
        val (uri, _) = cacheUri(context, bytes)
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newUri(context.contentResolver, "Image", uri))
        // Android 13+ shows its own clipboard confirmation.
        if (Build.VERSION.SDK_INT < 33) toast(context, "Image copied")
    }.onFailure { toast(context, "Couldn't copy image") }

    fun share(context: Context, bytes: ByteArray) = runCatching {
        val (uri, mime) = cacheUri(context, bytes)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }.onFailure { toast(context, "Couldn't share image") }

    /** Save into Pictures/Notes One (Android 10+: no storage permission needed). */
    fun save(context: Context, bytes: ByteArray) {
        if (Build.VERSION.SDK_INT < 29) {
            toast(context, "Use Share → your gallery app to save on this Android version")
            share(context, bytes)
            return
        }
        runCatching {
            val (ext, mime) = extensionAndMime(bytes)
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "Notes One ${System.currentTimeMillis()}.$ext")
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Notes One")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("MediaStore insert failed")
            resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("open failed")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            toast(context, "Saved to Pictures/Notes One")
        }.onFailure { toast(context, "Couldn't save image") }
    }

    private fun toast(context: Context, msg: String) =
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}
