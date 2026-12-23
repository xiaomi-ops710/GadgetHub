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
    val colorOsHeroBgPath: String = "",
    val colorOsHeroBgScrimAlpha: Float = 0.34f,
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
                var autoH = 1160
                if (effectiveCost != null || (options.includeCost && DeviceDetailSpecSplitter.formatPriceDisplay(device.referencePrice).isNotBlank())) {
                    autoH += 136
                }
                if (memoText.isNotBlank()) autoH += 146
                autoH.coerceIn(1080, 1520)
            }
        }

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val palette = resolveStylePalette(options.style, options.isDarkTheme, device.colorHex)
        val specCards = buildDeviceSpecCards(device)
        val heroHeadline = resolveDeviceHeroHeadline(device, options.style)
        val subLine = buildDeviceHeroSubLine(device, options.style)
        val statusLabel = buildList {
            add(device.statusEnum.label)
            DeviceDetailSpecSplitter.cleanValue(device.role).takeIf { it.isNotEmpty() }?.let { add(it) }
        }.joinToString(" · ")

        val ctx = DeviceCardRenderContext(
            device = device,
            options = options,
            palette = palette,
            width = width.toFloat(),
            height = height.toFloat(),
            specCards = specCards,
            heroHeadline = heroHeadline,
            subLine = subLine,
            statusLabel = statusLabel,
            effectiveCost = effectiveCost,
            memoText = memoText,
        )

        when (options.style) {
            DeviceDetailStyle.NOTHING_OS -> renderNothingOsDeviceCard(canvas, ctx)
            DeviceDetailStyle.COLOR_OS_17 -> renderColorOsDeviceCard(canvas, ctx)
            DeviceDetailStyle.HYPER_OS -> renderHyperOsDeviceCard(canvas, ctx)
            DeviceDetailStyle.STANDARD -> renderStandardDeviceCard(canvas, ctx)
        }
        bitmap
    }

    private data class ExportSpecEntry(
        val iconKind: String,
        val label: String,
        val value: String,
    )

    private data class DeviceCardRenderContext(
        val device: DeviceEntity,
        val options: DeviceCardExportOptions,
        val palette: StylePalette,
        val width: Float,
        val height: Float,
        val specCards: List<ExportSpecEntry>,
        val heroHeadline: String,
        val subLine: String,
        val statusLabel: String,
        val effectiveCost: EffectiveCostSummary?,
        val memoText: String,
    ) {
        val isSquare: Boolean get() = options.aspectRatio == ExportAspectRatio.SQUARE_1_1
        val extraCardsCount: Int get() = (if (options.includeCost) 1 else 0) + (if (memoText.isNotBlank()) 1 else 0)
    }

    private fun resolveDeviceHeroHeadline(device: DeviceEntity, style: DeviceDetailStyle): String {
        return if (device.isEarphones) {
            val h = device.audioSpecs.formatHeroHeadline()
            when (style) {
                DeviceDetailStyle.NOTHING_OS -> h.uppercase(Locale.US)
                DeviceDetailStyle.COLOR_OS_17, DeviceDetailStyle.HYPER_OS -> h
                DeviceDetailStyle.STANDARD -> DeviceDetailSpecSplitter.cleanValue(device.manufacturer).ifBlank { h }
            }
        } else if (device.isSmartwatch) {
            val h = device.watchSpecs.formatHeroHeadline(device.osRom)
            when (style) {
                DeviceDetailStyle.NOTHING_OS -> h.uppercase(Locale.US)
                DeviceDetailStyle.COLOR_OS_17, DeviceDetailStyle.HYPER_OS -> h
                DeviceDetailStyle.STANDARD -> DeviceDetailSpecSplitter.cleanValue(device.manufacturer).ifBlank { h }
            }
        } else if (device.isPc) {
            val h = device.pcSpecs.formatHeroHeadline(device.osRom)
            when (style) {
                DeviceDetailStyle.NOTHING_OS -> h.uppercase(Locale.US)
                DeviceDetailStyle.COLOR_OS_17, DeviceDetailStyle.HYPER_OS -> h
                DeviceDetailStyle.STANDARD -> DeviceDetailSpecSplitter.cleanValue(device.manufacturer).ifBlank { h }
            }
        } else {
            val (heroOsTitle, _) = DeviceDetailSpecSplitter.resolveHeroOsHeadline(device)
            when (style) {
                DeviceDetailStyle.NOTHING_OS -> heroOsTitle.uppercase(Locale.US)
                DeviceDetailStyle.COLOR_OS_17, DeviceDetailStyle.HYPER_OS -> heroOsTitle
                DeviceDetailStyle.STANDARD -> DeviceDetailSpecSplitter.cleanValue(device.manufacturer)
                    .ifBlank { device.categoryEnum.label }
            }
        }
    }

    private fun buildDeviceHeroSubLine(device: DeviceEntity, style: DeviceDetailStyle): String {
        val parts = when {
            device.isEarphones -> listOfNotNull(
                DeviceDetailSpecSplitter.cleanValue(device.modelNumber).takeIf { it.isNotEmpty() },
                DeviceDetailSpecSplitter.cleanValue(device.colorName).takeIf { it.isNotEmpty() },
                if (style == DeviceDetailStyle.STANDARD) {
                    device.audioSpecs.formatHeroHeadline().takeIf { it.isNotEmpty() }
                } else {
                    DeviceDetailSpecSplitter.cleanValue(device.manufacturer).takeIf { it.isNotEmpty() }
                },
            )
            device.isSmartwatch -> listOfNotNull(
                DeviceDetailSpecSplitter.cleanValue(device.modelNumber).takeIf { it.isNotEmpty() },
                DeviceDetailSpecSplitter.cleanValue(device.colorName).takeIf { it.isNotEmpty() },
                if (style == DeviceDetailStyle.STANDARD) {
                    device.watchSpecs.formatCaseSummary()
                        .ifEmpty { device.watchSpecs.formatHeroHeadline(device.osRom) }
                        .takeIf { it.isNotEmpty() }
                } else {
                    DeviceDetailSpecSplitter.cleanValue(device.manufacturer).takeIf { it.isNotEmpty() }
                },
            )
            device.isPc -> listOfNotNull(
                DeviceDetailSpecSplitter.cleanValue(device.pcSpecs.skuModelNumber)
                    .ifEmpty { DeviceDetailSpecSplitter.cleanValue(device.modelNumber) }
                    .takeIf { it.isNotEmpty() },
                DeviceDetailSpecSplitter.cleanValue(device.colorName).takeIf { it.isNotEmpty() },
                if (style == DeviceDetailStyle.STANDARD) {
                    device.pcSpecs.formatHeroHeadline(device.osRom).takeIf { it.isNotEmpty() }
                } else {
                    DeviceDetailSpecSplitter.cleanValue(device.manufacturer).takeIf { it.isNotEmpty() }
                },
            )
            else -> listOfNotNull(
                DeviceDetailSpecSplitter.cleanValue(device.modelNumber).takeIf { it.isNotEmpty() },
                DeviceDetailSpecSplitter.cleanValue(device.colorName).takeIf { it.isNotEmpty() },
                if (style == DeviceDetailStyle.STANDARD) {
                    DeviceDetailSpecSplitter.cleanValue(device.osRom).takeIf { it.isNotEmpty() }
                } else {
                    DeviceDetailSpecSplitter.cleanValue(device.manufacturer).takeIf { it.isNotEmpty() }
                },
            )
        }
        return parts.distinct().joinToString(" · ")
    }

    private fun buildDeviceSpecCards(device: DeviceEntity): List<ExportSpecEntry> {
        return when {
            device.isEarphones -> {
                val tiles = device.audioSpecs
                    .buildPrimaryTiles(
                        fallbackWater = device.waterResistance,
                        fallbackWeight = device.weight,
                    )
                    .take(6)
                    .map { ExportSpecEntry(iconKind = mapSpecIconKind(it.key), label = it.label, value = it.value) }
                tiles.ifEmpty {
                    listOf(
                        ExportSpecEntry("audio", "タイプ", device.audioSpecs.subtypeLabel.ifBlank { "イヤホン" }),
                        ExportSpecEntry("chip", "メーカー", DeviceDetailSpecSplitter.cleanValue(device.manufacturer).ifBlank { "未入力" }),
                    )
                }
            }
            device.isSmartwatch -> {
                val tiles = device.watchSpecs
                    .buildPrimaryTiles(
                        fallbackOs = device.osRom,
                        fallbackDisplay = device.displaySpec,
                        fallbackBattery = device.battery,
                        fallbackWater = device.waterResistance,
                        fallbackWeight = device.weight,
                    )
                    .take(6)
                    .map { ExportSpecEntry(iconKind = mapSpecIconKind(it.key), label = it.label, value = it.value) }
                tiles.ifEmpty {
                    listOf(
                        ExportSpecEntry("watch", "タイプ", device.watchSpecs.subtypeLabel.ifBlank { "スマートウォッチ" }),
                        ExportSpecEntry("chip", "メーカー", DeviceDetailSpecSplitter.cleanValue(device.manufacturer).ifBlank { "未入力" }),
                    )
                }
            }
            device.isPc -> {
                val tiles = device.pcSpecs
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
                    .map { ExportSpecEntry(iconKind = mapSpecIconKind(it.key), label = it.label, value = it.value) }
                tiles.ifEmpty {
                    listOf(
                        ExportSpecEntry("pc", "タイプ", device.pcSpecs.subtypeLabel.ifBlank { "パソコン" }),
                        ExportSpecEntry("chip", "メーカー", DeviceDetailSpecSplitter.cleanValue(device.manufacturer).ifBlank { "未入力" }),
                    )
                }
            }
            else -> {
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
                    ExportSpecEntry("chip", "プロセッサ", DeviceDetailSpecSplitter.cleanValue(device.soc).ifBlank { "未入力" }),
                    ExportSpecEntry("display", "画面", DeviceDetailSpecSplitter.cleanValue(device.displaySpec).ifBlank { "未入力" }),
                    ExportSpecEntry("memory", "メモリ / 容量", memorySummary.ifBlank { "未入力" }),
                    ExportSpecEntry(
                        "battery",
                        "バッテリー",
                        listOfNotNull(
                            DeviceDetailSpecSplitter.cleanValue(device.battery).takeIf { it.isNotEmpty() },
                            DeviceDetailSpecSplitter.cleanValue(device.charging).takeIf { it.isNotEmpty() },
                        ).joinToString(" · ").ifBlank { "未入力" },
                    ),
                    ExportSpecEntry("camera", "カメラ", cameraText.ifBlank { "未入力" }),
                    ExportSpecEntry(
                        "weight",
                        "重さ / 防水・FeliCa",
                        listOfNotNull(
                            DeviceDetailSpecSplitter.cleanValue(device.weight).takeIf { it.isNotEmpty() },
                            DeviceDetailSpecSplitter.cleanValue(device.waterResistance).takeIf { it.isNotEmpty() },
                            DeviceDetailSpecSplitter.cleanValue(device.felicaSupport).takeIf { it.isNotEmpty() }?.let { "FeliCa: $it" },
                        ).joinToString(" · ").ifBlank { "未入力" },
                    ),
                )
            }
        }
    }

    private fun mapSpecIconKind(key: String): String {
        val lower = key.lowercase(Locale.US)
        return when {
            lower.contains("cpu") || lower.contains("soc") || lower.contains("chip") || lower.contains("gpu") -> "chip"
            lower.contains("display") || lower.contains("screen") -> "display"
            lower.contains("mem") || lower.contains("ram") || lower.contains("storage") -> "memory"
            lower.contains("batt") || lower.contains("power") || lower.contains("charg") -> "battery"
            lower.contains("cam") -> "camera"
            lower.contains("anc") || lower.contains("codec") || lower.contains("driver") || lower.contains("audio") || lower.contains("bt") || lower.contains("bluetooth") -> "audio"
            lower.contains("watch") || lower.contains("case") || lower.contains("sensor") || lower.contains("gps") || lower.contains("nfc") -> "watch"
            lower.contains("port") || lower.contains("lan") || lower.contains("os") || lower.contains("pc") -> "pc"
            else -> "weight"
        }
    }

    private fun drawDeviceArtworkTransparent(
        canvas: Canvas,
        device: DeviceEntity,
        bounds: RectF,
        accentColor: Int,
    ) {
        val side = max(bounds.width(), bounds.height()).roundToInt().coerceIn(128, 768)
        val artworkBitmap = DeviceIllustrationBitmapRenderer.loadOrRenderDeviceArtwork(device, side)
        if (artworkBitmap != null) {
            drawBitmapCenterInside(canvas, artworkBitmap, bounds)
            artworkBitmap.recycle()
        } else if (device.isEarphones) {
            EarphoneBitmapRenderer.drawOnCanvas(
                canvas = canvas,
                preset = DeviceIllustrationPreset.defaultFor(DeviceCategory.EARPHONES, device.colorHex),
                bounds = bounds,
            )
        } else if (device.isSmartwatch) {
            WatchBitmapRenderer.drawOnCanvas(
                canvas = canvas,
                preset = DeviceIllustrationPreset.defaultFor(DeviceCategory.SMARTWATCH, device.colorHex),
                bounds = bounds,
            )
        } else if (device.isPc) {
            PcBitmapRenderer.drawOnCanvas(
                canvas = canvas,
                preset = DeviceIllustrationPreset.defaultFor(DeviceCategory.PC, device.colorHex),
                bounds = bounds,
            )
        } else {
            drawFallbackPhoneSilhouette(canvas, insetRect(bounds, 24f), accentColor)
        }
    }

    // -------------------------------------------------------------------------
    // Style 1: STANDARD (M3E Tonal Hero with floating left artwork + Bento icon grid)
    // -------------------------------------------------------------------------
    private fun renderStandardDeviceCard(canvas: Canvas, ctx: DeviceCardRenderContext) {
        val palette = ctx.palette
        drawStyleBackdrop(canvas, ctx.width, ctx.height, palette, DeviceDetailStyle.STANDARD)

        val padX = 56f
        val contentW = ctx.width - padX * 2f
        var cursorY = 54f

        val heroH = if (ctx.isSquare) 308f else 372f
        val heroRect = RectF(padX, cursorY, padX + contentW, cursorY + heroH)
        drawRoundedSurface(canvas, heroRect, 44f, palette.heroSurface, palette.cardStroke, 1.8f)

        // Left floating transparent artwork (no rectangular stage box!)
        val artW = if (ctx.isSquare) 216f else 258f
        val artH = heroH - 56f
        val artRect = RectF(
            heroRect.left + 32f,
            heroRect.centerY() - artH / 2f,
            heroRect.left + 32f + artW,
            heroRect.centerY() + artH / 2f,
        )
        drawDeviceArtworkTransparent(canvas, ctx.device, artRect, palette.accent)

        // Right M3E editorial title stack
        val textLeft = artRect.right + 28f
        val textMaxW = (heroRect.right - textLeft - 34f).coerceAtLeast(220f)
        var ty = heroRect.top + 42f

        ty += drawPillBadge(
            canvas = canvas,
            text = ctx.statusLabel,
            x = textLeft,
            y = ty,
            bgColor = palette.accentContainer,
            textColor = palette.onAccentContainer,
            textSizeSp = 23f,
        ) + 16f

        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent
            textSize = 25f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        ty += drawMultilineText(canvas, ctx.heroHeadline, textLeft, ty, textMaxW, brandPaint, maxLines = 1) + 8f

        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurface
            textSize = if (ctx.device.name.length > 20) 42f else 50f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        ty += drawMultilineText(canvas, ctx.device.name.ifBlank { "名称未設定" }, textLeft, ty, textMaxW, namePaint, maxLines = 2) + 10f

        if (ctx.subLine.isNotEmpty() && ty < heroRect.bottom - 30f) {
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.onSurfaceVariant
                textSize = 24f
            }
            drawMultilineText(canvas, ctx.subLine, textLeft, ty, textMaxW, subPaint, maxLines = 2)
        }

        cursorY = heroRect.bottom + 24f
        cursorY = drawSpecGridSection(
            canvas = canvas,
            ctx = ctx,
            padX = padX,
            startY = cursorY,
            contentW = contentW,
            tileRadius = 32f,
            iconStyle = SpecIconBadgeStyle.TONAL_CIRCLE,
        )
        drawOptionalCostAndMemoCards(canvas, ctx, padX, cursorY, contentW, 30f)
        drawSubtleCreditFooter(canvas, ctx.width, ctx.height, palette, "標準")
    }

    // -------------------------------------------------------------------------
    // Style 2: NOTHING_OS (Pure Black + Asymmetric 2-Card Left / Tall Artwork Right + Dot Matrix + Red Dot)
    // -------------------------------------------------------------------------
    private fun renderNothingOsDeviceCard(canvas: Canvas, ctx: DeviceCardRenderContext) {
        val palette = ctx.palette
        // Pure pitch-black canvas
        canvas.drawColor(0xFF000000.toInt())

        val padX = 52f
        val contentW = ctx.width - padX * 2f
        var cursorY = 50f

        val heroTotalH = if (ctx.isSquare) 334f else 412f
        val gap = 18f
        val leftColW = contentW * 0.54f
        val rightColW = contentW - leftColW - gap
        val topLeftH = heroTotalH * 0.48f
        val bottomLeftH = heroTotalH - topLeftH - gap

        // Top-Left Card: Red dot + Dot-Matrix style OS/Headline
        val topLeftRect = RectF(padX, cursorY, padX + leftColW, cursorY + topLeftH)
        drawRoundedSurface(canvas, topLeftRect, 36f, palette.heroSurface, palette.cardStroke, 1.6f)
        // Subtle dot-matrix grid decoration top-right of card
        drawNothingDotMatrixAccent(
            canvas = canvas,
            startX = topLeftRect.right - 92f,
            startY = topLeftRect.top + 26f,
            dotColor = withAlpha(palette.onSurface, 0.22f),
        )
        // Signature Nothing Red Dot
        val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD71921.toInt() }
        canvas.drawCircle(topLeftRect.left + 36f, topLeftRect.top + 38f, 9f, redPaint)

        val ndotEyebrow = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurfaceVariant
            textSize = 20f
            letterSpacing = 0.14f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText(ctx.device.categoryEnum.name, topLeftRect.left + 58f, topLeftRect.top + 45f, ndotEyebrow)

        val ndotHeadline = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurface
            textSize = if (ctx.heroHeadline.length > 16) 28f else 34f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        drawMultilineText(
            canvas = canvas,
            text = ctx.heroHeadline.uppercase(Locale.US),
            x = topLeftRect.left + 28f,
            y = topLeftRect.bottom - 76f,
            maxWidth = topLeftRect.width() - 56f,
            paint = ndotHeadline,
            maxLines = 2,
        )

        // Bottom-Left Card: Status + Manufacturer + Bold Device Name
        val bottomLeftRect = RectF(padX, topLeftRect.bottom + gap, padX + leftColW, cursorY + heroTotalH)
        drawRoundedSurface(canvas, bottomLeftRect, 36f, palette.cardSurface, palette.cardStroke, 1.6f)
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurfaceVariant
            textSize = 22f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val metaLine = buildList {
            add(ctx.device.statusEnum.label)
            DeviceDetailSpecSplitter.cleanValue(ctx.device.manufacturer).takeIf { it.isNotEmpty() }?.let { add(it) }
        }.joinToString(" / ")
        drawMultilineText(
            canvas = canvas,
            text = metaLine,
            x = bottomLeftRect.left + 28f,
            y = bottomLeftRect.top + 28f,
            maxWidth = bottomLeftRect.width() - 56f,
            paint = metaPaint,
            maxLines = 1,
        )
        val nothingNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurface
            textSize = if (ctx.device.name.length > 18) 34f else 40f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        drawMultilineText(
            canvas = canvas,
            text = ctx.device.name.ifBlank { "名称未設定" },
            x = bottomLeftRect.left + 28f,
            y = bottomLeftRect.top + 66f,
            maxWidth = bottomLeftRect.width() - 56f,
            paint = nothingNamePaint,
            maxLines = 2,
        )

        // Right Tall Showcase Zone: floating transparent artwork directly on pure dark matte panel
        val rightRect = RectF(topLeftRect.right + gap, cursorY, padX + contentW, cursorY + heroTotalH)
        drawRoundedSurface(canvas, rightRect, 36f, 0xFF0A0A0C.toInt(), palette.cardStroke, 1.4f)
        drawDeviceArtworkTransparent(canvas, ctx.device, insetRect(rightRect, 26f), palette.onSurface)

        cursorY = rightRect.bottom + 20f
        cursorY = drawSpecGridSection(
            canvas = canvas,
            ctx = ctx,
            padX = padX,
            startY = cursorY,
            contentW = contentW,
            tileRadius = 32f,
            iconStyle = SpecIconBadgeStyle.NOTHING_MONO,
        )
        drawOptionalCostAndMemoCards(canvas, ctx, padX, cursorY, contentW, 28f)

        // Nothing OS monochrome + red dot footer
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(palette.onSurfaceVariant, 0.78f)
            textSize = 21f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val footerText = "NOTHING OS  ·  ガジェットハブ"
        val tw = footerPaint.measureText(footerText)
        val fx = ctx.width - padX - tw
        canvas.drawCircle(fx - 16f, ctx.height - 37f, 5.5f, redPaint)
        canvas.drawText(footerText, fx, ctx.height - 30f, footerPaint)
    }

    // -------------------------------------------------------------------------
    // Style 3: COLOR_OS_17 (Organic Fluid Gradient / Custom Hero Wallpaper + Centered Title + Mini-Bar + Clean Icon List)
    // -------------------------------------------------------------------------
    private fun renderColorOsDeviceCard(canvas: Canvas, ctx: DeviceCardRenderContext) {
        val palette = ctx.palette
        drawStyleBackdrop(canvas, ctx.width, ctx.height, palette, DeviceDetailStyle.COLOR_OS_17)

        val padX = 52f
        val contentW = ctx.width - padX * 2f
        var cursorY = 50f

        // 1. Organic Fluid Gradient Hero Card (blends custom colorOsHeroBgPath if set!)
        val heroH = if (ctx.isSquare) 296f else 366f
        val heroRect = RectF(padX, cursorY, padX + contentW, cursorY + heroH)
        val heroPath = Path().apply { addRoundRect(heroRect, 44f, 44f, Path.Direction.CW) }

        canvas.save()
        canvas.clipPath(heroPath)
        val customBgBmp = loadCustomHeroBgBitmap(ctx.options.colorOsHeroBgPath, contentW.roundToInt(), heroH.roundToInt())
        if (customBgBmp != null) {
            drawBitmapCenterCrop(canvas, customBgBmp, heroRect)
            customBgBmp.recycle()
            val scrimColor = if (ctx.options.isDarkTheme) Color.BLACK else Color.BLACK
            val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(scrimColor, ctx.options.colorOsHeroBgScrimAlpha.coerceIn(0.22f, 0.65f))
            }
            canvas.drawRect(heroRect, scrimPaint)
        } else {
            val fluidGrad = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    heroRect.left,
                    heroRect.top,
                    heroRect.right,
                    heroRect.bottom,
                    intArrayOf(
                        if (ctx.options.isDarkTheme) 0xFF1A3A7A.toInt() else 0xFF4F8DFF.toInt(),
                        if (ctx.options.isDarkTheme) 0xFF3E2978.toInt() else 0xFF8368FF.toInt(),
                        if (ctx.options.isDarkTheme) 0xFF1F4C6A.toInt() else 0xFF4AC3E0.toInt(),
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(heroRect, fluidGrad)
            val bloom1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    heroRect.left + heroRect.width() * 0.2f,
                    heroRect.top + heroRect.height() * 0.18f,
                    heroRect.width() * 0.55f,
                    intArrayOf(withAlpha(0xFFFFFFFF.toInt(), 0.34f), Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawCircle(heroRect.left + heroRect.width() * 0.2f, heroRect.top + heroRect.height() * 0.18f, heroRect.width() * 0.55f, bloom1)
            val bloom2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    heroRect.right - heroRect.width() * 0.16f,
                    heroRect.bottom,
                    heroRect.width() * 0.50f,
                    intArrayOf(withAlpha(0xFFFFA8D6.toInt(), 0.36f), Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawCircle(heroRect.right - heroRect.width() * 0.16f, heroRect.bottom, heroRect.width() * 0.50f, bloom2)
        }
        canvas.restore()

        // Hairline luminous rim on hero
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(Color.WHITE, 0.28f)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(heroRect, 44f, 44f, rimPaint)

        // Hero content: Left centered-feel bold title + OS pill; Right floating transparent artwork
        val artW = if (ctx.isSquare) 196f else 236f
        val artRect = RectF(
            heroRect.right - artW - 34f,
            heroRect.top + 32f,
            heroRect.right - 34f,
            heroRect.bottom - 32f,
        )
        drawDeviceArtworkTransparent(canvas, ctx.device, artRect, Color.WHITE)

        val textLeft = heroRect.left + 40f
        val textMaxW = (artRect.left - textLeft - 24f).coerceAtLeast(260f)
        var ty = heroRect.top + 48f

        ty += drawPillBadge(
            canvas = canvas,
            text = ctx.heroHeadline,
            x = textLeft,
            y = ty,
            bgColor = withAlpha(Color.WHITE, 0.22f),
            textColor = Color.WHITE,
            textSizeSp = 23f,
        ) + 18f

        val heroNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (ctx.device.name.length > 18) 44f else 54f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setShadowLayer(12f, 0f, 3f, withAlpha(Color.BLACK, 0.28f))
        }
        ty += drawMultilineText(canvas, ctx.device.name.ifBlank { "名称未設定" }, textLeft, ty, textMaxW, heroNamePaint, maxLines = 2) + 10f

        if (ctx.subLine.isNotEmpty() && ty < heroRect.bottom - 28f) {
            val heroSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(Color.WHITE, 0.88f)
                textSize = 24f
            }
            drawMultilineText(canvas, ctx.subLine, textLeft, ty, textMaxW, heroSubPaint, maxLines = 2)
        }

        cursorY = heroRect.bottom + 18f

        // 2. Fluid Mini-Bar (Status · Category · Manufacturer)
        val miniBarH = 68f
        val miniBarRect = RectF(padX, cursorY, padX + contentW, cursorY + miniBarH)
        drawRoundedSurface(canvas, miniBarRect, 34f, palette.cardSurface, palette.cardStroke, 1.5f)
        val miniItems = listOf(
            ctx.device.statusEnum.label,
            ctx.device.categoryEnum.label,
            DeviceDetailSpecSplitter.cleanValue(ctx.device.manufacturer).ifBlank { "ガジェット" },
        )
        val segW = contentW / miniItems.size
        val miniPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurface
            textSize = 23f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.cardStroke
            strokeWidth = 1.6f
        }
        miniItems.forEachIndexed { idx, label ->
            val segCenterX = miniBarRect.left + segW * (idx + 0.5f)
            val tw = miniPaint.measureText(label)
            canvas.drawText(label, segCenterX - tw / 2f, miniBarRect.centerY() + 8f, miniPaint)
            if (idx > 0) {
                val dx = miniBarRect.left + segW * idx
                canvas.drawLine(dx, miniBarRect.top + 18f, dx, miniBarRect.bottom - 18f, divPaint)
            }
        }
        cursorY = miniBarRect.bottom + 18f

        // 3. Clean Rounded Icon-Led Spec Grid
        cursorY = drawSpecGridSection(
            canvas = canvas,
            ctx = ctx,
            padX = padX,
            startY = cursorY,
            contentW = contentW,
            tileRadius = 32f,
            iconStyle = SpecIconBadgeStyle.COLOR_OS_SOFT,
        )
        drawOptionalCostAndMemoCards(canvas, ctx, padX, cursorY, contentW, 28f)
        drawSubtleCreditFooter(canvas, ctx.width, ctx.height, palette, "ColorOS")
    }

    // -------------------------------------------------------------------------
    // Style 4: HYPER_OS (Sleek Glass Sheen + Luminous Specular Borders + Ambient Accent)
    // -------------------------------------------------------------------------
    private fun renderHyperOsDeviceCard(canvas: Canvas, ctx: DeviceCardRenderContext) {
        val palette = ctx.palette
        drawStyleBackdrop(canvas, ctx.width, ctx.height, palette, DeviceDetailStyle.HYPER_OS)

        val padX = 52f
        val contentW = ctx.width - padX * 2f
        var cursorY = 52f

        val heroH = if (ctx.isSquare) 316f else 386f
        val heroRect = RectF(padX, cursorY, padX + contentW, cursorY + heroH)
        drawGlassCardWithSheen(canvas, heroRect, 40f, palette.heroSurface, palette.accent)

        // Right floating transparent artwork with soft ambient cyan glow (no box!)
        val artW = if (ctx.isSquare) 224f else 274f
        val artRect = RectF(
            heroRect.right - artW - 32f,
            heroRect.top + 30f,
            heroRect.right - 32f,
            heroRect.bottom - 30f,
        )
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                artRect.centerX(),
                artRect.centerY(),
                artW * 0.72f,
                intArrayOf(withAlpha(palette.accent, 0.34f), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(artRect.centerX(), artRect.centerY(), artW * 0.72f, glowPaint)
        drawDeviceArtworkTransparent(canvas, ctx.device, artRect, palette.accent)

        // Left sharp HyperOS typographic hierarchy
        val textLeft = heroRect.left + 38f
        val textMaxW = (artRect.left - textLeft - 24f).coerceAtLeast(240f)
        var ty = heroRect.top + 42f

        val hyperEyebrow = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent
            textSize = 25f
            letterSpacing = 0.04f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        ty += drawMultilineText(canvas, ctx.heroHeadline, textLeft, ty, textMaxW, hyperEyebrow, maxLines = 1) + 12f

        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurface
            textSize = if (ctx.device.name.length > 18) 44f else 52f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        ty += drawMultilineText(canvas, ctx.device.name.ifBlank { "名称未設定" }, textLeft, ty, textMaxW, namePaint, maxLines = 2) + 14f

        ty += drawPillBadge(
            canvas = canvas,
            text = ctx.statusLabel,
            x = textLeft,
            y = ty,
            bgColor = palette.accentContainer,
            textColor = palette.onAccentContainer,
            textSizeSp = 22f,
        ) + 12f

        if (ctx.subLine.isNotEmpty() && ty < heroRect.bottom - 26f) {
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.onSurfaceVariant
                textSize = 23f
            }
            drawMultilineText(canvas, ctx.subLine, textLeft, ty, textMaxW, subPaint, maxLines = 2)
        }

        cursorY = heroRect.bottom + 22f
        cursorY = drawSpecGridSection(
            canvas = canvas,
            ctx = ctx,
            padX = padX,
            startY = cursorY,
            contentW = contentW,
            tileRadius = 30f,
            iconStyle = SpecIconBadgeStyle.HYPER_GLASS,
        )
        drawOptionalCostAndMemoCards(canvas, ctx, padX, cursorY, contentW, 28f)
        drawSubtleCreditFooter(canvas, ctx.width, ctx.height, palette, "HyperOS")
    }

    private enum class SpecIconBadgeStyle {
        TONAL_CIRCLE,
        NOTHING_MONO,
        COLOR_OS_SOFT,
        HYPER_GLASS,
    }

    private fun drawSpecGridSection(
        canvas: Canvas,
        ctx: DeviceCardRenderContext,
        padX: Float,
        startY: Float,
        contentW: Float,
        tileRadius: Float,
        iconStyle: SpecIconBadgeStyle,
    ): Float {
        val footerReserve = 78f
        val extraReserve = when (ctx.extraCardsCount) {
            2 -> 252f
            1 -> 130f
            else -> 12f
        }
        val availableH = (ctx.height - footerReserve - extraReserve - startY).coerceAtLeast(280f)
        val rowsCount = ((ctx.specCards.size + 1) / 2).coerceIn(1, 3)
        val tileGap = 16f
        val tileH = ((availableH - tileGap * (rowsCount - 1)) / rowsCount).coerceIn(104f, 194f)
        val tileW = (contentW - tileGap) / 2f

        ctx.specCards.forEachIndexed { index, entry ->
            val col = index % 2
            val row = index / 2
            val left = padX + col * (tileW + tileGap)
            val top = startY + row * (tileH + tileGap)
            val rect = RectF(left, top, left + tileW, top + tileH)
            drawIconSpecTile(canvas, rect, entry, ctx.palette, ctx.options.style, tileRadius, iconStyle)
        }
        return startY + rowsCount * tileH + (rowsCount - 1).coerceAtLeast(0) * tileGap + 18f
    }

    private fun drawIconSpecTile(
        canvas: Canvas,
        rect: RectF,
        entry: ExportSpecEntry,
        palette: StylePalette,
        style: DeviceDetailStyle,
        radius: Float,
        iconStyle: SpecIconBadgeStyle,
    ) {
        if (iconStyle == SpecIconBadgeStyle.HYPER_GLASS) {
            drawGlassCardWithSheen(canvas, rect, radius, palette.cardSurface, palette.accent)
        } else {
            drawRoundedSurface(canvas, rect, radius, palette.cardSurface, palette.cardStroke, 1.5f)
        }

        // Geometric icon badge top-left
        val badgeRadius = 21f
        val badgeCx = rect.left + 26f + badgeRadius
        val badgeCy = rect.top + 36f
        val badgeBg = when (iconStyle) {
            SpecIconBadgeStyle.TONAL_CIRCLE -> palette.accentContainer
            SpecIconBadgeStyle.NOTHING_MONO -> 0xFF23252B.toInt()
            SpecIconBadgeStyle.COLOR_OS_SOFT -> palette.accentContainer
            SpecIconBadgeStyle.HYPER_GLASS -> withAlpha(palette.accent, 0.24f)
        }
        val iconTint = when (iconStyle) {
            SpecIconBadgeStyle.TONAL_CIRCLE -> palette.accent
            SpecIconBadgeStyle.NOTHING_MONO -> palette.onSurface
            SpecIconBadgeStyle.COLOR_OS_SOFT -> palette.accent
            SpecIconBadgeStyle.HYPER_GLASS -> palette.accent
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeBg }
        canvas.drawCircle(badgeCx, badgeCy, badgeRadius, badgePaint)
        drawGeometricSpecGlyph(canvas, entry.iconKind, badgeCx, badgeCy, 11f, iconTint)

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurfaceVariant
            textSize = 21f
            typeface = if (style == DeviceDetailStyle.NOTHING_OS) {
                Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            } else {
                Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        }
        canvas.drawText(entry.label, badgeCx + badgeRadius + 14f, badgeCy + 8f, labelPaint)

        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.onSurface
            textSize = if (rect.height() < 126f) 24f else 27f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        drawMultilineText(
            canvas = canvas,
            text = entry.value,
            x = rect.left + 26f,
            y = rect.top + 66f,
            maxWidth = rect.width() - 52f,
            paint = valuePaint,
            maxLines = if (rect.height() < 126f) 2 else 3,
        )
    }

    private fun drawGeometricSpecGlyph(
        canvas: Canvas,
        kind: String,
        cx: Float,
        cy: Float,
        r: Float,
        color: Int,
    ) {
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        when (kind) {
            "chip" -> {
                canvas.drawRoundRect(RectF(cx - r * 0.65f, cy - r * 0.65f, cx + r * 0.65f, cy + r * 0.65f), 3f, 3f, stroke)
                canvas.drawLine(cx - r, cy - r * 0.25f, cx - r * 0.65f, cy - r * 0.25f, stroke)
                canvas.drawLine(cx + r * 0.65f, cy - r * 0.25f, cx + r, cy - r * 0.25f, stroke)
                canvas.drawLine(cx - r, cy + r * 0.25f, cx - r * 0.65f, cy + r * 0.25f, stroke)
                canvas.drawLine(cx + r * 0.65f, cy + r * 0.25f, cx + r, cy + r * 0.25f, stroke)
            }
            "display" -> {
                canvas.drawRoundRect(RectF(cx - r * 0.85f, cy - r * 0.62f, cx + r * 0.85f, cy + r * 0.62f), 3.5f, 3.5f, stroke)
            }
            "memory" -> {
                canvas.drawRoundRect(RectF(cx - r * 0.85f, cy - r * 0.45f, cx + r * 0.85f, cy + r * 0.45f), 2.5f, 2.5f, stroke)
                canvas.drawLine(cx - r * 0.3f, cy - r * 0.45f, cx - r * 0.3f, cy + r * 0.45f, stroke)
                canvas.drawLine(cx + r * 0.3f, cy - r * 0.45f, cx + r * 0.3f, cy + r * 0.45f, stroke)
            }
            "battery" -> {
                canvas.drawRoundRect(RectF(cx - r * 0.9f, cy - r * 0.5f, cx + r * 0.7f, cy + r * 0.5f), 3f, 3f, stroke)
                canvas.drawLine(cx + r * 0.9f, cy - r * 0.22f, cx + r * 0.9f, cy + r * 0.22f, stroke)
            }
            "camera" -> {
                canvas.drawCircle(cx, cy, r * 0.68f, stroke)
                canvas.drawCircle(cx, cy, r * 0.24f, stroke)
            }
            "audio" -> {
                val arc = RectF(cx - r * 0.75f, cy - r * 0.75f, cx + r * 0.75f, cy + r * 0.75f)
                canvas.drawArc(arc, 180f, 180f, false, stroke)
                canvas.drawLine(cx - r * 0.75f, cy, cx - r * 0.75f, cy + r * 0.6f, stroke)
                canvas.drawLine(cx + r * 0.75f, cy, cx + r * 0.75f, cy + r * 0.6f, stroke)
            }
            "watch" -> {
                canvas.drawCircle(cx, cy, r * 0.62f, stroke)
                canvas.drawLine(cx, cy, cx, cy - r * 0.32f, stroke)
                canvas.drawLine(cx, cy, cx + r * 0.24f, cy + r * 0.14f, stroke)
            }
            "pc" -> {
                canvas.drawRoundRect(RectF(cx - r * 0.78f, cy - r * 0.62f, cx + r * 0.78f, cy + r * 0.32f), 2.5f, 2.5f, stroke)
                canvas.drawLine(cx - r, cy + r * 0.58f, cx + r, cy + r * 0.58f, stroke)
            }
            else -> {
                canvas.drawCircle(cx, cy, r * 0.65f, stroke)
            }
        }
    }

    private fun drawNothingDotMatrixAccent(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        dotColor: Int,
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = dotColor }
        for (row in 0 until 3) {
            for (col in 0 until 6) {
                if ((row + col) % 2 == 0) {
                    canvas.drawCircle(startX + col * 11f, startY + row * 11f, 2.3f, p)
                }
            }
        }
    }

    private fun drawGlassCardWithSheen(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        fillColor: Int,
        accentColor: Int,
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(rect, radius, radius, fillPaint)

        // Subtle diagonal glass highlight sheen
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                intArrayOf(
                    withAlpha(Color.WHITE, 0.16f),
                    Color.TRANSPARENT,
                    withAlpha(accentColor, 0.08f),
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(rect, radius, radius, sheenPaint)

        // Luminous gradient glass border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            shader = LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                intArrayOf(
                    withAlpha(Color.WHITE, 0.46f),
                    withAlpha(Color.WHITE, 0.10f),
                    withAlpha(accentColor, 0.34f),
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)
    }

    private fun drawOptionalCostAndMemoCards(
        canvas: Canvas,
        ctx: DeviceCardRenderContext,
        padX: Float,
        startY: Float,
        contentW: Float,
        radius: Float,
    ) {
        val palette = ctx.palette
        val footerReserve = 76f
        var cursorY = startY

        if (ctx.options.includeCost && cursorY + 86f < ctx.height - footerReserve) {
            val costH = (ctx.height - footerReserve - cursorY - if (ctx.memoText.isNotBlank()) 122f else 12f)
                .coerceIn(88f, 126f)
            val costRect = RectF(padX, cursorY, padX + contentW, cursorY + costH)
            if (ctx.options.style == DeviceDetailStyle.HYPER_OS) {
                drawGlassCardWithSheen(canvas, costRect, radius, palette.cardSurface, palette.accent)
            } else {
                drawRoundedSurface(canvas, costRect, radius, palette.cardSurface, palette.cardStroke, 1.5f)
            }

            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accent
                textSize = 22f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val valPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.onSurface
                textSize = 29f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val costTitle = if (ctx.effectiveCost != null) "実質コスト（金額公開ON）" else "参考価格（金額公開ON）"
            val costBody = when {
                ctx.effectiveCost != null ->
                    "実質 ${EffectiveCostCalculator.formatYen(ctx.effectiveCost.netTotalYen)}  /  月額目安 ${EffectiveCostCalculator.formatYen(ctx.effectiveCost.monthlyCostYen)}（${ctx.effectiveCost.usageMonths}か月）"
                else -> DeviceDetailSpecSplitter.formatPriceDisplay(ctx.device.referencePrice).ifBlank { "価格未登録" }
            }
            canvas.drawText(costTitle, costRect.left + 28f, costRect.top + 34f, labelPaint)
            drawMultilineText(canvas, costBody, costRect.left + 28f, costRect.top + 46f, costRect.width() - 56f, valPaint, maxLines = 1)
            cursorY = costRect.bottom + 14f
        }

        if (ctx.memoText.isNotBlank() && cursorY + 84f < ctx.height - footerReserve) {
            val memoH = (ctx.height - footerReserve - cursorY - 10f).coerceIn(86f, 142f)
            val memoRect = RectF(padX, cursorY, padX + contentW, cursorY + memoH)
            if (ctx.options.style == DeviceDetailStyle.HYPER_OS) {
                drawGlassCardWithSheen(canvas, memoRect, radius, palette.cardSurface, palette.accent)
            } else {
                drawRoundedSurface(canvas, memoRect, radius, palette.cardSurface, palette.cardStroke, 1.5f)
            }

            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accent
                textSize = 22f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.onSurface
                textSize = 24f
            }
            canvas.drawText("メモ", memoRect.left + 28f, memoRect.top + 34f, labelPaint)
            drawMultilineText(
                canvas = canvas,
                text = ctx.memoText,
                x = memoRect.left + 28f,
                y = memoRect.top + 46f,
                maxWidth = memoRect.width() - 56f,
                paint = bodyPaint,
                maxLines = if (memoH >= 122f) 3 else 2,
            )
        }
    }

    private fun loadCustomHeroBgBitmap(path: String, reqW: Int, reqH: Int): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        return runCatching {
            val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(file.absolutePath, opts)
            var sample = 1
            while (opts.outWidth / sample > reqW * 2 && opts.outHeight / sample > reqH * 2) {
                sample *= 2
            }
            android.graphics.BitmapFactory.decodeFile(
                file.absolutePath,
                android.graphics.BitmapFactory.Options().apply { inSampleSize = sample },
            )
        }.getOrNull()
    }

    private fun drawBitmapCenterCrop(canvas: Canvas, bitmap: Bitmap, target: RectF) {
        if (bitmap.width <= 0 || bitmap.height <= 0) return
        val scale = max(target.width() / bitmap.width.toFloat(), target.height() / bitmap.height.toFloat())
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
