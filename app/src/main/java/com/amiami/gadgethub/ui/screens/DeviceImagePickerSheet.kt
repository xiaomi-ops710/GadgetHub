package com.amiami.gadgethub.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.ui.components.ExpressiveSettingsRow
import com.amiami.gadgethub.ui.components.segmentedItemShape
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.util.DeviceImageProcessor
import kotlinx.coroutines.launch

/**
 * Simple M3E bottom sheet for managing device artwork locally:
 * 1. Choose a photo via Android Photo Picker (`PickVisualMedia`, zero storage permissions)
 * 2. Cut out white background (when an image is already set)
 * 3. Remove the current image (when an image is already set)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DeviceImagePickerSheet(
    hasCurrentImage: Boolean,
    onDismiss: () -> Unit,
    onBitmapSelected: (Bitmap) -> Unit,
    onEditCurrentCutout: (() -> Unit)? = null,
    onOpenIllustrationBuilder: (() -> Unit)? = null,
    isIllustrationPreset: Boolean = false,
    onRemoveImage: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberAppHaptics()

    var isLoadingPhoto by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null && !isLoadingPhoto) {
            scope.launch {
                isLoadingPhoto = true
                loadError = null
                val result = DeviceImageProcessor.loadBitmapFromUri(context, uri)
                isLoadingPhoto = false
                result.onSuccess { bitmap ->
                    haptics.confirm()
                    onBitmapSelected(bitmap)
                }.onFailure { err ->
                    haptics.reject()
                    loadError = err.message ?: "画像の読み込みに失敗しました（${err::class.java.simpleName}）"
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isLoadingPhoto) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "端末の見た目を変更・追加",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "写真を選んで背景を切り抜くか、軽快なベクター端末イラストをカスタマイズできます。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                haptics.selectionTick()
                                loadError = null
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly,
                                    ),
                                )
                            },
                            enabled = !isLoadingPhoto,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("image_picker_launch_photo_picker"),
                        ) {
                            Icon(
                                imageVector = AppIcons.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("端末の写真を選ぶ（Photo Picker）")
                        }

                        if (onOpenIllustrationBuilder != null) {
                            androidx.compose.material3.FilledTonalButton(
                                onClick = {
                                    haptics.selectionTick()
                                    onOpenIllustrationBuilder()
                                },
                                enabled = !isLoadingPhoto,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("image_picker_open_illustration_builder"),
                            ) {
                                Icon(
                                    imageVector = AppIcons.Palette,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(if (isIllustrationPreset) "イラストをカスタマイズ" else "イラストを作る（軽量プリセット）")
                            }
                        }

                        if (loadError != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = loadError ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("image_picker_error_text"),
                                )
                            }
                        }
                    }
                }

                if (hasCurrentImage) {
                    val rowCount = if (onEditCurrentCutout != null) 2 else 1
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (onEditCurrentCutout != null) {
                            ExpressiveSettingsRow(
                                title = "背景を切り抜く",
                                subtitle = "白背景の透過・余白トリミングを調整",
                                leadingIcon = AppIcons.ContentCut,
                                shape = segmentedItemShape(0, rowCount),
                                onClick = {
                                    haptics.selectionTick()
                                    onEditCurrentCutout()
                                },
                                modifier = Modifier.testTag("image_picker_edit_cutout"),
                            )
                        }
                        ExpressiveSettingsRow(
                            title = if (isIllustrationPreset) "イラストをリセット" else "画像を削除",
                            subtitle = "ミニマル端末シルエットに戻す",
                            leadingIcon = AppIcons.Delete,
                            iconContainerColor = MaterialTheme.colorScheme.errorContainer,
                            iconTint = MaterialTheme.colorScheme.onErrorContainer,
                            shape = segmentedItemShape(rowCount - 1, rowCount),
                            onClick = {
                                haptics.reject()
                                onRemoveImage()
                            },
                            modifier = Modifier.testTag("image_picker_remove_image"),
                        )
                    }
                }
            }

            if (isLoadingPhoto) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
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
                                text = "写真を読み込んでいます...",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}
