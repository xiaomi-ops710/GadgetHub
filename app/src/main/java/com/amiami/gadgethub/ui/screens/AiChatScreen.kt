package com.amiami.gadgethub.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amiami.gadgethub.data.AiChatMessageEntity
import com.amiami.gadgethub.data.AiChatSourceLink
import com.amiami.gadgethub.data.AiChatThreadEntity
import com.amiami.gadgethub.ui.AiChatUiState
import com.amiami.gadgethub.ui.components.AiChatAtmosphereBackground
import com.amiami.gadgethub.ui.components.AiChatMarkdownContent
import com.amiami.gadgethub.ui.components.ChatMessageImageRow
import com.amiami.gadgethub.ui.components.CollapsibleThoughtSection
import com.amiami.gadgethub.ui.components.ExpressiveTopBarIconButton
import com.amiami.gadgethub.ui.components.GeminiThinkingDots
import com.amiami.gadgethub.ui.components.LocalNeuralGlowEnabled
import com.amiami.gadgethub.ui.components.expressivePressScale
import com.amiami.gadgethub.ui.components.neuralGlowBorder
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.theme.LocalIsDarkTheme
import com.amiami.gadgethub.util.AiChatImageHelper
import com.amiami.gadgethub.util.PendingChatImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val MAX_PENDING_IMAGES = 3

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AiChatScreen(
    chatState: AiChatUiState,
    hasGeminiApiKey: Boolean,
    ownedDeviceCount: Int,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectThread: (Long) -> Unit,
    onStartNewChat: () -> Unit,
    onDeleteThread: (Long) -> Unit,
    onToggleOwnedDevicesContext: (Boolean) -> Unit,
    onSendMessage: (String, List<PendingChatImage>) -> Unit,
    onRegenerateLast: () -> Unit,
    onCancelGeneration: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()
    val haptics = rememberAppHaptics()
    val isDark = LocalIsDarkTheme.current
    val glowEnabled = LocalNeuralGlowEnabled.current

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var inputText by remember { mutableStateOf("") }
    var pendingImages by remember { mutableStateOf<List<PendingChatImage>>(emptyList()) }
    var isInputFocused by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val isEmptyState = chatState.messages.isEmpty() && !chatState.isGenerating

    // Ensure any active network request is cleanly stopped if the screen leaves composition
    DisposableEffect(Unit) {
        onDispose { onCancelGeneration() }
    }

    BackHandler {
        if (drawerState.isOpen) {
            coroutineScope.launch { drawerState.close() }
        } else {
            onCancelGeneration()
            onBack()
        }
    }

    // Smooth auto-scroll to newest message or thinking indicator
    LaunchedEffect(chatState.messages.size, chatState.isGenerating) {
        val totalItems = chatState.messages.size + if (chatState.isGenerating) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    // Photo Picker (Images only, max 3 attachments)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(MAX_PENDING_IMAGES),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val remainingSlots = (MAX_PENDING_IMAGES - pendingImages.size).coerceAtLeast(0)
        if (remainingSlots == 0) {
            onNotifyMessage("画像は最大${MAX_PENDING_IMAGES}枚まで添付できます")
            return@rememberLauncherForActivityResult
        }
        val selected = uris.take(remainingSlots)
        coroutineScope.launch {
            val loaded = mutableListOf<PendingChatImage>()
            var failed = 0
            for (uri in selected) {
                AiChatImageHelper.loadPendingImageFromUri(context, uri)
                    .onSuccess { loaded += it }
                    .onFailure { failed++ }
            }
            if (loaded.isNotEmpty()) {
                pendingImages = (pendingImages + loaded).take(MAX_PENDING_IMAGES)
            }
            if (failed > 0) {
                onNotifyMessage("一部の画像を読み込めませんでした")
            }
        }
    }

    // Android Speech Recognizer (no RECORD_AUDIO permission required)
    val voiceInputLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
            }
        }
    }

    val launchVoiceInput: () -> Unit = {
        haptics.selectionTick()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ja-JP")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "質問をお話しください")
        }
        try {
            voiceInputLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            onNotifyMessage("この端末では音声入力を利用できません")
        } catch (_: Throwable) {
            onNotifyMessage("音声入力を開始できませんでした")
        }
    }

    val submitMessage: () -> Unit = {
        val text = inputText.trim()
        val images = pendingImages
        if (!chatState.isGenerating && (text.isNotEmpty() || images.isNotEmpty())) {
            if (!hasGeminiApiKey) {
                onNotifyMessage("設定画面でGemini APIキーを入力してください")
            } else {
                haptics.confirm()
                keyboardController?.hide()
                inputText = ""
                pendingImages = emptyList()
                onSendMessage(text, images)
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        modifier = modifier.fillMaxSize(),
        drawerContent = {
            AiChatHistoryDrawerSheet(
                threads = chatState.threads,
                activeThreadId = chatState.activeThreadId,
                isDark = isDark,
                onClose = { coroutineScope.launch { drawerState.close() } },
                onSelectThread = { id ->
                    haptics.selectionTick()
                    onSelectThread(id)
                    coroutineScope.launch { drawerState.close() }
                },
                onDeleteThread = { id ->
                    haptics.selectionTick()
                    onDeleteThread(id)
                },
                onNewChat = {
                    haptics.selectionTick()
                    onStartNewChat()
                    coroutineScope.launch { drawerState.close() }
                },
            )
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("ai_chat_screen"),
        ) {
            // Atmospheric / multi-color aurora background
            AiChatAtmosphereBackground(
                isDark = isDark,
                isGenerating = chatState.isGenerating,
                isEmptyState = isEmptyState,
                glowEnabled = glowEnabled,
                modifier = Modifier.fillMaxSize(),
            )

            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                // Minimal Gemini-style top bar: Back + 2-line Menu on left; optional New Chat only when messages exist
                AiChatTopBar(
                    isDark = isDark,
                    showNewChatAction = !isEmptyState,
                    onBack = {
                        haptics.selectionTick()
                        onCancelGeneration()
                        onBack()
                    },
                    onOpenMenu = {
                        haptics.selectionTick()
                        keyboardController?.hide()
                        coroutineScope.launch { drawerState.open() }
                    },
                    onNewChat = {
                        haptics.selectionTick()
                        onStartNewChat()
                    },
                )

                // Center area: Empty hero OR chat conversation
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    if (isEmptyState) {
                        AiChatEmptyHero(
                            isDark = isDark,
                            hasGeminiApiKey = hasGeminiApiKey,
                            onOpenSettings = onOpenSettings,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    } else {
                        val lastModelMessageId = remember(chatState.messages) {
                            chatState.messages.lastOrNull { !it.isUser }?.id
                        }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("ai_chat_message_list"),
                            contentPadding = PaddingValues(
                                start = 18.dp,
                                end = 18.dp,
                                top = 8.dp,
                                bottom = 20.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(22.dp),
                        ) {
                            items(
                                items = chatState.messages,
                                key = { it.id },
                            ) { message ->
                                if (message.isUser) {
                                    UserMessageItem(
                                        message = message,
                                        isDark = isDark,
                                    )
                                } else {
                                    ModelMessageItem(
                                        message = message,
                                        isDark = isDark,
                                        isLatestModel = message.id == lastModelMessageId && !chatState.isGenerating,
                                        onCopy = {
                                            haptics.selectionTick()
                                            clipboard.setText(AnnotatedString(message.text))
                                            onNotifyMessage("回答をコピーしました")
                                        },
                                        onRegenerate = {
                                            haptics.selectionTick()
                                            onRegenerateLast()
                                        },
                                        onOpenSourceUrl = { url ->
                                            haptics.selectionTick()
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(url)),
                                                )
                                            }.onFailure {
                                                onNotifyMessage("リンクを開けませんでした")
                                            }
                                        },
                                    )
                                }
                            }

                            if (chatState.isGenerating) {
                                item(key = "ai_thinking_row") {
                                    AiThinkingStatusRow(
                                        isDark = isDark,
                                        glowEnabled = glowEnabled,
                                        explicitStage = chatState.statusStageText,
                                        includeOwnedDevices = chatState.includeOwnedDevicesContext,
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom composer dock (subtle device context chip + pending image previews + pill input bar)
                AiChatBottomComposer(
                    inputText = inputText,
                    onInputChange = { inputText = it },
                    pendingImages = pendingImages,
                    onRemovePendingImage = { id ->
                        haptics.selectionTick()
                        pendingImages = pendingImages.filterNot { it.id == id }
                    },
                    isGenerating = chatState.isGenerating,
                    isFocused = isInputFocused,
                    onFocusChanged = { isInputFocused = it },
                    isDark = isDark,
                    glowEnabled = glowEnabled,
                    includeOwnedDevices = chatState.includeOwnedDevicesContext,
                    ownedDeviceCount = ownedDeviceCount,
                    onToggleOwnedDevices = {
                        haptics.selectionTick()
                        onToggleOwnedDevicesContext(!chatState.includeOwnedDevicesContext)
                    },
                    onAddPhoto = {
                        haptics.selectionTick()
                        if (pendingImages.size >= MAX_PENDING_IMAGES) {
                            onNotifyMessage("画像は最大${MAX_PENDING_IMAGES}枚まで添付できます")
                        } else {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        }
                    },
                    onVoiceInput = launchVoiceInput,
                    onSend = submitMessage,
                    onStop = {
                        haptics.selectionTick()
                        onCancelGeneration()
                    },
                )
            }
        }
    }
}

@Composable
private fun AiChatTopBar(
    isDark: Boolean,
    showNewChatAction: Boolean,
    onBack: () -> Unit,
    onOpenMenu: () -> Unit,
    onNewChat: () -> Unit,
) {
    val iconTint = if (isDark) Color(0xFFE8EAED) else MaterialTheme.colorScheme.onSurface
    val circleBg = if (isDark) Color.White.copy(alpha = 0.09f) else MaterialTheme.colorScheme.surfaceContainerHigh
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExpressiveTopBarIconButton(
            icon = AppIcons.ArrowBack,
            contentDescription = "戻る",
            onClick = onBack,
            containerColor = circleBg,
            contentColor = iconTint,
            triggerHaptic = false,
            modifier = Modifier.testTag("ai_chat_back_button"),
        )
        ExpressiveTopBarIconButton(
            icon = AppIcons.DragHandle,
            contentDescription = "履歴メニューを開く",
            onClick = onOpenMenu,
            containerColor = circleBg,
            contentColor = iconTint,
            triggerHaptic = false,
            modifier = Modifier.testTag("ai_chat_menu_button"),
        )

        Spacer(modifier = Modifier.weight(1f))

        if (showNewChatAction) {
            ExpressiveTopBarIconButton(
                icon = AppIcons.EditSquare,
                contentDescription = "新しいチャット",
                onClick = onNewChat,
                containerColor = circleBg,
                contentColor = iconTint,
                triggerHaptic = false,
                modifier = Modifier.testTag("ai_chat_top_new_button"),
            )
        }
    }
}

@Composable
private fun AiChatEmptyHero(
    isDark: Boolean,
    hasGeminiApiKey: Boolean,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val logoTint = if (isDark) Color.White else MaterialTheme.colorScheme.primary
    val titleColor = if (isDark) Color(0xFFF1F3F4) else MaterialTheme.colorScheme.onSurface

    Column(
        modifier = modifier
            .padding(horizontal = 32.dp)
            .padding(bottom = 36.dp)
            .testTag("ai_chat_empty_hero"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            imageVector = AppIcons.GeminiSparkle,
            contentDescription = null,
            tint = logoTint,
            modifier = Modifier.size(44.dp),
        )
        Text(
            text = "AIに質問",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Normal,
                letterSpacing = (-0.2).sp,
            ),
            color = titleColor,
            textAlign = TextAlign.Center,
        )
        if (!hasGeminiApiKey) {
            Surface(
                onClick = onOpenSettings,
                shape = CircleShape,
                color = if (isDark) Color(0xFF1E222B) else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.testTag("ai_chat_setup_key_button"),
            ) {
                Text(
                    text = "設定でAPIキーを入力",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun UserMessageItem(
    message: AiChatMessageEntity,
    isDark: Boolean,
) {
    val bubbleColor = if (isDark) Color(0xFF1F2227) else MaterialTheme.colorScheme.surfaceContainerHigh
    val textColor = if (isDark) Color(0xFFF1F3F4) else MaterialTheme.colorScheme.onSurface

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (message.imagePaths.isNotEmpty()) {
            ChatMessageImageRow(imagePaths = message.imagePaths)
        }
        if (message.text.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 22.dp,
                    topEnd = 22.dp,
                    bottomStart = 22.dp,
                    bottomEnd = 6.dp,
                ),
                color = bubbleColor,
                modifier = Modifier.widthIn(max = 310.dp),
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                    color = textColor,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                )
            }
        }
    }
}

@Composable
private fun ModelMessageItem(
    message: AiChatMessageEntity,
    isDark: Boolean,
    isLatestModel: Boolean,
    onCopy: () -> Unit,
    onRegenerate: () -> Unit,
    onOpenSourceUrl: (String) -> Unit,
) {
    val textColor = if (isDark) Color(0xFFF1F3F4) else MaterialTheme.colorScheme.onSurface
    val mutedColor = if (isDark) Color(0xFF9AA3B2) else MaterialTheme.colorScheme.onSurfaceVariant
    val codeBgColor = if (isDark) Color(0xFF16181D) else MaterialTheme.colorScheme.surfaceContainerHigh

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (message.thoughtText.isNotBlank()) {
            CollapsibleThoughtSection(
                thoughtText = message.thoughtText,
                isDark = isDark,
            )
        }

        if (message.isError) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = if (isDark) 0.42f else 0.75f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }
        } else {
            AiChatMarkdownContent(
                text = message.text,
                textColor = textColor,
                mutedColor = mutedColor,
                codeBgColor = codeBgColor,
            )
        }

        // Grounding source link pills (ONLY when groundingMetadata returned links)
        val sources = message.sources
        if (sources.isNotEmpty()) {
            SourceLinksRow(
                sources = sources,
                isDark = isDark,
                onOpenSourceUrl = onOpenSourceUrl,
            )
        }

        // Subtle action row (Copy, Regenerate on latest)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (!message.isError) {
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.testTag("ai_chat_copy_${message.id}"),
                ) {
                    Icon(
                        imageVector = AppIcons.ContentCopy,
                        contentDescription = "回答をコピー",
                        tint = mutedColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (isLatestModel) {
                IconButton(
                    onClick = onRegenerate,
                    modifier = Modifier.testTag("ai_chat_regenerate_button"),
                ) {
                    Icon(
                        imageVector = AppIcons.Refresh,
                        contentDescription = "再生成",
                        tint = mutedColor,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }

        if (isLatestModel && !message.isError) {
            Text(
                text = "AIは不正確な情報を表示することがあります。",
                style = MaterialTheme.typography.labelSmall,
                color = mutedColor.copy(alpha = 0.72f),
            )
        }
    }
}

@Composable
private fun SourceLinksRow(
    sources: List<AiChatSourceLink>,
    isDark: Boolean,
    onOpenSourceUrl: (String) -> Unit,
) {
    val chipBg = if (isDark) Color(0xFF1A1D23) else MaterialTheme.colorScheme.surfaceContainerHigh
    val chipFg = if (isDark) Color(0xFFB8C4D8) else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        sources.forEach { link ->
            Surface(
                onClick = { onOpenSourceUrl(link.url) },
                shape = CircleShape,
                color = chipBg,
                contentColor = chipFg,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = link.title,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 180.dp),
                    )
                    Icon(
                        imageVector = AppIcons.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AiThinkingStatusRow(
    isDark: Boolean,
    glowEnabled: Boolean,
    explicitStage: String?,
    includeOwnedDevices: Boolean,
) {
    val stages = remember(includeOwnedDevices) {
        buildList {
            add("質問を整理中…")
            if (includeOwnedDevices) add("手持ち端末の情報を確認中…")
            add("スペックや仕様を確認中…")
            add("回答をまとめています…")
        }
    }
    var stageIdx by remember(stages) { mutableIntStateOf(0) }
    LaunchedEffect(stages) {
        stageIdx = 0
        while (true) {
            delay(3_000L)
            stageIdx = (stageIdx + 1) % stages.size
        }
    }

    val statusText = explicitStage?.takeIf { it.isNotBlank() } ?: stages[stageIdx]
    val dotColor = if (isDark) Color(0xFFF6F8FC) else Color(0xFF1F242D)
    val textColor = if (isDark) Color(0xFFDDE3EE) else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("ai_thinking_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Fixed-width 28.dp slot completely isolated from AnimatedContent so text changes never reset/shift dots
        Box(
            modifier = Modifier.width(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            GeminiThinkingDots(
                active = true,
                dotColor = dotColor,
                glowEnabled = glowEnabled,
            )
        }

        AnimatedContent(
            targetState = statusText,
            transitionSpec = {
                (slideInHorizontally(
                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                    initialOffsetX = { width -> -(width / 6).coerceAtMost(36) },
                ) + fadeIn(
                    animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing),
                )) togetherWith (slideOutHorizontally(
                    animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
                    targetOffsetX = { width -> (width / 10).coerceAtMost(24) },
                ) + fadeOut(
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                ))
            },
            label = "ai_thinking_status_text",
            modifier = Modifier
                .weight(1f)
                .clipToBounds(),
        ) { currentText ->
            Text(
                text = currentText,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                color = textColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AiChatBottomComposer(
    inputText: String,
    onInputChange: (String) -> Unit,
    pendingImages: List<PendingChatImage>,
    onRemovePendingImage: (String) -> Unit,
    isGenerating: Boolean,
    isFocused: Boolean,
    onFocusChanged: (Boolean) -> Unit,
    isDark: Boolean,
    glowEnabled: Boolean,
    includeOwnedDevices: Boolean,
    ownedDeviceCount: Int,
    onToggleOwnedDevices: () -> Unit,
    onAddPhoto: () -> Unit,
    onVoiceInput: () -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    val canSend = !isGenerating && (inputText.isNotBlank() || pendingImages.isNotEmpty())
    val showFocusGlow = glowEnabled && isFocused && !isGenerating

    val sweepAngle by if (showFocusGlow) {
        val transition = rememberInfiniteTransition(label = "ai_chat_input_glow")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5_800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ai_chat_input_angle",
        )
    } else {
        remember { mutableStateOf(24f) }
    }

    val glowIntensity by animateFloatAsState(
        targetValue = if (showFocusGlow) 0.55f else 0f,
        animationSpec = motion.defaultEffectsSpec(),
        label = "ai_chat_input_intensity",
    )

    val pillBg = if (isDark) Color(0xFF1F2227) else MaterialTheme.colorScheme.surfaceContainerHigh
    val iconColor = if (isDark) Color(0xFFE1E5EC) else MaterialTheme.colorScheme.onSurfaceVariant
    val placeholderColor = if (isDark) Color(0xFF8E95A2) else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
            .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Pending photo thumbnails preview strip above the input bar
        AnimatedVisibility(
            visible = pendingImages.isNotEmpty(),
            enter = expandVertically(motion.defaultSpatialSpec()) + fadeIn(motion.defaultEffectsSpec()),
            exit = shrinkVertically(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pendingImages.forEach { img ->
                    Box(modifier = Modifier.size(64.dp)) {
                        Image(
                            bitmap = img.previewBitmap.asImageBitmap(),
                            contentDescription = "添付予定の画像",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp)),
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .minimumInteractiveComponentSize()
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.72f))
                                .clickable { onRemovePendingImage(img.id) }
                                .testTag("ai_chat_remove_image_${img.id}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AppIcons.Close,
                                contentDescription = "画像を削除",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }

        // Subtle compact toggle chip above the input bar for optional owned-device context
        if (ownedDeviceCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.Start,
            ) {
                val chipContainer = when {
                    includeOwnedDevices -> MaterialTheme.colorScheme.primaryContainer
                    isDark -> Color(0xFF17191E)
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                }
                val chipContent = when {
                    includeOwnedDevices -> MaterialTheme.colorScheme.onPrimaryContainer
                    isDark -> Color(0xFF9AA3B2)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    onClick = onToggleOwnedDevices,
                    shape = CircleShape,
                    color = chipContainer,
                    contentColor = chipContent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ai_chat_device_context_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (includeOwnedDevices) AppIcons.Check else AppIcons.Devices,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "手持ち端末を参照",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Full-pill Gemini-style input bar (non-rotating SweepGradient rim glow strictly on focus)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .neuralGlowBorder(
                    cornerRadius = 100.dp,
                    active = showFocusGlow,
                    intensity = glowIntensity,
                    angleDegrees = sweepAngle,
                    isDark = isDark,
                    glowEnabled = glowEnabled,
                )
                .clip(CircleShape)
                .background(pillBg)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left "+" add photo button
                IconButton(
                    onClick = onAddPhoto,
                    enabled = !isGenerating,
                    modifier = Modifier.testTag("ai_chat_add_photo_button"),
                ) {
                    Icon(
                        imageVector = AppIcons.Add,
                        contentDescription = "写真を追加",
                        tint = if (isGenerating) iconColor.copy(alpha = 0.38f) else iconColor,
                        modifier = Modifier.size(22.dp),
                    )
                }

                // Center text field
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = "ガジェットについて質問",
                            style = MaterialTheme.typography.bodyLarge,
                            color = placeholderColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = inputText,
                        onValueChange = onInputChange,
                        enabled = !isGenerating,
                        maxLines = 4,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = if (isDark) Color(0xFFF1F3F4) else MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { onFocusChanged(it.isFocused) }
                            .testTag("ai_chat_text_input"),
                    )
                }

                // Right actions: Stop button while generating; Mic + animated Send button when idle
                if (isGenerating) {
                    val stopInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = onStop,
                        interactionSource = stopInteraction,
                        shape = CircleShape,
                        color = if (isDark) Color(0xFF2D3139) else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .padding(end = 2.dp)
                            .size(40.dp)
                            .expressivePressScale(stopInteraction, pressedScale = 0.92f)
                            .testTag("ai_chat_stop_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = AppIcons.Stop,
                                contentDescription = "生成を停止",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                } else {
                    IconButton(
                        onClick = onVoiceInput,
                        modifier = Modifier.testTag("ai_chat_voice_button"),
                    ) {
                        Icon(
                            imageVector = AppIcons.Mic,
                            contentDescription = "音声入力",
                            tint = iconColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    AnimatedVisibility(
                        visible = canSend,
                        enter = expandHorizontally(motion.fastSpatialSpec()) +
                            scaleIn(motion.fastSpatialSpec(), initialScale = 0.72f) +
                            fadeIn(motion.fastEffectsSpec()),
                        exit = shrinkHorizontally(motion.fastSpatialSpec()) +
                            scaleOut(motion.fastSpatialSpec(), targetScale = 0.72f) +
                            fadeOut(motion.fastEffectsSpec()),
                    ) {
                        val sendInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = onSend,
                            interactionSource = sendInteraction,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .padding(end = 2.dp)
                                .size(40.dp)
                                .expressivePressScale(sendInteraction, pressedScale = 0.90f)
                                .testTag("ai_chat_send_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = AppIcons.ArrowUpward,
                                    contentDescription = "送信",
                                    modifier = Modifier.size(20.dp),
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
private fun AiChatHistoryDrawerSheet(
    threads: List<AiChatThreadEntity>,
    activeThreadId: Long?,
    isDark: Boolean,
    onClose: () -> Unit,
    onSelectThread: (Long) -> Unit,
    onDeleteThread: (Long) -> Unit,
    onNewChat: () -> Unit,
) {
    val sheetBg = if (isDark) Color(0xFF0A0B0E) else MaterialTheme.colorScheme.surface
    val titleColor = if (isDark) Color(0xFFF1F3F4) else MaterialTheme.colorScheme.onSurface
    val mutedColor = if (isDark) Color(0xFF9AA3B2) else MaterialTheme.colorScheme.onSurfaceVariant

    ModalDrawerSheet(
        drawerContainerColor = sheetBg,
        modifier = Modifier
            .widthIn(max = 320.dp)
            .fillMaxHeight()
            .testTag("ai_chat_history_drawer"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top bar: history label + close "×" button at top-right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "履歴",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = titleColor,
                    )
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("ai_chat_drawer_close_button"),
                    ) {
                        Icon(
                            imageVector = AppIcons.Close,
                            contentDescription = "メニューを閉じる",
                            tint = titleColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                // Strictly ONLY the chat history list (no library/images/notebooks clutter)
                if (threads.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "履歴はありません",
                            style = MaterialTheme.typography.bodyMedium,
                            color = mutedColor,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 4.dp,
                            bottom = 88.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(threads, key = { it.id }) { thread ->
                            val isSelected = thread.id == activeThreadId
                            val rowBg = when {
                                isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(
                                    alpha = if (isDark) 0.45f else 0.72f,
                                )
                                else -> Color.Transparent
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(rowBg)
                                    .clickable { onSelectThread(thread.id) }
                                    .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                                    .testTag("ai_chat_thread_${thread.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = thread.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = if (isSelected && !isDark) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        titleColor
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onDeleteThread(thread.id) },
                                    modifier = Modifier.testTag("ai_chat_delete_thread_${thread.id}"),
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Delete,
                                        contentDescription = "履歴を削除",
                                        tint = mutedColor.copy(alpha = 0.78f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom-right accent "チャット" new-chat pill button
            val newChatInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = onNewChat,
                interactionSource = newChatInteraction,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp)
                    .height(48.dp)
                    .expressivePressScale(newChatInteraction, pressedScale = 0.94f)
                    .testTag("ai_chat_drawer_new_chat_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = AppIcons.EditSquare,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = "チャット",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }
    }
}
