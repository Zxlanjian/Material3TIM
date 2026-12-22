package com.material3tim.ui.screen.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.material3tim.R
import com.material3tim.data.model.ChatMessage
import com.material3tim.data.model.ChatMessageType
import com.material3tim.data.model.FileKind
import com.material3tim.ui.component.material.ExpressiveScaffold
import com.material3tim.ui.component.material.TonalCard
import com.material3tim.ui.component.material.TopBarBackButton
import com.material3tim.ui.component.material.expressiveTopAppBarColors
import com.material3tim.ui.theme.LocalEnableBlur
import com.material3tim.ui.util.rememberSurfaceBackdrop
import com.material3tim.ui.util.topBarProgressiveBlur
import top.yukonga.miuix.kmp.blur.layerBackdrop

/**
 * 查找聊天记录页（Material 3 Expressive 风格）：
 * 顶栏返回 + 搜索输入框（自动聚焦、可清空）+ 结果列表 / 加载 / 空 / 失败状态。
 * 搜索逻辑与状态由 [ChatSearchScreen] 统一维护，这里只做展示与回调。
 */
@Composable
internal fun ChatSearchMaterial(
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
    val surface = MaterialTheme.colorScheme.surfaceContainer
    val backdrop = rememberSurfaceBackdrop(enableBlur, surface)
    val layoutDirection = LocalLayoutDirection.current
    ExpressiveScaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .topBarProgressiveBlur(backdrop, surface),
            ) {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.chat_search_title),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    navigationIcon = {
                        TopBarBackButton(
                            onClick = onBack,
                            contentDescription = stringResource(R.string.chat_detail_back),
                        )
                    },
                    colors = expressiveTopAppBarColors(
                        containerColor = if (backdrop != null) Color.Transparent else surface,
                    ),
                    windowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                    ),
                )
                ChatSearchFieldMaterial(
                    keyword = keyword,
                    onKeywordChange = onKeywordChange,
                )
                ChatSearchCategoriesMaterial(
                    selected = category,
                    onSelect = onCategoryChange,
                )
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (backdrop != null) {
                        Modifier
                            .layerBackdrop(backdrop)
                            .background(surface)
                    } else {
                        Modifier
                    },
                ),
        ) {
            if (state is ChatSearchUiState.Results) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding(),
                    contentPadding = PaddingValues(
                        start = innerPadding.calculateStartPadding(layoutDirection) + 16.dp,
                        end = innerPadding.calculateEndPadding(layoutDirection) + 16.dp,
                        top = innerPadding.calculateTopPadding() + 4.dp,
                        bottom = 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.messages, key = { it.id }) { message ->
                        ChatSearchResultRowMaterial(
                            message = message,
                            onClick = { onOpenMessage(message) },
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .imePadding(),
                ) {
                    when (state) {
                        ChatSearchUiState.Idle -> {
                            ChatSearchHintMaterial(stringResource(R.string.chat_search_idle))
                        }

                        ChatSearchUiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        }

                        ChatSearchUiState.Empty -> {
                            ChatSearchHintMaterial(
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
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                TextButton(onClick = onRetry) {
                                    Text(stringResource(R.string.chat_search_retry))
                                }
                            }
                        }

                        ChatSearchUiState.HostOnly -> {
                            ChatSearchHintMaterial(stringResource(R.string.chat_search_host_only))
                        }

                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatSearchFieldMaterial(
    keyword: String,
    onKeywordChange: (String) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    // 进页面自动聚焦并弹出键盘，省一次点击。
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(44.dp),
        shape = RoundedCornerShape(50),
        color = colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = keyword,
                onValueChange = onKeywordChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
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
                    if (keyword.isEmpty()) {
                        Text(
                            text = stringResource(R.string.chat_search_record_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    innerTextField()
                },
            )
            if (keyword.isNotEmpty()) {
                IconButton(
                    onClick = { onKeywordChange("") },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.search_clear),
                        tint = colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatSearchCategoriesMaterial(
    selected: ChatSearchCategory,
    onSelect: (ChatSearchCategory) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ChatSearchCategory.entries.forEach { item ->
            FilterChip(
                selected = item == selected,
                onClick = { onSelect(item) },
                label = { Text(stringResource(item.labelRes)) },
            )
        }
    }
}

@Composable
private fun ChatSearchResultRowMaterial(
    message: ChatMessage,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    TonalCard(
        containerColor = MaterialTheme.colorScheme.surfaceBright,
        onClick = onClick,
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
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (message.timeLabel.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = message.timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            if (message.type == ChatMessageType.FILE) {
                ChatSearchFilePreviewMaterial(message)
            } else {
                Text(
                    text = chatSearchMessagePreview(message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 文件搜索结果预览：按扩展名取图标/配色，显示文件名（省略）与大小 · 扩展名。 */
@Composable
private fun ChatSearchFilePreviewMaterial(message: ChatMessage) {
    val colorScheme = MaterialTheme.colorScheme
    val fileName = chatSearchFileName(message)
    val kind = chatSearchFileKind(fileName)
    val container = when (kind) {
        FileKind.DOC -> colorScheme.primaryContainer
        FileKind.PDF -> colorScheme.errorContainer
        FileKind.IMAGE -> colorScheme.tertiaryContainer
        FileKind.VIDEO -> colorScheme.secondaryContainer
        FileKind.ZIP -> colorScheme.surfaceContainerHighest
        FileKind.APK -> colorScheme.primaryContainer
        FileKind.MUSIC -> colorScheme.secondaryContainer
        FileKind.OTHER -> colorScheme.surfaceContainerHighest
    }
    val content = when (kind) {
        FileKind.DOC -> colorScheme.onPrimaryContainer
        FileKind.PDF -> colorScheme.onErrorContainer
        FileKind.IMAGE -> colorScheme.onTertiaryContainer
        FileKind.VIDEO -> colorScheme.onSecondaryContainer
        FileKind.ZIP -> colorScheme.onSurfaceVariant
        FileKind.APK -> colorScheme.onPrimaryContainer
        FileKind.MUSIC -> colorScheme.onSecondaryContainer
        FileKind.OTHER -> colorScheme.onSurfaceVariant
    }
    val meta = chatSearchFileMeta(fileName, message.fileSize)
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
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ChatSearchHintMaterial(text: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
