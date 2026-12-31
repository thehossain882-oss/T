package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val studentClass: String = "class_8",
    val language: String = "bn",
    val role: String = "student",
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SchoolClass(
    @DocumentId val id: String = "",
    val name: String = "",
    val nameBn: String = "",
    val gradeNumber: Long = 6L,
    val sortOrder: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubjectItem(
    @DocumentId val id: String = "",
    val classId: String = "",
    val name: String = "",
    val nameBn: String = "",
    val iconKey: String = "book",
    val sortOrder: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyMaterial(
    @DocumentId val id: String = "",
    val classId: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val title: String = "",
    val chapter: String = "",
    val summary: String? = null,
    val content: String = "",
    val language: String = "bn",
    val authorName: String = "",
    val authorId: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PdfDocumentItem(
    @DocumentId val id: String = "",
    val classId: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val title: String = "",
    val chapter: String = "",
    val description: String? = null,
    val pdfUrl: String = "",
    val fileSizeLabel: String? = null,
    val pageCount: Long = 0L,
    val authorId: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QaPair(
    val question: String = "",
    val answer: String = ""
)

@Keep
@IgnoreExtraProperties
data class McqItem(
    val question: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Long = 0L,
    val explanation: String = ""
)

@Keep
@IgnoreExtraProperties
data class LearningLesson(
    @DocumentId val id: String = "",
    val classId: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val chapter: String = "",
    val topicTitle: String = "",
    val explanation: String = "",
    val keyPoints: List<String> = emptyList(),
    val qaItems: List<QaPair> = emptyList(),
    val mcqs: List<McqItem> = emptyList(),
    val sortOrder: Long = 0L,
    val authorId: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoClass(
    @DocumentId val id: String = "",
    val classId: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val chapter: String = "",
    val title: String = "",
    val description: String? = null,
    val videoUrl: String = "",
    val thumbnailUrl: String? = null,
    val durationLabel: String? = null,
    val sourceType: String = "youtube",
    val authorId: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoticeItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "General",
    val important: Boolean = false,
    val publishedDateLabel: String = "",
    val authorName: String = "",
    val authorId: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookmarkItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemId: String = "",
    val itemType: String = "material",
    val title: String = "",
    val subtitle: String? = null,
    val classId: String? = null,
    val subjectName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentProgressItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemId: String = "",
    val itemType: String = "lesson",
    val title: String = "",
    val subtitle: String? = null,
    val classId: String? = null,
    val subjectName: String? = null,
    val score: Long = 0L,
    val totalQuestions: Long = 0L,
    val completed: Boolean = false,
    val readNotice: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Built-in structural class & subject categories (NOT fake educational content).
 * Admins can also add custom classes/subjects in Firestore, which merge seamlessly.
 */
object NovaCatalogDefaults {
    val classes: List<SchoolClass> = listOf(
        SchoolClass(id = "class_6", name = "Class 6", nameBn = "ষষ্ঠ শ্রেণি", gradeNumber = 6, sortOrder = 1),
        SchoolClass(id = "class_7", name = "Class 7", nameBn = "সপ্তম শ্রেণি", gradeNumber = 7, sortOrder = 2),
        SchoolClass(id = "class_8", name = "Class 8", nameBn = "অষ্টম শ্রেণি", gradeNumber = 8, sortOrder = 3),
        SchoolClass(id = "class_9", name = "Class 9", nameBn = "নবম শ্রেণি", gradeNumber = 9, sortOrder = 4),
        SchoolClass(id = "class_10", name = "Class 10", nameBn = "দশম শ্রেণি", gradeNumber = 10, sortOrder = 5)
    )

    val subjects: List<SubjectItem> = listOf(
        SubjectItem(id = "geography", name = "Geography", nameBn = "ভূগোল", iconKey = "public", sortOrder = 1),
        SubjectItem(id = "history", name = "History", nameBn = "ইতিহাস", iconKey = "history_edu", sortOrder = 2),
        SubjectItem(id = "mathematics", name = "Mathematics", nameBn = "গণিত", iconKey = "calculate", sortOrder = 3),
        SubjectItem(id = "physical_science", name = "Physical Science", nameBn = "ভৌত বিজ্ঞান", iconKey = "science", sortOrder = 4),
        SubjectItem(id = "life_science", name = "Life Science", nameBn = "জীবন বিজ্ঞান", iconKey = "biotech", sortOrder = 5),
        SubjectItem(id = "bengali", name = "Bengali", nameBn = "বাংলা", iconKey = "translate", sortOrder = 6),
        SubjectItem(id = "english", name = "English", nameBn = "ইংরেজি", iconKey = "menu_book", sortOrder = 7)
    )

    fun classLabel(classId: String, isBengali: Boolean): String {
        val found = classes.firstOrNull { it.id == classId } ?: return classId
        return if (isBengali) found.nameBn else found.name
    }

    fun subjectLabel(subjectId: String, fallback: String, isBengali: Boolean): String {
        val found = subjects.firstOrNull { it.id == subjectId } ?: return fallback
        return if (isBengali) found.nameBn else found.name
    }
}
