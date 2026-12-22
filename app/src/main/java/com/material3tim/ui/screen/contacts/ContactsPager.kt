package com.material3tim.ui.screen.contacts

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.material3tim.data.model.ContactItem
import com.material3tim.data.repository.ChatRepository
import com.material3tim.data.repository.ContactsPinStore
import com.material3tim.data.repository.LiveContacts
import com.material3tim.data.repository.LiveProfile
import com.material3tim.data.source.AppDataSources
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import com.material3tim.ui.LocalUiMode
import com.material3tim.ui.UiMode
import com.material3tim.ui.component.SearchStatus
import com.material3tim.ui.navigation3.Navigator

private const val TAG = "Material3Tim"

/**
 * 联系人页入口：按 [LocalUiMode] 分发到 Material / Miuix 两套列表形式。
 * 搜索状态提升到这里，切换页面时自动收起 Miuix 搜索浮层。
 */
@Composable
fun ContactsPager(
    @Suppress("UNUSED_PARAMETER") navigator: Navigator,
    bottomInnerPadding: Dp,
    isCurrentPage: Boolean = true,
) {
    val liveSource = AppDataSources.contactSource
    var allContacts by remember { mutableStateOf(if (liveSource != null) emptyList() else ChatRepository.sampleContacts) }

    // 宿主里异步拉取真实好友列表，并订阅后续刷新。
    LaunchedEffect(liveSource) {
        if (liveSource == null) return@LaunchedEffect
        withContext(Dispatchers.IO) { LiveContacts.refresh() }
        LiveContacts.flow.collect { contacts ->
            if (contacts != null) {
                allContacts = contacts
            }
        }
    }

    // 置顶特别关心：本地持久化，按账号 uin 隔离；账号切换后重新加载。
    val pins by ContactsPinStore.pins.collectAsState()
    LaunchedEffect(Unit) { ContactsPinStore.reload() }
    LaunchedEffect(Unit) {
        LiveProfile.flow.collect { ContactsPinStore.reload() }
    }
    val pinnedContacts = remember(allContacts, pins) {
        allContacts.filter { it.id in pins }
    }
    val groupedContacts = remember(allContacts, pins) {
        groupContacts(allContacts.filterNot { it.id in pins })
    }
    val onTogglePin: (ContactItem) -> Unit = { contact ->
        val nowPinned = ContactsPinStore.toggle(contact.id)
        Log.i(TAG, "contacts: pin ${contact.id}=$nowPinned")
    }

    var materialSearchText by remember { mutableStateOf("") }
    var miuixSearchStatus by remember { mutableStateOf(SearchStatus(label = "")) }

    LaunchedEffect(isCurrentPage) {
        if (!isCurrentPage) {
            if (!miuixSearchStatus.isCollapsed()) {
                miuixSearchStatus = miuixSearchStatus.copy(
                    searchText = "",
                    current = SearchStatus.Status.COLLAPSED,
                )
            }
            materialSearchText = ""
        }
    }

    when (LocalUiMode.current) {
        UiMode.Miuix -> ContactsPagerMiuix(
            allContacts = allContacts,
            pinned = pinnedContacts,
            groups = groupedContacts,
            searchStatus = miuixSearchStatus,
            onSearchStatusChange = { status ->
                miuixSearchStatus = status
                materialSearchText = status.searchText
            },
            onTogglePin = onTogglePin,
            bottomInnerPadding = bottomInnerPadding,
        )

        UiMode.Material -> ContactsPagerMaterial(
            pinned = pinnedContacts,
            groups = groupedContacts,
            searchText = materialSearchText,
            onSearchTextChange = { materialSearchText = it },
            onTogglePin = onTogglePin,
            bottomInnerPadding = bottomInnerPadding,
        )
    }
}

/** 按名称 / 个性签名过滤联系人（大小写不敏感）。 */
internal fun filterContacts(contacts: List<ContactItem>, query: String): List<ContactItem> {
    if (query.isBlank()) return contacts
    return contacts.filter { contact ->
        contact.name.contains(query, ignoreCase = true) ||
            contact.signature.contains(query, ignoreCase = true)
    }
}

/** 按字母分组：A-Z 优先，其它归到 #。 */
internal fun groupContacts(contacts: List<ContactItem>): List<Pair<Char, List<ContactItem>>> =
    contacts
        .groupBy { contactLetter(it) }
        .toSortedMap(compareBy { if (it in 'A'..'Z') it else 'Z' + 1 })
        .map { (letter, list) -> letter to list.sortedBy { it.name } }

/**
 * 联系人首字母：优先用数据里的 letter；为 '#' 时对中文名用 GBK 区位表取拼音首字母，
 * 这样真实好友（TIM 只给了 #）也能按拼音正确分组到字母索引。
 */
internal fun contactLetter(contact: ContactItem): Char {
    val given = contact.letter
    if (given in 'A'..'Z') return given
    return nameLetter(contact.name)
}

/**
 * 名称首字母：英文字母直接取大写，中文按 GBK 拼音区段表取首字母，其它归 #。
 * 联系人页与群成员页共用，保证两处索引条分组一致。
 */
internal fun nameLetter(name: String): Char {
    val first = name.trim().firstOrNull() ?: return '#'
    if (first in 'A'..'Z') return first
    if (first in 'a'..'z') return first.uppercaseChar()
    val code = gbkCode(first) ?: return '#'
    var result = '#'
    for ((bound, letter) in pinyinBoundaries) {
        if (code >= bound) result = letter else break
    }
    return result
}

private fun gbkCode(ch: Char): Int? = runCatching {
    val bytes = ch.toString().toByteArray(charset("GBK"))
    if (bytes.size == 2) {
        ((bytes[0].toInt() and 0xFF) shl 8) or (bytes[1].toInt() and 0xFF)
    } else {
        null
    }
}.getOrNull()

/** GBK 一二级汉字按拼音排序的区段起始字 → 拼音首字母（经典 23 段表）。 */
private val pinyinBoundaries: List<Pair<Int, Char>> by lazy {
    listOf(
        "啊" to 'A', "芭" to 'B', "擦" to 'C', "搭" to 'D', "蛾" to 'E', "发" to 'F',
        "噶" to 'G', "哈" to 'H', "击" to 'J', "喀" to 'K', "垃" to 'L', "妈" to 'M',
        "拿" to 'N', "哦" to 'O', "啪" to 'P', "期" to 'Q', "然" to 'R', "撒" to 'S',
        "塌" to 'T', "挖" to 'W', "昔" to 'X', "压" to 'Y', "匝" to 'Z',
    ).mapNotNull { (str, letter) -> gbkCode(str[0])?.let { it to letter } }
        .sortedBy { it.first }
}

/**
 * 索引条占用宽度：列表内容左右两侧各留这么多，保证左右留白对称且不遮住索引条。
 *
 * 内容卡片右缘距屏幕右缘 24dp，索引条本体宽 20dp + 2dp 右边距，字母/顶部图标居中
 * （中心距屏幕右缘 12dp，正好落在卡片与屏幕边缘空隙的中点），13dp 图标最左到右缘 18.5dp，
 * 24dp 留白刚好容纳可见内容；索引条触摸区宽 20dp，不占布局。
 */
internal val IndexBarReservedEnd = 24.dp

private val IndexBarWidth = 20.dp
private val IndexBarItemHeight = 14.dp
private val IndexBarTopIconSize = 13.dp
private val IndexBarBubbleSize = 48.dp
private val IndexBarBubbleIconSize = 24.dp
private val IndexBarBubbleGap = 4.dp

/**
 * 右侧字母索引条：顶部特殊图标（联系人页 ♡ 特别关心 / 群成员页 群主管理员）+ 字母，
 * 支持点击与拖动定位。两套 UI 与两个页面共用此交互逻辑，颜色与文字样式由调用方传入。
 *
 * @param active 返回列表当前所在项；null 表示顶部特殊项。以 lambda 传入，使列表滚动跨字母时
 *   只重组索引条自身，不带着整页重组。
 * @param onSelect 选中项；null 表示顶部特殊项。animate=true 为点击触发的平滑滚动，
 *   false 为拖动中的即时定位（由调用方取消上一个滚动协程）。
 * @param topIcon 顶部特殊项图标（颜色、尺寸）
 * @param bubbleContainerColor 按住时大号提示气泡底色
 * @param bubbleContentColor 提示气泡内容色
 */
@Composable
internal fun ContactsIndexBar(
    letters: List<Char>,
    active: () -> Char?,
    activeColor: Color,
    inactiveColor: Color,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    topIcon: @Composable (Color, Dp) -> Unit,
    onSelect: (entry: Char?, animate: Boolean) -> Unit,
    bubbleContainerColor: Color,
    bubbleContentColor: Color,
    bubbleShape: Shape = CircleShape,
    bubbleElevation: Dp = 4.dp,
) {
    val entries = remember(letters) { listOf<Char?>(null) + letters }
    val currentOnSelect by rememberUpdatedState(onSelect)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val itemHeightPx = with(density) { IndexBarItemHeight.toPx() }
    // 气泡中心相对索引条中心的横向偏移（负值 = 向左弹出，右侧留出 IndexBarBubbleGap）。
    val bubbleCenterOffsetXPx = with(density) {
        -(IndexBarWidth / 2 + IndexBarBubbleGap + IndexBarBubbleSize / 2).toPx()
    }
    var barHeightPx by remember { mutableIntStateOf(0) }
    // 每次松手递增；用于丢弃上一次松手排队的延迟清空，避免快速连按时提前清掉气泡内容。
    val gestureToken = remember { intArrayOf(0) }
    val bubbleTextStyle = remember(textStyle) {
        textStyle.copy(fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
    }
    // 只在索引条作用域内读取列表高亮状态，避免滚动时整页重组。
    val activeEntry = active()
    // 按下 / 拖动的项下标（0=顶部特殊项）；-1 表示未按下。只在下标变化时写 state。
    var pressedIndex by remember { mutableIntStateOf(-1) }
    // 气泡最后显示的项，松手后保留到淡出结束再清空（避免淡出瞬间内容变空）。
    var bubbleIndex by remember { mutableIntStateOf(-1) }

    Box(
        modifier = modifier
            .width(IndexBarWidth)
            // 按条目数 wrap content 高度（不铺满列表），由调用方 align(CenterEnd) 在右侧留白内垂直居中。
            .height(IndexBarItemHeight * entries.size)
            .onSizeChanged { barHeightPx = it.height }
            .pointerInput(entries) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val count = entries.size
                    var lastIndex = -1
                    // 位置映射用布局后的实际高度 / 条目数，不依赖 dp→px 换算；仅字母变化时才回调。
                    fun pick(y: Float, animate: Boolean) {
                        val h = size.height.toFloat() / count
                        if (h <= 0f) return
                        val index = (y / h).toInt().coerceIn(0, count - 1)
                        if (index != lastIndex) {
                            lastIndex = index
                            currentOnSelect(entries[index], animate)
                        }
                        if (pressedIndex != index) {
                            pressedIndex = index
                            bubbleIndex = index
                        }
                    }
                    try {
                        pick(down.position.y, animate = true)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            pick(change.position.y, animate = false)
                            change.consume()
                        }
                    } finally {
                        pressedIndex = -1
                        val token = ++gestureToken[0]
                        scope.launch {
                            // 延迟略长于退出动画（180ms），保证淡出期间气泡内容不被清空。
                            delay(260)
                            if (gestureToken[0] == token && pressedIndex < 0) bubbleIndex = -1
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            entries.forEachIndexed { index, entry ->
                val pressing = pressedIndex >= 0
                val isActive = if (pressing) index == pressedIndex else entry == activeEntry
                val dimmed = pressing && !isActive
                Box(
                    modifier = Modifier
                        .width(IndexBarWidth)
                        .height(IndexBarItemHeight)
                        .alpha(if (dimmed) 0.3f else 1f),
                    contentAlignment = Alignment.Center,
                ) {
                    val tint = if (isActive) activeColor else inactiveColor
                    if (entry == null) {
                        topIcon(tint, IndexBarTopIconSize)
                    } else {
                        Text(
                            text = entry.toString(),
                            style = textStyle,
                            color = tint,
                        )
                    }
                }
            }
        }
        // 大号字母提示气泡：贴在索引条左侧并跟随当前项纵向位置，松手后淡出缩回。
        // 自定义 layout 用无约束测量气泡并以 0 尺寸上报：外层索引条只有 IndexBarWidth 宽，
        // 若让 AnimatedVisibility 在父约束内测量，requiredSize 的 48dp 气泡会被压成窄条并裁切。
        // 0 尺寸子项由 Box 的 contentAlignment=Center 定位在索引条中心，placement 以该中心为原点。
        AnimatedVisibility(
            visible = pressedIndex >= 0,
            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.72f, animationSpec = tween(140)),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.86f, animationSpec = tween(180)),
            modifier = Modifier.layout { measurable, _ ->
                val placeable = measurable.measure(Constraints())
                val totalHeight = if (barHeightPx > 0) {
                    barHeightPx.toFloat()
                } else {
                    entries.size * itemHeightPx
                }
                val index = bubbleIndex.coerceAtLeast(0)
                layout(0, 0) {
                    if (placeable.width > 0 && placeable.height > 0) {
                        val centerY = (index + 0.5f) * (totalHeight / entries.size)
                        placeable.place(
                            x = (bubbleCenterOffsetXPx - placeable.width / 2f).roundToInt(),
                            y = (centerY - totalHeight / 2f - placeable.height / 2f).roundToInt(),
                        )
                    }
                }
            },
        ) {
            Box(
                modifier = Modifier
                    .requiredSize(IndexBarBubbleSize)
                    .shadow(bubbleElevation, bubbleShape)
                    .background(bubbleContainerColor, bubbleShape),
                contentAlignment = Alignment.Center,
            ) {
                val bubbleEntry = entries.getOrNull(bubbleIndex)
                if (bubbleEntry == null) {
                    topIcon(bubbleContentColor, IndexBarBubbleIconSize)
                } else {
                    Text(
                        text = bubbleEntry.toString(),
                        style = bubbleTextStyle,
                        color = bubbleContentColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
