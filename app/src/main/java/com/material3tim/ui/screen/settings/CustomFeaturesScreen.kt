package com.material3tim.ui.screen.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.material3tim.data.repository.ChatCustomizationStore
import com.material3tim.ui.LocalUiMode
import com.material3tim.ui.UiMode

/** 「我的 → 设置 → 自定义功能」入口，按当前界面模式分发两套 UI。 */
@Composable
fun CustomFeaturesScreen() {
    val custom by ChatCustomizationStore.state.collectAsState()
    when (LocalUiMode.current) {
        UiMode.Miuix -> CustomFeaturesMiuix(custom)
        UiMode.Material -> CustomFeaturesMaterial(custom)
    }
}
