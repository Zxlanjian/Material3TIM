package com.material3tim.ui.screen.settings

import com.material3tim.data.repository.ChatCustomizationState
import com.material3tim.data.repository.ChatCustomizationStore
import kotlin.math.roundToInt

/** 自定义功能页里的 4 个可手动输入数值的滑动条。 */
internal enum class CustomSliderKind {
    BubbleCorner,
    SenderNameScale,
    MessageTextScale,
    ForwardCardScale,
    EmojiHeight,
}

internal fun CustomSliderKind.value(custom: ChatCustomizationState): Float = when (this) {
    CustomSliderKind.BubbleCorner -> custom.bubbleCornerDp
    CustomSliderKind.SenderNameScale -> custom.senderNameScale
    CustomSliderKind.MessageTextScale -> custom.messageTextScale
    CustomSliderKind.ForwardCardScale -> custom.forwardCardScale
    CustomSliderKind.EmojiHeight -> custom.emojiHeightDp
}

internal fun CustomSliderKind.range(): ClosedFloatingPointRange<Float> = when (this) {
    CustomSliderKind.BubbleCorner -> 0f..32f
    CustomSliderKind.SenderNameScale -> 0.8f..1.6f
    CustomSliderKind.MessageTextScale -> 0.8f..1.5f
    CustomSliderKind.ForwardCardScale -> 0.7f..1.4f
    CustomSliderKind.EmojiHeight -> 180f..600f
}

internal fun CustomSliderKind.titleRes(): Int = when (this) {
    CustomSliderKind.BubbleCorner -> com.material3tim.R.string.custom_bubble_corner_value
    CustomSliderKind.SenderNameScale -> com.material3tim.R.string.custom_scale_value
    CustomSliderKind.MessageTextScale -> com.material3tim.R.string.custom_scale_value
    CustomSliderKind.ForwardCardScale -> com.material3tim.R.string.custom_forward_card_size
    CustomSliderKind.EmojiHeight -> com.material3tim.R.string.custom_emoji_height
}

internal fun CustomSliderKind.isScale(): Boolean =
    this == CustomSliderKind.SenderNameScale ||
        this == CustomSliderKind.MessageTextScale ||
        this == CustomSliderKind.ForwardCardScale

internal fun CustomSliderKind.displayValue(custom: ChatCustomizationState): String {
    val v = value(custom)
    return if (isScale()) "${(v * 100).roundToInt()}%" else "${v.roundToInt()}dp"
}

/** 手动输入框初始值：缩放类显示百分比整数，dp 类显示整数 dp。 */
internal fun CustomSliderKind.editInitialText(custom: ChatCustomizationState): String {
    val v = value(custom)
    return if (isScale()) (v * 100).roundToInt().toString() else v.roundToInt().toString()
}

/** 解析手动输入值并夹到合法范围；非法返回 null。缩放类支持输入 110（%）或 1.1（倍）。 */
internal fun CustomSliderKind.parseEditedValue(input: String): Float? {
    val raw = input.trim().removeSuffix("%").trim().toFloatOrNull() ?: return null
    if (!raw.isFinite()) return null
    val converted = if (isScale()) {
        if (raw > 5f) raw / 100f else raw
    } else {
        raw
    }
    val range = range()
    return converted.coerceIn(range.start, range.endInclusive)
}

internal fun CustomSliderKind.applyEditedValue(value: Float) {
    val range = range()
    val clamped = value.coerceIn(range.start, range.endInclusive)
    when (this) {
        CustomSliderKind.BubbleCorner -> ChatCustomizationStore.setBubbleCornerDp(clamped)
        CustomSliderKind.SenderNameScale -> ChatCustomizationStore.setSenderNameScale(clamped)
        CustomSliderKind.MessageTextScale -> ChatCustomizationStore.setMessageTextScale(clamped)
        CustomSliderKind.ForwardCardScale -> ChatCustomizationStore.setForwardCardScale(clamped)
        CustomSliderKind.EmojiHeight -> ChatCustomizationStore.setEmojiHeightDp(clamped)
    }
}

/** 颜色面板的常用预设色（ARGB）。 */
internal val CustomColorPresets: List<Int> = listOf(
    0xFF3482FF.toInt(),
    0xFF2196F3.toInt(),
    0xFF00BCD4.toInt(),
    0xFF4CAF50.toInt(),
    0xFF34C759.toInt(),
    0xFFFFC107.toInt(),
    0xFFFF9800.toInt(),
    0xFFFF5722.toInt(),
    0xFFE91E63.toInt(),
    0xFF9C27B0.toInt(),
    0xFF673AB7.toInt(),
    0xFF607D8B.toInt(),
    0xFF9E9E9E.toInt(),
    0xFF1C1B1F.toInt(),
    0xFFFFFFFF.toInt(),
)
