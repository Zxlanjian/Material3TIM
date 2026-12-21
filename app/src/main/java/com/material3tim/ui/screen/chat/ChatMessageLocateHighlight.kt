package com.material3tim.ui.screen.chat

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** 定位/恢复提醒：高亮脉冲总时长（毫秒），与 ChatDetailScreen 的自动清除时间对齐。 */
internal const val ChatLocateHighlightDurationMs = 1500L

/**
 * 被定位/恢复到的消息行的短暂高亮提醒。
 *
 * - [highlighted] 为 true 且 [token] 变化时重新播放（同一条消息重复触发也能重播）；
 * - 动画由 [Animatable] 驱动，只在 draw 阶段读取数值，不触发逐帧重组；
 * - 两次描边/背景脉冲后渐隐，结束后恢复原样（不修改气泡本身的颜色）。
 * - 颜色由调用方传入主题色（M3E `colorScheme.primary` / Miuix `colorScheme.primary`），
 *   与自定义气泡颜色叠加时仍保持可见。
 */
@Composable
internal fun Modifier.chatLocateHighlight(
    highlighted: Boolean,
    token: Int,
    color: Color,
): Modifier {
    val pulse = remember { Animatable(0f) }
    LaunchedEffect(highlighted, token) {
        if (!highlighted) {
            pulse.snapTo(0f)
            return@LaunchedEffect
        }
        pulse.snapTo(0f)
        repeat(2) {
            pulse.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
            pulse.animateTo(0f, tween(240, easing = FastOutSlowInEasing))
        }
        pulse.animateTo(0.55f, tween(140, easing = FastOutSlowInEasing))
        pulse.animateTo(0f, tween(440, easing = FastOutSlowInEasing))
    }
    return this.drawBehind {
        val alpha = pulse.value
        if (alpha <= 0f) return@drawBehind
        val insetX = 4.dp.toPx()
        val insetY = 1.dp.toPx()
        val width = (size.width - insetX * 2).coerceAtLeast(0f)
        val height = (size.height - insetY * 2).coerceAtLeast(0f)
        val corner = CornerRadius(24.dp.toPx(), 24.dp.toPx())
        val topLeft = Offset(insetX, insetY)
        drawRoundRect(
            color = color.copy(alpha = 0.16f * alpha),
            topLeft = topLeft,
            size = Size(width, height),
            cornerRadius = corner,
        )
        drawRoundRect(
            color = color.copy(alpha = 0.78f * alpha),
            topLeft = topLeft,
            size = Size(width, height),
            cornerRadius = corner,
            style = Stroke(width = 2.dp.toPx()),
        )
    }
}
