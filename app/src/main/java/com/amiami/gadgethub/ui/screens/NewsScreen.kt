package com.amiami.gadgethub.ui.screens
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.NewsArticleEntity
import com.amiami.gadgethub.data.NewsCategories
import com.amiami.gadgethub.data.RssFeedSource
import com.amiami.gadgethub.ui.components.ExpressiveFilterChip
import com.amiami.gadgethub.ui.components.ExpressivePullToRefreshBox
import com.amiami.gadgethub.ui.components.ExpressiveTopBarIconButton
import com.amiami.gadgethub.ui.components.rememberPredictiveBackModifier
import com.amiami.gadgethub.ui.components.MinimalNewsRow
import com.amiami.gadgethub.ui.components.NewsSummaryBottomSheet
import com.amiami.gadgethub.ui.components.RssSourceManagerSheet
import com.amiami.gadgethub.ui.components.segmentedItemShape
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.util.NewsSearchFilter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NewsScreen(
    allArticles: List<NewsArticleEntity>,
    bookmarkedArticles: List<NewsArticleEntity> = emptyList(),
    bookmarkedUrls: Set<String> = emptySet(),
    rssFeeds: List<RssFeedSource> = emptyList(),
    searchQuery: String,
    selectedCategory: String,
    selectedSource: String?,
    isRefreshingNews: Boolean,
    newsErrorMessage: String?,
    onBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectSource: (String?) -> Unit,
    onResetFilters: () -> Unit,
    onRefreshNews: () -> Unit,
    onToggleBookmark: (NewsArticleEntity) -> Unit = {},
    onToggleRssFeed: (String, Boolean) -> Unit = { _, _ -> },
    onAddRssFeed: (String, String, String) -> Unit = { _, _, _ -> },
    onUpdateRssFeed: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onRemoveRssFeed: (String) -> Unit = {},
    onMoveRssFeed: (String, Boolean) -> Unit = { _, _ -> },
    onResetDefaultRssFeeds: () -> Unit = {},
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberAppHaptics()
    val listState = rememberLazyListState()
    var selectedArticle by remember { mutableStateOf<NewsArticleEntity?>(null) }
    var showBookmarksOnly by remember { mutableStateOf(false) }
    var showRssSourceSheet by remember { mutableStateOf(false) }

    val predictiveBackModifier = rememberPredictiveBackModifier(
        enabled = selectedArticle == null && !showRssSourceSheet,
        onBack = onBack,
    )

    val baseArticles = if (showBookmarksOnly) bookmarkedArticles else allArticles

    val availableSources = remember(baseArticles) {
        NewsSearchFilter.distinctSources(baseArticles)
    }

    val filteredArticles = remember(baseArticles, searchQuery, selectedCategory, selectedSource, showBookmarksOnly) {
        NewsSearchFilter.filterArticles(
            articles = baseArticles,
            query = searchQuery,
            category = if (showBookmarksOnly) NewsCategories.ALL else selectedCategory,
            sourceName = selectedSource,
        )
    }

    val hasActiveFilter = searchQuery.isNotBlank() ||
        selectedCategory != NewsCategories.ALL ||
        selectedSource != null ||
        showBookmarksOnly

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .then(predictiveBackModifier)
            .testTag("news_dedicated_screen"),
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    ExpressiveTopBarIconButton(
                        icon = AppIcons.ArrowBack,
                        contentDescription = "戻る",
                        onClick = onBack,
                        modifier = Modifier.testTag("news_back_button"),
                    )
                },
                title = {
                    Text(
                        text = "ニュース",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    // RSS source manager button immediately to the left of Refresh
                    ExpressiveTopBarIconButton(
                        icon = AppIcons.RssFeed,
                        contentDescription = "RSSソース管理",
                        onClick = { showRssSourceSheet = true },
                        modifier = Modifier.testTag("news_rss_sources_action"),
                    )
                    ExpressiveTopBarIconButton(
                        icon = AppIcons.Refresh,
                        contentDescription = "最新ニュースを取得",
                        onClick = {
                            if (!isRefreshingNews) {
                                onRefreshNews()
                            }
                        },
                        enabled = !isRefreshingNews,
                        modifier = Modifier.testTag("news_refresh_action"),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            ExpressivePullToRefreshBox(
                isRefreshing = isRefreshingNews,
                onRefresh = {
                    onRefreshNews()
                },
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.navigationBars),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Pill search bar
                    item(key = "news_search_bar") {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = AppIcons.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "タイトル・ソースで検索",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = onSearchQueryChange,
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("news_search_input"),
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            haptics.selectionTick()
                                            onSearchQueryChange("")
                                        },
                                        modifier = Modifier.testTag("news_search_clear_button"),
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Close,
                                            contentDescription = "検索ワードをクリア",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Category & Saved filter chips
                    item(key = "news_category_chips") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("news_screen_category_row"),
                        ) {
                            item(key = "news_cat_all") {
                                ExpressiveFilterChip(
                                    selected = !showBookmarksOnly && selectedCategory == NewsCategories.ALL,
                                    onClick = {
                                        showBookmarksOnly = false
                                        onSelectCategory(NewsCategories.ALL)
                                    },
                                    label = NewsCategories.ALL,
                                    modifier = Modifier.testTag("news_screen_cat_${NewsCategories.ALL}"),
                                )
                            }
                            item(key = "news_cat_saved") {
                                val savedLabel = if (bookmarkedArticles.isNotEmpty()) {
                                    "保存済み ${bookmarkedArticles.size}"
                                } else {
                                    "保存済み"
                                }
                                ExpressiveFilterChip(
                                    selected = showBookmarksOnly,
                                    onClick = {
                                        showBookmarksOnly = !showBookmarksOnly
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = AppIcons.Bookmark,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    },
                                    label = savedLabel,
                                    modifier = Modifier.testTag("news_screen_cat_saved"),
                                )
                            }
                            items(
                                items = NewsCategories.allFilters.filter { it != NewsCategories.ALL },
                                key = { it },
                            ) { category ->
                                ExpressiveFilterChip(
                                    selected = !showBookmarksOnly && selectedCategory == category,
                                    onClick = {
                                        showBookmarksOnly = false
                                        onSelectCategory(category)
                                    },
                                    label = category,
                                    modifier = Modifier.testTag("news_screen_cat_$category"),
                                )
                            }
                        }
                    }

                    // Source filter chips (only when 2+ sources exist)
                    if (availableSources.size >= 2) {
                        item(key = "news_source_chips") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.testTag("news_screen_source_row"),
                            ) {
                                item(key = "source_all") {
                                    ExpressiveFilterChip(
                                        selected = selectedSource == null,
                                        onClick = { onSelectSource(null) },
                                        label = "すべてのソース",
                                        modifier = Modifier.testTag("news_source_all"),
                                    )
                                }
                                items(availableSources, key = { it }) { source ->
                                    ExpressiveFilterChip(
                                        selected = selectedSource == source,
                                        onClick = {
                                            onSelectSource(if (selectedSource == source) null else source)
                                        },
                                        label = source,
                                        modifier = Modifier.testTag("news_source_$source"),
                                    )
                                }
                            }
                        }
                    }

                    if (filteredArticles.isEmpty()) {
                        item(key = "news_empty_result") {
                            Surface(
                                shape = MaterialTheme.shapes.extraLarge,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .testTag("news_empty_result_card"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondaryContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (showBookmarksOnly) {
                                                AppIcons.Bookmark
                                            } else {
                                                AppIcons.RssFeed
                                            },
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                    Text(
                                        text = when {
                                            showBookmarksOnly && bookmarkedArticles.isEmpty() ->
                                                "保存済みの記事はまだありません"
                                            hasActiveFilter -> "検索条件に一致する記事がありません"
                                            newsErrorMessage != null -> newsErrorMessage
                                            isRefreshingNews -> "RSSニュースを取得しています…"
                                            else -> "記事がありません"
                                        },
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = when {
                                            showBookmarksOnly && bookmarkedArticles.isEmpty() ->
                                                "気になる記事のブックマークをタップするとここにまとまります"
                                            hasActiveFilter -> "条件をリセットしてすべての記事を表示できます"
                                            else -> "右上のRSSソースから購読サイトを追加・調整できます"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (hasActiveFilter) {
                                            FilledTonalButton(
                                                onClick = {
                                                    haptics.selectionTick()
                                                    showBookmarksOnly = false
                                                    onResetFilters()
                                                },
                                                modifier = Modifier.testTag("news_reset_search_button"),
                                            ) {
                                                Icon(
                                                    imageVector = AppIcons.RestartAlt,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (showBookmarksOnly) "すべての記事を見る" else "条件をリセット")
                                            }
                                        } else if (!isRefreshingNews) {
                                            FilledTonalButton(
                                                onClick = {
                                                    haptics.selectionTick()
                                                    onRefreshNews()
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = AppIcons.Refresh,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text("再試行")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    haptics.selectionTick()
                                                    showRssSourceSheet = true
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = AppIcons.RssFeed,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text("RSS設定")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        item(key = "news_result_count", contentType = "result_count") {
                            val enabledFeeds = rssFeeds.count { it.enabled }
                            Text(
                                text = if (showBookmarksOnly) {
                                    "保存済み ${filteredArticles.size}件"
                                } else if (rssFeeds.isNotEmpty()) {
                                    "${filteredArticles.size}件の記事 · 有効ソース ${enabledFeeds}/${rssFeeds.size}"
                                } else {
                                    "${filteredArticles.size}件の記事"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }

                        itemsIndexed(
                            items = filteredArticles,
                            key = { _, article -> "${if (showBookmarksOnly) "bm_" else "rss_"}${article.sourceUrl}_${article.id}" },
                            contentType = { _, _ -> "news_article_row" },
                        ) { index, article ->
                            Surface(
                                shape = segmentedItemShape(index, filteredArticles.size),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .animateItem(),
                            ) {
                                MinimalNewsRow(
                                    article = article,
                                    isBookmarked = article.sourceUrl in bookmarkedUrls,
                                    onToggleBookmark = { onToggleBookmark(article) },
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

    if (showRssSourceSheet) {
        RssSourceManagerSheet(
            feeds = rssFeeds,
            onToggleFeed = onToggleRssFeed,
            onAddFeed = onAddRssFeed,
            onUpdateFeed = onUpdateRssFeed,
            onRemoveFeed = onRemoveRssFeed,
            onMoveFeed = onMoveRssFeed,
            onResetDefaultFeeds = onResetDefaultRssFeeds,
            onDismiss = { showRssSourceSheet = false },
        )
    }

    selectedArticle?.let { article ->
        NewsSummaryBottomSheet(
            article = article,
            isBookmarked = article.sourceUrl in bookmarkedUrls,
            onToggleBookmark = { onToggleBookmark(article) },
            onDismiss = { selectedArticle = null },
            onNotifyMessage = onNotifyMessage,
        )
    }
}
