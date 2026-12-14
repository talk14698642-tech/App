package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.VideoEditorScreen
import com.example.ui.screens.TextToSpeechScreen
import com.example.ui.theme.ProStudioTheme
import com.example.viewmodel.PhotoEditorViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: PhotoEditorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            ProStudioTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var currentScreen by remember { mutableStateOf("home") }
                    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }

                    when (currentScreen) {
                        "home" -> {
                            HomeScreen(
                                onImageSelected = { uri ->
                                    viewModel.setImageUri(uri)
                                    currentScreen = "editor"
                                },
                                onVideoSelected = { uri ->
                                    selectedVideoUri = uri
                                    currentScreen = "video_editor"
                                },
                                onTextToSpeech = { currentScreen = "tts" }
                            )
                        }
                        "editor" -> {
                            EditorScreen(
                                viewModel = viewModel,
                                onBack = { currentScreen = "home" }
                            )
                        }
                        "tts" -> TextToSpeechScreen(onBack = { currentScreen = "home" })
                        "video_editor" -> {
                            if (selectedVideoUri != null) {
                                VideoEditorScreen(
                                    videoUri = selectedVideoUri!!,
                                    onBack = { currentScreen = "home" }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
