package cz.kudladev.steganography.presentation.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cz.kudladev.steganography.presentation.SteganographyType
import cz.kudladev.steganography.presentation.ui.component.PickImageButton

@Composable
fun PickStartingImage(
    modifier: Modifier = Modifier,
    steganographyType: SteganographyType,
    onImageResult: (Uri) -> Unit,
) {
    Column(
        modifier = modifier
    ) {
        Card(
            modifier = Modifier
                .padding(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column {
                Text(
                    "First step",
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    textAlign = TextAlign.Left,
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    steganographyType.message,
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    textAlign = TextAlign.Left,
                    style = MaterialTheme.typography.bodyLarge
                )
                PickImageButton(
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.Start),
                    onImageResult = { uri ->
                        onImageResult(uri)
                    }
                )
            }
        }
    }

}
