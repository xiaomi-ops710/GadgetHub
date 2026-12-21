package com.amiami.gadgethub.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.amiami.gadgethub.util.AppDeepLinkDestination
import com.amiami.gadgethub.util.AppDeepLinks

/**
 * Widget 2: Reconfigurable M3E Device Mini Spec Card Widget (2x2 / 4x2 / 4x3 responsive).
 * Supports multiple widget instances each bound to a different device via [DeviceWidgetConfigActivity].
 */
class DeviceMiniSpecWidget : GlanceAppWidget() {

    companion object {
        private val SIZE_2X2 = DpSize(130.dp, 130.dp)
        private val SIZE_4X2 = DpSize(260.dp, 130.dp)
        private val SIZE_4X3 = DpSize(260.dp, 200.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(SIZE_2X2, SIZE_4X2, SIZE_4X3),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = runCatching {
            GlanceAppWidgetManager(context).getAppWidgetId(id)
        }.getOrDefault(-1)

        val snapshot = WidgetDataLoader.loadDeviceMiniSnapshot(context, appWidgetId)
        val openIntent = if (snapshot.device != null) {
            AppDeepLinks.createIntent(context, AppDeepLinkDestination.DeviceDetail(snapshot.device.id))
        } else {
            AppDeepLinks.createIntent(context, AppDeepLinkDestination.AddDevice())
        }
        val tapAction = actionStartActivity(openIntent)

        provideContent {
            GadgetGlanceTheme {
                DeviceMiniSpecContent(
                    snapshot = snapshot,
                    onTap = tapAction,
                )
            }
        }
    }
}

@Composable
private fun DeviceMiniSpecContent(
    snapshot: DeviceMiniWidgetSnapshot,
    onTap: androidx.glance.action.Action,
) {
    val size = LocalSize.current
    val isWide = size.width >= 220.dp
    val isTall = size.height >= 180.dp
    val device = snapshot.device

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.widgetBackground)
            .clickable(onTap)
            .padding(14.dp),
    ) {
        if (device == null) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "ミニスペックカード",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = "端末を登録すると表示されます",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 12.sp,
                    ),
                    maxLines = 2,
                )
            }
            return@Box
        }

        if (!isWide) {
            // 2x2 Compact Square Spec Card
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    snapshot.artworkBitmap?.let { bmp ->
                        Box(
                            modifier = GlanceModifier
                                .size(48.dp)
                                .cornerRadius(14.dp)
                                .background(GlanceTheme.colors.secondaryContainer)
                                .padding(4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                provider = ImageProvider(bmp),
                                contentDescription = device.name,
                                contentScale = ContentScale.Fit,
                                modifier = GlanceModifier.fillMaxSize(),
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(8.dp))
                    }
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Box(
                            modifier = GlanceModifier
                                .cornerRadius(8.dp)
                                .background(GlanceTheme.colors.primaryContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = device.statusEnum.label,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onPrimaryContainer,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                maxLines = 1,
                            )
                        }
                        Spacer(modifier = GlanceModifier.height(3.dp))
                        Text(
                            text = device.name,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 2,
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.height(8.dp))
                val compactSub = listOf(snapshot.socLine, snapshot.memLine, snapshot.osLine)
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("\n")
                if (compactSub.isNotBlank()) {
                    Text(
                        text = compactSub,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 11.sp,
                        ),
                        maxLines = 2,
                    )
                }
            }
        } else {
            // 4x2 or 4x3 Wide Expressive Bento Spec Card
            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (snapshot.artworkBitmap != null) {
                    Box(
                        modifier = GlanceModifier
                            .width(if (isTall) 92.dp else 76.dp)
                            .fillMaxHeight()
                            .cornerRadius(18.dp)
                            .background(GlanceTheme.colors.secondaryContainer)
                            .padding(8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            provider = ImageProvider(snapshot.artworkBitmap),
                            contentDescription = device.name,
                            contentScale = ContentScale.Fit,
                            modifier = GlanceModifier.fillMaxSize(),
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(12.dp))
                }
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = GlanceModifier
                                .cornerRadius(10.dp)
                                .background(GlanceTheme.colors.primaryContainer)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = device.statusEnum.label,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onPrimaryContainer,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                maxLines = 1,
                            )
                        }
                        if (snapshot.osLine.isNotBlank()) {
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            Text(
                                text = snapshot.osLine,
                                style = TextStyle(
                                    color = GlanceTheme.colors.primary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = device.name,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = if (isTall) 17.sp else 15.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                    Spacer(modifier = GlanceModifier.height(6.dp))

                    val specPairs = buildList {
                        if (snapshot.socLine.isNotBlank()) add("SoC" to snapshot.socLine)
                        if (snapshot.memLine.isNotBlank()) add("構成" to snapshot.memLine)
                        if (snapshot.batteryLine.isNotBlank()) add("電池" to snapshot.batteryLine)
                        if (isTall && snapshot.displayLine.isNotBlank()) add("画面" to snapshot.displayLine)
                    }.take(if (isTall) 4 else 2)

                    specPairs.forEach { (label, value) ->
                        Row(
                            modifier = GlanceModifier.fillMaxWidth().padding(vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "$label: ",
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                maxLines = 1,
                            )
                            Text(
                                text = value,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurface,
                                    fontSize = 11.sp,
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

class DeviceMiniSpecWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DeviceMiniSpecWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { id ->
            WidgetPreferencesStore.removeWidgetBinding(context, id)
        }
    }
}
