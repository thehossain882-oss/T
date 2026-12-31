package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.LocalNovaStrings
import com.example.data.BookmarkItem
import com.example.data.MediaUtils
import com.example.data.NovaCatalogDefaults
import com.example.data.PdfDocumentItem
import com.example.data.SchoolClass
import com.example.data.StudentProgressItem
import com.example.data.SubjectItem
import com.example.data.UiState
import com.example.ui.components.BookmarkIconButton
import com.example.ui.components.ClassFilterRow
import com.example.ui.components.NovaBadgePill
import com.example.ui.components.NovaEmptyState
import com.example.ui.components.NovaErrorState
import com.example.ui.components.NovaLoadingState
import com.example.ui.components.NovaOutlinedCard
import com.example.ui.components.NovaSearchField
import com.example.ui.components.NovaTopBar
import com.example.ui.components.SubjectFilterRow
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PdfLibraryScreen(
    classes: List<SchoolClass>,
    subjects: List<SubjectItem>,
    pdfsState: UiState<List<PdfDocumentItem>>,
    bookmarks: List<BookmarkItem>,
    recentProgress: List<StudentProgressItem>,
    onBack: () -> Unit,
    onOpenPdf: (PdfDocumentItem) -> Unit,
    onToggleBookmark: (PdfDocumentItem) -> Unit,
    onMessage: (String) -> Unit
) {
    val strings = LocalNovaStrings.current
    val isBn = strings.language == AppLanguage.BENGALI

    var selectedClassId by remember { mutableStateOf<String?>(null) }
    var selectedSubjectId by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var activePdf by remember { mutableStateOf<PdfDocumentItem?>(null) }

    val currentPdf = activePdf
    if (currentPdf != null) {
        BackHandler { activePdf = null }
        InAppPdfReaderScreen(
            pdf = currentPdf,
            bookmarked = bookmarks.any { it.itemId == currentPdf.id && it.itemType == "pdf" },
            onBack = { activePdf = null },
            onToggleBookmark = { onToggleBookmark(currentPdf) },
            onMessage = onMessage
        )
        return
    }

    Scaffold(
        topBar = {
            NovaTopBar(
                title = strings.pdfLibrary,
                subtitle = strings.pdfLibraryDesc,
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            NovaSearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = strings.searchHint,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            ClassFilterRow(
                classes = classes,
                selectedClassId = selectedClassId,
                onSelectClass = { selectedClassId = it }
            )
            Spacer(modifier = Modifier.height(6.dp))
            SubjectFilterRow(
                subjects = subjects,
                selectedSubjectId = selectedSubjectId,
                onSelectSubject = { selectedSubjectId = it }
            )

            when (pdfsState) {
                is UiState.Loading -> NovaLoadingState()
                is UiState.Error -> NovaErrorState(message = pdfsState.message)
                is UiState.Success -> {
                    val filtered = remember(pdfsState.data, selectedClassId, selectedSubjectId, query) {
                        val q = query.trim().lowercase()
                        pdfsState.data.filter { doc ->
                            (selectedClassId == null || doc.classId == selectedClassId) &&
                                (selectedSubjectId == null || doc.subjectId == selectedSubjectId) &&
                                (q.isEmpty() || doc.title.lowercase().contains(q) ||
                                    doc.subjectName.lowercase().contains(q) ||
                                    doc.chapter.lowercase().contains(q))
                        }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    }

                    val recentIds = remember(recentProgress) {
                        recentProgress.filter { it.itemType == "pdf" }.map { it.itemId }.toSet()
                    }

                    if (filtered.isEmpty()) {
                        NovaEmptyState(
                            title = if (query.isNotBlank()) strings.noResultsTitle else strings.pdfLibrary,
                            message = if (query.isNotBlank()) strings.noResultsSubtitle else strings.emptyPdfs,
                            icon = Icons.Rounded.PictureAsPdf
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { doc ->
                                val isBookmarked = bookmarks.any { it.itemId == doc.id && it.itemType == "pdf" }
                                NovaOutlinedCard(
                                    onClick = {
                                        onOpenPdf(doc)
                                        activePdf = doc
                                    },
                                    modifier = Modifier.testTag("pdf_card_${doc.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(MaterialTheme.colorScheme.secondaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PictureAsPdf,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                NovaBadgePill(
                                                    text = NovaCatalogDefaults.classLabel(doc.classId, isBn),
                                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                if (doc.id in recentIds) {
                                                    NovaBadgePill(
                                                        text = if (isBn) "সাম্প্রতিক" else "Recent",
                                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = doc.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            val meta = buildString {
                                                append(doc.subjectName)
                                                append(" • ")
                                                append(doc.chapter)
                                                if (!doc.fileSizeLabel.isNullOrBlank()) append(" • ${doc.fileSizeLabel}")
                                                if (doc.pageCount > 0L) append(" • ${doc.pageCount}p")
                                            }
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BookmarkIconButton(
                                            bookmarked = isBookmarked,
                                            onToggle = { onToggleBookmark(doc) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun InAppPdfReaderScreen(
    pdf: PdfDocumentItem,
    bookmarked: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalNovaStrings.current

    var localFile by remember(pdf.id) { mutableStateOf<File?>(null) }
    var isLoading by remember(pdf.id) { mutableStateOf(true) }
    var errorMsg by remember(pdf.id) { mutableStateOf<String?>(null) }
    var pageIndex by remember(pdf.id) { mutableIntStateOf(0) }
    var pageCount by remember(pdf.id) { mutableIntStateOf(0) }
    var renderedBitmap by remember(pdf.id) { mutableStateOf<Bitmap?>(null) }
    var scale by remember(pdf.id) { mutableFloatStateOf(1f) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(pdf.pdfUrl, reloadKey) {
        isLoading = true
        errorMsg = null
        val res = MediaUtils.downloadPdfToCache(context, pdf.pdfUrl, pdf.id)
        if (res.isSuccess) {
            localFile = res.getOrNull()
        } else {
            errorMsg = res.exceptionOrNull()?.localizedMessage ?: "Failed to load PDF file."
        }
        isLoading = false
    }

    val renderMutex = remember(pdf.id) { Mutex() }
    var rendererHolder by remember(pdf.id) { mutableStateOf<Pair<ParcelFileDescriptor, PdfRenderer>?>(null) }

    DisposableEffect(localFile) {
        val file = localFile
        var localPfd: ParcelFileDescriptor? = null
        var localRenderer: PdfRenderer? = null
        if (file != null && file.exists()) {
            try {
                val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                localPfd = pfd
                val renderer = PdfRenderer(pfd)
                if (renderer.pageCount <= 0) {
                    renderer.close()
                    pfd.close()
                    localRenderer = null
                    localPfd = null
                    errorMsg = "This PDF document contains no readable pages."
                } else {
                    localRenderer = renderer
                    rendererHolder = pfd to renderer
                    pageCount = renderer.pageCount
                    pageIndex = 0
                }
            } catch (e: Exception) {
                try { localRenderer?.close() } catch (_: Exception) {}
                try { localPfd?.close() } catch (_: Exception) {}
                localRenderer = null
                localPfd = null
                errorMsg = "Invalid or unreadable PDF file: ${e.localizedMessage}"
            }
        }
        onDispose {
            rendererHolder = null
            renderedBitmap = null
            val r = localRenderer
            val p = localPfd
            scope.launch(Dispatchers.IO) {
                renderMutex.withLock {
                    try { r?.close() } catch (_: Exception) {}
                    try { p?.close() } catch (_: Exception) {}
                }
            }
        }
    }

    LaunchedEffect(rendererHolder, pageIndex) {
        val renderer = rendererHolder?.second ?: return@LaunchedEffect
        val bmp = try {
            withContext(Dispatchers.IO) {
                renderMutex.withLock {
                    if (pageIndex !in 0 until renderer.pageCount) return@withLock null
                    renderer.openPage(pageIndex).use { page ->
                        val rawW = (page.width * 2).coerceAtLeast(1)
                        val rawH = (page.height * 2).coerceAtLeast(1)
                        val maxDim = 1600f
                        val scaleFactor = minOf(1f, maxDim / maxOf(rawW, rawH))
                        val w = (rawW * scaleFactor).toInt().coerceAtLeast(1)
                        val h = (rawH * scaleFactor).toInt().coerceAtLeast(1)
                        val bitmap = createBitmap(w, h)
                        bitmap.eraseColor(android.graphics.Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IllegalStateException) {
            null
        } catch (e: OutOfMemoryError) {
            errorMsg = "PDF page is too large to render on this device."
            null
        }
        if (bmp != null) {
            renderedBitmap = bmp
        }
    }

    Scaffold(
        topBar = {
            NovaTopBar(
                title = pdf.title,
                subtitle = if (pageCount > 0) "Page ${pageIndex + 1} / $pageCount" else pdf.subjectName,
                onBack = onBack,
                actions = {
                    BookmarkIconButton(bookmarked = bookmarked, onToggle = onToggleBookmark)
                    IconButton(
                        enabled = localFile != null,
                        onClick = {
                            val file = localFile ?: return@IconButton
                            scope.launch {
                                val res = MediaUtils.savePdfToDownloads(context, file, pdf.title)
                                onMessage(res.getOrElse { it.localizedMessage ?: "Download failed" })
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = strings.downloadPdf)
                    }
                    IconButton(
                        onClick = {
                            val file = localFile
                            val ok = if (file != null) {
                                MediaUtils.sharePdf(context, file, pdf.title)
                            } else {
                                MediaUtils.shareLink(context, pdf.pdfUrl, pdf.title)
                            }
                            if (!ok) onMessage("No compatible app available to share.")
                        }
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = strings.sharePdf)
                    }
                }
            )
        },
        bottomBar = {
            if (pageCount > 0) {
                Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row {
                            IconButton(
                                onClick = { if (pageIndex > 0) { pageIndex--; scale = 1f } },
                                enabled = pageIndex > 0
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "Previous page")
                            }
                            Text(
                                text = "${pageIndex + 1} / $pageCount",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            IconButton(
                                onClick = { if (pageIndex < pageCount - 1) { pageIndex++; scale = 1f } },
                                enabled = pageIndex < pageCount - 1
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "Next page")
                            }
                        }
                        Row {
                            IconButton(onClick = { scale = (scale - 0.25f).coerceAtLeast(1f) }) {
                                Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out")
                            }
                            IconButton(onClick = { scale = (scale + 0.25f).coerceAtMost(3f) }) {
                                Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in")
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoading -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Loading PDF...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                errorMsg != null -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        NovaErrorState(
                            message = errorMsg ?: "Could not open PDF",
                            onRetry = { reloadKey++ }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = {
                            if (!MediaUtils.openExternalUrl(context, pdf.pdfUrl)) {
                                onMessage("No browser app found to open this link.")
                            }
                        }) {
                            Text("Open in Browser")
                        }
                    }
                }
                renderedBitmap != null -> {
                    Image(
                        bitmap = renderedBitmap!!.asImageBitmap(),
                        contentDescription = pdf.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                            .pointerInput(Unit) {
                                detectTransformGestures { _, _, zoom, _ ->
                                    scale = (scale * zoom).coerceIn(1f, 3.5f)
                                }
                            }
                            .graphicsLayer(scaleX = scale, scaleY = scale)
                    )
                }
            }
        }
    }
}
