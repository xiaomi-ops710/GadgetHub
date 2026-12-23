package com.amiami.gadgethub.ui.screens
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.DeviceCompanionLinkEntity
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.OwnershipHistoryEntity
import com.amiami.gadgethub.data.OwnershipHistoryFormatter
import com.amiami.gadgethub.ui.components.CompanionStatusPill
import com.amiami.gadgethub.ui.components.DeviceArtwork
import com.amiami.gadgethub.ui.components.ExpressiveSectionLabel
import com.amiami.gadgethub.ui.components.segmentedItemShape
import com.amiami.gadgethub.ui.components.ExpressiveTopBarIconButton
import com.amiami.gadgethub.ui.components.rememberPredictiveBackModifier
import com.amiami.gadgethub.ui.components.rememberAnimatedIntCount
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.util.CompanionRankingItem
import com.amiami.gadgethub.util.DevicePerformanceProfile
import com.amiami.gadgethub.util.EffectiveCostCalculator
import com.amiami.gadgethub.util.FrequentBluetoothDeviceStat
import com.amiami.gadgethub.util.GadgetStatisticsCalculator
import com.amiami.gadgethub.util.GadgetStatisticsSnapshot
import com.amiami.gadgethub.util.StatShareSlice
import com.amiami.gadgethub.util.YearlyFinanceStat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
)
@Composable
fun StatisticsScreen(
    devices: List<DeviceEntity>,
    historyEntries: List<OwnershipHistoryEntity>,
    companionLinksByDeviceId: Map<Long, DeviceCompanionLinkEntity> = emptyMap(),
    expressiveMotionEnabled: Boolean,
    bottomContentPadding: Dp = 36.dp,
    onBack: () -> Unit,
    onDeviceClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val predictiveBackModifier = rememberPredictiveBackModifier(onBack = onBack)
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val systemAnimDisabled = remember(context) { DevicePerformanceProfile.isSystemAnimatorDisabled(context) }
    val animateCharts = expressiveMotionEnabled && !systemAnimDisabled

    var snapshot by remember { mutableStateOf<GadgetStatisticsSnapshot?>(null) }
    var chartRevealStarted by remember { mutableStateOf(false) }

    LaunchedEffect(devices, historyEntries, companionLinksByDeviceId) {
        snapshot = withContext(Dispatchers.Default) {
            GadgetStatisticsCalculator.computeStatistics(
                devices = devices,
                history = historyEntries,
                companionLinks = companionLinksByDeviceId,
            )
        }
        chartRevealStarted = true
    }

    val chartProgress by animateFloatAsState(
        targetValue = if (chartRevealStarted) 1f else 0f,
        animationSpec = if (animateCharts) {
            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)
        } else {
            tween(durationMillis = 0)
        },
        label = "stats_chart_reveal",
    )

    val chartColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.primary.copy(alpha = 0.62f),
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f),
        MaterialTheme.colorScheme.outline,
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .then(predictiveBackModifier)
            .testTag("statistics_screen"),
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    ExpressiveTopBarIconButton(
                        icon = AppIcons.ArrowBack,
                        contentDescription = "戻る",
                        onClick = onBack,
                        modifier = Modifier.testTag("statistics_back_button"),
                    )
                },
                title = {
                    Column {
                        Text(
                            text = "統計ダッシュボード",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "マイガジェットの傾向とコスト分析",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        val data = snapshot
        if (data == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularWavyProgressIndicator(modifier = Modifier.size(44.dp))
            }
            return@Scaffold
        }

        if (data.totalDeviceCount == 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = AppIcons.Devices,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(42.dp),
                        )
                        Text(
                            text = "まだ統計データがありません",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "端末や購入金額・購入日を登録すると、メーカー比率・SoC構成・年別コスト推移・相棒ランキングを自動で可視化します。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomContentPadding + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Summary Hero Card
            item(key = "stats_summary_hero") {
                StatsSummaryHeroCard(data = data)
            }

            // 2. Manufacturer Ratio (Donut Chart + Interactive Legend)
            if (data.manufacturerShares.isNotEmpty()) {
                item(key = "stats_manufacturer_donut") {
                    ManufacturerDonutCard(
                        slices = data.manufacturerShares,
                        colors = chartColors,
                        revealProgress = chartProgress,
                    )
                }
            }

            // 3. Processor Share (Mobile SoC / PC CPU Segmented Toggle)
            if (data.socShares.isNotEmpty() || data.pcCpuShares.isNotEmpty()) {
                item(key = "stats_soc_bars") {
                    ProcessorBreakdownCard(
                        mobileSocShares = data.socShares,
                        mobileSocCount = data.mobileSocDeviceCount,
                        pcCpuShares = data.pcCpuShares,
                        pcCpuCount = data.pcCpuDeviceCount,
                        nonProcessorExcludedCount = data.nonProcessorDeviceCount,
                        colors = chartColors,
                        revealProgress = chartProgress,
                    )
                }
            }

            // 4. Yearly Purchase / Recovery / Net Spend Grouped Bar Chart
            item(key = "stats_yearly_finance") {
                YearlyFinanceCard(
                    yearly = data.yearlyFinance,
                    revealProgress = chartProgress,
                )
            }

            // 5. Category Breakdown
            if (data.categoryShares.isNotEmpty()) {
                item(key = "stats_category_breakdown") {
                    CategoryBreakdownCard(
                        slices = data.categoryShares,
                        revealProgress = chartProgress,
                    )
                }
            }

            // 6. Frequent Bluetooth Earphones / Smartwatches (only when >= 1 linked device has connectionCount > 0)
            if (data.frequentBluetoothDevices.isNotEmpty()) {
                item(key = "stats_frequent_bluetooth") {
                    FrequentBluetoothDevicesSection(
                        items = data.frequentBluetoothDevices,
                        onDeviceClick = { id ->
                            haptics.selectionTick()
                            onDeviceClick(id)
                        },
                    )
                }
            }

            // 7. Longest Used Companion Ranking
            item(key = "stats_companion_ranking") {
                LongestCompanionRankingSection(
                    items = data.longestCompanions,
                    onDeviceClick = { id ->
                        haptics.selectionTick()
                        onDeviceClick(id)
                    },
                )
            }
        }
    }
}

@Composable
private fun StatsSummaryHeroCard(data: GadgetStatisticsSnapshot) {
    val animatedTotal = rememberAnimatedIntCount(targetValue = data.totalDeviceCount)
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_summary_hero_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Text(
                        text = "マイガジェット総計",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$animatedTotal",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "台",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatCountPill("所持 ${data.ownedCount}", highlight = true)
                    if (data.pastCount > 0) StatCountPill("過去 ${data.pastCount}", highlight = false)
                    if (data.wishlistCount > 0) StatCountPill("候補 ${data.wishlistCount}", highlight = false)
                }
            }

            // 2x2 Expressive Metric Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricSubTile(
                    title = "累計購入額",
                    value = data.totalPurchaseYen?.let { EffectiveCostCalculator.formatYen(it) } ?: "未登録",
                    caption = if (data.pricedDeviceCount > 0) "${data.pricedDeviceCount}台集計" else "購入額を入力で集計",
                    modifier = Modifier.weight(1f),
                )
                MetricSubTile(
                    title = "売却・下取り回収",
                    value = data.totalRecoveryYen?.let { EffectiveCostCalculator.formatYen(it) } ?: "未登録",
                    caption = data.recoveryRatePercent?.let { "回収率 ${it}%" } ?: "回収額なし",
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricSubTile(
                    title = "実質出費",
                    value = data.netSpendYen?.let { EffectiveCostCalculator.formatYen(it) } ?: "未登録",
                    caption = "購入額 − 回収額",
                    accent = data.netSpendYen != null,
                    modifier = Modifier.weight(1f),
                )
                MetricSubTile(
                    title = "平均使用期間",
                    value = data.averageUsageMonths?.let { OwnershipHistoryFormatter.formatDurationJapanese(it) } ?: "未登録",
                    caption = if (data.usageSampleCount > 0) "${data.usageSampleCount}台集計" else "購入日を入力で集計",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StatCountPill(text: String, highlight: Boolean) {
    Surface(
        shape = CircleShape,
        color = if (highlight) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (highlight) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun MetricSubTile(
    title: String,
    value: String,
    caption: String,
    accent: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (accent) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = if (accent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ManufacturerDonutCard(
    slices: List<StatShareSlice>,
    colors: List<Color>,
    revealProgress: Float,
) {
    val haptics = rememberAppHaptics()
    var selectedIndex by remember(slices) { mutableIntStateOf(0) }
    val activeSlice = slices.getOrNull(selectedIndex) ?: slices.first()

    Column {
        ExpressiveSectionLabel("メーカー別比率")
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stats_manufacturer_card"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(
                    modifier = Modifier.size(144.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(slices) {
                                detectTapGestures { offset ->
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val dx = offset.x - cx
                                    val dy = offset.y - cy
                                    val dist = hypot(dx, dy)
                                    val outerR = minOf(cx, cy)
                                    if (dist in (outerR * 0.35f)..outerR) {
                                        var angleDeg = (atan2(dy, dx) * 180.0 / PI).toFloat() + 90f
                                        if (angleDeg < 0f) angleDeg += 360f
                                        var cursor = 0f
                                        slices.forEachIndexed { idx, s ->
                                            val sweep = s.ratio * 360f
                                            if (angleDeg >= cursor && angleDeg <= cursor + sweep) {
                                                haptics.selectionTick()
                                                selectedIndex = idx
                                                return@detectTapGestures
                                            }
                                            cursor += sweep
                                        }
                                    }
                                }
                            },
                    ) {
                        val strokeW = 24.dp.toPx()
                        val inset = strokeW / 2f + 4.dp.toPx()
                        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                        val topLeft = Offset(inset, inset)
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW),
                        )

                        var startAngle = -90f
                        slices.forEachIndexed { idx, slice ->
                            val sweep = (slice.ratio * 360f * revealProgress).coerceAtLeast(2f)
                            val isSelected = idx == selectedIndex
                            val drawStroke = if (isSelected) strokeW * 1.18f else strokeW
                            drawArc(
                                color = colors[idx % colors.size],
                                startAngle = startAngle,
                                sweepAngle = (sweep - if (slices.size > 1) 2.5f else 0f).coerceAtLeast(1.5f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = drawStroke, cap = StrokeCap.Butt),
                            )
                            startAngle += sweep
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = activeSlice.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${(activeSlice.ratio * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "${activeSlice.count}台",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    slices.forEachIndexed { idx, slice ->
                        val isSelected = idx == selectedIndex
                        Surface(
                            onClick = {
                                haptics.selectionTick()
                                selectedIndex = idx
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                Color.Transparent
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(colors[idx % colors.size]),
                                )
                                Text(
                                    text = slice.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${slice.count}台 (${(slice.ratio * 100f).roundToInt()}%)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProcessorBreakdownCard(
    mobileSocShares: List<StatShareSlice>,
    mobileSocCount: Int,
    pcCpuShares: List<StatShareSlice>,
    pcCpuCount: Int,
    nonProcessorExcludedCount: Int,
    colors: List<Color>,
    revealProgress: Float,
) {
    val haptics = rememberAppHaptics()
    var selectedTab by remember(mobileSocShares.isEmpty(), pcCpuShares.isEmpty()) {
        mutableIntStateOf(if (mobileSocShares.isEmpty() && pcCpuShares.isNotEmpty()) 1 else 0)
    }
    val activeSlices = if (selectedTab == 0) mobileSocShares else pcCpuShares
    val tabs = listOf(
        "モバイル SoC (${mobileSocCount})" to "stats_processor_tab_mobile",
        "PC CPU (${pcCpuCount})" to "stats_processor_tab_pc",
    )

    Column {
        ExpressiveSectionLabel("プロセッサ別比率")
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stats_soc_card"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    tabs.forEachIndexed { idx, (label, tag) ->
                        SegmentedButton(
                            selected = selectedTab == idx,
                            onClick = {
                                if (selectedTab != idx) {
                                    haptics.selectionTick()
                                    selectedTab = idx
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            modifier = Modifier.testTag(tag),
                        ) {
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (activeSlices.isEmpty()) {
                    Text(
                        text = if (selectedTab == 0) {
                            "スマホ・タブレットがまだ登録されていません"
                        } else {
                            "パソコンがまだ登録されていません"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    activeSlices.forEachIndexed { idx, slice ->
                        val barColor = colors[idx % colors.size]
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = slice.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${slice.count}台 · ${(slice.ratio * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(trackColor),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((slice.ratio * revealProgress).coerceIn(0.03f, 1f))
                                        .height(10.dp)
                                        .clip(CircleShape)
                                        .background(barColor),
                                )
                            }
                        }
                    }
                }

                if (nonProcessorExcludedCount > 0) {
                    Text(
                        text = "イヤホン・スマートウォッチ（${nonProcessorExcludedCount}台）は集計対象外です",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("stats_soc_excluded_note"),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun YearlyFinanceCard(
    yearly: List<YearlyFinanceStat>,
    revealProgress: Float,
) {
    val haptics = rememberAppHaptics()
    Column {
        ExpressiveSectionLabel("年別の購入額・回収額・実質出費")
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stats_yearly_finance_card"),
        ) {
            if (yearly.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "年別グラフのデータがまだありません",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "端末の「購入日」と「購入額」を登録すると、年ごとの購入額・売却回収額・実質出費を棒グラフで比較できます。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                return@Surface
            }

            var selectedIdx by remember(yearly) { mutableIntStateOf(yearly.lastIndex) }
            val active = yearly.getOrElse(selectedIdx) { yearly.last() }
            val maxAmount = remember(yearly) {
                yearly.maxOf { max(it.purchaseTotalYen, max(it.recoveryTotalYen, max(it.netSpendYen, 1))) }
            }

            val purchaseColor = MaterialTheme.colorScheme.primary
            val recoveryColor = MaterialTheme.colorScheme.tertiary
            val netColor = MaterialTheme.colorScheme.secondary
            val gridLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Legend
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    ChartLegendDot("購入額", purchaseColor)
                    ChartLegendDot("回収額", recoveryColor)
                    ChartLegendDot("実質出費", netColor)
                }

                // Pure Compose Canvas Grouped Bar Chart
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp),
                ) {
                    val chartBottom = size.height - 8.dp.toPx()
                    val chartTop = 8.dp.toPx()
                    val chartH = (chartBottom - chartTop).coerceAtLeast(24f)

                    // Subtle horizontal gridlines
                    for (step in 0..2) {
                        val y = chartTop + chartH * (step / 2f)
                        drawLine(
                            color = gridLineColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }

                    val groupW = size.width / yearly.size.coerceAtLeast(1)
                    val barW = (groupW * 0.22f).coerceIn(8.dp.toPx(), 20.dp.toPx())
                    val barGap = 4.dp.toPx()
                    val totalBarsW = barW * 3f + barGap * 2f

                    yearly.forEachIndexed { idx, stat ->
                        val groupStart = idx * groupW + (groupW - totalBarsW) / 2f
                        val alpha = if (idx == selectedIdx) 1f else 0.55f
                        val values = listOf(
                            stat.purchaseTotalYen.coerceAtLeast(0) to purchaseColor.copy(alpha = alpha),
                            stat.recoveryTotalYen.coerceAtLeast(0) to recoveryColor.copy(alpha = alpha),
                            stat.netSpendYen.coerceAtLeast(0) to netColor.copy(alpha = alpha),
                        )
                        values.forEachIndexed { barIdx, (amount, color) ->
                            val ratio = (amount.toFloat() / maxAmount.toFloat()).coerceIn(0f, 1f) * revealProgress
                            val barH = (chartH * ratio).coerceAtLeast(if (amount > 0) 4.dp.toPx() else 0f)
                            if (barH > 0f) {
                                val x = groupStart + barIdx * (barW + barGap)
                                drawRoundRect(
                                    color = color,
                                    topLeft = Offset(x, chartBottom - barH),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                                )
                            }
                        }
                    }
                }

                // Year selector pills
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    yearly.forEachIndexed { idx, stat ->
                        FilterChip(
                            selected = idx == selectedIdx,
                            onClick = {
                                haptics.selectionTick()
                                selectedIdx = idx
                            },
                            label = { Text("${stat.year}年") },
                            modifier = Modifier.testTag("stats_year_chip_${stat.year}"),
                        )
                    }
                }

                // Selected Year Breakdown Banner
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${active.year}年の内訳（${active.deviceCount}台）",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("購入額", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    EffectiveCostCalculator.formatYen(active.purchaseTotalYen),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Column {
                                Text("回収額", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    EffectiveCostCalculator.formatYen(active.recoveryTotalYen),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Column {
                                Text("実質出費", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    EffectiveCostCalculator.formatYen(active.netSpendYen),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CategoryBreakdownCard(
    slices: List<StatShareSlice>,
    revealProgress: Float,
) {
    Column {
        ExpressiveSectionLabel("カテゴリ別内訳")
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stats_category_card"),
        ) {
            val rows = if (slices.size > 3) slices.chunked(2) else listOf(slices)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rows.forEach { rowSlices ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowSlices.forEach { slice ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = slice.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${slice.count}台",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum",
                                        ),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth((slice.ratio * revealProgress).coerceIn(0.05f, 1f))
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                        )
                                    }
                                }
                            }
                        }
                        if (slices.size > 3 && rowSlices.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LongestCompanionRankingSection(
    items: List<CompanionRankingItem>,
    onDeviceClick: (Long) -> Unit,
) {
    Column {
        ExpressiveSectionLabel("いちばん長く使った相棒ランキング")
        if (items.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "購入日または使用月数が登録された端末があるとランキングを表示します。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(18.dp),
                )
            }
            return
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items.forEachIndexed { idx, item ->
                val isTop = idx == 0
                Surface(
                    shape = segmentedItemShape(idx, items.size, outerRadius = 24.dp, innerRadius = 4.dp),
                    color = if (isTop) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = if (isTop) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDeviceClick(item.device.id) }
                        .testTag("stats_companion_rank_${idx + 1}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isTop) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier.size(30.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isTop) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }

                        DeviceArtwork(
                            imagePath = item.device.imagePath,
                            category = item.device.categoryEnum,
                            colorHex = item.device.colorHex,
                            contentDescription = item.device.name,
                            containerWidth = 44.dp,
                            containerHeight = 48.dp,
                            silhouetteHeight = 30.dp,
                            imagePadding = 4.dp,
                            shape = RoundedCornerShape(12.dp),
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.device.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${item.device.statusEnum.label} · ${item.durationLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = "${item.usageMonths}か月",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FrequentBluetoothDevicesSection(
    items: List<FrequentBluetoothDeviceStat>,
    onDeviceClick: (Long) -> Unit,
) {
    Column(modifier = Modifier.testTag("stats_frequent_bluetooth_section")) {
        ExpressiveSectionLabel("よく使うイヤホン・ウォッチ（接続回数）")
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items.forEachIndexed { idx, item ->
                Surface(
                    shape = segmentedItemShape(idx, items.size, outerRadius = 24.dp, innerRadius = 4.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDeviceClick(item.device.id) }
                        .testTag("stats_bluetooth_rank_${idx + 1}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DeviceArtwork(
                            imagePath = item.device.imagePath,
                            category = item.device.categoryEnum,
                            colorHex = item.device.colorHex,
                            contentDescription = item.device.name,
                            containerWidth = 42.dp,
                            containerHeight = 46.dp,
                            silhouetteHeight = 28.dp,
                            imagePadding = 4.dp,
                            shape = RoundedCornerShape(12.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = item.device.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            CompanionStatusPill(link = item.link)
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "${item.link.connectionCount}回",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

