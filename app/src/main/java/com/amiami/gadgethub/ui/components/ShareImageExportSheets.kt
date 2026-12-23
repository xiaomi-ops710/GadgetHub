package com.amiami.gadgethub.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.DeviceDetailStyle
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.util.CompareExportDeviceItem
import com.amiami.gadgethub.util.CompareTableExportOptions
import com.amiami.gadgethub.util.DeviceCardExportOptions
import com.amiami.gadgethub.util.ExportAspectRatio
import com.amiami.gadgethub.util.SavePngOutcome
import com.amiami.gadgethub.util.ShareImageExporter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DeviceCardExportSheet(
    device: DeviceEntity,
    initialStyle: DeviceDetailStyle,
    colorOsHeroBgPath: String = "",
    colorOsHeroBgScrimAlpha: Float = 0.34f,
    onDismiss: () -> Unit,
    onStatusMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val scope = rememberCoroutineScope()
    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var selectedStyle by remember(initialStyle) { mutableStateOf(initialStyle) }
    var aspectRatio by remember { mutableStateOf(ExportAspectRatio.PORTRAIT_4_5) }
    var includeCost by remember { mutableStateOf(false) }
    var includeMemo by remember { mutableStateOf(false) }

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(true) }
    var isActionBusy by remember { mutableStateOf(false) }

    LaunchedEffect(device, selectedStyle, aspectRatio, includeCost, includeMemo, isDarkSurface, colorOsHeroBgPath, colorOsHeroBgScrimAlpha) {
        isRendering = true
        val rendered = ShareImageExporter.renderDeviceCardBitmap(
            device = device,
            options = DeviceCardExportOptions(
                style = selectedStyle,
                aspectRatio = aspectRatio,
                includeCost = includeCost,
                includeMemo = includeMemo,
                isDarkTheme = isDarkSurface,
                colorOsHeroBgPath = colorOsHeroBgPath,
                colorOsHeroBgScrimAlpha = colorOsHeroBgScrimAlpha,
            ),
        )
        val old = previewBitmap
        previewBitmap = rendered
        isRendering = false
        old?.takeIf { it !== rendered && !it.isRecycled }?.recycle()
    }

    DisposableEffect(Unit) {
        onDispose {
            previewBitmap?.takeIf { !it.isRecycled }?.recycle()
            previewBitmap = null
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .testTag("device_card_export_sheet"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ExpressiveTopBarIconButton(
                        icon = AppIcons.Close,
                        contentDescription = "閉じる",
                        onClick = {
                            haptics.selectionTick()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("device_export_close_button"),
                    )
                    Column {
                        Text(
                            text = "端末カードを画像書き出し",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "SNS共有向けの高解像度PNG（1080px）",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Live PNG Preview Stage
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val previewAspect = when (aspectRatio) {
                        ExportAspectRatio.SQUARE_1_1 -> 1f
                        ExportAspectRatio.PORTRAIT_4_5 -> 0.8f
                        ExportAspectRatio.AUTO_CARD -> 0.84f
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .aspectRatio(previewAspect)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                            contentAlignment = Alignment.Center,
                        ) {
                            val bmp = previewBitmap
                            if (bmp != null && !bmp.isRecycled) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "書き出し画像のプレビュー",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            if (isRendering) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.28f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularWavyProgressIndicator(
                                        modifier = Modifier.size(38.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Style Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "カードスタイル",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DeviceDetailStyle.entries.forEach { style ->
                            FilterChip(
                                selected = selectedStyle == style,
                                onClick = {
                                    haptics.selectionTick()
                                    selectedStyle = style
                                },
                                label = { Text(style.label, maxLines = 1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_style_${style.name.lowercase()}"),
                            )
                        }
                    }
                }

                // Aspect Ratio Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "画像サイズ比率",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ExportAspectRatio.entries.forEachIndexed { index, ratio ->
                            SegmentedButton(
                                selected = aspectRatio == ratio,
                                onClick = {
                                    haptics.selectionTick()
                                    aspectRatio = ratio
                                },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = ExportAspectRatio.entries.size,
                                ),
                                modifier = Modifier.testTag("export_ratio_${ratio.name.lowercase()}"),
                            ) {
                                Text(ratio.label, maxLines = 1)
                            }
                        }
                    }
                }

                // Privacy Toggles (Default OFF)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        ExportPrivacyToggleRow(
                            title = "金額・実質コストを含める",
                            subtitle = "デフォルトOFF：公開時のみONにしてください",
                            checked = includeCost,
                            onCheckedChange = {
                                haptics.toggle(it)
                                includeCost = it
                            },
                            testTag = "export_include_cost_switch",
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                        ExportPrivacyToggleRow(
                            title = "メモを含める",
                            subtitle = "自由メモ・カスタムROMメモを表示（デフォルトOFF）",
                            checked = includeMemo,
                            onCheckedChange = {
                                haptics.toggle(it)
                                includeMemo = it
                            },
                            testTag = "export_include_memo_switch",
                        )
                    }
                }

                // Action Buttons: Share & Save to Gallery
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = {
                            val bmp = previewBitmap ?: return@FilledTonalButton
                            if (bmp.isRecycled || isActionBusy) return@FilledTonalButton
                            haptics.confirm()
                            isActionBusy = true
                            scope.launch {
                                when (val outcome = ShareImageExporter.savePngToGallery(context, bmp, device.name)) {
                                    is SavePngOutcome.SavedToGallery -> {
                                        onStatusMessage("画像を保存しました（${outcome.displayPath}）")
                                    }
                                    is SavePngOutcome.FallbackToShare -> {
                                        onStatusMessage(outcome.reason)
                                        ShareImageExporter.launchImageShareSheet(context, outcome.uri, "端末カードを保存・共有")
                                    }
                                    is SavePngOutcome.Error -> {
                                        onStatusMessage(outcome.message)
                                    }
                                }
                                isActionBusy = false
                            }
                        },
                        enabled = previewBitmap != null && !isRendering && !isActionBusy,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("export_save_gallery_button"),
                    ) {
                        Icon(imageVector = AppIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("端末に保存")
                    }

                    Button(
                        onClick = {
                            val bmp = previewBitmap ?: return@Button
                            if (bmp.isRecycled || isActionBusy) return@Button
                            haptics.confirm()
                            isActionBusy = true
                            scope.launch {
                                ShareImageExporter.writeTempPngForShare(context, bmp, device.name)
                                    .onSuccess { uri ->
                                        ShareImageExporter.launchImageShareSheet(context, uri, "${device.name} を共有")
                                    }
                                    .onFailure { err ->
                                        onStatusMessage(err.message ?: "画像の共有準備に失敗しました")
                                    }
                                isActionBusy = false
                            }
                        },
                        enabled = previewBitmap != null && !isRendering && !isActionBusy,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("export_share_sns_button"),
                    ) {
                        Icon(imageVector = AppIcons.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SNSで共有")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CompareTableExportSheet(
    items: List<CompareExportDeviceItem>,
    initialDiffOnly: Boolean,
    weightPresetLabel: String,
    onDismiss: () -> Unit,
    onStatusMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val scope = rememberCoroutineScope()
    val isDarkSurface = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var diffOnly by remember(initialDiffOnly) { mutableStateOf(initialDiffOnly) }
    var includePrice by remember { mutableStateOf(false) }

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(true) }
    var isActionBusy by remember { mutableStateOf(false) }

    LaunchedEffect(items, diffOnly, includePrice, weightPresetLabel, isDarkSurface) {
        isRendering = true
        val rendered = ShareImageExporter.renderCompareTableBitmap(
            items = items,
            options = CompareTableExportOptions(
                diffOnly = diffOnly,
                includePrice = includePrice,
                weightPresetLabel = weightPresetLabel,
                isDarkTheme = isDarkSurface,
            ),
        )
        val old = previewBitmap
        previewBitmap = rendered
        isRendering = false
        old?.takeIf { it !== rendered && !it.isRecycled }?.recycle()
    }

    DisposableEffect(Unit) {
        onDispose {
            previewBitmap?.takeIf { !it.isRecycled }?.recycle()
            previewBitmap = null
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .testTag("compare_table_export_sheet"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExpressiveTopBarIconButton(
                    icon = AppIcons.Close,
                    contentDescription = "閉じる",
                    onClick = {
                        haptics.selectionTick()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("compare_export_close_button"),
                )
                Column {
                    Text(
                        text = "比較表を画像書き出し",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "最大3台・総合スコア＆差分ハイライト付きPNG",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(310.dp)
                            .padding(12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null && !bmp.isRecycled) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "比較表画像のプレビュー",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(16.dp)),
                            )
                        }
                        if (isRendering) {
                            CircularWavyProgressIndicator(modifier = Modifier.size(38.dp))
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                        ExportPrivacyToggleRow(
                            title = "差分のある項目のみ出力",
                            subtitle = "違いがひと目でわかるコンパクト比較表にします",
                            checked = diffOnly,
                            onCheckedChange = {
                                haptics.toggle(it)
                                diffOnly = it
                            },
                            testTag = "compare_export_diff_only_switch",
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                        ExportPrivacyToggleRow(
                            title = "参考価格行を含める",
                            subtitle = "デフォルトOFF：必要な場合のみONにしてください",
                            checked = includePrice,
                            onCheckedChange = {
                                haptics.toggle(it)
                                includePrice = it
                            },
                            testTag = "compare_export_price_switch",
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = {
                            val bmp = previewBitmap ?: return@FilledTonalButton
                            if (bmp.isRecycled || isActionBusy) return@FilledTonalButton
                            haptics.confirm()
                            isActionBusy = true
                            scope.launch {
                                when (val outcome = ShareImageExporter.savePngToGallery(context, bmp, "compare")) {
                                    is SavePngOutcome.SavedToGallery -> {
                                        onStatusMessage("比較表を保存しました（${outcome.displayPath}）")
                                    }
                                    is SavePngOutcome.FallbackToShare -> {
                                        onStatusMessage(outcome.reason)
                                        ShareImageExporter.launchImageShareSheet(context, outcome.uri, "比較表を保存・共有")
                                    }
                                    is SavePngOutcome.Error -> {
                                        onStatusMessage(outcome.message)
                                    }
                                }
                                isActionBusy = false
                            }
                        },
                        enabled = previewBitmap != null && !isRendering && !isActionBusy,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("compare_export_save_button"),
                    ) {
                        Icon(imageVector = AppIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("端末に保存")
                    }

                    Button(
                        onClick = {
                            val bmp = previewBitmap ?: return@Button
                            if (bmp.isRecycled || isActionBusy) return@Button
                            haptics.confirm()
                            isActionBusy = true
                            scope.launch {
                                ShareImageExporter.writeTempPngForShare(context, bmp, "compare")
                                    .onSuccess { uri ->
                                        ShareImageExporter.launchImageShareSheet(context, uri, "比較表を共有")
                                    }
                                    .onFailure { err ->
                                        onStatusMessage(err.message ?: "画像の共有準備に失敗しました")
                                    }
                                isActionBusy = false
                            }
                        },
                        enabled = previewBitmap != null && !isRendering && !isActionBusy,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("compare_export_share_button"),
                    ) {
                        Icon(imageVector = AppIcons.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SNSで共有")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun ExportPrivacyToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
