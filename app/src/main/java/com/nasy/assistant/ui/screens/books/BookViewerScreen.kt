package com.nasy.assistant.ui.screens.books

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nasy.assistant.data.local.BookBookmark
import com.nasy.assistant.data.local.BookReaderPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipFile

@Composable
fun BookViewerScreen(file: File, onBack: () -> Unit) {
    val fileName = file.name.lowercase()
    when {
        fileName.endsWith(".pdf") -> PdfViewerScreen(file, onBack)
        fileName.endsWith(".epub") -> TextBookViewer(file, onBack, BookType.EPUB)
        fileName.endsWith(".fb2") -> TextBookViewer(file, onBack, BookType.FB2)
        else -> TextBookViewer(file, onBack, BookType.TXT)
    }
}

private enum class BookType { TXT, EPUB, FB2 }

// ============ Unified text-based book viewer (TXT, EPUB, FB2) ============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TextBookViewer(file: File, onBack: () -> Unit, type: BookType) {
    val context = LocalContext.current
    val prefs = remember { BookReaderPrefs(context) }
    val filePath = file.absolutePath

    var sections by remember { mutableStateOf<List<String>>(emptyList()) }
    var title by remember { mutableStateOf(file.nameWithoutExtension) }
    var isLoading by remember { mutableStateOf(true) }

    // TTS
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsSectionIndex by remember { mutableIntStateOf(-1) }
    var ttsSpeed by remember { mutableFloatStateOf(prefs.getTtsSpeed()) }

    // Bookmarks
    var bookmarks by remember { mutableStateOf(prefs.getBookmarks(filePath)) }
    var showBookmarks by remember { mutableStateOf(false) }

    // Position
    val savedPosition = remember { prefs.getPosition(filePath) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = savedPosition)
    val scope = rememberCoroutineScope()

    // Save position on changes
    LaunchedEffect(listState.firstVisibleItemIndex) {
        if (sections.isNotEmpty()) {
            prefs.savePosition(filePath, listState.firstVisibleItemIndex)
        }
    }

    // Init TTS
    DisposableEffect(Unit) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
            }
        }
        tts = engine
        onDispose {
            engine.stop()
            engine.shutdown()
        }
    }

    // Load content
    LaunchedEffect(file) {
        withContext(Dispatchers.IO) {
            when (type) {
                BookType.TXT -> {
                    val text = try { file.readText(Charsets.UTF_8) } catch (_: Exception) {
                        try { file.readText(Charsets.ISO_8859_1) } catch (_: Exception) { "Ошибка чтения" }
                    }
                    sections = text.split("\n\n", "\r\n\r\n").filter { it.isNotBlank() }.map { it.trim() }
                    title = file.nameWithoutExtension
                }
                BookType.EPUB -> {
                    sections = parseEpub(file)
                    title = file.nameWithoutExtension
                }
                BookType.FB2 -> {
                    val result = parseFb2(file)
                    title = result.first.ifEmpty { file.nameWithoutExtension }
                    sections = result.second
                }
            }
        }
        isLoading = false
    }

    fun speakFrom(index: Int) {
        val engine = tts ?: return
        if (!ttsReady || sections.isEmpty()) return

        engine.language = Locale("ru", "RU")
        engine.setSpeechRate(ttsSpeed)

        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                isSpeaking = true
            }
            override fun onDone(utteranceId: String?) {
                val nextIdx = ttsSectionIndex + 1
                if (nextIdx < sections.size) {
                    ttsSectionIndex = nextIdx
                    engine.speak(sections[nextIdx], TextToSpeech.QUEUE_FLUSH, null, "sec_$nextIdx")
                    scope.launch { listState.animateScrollToItem(nextIdx) }
                } else {
                    isSpeaking = false
                    ttsSectionIndex = -1
                }
            }
            @Deprecated("Deprecated")
            override fun onError(utteranceId: String?) {
                isSpeaking = false
            }
        })

        ttsSectionIndex = index
        engine.speak(sections[index], TextToSpeech.QUEUE_FLUSH, null, "sec_$index")
        scope.launch { listState.animateScrollToItem(index) }
    }

    fun stopTts() {
        tts?.stop()
        isSpeaking = false
        ttsSectionIndex = -1
    }

    fun toggleTts() {
        if (isSpeaking) {
            stopTts()
        } else {
            val startIdx = listState.firstVisibleItemIndex.coerceIn(0, (sections.size - 1).coerceAtLeast(0))
            if (sections.isNotEmpty()) speakFrom(startIdx)
        }
    }

    // Bookmarks bottom sheet
    if (showBookmarks) {
        BookmarksSheet(
            bookmarks = bookmarks,
            onNavigate = { pos ->
                showBookmarks = false
                scope.launch { listState.animateScrollToItem(pos) }
            },
            onDelete = { idx ->
                prefs.removeBookmark(filePath, idx)
                bookmarks = prefs.getBookmarks(filePath)
            },
            onDismiss = { showBookmarks = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title, maxLines = 1, style = MaterialTheme.typography.bodyMedium)
                        if (sections.isNotEmpty()) {
                            Text(
                                "${listState.firstVisibleItemIndex + 1} / ${sections.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { stopTts(); onBack() }) {
                        Icon(Icons.Default.ArrowBack, "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val pos = listState.firstVisibleItemIndex
                        val label = if (sections.isNotEmpty() && pos < sections.size) {
                            sections[pos].take(40) + if (sections[pos].length > 40) "..." else ""
                        } else "Закладка"
                        prefs.addBookmark(filePath, BookBookmark(pos, label))
                        bookmarks = prefs.getBookmarks(filePath)
                    }) {
                        Icon(Icons.Default.BookmarkAdd, "Добавить закладку")
                    }
                    IconButton(onClick = { showBookmarks = true }) {
                        BadgedBox(badge = {
                            if (bookmarks.isNotEmpty()) Badge { Text("${bookmarks.size}") }
                        }) {
                            Icon(Icons.Default.Bookmarks, "Закладки")
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (ttsReady && sections.isNotEmpty()) {
                TtsControlBar(
                    isSpeaking = isSpeaking,
                    speed = ttsSpeed,
                    onToggle = { toggleTts() },
                    onStop = { stopTts() },
                    onSpeedChange = { newSpeed ->
                        ttsSpeed = newSpeed
                        prefs.saveTtsSpeed(newSpeed)
                        tts?.setSpeechRate(newSpeed)
                    }
                )
            }
        }
    ) { padding ->
        if (isLoading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (sections.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text("Не удалось прочитать книгу") }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp)
            ) {
                itemsIndexed(sections) { index, section ->
                    val isCurrentTts = index == ttsSectionIndex && isSpeaking
                    Text(
                        section,
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        fontWeight = if (isCurrentTts) FontWeight.Medium else FontWeight.Normal,
                        color = if (isCurrentTts) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .padding(bottom = 12.dp)
                            .clickable {
                                if (isSpeaking) {
                                    speakFrom(index)
                                }
                            }
                    )
                }
            }
        }
    }
}

// ============ TTS Control Bar ============

@Composable
private fun TtsControlBar(
    isSpeaking: Boolean,
    speed: Float,
    onToggle: () -> Unit,
    onStop: () -> Unit,
    onSpeedChange: (Float) -> Unit
) {
    Surface(tonalElevation = 3.dp) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.RecordVoiceOver, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Озвучка", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.weight(1f))
                val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                speeds.forEach { s ->
                    FilterChip(
                        selected = speed == s,
                        onClick = { onSpeedChange(s) },
                        label = { Text("${s}x", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .height(28.dp)
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onToggle) {
                    Icon(
                        if (isSpeaking) Icons.Default.Pause else Icons.Default.PlayArrow,
                        if (isSpeaking) "Пауза" else "Озвучить",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                if (isSpeaking) {
                    IconButton(onClick = onStop) {
                        Icon(Icons.Default.Stop, "Стоп", modifier = Modifier.size(32.dp))
                    }
                }
            }
        }
    }
}

// ============ Bookmarks Sheet ============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookmarksSheet(
    bookmarks: List<BookBookmark>,
    onNavigate: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(16.dp)) {
            Text("Закладки", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 12.dp))
            if (bookmarks.isEmpty()) {
                Text("Нет закладок", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
            } else {
                bookmarks.forEachIndexed { idx, bm ->
                    ListItem(
                        headlineContent = { Text(bm.label, maxLines = 2) },
                        supportingContent = { Text("Позиция: ${bm.position + 1}") },
                        leadingContent = { Icon(Icons.Default.Bookmark, null) },
                        trailingContent = {
                            IconButton(onClick = { onDelete(idx) }) {
                                Icon(Icons.Default.Delete, "Удалить", tint = MaterialTheme.colorScheme.error)
                            }
                        },
                        modifier = Modifier.clickable { onNavigate(bm.position) }
                    )
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

// ============ PDF Viewer with Bookmarks + Position ============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PdfViewerScreen(file: File, onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { BookReaderPrefs(context) }
    val filePath = file.absolutePath

    val savedPage = remember { prefs.getPosition(filePath) }
    var currentPage by remember { mutableIntStateOf(savedPage) }
    var pageCount by remember { mutableIntStateOf(0) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    var bookmarks by remember { mutableStateOf(prefs.getBookmarks(filePath)) }
    var showBookmarks by remember { mutableStateOf(false) }

    val renderer = remember {
        try {
            val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            PdfRenderer(fd)
        } catch (_: Exception) { null }
    }

    DisposableEffect(Unit) {
        onDispose { renderer?.close() }
    }

    LaunchedEffect(renderer) {
        renderer?.let { pageCount = it.pageCount }
    }

    LaunchedEffect(currentPage) {
        prefs.savePosition(filePath, currentPage)
    }

    LaunchedEffect(currentPage, renderer) {
        renderer?.let { r ->
            withContext(Dispatchers.IO) {
                if (currentPage < r.pageCount) {
                    val page = r.openPage(currentPage)
                    val w = page.width * 2
                    val h = page.height * 2
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()
                    bitmap = bmp
                }
            }
        }
        scale = 1f; offsetX = 0f; offsetY = 0f
    }

    if (showBookmarks) {
        BookmarksSheet(
            bookmarks = bookmarks,
            onNavigate = { pos -> showBookmarks = false; currentPage = pos.coerceIn(0, (pageCount - 1).coerceAtLeast(0)) },
            onDelete = { idx ->
                prefs.removeBookmark(filePath, idx)
                bookmarks = prefs.getBookmarks(filePath)
            },
            onDismiss = { showBookmarks = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${currentPage + 1} / $pageCount", style = MaterialTheme.typography.bodyMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Назад") }
                },
                actions = {
                    IconButton(onClick = { if (currentPage > 0) currentPage-- }, enabled = currentPage > 0) {
                        Icon(Icons.Default.ChevronLeft, "Пред.")
                    }
                    IconButton(onClick = { if (currentPage < pageCount - 1) currentPage++ }, enabled = currentPage < pageCount - 1) {
                        Icon(Icons.Default.ChevronRight, "След.")
                    }
                    IconButton(onClick = {
                        prefs.addBookmark(filePath, BookBookmark(currentPage, "Стр. ${currentPage + 1}"))
                        bookmarks = prefs.getBookmarks(filePath)
                    }) {
                        Icon(Icons.Default.BookmarkAdd, "Закладка")
                    }
                    IconButton(onClick = { showBookmarks = true }) {
                        BadgedBox(badge = {
                            if (bookmarks.isNotEmpty()) Badge { Text("${bookmarks.size}") }
                        }) {
                            Icon(Icons.Default.Bookmarks, "Закладки")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            bitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "PDF page",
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
            } ?: CircularProgressIndicator()
        }
    }
}

// ============ Parsers ============

private fun parseEpub(file: File): List<String> {
    val chapters = mutableListOf<String>()
    try {
        val zip = ZipFile(file)
        val htmlEntries = zip.entries().asSequence()
            .filter { !it.isDirectory && (it.name.endsWith(".html", true) || it.name.endsWith(".xhtml", true) || it.name.endsWith(".htm", true)) }
            .sortedBy { it.name }
            .toList()

        for (entry in htmlEntries) {
            val text = stripHtml(zip.getInputStream(entry))
            if (text.isNotBlank()) {
                val paragraphs = text.split("\n").filter { it.isNotBlank() }.map { it.trim() }
                chapters.addAll(paragraphs)
            }
        }
        zip.close()
    } catch (_: Exception) { }
    return chapters
}

private fun parseFb2(file: File): Pair<String, List<String>> {
    val paragraphs = mutableListOf<String>()
    var bookTitle = ""
    try {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = false
        val parser = factory.newPullParser()
        parser.setInput(file.inputStream().bufferedReader(Charsets.UTF_8))

        var inBody = false
        var inTitle = false
        val currentParagraph = StringBuilder()
        var eventType = parser.eventType

        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name?.lowercase()) {
                        "body" -> inBody = true
                        "title" -> inTitle = true
                        "p" -> currentParagraph.clear()
                    }
                }
                XmlPullParser.TEXT -> {
                    val text = parser.text?.trim() ?: ""
                    if (text.isNotEmpty()) {
                        if (inTitle && !inBody && bookTitle.isEmpty()) {
                            bookTitle = text
                        }
                        if (inBody) {
                            currentParagraph.append(text)
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name?.lowercase()) {
                        "body" -> inBody = false
                        "title" -> {
                            inTitle = false
                            if (inBody && currentParagraph.isNotBlank()) {
                                paragraphs.add(currentParagraph.toString().trim())
                                currentParagraph.clear()
                            }
                        }
                        "p" -> {
                            if (inBody && currentParagraph.isNotBlank()) {
                                paragraphs.add(currentParagraph.toString().trim())
                                currentParagraph.clear()
                            }
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        if (currentParagraph.isNotBlank()) {
            paragraphs.add(currentParagraph.toString().trim())
        }
    } catch (_: Exception) { }
    return Pair(bookTitle, paragraphs)
}

private fun stripHtml(inputStream: InputStream): String {
    val sb = StringBuilder()
    val text = inputStream.bufferedReader().readText()
    var inTag = false
    var tagName = StringBuilder()
    var lastWasSpace = false
    for (c in text) {
        when {
            c == '<' -> { inTag = true; tagName.clear() }
            c == '>' -> {
                inTag = false
                val tag = tagName.toString().lowercase().trim()
                if (tag in listOf("p", "/p", "br", "br/", "div", "/div", "h1", "/h1", "h2", "/h2", "h3", "/h3")) {
                    sb.append("\n")
                    lastWasSpace = true
                }
                tagName.clear()
            }
            inTag -> tagName.append(c)
            else -> {
                if (c.isWhitespace()) {
                    if (!lastWasSpace) { sb.append(' '); lastWasSpace = true }
                } else {
                    sb.append(c); lastWasSpace = false
                }
            }
        }
    }
    return sb.toString()
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#x27;", "'")
        .replace("&laquo;", "\"")
        .replace("&raquo;", "\"")
        .replace("&mdash;", "—")
        .replace("&ndash;", "–")
        .trim()
}
