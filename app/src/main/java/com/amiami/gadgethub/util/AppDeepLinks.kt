package com.amiami.gadgethub.util

import android.content.Context
import android.content.Intent
import com.amiami.gadgethub.MainActivity
import com.amiami.gadgethub.data.DeviceCategory

sealed interface AppDeepLinkDestination {
    data object News : AppDeepLinkDestination
    data object Compare : AppDeepLinkDestination
    data class AddDevice(val defaultCategory: DeviceCategory = DeviceCategory.SMARTPHONE) : AppDeepLinkDestination
    data object AiChat : AppDeepLinkDestination
    data object SettingsAiGuide : AppDeepLinkDestination
    data class DeviceDetail(val deviceId: Long) : AppDeepLinkDestination
    data object ReturnSettings : AppDeepLinkDestination
    data object Statistics : AppDeepLinkDestination
    data object Home : AppDeepLinkDestination
    data object UpdateCheck : AppDeepLinkDestination
    data class SharedContent(val payload: SharedGadgetPayload) : AppDeepLinkDestination
}

object AppDeepLinks {
    const val ACTION_OPEN_NEWS = "com.amiami.gadgethub.action.OPEN_NEWS"
    const val ACTION_OPEN_COMPARE = "com.amiami.gadgethub.action.OPEN_COMPARE"
    const val ACTION_OPEN_ADD_DEVICE = "com.amiami.gadgethub.action.OPEN_ADD_DEVICE"
    const val ACTION_OPEN_AI_CHAT = "com.amiami.gadgethub.action.OPEN_AI_CHAT"
    const val ACTION_OPEN_SETTINGS_AI = "com.amiami.gadgethub.action.OPEN_SETTINGS_AI"
    const val ACTION_OPEN_DEVICE_DETAIL = "com.amiami.gadgethub.action.OPEN_DEVICE_DETAIL"
    const val ACTION_OPEN_RETURN_SETTINGS = "com.amiami.gadgethub.action.OPEN_RETURN_SETTINGS"
    const val ACTION_OPEN_STATISTICS = "com.amiami.gadgethub.action.OPEN_STATISTICS"
    const val ACTION_OPEN_HOME = "com.amiami.gadgethub.action.OPEN_HOME"
    const val ACTION_OPEN_UPDATE_CHECK = "com.amiami.gadgethub.action.OPEN_UPDATE_CHECK"

    const val EXTRA_DEVICE_ID = "extra_device_id"
    const val EXTRA_DEFAULT_CATEGORY = "extra_default_category"

    fun createIntent(
        context: Context,
        destination: AppDeepLinkDestination,
    ): Intent {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        when (destination) {
            AppDeepLinkDestination.News -> intent.action = ACTION_OPEN_NEWS
            AppDeepLinkDestination.Compare -> intent.action = ACTION_OPEN_COMPARE
            is AppDeepLinkDestination.AddDevice -> {
                intent.action = ACTION_OPEN_ADD_DEVICE
                intent.putExtra(EXTRA_DEFAULT_CATEGORY, destination.defaultCategory.name)
            }
            AppDeepLinkDestination.AiChat -> intent.action = ACTION_OPEN_AI_CHAT
            AppDeepLinkDestination.SettingsAiGuide -> intent.action = ACTION_OPEN_SETTINGS_AI
            is AppDeepLinkDestination.DeviceDetail -> {
                intent.action = ACTION_OPEN_DEVICE_DETAIL
                intent.putExtra(EXTRA_DEVICE_ID, destination.deviceId)
            }
            AppDeepLinkDestination.ReturnSettings -> intent.action = ACTION_OPEN_RETURN_SETTINGS
            AppDeepLinkDestination.Statistics -> intent.action = ACTION_OPEN_STATISTICS
            AppDeepLinkDestination.Home -> intent.action = ACTION_OPEN_HOME
            AppDeepLinkDestination.UpdateCheck -> intent.action = ACTION_OPEN_UPDATE_CHECK
            is AppDeepLinkDestination.SharedContent -> {
                intent.action = Intent.ACTION_SEND
                intent.type = "text/plain"
                if (destination.payload.subject.isNotBlank()) {
                    intent.putExtra(Intent.EXTRA_SUBJECT, destination.payload.subject)
                }
                if (destination.payload.rawText.isNotBlank()) {
                    intent.putExtra(Intent.EXTRA_TEXT, destination.payload.rawText)
                }
            }
        }
        return intent
    }

    fun parseIntent(intent: Intent?): AppDeepLinkDestination? {
        val action = intent?.action ?: return null
        return when (action) {
            ACTION_OPEN_NEWS -> AppDeepLinkDestination.News
            ACTION_OPEN_COMPARE -> AppDeepLinkDestination.Compare
            ACTION_OPEN_ADD_DEVICE -> {
                val rawCat = intent.getStringExtra(EXTRA_DEFAULT_CATEGORY).orEmpty()
                val cat = if (rawCat.isNotBlank()) DeviceCategory.fromName(rawCat) else DeviceCategory.SMARTPHONE
                AppDeepLinkDestination.AddDevice(cat)
            }
            ACTION_OPEN_AI_CHAT -> AppDeepLinkDestination.AiChat
            ACTION_OPEN_SETTINGS_AI -> AppDeepLinkDestination.SettingsAiGuide
            ACTION_OPEN_DEVICE_DETAIL -> {
                val id = intent.getLongExtra(EXTRA_DEVICE_ID, -1L)
                if (id > 0L) AppDeepLinkDestination.DeviceDetail(id) else null
            }
            ACTION_OPEN_RETURN_SETTINGS -> AppDeepLinkDestination.ReturnSettings
            ACTION_OPEN_STATISTICS -> AppDeepLinkDestination.Statistics
            ACTION_OPEN_HOME -> AppDeepLinkDestination.Home
            ACTION_OPEN_UPDATE_CHECK -> AppDeepLinkDestination.UpdateCheck
            Intent.ACTION_SEND -> {
                val mimeType = intent.type.orEmpty()
                if (mimeType.isNotBlank() && !mimeType.startsWith("text/", ignoreCase = true)) {
                    return null
                }
                val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
                    ?: intent.getCharSequenceExtra(Intent.EXTRA_SUBJECT)?.toString()
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                    ?: intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
                val payload = ShareReceiveHelper.parseSharedText(subject = subject, text = text)
                    ?: return null
                AppDeepLinkDestination.SharedContent(payload)
            }
            else -> null
        }
    }

    /**
     * Marks an Intent as consumed so screen rotation / activity recreation does not re-trigger navigation
     * or re-open share sheets.
     */
    fun clearIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action ?: return
        if (action.startsWith("com.amiami.gadgethub.action.")) {
            intent.action = Intent.ACTION_MAIN
            intent.removeExtra(EXTRA_DEVICE_ID)
            intent.removeExtra(EXTRA_DEFAULT_CATEGORY)
        } else if (action == Intent.ACTION_SEND) {
            intent.action = Intent.ACTION_MAIN
            intent.removeExtra(Intent.EXTRA_TEXT)
            intent.removeExtra(Intent.EXTRA_SUBJECT)
            intent.type = null
        }
    }
}
