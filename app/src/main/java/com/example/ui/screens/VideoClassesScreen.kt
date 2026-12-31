package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.core.AppLanguage
import com.example.core.LocalNovaStrings
import com.example.data.BookmarkItem
import com.example.data.MediaUtils
import com.example.data.NovaCatalogDefaults
import com.example.data.SchoolClass
import com.example.data.StudentProgressItem
import com.example.data.SubjectItem
import com.example.data.UiState
import com.example.data.VideoClass
import com.example.data.extractYouTubeVideoId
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoClassesScreen(
    classes: List<SchoolClass>,
    subjects: List<SubjectItem>,
    videosState: UiState<List<VideoClass>>,
    bookmarks: List<BookmarkItem>,
    recentProgress: List<StudentProgressItem>,
    onBack: () -> Unit,
    onWatchVideo: (VideoClass) -> Unit,
    onToggleBookmark: (VideoClass) -> Unit
) {
    val strings = LocalNovaStrings.current
    val isBn = strings.language == AppLanguage.BENGALI

    var selectedClassId by remember { mutableStateOf<String?>(null) }
    var selectedSubjectId by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var activeVideo by remember { mutableStateOf<VideoClass?>(null) }

    val currentVideo = activeVideo
    if (currentVideo != null) {
        BackHandler { activeVideo = null }
        VideoPlayerScreen(
            video = currentVideo,
            bookmarked = bookmarks.any { it.itemId == currentVideo.id && it.itemType == "video" },
            onBack = { activeVideo = null },
            onToggleBookmark = { onToggleBookmark(currentVideo) }
        )
        return
    }

    Scaffold(
        topBar = {
            NovaTopBar(
                title = strings.videoClasses,
                subtitle = strings.videoClassesDesc,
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

            when (videosState) {
                is UiState.Loading -> NovaLoadingState()
                is UiState.Error -> NovaErrorState(message = videosState.message)
                is UiState.Success -> {
                    val filtered = remember(videosState.data, selectedClassId, selectedSubjectId, query) {
                        val q = query.trim().lowercase()
                        videosState.data.filter { vid ->
                            (selectedClassId == null || vid.classId == selectedClassId) &&
                                (selectedSubjectId == null || vid.subjectId == selectedSubjectId) &&
                                (q.isEmpty() || vid.title.lowercase().contains(q) ||
                                    vid.subjectName.lowercase().contains(q) ||
                                    vid.chapter.lowercase().contains(q))
                        }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    }
                    val watchedIds = remember(recentProgress) {
                        recentProgress.filter { it.itemType == "video" }.map { it.itemId }.toSet()
                    }

                    if (filtered.isEmpty()) {
                        NovaEmptyState(
                            title = if (query.isNotBlank()) strings.noResultsTitle else strings.videoClasses,
                            message = if (query.isNotBlank()) strings.noResultsSubtitle else strings.emptyVideos,
                            icon = Icons.Rounded.PlayCircle
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(filtered, key = { it.id }) { vid ->
                                val isBookmarked = bookmarks.any { it.itemId == vid.id && it.itemType == "video" }
                                val thumbUrl = vid.thumbnailUrl ?: extractYouTubeVideoId(vid.videoUrl)?.let {
                                    "https://img.youtube.com/vi/$it/hqdefault.jpg"
                                }
                                NovaOutlinedCard(
                                    onClick = {
                                        onWatchVideo(vid)
                                        activeVideo = vid
                                    },
                                    modifier = Modifier.testTag("video_card_${vid.id}")
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(16f / 9f)
                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!thumbUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = thumbUrl,
                                                    contentDescription = vid.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(54.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.62f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = strings.watchVideo,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(32.dp)
                                                )
                                            }
                                            if (!vid.durationLabel.isNullOrBlank()) {
                                                Surface(
                                                    color = Color.Black.copy(alpha = 0.72f),
                                                    shape = RoundedCornerShape(6.dp),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(8.dp)
                                                ) {
                                                    Text(
                                                        text = vid.durationLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    NovaBadgePill(
                                                        text = NovaCatalogDefaults.classLabel(vid.classId, isBn),
                                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                    NovaBadgePill(
                                                        text = vid.subjectName,
                                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                    if (vid.id in watchedIds) {
                                                        NovaBadgePill(
                                                            text = if (isBn) "দেখা হয়েছে" else "Watched",
                                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = vid.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = vid.chapter,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            BookmarkIconButton(
                                                bookmarked = isBookmarked,
                                                onToggle = { onToggleBookmark(vid) }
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
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun VideoPlayerScreen(
    video: VideoClass,
    bookmarked: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    val context = LocalContext.current
    val youtubeId = remember(video.videoUrl) { extractYouTubeVideoId(video.videoUrl) }

    Scaffold(
        topBar = {
            NovaTopBar(
                title = video.subjectName,
                subtitle = video.chapter,
                onBack = onBack,
                actions = {
                    BookmarkIconButton(bookmarked = bookmarked, onToggle = onToggleBookmark)
                }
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
                .widthIn(max = 760.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (youtubeId != null) {
                val embedUrl = "https://www.youtube-nocookie.com/embed/$youtubeId?rel=0&modestbranding=1"
                val webView = remember(context) {
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = true
                        webChromeClient = WebChromeClient()
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val target = request?.url?.toString() ?: return false
                                val isAllowedEmbed = target.startsWith("https://www.youtube-nocookie.com/embed/") ||
                                    target.startsWith("https://www.youtube.com/embed/") ||
                                    target.startsWith("about:blank")
                                return if (isAllowedEmbed) {
                                    false
                                } else {
                                    MediaUtils.openExternalUrl(context, target)
                                    true
                                }
                            }
                        }
                    }
                }
                DisposableEffect(webView) {
                    onDispose {
                        webView.stopLoading()
                        webView.loadUrl("about:blank")
                        webView.onPause()
                        webView.destroy()
                    }
                }
                AndroidView(
                    factory = { webView },
                    update = { view ->
                        if (view.url != embedUrl) {
                            view.loadUrl(embedUrl)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(Color.Black)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { MediaUtils.openExternalUrl(context, video.videoUrl) }) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Authorized Video")
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(20.dp)) {
                Text(text = video.title, style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${video.subjectName} • ${video.chapter}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                if (!video.description.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(text = video.description, style = MaterialTheme.typography.bodyLarge)
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { MediaUtils.openExternalUrl(context, video.videoUrl) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open in YouTube / External Player")
                }
            }
        }
        }
    }
}
