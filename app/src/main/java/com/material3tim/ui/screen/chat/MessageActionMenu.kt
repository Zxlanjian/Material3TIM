package com.material3tim.ui.screen.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddReaction
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import com.material3tim.R
import com.material3tim.data.model.ChatMessage
import com.material3tim.data.model.ChatMessageType
import com.material3tim.data.model.ChatPartKind
import com.material3tim.ui.LocalUiMode
import com.material3tim.ui.UiMode
import com.material3tim.ui.component.material.OffsetAnchoredExpressiveMenu
import com.material3tim.ui.component.miuix.glass.GlassMenuEntry
import com.material3tim.ui.component.miuix.glass.LocalGlassMenu
import com.material3tim.ui.component.miuix.glass.LocalPageBackdrop
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.unit.dp

/** 长按菜单动作。 */
internal enum class MessageMenuAction(val label: String, val icon: ImageVector) {
    PLUS_ONE("+1", Icons.Filled.AddReaction),
    COPY("复制", Icons.Filled.ContentCopy),
    COPY_IMAGE("复制图片", Icons.Filled.ContentCopy),
    FORWARD("转发", Icons.Filled.Share),
    MULTI_SELECT("多选", Icons.Filled.Checklist),
    REPLY("引用", Icons.AutoMirrored.Filled.Reply),
    AT_SENDER("at对方", Icons.Filled.AlternateEmail),
    ADD_TO_FAVORITE("添加到表情", Icons.Filled.AddReaction),
    RECALL("撤回", Icons.AutoMirrored.Filled.Undo),
    DELETE("删除", Icons.Filled.Delete),
}

/** TIM 原生撤回时限：自己发送的消息 2 分钟内可撤回。 */
private const val RECALL_TIME_WINDOW_MS = 120_000L

/**
 * 按消息状态过滤可见的长按菜单动作（顺序与枚举一致）：
 * - 默认全部可见；
 * - 「复制」仅在有文本正文时可见（无文本的图片/表情/文件等不出现）；
 * - 「复制图片」仅当消息含可复制的普通图片（图片消息 imagePath，或多元素消息中的普通 IMAGE 片段）时可见；
 * - 「撤回」仅当消息有真实 msgId（非本地乐观消息）且在 2 分钟内可见，且满足其一：
 *   * 自己发的消息（TIM 原生时限内）；
 *   * 群主/管理员撤回他人消息（[canRecallOthers]，由页面按群权限查询后传入）。
 */
internal fun visibleMessageMenuActions(
    message: ChatMessage,
    canRecallOthers: Boolean = false,
    canAtSender: Boolean = false,
    canAddToFavorite: Boolean = false,
    hiddenActions: Set<String> = emptySet(),
): List<MessageMenuAction> {
    val withinRecallWindow = message.chatRecordMsgId != 0L &&
        message.timestampMs > 0L &&
        System.currentTimeMillis() - message.timestampMs <= RECALL_TIME_WINDOW_MS
    val recallVisible = withinRecallWindow && (message.isMe || canRecallOthers)
    // 「at对方」仅群聊、非自己消息、发送者 uid 可用时可见。
    val atSenderVisible = canAtSender && !message.isMe && message.senderUid.isNotBlank()
    // 「添加到表情」仅图片/表情类消息、且宿主有 emojiSource 时可见（自己/他人均可）。
    val addToFavoriteVisible = canAddToFavorite &&
        (message.type == ChatMessageType.IMAGE || message.isEmojiImage)
    return MessageMenuAction.entries.filter { action ->
        if (action.name in hiddenActions) return@filter false
        when (action) {
            MessageMenuAction.COPY -> copyableMessageText(message) != null
            MessageMenuAction.COPY_IMAGE -> copyableMessageImagePath(message) != null
            MessageMenuAction.RECALL -> recallVisible
            MessageMenuAction.AT_SENDER -> atSenderVisible
            MessageMenuAction.ADD_TO_FAVORITE -> addToFavoriteVisible
            else -> true
        }
    }
}

/**
 * 图片/表情/文件等消息的占位文本：没有真实正文，不能当文本复制。
 * 仅精确匹配整段文本，避免误伤用户真正输入的含方括号文字。
 */
private val MESSAGE_PLACEHOLDER_TEXTS = setOf(
    "[图片]",
    "[表情]",
    "[动画表情]",
    "[超级表情]",
    "[消息]",
    "[链接]",
    "[卡片]",
    "[语音]",
    "[视频]",
    "[文件]",
    "[红包]",
    "[聊天记录]",
)

/**
 * 提取消息可复制的正文文本：
 * - 多元素消息（[ChatMessage.parts]）：只取 TEXT 片段，按消息内顺序用换行拼接，图片/表情片段不参与；
 * - 纯文本消息：回退 [ChatMessage.content]；
 * - 图片/表情/文件/语音/视频/链接/卡片/红包/聊天记录等无文本消息返回 null（不复制占位文本）。
 */
internal fun copyableMessageText(message: ChatMessage): String? {
    if (message.parts.isNotEmpty()) {
        // 有 parts 时 content 是文本 +「[图片]」等拼出来的摘要，不能再回退 content，否则会把占位文本复制出去。
        return message.parts
            .asSequence()
            .filter { it.kind == ChatPartKind.TEXT }
            .map { it.text.trim() }
            .filter { it.isNotEmpty() && it !in MESSAGE_PLACEHOLDER_TEXTS }
            .joinToString("\n")
            .takeIf { it.isNotBlank() }
    }
    if (message.type != ChatMessageType.TEXT) return null
    val content = message.content.trim()
    return content.takeIf { it.isNotEmpty() && it !in MESSAGE_PLACEHOLDER_TEXTS }
}

/**
 * 长按菜单「复制」：优先复制用户当前选中的文本（[selectedText] 非空时，如文本气泡全选或
 * 拖动手柄调整后的选区）；没有有效选区时回退整条消息正文 [copyableMessageText]。
 * 返回 true 表示已写入剪贴板。
 */
internal fun copyMessageText(
    context: Context,
    message: ChatMessage,
    selectedText: String? = null,
): Boolean {
    val validSelected = selectedText?.takeIf { it.isNotBlank() }
    val text = validSelected ?: copyableMessageText(message)
    if (text == null) {
        Toast.makeText(context, R.string.chat_message_no_text_to_copy, Toast.LENGTH_SHORT).show()
        Log.i("Material3Tim", "copy: skip msg=${message.id} type=${message.type} reason=no-text")
        return false
    }
    val copied = runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return@runCatching false
        clipboard.setPrimaryClip(ClipData.newPlainText("Material3Tim", text))
        true
    }.getOrDefault(false)
    if (copied) {
        Toast.makeText(context, R.string.chat_message_copied, Toast.LENGTH_SHORT).show()
    }
    Log.i(
        "Material3Tim",
        "copy: msg=${message.id} type=${message.type} len=${text.length} " +
            "selected=${validSelected != null} ok=$copied",
    )
    return copied
}

/**
 * 页面级「文本气泡当前选中的文本」表（key = message.id）：
 * 文本气泡把 SelectionContainer 的选区文本实时写入（空选区移除），长按菜单「复制」优先复制它；
 * 没有有效选区时回退整段 [copyableMessageText]。
 */
internal val LocalMessageSelectedText =
    compositionLocalOf<MutableMap<String, String>> { mutableMapOf() }

/** 页面级提供的菜单动作处理（复制/引用/删除/转发/+1 由页面实现）。 */
internal val LocalMessageMenuAction =
    compositionLocalOf<((MessageMenuAction, ChatMessage) -> Unit)?> { null }

/**
 * 气泡容器：长按气泡才呼出菜单，带触感振动。
 * - Miuix：菜单交给根级 GlassMenuHost（miuix-glass GlassPopup），锚点 = 长按位置窗口坐标
 * - Material：保持原来“哪里长按就在哪里弹出”的 Expressive 下拉
 */
@Composable
internal fun BubbleActionMenuHost(
    message: ChatMessage,
    modifier: Modifier = Modifier,
    canRecallOthers: Boolean = false,
    canAtSender: Boolean = false,
    canAddToFavorite: Boolean = false,
    /** 开启「双击加一」时：双击气泡触发 +1（与长按菜单的 +1 一致）。 */
    onDoubleTap: (() -> Unit)? = null,
    /** 气泡内可长按选字的文本区域（root 坐标）：落在这里的长按同时触发消息菜单与系统文本选择。 */
    selectableTextBounds: Map<Int, Rect> = emptyMap(),
    /** 文本区长按超时（尚未抬手）：通知文本气泡把选区扩展为全选。 */
    onTextLongPress: (() -> Unit)? = null,
    /** 菜单关闭（点动作或 dismiss）后回调：用于清空文本选区状态。 */
    onMenuClosed: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val onMenuAction = LocalMessageMenuAction.current
    if (onMenuAction == null) {
        content()
        return
    }
    var show by remember(message.id) { mutableStateOf(false) }
    var pressOffset by remember(message.id) { mutableStateOf(IntOffset.Zero) }
    // 长按点（相对气泡左上角）：1dp 透明锚点 Box 放在这里，作为 morph 展开/收缩的中心。
    var pressPosition by remember(message.id) { mutableStateOf(Offset.Zero) }
    // 气泡自身窗口矩形：菜单锚点改用它（放在气泡上方/下方，不挡文本），不再用长按点。
    var bubbleBounds by remember(message.id) { mutableStateOf(IntRect.Zero) }
    // 双击加一：记录上一次抬手时间/位置，第二次快速点击时触发。
    var lastTapUptime by remember(message.id) { mutableStateOf(0L) }
    var lastTapPosition by remember(message.id) { mutableStateOf(Offset.Zero) }
    // 1x1 morph 锚点：GlassTransformPopup 从手指长按点展开，预测性返回跟手收缩回该点。
    val menuAnchor = rememberGlassPopupAnchor()
    val haptic = LocalHapticFeedback.current
    // 按消息状态过滤可见动作（如「撤回」只在这条消息可撤回时出现）；show 变化时重算，
    // 保证每次打开菜单都用当前时间判断 2 分钟撤回时限。
    val custom = LocalChatCustomization.current
    val effectiveHiddenActions = if (custom.messageMenuCustomEnabled) {
        custom.hiddenMenuActions
    } else {
        emptySet()
    }
    val menuActions = remember(
        message,
        show,
        canRecallOthers,
        canAtSender,
        canAddToFavorite,
        effectiveHiddenActions,
    ) {
        visibleMessageMenuActions(
            message,
            canRecallOthers,
            canAtSender,
            canAddToFavorite,
            hiddenActions = effectiveHiddenActions,
        )
    }
    val viewConfiguration = LocalViewConfiguration.current
    var hostCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val latestSelectableTextBounds by rememberUpdatedState(selectableTextBounds)
    // Miuix 玻璃菜单 1dp 锚点（相对宿主 Box 的本地偏移）：长按时一次性算好并写入 state。
    // 不能依赖派生值在菜单已打开后才更新，否则 GlassTransformPopup 会从旧的 (0,0) 左上角 morph。
    val density = LocalDensity.current
    val windowSize = LocalWindowInfo.current.containerSize
    val topInset = WindowInsets.statusBars.getTop(density)
    val bottomInset = WindowInsets.navigationBars.getBottom(density)
    val gapPx = with(density) { 8.dp.roundToPx() }
    val marginPx = with(density) { 12.dp.roundToPx() }
    var anchorOffset by remember(message.id) { mutableStateOf(IntOffset.Zero) }
    var anchorLaidOut by remember(message.id) { mutableStateOf(false) }
    fun computeAnchorOffset(press: Offset): IntOffset {
        val host = hostCoordinates
        val bubble = bubbleBounds
        if (host == null || bubble == IntRect.Zero) {
            return IntOffset(press.x.roundToInt(), press.y.roundToInt())
        }
        val estMenuHeightPx = with(density) {
            (44.dp * menuActions.size + 16.dp).coerceAtMost(416.dp).roundToPx()
        }
        val aboveTop = bubble.top - gapPx - estMenuHeightPx
        val belowTop = bubble.bottom + gapPx
        val fitsAbove = aboveTop >= topInset + marginPx
        val fitsBelow = belowTop + estMenuHeightPx <= windowSize.height - bottomInset - marginPx
        val spaceAbove = bubble.top - topInset
        val spaceBelow = windowSize.height - bottomInset - bubble.bottom
        val useAbove = fitsAbove || (!fitsBelow && spaceAbove >= spaceBelow)
        val minY = topInset + marginPx
        val maxY = (windowSize.height - bottomInset - marginPx - estMenuHeightPx).coerceAtLeast(minY)
        val anchorY = (if (useAbove) aboveTop else belowTop).coerceIn(minY, maxY)
        val anchorX = if (message.isMe) bubble.right else bubble.left
        val hostPos = host.positionInWindow()
        return IntOffset(
            (anchorX - hostPos.x).roundToInt(),
            (anchorY - hostPos.y).roundToInt(),
        )
    }
    val latestOnTextLongPress by rememberUpdatedState(onTextLongPress)
    val latestOnMenuClosed by rememberUpdatedState(onMenuClosed)
    Box(
        modifier = modifier
            .onGloballyPositioned { hostCoordinates = it }
            .pointerInput(message.id) {
                // 用 Initial pass 自己检测长按：图片/视频/聊天记录等子组件自带 clickable，
                // 普通 detectTapGestures 会被子组件消费掉，这里保证所有气泡都能长按。
                // 文本气泡与消息菜单共存：长按仍弹消息菜单，但文本区不消费事件，
                // 让子 SelectionContainer 自己完成系统长按选字（选区手柄/工具栏）。
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    // 按下点是否落在可选文本区：文本区走「共存」分支，其它区域维持消费分支。
                    val downInRoot = hostCoordinates?.localToRoot(down.position)
                    val onSelectableText = downInRoot != null &&
                        latestSelectableTextBounds.values.any { it.contains(downInRoot) }
                    var movedBeyondSlop = false
                    val releasedBeforeLongPress = withTimeoutOrNull(
                        viewConfiguration.longPressTimeoutMillis,
                    ) {
                        var finished = false
                        while (!finished) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                finished = true
                            } else if (
                                (change.position - down.position).getDistance() >
                                viewConfiguration.touchSlop
                            ) {
                                movedBeyondSlop = true
                                finished = true
                            }
                        }
                        true
                    } != null
                    if (releasedBeforeLongPress && !movedBeyondSlop && onDoubleTap != null) {
                        val now = android.os.SystemClock.uptimeMillis()
                        val isDoubleTap = lastTapUptime != 0L &&
                            now - lastTapUptime <= viewConfiguration.doubleTapTimeoutMillis &&
                            (down.position - lastTapPosition).getDistance() <=
                            viewConfiguration.touchSlop * 2
                        if (isDoubleTap) {
                            lastTapUptime = 0L
                            onDoubleTap()
                        } else {
                            lastTapUptime = now
                            lastTapPosition = down.position
                        }
                    }
                    if (!releasedBeforeLongPress) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        pressPosition = down.position
                        pressOffset = IntOffset(
                            down.position.x.roundToInt(),
                            down.position.y.roundToInt(),
                        )
                        hostCoordinates?.let { coords ->
                            val r = coords.boundsInWindow()
                            bubbleBounds = IntRect(
                                r.left.roundToInt(),
                                r.top.roundToInt(),
                                r.right.roundToInt(),
                                r.bottom.roundToInt(),
                            )
                        }
                        val newAnchor = computeAnchorOffset(down.position)
                        if (newAnchor != anchorOffset) {
                            anchorLaidOut = false
                            anchorOffset = newAnchor
                        } else {
                            // 同一条消息同一位置再次长按：锚点已经在位，无需等待重新布局。
                            anchorLaidOut = true
                        }
                        if (onSelectableText) {
                            // 文本区：不消费任何指针事件，让 SelectionContainer 正常建立选区；
                            // 长按超时立即通知文本气泡全选当前消息文本（选区高亮 + 手柄），
                            // 长按后拖动仍由它扩展选区。等抬手再弹菜单，避免菜单 Popup 抢焦点/
                            // 拦截触摸打断选区建立（松手后菜单与选区手柄同在，均可继续操作）。
                            latestOnTextLongPress?.invoke()
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) break
                            }
                            show = true
                        } else {
                            show = true
                            // 长按已触发：消费后续事件，避免松手时触发子组件点击（打开图片/视频等）。
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.forEach { it.consume() }
                                if (event.changes.none { it.pressed }) break
                            }
                        }
                    }
                }
            },
    ) {
        // 1dp 透明锚点：放在手指长按位置（窗口矩形≈1x1），GlassTransformPopup 从该点展开/收缩；
        // cornerRadius 与展开面板一致（24dp，start==end）→ 不会出现负圆角。
        Box(
            modifier = Modifier
                .offset { anchorOffset }
                .size(1.dp)
                .onGloballyPositioned { anchorLaidOut = true }
                .glassPopupAnchor(anchor = menuAnchor, cornerRadius = 24.dp, floating = true),
        )
        content()
        when (LocalUiMode.current) {
            UiMode.Miuix -> MiuixBubbleMenu(
                message = message,
                actions = menuActions,
                show = show,
                anchor = menuAnchor,
                anchorLaidOut = anchorLaidOut,
                isMe = message.isMe,
                onDismiss = { show = false; latestOnMenuClosed?.invoke() },
                onAction = { action ->
                    show = false
                    onMenuAction(action, message)
                    latestOnMenuClosed?.invoke()
                },
            )
            UiMode.Material -> MaterialBubbleMenu(
                message = message,
                actions = menuActions,
                show = show,
                pressOffset = pressOffset,
                anchorRect = bubbleBounds.takeIf { it != IntRect.Zero },
                alignToEnd = message.isMe,
                onDismiss = { show = false; latestOnMenuClosed?.invoke() },
                onAction = { action ->
                    show = false
                    onMenuAction(action, message)
                    latestOnMenuClosed?.invoke()
                },
            )
        }
    }
}

/** Material：保持“哪里长按就在哪里弹出”的 Expressive 下拉。 */
@Composable
private fun MaterialBubbleMenu(
    message: ChatMessage,
    actions: List<MessageMenuAction>,
    show: Boolean,
    pressOffset: IntOffset,
    anchorRect: IntRect?,
    alignToEnd: Boolean,
    onDismiss: () -> Unit,
    onAction: (MessageMenuAction) -> Unit,
) {
    // M3E 的 Popup 会抢焦点导致 IME 收起；弹出菜单后把键盘重新拉起（与 Miuix 行为一致）。
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(show) {
        if (show) {
            withFrameNanos { }
            withFrameNanos { }
            keyboard?.show()
        }
    }
    OffsetAnchoredExpressiveMenu(
        expanded = show,
        onDismissRequest = onDismiss,
        anchorOffset = pressOffset,
        anchorRect = anchorRect,
        alignToEnd = alignToEnd,
    ) {
        actions.forEachIndexed { index, action ->
            SelectableDropdownMenuItem(
                text = { Text(action.label) },
                selected = false,
                leadingIcon = {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = null,
                        modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                    )
                },
                shapes = MenuDefaults.itemShape(
                    index = index,
                    count = actions.size,
                ),
                onClick = { onAction(action) },
            )
        }
    }
}

/**
 * Miuix：长按菜单交给根级 [com.material3tim.ui.component.miuix.glass.GlassMenuHost] 渲染。
 *
 * 锚点 = 气泡内 1dp 透明 Box（跟随手指长按点），由页面级宿主用 `GlassTransformPopup`
 * 从该点形状变换展开，预测性返回跟手收缩回手指点（几乎不覆盖气泡本身）。
 */
@Composable
private fun MiuixBubbleMenu(
    message: ChatMessage,
    actions: List<MessageMenuAction>,
    show: Boolean,
    anchor: GlassPopupAnchor,
    anchorLaidOut: Boolean,
    isMe: Boolean,
    onDismiss: () -> Unit,
    onAction: (MessageMenuAction) -> Unit,
) {
    val glassMenu = LocalGlassMenu.current
    // 页面采样只能在页面 CompositionLocal 作用域内读，这里读到后交给根级状态保存。
    val pageBackdrop = LocalPageBackdrop.current
    // 本气泡的菜单发出方 token：气泡被移出组合（如对方撤回）时关闭残留菜单。
    val menuOwner = remember { Any() }
    val entries = remember(message.id, actions) {
        actions.map { action ->
            GlassMenuEntry(
                label = action.label,
                icon = action.icon,
                isDanger = action == MessageMenuAction.DELETE,
                onClick = { onAction(action) },
            )
        }
    }
    DisposableEffect(menuOwner) {
        onDispose { glassMenu?.hideIfOwner(menuOwner) }
    }
    // 长按后 show 变 true：先等一帧，让 1dp 锚点 Box 移动到本次长按点并完成测量上报，
    // 再交给页面级宿主用 GlassTransformPopup 从手指点展开（预测性返回跟手收缩回手指点）。
    LaunchedEffect(show, anchorLaidOut) {
        if (!show || !anchorLaidOut) return@LaunchedEffect
        withFrameNanos { }
        glassMenu?.show(
            owner = menuOwner,
            anchor = anchor,
            entries = entries,
            backdrop = pageBackdrop,
            onDismiss = onDismiss,
            horizontalAlignment = if (isMe) Alignment.End else Alignment.Start,
        )
    }
}
