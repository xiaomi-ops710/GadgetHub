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
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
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
 * Scrollable Material 3 Expressive widget listing ALL owned smartphones.
 * Uses [SizeMode.Exact] to eliminate multi-size Bitmap IPC blowup and resize blanking,
 * and gives the header title [GlanceModifier.defaultWeight] so the circular `+` button
 * never clips at narrow widths.
 */
class OwnedSmartphonesWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = runCatching {
            WidgetDataLoader.loadOwnedSmartphonesSnapshot(context.applicationContext)
        }.getOrElse {
            OwnedSmartphonesWidgetSnapshot(phones = emptyList())
        }

        val addIntent = com.amiami.gadgethub.util.AppDeepLinks.createIntent(
            context = context,
            destination = com.amiami.gadgethub.util.AppDeepLinkDestination.AddDevice(
                com.amiami.gadgethub.data.DeviceCategory.SMARTPHONE,
            ),
        )

        val openDevicesIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        provideContent {
            GadgetGlanceTheme {
                val size = LocalSize.current
                val layoutSpec = WidgetLayoutResolver.resolveOwnedListLayout(
                    phoneCount = snapshot.phones.size,
                    widthDp = size.width.value,
                )
                OwnedSmartphonesWidgetRoot(
                    context = context,
                    snapshot = snapshot,
                    layoutSpec = layoutSpec,
                    addIntent = addIntent,
                    openDevicesIntent = openDevicesIntent,
                )
            }
        }
    }

    companion object {
        val KEY_REFRESH_NONCE = longPreferencesKey("owned_smartphones_refresh_nonce")
    }
}

@Composable
private fun OwnedSmartphonesWidgetRoot(
    context: Context,
    snapshot: OwnedSmartphonesWidgetSnapshot,
    layoutSpec: OwnedListLayoutSpec,
    addIntent: Intent,
    openDevicesIntent: Intent,
) {
    val phones = snapshot.phones

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.surface)
            .padding(12.dp),
    ) {
        // Header: icon + flexible weight title pill + unclippable fixed 34dp circular "+" button
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = GlanceModifier
                    .defaultWeight()
                    .cornerRadius(16.dp)
                    .background(GlanceTheme.colors.secondaryContainer)
                    .clickable(actionStartActivity(openDevicesIntent))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_smartphone),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
                    modifier = GlanceModifier.size(15.dp),
                )
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    text = layoutSpec.headerTitle,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSecondaryContainer,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight(),
                )
            }

            Spacer(GlanceModifier.width(6.dp))

            Box(
                modifier = GlanceModifier
                    .size(34.dp)
                    .cornerRadius(17.dp)
                    .background(GlanceTheme.colors.primaryContainer)
                    .clickable(actionStartActivity(addIntent)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_add),
                    contentDescription = "端末を追加",
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimaryContainer),
                    modifier = GlanceModifier.size(18.dp),
                )
            }
        }

        Spacer(GlanceModifier.height(8.dp))

        if (phones.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(18.dp)
                    .background(GlanceTheme.colors.surfaceVariant)
                    .clickable(actionStartActivity(addIntent))
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "所持スマホがまだありません",
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(3.dp))
                    Text(
                        text = "右上の＋から追加できます",
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 11.sp,
                        ),
                        maxLines = 1,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = GlanceModifier.fillMaxSize(),
            ) {
                items(items = phones, itemId = { it.id }) { phone ->
                    val detailIntent = com.amiami.gadgethub.util.AppDeepLinks.createIntent(
                        context = context,
                        destination = com.amiami.gadgethub.util.AppDeepLinkDestination.DeviceDetail(phone.id),
                    )
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                    ) {
                        OwnedPhoneWidgetRow(
                            phone = phone,
                            showBadge = layoutSpec.showRowBadge,
                            showSubSpec = layoutSpec.showRowSubSpec,
                            detailIntent = detailIntent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnedPhoneWidgetRow(
    phone: OwnedSmartphoneRowSnapshot,
    showBadge: Boolean,
    showSubSpec: Boolean,
    detailIntent: Intent,
) {
    val specText = buildList {
        if (phone.socShort.isNotEmpty()) add(phone.socShort)
        if (phone.memShort.isNotEmpty()) add(phone.memShort)
        if (isEmpty() && phone.osShort.isNotEmpty()) add(phone.osShort)
    }.joinToString(" · ")

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(18.dp)
            .background(GlanceTheme.colors.surfaceVariant)
            .clickable(actionStartActivity(detailIntent))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier
                .size(38.dp)
                .cornerRadius(12.dp)
                .background(GlanceTheme.colors.surface)
                .padding(3.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (phone.thumbBitmap != null) {
                Image(
                    provider = ImageProvider(phone.thumbBitmap),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.fillMaxSize(),
                )
            } else {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_smartphone),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
                    modifier = GlanceModifier.size(18.dp),
                )
            }
        }

        Spacer(GlanceModifier.width(9.dp))

        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = phone.name,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            if (showSubSpec && specText.isNotEmpty()) {
                Spacer(GlanceModifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        provider = ImageProvider(
                            if (phone.socShort.isNotEmpty()) R.drawable.ic_widget_memory else R.drawable.ic_widget_storage,
                        ),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                        modifier = GlanceModifier.size(11.dp),
                    )
                    Spacer(GlanceModifier.width(4.dp))
                    Text(
                        text = specText,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 10.sp,
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight(),
                    )
                }
            }
        }

        if (showBadge && phone.roleBadge != null) {
            Spacer(GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .cornerRadius(10.dp)
                    .background(GlanceTheme.colors.primaryContainer)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(
                    text = phone.roleBadge,
                    style = TextStyle(
                        color = GlanceTheme.colors.onPrimaryContainer,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

class OwnedSmartphonesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OwnedSmartphonesWidget()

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
                        this[OwnedSmartphonesWidget.KEY_REFRESH_NONCE] = System.currentTimeMillis()
                    }
                }
                OwnedSmartphonesWidget().update(appContext, glanceId)
            } catch (_: Exception) {
                // Ignore transient widget ID removal races
            }
        }
    }
}
