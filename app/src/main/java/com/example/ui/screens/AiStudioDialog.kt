package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.viewmodel.AiResultState

@Composable
fun AiStudioDialog(
    aiState: AiResultState,
    onDismiss: () -> Unit,
    onRequestSmartAnalysis: () -> Unit,
    onRequestCaption: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.AutoFixHigh,
                    contentDescription = null,
                    tint = StudioPrimary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "ProStudio AI Assistant",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = StudioOnBackground,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                when (aiState) {
                    is AiResultState.Idle -> {
                        Text(
                            text = "Select an AI capability below to analyze your image or generate professional social media captions.",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = StudioOnSurface.copy(alpha = 0.8f)
                            )
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onRequestSmartAnalysis,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = StudioPrimary)
                        ) {
                            Icon(imageVector = Icons.Default.Tune, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI Smart Tune & Analysis", color = Color.Black)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onRequestCaption,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioSecondary)
                        ) {
                            Icon(imageVector = Icons.Default.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate Social Captions & Hashtags")
                        }
                    }
                    is AiResultState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = StudioPrimary)
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Gemini is analyzing your photo...",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = StudioOnSurface.copy(alpha = 0.7f)
                                    )
                                )
                            }
                        }
                    }
                    is AiResultState.Success -> {
                        Text(
                            text = aiState.text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = StudioOnBackground,
                                lineHeight = 22.sp
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    is AiResultState.Error -> {
                        Text(
                            text = "Error: ${aiState.message}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = StudioError
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = StudioPrimary)
            }
        }
    )
}
