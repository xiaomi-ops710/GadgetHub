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
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.util.AppDeepLinkDestination
import com.amiami.gadgethub.util.AppDeepLinks

/**
 * Widget 3: Scrollable M3E Owned Smartphones Collection Widget (no truncation limit).
 * Supports 2x3, 2x4, 4x2, 4x3, and 4x4 responsive sizes via Glance LazyColumn.
 */
class OwnedSmartphonesWidget : GlanceAppWidget() {

    companion object {
        private val SIZE_2X3 = DpSize(130.dp, 190.dp)
        private val SIZE_2X4 = DpSize(130.dp, 260.dp)
        private val SIZE_4X2 = DpSize(260.dp, 130.dp)
        private val SIZE_4X3 = DpSize(260.dp, 200.dp)
        private val SIZE_4X4 = DpSize(260.dp, 270.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(SIZE_2X3, SIZE_2X4, SIZE_4X2, SIZE_4X3, SIZE_4X4),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val phones = WidgetDataLoader.loadOwnedSmartphones(context)
        val addAction = actionStartActivity(
            AppDeepLinks.createIntent(context, AppDeepLinkDestination.AddDevice(DeviceCategory.SMARTPHONE)),
        )
        val detailActions = phones.associate { row ->
            row.id to actionStartActivity(
                AppDeepLinks.createIntent(context, AppDeepLinkDestination.DeviceDetail(row.id)),
            )
        }

        provideContent {
            GadgetGlanceTheme {
                OwnedSmartphonesContent(
                    phones = phones,
                    addAction = addAction,
                    detailActions = detailActions,
                )
            }
        }
    }
}

@Composable
private fun OwnedSmartphonesContent(
    phones: List<OwnedSmartphoneRowSnapshot>,
    addAction: androidx.glance.action.Action,
    detailActions: Map<Long, androidx.glance.action.Action>,
) {
    val size = LocalSize.current
    val isNarrow = size.width < 200.dp

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.widgetBackground)
            .padding(14.dp),
    ) {
        // M3E Header: Title badge + Add shortcut button
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = GlanceModifier
                    .cornerRadius(14.dp)
                    .background(GlanceTheme.colors.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "所持スマホ（${phones.size}台）",
                    style = TextStyle(
                        color = GlanceTheme.colors.onPrimaryContainer,
                        fontSize = if (isNarrow) 11.sp else 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
            Spacer(modifier = GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .size(34.dp)
                    .cornerRadius(17.dp)
                    .background(GlanceTheme.colors.secondaryContainer)
                    .clickable(addAction),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSecondaryContainer,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        if (phones.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(18.dp)
                    .background(GlanceTheme.colors.secondaryContainer)
                    .clickable(addAction)
                    .padding(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "タップしてスマホを追加",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSecondaryContainer,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 2,
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(items = phones, itemId = { it.id }) { phone ->
                    val rowAction = detailActions[phone.id] ?: addAction
                    Box(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .cornerRadius(16.dp)
                                .background(GlanceTheme.colors.surfaceVariant)
                                .clickable(rowAction)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (phone.thumbnail != null) {
                                Box(
                                    modifier = GlanceModifier
                                        .size(if (isNarrow) 34.dp else 40.dp)
                                        .cornerRadius(11.dp)
                                        .background(GlanceTheme.colors.widgetBackground)
                                        .padding(3.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        provider = ImageProvider(phone.thumbnail),
                                        contentDescription = phone.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = GlanceModifier.fillMaxSize(),
                                    )
                                }
                                Spacer(modifier = GlanceModifier.width(10.dp))
                            }
                            Column(modifier = GlanceModifier.defaultWeight()) {
                                Text(
                                    text = phone.name,
                                    style = TextStyle(
                                        color = GlanceTheme.colors.onSurface,
                                        fontSize = if (isNarrow) 12.sp else 13.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    maxLines = 1,
                                )
                                if (!isNarrow && phone.subtitle.isNotBlank()) {
                                    Text(
                                        text = phone.subtitle,
                                        style = TextStyle(
                                            color = GlanceTheme.colors.onSurfaceVariant,
                                            fontSize = 11.sp,
                                        ),
                                        maxLines = 1,
                                    )
                                }
                            }
                            if (!isNarrow && phone.roleBadge.isNotBlank()) {
                                Spacer(modifier = GlanceModifier.width(6.dp))
                                Box(
                                    modifier = GlanceModifier
                                        .cornerRadius(10.dp)
                                        .background(GlanceTheme.colors.primaryContainer)
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = phone.roleBadge,
                                        style = TextStyle(
                                            color = GlanceTheme.colors.onPrimaryContainer,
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

class OwnedSmartphonesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OwnedSmartphonesWidget()
}
