package com.material3tim.ui.screen.chat

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.material3tim.R
import com.material3tim.ui.component.miuix.glass.LocalPageBackdrop
import com.material3tim.ui.component.miuix.glass.rememberPageBackdrop
import com.material3tim.ui.component.miuix.hyper.HyperTopAppBar
import com.material3tim.ui.component.miuix.hyper.HyperTopBarGlassButton
import com.material3tim.ui.theme.LocalEnableBlur
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Image as MiuixImageIcon
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme

/**
 * 自带相册选择页（Miuix）：与 M3E 行为一致——全部/相册文件夹切换（封面 + 名称 + 数量）、
 * 网格多选（最多 9 项）、底部「添加」、顶栏「其他应用」入口。
 */
@Composable
internal fun ChatGalleryPickerMiuix(
    permissionGranted: Boolean,
    canRequestPermission: Boolean,
    loading: Boolean,
    loadFailed: Boolean,
    albums: List<GalleryAlbum>,
    currentAlbumKey: String,
    currentAlbumName: String,
    items: List<GalleryMediaItem>,
    selectedUris: List<Uri>,
    showFolderPicker: Boolean,
    onDismiss: () -> Unit,
    onOpenFolderPicker: () -> Unit,
    onDismissFolderPicker: () -> Unit,
    onSelectAlbum: (String) -> Unit,
    onToggleItem: (GalleryMediaItem) -> Unit,
    onConfirm: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSystemPicker: () -> Unit,
    onOpenOtherApps: () -> Unit,
) {
    val enableBlur = LocalEnableBlur.current
    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberPageBackdrop(enableBlur)
    CompositionLocalProvider(LocalPageBackdrop provides backdrop) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colorScheme.surface)
                // 吃掉落在空白区域的点击/拖动，避免穿透到下层聊天页。
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {},
        ) {
            Scaffold(
                topBar = {
                    HyperTopAppBar(
                        title = stringResource(R.string.chat_gallery_title),
                        scrollBehavior = scrollBehavior,
                        backdrop = backdrop,
                        navigationIcon = {
                            HyperTopBarGlassButton(onClick = onDismiss) {
                                Icon(
                                    imageVector = MiuixIcons.Symbol.Back.toImageVector(),
                                    contentDescription = stringResource(R.string.back),
                                    tint = colorScheme.onSurface,
                                )
                            }
                        },
                        actions = {
                            TextButton(
                                text = stringResource(R.string.chat_gallery_other_apps),
                                onClick = onOpenOtherApps,
                            )
                        },
                    )
                },
                popupHost = { },
                contentWindowInsets = WindowInsets.systemBars.add(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Horizontal),
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (backdrop != null) {
                                Modifier
                                    .layerBackdrop(backdrop)
                                    .background(colorScheme.surface)
                            } else {
                                Modifier
                            },
                        )
                        .padding(innerPadding),
                ) {
                    when {
                        !permissionGranted -> GalleryPermissionGateMiuix(
                            canRequestPermission = canRequestPermission,
                            onRequestPermission = onRequestPermission,
                            onOpenSystemPicker = onOpenSystemPicker,
                            onOpenOtherApps = onOpenOtherApps,
                        )

                        loading -> Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = colorScheme.primary)
                        }

                        items.isEmpty() -> GalleryEmptyStateMiuix(
                            loadFailed = loadFailed,
                            onOpenSystemPicker = onOpenSystemPicker,
                            onOpenOtherApps = onOpenOtherApps,
                        )

                        else -> Column(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colorScheme.surfaceContainer)
                                    .clickable(onClick = onOpenFolderPicker)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.chat_gallery_folder_current,
                                        currentAlbumName,
                                        items.size,
                                    ),
                                    fontSize = 14.sp,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                            ) {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(3),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        start = 4.dp,
                                        end = 4.dp,
                                        top = 4.dp,
                                        bottom = if (selectedUris.isEmpty()) 8.dp else 88.dp,
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    items(items, key = { it.uri.toString() }) { item ->
                                        GalleryGridCellMiuix(
                                            item = item,
                                            selectionIndex = selectedUris.indexOf(item.uri),
                                            onClick = { onToggleItem(item) },
                                        )
                                    }
                                }
                                if (selectedUris.isNotEmpty()) {
                                    TextButton(
                                        text = stringResource(
                                            R.string.chat_gallery_confirm_add,
                                            selectedUris.size,
                                        ),
                                        onClick = onConfirm,
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .navigationBarsPadding()
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                            .height(48.dp),
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            GlassDialog(
                show = showFolderPicker,
                onDismissRequest = onDismissFolderPicker,
                backdrop = LocalPageBackdrop.current,
                title = stringResource(R.string.chat_gallery_folders),
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                ) {
                    itemsIndexed(albums, key = { _, album -> album.key }) { _, album ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (album.key == currentAlbumKey) {
                                        colorScheme.primaryContainer
                                    } else {
                                        colorScheme.surfaceContainer
                                    },
                                )
                                .clickable {
                                    onSelectAlbum(album.key)
                                    onDismissFolderPicker()
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GalleryAlbumCoverMiuix(album)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = album.name,
                                fontSize = 15.sp,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = album.items.size.toString(),
                                fontSize = 13.sp,
                                color = colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                TextButton(
                    text = stringResource(R.string.cancel),
                    onClick = onDismissFolderPicker,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun GalleryPermissionGateMiuix(
    canRequestPermission: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSystemPicker: () -> Unit,
    onOpenOtherApps: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.chat_gallery_permission_title),
            fontSize = 18.sp,
            color = colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(
                if (canRequestPermission) {
                    R.string.chat_gallery_permission_summary
                } else {
                    R.string.chat_gallery_permission_host_summary
                },
            ),
            fontSize = 14.sp,
            color = colorScheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        if (canRequestPermission) {
            TextButton(
                text = stringResource(R.string.chat_gallery_grant_permission),
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
            Spacer(Modifier.height(10.dp))
        }
        TextButton(
            text = stringResource(R.string.chat_gallery_system_picker),
            onClick = onOpenSystemPicker,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.textButtonColorsPrimary(),
        )
        Spacer(Modifier.height(6.dp))
        TextButton(
            text = stringResource(R.string.chat_gallery_other_apps),
            onClick = onOpenOtherApps,
        )
    }
}

@Composable
private fun GalleryEmptyStateMiuix(
    loadFailed: Boolean,
    onOpenSystemPicker: () -> Unit,
    onOpenOtherApps: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(
                if (loadFailed) R.string.chat_gallery_load_failed else R.string.chat_gallery_empty,
            ),
            fontSize = 16.sp,
            color = colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        TextButton(
            text = stringResource(R.string.chat_gallery_system_picker),
            onClick = onOpenSystemPicker,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.textButtonColorsPrimary(),
        )
        Spacer(Modifier.height(6.dp))
        TextButton(
            text = stringResource(R.string.chat_gallery_other_apps),
            onClick = onOpenOtherApps,
        )
    }
}

@Composable
private fun GalleryGridCellMiuix(
    item: GalleryMediaItem,
    selectionIndex: Int,
    onClick: () -> Unit,
) {
    val thumb = rememberGalleryThumbnail(item.uri, 256)
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(6.dp))
            .background(colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick),
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb,
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (item.isVideo) {
            val duration = formatGalleryDuration(item.durationMs)
                .ifBlank { stringResource(R.string.chat_gallery_video_label) }
            Text(
                text = duration,
                fontSize = 10.sp,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
        if (selectionIndex >= 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colorScheme.primary.copy(alpha = 0.18f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = (selectionIndex + 1).toString(),
                    fontSize = 12.sp,
                    color = colorScheme.onPrimary,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.28f)),
            )
        }
    }
}

@Composable
private fun GalleryAlbumCoverMiuix(album: GalleryAlbum) {
    val coverUri = album.items.firstOrNull()?.uri
    val thumb = coverUri?.let { rememberGalleryThumbnail(it, 128) }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = MiuixIcons.Symbol.MiuixImageIcon.toImageVector(),
                contentDescription = null,
                tint = colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}
