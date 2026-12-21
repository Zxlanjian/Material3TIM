package com.material3tim.ui.screen.chat

import androidx.compose.runtime.compositionLocalOf
import com.material3tim.data.model.ChatMessage
import com.material3tim.data.model.ChatMessageType
import com.material3tim.data.model.ChatPartKind
import com.material3tim.ui.navigation3.Route
import kotlin.math.abs

/** 聊天页点击图片时的统一入口（参数：目标消息、parts 下标；单图消息传 -1）。 */
internal val LocalChatImageLauncher =
    compositionLocalOf<((ChatMessage, Int) -> Unit)?> { null }

/** 同一发送者连续图片（含单条多图消息展开）组成查看器分页列表，避免跨发送者/系统提示误串。 */
internal fun buildChatImageRoute(
    messages: List<ChatMessage>,
    target: ChatMessage,
    targetPartIndex: Int,
    enableGallery: Boolean,
): Route.ChatImage {
    val targetPart = if (targetPartIndex >= 0) target.parts.getOrNull(targetPartIndex) else null
    val fallbackPath = targetPart?.imagePath ?: target.imagePath
    val fallbackElementId = targetPart?.elementId ?: target.elementId
    val fallback = Route.ChatImage(
        imagePath = fallbackPath.orEmpty(),
        chatId = target.chatId,
        msgId = target.msgId,
        elementId = fallbackElementId,
    )
    if (!enableGallery || fallbackPath.isNullOrBlank()) return fallback
    val entries = collectSenderImageEntries(messages, target)
    if (entries.isEmpty()) return fallback
    val foundIndex = entries.indexOfFirst {
        it.messageId == target.id && it.partIndex == targetPartIndex
    }.let { if (it >= 0) it else entries.indexOfFirst { it.imagePath == fallbackPath } }
    if (foundIndex < 0) return fallback
    val cappedStart = (foundIndex - 40).coerceAtLeast(0)
    val cappedEnd = (foundIndex + 40).coerceAtMost(entries.lastIndex)
    val trimmed = entries.subList(cappedStart, cappedEnd + 1)
    val initialIndex = (foundIndex - cappedStart).coerceIn(0, trimmed.lastIndex)
    val current = trimmed[initialIndex]
    return Route.ChatImage(
        imagePath = current.imagePath,
        chatId = current.chatId,
        msgId = current.msgId,
        elementId = current.elementId,
        gallery = trimmed,
        initialIndex = initialIndex,
    )
}

private fun chatSenderKey(message: ChatMessage): String = when {
    message.isMe -> "me"
    message.senderUid.isNotBlank() -> "uid:${message.senderUid}"
    message.senderUin.isNotBlank() -> "uin:${message.senderUin}"
    else -> "name:${message.senderName.trim()}"
}

private fun collectSenderImageEntries(
    messages: List<ChatMessage>,
    target: ChatMessage,
): List<Route.ChatImageEntry> {
    val anchor = messages.indexOfFirst { it.id == target.id }
    if (anchor < 0) return emptyList()
    val key = chatSenderKey(target)
    var low = anchor
    while (low > 0 && canJoinGallery(messages[low - 1], messages[low], key)) low--
    var high = anchor
    while (high < messages.lastIndex && canJoinGallery(messages[high], messages[high + 1], key)) high++
    val result = ArrayList<Route.ChatImageEntry>()
    for (index in low..high) {
        val message = messages[index]
        if (message.parts.isNotEmpty()) {
            message.parts.forEachIndexed { partIndex, part ->
                if (part.kind == ChatPartKind.IMAGE &&
                    !part.isSystemFace && !part.isSuperEmoji && !part.emojiImage &&
                    !part.imagePath.isNullOrBlank()
                ) {
                    result += Route.ChatImageEntry(
                        imagePath = part.imagePath,
                        chatId = message.chatId,
                        msgId = message.msgId,
                        elementId = part.elementId,
                        messageId = message.id,
                        partIndex = partIndex,
                    )
                }
            }
        } else if (message.type == ChatMessageType.IMAGE &&
            !message.isEmojiImage &&
            !message.imagePath.isNullOrBlank()
        ) {
            result += Route.ChatImageEntry(
                imagePath = message.imagePath,
                chatId = message.chatId,
                msgId = message.msgId,
                elementId = message.elementId,
                messageId = message.id,
                partIndex = -1,
            )
        }
    }
    return result
}

private fun canJoinGallery(previous: ChatMessage, current: ChatMessage, key: String): Boolean {
    if (previous.type == ChatMessageType.SYSTEM || current.type == ChatMessageType.SYSTEM) return false
    if (current.timeSeparator != null) return false
    if (chatSenderKey(previous) != key) return false
    if (previous.timestampMs == 0L || current.timestampMs == 0L) return true
    val diff = abs(current.timestampMs - previous.timestampMs)
    return diff < 5 * 60_000L
}
