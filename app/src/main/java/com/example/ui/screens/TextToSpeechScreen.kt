package com.example.ui.screens

import android.content.ContentValues
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextToSpeechScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var engine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ready by remember { mutableStateOf(false) }
    var setupAccepted by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    var voices by remember { mutableStateOf<List<Voice>>(emptyList()) }
    var selectedVoice by remember { mutableStateOf<Voice?>(null) }
    var speed by remember { mutableFloatStateOf(1f) }
    var pitch by remember { mutableFloatStateOf(1f) }
    var languageExpanded by remember { mutableStateOf(false) }
    var voiceExpanded by remember { mutableStateOf(false) }
    var selectedLanguage by remember { mutableStateOf("English") }
    var status by remember { mutableStateOf("Review the Android requirements to continue.") }
    var outputFile by remember { mutableStateOf<File?>(null) }
    var busy by remember { mutableStateOf(false) }

    DisposableEffect(setupAccepted) {
        if (!setupAccepted) return@DisposableEffect onDispose {}
        val tts = TextToSpeech(context) { result ->
            ready = result == TextToSpeech.SUCCESS
            if (ready) {
                val all = engine?.voices?.toList().orEmpty()
                voices = all.sortedBy { it.name }
                selectedVoice = all.firstOrNull()
                status = if (all.isEmpty()) "Voice engine ready. Install a voice in Android settings if needed." else "Ready to create audio"
            } else status = "Could not initialize Android speech engine"
        }
        engine = tts
        onDispose {
            tts.stop()
            tts.shutdown()
            outputFile?.delete()
        }
    }

    val languageLocales = listOf(
        "English" to Locale.US,
        "Hindi" to Locale("hi", "IN"),
        "English (India)" to Locale("en", "IN"),
        "Spanish" to Locale("es", "ES"),
        "French" to Locale.FRANCE,
        "German" to Locale.GERMANY
    )
    val currentLocale = languageLocales.first { it.first == selectedLanguage }.second
    val languageVoices = voices.filter { it.locale.language == currentLocale.language }
    val availableVoices = if (languageVoices.isNotEmpty()) languageVoices else voices

    fun saveAudio(file: File) {
        try {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, "TTS_Audio_${System.currentTimeMillis()}.wav")
                put(MediaStore.Downloads.MIME_TYPE, "audio/wav")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create download")
            resolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
                ?: throw IllegalStateException("Could not write audio")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
            }
            status = "Audio saved in Downloads"
        } catch (e: Exception) {
            status = "Save failed: ${e.localizedMessage ?: "Unknown error"}"
        }
    }

    val dark = Color(0xFF0B1020)
    val panel = Color(0xFF151D32)
    val accent = Color(0xFF4F8CFF)

    Column(
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(dark, Color(0xFF111B32))))
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White) }
            Column(Modifier.weight(1f)) {
                Text("TEXT TO SPEECH", color = Color(0xFF8FB5FF), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Voice Studio", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = accent, modifier = Modifier.size(32.dp))
        }

        if (!setupAccepted) {
            Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = accent, modifier = Modifier.size(42.dp))
                    Text("Android setup & permissions", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("This feature uses the speech engine already installed on your Android phone.", color = Color(0xFFB8C9E8))
                    Text("Android permissions required: NONE", color = Color(0xFF8FB5FF), fontWeight = FontWeight.Bold)
                    Text("Microphone: not needed (the app does not record you).\nStorage / photos / media: not needed (audio is saved through Android Downloads).\nNotifications, contacts and location: not needed.", color = Color.White)
                    Text("Tap Continue to initialize Android Text to Speech. If a voice or language is missing, install it from your phone's Text-to-speech settings.", color = Color.LightGray, fontSize = 12.sp)
                    Button(onClick = { setupAccepted = true; status = "Initializing Android speech engine…" }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = accent)) {
                        Text("Continue & Initialize Voice")
                    }
                }
            }
        } else {
        if (!ready) {
            Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(color = accent)
                    Text("Preparing voice engine…", color = Color.White, fontWeight = FontWeight.Bold)
                    Text(status, color = Color.LightGray)
                }
            }
        } else {
        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Your script", color = Color.White, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
                    placeholder = { Text("Type or paste your text here…", color = Color.Gray) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        focusedBorderColor = accent, unfocusedBorderColor = Color(0xFF39445D),
                        cursorColor = accent
                    )
                )
                Text("${text.length} characters", color = Color.LightGray, fontSize = 12.sp)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Voice settings", color = Color.White, fontWeight = FontWeight.SemiBold)
                ExposedDropdownMenuBox(expanded = languageExpanded, onExpandedChange = { languageExpanded = it }) {
                    OutlinedTextField(value = selectedLanguage, onValueChange = {}, readOnly = true,
                        label = { Text("Language") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(languageExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = accent, unfocusedBorderColor = Color(0xFF39445D), focusedLabelColor = accent, unfocusedLabelColor = Color.LightGray))
                    ExposedDropdownMenu(expanded = languageExpanded, onDismissRequest = { languageExpanded = false }) {
                        languageLocales.forEach { (name, locale) ->
                            DropdownMenuItem(text = { Text(name) }, onClick = {
                                selectedLanguage = name
                                engine?.language = locale
                                selectedVoice = voices.firstOrNull { it.locale.language == locale.language }
                                languageExpanded = false
                            })
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = voiceExpanded, onExpandedChange = { voiceExpanded = it }) {
                    OutlinedTextField(value = selectedVoice?.name ?: "System default", onValueChange = {}, readOnly = true,
                        label = { Text("Available voice") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(voiceExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = accent, unfocusedBorderColor = Color(0xFF39445D), focusedLabelColor = accent, unfocusedLabelColor = Color.LightGray))
                    ExposedDropdownMenu(expanded = voiceExpanded, onDismissRequest = { voiceExpanded = false }) {
                        availableVoices.forEach { voice ->
                            DropdownMenuItem(text = { Text(voice.name) }, onClick = {
                                selectedVoice = voice
                                engine?.voice = voice
                                voiceExpanded = false
                            })
                        }
                    }
                }
                Text("Speech speed  ${String.format(Locale.US, "%.2f", speed)}x", color = Color.White)
                Slider(value = speed, onValueChange = { speed = it }, valueRange = 0.5f..2f, colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent))
                Text("Pitch  ${String.format(Locale.US, "%.2f", pitch)}", color = Color.White)
                Slider(value = pitch, onValueChange = { pitch = it }, valueRange = 0.5f..2f, colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent))
            }
        }

        Button(
            onClick = {
                val tts = engine
                if (!ready || tts == null) { status = "Speech engine is not ready"; return@Button }
                if (text.isBlank()) { status = "Please enter some text first"; return@Button }
                if (text.length > TextToSpeech.getMaxSpeechInputLength()) { status = "Text is too long. Split it into shorter parts."; return@Button }
                busy = true
                status = "Generating audio…"
                tts.language = currentLocale
                selectedVoice?.let { tts.voice = it }
                tts.setSpeechRate(speed)
                tts.setPitch(pitch)
                val file = File(context.cacheDir, "tts_${UUID.randomUUID()}.wav")
                outputFile?.delete()
                outputFile = file
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String) {}
                    override fun onError(utteranceId: String) {
                        busy = false
                        status = "Audio generation failed. Try another installed voice."
                    }
                    override fun onDone(utteranceId: String) {
                        busy = false
                        if (file.exists() && file.length() > 44) {
                            saveAudio(file)
                        } else status = "No audio was produced. Check installed voice data."
                    }
                })
                val params = Bundle()
                tts.synthesizeToFile(text, params, file, "tts_export")
            },
            enabled = ready && !busy,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accent)
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            else Icon(Icons.Default.Download, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (busy) "Generating…" else "Generate & Save Audio", fontWeight = FontWeight.Bold)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = {
                val tts = engine
                if (text.isNotBlank() && ready && tts != null) {
                    tts.language = currentLocale
                    selectedVoice?.let { tts.voice = it }
                    tts.setSpeechRate(speed); tts.setPitch(pitch)
                    tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tts_preview")
                    status = "Playing preview…"
                } else status = "Enter text and wait for voice engine"
            }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.PlayArrow, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("Preview")
            }
            OutlinedButton(onClick = { engine?.stop(); status = "Playback stopped" }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.Stop, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("Stop")
            }
        }
        Text(status, color = Color(0xFFB8C9E8), fontSize = 13.sp)
        Text("Audio is generated using the speech voices installed on your Android device. More languages and voice styles depend on your TTS engine.", color = Color.Gray, fontSize = 11.sp)
        Spacer(Modifier.height(20.dp))
        }
        }
    }
}
