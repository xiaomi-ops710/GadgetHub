package com.amiami.gadgethub.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.amiami.gadgethub.util.AppDeepLinkDestination
import com.amiami.gadgethub.util.AppDeepLinks

/**
 * Widget 1: M3E Return Countdown Widget supporting 2x1, 2x2, and 4x2 responsive layouts.
 */
class ReturnCountdownWidget : GlanceAppWidget() {

    companion object {
        private val SIZE_2X1 = DpSize(120.dp, 64.dp)
        private val SIZE_2X2 = DpSize(130.dp, 130.dp)
        private val SIZE_4X2 = DpSize(260.dp, 120.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(SIZE_2X1, SIZE_2X2, SIZE_4X2),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetDataLoader.loadReturnSnapshot(context)
        val openAction = actionStartActivity(
            AppDeepLinks.createIntent(context, AppDeepLinkDestination.ReturnSettings),
        )
        provideContent {
            GadgetGlanceTheme {
                ReturnCountdownContent(
                    snapshot = snapshot,
                    onTap = openAction,
                )
            }
        }
    }
}

@Composable
private fun ReturnCountdownContent(
    snapshot: ReturnWidgetSnapshot,
    onTap: androidx.glance.action.Action,
) {
    val size = LocalSize.current
    val isCompactBar = size.height < 100.dp
    val isWide = size.width >= 220.dp

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.widgetBackground)
            .clickable(onTap)
            .padding(if (isCompactBar) 12.dp else 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (!snapshot.isEnabled || snapshot.daysRemaining == null) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(12.dp)
                        .background(GlanceTheme.colors.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "返却カウントダウン",
                        style = TextStyle(
                            color = GlanceTheme.colors.onSecondaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        maxLines = 1,
                    )
                }
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = "タップして返却日を設定",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = if (isCompactBar) 13.sp else 15.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 2,
                )
            }
            return@Box
        }

        val days = snapshot.daysRemaining
        val dayNumberText = when {
            days > 0L -> "$days"
            days == 0L -> "0"
            else -> "+${-days}"
        }
        val dayCaptionText = when {
            days > 0L -> "日"
            days == 0L -> "今日"
            else -> "日経過"
        }

        when {
            isCompactBar -> {
                // 2x1 compact M3E pill layout
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = snapshot.targetLabel,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                        Text(
                            text = snapshot.formattedDate,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 11.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .cornerRadius(16.dp)
                            .background(GlanceTheme.colors.primaryContainer)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = if (days > 0L) "あと${days}日" else if (days == 0L) "本日" else "${-days}日超過",
                            style = TextStyle(
                                color = GlanceTheme.colors.onPrimaryContainer,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }

            isWide -> {
                // 4x2 Expressive two-column card
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = GlanceModifier.defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .cornerRadius(12.dp)
                                .background(GlanceTheme.colors.secondaryContainer)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "返却予定日",
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSecondaryContainer,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                maxLines = 1,
                            )
                        }
                        Spacer(modifier = GlanceModifier.height(8.dp))
                        Text(
                            text = snapshot.targetLabel,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                        Spacer(modifier = GlanceModifier.height(2.dp))
                        Text(
                            text = snapshot.formattedDate,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 12.sp,
                            ),
                            maxLines = 1,
                        )
                        Spacer(modifier = GlanceModifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = snapshot.progressRatio,
                            modifier = GlanceModifier.fillMaxWidth().height(6.dp),
                            color = GlanceTheme.colors.primary,
                            backgroundColor = GlanceTheme.colors.surfaceVariant,
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(14.dp))
                    Column(
                        modifier = GlanceModifier
                            .cornerRadius(20.dp)
                            .background(GlanceTheme.colors.primaryContainer)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = if (days > 0L) "あと" else "返却日",
                            style = TextStyle(
                                color = GlanceTheme.colors.onPrimaryContainer,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = dayNumberText,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onPrimaryContainer,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                maxLines = 1,
                            )
                            Spacer(modifier = GlanceModifier.width(2.dp))
                            Text(
                                text = dayCaptionText,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onPrimaryContainer,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            else -> {
                // 2x2 Expressive Square Card
                Column(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = snapshot.targetLabel,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = if (days > 0L) "あと " else "",
                            style = TextStyle(
                                color = GlanceTheme.colors.primary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Text(
                            text = dayNumberText,
                            style = TextStyle(
                                color = GlanceTheme.colors.primary,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                        Spacer(modifier = GlanceModifier.width(2.dp))
                        Text(
                            text = dayCaptionText,
                            style = TextStyle(
                                color = GlanceTheme.colors.primary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = snapshot.formattedDate,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 11.sp,
                        ),
                        maxLines = 1,
                    )
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = snapshot.progressRatio,
                        modifier = GlanceModifier.fillMaxWidth().height(5.dp),
                        color = GlanceTheme.colors.primary,
                        backgroundColor = GlanceTheme.colors.surfaceVariant,
                    )
                }
            }
        }
    }
}

class ReturnCountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ReturnCountdownWidget()
}
