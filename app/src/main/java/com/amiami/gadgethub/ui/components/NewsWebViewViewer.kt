package com.amiami.gadgethub.ui.components

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.view.ViewGroup
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.amiami.gadgethub.data.NewsArticleEntity
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.util.NewsWebUrlAction
import com.amiami.gadgethub.util.NewsWebUrlPolicy

private sealed interface WebViewLoadIssue {
    data class Network(val description: String) : WebViewLoadIssue
    data object SslError : WebViewLoadIssue
    data object BlockedUrl : WebViewLoadIssue
}

/**
 * Full-screen Material 3 Expressive in-app WebView dialog for reading full News web pages.
 *
 * Security & lifecycle guarantees:
 * - Only public `http`/`https` URLs load inside the WebView (validated via [NewsWebUrlPolicy]).
 * - `allowFileAccess = false`, `allowContentAccess = false`, `MIXED_CONTENT_NEVER_ALLOW`.
 * - SSL errors strictly call `handler.cancel()` (never `handler.proceed()`) and present an error card.
 * - `DisposableEffect.onDispose` stops loading and destroys the [WebView] cleanly.
 * - Supports in-page back navigation via [BackHandler] and one-tap return to Reader view.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NewsInAppWebViewDialog(
    article: NewsArticleEntity,
    onSwitchToReader: () -> Unit,
    onDismiss: () -> Unit,
    onNotifyMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val initialUrl = remember(article.sourceUrl) { article.sourceUrl.trim() }
    val initialAllowed = remember(initialUrl) {
        NewsWebUrlPolicy.classify(initialUrl) == NewsWebUrlAction.LOAD_IN_WEBVIEW
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var currentUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
    var pageTitle by remember(article.title) { mutableStateOf(article.title) }
    var loadingProgress by remember { mutableIntStateOf(if (initialAllowed) 15 else 100) }
    var isLoading by remember { mutableStateOf(initialAllowed) }
    var canGoBack by remember { mutableStateOf(false) }
    var loadIssue by remember(initialUrl) {
        mutableStateOf<WebViewLoadIssue?>(if (initialAllowed) null else WebViewLoadIssue.BlockedUrl)
    }
    var menuExpanded by remember { mutableStateOf(false) }

    val openExternalBrowser: (String) -> Unit = { targetUrl ->
        val action = NewsWebUrlPolicy.classify(targetUrl)
        if (action == NewsWebUrlAction.LOAD_IN_WEBVIEW || action == NewsWebUrlAction.OPEN_EXTERNAL_APP) {
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }.onFailure {
                onNotifyMessage("ブラウザアプリを起動できませんでした")
            }
        } else {
            onNotifyMessage("安全のためこのURLは開けません")
        }
    }

    val copyCurrentUrl: () -> Unit = {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("記事URL", currentUrl))
            onNotifyMessage("URLをコピーしました")
        }.onFailure {
            onNotifyMessage("URLをコピーできませんでした")
        }
    }

    val shareCurrentPage: () -> Unit = {
        runCatching {
            val shareText = "${pageTitle.ifBlank { article.title }}\n$currentUrl"
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, pageTitle.ifBlank { article.title })
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            context.startActivity(Intent.createChooser(sendIntent, "記事を共有"))
        }.onFailure {
            onNotifyMessage("共有メニューを開けませんでした")
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { wv ->
                runCatching {
                    wv.stopLoading()
                    wv.webChromeClient = null
                    wv.webViewClient = WebViewClient()
                    wv.loadUrl("about:blank")
                    wv.clearHistory()
                    wv.removeAllViews()
                    wv.destroy()
                }
            }
            webViewRef = null
        }
    }

    Dialog(
        onDismissRequest = {
            if (canGoBack && webViewRef?.canGoBack() == true) {
                webViewRef?.goBack()
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = false,
        ),
    ) {
        BackHandler(enabled = canGoBack) {
            val wv = webViewRef
            if (wv != null && wv.canGoBack()) {
                wv.goBack()
            } else {
                onDismiss()
            }
        }
        val predictiveBackModifier = rememberPredictiveBackModifier(
            enabled = !canGoBack,
            onBack = onDismiss,
        )

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .then(predictiveBackModifier)
                .testTag("news_in_app_webview_screen"),
            contentWindowInsets = WindowInsets.statusBars,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TopAppBar(
                        navigationIcon = {
                            ExpressiveTopBarIconButton(
                                icon = AppIcons.ArrowBack,
                                contentDescription = if (canGoBack) "前のページへ戻る" else "記事を閉じる",
                                onClick = {
                                    val wv = webViewRef
                                    if (wv != null && wv.canGoBack()) {
                                        wv.goBack()
                                    } else {
                                        onDismiss()
                                    }
                                },
                                modifier = Modifier.testTag("news_webview_back_button"),
                            )
                        },
                        title = {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = pageTitle.ifBlank { article.title },
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val host = remember(currentUrl) {
                                    NewsWebUrlPolicy.extractHostLabel(currentUrl)
                                }
                                if (host.isNotEmpty()) {
                                    Text(
                                        text = host,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        },
                        actions = {
                            ExpressiveTopBarIconButton(
                                icon = AppIcons.Newspaper,
                                contentDescription = "リーダー表示に切り替え",
                                onClick = onSwitchToReader,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.testTag("news_webview_switch_reader_button"),
                            )
                            ExpressiveTopBarIconButton(
                                icon = if (isLoading) AppIcons.Close else AppIcons.Refresh,
                                contentDescription = if (isLoading) "読み込みを中止" else "再読み込み",
                                onClick = {
                                    val wv = webViewRef ?: return@ExpressiveTopBarIconButton
                                    if (isLoading) {
                                        wv.stopLoading()
                                        isLoading = false
                                    } else if (NewsWebUrlPolicy.classify(currentUrl) == NewsWebUrlAction.LOAD_IN_WEBVIEW) {
                                        loadIssue = null
                                        isLoading = true
                                        loadingProgress = 10
                                        wv.reload()
                                    }
                                },
                                modifier = Modifier.testTag("news_webview_reload_button"),
                            )
                            Box {
                                ExpressiveTopBarIconButton(
                                    icon = AppIcons.MoreVert,
                                    contentDescription = "その他のメニュー",
                                    onClick = { menuExpanded = true },
                                    modifier = Modifier.testTag("news_webview_more_button"),
                                )
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false },
                                    shape = RoundedCornerShape(20.dp),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("外部ブラウザで開く") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = AppIcons.OpenInNew,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            haptics.selectionTick()
                                            openExternalBrowser(currentUrl)
                                        },
                                        modifier = Modifier.testTag("news_webview_menu_browser"),
                                    )
                                    DropdownMenuItem(
                                        text = { Text("URLをコピー") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = AppIcons.ContentCopy,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            haptics.selectionTick()
                                            copyCurrentUrl()
                                        },
                                        modifier = Modifier.testTag("news_webview_menu_copy"),
                                    )
                                    DropdownMenuItem(
                                        text = { Text("共有") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = AppIcons.Share,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            haptics.selectionTick()
                                            shareCurrentPage()
                                        },
                                        modifier = Modifier.testTag("news_webview_menu_share"),
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                        ),
                    )
                    AnimatedVisibility(
                        visible = isLoading && loadingProgress in 1..99 && loadIssue == null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        LinearWavyProgressIndicator(
                            progress = { (loadingProgress / 100f).coerceIn(0.05f, 1f) },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .testTag("news_webview_progress"),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                if (initialAllowed) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("news_webview_container"),
                        factory = { ctx ->
                            createConfiguredNewsWebView(
                                context = ctx,
                                initialUrl = initialUrl,
                                onPageStarted = { url ->
                                    currentUrl = url
                                    isLoading = true
                                    loadIssue = null
                                },
                                onPageFinished = { view, url ->
                                    currentUrl = url
                                    isLoading = false
                                    loadingProgress = 100
                                    canGoBack = view.canGoBack()
                                    view.title?.takeIf { it.isNotBlank() }?.let { pageTitle = it }
                                },
                                onProgressChanged = { progress ->
                                    loadingProgress = progress
                                    if (progress >= 100) isLoading = false
                                },
                                onTitleChanged = { title ->
                                    if (title.isNotBlank()) pageTitle = title
                                },
                                onExternalScheme = { externalUrl ->
                                    openExternalBrowser(externalUrl)
                                },
                                onMainFrameError = { desc ->
                                    isLoading = false
                                    loadIssue = WebViewLoadIssue.Network(desc)
                                },
                                onSslError = {
                                    isLoading = false
                                    loadIssue = WebViewLoadIssue.SslError
                                },
                            ).also { webViewRef = it }
                        },
                        update = { view ->
                            canGoBack = view.canGoBack()
                        },
                    )
                }

                loadIssue?.let { issue ->
                    NewsWebViewErrorOverlay(
                        issue = issue,
                        onRetry = {
                            if (NewsWebUrlPolicy.classify(initialUrl) == NewsWebUrlAction.LOAD_IN_WEBVIEW) {
                                loadIssue = null
                                isLoading = true
                                loadingProgress = 15
                                webViewRef?.loadUrl(currentUrl.ifBlank { initialUrl })
                            }
                        },
                        onSwitchToReader = onSwitchToReader,
                        onOpenBrowser = { openExternalBrowser(currentUrl.ifBlank { initialUrl }) },
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createConfiguredNewsWebView(
    context: Context,
    initialUrl: String,
    onPageStarted: (String) -> Unit,
    onPageFinished: (WebView, String) -> Unit,
    onProgressChanged: (Int) -> Unit,
    onTitleChanged: (String) -> Unit,
    onExternalScheme: (String) -> Unit,
    onMainFrameError: (String) -> Unit,
    onSslError: () -> Unit,
): WebView {
    return WebView(context).apply {
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            databaseEnabled = false
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }
        }
        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onProgressChanged(newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) {
                    onTitleChanged(title)
                }
            }
        }
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean {
                val targetUrl = request?.url?.toString()
                return when (NewsWebUrlPolicy.classify(targetUrl)) {
                    NewsWebUrlAction.LOAD_IN_WEBVIEW -> false
                    NewsWebUrlAction.OPEN_EXTERNAL_APP -> {
                        if (!targetUrl.isNullOrBlank()) onExternalScheme(targetUrl)
                        true
                    }
                    NewsWebUrlAction.BLOCK -> true
                }
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                if (!url.isNullOrBlank()) {
                    onPageStarted(url)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (view != null && !url.isNullOrBlank()) {
                    onPageFinished(view, url)
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                if (request?.isForMainFrame == true) {
                    val desc = error?.description?.toString().orEmpty()
                    onMainFrameError(desc)
                }
            }

            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?,
            ) {
                // Strictly cancel on SSL errors; never call handler.proceed().
                handler?.cancel()
                onSslError()
            }
        }
        if (NewsWebUrlPolicy.classify(initialUrl) == NewsWebUrlAction.LOAD_IN_WEBVIEW) {
            loadUrl(initialUrl)
        }
    }
}

@Composable
private fun NewsWebViewErrorOverlay(
    issue: WebViewLoadIssue,
    onRetry: () -> Unit,
    onSwitchToReader: () -> Unit,
    onOpenBrowser: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("news_webview_error_card"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.errorContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AppIcons.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Text(
                    text = when (issue) {
                        is WebViewLoadIssue.SslError -> "安全な接続を確認できませんでした"
                        is WebViewLoadIssue.BlockedUrl -> "このURLはアプリ内で表示できません"
                        is WebViewLoadIssue.Network -> "ページを読み込めませんでした"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = when (issue) {
                        is WebViewLoadIssue.SslError ->
                            "サイトの証明書エラーが検出されたため読み込みを中止しました。リーダー表示または外部ブラウザをご確認ください。"
                        is WebViewLoadIssue.BlockedUrl ->
                            "安全な http / https の記事URLのみアプリ内表示に対応しています。"
                        is WebViewLoadIssue.Network ->
                            "通信状況をご確認のうえ再試行するか、リーダー表示・外部ブラウザでお読みください。"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (issue is WebViewLoadIssue.Network) {
                        Button(
                            onClick = onRetry,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("news_webview_retry_button"),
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
                    FilledTonalButton(
                        onClick = onSwitchToReader,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("news_webview_error_reader_button"),
                    ) {
                        Icon(
                            imageVector = AppIcons.Newspaper,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("リーダー表示で読む")
                    }
                    if (issue !is WebViewLoadIssue.BlockedUrl) {
                        OutlinedButton(
                            onClick = onOpenBrowser,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("news_webview_error_browser_button"),
                        ) {
                            Icon(
                                imageVector = AppIcons.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("外部ブラウザで開く")
                        }
                    }
                }
            }
        }
    }
}
