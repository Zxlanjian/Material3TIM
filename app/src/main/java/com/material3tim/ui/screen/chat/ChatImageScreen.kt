package com.material3tim.ui.screen.chat

import android.app.Activity
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.Window
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.material3tim.R
import com.material3tim.data.source.AppDataSources
import com.material3tim.ui.LocalUiMode
import com.material3tim.ui.UiMode
import com.material3tim.ui.component.AnimatedOrStaticImage
import com.material3tim.ui.component.material.OffsetAnchoredExpressiveMenu
import com.material3tim.ui.component.miuix.glass.GlassMenuEntry
import com.material3tim.ui.component.miuix.glass.LocalPageBackdrop
import com.material3tim.ui.component.miuix.glass.GlassMenuHost
import com.material3tim.ui.component.miuix.glass.GlassMenuState
import com.material3tim.ui.component.miuix.glass.LocalGlassMenu
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import com.material3tim.ui.navigation3.LocalNavigator
import com.material3tim.ui.theme.LocalEnableBlur
import com.material3tim.ui.navigation3.Route
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Copy as MiuixCopy
import top.yukonga.miuix.kmp.icon.symbol.Download as MiuixDownload
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.icon.symbol.Edit as MiuixEdit
import top.yukonga.miuix.kmp.icon.symbol.Favorites as MiuixFavorites
import top.yukonga.miuix.kmp.icon.symbol.Forward as MiuixForward
import top.yukonga.miuix.kmp.icon.symbol.OpenWithOtherApp as MiuixOpenWithOtherApp
import top.yukonga.miuix.kmp.icon.symbol.Share as MiuixShare
import top.yukonga.miuix.kmp.symbol.toImageVector
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/** 查看器解码像素预算：优先保留原始像素密度，仅超大图按 2 的幂降采样避免 OOM。 */
private const val ViewerMaxDecodePixels = 12_000_000L
private const val ViewerHardMaxDecodePixels = 20_000_000L

/** 长图判定阈值：宽/高 < 0.6（与聊天页气泡缩略图一致）。 */
private const val LongImageAspectThreshold = 0.45f

/** 长图分块解码的目标显示高度（像素）：单块解码位图高度不超过 ~2048，避免超 GPU 纹理上限。 */
private const val LongImageChunkDisplayHeight = 1024

/** 从 ComposeView 的 ContextWrapper 链（宿主模式下是 ModuleContext）解到宿主 Activity。 */
private tailrec fun Context.findViewerActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findViewerActivity()
    else -> null
}

/** 菜单项（文案 + 图标 + 是否可用 + 点击动作）。 */
private data class ImageViewerMenuEntry(
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/**
 * 图片详情页：单张或同发送者多图 Pager。
 * - 先显示气泡里的缩略图（立即有画面），宿主且有 id 时后台加载原图，返回后切换；
 * - 左右滑动切换上一张/下一张（仅未放大时启用 Pager，放大后单指拖动图片）；
 * - 双指缩放 / 拖动、双击缩放（带过渡动画，再次双击还原）、单击显隐顶栏；
 * - 长图按屏宽显示、顶部对齐，未放大时单指纵向滚动，分块解码绘制避免超 GPU 纹理上限；
 * - 长按图片按 LocalUiMode 弹出菜单：保存 / 编辑 / 分享 / 转发 / 添加到表情 / 更多。
 */
@Composable
fun ChatImageScreen(
    imagePath: String,
    chatId: String = "",
    msgId: Long = 0L,
    elementId: Long = 0L,
    gallery: List<Route.ChatImageEntry> = emptyList(),
    initialIndex: Int = 0,
) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val hostView = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    // 进入图片详情页默认隐藏系统状态栏（沉浸式全屏，图片延伸到状态栏区域）；退出时恢复。
    // 只隐藏状态栏、不隐藏导航栏，也不影响 TIM 其它页面。
    //
    // NavDisplay 退出转场期间会继续保留旧页面组合，转场结束才触发 onDispose；只靠 onDispose
    // 恢复会让聊天页状态栏延迟整个转场时长才出现。这里改跟随 NavEntry 生命周期（LocalLifecycleOwner
    // 即当前导航条目的生命周期）：图片页一 ON_PAUSE（被弹出/被新页覆盖）立即请求显示状态栏，
    // 回到图片页 ON_RESUME 再隐藏；onDispose 仅作兜底。每次调用都重新取 WindowInsetsControllerCompat，
    // 并在 show 后 requestApplyInsets 让聊天页顶栏立刻拿到状态栏 inset。
    DisposableEffect(hostView, context, lifecycleOwner) {
        var savedBehavior: Int? = null
        fun viewerWindow(): Window? = runCatching {
            hostView.context.findViewerActivity()?.window ?: context.findViewerActivity()?.window
        }.getOrNull()
        fun hideStatusBar() {
            val window = viewerWindow() ?: return
            runCatching {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                if (savedBehavior == null) savedBehavior = controller.systemBarsBehavior
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.statusBars())
            }.onFailure {
                Log.w(
                    "Material3Tim",
                    "image viewer: hide status bar failed: ${it.javaClass.simpleName} ${it.message}",
                )
            }
        }
        fun showStatusBar() {
            val window = viewerWindow() ?: return
            runCatching {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                // 先还原交互行为再 show，避免退出瞬间仍带着 transient 行为导致恢复滞后。
                savedBehavior?.let { controller.systemBarsBehavior = it }
                controller.show(WindowInsetsCompat.Type.statusBars())
                window.decorView.requestApplyInsets()
            }.onFailure {
                Log.w(
                    "Material3Tim",
                    "image viewer: show status bar failed: ${it.javaClass.simpleName} ${it.message}",
                )
            }
        }
        hideStatusBar()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> hideStatusBar()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> showStatusBar()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            showStatusBar()
        }
    }
    val scope = rememberCoroutineScope()
    val uiMode = LocalUiMode.current
    val imageLabel = stringResource(R.string.chat_image_message)
    // 默认不显示顶栏：进入详情页先让图片全屏纯净展示，单击图片再唤出（唤出后 3s 自动隐藏）。
    var chromeVisible by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val pages = remember(imagePath, chatId, msgId, elementId, gallery) {
        gallery.ifEmpty {
            listOf(Route.ChatImageEntry(imagePath = imagePath, chatId = chatId, msgId = msgId, elementId = elementId))
        }
    }
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, pages.lastIndex.coerceAtLeast(0)),
        pageCount = { pages.size },
    )
    val originalPaths = remember { mutableStateMapOf<Int, String>() }
    var zoomed by remember { mutableStateOf(false) }
    var resetToken by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    // 详情页隐藏状态栏后 statusBars inset 会归零：顶栏保留最小顶部间距并避开挖孔，避免按钮贴屏幕顶。
    // 状态栏可见（未隐藏成功或从边缘临时拉出）时沿用原 inset。
    val statusBarTopInsetPx = WindowInsets.statusBars.getTop(density)
    val minTopBarInsetPx = maxOf(
        WindowInsets.displayCutout.getTop(density),
        with(density) { 12.dp.roundToPx() },
    )
    val topBarExtraTopPx = (minTopBarInsetPx - statusBarTopInsetPx).coerceAtLeast(0)
    val screenWidthPx = with(density) {
        LocalConfiguration.current.screenWidthDp.dp.roundToPx()
    }

    // 长按菜单状态：菜单针对长按那一页的 entry + 当时可保存的路径。
    var menuVisible by remember { mutableStateOf(false) }
    var menuEntry by remember { mutableStateOf<Route.ChatImageEntry?>(null) }
    var menuSavePath by remember { mutableStateOf<String?>(null) }
    var pressOffset by remember { mutableStateOf(IntOffset.Zero) }

    // Miuix 玻璃菜单宿主（根级，返回手势优先关菜单）。
    val glassMenu = remember { GlassMenuState() }
    // 图片查看器黑底，Miuix/M3E 都要支持设置里的模糊开关（M3E 下 MiuixTheme 未提供，稳妥用黑色采样底）。
    val enableBlur = LocalEnableBlur.current
    val backdrop = if (enableBlur && isRuntimeShaderSupported()) {
        rememberLayerBackdrop(backgroundColor = Color.Black)
    } else {
        null
    }
    val menuAnchor = rememberGlassPopupAnchor()
    val menuOwner = remember { Any() }
    DisposableEffect(menuOwner) {
        onDispose { glassMenu.hideIfOwner(menuOwner) }
    }

    LaunchedEffect(chromeVisible) {
        if (chromeVisible) {
            delay(3000)
            chromeVisible = false
        }
    }
    LaunchedEffect(pagerState.currentPage) {
        zoomed = false
        resetToken++
        // 翻页保持顶栏隐藏，避免切图时顶栏闪出打断全屏浏览。
        chromeVisible = false
        menuVisible = false
    }

    val currentEntry = pages.getOrNull(pagerState.currentPage)
    val savePath = originalPaths[pagerState.currentPage] ?: currentEntry?.imagePath ?: imagePath

    fun showToast(resId: Int) {
        Toast.makeText(context, resId, Toast.LENGTH_SHORT).show()
    }

    fun saveToGallery(path: String?) {
        if (saving) return
        if (path.isNullOrBlank() || !File(path).isFile) {
            showToast(R.string.chat_image_save_failed)
            return
        }
        saving = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                saveImageToGallery(
                    context = context,
                    sourceFile = File(path),
                    bitmap = null,
                )
            }
            saving = false
            showToast(if (ok) R.string.custom_image_saved_toast else R.string.chat_image_save_failed)
        }
    }

    fun runImageIntent(path: String?, action: String, failRes: Int) {
        if (path.isNullOrBlank() || !File(path).isFile) {
            showToast(failRes)
            return
        }
        scope.launch {
            val uri = withContext(Dispatchers.IO) {
                createShareableImageUri(context, File(path))
            }
            val ok = uri != null && startImageIntent(context, uri, action)
            if (!ok) showToast(failRes)
        }
    }

    fun runAddFavorite(entry: Route.ChatImageEntry?) {
        if (entry == null) return
        if (AppDataSources.emojiSource == null ||
            entry.chatId.isBlank() || entry.msgId == 0L || entry.elementId == 0L
        ) {
            showToast(R.string.custom_image_favorite_failed)
            return
        }
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    AppDataSources.emojiSource?.addMessageToFavorites(
                        entry.chatId,
                        entry.msgId,
                        entry.elementId,
                    ) == true
                }.getOrDefault(false)
            }
            showToast(if (ok) R.string.custom_image_favorite_success else R.string.custom_image_favorite_failed)
        }
    }

    fun runForward(entry: Route.ChatImageEntry?) {
        if (entry == null || entry.chatId.isBlank() || entry.msgId == 0L) {
            showToast(R.string.chat_forward_unsupported)
            return
        }
        navigator.push(
            Route.Forward(
                srcChatId = entry.chatId,
                msgIds = listOf(entry.msgId),
                preview = imageLabel,
            ),
        )
    }

    // 菜单项（图标随 UI 模式切换）。
    val menuEntryForAction = menuEntry
    val menuPathForAction = menuSavePath ?: menuEntryForAction?.imagePath
    val canAddFavorite = menuEntryForAction != null &&
        menuEntryForAction.chatId.isNotBlank() &&
        menuEntryForAction.msgId != 0L &&
        menuEntryForAction.elementId != 0L
    val saveLabel = stringResource(R.string.custom_image_save)
    val copyLabel = stringResource(R.string.chat_image_copy)
    val editLabel = stringResource(R.string.custom_image_edit)
    val shareLabel = stringResource(R.string.custom_image_share)
    val forwardLabel = stringResource(R.string.custom_image_forward)
    val favoriteLabel = stringResource(R.string.custom_image_add_favorite)
    val moreLabel = stringResource(R.string.custom_image_more)
    val viewerEntries: List<ImageViewerMenuEntry> = buildList {
        val saveIcon = if (uiMode == UiMode.Miuix) MiuixIcons.Symbol.MiuixDownload.toImageVector() else Icons.Filled.Download
        val copyIcon = if (uiMode == UiMode.Miuix) MiuixIcons.Symbol.MiuixCopy.toImageVector() else Icons.Filled.ContentCopy
        val editIcon = if (uiMode == UiMode.Miuix) MiuixIcons.Symbol.MiuixEdit.toImageVector() else Icons.Filled.Edit
        val shareIcon = if (uiMode == UiMode.Miuix) MiuixIcons.Symbol.MiuixShare.toImageVector() else Icons.Filled.Share
        val forwardIcon = if (uiMode == UiMode.Miuix) MiuixIcons.Symbol.MiuixForward.toImageVector() else Icons.AutoMirrored.Filled.Forward
        val favoriteIcon = if (uiMode == UiMode.Miuix) MiuixIcons.Symbol.MiuixFavorites.toImageVector() else Icons.Filled.Star
        val moreIcon = if (uiMode == UiMode.Miuix) MiuixIcons.Symbol.MiuixOpenWithOtherApp.toImageVector() else Icons.Filled.MoreHoriz
        add(
            ImageViewerMenuEntry(
                label = saveLabel,
                icon = saveIcon,
                onClick = {
                    // GlassMenuItem 只 hide 自身不回调 onDismiss，必须同步清 menuVisible 否则下次长按不重弹。
                    menuVisible = false
                    saveToGallery(menuPathForAction)
                },
            ),
        )
        add(
            ImageViewerMenuEntry(
                label = copyLabel,
                icon = copyIcon,
                onClick = {
                    // GlassMenuItem 只 hide 自身不回调 onDismiss，必须同步清 menuVisible 否则下次长按不重弹。
                    menuVisible = false
                    val path = menuPathForAction
                    if (path.isNullOrBlank() || !File(path).isFile) {
                        showToast(R.string.chat_image_copy_failed)
                    } else {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) {
                                runCatching { copyImageFileToClipboard(context, File(path)) }.getOrDefault(false)
                            }
                            showToast(if (ok) R.string.chat_image_copied else R.string.chat_image_copy_failed)
                        }
                    }
                },
            ),
        )
        add(
            ImageViewerMenuEntry(
                label = editLabel,
                icon = editIcon,
                onClick = {
                    // GlassMenuItem 只 hide 自身不回调 onDismiss，必须同步清 menuVisible 否则下次长按不重弹。
                    menuVisible = false
                    runImageIntent(menuPathForAction, Intent.ACTION_EDIT, R.string.custom_image_edit_unavailable)
                },
            ),
        )
        add(
            ImageViewerMenuEntry(
                label = shareLabel,
                icon = shareIcon,
                onClick = {
                    // GlassMenuItem 只 hide 自身不回调 onDismiss，必须同步清 menuVisible 否则下次长按不重弹。
                    menuVisible = false
                    runImageIntent(menuPathForAction, Intent.ACTION_SEND, R.string.custom_image_share_failed)
                },
            ),
        )
        add(
            ImageViewerMenuEntry(
                label = forwardLabel,
                icon = forwardIcon,
                onClick = {
                    // GlassMenuItem 只 hide 自身不回调 onDismiss，必须同步清 menuVisible 否则下次长按不重弹。
                    menuVisible = false
                    runForward(menuEntryForAction)
                },
            ),
        )
        // 添加到表情：需要宿主消息 id；无效/独立 App 时隐藏该项。
        if (canAddFavorite) {
            add(
                ImageViewerMenuEntry(
                    label = favoriteLabel,
                    icon = favoriteIcon,
                    onClick = {
                    // GlassMenuItem 只 hide 自身不回调 onDismiss，必须同步清 menuVisible 否则下次长按不重弹。
                    menuVisible = false
                    runAddFavorite(menuEntryForAction)
                },
                ),
            )
        }
        add(
            ImageViewerMenuEntry(
                label = moreLabel,
                icon = moreIcon,
                onClick = {
                    // GlassMenuItem 只 hide 自身不回调 onDismiss，必须同步清 menuVisible 否则下次长按不重弹。
                    menuVisible = false
                    runImageIntent(menuPathForAction, Intent.ACTION_VIEW, R.string.custom_image_open_failed)
                },
            ),
        )
    }

    if (uiMode == UiMode.Miuix) {
        // Miuix：长按后等一帧让 1dp 锚点 Box 移动到按压点并完成测量上报，再交给根级宿主展开。
        LaunchedEffect(menuVisible, uiMode) {
            if (!menuVisible || uiMode != UiMode.Miuix) return@LaunchedEffect
            withFrameNanos { }
            glassMenu.show(
                owner = menuOwner,
                anchor = menuAnchor,
                entries = viewerEntries.map { entry ->
                    GlassMenuEntry(
                        label = entry.label,
                        icon = entry.icon,
                        enabled = entry.enabled,
                        onClick = entry.onClick,
                    )
                },
                // 跟随「顶栏/底栏模糊」开关（LocalEnableBlur）：开启且设备支持时采样图片内容层，
                // 菜单表面走玻璃模糊；关闭时 backdrop 为 null，自动回退不透明容器色。
                // 页面阴影已关闭（shadow = null），不会再出现纯黑底上的灰边错位。
                backdrop = backdrop,
                onDismiss = { menuVisible = false },
            )
        }
    }

    CompositionLocalProvider(
        LocalGlassMenu provides glassMenu,
        LocalPageBackdrop provides backdrop,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            // 内容采样层：只记录图片 Pager（不含顶栏\/菜单自身，避免玻璃控件自我采样产生脏边）。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = !zoomed,
                    // 放大时禁止预取相邻页，避免缩放页面绘制到相邻页槽位形成「左右两列」。
                    beyondViewportPageCount = if (zoomed) 0 else 1,
                ) { pageIndex ->
                    val entry = pages[pageIndex]
                    key(entry.messageId, entry.partIndex, entry.elementId, entry.imagePath) {
                        ChatImagePage(
                            entry = entry,
                            screenWidthPx = screenWidthPx,
                            resetToken = resetToken,
                            onOriginalPathLoaded = { path -> originalPaths[pageIndex] = path },
                            onZoomChange = { isZoomed -> if (pages.getOrNull(pagerState.currentPage) === entry) zoomed = isZoomed },
                            onToggleChrome = { chromeVisible = !chromeVisible },
                            onShowChrome = { chromeVisible = true },
                            onLongPress = { position, currentSavePath ->
                                pressOffset = IntOffset(position.x.roundToInt(), position.y.roundToInt())
                                menuEntry = entry
                                menuSavePath = currentSavePath
                                menuVisible = true
                            },
                        )
                    }
                }
            }

            // 悬浮顶栏：不参与布局，显隐时图片不移动
            AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (backdrop != null) {
                                // 渐进式模糊：顶部强、向下渐弱到清晰，而不是整条均匀模糊；
                                // 背景是图片，BlurColors 与竖向 scrim 都用黑色保证白色按钮可读。
                                Modifier
                                    .progressiveTextureBlur(
                                        backdrop = backdrop,
                                        shape = RectangleShape,
                                        blurRadius = 25f,
                                        gradient = ProgressiveBlur.Top,
                                        colors = BlurColors(
                                            blendColors = listOf(
                                                BlendColorEntry(color = Color.Black.copy(alpha = 0.35f)),
                                            ),
                                        ),
                                    )
                                    .background(
                                        Brush.verticalGradient(
                                            0f to Color.Black.copy(alpha = 0.42f),
                                            0.55f to Color.Black.copy(alpha = 0.20f),
                                            1f to Color.Transparent,
                                        ),
                                    )
                            } else {
                                // 关闭模糊或设备不支持 runtime shader：回退纯黑渐变条，不做模糊。
                                Modifier.background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.62f),
                                            Color.Black.copy(alpha = 0.30f),
                                            Color.Transparent,
                                        ),
                                    ),
                                )
                            },
                        )
                        .statusBarsPadding()
                        .padding(top = with(density) { topBarExtraTopPx.toDp() })
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { navigator.pop() },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f)),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.chat_detail_back),
                            tint = Color.White,
                        )
                    }
                    if (pages.size > 1) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${pages.size}",
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    IconButton(
                        onClick = {
                            runImageIntent(savePath, Intent.ACTION_EDIT, R.string.custom_image_edit_unavailable)
                        },
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f)),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = editLabel,
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = { saveToGallery(savePath) },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f)),
                    ) {
                        if (saving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = stringResource(R.string.chat_image_save),
                                tint = Color.White,
                            )
                        }
                    }
                }
            }

            if (uiMode == UiMode.Miuix) {
                // 1dp 透明锚点：放在长按点，GlassTransformPopup 从该点展开/收缩。
                Box(
                    modifier = Modifier
                        .offset { pressOffset }
                        .size(1.dp)
                        .glassPopupAnchor(anchor = menuAnchor, cornerRadius = 24.dp, floating = true),
                )
            } else {
                // M3E：从长按点弹出 Expressive 下拉菜单。
                OffsetAnchoredExpressiveMenu(
                    expanded = menuVisible,
                    onDismissRequest = { menuVisible = false },
                    anchorOffset = pressOffset,
                ) {
                    viewerEntries.forEachIndexed { index, entry ->
                        SelectableDropdownMenuItem(
                            text = { Text(entry.label) },
                            selected = false,
                            enabled = entry.enabled,
                            leadingIcon = {
                                Icon(
                                    imageVector = entry.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                                )
                            },
                            shapes = MenuDefaults.itemShape(index = index, count = viewerEntries.size),
                            onClick = {
                                menuVisible = false
                                entry.onClick()
                            },
                        )
                    }
                }
            }

            if (uiMode == UiMode.Miuix) {
                // 黑底全屏查看器里默认玻璃阴影（offsetY + dispersion）会沿卡片左/下缘露出灰边，
                // 关闭菜单阴影，避免与白色圆角卡片错位。
                GlassMenuHost(
                    state = glassMenu,
                    visuals = GlassPopupDefaults.visuals(shadow = null),
                )
            }
        }
    }
}

@Composable
private fun ChatImagePage(
    entry: Route.ChatImageEntry,
    screenWidthPx: Int,
    resetToken: Int,
    onOriginalPathLoaded: (String) -> Unit,
    onZoomChange: (Boolean) -> Unit,
    onToggleChrome: () -> Unit,
    onShowChrome: () -> Unit,
    onLongPress: (Offset, String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val viewConfiguration = LocalViewConfiguration.current
    val doubleTapTimeout = viewConfiguration.doubleTapTimeoutMillis
    var scale by remember(entry.imagePath, entry.chatId, entry.msgId, entry.elementId) {
        mutableFloatStateOf(1f)
    }
    var offset by remember(entry.imagePath, entry.chatId, entry.msgId, entry.elementId) {
        mutableStateOf(Offset.Zero)
    }
    // 长图纵向滚动偏移（显示坐标，未缩放时的像素）。
    var scrollY by remember(entry.imagePath, entry.chatId, entry.msgId, entry.elementId) {
        mutableFloatStateOf(0f)
    }
    var animationJob by remember(entry.imagePath, entry.chatId, entry.msgId, entry.elementId) {
        mutableStateOf<Job?>(null)
    }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var imageBounds by remember(entry.imagePath) { mutableStateOf<Pair<Int, Int>?>(null) }
    var originalPath by remember(entry.imagePath, entry.chatId, entry.msgId, entry.elementId) {
        mutableStateOf<String?>(null)
    }
    var originalBitmap by remember(entry.imagePath, entry.chatId, entry.msgId, entry.elementId) {
        mutableStateOf<ImageBitmap?>(null)
    }
    var originalAnimatedPath by remember(entry.imagePath, entry.chatId, entry.msgId, entry.elementId) {
        mutableStateOf<String?>(null)
    }
    var originalLoading by remember(entry.imagePath, entry.chatId, entry.msgId, entry.elementId) {
        mutableStateOf(false)
    }
    val latestOnZoomChange by rememberUpdatedState(onZoomChange)
    val latestOnToggleChrome by rememberUpdatedState(onToggleChrome)
    val latestOnShowChrome by rememberUpdatedState(onShowChrome)
    val latestOnOriginalLoaded by rememberUpdatedState(onOriginalPathLoaded)
    val latestOnLongPress by rememberUpdatedState(onLongPress)

    val displayPath = originalPath ?: entry.imagePath
    val bounds = imageBounds
    val isLongImage = bounds != null && bounds.first > 0 && bounds.second > 0 &&
        bounds.first.toFloat() / bounds.second.toFloat() < LongImageAspectThreshold
    val displayHeight = if (bounds != null && bounds.first > 0 && viewportSize.width > 0) {
        viewportSize.width.toFloat() * bounds.second.toFloat() / bounds.first.toFloat()
    } else {
        0f
    }
    val currentIsLong by rememberUpdatedState(isLongImage)
    val currentDisplayHeight by rememberUpdatedState(displayHeight)
    val currentBounds by rememberUpdatedState(bounds)
    val currentSavePath by rememberUpdatedState(displayPath)

    // Fit 模式下图片实际占用的内容尺寸（未缩放视口坐标）：宽图上下留黑、长图左右满宽。
    fun fitContentSize(w: Float, h: Float): Pair<Float, Float> {
        val b = currentBounds ?: return w to h
        if (b.first <= 0 || b.second <= 0 || w <= 0f || h <= 0f) return w to h
        val imageAspect = b.first.toFloat() / b.second.toFloat()
        val viewAspect = w / h
        return if (imageAspect > viewAspect) w to (w / imageAspect) else (h * imageAspect) to h
    }

    fun cancelAnimation() {
        animationJob?.cancel()
        animationJob = null
    }

    fun resetTransform() {
        cancelAnimation()
        scale = 1f
        offset = Offset.Zero
        scrollY = 0f
    }

    fun animateTransform(toScale: Float, toOffset: Offset, toScroll: Float) {
        cancelAnimation()
        val fromScale = scale
        val fromOffset = offset
        val fromScroll = scrollY
        animationJob = scope.launch {
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            ) { t, _ ->
                scale = fromScale + (toScale - fromScale) * t
                offset = Offset(
                    x = fromOffset.x + (toOffset.x - fromOffset.x) * t,
                    y = fromOffset.y + (toOffset.y - fromOffset.y) * t,
                )
                scrollY = fromScroll + (toScroll - fromScroll) * t
                latestOnZoomChange(scale > 1.02f)
            }
        }
    }

    LaunchedEffect(resetToken) {
        resetTransform()
        latestOnZoomChange(false)
    }
    LaunchedEffect(originalBitmap, originalAnimatedPath, originalPath) {
        if (originalBitmap != null || originalAnimatedPath != null || originalPath != null) {
            resetTransform()
            latestOnZoomChange(false)
        }
    }
    LaunchedEffect(displayPath) {
        if (displayPath.isBlank()) {
            imageBounds = null
            return@LaunchedEffect
        }
        imageBounds = null
        val decoded = withContext(Dispatchers.IO) { decodeImageBounds(displayPath) }
        if (decoded != null) {
            imageBounds = decoded
        }
        scrollY = 0f
    }
    LaunchedEffect(entry.imagePath, entry.chatId, entry.msgId, entry.elementId) {
        if (AppDataSources.messageSource == null) return@LaunchedEffect
        if (entry.chatId.isBlank() || entry.msgId == 0L || entry.elementId == 0L) return@LaunchedEffect
        originalLoading = true
        val loadedPath = withContext(Dispatchers.IO) {
            runCatching {
                AppDataSources.messageSource?.loadChatImageOriginal(
                    entry.chatId,
                    entry.msgId,
                    entry.elementId,
                )
            }.getOrNull()
        }
        if (!loadedPath.isNullOrBlank() && File(loadedPath).isFile) {
            if (withContext(Dispatchers.IO) { isAnimatedImageFile(loadedPath) }) {
                originalAnimatedPath = loadedPath
                originalPath = loadedPath
                latestOnOriginalLoaded(loadedPath)
            } else {
                val loadedBounds = withContext(Dispatchers.IO) { decodeImageBounds(loadedPath) }
                val loadedIsLong = loadedBounds != null &&
                    loadedBounds.first > 0 && loadedBounds.second > 0 &&
                    loadedBounds.first.toFloat() / loadedBounds.second.toFloat() < LongImageAspectThreshold
                if (loadedIsLong) {
                    // 长图不整张解码：详情页交给分块解码绘制，避免单张位图高度超 GPU 纹理上限。
                    originalPath = loadedPath
                    latestOnOriginalLoaded(loadedPath)
                } else {
                    val bitmap = withContext(Dispatchers.IO) {
                        decodeViewerBitmap(loadedPath, screenWidthPx)
                    }
                    if (bitmap != null) {
                        originalBitmap = bitmap
                        originalPath = loadedPath
                        latestOnOriginalLoaded(loadedPath)
                    }
                }
            }
        }
        originalLoading = false
    }

    val imageModifier = Modifier
        .fillMaxSize()
        .pointerInput(entry.imagePath, entry.chatId, entry.msgId, entry.elementId) {
            var lastTapUptime = 0L
            var lastTapPos = Offset.Zero
            var pendingSingleTap: Job? = null
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                cancelAnimation()
                var moved = false
                var maxPointerCount = 1
                var longPressHandled = false
                var releasedEarly = false
                // 长按判定窗口：按住不动达到 longPressTimeout 即弹菜单（与气泡长按一致）。
                val finishedBeforeTimeout = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    var finished = false
                    while (!finished) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) {
                            finished = true
                            releasedEarly = true
                        } else if (pressed.size > 1) {
                            finished = true
                            maxPointerCount = maxOf(maxPointerCount, pressed.size)
                            moved = true
                        } else {
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                finished = true
                                releasedEarly = true
                            } else if (
                                (change.position - down.position).getDistance() >
                                viewConfiguration.touchSlop
                            ) {
                                finished = true
                                moved = true
                            }
                        }
                    }
                    true
                } != null
                if (!finishedBeforeTimeout && !releasedEarly && maxPointerCount == 1 && !moved) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    pendingSingleTap?.cancel()
                    pendingSingleTap = null
                    lastTapUptime = 0L
                    latestOnLongPress(down.position, currentSavePath)
                    longPressHandled = true
                    // 长按已触发：吞掉后续事件，避免松手时误触单击/双击/翻页。
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                        if (event.changes.none { it.pressed }) break
                    }
                }
                if (!longPressHandled) {
                    // 0=未锁定，1=纵向（长图滚动），2=横向（交给 Pager）。
                    var axisLocked = 0
                    var totalPan = Offset.Zero
                    // 长按判定窗口内已抬手：跳过拖动循环，直接进入单击/双击判定。
                    while (!releasedEarly) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break
                        maxPointerCount = maxOf(maxPointerCount, pressed.size)
                        val zoom = event.calculateZoom()
                        val pan = event.calculatePan()
                        totalPan += pan
                        if (maxPointerCount > 1) {
                            moved = true
                            axisLocked = 0
                        } else if (totalPan.getDistance() > viewConfiguration.touchSlop) {
                            moved = true
                        }
                        val longMode = currentIsLong
                        val viewHeight = size.height.toFloat()
                        if (maxPointerCount == 1 && scale <= 1.02f && longMode) {
                            // 未放大长图：单指纵向滚动；横向主轴不消费，留给 HorizontalPager 翻页。
                            if (axisLocked == 0 && totalPan.getDistance() > viewConfiguration.touchSlop) {
                                axisLocked = if (abs(totalPan.x) > abs(totalPan.y)) 2 else 1
                            }
                            if (axisLocked == 1) {
                                val maxScroll = max(0f, currentDisplayHeight - viewHeight)
                                scrollY = (scrollY - pan.y).coerceIn(0f, maxScroll)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } else {
                            val viewWidth = size.width.toFloat()
                            val prevScale = scale
                            val newScale = (prevScale * zoom).coerceIn(1f, 6f)
                            if (newScale <= 1.02f) {
                                scale = 1f
                                offset = Offset.Zero
                                if (longMode) {
                                    val maxScroll = max(0f, currentDisplayHeight - viewHeight)
                                    scrollY = scrollY.coerceIn(0f, maxScroll)
                                }
                            } else {
                                // 以双指中心（上一帧 centroid）为锚点缩放：手指下的内容保持不动。
                                val centroid = if (pressed.size > 1) {
                                    event.calculateCentroid(useCurrent = false)
                                } else {
                                    // 单指拖动时把锚点放在屏幕中心，等价于纯平移。
                                    Offset(viewWidth / 2f, viewHeight / 2f)
                                }
                                val (contentW, contentH) = if (longMode) {
                                    viewWidth to currentDisplayHeight
                                } else {
                                    fitContentSize(viewWidth, viewHeight)
                                }
                                val maxOffX = max(0f, (contentW * newScale - viewWidth) / 2f)
                                // 锚点内容坐标（未缩放视口坐标）：screen = center + (content - center) * scale + offset。
                                val anchorX = viewWidth / 2f +
                                    (centroid.x - viewWidth / 2f - offset.x) / prevScale
                                val newOffsetX = (centroid.x - viewWidth / 2f - (anchorX - viewWidth / 2f) * newScale + pan.x)
                                    .coerceIn(-maxOffX, maxOffX)
                                if (longMode) {
                                    // 长图顶部对齐（TransformOrigin(0.5,0)）：screenY = (contentY - scrollY) * scale。
                                    val anchorY = scrollY + centroid.y / prevScale
                                    val maxScroll = max(0f, currentDisplayHeight - viewHeight / newScale)
                                    scrollY = (anchorY - centroid.y / newScale - pan.y / newScale)
                                        .coerceIn(0f, maxScroll)
                                    offset = Offset(newOffsetX, 0f)
                                } else {
                                    val maxOffY = max(0f, (contentH * newScale - viewHeight) / 2f)
                                    val anchorY = viewHeight / 2f +
                                        (centroid.y - viewHeight / 2f - offset.y) / prevScale
                                    val newOffsetY = (centroid.y - viewHeight / 2f - (anchorY - viewHeight / 2f) * newScale + pan.y)
                                        .coerceIn(-maxOffY, maxOffY)
                                    offset = Offset(newOffsetX, newOffsetY)
                                }
                                scale = newScale
                            }
                        }
                        latestOnZoomChange(scale > 1.02f)
                        if (scale > 1.02f) {
                            event.changes.forEach {
                                if (it.positionChanged()) it.consume()
                            }
                        }
                    }
                    if (!moved && maxPointerCount == 1) {
                        val now = System.currentTimeMillis()
                        val tapPos = down.position
                        val isDoubleTap = now - lastTapUptime <= doubleTapTimeout &&
                            (tapPos - lastTapPos).getDistance() <= viewConfiguration.touchSlop * 2
                        if (isDoubleTap) {
                            pendingSingleTap?.cancel()
                            pendingSingleTap = null
                            lastTapUptime = 0L
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            if (scale > 1.2f) {
                                // 还原：普通图 offset 归零；长图按点击点锚定，内容不跳（顶部原点模型）。
                                if (currentIsLong) {
                                    val displayH = currentDisplayHeight
                                    val targetScroll = (scrollY + tapPos.y * (1f / scale - 1f))
                                        .coerceIn(0f, max(0f, displayH - h))
                                    animateTransform(1f, Offset.Zero, targetScroll)
                                } else {
                                    animateTransform(1f, Offset.Zero, 0f)
                                }
                            } else {
                                val targetScale = 2.6f
                                val (contentW, contentH) = if (currentIsLong) {
                                    w to currentDisplayHeight
                                } else {
                                    fitContentSize(w, h)
                                }
                                val maxX = max(0f, (contentW * targetScale - w) / 2f)
                                // 点击点内容坐标（未缩放视口坐标），放大后保持点击点仍在手指下。
                                val anchorX = w / 2f + (tapPos.x - w / 2f - offset.x) / scale
                                val targetX = (tapPos.x - w / 2f - (anchorX - w / 2f) * targetScale)
                                    .coerceIn(-maxX, maxX)
                                if (currentIsLong) {
                                    val displayH = currentDisplayHeight
                                    val maxScroll = max(0f, displayH - h / targetScale)
                                    // 顶部原点：点击点内容坐标 = scrollY + tapPos.y / scale。
                                    val targetScroll = (scrollY + tapPos.y / scale - tapPos.y / targetScale)
                                        .coerceIn(0f, maxScroll)
                                    animateTransform(targetScale, Offset(targetX, 0f), targetScroll)
                                } else {
                                    val maxY = max(0f, (contentH * targetScale - h) / 2f)
                                    val anchorY = h / 2f + (tapPos.y - h / 2f - offset.y) / scale
                                    val targetY = (tapPos.y - h / 2f - (anchorY - h / 2f) * targetScale)
                                        .coerceIn(-maxY, maxY)
                                    animateTransform(targetScale, Offset(targetX, targetY), 0f)
                                }
                            }
                            latestOnShowChrome()
                        } else {
                            lastTapUptime = now
                            lastTapPos = tapPos
                            val expected = now
                            pendingSingleTap?.cancel()
                            pendingSingleTap = scope.launch {
                                delay(doubleTapTimeout)
                                if (lastTapUptime == expected) {
                                    latestOnToggleChrome()
                                }
                            }
                        }
                    }
                }
            }
        }
        .graphicsLayer(
            scaleX = scale,
            scaleY = scale,
            translationX = offset.x,
            translationY = offset.y,
            // 长图内容按顶部原点绘制（LongImageCanvas 的 scrollY 坐标系），缩放必须同原点，
            // 否则放大后可见区间与 maxScroll 模型错位（顶部滚不到 / 底部黑边）。
            transformOrigin = if (isLongImage) TransformOrigin(0.5f, 0f) else TransformOrigin.Center,
            clip = true,
        )

    Box(
        modifier = Modifier
            .fillMaxSize()
            // 裁掉放大内容溢出到相邻 Pager 页槽位的部分（否则出现「左右各半两列」）。
            .clipToBounds()
            .onSizeChanged { viewportSize = it },
    ) {
        Box(modifier = imageModifier) {
            val original = originalBitmap
            val animatedOriginal = originalAnimatedPath
            if (isLongImage && bounds != null && displayPath.isNotBlank()) {
                LongImageCanvas(
                    path = displayPath,
                    srcWidth = bounds.first,
                    srcHeight = bounds.second,
                    viewportWidthPx = viewportSize.width,
                    viewportHeightPx = viewportSize.height,
                    scrollY = scrollY,
                    scale = scale,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (original != null && animatedOriginal == null) {
                Image(
                    bitmap = original,
                    contentDescription = stringResource(R.string.chat_image_message),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                AnimatedOrStaticImage(
                    path = animatedOriginal ?: entry.imagePath,
                    contentDescription = stringResource(R.string.chat_image_message),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                    maxDimension = 2048,
                )
            }
        }
        if (originalLoading) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 28.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * 长图分块绘制：按显示宽度确定缩放比例，按块用 [BitmapRegionDecoder] 解码可视区域附近的分块
 * （每块解码位图高度 ≤ ~2048、宽度 ≤ 2048），Canvas 按块 drawImage 绘制，只保留可视附近少量分块，
 * 避免整张长图高度超过 GPU 最大纹理尺寸（常见 4096）导致无法绘制或内存爆掉。
 *
 * 分块位置统一按源坐标换算（dstTop = srcTop * scaleToDisplay），不依赖截断后的块高，
 * 避免每块显示高度累计误差造成缝隙/重叠；[scale] 为外层 graphicsLayer 的缩放（顶部原点）。
 */
@Composable
private fun LongImageCanvas(
    path: String,
    srcWidth: Int,
    srcHeight: Int,
    viewportWidthPx: Int,
    viewportHeightPx: Int,
    scrollY: Float,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    if (srcWidth <= 0 || srcHeight <= 0 || viewportWidthPx <= 0 || viewportHeightPx <= 0) {
        Box(modifier)
        return
    }
    val displayWidth = viewportWidthPx.toFloat()
    val scaleToDisplay = displayWidth / srcWidth.toFloat()
    val chunkSrcHeight = max(256, (LongImageChunkDisplayHeight / scaleToDisplay).toInt())
    val chunkCount = (srcHeight + chunkSrcHeight - 1) / chunkSrcHeight
    val chunkDisplayHeight = chunkSrcHeight * scaleToDisplay
    val chunks = remember(path, chunkSrcHeight) { mutableStateMapOf<Int, ImageBitmap>() }
    // 可见内容区间（未缩放显示坐标）：顶部原点模型 screenY = (contentY - scrollY) * scale。
    val safeScale = scale.coerceAtLeast(0.01f)
    val visibleTop = scrollY
    val visibleBottom = scrollY + viewportHeightPx / safeScale
    val firstNeeded = ((visibleTop - chunkDisplayHeight) / chunkDisplayHeight)
        .toInt().coerceAtLeast(0)
    val lastNeeded = ((visibleBottom + chunkDisplayHeight) / chunkDisplayHeight)
        .toInt().coerceAtMost(chunkCount - 1)

    LaunchedEffect(path, chunkSrcHeight, firstNeeded, lastNeeded) {
        val missing = (firstNeeded..lastNeeded).filter { it !in chunks }
        if (missing.isNotEmpty()) {
            val loaded = withContext(Dispatchers.IO) {
                missing.mapNotNull { index ->
                    val top = index * chunkSrcHeight
                    val bottom = minOf(srcHeight, top + chunkSrcHeight)
                    decodeLongImageChunk(path, srcWidth, top, bottom)?.let { index to it }
                }
            }
            loaded.forEach { (index, bitmap) -> chunks[index] = bitmap }
        }
        // 只保留可视区域附近的分块，回收远处位图。
        val keepFrom = firstNeeded - 1
        val keepTo = lastNeeded + 1
        chunks.keys.filter { it < keepFrom || it > keepTo }.forEach { chunks.remove(it) }
    }

    Canvas(modifier = modifier) {
        if (chunks.isEmpty()) return@Canvas
        clipRect {
            translate(top = -scrollY) {
                for (index in 0 until chunkCount) {
                    val bitmap = chunks[index] ?: continue
                    val srcTop = index * chunkSrcHeight
                    val srcBottom = minOf(srcHeight, srcTop + chunkSrcHeight)
                    val dstTop = srcTop * scaleToDisplay
                    val dstBottom = srcBottom * scaleToDisplay
                    if (dstBottom < visibleTop - 2f || dstTop > visibleBottom + 2f) continue
                    drawImage(
                        image = bitmap,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(bitmap.width, bitmap.height),
                        dstOffset = IntOffset(0, dstTop.roundToInt()),
                        dstSize = IntSize(displayWidth.roundToInt(), (dstBottom - dstTop).roundToInt()),
                        filterQuality = FilterQuality.Medium,
                    )
                }
            }
        }
    }
}

/** 解码长图的一块区域（[top]..[bottom] 源像素）：按宽度限制采样，解码位图高度不超过 ~2048。 */
private fun decodeLongImageChunk(
    path: String,
    srcWidth: Int,
    top: Int,
    bottom: Int,
): ImageBitmap? = runCatching {
    if (bottom <= top) return null
    // 解码宽度上限 2048（超宽图 2 倍采样）；正常手机截屏（1080~1440 宽）保持原像素。
    var sample = 1
    while (srcWidth / sample > 2048 && sample < 8) sample *= 2
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val decoder = java.io.FileInputStream(path).use {
        BitmapRegionDecoder.newInstance(it, false)
    } ?: return@runCatching null
    try {
        decoder.decodeRegion(Rect(0, top, srcWidth, bottom), options)
    } finally {
        decoder.recycle()
    }?.asImageBitmap()
}.getOrNull()

/** 只读图片宽高（不分配像素）。 */
private fun decodeImageBounds(path: String): Pair<Int, Int>? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) null else bounds.outWidth to bounds.outHeight
}.getOrNull()

/**
 * 查看器原图解码：优先保留原始像素密度（宽/高不因长图被过度降采样），
 * 只对超大图按 2 的幂 inSampleSize 降采样到像素预算内，避免 OOM；
 * 长截图由分块绘制处理，不经过这里。
 */
private fun decodeViewerBitmap(path: String, screenWidthPx: Int): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (sample < 8) {
        val sampledWidth = bounds.outWidth / sample
        val sampledHeight = bounds.outHeight / sample
        val pixels = sampledWidth.toLong() * sampledHeight.toLong()
        if (pixels <= ViewerMaxDecodePixels) break
        if (sampledWidth <= screenWidthPx && pixels <= ViewerHardMaxDecodePixels) break
        sample *= 2
    }
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    BitmapFactory.decodeFile(path, options)?.asImageBitmap()
}.getOrNull()

/** 嗅探动图（GIF / 动态 WebP / APNG）：动图仍交给 AnimatedOrStaticImage 播放，避免只显示首帧。 */
private fun isAnimatedImageFile(path: String): Boolean = runCatching {
    val bytes = ByteArray(4096)
    val read = File(path).inputStream().use { it.read(bytes) }
    if (read < 12) return false
    fun matches(offset: Int, text: String): Boolean {
        val token = text.toByteArray(Charsets.US_ASCII)
        if (offset + token.size > read) return false
        for (i in token.indices) {
            if (bytes[offset + i] != token[i]) return false
        }
        return true
    }
    fun contains(text: String): Boolean {
        val token = text.toByteArray(Charsets.US_ASCII)
        if (token.isEmpty() || read < token.size) return false
        for (start in 0..(read - token.size)) {
            var matched = true
            for (i in token.indices) {
                if (bytes[start + i] != token[i]) {
                    matched = false
                    break
                }
            }
            if (matched) return true
        }
        return false
    }
    when {
        matches(0, "GIF8") -> true
        matches(0, "RIFF") && matches(8, "WEBP") && contains("ANIM") -> true
        bytes[0] == 0x89.toByte() && contains("acTL") -> true
        else -> false
    }
}.getOrDefault(false)

private fun saveImageToGallery(
    context: Context,
    sourceFile: File,
    bitmap: Bitmap?,
): Boolean {
    return runCatching {
        val extension = sourceFile.extension.ifBlank { "png" }
        val name = "M3Tim_${System.currentTimeMillis()}.$extension"
        val writeTo = { out: java.io.OutputStream ->
            if (sourceFile.isFile) {
                sourceFile.inputStream().use { it.copyTo(out) }
            } else if (bitmap != null) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } else {
                error("no source image")
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/*")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Material3Tim")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                writeTo(out)
            } ?: return false
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "Material3Tim",
            ).apply { mkdirs() }
            val file = File(dir, name)
            file.outputStream().use { out ->
                writeTo(out)
            }
            true
        }
    }.getOrDefault(false)
}

/** 用 content URI 拉起外部应用（编辑 ACTION_EDIT / 分享 ACTION_SEND / 其他应用打开 ACTION_VIEW）。 */
private fun startImageIntent(context: Context, uri: Uri, action: String): Boolean {
    val intent = when (action) {
        Intent.ACTION_SEND -> Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, "image", uri)
        }
        else -> Intent(action).apply {
            setDataAndType(uri, "image/*")
        }
    }
    intent.addFlags(
        Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
    )
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
