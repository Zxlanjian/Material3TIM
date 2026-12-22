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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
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
import com.material3tim.R
import com.material3tim.ui.component.material.ExpressiveAlertDialog
import com.material3tim.ui.component.material.ExpressiveScaffold
import com.material3tim.ui.component.material.TonalCard
import com.material3tim.ui.component.material.TopBarBackButton
import com.material3tim.ui.component.material.expressiveTopAppBarColors

/**
 * 自带相册选择页（Material 3 Expressive）：
 * 全部/相册文件夹切换（封面 + 名称 + 数量）+ 网格多选 + 底部「添加」+ 顶栏「其他应用」入口。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatGalleryPickerMaterial(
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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            // 吃掉落在空白区域的点击/拖动，避免穿透到下层聊天页。
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {},
    ) {
        ExpressiveScaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.chat_gallery_title),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    navigationIcon = {
                        TopBarBackButton(
                            onClick = onDismiss,
                            contentDescription = stringResource(R.string.back),
                        )
                    },
                    actions = {
                        TextButton(onClick = onOpenOtherApps) {
                            Text(text = stringResource(R.string.chat_gallery_other_apps))
                        }
                    },
                    colors = expressiveTopAppBarColors(),
                    windowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                    ),
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
            ),
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                when {
                    !permissionGranted -> GalleryPermissionGateMaterial(
                        canRequestPermission = canRequestPermission,
                        onRequestPermission = onRequestPermission,
                        onOpenSystemPicker = onOpenSystemPicker,
                        onOpenOtherApps = onOpenOtherApps,
                    )

                    loading -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }

                    items.isEmpty() -> GalleryEmptyStateMaterial(
                        loadFailed = loadFailed,
                        onOpenSystemPicker = onOpenSystemPicker,
                        onOpenOtherApps = onOpenOtherApps,
                    )

                    else -> Column(modifier = Modifier.fillMaxSize()) {
                        TonalCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            onClick = onOpenFolderPicker,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.chat_gallery_folder_current,
                                        currentAlbumName,
                                        items.size,
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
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
                                    GalleryGridCellMaterial(
                                        item = item,
                                        selectionIndex = selectedUris.indexOf(item.uri),
                                        onClick = { onToggleItem(item) },
                                    )
                                }
                            }
                            if (selectedUris.isNotEmpty()) {
                                Button(
                                    onClick = onConfirm,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                        .height(48.dp),
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.chat_gallery_confirm_add,
                                            selectedUris.size,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (showFolderPicker) {
            ExpressiveAlertDialog(
                show = true,
                onDismissRequest = onDismissFolderPicker,
            ) {
                Text(
                    text = stringResource(R.string.chat_gallery_folders),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.heightIn(min = 12.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                ) {
                    itemsIndexed(albums, key = { _, album -> album.key }) { _, album ->
                        TonalCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            containerColor = if (album.key == currentAlbumKey) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceBright
                            },
                            onClick = {
                                onSelectAlbum(album.key)
                                onDismissFolderPicker()
                            },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                GalleryAlbumCoverMaterial(album)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = album.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = album.items.size.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismissFolderPicker) {
                        Text(text = stringResource(R.string.cancel))
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryPermissionGateMaterial(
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
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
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
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        if (canRequestPermission) {
            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(text = stringResource(R.string.chat_gallery_grant_permission))
            }
            Spacer(Modifier.height(10.dp))
        }
        Button(
            onClick = onOpenSystemPicker,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(text = stringResource(R.string.chat_gallery_system_picker))
        }
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onOpenOtherApps) {
            Text(text = stringResource(R.string.chat_gallery_other_apps))
        }
    }
}

@Composable
private fun GalleryEmptyStateMaterial(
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
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onOpenSystemPicker,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(text = stringResource(R.string.chat_gallery_system_picker))
        }
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onOpenOtherApps) {
            Text(text = stringResource(R.string.chat_gallery_other_apps))
        }
    }
}

@Composable
private fun GalleryGridCellMaterial(
    item: GalleryMediaItem,
    selectionIndex: Int,
    onClick: () -> Unit,
) {
    val thumb = rememberGalleryThumbnail(item.uri, 256)
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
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
                style = MaterialTheme.typography.labelSmall,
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
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = (selectionIndex + 1).toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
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
private fun GalleryAlbumCoverMaterial(album: GalleryAlbum) {
    val coverUri = album.items.firstOrNull()?.uri
    val thumb = coverUri?.let { rememberGalleryThumbnail(it, 128) }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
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
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
