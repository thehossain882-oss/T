package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.LocalNovaStrings
import com.example.data.LearningLesson
import com.example.data.NoticeItem
import com.example.data.PdfDocumentItem
import com.example.data.SchoolClass
import com.example.data.StudentProgressItem
import com.example.data.StudyMaterial
import com.example.data.SubjectItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VideoClass
import com.example.ui.NovaViewModel
import com.example.ui.components.NovaBadgePill
import com.example.ui.components.NovaEmptyState
import com.example.ui.components.NovaOutlinedCard
import com.example.ui.components.NovaTopBar
import com.example.ui.theme.NovaThemeDefaults

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPanelScreen(
    isAdmin: Boolean,
    classes: List<SchoolClass>,
    subjects: List<SubjectItem>,
    materialsState: UiState<List<StudyMaterial>>,
    pdfsState: UiState<List<PdfDocumentItem>>,
    lessonsState: UiState<List<LearningLesson>>,
    videosState: UiState<List<VideoClass>>,
    noticesState: UiState<List<NoticeItem>>,
    allUsers: List<UserProfile>,
    selectedStudentProgress: List<StudentProgressItem>,
    viewModel: NovaViewModel,
    onBack: () -> Unit
) {
    val strings = LocalNovaStrings.current

    if (!isAdmin) {
        Scaffold(topBar = { NovaTopBar(title = strings.adminPanel, onBack = onBack) }) { innerPadding ->
            NovaEmptyState(
                title = "Access Restricted",
                message = strings.adminNoticeHint,
                icon = Icons.Rounded.Lock,
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    val tabs = listOf("Notes", "PDFs", "Lessons", "Videos", "Notices", "Users")
    var activeTab by remember { mutableIntStateOf(0) }

    var showMaterialDialog by remember { mutableStateOf<Pair<Boolean, StudyMaterial?>>(false to null) }
    var showPdfDialog by remember { mutableStateOf<Pair<Boolean, PdfDocumentItem?>>(false to null) }
    var showLessonDialog by remember { mutableStateOf<Pair<Boolean, LearningLesson?>>(false to null) }
    var showVideoDialog by remember { mutableStateOf<Pair<Boolean, VideoClass?>>(false to null) }
    var showNoticeDialog by remember { mutableStateOf<Pair<Boolean, NoticeItem?>>(false to null) }
    var inspectingUser by remember { mutableStateOf<UserProfile?>(null) }

    if (showMaterialDialog.first) {
        val editing = showMaterialDialog.second
        MaterialFormDialog(
            existing = editing,
            classes = classes,
            subjects = subjects,
            onDismiss = { showMaterialDialog = false to null },
            onSave = { classId, subjectId, subjectName, title, chapter, summary, content, lang, published ->
                viewModel.saveStudyMaterial(
                    editing?.id, classId, subjectId, subjectName, title, chapter, summary, content, lang, published
                ) { ok -> if (ok) showMaterialDialog = false to null }
            }
        )
    }
    if (showPdfDialog.first) {
        val editing = showPdfDialog.second
        PdfFormDialog(
            existing = editing,
            classes = classes,
            subjects = subjects,
            onDismiss = { showPdfDialog = false to null },
            onSave = { classId, subjectId, subjectName, title, chapter, desc, url, size, pages, published ->
                viewModel.savePdf(
                    editing?.id, classId, subjectId, subjectName, title, chapter, desc, url, size, pages, published
                ) { ok -> if (ok) showPdfDialog = false to null }
            }
        )
    }
    if (showLessonDialog.first) {
        val editing = showLessonDialog.second
        LessonFormDialog(
            existing = editing,
            classes = classes,
            subjects = subjects,
            onDismiss = { showLessonDialog = false to null },
            onSave = { classId, subjectId, subjectName, chapter, topic, explanation, pts, qa, mcq, sort, published ->
                viewModel.saveLesson(
                    editing?.id, classId, subjectId, subjectName, chapter, topic, explanation, pts, qa, mcq, sort, published
                ) { ok -> if (ok) showLessonDialog = false to null }
            }
        )
    }
    if (showVideoDialog.first) {
        val editing = showVideoDialog.second
        VideoFormDialog(
            existing = editing,
            classes = classes,
            subjects = subjects,
            onDismiss = { showVideoDialog = false to null },
            onSave = { classId, subjectId, subjectName, title, chapter, desc, url, duration, published ->
                viewModel.saveVideo(
                    editing?.id, classId, subjectId, subjectName, chapter, title, desc, url, duration, published
                ) { ok -> if (ok) showVideoDialog = false to null }
            }
        )
    }
    if (showNoticeDialog.first) {
        val editing = showNoticeDialog.second
        NoticeFormDialog(
            existing = editing,
            onDismiss = { showNoticeDialog = false to null },
            onSave = { title, desc, cat, imp, published ->
                viewModel.saveNotice(editing?.id, title, desc, cat, imp, published) { ok ->
                    if (ok) showNoticeDialog = false to null
                }
            }
        )
    }
    val currentInspectingUser = inspectingUser
    if (currentInspectingUser != null) {
        val u = allUsers.firstOrNull { it.userId == currentInspectingUser.userId } ?: currentInspectingUser
        AlertDialog(
            onDismissRequest = {
                inspectingUser = null
                viewModel.clearStudentActivity()
            },
            title = { Text(u.displayName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(u.email, style = MaterialTheme.typography.bodySmall)
                    Text("Role:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("student", "teacher", "admin").forEach { role ->
                            FilterChip(
                                selected = u.role == role,
                                onClick = {
                                    viewModel.updateUserRole(u.userId, role)
                                },
                                label = { Text(role.replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Learning Activity (${selectedStudentProgress.size})", style = MaterialTheme.typography.labelLarge)
                    if (selectedStudentProgress.isEmpty()) {
                        Text("No activity recorded yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        selectedStudentProgress.take(8).forEach { act ->
                            Text(
                                "• ${act.title} [${act.itemType}]" +
                                    if (act.itemType == "quiz") " ${act.score}/${act.totalQuestions}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    inspectingUser = null
                    viewModel.clearStudentActivity()
                }) { Text("Close") }
            }
        )
    }

    Scaffold(
        topBar = {
            NovaTopBar(
                title = strings.adminPanel,
                subtitle = "Role-Verified Content Manager",
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (activeTab < 5) {
                FloatingActionButton(
                    onClick = {
                        when (activeTab) {
                            0 -> showMaterialDialog = true to null
                            1 -> showPdfDialog = true to null
                            2 -> showLessonDialog = true to null
                            3 -> showVideoDialog = true to null
                            4 -> showNoticeDialog = true to null
                        }
                    },
                    modifier = Modifier.testTag("admin_add_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add new content")
                }
            }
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
        ) {
            PrimaryScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 12.dp) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        text = { Text(label) }
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        val list = (materialsState as? UiState.Success)?.data ?: emptyList()
                        if (list.isEmpty()) item { NovaEmptyState("No Study Materials", "Tap + to add your first note.") }
                        items(list, key = { it.id }) { item ->
                            AdminRowCard(
                                title = item.title,
                                subtitle = "${item.subjectName} • ${item.chapter}",
                                published = item.published,
                                onEdit = { showMaterialDialog = true to item },
                                onDelete = { viewModel.deleteDoc("studyMaterials", item.id) }
                            )
                        }
                    }
                    1 -> {
                        val list = (pdfsState as? UiState.Success)?.data ?: emptyList()
                        if (list.isEmpty()) item { NovaEmptyState("No PDFs", "Tap + to link an authorized HTTPS PDF.") }
                        items(list, key = { it.id }) { item ->
                            AdminRowCard(
                                title = item.title,
                                subtitle = "${item.subjectName} • ${item.chapter}",
                                published = item.published,
                                onEdit = { showPdfDialog = true to item },
                                onDelete = { viewModel.deleteDoc("pdfLibrary", item.id) }
                            )
                        }
                    }
                    2 -> {
                        val list = (lessonsState as? UiState.Success)?.data ?: emptyList()
                        if (list.isEmpty()) item { NovaEmptyState("No Lessons", "Tap + to add Geography or other lessons with Q&A and MCQs.") }
                        items(list, key = { it.id }) { item ->
                            AdminRowCard(
                                title = item.topicTitle,
                                subtitle = "${item.subjectName} • ${item.qaItems.size} Q&A • ${item.mcqs.size} MCQ",
                                published = item.published,
                                onEdit = { showLessonDialog = true to item },
                                onDelete = { viewModel.deleteDoc("learningContent", item.id) }
                            )
                        }
                    }
                    3 -> {
                        val list = (videosState as? UiState.Success)?.data ?: emptyList()
                        if (list.isEmpty()) item { NovaEmptyState("No Videos", "Tap + to add YouTube or HTTPS video classes.") }
                        items(list, key = { it.id }) { item ->
                            AdminRowCard(
                                title = item.title,
                                subtitle = "${item.subjectName} • ${item.sourceType}",
                                published = item.published,
                                onEdit = { showVideoDialog = true to item },
                                onDelete = { viewModel.deleteDoc("videos", item.id) }
                            )
                        }
                    }
                    4 -> {
                        val list = (noticesState as? UiState.Success)?.data ?: emptyList()
                        if (list.isEmpty()) item { NovaEmptyState("No Notices", "Tap + to publish an announcement.") }
                        items(list, key = { it.id }) { item ->
                            AdminRowCard(
                                title = item.title,
                                subtitle = "${item.category} • ${item.publishedDateLabel}",
                                published = item.published,
                                onEdit = { showNoticeDialog = true to item },
                                onDelete = { viewModel.deleteDoc("notices", item.id) }
                            )
                        }
                    }
                    5 -> {
                        if (allUsers.isEmpty()) item { NovaEmptyState("No Users", "Registered students will appear here.") }
                        items(allUsers, key = { it.userId.ifBlank { it.id } }) { user ->
                            NovaOutlinedCard(
                                onClick = {
                                    viewModel.loadStudentActivity(user.userId)
                                    inspectingUser = user
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            user.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    NovaBadgePill(
                                        text = user.role.uppercase(),
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // Required Admin Dashboard Footer
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${strings.appName} • ${strings.tagline}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = strings.createdByFounder,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun AdminRowCard(
    title: String,
    subtitle: String,
    published: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalNovaStrings.current
    val semantic = NovaThemeDefaults.colors
    NovaOutlinedCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NovaBadgePill(
                        text = if (published) strings.publish else strings.draft,
                        containerColor = if (published) semantic.successBg else semantic.warningBg,
                        contentColor = if (published) semantic.successFg else semantic.warningFg
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = semantic.dangerFg)
            }
        }
    }
}
