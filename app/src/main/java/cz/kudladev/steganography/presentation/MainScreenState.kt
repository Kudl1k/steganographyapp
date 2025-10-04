package cz.kudladev.steganography.presentation

import android.graphics.Bitmap
import cz.kudladev.steganography.domain.models.FileInfo
import cz.kudladev.steganography.domain.models.Info
import cz.kudladev.steganography.domain.models.ImageInfo
import cz.kudladev.steganography.domain.models.Steganography
import kotlinx.serialization.Serializable

data class MainScreenState(
    val steganography: Steganography? = null,
    val selectedDestination: ImageInfo? = null,
    val steganographyType: SteganographyType? = null,
    val steganographyState: SteganographyState = SteganographyState.SelectingType,
    val steganographyAlgorithmType: Int = 0,
    val encodedBitmap: Bitmap? = null,
    val message: String = "",
    val password: String = "",
    val file: FileInfo? = null,
    val decodedMessage: String? = null,
    val decodedFile: Info? = null,
    val errorMessage: String? = null,
)


@Serializable
enum class SteganographyType(val displayName: String, val message: String) {
    Encode(
        displayName = "Encode",
        message = "Start by selecting an image from your device. This image will serve as the carrier for your hidden message."
    ),
    Decode(
        displayName = "Decode",
        message = "Start by selecting an image that contains a hidden message. This image will be used to extract the concealed information."
    )
}


@Serializable
sealed class SteganographyState {
    @Serializable
    object SelectingType : SteganographyState()
    @Serializable
    object SelectingImage : SteganographyState()
    @Serializable
    data class ShowingImage(val steganographyType: SteganographyType) : SteganographyState()
    @Serializable
    object Setup : SteganographyState()
    @Serializable
    data class ShowResult(val message: String? = null) : SteganographyState()
}