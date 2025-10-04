package cz.kudladev.steganography.domain.util

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import android.graphics.BitmapFactory
import cz.kudladev.steganography.domain.models.ImageInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.log10
import kotlin.math.pow
import android.graphics.Bitmap
import android.util.Log
import cz.kudladev.steganography.domain.models.FileInfo
import cz.kudladev.steganography.domain.models.Info
import kotlin.math.max
import kotlin.math.min

fun ContentResolver.uriToBitmap(
    uri: Uri,
    maxWidth: Int? = null,
    maxHeight: Int? = null
): Bitmap? {
    try {
        // 1. Read bounds
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }

        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        // 2. Compute inSampleSize if constraints provided
        val reqW = maxWidth ?: boundsOpts.outWidth
        val reqH = maxHeight ?: boundsOpts.outHeight
        val inSample = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, reqW, reqH)

        // 3. Decode real bitmap
        val decodeOpts = BitmapFactory.Options().apply {
            inJustDecodeBounds = false
            inSampleSize = inSample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) } ?: return null

        // 4. Ensure mutable ARGB_8888
        return if (decoded.config != Bitmap.Config.ARGB_8888 || !decoded.isMutable) {
            decoded.copy(Bitmap.Config.ARGB_8888, true).also { decoded.recycle() }
        } else decoded
    } catch (_: Exception) {
        return null
    }
}

private fun calculateInSampleSize(
    width: Int,
    height: Int,
    reqWidth: Int,
    reqHeight: Int
): Int {
    if (width <= reqWidth && height <= reqHeight) return 1
    var inSample = 1
    var halfW = width / 2
    var halfH = height / 2
    while (halfW / inSample >= reqWidth && halfH / inSample >= reqHeight) {
        inSample *= 2
    }
    // Guard: never reduce below fitting both dimensions
    val scaleW = max(1, width / reqWidth)
    val scaleH = max(1, height / reqHeight)
    return min(inSample, max(scaleW, scaleH))
}

fun ImageInfo.lsbPayloadCapacityBytes(
    bitsPerChannel: Int = 1,
    useAlpha: Boolean = false,
    headerBytes: Int = 4
): Long {
    require(bitsPerChannel in 1..4) { "bitsPerChannel must be 1..4" }
    val channels = if (useAlpha) 4 else 3
    val pixelCount = width.toLong() * height.toLong()
    val totalBits = pixelCount * channels * bitsPerChannel
    val headerBits = headerBytes * 8L
    val payloadBits = max(0L, totalBits - headerBits)
    return payloadBits / 8L
}

suspend fun ContentResolver.buildImageInfo(uri: Uri): ImageInfo = withContext(Dispatchers.IO) {
    val (width, height) = decodeImageBounds(uri)
    val byteCount = queryFileSize(uri)
    val data = toByteArray(uri)
    val name = queryFileName(uri)


    ImageInfo(
        uri = uri,
        width = width.toLong(),
        height = height.toLong(),
        bitmap = this@buildImageInfo.uriToBitmap(
            uri,
            maxWidth = 2000,
            maxHeight = 2000,
        ) ?: throw IllegalArgumentException("Unable to decode bitmap from URI"),
        fileSize = byteCount,
        data = data,
        name = name,
    )
}

suspend fun ContentResolver.buildFileInfo(uri: Uri): FileInfo = withContext(Dispatchers.IO) {
    val byteCount = queryFileSize(uri)
    val data = toByteArray(uri)
    val name = queryFileName(uri)

    Log.d("buildFileInfo", "FileInfo: name=$name, size=$byteCount, dataSize=${data.size}")

    FileInfo(
        uri = uri,
        fileSize = byteCount,
        data = data,
        name = name,
    )
}

private fun ContentResolver.decodeImageBounds(uri: Uri): Pair<Int, Int> {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, opts)
    }
    return opts.outWidth to opts.outHeight
}

private fun ContentResolver.queryFileName(uri: Uri): String {
    query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor: Cursor ->
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx != -1 && cursor.moveToFirst()) {
            return cursor.getString(idx) ?: "unknown"
        }
    }
    return "unknown"
}

private fun ContentResolver.toByteArray(uri: Uri): ByteArray {
    openInputStream(uri)?.use { input ->
        return input.readBytes()
    }
    return ByteArray(0)
}

private fun ContentResolver.queryFileSize(uri: Uri): Long {
    query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor: Cursor ->
        val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (idx != -1 && cursor.moveToFirst()) {
            val size = cursor.getLong(idx)
            if (size > 0) return size
        }
    }
    return try {
        openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
    } catch (_: Exception) {
        -1L
    }
}


fun Long.toReadableByteCount(): String {
    if (this <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (log10(this.toDouble()) / log10(1024.0)).toInt()
    return String.format("%.1f %s", this / 1024.0.pow(digitGroups.toDouble()), units[digitGroups])
}

fun Long.toReadableDimension(): String {
    if (this <= 0) return "0"
    val units = arrayOf("", "K", "M", "G", "T")
    val digitGroups = (log10(this.toDouble()) / log10(1000.0)).toInt()
    return String.format("%.1f%s", this / 1000.0.pow(digitGroups.toDouble()), units[digitGroups])
}