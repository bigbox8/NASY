package com.nasy.assistant.ui.screens.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.nasy.assistant.data.remote.models.PhotoAlbum
import com.nasy.assistant.data.remote.models.PhotoItem
import com.nasy.assistant.data.repository.PhotosRepository
import kotlinx.coroutines.launch

@Composable
fun PhotosScreen(token: String) {
    val repo = remember { PhotosRepository() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var recentPhotos by remember { mutableStateOf<List<PhotoItem>>(emptyList()) }
    var albums by remember { mutableStateOf<List<PhotoAlbum>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedAlbum by remember { mutableStateOf<PhotoAlbum?>(null) }
    var viewingPhotoIndex by remember { mutableIntStateOf(-1) }
    var viewingPhotoList by remember { mutableStateOf<List<PhotoItem>>(emptyList()) }
    val scope = rememberCoroutineScope()

    fun load(tab: Int) {
        scope.launch {
            isLoading = true
            try {
                when (tab) {
                    0 -> recentPhotos = repo.getItems(token = token)
                    1 -> albums = repo.getAlbums(token = token)
                }
            } catch (_: Exception) { }
            isLoading = false
        }
    }

    LaunchedEffect(selectedTab) { load(selectedTab) }

    // Full photo viewer with pager
    if (viewingPhotoIndex >= 0 && viewingPhotoList.isNotEmpty()) {
        FullPhotoDialog(
            photos = viewingPhotoList,
            initialIndex = viewingPhotoIndex,
            repo = repo,
            token = token,
            onDismiss = { viewingPhotoIndex = -1 }
        )
    }

    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Последние") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Альбомы") })
        }

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            when (selectedTab) {
                0 -> PhotoGrid(recentPhotos, repo, token) { photo ->
                    viewingPhotoList = recentPhotos
                    viewingPhotoIndex = recentPhotos.indexOf(photo)
                }
                1 -> {
                    if (selectedAlbum != null) {
                        AlbumPhotosView(
                            album = selectedAlbum!!,
                            repo = repo,
                            token = token,
                            onBack = { selectedAlbum = null },
                            onPhotoClick = { photo, photos ->
                                viewingPhotoList = photos
                                viewingPhotoIndex = photos.indexOf(photo)
                            }
                        )
                    } else {
                        AlbumsList(albums) { selectedAlbum = it }
                    }
                }
            }
        }
    }
}

@Composable
private fun FullPhotoDialog(
    photos: List<PhotoItem>,
    initialIndex: Int,
    repo: PhotosRepository,
    token: String,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialIndex) { photos.size }
    val scope = rememberCoroutineScope()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val photo = photos[page]
                var scale by remember { mutableFloatStateOf(1f) }
                var offsetX by remember { mutableFloatStateOf(0f) }
                var offsetY by remember { mutableFloatStateOf(0f) }

                AsyncImage(
                    model = repo.thumbUrl(photo.id, "lg", photo.cacheKey ?: "", token),
                    contentDescription = photo.filename,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        )
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(0.5f, 5f)
                                offsetX += pan.x
                                offsetY += pan.y
                            }
                        }
                )
            }

            // Top bar with close and counter
            Row(
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${pagerState.currentPage + 1} / ${photos.size}",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, "Close", tint = Color.White)
                }
            }

            // Navigation arrows
            if (pagerState.currentPage > 0) {
                IconButton(
                    onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(8.dp)
                ) {
                    Icon(Icons.Default.ChevronLeft, "Предыдущее", tint = Color.White.copy(alpha = 0.7f))
                }
            }
            if (pagerState.currentPage < photos.size - 1) {
                IconButton(
                    onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(8.dp)
                ) {
                    Icon(Icons.Default.ChevronRight, "Следующее", tint = Color.White.copy(alpha = 0.7f))
                }
            }

            // Filename at bottom
            Text(
                photos[pagerState.currentPage].filename,
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            )
        }
    }
}

@Composable
private fun PhotoGrid(photos: List<PhotoItem>, repo: PhotosRepository, token: String, onPhotoClick: (PhotoItem) -> Unit) {
    if (photos.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Нет фото") }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(2.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(photos, key = { it.id }) { item ->
            AsyncImage(
                model = repo.thumbUrl(item.id, "m", item.cacheKey ?: "", token),
                contentDescription = item.filename,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .aspectRatio(1f)
                    .padding(1.dp)
                    .clickable { onPhotoClick(item) }
            )
        }
    }
}

@Composable
private fun AlbumsList(albums: List<PhotoAlbum>, onAlbumClick: (PhotoAlbum) -> Unit) {
    if (albums.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Нет альбомов") }
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(albums, key = { it.id }) { album ->
            ListItem(
                headlineContent = { Text(album.name) },
                supportingContent = { Text("${album.itemCount} фото") },
                leadingContent = { Icon(Icons.Default.PhotoAlbum, null) },
                trailingContent = { Icon(Icons.Default.ChevronRight, null) },
                modifier = Modifier.clickable { onAlbumClick(album) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlbumPhotosView(
    album: PhotoAlbum,
    repo: PhotosRepository,
    token: String,
    onBack: () -> Unit,
    onPhotoClick: (PhotoItem, List<PhotoItem>) -> Unit
) {
    var photos by remember { mutableStateOf<List<PhotoItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(album.id) {
        try {
            photos = repo.getItems(albumId = album.id, token = token, limit = 500)
        } catch (_: Exception) { }
        isLoading = false
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(album.name) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, "Назад")
                }
            }
        )
        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            PhotoGrid(photos, repo, token) { photo -> onPhotoClick(photo, photos) }
        }
    }
}
