package com.amiami.gadgethub.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amiami.gadgethub.data.CompareSpecDraft
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.ui.CompareDraftSource
import com.amiami.gadgethub.ui.CompareSlotMode
import com.amiami.gadgethub.ui.CompareSlotState
import com.amiami.gadgethub.ui.components.CompareTableExportSheet
import com.amiami.gadgethub.ui.components.DeviceArtwork
import com.amiami.gadgethub.ui.components.ExpressiveConnectedButtonGroup
import com.amiami.gadgethub.ui.components.ExpressiveSlider
import com.amiami.gadgethub.ui.components.FloatingNavScrollBottomClearance
import com.amiami.gadgethub.ui.components.NeuralAiDraftChip
import com.amiami.gadgethub.ui.components.NeuralAuroraOverlay
import com.amiami.gadgethub.ui.components.NeuralGlowButton
import com.amiami.gadgethub.ui.components.NeuralPromptBar
import com.amiami.gadgethub.ui.components.NeuralThinkingIndicator
import com.amiami.gadgethub.ui.components.SettingsGearActionButton
import com.amiami.gadgethub.ui.components.expressivePressScale
import com.amiami.gadgethub.ui.components.segmentedItemShape
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.util.CompareAnalyzer
import com.amiami.gadgethub.util.CompareExportDeviceItem
import com.amiami.gadgethub.util.CompareWeights
import com.amiami.gadgethub.util.DeviceDetailSpecSplitter
import com.amiami.gadgethub.util.ScoreAxis
import com.amiami.gadgethub.util.ScoreWeightPreset
import kotlin.math.roundToInt

private data class CompareSpecRowDef(
    val key: String,
    val label: String,
    val selector: (CompareSpecDraft) -> String,
)

private val CompareRows = listOf(
    CompareSpecRowDef("display", "画面") { it.displaySpec },
    CompareSpecRowDef("soc", "SoC") { it.soc },
    CompareSpecRowDef("camera", "カメラ") { it.cameraSummary },
    CompareSpecRowDef("memory", "メモリ/容量") { it.memoryStorage },
    CompareSpecRowDef("battery", "電池") { it.battery },
    CompareSpecRowDef("charging", "充電") { it.charging },
    CompareSpecRowDef("weight", "重さ") { it.weight },
    CompareSpecRowDef("felica", "FeliCa") { it.felicaSupport },
    CompareSpecRowDef("speaker", "スピーカー") { it.speaker },
    CompareSpecRowDef("os", "OS / ROM") { it.osRom },
    CompareSpecRowDef("price", "参考価格") { it.referencePrice },
    CompareSpecRowDef("sim", "SIM / eSIM") { it.simInfo },
    CompareSpecRowDef("water", "防水・防塵") { it.waterResistance },
)

private enum class CompareAddSheetStep {
    CHOOSE,
    FROM_LIST,
    FROM_AI,
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class,
)
@Composable
fun CompareScreen(
    slots: List<CompareSlotState>,
    allDevices: List<DeviceEntity>,
    diffOnly: Boolean,
    weights: CompareWeights,
    aiEnabled: Boolean,
    hasGeminiApiKey: Boolean,
    aiFetchingSlot: Int?,
    isAiAddingSlot: Boolean,
    aiStatusMessage: String?,
    bottomContentPadding: Dp = FloatingNavScrollBottomClearance,
    onAddDeviceFromList: (DeviceEntity) -> Unit,
    onAddDeviceWithAi: (String, () -> Unit) -> Unit,
    onCancelCompareAddAi: () -> Unit = {},
    onRemoveSlot: (Int) -> Unit,
    onSelectSlotMode: (Int, CompareSlotMode) -> Unit,
    onSelectDeviceForSlot: (Int, DeviceEntity) -> Unit,
    onUpdateModelInputText: (Int, String) -> Unit,
    onApplyModelName: (Int, String) -> Unit,
    onFetchAiSpecForSlot: (Int, String) -> Unit,
    onCancelCompareSlotAi: () -> Unit = {},
    onUpdateManualSpec: (Int, CompareSpecDraft) -> Unit,
    onSaveSlotAsCandidate: (Int) -> Unit,
    onToggleDiffOnly: (Boolean) -> Unit,
    onUpdateWeight: (ScoreAxis, Float) -> Unit,
    onApplyWeights: (CompareWeights) -> Unit = {},
    onResetCompare: () -> Unit,
    onOpenAddDevice: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onNotifyMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var pickerSlotIndex by remember { mutableStateOf<Int?>(null) }
    var editingSlotIndex by remember { mutableStateOf<Int?>(null) }
    var addSheetStep by remember { mutableStateOf<CompareAddSheetStep?>(null) }
    var showWeightsSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    val haptics = rememberAppHaptics()
    val context = LocalContext.current

    val selectableDevices = remember(allDevices) {
        allDevices.filter { !it.isArchived }
    }

    val scoredSlots = remember(slots, weights) {
        slots.map { slot ->
            slot to CompareAnalyzer.computeScore(slot.spec, weights)
        }
    }

    val maxScore = remember(scoredSlots) {
        scoredSlots.maxOfOrNull { it.second.totalScore } ?: 0
    }

    val evaluatedRows = remember(slots) {
        CompareRows.mapNotNull { rowDef ->
            val rawValues = slots.map { rowDef.selector(it.spec).trim() }
            if (rowDef.key == "camera" && rawValues.all { it.isEmpty() }) {
                null
            } else {
                val hasDiff = CompareAnalyzer.hasMeaningfulDifference(rowDef.key, rawValues)
                Triple(rowDef, rawValues, hasDiff)
            }
        }
    }

    val visibleRows = remember(evaluatedRows, diffOnly) {
        if (diffOnly) evaluatedRows.filter { it.third } else evaluatedRows
    }

    val differenceHighlights = remember(slots) {
        CompareAnalyzer.buildDifferenceHighlights(slots.map { it.spec })
    }

    val openAddFlow: () -> Unit = {
        haptics.selectionTick()
        addSheetStep = if (aiEnabled) CompareAddSheetStep.CHOOSE else CompareAddSheetStep.FROM_LIST
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "比較",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    if (slots.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                haptics.selectionTick()
                                showExportSheet = true
                            },
                            modifier = Modifier.testTag("compare_export_image_action"),
                        ) {
                            Icon(
                                imageVector = AppIcons.Share,
                                contentDescription = "比較表を画像で書き出し",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            haptics.selectionTick()
                            showWeightsSheet = true
                        },
                        modifier = Modifier.testTag("compare_weights_action"),
                    ) {
                        Icon(
                            imageVector = AppIcons.Tune,
                            contentDescription = "重視度を調整",
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    SettingsGearActionButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("compare_settings_action"),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val isWideScreen = maxWidth >= 720.dp
            val needsHorizontalScroll = !isWideScreen && slots.size == 3
            val threeColScrollWidth = 158.dp
            val horizontalScrollState = rememberScrollState()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = bottomContentPadding + 68.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (aiEnabled && (aiFetchingSlot != null || isAiAddingSlot) && pickerSlotIndex == null && addSheetStep == null) {
                    item(key = "compare_ai_thinking") {
                        NeuralAuroraOverlay(
                            visible = true,
                            statusText = aiStatusMessage ?: "スペックを取得しています…",
                            compact = true,
                            onCancel = {
                                if (isAiAddingSlot) onCancelCompareAddAi()
                                if (aiFetchingSlot != null) onCancelCompareSlotAi()
                            },
                            cancelTestTag = "compare_ai_cancel_button",
                            modifier = Modifier.testTag("compare_ai_aurora"),
                        )
                    }
                }

                when {
                    slots.isEmpty() -> {
                        // Clean empty state with "1つ目を追加"
                        item(key = "compare_empty_state") {
                            Surface(
                                shape = MaterialTheme.shapes.extraLarge,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 24.dp)
                                    .testTag("compare_empty_state"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 36.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.CompareArrows,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                    Text(
                                        text = "端末を追加して比較",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "最大3台までスペックとスコアを並べて比較できます",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Button(
                                        onClick = openAddFlow,
                                        modifier = Modifier.testTag("compare_add_first_button"),
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("1つ目を追加")
                                    }
                                }
                            }
                        }
                    }

                    slots.size == 1 -> {
                        // Single device added: show its card + "2つ目を追加"
                        item(key = "compare_single_header") {
                            CompareHeaderCard(
                                slots = slots,
                                allDevices = allDevices,
                                aiEnabled = aiEnabled,
                                onSlotClick = { idx ->
                                    if (aiFetchingSlot != null && aiFetchingSlot != idx) {
                                        onCancelCompareSlotAi()
                                    }
                                    pickerSlotIndex = idx
                                },
                                onEditSlot = { editingSlotIndex = it },
                            )
                        }
                        item(key = "compare_add_second_card") {
                            Surface(
                                shape = MaterialTheme.shapes.extraLarge,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = "2つ目の端末を追加すると比較表が表示されます",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                    Button(
                                        onClick = openAddFlow,
                                        modifier = Modifier.testTag("compare_add_second_button"),
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("2つ目を追加")
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // 2 or 3 devices: header + optional 3rd add button + score + diff filter + table
                        item(key = "compact_device_header") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CompareHeaderCard(
                                    slots = slots,
                                    allDevices = allDevices,
                                    aiEnabled = aiEnabled,
                                    onSlotClick = { idx ->
                                        if (aiFetchingSlot != null && aiFetchingSlot != idx) {
                                            onCancelCompareSlotAi()
                                        }
                                        pickerSlotIndex = idx
                                    },
                                    onEditSlot = { editingSlotIndex = it },
                                )
                                if (slots.size == 2) {
                                    FilledTonalButton(
                                        onClick = openAddFlow,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("compare_add_third_button"),
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("3つ目を追加")
                                    }
                                }
                            }
                        }

                        // Weighted Score Comparison
                        item(key = "score_comparison_block") {
                            var scoreRevealed by remember { mutableStateOf(false) }
                            LaunchedEffect(Unit) { scoreRevealed = true }
                            val scoreCardInteraction = remember { MutableInteractionSource() }

                            Surface(
                                onClick = { showWeightsSheet = true },
                                interactionSource = scoreCardInteraction,
                                shape = MaterialTheme.shapes.extraLarge,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .expressivePressScale(scoreCardInteraction, pressedScale = 0.98f)
                                    .testTag("compare_weighted_score_panel"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "総合スコア",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.Tune,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = "重視度を調整",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        scoredSlots.forEachIndexed { idx, (_, summary) ->
                                            val isWinner = summary.totalScore > 0 && summary.totalScore == maxScore
                                            val targetFraction = (summary.totalScore / 100f).coerceIn(0f, 1f)
                                            val animatedScore by animateIntAsState(
                                                targetValue = if (scoreRevealed) summary.totalScore else 0,
                                                animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
                                                label = "score_int_spring_$idx",
                                            )
                                            val animatedFraction by animateFloatAsState(
                                                targetValue = if (scoreRevealed) targetFraction else 0f,
                                                animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
                                                label = "flat_score_bar_$idx",
                                            )
                                            val barColor = if (isWinner) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                            }
                                            val scoreColor = if (isWinner) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }

                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = "${animatedScore.coerceAtLeast(0)}",
                                                    style = MaterialTheme.typography.headlineMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFeatureSettings = "tnum",
                                                    ),
                                                    color = scoreColor,
                                                    modifier = Modifier.testTag("compare_score_value_$idx"),
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(9.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(animatedFraction.coerceIn(0f, 1f))
                                                            .fillMaxHeight()
                                                            .clip(CircleShape)
                                                            .background(barColor),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Readable key differences card (one clear line per highlight, no mid-word ellipsis)
                        if (differenceHighlights.isNotEmpty()) {
                            item(key = "compare_diff_highlights") {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("compare_diff_highlights"),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Text(
                                            text = "違いの要点",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        differenceHighlights.forEach { highlight ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                Text(
                                                    text = "•",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                Text(
                                                    text = highlight,
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontFeatureSettings = "tnum",
                                                        lineHeight = 18.sp,
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Diff-only ToggleButton row + subtle copy button right above the spec comparison table
                        item(key = "diff_filter_row") {
                            val diffCorner by animateDpAsState(
                                targetValue = if (diffOnly) 22.dp else 12.dp,
                                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                label = "diff_toggle_corner",
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                FilledTonalToggleButton(
                                    checked = diffOnly,
                                    onCheckedChange = { checked ->
                                        haptics.toggle(checked)
                                        onToggleDiffOnly(checked)
                                    },
                                    shapes = androidx.compose.material3.ToggleButtonShapes(
                                        shape = RoundedCornerShape(diffCorner),
                                        pressedShape = RoundedCornerShape(10.dp),
                                        checkedShape = RoundedCornerShape(22.dp),
                                    ),
                                    modifier = Modifier.testTag("compare_diff_only_toggle"),
                                ) {
                                    Icon(
                                        imageVector = if (diffOnly) {
                                            AppIcons.Check
                                        } else {
                                            AppIcons.FilterList
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("差分のみ")
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        onClick = {
                                            val diffRows = evaluatedRows
                                                .filter { it.third }
                                                .map { (rowDef, rawValues, _) ->
                                                    rowDef.label to rawValues.map {
                                                        CompareAnalyzer.formatCellDisplay(rowDef.key, it)
                                                    }
                                                }
                                            val summaryText = CompareAnalyzer.formatComparisonClipboardText(
                                                scoredSpecs = scoredSlots.map { it.first.spec to it.second },
                                                highlights = differenceHighlights,
                                                diffRows = diffRows,
                                            )
                                            if (summaryText.isNotEmpty()) {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                clipboard?.setPrimaryClip(
                                                    ClipData.newPlainText("端末比較サマリー", summaryText),
                                                )
                                                haptics.confirm()
                                                onNotifyMessage("比較結果をコピーしました")
                                            }
                                        },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("compare_copy_summary_button"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.ContentCopy,
                                                contentDescription = "比較結果をコピー",
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = "結果をコピー",
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${visibleRows.size}/${CompareRows.size}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        // Sticky compact device header pinned above the spec comparison table while scrolling
                        if (visibleRows.isNotEmpty()) {
                            stickyHeader(key = "compare_sticky_device_header") {
                                Surface(
                                    color = MaterialTheme.colorScheme.background,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("compare_sticky_header"),
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .then(
                                                        if (needsHorizontalScroll) {
                                                            Modifier.horizontalScroll(horizontalScrollState)
                                                        } else {
                                                            Modifier
                                                        },
                                                    )
                                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = if (needsHorizontalScroll) "項目 →" else "項目",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    modifier = if (needsHorizontalScroll) {
                                                        Modifier.width(68.dp)
                                                    } else {
                                                        Modifier.weight(0.26f)
                                                    },
                                                )
                                                slots.forEach { slot ->
                                                    val linkedDevice = slot.selectedDeviceId?.let { id ->
                                                        allDevices.firstOrNull { it.id == id }
                                                    }
                                                    Row(
                                                        modifier = (if (needsHorizontalScroll) {
                                                            Modifier.width(threeColScrollWidth)
                                                        } else {
                                                            Modifier.weight((1f - 0.26f) / slots.size.coerceAtLeast(1))
                                                        }).padding(horizontal = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        DeviceArtwork(
                                                            imagePath = linkedDevice?.imagePath.orEmpty(),
                                                            category = linkedDevice?.categoryEnum ?: DeviceCategory.SMARTPHONE,
                                                            colorHex = linkedDevice?.colorHex ?: 0xFF5D6670L,
                                                            contentDescription = null,
                                                            containerWidth = 22.dp,
                                                            containerHeight = 26.dp,
                                                            silhouetteHeight = 20.dp,
                                                            imagePadding = 1.dp,
                                                            shape = RoundedCornerShape(6.dp),
                                                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                                            showContainerWhenSilhouette = false,
                                                        )
                                                        Text(
                                                            text = slot.spec.name.ifBlank { "未選択" },
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontWeight = FontWeight.SemiBold,
                                                                lineHeight = 14.sp,
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Android 16 Expressive Segmented Spec Comparison Table
                        item(key = "comparison_matrix") {
                            val motionScheme = MaterialTheme.motionScheme
                            AnimatedContent(
                                targetState = diffOnly to visibleRows,
                                contentKey = { it.first },
                                transitionSpec = {
                                    fadeIn(motionScheme.defaultEffectsSpec())
                                        .togetherWith(fadeOut(motionScheme.fastEffectsSpec()))
                                },
                                label = "compare_rows_diff_transition",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("compare_spec_table"),
                            ) { (_, rowsToRender) ->
                                if (rowsToRender.isEmpty()) {
                                    Surface(
                                        shape = segmentedItemShape(0, 1),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "差分のある項目はありません",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (needsHorizontalScroll) {
                                                    Modifier.horizontalScroll(horizontalScrollState)
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        rowsToRender.forEachIndexed { rowIdx, (rowDef, rawValues, hasDiff) ->
                                            val rowBg = if (rowIdx % 2 == 1) {
                                                MaterialTheme.colorScheme.surfaceContainerLow
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainer
                                            }

                                            Surface(
                                                shape = segmentedItemShape(rowIdx, rowsToRender.size),
                                                color = rowBg,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.Top,
                                                ) {
                                                    Text(
                                                        text = rowDef.label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = if (needsHorizontalScroll) {
                                                            Modifier.width(68.dp)
                                                        } else {
                                                            Modifier.weight(0.26f)
                                                        },
                                                    )

                                                    rawValues.forEach { rawValue ->
                                                        val formatted = formatCompareCellText(rowDef.key, rawValue)
                                                        val (mainText, noteTag) = splitCellMainAndTag(formatted)
                                                        val isBlank = rawValue.isBlank() || mainText == "未入力" || mainText == "—"
                                                        val isNeedsCheck = noteTag?.contains("要確認") == true || mainText.contains("要確認")
                                                        val valueStyle = if (needsHorizontalScroll) {
                                                            MaterialTheme.typography.bodySmall.copy(
                                                                fontSize = 13.sp,
                                                                lineHeight = 18.sp,
                                                                fontWeight = if (hasDiff && !isBlank && !isNeedsCheck) {
                                                                    FontWeight.SemiBold
                                                                } else {
                                                                    FontWeight.Normal
                                                                },
                                                                fontFeatureSettings = "tnum",
                                                            )
                                                        } else {
                                                            MaterialTheme.typography.bodyMedium.copy(
                                                                fontWeight = if (hasDiff && !isBlank && !isNeedsCheck) {
                                                                    FontWeight.SemiBold
                                                                } else {
                                                                    FontWeight.Normal
                                                                },
                                                                fontFeatureSettings = "tnum",
                                                            )
                                                        }

                                                        Column(
                                                            modifier = (if (needsHorizontalScroll) {
                                                                Modifier.width(threeColScrollWidth)
                                                            } else {
                                                                Modifier.weight((1f - 0.26f) / slots.size.coerceAtLeast(1))
                                                            }).padding(horizontal = 6.dp),
                                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                                        ) {
                                                            Text(
                                                                text = mainText,
                                                                style = valueStyle,
                                                                color = when {
                                                                    isBlank -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                                                    isNeedsCheck -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                                                    hasDiff -> MaterialTheme.colorScheme.onSurface
                                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                                },
                                                            )
                                                            if (!noteTag.isNullOrBlank()) {
                                                                Text(
                                                                    text = noteTag,
                                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                                        fontSize = 10.5.sp,
                                                                        lineHeight = 13.sp,
                                                                    ),
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                                    maxLines = 1,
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
                    }
                }
            }
        }
    }

    // Add device flow sheet ("一覧から追加" / "AIで追加")
    addSheetStep?.let { step ->
        CompareAddDeviceSheet(
            step = step,
            nextSlotNumber = slots.size + 1,
            devices = selectableDevices,
            alreadyAddedIds = slots.mapNotNull { it.selectedDeviceId }.toSet(),
            aiEnabled = aiEnabled,
            hasGeminiApiKey = hasGeminiApiKey,
            isAiAdding = isAiAddingSlot,
            aiStatusMessage = aiStatusMessage,
            onStepChange = { nextStep ->
                if (isAiAddingSlot) onCancelCompareAddAi()
                addSheetStep = nextStep
            },
            onSelectDevice = { device ->
                onAddDeviceFromList(device)
                addSheetStep = null
            },
            onFetchAiAndAdd = { query ->
                if (hasGeminiApiKey) {
                    onAddDeviceWithAi(query) {
                        addSheetStep = null
                    }
                } else {
                    addSheetStep = null
                    onOpenSettings()
                }
            },
            onCancelAiAdd = onCancelCompareAddAi,
            onOpenAddDevice = {
                if (isAiAddingSlot) onCancelCompareAddAi()
                addSheetStep = null
                onOpenAddDevice()
            },
            onOpenSettings = {
                if (isAiAddingSlot) onCancelCompareAddAi()
                addSheetStep = null
                onOpenSettings()
            },
            onDismiss = {
                if (isAiAddingSlot) onCancelCompareAddAi()
                addSheetStep = null
            },
        )
    }

    // Slot change / remove / edit sheet
    pickerSlotIndex?.let { index ->
        val slot = slots.getOrNull(index)
        if (slot != null) {
            val isFetchingThisSlot = aiFetchingSlot == index
            CompareSlotPickerSheet(
                slot = slot,
                allDevices = selectableDevices,
                aiEnabled = aiEnabled,
                hasGeminiApiKey = hasGeminiApiKey,
                isAiFetching = isFetchingThisSlot,
                aiStatusMessage = aiStatusMessage,
                onSelectMode = { onSelectSlotMode(index, it) },
                onSelectDevice = { device ->
                    if (isFetchingThisSlot) onCancelCompareSlotAi()
                    onSelectDeviceForSlot(index, device)
                    pickerSlotIndex = null
                },
                onInputTextChange = { onUpdateModelInputText(index, it) },
                onApplyModelName = { query ->
                    if (isFetchingThisSlot) onCancelCompareSlotAi()
                    onApplyModelName(index, query)
                    pickerSlotIndex = null
                },
                onFetchAiSpec = { query ->
                    if (hasGeminiApiKey) {
                        onFetchAiSpecForSlot(index, query)
                    } else {
                        pickerSlotIndex = null
                        onOpenSettings()
                    }
                },
                onCancelAiFetch = onCancelCompareSlotAi,
                onOpenAddDevice = {
                    if (isFetchingThisSlot) onCancelCompareSlotAi()
                    pickerSlotIndex = null
                    onOpenAddDevice()
                },
                onOpenSettings = {
                    if (isFetchingThisSlot) onCancelCompareSlotAi()
                    pickerSlotIndex = null
                    onOpenSettings()
                },
                onEditManualSpec = {
                    if (isFetchingThisSlot) onCancelCompareSlotAi()
                    pickerSlotIndex = null
                    editingSlotIndex = index
                },
                onSaveAsCandidate = {
                    if (isFetchingThisSlot) onCancelCompareSlotAi()
                    onSaveSlotAsCandidate(index)
                    pickerSlotIndex = null
                },
                onRemoveSlot = {
                    if (isFetchingThisSlot) onCancelCompareSlotAi()
                    onRemoveSlot(index)
                    pickerSlotIndex = null
                },
                onDismiss = {
                    if (isFetchingThisSlot) onCancelCompareSlotAi()
                    pickerSlotIndex = null
                },
            )
        }
    }

    // Bottom sheet for 8-axis priority adjustment
    if (showWeightsSheet) {
        WeightedScoreSheet(
            scoredSlots = scoredSlots,
            weights = weights,
            onUpdateWeight = onUpdateWeight,
            onApplyWeights = onApplyWeights,
            onReset = onResetCompare,
            onDismiss = { showWeightsSheet = false },
        )
    }

    // Bottom sheet for editing custom manual specs
    editingSlotIndex?.let { index ->
        val slot = slots.getOrNull(index)
        if (slot != null) {
            ManualSpecEditorSheet(
                slotNumber = index + 1,
                initialSpec = slot.spec,
                onDismiss = { editingSlotIndex = null },
                onSave = { updated ->
                    onUpdateManualSpec(index, updated)
                    editingSlotIndex = null
                },
            )
        }
    }

    if (showExportSheet && slots.isNotEmpty()) {
        val activePresetLabel = remember(weights) {
            ScoreWeightPreset.entries.firstOrNull { it.matches(weights) }?.label ?: "カスタム"
        }
        val exportItems = remember(scoredSlots, allDevices) {
            scoredSlots.map { (slot, score) ->
                val linked = allDevices.firstOrNull {
                    it.id == slot.selectedDeviceId || it.name == slot.spec.name
                }
                CompareExportDeviceItem(
                    spec = slot.spec,
                    score = score,
                    linkedDevice = linked,
                )
            }
        }
        CompareTableExportSheet(
            items = exportItems,
            initialDiffOnly = diffOnly,
            weightPresetLabel = activePresetLabel,
            onDismiss = { showExportSheet = false },
            onStatusMessage = onNotifyMessage,
        )
    }
}

@Composable
private fun CompareHeaderCard(
    slots: List<CompareSlotState>,
    allDevices: List<DeviceEntity>,
    aiEnabled: Boolean,
    onSlotClick: (Int) -> Unit,
    onEditSlot: (Int) -> Unit,
) {
    val haptics = rememberAppHaptics()
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("compare_compact_header"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            val isCompactThreeCol = slots.size >= 3
            val titleSlotHeight = if (isCompactThreeCol) 36.dp else 40.dp
            slots.forEachIndexed { index, slot ->
                val matchedDevice = allDevices.firstOrNull {
                    it.id == slot.selectedDeviceId || it.name == slot.spec.name
                }
                val silhouetteCategory = matchedDevice?.categoryEnum ?: DeviceCategory.SMARTPHONE
                val silhouetteColor = matchedDevice?.colorHex ?: 0xFF687280L

                val slotInteraction = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .expressivePressScale(slotInteraction, pressedScale = 0.96f)
                        .minimumInteractiveComponentSize()
                        .clickable(
                            interactionSource = slotInteraction,
                            indication = null,
                            onClick = { onSlotClick(index) },
                        )
                        .padding(
                            horizontal = if (isCompactThreeCol) 8.dp else 12.dp,
                            vertical = 14.dp,
                        )
                        .testTag("compare_slot_card_$index"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DeviceArtwork(
                        imagePath = matchedDevice?.imagePath ?: "",
                        category = silhouetteCategory,
                        colorHex = silhouetteColor,
                        contentDescription = slot.spec.name,
                        containerWidth = 46.dp,
                        containerHeight = 48.dp,
                        silhouetteHeight = 30.dp,
                        imagePadding = 4.dp,
                        shape = RoundedCornerShape(14.dp),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(titleSlotHeight),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = slot.spec.name.ifBlank { "機種を選択" },
                                style = if (isCompactThreeCol) {
                                    MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 16.sp,
                                    )
                                } else {
                                    MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 18.sp,
                                    )
                                },
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = AppIcons.KeyboardArrowDown,
                                contentDescription = "比較${index + 1}を変更",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(if (isCompactThreeCol) 16.dp else 18.dp),
                            )
                        }
                    }
                    if (aiEnabled && slot.source == CompareDraftSource.AI_DRAFT) {
                        NeuralAiDraftChip(
                            label = "AI下書き",
                            onClick = {
                                haptics.selectionTick()
                                onEditSlot(index)
                            },
                            modifier = Modifier.testTag("compare_slot_ai_draft_$index"),
                        )
                    }
                }

                if (index < slots.lastIndex) {
                    VerticalDivider(
                        modifier = Modifier
                            .padding(top = 24.dp)
                            .height(56.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompareAddDeviceSheet(
    step: CompareAddSheetStep,
    nextSlotNumber: Int,
    devices: List<DeviceEntity>,
    alreadyAddedIds: Set<Long>,
    aiEnabled: Boolean,
    hasGeminiApiKey: Boolean,
    isAiAdding: Boolean,
    aiStatusMessage: String?,
    onStepChange: (CompareAddSheetStep) -> Unit,
    onSelectDevice: (DeviceEntity) -> Unit,
    onFetchAiAndAdd: (String) -> Unit,
    onCancelAiAdd: () -> Unit = {},
    onOpenAddDevice: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberAppHaptics()
    var aiQuery by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val effectiveStep = if (!aiEnabled && step != CompareAddSheetStep.FROM_LIST) {
                CompareAddSheetStep.FROM_LIST
            } else {
                step
            }

            when (effectiveStep) {
                CompareAddSheetStep.CHOOSE -> {
                    Text(
                        text = "${nextSlotNumber}つ目の端末を追加",
                        style = MaterialTheme.typography.titleLarge,
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Surface(
                            onClick = {
                                haptics.selectionTick()
                                onStepChange(CompareAddSheetStep.FROM_LIST)
                            },
                            shape = segmentedItemShape(0, 2),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("compare_add_from_list_choice"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Devices,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "一覧から追加",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "持ってる・ほしい・持ってた端末から選ぶ",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = {
                                haptics.selectionTick()
                                onStepChange(CompareAddSheetStep.FROM_AI)
                            },
                            shape = segmentedItemShape(1, 2),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("compare_add_from_ai_choice"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = AppIcons.GeminiSparkle,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "AIで追加",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (hasGeminiApiKey) {
                                            "機種名からスペックを取得して比較へ追加"
                                        } else {
                                            "APIキーを設定すると機種名から取得できます"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                CompareAddSheetStep.FROM_LIST -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "一覧から追加",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (aiEnabled) {
                            TextButton(
                                onClick = {
                                    haptics.selectionTick()
                                    onStepChange(CompareAddSheetStep.CHOOSE)
                                },
                            ) {
                                Text("戻る")
                            }
                        }
                    }

                    if (devices.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "端末がまだ登録されていません。先に一覧へ端末を追加すると、ここから選んで比較できます。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FilledTonalButton(
                                onClick = {
                                    haptics.selectionTick()
                                    onOpenAddDevice()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("compare_empty_list_add_device_button"),
                            ) {
                                Icon(
                                    imageVector = AppIcons.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("端末を追加")
                            }
                        }
                    } else {
                        DevicePickerList(
                            devices = devices,
                            selectedIds = alreadyAddedIds,
                            onSelect = onSelectDevice,
                        )
                    }
                }

                CompareAddSheetStep.FROM_AI -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "AIで追加",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        TextButton(
                            onClick = {
                                haptics.selectionTick()
                                if (isAiAdding) onCancelAiAdd()
                                onStepChange(CompareAddSheetStep.CHOOSE)
                            },
                        ) {
                            Text("戻る")
                        }
                    }

                    NeuralPromptBar(
                        value = aiQuery,
                        onValueChange = { aiQuery = it },
                        placeholder = "機種名を入力（例: 比較したい機種名）",
                        onSubmit = {
                            if (aiQuery.isNotBlank() && !isAiAdding) {
                                onFetchAiAndAdd(aiQuery)
                            }
                        },
                        isLoading = isAiAdding,
                        isConfigured = hasGeminiApiKey,
                        inputTestTag = "compare_add_ai_input",
                        submitTestTag = "compare_add_ai_submit",
                    )

                    if (isAiAdding) {
                        NeuralThinkingIndicator(
                            statusText = aiStatusMessage ?: "スペックを取得しています…",
                            compact = true,
                            onCancel = onCancelAiAdd,
                            cancelTestTag = "compare_add_ai_cancel",
                            modifier = Modifier.testTag("compare_add_ai_aurora"),
                        )
                    } else {
                        NeuralGlowButton(
                            text = "AIでスペック取得して追加",
                            onClick = {
                                if (hasGeminiApiKey) {
                                    onFetchAiAndAdd(aiQuery)
                                } else {
                                    onOpenSettings()
                                }
                            },
                            isLoading = false,
                            isConfigured = hasGeminiApiKey,
                            unconfiguredLabel = "設定でAPIキーを入力",
                            enabled = !hasGeminiApiKey || aiQuery.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("compare_add_ai_button"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DevicePickerList(
    devices: List<DeviceEntity>,
    selectedIds: Set<Long>,
    onSelect: (DeviceEntity) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        devices.forEachIndexed { idx, device ->
            val isSelected = device.id in selectedIds
            Surface(
                shape = segmentedItemShape(idx, devices.size),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(device) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DeviceArtwork(
                        imagePath = device.imagePath,
                        category = device.categoryEnum,
                        colorHex = device.colorHex,
                        contentDescription = device.name,
                        containerWidth = 36.dp,
                        containerHeight = 40.dp,
                        silhouetteHeight = 28.dp,
                        imagePadding = 3.dp,
                        shape = RoundedCornerShape(10.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = device.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val sub = listOfNotNull(
                            device.statusEnum.label,
                            device.osRom.takeIf { it.isNotBlank() },
                            CompareAnalyzer.stripVerificationSuffix(device.memoryStorage)
                                .takeIf { it.isNotBlank() && it != "未確認" },
                        ).joinToString(" · ")
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = AppIcons.CheckCircle,
                            contentDescription = "比較中",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CompareSlotPickerSheet(
    slot: CompareSlotState,
    allDevices: List<DeviceEntity>,
    aiEnabled: Boolean,
    hasGeminiApiKey: Boolean,
    isAiFetching: Boolean,
    aiStatusMessage: String?,
    onSelectMode: (CompareSlotMode) -> Unit,
    onSelectDevice: (DeviceEntity) -> Unit,
    onInputTextChange: (String) -> Unit,
    onApplyModelName: (String) -> Unit,
    onFetchAiSpec: (String) -> Unit,
    onCancelAiFetch: () -> Unit = {},
    onOpenAddDevice: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onEditManualSpec: () -> Unit,
    onSaveAsCandidate: () -> Unit,
    onRemoveSlot: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberAppHaptics()
    var wasAiFetching by remember { mutableStateOf(false) }
    LaunchedEffect(isAiFetching) {
        if (wasAiFetching && !isAiFetching && slot.source == CompareDraftSource.AI_DRAFT) {
            haptics.confirm()
        }
        wasAiFetching = isAiFetching
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "比較 ${slot.slotIndex + 1} を変更",
                    style = MaterialTheme.typography.titleLarge,
                )
                TextButton(
                    onClick = {
                        haptics.reject()
                        onRemoveSlot()
                    },
                    modifier = Modifier.testTag("slot_${slot.slotIndex}_remove_button"),
                ) {
                    Text(
                        text = "比較から外す",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            ExpressiveConnectedButtonGroup(
                options = CompareSlotMode.entries,
                selectedOption = slot.mode,
                labelProvider = { it.label },
                onSelect = onSelectMode,
                optionTestTag = { "slot_${slot.slotIndex}_mode_${it.name.lowercase()}" },
            )

            when (slot.mode) {
                CompareSlotMode.OWNED_PICKER -> {
                    if (allDevices.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "端末がまだ登録されていません。一覧へ端末を追加するか、「機種名入力」タブから直接入力できます。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FilledTonalButton(
                                onClick = {
                                    haptics.selectionTick()
                                    onOpenAddDevice()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(
                                    imageVector = AppIcons.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("端末を追加")
                            }
                        }
                    } else {
                        DevicePickerList(
                            devices = allDevices,
                            selectedIds = setOfNotNull(slot.selectedDeviceId),
                            onSelect = onSelectDevice,
                        )
                    }
                }

                CompareSlotMode.MODEL_INPUT -> {
                    if (aiEnabled) {
                        NeuralPromptBar(
                            value = slot.modelInputText,
                            onValueChange = onInputTextChange,
                            placeholder = "機種名を入力（例: 比較したい機種名）",
                            onSubmit = {
                                if (!isAiFetching) {
                                    if (hasGeminiApiKey) {
                                        onFetchAiSpec(slot.modelInputText)
                                    } else {
                                        onApplyModelName(slot.modelInputText)
                                    }
                                }
                            },
                            isLoading = isAiFetching,
                            isConfigured = hasGeminiApiKey,
                            inputTestTag = "slot_${slot.slotIndex}_model_input",
                            submitTestTag = "slot_${slot.slotIndex}_apply_model_button",
                        )

                        if (isAiFetching) {
                            NeuralThinkingIndicator(
                                statusText = aiStatusMessage ?: "スペックを取得しています…",
                                compact = true,
                                onCancel = onCancelAiFetch,
                                cancelTestTag = "slot_${slot.slotIndex}_ai_cancel",
                                modifier = Modifier.testTag("slot_${slot.slotIndex}_ai_aurora"),
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                NeuralGlowButton(
                                    text = "AIでスペック取得",
                                    onClick = {
                                        if (hasGeminiApiKey) {
                                            onFetchAiSpec(slot.modelInputText)
                                        } else {
                                            onOpenSettings()
                                        }
                                    },
                                    isLoading = false,
                                    isConfigured = hasGeminiApiKey,
                                    unconfiguredLabel = "設定でAPIキーを入力",
                                    enabled = !hasGeminiApiKey || slot.modelInputText.isNotBlank(),
                                    compact = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("slot_${slot.slotIndex}_ai_fetch_button"),
                                )
                                OutlinedButton(
                                    onClick = { onApplyModelName(slot.modelInputText) },
                                    enabled = slot.modelInputText.isNotBlank(),
                                    modifier = Modifier.testTag("slot_${slot.slotIndex}_apply_preset_button"),
                                ) {
                                    Text("ローカル反映")
                                }
                            }

                            if (slot.source == CompareDraftSource.AI_DRAFT) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    NeuralAiDraftChip(
                                        label = "AI下書き · タップで確認・編集",
                                        onClick = onEditManualSpec,
                                    )
                                }
                            }
                        }
                    } else {
                        // Clean non-AI manual input when AI feature is OFF
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = slot.modelInputText,
                                onValueChange = onInputTextChange,
                                placeholder = { Text("機種名を入力") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("slot_${slot.slotIndex}_model_input"),
                            )
                            FilledTonalButton(
                                onClick = { onApplyModelName(slot.modelInputText) },
                                enabled = slot.modelInputText.isNotBlank(),
                                modifier = Modifier.testTag("slot_${slot.slotIndex}_apply_preset_button"),
                            ) {
                                Text("反映")
                            }
                        }
                    }
                }
            }

            if (slot.spec.name.isNotBlank() && !isAiFetching) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onEditManualSpec,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("slot_${slot.slotIndex}_edit_manual_button"),
                    ) {
                        Icon(
                            imageVector = AppIcons.vector(AppIcons.EditNote),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("スペック編集")
                    }
                    if (slot.source == CompareDraftSource.MANUAL_ENTRY || slot.source == CompareDraftSource.AI_DRAFT) {
                        FilledTonalButton(
                            onClick = onSaveAsCandidate,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("slot_${slot.slotIndex}_save_candidate_button"),
                        ) {
                            Icon(
                                imageVector = AppIcons.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("ほしいに保存")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeightedScoreSheet(
    scoredSlots: List<Pair<CompareSlotState, com.amiami.gadgethub.util.DeviceScoreSummary>>,
    weights: CompareWeights,
    onUpdateWeight: (ScoreAxis, Float) -> Unit,
    onApplyWeights: (CompareWeights) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberAppHaptics()
    val maxScore = scoredSlots.maxOfOrNull { it.second.totalScore } ?: 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "重視度スコア調整",
                    style = MaterialTheme.typography.titleLarge,
                )
                TextButton(onClick = onReset) {
                    Text("リセット")
                }
            }

            // Live score preview row inside sheet
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    scoredSlots.forEach { (slot, summary) ->
                        val isWinner = summary.totalScore > 0 && summary.totalScore == maxScore
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = slot.spec.name.ifBlank { "未選択" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${summary.totalScore}点",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (isWinner) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }

            // 1-tap weight preset chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ScoreWeightPreset.entries.forEach { preset ->
                    val isSelected = preset.matches(weights)
                    Surface(
                        onClick = {
                            haptics.selectionTick()
                            onApplyWeights(preset.weights)
                        },
                        shape = CircleShape,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("weight_preset_${preset.name.lowercase()}"),
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ScoreAxis.entries.forEach { axis ->
                    WeightAxisSliderRow(
                        axis = axis,
                        weight = weights.weightOf(axis),
                        onWeightChange = { onUpdateWeight(axis, it) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeightAxisSliderRow(
    axis: ScoreAxis,
    weight: Float,
    onWeightChange: (Float) -> Unit,
) {
    val haptics = rememberAppHaptics()
    var lastHapticStep by remember { mutableStateOf(weight.roundToInt()) }

    LaunchedEffect(weight) {
        lastHapticStep = weight.roundToInt()
    }

    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = axis.label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${weight.roundToInt()}/5",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        ExpressiveSlider(
            value = weight,
            onValueChange = { rawValue ->
                val snappedInt = rawValue.roundToInt().coerceIn(0, 5)
                if (snappedInt != lastHapticStep) {
                    lastHapticStep = snappedInt
                    haptics.selectionTick()
                    onWeightChange(snappedInt.toFloat())
                }
            },
            valueRange = 0f..5f,
            steps = 4,
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .testTag("weight_slider_${axis.name.lowercase()}"),
        )
    }
}

private val trailingNoteTagRegex = Regex("""\s*[（(](目安|要確認|未確認)[）)]\s*$""")

private fun splitCellMainAndTag(displayText: String): Pair<String, String?> {
    val match = trailingNoteTagRegex.find(displayText) ?: return displayText to null
    val main = displayText.removeRange(match.range).trim()
    val tag = match.groupValues[1]
    return if (main.isEmpty()) {
        displayText to null
    } else {
        main to tag
    }
}

private fun formatCompareCellText(rowKey: String, rawValue: String): String {
    val base = CompareAnalyzer.formatCellDisplay(rowKey, rawValue)
    if (rowKey != "camera" || base == "未入力") return base
    // Format "背面 64MP + 8MP + 2MP / 前面 16MP" into clean 2 lines with compact non-breaking lenses
    val segments = base.split(" / ").map { it.trim() }.filter { it.isNotEmpty() }
    return segments.joinToString("\n") { seg ->
        when {
            seg.startsWith("背面 ") -> {
                val body = seg.removePrefix("背面 ").trim()
                "背面\u00A0${DeviceDetailSpecSplitter.formatCompactCameraSpec(body).ifBlank { body }}"
            }
            seg.startsWith("前面 ") -> {
                val body = seg.removePrefix("前面 ").trim()
                "前面\u00A0${DeviceDetailSpecSplitter.formatCompactCameraSpec(body).ifBlank { body }}"
            }
            else -> DeviceDetailSpecSplitter.formatCompactCameraSpec(seg).ifBlank { seg }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualSpecEditorSheet(
    slotNumber: Int,
    initialSpec: CompareSpecDraft,
    onDismiss: () -> Unit,
    onSave: (CompareSpecDraft) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initialSpec) { mutableStateOf(initialSpec.name) }
    var displaySpec by remember(initialSpec) { mutableStateOf(initialSpec.displaySpec) }
    var soc by remember(initialSpec) { mutableStateOf(initialSpec.soc) }
    var memoryStorage by remember(initialSpec) { mutableStateOf(initialSpec.memoryStorage) }
    var battery by remember(initialSpec) { mutableStateOf(initialSpec.battery) }
    var charging by remember(initialSpec) { mutableStateOf(initialSpec.charging) }
    var weight by remember(initialSpec) { mutableStateOf(initialSpec.weight) }
    var felicaSupport by remember(initialSpec) { mutableStateOf(initialSpec.felicaSupport) }
    var speaker by remember(initialSpec) { mutableStateOf(initialSpec.speaker) }
    var osRom by remember(initialSpec) { mutableStateOf(initialSpec.osRom) }
    var referencePrice by remember(initialSpec) { mutableStateOf(initialSpec.referencePrice) }
    var simInfo by remember(initialSpec) { mutableStateOf(initialSpec.simInfo) }
    var waterResistance by remember(initialSpec) { mutableStateOf(initialSpec.waterResistance) }
    var cameraRear by remember(initialSpec) { mutableStateOf(initialSpec.cameraRear) }
    var cameraFront by remember(initialSpec) { mutableStateOf(initialSpec.cameraFront) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "比較 $slotNumber のスペック編集",
                style = MaterialTheme.typography.titleLarge,
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("機種名") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = displaySpec,
                onValueChange = { displaySpec = it },
                label = { Text("画面") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = soc,
                onValueChange = { soc = it },
                label = { Text("SoC") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = memoryStorage,
                    onValueChange = { memoryStorage = it },
                    label = { Text("メモリ / 容量") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = battery,
                    onValueChange = { battery = it },
                    label = { Text("電池") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = charging,
                    onValueChange = { charging = it },
                    label = { Text("充電") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = it },
                    label = { Text("重さ") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = felicaSupport,
                    onValueChange = { felicaSupport = it },
                    label = { Text("FeliCa") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = speaker,
                    onValueChange = { speaker = it },
                    label = { Text("スピーカー") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = osRom,
                    onValueChange = { osRom = it },
                    label = { Text("OS / ROM") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = referencePrice,
                    onValueChange = { referencePrice = it },
                    label = { Text("参考価格") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = simInfo,
                    onValueChange = { simInfo = it },
                    label = { Text("SIM / eSIM") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = waterResistance,
                    onValueChange = { waterResistance = it },
                    label = { Text("防水・防塵") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = cameraRear,
                    onValueChange = { cameraRear = it },
                    label = { Text("背面カメラ") },
                    placeholder = { Text("例: 50MP + 8MP") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = cameraFront,
                    onValueChange = { cameraFront = it },
                    label = { Text("前面カメラ") },
                    placeholder = { Text("例: 32MP") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("キャンセル")
                }
                Button(
                    onClick = {
                        onSave(
                            initialSpec.copy(
                                name = name.trim(),
                                displaySpec = displaySpec.trim(),
                                soc = soc.trim(),
                                memoryStorage = memoryStorage.trim(),
                                battery = battery.trim(),
                                charging = charging.trim(),
                                weight = weight.trim(),
                                felicaSupport = felicaSupport.trim(),
                                speaker = speaker.trim(),
                                osRom = osRom.trim(),
                                referencePrice = referencePrice.trim(),
                                simInfo = simInfo.trim(),
                                waterResistance = waterResistance.trim(),
                                cameraRear = cameraRear.trim(),
                                cameraFront = cameraFront.trim(),
                            ),
                        )
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("manual_spec_save_button"),
                ) {
                    Text("反映")
                }
            }
        }
    }
}
