package com.amiami.gadgethub.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.AccentColorPreset
import com.amiami.gadgethub.ui.components.expressivePressScale
import com.amiami.gadgethub.ui.icons.AppIcons
import com.amiami.gadgethub.ui.theme.accentPaletteFor

@Composable
internal fun WallpaperColorSummaryCard(
    onSwitchToBasic: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = scheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSwitchToBasic)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TriToneCircleSwatch(
                topColor = scheme.primaryContainer,
                bottomLeftColor = scheme.tertiary,
                bottomRightColor = scheme.primary,
                selected = true,
                ringColor = scheme.primary,
                size = 48.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "壁紙から自動抽出",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.onSurface,
                )
                Text(
                    text = "端末のDynamic Colorを反映中",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun BasicAccentColorPager(
    selectedPreset: AccentColorPreset,
    onSelectPreset: (AccentColorPreset) -> Unit,
) {
    val pages = remember { AccentColorPreset.entries.chunked(4) }
    val selectedPageIndex = remember(selectedPreset) {
        pages.indexOfFirst { selectedPreset in it }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(
        initialPage = selectedPageIndex,
        pageCount = { pages.size },
    )

    LaunchedEffect(selectedPageIndex) {
        if (pagerState.currentPage != selectedPageIndex) {
            pagerState.animateScrollToPage(selectedPageIndex)
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_basic_color_pager"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 12.dp),
                pageSpacing = 10.dp,
                modifier = Modifier.fillMaxWidth(),
            ) { pageIndex ->
                val items = pages[pageIndex]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items.forEach { preset ->
                        val palette = accentPaletteFor(preset)
                        val isSelected = preset == selectedPreset
                        AccentSwatchTile(
                            label = preset.label,
                            topColor = palette.swatchTop,
                            bottomLeftColor = palette.swatchBottomLeft,
                            bottomRightColor = palette.swatchBottomRight,
                            selected = isSelected,
                            onClick = { onSelectPreset(preset) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("accent_swatch_${preset.name.lowercase()}"),
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(pages.size) { idx ->
                    val isCurrent = pagerState.currentPage == idx
                    val dotWidth by animateDpAsState(
                        targetValue = if (isCurrent) 16.dp else 6.dp,
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "swatch_page_dot_w_$idx",
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "swatch_page_dot_c_$idx",
                    )
                    Box(
                        modifier = Modifier
                            .width(dotWidth)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AccentSwatchTile(
    label: String,
    topColor: Color,
    bottomLeftColor: Color,
    bottomRightColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val tileShape = RoundedCornerShape(20.dp)
    val tileBg by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "swatch_tile_bg",
    )

    Column(
        modifier = modifier
            .expressivePressScale(interactionSource, pressedScale = 0.94f)
            .minimumInteractiveComponentSize()
            .clip(tileShape)
            .background(tileBg)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick,
            )
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
                contentDescription = label
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TriToneCircleSwatch(
            topColor = topColor,
            bottomLeftColor = bottomLeftColor,
            bottomRightColor = bottomRightColor,
            selected = selected,
            ringColor = MaterialTheme.colorScheme.primary,
            size = 48.dp,
        )
        Text(
            text = label.replace(" ", "\n").lines().first(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TriToneCircleSwatch(
    topColor: Color,
    bottomLeftColor: Color,
    bottomRightColor: Color,
    selected: Boolean,
    ringColor: Color,
    size: Dp,
) {
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (selected) {
                        Modifier.border(width = 2.5.dp, color = ringColor, shape = CircleShape)
                    } else {
                        Modifier
                    },
                )
                .padding(if (selected) 4.dp else 2.dp)
                .clip(CircleShape),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val diameter = this.size.minDimension
                val topLeft = Offset((this.size.width - diameter) / 2f, (this.size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)

                drawArc(
                    color = topColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                )
                drawArc(
                    color = bottomLeftColor,
                    startAngle = 90f,
                    sweepAngle = 90f,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                )
                drawArc(
                    color = bottomRightColor,
                    startAngle = 0f,
                    sweepAngle = 90f,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize,
                )
            }
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(ringColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}
