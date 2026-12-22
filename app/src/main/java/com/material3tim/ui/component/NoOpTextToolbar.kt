package com.material3tim.ui.component

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus

/**
 * 聊天文本气泡用的空实现 [TextToolbar]：隐藏系统文本选择工具栏（「复制 朗读」浮条），
 * 避免与消息长按菜单重复。只屏蔽工具栏弹窗，选区高亮和拖动手柄仍由 SelectionContainer 正常显示，
 * 复制由消息长按菜单完成。只包在气泡文本的 SelectionContainer 外层，输入框仍使用系统工具栏。
 */
internal object NoOpTextToolbar : TextToolbar {
    override val status: TextToolbarStatus = TextToolbarStatus.Hidden

    override fun hide() {}

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?,
    ) {}
}
