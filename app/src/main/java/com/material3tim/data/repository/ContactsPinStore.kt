package com.material3tim.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import com.material3tim.appContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 联系人「置顶特别关心」本地存储。
 *
 * TIM 内核未暴露设置特别关心的写入接口（只在会话解析里读取 specialCareFlag），
 * 所以置顶状态由本 App 本地持久化：SharedPreferences 按当前账号 uin 隔离，
 * 每个账号存一份联系人 id 集合。
 */
object ContactsPinStore {
    private const val TAG = "Material3Tim"
    private const val PREFS = "contacts_pin"

    private val prefs: SharedPreferences by lazy {
        appContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    private val _pins = MutableStateFlow<Set<String>>(emptySet())
    val pins: StateFlow<Set<String>> = _pins.asStateFlow()

    /** 当前登录账号 uin（取不到时用 default，独立 App 也可正常使用）。 */
    private fun accountKey(): String =
        LiveProfile.peek()?.timId?.takeIf { it.isNotBlank() } ?: "default"

    private fun prefKey(): String = "pinned_${accountKey()}"

    fun reload() {
        val stored = runCatching { prefs.getStringSet(prefKey(), null) }.getOrNull()
        _pins.value = stored?.toSet() ?: emptySet()
    }

    fun isPinned(id: String): Boolean = id in _pins.value

    fun setPinned(id: String, pinned: Boolean): Boolean {
        val current = _pins.value
        val next = if (pinned) current + id else current - id
        if (next == current) return pinned
        runCatching {
            // 存一份新的 Set，避免直接改 SharedPreferences 返回的内部集合。
            prefs.edit { putStringSet(prefKey(), HashSet(next)) }
        }
        _pins.value = next
        Log.i(TAG, "contacts: pin $id=${pinned} account=${accountKey().takeLast(4)} count=${next.size}")
        return pinned
    }

    fun toggle(id: String): Boolean = setPinned(id, id !in _pins.value)
}
