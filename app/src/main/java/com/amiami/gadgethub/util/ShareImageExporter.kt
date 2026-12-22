package com.amiami.gadgethub.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.amiami.gadgethub.data.CompareSpecDraft
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceDetailStyle
import com.amiami.gadgethub.data.DeviceEntity
import com.amiami.gadgethub.data.DeviceIllustrationPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class ExportAspectRatio(val label: String) {
    SQUARE_1_1("1:1"),
    PORTRAIT_4_5("4:5"),
    AUTO_CARD("自動"),
}

data class DeviceCardExportOptions(
    val style: DeviceDetailStyle = DeviceDetailStyle.STANDARD,
    val aspectRatio: ExportAspectRatio = ExportAspectRatio.PORTRAIT_4_5,
    val includeCost: Boolean = false,
    val includeMemo: Boolean = false,
    val isDarkTheme: Boolean = true,
)

data class CompareExportDeviceItem(
    val spec: CompareSpecDraft,
    val score: DeviceScoreSummary,
    val linkedDevice: DeviceEntity? = null,
)

data class CompareTableExportOptions(
    val diffOnly: Boolean = false,
    val includePrice: Boolean = false,
    val weightPresetLabel: String = "バランス",
    val isDarkTheme: Boolean = true,
)

sealed interface SavePngOutcome {
    data class SavedToGallery(val displayPath: String) : SavePngOutcome
    data class FallbackToShare(val uri: Uri, val reason: String) : SavePngOutcome
    data class Error(val message: String) : SavePngOutcome
}

/**
 * Pure Android Canvas high-resolution PNG exporter (>= 1080px wide) for Device Cards (all 4 OS styles)
 * and Comparison Tables. Runs completely off the main thread on [Dispatchers.Default]/[Dispatchers.IO].
 */
object ShareImageExporter {
    const val EXPORT_WIDTH_PX = 1080
    private const val EXPORTS_DIR_NAME = "exports"
    private const val MAX_STALE_EXPORT_FILES = 8

    suspend fun renderDeviceCardBitmap(
        device: DeviceEntity,
        options: DeviceCardExportOptions,
    ): Bitmap = withContext(Dispatchers.Default) {
        val width = EXPORT_WIDTH_PX
        val effectiveCost = if (options.includeCost) EffectiveCostCalculator.calculate(device) else null
        val memoText = if (options.includeMemo) {
            listOfNotNull(
                DeviceDetailSpecSplitter.cleanValue(device.freeMemo).takeIf { it.isNotEmpty() },
                if (!device.isEarphones && !device.isSmartwatch && !device.isPc) {
                    DeviceDetailSpecSplitter.cleanValue(device.customRomMemo).takeIf { it.isNotEmpty() }
                } else {
                    null
                },
            ).joinToString("\n")
        } else {
            ""
        }

        val height = when (options.aspectRatio) {
            ExportAspectRatio.SQUARE_1_1 -> 1080
            ExportAspectRatio.PORTRAIT_4_5 -> 1350
            ExportAspectRatio.AUTO_CARD -> {
                var autoH = 1140
                if (effectiveCost != null || (options.includeCost && DeviceDetailSpecSplitter.formatPriceDisplay(device.referencePrice).isNotBlank())) {
                    autoH += 140
                }
                if (memoText.isNotBlank()) autoH += 150
                autoH.coerceIn(1080, 1520)
            }
        }

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val palette = resolveStylePalette(options.style, options.isDarkTheme, device.colorHex)

        // 1. Expressive Canvas Background
        drawStyleBackdrop(canvas, width.toFloat(), height.toFloat(), palette, options.style)

        val padX = 56f
        val contentW = width - padX * 2f
        var cursorY = 58f

        // 2. Top Hero Card (Style-aware)
        val isSquare = options.aspectRatio == ExportAspectRatio.SQUARE_1_1
        val heroHeight = if (isSquare) 320f else 390f
        val heroRect = RectF(padX, cursorY, padX + contentW, cursorY + heroHeight)
        drawRoundedSurface(canvas, heroRect, 44f, palette.heroSurface, palette.cardStroke, 2.2f)

        // Style-specific hero highlight
        when (options.style) {
            DeviceDetailStyle.NOTHING_OS -> {
                // Red dot accent top-left inside Nothing hero
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD71921.toInt() }
                canvas.drawCircle(heroRect.left + 40f, heroRect.top + 42f, 10f, dotPaint)
            }
            DeviceDetailStyle.COLOR_OS_17, DeviceDetailStyle.HYPER_OS -> {
                val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        heroRect.right - 160f,
                        heroRect.top + heroHeight * 0.45f,
                        heroHeight * 0.72f,
                        intArrayOf(withAlpha(palette.accent, 0.34f), Color.TRANSPARENT),
                        null,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.save()
                val clip = Path().apply { addRoundRect(heroRect, 44f, 44f, Path.Direction.CW) }
                canvas.clipPath(clip)
                canvas.drawCircle(heroRect.right - 160f, heroRect.top + heroHeight * 0.45f, heroHeight * 0.72f, glowPaint)
                canvas.restore()
            }
            DeviceDetailStyle.STANDARD -> Unit
        }

        // Artwork stage on right side of hero
        val artSize = if (isSquare) 244f else 306f
        val artRect = RectF(
            heroRect.right - artSize - 34f,
            heroRect.centerY() - artSize / 2f,
            heroRect.right - 34f,
            heroRect.centerY() + artSize / 2f,
        )
        drawRoundedSurface(canvas, artRect, 34f, palette.artStageBg, palette.cardStroke, 1.5f)
        val artworkBitmap = DeviceIllustrationBitmapRenderer.loadOrRenderDeviceArtwork(device, artSize.roundToInt())
        if (artworkBitmap != null) {
            drawBitmapCenterInside(canvas, artworkBitmap, insetRect(artRect, 18f))
            artworkBitmap.recycle()
        } else if (device.isEarphones) {
            EarphoneBitmapRenderer.drawOnCanvas(
                canvas = canvas,
                preset = DeviceIllustrationPreset.defaultFor(DeviceCategory.EARPHONES, device.colorHex),
                bounds = insetRect(artRect, 22f),
            )
        } else if (device.isSmartwatch) {
            WatchBitmapRenderer.drawOnCanvas(
                canvas = canvas,
                preset = DeviceIllustrationPreset.defaultFor(DeviceCategory.SMARTWATCH, device.colorHex),
                bounds = insetRect(artRect, 22f),
            )
        } else if (device.isPc) {
            PcBitmapRenderer.drawOnCanvas(
                canvas = canvas,
                preset = DeviceIllustrationPreset.defaultFor(DeviceCategory.PC, device.colorHex),
                bounds = insetRect(artRect, 22f),
            )
        } else {
            drawFallbackPhoneSilhouette(canvas, insetRect(artRect, 48f), palette.accent)
        }

        // Left hero typography: badge, device name, OS headline, manufacturer/color
        val textLeft = heroRect.left + 38f
        val textMaxW = (artRect.left - textLeft - 26f).coerceAtLeast(220f)
        var heroTextY = heroRect.top + if (options.style == DeviceDetailStyle.NOTHING_OS) 68f else 42f

        // Status + style pill
        val statusLabel = buildList {
            add(device.statusEnum.label)
            DeviceDetailSpecSplitter.cleanValue(device.role).takeIf { it.isNotEmpty() }?.let { add(it) }
        }.joinToString(" · ")
        heroTextY += drawPillBadge(
            canvas = canvas,
            text = statusLabel,
            x = textLeft,
            y = heroTextY,
            bgColor = palette.accentContainer,
            textColor = palette.onAccentContainer,
            textSizeSp = 24f,
        ) + 18f

        // OS headline for Nothing / ColorOS / HyperOS, audio headline for Earphones, or Manufacturer for Standard
        val subtitleTop = if (device.isEarphones) {
            val audioHeadline = device.audioSpecs.formatHeroHeadline()
            when (options.style) {
                DeviceDetailStyle.NOTHING_OS -> audioHeadline.uppercase(Locale.US)
                DeviceDetailStyle.COLOR_OS_17, DeviceDetailStyle.HYPER_OS -> audioHeadline
                DeviceDetailStyle.STANDARD -> DeviceDetailSpecSplitter.cleanValue(device.manufacturer)
                    .ifBlank { audioHeadline }
            }
        } else if (device.isSmartwatch) {
            val watchHeadline = device.watchSpecs.formatHeroHeadline(device.osRom)
            when (options.style) {
                DeviceDetailStyle.NOTHING_OS -> watchHeadline.uppercase(Locale.US)
                DeviceDetailStyle.COLOR_OS_17, DeviceDetailStyle.HYPER_OS -> watchHeadline
                DeviceDetailStyle.STANDARD -> DeviceDetailSpecSplitter.cleanValue(device.manufacturer)
                    .ifBlank { watchHeadline }
            }
        } else if (device.isPc) {
            val pcHeadline = device.pcSpecs.formatHeroHeadline(device.osRom)
            when (options.style) {
                DeviceDetailStyle.NOTHING_OS -> pcHeadline.uppercase(Locale.US)
                DeviceDetailStyle.COLOR_OS_17, DeviceDetailStyle.HYPER_OS -> pcHeadline
                DeviceDetailStyle.STANDARD -> DeviceDetailSpecSplitter.cleanValue(device.manufacturer)
                    .ifBlank { pcHeadline }
            }
        } else {
            val (heroOsTitle, _) = DeviceDetailSpecSplitter.resolveHeroOsHeadline(device)
            when (options.style) {
                DeviceDetailStyle.NOTHING_OS -> heroOsTitle.uppercase(Locale.US)
                DeviceDetailStyle.COLOR_OS_17, DeviceDetailStyle.HYPER_OS -> heroOsTitle
                DeviceDetailStyle.STANDARD -> DeviceDetailSpecSplitter.cleanValue(device.manufacturer)
                    .ifBlank { device.categoryEnum.label }
            }
        }
        val topTagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent
            textSize = if (options.style == DeviceDetailStyle.NOTHING_OS) 27f else 26f
            typeface = if (options.style == DeviceDetailStyle.NOTHING_OS) {
                Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            } else {
                Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        }
        heroTextY += drawMultilineText(canvas, subtitleTop, textLeft, heroTextY, textMaxW, topTagPaint, maxLines = 1) + 10f

        // Device Name (Display headline)
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurface
            textSize = if (device.name.length > 20) 44f else 52f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        heroTextY += drawMultilineText(
            canvas = canvas,
            text = device.name.ifBlank { "名称未設定" },
            x = textLeft,
            y = heroTextY,
            maxWidth = textMaxW,
            paint = namePaint,
            maxLines = 2,
        ) + 12f

        val subLine = if (device.isEarphones) {
            listOfNotNull(
                DeviceDetailSpecSplitter.cleanValue(device.modelNumber).takeIf { it.isNotEmpty() },
                DeviceDetailSpecSplitter.cleanValue(device.colorName).takeIf { it.isNotEmpty() },
                if (options.style == DeviceDetailStyle.STANDARD) {
                    device.audioSpecs.formatHeroHeadline().takeIf { it.isNotEmpty() }
                } else {
                    DeviceDetailSpecSplitter.cleanValue(device.manufacturer).takeIf { it.isNotEmpty() }
                },
            ).joinToString(" · ")
        } else if (device.isSmartwatch) {
            listOfNotNull(
                DeviceDetailSpecSplitter.cleanValue(device.modelNumber).takeIf { it.isNotEmpty() },
                DeviceDetailSpecSplitter.cleanValue(device.colorName).takeIf { it.isNotEmpty() },
                if (options.style == DeviceDetailStyle.STANDARD) {
                    device.watchSpecs.formatCaseSummary()
                        .ifEmpty { device.watchSpecs.formatHeroHeadline(device.osRom) }
                        .takeIf { it.isNotEmpty() }
                } else {
                    DeviceDetailSpecSplitter.cleanValue(device.manufacturer).takeIf { it.isNotEmpty() }
                },
            ).joinToString(" · ")
        } else if (device.isPc) {
            listOfNotNull(
                DeviceDetailSpecSplitter.cleanValue(device.pcSpecs.skuModelNumber)
                    .ifEmpty { DeviceDetailSpecSplitter.cleanValue(device.modelNumber) }
                    .takeIf { it.isNotEmpty() },
                DeviceDetailSpecSplitter.cleanValue(device.colorName).takeIf { it.isNotEmpty() },
                if (options.style == DeviceDetailStyle.STANDARD) {
                    device.pcSpecs.formatHeroHeadline(device.osRom).takeIf { it.isNotEmpty() }
                } else {
                    DeviceDetailSpecSplitter.cleanValue(device.manufacturer).takeIf { it.isNotEmpty() }
                },
            ).joinToString(" · ")
        } else {
            listOfNotNull(
                DeviceDetailSpecSplitter.cleanValue(device.modelNumber).takeIf { it.isNotEmpty() },
                DeviceDetailSpecSplitter.cleanValue(device.colorName).takeIf { it.isNotEmpty() },
                if (options.style == DeviceDetailStyle.STANDARD) {
                    DeviceDetailSpecSplitter.cleanValue(device.osRom).takeIf { it.isNotEmpty() }
                } else {
                    DeviceDetailSpecSplitter.cleanValue(device.manufacturer).takeIf { it.isNotEmpty() }
                },
            ).joinToString(" · ")
        }
        if (subLine.isNotEmpty() && heroTextY < heroRect.bottom - 34f) {
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.onSurfaceVariant
                textSize = 25f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            drawMultilineText(canvas, subLine, textLeft, heroTextY, textMaxW, subPaint, maxLines = 2)
        }

        cursorY = heroRect.bottom + 24f

        // 3. Core Expressive Spec Bento Grid (Audio-dedicated for Earphones; Mobile 2x3 otherwise)
        val specCards: List<Pair<String, String>> = if (device.isEarphones) {
            val audioTiles = device.audioSpecs
                .buildPrimaryTiles(
                    fallbackWater = device.waterResistance,
                    fallbackWeight = device.weight,
                )
                .take(6)
                .map { it.label to it.value }
            if (audioTiles.isNotEmpty()) {
                audioTiles
            } else {
                listOf(
                    "タイプ" to device.audioSpecs.subtypeLabel.ifBlank { "イヤホン" },
                    "メーカー" to DeviceDetailSpecSplitter.cleanValue(device.manufacturer).ifBlank { "未入力" },
                )
            }
        } else if (device.isSmartwatch) {
            val watchTiles = device.watchSpecs
                .buildPrimaryTiles(
                    fallbackOs = device.osRom,
                    fallbackDisplay = device.displaySpec,
                    fallbackBattery = device.battery,
                    fallbackWater = device.waterResistance,
                    fallbackWeight = device.weight,
                )
                .take(6)
                .map { it.label to it.value }
            if (watchTiles.isNotEmpty()) {
                watchTiles
            } else {
                listOf(
                    "タイプ" to device.watchSpecs.subtypeLabel.ifBlank { "スマートウォッチ" },
                    "メーカー" to DeviceDetailSpecSplitter.cleanValue(device.manufacturer).ifBlank { "未入力" },
                )
            }
        } else if (device.isPc) {
            val pcTiles = device.pcSpecs
                .buildPrimaryTiles(
                    fallbackOs = device.osRom,
                    fallbackSoc = device.soc,
                    fallbackMemoryStorage = device.memoryStorage,
                    fallbackDisplay = device.displaySpec,
                    fallbackBattery = device.battery,
                    fallbackCharging = device.charging,
                    fallbackWeight = device.weight,
                )
                .take(6)
                .map { it.label to it.value }
            if (pcTiles.isNotEmpty()) {
                pcTiles
            } else {
                listOf(
                    "タイプ" to device.pcSpecs.subtypeLabel.ifBlank { "パソコン" },
                    "メーカー" to DeviceDetailSpecSplitter.cleanValue(device.manufacturer).ifBlank { "未入力" },
                )
            }
        } else {
            val parsedMem = DeviceDetailSpecSplitter.parseMemoryAndStorage(device.memoryStorage)
            val memorySummary = listOfNotNull(
                parsedMem.formattedRam.takeIf { it.isNotBlank() },
                parsedMem.storageLabel.takeIf { it.isNotBlank() },
            ).joinToString(" / ").ifBlank { DeviceDetailSpecSplitter.cleanValue(device.memoryStorage) }
            val cameraText = buildList {
                val r = DeviceDetailSpecSplitter.formatCompactCameraSpec(device.cameraRear)
                val f = DeviceDetailSpecSplitter.formatCompactCameraSpec(device.cameraFront)
                if (r.isNotEmpty()) add("背面 $r")
                if (f.isNotEmpty()) add("前面 $f")
            }.joinToString(" / ")

            listOf(
                "プロセッサ" to DeviceDetailSpecSplitter.cleanValue(device.soc).ifBlank { "未入力" },
                "画面" to DeviceDetailSpecSplitter.cleanValue(device.displaySpec).ifBlank { "未入力" },
                "メモリ / 容量" to memorySummary.ifBlank { "未入力" },
                "バッテリー" to listOfNotNull(
                    DeviceDetailSpecSplitter.cleanValue(device.battery).takeIf { it.isNotEmpty() },
                    DeviceDetailSpecSplitter.cleanValue(device.charging).takeIf { it.isNotEmpty() },
                ).joinToString(" · ").ifBlank { "未入力" },
                "カメラ" to cameraText.ifBlank { "未入力" },
                "重さ / 防水・FeliCa" to listOfNotNull(
                    DeviceDetailSpecSplitter.cleanValue(device.weight).takeIf { it.isNotEmpty() },
                    DeviceDetailSpecSplitter.cleanValue(device.waterResistance).takeIf { it.isNotEmpty() },
                    DeviceDetailSpecSplitter.cleanValue(device.felicaSupport).takeIf { it.isNotEmpty() }?.let { "FeliCa: $it" },
                ).joinToString(" · ").ifBlank { "未入力" },
            )
        }

        val footerReserve = 78f
        val extraCardsCount = (if (options.includeCost) 1 else 0) + (if (memoText.isNotBlank()) 1 else 0)
        val tileGap = 18f
        val tileH = when {
            isSquare && extraCardsCount >= 2 -> 114f
            isSquare && extraCardsCount == 1 -> 132f
            isSquare -> 158f
            extraCardsCount >= 2 -> 148f
            extraCardsCount == 1 -> 168f
            else -> 196f
        }
        val tileW = (contentW - tileGap) / 2f

        specCards.forEachIndexed { index, (label, value) ->
            val col = index % 2
            val row = index / 2
            val left = padX + col * (tileW + tileGap)
            val top = cursorY + row * (tileH + tileGap)
            val rect = RectF(left, top, left + tileW, top + tileH)
            drawSpecBentoTile(canvas, rect, label, value, palette, options.style)
        }
        val rowsCount = ((specCards.size + 1) / 2).coerceIn(1, 3)
        cursorY += rowsCount * tileH + (rowsCount - 1).coerceAtLeast(0) * tileGap + 20f

        // 4. Optional Cost Card (STRICTLY OFF by default)
        if (options.includeCost && cursorY + 100f < height - footerReserve) {
            val costH = (height - footerReserve - cursorY - if (memoText.isNotBlank()) 128f else 14f)
                .coerceIn(96f, 136f)
            val costRect = RectF(padX, cursorY, padX + contentW, cursorY + costH)
            drawRoundedSurface(canvas, costRect, 30f, palette.cardSurface, palette.cardStroke, 1.8f)

            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accent
                textSize = 23f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val valPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.onSurface
                textSize = 31f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val costTitle = if (effectiveCost != null) "実質コスト（金額公開ON）" else "参考価格（金額公開ON）"
            val costBody = when {
                effectiveCost != null ->
                    "実質 ${EffectiveCostCalculator.formatYen(effectiveCost.netTotalYen)}  /  月額目安 ${EffectiveCostCalculator.formatYen(effectiveCost.monthlyCostYen)}（${effectiveCost.usageMonths}か月）"
                else -> DeviceDetailSpecSplitter.formatPriceDisplay(device.referencePrice).ifBlank { "価格未登録" }
            }
            canvas.drawText(costTitle, costRect.left + 30f, costRect.top + 38f, labelPaint)
            drawMultilineText(canvas, costBody, costRect.left + 30f, costRect.top + 52f, costRect.width() - 60f, valPaint, maxLines = 1)
            cursorY = costRect.bottom + 16f
        }

        // 5. Optional Memo Card (STRICTLY OFF by default)
        if (memoText.isNotBlank() && cursorY + 90f < height - footerReserve) {
            val memoH = (height - footerReserve - cursorY - 12f).coerceIn(92f, 150f)
            val memoRect = RectF(padX, cursorY, padX + contentW, cursorY + memoH)
            drawRoundedSurface(canvas, memoRect, 30f, palette.cardSurface, palette.cardStroke, 1.8f)

            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accent
                textSize = 23f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.onSurface
                textSize = 25f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            canvas.drawText("メモ", memoRect.left + 30f, memoRect.top + 36f, labelPaint)
            drawMultilineText(
                canvas = canvas,
                text = memoText,
                x = memoRect.left + 30f,
                y = memoRect.top + 48f,
                maxWidth = memoRect.width() - 60f,
                paint = bodyPaint,
                maxLines = if (memoH >= 130f) 3 else 2,
            )
        }

        // 6. Subtle bottom-right credit
        drawSubtleCreditFooter(canvas, width.toFloat(), height.toFloat(), palette, options.style.label)
        bitmap
    }

    suspend fun renderCompareTableBitmap(
        items: List<CompareExportDeviceItem>,
        options: CompareTableExportOptions,
    ): Bitmap = withContext(Dispatchers.Default) {
        val validItems = items.filter { it.spec.name.isNotBlank() }.take(3)
        val width = EXPORT_WIDTH_PX
        val palette = resolveStylePalette(DeviceDetailStyle.STANDARD, options.isDarkTheme, 0xFF3A6EA5L)
        val compareMode = CompareAnalyzer.resolveCategoryMode(validItems.map { it.spec })

        val allSpecRows = buildCompareRows(validItems.map { it.spec }, options.includePrice, compareMode)
        val displayRows = if (options.diffOnly && validItems.size >= 2) {
            allSpecRows.filter { it.hasDiff }.ifEmpty { allSpecRows }
        } else {
            allSpecRows
        }
        val highlights = CompareAnalyzer.buildDifferenceHighlights(validItems.map { it.spec }).take(3)

        val padX = 48f
        val contentW = width - padX * 2f
        val headerH = 110f
        val deviceCardsH = 260f
        val highlightsH = if (highlights.isNotEmpty()) 112f + (highlights.size - 1) * 34f else 0f
        val rowHeight = 82f
        val tableHeaderH = 54f
        val footerH = 74f
        val totalHeight = (
            48f + headerH + 20f + deviceCardsH + 20f +
                (if (highlightsH > 0f) highlightsH + 20f else 0f) +
                tableHeaderH + displayRows.size * rowHeight + 36f + footerH
            ).roundToInt().coerceIn(1080, 2400)

        val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawStyleBackdrop(canvas, width.toFloat(), totalHeight.toFloat(), palette, DeviceDetailStyle.STANDARD)

        var y = 48f

        // Top Title & Mode Pill
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurface
            textSize = 46f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val pcIncludeDisplayAxis = if (compareMode == CompareCategoryMode.PC) {
            CompareAnalyzer.shouldIncludePcDisplayAxis(validItems.map { it.spec })
        } else {
            true
        }
        val headerTitle = when (compareMode) {
            CompareCategoryMode.AUDIO -> "オーディオ比較"
            CompareCategoryMode.WATCH -> "スマートウォッチ比較"
            CompareCategoryMode.PC -> "パソコン比較"
            CompareCategoryMode.MIXED -> "スペック比較（共通項目）"
            CompareCategoryMode.MOBILE -> "スペック比較"
        }
        val headerBadge = when (compareMode) {
            CompareCategoryMode.AUDIO -> "イヤホン専用スコア（7軸）"
            CompareCategoryMode.WATCH -> "ウォッチ専用スコア（7軸）"
            CompareCategoryMode.PC -> if (pcIncludeDisplayAxis) {
                "PC専用スコア（7軸）"
            } else {
                "PC専用スコア（6軸・画面除外）"
            }
            CompareCategoryMode.MIXED -> "カテゴリが異なります（共通項目のみ比較）"
            CompareCategoryMode.MOBILE -> "重視設定: ${options.weightPresetLabel}"
        }
        canvas.drawText(headerTitle, padX, y + 48f, titlePaint)
        drawPillBadge(
            canvas = canvas,
            text = headerBadge,
            x = padX,
            y = y + 66f,
            bgColor = palette.accentContainer,
            textColor = palette.onAccentContainer,
            textSizeSp = 23f,
        )
        y += headerH + 20f

        // Device Summary Cards (up to 3 columns)
        val colCount = validItems.size.coerceAtLeast(1)
        val colGap = 16f
        val cardW = (contentW - colGap * (colCount - 1)) / colCount
        val resolvedScores: List<Int> = when (compareMode) {
            CompareCategoryMode.AUDIO -> validItems.map { CompareAnalyzer.computeAudioScore(it.spec).totalScore }
            CompareCategoryMode.WATCH -> validItems.map { CompareAnalyzer.computeWatchScore(it.spec).totalScore }
            CompareCategoryMode.PC -> validItems.map {
                CompareAnalyzer.computePcScore(it.spec, includeDisplayAxis = pcIncludeDisplayAxis).totalScore
            }
            CompareCategoryMode.MOBILE -> validItems.map { it.score.totalScore }
            CompareCategoryMode.MIXED -> List(validItems.size) { 0 }
        }
        val bestScore = resolvedScores.maxOrNull() ?: 0

        validItems.forEachIndexed { idx, item ->
            val left = padX + idx * (cardW + colGap)
            val rect = RectF(left, y, left + cardW, y + deviceCardsH)
            val itemScore = resolvedScores.getOrElse(idx) { 0 }
            val isWinner = compareMode != CompareCategoryMode.MIXED &&
                validItems.size >= 2 &&
                itemScore == bestScore &&
                bestScore > 0
            drawRoundedSurface(
                canvas = canvas,
                rect = rect,
                radius = 32f,
                fillColor = if (isWinner) palette.heroSurface else palette.cardSurface,
                strokeColor = if (isWinner) palette.accent else palette.cardStroke,
                strokeWidth = if (isWinner) 3f else 1.5f,
            )

            // Thumbnail
            val thumbSize = 96f
            val thumbRect = RectF(rect.centerX() - thumbSize / 2f, rect.top + 20f, rect.centerX() + thumbSize / 2f, rect.top + 20f + thumbSize)
            drawRoundedSurface(canvas, thumbRect, 22f, palette.artStageBg, palette.cardStroke, 1.2f)
            val thumbBmp = item.linkedDevice?.let {
                DeviceIllustrationBitmapRenderer.loadOrRenderDeviceArtwork(it, 128)
            }
            if (thumbBmp != null) {
                drawBitmapCenterInside(canvas, thumbBmp, insetRect(thumbRect, 10f))
                thumbBmp.recycle()
            } else if (item.spec.isEarphones) {
                EarphoneBitmapRenderer.drawOnCanvas(
                    canvas = canvas,
                    preset = DeviceIllustrationPreset.defaultFor(DeviceCategory.EARPHONES, item.linkedDevice?.colorHex ?: 0xFF1F2227L),
                    bounds = insetRect(thumbRect, 12f),
                )
            } else if (item.spec.isSmartwatch) {
                WatchBitmapRenderer.drawOnCanvas(
                    canvas = canvas,
                    preset = DeviceIllustrationPreset.defaultFor(DeviceCategory.SMARTWATCH, item.linkedDevice?.colorHex ?: 0xFF1F2227L),
                    bounds = insetRect(thumbRect, 12f),
                )
            } else if (item.spec.isPc) {
                PcBitmapRenderer.drawOnCanvas(
                    canvas = canvas,
                    preset = DeviceIllustrationPreset.defaultFor(DeviceCategory.PC, item.linkedDevice?.colorHex ?: 0xFF3A4452L),
                    bounds = insetRect(thumbRect, 12f),
                )
            } else {
                drawFallbackPhoneSilhouette(canvas, insetRect(thumbRect, 24f), palette.accent)
            }

            // Name
            val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.onSurface
                textSize = if (colCount == 3) 24f else 28f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            drawMultilineText(
                canvas = canvas,
                text = item.spec.name,
                x = rect.left + 16f,
                y = thumbRect.bottom + 12f,
                maxWidth = rect.width() - 32f,
                paint = namePaint,
                maxLines = 2,
                alignment = Layout.Alignment.ALIGN_CENTER,
            )

            if (compareMode == CompareCategoryMode.MIXED) {
                val catPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.onSurfaceVariant
                    textSize = 23f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val catLabel = item.spec.category.label
                val catW = catPaint.measureText(catLabel)
                canvas.drawText(catLabel, rect.centerX() - catW / 2f, rect.bottom - 22f, catPaint)
            } else {
                // Score numeral + M3E progress bar
                val scorePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isWinner) palette.accent else palette.onSurface
                    textSize = 30f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val scoreLabel = "${itemScore}点"
                val scoreW = scorePaint.measureText(scoreLabel)
                canvas.drawText(scoreLabel, rect.centerX() - scoreW / 2f, rect.bottom - 34f, scorePaint)

                val barRect = RectF(rect.left + 22f, rect.bottom - 22f, rect.right - 22f, rect.bottom - 10f)
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.trackBg }
                canvas.drawRoundRect(barRect, 6f, 6f, barPaint)
                val fillRatio = (itemScore / 100f).coerceIn(0.05f, 1f)
                barPaint.color = if (isWinner) palette.accent else palette.onSurfaceVariant
                canvas.drawRoundRect(
                    RectF(barRect.left, barRect.top, barRect.left + barRect.width() * fillRatio, barRect.bottom),
                    6f,
                    6f,
                    barPaint,
                )
            }
        }
        y += deviceCardsH + 20f

        // Key Difference Highlights Card
        if (highlights.isNotEmpty()) {
            val hlRect = RectF(padX, y, padX + contentW, y + highlightsH)
            drawRoundedSurface(canvas, hlRect, 28f, palette.cardSurface, palette.cardStroke, 1.5f)
            val hlTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accent
                textSize = 23f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val hlBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.onSurface
                textSize = 24f
            }
            canvas.drawText("違いの要点", hlRect.left + 26f, hlRect.top + 36f, hlTitlePaint)
            var hy = hlRect.top + 52f
            highlights.forEach { line ->
                drawMultilineText(canvas, "• $line", hlRect.left + 26f, hy, hlRect.width() - 52f, hlBodyPaint, maxLines = 1)
                hy += 34f
            }
            y = hlRect.bottom + 20f
        }

        // Spec Comparison Table Container
        val tableH = tableHeaderH + displayRows.size * rowHeight + 12f
        val tableRect = RectF(padX, y, padX + contentW, y + tableH)
        drawRoundedSurface(canvas, tableRect, 32f, palette.cardSurface, palette.cardStroke, 1.6f)

        val labelColW = 176f
        val valueColW = (contentW - labelColW - 28f) / colCount
        val tableHeadPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurfaceVariant
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("項目", tableRect.left + 22f, tableRect.top + 36f, tableHeadPaint)
        validItems.forEachIndexed { idx, item ->
            val cx = tableRect.left + labelColW + idx * valueColW + 10f
            drawMultilineText(
                canvas = canvas,
                text = item.spec.name,
                x = cx,
                y = tableRect.top + 14f,
                maxWidth = valueColW - 14f,
                paint = tableHeadPaint,
                maxLines = 1,
            )
        }

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardStroke
            strokeWidth = 1.4f
        }
        var rowY = tableRect.top + tableHeaderH
        val rowLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurfaceVariant
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val rowValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurface
            textSize = if (colCount == 3) 21f else 23f
        }
        val rowDiffPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(palette.accent, 0.11f)
        }

        displayRows.forEach { row ->
            canvas.drawLine(tableRect.left + 16f, rowY, tableRect.right - 16f, rowY, dividerPaint)
            if (row.hasDiff) {
                canvas.drawRect(tableRect.left + 4f, rowY + 1f, tableRect.right - 4f, rowY + rowHeight - 1f, rowDiffPaint)
            }
            drawMultilineText(
                canvas = canvas,
                text = row.label,
                x = tableRect.left + 22f,
                y = rowY + 22f,
                maxWidth = labelColW - 28f,
                paint = rowLabelPaint,
                maxLines = 2,
            )
            row.values.forEachIndexed { idx, value ->
                val vx = tableRect.left + labelColW + idx * valueColW + 10f
                drawMultilineText(
                    canvas = canvas,
                    text = value,
                    x = vx,
                    y = rowY + 16f,
                    maxWidth = valueColW - 14f,
                    paint = rowValuePaint,
                    maxLines = 2,
                )
            }
            rowY += rowHeight
        }

        val badgeSuffix = if (options.diffOnly) "差分比較" else "フル比較"
        drawSubtleCreditFooter(canvas, width.toFloat(), totalHeight.toFloat(), palette, badgeSuffix)
        bitmap
    }

    suspend fun writeTempPngForShare(
        context: Context,
        bitmap: Bitmap,
        prefix: String,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val exportsDir = File(context.cacheDir, EXPORTS_DIR_NAME).apply { mkdirs() }
            cleanupOldTempExports(exportsDir)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val safePrefix = prefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "card" }
            val outFile = File(exportsDir, "gadgethub_${safePrefix}_$stamp.png")
            FileOutputStream(outFile).use { stream ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    "PNG画像の書き出しに失敗しました"
                }
                stream.flush()
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile,
            )
        }
    }

    suspend fun savePngToGallery(
        context: Context,
        bitmap: Bitmap,
        fileBaseName: String,
    ): SavePngOutcome = withContext(Dispatchers.IO) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val safeBase = fileBaseName.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "gadgethub" }
        val fileName = "GadgetHub_${safeBase}_$stamp.png"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return@withContext runCatching {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/GadgetHub")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("ギャラリーへの保存先を作成できませんでした")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                            "PNGの保存に失敗しました"
                        }
                        out.flush()
                    } ?: error("保存ストリームを開けませんでした")
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    SavePngOutcome.SavedToGallery("Pictures/GadgetHub/$fileName")
                } catch (t: Throwable) {
                    runCatching { resolver.delete(uri, null, null) }
                    throw t
                }
            }.getOrElse { err ->
                SavePngOutcome.Error(err.message ?: "画像の保存に失敗しました")
            }
        }

        // Android 7.0–9 (API 24–28): avoid legacy WRITE_EXTERNAL_STORAGE permission; route safely to share sheet.
        val tempUri = writeTempPngForShare(context, bitmap, safeBase).getOrElse { err ->
            return@withContext SavePngOutcome.Error(err.message ?: "共有用画像の書き出しに失敗しました")
        }
        SavePngOutcome.FallbackToShare(
            uri = tempUri,
            reason = "Android 9以下では共有メニューからギャラリー保存または共有ができます",
        )
    }

    fun launchImageShareSheet(context: Context, uri: Uri, title: String = "画像を共有") {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun cleanupOldTempExports(dir: File) {
        runCatching {
            val files = dir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() } ?: return
            files.drop(MAX_STALE_EXPORT_FILES).forEach { it.delete() }
        }
    }

    private data class ExportCompareRow(
        val key: String,
        val label: String,
        val values: List<String>,
        val hasDiff: Boolean,
    )

    private fun buildCompareRows(
        specs: List<CompareSpecDraft>,
        includePrice: Boolean,
        mode: CompareCategoryMode = CompareAnalyzer.resolveCategoryMode(specs),
    ): List<ExportCompareRow> {
        val rawRows = when (mode) {
            CompareCategoryMode.AUDIO -> buildList {
                add(Triple("audio_subtype", "タイプ", specs.map { it.audioSpecs.subtypeLabel }))
                add(Triple("audio_fit", "装着形式", specs.map { it.audioSpecs.fitTypeLabel }))
                add(Triple("audio_driver", "ドライバー", specs.map { it.audioSpecs.driverConfig }))
                add(Triple("audio_bt", "Bluetooth", specs.map { it.audioSpecs.formatBluetoothLabel() }))
                add(Triple("audio_codecs", "コーデック", specs.map { it.audioSpecs.formatCodecsSummary(maxItems = 5) }))
                add(Triple("audio_anc", "ANC", specs.map { it.audioSpecs.formatAncSummary() }))
                add(Triple("audio_ambient", "外音取り込み", specs.map { it.audioSpecs.formatAmbientSummary() }))
                add(Triple("audio_batt_unit", "本体再生", specs.map { it.audioSpecs.formatUnitBatterySummary() }))
                add(Triple("audio_batt_total", "ケース計再生", specs.map { it.audioSpecs.formatTotalBatterySummary() }))
                add(Triple("water", "防水・防塵", specs.map { it.audioSpecs.waterResistance.ifBlank { it.waterResistance } }))
                add(Triple("weight", "重量", specs.map { it.audioSpecs.formatWeightSummary(it.weight) }))
                if (includePrice) {
                    add(Triple("price", "参考価格", specs.map { it.referencePrice }))
                }
            }
            CompareCategoryMode.WATCH -> buildList {
                add(Triple("watch_subtype", "タイプ・形状", specs.map {
                    listOfNotNull(
                        it.watchSpecs.subtypeLabel.takeIf { s -> s.isNotEmpty() },
                        it.watchSpecs.caseShapeLabel.takeIf { s -> s.isNotEmpty() },
                    ).joinToString(" / ")
                }))
                add(Triple("watch_case", "ケース", specs.map { it.watchSpecs.formatCaseSummary() }))
                add(Triple("watch_display", "画面", specs.map { it.watchSpecs.formatDisplaySummary(it.displaySpec) }))
                add(Triple("watch_os", "OS・チップ", specs.map {
                    listOfNotNull(
                        it.watchSpecs.watchOsLabel.ifBlank { it.osRom }.takeIf { s -> s.isNotBlank() },
                        it.watchSpecs.soc.ifBlank { it.soc }.takeIf { s -> s.isNotBlank() },
                    ).joinToString(" / ")
                }))
                add(Triple("watch_nfc", "NFC/FeliCa", specs.map { it.watchSpecs.nfcPaymentLabel }))
                add(Triple("watch_gps", "GPS", specs.map { it.watchSpecs.gpsTypeLabel }))
                add(Triple("watch_sensors", "健康センサー", specs.map { it.watchSpecs.formatSensorsSummary(maxItems = 4) }))
                add(Triple("watch_battery", "バッテリー", specs.map { it.watchSpecs.formatBatterySummary(it.battery) }))
                add(Triple("water", "防水・耐衝撃", specs.map { it.watchSpecs.waterDurability.ifBlank { it.waterResistance } }))
                add(Triple("weight", "重量", specs.map { it.watchSpecs.formatWeightSummary(it.weight) }))
                if (includePrice) {
                    add(Triple("price", "参考価格", specs.map { it.referencePrice }))
                }
            }
            CompareCategoryMode.PC -> buildList {
                add(Triple("pc_type", "タイプ・型番", specs.map {
                    listOfNotNull(
                        it.pcSpecs.subtypeShortLabel.takeIf { s -> s.isNotEmpty() },
                        DeviceDetailSpecSplitter.cleanValue(it.pcSpecs.skuModelNumber).takeIf { s -> s.isNotEmpty() },
                    ).joinToString(" / ")
                }))
                add(Triple("pc_cpu", "CPU・NPU", specs.map { it.pcSpecs.formatCpuSummary(it.soc) }))
                add(Triple("pc_gpu", "GPU・VRAM", specs.map { it.pcSpecs.formatGpuSummary() }))
                add(Triple("pc_memory", "メモリ", specs.map { it.pcSpecs.formatMemorySummary(it.memoryStorage) }))
                add(Triple("pc_storage", "ストレージ", specs.map { it.pcSpecs.storageSummary }))
                val displayVals = specs.map { it.pcSpecs.formatDisplaySummary(it.displaySpec) }
                if (displayVals.any { it.isNotBlank() }) {
                    add(Triple("pc_display", "ディスプレイ", displayVals))
                }
                add(Triple("pc_network", "通信・LAN", specs.map { it.pcSpecs.formatWirelessSummary() }))
                add(Triple("pc_ports", "ポート", specs.map { it.pcSpecs.formatPortsSummary(maxItems = 5) }))
                add(Triple("pc_os", "OS", specs.map { it.pcSpecs.osLabel.ifBlank { it.osRom } }))
                add(Triple("pc_power", "電源・電池", specs.map { it.pcSpecs.formatPowerOrBatterySummary(it.battery, it.charging) }))
                add(Triple("weight", "重量", specs.map { it.pcSpecs.formatWeightSummary(it.weight) }))
                if (includePrice) {
                    add(Triple("price", "参考価格", specs.map { it.referencePrice }))
                }
            }
            CompareCategoryMode.MIXED -> buildList {
                add(Triple("category", "カテゴリ", specs.map { it.category.label }))
                add(Triple("manufacturer", "メーカー", specs.map { it.manufacturer }))
                add(Triple("year", "発売/購入年", specs.map {
                    it.releaseOrPurchaseYear.ifBlank {
                        when {
                            it.isEarphones -> it.audioSpecs.releaseYear
                            it.isSmartwatch -> it.watchSpecs.releaseYear
                            it.isPc -> it.pcSpecs.releaseYear
                            else -> ""
                        }
                    }
                }))
                add(Triple("water", "防水・防塵", specs.map {
                    when {
                        it.isEarphones -> it.audioSpecs.waterResistance.ifBlank { it.waterResistance }
                        it.isSmartwatch -> it.watchSpecs.waterDurability.ifBlank { it.waterResistance }
                        it.isPc -> ""
                        else -> it.waterResistance
                    }
                }))
                add(Triple("weight", "重量", specs.map {
                    when {
                        it.isEarphones -> it.audioSpecs.formatWeightSummary(it.weight)
                        it.isSmartwatch -> it.watchSpecs.formatWeightSummary(it.weight)
                        it.isPc -> it.pcSpecs.formatWeightSummary(it.weight)
                        else -> it.weight
                    }
                }))
                if (includePrice) {
                    add(Triple("price", "参考価格", specs.map { it.referencePrice }))
                }
            }
            CompareCategoryMode.MOBILE -> buildList {
                add(Triple("display", "画面", specs.map { it.displaySpec }))
                add(Triple("soc", "SoC", specs.map { it.soc }))
                add(Triple("camera", "カメラ", specs.map { it.cameraSummary }))
                add(Triple("memory", "メモリ/容量", specs.map { it.memoryStorage }))
                add(Triple("battery", "電池", specs.map { it.battery }))
                add(Triple("charging", "充電", specs.map { it.charging }))
                add(Triple("weight", "重さ", specs.map { it.weight }))
                add(Triple("felica", "FeliCa", specs.map { it.felicaSupport }))
                add(Triple("water", "防水・防塵", specs.map { it.waterResistance }))
                add(Triple("os", "OS / ROM", specs.map { it.osRom }))
                if (includePrice) {
                    add(Triple("price", "参考価格", specs.map { it.referencePrice }))
                }
            }
        }
        return rawRows.map { (key, label, values) ->
            ExportCompareRow(
                key = key,
                label = label,
                values = values.map { CompareAnalyzer.formatCellDisplay(key, it) },
                hasDiff = CompareAnalyzer.hasMeaningfulDifference(key, values),
            )
        }
    }

    private data class StylePalette(
        val bgTop: Int,
        val bgBottom: Int,
        val heroSurface: Int,
        val cardSurface: Int,
        val artStageBg: Int,
        val cardStroke: Int,
        val onSurface: Int,
        val onSurfaceVariant: Int,
        val accent: Int,
        val accentContainer: Int,
        val onAccentContainer: Int,
        val trackBg: Int,
    )

    private fun resolveStylePalette(
        style: DeviceDetailStyle,
        isDark: Boolean,
        deviceColorHex: Long,
    ): StylePalette {
        val deviceTint = (deviceColorHex.toInt() or 0xFF000000.toInt())
        return when (style) {
            DeviceDetailStyle.NOTHING_OS -> StylePalette(
                bgTop = 0xFF08090B.toInt(),
                bgBottom = 0xFF101216.toInt(),
                heroSurface = 0xFF17191E.toInt(),
                cardSurface = 0xFF15171C.toInt(),
                artStageBg = 0xFF0E1014.toInt(),
                cardStroke = 0xFF2D313A.toInt(),
                onSurface = 0xFFF5F6F8.toInt(),
                onSurfaceVariant = 0xFFA2A8B4.toInt(),
                accent = 0xFFD71921.toInt(),
                accentContainer = 0xFF2B1416.toInt(),
                onAccentContainer = 0xFFFFB4B8.toInt(),
                trackBg = 0xFF2B2F37.toInt(),
            )

            DeviceDetailStyle.COLOR_OS_17 -> if (isDark) {
                StylePalette(
                    bgTop = 0xFF131A2A.toInt(),
                    bgBottom = 0xFF191326.toInt(),
                    heroSurface = 0xFF20293E.toInt(),
                    cardSurface = 0xFF1C2334.toInt(),
                    artStageBg = 0xFF151B29.toInt(),
                    cardStroke = 0xFF394664.toInt(),
                    onSurface = 0xFFF3F6FF.toInt(),
                    onSurfaceVariant = 0xFFB0BCD6.toInt(),
                    accent = 0xFF7CB8FF.toInt(),
                    accentContainer = 0xFF223C62.toInt(),
                    onAccentContainer = 0xFFD6E9FF.toInt(),
                    trackBg = 0xFF2E3852.toInt(),
                )
            } else {
                StylePalette(
                    bgTop = 0xFFEBF3FF.toInt(),
                    bgBottom = 0xFFF6EEFF.toInt(),
                    heroSurface = 0xFFFFFFFF.toInt(),
                    cardSurface = 0xF5FFFFFF.toInt(),
                    artStageBg = 0xFFF0F4FC.toInt(),
                    cardStroke = 0xFFD3DFF2.toInt(),
                    onSurface = 0xFF172030.toInt(),
                    onSurfaceVariant = 0xFF56657D.toInt(),
                    accent = 0xFF2F6DE1.toInt(),
                    accentContainer = 0xFFDDE9FF.toInt(),
                    onAccentContainer = 0xFF12367D.toInt(),
                    trackBg = 0xFFDCE5F5.toInt(),
                )
            }

            DeviceDetailStyle.HYPER_OS -> StylePalette(
                bgTop = 0xFF0E1324.toInt(),
                bgBottom = 0xFF1B1433.toInt(),
                heroSurface = 0x33FFFFFF,
                cardSurface = 0x24FFFFFF,
                artStageBg = 0x1EFFFFFF,
                cardStroke = 0x44FFFFFF,
                onSurface = 0xFFFFFFFF.toInt(),
                onSurfaceVariant = 0xFFD0D8EE.toInt(),
                accent = 0xFF8ED1FF.toInt(),
                accentContainer = 0x3A8ED1FF,
                onAccentContainer = 0xFFE6F6FF.toInt(),
                trackBg = 0x33FFFFFF,
            )

            DeviceDetailStyle.STANDARD -> if (isDark) {
                StylePalette(
                    bgTop = 0xFF111419.toInt(),
                    bgBottom = 0xFF171B23.toInt(),
                    heroSurface = 0xFF1E232D.toInt(),
                    cardSurface = 0xFF1B2028.toInt(),
                    artStageBg = 0xFF14181F.toInt(),
                    cardStroke = 0xFF2E3644.toInt(),
                    onSurface = 0xFFECEFF4.toInt(),
                    onSurfaceVariant = 0xFFA5B0C2.toInt(),
                    accent = blendWithWhite(deviceTint, 0.35f),
                    accentContainer = withAlpha(deviceTint, 0.28f),
                    onAccentContainer = 0xFFE8F1FF.toInt(),
                    trackBg = 0xFF2D3440.toInt(),
                )
            } else {
                StylePalette(
                    bgTop = 0xFFF4F6FA.toInt(),
                    bgBottom = 0xFFECEFF6.toInt(),
                    heroSurface = 0xFFFFFFFF.toInt(),
                    cardSurface = 0xFFFAFBFD.toInt(),
                    artStageBg = 0xFFEEF2F8.toInt(),
                    cardStroke = 0xFFD8DFEB.toInt(),
                    onSurface = 0xFF1A1E26.toInt(),
                    onSurfaceVariant = 0xFF5A6577.toInt(),
                    accent = deviceTint,
                    accentContainer = withAlpha(deviceTint, 0.14f),
                    onAccentContainer = 0xFF1B2B44.toInt(),
                    trackBg = 0xFFDCE2EE.toInt(),
                )
            }
        }
    }

    private fun drawStyleBackdrop(
        canvas: Canvas,
        width: Float,
        height: Float,
        palette: StylePalette,
        style: DeviceDetailStyle,
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                width,
                height,
                palette.bgTop,
                palette.bgBottom,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        // Subtle ambient tonal aura
        val orb1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.82f,
                height * 0.14f,
                width * 0.62f,
                intArrayOf(
                    withAlpha(palette.accent, if (style == DeviceDetailStyle.HYPER_OS) 0.42f else 0.18f),
                    Color.TRANSPARENT,
                ),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(width * 0.82f, height * 0.14f, width * 0.62f, orb1)

        if (style == DeviceDetailStyle.HYPER_OS || style == DeviceDetailStyle.COLOR_OS_17) {
            val orb2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.18f,
                    height * 0.84f,
                    width * 0.58f,
                    intArrayOf(withAlpha(0xFF9E7BFF.toInt(), 0.25f), Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawCircle(width * 0.18f, height * 0.84f, width * 0.58f, orb2)
        }
    }

    private fun drawSpecBentoTile(
        canvas: Canvas,
        rect: RectF,
        label: String,
        value: String,
        palette: StylePalette,
        style: DeviceDetailStyle,
    ) {
        drawRoundedSurface(canvas, rect, 30f, palette.cardSurface, palette.cardStroke, 1.6f)
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurfaceVariant
            textSize = 22f
            typeface = if (style == DeviceDetailStyle.NOTHING_OS) {
                Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            } else {
                Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurface
            textSize = if (rect.height() < 130f) 24f else 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(label, rect.left + 26f, rect.top + 38f, labelPaint)
        drawMultilineText(
            canvas = canvas,
            text = value,
            x = rect.left + 26f,
            y = rect.top + 52f,
            maxWidth = rect.width() - 52f,
            paint = valuePaint,
            maxLines = if (rect.height() < 130f) 2 else 3,
        )
    }

    private fun drawSubtleCreditFooter(
        canvas: Canvas,
        width: Float,
        height: Float,
        palette: StylePalette,
        styleTag: String,
    ) {
        val creditPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(palette.onSurfaceVariant, 0.72f)
            textSize = 23f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val text = "$styleTag  ·  ガジェットハブ"
        val tw = creditPaint.measureText(text)
        canvas.drawText(text, width - 56f - tw, height - 30f, creditPaint)
    }

    private fun drawRoundedSurface(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        fillColor: Int,
        strokeColor: Int,
        strokeWidth: Float,
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(rect, radius, radius, fillPaint)
        if (strokeWidth > 0f) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = strokeColor
                style = Paint.Style.STROKE
                this.strokeWidth = strokeWidth
            }
            canvas.drawRoundRect(rect, radius, radius, borderPaint)
        }
    }

    private fun drawPillBadge(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        bgColor: Int,
        textColor: Int,
        textSizeSp: Float,
    ): Float {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = textSizeSp
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val fm = paint.fontMetrics
        val textH = fm.descent - fm.ascent
        val pillH = textH + 18f
        val pillW = paint.measureText(text) + 34f
        val rect = RectF(x, y, x + pillW, y + pillH)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, bgPaint)
        canvas.drawText(text, x + 17f, y + 9f - fm.ascent, paint)
        return pillH
    }

    private fun drawMultilineText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        maxWidth: Float,
        paint: TextPaint,
        maxLines: Int,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
    ): Float {
        val safeW = maxWidth.roundToInt().coerceAtLeast(32)
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, safeW)
            .setAlignment(alignment)
            .setLineSpacing(4f, 1.0f)
            .setIncludePad(false)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    private fun drawBitmapCenterInside(canvas: Canvas, bitmap: Bitmap, target: RectF) {
        if (bitmap.width <= 0 || bitmap.height <= 0) return
        val scale = min(target.width() / bitmap.width.toFloat(), target.height() / bitmap.height.toFloat())
        val drawW = bitmap.width * scale
        val drawH = bitmap.height * scale
        val dst = RectF(
            target.centerX() - drawW / 2f,
            target.centerY() - drawH / 2f,
            target.centerX() + drawW / 2f,
            target.centerY() + drawH / 2f,
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(bitmap, Rect(0, 0, bitmap.width, bitmap.height), dst, paint)
    }

    private fun drawFallbackPhoneSilhouette(canvas: Canvas, target: RectF, accent: Int) {
        val bodyW = min(target.width() * 0.56f, target.height() * 0.52f)
        val bodyH = bodyW * 1.92f
        val rect = RectF(
            target.centerX() - bodyW / 2f,
            target.centerY() - bodyH / 2f,
            target.centerX() + bodyW / 2f,
            target.centerY() + bodyH / 2f,
        )
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(accent, 0.7f)
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(rect, 24f, 24f, stroke)
    }

    private fun insetRect(r: RectF, inset: Float): RectF =
        RectF(r.left + inset, r.top + inset, r.right - inset, r.bottom - inset)

    private fun withAlpha(color: Int, alphaFraction: Float): Int {
        val a = (alphaFraction.coerceIn(0f, 1f) * 255f).roundToInt()
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun blendWithWhite(color: Int, fraction: Float): Int {
        val f = fraction.coerceIn(0f, 1f)
        val r = (Color.red(color) + (255 - Color.red(color)) * f).roundToInt()
        val g = (Color.green(color) + (255 - Color.green(color)) * f).roundToInt()
        val b = (Color.blue(color) + (255 - Color.blue(color)) * f).roundToInt()
        return Color.rgb(r, g, b)
    }
}
