package com.material3tim.ui.screen.profile

import top.yukonga.miuix.kmp.blur.layerBackdrop
import com.material3tim.ui.component.miuix.rememberMiuixScaffoldContentPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.material3tim.ui.component.miuix.hyper.HyperTopBarGlassButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.material3tim.R
import com.material3tim.data.repository.LiveProfile
import com.material3tim.data.source.AppDataSources
import com.material3tim.ui.component.miuix.glass.LocalPageBackdrop
import com.material3tim.ui.component.miuix.glass.rememberPageBackdrop
import com.material3tim.ui.component.miuix.hyper.HyperTopAppBar
import com.material3tim.ui.theme.LocalEnableBlur
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold

/** 「频道」页（Miuix）：页面内嵌官方频道 H5，不再跳内置浏览器。 */
@Composable
internal fun ChannelsMiuix(
    onBack: (() -> Unit)? = null,
    bottomPadding: Dp = 0.dp,
) {
    val controller = remember { ChannelWebController() }
    // 订阅 StateFlow，换账号更新 LiveProfile 后顶栏账号名自动刷新。
    val liveProfile by LiveProfile.flow.collectAsStateWithLifecycle()
    val accountName = liveProfile?.name.orEmpty().trim()
    val onBackAction: () -> Unit = {
        if (!controller.goBack()) onBack?.invoke()
    }
    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberPageBackdrop(LocalEnableBlur.current)
    CompositionLocalProvider(LocalPageBackdrop provides backdrop) {
        Scaffold(
            topBar = {
                HyperTopAppBar(
                    title = stringResource(R.string.profile_channels),
                    subtitle = if (accountName.isNotEmpty()) {
                        stringResource(R.string.custom_channel_account, accountName)
                    } else {
                        ""
                    },
                    isContentScrolled = false,
                    backdrop = backdrop,
                    scrollBehavior = scrollBehavior,
                    expandable = false,
                    navigationIcon = {
                        if (onBack != null) HyperBackIcon(onClick = onBackAction)
                    },
                    actions = {
                        HyperTopBarGlassButton(
                            onClick = {
                                AppDataSources.messageSource?.openInTimBrowser(CHANNELS_URL)
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenInBrowser,
                                contentDescription = stringResource(R.string.channel_open_in_tim_browser),
                                tint = colorScheme.onSurface,
                            )
                        }
                    },
                )
            },
            popupHost = { },
            contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Horizontal),
        ) { innerPadding ->
            val contentPadding = rememberMiuixScaffoldContentPadding(innerPadding, extraBottom = bottomPadding)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (backdrop != null) {
                            Modifier
                                .layerBackdrop(backdrop)
                                .background(colorScheme.surface)
                        } else {
                            Modifier.background(colorScheme.surface)
                        },
                    ),
            ) {
                ChannelWebContent(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding),
                    controller = controller,
                    onBack = onBack,
                )
            }
        }
    }
}

/** 顶栏返回按钮：跟随顶栏风格（Glass 圆钮 / Original 普通按钮）。 */
@Composable
private fun HyperBackIcon(onClick: () -> Unit) {
    HyperTopBarGlassButton(onClick = onClick) {
        Icon(
            imageVector = MiuixIcons.Symbol.Back.toImageVector(),
            contentDescription = stringResource(R.string.back),
            tint = colorScheme.onSurface,
        )
    }
}
