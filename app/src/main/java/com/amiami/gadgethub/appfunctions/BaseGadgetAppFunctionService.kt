package com.amiami.gadgethub.appfunctions

import android.app.PendingIntent
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import com.amiami.gadgethub.data.AppPreferencesRepository
import com.amiami.gadgethub.data.GadgetDatabase
import com.amiami.gadgethub.util.AppDeepLinks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Android 16+ (API 36+) AppFunctions service entry point for GadgetHub.
 *
 * KSP generates the concrete `GadgetAppFunctionService` class and
 * `assets/gadget_app_function_service.xml` metadata schema at build time.
 *
 * Security scope: exposes ONLY safe, non-destructive read queries and explicit
 * allowlisted screen deep links. Private settings, API keys, purchase/resale prices,
 * and destructive mutations are intentionally excluded.
 */
@RequiresApi(36)
@AppFunctionServiceEntryPoint(
    serviceName = "GadgetAppFunctionService",
    appFunctionXmlFileName = "gadget_app_function_service",
)
abstract class BaseGadgetAppFunctionService : AppFunctionService() {
    private val deviceDao by lazy {
        GadgetDatabase.getInstance(applicationContext).deviceDao()
    }
    private val preferencesRepository by lazy {
        AppPreferencesRepository(applicationContext)
    }

    /**
     * Searches and summarizes registered gadgets in GadgetHub across all 5 categories
     * (smartphone, tablet, earphones, smartwatch, and PC).
     *
     * @param query Optional search keyword matching model name, manufacturer, role, or hardware specs.
     * @param category Optional category filter: smartphone, tablet, earphones, smartwatch, or pc.
     * @param status Optional ownership status filter: owned, wishlist, or past.
     * @param limit Maximum number of items to return (defaults to 10, capped at 25).
     * @return Matching gadget summaries without sensitive pricing or private memo fields.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun searchGadgets(
        query: String? = null,
        category: String? = null,
        status: String? = null,
        limit: Int? = null,
    ): GadgetSearchResult = withContext(Dispatchers.IO) {
        try {
            val devices = deviceDao.getAllDevicesOnce()
            GadgetAppFunctionsUseCase.searchDevices(
                devices = devices,
                query = query,
                category = category,
                status = status,
                limit = limit,
            )
        } catch (e: IllegalArgumentException) {
            throw AppFunctionInvalidArgumentException(e.message ?: "検索条件が正しくありません。")
        }
    }

    /**
     * Retrieves structured non-sensitive key hardware specifications for a single registered gadget
     * identified by its numeric ID or model name.
     *
     * @param deviceId Optional unique numeric ID of the gadget.
     * @param deviceName Optional display model name (exact or partial match) if deviceId is unknown.
     * @return Structured category-aware key specifications for the matched gadget.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getGadgetKeySpecs(
        deviceId: Long? = null,
        deviceName: String? = null,
    ): GadgetKeySpecsResult = withContext(Dispatchers.IO) {
        try {
            val devices = deviceDao.getAllDevicesOnce()
            GadgetAppFunctionsUseCase.getDeviceKeySpecs(
                devices = devices,
                deviceId = deviceId,
                deviceName = deviceName,
            )
        } catch (e: IllegalArgumentException) {
            throw AppFunctionInvalidArgumentException(e.message ?: "端末IDまたは機種名を指定してください。")
        } catch (e: NoSuchElementException) {
            throw AppFunctionElementNotFoundException(e.message ?: "指定された端末が見つかりませんでした。")
        }
    }

    /**
     * Builds an immutable PendingIntent to open a safe destination screen in GadgetHub
     * (home, compare, news, ai_chat, statistics, or device_detail).
     *
     * @param screen Target screen identifier: home, compare, news, ai_chat, statistics, or device_detail.
     * @param deviceId Required numeric gadget ID when screen is device_detail; ignored otherwise.
     * @return Screen metadata and an explicit FLAG_IMMUTABLE PendingIntent.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun openGadgetHubScreen(
        screen: String,
        deviceId: Long? = null,
    ): OpenGadgetScreenResult = withContext(Dispatchers.IO) {
        try {
            val aiEnabled = preferencesRepository.settingsFlow.first().aiEnabled
            val resolved = GadgetAppFunctionsUseCase.resolveOpenScreenDestination(
                screenName = screen,
                deviceId = deviceId,
                aiEnabled = aiEnabled,
            )
            if (resolved.canonicalName == "device_detail") {
                val targetId = deviceId ?: 0L
                val exists = deviceDao.getAllDevicesOnce().any { it.id == targetId }
                if (!exists) {
                    throw NoSuchElementException("ID=$targetId の登録ガジェットが見つかりませんでした。")
                }
            }
            val intent = AppDeepLinks.createIntent(applicationContext, resolved.destination)
            val requestCode = (resolved.canonicalName.hashCode() * 31) + (deviceId?.toInt() ?: 0)
            val pendingIntent = PendingIntent.getActivity(
                applicationContext,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            OpenGadgetScreenResult(
                screenName = resolved.canonicalName,
                description = resolved.description,
                intentToOpen = pendingIntent,
            )
        } catch (e: IllegalArgumentException) {
            throw AppFunctionInvalidArgumentException(e.message ?: "画面の指定が正しくありません。")
        } catch (e: NoSuchElementException) {
            throw AppFunctionElementNotFoundException(e.message ?: "対象の端末が見つかりませんでした。")
        }
    }
}
