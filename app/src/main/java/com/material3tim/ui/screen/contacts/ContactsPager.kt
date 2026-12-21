package com.material3tim.ui.screen.contacts

import android.util.Log
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.material3tim.data.model.ContactItem
import com.material3tim.data.repository.ChatRepository
import com.material3tim.data.repository.ContactsPinStore
import com.material3tim.data.repository.LiveContacts
import com.material3tim.data.repository.LiveProfile
import com.material3tim.data.source.AppDataSources
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    val first = contact.name.trim().firstOrNull() ?: return '#'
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
 * 联系人右侧字母索引条：顶部 ❤️（特别关心 / 置顶区）+ 字母，支持点击与拖动定位，
 * 当前所在字母高亮。两套 UI 共用此交互逻辑，颜色与文字样式由调用方传入。
 *
 * @param active 当前高亮项；null 表示顶部 ❤️ 高亮（列表处在置顶区/顶部）
 * @param onSelect 选中项；null 表示顶部 ❤️
 */
@Composable
internal fun ContactsIndexBar(
    letters: List<Char>,
    active: Char?,
    activeColor: Color,
    inactiveColor: Color,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    heartIcon: @Composable (Color) -> Unit,
    onSelect: (Char?) -> Unit,
) {
    val entries = remember(letters) { listOf<Char?>(null) + letters }
    val itemHeight = 18.dp
    val currentOnSelect by rememberUpdatedState(onSelect)
    Column(
        modifier = modifier
            .pointerInput(entries) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    fun pick(y: Float) {
                        if (entries.isEmpty() || itemHeight.toPx() <= 0f) return
                        val index = (y / itemHeight.toPx()).toInt().coerceIn(0, entries.lastIndex)
                        currentOnSelect(entries[index])
                    }
                    pick(down.position.y)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        pick(change.position.y)
                        change.consume()
                    }
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        entries.forEach { entry ->
            val isActive = entry == active
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(itemHeight),
                contentAlignment = Alignment.Center,
            ) {
                if (entry == null) {
                    heartIcon(if (isActive) activeColor else inactiveColor)
                } else {
                    Text(
                        text = entry.toString(),
                        style = textStyle,
                        color = if (isActive) activeColor else inactiveColor,
                    )
                }
            }
        }
    }
}
