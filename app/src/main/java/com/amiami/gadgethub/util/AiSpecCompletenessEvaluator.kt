package com.amiami.gadgethub.util

import com.amiami.gadgethub.data.AudioSubtype
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.PcSubtype

/**
 * Evaluates whether a [DeviceEntity] is missing essential, category-appropriate hardware
 * specifications so the subtle "AIで補完" action only appears when genuinely helpful and
 * disappears reliably once core specs are present or AI completion has been run/confirmed.
 */
object AiSpecCompletenessEvaluator {

    private val PLACEHOLDER_VALUES = setOf(
        "未確認",
        "要確認",
        "未設定",
        "プリセット候補",
        "-",
        "—",
        "ー",
        "null",
        "unknown",
    )

    fun isFilled(raw: String?): Boolean {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return false
        val lower = trimmed.lowercase()
        if (lower in PLACEHOLDER_VALUES) return false
        if (trimmed.startsWith("要確認") || trimmed.startsWith("未確認")) return false
        return true
    }

    /**
     * Returns keys of missing **core** specs appropriate for the device's category and subtype.
     * Deliberately excludes optional / often-unpublished fields (e.g., wired jack for TWS,
     * FeliCa/SIM for Wi-Fi tablets, GPS/eSIM for basic bands, battery Wh for desktop PCs,
     * reference price, or exact weight).
     */
    fun missingCoreFields(device: DeviceEntity): List<String> = when (device.categoryEnum) {
        DeviceCategory.EARPHONES -> missingAudioCoreFields(device)
        DeviceCategory.SMARTWATCH -> missingWatchCoreFields(device)
        DeviceCategory.PC -> missingPcCoreFields(device)
        DeviceCategory.TABLET -> missingMobileCoreFields(device, isTablet = true)
        DeviceCategory.SMARTPHONE, DeviceCategory.CANDIDATE -> missingMobileCoreFields(device, isTablet = false)
    }

    fun hasMissingCoreSpecs(device: DeviceEntity): Boolean = missingCoreFields(device).isNotEmpty()

    /**
     * Final visibility decision for the subtle "AIで補完" action on Device Detail screens.
     * Disappears immediately once AI completion has succeeded for [device.id], once the user
     * confirms/dismisses AI review, or when all category-appropriate core fields are populated.
     */
    fun shouldShowAiCompletion(
        device: DeviceEntity,
        aiEnabled: Boolean,
        completedDeviceIds: Set<Long>,
    ): Boolean {
        if (!aiEnabled) return false
        if (device.id > 0L && device.id in completedDeviceIds) return false
        return hasMissingCoreSpecs(device)
    }

    private fun missingMobileCoreFields(device: DeviceEntity, isTablet: Boolean): List<String> = buildList {
        if (!isFilled(device.osRom)) add("osRom")
        if (!isFilled(device.displaySpec)) add("displaySpec")
        if (!isFilled(device.soc)) add("soc")
        if (!isFilled(device.memoryStorage)) add("memoryStorage")
        if (!isFilled(device.battery)) add("battery")
        // Tablets often omit rear camera details; smartphones normally have rear camera specs
        if (!isTablet && !isFilled(device.cameraRear)) add("cameraRear")
    }

    private fun missingAudioCoreFields(device: DeviceEntity): List<String> = buildList {
        val audio = device.audioSpecs
        val subtype = audio.subtypeEnum
        val isWired = subtype == AudioSubtype.WIRED_EARPHONE ||
            subtype == AudioSubtype.WIRED_HEADPHONE ||
            (isFilled(audio.wiredTerminal) && !isFilled(audio.bluetoothVersion))

        if (!isFilled(audio.subtype)) add("subtype")
        if (!isFilled(audio.driverConfig)) add("driverConfig")

        if (isWired) {
            if (!isFilled(audio.wiredTerminal)) add("wiredTerminal")
        } else {
            if (!isFilled(audio.bluetoothVersion)) add("bluetoothVersion")
            if (audio.codecs.isEmpty()) add("codecs")
            val hasBattery = isFilled(audio.batteryUnitAncOn) ||
                isFilled(audio.batteryUnitAncOff) ||
                isFilled(audio.batteryTotalAncOn) ||
                isFilled(audio.batteryTotalAncOff) ||
                isFilled(device.battery)
            if (!hasBattery) add("battery")
        }
    }

    private fun missingWatchCoreFields(device: DeviceEntity): List<String> = buildList {
        val watch = device.watchSpecs
        if (!isFilled(watch.watchOs) && !isFilled(device.osRom)) add("watchOs")
        val hasDisplay = isFilled(watch.displaySizeInch) ||
            isFilled(watch.panelType) ||
            isFilled(device.displaySpec)
        if (!hasDisplay) add("display")
        val hasBattery = isFilled(watch.batteryTypical) ||
            isFilled(watch.batterySaverOrGps) ||
            isFilled(device.battery)
        if (!hasBattery) add("battery")
        if (!isFilled(watch.waterDurability) && !isFilled(device.waterResistance)) add("waterDurability")
    }

    private fun missingPcCoreFields(device: DeviceEntity): List<String> = buildList {
        val pc = device.pcSpecs
        val subtype = pc.subtypeEnum
        val hasBuiltInDisplay = subtype?.hasBuiltInDisplay == true ||
            (subtype == null && (isFilled(pc.displaySizeInch) || isFilled(pc.batteryCapacityWh)))

        if (!isFilled(pc.cpuModel) && !isFilled(device.soc)) add("cpu")
        if (!isFilled(pc.memoryCapacityGb) && !isFilled(device.memoryStorage)) add("memory")
        if (!isFilled(pc.storageSummary) && !isFilled(device.memoryStorage)) add("storage")
        if (!isFilled(pc.osType) && !isFilled(device.osRom)) add("os")
        if (hasBuiltInDisplay) {
            val hasDisplay = isFilled(pc.displaySizeInch) ||
                isFilled(pc.displayResolution) ||
                isFilled(device.displaySpec)
            if (!hasDisplay) add("display")
        }
        // Desktop & Mini PC subtypes explicitly do not require battery/display/weight/Wi-Fi
        if (subtype == PcSubtype.LAPTOP || subtype == PcSubtype.GAMING_LAPTOP || subtype == PcSubtype.TWO_IN_ONE) {
            // Optional battery/weight not strictly required so AI completion doesn't get stuck
        }
    }
}
