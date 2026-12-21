package com.amiami.gadgethub.util

import android.content.Context
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.amiami.gadgethub.R

data class AppShortcutSpec(
    val id: String,
    val shortLabel: String,
    val longLabel: String,
    @DrawableRes val iconRes: Int,
    val destination: AppDeepLinkDestination,
)

/**
 * Manages launcher dynamic App Shortcuts via [ShortcutManagerCompat].
 * - Always exposes News, Compare, and Add Device shortcuts.
 * - Dynamically registers the AI shortcut ONLY when [aiEnabled] is true, and immediately removes it
 *   when AI is toggled OFF.
 * - Safe no-op on Android 7.0 (API 24), where launcher dynamic shortcuts are unavailable.
 */
object AppShortcutManager {
    const val SHORTCUT_ID_NEWS = "shortcut_news"
    const val SHORTCUT_ID_COMPARE = "shortcut_compare"
    const val SHORTCUT_ID_ADD = "shortcut_add_device"
    const val SHORTCUT_ID_AI = "shortcut_ai_chat"

    fun buildShortcutSpecs(aiEnabled: Boolean): List<AppShortcutSpec> = buildList {
        add(
            AppShortcutSpec(
                id = SHORTCUT_ID_NEWS,
                shortLabel = "ニュース",
                longLabel = "ガジェットニュースを開く",
                iconRes = R.drawable.ic_shortcut_news,
                destination = AppDeepLinkDestination.News,
            ),
        )
        add(
            AppShortcutSpec(
                id = SHORTCUT_ID_COMPARE,
                shortLabel = "比較",
                longLabel = "スペック比較を開く",
                iconRes = R.drawable.ic_shortcut_compare,
                destination = AppDeepLinkDestination.Compare,
            ),
        )
        add(
            AppShortcutSpec(
                id = SHORTCUT_ID_ADD,
                shortLabel = "追加",
                longLabel = "新しい端末を追加",
                iconRes = R.drawable.ic_shortcut_add,
                destination = AppDeepLinkDestination.AddDevice(),
            ),
        )
        if (aiEnabled) {
            add(
                AppShortcutSpec(
                    id = SHORTCUT_ID_AI,
                    shortLabel = "AI",
                    longLabel = "AIに質問する",
                    iconRes = R.drawable.ic_shortcut_ai,
                    destination = AppDeepLinkDestination.AiChat,
                ),
            )
        }
    }

    fun syncShortcuts(context: Context, aiEnabled: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return
        val appContext = context.applicationContext
        runCatching {
            val specs = buildShortcutSpecs(aiEnabled)
            val shortcuts = specs.mapIndexed { rank, spec ->
                ShortcutInfoCompat.Builder(appContext, spec.id)
                    .setShortLabel(spec.shortLabel)
                    .setLongLabel(spec.longLabel)
                    .setIcon(IconCompat.createWithResource(appContext, spec.iconRes))
                    .setIntent(AppDeepLinks.createIntent(appContext, spec.destination))
                    .setRank(rank)
                    .build()
            }
            if (!aiEnabled) {
                ShortcutManagerCompat.removeDynamicShortcuts(appContext, listOf(SHORTCUT_ID_AI))
            }
            ShortcutManagerCompat.setDynamicShortcuts(appContext, shortcuts)
        }
    }
}
