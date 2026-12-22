package com.material3tim.ui.component.material

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.DropdownMenuPopupPositionProvider
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * 气泡长按菜单定位：锚定在气泡矩形（窗口坐标 [anchorRect]）正上方/正下方，不覆盖气泡文本。
 * - 正上方放得下优先放上方，否则下方，再不行 clamp 进窗口；
 * - 水平：靠右气泡（[alignToEnd]）右对齐气泡右边，否则左对齐气泡左边；最后 clamp 进安全边距。
 */
private class BubbleRectPositionProvider(
    private val density: Density,
    private val anchorRect: IntRect,
    private val alignToEnd: Boolean,
) : DropdownMenuPopupPositionProvider {
    // 呼出/消失缩放围绕气泡对应边缘：菜单在气泡上方 → 从菜单底边（贴近气泡）展开；下方 → 顶边。
    // 用 snapshot state 让 material3 的 graphicsLayer 在 calculatePosition 更新后取到新 origin。
    private var originX by mutableFloatStateOf(0.5f)
    private var originY by mutableFloatStateOf(0.5f)
    override val transformOrigin: TransformOrigin
        get() = TransformOrigin(originX, originY)

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val gap = with(density) { 8.dp.roundToPx() }
        val margin = with(density) { 8.dp.roundToPx() }
        val popupW = popupContentSize.width
        val popupH = popupContentSize.height
        val aboveTop = anchorRect.top - gap - popupH
        val belowTop = anchorRect.bottom + gap
        val maxTop = (windowSize.height - popupH - margin).coerceAtLeast(margin)
        val above = aboveTop >= margin
        val top = when {
            above -> aboveTop
            belowTop + popupH <= windowSize.height - margin -> belowTop
            else -> belowTop.coerceIn(margin, maxTop)
        }
        val rawLeft = if (alignToEnd) anchorRect.right - popupW else anchorRect.left
        val maxLeft = (windowSize.width - popupW - margin).coerceAtLeast(margin)
        val left = rawLeft.coerceIn(margin, maxLeft)
        originY = if (top + popupH <= anchorRect.top + gap) 1f else 0f
        val anchorCenterX = (anchorRect.left + anchorRect.right) / 2f
        originX = if (popupW > 0) ((anchorCenterX - left) / popupW).coerceIn(0f, 1f) else 0.5f
        return IntOffset(left, top)
    }
}

@Composable
fun OffsetAnchoredExpressiveMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    anchorOffset: IntOffset = IntOffset.Zero,
    /** 气泡窗口矩形；非 null 时菜单优先落在气泡上方/下方（不挡文本），否则仍按长按点弹出。 */
    anchorRect: IntRect? = null,
    /** 水平对齐方向：true = 菜单右边对齐 anchorRect 右边（自己消息靠右），false = 左边对齐。 */
    alignToEnd: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        // 这个 Box 只是弹出菜单的“锚点”，本身不参与排版：布局尺寸必须报 0×0。
        // 之前报的是「父级最大宽度 × 0」，会把外层 Box 撑到最大宽度——
        // 聊天页里外层 Box 包在气泡外，短文本气泡因此被顶到他自己那一侧的最左边
        // （右侧气泡与右边头像之间出现巨大空白）。
        // Popup 的锚点位置取自被 place 的子节点坐标，所以 place(anchorOffset)
        // 仍然能把菜单定位到长按点，与布局尺寸无关。
        modifier = Modifier.layout { measurable, _ ->
            val placeable = measurable.measure(Constraints())
            layout(0, 0) {
                placeable.place(anchorOffset.x, anchorOffset.y)
            }
        }
    ) {
        val density = LocalDensity.current
        val provider = if (anchorRect != null) {
            remember(anchorRect, alignToEnd, density) {
                BubbleRectPositionProvider(density, anchorRect, alignToEnd)
            }
        } else {
            null
        }
        if (provider != null) {
            DropdownMenuPopup(
                expanded = expanded,
                onDismissRequest = onDismissRequest,
                popupPositionProvider = provider,
            ) {
                DropdownMenuGroup(
                    shapes = MenuDefaults.groupShape(index = 0, count = 1),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    content = content,
                )
            }
        } else {
            DropdownMenuPopup(
                expanded = expanded,
                onDismissRequest = onDismissRequest,
            ) {
                DropdownMenuGroup(
                    shapes = MenuDefaults.groupShape(index = 0, count = 1),
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    content = content,
                )
            }
        }
    }
}

fun Modifier.trackPressPosition(onPress: (Offset) -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        onPress(down.position)
    }
}
