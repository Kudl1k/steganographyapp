package cz.kudladev.steganography.domain.models

import android.net.Uri

data class FileInfo(
    override val name: String,
    override val data: ByteArray,
    override val fileSize: Long,
    override val uri: Uri
) : Info {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as Info

        if (fileSize != other.fileSize) return false
        if (name != other.name) return false
        if (!data.contentEquals(other.data)) return false
        if (uri != other.uri) return false

        return true
    }

    override fun hashCode(): Int {
        var result = fileSize.hashCode()
        result = 31 * result + name.hashCode()
        result = 31 * result + data.contentHashCode()
        result = 31 * result + uri.hashCode()
        return result
    }
}