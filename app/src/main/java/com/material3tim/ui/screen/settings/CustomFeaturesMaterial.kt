package com.material3tim.ui.screen.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.material3tim.R
import com.material3tim.data.repository.ChatCustomizationState
import com.material3tim.data.repository.ChatCustomizationStore
import com.material3tim.data.repository.formatCustomHexColor
import com.material3tim.data.repository.parseCustomHexColor
import com.material3tim.ui.component.material.ExpressiveAlertDialog
import com.material3tim.ui.component.material.ExpressiveInputDialog
import com.material3tim.ui.component.material.ExpressiveScaffold
import com.material3tim.ui.component.material.SegmentedColumn
import com.material3tim.ui.component.material.SegmentedListItem
import com.material3tim.ui.component.material.SegmentedSwitchItem
import com.material3tim.ui.component.material.TonalCard
import com.material3tim.ui.component.material.TopBarBackButton
import com.material3tim.ui.component.material.expressiveTopAppBarColors
import com.material3tim.ui.navigation3.LocalNavigator

@Composable
fun CustomFeaturesMaterial(custom: ChatCustomizationState) {
    val navigator = LocalNavigator.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    var colorDialogTarget by remember { mutableIntStateOf(-1) }
    var colorDraftArgb by remember { mutableIntStateOf(0xFF3482FF.toInt()) }
    var colorDraftHex by remember { mutableStateOf("#3482FF") }
    var editingSlider by remember { mutableStateOf<CustomSliderKind?>(null) }

    fun openColorDialog(target: Int) {
        val initial = when (target) {
            0 -> custom.myBubbleColor.takeIf { it != 0 } ?: 0xFF3482FF.toInt()
            1 -> custom.otherBubbleColor.takeIf { it != 0 } ?: 0xFFE8E8E8.toInt()
            else -> custom.senderNameColor.takeIf { it != 0 } ?: 0xFF8A8A8A.toInt()
        }
        colorDialogTarget = target
        colorDraftArgb = initial
        colorDraftHex = formatCustomHexColor(initial)
    }

    ExpressiveScaffold(
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.settings_custom_features)) },
                navigationIcon = { TopBarBackButton(onClick = { navigator.pop() }) },
                colors = expressiveTopAppBarColors(),
                windowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                ),
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        ),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(8.dp))

            SectionTitle(stringResource(R.string.custom_section_appearance))
            SegmentedColumn(
                modifier = Modifier.padding(bottom = 8.dp),
                content = listOf(
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_glass_menu_scroll),
                            summary = stringResource(R.string.custom_glass_menu_scroll_summary),
                            checked = custom.glassMenuScrollReveal,
                            onCheckedChange = ChatCustomizationStore::setGlassMenuScrollReveal,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_home_search_follow),
                            summary = stringResource(R.string.custom_home_search_follow_summary),
                            checked = custom.homeSearchFollowList,
                            onCheckedChange = ChatCustomizationStore::setHomeSearchFollowList,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_muted_badge_blue),
                            summary = stringResource(R.string.custom_muted_badge_blue_summary),
                            checked = custom.mutedBadgeMiuixBlue,
                            onCheckedChange = ChatCustomizationStore::setMutedBadgeMiuixBlue,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_muted_text_tone),
                            summary = stringResource(R.string.custom_muted_text_tone_summary),
                            checked = custom.mutedConversationTextTone,
                            onCheckedChange = ChatCustomizationStore::setMutedConversationTextTone,
                        )
                    },
                ),
            )

            SectionTitle(stringResource(R.string.custom_section_chat))
            SegmentedColumn(
                modifier = Modifier.padding(bottom = 8.dp),
                content = listOf(
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_show_message_time),
                            summary = stringResource(R.string.custom_show_message_time_summary),
                            checked = custom.showMessageTime,
                            onCheckedChange = ChatCustomizationStore::setShowMessageTime,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_gallery_picker_system),
                            summary = stringResource(R.string.custom_gallery_picker_system_summary),
                            checked = custom.galleryPickerSystemDefault,
                            onCheckedChange = ChatCustomizationStore::setGalleryPickerSystemDefault,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_hide_voice),
                            summary = stringResource(R.string.custom_hide_voice_summary),
                            checked = custom.hideVoiceButton,
                            onCheckedChange = ChatCustomizationStore::setHideVoiceButton,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_role_badge),
                            summary = stringResource(R.string.custom_role_badge_summary),
                            checked = custom.roleBadgeColored,
                            onCheckedChange = ChatCustomizationStore::setRoleBadgeColored,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_image_gallery_swipe),
                            summary = stringResource(R.string.custom_image_gallery_swipe_summary),
                            checked = custom.imageGallerySwipe,
                            onCheckedChange = ChatCustomizationStore::setImageGallerySwipe,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_poke_avatar),
                            summary = stringResource(R.string.custom_poke_avatar_summary),
                            checked = custom.pokeAvatarDoubleTap,
                            onCheckedChange = ChatCustomizationStore::setPokeAvatarDoubleTap,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_poke_gray_text),
                            summary = stringResource(R.string.custom_poke_gray_text_summary),
                            checked = custom.showPokeGrayText,
                            onCheckedChange = ChatCustomizationStore::setShowPokeGrayText,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_recall_reedit),
                            summary = stringResource(R.string.custom_recall_reedit_summary),
                            checked = custom.recallReedit,
                            onCheckedChange = ChatCustomizationStore::setRecallReedit,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_anti_recall),
                            summary = stringResource(R.string.custom_anti_recall_summary),
                            checked = custom.antiRecall,
                            onCheckedChange = ChatCustomizationStore::setAntiRecall,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_show_online_in_group),
                            summary = stringResource(R.string.custom_show_online_in_group_summary),
                            checked = custom.showOnlineInGroup,
                            onCheckedChange = ChatCustomizationStore::setShowOnlineInGroup,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_message_list_pull_ime),
                            summary = stringResource(R.string.custom_message_list_pull_ime_summary),
                            checked = custom.messageListPullIme,
                            onCheckedChange = ChatCustomizationStore::setMessageListPullIme,
                        )
                    },
                ),
            )

            // 圆角自定义
            SegmentedColumn(
                modifier = Modifier.padding(bottom = 8.dp),
                content = listOf(
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_bubble_corner),
                            summary = stringResource(R.string.custom_bubble_corner_summary),
                            checked = custom.bubbleCornerEnabled,
                            onCheckedChange = ChatCustomizationStore::setBubbleCornerEnabled,
                        )
                    },
                ),
            )
            SliderCardMaterial(
                kind = CustomSliderKind.BubbleCorner,
                custom = custom,
                onCommit = ChatCustomizationStore::setBubbleCornerDp,
                onEdit = { editingSlider = CustomSliderKind.BubbleCorner },
            )
            Spacer(Modifier.height(8.dp))

            // 气泡颜色
            SegmentedColumn(
                modifier = Modifier.padding(bottom = 8.dp),
                content = listOf(
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_bubble_colors),
                            summary = stringResource(R.string.custom_bubble_colors_summary),
                            checked = custom.bubbleColorEnabled,
                            onCheckedChange = ChatCustomizationStore::setBubbleColorEnabled,
                        )
                    },
                    {
                        ColorEntryItemMaterial(
                            title = stringResource(R.string.custom_my_bubble_color),
                            color = custom.myBubbleColor,
                            onClick = { openColorDialog(0) },
                        )
                    },
                    {
                        ColorEntryItemMaterial(
                            title = stringResource(R.string.custom_other_bubble_color),
                            color = custom.otherBubbleColor,
                            onClick = { openColorDialog(1) },
                        )
                    },
                ),
            )

            // 用户名称样式
            SegmentedColumn(
                modifier = Modifier.padding(bottom = 8.dp),
                content = listOf(
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_sender_name_style),
                            summary = stringResource(R.string.custom_sender_name_style_summary),
                            checked = custom.senderNameStyleEnabled,
                            onCheckedChange = ChatCustomizationStore::setSenderNameStyleEnabled,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_bold),
                            checked = custom.senderNameBold,
                            onCheckedChange = ChatCustomizationStore::setSenderNameBold,
                        )
                    },
                    {
                        ColorEntryItemMaterial(
                            title = stringResource(R.string.custom_sender_name_color),
                            color = custom.senderNameColor,
                            onClick = { openColorDialog(2) },
                        )
                    },
                ),
            )
            SliderCardMaterial(
                kind = CustomSliderKind.SenderNameScale,
                custom = custom,
                onCommit = ChatCustomizationStore::setSenderNameScale,
                onEdit = { editingSlider = CustomSliderKind.SenderNameScale },
            )
            Spacer(Modifier.height(8.dp))

            // 消息文本样式
            SegmentedColumn(
                modifier = Modifier.padding(bottom = 8.dp),
                content = listOf(
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_text_style),
                            summary = stringResource(R.string.custom_text_style_summary),
                            checked = custom.messageTextStyleEnabled,
                            onCheckedChange = ChatCustomizationStore::setMessageTextStyleEnabled,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_bold),
                            checked = custom.messageTextBold,
                            onCheckedChange = ChatCustomizationStore::setMessageTextBold,
                        )
                    },
                ),
            )
            SliderCardMaterial(
                kind = CustomSliderKind.MessageTextScale,
                custom = custom,
                onCommit = ChatCustomizationStore::setMessageTextScale,
                onEdit = { editingSlider = CustomSliderKind.MessageTextScale },
            )
            Spacer(Modifier.height(8.dp))

            // 合并转发消息卡片大小
            SliderCardMaterial(
                kind = CustomSliderKind.ForwardCardScale,
                custom = custom,
                onCommit = ChatCustomizationStore::setForwardCardScale,
                onEdit = { editingSlider = CustomSliderKind.ForwardCardScale },
            )
            Spacer(Modifier.height(8.dp))

            // 表情面板高度
            SegmentedColumn(
                modifier = Modifier.padding(bottom = 8.dp),
                content = listOf(
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_emoji_height),
                            summary = stringResource(R.string.custom_emoji_height_summary),
                            checked = custom.emojiHeightEnabled,
                            onCheckedChange = ChatCustomizationStore::setEmojiHeightEnabled,
                        )
                    },
                ),
            )
            SliderCardMaterial(
                kind = CustomSliderKind.EmojiHeight,
                custom = custom,
                onCommit = ChatCustomizationStore::setEmojiHeightDp,
                onEdit = { editingSlider = CustomSliderKind.EmojiHeight },
            )
            Spacer(Modifier.height(8.dp))

            SectionTitle(stringResource(R.string.custom_section_emoji_entries))
            SegmentedColumn(
                modifier = Modifier.padding(bottom = 8.dp),
                content = listOf(
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_emoji_entry_emoji),
                            checked = custom.emojiTabEmojiVisible,
                            onCheckedChange = ChatCustomizationStore::setEmojiTabEmojiVisible,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_emoji_entry_stickers),
                            checked = custom.emojiTabStickersVisible,
                            onCheckedChange = ChatCustomizationStore::setEmojiTabStickersVisible,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_emoji_entry_favorites),
                            checked = custom.stickerTabFavoritesVisible,
                            onCheckedChange = ChatCustomizationStore::setStickerTabFavoritesVisible,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_emoji_entry_all_packs),
                            checked = custom.stickerTabAllPacksVisible,
                            onCheckedChange = ChatCustomizationStore::setStickerTabAllPacksVisible,
                        )
                    },
                ),
            )

            SectionTitle(stringResource(R.string.custom_section_message_menu))
            SegmentedColumn(
                modifier = Modifier.padding(bottom = 8.dp),
                content = listOf(
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_message_menu_custom),
                            summary = stringResource(R.string.custom_message_menu_custom_summary),
                            checked = custom.messageMenuCustomEnabled,
                            onCheckedChange = ChatCustomizationStore::setMessageMenuCustomEnabled,
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_menu_plus_one),
                            checked = "PLUS_ONE" !in custom.hiddenMenuActions,
                            onCheckedChange = { visible ->
                                ChatCustomizationStore.setMenuActionVisible("PLUS_ONE", visible)
                            },
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_menu_copy),
                            checked = "COPY" !in custom.hiddenMenuActions,
                            onCheckedChange = { visible ->
                                ChatCustomizationStore.setMenuActionVisible("COPY", visible)
                            },
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_menu_select_text),
                            checked = "SELECT_TEXT" !in custom.hiddenMenuActions,
                            onCheckedChange = { visible ->
                                ChatCustomizationStore.setMenuActionVisible("SELECT_TEXT", visible)
                            },
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_menu_copy_image),
                            checked = "COPY_IMAGE" !in custom.hiddenMenuActions,
                            onCheckedChange = { visible ->
                                ChatCustomizationStore.setMenuActionVisible("COPY_IMAGE", visible)
                            },
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_menu_forward),
                            checked = "FORWARD" !in custom.hiddenMenuActions,
                            onCheckedChange = { visible ->
                                ChatCustomizationStore.setMenuActionVisible("FORWARD", visible)
                            },
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_menu_multi_select),
                            checked = "MULTI_SELECT" !in custom.hiddenMenuActions,
                            onCheckedChange = { visible ->
                                ChatCustomizationStore.setMenuActionVisible("MULTI_SELECT", visible)
                            },
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_menu_reply),
                            checked = "REPLY" !in custom.hiddenMenuActions,
                            onCheckedChange = { visible ->
                                ChatCustomizationStore.setMenuActionVisible("REPLY", visible)
                            },
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_menu_at_sender),
                            checked = "AT_SENDER" !in custom.hiddenMenuActions,
                            onCheckedChange = { visible ->
                                ChatCustomizationStore.setMenuActionVisible("AT_SENDER", visible)
                            },
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_menu_add_favorite),
                            checked = "ADD_TO_FAVORITE" !in custom.hiddenMenuActions,
                            onCheckedChange = { visible ->
                                ChatCustomizationStore.setMenuActionVisible("ADD_TO_FAVORITE", visible)
                            },
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_menu_recall),
                            checked = "RECALL" !in custom.hiddenMenuActions,
                            onCheckedChange = { visible ->
                                ChatCustomizationStore.setMenuActionVisible("RECALL", visible)
                            },
                        )
                    },
                    {
                        SegmentedSwitchItem(
                            title = stringResource(R.string.custom_menu_delete),
                            checked = "DELETE" !in custom.hiddenMenuActions,
                            onCheckedChange = { visible ->
                                ChatCustomizationStore.setMenuActionVisible("DELETE", visible)
                            },
                        )
                    },
                ),
            )

            Spacer(
                Modifier.height(
                    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp
                )
            )
        }
    }

    // 颜色选择面板：预览 + hex 输入 + MIUIX 预设色板
    ExpressiveAlertDialog(
        show = colorDialogTarget >= 0,
        onDismissRequest = { colorDialogTarget = -1 },
    ) {
        val dialogTitle = when (colorDialogTarget) {
            0 -> stringResource(R.string.custom_my_bubble_color)
            1 -> stringResource(R.string.custom_other_bubble_color)
            else -> stringResource(R.string.custom_sender_name_color)
        }
        Text(text = dialogTitle, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(colorDraftArgb)),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = colorDraftHex,
            onValueChange = { text ->
                colorDraftHex = text
                parseCustomHexColor(text)?.let { colorDraftArgb = it or 0xFF000000.toInt() }
            },
            singleLine = true,
            label = { Text(stringResource(R.string.custom_color_dialog_hint)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CustomColorPresets) { preset ->
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(preset))
                        .clickable {
                            colorDraftArgb = preset
                            colorDraftHex = formatCustomHexColor(preset)
                        },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = { colorDialogTarget = -1 }) {
                Text(stringResource(R.string.cancel))
            }
            TextButton(
                onClick = {
                    val parsed = parseCustomHexColor(colorDraftHex)
                    if (parsed != null) {
                        val opaque = parsed or 0xFF000000.toInt()
                        when (colorDialogTarget) {
                            0 -> ChatCustomizationStore.setMyBubbleColor(opaque)
                            1 -> ChatCustomizationStore.setOtherBubbleColor(opaque)
                            2 -> ChatCustomizationStore.setSenderNameColor(opaque)
                        }
                    }
                    colorDialogTarget = -1
                },
                enabled = parseCustomHexColor(colorDraftHex) != null,
            ) {
                Text(stringResource(R.string.save))
            }
        }
    }

    // 数值输入弹窗（点击滑动条标题/数值打开）
    val editingKind = editingSlider
    val sliderTitle = if (editingKind != null) {
        stringResource(editingKind.titleRes())
    } else {
        ""
    }
    ExpressiveInputDialog(
        show = editingKind != null,
        title = sliderTitle,
        initialText = editingKind?.editInitialText(custom).orEmpty(),
        placeholder = stringResource(R.string.custom_slider_edit_hint),
        confirmText = stringResource(R.string.save),
        onConfirm = { text ->
            val kind = editingSlider
            if (kind != null) {
                kind.parseEditedValue(text)?.let { kind.applyEditedValue(it) }
            }
            editingSlider = null
        },
        onDismissRequest = { editingSlider = null },
        confirmEnabled = { text -> editingSlider?.parseEditedValue(text) != null },
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmallEmphasized,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 8.dp),
    )
}

@Composable
private fun ColorEntryItemMaterial(
    title: String,
    color: Int,
    onClick: () -> Unit,
) {
    SegmentedListItem(
        onClick = onClick,
        headlineContent = { Text(title) },
        supportingContent = {
            Text(
                if (color == 0) stringResource(R.string.custom_bubble_color_default)
                else formatCustomHexColor(color)
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(
                            if (color == 0) MaterialTheme.colorScheme.surfaceVariant else Color(color)
                        ),
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                )
            }
        },
    )
}

@Composable
private fun SliderCardMaterial(
    kind: CustomSliderKind,
    custom: ChatCustomizationState,
    onCommit: (Float) -> Unit,
    onEdit: () -> Unit,
) {
    val range = kind.range()
    val value = kind.value(custom).coerceIn(range.start, range.endInclusive)
    key(value) {
        val sliderState = rememberSliderState(value = value, trackRange = range)
        TonalCard(modifier = Modifier.padding(bottom = 8.dp)) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onEdit),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(kind.titleRes()),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = kind.displayValue(custom),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    state = sliderState,
                    onValueChange = { sliderState.value = it },
                    onValueChangeFinished = { onCommit(sliderState.value) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
