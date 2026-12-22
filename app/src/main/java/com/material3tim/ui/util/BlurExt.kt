package com.material3tim.ui.util

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun rememberBlurBackdrop(enableBlur: Boolean): LayerBackdrop? {
    if (!enableBlur || !isRuntimeShaderSupported()) return null
    val surfaceColor = MiuixTheme.colorScheme.surface
    return rememberLayerBackdrop(backgroundColor = surfaceColor)
}

/**
 * M3E 页面顶栏采样 backdrop：关闭模糊（设置「模糊」开关）/设备不支持 runtime shader 时返回 null，
 * 顶栏回退不透明纯色，与原页面一致。M3E 模式没有 MiuixTheme，底色由调用方传入 Material 配色。
 */
@Composable
fun rememberSurfaceBackdrop(enableBlur: Boolean, surfaceColor: Color): LayerBackdrop? {
    if (!enableBlur || !isRuntimeShaderSupported()) return null
    return rememberLayerBackdrop(backgroundColor = surfaceColor)
}

/**
 * M3E 顶栏渐进模糊：与 Miuix HyperTopAppBar 的 Glass 顶栏渐进带一致（顶部强模糊 + 竖向 scrim 渐隐到透明）。
 * backdrop 为 null 时回退不透明 surface 纯色。
 */
fun Modifier.topBarProgressiveBlur(backdrop: LayerBackdrop?, surfaceColor: Color): Modifier =
    if (backdrop != null) {
        this
            .progressiveTextureBlur(
                backdrop = backdrop,
                shape = RectangleShape,
                gradient = ProgressiveBlur.Top,
                blurRadius = 25f,
            )
            .background(
                Brush.verticalGradient(
                    0f to surfaceColor.copy(alpha = 0.56f),
                    0.25f to surfaceColor.copy(alpha = 0.48f),
                    0.5f to surfaceColor.copy(alpha = 0.34f),
                    0.75f to surfaceColor.copy(alpha = 0.16f),
                    0.9f to surfaceColor.copy(alpha = 0.05f),
                    1f to Color.Transparent,
                ),
            )
    } else {
        this.background(surfaceColor)
    }

@Composable
fun BlurredBar(
    backdrop: LayerBackdrop?,
    blurActive: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = if (blurActive && backdrop != null) {
            Modifier.textureBlur(
                backdrop = backdrop,
                shape = RectangleShape,
                blurRadius = 25f,
                colors = BlurColors(
                    blendColors = listOf(
                        BlendColorEntry(color = MiuixTheme.colorScheme.surface.copy(0.87f)),
                    ),
                ),
            )
        } else {
            Modifier
        },
    ) {
        content()
    }
}
