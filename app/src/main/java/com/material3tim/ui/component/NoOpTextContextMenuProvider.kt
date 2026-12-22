package com.material3tim.ui.component

import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuDataProvider
import androidx.compose.foundation.text.contextmenu.provider.TextContextMenuProvider

/**
 * 聊天文本气泡用的空实现 [TextContextMenuProvider]：屏蔽系统文本选择浮条（「复制 全选 朗读」）。
 *
 * Compose 1.13 的 ComposeFoundationFlags.isNewContextMenuEnabled 默认为 true，
 * SelectionContainer 不再走 LocalTextToolbar.showMenu，而是由 TextContextMenuToolbarHandlerNode
 * 读取 LocalTextContextMenuToolbarProvider 后调用 showTextContextMenu 弹出平台文本选择菜单，
 * 所以旧版替换 LocalTextToolbar 的方案（NoOpTextToolbar）单独无效。
 * 在气泡 SelectionContainer 外层同时提供 LocalTextContextMenuToolbarProvider 与
 * LocalTextContextMenuDropdownProvider 的本空实现，可阻止 Compose 装配平台默认 provider；
 * 选区高亮和拖动手柄由 SelectionManager 正常绘制，复制/转发等由消息长按菜单负责。
 * 只作用于文本气泡，输入框（含「粘贴图片」新菜单项）保持平台默认行为。
 */
internal object NoOpTextContextMenuProvider : TextContextMenuProvider {
    override suspend fun showTextContextMenu(dataProvider: TextContextMenuDataProvider) = Unit
}
