package com.material3tim.ui.screen.chat

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.material3tim.data.model.ChatMessage
import com.material3tim.data.model.ChatMessageType

/**
 * 连续消息分组的位置。圆角由 [chatBubbleShape] 按“对齐边小圆角、参差边大圆角”的规则计算：
 * 单条 → 四角 24dp 胶囊；组内相邻角只在头像/对齐边一侧收小为 6dp。
 */
internal enum class ChatBubblePosition {
    Single,
    First,
    Middle,
    Last,
}

/** 一条消息在分组中的展示信息。 */
@Immutable
internal data class ChatBubbleGroup(
    val position: ChatBubblePosition,
    /** 与视觉上一条消息之间的间距（分组内 2dp，分组之间 / 分隔条 / 系统消息 10dp）。 */
    val spacingBefore: Dp,
) {
    /** 是否为分组的首条（用于显示发送者昵称）。 */
    val isGroupStart: Boolean
        get() = position == ChatBubblePosition.First || position == ChatBubblePosition.Single

    /** 是否为分组的末条（用于显示头像、时间、已读状态）。 */
    val isGroupEnd: Boolean
        get() = position == ChatBubblePosition.Last || position == ChatBubblePosition.Single
}

/** 一条消息 + 它的分组信息。 */
@Immutable
internal data class GroupedChatMessage(
    val message: ChatMessage,
    val group: ChatBubbleGroup,
)

/** 同一发送者的连续消息只有时间间隔小于 5 分钟才保持在同一组。 */
internal const val ChatGroupGapMinutes = 5
private const val ChatGroupGapMs = ChatGroupGapMinutes * 60_000L

private val GroupSpacing = 10.dp
private val InGroupSpacing = 2.dp

private val ChatTimeRegex = Regex("""^(\d{1,2}):(\d{2})$""")

/**
 * 把按时间正序排列的消息列表切分成视觉分组，并算好每条气泡的形状位置和间距。
 *
 * 分组规则（任一条件成立即开启新组）：
 * 1. 发送者变化（`isMe` 不同；对方消息还要求 `senderName` 相同）；
 * 2. 当前或上一条是 [ChatMessageType.SYSTEM]；
 * 3. 当前消息带非空时间分隔条（`timeSeparator`）；
 * 4. 两条消息的真实时间差 >= 5 分钟。
 *
 * 时间判定优先用 `timestampMs`（毫秒）而不是 "HH:mm" 文本：`HH:mm` 只保留到分钟，
 * 4 分多钟的两条消息在分钟进位后可能差值算成 5 分钟而被误拆组（此时又没到 5 分钟、
 * 不会插入时间分隔条，视觉上就是两条很靠近的气泡莫名隔开一大段）；另外跨午夜时
 * 文本差值变负也会被误判为新组。仅当没有时间戳（示例数据等）时才回退解析 "HH:mm"。
 */
internal fun groupChatMessages(messages: List<ChatMessage>): List<GroupedChatMessage> {
    if (messages.isEmpty()) return emptyList()

    val startsNewGroup = BooleanArray(messages.size) { true }
    for (index in 1 until messages.size) {
        startsNewGroup[index] = isNewGroupBetween(messages[index - 1], messages[index])
    }

    val result = ArrayList<GroupedChatMessage>(messages.size)
    var start = 0
    while (start < messages.size) {
        var end = start
        while (end + 1 < messages.size && !startsNewGroup[end + 1]) {
            end += 1
        }
        val size = end - start + 1
        for (index in start..end) {
            val position = when {
                size == 1 -> ChatBubblePosition.Single
                index == start -> ChatBubblePosition.First
                index == end -> ChatBubblePosition.Last
                else -> ChatBubblePosition.Middle
            }
            // 整个列表最上面的消息由 LazyColumn 的 contentPadding 提供间距。
            val spacingBefore = when {
                index == 0 -> 0.dp
                position == ChatBubblePosition.First || position == ChatBubblePosition.Single -> GroupSpacing
                else -> InGroupSpacing
            }
            result += GroupedChatMessage(
                message = messages[index],
                group = ChatBubbleGroup(position = position, spacingBefore = spacingBefore),
            )
        }
        start = end + 1
    }
    return result
}

/**
 * 分组感知的气泡圆角。
 *
 * 规则（按用户要求修正）：
 * - 单条消息：四角都是胶囊大圆角（24dp）；
 * - 同一发送者的连续消息：只在**贴近头像/屏幕对齐边的那一侧**、且**与相邻气泡相接的角**收成小圆角（6dp），
 *   另一侧（气泡长度参差的一侧）始终保持胶囊大圆角，这样不同长度的气泡也能对齐好看。
 *   - 自己发送（右对齐、头像在右）：topEnd / bottomEnd 视分组位置收小；
 *   - 对方发送（左对齐、头像在左）：topStart / bottomStart 视分组位置收小。
 */
internal fun chatBubbleShape(
    position: ChatBubblePosition,
    isMe: Boolean,
    largeCorner: Dp = ChatBubbleCornerLarge,
): RoundedCornerShape {
    if (position == ChatBubblePosition.Single) {
        return RoundedCornerShape(largeCorner)
    }
    val large = largeCorner
    val small = ChatBubbleCornerSmall
    val topJunction = position == ChatBubblePosition.Middle || position == ChatBubblePosition.Last
    val bottomJunction = position == ChatBubblePosition.First || position == ChatBubblePosition.Middle
    return if (isMe) {
        RoundedCornerShape(
            topStart = large,
            topEnd = if (topJunction) small else large,
            bottomEnd = if (bottomJunction) small else large,
            bottomStart = large,
        )
    } else {
        RoundedCornerShape(
            topStart = if (topJunction) small else large,
            topEnd = large,
            bottomEnd = large,
            bottomStart = if (bottomJunction) small else large,
        )
    }
}

internal val ChatBubbleCornerLarge = 24.dp

/**
 * Miuix 风格：气泡始终是胶囊形（四角 24dp），不做 M3 Expressive 的分段小圆角；
 * 消息分组仍然影响组内间距、头像/昵称/时间的显示位置。
 */
internal val ChatMiuixBubbleShape: RoundedCornerShape = RoundedCornerShape(ChatBubbleCornerLarge)
internal val ChatBubbleCornerSmall = 6.dp

/** 当前自定义气泡大圆角（关闭自定义时回退 24dp）；供两套 UI 的气泡 shape 统一取值。 */
@androidx.compose.runtime.Composable
internal fun rememberChatBubbleLargeCorner(): Dp {
    val custom = LocalChatCustomization.current
    return if (custom.bubbleCornerEnabled) {
        custom.bubbleCornerDp.coerceIn(0f, 32f).dp
    } else {
        ChatBubbleCornerLarge
    }
}

/** M3E 气泡形状（应用自定义圆角）。 */
@androidx.compose.runtime.Composable
internal fun chatBubbleShapeFor(position: ChatBubblePosition, isMe: Boolean): RoundedCornerShape =
    chatBubbleShape(position, isMe, rememberChatBubbleLargeCorner())

/** Miuix 气泡形状（胶囊圆角，应用自定义圆角）。 */
@androidx.compose.runtime.Composable
internal fun chatMiuixBubbleShapeFor(): RoundedCornerShape =
    RoundedCornerShape(rememberChatBubbleLargeCorner())

/** 解析 "HH:mm" 为当天的分钟数；解析失败返回 null（此时不在时间维度上拆组）。 */
internal fun parseChatTimeMinutes(timeLabel: String): Int? {
    val match = ChatTimeRegex.matchEntire(timeLabel.trim()) ?: return null
    val hour = match.groupValues[1].toIntOrNull() ?: return null
    val minute = match.groupValues[2].toIntOrNull() ?: return null
    if (hour !in 0..23 || minute !in 0..59) return null
    return hour * 60 + minute
}

private fun isNewGroupBetween(previous: ChatMessage, current: ChatMessage): Boolean {
    if (previous.type == ChatMessageType.SYSTEM || current.type == ChatMessageType.SYSTEM) return true
    // 空白分隔条不渲染也不拆组，避免上游给了 "" 也把连续消息切开。
    if (!current.timeSeparator.isNullOrBlank()) {
        val gapMs = current.timestampMs - previous.timestampMs
        if (previous.isMe == current.isMe &&
            previous.timestampMs > 0L && current.timestampMs > 0L &&
            gapMs >= 0L && gapMs < ChatGroupGapMs
        ) {
            // 诊断：真实间隔不足 5 分钟却带分隔条，检查上游分隔条计算是否异常。
            android.util.Log.i(
                "Material3Tim",
                "bubbleGroup: split by separator within ${gapMs}ms prev=${previous.id} " +
                    "cur=${current.id} sep=${current.timeSeparator}",
            )
        }
        return true
    }
    if (previous.isMe != current.isMe) return true
    if (!current.isMe && previous.senderName != current.senderName) return true

    val previousTs = previous.timestampMs
    val currentTs = current.timestampMs
    if (previousTs > 0L && currentTs > 0L) {
        // 真实毫秒时间差：跨小时/跨午夜都按绝对间隔判断，不受分钟截断影响。
        val gapMs = currentTs - previousTs
        return gapMs >= ChatGroupGapMs || gapMs <= -ChatGroupGapMs
    }

    val previousMinutes = parseChatTimeMinutes(previous.timeLabel) ?: return false
    val currentMinutes = parseChatTimeMinutes(current.timeLabel) ?: return false
    val gap = currentMinutes - previousMinutes
    // 无时间戳的兜底（示例数据）：负数说明跨天（只解析了时分），同样视为大于 5 分钟。
    return gap < 0 || gap >= ChatGroupGapMinutes
}
