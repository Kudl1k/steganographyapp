package cz.kudladev.steganography.presentation.ui.screens

import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.rememberAsyncImagePainter
import cz.kudladev.steganography.domain.models.ImageInfo
import cz.kudladev.steganography.domain.models.Steganography
import cz.kudladev.steganography.domain.util.toReadableByteCount
import cz.kudladev.steganography.presentation.MainScreenState
import cz.kudladev.steganography.presentation.SteganographyState
import cz.kudladev.steganography.presentation.SteganographyType

@Composable
fun ShowSelectedImage(
    modifier: Modifier = Modifier,
    state: MainScreenState,
    type: SteganographyType,
    image: ImageInfo?,
    onBackClick: () -> Unit,
    onNextClick: () -> Unit,
    onDecodeClick: () -> Unit,
) {
    val context = LocalContext.current
    var result by remember {
        mutableStateOf<Pair<String, ByteArray>?>(null)
    }
    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null) {
            // Write data to the chosen URI
            context.contentResolver.openOutputStream(uri)?.use { output ->
                output.write(result?.second)
            }
        }
    }


    Column(
        modifier = modifier
    ) {
        Card(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Selected Image",
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                        .align(Alignment.Start),
                    textAlign = TextAlign.Left,
                    style = MaterialTheme.typography.headlineSmall
                )
                if (image?.uri != Uri.EMPTY) {
                    Text(
                        "Image details",
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .align(Alignment.Start),
                        textAlign = TextAlign.Left,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "${image?.width} x ${image?.height}",
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .align(Alignment.Start),
                        textAlign = TextAlign.Left,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        image?.fileSize?.toReadableByteCount() ?: "Unknown size",
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .align(Alignment.Start),
                        textAlign = TextAlign.Left,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Box(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = rememberAsyncImagePainter(
                                model = image?.uri
                            ),
                            contentDescription = "Selected Image",
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth(0.5f)
                        )
                    }
                } else {
                    Text(
                        "No image selected",
                        modifier = Modifier
                            .padding(16.dp)
                            .align(Alignment.CenterHorizontally),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium
                    )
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
                    if (image?.uri != Uri.EMPTY) {
                        Button(
                            onClick = {
                                when (type) {
                                    SteganographyType.Encode -> {
                                        onNextClick()
                                    }
                                    SteganographyType.Decode -> {
                                        onDecodeClick()
                                    }
                                }
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                when (type) {
                                    SteganographyType.Encode -> Text("Next")
                                    SteganographyType.Decode -> Text("Decode")
                                }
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
