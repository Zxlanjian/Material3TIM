package com.material3tim.data.model

/**
 * 占位显示名：这些值不是真实昵称，不能展示给用户（否则会出现「名称显示 QQ 号」）。
 * 含 bridge 兜底名与服务器默认备注。
 */
private val PlaceholderDisplayNames = setOf(
    "我",
    "TIM 用户",
    "TIM用户",
    "对方",
    "QQ用户",
    "QQ User",
)

/**
 * 判断 [raw] 是否是不能作为显示名的占位值：
 * 空串、纯数字（QQ 号 / uin）、`u_` 开头的内核 uid、等于任一 [ids]（uin/uid/timId）、
 * 或「我 / TIM 用户 / 对方」等占位文案。
 */
internal fun isPlaceholderDisplayName(raw: String?, vararg ids: String?): Boolean {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty()) return true
    if (value.all { it.isDigit() }) return true
    if (value.startsWith("u_")) return true
    if (value in PlaceholderDisplayNames) return true
    if (ids.any { it != null && it.isNotBlank() && value == it.trim() }) return true
    return false
}

/** 清洗显示名：占位值回退 [fallback]；非占位值返回 trim 后的原值。 */
internal fun cleanDisplayName(raw: String?, fallback: String, vararg ids: String?): String =
    if (isPlaceholderDisplayName(raw, *ids)) fallback else raw!!.trim()
