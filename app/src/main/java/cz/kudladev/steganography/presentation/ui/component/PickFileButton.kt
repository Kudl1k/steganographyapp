package cz.kudladev.steganography.presentation.ui.component

import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cz.kudladev.steganography.domain.models.FileInfo
import cz.kudladev.steganography.domain.util.toReadableByteCount

@Composable
fun PickFileButton(
    modifier: Modifier = Modifier,
    text: String = "Pick File",
    fileInfo: FileInfo? = null,
    onClick: (Uri) -> Unit
) {
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            Log.d("PickFileButton", "Picked file: $uri")
            onClick(it)
        }
    }

    Card(
        onClick = {
            filePicker.launch(input = arrayOf("*/*"))
        },
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Crossfade(
            fileInfo
        ) {
            if (it != null) {
                Text(
                    text = "Picked file: ${it.name} (${it.fileSize.toReadableByteCount()})",
                    modifier = Modifier.padding(8.dp)
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text)
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Pick File"
                    )
                }
            }
        }
    }
}
