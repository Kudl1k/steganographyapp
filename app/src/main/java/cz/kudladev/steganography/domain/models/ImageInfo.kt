package cz.kudladev.steganography.domain.models

import android.graphics.Bitmap
import android.net.Uri

data class ImageInfo(
    val width: Long,
    val height: Long,
    val bitmap: Bitmap,
    override val fileSize: Long,
    override val uri: Uri,
    override val data: ByteArray,
    override val name: String,
): Info {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as ImageInfo

        if (width != other.width) return false
        if (height != other.height) return false
        if (fileSize != other.fileSize) return false
        if (bitmap != other.bitmap) return false
        if (uri != other.uri) return false
        if (!data.contentEquals(other.data)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = width.hashCode()
        result = 31 * result + height.hashCode()
        result = 31 * result + fileSize.hashCode()
        result = 31 * result + bitmap.hashCode()
        result = 31 * result + uri.hashCode()
        result = 31 * result + data.contentHashCode()
        return result
    }
}