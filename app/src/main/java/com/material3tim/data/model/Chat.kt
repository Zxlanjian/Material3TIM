package com.material3tim.data.model

import androidx.compose.runtime.Immutable

/** 消息页聊天卡片摘要前的提醒标签（TIM 风格，如 [有人@我] / [有新文件]）。 */
enum class ChatPreviewTag {
    /** [有人@我] */
    AtMe,
    /** [@全体成员] */
    AtAll,
    /** [有新文件] */
    NewFile,
    /** [新的作业] */
    NewHomework,
    /** [群公告] */
    GroupNotice,
    /** [@我的红包] */
    MyRedPacket,
    /** [@我的礼物] */
    MyGift,
    /** [QQ红包] */
    QQRedPacket,
    /** [有人回复我] */
    ReplyMe,
    /** [特别关心] */
    SpecialCare,
    /** [专属红包] */
    ExclusiveRedPacket,
    /** [新朋友] */
    NewFriend,
    /** [关键词提醒] */
    KeywordReminder,
    /** [班级通知] */
    ClassNotice,
    /** [班级打卡] */
    ClassCheckin,
}

/** 会话列表摘要里的一个片段：文字 / 小黄脸静态图 / 超级表情静态图。 */
@Immutable
data class ChatPreviewPart(
    val text: String = "",
    /** 小黄脸静态 PNG 路径 */
    val imagePath: String? = null,
    val isSuperEmoji: Boolean = false,
    val superEmojiLottiePath: String? = null,
    val superEmojiImagePath: String? = null,
    /** 表情描述（无图时作为文本显示） */
    val description: String = "",
)

/**
 * 一条聊天会话（消息页列表项）。第一阶段使用实例数据填充。
 */
@Immutable
data class ChatItem(
    val id: String,
    /** 会话名称：好友昵称 / 群名称 / 服务号名称 */
    val name: String,
    /** 最后一条消息摘要 */
    val lastMessage: String,
    /** 最后消息时间的显示文本，例如 “14:32” / “昨天” / “3月5日” */
    val timeLabel: String,
    val unreadCount: Int = 0,
    val isPinned: Boolean = false,
    val isMuted: Boolean = false,
    val isGroup: Boolean = false,
    /** 头像渐变配色的种子，0..n */
    val avatarSeed: Int = 0,
    /** 群成员数（仅群聊显示） */
    val memberCount: Int = 0,
    /** 在线状态（好友头像右下角的绿点） */
    val isOnline: Boolean = false,
    /** 机器人会话（私聊 bot；IRobotServiceApi.isRobotUin）：名称旁显示机器人图标。 */
    val isRobot: Boolean = false,
    /** 草稿内容（显示在摘要前） */
    val draft: String? = null,
    /** 真实头像本地路径（TIM 进程里由 Kernel 提供，独立 App 为 null → 用首字渐变） */
    val avatarPath: String? = null,
    /** 摘要前的主提醒标签（TIM 消息页：实时事件优先；仅未读时由数据层给出，@我 除外） */
    val previewTag: ChatPreviewTag? = null,
    /** 摘要前的第二个提醒标签（TIM 群聊 highlight.b：实时标签后追加普通事件标签，如 [有新文件] / [群公告]） */
    val previewTagSecondary: ChatPreviewTag? = null,
    /**
     * 该会话存在 @ 我（TIM RecentContactInfo.atType & 4，或完整 recent 对象同源字段）。
     * 与 [previewTag] 分开保存：即使被其它事件标签抢占或 unreadCount=0，也要显示红色 @ 标记并把未读气泡染红。
     */
    val hasAtMe: Boolean = false,
    /** 特别关心会话（TIM RecentContactInfo.specialCareFlag != 0）。 */
    val isSpecialCare: Boolean = false,
    /**
     * 「我的手机 / 我的电脑 / 我的平板」这类 DataLine 设备会话：0=普通会话，
     * 1=手机，2=电脑，3=平板；UI 据此显示设备图标/名称，而不是「QQ用户(0)」。
     */
    val dataLineKind: Int = 0,
    /**
     * 该会话所有 msgBox 事件消息的 seq（如 [有新文件]/[有人回复我]/[群公告] 等，可能多条）。
     * 聊天页「向上箭头」按钮据此与 @我 消息合并，从新到旧逐条跳转。
     */
    val previewEventSeqs: List<Long> = emptyList(),
    /** 摘要的富文本片段（含小黄脸/超级表情）；为空时回退到 [lastMessage]。 */
    val previewParts: List<ChatPreviewPart> = emptyList(),
) {
    val displaySummary: String
        get() = if (draft != null) "[草稿] $draft" else lastMessage

    /** 排序权重：置顶优先，其次按未读、时间（示例数据里时间顺序即列表顺序） */
    val sortKey: Int
        get() = if (isPinned) 0 else 1

    /** 是否显示红色 [有人@我] 标记：@ 位即使 unread=0 也按 TIM 标记显示。 */
    val showAtMeTag: Boolean
        get() = hasAtMe || previewTag == ChatPreviewTag.AtMe ||
            previewTagSecondary == ChatPreviewTag.AtMe

    /** 是否显示特别关心标记（未读时显示，已读/清除未读后随 LiveChats 刷新消失）。 */
    val showSpecialCareTag: Boolean
        get() = unreadCount > 0 && (isSpecialCare ||
            previewTag == ChatPreviewTag.SpecialCare || previewTagSecondary == ChatPreviewTag.SpecialCare)

    /**
     * 摘要实际展示的提醒标签列表（TIM 消息页语义）：
     * - 群聊可同时展示「实时事件标签 + 普通事件标签」（实时在前、普通在后），
     *   例如 [有人@我][群公告]；私聊 / 兜底只展示一个；
     * - 示例数据或旧数据只设置了 hasAtMe / isSpecialCare 时按原约定兜底。
     */
    val displayPreviewTags: List<ChatPreviewTag>
        get() {
            val tags = ArrayList<ChatPreviewTag>(2)
            previewTag?.let { if (it != ChatPreviewTag.SpecialCare || showSpecialCareTag) tags.add(it) }
            previewTagSecondary?.let {
                if ((it != ChatPreviewTag.SpecialCare || showSpecialCareTag) && it !in tags) tags.add(it)
            }
            if (tags.isEmpty()) {
                when {
                    showAtMeTag -> tags.add(ChatPreviewTag.AtMe)
                    showSpecialCareTag -> tags.add(ChatPreviewTag.SpecialCare)
                }
            }
            return tags
        }

    /** 摘要实际展示的主提醒标签（兼容旧调用方）。 */
    val displayPreviewTag: ChatPreviewTag?
        get() = displayPreviewTags.firstOrNull()

    /** 摘要已显示 [特别关心] 时不再在名称旁重复显示；被 @我 等标签抢占时在名称旁补红色「特别关心」标记。 */
    val showSpecialCareTitleBadge: Boolean
        get() = showSpecialCareTag && displayPreviewTags.none { it == ChatPreviewTag.SpecialCare }

    /** 未读数量气泡是否使用红色（@我 / 特别关心）。 */
    val urgentUnread: Boolean
        get() = unreadCount > 0 &&
            (hasAtMe || isSpecialCare ||
                previewTag == ChatPreviewTag.AtMe || previewTag == ChatPreviewTag.SpecialCare ||
                previewTagSecondary == ChatPreviewTag.AtMe || previewTagSecondary == ChatPreviewTag.SpecialCare)
}

/** 联系人列表项。 */
@Immutable
data class ContactItem(
    val id: String,
    val name: String,
    /** 首字母（A-Z / #），用于分组 */
    val letter: Char,
    val signature: String = "",
    val avatarSeed: Int = 0,
    val isOnline: Boolean = false,
    val isVip: Boolean = false,
    /** 真实头像本地路径 */
    val avatarPath: String? = null,
)
