package cz.kudladev.steganography.presentation

import android.content.Context
import android.net.Uri

sealed class MainScreenAction {

    data class SelectSteganographyState(val state: SteganographyState): MainScreenAction()

    data class SelectSteganographyType(val type: SteganographyType): MainScreenAction()

    data class PickDestinationImage(val uri: Uri): MainScreenAction()

    data class ChangeMessage(val message: String): MainScreenAction()
    data class ChangePassword(val password: String): MainScreenAction()
    data class ChangeFile(val file: Uri): MainScreenAction()

    data object StartSteganography: MainScreenAction()

    data object StartDecoding: MainScreenAction()

    data class ChangeSteganographyAlgorithm(val algorithmType: Int): MainScreenAction()


    data object ResetState : MainScreenAction()

    data object ResetErrorMessage : MainScreenAction()


}