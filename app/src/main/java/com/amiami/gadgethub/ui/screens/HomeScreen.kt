package com.amiami.gadgethub.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amiami.gadgethub.data.AppSettings
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.NewsArticleEntity
import com.amiami.gadgethub.data.NewsCategories
import com.amiami.gadgethub.ui.components.DeviceArtwork
import com.amiami.gadgethub.ui.components.ExpressiveFilterChip
import com.amiami.gadgethub.ui.components.FloatingNavScrollBottomClearance
import com.amiami.gadgethub.ui.components.MinimalNewsRow
import com.amiami.gadgethub.ui.components.NewsSummaryBottomSheet
import com.amiami.gadgethub.ui.components.SectionHeader
import com.amiami.gadgethub.ui.components.SettingsGearActionButton
import com.amiami.gadgethub.ui.components.expressivePressScale
import com.amiami.gadgethub.ui.components.segmentedItemShape
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.util.CompareAnalyzer
import com.amiami.gadgethub.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    ownedDevices: List<DeviceEntity>,
    newsArticles: List<NewsArticleEntity>,
    selectedNewsCategory: String,
    isRefreshingNews: Boolean,
    newsErrorMessage: String?,
    settings: AppSettings,
    bottomContentPadding: Dp = FloatingNavScrollBottomClearance,
    onDeviceClick: (DeviceEntity) -> Unit,
    onViewAllDevicesClick: () -> Unit,
    onAddDeviceClick: () -> Unit = onViewAllDevicesClick,
    onOpenAiChat: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenStatistics: () -> Unit = {},
    onOpenNews: () -> Unit = {},
    onOpenCompare: () -> Unit = {},
    onSelectNewsCategory: (String) -> Unit,
    onRefreshNews: () -> Unit,
    bookmarkedNewsUrls: Set<String> = emptySet(),
    onToggleNewsBookmark: (NewsArticleEntity) -> Unit = {},
    onOpenReturnDateEditor: () -> Unit,
    onOpenSettings: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val pullToRefreshState = rememberPullToRefreshState()
    var selectedArticle by remember { mutableStateOf<NewsArticleEntity?>(null) }
    val motionScheme = MaterialTheme.motionScheme
    val haptics = rememberAppHaptics()

    val daysRemaining = remember(settings.returnTargetDateIso) {
        DateUtils.daysUntilIsoDate(settings.returnTargetDateIso)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text(
                        text = "ガジェットハブ",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            haptics.selectionTick()
                            onOpenStatistics()
                        },
                        modifier = Modifier.testTag("home_statistics_action"),
                    ) {
                        Icon(
                            imageVector = AppIcons.BarChart,
                            contentDescription = "ガジェット統計",
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    if (settings.showReturnCountdown) {
                        IconButton(
                            onClick = {
                                haptics.selectionTick()
                                onOpenReturnDateEditor()
                            },
                            modifier = Modifier.testTag("home_return_date_action"),
                        ) {
                            Icon(
                                imageVector = AppIcons.Today,
                                contentDescription = "返却予定日を変更",
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    SettingsGearActionButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_action"),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = isRefreshingNews,
            onRefresh = {
                haptics.selectionTick()
                onRefreshNews()
            },
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullToRefreshState,
                    isRefreshing = isRefreshingNews,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = bottomContentPadding + 24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
            // 1. Minimal Return Countdown Hero Card (shown only when showReturnCountdown is ON)
            if (settings.showReturnCountdown) {
                item(key = "countdown_card", contentType = "countdown_card") {
                    ReturnCountdownHeroCard(
                        targetLabel = settings.returnTargetLabel,
                        targetDateIso = settings.returnTargetDateIso,
                        daysRemaining = daysRemaining,
                        onClick = {
                            haptics.selectionTick()
                            onOpenReturnDateEditor()
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            // 1.5 Pixel-style quick circular action buttons (4 when AI ON, 3 evenly centered when AI OFF)
            item(key = "quick_circle_actions", contentType = "quick_circle_actions") {
                HomeQuickCircleActionsRow(
                    aiEnabled = settings.aiEnabled,
                    onOpenAiChat = {
                        haptics.selectionTick()
                        onOpenAiChat()
                    },
                    onOpenHistory = {
                        haptics.selectionTick()
                        onOpenHistory()
                    },
                    onOpenNews = {
                        haptics.selectionTick()
                        onOpenNews()
                    },
                    onOpenCompare = {
                        haptics.selectionTick()
                        onOpenCompare()
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            // 2. My Devices clean horizontal carousel
            item(key = "owned_carousel_section", contentType = "owned_carousel") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "マイデバイス",
                        actionLabel = "すべて見る",
                        onActionClick = onViewAllDevicesClick,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    if (ownedDevices.isEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("home_empty_devices_card"),
                            shape = MaterialTheme.shapes.extraLarge,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = "端末がまだ登録されていません",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "持っている端末やほしい端末を追加できます",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        haptics.selectionTick()
                                        onAddDeviceClick()
                                    },
                                    modifier = Modifier.testTag("home_add_device_button"),
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("端末を追加")
                                }
                            }
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.testTag("home_quick_device_row"),
                        ) {
                            items(ownedDevices, key = { it.id }, contentType = { "device_card" }) { device ->
                                MinimalQuickDeviceCard(
                                    device = device,
                                    onClick = { onDeviceClick(device) },
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = motionScheme.defaultEffectsSpec(),
                                        placementSpec = motionScheme.defaultSpatialSpec(),
                                        fadeOutSpec = motionScheme.fastEffectsSpec(),
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            // 3. News section with smooth expressive category AnimatedContent + link to dedicated News screen
            item(key = "news_section", contentType = "news_section") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "ニュース",
                        actionLabel = "すべて見る",
                        onActionClick = {
                            haptics.selectionTick()
                            onOpenNews()
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("home_news_filter_row"),
                    ) {
                        items(NewsCategories.allFilters, key = { it }, contentType = { "news_filter" }) { category ->
                            ExpressiveFilterChip(
                                selected = selectedNewsCategory == category,
                                onClick = { onSelectNewsCategory(category) },
                                label = category,
                                modifier = Modifier.testTag("news_filter_$category"),
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = selectedNewsCategory to newsArticles,
                        contentKey = { it.first },
                        transitionSpec = {
                            (fadeIn(motionScheme.defaultEffectsSpec()) +
                                slideInVertically(motionScheme.defaultSpatialSpec()) { it / 10 })
                                .togetherWith(fadeOut(motionScheme.fastEffectsSpec()))
                        },
                        label = "home_news_category_transition",
                    ) { (_, articles) ->
                        if (articles.isEmpty()) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                shape = segmentedItemShape(0, 1),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = newsErrorMessage ?: if (isRefreshingNews) {
                                            "RSSニュースを取得しています…"
                                        } else {
                                            "該当する記事はありません"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (!isRefreshingNews) {
                                        FilledTonalButton(
                                            onClick = {
                                                haptics.selectionTick()
                                                onRefreshNews()
                                            },
                                            modifier = Modifier.testTag("home_news_retry_button"),
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("再試行")
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                articles.forEachIndexed { index, article ->
                                    Surface(
                                        shape = segmentedItemShape(index, articles.size),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        MinimalNewsRow(
                                            article = article,
                                            isBookmarked = article.sourceUrl in bookmarkedNewsUrls,
                                            onToggleBookmark = { onToggleNewsBookmark(article) },
                                            onClick = {
                                                haptics.selectionTick()
                                                selectedArticle = article
                                            },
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

    selectedArticle?.let { article ->
        NewsSummaryBottomSheet(
            article = article,
            isBookmarked = article.sourceUrl in bookmarkedNewsUrls,
            onToggleBookmark = { onToggleNewsBookmark(article) },
            onDismiss = { selectedArticle = null },
            onNotifyMessage = onNotifyMessage,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReturnCountdownHeroCard(
    targetLabel: String,
    targetDateIso: String,
    daysRemaining: Long?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isUnset = daysRemaining == null
    val cleanTitle = remember(targetLabel, isUnset) {
        if (isUnset) {
            "返却予定"
        } else {
            targetLabel
                .replace("返却目標", "返却まで")
                .ifBlank { "返却まで" }
        }
    }
    val formattedSlashDate = remember(targetDateIso, isUnset) {
        if (isUnset) {
            "タップして目標日を設定"
        } else {
            targetDateIso.replace("-", "/")
        }
    }
    val targetProgress = remember(daysRemaining) {
        val rem = daysRemaining ?: return@remember 0f
        val cycleDays = 730f
        ((cycleDays - rem.coerceIn(0L, 730L)) / cycleDays).coerceIn(0.06f, 1f)
    }

    // Smooth entrance strictly for the wavy progress bar (never animate the day count integer)
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    val animatedProgress by animateFloatAsState(
        targetValue = if (revealed) targetProgress else 0f,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "countdown_progress_spring",
    )
    val interactionSource = remember { MutableInteractionSource() }

    if (isUnset) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = modifier
                .fillMaxWidth()
                .expressivePressScale(interactionSource, pressedScale = 0.98f)
                .testTag("home_countdown_card"),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.EditCalendar,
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
                        text = "返却予定日を設定",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "タップして対象端末と目標日を設定",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = AppIcons.ChevronRight,
                    contentDescription = "返却予定日を設定",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        return
    }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .expressivePressScale(interactionSource, pressedScale = 0.98f)
            .testTag("home_countdown_card"),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = cleanTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = AppIcons.EditCalendar,
                    contentDescription = "返却日を設定",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val primaryReadout = when {
                    daysRemaining > 0L -> "${daysRemaining}日"
                    daysRemaining == 0L -> "本日"
                    else -> "${-daysRemaining}日超過"
                }
                Text(
                    text = primaryReadout,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = formattedSlashDate,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }

            LinearWavyProgressIndicator(
                progress = { animatedProgress.coerceIn(0f, 1f) },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun MinimalQuickDeviceCard(
    device: DeviceEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val summaryLine = remember(device) {
        val os = device.osRom.takeIf { it.isNotBlank() }
        val storage = CompareAnalyzer.stripVerificationSuffix(device.memoryStorage)
            .takeIf { it.isNotBlank() && it != "未確認" }
        listOfNotNull(os, storage).joinToString(" · ").ifBlank { device.categoryEnum.label }
    }
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .width(176.dp)
            .expressivePressScale(interactionSource, pressedScale = 0.96f)
            .testTag("home_quick_device_${device.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DeviceArtwork(
                imagePath = device.imagePath,
                category = device.categoryEnum,
                colorHex = device.colorHex,
                contentDescription = device.name,
                containerWidth = 54.dp,
                containerHeight = 54.dp,
                silhouetteHeight = 36.dp,
                imagePadding = 6.dp,
                shape = RoundedCornerShape(16.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 18.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = summaryLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private data class HomeQuickCircleAction(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
private fun HomeQuickCircleActionsRow(
    aiEnabled: Boolean,
    onOpenAiChat: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenNews: () -> Unit,
    onOpenCompare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actions = buildList {
        if (aiEnabled) {
            add(
                HomeQuickCircleAction(
                    key = "ai_chat",
                    label = "AIに質問",
                    icon = AppIcons.GeminiSparkle,
                    onClick = onOpenAiChat,
                ),
            )
        }
        add(
            HomeQuickCircleAction(
                key = "history",
                label = "持ち物履歴",
                icon = AppIcons.History,
                onClick = onOpenHistory,
            ),
        )
        add(
            HomeQuickCircleAction(
                key = "news",
                label = "ニュース",
                icon = AppIcons.Newspaper,
                onClick = onOpenNews,
            ),
        )
        add(
            HomeQuickCircleAction(
                key = "compare",
                label = "比較",
                icon = AppIcons.CompareArrows,
                onClick = onOpenCompare,
            ),
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_quick_circle_actions"),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Top,
    ) {
        actions.forEach { action ->
            val interactionSource = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = action.onClick,
                    interactionSource = interactionSource,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .size(54.dp)
                        .expressivePressScale(interactionSource, pressedScale = 0.92f)
                        .testTag("home_quick_action_${action.key}"),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = action.label,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
