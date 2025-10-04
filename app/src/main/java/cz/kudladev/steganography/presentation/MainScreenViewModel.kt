package cz.kudladev.steganography.presentation

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.kudladev.steganography.domain.models.FileInfo
import cz.kudladev.steganography.domain.models.Steganography
import cz.kudladev.steganography.domain.util.buildFileInfo
import cz.kudladev.steganography.domain.util.buildImageInfo
import cz.kudladev.steganography.presentation.SteganographyState.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainScreenViewModel(
    private val context: Context
): ViewModel() {

    private val _state = MutableStateFlow(MainScreenState())
    val state = _state.asStateFlow()


    fun onAction(action: MainScreenAction) {
        when (action) {
            is MainScreenAction.SelectSteganographyType -> {

                _state.update { it.copy(
                    steganographyType = action.type,
                    steganographyState = SelectingImage,
                ) }
            }
            is MainScreenAction.SelectSteganographyState -> {
                if (action.state == Setup) {
                    _state.update { it.copy(
                        steganography = Steganography(
                            image = state.value.selectedDestination!!,
                        )
                    ) }
                }
                _state.update { it.copy(
                    steganographyState = action.state
                )}
            }
            is MainScreenAction.PickDestinationImage -> {
                viewModelScope.launch {
                    val imageInfo = context.contentResolver.buildImageInfo(action.uri)
                    _state.update { it.copy(
                        selectedDestination = imageInfo,
                        steganographyState = ShowingImage(_state.value.steganographyType!!),
                        steganography = if (_state.value.steganographyType == SteganographyType.Decode) Steganography(
                            image = imageInfo,
                        ) else null,
                    ) }
                }
            }
            is MainScreenAction.ChangeFile -> {
                viewModelScope.launch {
                    val fileInfo = context.contentResolver.buildFileInfo(action.file)
                    Log.d("MainScreenViewModel", "Selected file: $fileInfo")
                    _state.update { it.copy(
                        file = fileInfo
                    ) }
                }
            }
            is MainScreenAction.ChangeMessage -> {
                _state.update { it.copy(
                    message = action.message
                ) }
            }
            is MainScreenAction.ChangePassword -> {
                _state.update { it.copy(
                    password = action.password
                ) }
            }
            is MainScreenAction.StartSteganography -> {
                Log.d("MainScreenViewModel", "Starting steganography: ${_state.value.steganographyAlgorithmType}, message: ${_state.value.message}, file: ${_state.value.file}, password: ${_state.value.password}")
                if (_state.value.message.isBlank() && _state.value.file == null) {
                    _state.update { it.copy(
                        errorMessage = "Please enter a message or select a file to encode."
                    ) }
                    return
                }
                if ((_state.value.file?.fileSize
                        ?: (0 + _state.value.message.toByteArray().size)).toLong() > (_state.value.steganography?.getAlgorithmByType(
                        _state.value.steganographyAlgorithmType
                    )?.emptySpace ?: 0)
                ) {
                    _state.update { it.copy(
                        errorMessage = "The selected image does not have enough capacity to hold the message and file."
                    ) }
                    return
                }
                _state.update { it.copy(
                    encodedBitmap = _state.value.steganography?.getAlgorithmByType(_state.value.steganographyAlgorithmType)?.hideBits(
                        text = _state.value.message.ifBlank { null },
                        file = _state.value.file,
                        password = _state.value.password.ifBlank { null }
                    )
                ) }
            }
            is MainScreenAction.StartDecoding -> {
                val algorithmType = _state.value.steganography?.detectAlgorithmType(_state.value.selectedDestination?.bitmap!!)
                Log.d("MainScreenViewModel", "Selected algorithm: $algorithmType")
                val result = state.value.steganography?.getAlgorithmByType(algorithmType ?: 0)?.readBits(_state.value.password.ifBlank { null })
                val fileName = result?.first?.ifBlank { null }
                var message: String? = null
                var file: FileInfo? = null
                if (fileName == null) {
                    message = String(result?.second ?: ByteArray(0), Charsets.UTF_8)
                } else {
                    file = FileInfo(
                        name = fileName,
                        data = result.second,
                        fileSize = result.second.size.toLong(),
                        uri = Uri.EMPTY
                    )
                }
                Log.d("MainScreenViewModel", "File Name: ${fileName}, Decoded message: $message, file size: ${result?.second?.size}")
                _state.update { it.copy(
                    decodedMessage = message,
                    decodedFile = file,
                    steganographyState = ShowResult(message = message)
                ) }
            }

            is MainScreenAction.ChangeSteganographyAlgorithm -> {
                _state.update { it.copy(
                    steganographyAlgorithmType = action.algorithmType
                ) }
            }
            is MainScreenAction.ResetState -> {
                _state.update { MainScreenState() }
            }
            MainScreenAction.ResetErrorMessage -> {
                _state.update { it.copy(
                    errorMessage = null
                ) }
            }
        }
    }

}