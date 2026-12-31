package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.LocalNovaStrings
import com.example.data.BookmarkItem
import com.example.data.LearningLesson
import com.example.data.NovaCatalogDefaults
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
import com.example.ui.components.NovaTopBar
import com.example.ui.components.SubjectFilterRow
import com.example.ui.theme.NovaNavy
import com.example.ui.theme.NovaSky
import com.example.ui.theme.NovaThemeDefaults

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearningScreen(
    classes: List<SchoolClass>,
    subjects: List<SubjectItem>,
    lessonsState: UiState<List<LearningLesson>>,
    bookmarks: List<BookmarkItem>,
    progressItems: List<StudentProgressItem>,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onMarkLessonOpened: (LearningLesson, Boolean) -> Unit,
    onQuizCompleted: (LearningLesson, Int, Int) -> Unit,
    onToggleBookmark: (LearningLesson) -> Unit
) {
    val strings = LocalNovaStrings.current
    val semantic = NovaThemeDefaults.colors
    val isBn = strings.language == AppLanguage.BENGALI

    // Prioritize Geography as the first selected subject (users can switch to All or any subject)
    var selectedClassId by remember { mutableStateOf<String?>(null) }
    var selectedSubjectId by remember { mutableStateOf<String?>("geography") }
    var activeLesson by remember { mutableStateOf<LearningLesson?>(null) }
    var quizMode by remember { mutableStateOf(false) }

    if (activeLesson != null) {
        val lesson = activeLesson!!
        BackHandler {
            if (quizMode) quizMode = false else activeLesson = null
        }
        if (quizMode && lesson.mcqs.isNotEmpty()) {
            QuizInterfaceScreen(
                lesson = lesson,
                onBack = { quizMode = false },
                onFinish = { score, total -> onQuizCompleted(lesson, score, total) }
            )
        } else {
            LessonDetailScreen(
                lesson = lesson,
                bookmarked = bookmarks.any { it.itemId == lesson.id && it.itemType == "lesson" },
                completed = progressItems.any { it.itemId == lesson.id && it.completed },
                onBack = { activeLesson = null },
                onToggleBookmark = { onToggleBookmark(lesson) },
                onMarkComplete = { onMarkLessonOpened(lesson, true) },
                onStartQuiz = { quizMode = true }
            )
        }
        return
    }

    val completedIds = remember(progressItems) {
        progressItems.filter { it.itemType == "lesson" && it.completed }.map { it.itemId }.toSet()
    }
    val quizScores = remember(progressItems) {
        progressItems.filter { it.itemType == "quiz" }.associateBy { it.itemId }
    }

    Scaffold(
        topBar = {
            NovaTopBar(
                title = strings.learning,
                subtitle = strings.learningDesc,
                onBack = if (showBackButton) onBack else null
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
            // Prioritized Geography Learning Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(NovaNavy, NovaSky)))
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.geographyFocus,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = strings.geographyFocusDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        if (lessonsState is UiState.Success && lessonsState.data.isNotEmpty()) {
                            val total = lessonsState.data.size
                            val done = lessonsState.data.count { it.id in completedIds }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { done.toFloat() / total.toFloat() },
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = 0.25f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$done / $total ${if (isBn) "পাঠ সম্পন্ন" else "lessons completed"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }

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

            when (lessonsState) {
                is UiState.Loading -> NovaLoadingState()
                is UiState.Error -> NovaErrorState(message = lessonsState.message)
                is UiState.Success -> {
                    val filtered = remember(lessonsState.data, selectedClassId, selectedSubjectId) {
                        lessonsState.data.filter { lesson ->
                            (selectedClassId == null || lesson.classId == selectedClassId) &&
                                (selectedSubjectId == null || lesson.subjectId == selectedSubjectId)
                        }.sortedBy { it.sortOrder }
                    }

                    if (filtered.isEmpty()) {
                        NovaEmptyState(
                            title = strings.geographyFocus,
                            message = strings.emptyLessons,
                            icon = Icons.Rounded.Public,
                            actionLabel = if (selectedSubjectId != null) strings.allSubjects else null,
                            onAction = if (selectedSubjectId != null) { { selectedSubjectId = null } } else null
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { lesson ->
                                val isDone = lesson.id in completedIds
                                val quizRecord = quizScores[lesson.id]
                                NovaOutlinedCard(
                                    onClick = {
                                        onMarkLessonOpened(lesson, false)
                                        activeLesson = lesson
                                    },
                                    modifier = Modifier.testTag("lesson_card_${lesson.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = if (isDone) "Completed" else "Not completed",
                                            tint = if (isDone) semantic.successFg else MaterialTheme.colorScheme.outline,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                NovaBadgePill(
                                                    text = NovaCatalogDefaults.classLabel(lesson.classId, isBn),
                                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                NovaBadgePill(
                                                    text = lesson.chapter,
                                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                                if (quizRecord != null) {
                                                    NovaBadgePill(
                                                        text = "${quizRecord.score}/${quizRecord.totalQuestions}",
                                                        containerColor = semantic.successBg,
                                                        contentColor = semantic.successFg
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = lesson.topicTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${lesson.qaItems.size} Q&A • ${lesson.mcqs.size} MCQ",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
private fun LessonDetailScreen(
    lesson: LearningLesson,
    bookmarked: Boolean,
    completed: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onMarkComplete: () -> Unit,
    onStartQuiz: () -> Unit
) {
    val strings = LocalNovaStrings.current
    val isBn = strings.language == AppLanguage.BENGALI

    Scaffold(
        topBar = {
            NovaTopBar(
                title = lesson.subjectName,
                subtitle = lesson.chapter,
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
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = lesson.topicTitle,
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = lesson.explanation,
                style = MaterialTheme.typography.bodyLarge
            )

            if (lesson.keyPoints.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isBn) "মূল পয়েন্টসমূহ" else "Key Takeaways",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        lesson.keyPoints.forEach { pt ->
                            Text("• $pt", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (lesson.qaItems.isNotEmpty()) {
                Text(
                    text = if (isBn) "গুরুত্বপূর্ণ প্রশ্ন ও উত্তর" else "Important Questions & Answers",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                lesson.qaItems.forEachIndexed { idx, qa ->
                    NovaOutlinedCard {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Q${idx + 1}. ${qa.question}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = qa.answer, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onMarkComplete,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (completed) (if (isBn) "সম্পন্ন" else "Completed")
                        else (if (isBn) "সম্পন্ন করুন" else "Mark Complete"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (lesson.mcqs.isNotEmpty()) {
                    Button(
                        onClick = onStartQuiz,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("start_quiz_button")
                    ) {
                        Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.startQuiz, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
        }
    }
}

@Composable
private fun QuizInterfaceScreen(
    lesson: LearningLesson,
    onBack: () -> Unit,
    onFinish: (Int, Int) -> Unit
) {
    val strings = LocalNovaStrings.current
    val semantic = NovaThemeDefaults.colors
    val isBn = strings.language == AppLanguage.BENGALI
    val answers = remember { mutableStateMapOf<Int, Int>() }
    var submitted by remember { mutableStateOf(false) }
    var finalScore by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            NovaTopBar(
                title = if (isBn) "MCQ কুইজ" else "MCQ Practice Quiz",
                subtitle = lesson.topicTitle,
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (submitted) {
                item {
                    val passed = finalScore >= lesson.mcqs.size / 2
                    Surface(
                        color = if (passed) semantic.successBg else semantic.dangerBg,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isBn) "আপনার স্কোর" else "Your Score",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$finalScore / ${lesson.mcqs.size}",
                                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (passed) semantic.successFg else semantic.dangerFg
                            )
                        }
                    }
                }
            }

            items(lesson.mcqs.indices.toList()) { qIdx ->
                val mcq = lesson.mcqs[qIdx]
                val chosen = answers[qIdx]
                val correct = mcq.correctIndex.toInt()
                NovaOutlinedCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "${qIdx + 1}. ${mcq.question}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        mcq.options.forEachIndexed { oIdx, optionText ->
                            val isSelected = chosen == oIdx
                            val bgColor = when {
                                submitted && oIdx == correct -> semantic.successBg
                                submitted && isSelected && oIdx != correct -> semantic.dangerBg
                                isSelected -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            }
                            Surface(
                                color = bgColor,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !submitted) { answers[qIdx] = oIdx }
                            ) {
                                Text(
                                    text = optionText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                )
                            }
                        }
                        if (submitted && mcq.explanation.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = mcq.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                if (!submitted) {
                    Button(
                        onClick = {
                            val score = lesson.mcqs.indices.count { i ->
                                answers[i] == lesson.mcqs[i].correctIndex.toInt()
                            }
                            finalScore = score
                            submitted = true
                            onFinish(score, lesson.mcqs.size)
                        },
                        enabled = answers.size == lesson.mcqs.size,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(if (isBn) "উত্তর জমা দিন" else "Submit Quiz")
                    }
                } else {
                    OutlinedButton(
                        onClick = onBack,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(strings.back)
                    }
                }
            }
        }
        }
    }
}
