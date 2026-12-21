package com.amiami.gadgethub.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.amiami.gadgethub.MainActivity
import com.amiami.gadgethub.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Material 3 Expressive home-screen widget displaying the return-target countdown.
 * Uses [SizeMode.Exact] to avoid multi-size RemoteViews IPC bloat and HyperOS/AOSP resize blanks.
 */
class ReturnCountdownWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = runCatching {
            WidgetDataLoader.loadCountdownSnapshot(context)
        }.getOrElse {
            CountdownWidgetSnapshot(
                label = "返却予定",
                dateIso = "",
                formattedDate = "",
                daysRemaining = null,
                progressFraction = 0f,
                remainingWeeksLabel = null,
            )
        }

        val openIntent = com.amiami.gadgethub.util.AppDeepLinks.createIntent(
            context = context,
            destination = com.amiami.gadgethub.util.AppDeepLinkDestination.ReturnSettings,
        )

        provideContent {
            GadgetGlanceTheme {
                val size = LocalSize.current
                val layout = WidgetLayoutResolver.resolveCountdownLayout(
                    widthDp = size.width.value,
                    heightDp = size.height.value,
                )
                CountdownWidgetRoot(
                    snapshot = snapshot,
                    layout = layout,
                    openIntent = openIntent,
                )
            }
        }
    }

    companion object {
        val KEY_REFRESH_NONCE = longPreferencesKey("countdown_refresh_nonce")
    }
}

@Composable
private fun CountdownWidgetRoot(
    snapshot: CountdownWidgetSnapshot,
    layout: CountdownWidgetLayout,
    openIntent: Intent,
) {
    val openAction = actionStartActivity(openIntent)
    val days = snapshot.daysRemaining
    val primaryReadout = when {
        days == null -> "未設定"
        days > 0L -> "${days}日"
        days == 0L -> "本日"
        else -> "${-days}日超過"
    }
    val subStatus = when {
        days == null -> "タップして設定"
        days > 0L -> "残り"
        days == 0L -> "当日"
        else -> "超過"
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.surface)
            .clickable(openAction)
            .padding(if (layout == CountdownWidgetLayout.COMPACT) 10.dp else 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (layout) {
            CountdownWidgetLayout.COMPACT -> {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = GlanceModifier
                            .size(32.dp)
                            .cornerRadius(16.dp)
                            .background(GlanceTheme.colors.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_event),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
                            modifier = GlanceModifier.size(18.dp),
                        )
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    Column(
                        modifier = GlanceModifier.defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = snapshot.label,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                        Text(
                            text = if (snapshot.formattedDate.isNotEmpty()) snapshot.formattedDate else "タップして設定",
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 10.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                    Spacer(GlanceModifier.width(6.dp))
                    Box(
                        modifier = GlanceModifier
                            .cornerRadius(16.dp)
                            .background(GlanceTheme.colors.primaryContainer)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = primaryReadout,
                            style = TextStyle(
                                color = GlanceTheme.colors.onPrimaryContainer,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }

            CountdownWidgetLayout.SQUARE -> {
                Column(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .size(24.dp)
                                .cornerRadius(12.dp)
                                .background(GlanceTheme.colors.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                provider = ImageProvider(R.drawable.ic_widget_event),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
                                modifier = GlanceModifier.size(14.dp),
                            )
                        }
                        Spacer(GlanceModifier.width(6.dp))
                        Text(
                            text = snapshot.label,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight(),
                        )
                    }
                    Spacer(GlanceModifier.height(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight()
                            .cornerRadius(18.dp)
                            .background(GlanceTheme.colors.primaryContainer)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Column(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = primaryReadout,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onPrimaryContainer,
                                    fontSize = if (days != null) 28.sp else 18.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                maxLines = 1,
                            )
                            Text(
                                text = if (snapshot.formattedDate.isNotEmpty()) {
                                    snapshot.formattedDate
                                } else {
                                    "タップして目標日を設定"
                                },
                                style = TextStyle(
                                    color = GlanceTheme.colors.onPrimaryContainer,
                                    fontSize = 11.sp,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                    if (days != null) {
                        Spacer(GlanceModifier.height(8.dp))
                        WidgetRoundedProgressBar(progress = snapshot.progressFraction)
                    }
                }
            }

            CountdownWidgetLayout.WIDE -> {
                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = GlanceModifier
                            .fillMaxHeight()
                            .width(104.dp)
                            .cornerRadius(20.dp)
                            .background(GlanceTheme.colors.primaryContainer)
                            .padding(10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = subStatus,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onPrimaryContainer,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                maxLines = 1,
                            )
                            Spacer(GlanceModifier.height(2.dp))
                            Text(
                                text = primaryReadout,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onPrimaryContainer,
                                    fontSize = if (days != null) 26.sp else 16.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                maxLines = 1,
                            )
                        }
                    }

                    Spacer(GlanceModifier.width(12.dp))

                    Column(
                        modifier = GlanceModifier.defaultWeight(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = GlanceModifier
                                    .size(22.dp)
                                    .cornerRadius(11.dp)
                                    .background(GlanceTheme.colors.secondaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    provider = ImageProvider(R.drawable.ic_widget_event),
                                    contentDescription = null,
                                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
                                    modifier = GlanceModifier.size(13.dp),
                                )
                            }
                            Spacer(GlanceModifier.width(6.dp))
                            Text(
                                text = snapshot.label,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurface,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                maxLines = 1,
                                modifier = GlanceModifier.defaultWeight(),
                            )
                        }

                        Spacer(GlanceModifier.height(4.dp))

                        Text(
                            text = if (snapshot.formattedDate.isNotEmpty()) {
                                "目標日 ${snapshot.formattedDate}"
                            } else {
                                "タップして返却予定日を設定"
                            },
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 11.sp,
                            ),
                            maxLines = 1,
                        )

                        if (days != null) {
                            Spacer(GlanceModifier.height(8.dp))
                            WidgetRoundedProgressBar(progress = snapshot.progressFraction)
                            snapshot.remainingWeeksLabel?.let { weeks ->
                                Spacer(GlanceModifier.height(6.dp))
                                Box(
                                    modifier = GlanceModifier
                                        .cornerRadius(10.dp)
                                        .background(GlanceTheme.colors.surfaceVariant)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = weeks,
                                        style = TextStyle(
                                            color = GlanceTheme.colors.onSurfaceVariant,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        maxLines = 1,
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

@Composable
private fun WidgetRoundedProgressBar(progress: Float) {
    val clamped = progress.coerceIn(0.06f, 1f)
    val filledSegments = (clamped * 20f).toInt().coerceIn(1, 20)
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(8.dp)
            .cornerRadius(4.dp)
            .background(GlanceTheme.colors.surfaceVariant),
    ) {
        Box(
            modifier = GlanceModifier
                .fillMaxHeight()
                .width((filledSegments * 8).dp)
                .cornerRadius(4.dp)
                .background(GlanceTheme.colors.primary),
        ) {}
        Spacer(GlanceModifier.defaultWeight())
    }
}

class ReturnCountdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ReturnCountdownWidget()

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        // GlanceAppWidgetReceiver.onAppWidgetOptionsChanged already invokes goAsync();
        // calling goAsync() a second time returns null and would crash on finish().
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val glanceId = GlanceAppWidgetManager(appContext).getGlanceIdBy(appWidgetId)
                updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[ReturnCountdownWidget.KEY_REFRESH_NONCE] = System.currentTimeMillis()
                    }
                }
                ReturnCountdownWidget().update(appContext, glanceId)
            } catch (_: Exception) {
                // Ignore transient widget ID removal races
            }
        }
    }
}
