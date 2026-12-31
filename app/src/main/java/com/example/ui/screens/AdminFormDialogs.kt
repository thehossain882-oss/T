package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.LearningLesson
import com.example.data.McqItem
import com.example.data.NoticeItem
import com.example.data.PdfDocumentItem
import com.example.data.QaPair
import com.example.data.SchoolClass
import com.example.data.StudyMaterial
import com.example.data.SubjectItem
import com.example.data.VideoClass
import com.example.data.isValidHttpsUrl

@Composable
fun MaterialFormDialog(
    existing: StudyMaterial?,
    classes: List<SchoolClass>,
    subjects: List<SubjectItem>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String, Boolean) -> Unit
) {
    var classId by remember { mutableStateOf(existing?.classId ?: "class_8") }
    var subjectId by remember { mutableStateOf(existing?.subjectId ?: "geography") }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var chapter by remember { mutableStateOf(existing?.chapter ?: "") }
    var summary by remember { mutableStateOf(existing?.summary ?: "") }
    var content by remember { mutableStateOf(existing?.content ?: "") }
    var lang by remember { mutableStateOf(existing?.language ?: "bn") }
    var published by remember { mutableStateOf(existing?.published ?: true) }
    val selectedSubjectName = subjects.firstOrNull { it.id == subjectId }?.name ?: subjectId

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Study Material" else "Edit Study Material") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniSelectorRow("Class", classes.map { it.id to it.name }, classId) { classId = it }
                MiniSelectorRow("Subject", subjects.map { it.id to it.name }, subjectId) { subjectId = it }
                OutlinedTextField(title, { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(chapter, { chapter = it }, label = { Text("Chapter *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(summary, { summary = it }, label = { Text("Short Summary") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(content, { content = it }, label = { Text("Full Note Content *") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = lang == "bn", onClick = { lang = "bn" }, label = { Text("বাংলা") })
                    FilterChip(selected = lang == "en", onClick = { lang = "en" }, label = { Text("English") })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = published, onCheckedChange = { published = it })
                    Text("Published for students")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && chapter.isNotBlank() && content.isNotBlank(),
                onClick = { onSave(classId, subjectId, selectedSubjectName, title, chapter, summary, content, lang, published) }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun PdfFormDialog(
    existing: PdfDocumentItem?,
    classes: List<SchoolClass>,
    subjects: List<SubjectItem>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String, Int, Boolean) -> Unit
) {
    var classId by remember { mutableStateOf(existing?.classId ?: "class_8") }
    var subjectId by remember { mutableStateOf(existing?.subjectId ?: "geography") }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var chapter by remember { mutableStateOf(existing?.chapter ?: "") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var pdfUrl by remember { mutableStateOf(existing?.pdfUrl ?: "https://") }
    var sizeLabel by remember { mutableStateOf(existing?.fileSizeLabel ?: "") }
    var pageCount by remember { mutableStateOf((existing?.pageCount ?: 0L).toString()) }
    var published by remember { mutableStateOf(existing?.published ?: true) }
    val selectedSubjectName = subjects.firstOrNull { it.id == subjectId }?.name ?: subjectId

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add PDF Document" else "Edit PDF Document") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniSelectorRow("Class", classes.map { it.id to it.name }, classId) { classId = it }
                MiniSelectorRow("Subject", subjects.map { it.id to it.name }, subjectId) { subjectId = it }
                OutlinedTextField(title, { title = it }, label = { Text("PDF Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(chapter, { chapter = it }, label = { Text("Chapter *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(pdfUrl, { pdfUrl = it }, label = { Text("HTTPS PDF URL *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(sizeLabel, { sizeLabel = it }, label = { Text("Size (e.g. 2.4 MB)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(pageCount, { pageCount = it.filter(Char::isDigit) }, label = { Text("Pages") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = published, onCheckedChange = { published = it })
                    Text("Published for students")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && isValidHttpsUrl(pdfUrl.trim(), 1000),
                onClick = {
                    onSave(
                        classId, subjectId, selectedSubjectName, title, chapter.ifBlank { "General" },
                        desc, pdfUrl.trim(), sizeLabel, pageCount.toLongOrNull()?.coerceIn(0L, 5000L)?.toInt() ?: 0, published
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun VideoFormDialog(
    existing: VideoClass?,
    classes: List<SchoolClass>,
    subjects: List<SubjectItem>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String, String, Boolean) -> Unit
) {
    var classId by remember { mutableStateOf(existing?.classId ?: "class_8") }
    var subjectId by remember { mutableStateOf(existing?.subjectId ?: "geography") }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var chapter by remember { mutableStateOf(existing?.chapter ?: "") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var url by remember { mutableStateOf(existing?.videoUrl ?: "https://") }
    var duration by remember { mutableStateOf(existing?.durationLabel ?: "") }
    var published by remember { mutableStateOf(existing?.published ?: true) }
    val selectedSubjectName = subjects.firstOrNull { it.id == subjectId }?.name ?: subjectId

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Video Class" else "Edit Video Class") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniSelectorRow("Class", classes.map { it.id to it.name }, classId) { classId = it }
                MiniSelectorRow("Subject", subjects.map { it.id to it.name }, subjectId) { subjectId = it }
                OutlinedTextField(title, { title = it }, label = { Text("Video Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(chapter, { chapter = it }, label = { Text("Chapter *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(url, { url = it }, label = { Text("YouTube / HTTPS URL *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(duration, { duration = it }, label = { Text("Duration (e.g. 14:20)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = published, onCheckedChange = { published = it })
                    Text("Published for students")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && isValidHttpsUrl(url.trim(), 1000),
                onClick = { onSave(classId, subjectId, selectedSubjectName, title, chapter.ifBlank { "General" }, desc, url.trim(), duration, published) }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun NoticeFormDialog(
    existing: NoticeItem?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Boolean, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "General") }
    var important by remember { mutableStateOf(existing?.important ?: false) }
    var published by remember { mutableStateOf(existing?.published ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Publish Notice" else "Edit Notice") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(title, { title = it }, label = { Text("Notice Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(category, { category = it }, label = { Text("Category (Exam / Class / General)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(description, { description = it }, label = { Text("Notice Details *") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = important, onCheckedChange = { important = it })
                    Text("Mark as Important")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = published, onCheckedChange = { published = it })
                    Text("Published for students")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && description.isNotBlank(),
                onClick = { onSave(title, description, category.ifBlank { "General" }, important, published) }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun LessonFormDialog(
    existing: LearningLesson?,
    classes: List<SchoolClass>,
    subjects: List<SubjectItem>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, List<String>, List<QaPair>, List<McqItem>, Int, Boolean) -> Unit
) {
    var classId by remember { mutableStateOf(existing?.classId ?: "class_8") }
    var subjectId by remember { mutableStateOf(existing?.subjectId ?: "geography") }
    var chapter by remember { mutableStateOf(existing?.chapter ?: "Chapter 1") }
    var topicTitle by remember { mutableStateOf(existing?.topicTitle ?: "") }
    var explanation by remember { mutableStateOf(existing?.explanation ?: "") }
    var keyPointsText by remember { mutableStateOf(existing?.keyPoints?.joinToString("\n") ?: "") }
    var published by remember { mutableStateOf(existing?.published ?: true) }
    val qaList = remember { mutableStateListOf<QaPair>().apply { addAll(existing?.qaItems ?: emptyList()) } }
    val mcqList = remember { mutableStateListOf<McqItem>().apply { addAll(existing?.mcqs ?: emptyList()) } }

    // Inline quick-add Q&A and MCQ inputs
    var newQ by remember { mutableStateOf("") }
    var newA by remember { mutableStateOf("") }
    var mcqQ by remember { mutableStateOf("") }
    var mcqOpt0 by remember { mutableStateOf("") }
    var mcqOpt1 by remember { mutableStateOf("") }
    var mcqOpt2 by remember { mutableStateOf("") }
    var mcqOpt3 by remember { mutableStateOf("") }
    var mcqCorrect by remember { mutableIntStateOf(0) }

    val selectedSubjectName = subjects.firstOrNull { it.id == subjectId }?.name ?: subjectId

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Interactive Lesson" else "Edit Lesson") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniSelectorRow("Class", classes.map { it.id to it.name }, classId) { classId = it }
                MiniSelectorRow("Subject", subjects.map { it.id to it.name }, subjectId) { subjectId = it }
                OutlinedTextField(chapter, { chapter = it }, label = { Text("Chapter *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(topicTitle, { topicTitle = it }, label = { Text("Topic Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(explanation, { explanation = it }, label = { Text("Explanation *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(keyPointsText, { keyPointsText = it }, label = { Text("Key Points (one per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                Text("Q&A (${qaList.size})", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(newQ, { newQ = it }, label = { Text("Question") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(newA, { newA = it }, label = { Text("Answer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    enabled = newQ.isNotBlank() && newA.isNotBlank(),
                    onClick = { qaList.add(QaPair(newQ.trim(), newA.trim())); newQ = ""; newA = "" }
                ) { Text("+ Add Q&A") }

                Text("MCQs (${mcqList.size})", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(mcqQ, { mcqQ = it }, label = { Text("MCQ Question") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(mcqOpt0, { mcqOpt0 = it }, label = { Text("Option A") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(mcqOpt1, { mcqOpt1 = it }, label = { Text("Option B") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(mcqOpt2, { mcqOpt2 = it }, label = { Text("Option C") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(mcqOpt3, { mcqOpt3 = it }, label = { Text("Option D") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("A", "B", "C", "D").forEachIndexed { idx, lbl ->
                        FilterChip(selected = mcqCorrect == idx, onClick = { mcqCorrect = idx }, label = { Text(lbl) })
                    }
                }
                OutlinedButton(
                    enabled = mcqQ.isNotBlank() && mcqOpt0.isNotBlank() && mcqOpt1.isNotBlank(),
                    onClick = {
                        val opts = listOf(mcqOpt0, mcqOpt1, mcqOpt2, mcqOpt3).filter { it.isNotBlank() }
                        val safeIdx = mcqCorrect.coerceIn(0, opts.lastIndex)
                        mcqList.add(McqItem(mcqQ.trim(), opts, safeIdx.toLong(), ""))
                        mcqQ = ""; mcqOpt0 = ""; mcqOpt1 = ""; mcqOpt2 = ""; mcqOpt3 = ""
                    }
                ) { Text("+ Add MCQ") }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = published, onCheckedChange = { published = it })
                    Text("Published for students")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = topicTitle.isNotBlank() && explanation.isNotBlank(),
                onClick = {
                    val points = keyPointsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(
                        classId, subjectId, selectedSubjectName, chapter, topicTitle,
                        explanation, points, qaList.toList(), mcqList.toList(),
                        (existing?.sortOrder ?: 0L).toInt(), published
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MiniSelectorRow(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Text(label, style = MaterialTheme.typography.labelMedium)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (id, name) ->
            FilterChip(
                selected = selected == id,
                onClick = { onSelect(id) },
                label = { Text(name, maxLines = 1) }
            )
        }
    }
}
