package com.material3tim.ui.screen.chat

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import com.material3tim.BuildConfig
import com.material3tim.R
import com.material3tim.data.model.ChatMessage
import com.material3tim.data.model.ChatMessageType
import com.material3tim.data.model.ChatPartKind
import com.material3tim.data.model.PendingImage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val ClipLogTag = "Material3Tim"

/**
 * 为编辑/分享/其他应用打开/剪贴板准备可授权给外部应用的 content URI：
 * 1) Q+ 优先插入 MediaStore（Pictures/Material3Tim，IS_PENDING 写完再清），不依赖模块 FileProvider 是否在宿主 manifest 中注册；
 * 2) 失败再兜底模块自带 FileProvider（cacheDir/shared/；独立 App 形态可用，宿主 TIM 进程里失败会被吞掉）。
 */
internal fun createShareableImageUri(context: Context, file: File): Uri? {
    if (!file.isFile || file.length() <= 0L) return null
    val extension = file.extension.ifBlank { "png" }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val inserted = runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "M3Tim_share_${System.currentTimeMillis()}.$extension")
                put(MediaStore.Images.Media.MIME_TYPE, "image/*")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Material3Tim")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching null
            val copied = runCatching {
                resolver.openOutputStream(uri)?.use { out ->
                    file.inputStream().use { it.copyTo(out) }
                } != null
            }.getOrDefault(false)
            if (!copied) {
                runCatching { resolver.delete(uri, null, null) }
                return@runCatching null
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            runCatching { resolver.update(uri, values, null, null) }
            uri
        }.getOrNull()
        if (inserted != null) return inserted
    }
    return runCatching {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val dest = File(dir, "share_${System.currentTimeMillis()}.$extension")
        file.copyTo(dest, overwrite = true)
        androidx.core.content.FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            dest,
        )
    }.getOrNull()
}

/**
 * 读取系统剪贴板里的图片 URI：
 * - 优先看 [ClipDescription] 是否声明 image 类型；或每个 item 的 uri / intent.data 经 resolver 解析为 image 类型；
 * - 纯文本剪贴板（含「[图片]」占位文字）不视为图片，返回 null。
 */
internal fun clipboardImageUri(context: Context): Uri? = runCatching {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        ?: return@runCatching null
    val clip = clipboard.primaryClip ?: return@runCatching null
    if (clip.itemCount <= 0) return@runCatching null
    val description = clip.description
    val descriptionIsImage = runCatching {
        (0 until description.mimeTypeCount).any { i ->
            description.getMimeType(i).orEmpty().startsWith("image/")
        }
    }.getOrDefault(false)
    for (i in 0 until clip.itemCount) {
        val item = clip.getItemAt(i)
        val uri = item.uri ?: item.intent?.data ?: continue
        val resolvedType = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        if (resolvedType?.startsWith("image/") == true || descriptionIsImage) {
            return@runCatching uri
        }
    }
    null
}.getOrNull()

/** 按扩展名推断图片 MIME（MediaStore 里 createShareableImageUri 写的是 image 通配类型，不能直接当实际类型）。 */
private fun guessImageMime(file: File): String = when (file.extension.lowercase()) {
    "jpg", "jpeg" -> "image/jpeg"
    "gif" -> "image/gif"
    "webp" -> "image/webp"
    "bmp" -> "image/bmp"
    "heic" -> "image/heic"
    "heif" -> "image/heif"
    "avif" -> "image/avif"
    else -> "image/png"
}

/**
 * 把本地图片文件写入系统剪贴板：
 * 用 [createShareableImageUri] 生成可被其他 App 读取的 content URI，再构造带 image 类型声明的 ClipData；
 * 失败返回 false（调用方负责提示），不抛异常。
 */
internal fun copyImageFileToClipboard(context: Context, file: File): Boolean {
    if (!file.isFile || file.length() <= 0L) {
        Log.i(ClipLogTag, "clip: copyFile skip invalid file=${file.absolutePath}")
        return false
    }
    val uri = createShareableImageUri(context, file) ?: return false.also {
        Log.i(ClipLogTag, "clip: copyFile uri failed file=${file.absolutePath}")
    }
    val resolvedType = runCatching { context.contentResolver.getType(uri) }.getOrNull()
    val mime = resolvedType
        ?.takeIf { it.startsWith("image/") && it != "image/*" }
        ?: guessImageMime(file)
    val clip = ClipData(
        ClipDescription("Material3Tim Image", arrayOf("image/*", mime)),
        ClipData.Item(uri),
    )
    val ok = runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return@runCatching false
        clipboard.setPrimaryClip(clip)
        true
    }.getOrDefault(false)
    Log.i(ClipLogTag, "clip: copyFile ok=$ok mime=$mime uri=$uri")
    return ok
}

/**
 * 提取消息里可复制的图片路径：
 * - 多元素消息（[ChatMessage.parts]）：取第一张普通图片片段（排除系统小黄脸/超级表情），没有则 null；
 * - 单元素消息：仅 IMAGE 类型用 [ChatMessage.imagePath]，其余类型 null。
 */
internal fun copyableMessageImagePath(message: ChatMessage): String? {
    if (message.parts.isNotEmpty()) {
        return message.parts.firstOrNull {
            it.kind == ChatPartKind.IMAGE &&
                !it.isSystemFace &&
                !it.isSuperEmoji &&
                !it.imagePath.isNullOrBlank()
        }?.imagePath
    }
    if (message.type != ChatMessageType.IMAGE) return null
    return message.imagePath?.takeIf { it.isNotBlank() }
}

/** 长按菜单「复制图片」：把消息图片写入系统剪贴板并给出 Toast；失败不崩溃。 */
internal fun copyMessageImageToClipboard(context: Context, message: ChatMessage): Boolean {
    val path = copyableMessageImagePath(message)
    if (path == null) {
        Toast.makeText(context, R.string.chat_image_copy_failed, Toast.LENGTH_SHORT).show()
        Log.i(ClipLogTag, "clip: copyMessage skip msg=${message.id} reason=no-image")
        return false
    }
    val ok = runCatching { copyImageFileToClipboard(context, File(path)) }.getOrDefault(false)
    Toast.makeText(
        context,
        if (ok) R.string.chat_image_copied else R.string.chat_image_copy_failed,
        Toast.LENGTH_SHORT,
    ).show()
    Log.i(ClipLogTag, "clip: copyMessage msg=${message.id} ok=$ok path=$path")
    return ok
}

/** 剪贴板当前是否含图片（输入框文本菜单与 URI 文本粘贴兜底判断）。 */
internal fun hasClipboardImage(context: Context): Boolean = clipboardImageUri(context) != null

/**
 * 兜底判断：某些输入法/系统把剪贴板图片以 content URI 文本插入输入框。
 * 仅当文本确实变化、含 URI 协议头且包含当前剪贴板的图片 URI 时返回 true；
 * 先用协议头做廉价过滤，避免每次按键都跨进程读剪贴板。
 */
internal fun looksLikeClipboardImageUriPaste(context: Context, oldText: String, newText: String): Boolean {
    if (newText == oldText) return false
    if (!newText.contains("content://") && !newText.contains("file://")) return false
    val clipUri = clipboardImageUri(context)?.toString() ?: return false
    return newText.contains(clipUri)
}

/** 按 MIME / URI 尾段推断缓存文件扩展名，供发送时按扩展名识别图片。 */
private fun clipboardImageExtension(mime: String?, uri: Uri): String {
    val normalized = mime?.lowercase().orEmpty()
    val known = listOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "avif")
    val uriExt = uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase().orEmpty()
    if (normalized.isBlank() || normalized == "image/*") {
        if (uriExt in known) return if (uriExt == "jpeg") "jpg" else uriExt
    }
    return when {
        normalized.contains("jpeg") || normalized.contains("jpg") -> "jpg"
        normalized.contains("png") -> "png"
        normalized.contains("gif") -> "gif"
        normalized.contains("webp") -> "webp"
        normalized.contains("bmp") -> "bmp"
        normalized.contains("heic") -> "heic"
        normalized.contains("heif") -> "heif"
        normalized.contains("avif") -> "avif"
        else -> "png"
    }
}

/** 把剪贴板图片 URI 复制到 cacheDir/chat_media（每个文件独立子目录，避免并发覆盖）。 */
private fun copyClipboardUriToCache(context: Context, uri: Uri): File? = runCatching {
    val resolver = context.contentResolver
    val mime = runCatching { resolver.getType(uri) }.getOrNull()
    val extension = clipboardImageExtension(mime, uri)
    val dir = File(
        context.cacheDir,
        "chat_media/${System.currentTimeMillis()}_${System.nanoTime()}",
    ).apply { mkdirs() }
    val target = File(dir, "clipboard_${System.currentTimeMillis()}.$extension")
    val input = runCatching { resolver.openInputStream(uri) }.getOrNull()
        ?: if (uri.scheme == "file") {
            runCatching { uri.path?.let { path -> File(path).takeIf { it.isFile }?.inputStream() } }.getOrNull()
        } else {
            null
        }
    input?.use { stream ->
        target.outputStream().use { out -> stream.copyTo(out) }
    } ?: return@runCatching null
    if (target.length() <= 0L) {
        target.delete()
        return@runCatching null
    }
    target
}.getOrNull()

/** 只读图片宽高（inJustDecodeBounds，不真正解码像素）。 */
private fun decodeImageDimensions(file: File): Pair<Int, Int> = runCatching {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, options)
    options.outWidth to options.outHeight
}.getOrDefault(0 to 0)

/**
 * 把系统剪贴板里的图片复制到本地缓存，并加入聊天输入框的待发送图片预览：
 * - IO 线程复制 + 读取宽高；主线程更新 [ChatComposerState]（addPendingImages + 收起面板）；
 * - 剪贴板无图片或复制失败时 Toast 提示并返回 false，不崩溃；独立 App 形态同样可用。
 */
internal suspend fun stageClipboardImageToComposer(
    context: Context,
    composer: ChatComposerState,
): Boolean {
    val appContext = context.applicationContext ?: context
    val pending = withContext(Dispatchers.IO) {
        val uri = clipboardImageUri(appContext) ?: return@withContext null
        val file = copyClipboardUriToCache(appContext, uri) ?: return@withContext null
        val (width, height) = decodeImageDimensions(file)
        PendingImage(path = file.absolutePath, width = width, height = height)
    }
    return withContext(Dispatchers.Main) {
        if (pending == null) {
            Toast.makeText(appContext, R.string.chat_image_paste_failed, Toast.LENGTH_SHORT).show()
            Log.i(ClipLogTag, "clip: pasteImage failed reason=no-clipboard-image-or-copy")
            false
        } else {
            composer.addPendingImages(listOf(pending))
            composer.closePanels()
            Toast.makeText(appContext, R.string.chat_image_pasted, Toast.LENGTH_SHORT).show()
            Log.i(ClipLogTag, "clip: pasteImage ok path=${pending.path} size=${pending.width}x${pending.height}")
            true
        }
    }
}
