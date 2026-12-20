package com.amiami.gadgethub.ui.components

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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.amiami.gadgethub.data.DeviceCategory
import com.amiami.gadgethub.util.DeviceImageProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Lightweight memory cache for decoded local device artwork so scrolling cards stay smooth,
 * paired with an observable version counter so overwritten or newly cut-out images refresh
 * immediately across Home, Devices, Detail, and Compare screens.
 */
object DeviceImageMemoryCache {
    private val cache = object : LruCache<String, ImageBitmap>(32) {}

    var version by mutableLongStateOf(0L)
        private set

    fun get(cacheKey: String): ImageBitmap? = cache.get(cacheKey)

    fun put(cacheKey: String, image: ImageBitmap) {
        cache.put(cacheKey, image)
    }

    fun invalidatePath(path: String) {
        if (path.isBlank()) return
        val keys = cache.snapshot().keys.filter { it.startsWith("$path#") }
        keys.forEach { cache.remove(it) }
        version++
    }

    fun evictAll() {
        cache.evictAll()
        version++
    }
}

/**
 * Loads a local PNG/JPEG/WebP device image asynchronously on IO with automatic memory caching.
 * Returns null if the path is empty, missing, or cannot be decoded.
 */
@Composable
fun rememberDeviceImageBitmap(
    imagePath: String,
    maxSidePx: Int = 512,
): ImageBitmap? {
    val cacheVersion = DeviceImageMemoryCache.version
    val cacheKey = remember(imagePath, maxSidePx, cacheVersion) {
        if (imagePath.isBlank()) {
            ""
        } else {
            val file = File(imagePath)
            if (file.exists() && file.isFile) {
                "$imagePath#${file.lastModified()}#${file.length()}#$maxSidePx#$cacheVersion"
            } else {
                ""
            }
        }
    }

    var imageBitmap by remember(cacheKey) {
        mutableStateOf(if (cacheKey.isNotEmpty()) DeviceImageMemoryCache.get(cacheKey) else null)
    }

    LaunchedEffect(cacheKey) {
        if (cacheKey.isEmpty()) {
            imageBitmap = null
            return@LaunchedEffect
        }
        DeviceImageMemoryCache.get(cacheKey)?.let { cached ->
            imageBitmap = cached
            return@LaunchedEffect
        }
        val decoded = withContext(Dispatchers.IO) {
            DeviceImageProcessor.loadBitmapFromFile(imagePath, maxSidePx = maxSidePx)?.asImageBitmap()
        }
        if (decoded != null) {
            DeviceImageMemoryCache.put(cacheKey, decoded)
        }
        imageBitmap = decoded
    }

    return imageBitmap
}

/**
 * Unified device visual component used across Home, Devices, Detail, Compare, and Editor.
 *
 * - Displays saved transparent PNG / JPEG cutouts using `ContentScale.Fit` with balanced breathing
 *   padding inside a subtle rounded tonal container so cutouts blend seamlessly with cards.
 * - Falls back cleanly to `MinimalDeviceSilhouette` when no image is set or loading fails.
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
    val loadedImage = rememberDeviceImageBitmap(
        imagePath = imagePath,
        maxSidePx = decodeMaxSidePx,
    )

    val hasImage = loadedImage != null
    val surfaceColor = if (hasImage || showContainerWhenSilhouette) {
        containerColor
    } else {
        Color.Transparent
    }

    Surface(
        shape = shape,
        color = surfaceColor,
        modifier = modifier.size(width = containerWidth, height = containerHeight),
    ) {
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
