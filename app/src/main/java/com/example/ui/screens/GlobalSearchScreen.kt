package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.LocalNovaStrings
import com.example.data.LearningLesson
import com.example.data.NoticeItem
import com.example.data.NovaCatalogDefaults
import com.example.data.PdfDocumentItem
import com.example.data.SchoolClass
import com.example.data.StudyMaterial
import com.example.data.UiState
import com.example.data.VideoClass
import com.example.ui.components.ClassFilterRow
import com.example.ui.components.NovaBadgePill
import com.example.ui.components.NovaEmptyState
import com.example.ui.components.NovaOutlinedCard
import com.example.ui.components.NovaSearchField
import com.example.ui.components.NovaTopBar

private data class SearchResultRow(
    val id: String,
    val title: String,
    val subtitle: String,
    val typeLabel: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
fun GlobalSearchScreen(
    classes: List<SchoolClass>,
    materialsState: UiState<List<StudyMaterial>>,
    pdfsState: UiState<List<PdfDocumentItem>>,
    lessonsState: UiState<List<LearningLesson>>,
    videosState: UiState<List<VideoClass>>,
    noticesState: UiState<List<NoticeItem>>,
    onBack: () -> Unit,
    onNavigateRoute: (String) -> Unit
) {
    val strings = LocalNovaStrings.current
    val isBn = strings.language == AppLanguage.BENGALI
    var query by remember { mutableStateOf("") }
    var selectedClassId by remember { mutableStateOf<String?>(null) }

    val results = remember(query, selectedClassId, materialsState, pdfsState, lessonsState, videosState, noticesState) {
        val q = query.trim().lowercase()
        val list = mutableListOf<SearchResultRow>()
        if (q.isEmpty() && selectedClassId == null) return@remember list

        if (materialsState is UiState.Success) {
            materialsState.data.filter { m ->
                (selectedClassId == null || m.classId == selectedClassId) &&
                    (q.isEmpty() || m.title.lowercase().contains(q) || m.subjectName.lowercase().contains(q) || m.chapter.lowercase().contains(q))
            }.forEach { m ->
                list += SearchResultRow(
                    id = "m_${m.id}",
                    title = m.title,
                    subtitle = "${NovaCatalogDefaults.classLabel(m.classId, isBn)} • ${m.subjectName} • ${m.chapter}",
                    typeLabel = "Note",
                    icon = Icons.Rounded.AutoStories,
                    onClick = { onNavigateRoute("materials") }
                )
            }
        }
        if (pdfsState is UiState.Success) {
            pdfsState.data.filter { p ->
                (selectedClassId == null || p.classId == selectedClassId) &&
                    (q.isEmpty() || p.title.lowercase().contains(q) || p.subjectName.lowercase().contains(q) || p.chapter.lowercase().contains(q))
            }.forEach { p ->
                list += SearchResultRow(
                    id = "p_${p.id}",
                    title = p.title,
                    subtitle = "${NovaCatalogDefaults.classLabel(p.classId, isBn)} • ${p.subjectName}",
                    typeLabel = "PDF",
                    icon = Icons.Rounded.PictureAsPdf,
                    onClick = { onNavigateRoute("pdfs") }
                )
            }
        }
        if (lessonsState is UiState.Success) {
            lessonsState.data.filter { l ->
                (selectedClassId == null || l.classId == selectedClassId) &&
                    (q.isEmpty() || l.topicTitle.lowercase().contains(q) || l.subjectName.lowercase().contains(q) || l.chapter.lowercase().contains(q))
            }.forEach { l ->
                list += SearchResultRow(
                    id = "l_${l.id}",
                    title = l.topicTitle,
                    subtitle = "${NovaCatalogDefaults.classLabel(l.classId, isBn)} • ${l.subjectName} • ${l.chapter}",
                    typeLabel = "Lesson",
                    icon = Icons.Rounded.Public,
                    onClick = { onNavigateRoute("learning") }
                )
            }
        }
        if (videosState is UiState.Success) {
            videosState.data.filter { v ->
                (selectedClassId == null || v.classId == selectedClassId) &&
                    (q.isEmpty() || v.title.lowercase().contains(q) || v.subjectName.lowercase().contains(q) || v.chapter.lowercase().contains(q))
            }.forEach { v ->
                list += SearchResultRow(
                    id = "v_${v.id}",
                    title = v.title,
                    subtitle = "${NovaCatalogDefaults.classLabel(v.classId, isBn)} • ${v.subjectName}",
                    typeLabel = "Video",
                    icon = Icons.Rounded.PlayCircle,
                    onClick = { onNavigateRoute("videos") }
                )
            }
        }
        if (noticesState is UiState.Success && selectedClassId == null) {
            noticesState.data.filter { n ->
                q.isNotEmpty() && (n.title.lowercase().contains(q) || n.description.lowercase().contains(q))
            }.forEach { n ->
                list += SearchResultRow(
                    id = "n_${n.id}",
                    title = n.title,
                    subtitle = "${n.category} • ${n.publishedDateLabel}",
                    typeLabel = "Notice",
                    icon = Icons.Rounded.Campaign,
                    onClick = { onNavigateRoute("notices") }
                )
            }
        }
        list
    }

    Scaffold(
        topBar = { NovaTopBar(title = strings.searchTitle, onBack = onBack) }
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
            Spacer(modifier = Modifier.height(8.dp))

            if (query.isBlank() && selectedClassId == null) {
                NovaEmptyState(
                    title = strings.searchTitle,
                    message = strings.searchHint,
                    icon = Icons.Rounded.AutoStories
                )
            } else if (results.isEmpty()) {
                NovaEmptyState(
                    title = strings.noResultsTitle,
                    message = strings.noResultsSubtitle,
                    icon = Icons.Rounded.SearchOff
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(results, key = { it.id }) { row ->
                        NovaOutlinedCard(onClick = row.onClick) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = row.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = row.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = row.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                NovaBadgePill(
                                    text = row.typeLabel,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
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
