package com.material3tim.ui.screen.chat

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp

/** 定位/恢复提醒：高亮脉冲总时长（毫秒），与 ChatDetailScreen 的自动清除时间对齐。 */
internal const val ChatLocateHighlightDurationMs = 1500L

/**
 * 被定位/恢复到的消息气泡的短暂高亮提醒。
 *
 * - [highlighted] 为 true 且 [token] 变化时重新播放（同一条消息重复触发也能重播）；
 * - 动画由 [Animatable] 驱动，只在 draw 阶段读取数值，不触发逐帧重组；
 * - 两次描边/背景脉冲后渐隐，结束后恢复原样（不修改气泡本身的颜色）；
 * - 颜色由调用方传入主题色（M3E `colorScheme.primary` / Miuix `colorScheme.primary`），
 *   与自定义气泡颜色叠加时仍保持可见；
 * - [shape] 与气泡形状一致，高亮只包裹气泡本体；不改变测量尺寸（纯 draw 修饰）。
 */
@Composable
internal fun Modifier.chatLocateHighlight(
    highlighted: Boolean,
    token: Int,
    color: Color,
    shape: Shape = RoundedCornerShape(24.dp),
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
    // drawWithContent：先画气泡内容再叠高亮，避免高亮底色被气泡背景盖住。
    return this.drawWithContent {
        drawContent()
        val alpha = pulse.value
        if (alpha <= 0f) return@drawWithContent
        val strokeWidth = 2.dp.toPx()
        // 描边贴边：向内缩半个描边宽度，保证描边完整落在气泡范围内。
        val inset = strokeWidth / 2f
        val fillOutline = shape.createOutline(size, layoutDirection, this)
        drawOutline(
            outline = fillOutline,
            color = color.copy(alpha = 0.16f * alpha),
        )
        val insetWidth = (size.width - inset * 2f).coerceAtLeast(0f)
        val insetHeight = (size.height - inset * 2f).coerceAtLeast(0f)
        val strokeOutline = shape.createOutline(
            Size(insetWidth, insetHeight),
            layoutDirection,
            this,
        )
        translate(left = inset, top = inset) {
            drawOutline(
                outline = strokeOutline,
                color = color.copy(alpha = 0.78f * alpha),
                style = Stroke(width = strokeWidth),
            )
        }
    }
}
