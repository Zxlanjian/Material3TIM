package com.material3tim.ui.screen.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.material3tim.R
import com.material3tim.data.model.GroupNoticeImage
import com.material3tim.data.source.AppDataSources
import com.material3tim.ui.component.AnimatedOrStaticImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 群公告图片：优先用已有本地路径，否则后台下载并缓存；加载中/失败显示占位。
 * 独立 App 无数据源时直接走失败占位，不崩溃。
 */
@Composable
internal fun NoticeImage(
    image: GroupNoticeImage,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholderColor: Color = Color(0x14808080),
    errorTextColor: Color = Color(0xFF8A8A8A),
) {
    var localPath by remember(image.localPath, image.url) {
        mutableStateOf(image.localPath?.takeIf { it.isNotBlank() })
    }
    var loading by remember(image.localPath, image.url) { mutableStateOf(false) }
    var failed by remember(image.localPath, image.url) { mutableStateOf(false) }

    LaunchedEffect(image.localPath, image.url) {
        if (localPath != null) return@LaunchedEffect
        val url = image.url.trim()
        if (url.isBlank()) {
            failed = true
            return@LaunchedEffect
        }
        loading = true
        val cached = withContext(Dispatchers.IO) {
            runCatching { AppDataSources.chatSource?.cacheNoticeImage(url) }.getOrNull()
        }
        loading = false
        if (!cached.isNullOrBlank()) {
            localPath = cached
            failed = false
        } else {
            failed = true
        }
    }

    Box(
        modifier = modifier.background(placeholderColor),
        contentAlignment = Alignment.Center,
    ) {
        val path = localPath
        if (path != null) {
            AnimatedOrStaticImage(
                path = path,
                contentDescription = image.id.ifBlank { null },
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
                maxDimension = 1280,
            )
        } else if (failed && !loading) {
            BasicText(
                text = stringResource(R.string.chat_notice_image_failed),
                style = TextStyle(color = errorTextColor, fontSize = 12.sp),
                modifier = Modifier.padding(8.dp),
            )
        }
    }
}

/** 公告图片宽高比：有效尺寸按 0.5~2.5 约束，否则用 16:10 兜底。 */
internal fun noticeImageAspectRatio(image: GroupNoticeImage): Float =
    if (image.width > 0 && image.height > 0) {
        (image.width.toFloat() / image.height.toFloat()).coerceIn(0.5f, 2.5f)
    } else {
        1.6f
    }
