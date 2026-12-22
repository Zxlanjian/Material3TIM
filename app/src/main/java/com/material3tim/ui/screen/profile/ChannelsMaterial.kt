package com.material3tim.ui.screen.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.material3tim.R
import com.material3tim.data.repository.LiveProfile
import com.material3tim.data.source.AppDataSources
import com.material3tim.ui.component.material.TopBarBackButton
import com.material3tim.ui.component.material.expressiveTopAppBarColors

/** 「频道」页（Material 3 Expressive）：页面内嵌官方频道 H5，不再跳内置浏览器。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChannelsMaterial(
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
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.profile_channels))
                        if (accountName.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.custom_channel_account, accountName),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (onBack != null) TopBarBackButton(onClick = onBackAction)
                },
                actions = {
                    // Cookie 登录态异常时，用户可随时切到 TIM 内置浏览器（原生 TBS 登录态）。
                    IconButton(
                        onClick = {
                            AppDataSources.messageSource?.openInTimBrowser(CHANNELS_URL)
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OpenInBrowser,
                            contentDescription = stringResource(R.string.channel_open_in_tim_browser),
                        )
                    }
                },
                colors = expressiveTopAppBarColors(),
                windowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                ),
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
    ) { innerPadding ->
        ChannelWebContent(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(bottom = bottomPadding),
            controller = controller,
            onBack = onBack,
        )
    }
}
