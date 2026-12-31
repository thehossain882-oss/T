package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
import com.example.core.AppPreferences
import com.example.core.ThemeMode
import com.example.data.BookmarkItem
import com.example.data.LearningLesson
import com.example.data.McqItem
import com.example.data.NoticeItem
import com.example.data.NovaAdminRepository
import com.example.data.NovaCatalogDefaults
import com.example.data.NovaRepository
import com.example.data.PdfDocumentItem
import com.example.data.QaPair
import com.example.data.SchoolClass
import com.example.data.StudentProgressItem
import com.example.data.StudyMaterial
import com.example.data.SubjectItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VideoClass
import com.example.data.userFriendlyFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class NovaViewModel(
    private val repository: NovaRepository,
    private val adminRepository: NovaAdminRepository,
    private val preferences: AppPreferences,
    val currentUserId: String
) : ViewModel() {

    val isAdmin: StateFlow<Boolean> = repository.observeIsAdmin(currentUserId)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            repository.isCurrentUserAdminByClaim()
        )

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val language: StateFlow<AppLanguage> = preferences.language
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppLanguage.BENGALI)

    val themeMode: StateFlow<ThemeMode> = preferences.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ThemeMode.LIGHT)

    val selectedClassId: StateFlow<String> = preferences.selectedClassId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "class_8")

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { e ->
            unwrapAndLog("userProfile", e)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val customClasses: StateFlow<List<SchoolClass>> = isAdmin
        .flatMapLatest { admin -> repository.observeClasses(includeDrafts = admin) }
        .catch { e -> unwrapAndLog("classes", e); emit(emptyList()) }
        .map { list ->
            if (list.isEmpty()) NovaCatalogDefaults.classes
            else (NovaCatalogDefaults.classes + list).distinctBy { it.id }.sortedBy { it.sortOrder }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NovaCatalogDefaults.classes)

    val subjects: StateFlow<List<SubjectItem>> = isAdmin
        .flatMapLatest { admin -> repository.observeSubjects(includeDrafts = admin) }
        .catch { e -> unwrapAndLog("subjects", e); emit(emptyList()) }
        .map { list ->
            if (list.isEmpty()) NovaCatalogDefaults.subjects
            else (NovaCatalogDefaults.subjects + list).distinctBy { it.id }.sortedBy { it.sortOrder }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NovaCatalogDefaults.subjects)

    val materialsState: StateFlow<UiState<List<StudyMaterial>>> = isAdmin
        .flatMapLatest { admin -> repository.observeStudyMaterials(includeDrafts = admin) }
        .asUiState("materials")

    val pdfsState: StateFlow<UiState<List<PdfDocumentItem>>> = isAdmin
        .flatMapLatest { admin -> repository.observePdfs(includeDrafts = admin) }
        .asUiState("pdfs")

    val lessonsState: StateFlow<UiState<List<LearningLesson>>> = isAdmin
        .flatMapLatest { admin -> repository.observeLessons(includeDrafts = admin) }
        .asUiState("lessons")

    val videosState: StateFlow<UiState<List<VideoClass>>> = isAdmin
        .flatMapLatest { admin -> repository.observeVideos(includeDrafts = admin) }
        .asUiState("videos")

    val noticesState: StateFlow<UiState<List<NoticeItem>>> = isAdmin
        .flatMapLatest { admin -> repository.observeNotices(includeDrafts = admin) }
        .asUiState("notices")

    val bookmarks: StateFlow<List<BookmarkItem>> = repository.observeBookmarks(currentUserId)
        .catch { e -> unwrapAndLog("bookmarks", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val progressItems: StateFlow<List<StudentProgressItem>> = repository.observeStudentProgress(currentUserId)
        .catch { e -> unwrapAndLog("progress", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allUsersForAdmin: StateFlow<List<UserProfile>> = isAdmin
        .flatMapLatest { admin -> if (admin) adminRepository.observeAllUsers() else flowOf(emptyList()) }
        .catch { e -> unwrapAndLog("allUsers", e); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _selectedStudentUid = MutableStateFlow<String?>(null)
    val selectedStudentProgress: StateFlow<List<StudentProgressItem>> = _selectedStudentUid
        .flatMapLatest { targetUid ->
            if (targetUid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeStudentProgress(targetUid)
                .catch { e -> unwrapAndLog("studentActivity", e); emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null) {
                repository.ensureUserProfile(
                    user = user,
                    preferredLang = language.value.code,
                    defaultClass = selectedClassId.value
                )
            }
        }
    }

    fun prepareForSignOut() {
        _selectedStudentUid.value = null
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            preferences.setLanguage(lang)
            userProfile.value?.let {
                if (it.displayName.isNotBlank() && it.studentClass.isNotBlank()) {
                    repository.updateProfile(currentUserId, it.displayName, it.studentClass, lang.code)
                }
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setSelectedClass(classId: String) {
        viewModelScope.launch { preferences.setSelectedClassId(classId) }
    }

    fun updateProfile(displayName: String, studentClass: String) {
        viewModelScope.launch {
            val res = repository.updateProfile(currentUserId, displayName, studentClass, language.value.code)
            if (res.isSuccess) {
                preferences.setSelectedClassId(studentClass)
                _snackbarMessage.value = if (language.value == AppLanguage.BENGALI) "প্রোফাইল আপডেট হয়েছে" else "Profile updated"
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.let { userFriendlyFirestoreError(it, "Update failed") }
            }
        }
    }

    fun toggleBookmark(
        itemId: String,
        itemType: String,
        title: String,
        subtitle: String?,
        classId: String?,
        subjectName: String?
    ) {
        val exists = bookmarks.value.any { it.itemId == itemId && it.itemType == itemType }
        viewModelScope.launch {
            val res = repository.toggleBookmark(itemId, itemType, title, subtitle, classId, subjectName, exists)
            if (res.isSuccess) {
                val added = res.getOrDefault(false)
                _snackbarMessage.value = when {
                    added && language.value == AppLanguage.BENGALI -> "বুকমার্ক সংরক্ষিত হয়েছে"
                    added -> "Saved to bookmarks"
                    language.value == AppLanguage.BENGALI -> "বুকমার্ক সরানো হয়েছে"
                    else -> "Removed from bookmarks"
                }
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.let { userFriendlyFirestoreError(it, "Bookmark failed") }
            }
        }
    }

    fun recordOpened(
        itemId: String,
        itemType: String,
        title: String,
        subtitle: String? = null,
        classId: String? = null,
        subjectName: String? = null,
        completed: Boolean = false,
        readNotice: Boolean = false
    ) {
        viewModelScope.launch {
            repository.recordProgress(
                itemId = itemId,
                itemType = itemType,
                title = title,
                subtitle = subtitle,
                classId = classId,
                subjectName = subjectName,
                completed = completed,
                readNotice = readNotice
            )
        }
    }

    fun recordQuizScore(lesson: LearningLesson, score: Int, total: Int) {
        viewModelScope.launch {
            val res = repository.recordProgress(
                itemId = lesson.id,
                itemType = "quiz",
                title = lesson.topicTitle,
                subtitle = "${lesson.subjectName} • ${lesson.chapter}",
                classId = lesson.classId,
                subjectName = lesson.subjectName,
                score = score,
                totalQuestions = total,
                completed = true
            )
            if (res.isFailure) {
                _snackbarMessage.value = res.exceptionOrNull()?.let { userFriendlyFirestoreError(it, "Could not save score") }
            }
        }
    }

    fun loadStudentActivity(targetUid: String) {
        _selectedStudentUid.value = targetUid.ifBlank { null }
    }

    fun clearStudentActivity() {
        _selectedStudentUid.value = null
    }

    // --- Admin Actions ---

    fun saveStudyMaterial(
        existingId: String?,
        classId: String,
        subjectId: String,
        subjectName: String,
        title: String,
        chapter: String,
        summary: String,
        content: String,
        lang: String,
        published: Boolean,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val res = adminRepository.saveStudyMaterial(
                existingId, classId, subjectId, subjectName, title, chapter, summary, content, lang, published
            )
            handleAdminResult(res, "Study material saved", onDone)
        }
    }

    fun savePdf(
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
        published: Boolean,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val res = adminRepository.savePdf(
                existingId, classId, subjectId, subjectName, title, chapter, description, pdfUrl, fileSizeLabel, pageCount, published
            )
            handleAdminResult(res, "PDF saved", onDone)
        }
    }

    fun saveLesson(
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
        published: Boolean,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val res = adminRepository.saveLesson(
                existingId, classId, subjectId, subjectName, chapter, topicTitle, explanation, keyPoints, qaItems, mcqs, sortOrder, published
            )
            handleAdminResult(res, "Lesson saved", onDone)
        }
    }

    fun saveVideo(
        existingId: String?,
        classId: String,
        subjectId: String,
        subjectName: String,
        chapter: String,
        title: String,
        description: String,
        videoUrl: String,
        durationLabel: String,
        published: Boolean,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val res = adminRepository.saveVideo(
                existingId, classId, subjectId, subjectName, chapter, title, description, videoUrl, durationLabel, published
            )
            handleAdminResult(res, "Video class saved", onDone)
        }
    }

    fun saveNotice(
        existingId: String?,
        title: String,
        description: String,
        category: String,
        important: Boolean,
        published: Boolean,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val res = adminRepository.saveNotice(existingId, title, description, category, important, published)
            handleAdminResult(res, "Notice published", onDone)
        }
    }

    fun saveCustomSubject(classId: String, name: String, nameBn: String, iconKey: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val res = adminRepository.saveCustomSubject(classId, name, nameBn, iconKey)
            handleAdminResult(res, "Subject added", onDone)
        }
    }

    fun deleteDoc(collection: String, docId: String) {
        viewModelScope.launch {
            val res = adminRepository.deleteDocument(collection, docId)
            handleAdminResult(res, "Deleted successfully") {}
        }
    }

    fun updateUserRole(targetUid: String, newRole: String) {
        viewModelScope.launch {
            val res = adminRepository.updateUserRole(targetUid, newRole)
            handleAdminResult(res, "Role updated to $newRole") {}
        }
    }

    private fun handleAdminResult(res: Result<Unit>, successMsg: String, onDone: (Boolean) -> Unit) {
        if (res.isSuccess) {
            _snackbarMessage.value = successMsg
            onDone(true)
        } else {
            _snackbarMessage.value = res.exceptionOrNull()?.let { userFriendlyFirestoreError(it, "Operation failed") }
                ?: "Operation failed"
            onDone(false)
        }
    }

    private fun <T> Flow<List<T>>.asUiState(tag: String): StateFlow<UiState<List<T>>> =
        this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapAndLog(tag, error)
                emit(UiState.Error(userFriendlyFirestoreError(root, "Failed to load $tag")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private fun unwrapAndLog(tag: String, error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Stream error in $tag", root)
        return root
    }

    private companion object {
        const val TAG = "NovaVM"
    }
}
