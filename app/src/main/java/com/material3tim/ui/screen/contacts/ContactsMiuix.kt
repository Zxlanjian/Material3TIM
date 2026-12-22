package com.material3tim.ui.screen.contacts

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.material3tim.R
import com.material3tim.data.model.ContactItem
import com.material3tim.data.repository.ChatCustomizationStore
import com.material3tim.ui.component.ChatAvatar
import com.material3tim.ui.component.SearchStatus
import com.material3tim.ui.component.miuix.SearchBarFake
import com.material3tim.ui.component.miuix.SearchBox
import com.material3tim.ui.component.miuix.SearchPager
import com.material3tim.ui.component.miuix.glass.LocalPageBackdrop
import com.material3tim.ui.component.miuix.glass.rememberPageBackdrop
import com.material3tim.ui.component.miuix.hyper.CardItem
import com.material3tim.ui.component.miuix.hyper.HyperTopAppBar
import com.material3tim.ui.component.miuix.hyper.HyperTopBarDropdownMenu
import com.material3tim.ui.component.miuix.hyper.HyperTopBarIconButton
import com.material3tim.ui.component.miuix.hyper.HyperTopBarMenuEntry
import com.material3tim.ui.component.miuix.hyper.groupedCardItems
import com.material3tim.ui.component.statustag.StatusTag
import com.material3tim.ui.navigation3.LocalNavigator
import com.material3tim.ui.navigation3.Route
import com.material3tim.ui.theme.LocalEnableBlur
import com.material3tim.ui.theme.LocalTopAppBarStyle
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.AddCircle
import top.yukonga.miuix.kmp.icon.symbol.Community
import top.yukonga.miuix.kmp.icon.symbol.Contacts
import top.yukonga.miuix.kmp.icon.symbol.Favorites as MiuixFavorites
import top.yukonga.miuix.kmp.icon.symbol.Pin
import top.yukonga.miuix.kmp.icon.symbol.Promotions
import top.yukonga.miuix.kmp.icon.symbol.Scan
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.menu.OverlayIconDropdownMenu
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private data class ContactQuickEntryMiuix(
    val titleRes: Int,
    val icon: ImageVector,
    val route: Route,
)

/** 联系人页右上角加号菜单（与消息页加号一致）：创建群聊 / 加好友群 / 扫一扫。 */
private data class ContactsPlusEntryMiuix(
    val labelRes: Int,
    val icon: ImageVector,
    val route: Route,
)

@Composable
private fun rememberMiuixQuickEntries(): List<ContactQuickEntryMiuix> = listOf(
    ContactQuickEntryMiuix(R.string.contacts_new_friends, MiuixIcons.Symbol.Contacts.toImageVector(), Route.NewFriends),
    ContactQuickEntryMiuix(R.string.contacts_group_chats, MiuixIcons.Symbol.Community.toImageVector(), Route.GroupChats),
    ContactQuickEntryMiuix(R.string.contacts_tags, MiuixIcons.Symbol.Pin.toImageVector(), Route.Tags),
    ContactQuickEntryMiuix(R.string.contacts_official, MiuixIcons.Symbol.Promotions.toImageVector(), Route.OfficialAccounts),
)

/**
 * 联系人页 Miuix 实现：快捷入口卡片 + 置顶特别关心 + 字母分组 + Card 联系人行 + 右侧字母索引条，
 * 与 KernelSU 超级用户列表的 Miuix 形式保持一致。
 */
@Composable
fun ContactsPagerMiuix(
    allContacts: List<ContactItem>,
    pinned: List<ContactItem>,
    groups: List<Pair<Char, List<ContactItem>>>,
    searchStatus: SearchStatus,
    onSearchStatusChange: (SearchStatus) -> Unit,
    onTogglePin: (ContactItem) -> Unit,
    bottomInnerPadding: Dp,
) {
    val enableBlur = LocalEnableBlur.current
    val density = LocalDensity.current
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val pinnedIds = remember(pinned) { pinned.map { it.id }.toSet() }

    val scrollBehavior = MiuixScrollBehavior()
    // 首页顶栏固定收起：搜索栏顶部 padding 固定为收起态值，不再随滑动变化。
    val dynamicTopPadding = 12.dp

    // Phase 2b：页面级 Glass 采样 backdrop；关闭模糊/无 runtime shader 时 null → 纯色回退。
    val backdrop = rememberPageBackdrop(enableBlur)
    val lazyListState = rememberLazyListState()
    val chatCustom by ChatCustomizationStore.state.collectAsState()
    // 「消息页搜索跟随卡片滑动」开关同步控制联系人页：开启时搜索栏作为列表首项跟随滚动。
    val followListSearch = chatCustom.homeSearchFollowList

    // 右上角加号菜单：Glass 风格走 morph 菜单，Original 风格走普通 miuix 下拉菜单。
    var plusMenuExpanded by remember { mutableStateOf(false) }
    val plusMenuAnchor = rememberGlassPopupAnchor()
    val plusMenuGlassMode = LocalTopAppBarStyle.current == 1 &&
        backdrop != null && isRuntimeShaderSupported()
    val plusEntries = listOf(
        ContactsPlusEntryMiuix(
            R.string.home_plus_create_group,
            MiuixIcons.Symbol.Community.toImageVector(),
            Route.CreateGroup,
        ),
        ContactsPlusEntryMiuix(
            R.string.home_plus_add_friend,
            MiuixIcons.Symbol.AddCircle.toImageVector(),
            Route.AddFriend,
        ),
        ContactsPlusEntryMiuix(
            R.string.home_plus_scan,
            MiuixIcons.Symbol.Scan.toImageVector(),
            Route.ScanQr,
        ),
    )
    val plusMenuEntries = plusEntries.map { entry ->
        HyperTopBarMenuEntry(
            label = stringResource(entry.labelRes),
            icon = entry.icon,
            onClick = { navigator.push(entry.route) },
        )
    }
    val plusOverlayEntries = listOf(
        DropdownEntry(
            items = plusEntries.map { entry ->
                DropdownItem(
                    text = stringResource(entry.labelRes),
                    icon = { modifier ->
                        Icon(
                            imageVector = entry.icon,
                            contentDescription = null,
                            tint = colorScheme.onSurface,
                            modifier = modifier.size(22.dp),
                        )
                    },
                    onClick = { navigator.push(entry.route) },
                )
            },
        ),
    )

    // 列表槽位与 LazyColumn 实际 item 顺序一一对应，用于索引条定位与当前字母高亮。
    val slots = remember(pinned, groups, followListSearch) {
        buildList {
            // 搜索栏作为列表首项时整体下标后移 1（索引条定位与高亮按真实 item 下标计算）。
            if (followListSearch) add("contacts_search_bar")
            add("special_header")
            add("special_card_0")
            add("special_card_1")
            add("quick_entries")
            if (pinned.isNotEmpty()) {
                add("pinned_header")
                pinned.forEach { add("pin:${it.id}") }
            }
            groups.forEach { (letter, contacts) ->
                add("letter_$letter")
                contacts.forEach { add("contact:${it.id}") }
            }
            add("bottom_spacer")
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
    val activeEntry by remember(lazyListState, letterSlots) {
        derivedStateOf {
            val first = lazyListState.firstVisibleItemIndex
            letterSlots.lastOrNull { it.first <= first }?.second
        }
    }
    // 索引条拖动会高频回调：取消上一个滚动协程，拖动即时定位、点击平滑滚动，避免动画叠加。
    val indexScrollJob = remember { mutableStateOf<Job?>(null) }
    // 索引条滚动不经过 nestedScroll，按列表实际位置同步顶栏状态（可展开时驱动 collapsedFraction
    // 渐进模糊，固定小顶栏时驱动 contentOffset 标题显隐）；拖回顶部时复原。
    val syncTopBarScrollState: () -> Unit = {
        val scrolled = lazyListState.firstVisibleItemIndex > 0 || lazyListState.firstVisibleItemScrollOffset > 0
        val state = scrollBehavior.state
        state.contentOffset = if (scrolled) minOf(state.contentOffset, -1f) else 0f
        state.heightOffset = if (scrolled && state.heightOffsetLimit != 0f) state.heightOffsetLimit else 0f
    }
    val onSelectIndex: (Char?, Boolean) -> Unit = { entry, animate ->
        val target = if (entry == null) {
            slots.indexOf("pinned_header").takeIf { it >= 0 } ?: 0
        } else {
            slots.indexOf("letter_$entry").takeIf { it >= 0 } ?: 0
        }
        indexScrollJob.value?.cancel()
        indexScrollJob.value = scope.launch {
            if (animate) lazyListState.animateScrollToItem(target) else lazyListState.scrollToItem(target)
            syncTopBarScrollState()
        }
    }
    val indexLetters = remember(groups) { groups.map { it.first } }
    val showPinToast: (ContactItem) -> Unit = { contact ->
        val willPin = contact.id !in pinnedIds
        onTogglePin(contact)
        val msg = context.getString(
            if (willPin) R.string.contacts_pin_special else R.string.contacts_unpin_special,
        )
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    CompositionLocalProvider(LocalPageBackdrop provides backdrop) {
    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            HyperTopAppBar(
                title = stringResource(R.string.contacts),
                scrollBehavior = scrollBehavior,
                expandable = false,
                backdrop = backdrop,
                // 显式跟随列表：索引条拖动走 scrollToItem 不经 nestedScroll，仅靠 scrollBehavior 会误判为未滚动而隐藏毛玻璃。
                isContentScrolled = lazyListState.canScrollBackward,
                actions = {
                    if (plusMenuGlassMode) {
                        HyperTopBarIconButton(
                            onClick = { plusMenuExpanded = true },
                            contentDescription = stringResource(R.string.contacts_add_friend),
                            icon = MiuixIcons.Symbol.Add.toImageVector(),
                            anchor = plusMenuAnchor,
                        )
                    } else {
                        OverlayIconDropdownMenu(
                            entries = plusOverlayEntries,
                        ) {
                            Icon(
                                imageVector = MiuixIcons.Symbol.Add.toImageVector(),
                                contentDescription = stringResource(R.string.contacts_add_friend),
                                tint = colorScheme.onSurface,
                            )
                        }
                    }
                },
                bottomContent = {
                    // 搜索栏跟随列表时，顶栏不再固定显示搜索栏（与消息页同款）。
                    if (!followListSearch) {
                            Box(
                                modifier = Modifier
                                    .alpha(if (searchStatus.isCollapsed()) 1f else 0f)
                                    .onGloballyPositioned { coordinates ->
                                        with(density) {
                                            val newOffsetY = coordinates.positionInWindow().y.toDp()
                                            if (searchStatus.offsetY != newOffsetY) {
                                                onSearchStatusChange(searchStatus.copy(offsetY = newOffsetY))
                                            }
                                        }
                                    }
                                    .then(
                                        if (searchStatus.isCollapsed()) {
                                            Modifier.pointerInput(Unit) {
                                                detectTapGestures {
                                                    onSearchStatusChange(
                                                        searchStatus.copy(current = SearchStatus.Status.EXPANDING)
                                                    )
                                                }
                                            }
                                        } else {
                                            Modifier
                                        },
                                    ),
                            ) {
                                SearchBarFake(
                                    label = stringResource(R.string.contacts_search_hint),
                                    searchBarTopPadding = dynamicTopPadding,
                                )
                            }
                    }
                },
            )
        },
        popupHost = {
            val searchResults = filterContacts(pinned + allContacts.filterNot { it.id in pinnedIds }, searchStatus.searchText)
            searchStatus.SearchPager(
                onSearchStatusChange = onSearchStatusChange,
                defaultResult = {},
                searchBarTopPadding = dynamicTopPadding,
            ) {
                val imeBottomPadding = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .overScrollVertical(),
                ) {
                    item {
                        Spacer(Modifier.height(6.dp))
                    }
                    if (searchResults.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.contacts_search_empty),
                                    color = colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }
                    items(searchResults, key = { it.id }, contentType = { "contact" }) { contact ->
                        ContactCardMiuix(
                            contact = contact,
                            pinned = contact.id in pinnedIds,
                            onClick = {
                                onSearchStatusChange(
                                    searchStatus.copy(
                                        searchText = "",
                                        current = SearchStatus.Status.COLLAPSING,
                                    )
                                )
                                navigator.push(Route.ContactDetail(contact.id))
                            },
                            onLongClick = { showPinToast(contact) },
                        )
                    }
                    item {
                        Spacer(Modifier.height(maxOf(bottomInnerPadding, imeBottomPadding)))
                    }
                }
            }
        },
        contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        searchStatus.SearchBox {
            Box {
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .scrollEndHaptic()
                        .overScrollVertical()
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        // 采样层要早于 inset/padding：不透明底 + 列表内容（不含玻璃顶栏自身）。
                        .then(
                            if (backdrop != null) {
                                Modifier
                                    .layerBackdrop(backdrop)
                                    .background(colorScheme.surface)
                            } else {
                                Modifier
                            },
                        ),
                    contentPadding = PaddingValues(
                        top = innerPadding.calculateTopPadding() + 6.dp,
                        // groupedCardItems / 快捷入口 / 列表首项搜索栏自带 12dp 左右外边距，
                        // 这里两侧各补到 IndexBarReservedEnd，保证左右总留白相等且索引条不挡内容。
                        start = innerPadding.calculateStartPadding(layoutDirection) + IndexBarReservedEnd - 12.dp,
                        end = innerPadding.calculateEndPadding(layoutDirection) + IndexBarReservedEnd - 12.dp,
                    ),
                    overscrollEffect = null,
                ) {
                    if (followListSearch) {
                        // 搜索栏作为列表首项：跟随联系人卡片一起上下滑动，不再固定顶栏（与消息页同款）。
                        item(key = "contacts_search_bar") {
                            // 记录胶囊当前窗口位置：点击展开搜索浮层时从该位置起展开（与顶栏搜索栏 offsetY 同语义）。
                            val barOffsetY = remember { mutableStateOf(0.dp) }
                            val latestSearchStatus by rememberUpdatedState(searchStatus)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coordinates ->
                                        val newOffsetY = with(density) {
                                            coordinates.positionInWindow().y.toDp()
                                        }
                                        if (barOffsetY.value != newOffsetY) barOffsetY.value = newOffsetY
                                    }
                                    .pointerInput(Unit) {
                                        detectTapGestures {
                                            onSearchStatusChange(
                                                latestSearchStatus.copy(
                                                    current = SearchStatus.Status.EXPANDING,
                                                    offsetY = barOffsetY.value,
                                                )
                                            )
                                        }
                                    },
                            ) {
                                SearchBarFake(
                                    label = stringResource(R.string.contacts_search_hint),
                                    searchBarTopPadding = 4.dp,
                                )
                            }
                        }
                    }
                    item(key = "special_header") {
                        Text(
                            text = stringResource(R.string.contacts_special),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(start = 20.dp, top = 10.dp, bottom = 6.dp),
                        )
                    }
                    groupedCardItems(
                        keyPrefix = "contacts_special",
                        outerTopPadding = 0.dp,
                        outerBottomPadding = 6.dp,
                        items = listOf(
                            CardItem("channels") {
                                ArrowPreference(
                                    title = stringResource(R.string.profile_channels),
                                    startAction = {
                                        Icon(
                                            imageVector = MiuixIcons.Symbol.Promotions.toImageVector(),
                                            contentDescription = null,
                                            modifier = Modifier.padding(end = 6.dp),
                                            tint = colorScheme.primary,
                                        )
                                    },
                                    onClick = { navigator.push(Route.Channels) },
                                )
                            },
                            CardItem("group_assistant") {
                                ArrowPreference(
                                    title = stringResource(R.string.group_assistant_title),
                                    startAction = {
                                        Icon(
                                            imageVector = MiuixIcons.Symbol.Community.toImageVector(),
                                            contentDescription = null,
                                            modifier = Modifier.padding(end = 6.dp),
                                            tint = colorScheme.primary,
                                        )
                                    },
                                    onClick = { navigator.push(Route.GroupAssistant) },
                                )
                            },
                        ),
                    )
                    item(key = "quick_entries") {
                        ContactsQuickEntriesMiuix(onClick = { route -> navigator.push(route) })
                    }
                    if (pinned.isNotEmpty()) {
                        item(key = "pinned_header") {
                            Text(
                                text = stringResource(R.string.contacts_special_care),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(start = 20.dp, top = 10.dp, bottom = 6.dp),
                            )
                        }
                        groupedCardItems(
                            keyPrefix = "contacts_pinned",
                            outerTopPadding = 0.dp,
                            outerBottomPadding = 6.dp,
                            items = pinned.map { contact ->
                                CardItem(contact.id) {
                                    ContactRowItemMiuix(
                                        contact = contact,
                                        pinned = true,
                                        onClick = { navigator.push(Route.ContactDetail(contact.id)) },
                                        onLongClick = { showPinToast(contact) },
                                    )
                                }
                            },
                        )
                    }
                    groups.forEach { (letter, contacts) ->
                        item(key = "letter_$letter") {
                            ContactsLetterHeaderMiuix(letter)
                        }
                        // HyperOS4 分组卡片：同一字母分组内的联系人合并为 squircle 分段卡片。
                        groupedCardItems(
                            keyPrefix = "contacts_$letter",
                            outerTopPadding = 0.dp,
                            outerBottomPadding = 6.dp,
                            items = contacts.map { contact ->
                                CardItem(contact.id) {
                                    ContactRowItemMiuix(
                                        contact = contact,
                                        pinned = contact.id in pinnedIds,
                                        onClick = { navigator.push(Route.ContactDetail(contact.id)) },
                                        onLongClick = { showPinToast(contact) },
                                    )
                                }
                            },
                        )
                    }
                    item {
                        Spacer(Modifier.height(bottomInnerPadding + 6.dp))
                    }
                }
                ContactsIndexBar(
                    letters = indexLetters,
                    active = { activeEntry },
                    activeColor = colorScheme.primary,
                    inactiveColor = colorScheme.onSurfaceVariantSummary,
                    textStyle = TextStyle(fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Medium),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 2.dp),
                    topIcon = { color, iconSize ->
                        Icon(
                            imageVector = MiuixIcons.Symbol.MiuixFavorites.toImageVector(),
                            contentDescription = stringResource(R.string.contacts_special_care),
                            tint = color,
                            modifier = Modifier.size(iconSize),
                        )
                    },
                    onSelect = onSelectIndex,
                    bubbleContainerColor = colorScheme.primaryContainer,
                    bubbleContentColor = colorScheme.onPrimaryContainer,
                    bubbleShape = RoundedCornerShape(16.dp),
                    bubbleElevation = 2.dp,
                )
            }
        }
    }
        // 加号菜单（仅 Glass 风格）：从加号按钮形状 morph 展开。
        if (plusMenuGlassMode) {
            HyperTopBarDropdownMenu(
                show = plusMenuExpanded,
                onDismissRequest = { plusMenuExpanded = false },
                anchor = plusMenuAnchor,
                entries = plusMenuEntries,
                anchorContent = {
                    Icon(
                        imageVector = MiuixIcons.Symbol.Add.toImageVector(),
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                    )
                },
                backdrop = backdrop,
            )
        }
    }
    }
}

@Composable
private fun ContactsQuickEntriesMiuix(onClick: (Route) -> Unit) {
    val entries = rememberMiuixQuickEntries()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 6.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        entries.forEach { entry ->
            Card(
                modifier = Modifier.weight(1f),
                onClick = { onClick(entry.route) },
                showIndication = true,
                insideMargin = PaddingValues(horizontal = 2.dp, vertical = 10.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = entry.icon,
                        tint = colorScheme.primary,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(entry.titleRes),
                        fontSize = 11.sp,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** 联系人页字母分组头（@ 成员 Sheet 复用同一视觉）。 */
@Composable
internal fun ContactsLetterHeaderMiuix(letter: Char) {
    Text(
        text = letter.toString(),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(start = 20.dp, top = 10.dp, bottom = 6.dp),
    )
}

/** 单条联系人卡片：48dp 头像 + 昵称 + 签名 + 特别关心/VIP 标签。 */
@Composable
private fun ContactRowContentMiuix(contact: ContactItem, pinned: Boolean, modifier: Modifier = Modifier) {
        Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
            ChatAvatar(
                name = contact.name,
                seed = contact.avatarSeed,
                isOnline = contact.isOnline,
                avatarPath = contact.avatarPath,
                modifier = Modifier.padding(end = 10.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.name,
                    modifier = Modifier,
                    fontWeight = FontWeight(550),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                )
                if (contact.signature.isNotBlank()) {
                    Text(
                        text = contact.signature,
                        modifier = Modifier,
                        fontSize = 12.sp,
                        fontWeight = FontWeight(550),
                        color = colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            if (pinned) {
                Icon(
                    imageVector = MiuixIcons.Symbol.MiuixFavorites.toImageVector(),
                    contentDescription = stringResource(R.string.contacts_special_care),
                    tint = colorScheme.primary,
                    modifier = Modifier
                        .padding(end = if (contact.isVip) 6.dp else 0.dp)
                        .size(16.dp),
                )
            }
            if (contact.isVip) {
                StatusTag(
                    label = stringResource(R.string.contacts_vip),
                    backgroundColor = colorScheme.tertiaryContainer.copy(alpha = 0.8f),
                    contentColor = colorScheme.onTertiaryContainer,
                )
            }
        }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactRowItemMiuix(
    contact: ContactItem,
    pinned: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    ContactRowContentMiuix(
        contact = contact,
        pinned = pinned,
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    )
}

@Composable
private fun ContactCardMiuix(
    contact: ContactItem,
    pinned: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    Card(
        modifier = Modifier
            .padding(horizontal = 12.dp)
            .padding(bottom = 6.dp),
        onClick = onClick,
        showIndication = true,
        insideMargin = PaddingValues(start = 10.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
    ) {
        // 搜索页卡片复用同一行内容；Card 自身已有 onClick，这里只叠加长按检测（不吞点击）。
        Box(
            modifier = Modifier.pointerInput(contact.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val longPressed = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        var released = false
                        while (!released) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed ||
                                (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                            ) {
                                released = true
                            }
                        }
                        true
                    } == null
                    if (longPressed) onLongClick?.invoke()
                }
            },
        ) {
            ContactRowContentMiuix(contact = contact, pinned = pinned)
        }
    }
}
