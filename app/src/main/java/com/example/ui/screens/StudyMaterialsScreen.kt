package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.LocalNovaStrings
import com.example.data.BookmarkItem
import com.example.data.NovaCatalogDefaults
import com.example.data.SchoolClass
import com.example.data.StudentProgressItem
import com.example.data.StudyMaterial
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyMaterialsScreen(
    classes: List<SchoolClass>,
    subjects: List<SubjectItem>,
    materialsState: UiState<List<StudyMaterial>>,
    bookmarks: List<BookmarkItem>,
    recentProgress: List<StudentProgressItem>,
    onBack: () -> Unit,
    onOpenMaterial: (StudyMaterial) -> Unit,
    onToggleBookmark: (StudyMaterial) -> Unit
) {
    val strings = LocalNovaStrings.current
    val isBn = strings.language == AppLanguage.BENGALI

    var selectedClassId by remember { mutableStateOf<String?>(null) }
    var selectedSubjectId by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var activeTab by remember { mutableIntStateOf(0) }
    var readingMaterial by remember { mutableStateOf<StudyMaterial?>(null) }

    if (readingMaterial != null) {
        val mat = readingMaterial!!
        BackHandler { readingMaterial = null }
        val isBookmarked = bookmarks.any { it.itemId == mat.id && it.itemType == "material" }
        Scaffold(
            topBar = {
                NovaTopBar(
                    title = mat.subjectName,
                    subtitle = "${NovaCatalogDefaults.classLabel(mat.classId, isBn)} • ${mat.chapter}",
                    onBack = { readingMaterial = null },
                    actions = {
                        BookmarkIconButton(
                            bookmarked = isBookmarked,
                            onToggle = { onToggleBookmark(mat) }
                        )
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
                    .widthIn(max = 720.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NovaBadgePill(
                        text = NovaCatalogDefaults.classLabel(mat.classId, isBn),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    NovaBadgePill(
                        text = mat.chapter,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = mat.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isBn) "লেখক: ${mat.authorName}" else "By ${mat.authorName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!mat.summary.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = mat.summary,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = mat.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(32.dp))
            }
            }
        }
        return
    }

    Scaffold(
        topBar = {
            NovaTopBar(
                title = strings.studyMaterials,
                subtitle = strings.studyMaterialsDesc,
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
            PrimaryTabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text(if (isBn) "সকল নোট" else "Browse", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text(strings.recentlyOpened, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text(strings.myBookmarks, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }

            if (activeTab == 1) {
                val recent = remember(recentProgress) {
                    recentProgress.filter { it.itemType == "material" }
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                if (recent.isEmpty()) {
                    NovaEmptyState(
                        title = strings.recentlyOpened,
                        message = strings.emptyRecent,
                        icon = Icons.Rounded.History
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(recent, key = { it.id }) { item ->
                            NovaOutlinedCard(onClick = {
                                if (materialsState is UiState.Success) {
                                    materialsState.data.firstOrNull { it.id == item.itemId }?.let {
                                        readingMaterial = it
                                    }
                                }
                            }) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                                    if (!item.subtitle.isNullOrBlank()) {
                                        Text(
                                            item.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (activeTab == 2) {
                val saved = remember(bookmarks) { bookmarks.filter { it.itemType == "material" } }
                if (saved.isEmpty()) {
                    NovaEmptyState(
                        title = strings.myBookmarks,
                        message = strings.emptyBookmarks,
                        icon = Icons.Rounded.AutoStories
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(saved, key = { it.id }) { bm ->
                            NovaOutlinedCard(onClick = {
                                if (materialsState is UiState.Success) {
                                    materialsState.data.firstOrNull { it.id == bm.itemId }?.let {
                                        readingMaterial = it
                                    }
                                }
                            }) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(bm.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        bm.subjectName ?: bm.subtitle ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(12.dp))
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
                Spacer(modifier = Modifier.height(8.dp))

                when (materialsState) {
                    is UiState.Loading -> NovaLoadingState()
                    is UiState.Error -> NovaErrorState(message = materialsState.message)
                    is UiState.Success -> {
                        val filtered = remember(materialsState.data, selectedClassId, selectedSubjectId, query) {
                            val q = query.trim().lowercase()
                            materialsState.data.filter { mat ->
                                (selectedClassId == null || mat.classId == selectedClassId) &&
                                    (selectedSubjectId == null || mat.subjectId == selectedSubjectId) &&
                                    (q.isEmpty() || mat.title.lowercase().contains(q) ||
                                        mat.subjectName.lowercase().contains(q) ||
                                        mat.chapter.lowercase().contains(q))
                            }.sortedByDescending { it.updatedAt?.seconds ?: 0L }
                        }

                        if (filtered.isEmpty()) {
                            NovaEmptyState(
                                title = if (query.isNotBlank()) strings.noResultsTitle else strings.studyMaterials,
                                message = if (query.isNotBlank()) strings.noResultsSubtitle else strings.emptyMaterials,
                                icon = Icons.Rounded.AutoStories
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(filtered, key = { it.id }) { mat ->
                                    val isBookmarked = bookmarks.any { it.itemId == mat.id && it.itemType == "material" }
                                    NovaOutlinedCard(
                                        onClick = {
                                            onOpenMaterial(mat)
                                            readingMaterial = mat
                                        },
                                        modifier = Modifier.testTag("material_card_${mat.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoStories,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    NovaBadgePill(
                                                        text = NovaCatalogDefaults.classLabel(mat.classId, isBn),
                                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                    NovaBadgePill(
                                                        text = mat.subjectName,
                                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = mat.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = mat.chapter,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            BookmarkIconButton(
                                                bookmarked = isBookmarked,
                                                onToggle = { onToggleBookmark(mat) }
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
