package com.material3tim.ui.screen.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.material3tim.data.model.ChatMessage
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur

/**
 * 输入栏上方额外向上延伸的压暗带高度。
 * 与顶栏 band 同款（`GlassTopAppBarDefaults.BandOverhang`），保证上下两个区块观感统一。
 */
internal val ChatComposerScrimOverhang = 36.dp

/**
 * 渐进 alpha 带在底部的最大不透明度（与顶栏 band 的 MAX_ALPHA 一致）。
 * 安全区垫底的补色也用它，保证与渐变底端无缝衔接。
 */
internal const val ChatComposerBandMaxAlpha = 0.90f

/**
 * 消息列表采样源：聊天页用**独立** layerBackdrop 只记录消息列表（不含输入区自身）。
 * 玻璃输入框/按钮直接在它上面取样（与顶栏按钮采样页面内容同构）。
 * 为 null（关闭模糊 / 无 runtime shader）时输入框/按钮回退纯色填充。
 */
internal val LocalChatComposerBackdrop = compositionLocalOf<Backdrop?> { null }

/**
 * 统一渐进模糊块状态：true 时输入栏与面板被 [ChatComposerPanel] 合并到同一块玻璃里，
 * 面板自身不再绘制模糊/底色/顶部圆角，输入栏内的玻璃按钮与胶囊改走轻量纯色。
 * 默认 false（关闭模糊 / 无 runtime shader / 关闭面板渐进模糊）完全走原路径。
 */
internal val LocalChatComposerUnifiedGlass = compositionLocalOf { false }

/**
 * 输入区渐进模糊的官方配方参数：
 * - 半径对齐 miuix `GlassTopAppBarDefaults.progressiveBlurRadius` / `GlassBottomSheetDefaults.progressiveBlurRadius`（32dp）；
 * - 渐变对齐 `GlassBottomSheet` 头部渐进模糊（`ProgressiveBlur.Top.copy(curve = 0.25f)` 的镜像，
 *   本区在屏幕底部，故方向为 [ProgressiveBlur.Bottom]）；
 * - 着色走 miuix `BlurDefaults.blurColors(blendColors = [surface 0.2])`，在 shader 内把表面色混进模糊结果，
 *   而不是在模糊层上再叠一层半透明纯色（后者观感像透明蒙层）。
 */
internal const val ChatComposerBlurRadius = 32f

internal val ChatComposerProgressiveGradient: ProgressiveBlur =
    ProgressiveBlur.Bottom.copy(startFraction = 0f, endFraction = 1f, curve = 0.25f)

/** 输入区渐进模糊着色：官方 `BlurDefaults.blurColors` 配方（同 `GlassBottomSheetDefaults`）。 */
@Composable
internal fun rememberChatComposerBlurColors(surface: Color): BlurColors =
    BlurDefaults.blurColors(
        blendColors = listOf(BlendColorEntry(color = surface.copy(alpha = 0.2f))),
    )

/** miuix 官方渐进模糊 Modifier（`progressiveTextureBlur`）的输入区统一封装。 */
internal fun Modifier.chatComposerProgressiveBlur(
    backdrop: Backdrop,
    shape: Shape,
    colors: BlurColors,
    gradient: ProgressiveBlur = ChatComposerProgressiveGradient,
): Modifier = progressiveTextureBlur(
    backdrop = backdrop,
    shape = shape,
    blurRadius = ChatComposerBlurRadius,
    gradient = gradient,
    colors = colors,
)

/**
 * 顶栏 `bandBrush`（`GlassTopAppBarDefaults.bandBrush`）的镜像：
 * 底部最强（0.90 surface 压暗）向上 smoothstep 渐隐到透明——与顶栏观感一致。
 */
private data class ChatComposerBandBrush(val color: Color) : ShaderBrush() {
    private val stops = List(17) { it / 16f }

    override fun createShader(size: Size): Shader = LinearGradientShader(
        // 自底向上：t=0（底部）满强度 → t=1（顶部）完全透明。
        from = Offset(0f, size.height),
        to = Offset.Zero,
        colors = stops.map { t ->
            val fade = t * t * t * (t * (t * 6f - 15f) + 10f)
            color.copy(alpha = color.alpha * ChatComposerBandMaxAlpha * (1f - fade))
        },
        colorStops = stops,
    )
}

/**
 * 输入区叠层（Telegram 结构，顶栏的镜像）：整块浮在消息列表之上，分两层锚定：
 *
 * - **底部占位层**（面板槽位 + 安全区垫片）：永远贴屏幕底，**完全不接收 ime insets**
 *   ——面板就是键盘位，window inset 的 ime 跳变（stale insets）顶不动它；
 * - **输入区层**（压暗带 + 回复条 + 输入栏）：底部 = max(ime, 面板高, 安全区)——
 *   三态取最大，互换天然连续：面板高度 == IME 高度时，键盘↔面板互换输入栏分毫不动；
 *   面板期间 ime 值由调用方冻结（见 [imeInsetPx]），冷开冷关则随面板实测高度平滑升降。
 *
 * [onContentHeightChanged] 上报「回复条 + 输入栏」高度（不含任何占位）；
 * 列表底部留白 = 该值 + 间距，恒定不变——没有随状态切换的 padding 跳变。
 * [onPanelHeightChanged] 上报面板槽位实测高度（含动画逐帧），供列表/输入区共用。
 */
@Composable
internal fun ChatComposerPanel(
    replyTarget: ChatMessage?,
    onContentHeightChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** 输入框上方的额外内容（待发送图片预览）：位于引用条上方。 */
    pendingImages: @Composable () -> Unit = {},
    bandColor: Color,
    imeInsetPx: () -> Int,
    /** 面板槽位垫底色（null=沿用 bandColor*0.90；面板启用渐进模糊时传透明，避免把模糊盖成纯色）。 */
    panelSlotBackground: Color? = null,
    /** 统一玻璃采样源：非 null 时把「面板槽位 + 输入栏」合并成一整块渐进模糊玻璃。 */
    unifiedGlassBackdrop: Backdrop? = null,
    /** 已废弃：着色改由 miuix 官方 BlurColors 混入（保留参数兼容调用方）。 */
    @Suppress("UNUSED_PARAMETER")
    unifiedGlassTint: Color? = null,
    reply: @Composable (ChatMessage?) -> Unit,
    inputBar: @Composable () -> Unit,
    panel: @Composable () -> Unit,
    onPanelHeightChanged: (Int) -> Unit = {},
    /** 面板预见性返回进度（0=就位，1=拖出）：**驱动面板槽位高度**（复用「键盘位」
     *  机制——槽高 = 全高 × (1-进度)，occupant 随之收缩，列表视口/输入栏/压暗带
     *  全体跟动，与 IME 收起同一条路径）。 */
    panelBackProgress: () -> Float = { 0f },
) {
    val density = LocalDensity.current
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val navBottomPx = with(density) { navBottom.roundToPx() }
    // 内容（回复条 + 输入栏）实测高度：压暗带跟着走，多行输入/引用回复都不会出现空洞。
    var contentHeightPx by remember { mutableIntStateOf(0) }
    // 面板槽位实测高度：随开合动画逐帧变化，驱动输入区层与列表的「键盘位」。
    var panelSlotHeightPx by remember { mutableIntStateOf(0) }
    val unifiedBackdrop = unifiedGlassBackdrop
    val unified = unifiedBackdrop != null
    val unifiedShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    // 压暗带高度 = 内容 + overhang + nav：底部在输入栏下方**再延伸 nav**，
    // 手势条区域由渐变本体贴合覆盖（原始设计），不靠垫片补平色。
    // 统一玻璃块模式：整块已覆盖「待发送图片 + 回复条 + 输入栏 + 占位区」，压暗带并入统一块
    // （同一块内 drawWithContent 画 band，底部 0.90 → 顶部渐隐），不再单独画 36dp 条带——
    // 否则条带与玻璃块顶缘会形成横向亮带/分层。
    val bandHeight = with(density) {
        (if (contentHeightPx > 0) contentHeightPx.toDp() else 0.dp) + ChatComposerScrimOverhang
    } + navBottom
    val bandBrush = remember(bandColor) { ChatComposerBandBrush(bandColor) }
    val unifiedBlurColors = rememberChatComposerBlurColors(bandColor)
    // 「键盘位」占位高度：键盘 insets（面板期间=快照）/ 面板实测高 / 安全区，取最大——唯一的位置真源。
    // 预见性返回进行中：面板槽高已随手势收缩，占位只认它（冻结快照是给面板↔键盘
    // 互换用的；手势在把面板送走，键盘不在场）。
    val occupantPx = {
        val ime = if (panelBackProgress() > 0f) 0 else imeInsetPx()
        maxOf(ime, panelSlotHeightPx, navBottomPx)
    }

    Box(modifier = modifier) {
        // ── 压暗带（最先画，纯背景）：底部 = 占位 - nav，向下延伸盖住手势条区域 ──
        // 统一玻璃块模式下压暗带已并入统一块（避免条带与块顶缘分层），不再单独绘制。
        if (!unified) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .offset { IntOffset(0, -(occupantPx() - navBottomPx)) }
                    .height(bandHeight)
                    .background(bandBrush),
            )
        }
        // ── 统一渐进模糊块：面板槽位 + 输入栏（含回复条/待发送图片）合并成一整块，
        // 顶部 24dp 圆角、底部直角。模糊与 band 压暗在同一块内完成：
        // miuix 官方 progressiveTextureBlur（BlurColors 混入 surface）→ 块内先画 band 再画内容，
        // 底部 0.90 表面色向上 smoothstep 渐隐，与顶栏 band 互为镜像、无横向断层。 ──
        if (unified) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    // 高度 = 占位（ime/面板/安全区）+ 内容（回复条 + 输入栏）：在 layout 阶段读取状态，
                    // IME 拖动/面板动画逐帧变化时只重测不重组。
                    .layout { measurable, constraints ->
                        val target = (occupantPx() + contentHeightPx)
                            .coerceIn(0, constraints.maxHeight)
                        val placeable = measurable.measure(
                            constraints.copy(minHeight = target, maxHeight = target),
                        )
                        layout(placeable.width, target) { placeable.place(0, 0) }
                    }
                    .clip(unifiedShape)
                    .chatComposerProgressiveBlur(
                        backdrop = unifiedBackdrop,
                        shape = unifiedShape,
                        colors = unifiedBlurColors,
                    )
                    .drawWithContent {
                        drawRect(brush = bandBrush)
                        drawContent()
                    },
            )
        }
        // ── 底部占位层：面板槽位（带压暗垫底），贴屏幕底 ──。
        // 预见性返回用 layout 驱动槽高（复用「键盘位」机制）：内容按自然高度测量，
        // 槽高 = 全高 × (1-进度)、内容贴底放置，顶部先被裁掉 = 面板像键盘一样向下滑出；
        // onSizeChanged 上报收缩中的槽高 → occupant/列表视口/输入栏全体跟动。
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    // onSizeChanged 必须在 layout【外侧】：在内侧观察到的是内容全高
                    // （恒 985），槽高收缩永远上报不出去 → occupant/列表/输入栏全部冻结。
                    .onSizeChanged {
                        panelSlotHeightPx = it.height
                        onPanelHeightChanged(it.height)
                    }
                    .clipToBounds()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val full = placeable.height
                        val progress = panelBackProgress().coerceIn(0f, 1f)
                        val slotHeight = (full * (1f - progress)).roundToInt()
                        layout(placeable.width, slotHeight) {
                            // 贴顶放置：box 底部锚定，收缩时其顶缘本就下移（槽高的倒数），
                            // 内容随顶缘整体平移下移、底部出屏 = 面板作为整体滑出
                            //（贴底则是顶边被裁的擦除效果，不是移动）。
                            placeable.place(0, 0)
                        }
                    },
            ) {
                // 面板背景垫底：压暗一直铺在面板之下（与上方 band 底端同 alpha，观感连续）。
                // 无底色面板（如 Miuix 附件面板）和面板没盖到的区域，露出的是压暗而不是裸页面。
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            if (unified) {
                                Color.Transparent
                            } else {
                                panelSlotBackground ?: bandColor.copy(alpha = ChatComposerBandMaxAlpha)
                            },
                        ),
                )
                CompositionLocalProvider(LocalChatComposerUnifiedGlass provides unified) {
                    panel()
                }
            }
        }
        // ── 输入区层：底部 = max(ime, 面板高, 安全区)；面板收起/返回手势时由 occupant 直接带动 ──
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .offset { IntOffset(0, -occupantPx()) },
        ) {
            // 内容（回复条 + 输入栏）贴底：回复条直接坐在输入栏上方，压暗带在其后（含下方 nav 延伸）。
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .onSizeChanged {
                        contentHeightPx = it.height
                        onContentHeightChanged(it.height)
                    },
            ) {
                // 待发送图片预览在引用条上方；没有待发送图片时该 slot 不发射内容。
                pendingImages()
                // 回复条槽位始终被调用（可空 target）：AnimatedReplyBar 靠收 null 播放退出动画。
                reply(replyTarget)
                Box(modifier = Modifier.fillMaxWidth()) {
                    CompositionLocalProvider(LocalChatComposerUnifiedGlass provides unified) {
                        inputBar()
                    }
                }
            }
        }
    }
}
