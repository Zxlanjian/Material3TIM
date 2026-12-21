package com.material3tim.ui.screen.chat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.material3tim.data.repository.ChatCustomizationState

/** 聊天页子树共享的自定义配置（由 ChatDetailScreen 顶层注入；默认值即未开启任何自定义）。 */
internal val LocalChatCustomization = staticCompositionLocalOf { ChatCustomizationState() }

/** 点击「消息已撤回」灰条时尝试回到原消息（未找到则 Toast 失败）。 */
internal val LocalRecalledTipClick = compositionLocalOf<(() -> Unit)?> { null }

/** 自定义气泡底色对应的正文颜色：亮底深字、暗底白字，保证可读性。 */
internal fun bubbleContentColorFor(container: Color): Color =
    if (container.luminance() > 0.45f) Color(0xFF1C1B1F) else Color.White

/** 气泡实际使用的底色与内容色（由 [rememberBubbleColors] 派生）。 */
@Immutable
internal data class BubbleColors(
    val container: Color,
    val content: Color,
    /** 是否启用了自定义气泡颜色（颜色跟随开关/非 0 色值）；未启用时各气泡保持主题默认表现。 */
    val isCustom: Boolean,
)

/**
 * 当前发送者的气泡配色：开启自定义且该发送者色值非 0 时用自定义色（内容色按底色亮度自动取深浅），
 * 否则回退各 UI 传入的主题默认色（M3E 自己 primary/onPrimary、对方 surfaceContainerHighest/onSurface；
 * Miuix 对方 surfaceContainerHigh/onSurface）。
 */
@Composable
internal fun rememberBubbleColors(
    isMe: Boolean,
    defaultContainer: Color,
    defaultContent: Color,
): BubbleColors {
    val custom = LocalChatCustomization.current
    val customColor = if (custom.bubbleColorEnabled) {
        if (isMe) custom.myBubbleColor else custom.otherBubbleColor
    } else 0
    return if (customColor != 0) {
        val container = Color(customColor)
        BubbleColors(container, bubbleContentColorFor(container), isCustom = true)
    } else {
        BubbleColors(defaultContainer, defaultContent, isCustom = false)
    }
}

/** 消息正文样式（字号缩放 / 加粗开关）。 */
@androidx.compose.runtime.Composable
internal fun customMessageTextStyle(base: TextStyle): TextStyle {
    val custom = LocalChatCustomization.current
    if (!custom.messageTextStyleEnabled) return base
    return base.copy(
        fontSize = base.fontSize * custom.messageTextScale.coerceIn(0.8f, 1.5f),
        fontWeight = if (custom.messageTextBold) FontWeight.Bold else base.fontWeight,
    )
}

/** Miuix 文字字号（sp，随「消息文本」自定义缩放）。 */
@androidx.compose.runtime.Composable
internal fun customMessageFontSize(baseSp: Float): TextUnit {
    val custom = LocalChatCustomization.current
    val scale = if (custom.messageTextStyleEnabled) custom.messageTextScale.coerceIn(0.8f, 1.5f) else 1f
    return (baseSp * scale).sp
}

/** Miuix 文字粗细（开启自定义并勾选加粗时返回 Bold，否则保持默认 null）。 */
@androidx.compose.runtime.Composable
internal fun customMessageFontWeight(): FontWeight? {
    val custom = LocalChatCustomization.current
    return if (custom.messageTextStyleEnabled && custom.messageTextBold) FontWeight.Bold else null
}
