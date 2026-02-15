package com.nasy.assistant.ui.screens.music

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.nasy.assistant.data.local.FavoriteSong
import com.nasy.assistant.data.local.FavoritesManager
import com.nasy.assistant.data.remote.models.MusicAlbum
import com.nasy.assistant.data.remote.models.MusicArtist
import com.nasy.assistant.data.remote.models.MusicSong
import com.nasy.assistant.data.repository.MusicRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicScreen(token: String) {
    val repo = remember { MusicRepository() }
    val context = LocalContext.current
    val favManager = remember { FavoritesManager(context) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Альбомы", "Артисты", "Треки", "Избранное")

    var songs by remember { mutableStateOf<List<MusicSong>>(emptyList()) }
    var albums by remember { mutableStateOf<List<MusicAlbum>>(emptyList()) }
    var artists by remember { mutableStateOf<List<MusicArtist>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    val favorites by favManager.favorites.collectAsState()

    // Drill-down state
    var selectedAlbum by remember { mutableStateOf<MusicAlbum?>(null) }
    var selectedArtist by remember { mutableStateOf<MusicArtist?>(null) }
    var drillDownSongs by remember { mutableStateOf<List<MusicSong>>(emptyList()) }
    var isDrillDownLoading by remember { mutableStateOf(false) }

    // ExoPlayer
    val player = remember { ExoPlayer.Builder(context).build() }
    var currentPath by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var allPlayableSongs by remember { mutableStateOf<List<MusicSong>>(emptyList()) }

    DisposableEffect(Unit) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) {
                    isPlaying = false
                    currentPath = null
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    fun playSong(song: MusicSong) {
        val url = repo.streamUrl(song.path, token)
        if (currentPath == song.path && player.isPlaying) {
            player.pause()
        } else if (currentPath == song.path) {
            player.play()
        } else {
            currentPath = song.path
            player.setMediaItem(MediaItem.fromUri(url))
            player.prepare()
            player.play()
        }
    }

    fun load(tab: Int) {
        scope.launch {
            isLoading = true
            try {
                when (tab) {
                    0 -> albums = repo.getAlbums(token = token)
                    1 -> artists = repo.getArtists(token = token)
                    2 -> {
                        songs = repo.getSongs(token = token)
                        allPlayableSongs = songs
                    }
                }
            } catch (_: Exception) { }
            isLoading = false
        }
    }

    LaunchedEffect(selectedTab) {
        selectedAlbum = null
        selectedArtist = null
        if (selectedTab < 3) load(selectedTab) else isLoading = false
    }

    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { i, title ->
                Tab(selected = selectedTab == i, onClick = { selectedTab = i }, text = { Text(title) })
            }
        }

        Box(Modifier.weight(1f)) {
            if (isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else {
                when (selectedTab) {
                    0 -> {
                        if (selectedAlbum != null) {
                            AlbumSongsView(
                                album = selectedAlbum!!,
                                songs = drillDownSongs,
                                isLoading = isDrillDownLoading,
                                favorites = favorites,
                                currentPath = currentPath,
                                isPlaying = isPlaying,
                                onBack = { selectedAlbum = null },
                                onPlay = { playSong(it) },
                                onToggleFav = { song -> favManager.toggle(song.path, song.title, song.artist, song.album, song.duration) }
                            )
                        } else {
                            AlbumsGrid(albums) { album ->
                                selectedAlbum = album
                                isDrillDownLoading = true
                                scope.launch {
                                    try {
                                        drillDownSongs = repo.getAlbumSongs(album.name, token)
                                        allPlayableSongs = drillDownSongs
                                    } catch (_: Exception) { drillDownSongs = emptyList() }
                                    isDrillDownLoading = false
                                }
                            }
                        }
                    }
                    1 -> {
                        if (selectedArtist != null) {
                            ArtistSongsView(
                                artist = selectedArtist!!,
                                songs = drillDownSongs,
                                isLoading = isDrillDownLoading,
                                favorites = favorites,
                                currentPath = currentPath,
                                isPlaying = isPlaying,
                                onBack = { selectedArtist = null },
                                onPlay = { playSong(it) },
                                onToggleFav = { song -> favManager.toggle(song.path, song.title, song.artist, song.album, song.duration) }
                            )
                        } else {
                            ArtistsList(artists) { artist ->
                                selectedArtist = artist
                                isDrillDownLoading = true
                                scope.launch {
                                    try {
                                        drillDownSongs = repo.getArtistSongs(artist.name, token)
                                        allPlayableSongs = drillDownSongs
                                    } catch (_: Exception) { drillDownSongs = emptyList() }
                                    isDrillDownLoading = false
                                }
                            }
                        }
                    }
                    2 -> SongsList(songs, favorites, currentPath, isPlaying, ::playSong) { song ->
                        favManager.toggle(song.path, song.title, song.artist, song.album, song.duration)
                    }
                    3 -> FavoritesList(favorites, favManager, currentPath, isPlaying) { fav ->
                        playSong(MusicSong(fav.title, fav.path, fav.artist, fav.album, fav.duration))
                    }
                }
            }
        }

        // Now playing bar
        if (currentPath != null) {
            val nowPlaying = allPlayableSongs.find { it.path == currentPath }
            if (nowPlaying != null) {
                Surface(tonalElevation = 3.dp) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.MusicNote, null, modifier = Modifier.size(32.dp))
                        Column(
                            Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp)
                        ) {
                            Text(nowPlaying.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                            nowPlaying.artist?.let { Text(it, maxLines = 1, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                        IconButton(onClick = { playSong(nowPlaying) }) {
                            Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, "Play/Pause")
                        }
                        IconButton(onClick = { player.stop(); currentPath = null }) {
                            Icon(Icons.Default.Stop, "Stop")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumsGrid(albums: List<MusicAlbum>, onAlbumClick: (MusicAlbum) -> Unit) {
    if (albums.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Нет альбомов") }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(albums, key = { it.name }) { album ->
            Card(
                Modifier
                    .padding(4.dp)
                    .fillMaxWidth()
                    .clickable { onAlbumClick(album) }
            ) {
                Column(Modifier.padding(12.dp)) {
                    Icon(Icons.Default.Album, null, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(album.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                    album.artist?.let { Text(it, maxLines = 1, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }
}

@Composable
private fun ArtistsList(artists: List<MusicArtist>, onArtistClick: (MusicArtist) -> Unit) {
    if (artists.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Нет артистов") }
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(artists, key = { it.name }) { artist ->
            ListItem(
                headlineContent = { Text(artist.name) },
                leadingContent = { Icon(Icons.Default.Person, null) },
                trailingContent = { Icon(Icons.Default.ChevronRight, null) },
                modifier = Modifier.clickable { onArtistClick(artist) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlbumSongsView(
    album: MusicAlbum,
    songs: List<MusicSong>,
    isLoading: Boolean,
    favorites: List<FavoriteSong>,
    currentPath: String?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlay: (MusicSong) -> Unit,
    onToggleFav: (MusicSong) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(album.name) },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Назад") }
            }
        )
        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            SongsList(songs, favorites, currentPath, isPlaying, onPlay, onToggleFav)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArtistSongsView(
    artist: MusicArtist,
    songs: List<MusicSong>,
    isLoading: Boolean,
    favorites: List<FavoriteSong>,
    currentPath: String?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlay: (MusicSong) -> Unit,
    onToggleFav: (MusicSong) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(artist.name) },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Назад") }
            }
        )
        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            SongsList(songs, favorites, currentPath, isPlaying, onPlay, onToggleFav)
        }
    }
}

@Composable
private fun SongsList(
    songs: List<MusicSong>,
    favorites: List<FavoriteSong>,
    currentPath: String?,
    isPlaying: Boolean,
    onPlay: (MusicSong) -> Unit,
    onToggleFav: (MusicSong) -> Unit
) {
    if (songs.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Нет треков") }
        return
    }
    val favPaths = favorites.map { it.path }.toSet()

    LazyColumn(Modifier.fillMaxSize()) {
        items(songs, key = { it.path }) { song ->
            SongRow(
                song = song,
                isFav = song.path in favPaths,
                isCurrent = song.path == currentPath,
                isPlaying = song.path == currentPath && isPlaying,
                onPlay = { onPlay(song) },
                onToggleFav = { onToggleFav(song) }
            )
        }
    }
}

@Composable
private fun FavoritesList(
    favorites: List<FavoriteSong>,
    favManager: FavoritesManager,
    currentPath: String?,
    isPlaying: Boolean,
    onPlay: (FavoriteSong) -> Unit
) {
    if (favorites.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Нет избранного") }
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(favorites, key = { it.path }) { fav ->
            ListItem(
                headlineContent = { Text(fav.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                supportingContent = fav.artist?.let { { Text(it) } },
                leadingContent = {
                    IconButton(onClick = { onPlay(fav) }) {
                        Icon(
                            if (fav.path == currentPath && isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            "Play",
                            tint = if (fav.path == currentPath) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                trailingContent = {
                    IconButton(onClick = { favManager.remove(fav.path) }) {
                        Icon(Icons.Default.Favorite, null, tint = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    }
}

@Composable
private fun SongRow(
    song: MusicSong,
    isFav: Boolean,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onToggleFav: () -> Unit
) {
    ListItem(
        headlineContent = {
            Text(
                song.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        },
        supportingContent = {
            Text(
                listOfNotNull(song.artist, song.album).joinToString(" · "),
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        },
        leadingContent = {
            IconButton(onClick = onPlay) {
                Icon(
                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    "Play",
                    tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
        },
        trailingContent = {
            IconButton(onClick = onToggleFav) {
                Icon(
                    if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    null,
                    tint = if (isFav) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
            }
        },
        modifier = Modifier.clickable(onClick = onPlay)
    )
}
