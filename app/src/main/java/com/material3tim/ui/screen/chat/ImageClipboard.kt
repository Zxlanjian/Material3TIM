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
import androidx.core.content.FileProvider
import com.material3tim.BuildConfig
import com.material3tim.R
import com.material3tim.data.model.ChatMessage
import com.material3tim.data.model.ChatMessageType
import com.material3tim.data.model.ChatPartKind
import com.material3tim.data.model.PendingImage
import com.material3tim.xposed.MainModule
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val ClipLogTag = "Material3Tim"

/**
 * 为编辑/分享/其他应用打开/剪贴板准备可授权给外部应用的 content URI：
 * 1) Q+ 优先插入 MediaStore（Pictures/Material3Tim，IS_PENDING 写完再清，MIME 用实际图片类型）；
 * 2) 失败再兜底 FileProvider：宿主模式用 TIM 自己的 FileProvider（authority 由 TIM manifest 注册），
 *    独立 App 形态用模块自带 FileProvider（cacheDir/shared/）。
 * 每步都打 `clip:` 日志，失败返回 null 不抛异常。
 */
internal fun createShareableImageUri(context: Context, file: File): Uri? {
    if (!file.isFile || file.length() <= 0L) {
        Log.i(ClipLogTag, "clip: copyFile mediaInsert skip invalid file=${file.absolutePath}")
        return null
    }
    val extension = file.extension.ifBlank { "png" }
    val mime = guessImageMime(file)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val inserted = runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "M3Tim_share_${System.currentTimeMillis()}.$extension")
                // 必须写实际 MIME：写通配 "image/*" 时 MediaStore 可能直接拒绝 insert。
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Material3Tim")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            Log.i(ClipLogTag, "clip: copyFile mediaInsert uri=$uri mime=$mime")
            if (uri == null) return@runCatching null
            val copied = runCatching {
                val out = resolver.openOutputStream(uri)
                Log.i(ClipLogTag, "clip: copyFile openOutputStream uri=$uri out=${out != null}")
                out?.use { stream ->
                    file.inputStream().use { it.copyTo(stream) }
                } != null
            }.getOrElse { t ->
                Log.w(ClipLogTag, "clip: copyFile openOutputStream failed ${t.javaClass.simpleName} ${t.message}")
                false
            }
            if (!copied) {
                runCatching { resolver.delete(uri, null, null) }
                return@runCatching null
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            val updated = runCatching { resolver.update(uri, values, null, null) }
            Log.i(
                ClipLogTag,
                "clip: copyFile mediaUpdate uri=$uri ok=${updated.isSuccess} result=${updated.getOrNull()} err=${updated.exceptionOrNull()?.let { "${it.javaClass.simpleName}:${it.message}" }}",
            )
            uri
        }.getOrElse { t ->
            Log.w(ClipLogTag, "clip: copyFile mediaInsert failed ${t.javaClass.simpleName} ${t.message}")
            null
        }
        if (inserted != null) return inserted
    }
    return createFileProviderImageUri(context, file, extension)
}

/**
 * FileProvider 兜底：宿主模式（context 是 ModuleContext，packageName=com.tencent.tim）优先用 TIM 自己的
 * FileProvider；独立 App 形态用模块自带 FileProvider（先复制到 cacheDir/shared）。
 */
private fun createFileProviderImageUri(context: Context, file: File, extension: String): Uri? {
    val hostMode = runCatching { context.packageName != BuildConfig.APPLICATION_ID }.getOrDefault(false)
    if (hostMode) {
        val hostUri = runCatching { hostFileProviderUri(context, file) }.getOrNull()
        if (hostUri != null) return hostUri
    }
    return runCatching {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val dest = File(dir, "share_${System.currentTimeMillis()}.$extension")
        file.copyTo(dest, overwrite = true)
        FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            dest,
        )
    }.getOrElse { t ->
        Log.w(ClipLogTag, "clip: copyFile moduleFileProvider failed ${t.javaClass.simpleName} ${t.message}")
        null
    }?.also { uri ->
        Log.i(ClipLogTag, "clip: copyFile moduleFileProvider uri=$uri")
    }
}

/**
 * 宿主模式用 TIM 的 FileProvider 给任意本地图片生成 content URI（TIM manifest authorities：
 * com.tencent.tim.fileprovider / com.tencent.tim.external.fileprovider，paths 含 root-path "."）。
 * 先试 TIM 自己的 FileProvider7Helper，再反射宿主 ClassLoader 里的 androidx FileProvider。
 */
private fun hostFileProviderUri(context: Context, file: File): Uri? {
    val cl = MainModule.hostClassLoader ?: context.classLoader
    val hostContext = context.applicationContext ?: context
    val helperUri = runCatching {
        val helperClass = Class.forName(
            "com.tencent.mobileqq.utils.kapalaiadapter.FileProvider7Helper",
            false,
            cl,
        )
        val method = helperClass.methods.firstOrNull {
            it.name == "getUriForFile" && it.parameterCount == 2 &&
                it.parameterTypes[0] == Context::class.java &&
                it.parameterTypes[1] == File::class.java
        } ?: return@runCatching null
        method.invoke(null, hostContext, file) as? Uri
    }.getOrElse { t ->
        Log.w(ClipLogTag, "clip: copyFile hostFileProvider helper failed ${t.javaClass.simpleName} ${t.message}")
        null
    }
    if (helperUri != null) {
        Log.i(ClipLogTag, "clip: copyFile hostFileProvider helper uri=$helperUri")
        return helperUri
    }
    val fpClass = runCatching { Class.forName("androidx.core.content.FileProvider", false, cl) }.getOrNull()
        ?: return null
    val getUriForFile = runCatching {
        fpClass.getMethod("getUriForFile", Context::class.java, String::class.java, File::class.java)
    }.getOrNull() ?: return null
    for (authority in listOf("com.tencent.tim.fileprovider", "com.tencent.tim.external.fileprovider")) {
        val uri = runCatching {
            getUriForFile.invoke(null, hostContext, authority, file) as? Uri
        }.getOrNull()
        if (uri != null) {
            Log.i(ClipLogTag, "clip: copyFile hostFileProvider authority=$authority uri=$uri")
            return uri
        }
    }
    Log.w(ClipLogTag, "clip: copyFile hostFileProvider failed name=${file.name}")
    return null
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

/** 按扩展名推断图片实际 MIME（MediaStore insert 与 ClipDescription 都需要具体类型）。 */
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
 * setPrimaryClip 后读回校验并打日志，失败返回 false（调用方负责提示），不抛异常。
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
    // 兼容两类消费者：
    // - 支持图片粘贴的应用/输入法读 item0.uri（image mime 保留）；
    // - 只认文本的输入法（Gboard/讯飞等）要求 ClipDescription 含 text/plain 且 item 带 text，
    //   否则粘贴按钮认为无内容可粘。这里用单个 item 同时携带 uri 与 URI 文本：
    //   读 item0.text / coerceToText 的输入法能粘出 URI 文本，进输入框后被
    //   looksLikeClipboardImageUriPaste 拦截并转成待发送图片，形成闭环；
    //   若拆成两个 item，部分消费者（TextView/Compose 粘贴循环）会把 URI 文本拼两遍。
    val uriText = uri.toString()
    val clip = ClipData(
        ClipDescription("Material3Tim Image", arrayOf("image/*", mime, "text/plain")),
        arrayListOf(ClipData.Item(uriText, null, null, uri)),
    )
    val clipboard = runCatching {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    }.getOrNull()
    if (clipboard == null) {
        Log.w(ClipLogTag, "clip: copyFile uri=$uri mime=$mime set=fail reason=no-clipboard-service")
        return false
    }
    val setOk = runCatching {
        clipboard.setPrimaryClip(clip)
        true
    }.getOrElse { t ->
        Log.w(ClipLogTag, "clip: copyFile uri=$uri mime=$mime set=fail err=${t.javaClass.simpleName} ${t.message}")
        false
    }
    val readBack = runCatching { clipboard.primaryClip }.getOrNull()
    val desc = readBack?.description?.let { d ->
        (0 until d.mimeTypeCount).mapNotNull { i -> d.getMimeType(i) }
    }.orEmpty()
    val readUri = readBack?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
    val readText = readBack?.let { clip ->
        (0 until clip.itemCount).firstNotNullOfOrNull { i -> clip.getItemAt(i)?.text?.toString() }
    }
    val verified = setOk && readBack != null && readBack.itemCount > 0 && readUri != null &&
        readText == uriText
    Log.i(
        ClipLogTag,
        "clip: copyFile uri=$uri mime=$mime set=$setOk readback=$verified desc=$desc " +
            "items=${readBack?.itemCount ?: 0} readUri=$readUri readText=$readText",
    )
    return verified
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
    // 单图消息：优先 imagePath；为空时回退 mediaPath（部分内核路径只填 mediaPath）。
    return message.imagePath?.takeIf { it.isNotBlank() }
        ?: message.mediaPath?.takeIf { it.isNotBlank() }
}

/** 安全取模块资源字符串：宿主模式若误拿到 TIM Resources 会抛 NotFoundException，这里兜底不崩溃。 */
private fun safeString(context: Context, resId: Int, fallback: String): String =
    runCatching { context.getString(resId) }.getOrDefault(fallback)

/** 安全 Toast：用传入的模块 context + 纯文本，不触发资源解析，失败只打日志。 */
private fun safeToast(context: Context, text: String) {
    runCatching { Toast.makeText(context, text, Toast.LENGTH_SHORT).show() }
        .onFailure { Log.w(ClipLogTag, "clip: toast failed ${it.javaClass.simpleName} ${it.message}") }
}

/**
 * 长按菜单「复制图片」：IO 线程把消息图片写入系统剪贴板，主线程 Toast 成功/失败；失败不崩溃。
 * 注意用调用方传入的模块 context 取字符串（不能用 applicationContext 的 TIM Resources）。
 */
internal suspend fun copyMessageImageToClipboard(context: Context, message: ChatMessage): Boolean {
    val path = copyableMessageImagePath(message)
    if (path == null) {
        withContext(Dispatchers.Main) {
            safeToast(context, safeString(context, R.string.chat_image_copy_failed, "复制图片失败"))
        }
        Log.i(ClipLogTag, "clip: copyMessage skip msg=${message.id} reason=no-image")
        return false
    }
    val ok = withContext(Dispatchers.IO) {
        runCatching { copyImageFileToClipboard(context, File(path)) }.getOrElse { t ->
            Log.w(ClipLogTag, "clip: copyMessage failed msg=${message.id} ${t.javaClass.simpleName} ${t.message}")
            false
        }
    }
    withContext(Dispatchers.Main) {
        safeToast(
            context,
            safeString(
                context,
                if (ok) R.string.chat_image_copied else R.string.chat_image_copy_failed,
                if (ok) "已复制图片" else "复制图片失败",
            ),
        )
    }
    Log.i(ClipLogTag, "clip: copyMessage msg=${message.id} ok=$ok path=$path")
    return ok
}

/** 剪贴板当前是否含图片（输入框文本菜单与 URI 文本粘贴兜底判断）。 */
internal fun hasClipboardImage(context: Context): Boolean =
    runCatching { clipboardImageUri(context) != null }.getOrDefault(false)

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
 * - IO 线程复制 + 读取宽高（异常吞掉返回 null）；主线程更新 [ChatComposerState]（addPendingImages + 收起面板）；
 * - 剪贴板无图片或复制失败时 Toast 提示并返回 false，不崩溃；独立 App 形态同样可用；
 * - Toast 用调用方传入的模块 context 与预取文案（okText/failText），避免宿主模式下 applicationContext
 *   指向 TIM Application 导致模块 R.string 解析抛 Resources.NotFoundException。
 */
internal suspend fun stageClipboardImageToComposer(
    context: Context,
    composer: ChatComposerState,
    okText: String = "",
    failText: String = "",
): Boolean {
    val pending = withContext(Dispatchers.IO) {
        runCatching {
            val uri = clipboardImageUri(context) ?: return@runCatching null
            val file = copyClipboardUriToCache(context, uri) ?: return@runCatching null
            val (width, height) = decodeImageDimensions(file)
            PendingImage(path = file.absolutePath, width = width, height = height)
        }.getOrElse { t ->
            Log.w(ClipLogTag, "clip: pasteImage io failed ${t.javaClass.simpleName} ${t.message}")
            null
        }
    }
    return withContext(Dispatchers.Main) {
        runCatching {
            if (pending == null) {
                safeToast(
                    context,
                    failText.ifBlank { safeString(context, R.string.chat_image_paste_failed, "粘贴图片失败") },
                )
                Log.i(ClipLogTag, "clip: pasteImage failed reason=no-clipboard-image-or-copy")
                false
            } else {
                composer.addPendingImages(listOf(pending))
                composer.closePanels()
                safeToast(
                    context,
                    okText.ifBlank { safeString(context, R.string.chat_image_pasted, "已粘贴图片") },
                )
                Log.i(ClipLogTag, "clip: pasteImage ok path=${pending.path} size=${pending.width}x${pending.height}")
                true
            }
        }.getOrElse { t ->
            Log.w(ClipLogTag, "clip: pasteImage ui failed ${t.javaClass.simpleName} ${t.message}")
            false
        }
    }
}
