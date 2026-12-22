package com.material3tim.ui.screen.chat

import android.app.Activity
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.BaseColumns
import android.provider.MediaStore
import android.util.Log
import android.util.LruCache
import android.util.Size
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.material3tim.R
import com.material3tim.data.source.AppDataSources
import com.material3tim.ui.LocalUiMode
import com.material3tim.ui.UiMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.Locale

/** 自带相册页「全部图片」伪文件夹的 key。 */
internal const val GALLERY_ALL_KEY = "__gallery_all__"

/** 相册页诊断日志（logcat 过滤 `Material3Tim` + `album:`）。 */
private const val AlbumLogTag = "Material3Tim"

/** 一个相册文件夹（MediaStore bucket；跨分区按 volume+bucketId 区分）。 */
internal data class GalleryAlbum(
    val key: String,
    val name: String,
    val items: List<GalleryMediaItem>,
)

/** 相册里的一张图片/一个视频（content:// URI，读取/复制由调用方按权限处理）。 */
internal data class GalleryMediaItem(
    val id: Long,
    val uri: Uri,
    val bucketKey: String,
    val bucketName: String,
    val displayName: String,
    val isVideo: Boolean,
    val dateTaken: Long,
    val durationMs: Long = 0L,
)

/** 请求/检查的媒体读取权限：API 33+ 分媒体权限，Android 14+ 兼容部分授权，旧系统用外部存储权限。 */
internal fun galleryReadPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
        android.Manifest.permission.READ_MEDIA_IMAGES,
        android.Manifest.permission.READ_MEDIA_VIDEO,
        android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
    )
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
        android.Manifest.permission.READ_MEDIA_IMAGES,
        android.Manifest.permission.READ_MEDIA_VIDEO,
    )
    else -> arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
}

internal fun hasGalleryReadPermission(context: Context): Boolean =
    galleryReadPermissions().any { permission ->
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    }

/**
 * 上次成功读取的相册元数据短时缓存：
 * 首次打开仍走 MediaStore 全量查询（IO 线程）；几十秒内再次打开直接复用，先出网格不再转圈。
 */
private object GalleryAlbumCache {
    private const val FRESH_MS = 60_000L

    @Volatile
    var albums: List<GalleryAlbum> = emptyList()
        private set

    @Volatile
    private var loadedAt: Long = 0L

    fun isFresh(now: Long = System.currentTimeMillis()): Boolean =
        albums.isNotEmpty() && now - loadedAt in 0..FRESH_MS

    fun put(list: List<GalleryAlbum>) {
        albums = list
        loadedAt = System.currentTimeMillis()
    }

    fun clear() {
        albums = emptyList()
        loadedAt = 0L
    }
}

/**
 * 读取 MediaStore.Images + MediaStore.Video 的全部分区（主存储 / SD 卡等）与全部 bucket（相册文件夹），
 * 返回按最近修改时间排序的相册文件夹列表。
 *
 * 注意：projection 必须用 MediaStore 的真实列名（`_display_name` / `datetaken`，即
 * MediaStore.MediaColumns.DISPLAY_NAME / DATE_TAKEN）。曾写成 `display_name` / `date_taken`，
 * ContentResolver.query 直接抛 IllegalArgumentException「Invalid column ...」，
 * 又被 runCatching 静默吞掉：所有分区都像查到 0 行 → 相册页空态「没有找到图片」。
 * 单个分区/类型失败（如只授了图片未授视频）仍跳过，不影响其它分区；但全部查询都失败时向上抛异常，
 * 让上层显示「读取相册失败」而不是伪装成空相册。
 */
internal fun loadGalleryAlbums(context: Context): List<GalleryAlbum> {
    val startedAt = System.currentTimeMillis()
    val volumes: List<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching { MediaStore.getExternalVolumeNames(context).toList() }
            .onFailure {
                Log.w(AlbumLogTag, "album: getExternalVolumeNames failed: ${it.javaClass.simpleName}: ${it.message}")
            }
            .getOrElse { emptyList() }
            .ifEmpty { listOf(MediaStore.VOLUME_EXTERNAL_PRIMARY) }
    } else {
        listOf(MediaStore.VOLUME_EXTERNAL)
    }
    Log.i(
        AlbumLogTag,
        "album: load start volumes=$volumes sdk=${Build.VERSION.SDK_INT} ctx=${context.javaClass.simpleName}",
    )
    val items = ArrayList<GalleryMediaItem>()
    val errors = ArrayList<Throwable>()
    var succeededQueries = 0
    volumes.forEach { volume ->
        if (queryGalleryMedia(context, volume, images = true, out = items, errors = errors)) succeededQueries++
        if (queryGalleryMedia(context, volume, images = false, out = items, errors = errors)) succeededQueries++
    }
    if (items.isEmpty()) {
        if (succeededQueries == 0 && errors.isNotEmpty()) {
            Log.w(AlbumLogTag, "album: load failed, all ${errors.size} queries errored")
            throw errors.first()
        }
        Log.i(
            AlbumLogTag,
            "album: loaded albums=0 items=0 in ${System.currentTimeMillis() - startedAt}ms (errors=${errors.size})",
        )
        return emptyList()
    }
    val grouped = LinkedHashMap<String, MutableList<GalleryMediaItem>>()
    for (item in items) {
        grouped.getOrPut(item.bucketKey) { ArrayList() }.add(item)
    }
    val unknownName = context.getString(R.string.chat_gallery_other_folder)
    val albums = grouped.map { (key, list) ->
        val sorted = list.sortedByDescending { it.dateTaken }
        GalleryAlbum(
            key = key,
            name = sorted.firstOrNull { it.bucketName.isNotBlank() }?.bucketName ?: unknownName,
            items = sorted,
        )
    }.sortedWith(
        compareByDescending<GalleryAlbum> { it.items.firstOrNull()?.dateTaken ?: 0L }
            .thenByDescending { it.items.size },
    )
    Log.i(
        AlbumLogTag,
        "album: loaded albums=${albums.size} items=${items.size} in ${System.currentTimeMillis() - startedAt}ms" +
            " (errors=${errors.size})",
    )
    return albums
}

/**
 * 查询单个 volume 的图片或视频并追加到 [out]。
 * 返回本次查询是否合法执行（拿到 cursor 即算成功，0 行也算）；异常写入 [errors] 并打日志。
 */
private fun queryGalleryMedia(
    context: Context,
    volume: String,
    images: Boolean,
    out: MutableList<GalleryMediaItem>,
    errors: MutableList<Throwable>,
): Boolean {
    val type = if (images) "images" else "videos"
    val collection = if (images) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(volume)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
    } else {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(volume)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
    }
    val projection = arrayOf(
        BaseColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.BUCKET_ID,
        MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
        MediaStore.MediaColumns.DATE_TAKEN,
        MediaStore.MediaColumns.DATE_ADDED,
        MediaStore.MediaColumns.MIME_TYPE,
    ) + if (images) emptyArray() else arrayOf(MediaStore.MediaColumns.DURATION)
    val addedBefore = out.size
    return try {
        val cursor = context.contentResolver.query(
            collection,
            projection,
            null,
            null,
            "${MediaStore.MediaColumns.DATE_ADDED} DESC",
        )
        if (cursor == null) {
            Log.w(AlbumLogTag, "album: query volume=$volume type=$type cursor=null")
        } else {
            cursor.use { c ->
                val rowCount = c.count
                val idIdx = c.getColumnIndex(BaseColumns._ID)
                val nameIdx = c.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                val bucketIdIdx = c.getColumnIndex(MediaStore.MediaColumns.BUCKET_ID)
                val bucketNameIdx = c.getColumnIndex(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
                val dateTakenIdx = c.getColumnIndex(MediaStore.MediaColumns.DATE_TAKEN)
                val dateAddedIdx = c.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED)
                val durationIdx = c.getColumnIndex(MediaStore.MediaColumns.DURATION)
                if (idIdx >= 0) {
                    while (c.moveToNext()) {
                        val id = c.getLong(idIdx)
                        val bucketId = if (bucketIdIdx >= 0) c.getString(bucketIdIdx).orEmpty() else ""
                        val bucketName = if (bucketNameIdx >= 0) c.getString(bucketNameIdx).orEmpty() else ""
                        val dateTaken = if (dateTakenIdx >= 0) c.getLong(dateTakenIdx) else 0L
                        val dateAdded = if (dateAddedIdx >= 0) c.getLong(dateAddedIdx) else 0L
                        // DATE_TAKEN 常见为毫秒，DATE_ADDED 为秒；统一取较大的有效时间做排序键。
                        val sortTime = maxOf(dateTaken, dateAdded * 1000L)
                        out += GalleryMediaItem(
                            id = id,
                            uri = ContentUris.withAppendedId(collection, id),
                            bucketKey = "${volume}_$bucketId",
                            bucketName = bucketName,
                            displayName = if (nameIdx >= 0) c.getString(nameIdx).orEmpty() else "",
                            isVideo = !images,
                            dateTaken = sortTime,
                            durationMs = if (!images && durationIdx >= 0) c.getLong(durationIdx) else 0L,
                        )
                    }
                } else {
                    Log.w(AlbumLogTag, "album: query volume=$volume type=$type missing _id column")
                }
                Log.i(
                    AlbumLogTag,
                    "album: query volume=$volume type=$type rows=$rowCount added=${out.size - addedBefore}",
                )
            }
        }
        true
    } catch (t: Throwable) {
        errors += t
        Log.w(AlbumLogTag, "album: query failed volume=$volume type=$type: ${t.javaClass.simpleName}: ${t.message}", t)
        false
    }
}

/**
 * 缩略图并发上限：首屏/快速滑动时最多 4 个 loadThumbnail 同时跑，
 * 避免一次性把几十张图同时压给 MediaProvider 造成卡顿。
 */
private val GalleryThumbSemaphore = Semaphore(4)

/** 缩略图 LRU（按像素估算占用量，上限约 24MB，避免滚动时反复解码）。 */
private object GalleryThumbCache : LruCache<String, ImageBitmap>(24 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap): Int =
        ((value.width.toLong() * value.height * 4L) / 1024L).toInt().coerceAtLeast(1)
}

@Composable
internal fun rememberGalleryThumbnail(uri: Uri, sizePx: Int = 256): ImageBitmap? {
    val context = LocalContext.current
    val key = "$uri@$sizePx"
    var image by remember(uri, sizePx) { mutableStateOf(GalleryThumbCache.get(key)) }
    LaunchedEffect(uri, sizePx) {
        if (image != null) return@LaunchedEffect
        val cached = GalleryThumbCache.get(key)
        if (cached != null) {
            image = cached
            return@LaunchedEffect
        }
        // 解码成功先入缓存再返回：即使滚动离开导致协程取消，下次滑回来也能直接命中。
        val decoded = withContext(Dispatchers.IO) {
            GalleryThumbSemaphore.withPermit {
                GalleryThumbCache.get(key) ?: decodeGalleryThumbnail(context, uri, sizePx)?.also {
                    GalleryThumbCache.put(key, it)
                }
            }
        }
        if (decoded != null) image = decoded
    }
    return image
}

private fun decodeGalleryThumbnail(context: Context, uri: Uri, sizePx: Int): ImageBitmap? =
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.contentResolver.loadThumbnail(uri, Size(sizePx, sizePx), null)
                ?.asImageBitmap()
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while (bounds.outWidth / sample > sizePx * 2 || bounds.outHeight / sample > sizePx * 2) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
            }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }?.asImageBitmap()
        }
    }.getOrNull()

internal fun formatGalleryDuration(durationMs: Long): String {
    if (durationMs <= 0L) return ""
    val totalSec = durationMs / 1000L
    return String.format(Locale.ROOT, "%d:%02d", totalSec / 60, totalSec % 60)
}

/**
 * 自带相册选择页入口（M3E / Miuix 共用状态与权限、数据加载）：
 * - 走 TIM 宿主已授予的媒体权限直接读 MediaStore（独立 App 则自行申请权限），不跳 TIM 原生相册；
 * - 读取全部分区、全部 bucket（相册文件夹），短时缓存元数据，二次打开立即出网格；
 * - 多选最多 9 项，切换文件夹不清空已选；确认后把 content:// URI 交给聊天页现有复制到缓存/待发送预览条流程；
 * - 顶栏「其他应用」用 ACTION_GET_CONTENT chooser（任意第三方相册/文件管理器）；
 * - 无权限或空相册时提供「系统照片选择器」（PickMultipleVisualMedia，免存储权限）兜底。
 */
@Composable
internal fun ChatGalleryPickerScreen(
    onDismiss: () -> Unit,
    onPickedUris: (List<Uri>) -> Unit,
    onOpenSystemPicker: () -> Unit,
) {
    val context = LocalContext.current
    val isHost = AppDataSources.hasLiveDataSource
    // 宿主进程里 LocalContext 是包着宿主 Activity 的 ModuleContext（ContextWrapper），
    // checkSelfPermission 委托宿主 UID 判定（TIM 已授予 READ_MEDIA_IMAGES/VIDEO）；
    // 宿主模式直接信任宿主并尝试查询，查询若抛 SecurityException 再回退权限提示页兜底。
    var permissionGranted by remember { mutableStateOf(isHost || hasGalleryReadPermission(context)) }
    var albums by remember {
        mutableStateOf(if (permissionGranted) GalleryAlbumCache.albums else emptyList())
    }
    var loading by remember { mutableStateOf(permissionGranted && albums.isEmpty()) }
    var loadFailed by remember { mutableStateOf(false) }
    var currentAlbumKey by remember { mutableStateOf(GALLERY_ALL_KEY) }
    var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var reloadToken by remember { mutableIntStateOf(0) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        permissionGranted = hasGalleryReadPermission(context)
        Log.i(AlbumLogTag, "album: permission result granted=$permissionGranted")
        reloadToken++
    }
    val externalLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            // 与其他应用 chooser 共用的提取逻辑：支持 content://（单选 data / 多选 clipData）。
            val uris = extractPickedUris(result.data)
            if (uris.isNotEmpty()) onPickedUris(uris.take(MAX_PICK_IMAGES))
        }
    }
    LaunchedEffect(permissionGranted, reloadToken) {
        Log.i(
            AlbumLogTag,
            "album: screen load host=$isHost permission=$permissionGranted reloadToken=$reloadToken" +
                " ctx=${context.javaClass.simpleName}",
        )
        if (!permissionGranted) {
            loading = false
            loadFailed = false
            albums = emptyList()
            return@LaunchedEffect
        }
        // 刚打开且缓存仍新鲜：直接复用上次元数据，不再等待 MediaStore 全量查询。
        if (reloadToken == 0 && albums.isNotEmpty() && GalleryAlbumCache.isFresh()) {
            loading = false
            Log.i(AlbumLogTag, "album: cache hit albums=${albums.size}")
            return@LaunchedEffect
        }
        loadFailed = false
        // 有旧数据（过期缓存）时保留网格显示，后台静默刷新，不回到全屏转圈。
        if (albums.isEmpty()) loading = true
        val loaded = withContext(Dispatchers.IO) {
            runCatching { loadGalleryAlbums(context) }
        }
        loaded.onSuccess {
            albums = it
            GalleryAlbumCache.put(it)
            Log.i(AlbumLogTag, "album: screen loaded albums=${it.size}")
        }
        loaded.onFailure { error ->
            when (error) {
                is SecurityException -> {
                    // 权限检查通过但 MediaStore 实际拒绝（宿主/独立 App 权限被回收）：
                    // 回到权限兜底页，系统照片选择器 / 其他应用仍可用。
                    Log.w(AlbumLogTag, "album: screen security denied host=$isHost", error)
                    permissionGranted = false
                    loadFailed = false
                }
                else -> {
                    Log.w(AlbumLogTag, "album: screen load failed host=$isHost", error)
                    loadFailed = true
                }
            }
            if (albums.isEmpty()) albums = emptyList()
        }
        loading = false
        if (albums.none { it.key == currentAlbumKey }) currentAlbumKey = GALLERY_ALL_KEY
    }
    BackHandler(onBack = onDismiss)

    val launchOtherApps: () -> Unit = {
        val pickIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            addCategory(Intent.CATEGORY_OPENABLE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(
            pickIntent,
            context.getString(R.string.chat_gallery_other_apps),
        ).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { externalLauncher.launch(chooser) }.onFailure {
            Toast.makeText(
                context,
                R.string.chat_gallery_other_apps_unavailable,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    val requestPermission: () -> Unit = {
        if (isHost) {
            // 宿主进程权限由 TIM 声明/授予；模块的权限声明不会合并到宿主，避免无效请求。
            Toast.makeText(
                context,
                R.string.chat_gallery_permission_host_summary,
                Toast.LENGTH_SHORT,
            ).show()
        } else {
            runCatching { permissionLauncher.launch(galleryReadPermissions()) }
        }
    }
    val toggleItem: (GalleryMediaItem) -> Unit = { item ->
        val uri = item.uri
        selectedUris = if (uri in selectedUris) {
            selectedUris - uri
        } else if (selectedUris.size >= MAX_PICK_IMAGES) {
            Toast.makeText(
                context,
                context.getString(R.string.chat_gallery_max_selected, MAX_PICK_IMAGES),
                Toast.LENGTH_SHORT,
            ).show()
            selectedUris
        } else {
            selectedUris + uri
        }
    }
    val confirm: () -> Unit = {
        if (selectedUris.isNotEmpty()) onPickedUris(selectedUris)
    }

    val allAlbumName = stringResource(R.string.chat_gallery_all)
    val displayAlbums = remember(albums, allAlbumName) {
        val allItems = albums.flatMap { it.items }.sortedByDescending { it.dateTaken }
        listOf(GalleryAlbum(GALLERY_ALL_KEY, allAlbumName, allItems)) + albums
    }
    val currentAlbum = displayAlbums.firstOrNull { it.key == currentAlbumKey } ?: displayAlbums.first()
    // 有缓存内容时即使后台仍在刷新也不显示全屏 loading，避免等待感。
    val showLoading = loading && currentAlbum.items.isEmpty()

    when (LocalUiMode.current) {
        UiMode.Material -> ChatGalleryPickerMaterial(
            permissionGranted = permissionGranted,
            canRequestPermission = !isHost,
            loading = showLoading,
            loadFailed = loadFailed,
            albums = displayAlbums,
            currentAlbumKey = currentAlbum.key,
            currentAlbumName = currentAlbum.name,
            items = currentAlbum.items,
            selectedUris = selectedUris,
            showFolderPicker = showFolderPicker,
            onDismiss = onDismiss,
            onOpenFolderPicker = { showFolderPicker = true },
            onDismissFolderPicker = { showFolderPicker = false },
            onSelectAlbum = { key ->
                // 切换文件夹只切换列表，保留已选中的项目（角标序号跨文件夹继续显示）。
                currentAlbumKey = key
            },
            onToggleItem = toggleItem,
            onConfirm = confirm,
            onRequestPermission = requestPermission,
            onOpenSystemPicker = onOpenSystemPicker,
            onOpenOtherApps = launchOtherApps,
        )
        UiMode.Miuix -> ChatGalleryPickerMiuix(
            permissionGranted = permissionGranted,
            canRequestPermission = !isHost,
            loading = showLoading,
            loadFailed = loadFailed,
            albums = displayAlbums,
            currentAlbumKey = currentAlbum.key,
            currentAlbumName = currentAlbum.name,
            items = currentAlbum.items,
            selectedUris = selectedUris,
            showFolderPicker = showFolderPicker,
            onDismiss = onDismiss,
            onOpenFolderPicker = { showFolderPicker = true },
            onDismissFolderPicker = { showFolderPicker = false },
            onSelectAlbum = { key ->
                // 切换文件夹只切换列表，保留已选中的项目（角标序号跨文件夹继续显示）。
                currentAlbumKey = key
            },
            onToggleItem = toggleItem,
            onConfirm = confirm,
            onRequestPermission = requestPermission,
            onOpenSystemPicker = onOpenSystemPicker,
            onOpenOtherApps = launchOtherApps,
        )
    }
}
