package cz.kudladev.steganography.presentation.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cz.kudladev.steganography.domain.models.Info
import cz.kudladev.steganography.domain.util.toReadableByteCount

@Composable
fun ShowResult(
    modifier: Modifier = Modifier,
    text: String? = null,
    file: Info? = null,
) {
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        uri?.let {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(file?.data)
            }
        }
    }

    Column(
        modifier = modifier
    ) {
        Card(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Text(
                "Result",
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .align(Alignment.Start),
                textAlign = TextAlign.Left,
                style = MaterialTheme.typography.headlineSmall
            )
            text?.let {
                Text(
                    it,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    textAlign = TextAlign.Left,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            file?.let {
                Text(
                    "File has been found!",
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    textAlign = TextAlign.Left,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    "File name: ${it.name} (${it.data.size.toLong().toReadableByteCount()})",
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    textAlign = TextAlign.Left,
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = {
                        launcher.launch(it.name)
                    },
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.End)
                ) {
                    Text("Save File")
                }
            }
        }
    }
}
