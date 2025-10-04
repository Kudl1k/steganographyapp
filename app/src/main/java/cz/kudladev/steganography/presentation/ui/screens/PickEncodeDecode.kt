package cz.kudladev.steganography.presentation.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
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

@Composable
fun PickEncodeDecode(
    modifier: Modifier = Modifier,
    onTypeClick: (SteganographyType) -> Unit,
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
                    "Pick if you want to encode or decode a message",
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 0.dp),
                    textAlign = TextAlign.Left,
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            onTypeClick(SteganographyType.Encode)
                        }
                    ) {
                        Text("Encode")
                    }
                    Button(
                        onClick = {
                            onTypeClick(SteganographyType.Decode)
                        }
                    ) {
                        Text("Decode")
                    }
                }
            }
        }
    }
}
