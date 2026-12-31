package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

internal const val BOOTSTRAPPED_ADMIN_EMAIL = "thehossain882@gmail.com"

class NovaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun isCurrentUserAdminByClaim(user: FirebaseUser? = auth.currentUser): Boolean {
        return user != null && isBootstrappedAdminIdentity(user.email, user.isEmailVerified)
    }

    suspend fun checkIsAdmin(userId: String): Boolean {
        val currentUser = auth.currentUser ?: return false
        if (currentUser.uid != userId) return false
        if (isCurrentUserAdminByClaim(currentUser)) return true
        return try {
            val snap = db.collection("admins").document(userId).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/$userId")
            false
        }
    }

    fun observeIsAdmin(userId: String): Flow<Boolean> {
        val currentUser = auth.currentUser
        if (currentUser == null || userId.isBlank() || currentUser.uid != userId) {
            return flowOf(false)
        }
        if (isCurrentUserAdminByClaim(currentUser)) {
            return flowOf(true)
        }
        val path = "admins/$userId"
        return db.collection("admins").document(userId)
            .snapshots()
            .map { snap -> snap.exists() }
            .catch { error ->
                logFlowError(error, OperationType.GET, path, userId)
                emit(false)
            }
    }

    suspend fun ensureUserProfile(user: FirebaseUser, preferredLang: String, defaultClass: String): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeEmail = user.email?.trim()?.takeIf { it.length >= 3 }
                    ?: return Result.failure(IllegalStateException("Google account email is required to create a profile."))
                val safeName = user.displayName?.trim()?.takeIf { it.isNotEmpty() }
                    ?: safeEmail.substringBefore("@").ifBlank { "Student" }
                val role = if (isCurrentUserAdminByClaim(user)) "admin" else "student"
                val payload = buildMap<String, Any> {
                    put("userId", user.uid)
                    put("displayName", safeName.take(100))
                    put("email", safeEmail.take(160))
                    put("studentClass", defaultClass.trim().ifBlank { "class_8" }.take(32))
                    put("language", if (preferredLang == "en") "en" else "bn")
                    put("role", role)
                    user.photoUrl?.toString()?.takeIf { isValidHttpsUrl(it, 600) }
                        ?.let { put("photoUrl", it) }
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        if (auth.currentUser == null || userId.isBlank()) return@flow
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.GET, path, userId); throw error }
        )
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        studentClass: String,
        language: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user profile update." }
            val trimmedName = displayName.trim()
            val trimmedClass = studentClass.trim()
            require(trimmedName.isNotEmpty() && trimmedName.length <= 100) { "Name must be 1–100 characters." }
            require(trimmedClass.isNotEmpty() && trimmedClass.length <= 32) { "Class selection is required." }
            val updates = mapOf(
                "displayName" to trimmedName,
                "studentClass" to trimmedClass,
                "language" to if (language == "en") "en" else "bn",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeClasses(includeDrafts: Boolean = false): Flow<List<SchoolClass>> =
        observePublishedCollection("classes", SchoolClass::class.java, includeDrafts)

    fun observeSubjects(includeDrafts: Boolean = false): Flow<List<SubjectItem>> =
        observePublishedCollection("subjects", SubjectItem::class.java, includeDrafts)

    fun observeStudyMaterials(includeDrafts: Boolean = false): Flow<List<StudyMaterial>> =
        observePublishedCollection("studyMaterials", StudyMaterial::class.java, includeDrafts)

    fun observePdfs(includeDrafts: Boolean = false): Flow<List<PdfDocumentItem>> =
        observePublishedCollection("pdfLibrary", PdfDocumentItem::class.java, includeDrafts)

    fun observeLessons(includeDrafts: Boolean = false): Flow<List<LearningLesson>> =
        observePublishedCollection("learningContent", LearningLesson::class.java, includeDrafts)

    fun observeVideos(includeDrafts: Boolean = false): Flow<List<VideoClass>> =
        observePublishedCollection("videos", VideoClass::class.java, includeDrafts)

    fun observeNotices(includeDrafts: Boolean = false): Flow<List<NoticeItem>> =
        observePublishedCollection("notices", NoticeItem::class.java, includeDrafts)

    fun observeBookmarks(userId: String): Flow<List<BookmarkItem>> = flow {
        if (auth.currentUser == null || userId.isBlank()) return@flow
        val path = "users/$userId/bookmarks"
        emitAll(
            db.collection("users").document(userId).collection("bookmarks")
                .snapshots()
                .map { snap -> snap.toObjects(BookmarkItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeStudentProgress(userId: String): Flow<List<StudentProgressItem>> = flow {
        if (auth.currentUser == null || userId.isBlank()) return@flow
        val path = "users/$userId/studentProgress"
        emitAll(
            db.collection("users").document(userId).collection("studentProgress")
                .snapshots()
                .map { snap -> snap.toObjects(StudentProgressItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    suspend fun toggleBookmark(
        itemId: String,
        itemType: String,
        title: String,
        subtitle: String?,
        classId: String?,
        subjectName: String?,
        currentlyBookmarked: Boolean
    ): Result<Boolean> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bookmarks"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank() && title.isNotBlank()) { "Invalid bookmark item." }
            val safeDocId = "${itemType}_${sanitizeId(itemId)}".take(120)
            val docRef = db.collection("users").document(uid).collection("bookmarks").document(safeDocId)
            path = docRef.path
            if (currentlyBookmarked) {
                docRef.delete().await()
                Result.success(false)
            } else {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("itemId", itemId.trim().take(128))
                    put("itemType", itemType)
                    put("title", title.trim().take(200))
                    subtitle?.trim()?.takeIf { it.isNotEmpty() }?.take(200)?.let { put("subtitle", it) }
                    classId?.trim()?.takeIf { it.isNotEmpty() }?.take(128)?.let { put("classId", it) }
                    subjectName?.trim()?.takeIf { it.isNotEmpty() }?.take(80)?.let { put("subjectName", it) }
                    put("createdAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordProgress(
        itemId: String,
        itemType: String,
        title: String,
        subtitle: String? = null,
        classId: String? = null,
        subjectName: String? = null,
        score: Int = 0,
        totalQuestions: Int = 0,
        completed: Boolean = false,
        readNotice: Boolean = false
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/studentProgress"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank() && title.isNotBlank()) { "Invalid progress item." }
            val safeTotal = totalQuestions.coerceIn(0, 500)
            val safeScore = if (safeTotal > 0) score.coerceIn(0, safeTotal) else score.coerceIn(0, 500)
            val safeDocId = "${itemType}_${sanitizeId(itemId)}".take(120)
            val docRef = db.collection("users").document(uid).collection("studentProgress").document(safeDocId)
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = buildMap<String, Any> {
                    put("title", title.trim().take(200))
                    subtitle?.trim()?.takeIf { it.isNotEmpty() }?.take(200)?.let { put("subtitle", it) }
                    classId?.trim()?.takeIf { it.isNotEmpty() }?.take(128)?.let { put("classId", it) }
                    subjectName?.trim()?.takeIf { it.isNotEmpty() }?.take(80)?.let { put("subjectName", it) }
                    put("score", safeScore)
                    put("totalQuestions", safeTotal)
                    put("completed", completed || (existing.getBoolean("completed") == true))
                    put("readNotice", readNotice || (existing.getBoolean("readNotice") == true))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            } else {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("itemId", itemId.trim().take(128))
                    put("itemType", itemType)
                    put("title", title.trim().take(200))
                    subtitle?.trim()?.takeIf { it.isNotEmpty() }?.take(200)?.let { put("subtitle", it) }
                    classId?.trim()?.takeIf { it.isNotEmpty() }?.take(128)?.let { put("classId", it) }
                    subjectName?.trim()?.takeIf { it.isNotEmpty() }?.take(80)?.let { put("subjectName", it) }
                    put("score", safeScore)
                    put("totalQuestions", safeTotal)
                    put("completed", completed)
                    put("readNotice", readNotice)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun <T : Any> observePublishedCollection(
        collection: String,
        clazz: Class<T>,
        includeDrafts: Boolean
    ): Flow<List<T>> = flow {
        val uid = auth.currentUser?.uid ?: return@flow
        val query: Query = if (includeDrafts) {
            db.collection(collection)
        } else {
            db.collection(collection).whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logFlowError(error, OperationType.LIST, collection, uid); throw error }
        )
    }

    private fun logFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String?) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) return
        val exceptionToLog = fsError ?: (error as? Exception) ?: return
        if (expectedUid == null || auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "item" }
}

internal fun isValidHttpsUrl(url: String, maxLen: Int = 1000): Boolean =
    url.length in 9..maxLen && url.startsWith("https://") && url.none { it.isWhitespace() }

internal fun isBootstrappedAdminIdentity(email: String?, isEmailVerified: Boolean): Boolean =
    isEmailVerified && email?.trim().equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
