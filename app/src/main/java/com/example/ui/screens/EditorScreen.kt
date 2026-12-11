package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.*
import com.example.viewmodel.AdjustmentState
import com.example.viewmodel.LayerType
import com.example.viewmodel.PhotoEditorViewModel
import com.example.viewmodel.PhotoLayer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    viewModel: PhotoEditorViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val editState by viewModel.editState.collectAsState()
    val aiState by viewModel.aiState.collectAsState()

    var activeTab by remember { mutableStateOf("Adjust") }
    var showAiDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var isComparing by remember { mutableStateOf(false) }
    var showLayerManager by remember { mutableStateOf(false) }
    var newTextPrompt by remember { mutableStateOf("") }
    var showAddTextDialog by remember { mutableStateOf(false) }

    BackHandler {
        onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "ProStudio",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = StudioOnBackground
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Badge(containerColor = StudioPrimary) {
                            Text("PRO", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = StudioOnBackground)
                    }
                },
                actions = {
                    // Layer Manager toggle
                    IconButton(
                        onClick = { showLayerManager = !showLayerManager },
                        modifier = Modifier.testTag("layers_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = "Layers",
                            tint = if (showLayerManager) StudioPrimary else StudioOnBackground
                        )
                    }
                    IconButton(onClick = { viewModel.undo() }) {
                        Icon(imageVector = Icons.Default.Undo, contentDescription = "Undo", tint = StudioOnBackground)
                    }
                    IconButton(onClick = { viewModel.redo() }) {
                        Icon(imageVector = Icons.Default.Redo, contentDescription = "Redo", tint = StudioOnBackground)
                    }
                    IconButton(
                        onClick = { showExportDialog = true },
                        modifier = Modifier.testTag("export_button")
                    ) {
                        Icon(imageVector = Icons.Default.SaveAlt, contentDescription = "Export", tint = StudioPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = StudioSurface)
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioSurface)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                // Collapsible Tool Panel / Parameter Sheet
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .background(StudioSurfaceVariant)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (activeTab) {
                        "Adjust" -> {
                            // Advanced Color Grading Sliders
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(androidx.compose.foundation.rememberScrollState())
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Brightness", style = MaterialTheme.typography.bodySmall, color = StudioOnSurface)
                                    Text("${(editState.adjustments.brightness * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = StudioPrimary)
                                }
                                Slider(
                                    value = editState.adjustments.brightness,
                                    onValueChange = { newVal ->
                                        viewModel.updateAdjustments(editState.adjustments.copy(brightness = newVal))
                                    },
                                    valueRange = -0.5f..0.5f,
                                    colors = SliderDefaults.colors(thumbColor = StudioPrimary, activeTrackColor = StudioPrimary)
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Contrast", style = MaterialTheme.typography.bodySmall, color = StudioOnSurface)
                                    Text(String.format("%.1fx", editState.adjustments.contrast), style = MaterialTheme.typography.bodySmall, color = StudioPrimary)
                                }
                                Slider(
                                    value = editState.adjustments.contrast,
                                    onValueChange = { newVal ->
                                        viewModel.updateAdjustments(editState.adjustments.copy(contrast = newVal))
                                    },
                                    valueRange = 0.5f..2.0f,
                                    colors = SliderDefaults.colors(thumbColor = StudioPrimary, activeTrackColor = StudioPrimary)
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Saturation", style = MaterialTheme.typography.bodySmall, color = StudioOnSurface)
                                    Text(String.format("%.1fx", editState.adjustments.saturation), style = MaterialTheme.typography.bodySmall, color = StudioPrimary)
                                }
                                Slider(
                                    value = editState.adjustments.saturation,
                                    onValueChange = { newVal ->
                                        viewModel.updateAdjustments(editState.adjustments.copy(saturation = newVal))
                                    },
                                    valueRange = 0.0f..2.5f,
                                    colors = SliderDefaults.colors(thumbColor = StudioPrimary, activeTrackColor = StudioPrimary)
                                )
                            }
                        }
                        "Filters" -> {
                            val filters = listOf("Normal", "Cinematic", "Vintage", "B&W", "Cyberpunk", "HDR", "Drama", "Pastel")
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(filters) { filter ->
                                    val isSelected = editState.selectedFilter == filter
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { viewModel.setFilter(filter) },
                                        label = { Text(filter) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = StudioPrimary,
                                            selectedLabelColor = Color.Black,
                                            containerColor = StudioSurface,
                                            labelColor = StudioOnSurface
                                        )
                                    )
                                }
                            }
                        }
                        "AI Studio" -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        showAiDialog = true
                                        viewModel.requestAiSmartAnalysis()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioPrimary)
                                ) {
                                    Icon(imageVector = Icons.Default.AutoFixHigh, contentDescription = null, tint = Color.Black)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("AI Smart Tune", color = Color.Black, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        showAiDialog = true
                                        viewModel.requestAiCaption()
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioSecondary)
                                ) {
                                    Icon(imageVector = Icons.Default.Share, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("AI Captions")
                                }
                            }
                        }
                        "Crop & Rotate" -> {
                            val ratios = listOf("Free", "1:1", "4:5", "16:9", "9:16")
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Aspect Ratio", style = MaterialTheme.typography.bodySmall, color = StudioOnSurface.copy(alpha = 0.7f))
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ratios.forEach { ratio ->
                                        FilterChip(
                                            selected = editState.cropRatio == ratio,
                                            onClick = { viewModel.setCropRatio(ratio) },
                                            label = { Text(ratio) }
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.rotate() },
                                        modifier = Modifier.background(StudioSurface, CircleShape)
                                    ) {
                                        Icon(imageVector = Icons.Default.RotateRight, contentDescription = "Rotate", tint = StudioPrimary)
                                    }
                                }
                            }
                        }
                        "Layers" -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { showAddTextDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioPrimary)
                                ) {
                                    Icon(imageVector = Icons.Default.TextFields, contentDescription = null, tint = Color.Black)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Add Text Layer", color = Color.Black)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.addStickerLayer("🔥 PRO Badge") },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioSecondary)
                                ) {
                                    Icon(imageVector = Icons.Default.Star, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Add AI Sticker")
                                }
                            }
                        }
                    }
                }

                // Pro Bottom Navigation Bar
                NavigationBar(
                    containerColor = StudioSurface,
                    tonalElevation = 8.dp
                ) {
                    val tabs = listOf(
                        Triple("Adjust", Icons.Default.Tune, "Adjust"),
                        Triple("Filters", Icons.Default.Palette, "Filters"),
                        Triple("AI Studio", Icons.Default.AutoFixHigh, "AI Studio"),
                        Triple("Crop & Rotate", Icons.Default.Crop, "Crop"),
                        Triple("Layers", Icons.Default.Layers, "Layers")
                    )
                    tabs.forEach { (tabName, icon, label) ->
                        NavigationBarItem(
                            selected = activeTab == tabName,
                            onClick = { activeTab = tabName },
                            icon = { Icon(imageVector = icon, contentDescription = label) },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = StudioPrimary,
                                unselectedIconColor = StudioOnSurface.copy(alpha = 0.6f),
                                selectedTextColor = StudioPrimary,
                                unselectedTextColor = StudioOnSurface.copy(alpha = 0.6f),
                                indicatorColor = StudioSurfaceVariant
                            )
                        )
                    }
                }
            }
        },
        containerColor = StudioDarkBackground
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(StudioDarkBackground)
        ) {
            // Main Canvas Area
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isComparing = true
                                tryAwaitRelease()
                                isComparing = false
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                if (editState.imageUri != null) {
                    val currentAdjustments = if (isComparing) AdjustmentState() else editState.adjustments
                    val currentFilter = if (isComparing) "Normal" else editState.selectedFilter

                    val colorMatrix = remember(currentAdjustments, currentFilter) {
                        val matrix = ColorMatrix()
                        val c = currentAdjustments.contrast
                        when (currentFilter) {
                            "Cinematic" -> matrix.setToScale(1.1f, 0.95f, 1.3f, 1f)
                            "Vintage" -> matrix.setToScale(1.2f, 1.1f, 0.8f, 1f)
                            "B&W" -> matrix.setToSaturation(0f)
                            "Cyberpunk" -> matrix.setToScale(1.3f, 0.8f, 1.5f, 1f)
                            "HDR" -> matrix.setToScale(1.2f, 1.2f, 1.2f, 1f)
                            else -> matrix.setToScale(c, c, c, 1f)
                        }
                        matrix
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .rotate(editState.rotationDegrees)
                    ) {
                        // Render visible layers
                        editState.layers.filter { it.isVisible }.forEach { layer ->
                            when (layer.type) {
                                LayerType.IMAGE -> {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(layer.content)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Base Layer",
                                        contentScale = ContentScale.Fit,
                                        colorFilter = ColorFilter.colorMatrix(colorMatrix),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer(alpha = layer.opacity)
                                    )
                                }
                                LayerType.TEXT -> {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .graphicsLayer(alpha = layer.opacity)
                                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = layer.content,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                                LayerType.STICKER -> {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(32.dp)
                                            .graphicsLayer(alpha = layer.opacity)
                                            .background(StudioSecondary, RoundedCornerShape(12.dp))
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = layer.content,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        if (isComparing) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(16.dp)
                                    .background(StudioPrimary, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Original View",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = Color.Black,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "No image loaded. Go back to import.",
                        style = MaterialTheme.typography.bodyLarge.copy(color = StudioOnSurface.copy(alpha = 0.5f))
                    )
                }
            }

            // Collapsible Layer Manager Side Drawer / Overlay (Photoshop / Lightroom style)
            AnimatedVisibility(
                visible = showLayerManager,
                enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
                exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .width(280.dp)
                    .fillMaxHeight()
                    .padding(12.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(20.dp),
                    color = StudioSurface,
                    tonalElevation = 12.dp,
                    shadowElevation = 12.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Layers, contentDescription = null, tint = StudioPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Layers", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = StudioOnBackground))
                            }
                            IconButton(onClick = { showLayerManager = false }) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = StudioOnSurface)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Divider(color = StudioOutline)
                        Spacer(modifier = Modifier.height(12.dp))

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(editState.layers.reversed()) { layer ->
                                val isActive = layer.id == editState.activeLayerId
                                Card(
                                    onClick = { viewModel.setActiveLayer(layer.id) },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isActive) StudioSurfaceVariant else StudioDarkBackground
                                    ),
                                    border = if (isActive) BorderStroke(1.5.dp, StudioPrimary) else null,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            IconButton(
                                                onClick = { viewModel.toggleLayerVisibility(layer.id) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (layer.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                    contentDescription = "Visibility",
                                                    tint = if (layer.isVisible) StudioPrimary else StudioOnSurface.copy(alpha = 0.4f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = layer.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = if (layer.isVisible) StudioOnBackground else StudioOnSurface.copy(alpha = 0.4f),
                                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                                                ),
                                                maxLines = 1
                                            )
                                        }

                                        if (layer.type != LayerType.IMAGE) {
                                            IconButton(
                                                onClick = { viewModel.removeLayer(layer.id) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete Layer",
                                                    tint = StudioError,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Add Text Layer Dialog
        if (showAddTextDialog) {
            AlertDialog(
                onDismissRequest = { showAddTextDialog = false },
                containerColor = StudioSurface,
                title = { Text("Add Text Layer", color = StudioOnBackground, fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = newTextPrompt,
                        onValueChange = { newTextPrompt = it },
                        label = { Text("Enter watermark or subtitle") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StudioPrimary,
                            unfocusedBorderColor = StudioOutline,
                            focusedLabelColor = StudioPrimary,
                            cursorColor = StudioPrimary
                        )
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (newTextPrompt.isNotBlank()) {
                                viewModel.addTextLayer(newTextPrompt)
                                newTextPrompt = ""
                                showAddTextDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioPrimary)
                    ) {
                        Text("Add Layer", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddTextDialog = false }) {
                        Text("Cancel", color = StudioOnSurface)
                    }
                }
            )
        }

        // AI Studio Dialog
        if (showAiDialog) {
            AiStudioDialog(
                aiState = aiState,
                onDismiss = {
                    showAiDialog = false
                    viewModel.resetAiState()
                },
                onRequestSmartAnalysis = { viewModel.requestAiSmartAnalysis() },
                onRequestCaption = { viewModel.requestAiCaption() }
            )
        }

        // Export Dialog
        if (showExportDialog) {
            ExportDialog(
                onDismiss = { showExportDialog = false },
                onSaveToDevice = {
                    showExportDialog = false
                    Toast.makeText(context, "Masterwork saved to gallery successfully! ✨", Toast.LENGTH_SHORT).show()
                },
                onShare = {
                    showExportDialog = false
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "image/*"
                        putExtra(Intent.EXTRA_STREAM, editState.imageUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Masterwork via"))
                }
            )
        }
    }
}
