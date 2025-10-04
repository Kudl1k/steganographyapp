package cz.kudladev.steganography.domain.models

import android.net.Uri

interface Info {
    val name: String
    val data: ByteArray
    val fileSize: Long
    val uri: Uri
}
