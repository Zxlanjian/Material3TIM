package com.material3tim.ui.screen.settings

import androidx.compose.foundation.layout.fillMaxSize
import com.material3tim.ui.component.miuix.rememberMiuixScaffoldContentPadding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.material3tim.R
import com.material3tim.data.repository.ChatCustomizationState
import com.material3tim.data.repository.ChatCustomizationStore
import com.material3tim.data.repository.formatCustomHexColor
import com.material3tim.ui.component.miuix.glass.GlassInputDialog
import com.material3tim.ui.component.miuix.glass.LocalPageBackdrop
import com.material3tim.ui.component.miuix.glass.rememberPageBackdrop
import com.material3tim.ui.component.miuix.hyper.CardItem
import com.material3tim.ui.component.miuix.hyper.HyperTopAppBar
import com.material3tim.ui.component.miuix.hyper.HyperTopBarGlassButton
import com.material3tim.ui.component.miuix.hyper.groupedCardItems
import com.material3tim.ui.navigation3.LocalNavigator
import com.material3tim.ui.theme.LocalEnableBlur
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.ColorPalette
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.overlay.OverlayDialog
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
    val isOs4 = LocalEnableBlur.current
    val backdrop = rememberPageBackdrop(isOs4)
    var colorDialogTarget by remember { mutableStateOf(-1) }
    var editingSlider by remember { mutableStateOf<CustomSliderKind?>(null) }

    CompositionLocalProvider(LocalPageBackdrop provides backdrop) {
        Scaffold(
            topBar = {
                if (isOs4) {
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
                } else {
                    SmallTopAppBar(
                        title = stringResource(R.string.settings_custom_features),
                        navigationIcon = {
                            IconButton(onClick = { navigator.pop() }) {
                                Icon(
                                    imageVector = MiuixIcons.Symbol.Back.toImageVector(),
                                    contentDescription = null,
                                    tint = colorScheme.onSurface,
                                )
                            }
                        },
                    )
                }
            },
            contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Horizontal),
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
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
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxHeight()
                        .scrollEndHaptic()
                        .overScrollVertical()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = rememberMiuixScaffoldContentPadding(innerPadding, extraStart = 12.dp, extraEnd = 12.dp),
                    overscrollEffect = null,
                ) {
                    item(key = "cf_title_appearance") {
                        MiuixSectionTitle(stringResource(R.string.custom_section_appearance))
                    }
                    customCardItems(
                        keyPrefix = "cfAppearance",
                        os4 = isOs4,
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
                    customCardItems(
                        keyPrefix = "cfChat",
                        os4 = isOs4,
                        items = listOf(
                            CardItem("showMessageTime") {
                                SwitchPreference(
                                    title = stringResource(R.string.custom_show_message_time),
                                    summary = stringResource(R.string.custom_show_message_time_summary),
                                    checked = custom.showMessageTime,
                                    onCheckedChange = ChatCustomizationStore::setShowMessageTime,
                                )
                            },
                            CardItem("galleryPickerSystemDefault") {
                                SwitchPreference(
                                    title = stringResource(R.string.custom_gallery_picker_system),
                                    summary = stringResource(R.string.custom_gallery_picker_system_summary),
                                    checked = custom.galleryPickerSystemDefault,
                                    onCheckedChange = ChatCustomizationStore::setGalleryPickerSystemDefault,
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
                            CardItem("imageGallerySwipe") {
                                SwitchPreference(
                                    title = stringResource(R.string.custom_image_gallery_swipe),
                                    summary = stringResource(R.string.custom_image_gallery_swipe_summary),
                                    checked = custom.imageGallerySwipe,
                                    onCheckedChange = ChatCustomizationStore::setImageGallerySwipe,
                                )
                            },
                            CardItem("pokeAvatar") {
                                SwitchPreference(
                                    title = stringResource(R.string.custom_poke_avatar),
                                    summary = stringResource(R.string.custom_poke_avatar_summary),
                                    checked = custom.pokeAvatarDoubleTap,
                                    onCheckedChange = ChatCustomizationStore::setPokeAvatarDoubleTap,
                                )
                            },
                            CardItem("pokeGrayText") {
                                SwitchPreference(
                                    title = stringResource(R.string.custom_poke_gray_text),
                                    summary = stringResource(R.string.custom_poke_gray_text_summary),
                                    checked = custom.showPokeGrayText,
                                    onCheckedChange = ChatCustomizationStore::setShowPokeGrayText,
                                )
                            },
                            CardItem("recallReedit") {
                                SwitchPreference(
                                    title = stringResource(R.string.custom_recall_reedit),
                                    summary = stringResource(R.string.custom_recall_reedit_summary),
                                    checked = custom.recallReedit,
                                    onCheckedChange = ChatCustomizationStore::setRecallReedit,
                                )
                            },
                            CardItem("antiRecall") {
                                SwitchPreference(
                                    title = stringResource(R.string.custom_anti_recall),
                                    summary = stringResource(R.string.custom_anti_recall_summary),
                                    checked = custom.antiRecall,
                                    onCheckedChange = ChatCustomizationStore::setAntiRecall,
                                )
                            },
                            CardItem("showOnlineInGroup") {
                                SwitchPreference(
                                    title = stringResource(R.string.custom_show_online_in_group),
                                    summary = stringResource(R.string.custom_show_online_in_group_summary),
                                    checked = custom.showOnlineInGroup,
                                    onCheckedChange = ChatCustomizationStore::setShowOnlineInGroup,
                                )
                            },
                            CardItem("messageListPullIme") {
                                SwitchPreference(
                                    title = stringResource(R.string.custom_message_list_pull_ime),
                                    summary = stringResource(R.string.custom_message_list_pull_ime_summary),
                                    checked = custom.messageListPullIme,
                                    onCheckedChange = ChatCustomizationStore::setMessageListPullIme,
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
                                    kind = CustomSliderKind.BubbleCorner,
                                    custom = custom,
                                    onCommit = ChatCustomizationStore::setBubbleCornerDp,
                                    onEdit = { editingSlider = CustomSliderKind.BubbleCorner },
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
                                    startAction = { ColorSwatchMiuix(custom.myBubbleColor) },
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
                                    startAction = { ColorSwatchMiuix(custom.otherBubbleColor) },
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
                            CardItem("senderNameColor") {
                                ArrowPreference(
                                    title = stringResource(R.string.custom_sender_name_color),
                                    summary = if (custom.senderNameColor == 0) {
                                        stringResource(R.string.custom_bubble_color_default)
                                    } else {
                                        formatCustomHexColor(custom.senderNameColor)
                                    },
                                    startAction = { ColorSwatchMiuix(custom.senderNameColor) },
                                    onClick = { colorDialogTarget = 2 },
                                )
                            },
                            CardItem("senderNameScale") {
                                MiuixSliderRow(
                                    kind = CustomSliderKind.SenderNameScale,
                                    custom = custom,
                                    onCommit = ChatCustomizationStore::setSenderNameScale,
                                    onEdit = { editingSlider = CustomSliderKind.SenderNameScale },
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
                                    kind = CustomSliderKind.MessageTextScale,
                                    custom = custom,
                                    onCommit = ChatCustomizationStore::setMessageTextScale,
                                    onEdit = { editingSlider = CustomSliderKind.MessageTextScale },
                                )
                            },
                            CardItem("forwardCardScale") {
                                MiuixSliderRow(
                                    kind = CustomSliderKind.ForwardCardScale,
                                    custom = custom,
                                    onCommit = ChatCustomizationStore::setForwardCardScale,
                                    onEdit = { editingSlider = CustomSliderKind.ForwardCardScale },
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
                                    kind = CustomSliderKind.EmojiHeight,
                                    custom = custom,
                                    onCommit = ChatCustomizationStore::setEmojiHeightDp,
                                    onEdit = { editingSlider = CustomSliderKind.EmojiHeight },
                                )
                            },
                        ),
                    )

                    item(key = "cf_title_emoji") {
                        MiuixSectionTitle(stringResource(R.string.custom_section_emoji_entries))
                    }
                    customCardItems(
                        keyPrefix = "cfEmoji",
                        os4 = isOs4,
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
                    customCardItems(
                        keyPrefix = "cfMenu",
                        os4 = isOs4,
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
    }

    // 颜色选择面板（MIUIX ColorPalette）：OS4 用 GlassDialog，OS3 用 OverlayDialog。
    val colorInitial = when (colorDialogTarget) {
        0 -> custom.myBubbleColor.takeIf { it != 0 } ?: 0xFF3482FF.toInt()
        1 -> custom.otherBubbleColor.takeIf { it != 0 } ?: 0xFFE8E8E8.toInt()
        2 -> custom.senderNameColor.takeIf { it != 0 } ?: 0xFF8A8A8A.toInt()
        else -> 0xFF3482FF.toInt()
    }
    val colorTitle = when (colorDialogTarget) {
        0 -> stringResource(R.string.custom_my_bubble_color)
        1 -> stringResource(R.string.custom_other_bubble_color)
        2 -> stringResource(R.string.custom_sender_name_color)
        else -> ""
    }
    MiuixColorPickerDialog(
        os4 = isOs4,
        show = colorDialogTarget >= 0,
        title = colorTitle,
        initialArgb = colorInitial,
        onDismissRequest = { colorDialogTarget = -1 },
        onConfirm = { argb ->
            val target = colorDialogTarget
            when (target) {
                0 -> ChatCustomizationStore.setMyBubbleColor(argb)
                1 -> ChatCustomizationStore.setOtherBubbleColor(argb)
                2 -> ChatCustomizationStore.setSenderNameColor(argb)
            }
            colorDialogTarget = -1
        },
    )

    // 滑动条数值手动输入
    val editingKind = editingSlider
    val sliderTitle = if (editingKind != null) stringResource(editingKind.titleRes()) else ""
    MiuixSliderEditDialog(
        os4 = isOs4,
        show = editingKind != null,
        title = sliderTitle,
        initialText = editingKind?.editInitialText(custom).orEmpty(),
        validate = { text -> editingKind?.parseEditedValue(text) != null },
        onDismissRequest = { editingSlider = null },
        onConfirm = { text ->
            val kind = editingSlider
            if (kind != null) {
                kind.parseEditedValue(text)?.let { kind.applyEditedValue(it) }
            }
            editingSlider = null
        },
    )
}

private fun LazyListScope.customCardItems(
    keyPrefix: String,
    os4: Boolean,
    items: List<CardItem>,
) {
    if (items.isEmpty()) return
    if (os4) {
        groupedCardItems(
            keyPrefix = keyPrefix,
            outerTopPadding = 4.dp,
            outerBottomPadding = 8.dp,
            outerHorizontalPadding = 0.dp,
            items = items,
        )
    } else {
        items.forEachIndexed { index, cardItem ->
            item(key = "$keyPrefix:$index:${cardItem.key}") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    insideMargin = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                ) {
                    cardItem.content.invoke(this)
                }
            }
        }
    }
}

@Composable
private fun MiuixColorPickerDialog(
    os4: Boolean,
    show: Boolean,
    title: String,
    initialArgb: Int,
    onDismissRequest: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var selectedColor by remember(show) { mutableStateOf(Color(initialArgb or 0xFF000000.toInt())) }
    val content: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            ColorPalette(
                color = selectedColor,
                onColorChanged = { selectedColor = it },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = formatCustomHexColor(selectedColor.toArgb()),
                fontSize = 13.sp,
                color = colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
    if (os4) {
        GlassDialog(
            show = show,
            onDismissRequest = onDismissRequest,
            backdrop = LocalPageBackdrop.current,
            title = title,
        ) {
            content()
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
            ) {
                GlassDialogButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = stringResource(R.string.cancel), style = top.yukonga.miuix.kmp.theme.MiuixTheme.textStyles.button)
                }
                GlassDialogButton(
                    onClick = { onConfirm(selectedColor.toArgb() or 0xFF000000.toInt()) },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Primary,
                ) {
                    Text(text = stringResource(R.string.save), style = top.yukonga.miuix.kmp.theme.MiuixTheme.textStyles.button)
                }
            }
        }
    } else {
        OverlayDialog(
            show = show,
            title = title,
            onDismissRequest = onDismissRequest,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
                ) {
                    TextButton(text = stringResource(R.string.cancel), onClick = onDismissRequest)
                    TextButton(
                        text = stringResource(R.string.save),
                        onClick = { onConfirm(selectedColor.toArgb() or 0xFF000000.toInt()) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MiuixSliderEditDialog(
    os4: Boolean,
    show: Boolean,
    title: String,
    initialText: String,
    validate: (String) -> Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    if (os4) {
        var text by remember(show) { mutableStateOf(initialText) }
        GlassInputDialog(
            show = show,
            onDismissRequest = onDismissRequest,
            title = title,
            confirmText = stringResource(R.string.save),
            cancelText = stringResource(R.string.cancel),
            onConfirm = onConfirm,
            initialText = initialText,
            placeholder = stringResource(R.string.custom_slider_edit_hint),
            singleLine = true,
            confirmEnabled = validate(text),
            onTextChange = { text = it },
        )
    } else {
        var text by remember(show) { mutableStateOf(initialText) }
        OverlayDialog(
            show = show,
            title = title,
            onDismissRequest = onDismissRequest,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                TextField(
                    value = text,
                    onValueChange = { text = it },
                    label = stringResource(R.string.custom_slider_edit_hint),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
                ) {
                    TextButton(text = stringResource(R.string.cancel), onClick = onDismissRequest)
                    TextButton(
                        text = stringResource(R.string.save),
                        onClick = { onConfirm(text) },
                        enabled = validate(text),
                    )
                }
            }
        }
    }
}

private fun menuActionCardsMiuix(custom: ChatCustomizationState): List<CardItem> {
    val actions = listOf(
        "PLUS_ONE" to R.string.custom_menu_plus_one,
        "COPY" to R.string.custom_menu_copy,
        "COPY_IMAGE" to R.string.custom_menu_copy_image,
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
    kind: CustomSliderKind,
    custom: ChatCustomizationState,
    onCommit: (Float) -> Unit,
    onEdit: () -> Unit,
) {
    val range = kind.range()
    val value = kind.value(custom).coerceIn(range.start, range.endInclusive)
    var localValue by remember(value) { mutableFloatStateOf(value) }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(kind.titleRes()),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = kind.displayValue(custom),
                fontSize = 13.sp,
                color = colorScheme.primary,
            )
        }
        Spacer(Modifier.height(4.dp))
        Slider(
            value = localValue,
            onValueChange = { localValue = it },
            onValueChangeFinished = { onCommit(localValue) },
            valueRange = range,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
