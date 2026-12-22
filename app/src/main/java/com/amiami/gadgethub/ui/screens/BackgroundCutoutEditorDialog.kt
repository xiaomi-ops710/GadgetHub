package com.amiami.gadgethub.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.amiami.gadgethub.ui.components.CheckerboardBackdrop
import com.amiami.gadgethub.ui.components.DeviceImageMemoryCache
import com.amiami.gadgethub.ui.components.ExpressiveConnectedButtonGroup
import com.amiami.gadgethub.ui.components.ExpressiveSlider
import com.amiami.gadgethub.ui.components.ExpressiveSwitch
import com.amiami.gadgethub.ui.components.ExpressiveTopBarIconButton
import com.amiami.gadgethub.ui.components.segmentedItemShape
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.util.CutoutOptions
import com.amiami.gadgethub.util.DeviceImageProcessor
import com.amiami.gadgethub.util.ProcessedBitmapResult
import com.amiami.gadgethub.util.TapEraseSeed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt

private enum class CutoutPreviewBackdrop(val label: String) {
    CHECKERBOARD("透過チェッカー"),
    LIGHT("ライト背景"),
    DARK("ダーク背景"),
}

/**
 * Full-screen Material 3 Expressive background cutout & auto-crop editor.
 *
 * Features:
 * - Default transparency checkerboard preview + Light / Dark backdrop verification
 * - Median 8-patch perimeter sampling + improved off-white / studio-gray JPEG cutout
 * - Optional interior white-pocket removal (for watch straps, headphone arches, etc.)
 * - Tap-to-erase flood-fill eyedropper with pixel-accurate ContentScale.Fit coordinate mapping,
 *   1-step Undo, and Reset
 * - Soft edge feathering + un-premultiplied white-halo defringing + lossless transparent PNG export
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BackgroundCutoutEditorDialog(
    sourceBitmap: Bitmap,
    onDismiss: () -> Unit,
    onSaved: (savedPngPath: String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberAppHaptics()

    val normalizedSource = remember(sourceBitmap) {
        DeviceImageProcessor.resizeIfNeeded(sourceBitmap, DeviceImageProcessor.DEFAULT_MAX_SIDE_PX)
    }
    val previewSource = remember(normalizedSource) {
        DeviceImageProcessor.resizeIfNeeded(normalizedSource, DeviceImageProcessor.PREVIEW_MAX_SIDE_PX)
    }

    var previewBackdrop by remember { mutableStateOf(CutoutPreviewBackdrop.CHECKERBOARD) }
    var applyCutout by remember { mutableStateOf(true) }
    var removeInteriorWhites by remember { mutableStateOf(false) }
    var autoCrop by remember { mutableStateOf(true) }
    var tolerance by remember { mutableFloatStateOf(0.32f) }
    var edgeSmoothness by remember { mutableFloatStateOf(0.50f) }

    var tapEraseMode by remember { mutableStateOf(false) }
    var tapEraseSeeds by remember { mutableStateOf<List<TapEraseSeed>>(emptyList()) }
    var imageBoxSize by remember { mutableStateOf(IntSize.Zero) }

    var processedResult by remember(previewSource) { mutableStateOf<ProcessedBitmapResult?>(null) }
    var previewImage by remember(previewSource) { mutableStateOf<ImageBitmap?>(previewSource.asImageBitmap()) }
    var isProcessing by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    var lastTolTick by remember { mutableIntStateOf((tolerance * 20).roundToInt()) }
    var lastEdgeTick by remember { mutableIntStateOf((edgeSmoothness * 20).roundToInt()) }

    val options = remember(applyCutout, removeInteriorWhites, tolerance, edgeSmoothness, autoCrop, tapEraseSeeds) {
        CutoutOptions(
            applyCutout = applyCutout,
            tolerance = tolerance,
            edgeSmoothness = edgeSmoothness,
            autoCrop = autoCrop,
            removeInteriorWhites = removeInteriorWhites,
            tapEraseSeeds = tapEraseSeeds,
        )
    }

    LaunchedEffect(previewSource, options) {
        isProcessing = true
        delay(45L)
        val result = DeviceImageProcessor.processBitmapWithBounds(
            source = previewSource,
            options = options,
            maxSidePx = DeviceImageProcessor.PREVIEW_MAX_SIDE_PX,
        )
        processedResult = result
        previewImage = result.bitmap.asImageBitmap()
        isProcessing = false
    }

    val resetDefaults: () -> Unit = {
        haptics.selectionTick()
        applyCutout = true
        removeInteriorWhites = false
        autoCrop = true
        tolerance = 0.32f
        edgeSmoothness = 0.50f
        tapEraseSeeds = emptyList()
    }

    val performSave: (useCutoutResult: Boolean) -> Unit = { useCutoutResult ->
        if (!isSaving) {
            scope.launch {
                isSaving = true
                saveError = null
                val targetBitmap = if (useCutoutResult) {
                    DeviceImageProcessor.processBitmap(
                        source = normalizedSource,
                        options = options.copy(applyCutout = applyCutout || tapEraseSeeds.isEmpty()),
                        maxSidePx = DeviceImageProcessor.DEFAULT_MAX_SIDE_PX,
                    )
                } else {
                    if (autoCrop) {
                        DeviceImageProcessor.processBitmap(
                            source = normalizedSource,
                            options = CutoutOptions(
                                applyCutout = false,
                                autoCrop = true,
                            ),
                            maxSidePx = DeviceImageProcessor.DEFAULT_MAX_SIDE_PX,
                        )
                    } else {
                        normalizedSource
                    }
                }
                val saveResult = DeviceImageProcessor.saveDeviceImagePng(context, targetBitmap)
                isSaving = false
                saveResult.onSuccess { savedPath ->
                    DeviceImageMemoryCache.evictAll()
                    haptics.confirm()
                    onSaved(savedPath)
                }.onFailure { err ->
                    haptics.reject()
                    saveError = err.message ?: "画像の保存に失敗しました"
                }
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("background_cutout_editor"),
            contentWindowInsets = WindowInsets.statusBars,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        ExpressiveTopBarIconButton(
                            icon = AppIcons.Close,
                            contentDescription = "閉じる",
                            onClick = {
                                if (!isSaving) {
                                    haptics.selectionTick()
                                    onDismiss()
                                }
                            },
                            enabled = !isSaving,
                            modifier = Modifier.testTag("cutout_close_button"),
                        )
                    },
                    title = { Text("背景の切り抜き") },
                    actions = {
                        TextButton(
                            onClick = resetDefaults,
                            enabled = !isSaving,
                            modifier = Modifier.testTag("cutout_reset_button"),
                        ) {
                            Icon(
                                imageVector = AppIcons.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("リセット")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
            bottomBar = {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { performSave(false) },
                            enabled = !isSaving,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cutout_save_as_is_button"),
                        ) {
                            Text("このまま保存")
                        }
                        Button(
                            onClick = { performSave(true) },
                            enabled = !isSaving,
                            modifier = Modifier
                                .weight(1.15f)
                                .testTag("cutout_save_trimmed_button"),
                        ) {
                            Text("切り抜いて保存")
                        }
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Backdrop mode switch (Default: Transparency Checkerboard + Light / Dark verification)
                    ExpressiveConnectedButtonGroup(
                        options = CutoutPreviewBackdrop.entries,
                        selectedOption = previewBackdrop,
                        labelProvider = { it.label },
                        onSelect = { previewBackdrop = it },
                        optionTestTag = { "cutout_backdrop_${it.name.lowercase()}" },
                        modifier = Modifier.testTag("cutout_backdrop_group"),
                    )

                    // Live preview frame with optional Tap-to-Erase eyedropper gesture
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        border = if (tapEraseMode) {
                            BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (previewBackdrop) {
                                CutoutPreviewBackdrop.CHECKERBOARD -> {
                                    CheckerboardBackdrop(modifier = Modifier.fillMaxSize())
                                }
                                CutoutPreviewBackdrop.LIGHT -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0xFFF6F7FA)),
                                    )
                                }
                                CutoutPreviewBackdrop.DARK -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0xFF141518)),
                                    )
                                }
                            }

                            previewImage?.let { img ->
                                Image(
                                    bitmap = img,
                                    contentDescription = "切り抜きプレビュー",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(18.dp)
                                        .onSizeChanged { imageBoxSize = it }
                                        .pointerInput(tapEraseMode, processedResult, tolerance, imageBoxSize) {
                                            detectTapGestures { tapOffset ->
                                                if (!tapEraseMode) return@detectTapGestures
                                                val res = processedResult ?: return@detectTapGestures
                                                val boxW = imageBoxSize.width.toFloat()
                                                val boxH = imageBoxSize.height.toFloat()
                                                val bmpW = res.bitmap.width.toFloat()
                                                val bmpH = res.bitmap.height.toFloat()
                                                if (boxW <= 0f || boxH <= 0f || bmpW <= 0f || bmpH <= 0f) return@detectTapGestures

                                                val scale = min(boxW / bmpW, boxH / bmpH)
                                                val drawnW = bmpW * scale
                                                val drawnH = bmpH * scale
                                                val offsetX = (boxW - drawnW) / 2f
                                                val offsetY = (boxH - drawnH) / 2f

                                                if (tapOffset.x < offsetX || tapOffset.x > offsetX + drawnW ||
                                                    tapOffset.y < offsetY || tapOffset.y > offsetY + drawnH
                                                ) {
                                                    return@detectTapGestures
                                                }

                                                val bmpX = ((tapOffset.x - offsetX) / scale).coerceIn(0f, (bmpW - 1f).coerceAtLeast(0f))
                                                val bmpY = ((tapOffset.y - offsetY) / scale).coerceIn(0f, (bmpH - 1f).coerceAtLeast(0f))
                                                val srcW = res.sourceWidth.coerceAtLeast(1).toFloat()
                                                val srcH = res.sourceHeight.coerceAtLeast(1).toFloat()
                                                val srcX = (res.cropLeft + bmpX).coerceIn(0f, (srcW - 1f).coerceAtLeast(0f))
                                                val srcY = (res.cropTop + bmpY).coerceIn(0f, (srcH - 1f).coerceAtLeast(0f))
                                                val xNorm = (srcX / (srcW - 1f).coerceAtLeast(1f)).coerceIn(0f, 1f)
                                                val yNorm = (srcY / (srcH - 1f).coerceAtLeast(1f)).coerceIn(0f, 1f)

                                                haptics.selectionTick()
                                                tapEraseSeeds = tapEraseSeeds + TapEraseSeed(
                                                    xNorm = xNorm,
                                                    yNorm = yNorm,
                                                    tolerance = tolerance.coerceIn(0.10f, 0.72f),
                                                )
                                            }
                                        }
                                        .testTag("cutout_preview_image"),
                                )
                            }

                            if (tapEraseMode) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Brush,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "消したい背景をタップ",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                            }

                            if (isProcessing) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(12.dp),
                                ) {
                                    Box(modifier = Modifier.padding(8.dp)) {
                                        LoadingIndicator(modifier = Modifier.size(26.dp))
                                    }
                                }
                            }

                            processedResult?.let { res ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.88f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(12.dp),
                                ) {
                                    Text(
                                        text = "${res.bitmap.width} × ${res.bitmap.height} PNG",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Tap-to-Erase mode bar + 1-step Undo
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = tapEraseMode,
                            onClick = {
                                haptics.selectionTick()
                                tapEraseMode = !tapEraseMode
                            },
                            label = {
                                Text(
                                    text = if (tapEraseSeeds.isEmpty()) {
                                        "タップして透過"
                                    } else {
                                        "タップして透過 (${tapEraseSeeds.size})"
                                    },
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = AppIcons.Brush,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            modifier = Modifier.testTag("cutout_tap_erase_chip"),
                        )
                        Spacer(Modifier.weight(1f))
                        TextButton(
                            onClick = {
                                haptics.selectionTick()
                                if (tapEraseSeeds.isNotEmpty()) {
                                    tapEraseSeeds = tapEraseSeeds.dropLast(1)
                                }
                            },
                            enabled = tapEraseSeeds.isNotEmpty() && !isSaving,
                            modifier = Modifier.testTag("cutout_undo_button"),
                        ) {
                            Icon(
                                imageVector = AppIcons.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("1つ戻す")
                        }
                    }

                    // M3E Segmented controls: Cutout ON/OFF, Interior white holes, Auto Crop
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Surface(
                            shape = segmentedItemShape(0, 3),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "背景の自動切り抜き",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "外周から白・オフホワイト背景を自動透過",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                ExpressiveSwitch(
                                    checked = applyCutout,
                                    onCheckedChange = { applyCutout = it },
                                    modifier = Modifier.testTag("cutout_apply_switch"),
                                )
                            }
                        }

                        Surface(
                            shape = segmentedItemShape(1, 3),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "閉じた白い隙間も透過",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "バンドの内側やヘッドホンの隙間も切り抜く",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                ExpressiveSwitch(
                                    checked = removeInteriorWhites,
                                    onCheckedChange = { removeInteriorWhites = it },
                                    enabled = applyCutout,
                                    modifier = Modifier.testTag("cutout_interior_whites_switch"),
                                )
                            }
                        }

                        Surface(
                            shape = segmentedItemShape(2, 3),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "余白を自動トリミング",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "透過された上下左右の空きをバランスよく詰める",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                ExpressiveSwitch(
                                    checked = autoCrop,
                                    onCheckedChange = { autoCrop = it },
                                    modifier = Modifier.testTag("cutout_autocrop_switch"),
                                )
                            }
                        }
                    }

                    // M3E Sliders: Tolerance & Edge Smoothness
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Surface(
                            shape = segmentedItemShape(0, 2),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "許容値（白・薄グレー判定）",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${(tolerance * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                ExpressiveSlider(
                                    value = tolerance,
                                    onValueChange = { next ->
                                        tolerance = next
                                        val tick = (next * 20).roundToInt()
                                        if (tick != lastTolTick) {
                                            lastTolTick = tick
                                            haptics.selectionTick()
                                        }
                                    },
                                    enabled = applyCutout || tapEraseMode,
                                    valueRange = 0.05f..0.90f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cutout_tolerance_slider"),
                                )
                            }
                        }

                        Surface(
                            shape = segmentedItemShape(1, 2),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "エッジなめらかさ・白縁除去",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${(edgeSmoothness * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                ExpressiveSlider(
                                    value = edgeSmoothness,
                                    onValueChange = { next ->
                                        edgeSmoothness = next
                                        val tick = (next * 20).roundToInt()
                                        if (tick != lastEdgeTick) {
                                            lastEdgeTick = tick
                                            haptics.selectionTick()
                                        }
                                    },
                                    enabled = applyCutout || tapEraseSeeds.isNotEmpty(),
                                    valueRange = 0f..1f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cutout_smoothness_slider"),
                                )
                            }
                        }
                    }

                    if (saveError != null) {
                        Text(
                            text = saveError ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                }

                if (isSaving) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                LoadingIndicator()
                                Text(
                                    text = "透過PNGを保存中...",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
