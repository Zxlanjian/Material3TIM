package com.material3tim.ui.screen.chat

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.material3tim.R
import com.material3tim.data.model.ChatMessage
import com.material3tim.data.model.ChatMessageType
import com.material3tim.data.model.FileKind
import com.material3tim.data.repository.ChatCustomizationStore
import com.material3tim.ui.component.miuix.glass.LocalPageBackdrop
import com.material3tim.ui.component.miuix.glass.rememberPageBackdrop
import com.material3tim.ui.component.miuix.hyper.HyperTopAppBar
import com.material3tim.ui.component.rememberLocalImage
import com.material3tim.ui.theme.LocalEnableBlur
import java.io.File
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import com.material3tim.ui.component.miuix.hyper.HyperTopBarGlassButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.SearchBoxClear
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/**
 * 查找聊天记录页（Miuix 风格）：
 * 顶栏返回 + 搜索输入框（自动聚焦、可清空）+ 结果列表 / 加载 / 空 / 失败状态。
 * 搜索逻辑与状态由 [ChatSearchScreen] 统一维护，这里只做展示与回调。
 */
@Composable
internal fun ChatSearchMiuix(
    keyword: String,
    category: ChatSearchCategory,
    state: ChatSearchUiState,
    onKeywordChange: (String) -> Unit,
    onCategoryChange: (ChatSearchCategory) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onOpenMessage: (ChatMessage) -> Unit,
) {
    val enableBlur = LocalEnableBlur.current
    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    // Phase 2e：页面级 Glass 采样 backdrop；关闭模糊/设备不支持 runtime shader 时为 null → 纯色回退。
    val backdrop = rememberPageBackdrop(enableBlur)
    val layoutDirection = LocalLayoutDirection.current
    val navigationBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val chatCustom by ChatCustomizationStore.state.collectAsState()
    // 「消息页搜索跟随卡片滑动」开关同步控制查找聊天记录页：开启时搜索框与分类随列表滚动。
    val followListSearch = chatCustom.homeSearchFollowList
    // 跟随模式下首项滚出屏幕会被回收，再次滑回时不能重复触发自动聚焦/弹键盘。
    var autoFocusHandled by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalPageBackdrop provides backdrop) {
        Scaffold(
            topBar = {
                HyperTopAppBar(
                    title = stringResource(R.string.chat_search_title),
                    scrollBehavior = scrollBehavior,
                    backdrop = backdrop,
                    isContentScrolled = listState.canScrollBackward,
                    navigationIcon = {
                        // 顶栏按钮跟随顶栏风格：HyperTopBarGlassButton 自动选择玻璃圆钮 / 普通 IconButton。
                        HyperTopBarGlassButton(onClick = onBack) {
                            Icon(
                                imageVector = MiuixIcons.Symbol.Back.toImageVector(),
                                contentDescription = stringResource(R.string.chat_detail_back),
                                tint = colorScheme.onSurface,
                            )
                        }
                    },
                    bottomContent = {
                        // 固定模式：搜索框 + 分类条固定顶栏底部（与首页搜索栏同款 bottomContent）：
                        // 结果列表不再被 Column padding 挡在顶栏下方，滚动时列表项可穿到顶栏后方，
                        // GlassTopAppBar 的 progressive texture blur 才能采样到真实内容。
                        // 跟随模式：搜索框与分类移入列表首项，顶栏不再保留固定搜索区（与联系人/群成员页同款）。
                        if (!followListSearch) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                ChatSearchFieldMiuix(
                                    keyword = keyword,
                                    onKeywordChange = onKeywordChange,
                                )
                                ChatSearchCategoriesMiuix(
                                    selected = category,
                                    onSelect = onCategoryChange,
                                )
                            }
                        }
                    },
                )
            },
            popupHost = { },
            contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Horizontal),
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // 采样层要早于 inset/padding：记录不透明底 + 页面内容（不含玻璃顶栏自身）。
                    .then(
                        if (backdrop != null) {
                            Modifier
                                .layerBackdrop(backdrop)
                                .background(colorScheme.surface)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                if (followListSearch) {
                    // 跟随模式：搜索框 + 分类与各状态共用同一个 LazyColumn，首项 key 稳定，
                    // 状态切换或结果刷新时输入焦点与键盘不会丢失；滚动时首项随结果一起滑出。
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding()
                            .scrollEndHaptic()
                            .overScrollVertical()
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                        contentPadding = PaddingValues(
                            start = innerPadding.calculateStartPadding(layoutDirection) + 12.dp,
                            end = innerPadding.calculateEndPadding(layoutDirection) + 12.dp,
                            top = innerPadding.calculateTopPadding() + 4.dp,
                            bottom = navigationBarPadding + 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        overscrollEffect = null,
                    ) {
                        item(key = "chat_search_header") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                ChatSearchFieldMiuix(
                                    keyword = keyword,
                                    onKeywordChange = onKeywordChange,
                                    horizontalPadding = 0.dp,
                                    autoFocus = !autoFocusHandled,
                                    onAutoFocused = { autoFocusHandled = true },
                                )
                                ChatSearchCategoriesMiuix(
                                    selected = category,
                                    onSelect = onCategoryChange,
                                    horizontalPadding = 0.dp,
                                )
                            }
                        }
                        when (val current = state) {
                            is ChatSearchUiState.Results -> items(current.messages, key = { it.id }) { message ->
                                ChatSearchResultRowMiuix(
                                    message = message,
                                    onClick = { onOpenMessage(message) },
                                )
                            }

                            ChatSearchUiState.Idle -> item(key = "chat_search_status") {
                                ChatSearchFollowHintMiuix(stringResource(R.string.chat_search_idle))
                            }

                            ChatSearchUiState.Loading -> item(key = "chat_search_status") {
                                ChatSearchFollowHintMiuix(stringResource(R.string.loading))
                            }

                            ChatSearchUiState.Empty -> item(key = "chat_search_status") {
                                ChatSearchFollowHintMiuix(
                                    stringResource(
                                        if (category == ChatSearchCategory.ALL) {
                                            R.string.chat_search_record_empty
                                        } else {
                                            R.string.chat_search_category_empty
                                        },
                                    ),
                                )
                            }

                            ChatSearchUiState.Failed -> item(key = "chat_search_status") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 64.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = stringResource(R.string.chat_search_failed),
                                        fontSize = 14.sp,
                                        color = colorScheme.onSurfaceVariantSummary,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Card(
                                        onClick = onRetry,
                                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.chat_search_retry),
                                            fontSize = 14.sp,
                                            color = colorScheme.primary,
                                        )
                                    }
                                }
                            }

                            ChatSearchUiState.HostOnly -> item(key = "chat_search_status") {
                                ChatSearchFollowHintMiuix(stringResource(R.string.chat_search_host_only))
                            }
                        }
                    }
                } else if (state is ChatSearchUiState.Results) {
                    // 结果列表全屏铺开（首项用 contentPadding 让出顶栏高度），滚动时列表项穿到顶栏
                    // （含搜索框/分类 bottomContent）后方，供 GlassTopAppBar 渐进模糊采样。
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding()
                            .scrollEndHaptic()
                            .overScrollVertical()
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                        contentPadding = PaddingValues(
                            start = innerPadding.calculateStartPadding(layoutDirection) + 12.dp,
                            end = innerPadding.calculateEndPadding(layoutDirection) + 12.dp,
                            top = innerPadding.calculateTopPadding() + 4.dp,
                            bottom = navigationBarPadding + 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        overscrollEffect = null,
                    ) {
                        items(state.messages, key = { it.id }) { message ->
                            ChatSearchResultRowMiuix(
                                message = message,
                                onClick = { onOpenMessage(message) },
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                            .imePadding(),
                    ) {
                        when (state) {
                            ChatSearchUiState.Idle -> {
                                ChatSearchHintMiuix(stringResource(R.string.chat_search_idle))
                            }

                            ChatSearchUiState.Loading -> {
                                ChatSearchHintMiuix(stringResource(R.string.loading))
                            }

                            ChatSearchUiState.Empty -> {
                                ChatSearchHintMiuix(
                                    stringResource(
                                        if (category == ChatSearchCategory.ALL) {
                                            R.string.chat_search_record_empty
                                        } else {
                                            R.string.chat_search_category_empty
                                        },
                                    ),
                                )
                            }

                            ChatSearchUiState.Failed -> {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = stringResource(R.string.chat_search_failed),
                                        fontSize = 14.sp,
                                        color = colorScheme.onSurfaceVariantSummary,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Card(
                                        onClick = onRetry,
                                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.chat_search_retry),
                                            fontSize = 14.sp,
                                            color = colorScheme.primary,
                                        )
                                    }
                                }
                            }

                            ChatSearchUiState.HostOnly -> {
                                ChatSearchHintMiuix(stringResource(R.string.chat_search_host_only))
                            }

                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatSearchFieldMiuix(
    keyword: String,
    onKeywordChange: (String) -> Unit,
    horizontalPadding: Dp = 12.dp,
    autoFocus: Boolean = true,
    onAutoFocused: () -> Unit = {},
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    // 进页面自动聚焦并弹出键盘，省一次点击；跟随模式下只在首次进入时触发。
    LaunchedEffect(Unit) {
        if (autoFocus) {
            onAutoFocused()
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 8.dp),
        insideMargin = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MiuixIcons.Symbol.Search.toImageVector(),
                contentDescription = null,
                tint = colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = keyword,
                onValueChange = onKeywordChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                textStyle = TextStyle(fontSize = 15.sp, color = colorScheme.onSurface),
                singleLine = true,
                cursorBrush = SolidColor(colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    },
                ),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (keyword.isEmpty()) {
                            Text(
                                text = stringResource(R.string.chat_search_record_hint),
                                fontSize = 15.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                                maxLines = 1,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            if (keyword.isNotEmpty()) {
                IconButton(
                    onClick = { onKeywordChange("") },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = MiuixIcons.Symbol.SearchBoxClear.toImageVector(),
                        contentDescription = stringResource(R.string.search_clear),
                        tint = colorScheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatSearchCategoriesMiuix(
    selected: ChatSearchCategory,
    onSelect: (ChatSearchCategory) -> Unit,
    horizontalPadding: Dp = 12.dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ChatSearchCategory.entries.forEach { item ->
            val isSelected = item == selected
            Card(
                onClick = { onSelect(item) },
                showIndication = true,
                insideMargin = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                colors = if (isSelected) {
                    CardDefaults.defaultColors(
                        color = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                    )
                } else {
                    CardDefaults.defaultColors()
                },
            ) {
                Text(
                    text = stringResource(item.labelRes),
                    fontSize = 13.sp,
                    color = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ChatSearchResultRowMiuix(
    message: ChatMessage,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        showIndication = true,
        insideMargin = PaddingValues(0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = chatSearchSenderName(message),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (message.timeLabel.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = message.timeLabel,
                        fontSize = 11.sp,
                        color = colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            when {
                message.type == ChatMessageType.FILE -> ChatSearchFilePreviewMiuix(message)
                chatSearchIsImageResult(message) -> ChatSearchImagePreviewMiuix(message)
                else -> {
                    val link = chatSearchLinkInfo(message)
                    if (link != null) {
                        ChatSearchLinkPreviewMiuix(link)
                    } else {
                        Text(
                            text = chatSearchMessagePreview(message),
                            fontSize = 14.sp,
                            color = colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** 文件搜索结果预览（Miuix）：按扩展名取图标/配色，显示文件名（省略）与大小 · 扩展名。 */
@Composable
private fun ChatSearchFilePreviewMiuix(message: ChatMessage) {
    val fileName = chatSearchFileName(message)
    val kind = chatSearchFileKind(fileName)
    val container = when (kind) {
        FileKind.DOC -> colorScheme.primaryContainer
        FileKind.PDF -> colorScheme.errorContainer
        FileKind.IMAGE -> colorScheme.secondaryContainer
        FileKind.VIDEO -> colorScheme.primaryContainer
        FileKind.ZIP -> colorScheme.surfaceContainerHigh
        FileKind.APK -> colorScheme.secondaryContainer
        FileKind.MUSIC -> colorScheme.primaryContainer
        FileKind.OTHER -> colorScheme.surfaceContainerHigh
    }
    val content = when (kind) {
        FileKind.DOC -> colorScheme.onPrimaryContainer
        FileKind.PDF -> colorScheme.onErrorContainer
        FileKind.IMAGE -> colorScheme.onSecondaryContainer
        FileKind.VIDEO -> colorScheme.onPrimaryContainer
        FileKind.ZIP -> colorScheme.onSurfaceContainerHigh
        FileKind.APK -> colorScheme.onSecondaryContainer
        FileKind.MUSIC -> colorScheme.onPrimaryContainer
        FileKind.OTHER -> colorScheme.onSurfaceContainerHigh
    }
    val meta = chatSearchFileMeta(fileName, message.fileSize)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var previewing by remember { mutableStateOf(false) }
    // 已下载（mediaPath 指向存在的本地文件）显示「打开」，否则显示「下载」。
    val downloaded = !message.mediaPath.isNullOrBlank() && File(message.mediaPath).isFile
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(container),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = chatSearchFileIcon(fileName),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = fileName,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    fontSize = 11.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        IconButton(
            onClick = {
                if (!previewing) {
                    scope.launch {
                        previewing = true
                        openChatSearchFile(context, message)
                        previewing = false
                    }
                }
            },
            modifier = Modifier.size(40.dp),
        ) {
            if (previewing) {
                InfiniteProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    size = 18.dp,
                )
            } else {
                Icon(
                    imageVector = if (downloaded) {
                        Icons.AutoMirrored.Filled.OpenInNew
                    } else {
                        Icons.Filled.Download
                    },
                    contentDescription = stringResource(R.string.group_files_open),
                    tint = colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** 图片搜索结果预览（Miuix）：左侧 56dp 缩略图（多图角标），右侧结果摘要。 */
@Composable
private fun ChatSearchImagePreviewMiuix(message: ChatMessage) {
    val image = rememberLocalImage(chatSearchImagePath(message), maxDimension = 192)
    val count = chatSearchImageCount(message)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Image,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(22.dp),
                )
            }
            if (count > 1) {
                Text(
                    text = stringResource(R.string.chat_search_image_count, count),
                    fontSize = 10.sp,
                    color = colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(2.dp)
                        .background(colorScheme.primaryContainer, RoundedCornerShape(6.dp))
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = chatSearchMessagePreview(message),
            fontSize = 14.sp,
            color = colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** 链接搜索结果预览（Miuix）：卡片本体点击打开链接；外层卡片头部仍点击跳原消息。 */
@Composable
private fun ChatSearchLinkPreviewMiuix(info: ChatSearchLinkInfo) {
    val context = LocalContext.current
    val preview = rememberLocalImage(info.previewPath, maxDimension = 192)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colorScheme.surfaceContainerHigh)
            .clickable { openChatSearchLink(context, info.url) }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            if (preview != null) {
                Image(
                    bitmap = preview,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Link,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = info.title.ifBlank { stringResource(R.string.chat_link_message) },
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (info.desc.isNotBlank()) {
                Text(
                    text = info.desc,
                    fontSize = 12.sp,
                    color = colorScheme.onSurfaceVariantSummary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val sourceLine = listOf(info.source, info.url)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (sourceLine.isNotBlank()) {
                Text(
                    text = sourceLine,
                    fontSize = 11.sp,
                    color = colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            tint = colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** 跟随模式下列表内状态提示：不占满高度，避免 LazyColumn 首项滚动异常。 */
@Composable
private fun ChatSearchFollowHintMiuix(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 64.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            color = colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun ChatSearchHintMiuix(text: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            color = colorScheme.onSurfaceVariantSummary,
        )
    }
}
