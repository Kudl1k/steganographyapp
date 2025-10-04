package cz.kudladev.steganography.presentation.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation

import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import cz.kudladev.steganography.domain.models.FileInfo
import cz.kudladev.steganography.domain.models.Info
import cz.kudladev.steganography.domain.models.Steganography
import cz.kudladev.steganography.domain.util.toReadableByteCount
import cz.kudladev.steganography.domain.util.toReadableDimension
import cz.kudladev.steganography.presentation.ui.component.PickFileButton
import cz.kudladev.steganography.presentation.ui.theme.SteganographyTheme

@Composable
fun SetupSteganography(
    modifier: Modifier = Modifier,
    encodedBitmap: Bitmap?,
    selectedAlgorithm: Int,
    everyPixel: Steganography.EveryPixel?,
    everyEvenPixel: Steganography.EveryEvenPixel?,
    everyOddPixel: Steganography.EveryOddPixel?,
    everyPixelOnEdge: Steganography.EveryPixelOnEdge?,
    onSelectedAlgorithmChange: (Int) -> Unit,
    message: String,
    changeMessage: (String) -> Unit,
    password: String,
    changePassword: (String) -> Unit,
    file: FileInfo?,
    changeFile: (Uri) -> Unit,
    onNextClick: () -> Unit,
    onBackClick: () -> Unit,
    onSuccessfulSave: () -> Unit,
    onErrorMessage: (String) -> Unit,
) {
    var selectedTabIndex by remember { mutableStateOf(0) }
    var pagerState = rememberPagerState(initialPage = 0){ 2 }

    val context = LocalContext.current

    val saveBitmapLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri: Uri? ->
        val success = if (uri != null && encodedBitmap != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    // Write the bitmap directly
                    encodedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: false
            }.getOrDefault(false)
        } else false

        if (success) onSuccessfulSave() else onErrorMessage("Failed to save the image.")
    }

    LaunchedEffect(encodedBitmap) {
        if (encodedBitmap != null) {
            val fileName = "steganography_${System.currentTimeMillis()}.png"
            saveBitmapLauncher.launch(fileName)
        }
    }

    LaunchedEffect(selectedTabIndex) {
        pagerState.animateScrollToPage(selectedTabIndex)
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
    ) {
        Card(
            modifier = Modifier
                .padding(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column {
                Text(
                    text = "Setup",
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Choose algorithm",
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ){
                    RadioButton(
                        selected = selectedAlgorithm == Steganography.EveryPixel.VALUE,
                        onClick = {
                            onSelectedAlgorithmChange(Steganography.EveryPixel.VALUE)
                        }
                    )
                    Text(
                        text = "Every Pixel (${everyPixel?.emptySpaceInChars?.toReadableDimension()} chars or ${everyPixel?.emptySpace?.toReadableByteCount()} available)",
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ){
                    RadioButton(
                        selected = selectedAlgorithm == Steganography.EveryEvenPixel.VALUE,
                        onClick = {
                            onSelectedAlgorithmChange(Steganography.EveryEvenPixel.VALUE)
                        }
                    )
                    Text(
                        text = "Every Even Pixels (${everyEvenPixel?.emptySpaceInChars?.toReadableDimension()} chars or ${everyEvenPixel?.emptySpace?.toReadableByteCount()} available)",
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ){
                    RadioButton(
                        selected = selectedAlgorithm == Steganography.EveryOddPixel.VALUE,
                        onClick = {
                            onSelectedAlgorithmChange(Steganography.EveryOddPixel.VALUE)
                        }
                    )
                    Text(
                        text = "Every Odd Pixels (${everyOddPixel?.emptySpaceInChars?.toReadableDimension()} chars or ${everyOddPixel?.emptySpace?.toReadableByteCount()} available)",
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ){
                    RadioButton(
                        selected = selectedAlgorithm == Steganography.EveryPixelOnEdge.VALUE,
                        onClick = {
                            onSelectedAlgorithmChange(Steganography.EveryPixelOnEdge.VALUE)
                        }
                    )
                    Text(
                        text = "Every Pixel on Edge (${everyPixelOnEdge?.emptySpaceInChars?.toReadableDimension()} chars or ${everyPixelOnEdge?.emptySpace?.toReadableByteCount()} available)",
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                    )
                }
                OutlinedTextField(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    value = password,
                    onValueChange = { changePassword(it) },
                    label = { Text(text = "Password (optional)")},
                    maxLines = 1,
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    keyboardActions = KeyboardActions(
                        onDone = { defaultKeyboardAction(ImeAction.Done) }
                    ),
                )
                TabRow(
                    selectedTabIndex = selectedTabIndex,
                    modifier = Modifier
                        .widthIn(max = 700.dp)
                        .fillMaxWidth(),
                    containerColor = Color.Transparent,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .tabIndicatorOffset(tabPositions[selectedTabIndex])
                        )
                    },
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = {
                            selectedTabIndex = 0
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            "Text",
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = {
                            selectedTabIndex = 1
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            "File",
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                ) { pageIndex ->
                    when (pageIndex) {
                        0 -> {
                            OutlinedTextField(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                value = message,
                                onValueChange = {
                                    when (selectedAlgorithm) {
                                        Steganography.EveryPixel.VALUE -> {
                                            if (it.length <= (everyPixel?.emptySpaceInChars ?: 0)) {
                                                changeMessage(it)
                                            }
                                        }
                                        Steganography.EveryEvenPixel.VALUE -> {
                                            if (it.length <= (everyEvenPixel?.emptySpaceInChars ?: 0)) {
                                                changeMessage(it)
                                            }
                                        }
                                        Steganography.EveryOddPixel.VALUE -> {
                                            if (it.length <= (everyOddPixel?.emptySpaceInChars ?: 0)) {
                                                changeMessage(it)
                                            }
                                        }
                                        Steganography.EveryPixelOnEdge.VALUE -> {
                                            if (it.length <= (everyPixelOnEdge?.emptySpaceInChars ?: 0)) {
                                                changeMessage(it)
                                            }
                                        }
                                    }
                                },
                                label = { Text(text = "Message to hide")},
                                placeholder = { Text(text = "Enter the message you want to hide inside the image")},
                                singleLine = false,
                                keyboardOptions = KeyboardOptions.Default.copy(
                                    imeAction = ImeAction.Default
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { defaultKeyboardAction(ImeAction.Done) }
                                ),
                                maxLines = 10,
                                trailingIcon = {
                                    Text(
                                        text = "${message.length} / ${
                                            when (selectedAlgorithm) {
                                                Steganography.EveryPixel.VALUE -> everyPixel?.emptySpaceInChars?.toReadableDimension()
                                                Steganography.EveryEvenPixel.VALUE -> everyEvenPixel?.emptySpaceInChars?.toReadableDimension()
                                                Steganography.EveryOddPixel.VALUE -> everyOddPixel?.emptySpaceInChars?.toReadableDimension()
                                                Steganography.EveryPixelOnEdge.VALUE -> everyPixelOnEdge?.emptySpaceInChars?.toReadableDimension()
                                                else -> 0
                                            }
                                        }",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            )
                        }

                        1 -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                            ) {
                                PickFileButton(
                                    modifier = Modifier
                                        .padding(16.dp)
                                        .align(androidx.compose.ui.Alignment.TopStart),
                                    fileInfo = file,
                                    onClick = { uri ->
                                        changeFile(uri)
                                    }
                                )
                            }
                        }
                        else -> {}
                    }
                }
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            onBackClick()
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                            Text("Back")
                        }
                    }
                    if ((!message.isBlank() && selectedTabIndex == 0) || (selectedTabIndex == 1 && (file != null))) {
                        Button(
                            onClick = {
                                onNextClick()
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Next")
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Next",
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun SetupSteganographyPreview() {
    SteganographyTheme {
        SetupSteganography(
            modifier = Modifier,
            message = "Hello, World!",
            changeMessage = {},
            password = "password",
            changePassword = {},
            onNextClick = {},
            onBackClick = {},
            file = null,
            changeFile = {},
            selectedAlgorithm = Steganography.EveryPixel.VALUE,
            everyPixel = null,
            everyEvenPixel = null,
            everyOddPixel = null,
            everyPixelOnEdge = null,
            onSelectedAlgorithmChange = { },
            encodedBitmap = null,
            onSuccessfulSave = {},
            onErrorMessage = {},
        )
    }
}
