package com.material3tim.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import androidx.core.content.edit
import com.material3tim.appContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 「我的 → 设置 → 自定义功能」的全部开关与参数。
 *
 * 与 [SettingsRepositoryImpl] 共用同一个 `settings` SharedPreferences，避免跨进程/备份口径分裂；
 * 这里用 StateFlow 单独暴露，聊天页与设置页都能即时响应。
 */
@Immutable
data class ChatCustomizationState(
    /** 开启顶栏底栏模糊时，顶栏菜单圆形液态玻璃恢复 MIUIX 默认的滚动上滑显示（内容滚动后才浮起圆形玻璃）。 */
    val glassMenuScrollReveal: Boolean = true,
    /** 消息页搜索栏不再固定顶栏，改为作为列表首项跟随消息卡片一起滚动。 */
    val homeSearchFollowList: Boolean = true,
    /** 免打扰未读气泡使用 MIUIX 蓝（#3482FF），不再用灰色 secondaryContainer。 */
    val mutedBadgeMiuixBlue: Boolean = true,
    /** 免打扰会话：无新消息时文字淡灰，有新消息时文字深灰。 */
    val mutedConversationTextTone: Boolean = true,
    /** 显示消息时间标签（关闭后只保留 +1 标记）。 */
    val showMessageTime: Boolean = true,
    /** 聊天页「相册」使用系统默认相册（ACTION_GET_CONTENT）；关闭时使用系统原生照片选择器。 */
    val galleryPickerSystemDefault: Boolean = false,
    /** 自定义消息气泡圆角。 */
    val bubbleCornerEnabled: Boolean = false,
    val bubbleCornerDp: Float = 24f,
    /** 隐藏输入栏左侧语音按钮。 */
    val hideVoiceButton: Boolean = false,
    /** 表情面板四个入口分别控制显隐。 */
    val emojiTabEmojiVisible: Boolean = true,
    val emojiTabStickersVisible: Boolean = true,
    val stickerTabFavoritesVisible: Boolean = true,
    val stickerTabAllPacksVisible: Boolean = true,
    /** 自定义表情选择页高度。 */
    val emojiHeightEnabled: Boolean = false,
    val emojiHeightDp: Float = 280f,
    /** 自定义我的 / 对方消息气泡颜色（0 = 跟随主题）。 */
    val bubbleColorEnabled: Boolean = false,
    val myBubbleColor: Int = 0,
    val otherBubbleColor: Int = 0,
    /** 聊天页发送者昵称加粗 / 放大。 */
    val senderNameStyleEnabled: Boolean = false,
    val senderNameBold: Boolean = false,
    val senderNameScale: Float = 1f,
    /** 自定义发送者昵称颜色（0 = 跟随主题）。 */
    val senderNameColor: Int = 0,
    /** 消息正文大小与粗细。 */
    val messageTextStyleEnabled: Boolean = false,
    val messageTextBold: Boolean = false,
    val messageTextScale: Float = 1f,
    /** 合并转发消息卡片大小缩放（0.7–1.4 倍，1 为默认）。 */
    val forwardCardScale: Float = 1f,
    /** 管理员 / 群主头衔着色：管理员绿色、群主金色。 */
    val roleBadgeColored: Boolean = true,
    /** 同一发送者连续图片支持左右滑动查看上一张/下一张。 */
    val imageGallerySwipe: Boolean = true,
    /** 双击头像戳一戳。 */
    val pokeAvatarDoubleTap: Boolean = true,
    /** 显示戳一戳灰字。 */
    val showPokeGrayText: Boolean = true,
    /** 撤回自己消息后，点击撤回提示可把原消息（文本/图片）恢复到输入框继续编辑。 */
    val recallReedit: Boolean = true,
    /** 防撤回消息：保留原消息，点击「已撤回」可回到原消息。 */
    val antiRecall: Boolean = true,
    /** 群聊内（聊天顶栏/聊天信息/群成员资料）显示在线状态。 */
    val showOnlineInGroup: Boolean = false,
    /** 消息页（聊天记录列表）上滑可呼出输入法。 */
    val messageListPullIme: Boolean = true,
    /** 自定义消息长按菜单内容：hiddenMenuActions 存被关闭的动作名。 */
    val messageMenuCustomEnabled: Boolean = false,
    val hiddenMenuActions: Set<String> = emptySet(),
)

object ChatCustomizationStore {
    private const val SETTINGS_PREFS = "settings"

    private const val KEY_GLASS_MENU_SCROLL_REVEAL = "chat_custom_glass_menu_scroll_reveal"
    private const val KEY_HOME_SEARCH_FOLLOW_LIST = "chat_custom_home_search_follow_list"
    private const val KEY_MUTED_BADGE_MIUIX_BLUE = "chat_custom_muted_badge_miuix_blue"
    private const val KEY_MUTED_CONVERSATION_TEXT_TONE = "chat_custom_muted_conversation_text_tone"
    private const val KEY_SHOW_MESSAGE_TIME = "chat_custom_show_message_time"
    private const val KEY_GALLERY_PICKER_SYSTEM_DEFAULT = "chat_custom_gallery_picker_system_default"
    private const val KEY_BUBBLE_CORNER_ENABLED = "chat_custom_bubble_corner_enabled"
    private const val KEY_BUBBLE_CORNER_DP = "chat_custom_bubble_corner_dp"
    private const val KEY_HIDE_VOICE_BUTTON = "chat_custom_hide_voice_button"
    private const val KEY_EMOJI_TAB_EMOJI_VISIBLE = "chat_custom_emoji_tab_emoji_visible"
    private const val KEY_EMOJI_TAB_STICKERS_VISIBLE = "chat_custom_emoji_tab_stickers_visible"
    private const val KEY_STICKER_TAB_FAVORITES_VISIBLE = "chat_custom_sticker_tab_favorites_visible"
    private const val KEY_STICKER_TAB_ALL_PACKS_VISIBLE = "chat_custom_sticker_tab_all_packs_visible"
    private const val KEY_EMOJI_HEIGHT_ENABLED = "chat_custom_emoji_height_enabled"
    private const val KEY_EMOJI_HEIGHT_DP = "chat_custom_emoji_height_dp"
    private const val KEY_BUBBLE_COLOR_ENABLED = "chat_custom_bubble_color_enabled"
    private const val KEY_MY_BUBBLE_COLOR = "chat_custom_my_bubble_color"
    private const val KEY_OTHER_BUBBLE_COLOR = "chat_custom_other_bubble_color"
    private const val KEY_SENDER_NAME_STYLE_ENABLED = "chat_custom_sender_name_style_enabled"
    private const val KEY_SENDER_NAME_BOLD = "chat_custom_sender_name_bold"
    private const val KEY_SENDER_NAME_SCALE = "chat_custom_sender_name_scale"
    private const val KEY_SENDER_NAME_COLOR = "chat_custom_sender_name_color"
    private const val KEY_IMAGE_GALLERY_SWIPE = "chat_custom_image_gallery_swipe"
    private const val KEY_POKE_AVATAR_DOUBLE_TAP = "chat_custom_poke_avatar_double_tap"
    private const val KEY_SHOW_POKE_GRAY_TEXT = "chat_custom_show_poke_gray_text"
    private const val KEY_RECALL_REEDIT = "chat_custom_recall_reedit"
    private const val KEY_ANTI_RECALL = "chat_custom_anti_recall"
    private const val KEY_SHOW_ONLINE_IN_GROUP = "chat_custom_show_online_in_group"
    private const val KEY_MESSAGE_LIST_PULL_IME = "chat_custom_message_list_pull_ime"
    private const val KEY_MESSAGE_TEXT_STYLE_ENABLED = "chat_custom_message_text_style_enabled"
    private const val KEY_MESSAGE_TEXT_BOLD = "chat_custom_message_text_bold"
    private const val KEY_MESSAGE_TEXT_SCALE = "chat_custom_message_text_scale"
    private const val KEY_FORWARD_CARD_SCALE = "chat_custom_forward_card_scale"
    private const val KEY_ROLE_BADGE_COLORED = "chat_custom_role_badge_colored"
    private const val KEY_MESSAGE_MENU_CUSTOM_ENABLED = "chat_custom_message_menu_enabled"
    private const val KEY_HIDDEN_MENU_ACTIONS = "chat_custom_hidden_menu_actions"

    private val prefs: SharedPreferences by lazy {
        appContext().getSharedPreferences(SETTINGS_PREFS, Context.MODE_PRIVATE)
    }

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<ChatCustomizationState> = _state.asStateFlow()

    private fun loadState(): ChatCustomizationState {
        val p = prefs
        return ChatCustomizationState(
            glassMenuScrollReveal = p.getBoolean(KEY_GLASS_MENU_SCROLL_REVEAL, true),
            homeSearchFollowList = p.getBoolean(KEY_HOME_SEARCH_FOLLOW_LIST, true),
            mutedBadgeMiuixBlue = p.getBoolean(KEY_MUTED_BADGE_MIUIX_BLUE, true),
            mutedConversationTextTone = p.getBoolean(KEY_MUTED_CONVERSATION_TEXT_TONE, true),
            showMessageTime = p.getBoolean(KEY_SHOW_MESSAGE_TIME, true),
            galleryPickerSystemDefault = p.getBoolean(KEY_GALLERY_PICKER_SYSTEM_DEFAULT, false),
            bubbleCornerEnabled = p.getBoolean(KEY_BUBBLE_CORNER_ENABLED, false),
            bubbleCornerDp = p.getFloat(KEY_BUBBLE_CORNER_DP, 24f).coerceIn(0f, 32f),
            hideVoiceButton = p.getBoolean(KEY_HIDE_VOICE_BUTTON, false),
            emojiTabEmojiVisible = p.getBoolean(KEY_EMOJI_TAB_EMOJI_VISIBLE, true),
            emojiTabStickersVisible = p.getBoolean(KEY_EMOJI_TAB_STICKERS_VISIBLE, true),
            stickerTabFavoritesVisible = p.getBoolean(KEY_STICKER_TAB_FAVORITES_VISIBLE, true),
            stickerTabAllPacksVisible = p.getBoolean(KEY_STICKER_TAB_ALL_PACKS_VISIBLE, true),
            emojiHeightEnabled = p.getBoolean(KEY_EMOJI_HEIGHT_ENABLED, false),
            emojiHeightDp = p.getFloat(KEY_EMOJI_HEIGHT_DP, 280f).coerceIn(180f, 600f),
            bubbleColorEnabled = p.getBoolean(KEY_BUBBLE_COLOR_ENABLED, false),
            myBubbleColor = p.getInt(KEY_MY_BUBBLE_COLOR, 0),
            otherBubbleColor = p.getInt(KEY_OTHER_BUBBLE_COLOR, 0),
            senderNameStyleEnabled = p.getBoolean(KEY_SENDER_NAME_STYLE_ENABLED, false),
            senderNameBold = p.getBoolean(KEY_SENDER_NAME_BOLD, false),
            senderNameScale = p.getFloat(KEY_SENDER_NAME_SCALE, 1f).coerceIn(0.8f, 1.6f),
            senderNameColor = p.getInt(KEY_SENDER_NAME_COLOR, 0),
            messageTextStyleEnabled = p.getBoolean(KEY_MESSAGE_TEXT_STYLE_ENABLED, false),
            messageTextBold = p.getBoolean(KEY_MESSAGE_TEXT_BOLD, false),
            messageTextScale = p.getFloat(KEY_MESSAGE_TEXT_SCALE, 1f).coerceIn(0.8f, 1.5f),
            forwardCardScale = p.getFloat(KEY_FORWARD_CARD_SCALE, 1f).coerceIn(0.7f, 1.4f),
            roleBadgeColored = p.getBoolean(KEY_ROLE_BADGE_COLORED, true),
            imageGallerySwipe = p.getBoolean(KEY_IMAGE_GALLERY_SWIPE, true),
            pokeAvatarDoubleTap = p.getBoolean(KEY_POKE_AVATAR_DOUBLE_TAP, true),
            showPokeGrayText = p.getBoolean(KEY_SHOW_POKE_GRAY_TEXT, true),
            recallReedit = p.getBoolean(KEY_RECALL_REEDIT, true),
            antiRecall = p.getBoolean(KEY_ANTI_RECALL, true),
            showOnlineInGroup = p.getBoolean(KEY_SHOW_ONLINE_IN_GROUP, false),
            messageListPullIme = p.getBoolean(KEY_MESSAGE_LIST_PULL_IME, true),
            messageMenuCustomEnabled = p.getBoolean(KEY_MESSAGE_MENU_CUSTOM_ENABLED, false),
            hiddenMenuActions = p.getStringSet(KEY_HIDDEN_MENU_ACTIONS, null)?.toSet() ?: emptySet(),
        )
    }

    private fun update(block: SharedPreferences.Editor.() -> Unit) {
        prefs.edit { block() }
        _state.value = loadState()
    }

    fun setGlassMenuScrollReveal(value: Boolean) = update { putBoolean(KEY_GLASS_MENU_SCROLL_REVEAL, value) }
    fun setHomeSearchFollowList(value: Boolean) = update { putBoolean(KEY_HOME_SEARCH_FOLLOW_LIST, value) }
    fun setMutedBadgeMiuixBlue(value: Boolean) = update { putBoolean(KEY_MUTED_BADGE_MIUIX_BLUE, value) }
    fun setMutedConversationTextTone(value: Boolean) =
        update { putBoolean(KEY_MUTED_CONVERSATION_TEXT_TONE, value) }
    fun setShowMessageTime(value: Boolean) = update { putBoolean(KEY_SHOW_MESSAGE_TIME, value) }
    fun setGalleryPickerSystemDefault(value: Boolean) =
        update { putBoolean(KEY_GALLERY_PICKER_SYSTEM_DEFAULT, value) }
    fun setBubbleCornerEnabled(value: Boolean) = update { putBoolean(KEY_BUBBLE_CORNER_ENABLED, value) }
    fun setBubbleCornerDp(value: Float) =
        update { putFloat(KEY_BUBBLE_CORNER_DP, value.coerceIn(0f, 32f)) }
    fun setHideVoiceButton(value: Boolean) = update { putBoolean(KEY_HIDE_VOICE_BUTTON, value) }
    fun setEmojiTabEmojiVisible(value: Boolean) =
        update { putBoolean(KEY_EMOJI_TAB_EMOJI_VISIBLE, value) }
    fun setEmojiTabStickersVisible(value: Boolean) =
        update { putBoolean(KEY_EMOJI_TAB_STICKERS_VISIBLE, value) }
    fun setStickerTabFavoritesVisible(value: Boolean) =
        update { putBoolean(KEY_STICKER_TAB_FAVORITES_VISIBLE, value) }
    fun setStickerTabAllPacksVisible(value: Boolean) =
        update { putBoolean(KEY_STICKER_TAB_ALL_PACKS_VISIBLE, value) }
    fun setEmojiHeightEnabled(value: Boolean) =
        update { putBoolean(KEY_EMOJI_HEIGHT_ENABLED, value) }
    fun setEmojiHeightDp(value: Float) =
        update { putFloat(KEY_EMOJI_HEIGHT_DP, value.coerceIn(180f, 600f)) }
    fun setBubbleColorEnabled(value: Boolean) =
        update { putBoolean(KEY_BUBBLE_COLOR_ENABLED, value) }
    fun setMyBubbleColor(value: Int) = update { putInt(KEY_MY_BUBBLE_COLOR, value) }
    fun setOtherBubbleColor(value: Int) = update { putInt(KEY_OTHER_BUBBLE_COLOR, value) }
    fun setSenderNameStyleEnabled(value: Boolean) =
        update { putBoolean(KEY_SENDER_NAME_STYLE_ENABLED, value) }
    fun setSenderNameBold(value: Boolean) = update { putBoolean(KEY_SENDER_NAME_BOLD, value) }
    fun setSenderNameScale(value: Float) =
        update { putFloat(KEY_SENDER_NAME_SCALE, value.coerceIn(0.8f, 1.6f)) }
    fun setSenderNameColor(value: Int) = update { putInt(KEY_SENDER_NAME_COLOR, value) }
    fun setImageGallerySwipe(value: Boolean) = update { putBoolean(KEY_IMAGE_GALLERY_SWIPE, value) }
    fun setPokeAvatarDoubleTap(value: Boolean) =
        update { putBoolean(KEY_POKE_AVATAR_DOUBLE_TAP, value) }
    fun setShowPokeGrayText(value: Boolean) = update { putBoolean(KEY_SHOW_POKE_GRAY_TEXT, value) }
    fun setRecallReedit(value: Boolean) = update { putBoolean(KEY_RECALL_REEDIT, value) }
    fun setAntiRecall(value: Boolean) = update { putBoolean(KEY_ANTI_RECALL, value) }
    fun setShowOnlineInGroup(value: Boolean) =
        update { putBoolean(KEY_SHOW_ONLINE_IN_GROUP, value) }
    fun setMessageListPullIme(value: Boolean) =
        update { putBoolean(KEY_MESSAGE_LIST_PULL_IME, value) }
    fun setMessageTextStyleEnabled(value: Boolean) =
        update { putBoolean(KEY_MESSAGE_TEXT_STYLE_ENABLED, value) }
    fun setMessageTextBold(value: Boolean) = update { putBoolean(KEY_MESSAGE_TEXT_BOLD, value) }
    fun setMessageTextScale(value: Float) =
        update { putFloat(KEY_MESSAGE_TEXT_SCALE, value.coerceIn(0.8f, 1.5f)) }
    fun setForwardCardScale(value: Float) =
        update { putFloat(KEY_FORWARD_CARD_SCALE, value.coerceIn(0.7f, 1.4f)) }
    fun setRoleBadgeColored(value: Boolean) = update { putBoolean(KEY_ROLE_BADGE_COLORED, value) }
    fun setMessageMenuCustomEnabled(value: Boolean) =
        update { putBoolean(KEY_MESSAGE_MENU_CUSTOM_ENABLED, value) }
    fun setMenuActionVisible(actionKey: String, visible: Boolean) {
        val current = _state.value.hiddenMenuActions
        val next = if (visible) current - actionKey else current + actionKey
        update { putStringSet(KEY_HIDDEN_MENU_ACTIONS, next) }
    }
}

/** 把 `#RRGGBB` / `#AARRGGBB` 解析为 ARGB Int；非法返回 null。`#RRGGBB` 补满不透明。 */
fun parseCustomHexColor(input: String): Int? {
    val raw = input.trim().removePrefix("#")
    if (raw.length != 6 && raw.length != 8) return null
    if (!raw.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
    val value = raw.toLong(16).toInt()
    return if (raw.length == 6) value or 0xFF000000.toInt() else value
}

/** 把 ARGB Int 格式化为 `#RRGGBB`（省略不透明 alpha）。 */
fun formatCustomHexColor(argb: Int): String = "#%06X".format(argb and 0xFFFFFF)
