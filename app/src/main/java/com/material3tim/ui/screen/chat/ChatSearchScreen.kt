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
import com.material3tim.data.model.FileKind
import com.material3tim.data.source.AppDataSources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.material3tim.ui.LocalUiMode
import com.material3tim.ui.UiMode
import com.material3tim.ui.navigation3.LocalNavigator
import com.material3tim.ui.navigation3.Route
import com.material3tim.ui.screen.profile.fileKindIcon
import androidx.compose.ui.graphics.vector.ImageVector
import android.util.Log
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
