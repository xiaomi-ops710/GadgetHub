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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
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
import com.amiami.gadgethub.data.GeminiModelOption
import com.amiami.gadgethub.data.GeminiModelPolicy
import com.amiami.gadgethub.data.GeminiThinkingLevel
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
import com.amiami.gadgethub.ui.components.rememberPredictiveBackModifier
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.theme.LocalIsDarkTheme
import com.amiami.gadgethub.util.AiChatImageHelper
import com.amiami.gadgethub.util.PendingChatImage
import kotlinx.coroutines.launch

private const val MAX_PENDING_IMAGES = 3

private data class AiStarterPrompt(
    val label: String,
    val prompt: String,
)

private val AI_CHAT_STARTER_PROMPTS = listOf(
    AiStarterPrompt(
        label = "手持ち端末を比較",
        prompt = "登録している手持ち端末の強みと使い分けをわかりやすく整理して教えてください。",
    ),
    AiStarterPrompt(
        label = "FeliCa・バンド差を確認",
        prompt = "最近のハイエンドスマホで日本版と海外版のFeliCa・対応バンドの違いを教えてください。",
    ),
    AiStarterPrompt(
        label = "おすすめイヤホン相談",
        prompt = "通勤・作業向けにノイキャンと装着感のバランスが良い完全ワイヤレスイヤホンを3機種提案して。",
    ),
    AiStarterPrompt(
        label = "買い替えタイミング相談",
        prompt = "スマホやスマートウォッチを買い替えるべきサインと、下取り・売却前に確認すべきポイントを教えて。",
    ),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AiChatScreen(
    chatState: AiChatUiState,
    hasGeminiApiKey: Boolean,
    ownedDeviceCount: Int,
    useGrounding: Boolean = false,
    currentModelId: String = GeminiModelPolicy.DEFAULT_FALLBACK_MODEL_ID,
    availableModels: List<GeminiModelOption> = emptyList(),
    thinkingLevel: GeminiThinkingLevel = GeminiThinkingLevel.AUTO,
    pinnedThreadIds: Set<Long> = emptySet(),
    isLoadingModels: Boolean = false,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectThread: (Long) -> Unit,
    onStartNewChat: () -> Unit,
    onDeleteThread: (Long) -> Unit,
    onTogglePinThread: (Long) -> Unit = {},
    onToggleOwnedDevicesContext: (Boolean) -> Unit,
    onSelectModel: (String) -> Unit = {},
    onSelectThinkingLevel: (GeminiThinkingLevel) -> Unit = {},
    onToggleGrounding: (Boolean) -> Unit = {},
    onFetchModels: () -> Unit = {},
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
    var showModelSheet by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val isEmptyState = chatState.messages.isEmpty() && !chatState.isGenerating
    val compactModelLabel = remember(currentModelId, availableModels) {
        formatCompactGeminiModelLabel(currentModelId, availableModels)
    }

    // Ensure any active network request is cleanly stopped if the screen leaves composition
    DisposableEffect(Unit) {
        onDispose { onCancelGeneration() }
    }

    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }
    val predictiveBackModifier = rememberPredictiveBackModifier(
        enabled = !drawerState.isOpen && !showModelSheet,
        onBack = {
            onCancelGeneration()
            onBack()
        },
    )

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

    val submitTextAndImages: (String, List<PendingChatImage>) -> Unit = { raw, images ->
        val text = raw.trim()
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
        modifier = modifier
            .fillMaxSize()
            .then(predictiveBackModifier),
        drawerContent = {
            AiChatHistoryDrawerSheet(
                threads = chatState.threads,
                pinnedThreadIds = pinnedThreadIds,
                activeThreadId = chatState.activeThreadId,
                onClose = { coroutineScope.launch { drawerState.close() } },
                onSelectThread = { id ->
                    haptics.selectionTick()
                    onSelectThread(id)
                    coroutineScope.launch { drawerState.close() }
                },
                onTogglePinThread = { id ->
                    haptics.selectionTick()
                    onTogglePinThread(id)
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
                onOpenSettings = {
                    haptics.selectionTick()
                    coroutineScope.launch { drawerState.close() }
                    onOpenSettings()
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
                // Gemini-style top bar: Back + 2-line Menu | Model & Thinking pill | New Chat
                AiChatTopBar(
                    compactModelLabel = compactModelLabel,
                    thinkingLevel = thinkingLevel,
                    useGrounding = useGrounding,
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
                    onOpenModelSheet = {
                        haptics.selectionTick()
                        keyboardController?.hide()
                        showModelSheet = true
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
                            hasGeminiApiKey = hasGeminiApiKey,
                            onOpenSettings = onOpenSettings,
                            onSelectStarterPrompt = { prompt ->
                                if (hasGeminiApiKey) {
                                    submitTextAndImages(prompt, emptyList())
                                } else {
                                    inputText = prompt
                                    onNotifyMessage("設定画面でGemini APIキーを入力してください")
                                }
                            },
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
                                    UserMessageItem(message = message)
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
                                        glowEnabled = glowEnabled,
                                        explicitStage = chatState.statusStageText,
                                        includeOwnedDevices = chatState.includeOwnedDevicesContext && ownedDeviceCount > 0,
                                        useGrounding = useGrounding,
                                        thinkingLevel = thinkingLevel,
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Gemini floating 2-row composer dock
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
                    thinkingLevel = thinkingLevel,
                    useGrounding = useGrounding,
                    onToggleOwnedDevices = {
                        haptics.selectionTick()
                        onToggleOwnedDevicesContext(!chatState.includeOwnedDevicesContext)
                    },
                    onOpenModelSheet = {
                        haptics.selectionTick()
                        keyboardController?.hide()
                        showModelSheet = true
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
                    onSend = { submitTextAndImages(inputText, pendingImages) },
                    onStop = {
                        haptics.selectionTick()
                        onCancelGeneration()
                    },
                )
            }
        }
    }

    if (showModelSheet) {
        AiChatModelAndThinkingSheet(
            currentModelId = currentModelId,
            availableModels = availableModels,
            thinkingLevel = thinkingLevel,
            useGrounding = useGrounding,
            hasGeminiApiKey = hasGeminiApiKey,
            isLoadingModels = isLoadingModels,
            onSelectModel = { modelId ->
                haptics.selectionTick()
                onSelectModel(modelId)
            },
            onSelectThinkingLevel = { level ->
                haptics.selectionTick()
                onSelectThinkingLevel(level)
            },
            onToggleGrounding = { enabled ->
                haptics.selectionTick()
                onToggleGrounding(enabled)
            },
            onFetchModels = {
                haptics.selectionTick()
                onFetchModels()
            },
            onOpenSettings = onOpenSettings,
            onDismiss = { showModelSheet = false },
        )
    }
}

@Composable
private fun AiChatTopBar(
    compactModelLabel: String,
    thinkingLevel: GeminiThinkingLevel,
    useGrounding: Boolean,
    showNewChatAction: Boolean,
    onBack: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenModelSheet: () -> Unit,
    onNewChat: () -> Unit,
) {
    val iconTint = MaterialTheme.colorScheme.onSurface
    val circleBg = MaterialTheme.colorScheme.surfaceContainerHigh

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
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
            icon = AppIcons.TwoLineMenu,
            contentDescription = "履歴メニューを開く",
            onClick = onOpenMenu,
            containerColor = circleBg,
            contentColor = iconTint,
            triggerHaptic = false,
            modifier = Modifier.testTag("ai_chat_menu_button"),
        )

        // Centered interactive Gemini Model + Thinking selector pill
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                onClick = onOpenModelSheet,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("ai_chat_model_selector_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = AppIcons.GeminiSparkle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = compactModelLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 132.dp),
                    )
                    if (thinkingLevel != GeminiThinkingLevel.AUTO || useGrounding) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                    Icon(
                        imageVector = AppIcons.ExpandMore,
                        contentDescription = "モデルと推論の設定を開く",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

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
        } else {
            Spacer(modifier = Modifier.width(48.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiChatEmptyHero(
    hasGeminiApiKey: Boolean,
    onOpenSettings: () -> Unit,
    onSelectStarterPrompt: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp)
            .testTag("ai_chat_empty_hero"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AppIcons.GeminiSparkle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "こんにちは",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "ガジェットの比較や選び方を何でも聞いてください",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        if (!hasGeminiApiKey) {
            Surface(
                onClick = onOpenSettings,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("ai_chat_setup_key_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = AppIcons.Key,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "設定でAPIキーを入力",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AI_CHAT_STARTER_PROMPTS.forEachIndexed { index, starter ->
                Surface(
                    onClick = { onSelectStarterPrompt(starter.prompt) },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ai_chat_starter_prompt_$index"),
                ) {
                    Text(
                        text = starter.label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun UserMessageItem(
    message: AiChatMessageEntity,
) {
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
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.widthIn(max = 310.dp),
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 24.sp),
                    color = MaterialTheme.colorScheme.onSurface,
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
    val textColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val codeBgColor = MaterialTheme.colorScheme.surfaceContainerHigh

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
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = if (isDark) 0.56f else 0.82f),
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

        val sources = message.sources
        if (sources.isNotEmpty()) {
            SourceLinksRow(
                sources = sources,
                onOpenSourceUrl = onOpenSourceUrl,
            )
        }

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
    onOpenSourceUrl: (String) -> Unit,
) {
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
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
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
    glowEnabled: Boolean,
    explicitStage: String?,
    includeOwnedDevices: Boolean,
    useGrounding: Boolean,
    thinkingLevel: GeminiThinkingLevel,
) {
    val statusText = when {
        !explicitStage.isNullOrBlank() -> explicitStage
        useGrounding -> "Web検索で調査中…"
        thinkingLevel == GeminiThinkingLevel.HIGH -> "じっくり熟考中…"
        includeOwnedDevices -> "手持ち端末を参照中…"
        else -> "考え中…"
    }
    val dotColor = MaterialTheme.colorScheme.onSurface
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("ai_thinking_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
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
                fadeIn(tween(durationMillis = 220, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(durationMillis = 160, easing = FastOutSlowInEasing))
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
    thinkingLevel: GeminiThinkingLevel,
    useGrounding: Boolean,
    onToggleOwnedDevices: () -> Unit,
    onOpenModelSheet: () -> Unit,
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

    val cardBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val iconColor = MaterialTheme.colorScheme.onSurfaceVariant
    val placeholderColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
            .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Pending photo thumbnails preview strip above the composer card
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
                                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.72f))
                                .clickable { onRemovePendingImage(img.id) }
                                .testTag("ai_chat_remove_image_${img.id}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AppIcons.Close,
                                contentDescription = "画像を削除",
                                tint = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }

        // Floating 2-row Gemini composer card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .neuralGlowBorder(
                    cornerRadius = 28.dp,
                    active = showFocusGlow,
                    intensity = glowIntensity,
                    angleDegrees = sweepAngle,
                    isDark = isDark,
                    glowEnabled = glowEnabled,
                )
                .clip(RoundedCornerShape(28.dp))
                .background(cardBg)
                .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Row 1: Expandable text input
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 28.dp)
                    .padding(end = 6.dp),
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
                    maxLines = 5,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { onFocusChanged(it.isFocused) }
                        .testTag("ai_chat_text_input"),
                )
            }

            // Row 2: Controls (+ photo, device context chip, mode/thinking chip | Mic & Send/Stop)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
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

                // Compact scrollable chips row
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (ownedDeviceCount > 0) {
                        val chipBg = if (includeOwnedDevices) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        }
                        val chipFg = if (includeOwnedDevices) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            onClick = onToggleOwnedDevices,
                            shape = CircleShape,
                            color = chipBg,
                            contentColor = chipFg,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("ai_chat_device_context_toggle"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (includeOwnedDevices) AppIcons.Check else AppIcons.Devices,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "手持ち端末",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // Thinking / Web search quick mode chip
                    val modeActive = thinkingLevel != GeminiThinkingLevel.AUTO || useGrounding
                    val modeLabel = buildString {
                        append(
                            if (thinkingLevel == GeminiThinkingLevel.AUTO) {
                                "思考:自動"
                            } else {
                                "思考:${thinkingLevel.label}"
                            },
                        )
                        if (useGrounding) append("・Web")
                    }
                    Surface(
                        onClick = onOpenModelSheet,
                        shape = CircleShape,
                        color = if (modeActive) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                        contentColor = if (modeActive) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ai_chat_composer_mode_chip"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (useGrounding) AppIcons.Public else AppIcons.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = modeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Right actions: Stop while generating, else Mic + animated Send
                if (isGenerating) {
                    val stopInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = onStop,
                        interactionSource = stopInteraction,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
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
