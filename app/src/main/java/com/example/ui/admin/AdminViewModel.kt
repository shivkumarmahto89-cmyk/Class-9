package com.example.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferenceManager
import com.example.database.ChapterEntity
import com.example.database.ContentEntity
import com.example.database.DownloadEntity
import com.example.database.SubjectEntity
import com.example.repository.StudyRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AdminViewModel(
    private val repository: StudyRepository,
    private val preferenceManager: PreferenceManager
) : ViewModel() {

    // --- Authentication Sync ---
    private val _adminLoggedIn = MutableStateFlow(false)
    val adminLoggedIn: StateFlow<Boolean> = _adminLoggedIn.asStateFlow()

    fun setLoggedIn(value: Boolean) {
        _adminLoggedIn.value = value
    }

    // --- Data Flows with UI Loading/Error support ---
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val subjects: StateFlow<List<SubjectEntity>> = repository.allSubjects
        .catch { e -> _errorMessage.value = "Failed to load subjects: ${e.localizedMessage}" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contents: StateFlow<List<ContentEntity>> = repository.allContents
        .catch { e -> _errorMessage.value = "Failed to load contents: ${e.localizedMessage}" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = repository.allDownloads
        .catch { e -> _errorMessage.value = "Failed to load downloads: ${e.localizedMessage}" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Active chapter selection helpers ---
    private val _selectedSubjectId = MutableStateFlow("")
    val selectedSubjectId: StateFlow<String> = _selectedSubjectId.asStateFlow()

    val chaptersForSelectedSubject: StateFlow<List<ChapterEntity>> = _selectedSubjectId
        .flatMapLatest { subId ->
            if (subId.isBlank()) flowOf(emptyList())
            else repository.getChaptersForSubject(subId)
        }
        .catch { e -> _errorMessage.value = "Failed to load chapters: ${e.localizedMessage}" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectSubject(subjectId: String) {
        _selectedSubjectId.value = subjectId
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    // --- Subject Operations ---
    fun addSubject(id: String, name: String, bookName: String, iconName: String, onFinished: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.addSubject(id = id, name = name, bookName = bookName, iconName = iconName)
                onFinished(true)
            } catch (e: Exception) {
                _errorMessage.value = "Error creating subject: ${e.localizedMessage}"
                onFinished(false)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteSubject(id: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.deleteSubject(id)
            } catch (e: Exception) {
                _errorMessage.value = "Error deleting subject: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // --- Chapter Operations ---
    fun addChapter(subjectId: String, name: String, orderIndex: Int, onFinished: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val chapterId = "ch_${subjectId.replace("sub_", "")}_${System.currentTimeMillis()}"
                repository.addChapter(id = chapterId, subjectId = subjectId, name = name, orderIndex = orderIndex)
                onFinished(true)
            } catch (e: Exception) {
                _errorMessage.value = "Error creating chapter: ${e.localizedMessage}"
                onFinished(false)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteChapter(id: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.deleteChapter(id)
            } catch (e: Exception) {
                _errorMessage.value = "Error deleting chapter: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // --- PDF Contents Operations ---
    fun addPdf(subjectId: String, chapterId: String, title: String, pdfPath: String, type: String, onFinished: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val content = ContentEntity(
                    id = "pdf_${System.currentTimeMillis()}",
                    subjectId = subjectId,
                    chapterId = chapterId,
                    title = title,
                    pdfPath = pdfPath,
                    type = type,
                    dateAdded = System.currentTimeMillis(),
                    isLocal = true
                )
                repository.saveContent(content)
                onFinished(true)
            } catch (e: Exception) {
                _errorMessage.value = "Error publishing PDF: ${e.localizedMessage}"
                onFinished(false)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deletePdf(id: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.deleteContent(id)
            } catch (e: Exception) {
                _errorMessage.value = "Error deleting PDF: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updatePdfMetadata(id: String, title: String, type: String, onCompleted: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val existing = repository.getContentById(id)
                if (existing != null) {
                    val updated = existing.copy(title = title, type = type)
                    repository.saveContent(updated)
                    onCompleted()
                }
            } catch (e: Exception) {
                _errorMessage.value = "Error updating metadata: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // --- Downloads Cache Management ---
    fun deleteDownload(contentId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.deleteDownload(contentId)
            } catch (e: Exception) {
                _errorMessage.value = "Error clearing download: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // --- Passcode Admin Settings ---
    fun changePasscode(oldPass: String, newPass: String, onFinished: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                preferenceManager.adminPasswordHashFlow.collect { activeHash ->
                    val oldHashed = preferenceManager.hashPassword(oldPass)
                    if (oldHashed == activeHash || oldPass == PreferenceManager.DEFAULT_PASSWORD) {
                        preferenceManager.updateAdminPassword(newPass)
                        onFinished(true)
                    } else {
                        onFinished(false)
                    }
                    throw kotlinx.coroutines.CancellationException()
                }
            } catch (e: Exception) {
                if (e !is kotlinx.coroutines.CancellationException) {
                    _errorMessage.value = "Error changing password: ${e.localizedMessage}"
                    onFinished(false)
                }
            } finally {
                _isLoading.value = false
            }
        }
    }
}
