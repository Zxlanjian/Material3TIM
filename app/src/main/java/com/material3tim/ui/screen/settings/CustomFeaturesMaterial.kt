package com.material3tim.ui.screen.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
    var colorDialogTarget by remember { mutableStateOf(-1) }
    val myColorHex = if (custom.myBubbleColor == 0) "" else formatCustomHexColor(custom.myBubbleColor)
    val otherColorHex = if (custom.otherBubbleColor == 0) "" else formatCustomHexColor(custom.otherBubbleColor)
    val dialogInitial = if (colorDialogTarget == 0) myColorHex else otherColorHex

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
                            title = stringResource(R.string.custom_panel_blur),
                            summary = stringResource(R.string.custom_panel_blur_summary),
                            checked = custom.panelProgressiveBlur,
                            onCheckedChange = ChatCustomizationStore::setPanelProgressiveBlur,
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
                title = stringResource(R.string.custom_bubble_corner_value),
                value = custom.bubbleCornerDp,
                range = 0f..32f,
                valueText = "${custom.bubbleCornerDp.toInt()}dp",
                onCommit = ChatCustomizationStore::setBubbleCornerDp,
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
                            onClick = { colorDialogTarget = 0 },
                        )
                    },
                    {
                        ColorEntryItemMaterial(
                            title = stringResource(R.string.custom_other_bubble_color),
                            color = custom.otherBubbleColor,
                            onClick = { colorDialogTarget = 1 },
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
                ),
            )
            SliderCardMaterial(
                title = stringResource(R.string.custom_scale_value),
                value = custom.senderNameScale,
                range = 0.8f..1.6f,
                valueText = "%d%%".format((custom.senderNameScale * 100).toInt()),
                onCommit = ChatCustomizationStore::setSenderNameScale,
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
                title = stringResource(R.string.custom_scale_value),
                value = custom.messageTextScale,
                range = 0.8f..1.5f,
                valueText = "%d%%".format((custom.messageTextScale * 100).toInt()),
                onCommit = ChatCustomizationStore::setMessageTextScale,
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
                title = stringResource(R.string.custom_emoji_height),
                value = custom.emojiHeightDp,
                range = 180f..600f,
                valueText = "${custom.emojiHeightDp.toInt()}dp",
                onCommit = ChatCustomizationStore::setEmojiHeightDp,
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

    // 颜色输入弹窗（常驻组合，靠 show 控制显隐）
    ExpressiveInputDialog(
        show = colorDialogTarget >= 0,
        title = stringResource(R.string.custom_color_dialog_title),
        initialText = dialogInitial,
        placeholder = stringResource(R.string.custom_color_dialog_hint),
        confirmText = stringResource(R.string.save),
        onConfirm = { text ->
            val parsed = parseCustomHexColor(text)
            if (parsed != null) {
                if (colorDialogTarget == 0) ChatCustomizationStore.setMyBubbleColor(parsed)
                else ChatCustomizationStore.setOtherBubbleColor(parsed)
            }
            colorDialogTarget = -1
        },
        onDismissRequest = { colorDialogTarget = -1 },
        confirmEnabled = { parseCustomHexColor(it) != null },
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
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onCommit: (Float) -> Unit,
) {
    val sliderState = rememberSliderState(value = value.coerceIn(range.start, range.endInclusive), trackRange = range)
    TonalCard(modifier = Modifier.padding(bottom = 8.dp)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
