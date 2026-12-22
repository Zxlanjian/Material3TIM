package com.material3tim.ui.screen.contacts

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.sp
import com.material3tim.R
import com.material3tim.data.model.ContactItem
import com.material3tim.data.repository.ChatCustomizationStore
import com.material3tim.ui.component.ChatAvatar
import com.material3tim.ui.component.material.ExpressiveScaffold
import com.material3tim.ui.component.material.OffsetAnchoredExpressiveMenu
import com.material3tim.ui.component.material.SearchAppBar
import com.material3tim.ui.component.material.SearchTopBarOnly
import com.material3tim.ui.component.material.SearchBarInList
import com.material3tim.ui.component.material.SegmentedColumn
import com.material3tim.ui.component.material.SegmentedItem
import com.material3tim.ui.component.material.SegmentedListItem
import com.material3tim.ui.component.material.TonalCard
import com.material3tim.ui.component.material.trackPressPosition
import com.material3tim.ui.component.statustag.StatusTag
import com.material3tim.ui.navigation3.LocalNavigator
import com.material3tim.ui.navigation3.Route
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class ContactQuickEntry(
    val titleRes: Int,
    val icon: ImageVector,
    val route: Route,
)

private val materialQuickEntries = listOf(
    ContactQuickEntry(R.string.contacts_new_friends, Icons.Filled.PersonAdd, Route.NewFriends),
    ContactQuickEntry(R.string.contacts_group_chats, Icons.Filled.Groups, Route.GroupChats),
    ContactQuickEntry(R.string.contacts_tags, Icons.AutoMirrored.Filled.Label, Route.Tags),
    ContactQuickEntry(R.string.contacts_official, Icons.Filled.Campaign, Route.OfficialAccounts),
)

/** 联系人页顶部「特殊」分区：频道 / 群助手。 */
private val materialSpecialEntries = listOf(
    ContactQuickEntry(R.string.profile_channels, Icons.Filled.Forum, Route.Channels),
    ContactQuickEntry(R.string.group_assistant_title, Icons.Filled.Groups, Route.GroupAssistant),
)

/** 联系人页右上角加号菜单：创建群聊 / 加好友群 / 扫一扫（与消息页加号一致）。 */
private enum class ContactsPlusMenu(val labelRes: Int, val icon: ImageVector, val route: Route) {
    CreateGroup(R.string.home_plus_create_group, Icons.Filled.GroupAdd, Route.CreateGroup),
    AddFriendGroup(R.string.home_plus_add_friend, Icons.Filled.PersonAdd, Route.AddFriend),
    Scan(R.string.home_plus_scan, Icons.Filled.QrCodeScanner, Route.ScanQr),
}

/**
 * 联系人页 Material 3 Expressive 实现：
 * 快捷入口卡片 + 置顶特别关心 + 字母分组标题 + SegmentedListItem 联系人行 + 右侧字母索引条。
 */
@Composable
fun ContactsPagerMaterial(
    pinned: List<ContactItem>,
    groups: List<Pair<Char, List<ContactItem>>>,
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    onTogglePin: (ContactItem) -> Unit,
    bottomInnerPadding: Dp,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val listState = rememberLazyListState()
    val searchListState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val pinnedIds = remember(pinned) { pinned.map { it.id }.toSet() }
    val chatCustom by ChatCustomizationStore.state.collectAsState()
    // 「消息页搜索跟随卡片滑动」开关同步控制联系人页：开启时搜索栏作为列表首项跟随滚动。
    val followListSearch = chatCustom.homeSearchFollowList

    val searchResults = if (searchText.isBlank()) {
        emptyList()
    } else {
        val all = pinned + groups.flatMap { (_, contacts) -> contacts }
        filterContacts(all, searchText)
    }

    // 列表槽位与 LazyColumn 实际 item 顺序一一对应，用于索引条定位与当前字母高亮。
    val slots = remember(pinned, groups, followListSearch) {
        buildList {
            // 搜索栏作为列表首项时整体下标后移 1（索引条定位与高亮按真实 item 下标计算）。
            if (followListSearch) add("contacts_search_bar")
            add("special_entries")
            add("quick_entries")
            if (pinned.isNotEmpty()) {
                add("pinned_header")
                pinned.forEach { add("pin:${it.id}") }
            }
            groups.forEach { (letter, contacts) ->
                add("letter_$letter")
                contacts.forEach { add("contact:${it.id}") }
            }
        }
    }
    val letterSlots = remember(slots) {
        slots.mapIndexedNotNull { index, key ->
            when {
                key == "pinned_header" -> index to null
                key.startsWith("letter_") -> index to key.removePrefix("letter_").first()
                else -> null
            }
        }
    }
    val activeEntry by remember(listState, letterSlots) {
        derivedStateOf {
            val first = listState.firstVisibleItemIndex
            letterSlots.lastOrNull { it.first <= first }?.second
        }
    }
    // 索引条拖动会高频回调：取消上一个滚动协程，拖动即时定位、点击平滑滚动，避免动画叠加。
    val indexScrollJob = remember { mutableStateOf<Job?>(null) }
    val onSelectIndex: (Char?, Boolean) -> Unit = { entry, animate ->
        val target = if (entry == null) {
            slots.indexOf("pinned_header").takeIf { it >= 0 } ?: 0
        } else {
            slots.indexOf("letter_$entry").takeIf { it >= 0 } ?: 0
        }
        indexScrollJob.value?.cancel()
        indexScrollJob.value = scope.launch {
            if (animate) listState.animateScrollToItem(target) else listState.scrollToItem(target)
        }
    }
    val indexLetters = remember(groups) { groups.map { it.first } }

    var plusMenuExpanded by remember { mutableStateOf(false) }
    var plusMenuAnchor by remember { mutableStateOf(IntOffset.Zero) }
    val showPinToast: (ContactItem) -> Unit = { contact ->
        val willPin = contact.id !in pinnedIds
        onTogglePin(contact)
        val msg = context.getString(
            if (willPin) R.string.contacts_pin_special else R.string.contacts_unpin_special,
        )
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    // 搜索内容：顶栏搜索栏与列表首项搜索栏共用（与消息页同款）。
    val contactsSearchContent: @Composable BoxScope.(Dp, () -> Unit) -> Unit = { bottomPadding, closeSearch ->
        if (searchResults.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 16.dp + bottomPadding + bottomInnerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.contacts_search_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                state = searchListState,
                modifier = Modifier
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = 16.dp + bottomPadding + bottomInnerPadding,
                ),
            ) {
                itemsIndexed(searchResults, key = { _, contact -> contact.id }) { index, contact ->
                    SegmentedItem(index = index, count = searchResults.size) {
                        ContactListRowMaterial(
                            contact = contact,
                            pinned = contact.id in pinnedIds,
                            onClick = {
                                closeSearch()
                                navigator.push(Route.ContactDetail(contact.id))
                            },
                            onLongClick = { showPinToast(contact) },
                        )
                    }
                }
            }
        }
    }

    // 右上角加号菜单（顶栏两种形态共用）。
    val contactsPlusActions: @Composable () -> Unit = {
        Box(modifier = Modifier.trackPressPosition { plusMenuAnchor = it.round() }) {
            IconButton(onClick = { plusMenuExpanded = true }) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.contacts_add_friend),
                )
            }
            OffsetAnchoredExpressiveMenu(
                expanded = plusMenuExpanded,
                onDismissRequest = { plusMenuExpanded = false },
                anchorOffset = plusMenuAnchor,
            ) {
                ContactsPlusMenu.entries.forEachIndexed { index, entry ->
                    DropdownMenuItem(
                        text = { Text(stringResource(entry.labelRes)) },
                        leadingIcon = {
                            Icon(
                                imageVector = entry.icon,
                                contentDescription = null,
                                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                            )
                        },
                        onClick = {
                            plusMenuExpanded = false
                            navigator.push(entry.route)
                        },
                    )
                }
            }
        }
    }

    ExpressiveScaffold(
        topBar = {
            if (followListSearch) {
                // 搜索栏移入列表首项后，顶栏只保留标题与加号菜单（与消息页同款）。
                SearchTopBarOnly(
                    title = { Text(stringResource(R.string.contacts)) },
                    actions = contactsPlusActions,
                )
            } else {
                SearchAppBar(
                    snackbarHostState = snackbarHostState,
                    title = { Text(stringResource(R.string.contacts)) },
                    searchText = searchText,
                    onSearchTextChange = onSearchTextChange,
                    onClearClick = { onSearchTextChange("") },
                    actions = contactsPlusActions,
                    scrollBehavior = scrollBehavior,
                    defaultContent = { _, _ -> },
                    alwaysCollapsedTopBar = true,
                    searchContent = contactsSearchContent,
                )
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = PaddingValues(
                    // 左右留白对称（索引条可见字母落在 24dp 留白内，不遮挡内容）。
                    start = IndexBarReservedEnd,
                    end = IndexBarReservedEnd,
                    top = 0.dp,
                    bottom = 16.dp + bottomInnerPadding,
                ),
            ) {
                if (followListSearch) {
                    // 搜索栏作为列表首项：跟随联系人卡片一起上下滑动，不再固定顶栏（与消息页同款）。
                    item(key = "contacts_search_bar") {
                        SearchBarInList(
                            searchText = searchText,
                            onSearchTextChange = onSearchTextChange,
                            onClearClick = { onSearchTextChange("") },
                            snackbarHostState = snackbarHostState,
                            defaultContent = { _, _ -> },
                            searchContent = contactsSearchContent,
                        )
                    }
                }
                item(key = "special_entries") {
                    ContactsSpecialSectionMaterial(onClick = { route -> navigator.push(route) })
                }
                item(key = "quick_entries") {
                    ContactsQuickEntriesMaterial(onClick = { route -> navigator.push(route) })
                }
                if (pinned.isNotEmpty()) {
                    item(key = "pinned_header") {
                        ContactsSectionHeaderMaterial(stringResource(R.string.contacts_special_care))
                    }
                    itemsIndexed(pinned, key = { _, contact -> "pin:${contact.id}" }) { index, contact ->
                        SegmentedItem(index = index, count = pinned.size) {
                            ContactListRowMaterial(
                                contact = contact,
                                pinned = true,
                                onClick = { navigator.push(Route.ContactDetail(contact.id)) },
                                onLongClick = { showPinToast(contact) },
                            )
                        }
                    }
                }
                groups.forEach { (letter, contacts) ->
                    item(key = "letter_$letter") {
                        ContactsLetterHeaderMaterial(letter)
                    }
                    itemsIndexed(contacts, key = { _, contact -> "contact:${contact.id}" }) { index, contact ->
                        SegmentedItem(index = index, count = contacts.size) {
                            ContactListRowMaterial(
                                contact = contact,
                                pinned = contact.id in pinnedIds,
                                onClick = { navigator.push(Route.ContactDetail(contact.id)) },
                                onLongClick = { showPinToast(contact) },
                            )
                        }
                    }
                }
            }
            ContactsIndexBar(
                letters = indexLetters,
                active = { activeEntry },
                activeColor = MaterialTheme.colorScheme.primary,
                inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant,
                textStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 2.dp),
                topIcon = { color, iconSize ->
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = stringResource(R.string.contacts_special_care),
                        tint = color,
                        modifier = Modifier.size(iconSize),
                    )
                },
                onSelect = onSelectIndex,
                bubbleContainerColor = MaterialTheme.colorScheme.primaryContainer,
                bubbleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                bubbleShape = CircleShape,
                bubbleElevation = 6.dp,
            )
        }
    }
}

@Composable
private fun ContactsQuickEntriesMaterial(onClick: (Route) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        materialQuickEntries.forEach { entry ->
            TonalCard(
                modifier = Modifier.weight(1f),
                onClick = { onClick(entry.route) },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = entry.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(entry.titleRes),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** 联系人页「特殊」分区：标题 + 频道 / 群助手 segmented 卡片。 */
@Composable
private fun ContactsSpecialSectionMaterial(onClick: (Route) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.contacts_special),
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 4.dp),
        )
        SegmentedColumn(
            content = materialSpecialEntries.map { entry ->
                {
                    SegmentedListItem(
                        onClick = { onClick(entry.route) },
                        leadingContent = {
                            Icon(
                                imageVector = entry.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        headlineContent = { Text(stringResource(entry.titleRes)) },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                            )
                        },
                    )
                }
            },
        )
    }
}

/** 联系人页「特别关心」置顶分区标题。 */
@Composable
private fun ContactsSectionHeaderMaterial(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmallEmphasized,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 4.dp),
    )
}

/** 联系人页字母分组头（@ 成员 Sheet 复用同一视觉）。 */
@Composable
internal fun ContactsLetterHeaderMaterial(letter: Char) {
    Text(
        text = letter.toString(),
        style = MaterialTheme.typography.titleSmallEmphasized,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 4.dp),
    )
}

/** 单条联系人行：44dp 头像 + 昵称 + 签名 + 特别关心/ VIP 标签。长按切换置顶特别关心。 */
@Composable
internal fun ContactListRowMaterial(
    contact: ContactItem,
    pinned: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val supporting: (@Composable () -> Unit)? = if (contact.signature.isNotBlank()) {
        {
            Text(
                text = contact.signature,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        null
    }
    val trailing: (@Composable () -> Unit)? = if (pinned || contact.isVip) {
        {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (pinned) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = stringResource(R.string.contacts_special_care),
                        tint = colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                if (contact.isVip) {
                    if (pinned) Spacer(Modifier.size(6.dp))
                    StatusTag(
                        label = stringResource(R.string.contacts_vip),
                        backgroundColor = colorScheme.tertiaryContainer,
                        contentColor = colorScheme.onTertiaryContainer,
                    )
                }
            }
        }
    } else {
        null
    }

    SegmentedListItem(
        onClick = onClick,
        onLongClick = onLongClick,
        leadingContent = {
            ChatAvatar(
                name = contact.name,
                seed = contact.avatarSeed,
                size = 44.dp,
                isOnline = contact.isOnline,
                avatarPath = contact.avatarPath,
            )
        },
        headlineContent = {
            Text(
                text = contact.name,
                modifier = Modifier,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = supporting,
        trailingContent = trailing,
    )
}
