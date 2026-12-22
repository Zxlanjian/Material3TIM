package com.material3tim.ui.screen.chat

import androidx.compose.runtime.compositionLocalOf
import com.material3tim.data.model.ChatMessage
import com.material3tim.data.model.ChatMessageType
import com.material3tim.data.model.ChatPartKind
import com.material3tim.ui.navigation3.Route

/** 聊天页点击图片时的统一入口（参数：目标消息、parts 下标；单图消息传 -1）。 */
internal val LocalChatImageLauncher =
    compositionLocalOf<((ChatMessage, Int) -> Unit)?> { null }

/**
 * 图片查看器分页列表：收集当前聊天记录里全部图片条目（所有发送者、按消息顺序；
 * 多图消息的每个图片 part 各占一项），打开任意图片都能左右滑动浏览全部图片。
 */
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
    val entries = collectAllImageEntries(messages)
    if (entries.isEmpty()) return fallback
    val foundIndex = entries.indexOfFirst {
        it.messageId == target.id && it.partIndex == targetPartIndex
    }.let { exact ->
        if (exact >= 0) {
            exact
        } else {
            entries.indexOfFirst {
                it.messageId == target.id && it.elementId == fallbackElementId
            }.let { byElement ->
                if (byElement >= 0) byElement else entries.indexOfFirst { it.imagePath == fallbackPath }
            }
        }
    }
    if (foundIndex < 0) return fallback
    val current = entries[foundIndex]
    return Route.ChatImage(
        imagePath = current.imagePath,
        chatId = current.chatId,
        msgId = current.msgId,
        elementId = current.elementId,
        gallery = entries,
        initialIndex = foundIndex,
    )
}

/** 按消息顺序收集全部可查看图片：普通图片、表情图片（emojiImage/isEmojiImage）与贴图都纳入，系统表情/超级表情跳过。 */
private fun collectAllImageEntries(
    messages: List<ChatMessage>,
): List<Route.ChatImageEntry> {
    val result = ArrayList<Route.ChatImageEntry>()
    for (message in messages) {
        if (message.type == ChatMessageType.SYSTEM) continue
        if (message.parts.isNotEmpty()) {
            message.parts.forEachIndexed { partIndex, part ->
                if (part.kind == ChatPartKind.IMAGE &&
                    !part.isSystemFace && !part.isSuperEmoji &&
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
