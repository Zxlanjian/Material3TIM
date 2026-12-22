package com.material3tim.ui.screen.profile

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import com.material3tim.R
import com.material3tim.data.source.AppDataSources
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/** 内置频道页地址（TIM 未内置 GPS 频道页，使用官方 H5 页面并在我们自己的页面内嵌 WebView）。 */
internal const val CHANNELS_URL = "https://pd.qq.com/"

/** WebView 历史占位页（about:blank 等）：不能作为返回目标，否则会停在空白页。 */
private fun isBlankChannelUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return true
    return url.equals("about:blank", ignoreCase = true)
}

internal class ChannelWebController {
    internal var webView by mutableStateOf<WebView?>(null)
    var canGoBack by mutableStateOf(false)
        internal set

    /**
     * 回退 H5 历史，跳过 about:blank 空白占位条目。
     * 返回 false 表示没有有效上一页，调用方应直接退出频道页，不要停在空白页。
     */
    fun goBack(): Boolean {
        val web = webView ?: return false
        val list = runCatching { web.copyBackForwardList() }.getOrNull()
        if (list != null) {
            val current = list.currentIndex
            var target = current - 1
            while (target >= 0 && isBlankChannelUrl(list.getItemAtIndex(target)?.url)) {
                target -= 1
            }
            if (target >= 0 && target < current) {
                android.util.Log.i("Material3Tim", "channelWeb: goBack $current -> $target")
                if (target == current - 1) {
                    web.goBack()
                } else {
                    // 中间夹着 about:blank 占位条目时，一次跳到最近的真实页面。
                    web.goBackOrForward(target - current)
                }
                return true
            }
            android.util.Log.i("Material3Tim", "channelWeb: goBack no valid history (current=$current), exit page")
            canGoBack = false
            return false
        }
        // 取不到历史列表时退回原生判定（实际不会走到，防御性兜底）。
        if (runCatching { web.canGoBack() }.getOrDefault(false)) {
            android.util.Log.i("Material3Tim", "channelWeb: goBack native fallback")
            web.goBack()
            return true
        }
        canGoBack = false
        return false
    }

    private fun hasBackHistory(web: WebView): Boolean {
        if (!runCatching { web.canGoBack() }.getOrDefault(false)) return false
        val list = runCatching { web.copyBackForwardList() }.getOrNull() ?: return true
        var target = list.currentIndex - 1
        while (target >= 0) {
            if (!isBlankChannelUrl(list.getItemAtIndex(target)?.url)) return true
            target -= 1
        }
        return false
    }

    internal fun syncHistory(web: WebView) {
        canGoBack = runCatching { hasBackHistory(web) }.getOrDefault(false)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** 频道 H5 登录态判定：只认 skey / p_skey / pskey（忽略大小写且值非空）。 */
private fun channelCookieHasAuth(cookie: String?): Boolean {
    if (cookie.isNullOrBlank()) return false
    return Regex("(?:^|;)\\s*(?:skey|p_skey|pskey)=[^;\\s]+", RegexOption.IGNORE_CASE)
        .containsMatchIn(cookie)
}

/** 诊断用：只输出 cookie 键名（去重排序），绝不打印值。 */
private fun channelCookieKeyNames(cookie: String?): List<String> {
    if (cookie.isNullOrBlank()) return emptyList()
    return cookie.split(';')
        .mapNotNull { part ->
            val trimmed = part.trim()
            if (trimmed.isEmpty() || !trimmed.contains('=')) return@mapNotNull null
            trimmed.substringBefore('=').trim().takeIf { it.isNotEmpty() }
        }
        .distinct()
        .sorted()
}

/** Cookie 属性字段，不能当成独立 cookie 名设置。 */
private val cookieAttributeNames = setOf(
    "path", "domain", "expires", "max-age", "samesite", "secure", "httponly", "priority",
)

/**
 * 把 TBS / TIM 返回的 Cookie 请求头写入系统 WebView。
 * - 只把 name=value 作为独立 cookie，跳过 Path/Domain/Expires 等属性；
 * - 按 CHANNELS_URL host-only 写入（与最初可用版本一致）。加 `Domain=.qq.com` 反而会让
 *   WebView 的 CookieManager 与 H5 读取/覆盖出现兼容问题，导致带登录态也被判未登录。
 */
private fun applyCookieHeaderToSystemWebView(header: String) {
    header.split(';').forEach { part ->
        val trimmed = part.trim()
        if (trimmed.isEmpty() || !trimmed.contains('=')) return@forEach
        val name = trimmed.substringBefore('=').trim().lowercase()
        if (name in cookieAttributeNames) return@forEach
        CookieManager.getInstance().setCookie(CHANNELS_URL, trimmed)
    }
}

/** 清掉系统 WebView 里可能残留的旧账号 Cookie/本地存储（换账号或重新进入频道时）。 */
internal fun clearChannelWebAuthState() {
    runCatching {
        val cm = CookieManager.getInstance()
        cm.removeAllCookies(null)
        cm.flush()
    }
    runCatching { android.webkit.WebStorage.getInstance().deleteAllData() }
}

private suspend fun clearChannelWebAuthStateAwait() {
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
        kotlinx.coroutines.suspendCancellableCoroutine<Unit> { cont ->
            var resumed = false
            fun finish() {
                if (!resumed) {
                    resumed = true
                    cont.resumeWith(Result.success(Unit))
                }
            }
            runCatching {
                CookieManager.getInstance().removeAllCookies { finish() }
            }.onFailure { finish() }
            // 回调异常/不回调时兜底，不让页面一直卡在加载。
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                kotlinx.coroutines.delay(400L)
                finish()
            }
        }
    }
    runCatching { android.webkit.WebStorage.getInstance().deleteAllData() }
}

/**
 * 频道 WebView 内容：复用 TIM 进程内 WebView Cookie（与宿主内置浏览器共用登录态）。
 * 顶部进度条只在本页内展示；返回键优先回退 H5 历史，再退回上一页。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun ChannelWebContent(
    modifier: Modifier = Modifier,
    controller: ChannelWebController = remember { ChannelWebController() },
    onBack: (() -> Unit)? = null,
) {
    val view = LocalView.current
    val appContext = LocalContext.current.applicationContext
    var progress by remember { mutableFloatStateOf(0f) }
    var webViewReady by remember { mutableStateOf(false) }
    var authFailed by remember { mutableStateOf(false) }
    // 首帧加载遮罩：H5 深色背景在正文渲染前是整片黑，转场期间 WebView 不重绘时更明显；
    // 用页面底色占位直到 onPageFinished（或进度 100%），避免刚打开显示黑屏。
    var pageLoaded by remember { mutableStateOf(false) }
    var retryToken by remember { mutableIntStateOf(0) }
    LaunchedEffect(webViewReady, retryToken) {
        if (!webViewReady) return@LaunchedEffect
        // 系统 WebView 与 TIM 内置浏览器（TBS/X5）Cookie 存储隔离：先注入 TIM 登录 Cookie 再加载。
        val cookie = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { AppDataSources.messageSource?.channelWebCookie(CHANNELS_URL) }
                .getOrNull()
        }
        val hasAuth = channelCookieHasAuth(cookie)
        android.util.Log.i(
            "Material3Tim",
            "channelWeb: inject cookie len=${cookie?.length ?: 0} hasAuth=$hasAuth " +
                "keys=${channelCookieKeyNames(cookie)}",
        )
        if (!hasAuth) {
            // 没有登录态时不要让 H5 以未登录状态加载出「暂无新动态/登录状态已失效」；
            // 直接引导到 TIM 内置浏览器（QAuxiliary 同款，原生 TBS 登录态）。
            authFailed = true
            progress = 1f
            return@LaunchedEffect
        }
        authFailed = false
        // 先清掉旧账号/上次残留的 WebView Cookie 和 localStorage，再注入当前账号 Cookie，
        // 避免换账号后频道仍拿旧身份、或旧 cookie 与新 cookie 重名混用。
        clearChannelWebAuthStateAwait()
        CookieManager.getInstance().setAcceptCookie(true)
        applyCookieHeaderToSystemWebView(cookie!!)
        CookieManager.getInstance().flush()
        controller.webView?.loadUrl(CHANNELS_URL)
    }
    DisposableEffect(controller) {
        onDispose {
            controller.webView?.apply {
                stopLoading()
                loadUrl("about:blank")
                destroy()
            }
            controller.webView = null
        }
    }
    BackHandler(enabled = controller.canGoBack) {
        if (!controller.goBack()) onBack?.invoke()
    }
    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                val activity = view.context.findActivity() ?: view.context
                WebView(activity).apply {
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    // 频道 H5 会按 UA 判断是否位于 QQ 客户端内；系统 WebView 默认 UA 不含 QQ/，
                    // 服务端会直接返回「去QQ看腾讯频道」介绍页。补上 QQ 客户端标记后才会渲染频道应用页。
                    if (!settings.userAgentString.contains("QQ/")) {
                        settings.userAgentString = settings.userAgentString + " QQ/8.9.85"
                    }
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    // WebView 背景透明 + 外层 surface 底色，加载间隙不露黑。
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = (newProgress / 100f).coerceIn(0f, 1f)
                            if (newProgress >= 100) pageLoaded = true
                            controller.syncHistory(this@apply)
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                            controller.webView = this@apply
                            pageLoaded = false
                            controller.syncHistory(this@apply)
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            pageLoaded = true
                            controller.syncHistory(this@apply)
                        }

                        override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                            // H5 SPA 的 pushState/popstate 不触发 onPageStarted/onPageFinished，
                            // 靠这里刷新 canGoBack，避免返回键状态滞后。
                            controller.webView = this@apply
                            controller.syncHistory(this@apply)
                        }
                    }
                    controller.webView = this
                }
            },
            update = {
                controller.webView = it
                webViewReady = true
            },
        )
        if (progress < 1f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (!pageLoaded && !authFailed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }
        if (authFailed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.channel_login_unavailable),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilledTonalButton(
                            onClick = {
                                AppDataSources.messageSource?.openInTimBrowser(CHANNELS_URL)
                            },
                        ) {
                            Text(stringResource(R.string.channel_open_in_tim_browser))
                        }
                        TextButton(onClick = { retryToken += 1 }) {
                            Text(stringResource(R.string.channel_retry))
                        }
                    }
                }
            }
        }
    }
}
