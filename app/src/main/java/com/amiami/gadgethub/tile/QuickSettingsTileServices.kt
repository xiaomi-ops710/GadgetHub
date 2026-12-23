package com.amiami.gadgethub.tile

import android.app.PendingIntent
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.DrawableRes
import com.amiami.gadgethub.R
import com.amiami.gadgethub.data.AppPreferencesRepository
import com.amiami.gadgethub.util.AppDeepLinkDestination
import com.amiami.gadgethub.util.AppDeepLinks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Shared route constants and AI-state branching helper for the 3 Quick Settings tiles.
 */
object QuickSettingsTileRoutes {
    const val ACTION_TILE_NEWS = AppDeepLinks.ACTION_OPEN_NEWS
    const val ACTION_TILE_COMPARE = AppDeepLinks.ACTION_OPEN_COMPARE
    const val ACTION_TILE_AI_CHAT = AppDeepLinks.ACTION_OPEN_AI_CHAT
    const val ACTION_TILE_SETTINGS_AI = AppDeepLinks.ACTION_OPEN_SETTINGS_AI

    const val REQUEST_CODE_NEWS = 2201
    const val REQUEST_CODE_COMPARE = 2202
    const val REQUEST_CODE_AI_CHAT = 2203

    fun resolveAiTileDestination(aiEnabled: Boolean): AppDeepLinkDestination =
        if (aiEnabled) AppDeepLinkDestination.AiChat else AppDeepLinkDestination.SettingsAiGuide

    fun resolveAiTileSubtitle(aiEnabled: Boolean): String? =
        if (aiEnabled) null else "オフ"
}

enum class GadgetQuickTileType(
    val label: String,
    @DrawableRes val iconRes: Int,
    val serviceClass: Class<out TileService>,
) {
    NEWS("ニュース", R.drawable.ic_tile_news, NewsTileService::class.java),
    COMPARE("比較", R.drawable.ic_tile_compare, CompareTileService::class.java),
    AI_CHAT("AIに質問", R.drawable.ic_tile_ai, AiChatTileService::class.java),
}

object QuickSettingsTileAdder {
    fun supportsDirectAdd(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun requestAddTile(
        context: Context,
        tileType: GadgetQuickTileType,
        onResultMessage: (String) -> Unit,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            onResultMessage("通知パネルの編集から「${tileType.label}」を追加できます")
            return
        }
        val statusBarManager = context.getSystemService(StatusBarManager::class.java)
        if (statusBarManager == null) {
            onResultMessage("クイック設定への追加を利用できませんでした")
            return
        }
        runCatching {
            val component = ComponentName(context, tileType.serviceClass)
            val icon = Icon.createWithResource(context, tileType.iconRes)
            statusBarManager.requestAddTileService(
                component,
                tileType.label,
                icon,
                context.mainExecutor,
            ) { resultCode ->
                val message = when (resultCode) {
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                        "クイック設定に「${tileType.label}」を追加しました"
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                        "「${tileType.label}」はすでにクイック設定に追加されています"
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED ->
                        "追加をキャンセルしました"
                    else ->
                        "クイック設定への追加を完了できませんでした"
                }
                onResultMessage(message)
            }
        }.onFailure {
            onResultMessage("通知パネルの編集から「${tileType.label}」を追加してください")
        }
    }
}

abstract class BaseGadgetTileService : TileService() {
    protected fun syncActionTileState(
        label: String,
        subtitle: String? = null,
    ) {
        val tile = qsTile ?: return
        tile.state = Tile.STATE_INACTIVE
        tile.label = label
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = subtitle
        }
        tile.updateTile()
    }

    protected fun launchDeepLinkAndCollapse(
        destination: AppDeepLinkDestination,
        requestCode: Int,
    ) {
        val intent = AppDeepLinks.createIntent(this, destination)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                requestCode,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}

class NewsTileService : BaseGadgetTileService() {
    override fun onStartListening() {
        super.onStartListening()
        syncActionTileState(label = getString(R.string.tile_news_label))
    }

    override fun onClick() {
        super.onClick()
        launchDeepLinkAndCollapse(
            destination = AppDeepLinkDestination.News,
            requestCode = QuickSettingsTileRoutes.REQUEST_CODE_NEWS,
        )
    }
}

class CompareTileService : BaseGadgetTileService() {
    override fun onStartListening() {
        super.onStartListening()
        syncActionTileState(label = getString(R.string.tile_compare_label))
    }

    override fun onClick() {
        super.onClick()
        launchDeepLinkAndCollapse(
            destination = AppDeepLinkDestination.Compare,
            requestCode = QuickSettingsTileRoutes.REQUEST_CODE_COMPARE,
        )
    }
}

class AiChatTileService : BaseGadgetTileService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        val label = getString(R.string.tile_ai_label)
        syncActionTileState(label = label)
        serviceScope.launch {
            val aiEnabled = runCatching {
                AppPreferencesRepository(applicationContext).settingsFlow.first().aiEnabled
            }.getOrDefault(false)
            syncActionTileState(
                label = label,
                subtitle = QuickSettingsTileRoutes.resolveAiTileSubtitle(aiEnabled),
            )
        }
    }

    override fun onClick() {
        super.onClick()
        serviceScope.launch {
            val aiEnabled = runCatching {
                AppPreferencesRepository(applicationContext).settingsFlow.first().aiEnabled
            }.getOrDefault(false)
            val destination = QuickSettingsTileRoutes.resolveAiTileDestination(aiEnabled)
            launchDeepLinkAndCollapse(
                destination = destination,
                requestCode = QuickSettingsTileRoutes.REQUEST_CODE_AI_CHAT,
            )
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
