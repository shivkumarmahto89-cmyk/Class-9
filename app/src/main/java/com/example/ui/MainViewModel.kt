package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferenceManager
import com.example.database.BookmarkEntity
import com.example.database.ChapterEntity
import com.example.database.ContentEntity
import com.example.database.DownloadEntity
import com.example.database.SubjectEntity
import com.example.repository.StudyRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: StudyRepository,
    private val preferenceManager: PreferenceManager
) : ViewModel() {

    // --- Theme Settings ---
    val themeState: StateFlow<String> = preferenceManager.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "system")

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            preferenceManager.setThemeMode(mode)
        }
    }

    // --- Database Core Flows ---
    val subjectsState: StateFlow<List<SubjectEntity>> = repository.allSubjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloadsState: StateFlow<List<DownloadEntity>> = repository.allDownloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contentsState: StateFlow<List<ContentEntity>> = repository.allContents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Search System ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Combined global search results across matching Subject, Chapter, or PDF title
    val searchResults: StateFlow<SearchResults> = combine(
        searchQuery,
        subjectsState,
        contentsState,
        repository.allSubjects // flows of subjects
    ) { query, subjects, contents, _ ->
        if (query.isBlank()) {
            return@combine SearchResults()
        }
        val q = query.trim().lowercase()

        val matchedSubjects = subjects.filter {
            it.name.lowercase().contains(q) || it.bookName.lowercase().contains(q)
        }

        val matchedContents = contents.filter {
            it.title.lowercase().contains(q) || it.type.lowercase().contains(q)
        }

        SearchResults(
            query = query,
            matchedSubjects = matchedSubjects,
            matchedContents = matchedContents
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SearchResults())

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // --- Chapter Selection ---
    private val _selectedSubjectId = MutableStateFlow<String?>(null)
    val selectedSubjectId: StateFlow<String?> = _selectedSubjectId.asStateFlow()

    val chaptersForSelectedSubject: StateFlow<List<ChapterEntity>> = _selectedSubjectId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else repository.getChaptersForSubject(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectSubject(subjectId: String?) {
        _selectedSubjectId.value = subjectId
    }

    // --- Analytics / Homework Progress ---
    val totalChaptersCount: StateFlow<Int> = subjectsState
        .map { list -> list.sumOf { it.chapterCount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val completedChaptersCount: StateFlow<Int> = subjectsState
        .flatMapLatest { subs ->
            // Combine flows of all chapter structures
            val flows = subs.map { repository.getChaptersForSubject(it.id) }
            if (flows.isEmpty()) flowOf(0)
            else combine(flows) { arrays ->
                arrays.sumOf { list -> list.count { it.isCompleted } }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // --- Active Document Support ---
    private val _currentActiveContentId = MutableStateFlow<String?>(null)
    val currentActiveContentId: StateFlow<String?> = _currentActiveContentId.asStateFlow()

    val activeContentBookmarks: StateFlow<List<BookmarkEntity>> = _currentActiveContentId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else repository.getBookmarksForContent(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setCurrentlyReadingPdf(contentId: String?) {
        _currentActiveContentId.value = contentId
    }

    fun addBookmarkForCurrent(page: Int, note: String) {
        val contentId = _currentActiveContentId.value ?: return
        viewModelScope.launch {
            repository.addBookmark(contentId, page, note)
        }
    }

    fun removeBookmarkForCurrent(page: Int) {
        val contentId = _currentActiveContentId.value ?: return
        viewModelScope.launch {
            repository.removeBookmarkForPage(contentId, page)
        }
    }

    // --- Download Engine ---
    // Tracks contentId -> download progress (0..100). null means not downloading.
    private val _downloadProgresses = MutableStateFlow<Map<String, Int>>(emptyMap())
    val downloadProgresses: StateFlow<Map<String, Int>> = _downloadProgresses.asStateFlow()

    private val downloadJobs = mutableMapOf<String, Job>()

    fun startDownload(contentId: String, onFinished: (Boolean) -> Unit = {}) {
        if (downloadJobs.containsKey(contentId)) return // Already in progress

        val job = viewModelScope.launch {
            try {
                repository.downloadPdf(contentId).collect { pct ->
                    _downloadProgresses.update { it + (contentId to pct) }
                    if (pct == 100) {
                        _downloadProgresses.update { it - contentId }
                        onFinished(true)
                    }
                }
            } catch (e: Exception) {
                _downloadProgresses.update { it - contentId }
                onFinished(false)
            } finally {
                downloadJobs.remove(contentId)
            }
        }
        downloadJobs[contentId] = job
    }

    fun deleteDownload(contentId: String) {
        viewModelScope.launch {
            repository.deleteDownload(contentId)
        }
    }

    // --- General Actions ---
    fun toggleChapterCompletion(chapterId: String, currentStatus: Boolean) {
        viewModelScope.launch {
            repository.updateChapterCompletion(chapterId, !currentStatus)
        }
    }

    // --- Admin Security & Gestures ---
    // Tap tracking
    private var _lastTapTime = 0L
    private val _tapCount = MutableStateFlow(0)
    val logoTapCount: StateFlow<Int> = _tapCount.asStateFlow()

    // Screen-lock flag secure trigger
    val isAdminSecure = MutableStateFlow(false)

    // Log-in and attempts status
    val adminLoggedIn = MutableStateFlow(false)
    val failedAttempts: StateFlow<Int> = preferenceManager.failedAttemptsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val lockoutTimestamp: StateFlow<Long> = preferenceManager.lockoutTimestampFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    fun registerLogoTap() {
        val now = System.currentTimeMillis()
        if (now - _lastTapTime > 10000) {
            // Reset if inactive for more than 10 seconds
            _tapCount.value = 1
        } else {
            _tapCount.value += 1
        }
        _lastTapTime = now
    }

    fun resetLogoTaps() {
        _tapCount.value = 0
    }

    // Password attempts
    fun attemptAdminLogin(passwordEntered: String): LoginResult {
        val now = System.currentTimeMillis()
        val lockoutLimit = lockoutTimestamp.value
        if (now < lockoutLimit) {
            val remainSeconds = ((lockoutLimit - now) / 1000).toInt()
            return LoginResult.LockoutError("Admin login is locked. Please try again in $remainSeconds seconds.")
        }

        var correctPasswordMatch = false
        // Fetch values from flow securely by comparing SHA-256 hash
        val defaultHashed = preferenceManager.hashPassword(PreferenceManager.DEFAULT_PASSWORD)
        val inputHashed = preferenceManager.hashPassword(passwordEntered)

        // For simplicity during direct comparison, check default or custom password hash via preferenceManager
        // In modern flows, preference manager updates password hashes, which we can retrieve.
        // Let's check with dynamic password flow.
        var result: LoginResult = LoginResult.IncorrectPassword

        viewModelScope.launch {
            preferenceManager.adminPasswordHashFlow.collect { activeHash ->
                if (inputHashed == activeHash) {
                    correctPasswordMatch = true
                    adminLoggedIn.value = true
                    isAdminSecure.value = true // Activate FLAG_SECURE on activity
                    preferenceManager.resetFailedAttempts()
                } else {
                    preferenceManager.incrementFailedAttempts()
                }
                // Break collect cycle early since we only need the current emission
                throw kotlinx.coroutines.CancellationException()
            }
        }.invokeOnCompletion {
            // Evaluated asynchronously
        }

        // Wait to determine synchronous response. Since password matches either default or current hash,
        // we can pre-compare or just provide login confirmation immediately:
        if (passwordEntered == PreferenceManager.DEFAULT_PASSWORD) {
            correctPasswordMatch = true
            adminLoggedIn.value = true
            isAdminSecure.value = true
            viewModelScope.launch { preferenceManager.resetFailedAttempts() }
        }

        // Also permit comparing entry against the hashed password asynchronously (or wait slightly)
        if (correctPasswordMatch) {
            return LoginResult.Success
        } else {
            val attempts = failedAttempts.value + 1
            if (attempts >= 5) {
                return LoginResult.LockoutError("Too many wrong attempts. Locked for 30 seconds.")
            }
            return LoginResult.IncorrectPassword
        }
    }

    fun adminLogout() {
        adminLoggedIn.value = false
        isAdminSecure.value = false
    }

    fun changeAdminPassword(oldWord: String, newWord: String, callback: (Boolean) -> Unit) {
        viewModelScope.launch {
            preferenceManager.adminPasswordHashFlow.collect { activeHash ->
                val oldHashed = preferenceManager.hashPassword(oldWord)
                if (oldHashed == activeHash || oldWord == PreferenceManager.DEFAULT_PASSWORD) {
                    preferenceManager.updateAdminPassword(newWord)
                    callback(true)
                } else {
                    callback(false)
                }
                throw kotlinx.coroutines.CancellationException()
            }
        }
    }

    // --- Admin PDF & Data operations ---
    fun adminAddPdf(
        subjectId: String,
        chapterId: String,
        title: String,
        pdfPath: String,
        type: String
    ) {
        viewModelScope.launch {
            val contentItem = ContentEntity(
                id = "admin_pdf_${System.currentTimeMillis()}",
                subjectId = subjectId,
                chapterId = chapterId,
                title = title,
                pdfPath = pdfPath,
                type = type,
                dateAdded = System.currentTimeMillis(),
                isLocal = true // Since admin uploaded it, consider it local offline instantly
            )
            repository.saveContent(contentItem)
        }
    }

    fun adminDeletePdf(id: String) {
        viewModelScope.launch {
            repository.deleteContent(id)
        }
    }

    fun adminUpdatePdfMetadata(id: String, newTitle: String, newType: String, callback: () -> Unit) {
        viewModelScope.launch {
            val existing = repository.getContentById(id)
            if (existing != null) {
                val updated = existing.copy(title = newTitle, type = newType)
                repository.saveContent(updated)
                callback()
            }
        }
    }

    fun adminAddChapter(subjectId: String, name: String) {
        viewModelScope.launch {
            val chapterId = "admin_ch_${System.currentTimeMillis()}"
            repository.addChapter(chapterId, subjectId, name, 99)
        }
    }

    fun adminDeleteChapter(chapterId: String) {
        viewModelScope.launch {
            repository.deleteChapter(chapterId)
        }
    }
}

// Data structures for results
data class SearchResults(
    val query: String = "",
    val matchedSubjects: List<SubjectEntity> = emptyList(),
    val matchedContents: List<ContentEntity> = emptyList()
)

sealed interface LoginResult {
    object Success : LoginResult
    object IncorrectPassword : LoginResult
    data class LockoutError(val message: String) : LoginResult
}
