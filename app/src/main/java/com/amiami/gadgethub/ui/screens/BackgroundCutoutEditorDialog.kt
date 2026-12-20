package com.amiami.gadgethub.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.amiami.gadgethub.ui.components.CheckerboardBackdrop
import com.amiami.gadgethub.ui.components.DeviceImageMemoryCache
import com.amiami.gadgethub.ui.components.ExpressiveConnectedButtonGroup
import com.amiami.gadgethub.ui.components.ExpressiveSlider
import com.amiami.gadgethub.ui.components.ExpressiveSwitch
import com.amiami.gadgethub.ui.components.segmentedItemShape
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.util.CutoutOptions
import com.amiami.gadgethub.util.DeviceImageProcessor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class CutoutPreviewBackdrop(val label: String) {
    CHECKERBOARD("透過チェッカー"),
    THEME_SURFACE("テーマ背景"),
}

/**
 * Full-screen Material 3 Expressive white-background cutout & auto-crop editor.
 *
 * Uses exterior perimeter BFS flood-fill so bright white screens or white device bodies
 * enclosed inside a bezel are preserved intact, with soft edge feathering and transparent PNG export.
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

    var previewBackdrop by remember { mutableStateOf(CutoutPreviewBackdrop.CHECKERBOARD) }
    var applyCutout by remember { mutableStateOf(true) }
    var autoCrop by remember { mutableStateOf(true) }
    var tolerance by remember { mutableFloatStateOf(0.28f) }
    var edgeSmoothness by remember { mutableFloatStateOf(0.45f) }

    var processedBitmap by remember(normalizedSource) { mutableStateOf<Bitmap?>(null) }
    var previewImage by remember(normalizedSource) { mutableStateOf<ImageBitmap?>(normalizedSource.asImageBitmap()) }
    var isProcessing by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    var lastTolTick by remember { mutableIntStateOf((tolerance * 20).roundToInt()) }
    var lastEdgeTick by remember { mutableIntStateOf((edgeSmoothness * 20).roundToInt()) }

    val options = remember(applyCutout, tolerance, edgeSmoothness, autoCrop) {
        CutoutOptions(
            applyCutout = applyCutout,
            tolerance = tolerance,
            edgeSmoothness = edgeSmoothness,
            autoCrop = autoCrop,
        )
    }

    LaunchedEffect(normalizedSource, options) {
        isProcessing = true
        // Brief debounce keeps slider dragging smooth without cancelling every frame
        delay(55L)
        val result = DeviceImageProcessor.processBitmap(
            source = normalizedSource,
            options = options,
            maxSidePx = DeviceImageProcessor.DEFAULT_MAX_SIDE_PX,
        )
        processedBitmap = result
        previewImage = result.asImageBitmap()
        isProcessing = false
    }

    val resetDefaults: () -> Unit = {
        haptics.selectionTick()
        applyCutout = true
        autoCrop = true
        tolerance = 0.28f
        edgeSmoothness = 0.45f
    }

    val performSave: (useCutoutResult: Boolean) -> Unit = { useCutoutResult ->
        if (!isSaving) {
            scope.launch {
                isSaving = true
                saveError = null
                val targetBitmap = if (useCutoutResult) {
                    DeviceImageProcessor.processBitmap(
                        source = normalizedSource,
                        options = options.copy(applyCutout = true),
                        maxSidePx = DeviceImageProcessor.DEFAULT_MAX_SIDE_PX,
                    )
                } else {
                    // Save original image directly as PNG (preserving any existing alpha)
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
                        IconButton(
                            onClick = {
                                if (!isSaving) {
                                    haptics.selectionTick()
                                    onDismiss()
                                }
                            },
                            modifier = Modifier.testTag("cutout_close_button"),
                        ) {
                            Icon(
                                imageVector = AppIcons.Close,
                                contentDescription = "閉じる",
                                modifier = Modifier.size(22.dp),
                            )
                        }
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
                            Text("元に戻す")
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
                    // Backdrop mode switch (Checkerboard vs Theme Surface)
                    ExpressiveConnectedButtonGroup(
                        options = CutoutPreviewBackdrop.entries,
                        selectedOption = previewBackdrop,
                        labelProvider = { it.label },
                        onSelect = { previewBackdrop = it },
                        optionTestTag = { "cutout_backdrop_${it.name.lowercase()}" },
                        modifier = Modifier.testTag("cutout_backdrop_group"),
                    )

                    // Live preview frame
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(272.dp)
                            .clip(RoundedCornerShape(28.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (previewBackdrop == CutoutPreviewBackdrop.CHECKERBOARD) {
                            CheckerboardBackdrop(modifier = Modifier.fillMaxSize())
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                            )
                        }

                        previewImage?.let { img ->
                            Image(
                                bitmap = img,
                                contentDescription = "切り抜きプレビュー",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(18.dp),
                            )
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

                        processedBitmap?.let { bmp ->
                            Surface(
                                shape = RoundedCornerShape(100),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.86f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(12.dp),
                            ) {
                                Text(
                                    text = "${bmp.width} × ${bmp.height} PNG",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    // M3E Segmented controls: Cutout ON/OFF & Auto Crop
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Surface(
                            shape = segmentedItemShape(0, 2),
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
                                        text = "切り抜きを適用",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "外周から背景だけを透過（内部の白画面を保護）",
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
                            shape = segmentedItemShape(1, 2),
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
                                        text = "透過された上下左右の空きを詰める",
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
                                        text = "許容値（白判定の強さ）",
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
                                    enabled = applyCutout,
                                    valueRange = 0.04f..0.92f,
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
                                        text = "エッジなめらかさ",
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
                                    enabled = applyCutout,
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
