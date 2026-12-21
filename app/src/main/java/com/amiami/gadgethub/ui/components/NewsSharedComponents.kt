package com.amiami.gadgethub.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amiami.gadgethub.data.NewsArticleEntity
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.util.ExternalUrlGuard
import com.amiami.gadgethub.util.NewsSearchFilter
import com.amiami.gadgethub.util.rememberNewsImageBitmap

@Composable
fun MinimalNewsRow(
    article: NewsArticleEntity,
    onClick: () -> Unit,
    isBookmarked: Boolean = false,
    onToggleBookmark: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberAppHaptics()
    val cleanSource = remember(article.sourceName) {
        NewsSearchFilter.cleanSourceName(article.sourceName)
    }
    val shortDate = remember(article.publishedAt) {
        NewsSearchFilter.formatShortMonthDay(article.publishedAt)
    }
    val thumbBitmap = rememberNewsImageBitmap(article.imageUrl)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                start = 16.dp,
                end = if (onToggleBookmark != null) 4.dp else 16.dp,
                top = 14.dp,
                bottom = 14.dp,
            )
            .testTag("news_article_card_${article.id}"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = article.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 20.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${article.category} · $shortDate · $cleanSource",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (thumbBitmap != null) {
            Image(
                bitmap = thumbBitmap,
                contentDescription = article.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 80.dp, height = 60.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
        }
        if (onToggleBookmark != null) {
            IconButton(
                onClick = {
                    haptics.selectionTick()
                    onToggleBookmark()
                },
                modifier = Modifier.testTag("news_bookmark_toggle_${article.id}"),
            ) {
                Icon(
                    imageVector = if (isBookmarked) AppIcons.Bookmark else AppIcons.BookmarkAdd,
                    contentDescription = if (isBookmarked) "保存済みから外す" else "あとで読むに保存",
                    tint = if (isBookmarked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                    },
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewsSummaryBottomSheet(
    article: NewsArticleEntity,
    onDismiss: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    isBookmarked: Boolean = false,
    onToggleBookmark: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val cleanSource = remember(article.sourceName) {
        NewsSearchFilter.cleanSourceName(article.sourceName)
    }
    val bannerBitmap = rememberNewsImageBitmap(article.imageUrl)
    var fontSizeStep by remember(article.id) { mutableIntStateOf(0) }
    var showInAppWebView by remember(article.id) { mutableStateOf(false) }

    val summaryFontSize = when (fontSizeStep) {
        1 -> 18.sp
        2 -> 14.sp
        else -> 16.sp
    }
    val summaryLineHeight = when (fontSizeStep) {
        1 -> 28.sp
        2 -> 22.sp
        else -> 25.sp
    }
    val hasValidSourceUrl = remember(article.sourceUrl) {
        ExternalUrlGuard.validatePublicHttpUrl(article.sourceUrl).isSuccess
    }

    if (showInAppWebView && hasValidSourceUrl) {
        NewsInAppWebViewDialog(
            article = article,
            onSwitchToReader = {
                haptics.selectionTick()
                showInAppWebView = false
            },
            onDismiss = onDismiss,
            onNotifyMessage = onNotifyMessage,
        )
        return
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
                .padding(horizontal = 22.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (hasValidSourceUrl) {
                ExpressiveConnectedButtonGroup(
                    options = listOf(false, true),
                    selectedOption = showInAppWebView,
                    labelProvider = { isWeb -> if (isWeb) "Webページ表示" else "リーダー表示" },
                    onSelect = { isWeb ->
                        if (isWeb) {
                            showInAppWebView = true
                        }
                    },
                    compact = true,
                    optionTestTag = { isWeb ->
                        if (isWeb) "news_mode_webview_tab" else "news_mode_reader_tab"
                    },
                )
            }

            if (bannerBitmap != null) {
                Image(
                    bitmap = bannerBitmap,
                    contentDescription = article.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(18.dp)),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${article.category} · ${article.publishedAt.replace("-", "/")}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ExpressiveTopBarIconButton(
                        icon = AppIcons.TextFields,
                        contentDescription = "文字サイズを切り替え",
                        onClick = { fontSizeStep = (fontSizeStep + 1) % 3 },
                        contentColor = if (fontSizeStep == 0) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        visualSize = 36.dp,
                        iconSize = 18.dp,
                        modifier = Modifier.testTag("news_sheet_text_size_button"),
                    )
                    ExpressiveTopBarIconButton(
                        icon = AppIcons.Share,
                        contentDescription = "記事を共有",
                        onClick = {
                            val shareText = if (hasValidSourceUrl) {
                                "${article.title}\n${article.sourceUrl.trim()}"
                            } else {
                                article.title
                            }
                            try {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, article.title)
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "記事を共有"))
                            } catch (_: Exception) {
                                onNotifyMessage("共有メニューを開けませんでした")
                            }
                        },
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        visualSize = 36.dp,
                        iconSize = 18.dp,
                        modifier = Modifier.testTag("news_sheet_share_button"),
                    )
                }
            }

            Text(
                text = article.title,
                style = MaterialTheme.typography.titleLarge.copy(lineHeight = 28.sp),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = cleanSource,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

            Text(
                text = article.summary,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = summaryFontSize,
                    lineHeight = summaryLineHeight,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(Modifier.height(4.dp))

            if (hasValidSourceUrl) {
                Button(
                    onClick = {
                        haptics.selectionTick()
                        showInAppWebView = true
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("news_open_in_app_webview_button"),
                ) {
                    Icon(
                        imageVector = AppIcons.Newspaper,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("アプリ内でWeb記事を読む", maxLines = 1)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onToggleBookmark != null) {
                    if (isBookmarked) {
                        FilledTonalButton(
                            onClick = {
                                haptics.selectionTick()
                                onToggleBookmark()
                            },
                            modifier = Modifier.testTag("news_sheet_bookmark_button"),
                        ) {
                            Icon(
                                imageVector = AppIcons.Bookmark,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("保存済み", maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                haptics.selectionTick()
                                onToggleBookmark()
                            },
                            modifier = Modifier.testTag("news_sheet_bookmark_button"),
                        ) {
                            Icon(
                                imageVector = AppIcons.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("保存", maxLines = 1)
                        }
                    }
                }
                if (hasValidSourceUrl) {
                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(article.sourceUrl.trim()))
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                onNotifyMessage("ブラウザアプリを起動できませんでした")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("news_open_browser_button"),
                    ) {
                        Icon(
                            imageVector = AppIcons.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("外部ブラウザで開く", maxLines = 1)
                    }
                }
            }
        }
    }
}
