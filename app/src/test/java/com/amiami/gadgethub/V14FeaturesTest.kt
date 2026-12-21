package com.amiami.gadgethub

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.amiami.gadgethub.util.NewsWebUrlAction
import com.amiami.gadgethub.util.NewsWebUrlPolicy
import com.amiami.gadgethub.widget.CountdownWidgetLayout
import com.amiami.gadgethub.widget.DeviceMiniWidgetLayout
import com.amiami.gadgethub.widget.WidgetDataLoader
import com.amiami.gadgethub.widget.WidgetLayoutResolver
import com.amiami.gadgethub.widget.WidgetPreferencesStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class V14FeaturesTest {

    @Test
    fun widgetPreferencesStore_persistsMultipleInstancesIndependentlyAndSupportsReconfigure() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // Clean prior bindings if any
        WidgetPreferencesStore.removeWidgetBinding(context, 101)
        WidgetPreferencesStore.removeWidgetBinding(context, 102)

        assertNull(WidgetPreferencesStore.getSelectedDeviceId(context, 101))
        assertFalse(WidgetPreferencesStore.saveSelectedDeviceId(context, 0, 10L))
        assertFalse(WidgetPreferencesStore.saveSelectedDeviceId(context, 101, 0L))

        // Bind two separate widget instances to different device IDs
        assertTrue(WidgetPreferencesStore.saveSelectedDeviceId(context, 101, 42L))
        assertTrue(WidgetPreferencesStore.saveSelectedDeviceId(context, 102, 77L))
        assertEquals(42L, WidgetPreferencesStore.getSelectedDeviceId(context, 101))
        assertEquals(77L, WidgetPreferencesStore.getSelectedDeviceId(context, 102))

        // Reconfigure widget 101 without affecting widget 102
        assertTrue(WidgetPreferencesStore.saveSelectedDeviceId(context, 101, 99L))
        assertEquals(99L, WidgetPreferencesStore.getSelectedDeviceId(context, 101))
        assertEquals(77L, WidgetPreferencesStore.getSelectedDeviceId(context, 102))

        val allBindings = WidgetPreferencesStore.getAllBoundWidgetIds(context)
        assertEquals(99L, allBindings[101])
        assertEquals(77L, allBindings[102])

        // Deleting widget 101 leaves widget 102 intact
        WidgetPreferencesStore.removeWidgetBinding(context, 101)
        assertNull(WidgetPreferencesStore.getSelectedDeviceId(context, 101))
        assertEquals(77L, WidgetPreferencesStore.getSelectedDeviceId(context, 102))
        WidgetPreferencesStore.removeWidgetBinding(context, 102)
    }

    @Test
    fun widgetLayoutResolver_countdownMapsAllExtremeSizesToValidLayouts() {
        assertEquals(
            CountdownWidgetLayout.COMPACT,
            WidgetLayoutResolver.resolveCountdownLayout(widthDp = 90f, heightDp = 48f),
        )
        assertEquals(
            CountdownWidgetLayout.COMPACT,
            WidgetLayoutResolver.resolveCountdownLayout(widthDp = 260f, heightDp = 72f),
        )
        assertEquals(
            CountdownWidgetLayout.SQUARE,
            WidgetLayoutResolver.resolveCountdownLayout(widthDp = 130f, heightDp = 130f),
        )
        assertEquals(
            CountdownWidgetLayout.WIDE,
            WidgetLayoutResolver.resolveCountdownLayout(widthDp = 240f, heightDp = 110f),
        )
        assertEquals(
            CountdownWidgetLayout.WIDE,
            WidgetLayoutResolver.resolveCountdownLayout(widthDp = 320f, heightDp = 220f),
        )
    }

    @Test
    fun widgetLayoutResolver_deviceMiniMapsAllSizesWithoutBlankFallthrough() {
        assertEquals(
            DeviceMiniWidgetLayout.COMPACT,
            WidgetLayoutResolver.resolveDeviceMiniLayout(widthDp = 110f, heightDp = 90f),
        )
        assertEquals(
            DeviceMiniWidgetLayout.COMPACT,
            WidgetLayoutResolver.resolveDeviceMiniLayout(widthDp = 180f, heightDp = 220f),
        )
        assertEquals(
            DeviceMiniWidgetLayout.WIDE,
            WidgetLayoutResolver.resolveDeviceMiniLayout(widthDp = 220f, heightDp = 130f),
        )
        assertEquals(
            DeviceMiniWidgetLayout.WIDE,
            WidgetLayoutResolver.resolveDeviceMiniLayout(widthDp = 300f, heightDp = 160f),
        )
        assertEquals(
            DeviceMiniWidgetLayout.LARGE,
            WidgetLayoutResolver.resolveDeviceMiniLayout(widthDp = 260f, heightDp = 210f),
        )
    }

    @Test
    fun widgetLayoutResolver_ownedListShortensHeaderAndHidesOptionalChipsOnNarrowWidths() {
        val ultraNarrow = WidgetLayoutResolver.resolveOwnedListLayout(phoneCount = 5, widthDp = 130f)
        assertEquals("スマホ 5", ultraNarrow.headerTitle)
        assertFalse(ultraNarrow.showRowBadge)
        assertFalse(ultraNarrow.showRowSubSpec)

        val mediumNarrow = WidgetLayoutResolver.resolveOwnedListLayout(phoneCount = 3, widthDp = 175f)
        assertEquals("スマホ 3", mediumNarrow.headerTitle)
        assertFalse(mediumNarrow.showRowBadge)
        assertTrue(mediumNarrow.showRowSubSpec)

        val wide = WidgetLayoutResolver.resolveOwnedListLayout(phoneCount = 8, widthDp = 260f)
        assertEquals("所持スマホ (8台)", wide.headerTitle)
        assertTrue(wide.showRowBadge)
        assertTrue(wide.showRowSubSpec)

        val zeroClamped = WidgetLayoutResolver.resolveOwnedListLayout(phoneCount = -2, widthDp = 200f)
        assertEquals("所持スマホ (0台)", zeroClamped.headerTitle)
    }

    @Test
    fun widgetDataLoader_enforcesSafeBitmapBoundsAndRoleBadgeNormalization() {
        assertTrue(WidgetDataLoader.HERO_BITMAP_MAX_DIM in 160..320)
        assertTrue(WidgetDataLoader.LIST_THUMB_MAX_DIM in 64..128)
        assertEquals("メイン", WidgetDataLoader.extractCompactRoleBadge("メイン・カメラ用"))
        assertEquals("サブ", WidgetDataLoader.extractCompactRoleBadge("サブ機 / 検証"))
        assertNull(WidgetDataLoader.extractCompactRoleBadge(""))
        assertNull(WidgetDataLoader.extractCompactRoleBadge("—"))
    }

    @Test
    fun newsWebUrlPolicy_allowsPublicHttpHttpsDelegatesMailtoTelAndBlocksUnsafeSchemes() {
        assertEquals(
            NewsWebUrlAction.LOAD_IN_WEBVIEW,
            NewsWebUrlPolicy.classify("https://k-tai.watch.impress.co.jp/docs/news/123456.html"),
        )
        assertEquals(
            NewsWebUrlAction.LOAD_IN_WEBVIEW,
            NewsWebUrlPolicy.classify("http://example.org/article"),
        )
        assertEquals(
            NewsWebUrlAction.OPEN_EXTERNAL_APP,
            NewsWebUrlPolicy.classify("mailto:info@example.com"),
        )
        assertEquals(
            NewsWebUrlAction.OPEN_EXTERNAL_APP,
            NewsWebUrlPolicy.classify("tel:0312345678"),
        )

        // Blocked dangerous / local / malformed URLs
        assertEquals(NewsWebUrlAction.BLOCK, NewsWebUrlPolicy.classify("javascript:alert(1)"))
        assertEquals(NewsWebUrlAction.BLOCK, NewsWebUrlPolicy.classify("file:///etc/passwd"))
        assertEquals(NewsWebUrlAction.BLOCK, NewsWebUrlPolicy.classify("content://com.android.contacts/data"))
        assertEquals(NewsWebUrlAction.BLOCK, NewsWebUrlPolicy.classify("data:text/html,<script>alert(1)</script>"))
        assertEquals(NewsWebUrlAction.BLOCK, NewsWebUrlPolicy.classify("intent://scan/#Intent;end"))
        assertEquals(NewsWebUrlAction.BLOCK, NewsWebUrlPolicy.classify("http://127.0.0.1:8080/admin"))
        assertEquals(NewsWebUrlAction.BLOCK, NewsWebUrlPolicy.classify("http://localhost/test"))
        assertEquals(NewsWebUrlAction.BLOCK, NewsWebUrlPolicy.classify("mailto:"))
        assertEquals(NewsWebUrlAction.BLOCK, NewsWebUrlPolicy.classify(""))
        assertEquals(NewsWebUrlAction.BLOCK, NewsWebUrlPolicy.classify("https://example.com/\nnewline"))
        assertEquals(NewsWebUrlAction.BLOCK, NewsWebUrlPolicy.classify(null))
    }

    @Test
    fun newsWebUrlPolicy_extractsCleanHostLabelWithoutWwwPrefix() {
        assertEquals(
            "itmedia.co.jp",
            NewsWebUrlPolicy.extractHostLabel("https://www.itmedia.co.jp/mobile/articles/2612/20/news001.html"),
        )
        assertEquals(
            "k-tai.watch.impress.co.jp",
            NewsWebUrlPolicy.extractHostLabel("https://k-tai.watch.impress.co.jp/docs/news/1.html"),
        )
        assertEquals("", NewsWebUrlPolicy.extractHostLabel("not a valid url"))
        assertEquals("", NewsWebUrlPolicy.extractHostLabel(null))
    }

    @Test
    fun widgetReceivers_onAppWidgetOptionsChangedDoesNotCrashWithoutPendingResult() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = android.appwidget.AppWidgetManager.getInstance(context)
        val options = android.os.Bundle().apply {
            putInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 220)
            putInt(android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 120)
        }
        com.amiami.gadgethub.widget.ReturnCountdownWidgetReceiver()
            .onAppWidgetOptionsChanged(context, manager, 901, options)
        com.amiami.gadgethub.widget.DeviceMiniSpecWidgetReceiver()
            .onAppWidgetOptionsChanged(context, manager, 902, options)
        com.amiami.gadgethub.widget.OwnedSmartphonesWidgetReceiver()
            .onAppWidgetOptionsChanged(context, manager, 903, options)
    }
}
