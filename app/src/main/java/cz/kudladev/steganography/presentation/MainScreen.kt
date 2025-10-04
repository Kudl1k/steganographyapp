package cz.kudladev.steganography.presentation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import cz.kudladev.steganography.presentation.ui.screens.*
import cz.kudladev.steganography.presentation.ui.theme.SteganographyTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MainScreenRoot(
    modifier: Modifier = Modifier,
    viewModel: MainScreenViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    MainScreen(
        state = state,
        onAction = viewModel::onAction
    )
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: MainScreenState,
    onAction: (MainScreenAction) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val navController = rememberNavController()

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Long
            )
            onAction(MainScreenAction.ResetErrorMessage)
        }
    }


    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = {
                    Text("Steganography")
                },
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets(0,0,0,0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = SteganographyState.SelectingType,
        ){
            composable<SteganographyState.SelectingType> {

                LaunchedEffect(Unit) {
                    onAction(MainScreenAction.ResetState)
                }

                PickEncodeDecode(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                    onTypeClick = { type ->
                        onAction(MainScreenAction.SelectSteganographyType(type))
                        navController.navigate(SteganographyState.SelectingImage)
                    }
                )
            }
            composable<SteganographyState.SelectingImage> {
                PickStartingImage(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                    steganographyType = state.steganographyType ?: SteganographyType.Encode,
                    onImageResult = { uri ->
                        onAction(MainScreenAction.PickDestinationImage(uri))
                        navController.navigate(SteganographyState.ShowingImage(state.steganographyType!!))
                    }
                )
            }
            composable<SteganographyState.ShowingImage> {
                val showingImage = it.toRoute<SteganographyState.ShowingImage>()
                ShowSelectedImage(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                    image = state.selectedDestination,
                    state = state,
                    type = showingImage.steganographyType,
                    onBackClick = {

                    },
                    onNextClick = {
                        onAction(MainScreenAction.SelectSteganographyState(SteganographyState.Setup))
                        navController.navigate(SteganographyState.Setup)
                    },
                    onDecodeClick = {
                        onAction(MainScreenAction.StartDecoding)
                        navController.navigate(SteganographyState.ShowResult())
                    }
                )
            }
            composable<SteganographyState.Setup> {
                SetupSteganography(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                    encodedBitmap = state.encodedBitmap,
                    everyPixel = state.steganography?.everyPixel,
                    everyOddPixel = state.steganography?.everyOddPixel,
                    everyEvenPixel = state.steganography?.everyEvenPixel,
                    everyPixelOnEdge = state.steganography?.everyPixelOnEdge,
                    selectedAlgorithm = state.steganographyAlgorithmType,
                    onSelectedAlgorithmChange = { algorithmType ->
                        onAction(MainScreenAction.ChangeSteganographyAlgorithm(algorithmType))
                    },
                    message = state.message,
                    changeMessage = {
                        onAction(MainScreenAction.ChangeMessage(it))
                    },
                    password = state.password,
                    changePassword = {
                        onAction(MainScreenAction.ChangePassword(it))
                    },
                    file = state.file,
                    changeFile = {
                        onAction(MainScreenAction.ChangeFile(it))
                    },
                    onNextClick = {
                        onAction(MainScreenAction.StartSteganography)
                    },
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onSuccessfulSave = {
                        navController.popBackStack(SteganographyState.SelectingType, inclusive = false)
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                message = "Image has been saved to your destination",
                                duration = SnackbarDuration.Long
                            )
                        }
                    },
                    onErrorMessage = {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(
                                message = it,
                                duration = SnackbarDuration.Long
                            )
                        }
                    }
                )
            }
            composable<SteganographyState.ShowResult> {
                ShowResult(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                    text = state.decodedMessage,
                    file = state.decodedFile,
                )
            }
        }
    }
}


@Preview
@PreviewLightDark
@Composable
private fun MainScreenPreview() {
    SteganographyTheme {
        MainScreenRoot()
    }
}
