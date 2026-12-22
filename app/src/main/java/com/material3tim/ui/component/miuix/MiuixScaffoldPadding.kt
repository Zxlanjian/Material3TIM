package com.material3tim.ui.component.miuix

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLayoutDirection

/**
 * 在组合期读取并生成 Miuix Scaffold 的 contentPadding。
 *
 * Miuix Scaffold 的 innerPadding 是 measure 期间写入 mutableState 的持有对象（首帧为 0）；
 * 直接把 innerPadding 对象传给 LazyColumn 的 contentPadding 时，布局阶段读到的可能是首帧 0
 * 且后续不随顶栏高度变化失效，内容会顶进顶栏下方被顶栏模糊遮住。
 * 在组合期显式计算即可在顶栏高度更新时重组，列表 contentPadding 正确（参考群文件/群成员页写法）。
 */
@Composable
internal fun rememberMiuixScaffoldContentPadding(
    innerPadding: PaddingValues,
    extraStart: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified,
    extraEnd: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified,
    extraTop: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified,
    extraBottom: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified,
): PaddingValues {
    val layoutDirection = LocalLayoutDirection.current
    fun add(base: androidx.compose.ui.unit.Dp, extra: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp =
        if (extra == androidx.compose.ui.unit.Dp.Unspecified) base else base + extra
    return PaddingValues(
        start = add(innerPadding.calculateStartPadding(layoutDirection), extraStart),
        end = add(innerPadding.calculateEndPadding(layoutDirection), extraEnd),
        top = add(innerPadding.calculateTopPadding(), extraTop),
        bottom = add(innerPadding.calculateBottomPadding(), extraBottom),
    )
}
