package com.material3tim.ui.screen.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.material3tim.R
import com.material3tim.data.repository.ChatCustomizationState
import com.material3tim.data.repository.ChatCustomizationStore
import com.material3tim.data.repository.formatCustomHexColor
import com.material3tim.data.repository.parseCustomHexColor
import com.material3tim.ui.component.miuix.glass.GlassInputDialog
import com.material3tim.ui.component.miuix.glass.LocalPageBackdrop
import com.material3tim.ui.component.miuix.glass.rememberPageBackdrop
import com.material3tim.ui.component.miuix.hyper.CardItem
import com.material3tim.ui.component.miuix.hyper.HyperTopAppBar
import com.material3tim.ui.component.miuix.hyper.HyperTopBarGlassButton
import com.material3tim.ui.component.miuix.hyper.groupedCardItems
import com.material3tim.ui.navigation3.LocalNavigator
import com.material3tim.ui.theme.LocalEnableBlur
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun CustomFeaturesMiuix(custom: ChatCustomizationState) {
    val navigator = LocalNavigator.current
    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    val enableBlur = LocalEnableBlur.current
    val backdrop = rememberPageBackdrop(enableBlur)
    var colorDialogTarget by remember { mutableStateOf(-1) }
    var draftColor by remember { mutableStateOf("") }
    val initialColorHex = if (colorDialogTarget == 0) {
        if (custom.myBubbleColor == 0) "" else formatCustomHexColor(custom.myBubbleColor)
    } else {
        if (custom.otherBubbleColor == 0) "" else formatCustomHexColor(custom.otherBubbleColor)
    }

    CompositionLocalProvider(LocalPageBackdrop provides backdrop) {
        Scaffold(
            topBar = {
                HyperTopAppBar(
                    title = stringResource(R.string.settings_custom_features),
                    isContentScrolled = listState.canScrollBackward,
                    backdrop = backdrop,
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        HyperTopBarGlassButton(onClick = { navigator.pop() }) {
                            Icon(
                                imageVector = MiuixIcons.Symbol.Back.toImageVector(),
                                contentDescription = null,
                                tint = colorScheme.onSurface,
                            )
                        }
                    },
                )
            },
            contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Horizontal),
        ) { innerPadding ->
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxHeight()
                    .scrollEndHaptic()
                    .overScrollVertical()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .then(
                        if (backdrop != null) {
                            Modifier
                                .layerBackdrop(backdrop)
                                .background(colorScheme.surface)
                        } else Modifier
                    )
                    .padding(horizontal = 12.dp),
                contentPadding = innerPadding,
                overscrollEffect = null,
            ) {
                item(key = "cf_title_appearance") {
                    MiuixSectionTitle(stringResource(R.string.custom_section_appearance))
                }
                groupedCardItems(
                    keyPrefix = "cfAppearance",
                    outerTopPadding = 4.dp,
                    outerBottomPadding = 8.dp,
                    outerHorizontalPadding = 0.dp,
                    items = listOf(
                        CardItem("glassMenuScroll") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_glass_menu_scroll),
                                summary = stringResource(R.string.custom_glass_menu_scroll_summary),
                                checked = custom.glassMenuScrollReveal,
                                onCheckedChange = ChatCustomizationStore::setGlassMenuScrollReveal,
                            )
                        },
                        CardItem("homeSearchFollow") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_home_search_follow),
                                summary = stringResource(R.string.custom_home_search_follow_summary),
                                checked = custom.homeSearchFollowList,
                                onCheckedChange = ChatCustomizationStore::setHomeSearchFollowList,
                            )
                        },
                        CardItem("mutedBadgeBlue") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_muted_badge_blue),
                                summary = stringResource(R.string.custom_muted_badge_blue_summary),
                                checked = custom.mutedBadgeMiuixBlue,
                                onCheckedChange = ChatCustomizationStore::setMutedBadgeMiuixBlue,
                            )
                        },
                        CardItem("mutedTextTone") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_muted_text_tone),
                                summary = stringResource(R.string.custom_muted_text_tone_summary),
                                checked = custom.mutedConversationTextTone,
                                onCheckedChange = ChatCustomizationStore::setMutedConversationTextTone,
                            )
                        },
                    ),
                )

                item(key = "cf_title_chat") {
                    MiuixSectionTitle(stringResource(R.string.custom_section_chat))
                }
                groupedCardItems(
                    keyPrefix = "cfChat",
                    outerTopPadding = 4.dp,
                    outerBottomPadding = 8.dp,
                    outerHorizontalPadding = 0.dp,
                    items = listOf(
                        CardItem("showMessageTime") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_show_message_time),
                                summary = stringResource(R.string.custom_show_message_time_summary),
                                checked = custom.showMessageTime,
                                onCheckedChange = ChatCustomizationStore::setShowMessageTime,
                            )
                        },
                        CardItem("hideVoice") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_hide_voice),
                                summary = stringResource(R.string.custom_hide_voice_summary),
                                checked = custom.hideVoiceButton,
                                onCheckedChange = ChatCustomizationStore::setHideVoiceButton,
                            )
                        },
                        CardItem("roleBadge") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_role_badge),
                                summary = stringResource(R.string.custom_role_badge_summary),
                                checked = custom.roleBadgeColored,
                                onCheckedChange = ChatCustomizationStore::setRoleBadgeColored,
                            )
                        },
                        CardItem("panelBlur") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_panel_blur),
                                summary = stringResource(R.string.custom_panel_blur_summary),
                                checked = custom.panelProgressiveBlur,
                                onCheckedChange = ChatCustomizationStore::setPanelProgressiveBlur,
                            )
                        },
                        CardItem("bubbleCorner") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_bubble_corner),
                                summary = stringResource(R.string.custom_bubble_corner_summary),
                                checked = custom.bubbleCornerEnabled,
                                onCheckedChange = ChatCustomizationStore::setBubbleCornerEnabled,
                            )
                        },
                        CardItem("bubbleCornerSlider") {
                            MiuixSliderRow(
                                title = stringResource(R.string.custom_bubble_corner_value),
                                value = custom.bubbleCornerDp,
                                range = 0f..32f,
                                valueText = "${custom.bubbleCornerDp.toInt()}dp",
                                onCommit = ChatCustomizationStore::setBubbleCornerDp,
                            )
                        },
                        CardItem("bubbleColorEnabled") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_bubble_colors),
                                summary = stringResource(R.string.custom_bubble_colors_summary),
                                checked = custom.bubbleColorEnabled,
                                onCheckedChange = ChatCustomizationStore::setBubbleColorEnabled,
                            )
                        },
                        CardItem("myBubbleColor") {
                            ArrowPreference(
                                title = stringResource(R.string.custom_my_bubble_color),
                                summary = if (custom.myBubbleColor == 0) {
                                    stringResource(R.string.custom_bubble_color_default)
                                } else {
                                    formatCustomHexColor(custom.myBubbleColor)
                                },
                                startAction = {
                                    ColorSwatchMiuix(custom.myBubbleColor)
                                },
                                onClick = { colorDialogTarget = 0 },
                            )
                        },
                        CardItem("otherBubbleColor") {
                            ArrowPreference(
                                title = stringResource(R.string.custom_other_bubble_color),
                                summary = if (custom.otherBubbleColor == 0) {
                                    stringResource(R.string.custom_bubble_color_default)
                                } else {
                                    formatCustomHexColor(custom.otherBubbleColor)
                                },
                                startAction = {
                                    ColorSwatchMiuix(custom.otherBubbleColor)
                                },
                                onClick = { colorDialogTarget = 1 },
                            )
                        },
                        CardItem("senderNameStyle") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_sender_name_style),
                                summary = stringResource(R.string.custom_sender_name_style_summary),
                                checked = custom.senderNameStyleEnabled,
                                onCheckedChange = ChatCustomizationStore::setSenderNameStyleEnabled,
                            )
                        },
                        CardItem("senderNameBold") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_bold),
                                checked = custom.senderNameBold,
                                onCheckedChange = ChatCustomizationStore::setSenderNameBold,
                            )
                        },
                        CardItem("senderNameScale") {
                            MiuixSliderRow(
                                title = stringResource(R.string.custom_scale_value),
                                value = custom.senderNameScale,
                                range = 0.8f..1.6f,
                                valueText = "${(custom.senderNameScale * 100).toInt()}%",
                                onCommit = ChatCustomizationStore::setSenderNameScale,
                            )
                        },
                        CardItem("messageTextStyle") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_text_style),
                                summary = stringResource(R.string.custom_text_style_summary),
                                checked = custom.messageTextStyleEnabled,
                                onCheckedChange = ChatCustomizationStore::setMessageTextStyleEnabled,
                            )
                        },
                        CardItem("messageTextBold") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_bold),
                                checked = custom.messageTextBold,
                                onCheckedChange = ChatCustomizationStore::setMessageTextBold,
                            )
                        },
                        CardItem("messageTextScale") {
                            MiuixSliderRow(
                                title = stringResource(R.string.custom_scale_value),
                                value = custom.messageTextScale,
                                range = 0.8f..1.5f,
                                valueText = "${(custom.messageTextScale * 100).toInt()}%",
                                onCommit = ChatCustomizationStore::setMessageTextScale,
                            )
                        },
                        CardItem("emojiHeight") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_emoji_height),
                                summary = stringResource(R.string.custom_emoji_height_summary),
                                checked = custom.emojiHeightEnabled,
                                onCheckedChange = ChatCustomizationStore::setEmojiHeightEnabled,
                            )
                        },
                        CardItem("emojiHeightSlider") {
                            MiuixSliderRow(
                                title = stringResource(R.string.custom_emoji_height),
                                value = custom.emojiHeightDp,
                                range = 180f..600f,
                                valueText = "${custom.emojiHeightDp.toInt()}dp",
                                onCommit = ChatCustomizationStore::setEmojiHeightDp,
                            )
                        },
                    ),
                )

                item(key = "cf_title_emoji") {
                    MiuixSectionTitle(stringResource(R.string.custom_section_emoji_entries))
                }
                groupedCardItems(
                    keyPrefix = "cfEmoji",
                    outerTopPadding = 4.dp,
                    outerBottomPadding = 8.dp,
                    outerHorizontalPadding = 0.dp,
                    items = listOf(
                        CardItem("emojiEntryEmoji") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_emoji_entry_emoji),
                                checked = custom.emojiTabEmojiVisible,
                                onCheckedChange = ChatCustomizationStore::setEmojiTabEmojiVisible,
                            )
                        },
                        CardItem("emojiEntryStickers") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_emoji_entry_stickers),
                                checked = custom.emojiTabStickersVisible,
                                onCheckedChange = ChatCustomizationStore::setEmojiTabStickersVisible,
                            )
                        },
                        CardItem("stickerFav") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_emoji_entry_favorites),
                                checked = custom.stickerTabFavoritesVisible,
                                onCheckedChange = ChatCustomizationStore::setStickerTabFavoritesVisible,
                            )
                        },
                        CardItem("stickerAll") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_emoji_entry_all_packs),
                                checked = custom.stickerTabAllPacksVisible,
                                onCheckedChange = ChatCustomizationStore::setStickerTabAllPacksVisible,
                            )
                        },
                    ),
                )

                item(key = "cf_title_menu") {
                    MiuixSectionTitle(stringResource(R.string.custom_section_message_menu))
                }
                groupedCardItems(
                    keyPrefix = "cfMenu",
                    outerTopPadding = 4.dp,
                    outerBottomPadding = 8.dp,
                    outerHorizontalPadding = 0.dp,
                    items = listOf(
                        CardItem("messageMenuCustom") {
                            SwitchPreference(
                                title = stringResource(R.string.custom_message_menu_custom),
                                summary = stringResource(R.string.custom_message_menu_custom_summary),
                                checked = custom.messageMenuCustomEnabled,
                                onCheckedChange = ChatCustomizationStore::setMessageMenuCustomEnabled,
                            )
                        },
                    ) + menuActionCardsMiuix(custom),
                )

                item(key = "cf_bottom_padding") {
                    Spacer(
                        Modifier.height(
                            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp
                        )
                    )
                }
            }
        }
    }

    GlassInputDialog(
        show = colorDialogTarget >= 0,
        onDismissRequest = { colorDialogTarget = -1 },
        title = stringResource(R.string.custom_color_dialog_title),
        confirmText = stringResource(R.string.save),
        cancelText = stringResource(R.string.cancel),
        onConfirm = { text ->
            val parsed = parseCustomHexColor(text)
            if (parsed != null) {
                if (colorDialogTarget == 0) ChatCustomizationStore.setMyBubbleColor(parsed)
                else ChatCustomizationStore.setOtherBubbleColor(parsed)
            }
            colorDialogTarget = -1
        },
        initialText = initialColorHex,
        placeholder = stringResource(R.string.custom_color_dialog_hint),
        singleLine = true,
        confirmEnabled = parseCustomHexColor(draftColor) != null,
        onTextChange = { draftColor = it },
    )
}

private fun menuActionCardsMiuix(custom: ChatCustomizationState): List<CardItem> {
    val actions = listOf(
        "PLUS_ONE" to R.string.custom_menu_plus_one,
        "COPY" to R.string.custom_menu_copy,
        "FORWARD" to R.string.custom_menu_forward,
        "MULTI_SELECT" to R.string.custom_menu_multi_select,
        "REPLY" to R.string.custom_menu_reply,
        "AT_SENDER" to R.string.custom_menu_at_sender,
        "ADD_TO_FAVORITE" to R.string.custom_menu_add_favorite,
        "RECALL" to R.string.custom_menu_recall,
        "DELETE" to R.string.custom_menu_delete,
    )
    return actions.map { (key, labelRes) ->
        CardItem("menuAction_$key") {
            SwitchPreference(
                title = stringResource(labelRes),
                checked = key !in custom.hiddenMenuActions,
                onCheckedChange = { visible ->
                    ChatCustomizationStore.setMenuActionVisible(key, visible)
                },
            )
        }
    }
}

@Composable
private fun MiuixSectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 12.dp, bottom = 6.dp),
    )
}

@Composable
private fun ColorSwatchMiuix(color: Int) {
    Box(
        modifier = Modifier
            .padding(end = 8.dp)
            .size(20.dp)
            .clip(CircleShape)
            .background(if (color == 0) colorScheme.surfaceVariant else Color(color)),
    )
}

@Composable
private fun MiuixSliderRow(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onCommit: (Float) -> Unit,
) {
    var localValue by remember(value) { mutableFloatStateOf(value.coerceIn(range.start, range.endInclusive)) }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueText,
                fontSize = 13.sp,
                color = colorScheme.onSurfaceVariantSummary,
            )
        }
        Slider(
            value = localValue,
            onValueChange = { localValue = it },
            onValueChangeFinished = { onCommit(localValue) },
            valueRange = range,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
