package com.amiami.gadgethub.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.ui.haptics.rememberAppHaptics
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.icons.AudioIcons
import com.amiami.gadgethub.ui.icons.PcIcons
import com.amiami.gadgethub.ui.icons.WatchIcons

/**
 * Quiet, understated pill button for triggering AI spec completion without loud rainbow banners.
 * Preserves a full 48.dp minimum touch target while staying visually compact (~32.dp height).
 */
@Composable
fun SubtleAiCompleteChip(
    isConfigured: Boolean,
    onClick: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
    modifier: Modifier = Modifier,
) {
    val label = if (isConfigured) "AIで補完" else "AI設定"
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            border = BorderStroke(0.75.dp, borderColor),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = AppIcons.GeminiSparkle,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = contentColor,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Quiet inline progress row shown while AI spec completion is running on Device Detail screens.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SubtleAiCompletingRow(
    statusText: String,
    onCancel: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    secondaryColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LoadingIndicator(
                color = contentColor,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = secondaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onCancel)
                    .testTag("detail_ai_cancel"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "中止",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = contentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

/**
 * Circular icon-only Edit button placed cleanly alongside primary actions ("比較へ送る")
 * so TopAppBars stay uncluttered while Edit remains one tap away with a 48.dp touch target.
 */
@Composable
fun DetailCircleEditButton(
    onClick: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    borderColor: Color? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            border = borderColor?.let { BorderStroke(0.8.dp, it) },
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = AppIcons.Edit,
                    contentDescription = "端末情報を編集",
                    tint = contentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/**
 * Context-aware action menu shown when tapping a device's image or illustration artwork.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceArtworkActionSheet(
    device: DeviceEntity,
    onDismiss: () -> Unit,
    onEditIllustration: () -> Unit,
    onPickPhoto: () -> Unit,
    onCutoutPhoto: () -> Unit,
    onChangeStyle: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberAppHaptics()

    data class ArtworkAction(
        val icon: ImageVector,
        val title: String,
        val subtitle: String,
        val tag: String,
        val onClick: () -> Unit,
    )

    val actions = when {
        device.hasLocalPhotoImage -> listOf(
            ArtworkAction(
                icon = AppIcons.ContentCut,
                title = "背景を切り抜く",
                subtitle = "白背景・隙間透過・タップ透過で切り抜き調整",
                tag = "detail_artwork_action_cutout",
                onClick = onCutoutPhoto,
            ),
            ArtworkAction(
                icon = AppIcons.PhotoLibrary,
                title = "写真を変更",
                subtitle = "ギャラリーや画像URLから別の写真を選ぶ",
                tag = "detail_artwork_action_photo",
                onClick = onPickPhoto,
            ),
            ArtworkAction(
                icon = AppIcons.Brush,
                title = "イラストに変更",
                subtitle = "端末イラストプリセットを作成・カスタマイズ",
                tag = "detail_artwork_action_illustration",
                onClick = onEditIllustration,
            ),
            ArtworkAction(
                icon = AppIcons.Style,
                title = "スタイル（見た目）を変更",
                subtitle = "標準 / Nothing OS / ColorOS / HyperOS",
                tag = "detail_artwork_action_style",
                onClick = onChangeStyle,
            ),
        )

        device.isIllustrationPreset -> listOf(
            ArtworkAction(
                icon = AppIcons.Brush,
                title = "イラストを調整",
                subtitle = "形状・カラー・カメラ・アクセントを編集",
                tag = "detail_artwork_action_illustration",
                onClick = onEditIllustration,
            ),
            ArtworkAction(
                icon = AppIcons.PhotoLibrary,
                title = "写真を選ぶ",
                subtitle = "ギャラリーや画像URLから写真を設定",
                tag = "detail_artwork_action_photo",
                onClick = onPickPhoto,
            ),
            ArtworkAction(
                icon = AppIcons.Style,
                title = "スタイル（見た目）を変更",
                subtitle = "標準 / Nothing OS / ColorOS / HyperOS",
                tag = "detail_artwork_action_style",
                onClick = onChangeStyle,
            ),
        )

        else -> listOf(
            ArtworkAction(
                icon = AppIcons.PhotoLibrary,
                title = "写真を選ぶ",
                subtitle = "ギャラリーや画像URLから写真を追加",
                tag = "detail_artwork_action_photo",
                onClick = onPickPhoto,
            ),
            ArtworkAction(
                icon = AppIcons.Brush,
                title = "イラストを作成",
                subtitle = "端末イラストプリセットをカスタマイズ",
                tag = "detail_artwork_action_illustration",
                onClick = onEditIllustration,
            ),
            ArtworkAction(
                icon = AppIcons.Style,
                title = "スタイル（見た目）を変更",
                subtitle = "標準 / Nothing OS / ColorOS / HyperOS",
                tag = "detail_artwork_action_style",
                onClick = onChangeStyle,
            ),
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("detail_artwork_action_sheet"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "見た目・画像の操作",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                actions.forEachIndexed { idx, item ->
                    val shape = segmentedItemShape(idx, actions.size)
                    Surface(
                        shape = shape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .clickable {
                                haptics.selectionTick()
                                onDismiss()
                                item.onClick()
                            }
                            .testTag(item.tag),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = AppIcons.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/**
 * Maps smartphone / tablet spec row keys to official Material Symbols Rounded icons
 * so Standard and ColorOS detail rows have consistent visual hierarchy across all 5 categories.
 */
fun mobileSpecIconForKey(key: String, category: DeviceCategory): ImageVector = when (key) {
    "os" -> AppIcons.Apps
    "display" -> if (category == DeviceCategory.TABLET) AppIcons.Tablet else AppIcons.Smartphone
    "soc" -> AppIcons.Memory
    "camera" -> AppIcons.PhotoCamera
    "memory" -> PcIcons.Storage
    "battery" -> AudioIcons.BatteryFull
    "charging" -> AudioIcons.Bolt
    "weight" -> AudioIcons.Scale
    "sim" -> WatchIcons.SignalCellular
    "felica" -> WatchIcons.Contactless
    "speaker" -> AppIcons.Speaker
    "water" -> AudioIcons.WaterDrop
    "price" -> AppIcons.Payments
    else -> AppIcons.Info
}
