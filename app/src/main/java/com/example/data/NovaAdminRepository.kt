package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NovaAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: error("Authentication required.")

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = auth.currentUser?.uid ?: return@flow
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap -> snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr, OperationType.LIST, "users")
                    }
                    throw error
                }
        )
    }

    suspend fun updateUserRole(targetUserId: String, newRole: String): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            val currentUid = requireUserId()
            require(isValidFirestoreDocId(targetUserId)) { "Invalid target user ID." }
            require(newRole in listOf("student", "teacher", "admin")) { "Invalid role" }
            require(!(targetUserId == currentUid && newRole != "admin")) {
                "You cannot remove your own admin access."
            }

            val userRef = db.collection("users").document(targetUserId)
            val adminRef = db.collection("admins").document(targetUserId)
            val userSnap = userRef.get().await()
            require(userSnap.exists()) { "Target user profile not found." }

            val batch = db.batch()
            batch.update(userRef, mapOf("role" to newRole, "updatedAt" to FieldValue.serverTimestamp()))
            if (newRole == "admin") {
                val realEmail = userSnap.getString("email")?.trim()?.takeIf { it.length >= 3 }
                    ?: return Result.failure(IllegalStateException("User has no verified email on file."))
                batch.set(
                    adminRef,
                    mapOf(
                        "userId" to targetUserId,
                        "email" to realEmail.take(160),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.delete(adminRef)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStudyMaterial(
        existingId: String?,
        classId: String,
        subjectId: String,
        subjectName: String,
        title: String,
        chapter: String,
        summary: String,
        content: String,
        language: String,
        published: Boolean
    ): Result<Unit> {
        var path = "studyMaterials"
        return try {
            val uid = requireUserId()
            val authorName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Admin"
            require(title.trim().isNotEmpty() && title.length <= 200) { "Title is required (max 200 chars)." }
            require(chapter.trim().isNotEmpty() && chapter.length <= 120) { "Chapter is required." }
            require(content.trim().isNotEmpty() && content.length <= 40000) { "Content is required." }

            val col = db.collection("studyMaterials")
            if (existingId.isNullOrBlank()) {
                val docRef = col.document()
                path = docRef.path
                val payload = buildMap<String, Any> {
                    put("classId", classId)
                    put("subjectId", subjectId)
                    put("subjectName", subjectName)
                    put("title", title.trim())
                    put("chapter", chapter.trim())
                    summary.trim().takeIf { it.isNotEmpty() }?.take(600)?.let { put("summary", it) }
                    put("content", content.trim())
                    put("language", if (language == "en") "en" else "bn")
                    put("authorName", authorName.take(100))
                    put("authorId", uid)
                    put("published", published)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val docRef = col.document(existingId)
                path = docRef.path
                val updates = buildMap<String, Any> {
                    put("classId", classId)
                    put("subjectId", subjectId)
                    put("subjectName", subjectName)
                    put("title", title.trim())
                    put("chapter", chapter.trim())
                    val cleanSummary = summary.trim().take(600)
                    put("summary", if (cleanSummary.isNotEmpty()) cleanSummary else FieldValue.delete())
                    put("content", content.trim())
                    put("language", if (language == "en") "en" else "bn")
                    put("authorName", authorName.take(100))
                    put("published", published)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePdf(
        existingId: String?,
        classId: String,
        subjectId: String,
        subjectName: String,
        title: String,
        chapter: String,
        description: String,
        pdfUrl: String,
        fileSizeLabel: String,
        pageCount: Int,
        published: Boolean
    ): Result<Unit> {
        var path = "pdfLibrary"
        return try {
            val uid = requireUserId()
            val cleanUrl = pdfUrl.trim()
            require(title.trim().isNotEmpty() && title.length <= 200) { "Title is required." }
            require(isValidHttpsUrl(cleanUrl, 1000)) { "PDF URL must be a valid HTTPS link without spaces." }
            val col = db.collection("pdfLibrary")
            if (existingId.isNullOrBlank()) {
                val docRef = col.document()
                path = docRef.path
                val payload = buildMap<String, Any> {
                    put("classId", classId)
                    put("subjectId", subjectId)
                    put("subjectName", subjectName)
                    put("title", title.trim())
                    put("chapter", chapter.trim().ifEmpty { "General" })
                    description.trim().takeIf { it.isNotEmpty() }?.take(1000)?.let { put("description", it) }
                    put("pdfUrl", cleanUrl.take(1000))
                    fileSizeLabel.trim().takeIf { it.isNotEmpty() }?.take(40)?.let { put("fileSizeLabel", it) }
                    put("pageCount", pageCount.coerceIn(0, 5000))
                    put("authorId", uid)
                    put("published", published)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val docRef = col.document(existingId)
                path = docRef.path
                val updates = buildMap<String, Any> {
                    put("classId", classId)
                    put("subjectId", subjectId)
                    put("subjectName", subjectName)
                    put("title", title.trim())
                    put("chapter", chapter.trim().ifEmpty { "General" })
                    val cleanDesc = description.trim().take(1000)
                    put("description", if (cleanDesc.isNotEmpty()) cleanDesc else FieldValue.delete())
                    put("pdfUrl", cleanUrl.take(1000))
                    val cleanSize = fileSizeLabel.trim().take(40)
                    put("fileSizeLabel", if (cleanSize.isNotEmpty()) cleanSize else FieldValue.delete())
                    put("pageCount", pageCount.coerceIn(0, 5000))
                    put("published", published)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveVideo(
        existingId: String?,
        classId: String,
        subjectId: String,
        subjectName: String,
        chapter: String,
        title: String,
        description: String,
        videoUrl: String,
        durationLabel: String,
        published: Boolean
    ): Result<Unit> {
        var path = "videos"
        return try {
            val uid = requireUserId()
            val cleanUrl = videoUrl.trim()
            require(title.trim().isNotEmpty() && title.length <= 200) { "Title is required." }
            require(isValidHttpsUrl(cleanUrl, 1000)) { "Video URL must be a valid HTTPS link without spaces." }
            val youtubeId = extractYouTubeVideoId(cleanUrl)
            val sourceType = if (youtubeId != null) "youtube" else "direct"
            val thumb = youtubeId?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }
            val col = db.collection("videos")
            if (existingId.isNullOrBlank()) {
                val docRef = col.document()
                path = docRef.path
                val payload = buildMap<String, Any> {
                    put("classId", classId)
                    put("subjectId", subjectId)
                    put("subjectName", subjectName)
                    put("chapter", chapter.trim().ifEmpty { "General" })
                    put("title", title.trim())
                    description.trim().takeIf { it.isNotEmpty() }?.take(1500)?.let { put("description", it) }
                    put("videoUrl", cleanUrl.take(1000))
                    thumb?.let { put("thumbnailUrl", it) }
                    durationLabel.trim().takeIf { it.isNotEmpty() }?.take(40)?.let { put("durationLabel", it) }
                    put("sourceType", sourceType)
                    put("authorId", uid)
                    put("published", published)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val docRef = col.document(existingId)
                path = docRef.path
                val updates = buildMap<String, Any> {
                    put("classId", classId)
                    put("subjectId", subjectId)
                    put("subjectName", subjectName)
                    put("chapter", chapter.trim().ifEmpty { "General" })
                    put("title", title.trim())
                    val cleanDesc = description.trim().take(1500)
                    put("description", if (cleanDesc.isNotEmpty()) cleanDesc else FieldValue.delete())
                    put("videoUrl", cleanUrl.take(1000))
                    put("thumbnailUrl", thumb ?: FieldValue.delete())
                    val cleanDuration = durationLabel.trim().take(40)
                    put("durationLabel", if (cleanDuration.isNotEmpty()) cleanDuration else FieldValue.delete())
                    put("sourceType", sourceType)
                    put("published", published)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveNotice(
        existingId: String?,
        title: String,
        description: String,
        category: String,
        important: Boolean,
        published: Boolean
    ): Result<Unit> {
        var path = "notices"
        return try {
            val uid = requireUserId()
            val authorName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Admin"
            val dateLabel = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
            require(title.trim().isNotEmpty() && title.length <= 200) { "Notice title is required." }
            require(description.trim().isNotEmpty() && description.length <= 10000) { "Description is required." }
            val col = db.collection("notices")
            if (existingId.isNullOrBlank()) {
                val docRef = col.document()
                path = docRef.path
                val payload = mapOf(
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "category" to category.trim().ifEmpty { "General" }.take(60),
                    "important" to important,
                    "publishedDateLabel" to dateLabel,
                    "authorName" to authorName.take(100),
                    "authorId" to uid,
                    "published" to published,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val docRef = col.document(existingId)
                path = docRef.path
                val updates = mapOf(
                    "title" to title.trim(),
                    "description" to description.trim(),
                    "category" to category.trim().ifEmpty { "General" }.take(60),
                    "important" to important,
                    "publishedDateLabel" to dateLabel,
                    "authorName" to authorName.take(100),
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLesson(
        existingId: String?,
        classId: String,
        subjectId: String,
        subjectName: String,
        chapter: String,
        topicTitle: String,
        explanation: String,
        keyPoints: List<String>,
        qaItems: List<QaPair>,
        mcqs: List<McqItem>,
        sortOrder: Int,
        published: Boolean
    ): Result<Unit> {
        var path = "learningContent"
        return try {
            val uid = requireUserId()
            require(topicTitle.trim().isNotEmpty() && topicTitle.length <= 200) { "Topic title is required." }
            require(explanation.trim().isNotEmpty() && explanation.length <= 25000) { "Explanation is required." }
            val qaMaps = qaItems.take(40).map {
                mapOf("question" to it.question.trim(), "answer" to it.answer.trim())
            }
            val mcqMaps = mcqs.take(50).map {
                val cleanedOpts = it.options.map { o -> o.trim() }
                val maxIdx = cleanedOpts.lastIndex.coerceAtLeast(0)
                mapOf(
                    "question" to it.question.trim(),
                    "options" to cleanedOpts,
                    "correctIndex" to it.correctIndex.coerceIn(0L, maxIdx.toLong()),
                    "explanation" to it.explanation.trim()
                )
            }
            val col = db.collection("learningContent")
            if (existingId.isNullOrBlank()) {
                val docRef = col.document()
                path = docRef.path
                val payload = mapOf(
                    "classId" to classId,
                    "subjectId" to subjectId,
                    "subjectName" to subjectName,
                    "chapter" to chapter.trim().ifEmpty { "Chapter 1" },
                    "topicTitle" to topicTitle.trim(),
                    "explanation" to explanation.trim(),
                    "keyPoints" to keyPoints.map { it.trim() }.filter { it.isNotEmpty() }.take(30),
                    "qaItems" to qaMaps,
                    "mcqs" to mcqMaps,
                    "sortOrder" to sortOrder.coerceIn(0, 500),
                    "authorId" to uid,
                    "published" to published,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val docRef = col.document(existingId)
                path = docRef.path
                val updates = mapOf(
                    "classId" to classId,
                    "subjectId" to subjectId,
                    "subjectName" to subjectName,
                    "chapter" to chapter.trim().ifEmpty { "Chapter 1" },
                    "topicTitle" to topicTitle.trim(),
                    "explanation" to explanation.trim(),
                    "keyPoints" to keyPoints.map { it.trim() }.filter { it.isNotEmpty() }.take(30),
                    "qaItems" to qaMaps,
                    "mcqs" to mcqMaps,
                    "sortOrder" to sortOrder.coerceIn(0, 500),
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCustomSubject(
        classId: String,
        name: String,
        nameBn: String,
        iconKey: String
    ): Result<Unit> {
        var path = "subjects"
        return try {
            requireUserId()
            require(name.trim().isNotEmpty()) { "Subject name required." }
            val docRef = db.collection("subjects").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "classId" to classId,
                    "name" to name.trim().take(80),
                    "nameBn" to nameBn.trim().ifEmpty { name.trim() }.take(100),
                    "iconKey" to iconKey.ifBlank { "menu_book" }.take(40),
                    "sortOrder" to 10,
                    "published" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(collection: String, docId: String): Result<Unit> {
        val path = "$collection/$docId"
        return try {
            requireUserId()
            require(collection in ALLOWED_CONTENT_COLLECTIONS) { "Unsupported collection for deletion." }
            require(isValidFirestoreDocId(docId)) { "Invalid document ID." }
            db.collection(collection).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    internal companion object {
        val ALLOWED_CONTENT_COLLECTIONS = setOf(
            "classes",
            "subjects",
            "studyMaterials",
            "pdfLibrary",
            "learningContent",
            "videos",
            "notices"
        )
        private val DOC_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
        internal fun isValidFirestoreDocId(id: String): Boolean = DOC_ID_REGEX.matches(id)
    }
}
