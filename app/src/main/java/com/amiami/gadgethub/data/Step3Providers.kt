package com.amiami.gadgethub.data

/**
 * Forward-compatible spec lookup/draft interface.
 * Step 1 uses [LocalPresetSpecDraftProvider]; Step 3 can plug in an AI spec draft provider
 * without altering the Compare UI contract.
 */
sealed interface SpecDraftResult {
    data class MatchedLocal(
        val matchedName: String,
        val isOwnedDevice: Boolean,
        val draft: CompareSpecDraft,
    ) : SpecDraftResult

    data class ManualScaffold(
        val modelName: String,
        val draft: CompareSpecDraft,
    ) : SpecDraftResult
}

interface SpecDraftProvider {
    suspend fun resolveByModelName(
        queryName: String,
        localDevices: List<DeviceEntity>,
    ): SpecDraftResult
}

class LocalPresetSpecDraftProvider : SpecDraftProvider {
    override suspend fun resolveByModelName(
        queryName: String,
        localDevices: List<DeviceEntity>,
    ): SpecDraftResult {
        val trimmed = queryName.trim()
        val normalized = normalize(trimmed)

        val exactOrContainsMatch = localDevices.firstOrNull { device ->
            val deviceNorm = normalize(device.name)
            val modelNorm = normalize(device.modelNumber)
            deviceNorm == normalized ||
                (normalized.length >= 3 && (deviceNorm.contains(normalized) || normalized.contains(deviceNorm))) ||
                (normalized.length >= 3 && modelNorm.isNotBlank() && modelNorm != normalize("要確認") && modelNorm == normalized)
        }

        return if (exactOrContainsMatch != null) {
            SpecDraftResult.MatchedLocal(
                matchedName = exactOrContainsMatch.name,
                isOwnedDevice = exactOrContainsMatch.isOwned,
                draft = exactOrContainsMatch.toCompareSpecDraft(),
            )
        } else {
            SpecDraftResult.ManualScaffold(
                modelName = trimmed,
                draft = CompareSpecDraft(
                    name = trimmed,
                    displaySpec = "",
                    soc = "",
                    memoryStorage = "",
                    battery = "",
                    charging = "",
                    weight = "",
                    felicaSupport = "",
                    speaker = "",
                    osRom = "",
                    referencePrice = "",
                    simInfo = "",
                    waterResistance = "",
                    notes = "未登録機種の手入力枠",
                ),
            )
        }
    }

    private fun normalize(value: String): String =
        value.lowercase()
            .replace(" ", "")
            .replace("　", "")
            .replace("-", "")
            .replace("/", "")
}

/**
 * News feed provider interface for RSS fetching.
 */
interface NewsFeedProvider {
    suspend fun refreshArticles(): List<NewsArticleEntity>
}

class EmptyNewsFeedProvider : NewsFeedProvider {
    override suspend fun refreshArticles(): List<NewsArticleEntity> = emptyList()
}
