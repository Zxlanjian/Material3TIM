package com.material3tim.ui.screen.chat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.material3tim.R
import com.material3tim.data.model.ChatMessage
import com.material3tim.data.model.ChatMessageType
import com.material3tim.data.model.ChatPart
import com.material3tim.data.model.ChatPartKind
import com.material3tim.data.model.FileKind
import com.material3tim.data.source.AppDataSources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.material3tim.ui.LocalUiMode
import com.material3tim.ui.UiMode
import com.material3tim.ui.navigation3.LocalNavigator
import com.material3tim.ui.navigation3.Route
import com.material3tim.ui.screen.profile.fileKindIcon
import androidx.compose.ui.graphics.vector.ImageVector
import android.content.Context
import android.util.Log
import android.widget.Toast
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** 查找聊天记录页的 UI 状态。 */
internal sealed interface ChatSearchUiState {
    /** 还没有输入关键词。 */
    data object Idle : ChatSearchUiState

    /** 正在搜索。 */
    data object Loading : ChatSearchUiState

    /** 搜索成功但没有匹配记录。 */
    data object Empty : ChatSearchUiState

    /** 搜索失败（宿主数据源报错）。 */
    data object Failed : ChatSearchUiState

    /** 独立 App / 宿主未注册：没有聊天记录搜索数据源。 */
    data object HostOnly : ChatSearchUiState

    /** 搜索成功的结果（顺序由宿主数据源决定，通常是时间倒序）。 */
    data class Results(val messages: List<ChatMessage>) : ChatSearchUiState
}

/** 按类型筛选聊天记录的分类（key 与宿主 searchChatMessagesByType 对齐）。 */
internal enum class ChatSearchCategory(val key: String, val labelRes: Int) {
    ALL("all", R.string.chat_search_category_all),
    IMAGE("image", R.string.chat_search_category_image),
    FILE("file", R.string.chat_search_category_file),
    VIDEO("video", R.string.chat_search_category_video),
    LINK("link", R.string.chat_search_category_link),
    VOICE("voice", R.string.chat_search_category_voice),
    EMOJI("emoji", R.string.chat_search_category_emoji),
    OTHER("other", R.string.chat_search_category_other),
}

/** 输入防抖时长：连续输入时只搜索最后一次关键词。 */
private const val SearchDebounceMillis = 300L

/** 单次搜索最多返回的聊天记录条数。 */
private const val SearchResultLimit = 50

/**
 * 查找聊天记录页入口（从聊天信息页「查找聊天记录」进入，`Route.ChatSearch(chatId)`）。
 *
 * 搜索框关键词、防抖搜索与结果状态都在这里维护，再按 [LocalUiMode] 分发两套纯展示实现。
 * 数据来自 [AppDataSources.chatSettingSource]（宿主里非空；独立 App 为 null → 显示仅宿主可用）。
 */
@Composable
fun ChatSearchScreen(chatId: String) {
    val navigator = LocalNavigator.current
    var keyword by rememberSaveable(chatId) { mutableStateOf("") }
    var category by rememberSaveable(chatId) { mutableStateOf(ChatSearchCategory.ALL) }
    var retryTick by remember(chatId) { mutableIntStateOf(0) }
    var state by remember(chatId) { mutableStateOf<ChatSearchUiState>(ChatSearchUiState.Idle) }

    LaunchedEffect(chatId, keyword, category, retryTick) {
        val query = keyword.trim()
        // 关键词为空且是「全部」：不触发搜索；选了具体类型则直接列出该类型记录。
        if (query.isEmpty() && category == ChatSearchCategory.ALL) {
            state = ChatSearchUiState.Idle
            return@LaunchedEffect
        }
        // 防抖：关键词继续变化时本协程被取消，只有停手 300ms 后才真正搜索。
        if (query.isNotEmpty()) delay(SearchDebounceMillis)
        state = ChatSearchUiState.Loading
        val source = AppDataSources.chatSettingSource
        if (source == null) {
            state = ChatSearchUiState.HostOnly
            return@LaunchedEffect
        }
        // 数据源是阻塞调用，必须放 IO 线程；异常/失败都归到 Failed 状态。
        val raw = withContext(Dispatchers.IO) {
            runCatching {
                if (category == ChatSearchCategory.ALL && query.isNotEmpty()) {
                    source.searchChatMessages(chatId, query, SearchResultLimit)
                } else {
                    source.searchChatMessagesByType(chatId, query, category.key, SearchResultLimit)
                }
            }.getOrNull()
        }
        // 结果行以 message.id 作为列表 key，宿主返回里若有重复 id 先去重，避免 LazyColumn 崩溃。
        val result = raw?.distinctBy { it.id }
        Log.i(
            "Material3Tim",
            "chatSearch: ui chatId=$chatId keyword=\"$query\" category=${category.key} " +
                "results=${result?.size ?: -1}",
        )
        state = when {
            result == null -> ChatSearchUiState.Failed
            result.isEmpty() -> ChatSearchUiState.Empty
            else -> ChatSearchUiState.Results(result)
        }
    }

    // 图片缩略图 \/ ARK 预览图 \/ 文件路径由内核异步下载：首帧结果可能缺本地路径，
    // 与聊天页一样在仍有缺失媒体时轮询重新映射结果消息（只重取已命中的 msgId，不重新搜索）。
    val resultMessages = (state as? ChatSearchUiState.Results)?.messages
    val hasPendingMedia = resultMessages?.any(::chatSearchNeedsMediaRefresh) == true
    val resultMediaKey = resultMessages?.joinToString(",") { "${it.id}:${it.msgId}" }.orEmpty()
    LaunchedEffect(chatId, keyword, category, retryTick, resultMediaKey, hasPendingMedia) {
        if (!hasPendingMedia) return@LaunchedEffect
        var current: List<ChatMessage> = resultMessages ?: return@LaunchedEffect
        var attempts = 0
        while (attempts < 12 && current.any(::chatSearchNeedsMediaRefresh)) {
            delay(1200)
            attempts += 1
            val refreshed = withContext(Dispatchers.IO) {
                runCatching {
                    AppDataSources.messageSource?.refreshChatSearchMessages(chatId, current)
                }.getOrNull()
            } ?: break
            val normalized = refreshed.distinctBy { it.id }
            if (normalized != current) {
                current = normalized
                state = ChatSearchUiState.Results(normalized)
            }
        }
    }

    val onBack: () -> Unit = { navigator.pop() }
    val onKeywordChange: (String) -> Unit = { keyword = it }
    val onCategoryChange: (ChatSearchCategory) -> Unit = { category = it }
    val onRetry: () -> Unit = { retryTick += 1 }
    // 点击结果：进聊天详情页，用 jumpToSeq + jumpToMsgId 定位到该条消息（定位由 ChatDetailScreen 实现）。
    val keyboardController = LocalSoftwareKeyboardController.current
    val onOpenMessage: (ChatMessage) -> Unit = { message ->
        // 先收起搜索键盘，避免进入聊天页后 IME 还挡着消息列表。
        keyboardController?.hide()
        navigator.push(
            Route.ChatDetail(
                chatId = chatId,
                jumpToSeq = message.seq,
                jumpToMsgId = message.msgId,
            ),
        )
    }
    when (LocalUiMode.current) {
        UiMode.Miuix -> ChatSearchMiuix(
            keyword = keyword,
            category = category,
            state = state,
            onKeywordChange = onKeywordChange,
            onCategoryChange = onCategoryChange,
            onRetry = onRetry,
            onBack = onBack,
            onOpenMessage = onOpenMessage,
        )
        UiMode.Material -> ChatSearchMaterial(
            keyword = keyword,
            category = category,
            state = state,
            onKeywordChange = onKeywordChange,
            onCategoryChange = onCategoryChange,
            onRetry = onRetry,
            onBack = onBack,
            onOpenMessage = onOpenMessage,
        )
    }
}

/**
 * 结果行的内容摘要：优先显示 content；为空时按消息类型兜底（图片/语音/文件等）。
 * （宿主映射出来的图片消息 content 一般是「[图片]」，这里再兜一层空值保护。）
 */
@Composable
internal fun chatSearchMessagePreview(message: ChatMessage): String {
    val content = message.content.trim()
    if (content.isNotEmpty()) return content
    return when (message.type) {
        ChatMessageType.IMAGE -> stringResource(R.string.chat_image_message)
        ChatMessageType.VIDEO -> "[" + stringResource(R.string.chat_video_title) + "]"
        ChatMessageType.VOICE -> stringResource(R.string.chat_search_voice_message)
        ChatMessageType.FILE -> stringResource(R.string.chat_file_message)
        ChatMessageType.RED_PACKET -> "[" + stringResource(R.string.chat_red_packet) + "]"
        ChatMessageType.LINK -> stringResource(R.string.chat_link_message)
        ChatMessageType.CHAT_RECORD -> "[" + stringResource(R.string.chat_record_title) + "]"
        else -> stringResource(R.string.chat_search_no_content)
    }
}

/** 结果行的发送者名称：空值时自己显示「我」、对方显示「未知发送者」。 */
@Composable
internal fun chatSearchSenderName(message: ChatMessage): String = message.senderName.ifBlank {
    if (message.isMe) stringResource(R.string.chat_sender_me) else stringResource(R.string.chat_search_unknown_sender)
}

/** 文件消息的显示文件名：FILE 消息的 content 即 FileElement.getFileName，空值时兜底「[文件]」。 */
@Composable
internal fun chatSearchFileName(message: ChatMessage): String {
    val name = message.content.trim()
    return name.ifEmpty { stringResource(R.string.chat_file_message) }
}

/** 文件扩展名（小写、最多 8 位字母数字；无扩展名返回空串）。 */
internal fun chatSearchFileExtension(fileName: String): String {
    val name = fileName.trim()
    val dot = name.lastIndexOf('.')
    if (dot <= 0 || dot >= name.lastIndex) return ""
    val ext = name.substring(dot + 1).lowercase()
    return if (ext.length <= 8 && ext.all { it.isLetterOrDigit() }) ext else ""
}

/** 文件名 → 文件类型（按扩展名归类，复用「我的文件」的图标与配色分类）。 */
internal fun chatSearchFileKind(fileName: String): FileKind = when (chatSearchFileExtension(fileName)) {
    "pdf" -> FileKind.PDF
    "zip", "rar", "7z", "tar", "gz" -> FileKind.ZIP
    "png", "jpg", "jpeg", "gif", "webp", "bmp", "heic" -> FileKind.IMAGE
    "mp4", "mov", "mkv", "avi", "webm", "3gp", "ts" -> FileKind.VIDEO
    "apk" -> FileKind.APK
    "doc", "docx", "wps", "txt", "md",
    "xls", "xlsx", "csv", "et",
    "ppt", "pptx", "dps" -> FileKind.DOC
    "mp3", "wav", "flac", "aac", "ogg", "m4a", "amr", "silk" -> FileKind.MUSIC
    else -> FileKind.OTHER
}

/** 文件图标：按扩展名映射，复用「我的文件」的 fileKindIcon。 */
internal fun chatSearchFileIcon(fileName: String): ImageVector =
    fileKindIcon(chatSearchFileKind(fileName))

/**
 * 文件大小文本：宿主已格式化为 "8.6 MB" 的原样展示；
 * 如果数据只给纯字节数字，则统一转成 B/KB/MB/GB。
 */
internal fun chatSearchFileSizeText(raw: String): String {
    val text = raw.trim()
    if (text.isEmpty()) return ""
    val bytes = text.toLongOrNull() ?: return text
    if (bytes <= 0L) return ""
    val kb = 1024.0
    val mb = kb * 1024
    val gb = mb * 1024
    return when {
        bytes >= gb -> String.format(Locale.getDefault(), "%.1f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.getDefault(), "%.1f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.getDefault(), "%.1f KB", bytes / kb)
        else -> "$bytes B"
    }
}

/** 文件预览副标题：大小 · 扩展名；空项自动省略，两者都空返回空串。 */
internal fun chatSearchFileMeta(fileName: String, rawSize: String): String = buildList {
    chatSearchFileSizeText(rawSize).takeIf { it.isNotBlank() }?.let(::add)
    chatSearchFileExtension(fileName)
        .uppercase(Locale.getDefault())
        .takeIf { it.isNotBlank() }
        ?.let(::add)
}.joinToString(" · ")

/** 结果里 http(s) 链接与 www. 裸域名的粗略匹配（与聊天气泡 LinkText 的规则一致）。 */
private val ChatSearchUrlRegex = Regex(
    """(https?://[^\s<>"“”‘’（）()【】\[\]{}，。！？；：、]+|(?<![\w.])www\.[^\s<>"“”‘’（）()【】\[\]{}，。！？；：、]+)""",
    RegexOption.IGNORE_CASE,
)

private val ChatSearchUrlTrailingPunctuation = charArrayOf(
    '.', ',', ';', ':', '!', '?', ')', ']', '}', '。', '，', '；', '：', '！', '？', '、',
)

/** 提取文本里的第一个链接（末尾标点修剪；www 开头补 https://）；没有返回 null。 */
internal fun chatSearchTextLinkUrl(text: String): String? {
    if (text.isBlank()) return null
    val raw = ChatSearchUrlRegex.find(text)?.value
        ?.trimEnd(*ChatSearchUrlTrailingPunctuation)
        ?.trim()
        .orEmpty()
    if (raw.isEmpty()) return null
    return if (raw.startsWith("http", ignoreCase = true)) raw else "https://$raw"
}

/** 查找聊天记录结果里的链接预览（链接类型 / 含 URL 的文本 / 非群公告 ARK 卡片共用）。 */
internal data class ChatSearchLinkInfo(
    val title: String,
    val url: String,
    val desc: String = "",
    val source: String = "",
    val previewPath: String? = null,
)

/**
 * 解析结果消息的链接预览信息；不是链接返回 null。
 * 同时作为宿主「链接」分类的判定依据（TimBridge 复用同一函数），保证搜索与展示一致。
 */
internal fun chatSearchLinkInfo(message: ChatMessage): ChatSearchLinkInfo? {
    return when (message.type) {
        ChatMessageType.LINK -> {
            val text = message.content.trim()
            val url = message.arkJumpUrl.trim().ifBlank { chatSearchTextLinkUrl(text).orEmpty() }
            if (text.isBlank() && url.isBlank()) {
                null
            } else {
                ChatSearchLinkInfo(
                    title = message.arkTitle.ifBlank { text },
                    url = url,
                    desc = message.arkDesc,
                    source = message.arkSource.ifBlank { message.arkPrompt },
                    previewPath = message.arkPreviewPath,
                )
            }
        }

        ChatMessageType.ARK -> {
            // 群公告卡片不是网页链接（点击进本群公告页），不归入「链接」。
            val url = message.arkJumpUrl.trim()
            if (message.arkGroupNotice || url.isBlank()) {
                null
            } else {
                ChatSearchLinkInfo(
                    title = message.arkTitle.ifBlank { message.content.trim() },
                    url = url,
                    desc = message.arkDesc,
                    source = message.arkSource.ifBlank { message.arkPrompt },
                    previewPath = message.arkPreviewPath,
                )
            }
        }

        ChatMessageType.TEXT -> {
            val url = chatSearchTextLinkUrl(message.content) ?: return null
            ChatSearchLinkInfo(
                title = message.content.trim(),
                url = url,
            )
        }

        else -> null
    }
}

/** 结果里的可见图片片段（排除行内小黄脸 / 超级表情）。 */
internal fun chatSearchImageParts(message: ChatMessage): List<ChatPart> =
    message.parts.filter { it.kind == ChatPartKind.IMAGE && !it.isSystemFace && !it.isSuperEmoji }

/** 图片结果的首个本地缩略图路径（单图 imagePath 或混排 parts 的第一个图片）。 */
internal fun chatSearchImagePath(message: ChatMessage): String? {
    message.imagePath?.takeIf { it.isNotBlank() }?.let { return it }
    return chatSearchImageParts(message)
        .firstOrNull { !it.imagePath.isNullOrBlank() }
        ?.imagePath
}

/** 图片结果数量（多图消息用于角标计数）。 */
internal fun chatSearchImageCount(message: ChatMessage): Int {
    val parts = chatSearchImageParts(message)
    if (parts.isNotEmpty()) return parts.size
    return if (message.type == ChatMessageType.IMAGE) 1 else 0
}

/** 该结果是否按图片卡片渲染（有图片元素或图片消息）。 */
internal fun chatSearchIsImageResult(message: ChatMessage): Boolean =
    message.type == ChatMessageType.IMAGE || chatSearchImageParts(message).isNotEmpty()

/** 结果里还有待内核异步下载/回填的媒体（图片缩略图、ARK 预览图）时继续轮询刷新。 */
internal fun chatSearchNeedsMediaRefresh(message: ChatMessage): Boolean {
    if (chatSearchIsImageResult(message) && chatSearchImagePath(message).isNullOrBlank()) return true
    if (message.type == ChatMessageType.ARK &&
        message.arkPreviewUrl.isNotBlank() &&
        message.arkPreviewPath.isNullOrBlank()
    ) {
        return true
    }
    return false
}

/** 打开链接结果的 URL：http(s) 走项目统一的 ExternalLink（QQ 域名 TIM 浏览器 / 其它 Custom Tabs），
 *  其它 schema（mqqapi:// 等小程序/卡片）交给 TIM 的 JumpActivity。 */
internal fun openChatSearchLink(context: Context, url: String) {
    val target = url.trim()
    if (target.isEmpty()) return
    if (target.startsWith("http://", ignoreCase = true) ||
        target.startsWith("https://", ignoreCase = true)
    ) {
        com.material3tim.ui.util.ExternalLink.open(context, target)
    } else if (target.contains("://")) {
        openArkJump(context, target)
    }
}

/**
 * 结果里文件消息的预览/打开（走 TIM 自己的链路）：
 * 1) 已下载（message.mediaPath 或 bridge 已缓存路径）→ messageSource.openLocalFile（TIM FileProvider + 系统查看器）；
 * 2) 未下载 → startFileDownload（内核 richmedia 请求）→ 轮询进度与 downloadedFilePath → openLocalFile。
 * 阻塞操作都在 IO 线程；成功打开返回 true，失败给出 Toast。
 */
internal suspend fun openChatSearchFile(
    context: Context,
    message: ChatMessage,
    onProgress: (Int) -> Unit = {},
): Boolean {
    val source = AppDataSources.messageSource ?: return false
    val chatId = message.chatId.ifBlank { "" }
    val msgId = message.msgId.takeIf { it > 0L } ?: message.chatRecordMsgId
    val elementId = message.elementId
    val localPath = message.mediaPath?.takeIf { it.isNotBlank() && File(it).isFile }
        ?: if (msgId > 0L && elementId > 0L) {
            withContext(Dispatchers.IO) {
                runCatching { source.downloadedFilePath(chatId, msgId, elementId) }.getOrNull()
            }?.takeIf { File(it).isFile }
        } else {
            null
        }
    if (!localPath.isNullOrBlank()) {
        val opened = withContext(Dispatchers.IO) {
            runCatching { source.openLocalFile(localPath) }.getOrDefault(false)
        }
        if (!opened) {
            Toast.makeText(
                context,
                context.getString(R.string.chat_file_open_failed),
                Toast.LENGTH_SHORT,
            ).show()
        }
        return opened
    }
    if (chatId.isBlank() || msgId <= 0L || elementId == 0L) {
        Toast.makeText(
            context,
            context.getString(R.string.chat_file_open_failed),
            Toast.LENGTH_SHORT,
        ).show()
        return false
    }
    Toast.makeText(
        context,
        context.getString(R.string.chat_file_downloading),
        Toast.LENGTH_SHORT,
    ).show()
    val started = withContext(Dispatchers.IO) {
        runCatching { source.startFileDownload(chatId, msgId, elementId) }.getOrDefault(false)
    }
    if (!started) {
        Toast.makeText(
            context,
            context.getString(R.string.chat_file_download_failed),
            Toast.LENGTH_SHORT,
        ).show()
        return false
    }
    onProgress(-1)
    val deadline = System.currentTimeMillis() + 180_000L
    while (System.currentTimeMillis() < deadline) {
        delay(300)
        val progress = withContext(Dispatchers.IO) {
            runCatching { source.fileDownloadProgress(chatId, msgId, elementId) }.getOrDefault(-1)
        }
        onProgress(progress)
        val downloaded = withContext(Dispatchers.IO) {
            runCatching { source.downloadedFilePath(chatId, msgId, elementId) }.getOrNull()
        }
        if (!downloaded.isNullOrBlank()) {
            val opened = withContext(Dispatchers.IO) {
                runCatching { source.openLocalFile(downloaded) }.getOrDefault(false)
            }
            if (!opened) {
                Toast.makeText(
                    context,
                    context.getString(R.string.chat_file_open_failed),
                    Toast.LENGTH_SHORT,
                ).show()
            }
            return opened
        }
    }
    Toast.makeText(
        context,
        context.getString(R.string.chat_file_download_failed),
        Toast.LENGTH_SHORT,
    ).show()
    return false
}
