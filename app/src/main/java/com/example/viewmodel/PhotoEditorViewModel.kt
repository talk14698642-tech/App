package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.compose.ui.graphics.ColorMatrix
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.Stack
import java.util.UUID

private const val TAG = "PhotoEditorViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class AdjustmentState(
    val brightness: Float = 0f, // -1f to 1f
    val contrast: Float = 1f,   // 0.5f to 2f
    val saturation: Float = 1f, // 0f to 2f
    val warmth: Float = 0f,     // -1f to 1f
    val vignette: Float = 0f,   // 0f to 1f
    val sharpness: Float = 0f   // 0f to 1f
)

enum class LayerType { IMAGE, TEXT, STICKER }

data class PhotoLayer(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: LayerType,
    val isVisible: Boolean = true,
    val opacity: Float = 1f,
    val content: String = ""
)

sealed interface AiResultState {
    data object Idle : AiResultState
    data object Loading : AiResultState
    data class Success(val text: String) : AiResultState
    data class Error(val message: String) : AiResultState
}

data class EditState(
    val imageUri: Uri? = null,
    val adjustments: AdjustmentState = AdjustmentState(),
    val selectedFilter: String = "Normal",
    val cropRatio: String = "Free",
    val rotationDegrees: Float = 0f,
    val layers: List<PhotoLayer> = emptyList(),
    val activeLayerId: String? = null
)

class PhotoEditorViewModel(application: Application) : AndroidViewModel(application) {

    private val _editState = MutableStateFlow(EditState())
    val editState: StateFlow<EditState> = _editState.asStateFlow()

    private val undoStack = Stack<EditState>()
    private val redoStack = Stack<EditState>()

    private val _aiState = MutableStateFlow<AiResultState>(AiResultState.Idle)
    val aiState: StateFlow<AiResultState> = _aiState.asStateFlow()

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    fun setImageUri(uri: Uri?) {
        pushState()
        val baseLayer = PhotoLayer(
            name = "Base Photo",
            type = LayerType.IMAGE,
            content = uri?.toString() ?: ""
        )
        _editState.value = _editState.value.copy(
            imageUri = uri,
            adjustments = AdjustmentState(),
            selectedFilter = "Normal",
            layers = listOf(baseLayer),
            activeLayerId = baseLayer.id
        )
        redoStack.clear()
    }

    private fun pushState() {
        undoStack.push(_editState.value)
        if (undoStack.size > 20) {
            undoStack.removeAt(0)
        }
    }

    fun updateAdjustments(newAdjustments: AdjustmentState) {
        pushState()
        _editState.value = _editState.value.copy(adjustments = newAdjustments)
        redoStack.clear()
    }

    fun setFilter(filterName: String) {
        pushState()
        _editState.value = _editState.value.copy(selectedFilter = filterName)
        redoStack.clear()
    }

    fun setCropRatio(ratio: String) {
        pushState()
        _editState.value = _editState.value.copy(cropRatio = ratio)
        redoStack.clear()
    }

    fun rotate() {
        pushState()
        val current = _editState.value.rotationDegrees
        _editState.value = _editState.value.copy(rotationDegrees = (current + 90f) % 360f)
        redoStack.clear()
    }

    // Multi-Layer management methods
    fun addTextLayer(text: String) {
        pushState()
        val newLayer = PhotoLayer(
            name = "Text: $text",
            type = LayerType.TEXT,
            content = text
        )
        val updatedLayers = _editState.value.layers + newLayer
        _editState.value = _editState.value.copy(
            layers = updatedLayers,
            activeLayerId = newLayer.id
        )
        redoStack.clear()
    }

    fun addStickerLayer(stickerName: String) {
        pushState()
        val newLayer = PhotoLayer(
            name = "Sticker: $stickerName",
            type = LayerType.STICKER,
            content = stickerName
        )
        val updatedLayers = _editState.value.layers + newLayer
        _editState.value = _editState.value.copy(
            layers = updatedLayers,
            activeLayerId = newLayer.id
        )
        redoStack.clear()
    }

    fun removeLayer(id: String) {
        pushState()
        val updatedLayers = _editState.value.layers.filter { it.id != id }
        val newActiveId = updatedLayers.lastOrNull()?.id
        _editState.value = _editState.value.copy(
            layers = updatedLayers,
            activeLayerId = newActiveId
        )
        redoStack.clear()
    }

    fun toggleLayerVisibility(id: String) {
        pushState()
        val updatedLayers = _editState.value.layers.map { layer ->
            if (layer.id == id) layer.copy(isVisible = !layer.isVisible) else layer
        }
        _editState.value = _editState.value.copy(layers = updatedLayers)
        redoStack.clear()
    }

    fun updateLayerOpacity(id: String, opacity: Float) {
        val updatedLayers = _editState.value.layers.map { layer ->
            if (layer.id == id) layer.copy(opacity = opacity) else layer
        }
        _editState.value = _editState.value.copy(layers = updatedLayers)
    }

    fun setActiveLayer(id: String) {
        _editState.value = _editState.value.copy(activeLayerId = id)
    }

    fun undo() {
        if (undoStack.isNotEmpty()) {
            redoStack.push(_editState.value)
            _editState.value = undoStack.pop()
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            undoStack.push(_editState.value)
            _editState.value = redoStack.pop()
        }
    }

    fun resetEdits() {
        pushState()
        _editState.value = _editState.value.copy(
            adjustments = AdjustmentState(),
            selectedFilter = "Normal",
            rotationDegrees = 0f
        )
        redoStack.clear()
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun requestAiSmartAnalysis() {
        viewModelScope.launch {
            _aiState.value = AiResultState.Loading
            try {
                val responseText = runWithFallback { model ->
                    val prompt = "You are a professional senior photo editor and colorist. Analyze the current editing state (Filter: ${_editState.value.selectedFilter}, Brightness: ${_editState.value.adjustments.brightness}, Contrast: ${_editState.value.adjustments.contrast}, Saturation: ${_editState.value.adjustments.saturation}). Provide 3 concise, highly professional tuning recommendations in bullet points to make this image look cinematic and stunning."
                    val res = model.generateContent(prompt)
                    res.text ?: "No suggestions available."
                }
                _aiState.value = AiResultState.Success(responseText)
            } catch (e: Exception) {
                Log.e(TAG, "AI analysis failed", e)
                _aiState.value = AiResultState.Error(e.localizedMessage ?: "AI analysis failed.")
            }
        }
    }

    fun requestAiCaption() {
        viewModelScope.launch {
            _aiState.value = AiResultState.Loading
            try {
                val responseText = runWithFallback { model ->
                    val prompt = "Generate 3 professional social media captions with trending hashtags for a stunning edited photo. Style: Cinematic, Aesthetic, Engaging."
                    val res = model.generateContent(prompt)
                    res.text ?: "Enjoying the golden hour vibes! ✨ #ProStudio #Photography"
                }
                _aiState.value = AiResultState.Success(responseText)
            } catch (e: Exception) {
                Log.e(TAG, "AI caption generation failed", e)
                _aiState.value = AiResultState.Error(e.localizedMessage ?: "Failed to generate caption.")
            }
        }
    }

    fun resetAiState() {
        _aiState.value = AiResultState.Idle
    }
}
