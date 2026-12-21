package com.material3tim.ui.component

import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * 本地图片加载（TIM 进程里 Kernel 已经缓存好的头像 / 聊天图片）。
 *
 * 没有引入图片库：直接用 `BitmapFactory` 在 IO 线程解码，并做二级采样 + LRU 缓存。
 * 独立 App（示例数据）里没有本地路径，始终返回 null，调用方回落到占位/渐变头像。
 */
object LocalImageCache {

    /**
     * 按**字节预算**而不是条数做 LRU：低端机内存紧张时，64 张 1280px 的 ARGB 图可达数百 MB，
     * 会频繁触发 GC/大图上传，表现为列表滚动卡顿。这里限制总占用 ~32MB。
     */
    private const val MAX_BYTES = 32L * 1024 * 1024

    private fun key(path: String, maxDimension: Int, variant: String = ""): String {
        // 文件可能被 TIM 覆盖写入（头像更新/换账号复用同一路径）：key 带上 mtime+size，
        // 文件变化后自动 miss 并重新解码，避免一直用旧 bitmap。
        // variant 用于区分同一文件的不同裁剪/解码方式（如长图顶部裁剪）。
        val file = java.io.File(path)
        val stamp = if (file.isFile) "${file.lastModified()}:${file.length()}" else "0:0"
        return "$path@$maxDimension@$variant@$stamp"
    }

    private fun bytesOf(bitmap: ImageBitmap): Long =
        bitmap.width.toLong() * bitmap.height.toLong() * 4L

    private val cache = LinkedHashMap<String, ImageBitmap>(16, 0.75f, true)
    private var usedBytes = 0L

    fun get(path: String, maxDimension: Int, variant: String = ""): ImageBitmap? = synchronized(cache) {
        cache[key(path, maxDimension, variant)]
    }

    fun put(path: String, maxDimension: Int, bitmap: ImageBitmap, variant: String = "") = synchronized(cache) {
        val k = key(path, maxDimension, variant)
        cache.put(k, bitmap)?.let { usedBytes -= bytesOf(it) }
        usedBytes += bytesOf(bitmap)
        val iterator = cache.entries.iterator()
        while (usedBytes > MAX_BYTES && iterator.hasNext()) {
            val entry = iterator.next()
            iterator.remove()
            usedBytes -= bytesOf(entry.value)
        }
    }

    fun clear() = synchronized(cache) {
        cache.clear()
        usedBytes = 0L
    }
}

/**
 * 长图缩略图：按宽度采样并只解码顶部 [cropAspect]（宽/高）对应的区域，
 * 避免 `rememberLocalImage` 用高度限制采样导致 1080×15000 长图被压成 67×937 糊图，
 * 也避免整张长图上传 GPU 纹理（超出 4096 上限）。
 */
@Composable
fun rememberLocalLongImage(
    path: String?,
    cropAspect: Float,
    maxWidth: Int = 720,
): ImageBitmap? {
    if (path.isNullOrBlank()) return null
    val variant = "top:${"%.3f".format(java.util.Locale.ROOT, cropAspect)}"
    var image by remember(path, maxWidth, variant) {
        mutableStateOf(LocalImageCache.get(path, maxWidth, variant))
    }
    LaunchedEffect(path, maxWidth, variant) {
        if (image != null) return@LaunchedEffect
        val decoded = withContext(Dispatchers.IO) { decodeFileTopCrop(path, maxWidth, cropAspect) }
        if (decoded != null) {
            LocalImageCache.put(path, maxWidth, decoded, variant)
            image = decoded
        }
    }
    return image
}

/** 只读已缓存的长图顶部裁剪位图（滚动中延迟新图加载用）。 */
@Composable
fun rememberCachedLocalLongImage(
    path: String?,
    cropAspect: Float,
    maxWidth: Int = 720,
): ImageBitmap? = remember(path, maxWidth, cropAspect) {
    if (path.isNullOrBlank()) {
        null
    } else {
        val variant = "top:${"%.3f".format(java.util.Locale.ROOT, cropAspect)}"
        LocalImageCache.get(path, maxWidth, variant)
    }
}

private fun decodeFileTopCrop(path: String, maxWidth: Int, cropAspect: Float): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val srcW = bounds.outWidth
    val srcH = bounds.outHeight
    if (srcW <= 0 || srcH <= 0) return null
    val cropH = (srcW / cropAspect.coerceAtLeast(0.1f)).toInt().coerceIn(1, srcH)
    var sample = 1
    // 按宽采样：保证解码宽度不小于目标宽度，长图顶部细节不糊。
    if (maxWidth > 0) {
        while (srcW / (sample * 2) >= maxWidth && sample < 16) sample *= 2
    }
    // 再按像素预算兜底，防止极端宽图解码过大。
    while ((srcW / sample).toLong() * (cropH / sample).coerceAtLeast(1).toLong() > 4_000_000L && sample < 16) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
    }
    val regionBitmap = runCatching {
        val decoder = java.io.FileInputStream(path).use {
            BitmapRegionDecoder.newInstance(it, false)
        } ?: return@runCatching null
        try {
            decoder.decodeRegion(android.graphics.Rect(0, 0, srcW, cropH), options)
        } finally {
            decoder.recycle()
        }
    }.getOrNull()
    val bitmap = regionBitmap ?: run {
        // 极少见格式不支持区域解码：兜底整图解码，但额外限制高度不超过 GPU 纹理上限附近。
        var fallbackSample = sample
        while (srcH / fallbackSample > 4096 && fallbackSample < 32) fallbackSample *= 2
        val fallbackOptions = BitmapFactory.Options().apply {
            inSampleSize = fallbackSample
            inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeFile(path, fallbackOptions)
    }
    bitmap?.asImageBitmap()
}.getOrNull()

/** 读取本地图片；[maxDimension] 限制解码后的最大边长，避免大图占内存。 */
@Composable
fun rememberLocalImage(
    path: String?,
    maxDimension: Int = 1280,
    /**
     * 头像等「文件可能正在被 TIM 写入」的场景传 true：首次解码失败/文件尚不存在时
     * 在有限时间内重试，避免文件后来落地了 UI 仍永久显示占位。
     */
    retryWhileMissing: Boolean = false,
): ImageBitmap? {
    if (path.isNullOrBlank()) return null
    // 缓存 key 带上解码尺寸：详情页按原图尺寸解码，不能被气泡的缩略解码结果顶掉。
    var image by remember(path, maxDimension, retryWhileMissing) {
        mutableStateOf(LocalImageCache.get(path, maxDimension))
    }
    LaunchedEffect(path, maxDimension, retryWhileMissing) {
        if (image != null) return@LaunchedEffect
        var attempts = 0
        while (image == null && attempts < 20) {
            val decoded = withContext(Dispatchers.IO) { decodeFile(path, maxDimension) }
            if (decoded != null) {
                LocalImageCache.put(path, maxDimension, decoded)
                image = decoded
                break
            }
            if (!retryWhileMissing) break
            val exists = withContext(Dispatchers.IO) {
                val file = java.io.File(path)
                file.isFile && file.length() > 0L
            }
            attempts++
            // 文件存在但暂时解码失败（可能正在写入）时只重试几次；文件不存在时多等一会。
            if (exists && attempts >= 3) break
            delay(if (exists) 150L else 250L)
        }
    }
    return image
}

private fun decodeFile(path: String, maxDimension: Int): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    if (maxDimension > 0) {
        while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
            sample *= 2
        }
    }
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
    }
    val bitmap = BitmapFactory.decodeFile(path, options)
    if (bitmap == null) {
        android.util.Log.w("Material3Tim", "decode local image failed: $path")
    }
    bitmap?.asImageBitmap()
}.getOrNull()

/**
 * 只读已解码缓存、不触发解码（滚动中延迟新图加载用）。
 * 未命中返回 null，由调用方显示占位；滚动停止后调用方切回 [rememberLocalImage] 触发解码。
 */
@Composable
fun rememberCachedLocalImage(path: String?, maxDimension: Int = 1280): ImageBitmap? =
    remember(path, maxDimension) {
        if (path.isNullOrBlank()) null else LocalImageCache.get(path, maxDimension)
    }
