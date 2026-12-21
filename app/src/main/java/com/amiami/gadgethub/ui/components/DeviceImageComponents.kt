package com.amiami.gadgethub.ui.components

import android.content.Context
import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.data.DeviceIllustrationPreset
import com.amiami.gadgethub.util.DeviceImageProcessor
import com.amiami.gadgethub.util.DevicePerformanceProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Dynamic byte-budgeted memory cache for decoded local device artwork so scrolling cards stay
 * smooth without risking OOM on Android 7.0 / low-RAM devices.
 */
object DeviceImageMemoryCache {
    @Volatile
    private var cache: LruCache<String, ImageBitmap>? = null

    private fun ensureCache(context: Context? = null): LruCache<String, ImageBitmap> {
        cache?.let { return it }
        return synchronized(this) {
            cache ?: run {
                val maxKb = context?.let {
                    DevicePerformanceProfile.memoryBudget(it).deviceImageCacheKb
                } ?: 4096
                object : LruCache<String, ImageBitmap>(maxKb.coerceAtLeast(1536)) {
                    override fun sizeOf(key: String, value: ImageBitmap): Int {
                        val bytes = value.width.toLong() * value.height.toLong() * 4L
                        return ((bytes + 1023L) / 1024L).toInt().coerceAtLeast(1)
                    }
                }
            }.also { cache = it }
        }
    }

    var version by mutableLongStateOf(0L)
        private set

    fun get(cacheKey: String, context: Context? = null): ImageBitmap? =
        ensureCache(context).get(cacheKey)

    fun put(cacheKey: String, image: ImageBitmap, context: Context? = null) {
        ensureCache(context).put(cacheKey, image)
    }

    fun invalidatePath(path: String) {
        if (path.isBlank()) return
        val activeCache = cache ?: return
        val keys = activeCache.snapshot().keys.filter { it.startsWith("$path#") }
        keys.forEach { activeCache.remove(it) }
        version++
    }

    fun evictAll() {
        cache?.evictAll()
        version++
    }
}

/**
 * Loads a local PNG/JPEG/WebP device image asynchronously on IO with automatic memory caching.
 * Returns null immediately if the path is empty, a vector preset URI, missing, or cannot be decoded.
 */
@Composable
fun rememberDeviceImageBitmap(
    imagePath: String,
    maxSidePx: Int = 512,
): ImageBitmap? {
    val context = LocalContext.current
    val effectiveMaxSide = remember(context, maxSidePx) {
        val budget = DevicePerformanceProfile.memoryBudget(context)
        if (budget.isLowRamDevice) {
            maxSidePx.coerceAtMost(budget.maxDeviceThumbPx.coerceAtLeast(384))
        } else {
            maxSidePx
        }
    }
    val cacheVersion = DeviceImageMemoryCache.version
    val cacheKey = remember(imagePath, effectiveMaxSide, cacheVersion) {
        if (imagePath.isBlank() || DeviceIllustrationPreset.isPresetUri(imagePath)) {
            ""
        } else {
            val file = File(imagePath)
            if (file.exists() && file.isFile) {
                "$imagePath#${file.lastModified()}#${file.length()}#$effectiveMaxSide#$cacheVersion"
            } else {
                ""
            }
        }
    }

    var imageBitmap by remember(cacheKey) {
        mutableStateOf(
            if (cacheKey.isNotEmpty()) DeviceImageMemoryCache.get(cacheKey, context) else null,
        )
    }

    LaunchedEffect(cacheKey) {
        if (cacheKey.isEmpty()) {
            imageBitmap = null
            return@LaunchedEffect
        }
        DeviceImageMemoryCache.get(cacheKey, context)?.let { cached ->
            imageBitmap = cached
            return@LaunchedEffect
        }
        val decoded = withContext(Dispatchers.IO) {
            DeviceImageProcessor.loadBitmapFromFile(imagePath, maxSidePx = effectiveMaxSide)?.asImageBitmap()
        }
        if (decoded != null) {
            DeviceImageMemoryCache.put(cacheKey, decoded, context)
        }
        imageBitmap = decoded
    }

    return imageBitmap
}

/**
 * Unified device visual component used across Home, Devices, Detail (all 4 styles), Compare,
 * Ownership History, and Editor.
 *
 * - Renders `preset://v1?...` URIs as crisp pure-vector [DeviceIllustrationCanvas] with zero disk I/O.
 * - Displays saved transparent PNG / JPEG cutouts using `ContentScale.Fit` with balanced breathing
 *   padding inside a subtle rounded tonal container so cutouts blend seamlessly with cards.
 * - Falls back cleanly to `MinimalDeviceSilhouette` when no image/preset is set or loading fails.
 */
@Composable
fun DeviceArtwork(
    imagePath: String,
    category: DeviceCategory,
    colorHex: Long,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    containerWidth: Dp = 48.dp,
    containerHeight: Dp = 54.dp,
    silhouetteHeight: Dp = 38.dp,
    imagePadding: Dp = 5.dp,
    shape: Shape = RoundedCornerShape(14.dp),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    showContainerWhenSilhouette: Boolean = false,
    decodeMaxSidePx: Int = 512,
) {
    val illustrationPreset = remember(imagePath) {
        DeviceIllustrationPreset.parse(imagePath)
    }
    val loadedImage = if (illustrationPreset == null) {
        rememberDeviceImageBitmap(
            imagePath = imagePath,
            maxSidePx = decodeMaxSidePx,
        )
    } else {
        null
    }

    val hasVisual = illustrationPreset != null || loadedImage != null
    val surfaceColor = if (hasVisual || showContainerWhenSilhouette) {
        containerColor
    } else {
        Color.Transparent
    }

    Surface(
        shape = shape,
        color = surfaceColor,
        modifier = modifier.size(width = containerWidth, height = containerHeight),
    ) {
        if (illustrationPreset != null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                DeviceIllustrationCanvas(
                    preset = illustrationPreset,
                    contentDescription = contentDescription,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(imagePadding),
                )
            }
        } else {
            Crossfade(
                targetState = loadedImage,
                label = "device_artwork_crossfade",
            ) { bitmap ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = contentDescription,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(imagePadding),
                        )
                    } else {
                        MinimalDeviceSilhouette(
                            category = category,
                            colorHex = colorHex,
                            height = silhouetteHeight,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Crisp transparency checkerboard drawn on Canvas for the background cutout editor preview.
 */
@Composable
fun CheckerboardBackdrop(
    modifier: Modifier = Modifier,
    tileSize: Dp = 12.dp,
    lightTileColor: Color = Color(0xFFF2F3F5),
    darkTileColor: Color = Color(0xFFDCDFE4),
) {
    Canvas(modifier = modifier) {
        val tilePx = tileSize.toPx().coerceAtLeast(6f)
        val cols = (size.width / tilePx).toInt() + 1
        val rows = (size.height / tilePx).toInt() + 1

        drawRect(color = lightTileColor)
        for (row in 0 until rows) {
            val top = row * tilePx
            val startCol = if (row % 2 == 0) 0 else 1
            var col = startCol
            while (col < cols) {
                drawRect(
                    color = darkTileColor,
                    topLeft = Offset(col * tilePx, top),
                    size = Size(tilePx, tilePx),
                )
                col += 2
            }
        }
    }
}
