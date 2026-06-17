package com.example.repository

import android.content.Context
import com.example.database.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import java.io.File
import java.io.FileOutputStream

class StudyRepository(
    private val context: Context,
    private val dao: AppDao
) {
    // Subjects
    val allSubjects: Flow<List<SubjectEntity>> = dao.getAllSubjects()

    suspend fun addSubject(id: String, name: String, bookName: String, iconName: String) {
        dao.insertSubject(SubjectEntity(id, name, bookName, 0, iconName))
    }

    suspend fun deleteSubject(id: String) = dao.deleteSubject(id)

    // Chapters
    fun getChaptersForSubject(subjectId: String): Flow<List<ChapterEntity>> = dao.getChaptersForSubject(subjectId)

    suspend fun getChapterById(chapterId: String): ChapterEntity? = dao.getChapterById(chapterId)

    suspend fun addChapter(id: String, subjectId: String, name: String, orderIndex: Int) {
        val chapter = ChapterEntity(id, subjectId, name, orderIndex, 0.0f, 0, false)
        dao.insertChapter(chapter)
        
        // Update subject chapter count
        // In a full system, you could count current chapters. For now, doing simple database updates.
    }

    suspend fun updateChapterCompletion(chapterId: String, isCompleted: Boolean) {
        dao.updateChapterCompletion(chapterId, isCompleted)
    }

    suspend fun updateChapterProgress(chapterId: String, progress: Float) {
        dao.updateChapterProgress(chapterId, progress)
    }

    suspend fun deleteChapter(id: String) = dao.deleteChapter(id)

    // Contents (PDFs)
    fun getContentsForChapter(chapterId: String): Flow<List<ContentEntity>> = dao.getContentsForChapter(chapterId)
    
    val allContents: Flow<List<ContentEntity>> = dao.getAllContents()

    suspend fun getContentById(id: String): ContentEntity? = dao.getContentById(id)

    suspend fun saveContent(content: ContentEntity) {
        dao.insertContent(content)
    }

    suspend fun deleteContent(id: String) {
        dao.deleteContent(id)
        // Also clean up download if any
        dao.deleteDownload(id)
    }

    // Downloads
    val allDownloads: Flow<List<DownloadEntity>> = dao.getAllDownloads()

    suspend fun getDownloadById(id: String): DownloadEntity? = dao.getDownloadById(id)

    // Simulative download with progress tracking
    fun downloadPdf(contentId: String): Flow<Int> = flow {
        emit(0)
        delay(300)
        emit(20)
        delay(400)
        emit(50)
        delay(300)
        emit(85)
        delay(300)
        
        // Finalize download and write mock file to internal storage
        val content = dao.getContentById(contentId) ?: throw Exception("PDF metadata not found in database!")
        
        // Check if already downloaded
        val existingDownload = dao.getDownloadById(contentId)
        if (existingDownload != null) {
            emit(100)
            return@flow
        }

        // Create a local PDF file representing the asset
        val filename = "pdf_${contentId}.pdf"
        val downloadFolder = File(context.filesDir, "downloads")
        if (!downloadFolder.exists()) {
            downloadFolder.mkdirs()
        }
        val destinationFile = File(downloadFolder, filename)

        // Write small bytes to represent the file on disk
        FileOutputStream(destinationFile).use { fos ->
            fos.write("MOCK PDF DATA FOR ${content.title}".toByteArray())
        }

        // Get Subject name and Chapter name
        val subject = dao.getAllSubjects().first().find { it.id == content.subjectId }
        val chapter = dao.getChapterById(content.chapterId)

        val download = DownloadEntity(
            id = contentId,
            title = content.title,
            subjectId = content.subjectId,
            subjectName = subject?.name ?: "General",
            chapterId = content.chapterId,
            chapterName = chapter?.name ?: "Unknown Chapter",
            localPath = destinationFile.absolutePath,
            downloadDate = System.currentTimeMillis(),
            type = content.type
        )

        dao.insertDownload(download)

        // Increment downloadedCount for the chapter
        if (chapter != null) {
            dao.updateChapterDownloadCount(chapter.id, chapter.downloadedCount + 1)
        }

        emit(100)
    }

    suspend fun deleteDownload(id: String) {
        val download = dao.getDownloadById(id)
        if (download != null) {
            val file = File(download.localPath)
            if (file.exists()) {
                file.delete()
            }
            dao.deleteDownload(id)

            // Decrement downloadCount for chapter
            val chapter = dao.getChapterById(download.chapterId)
            if (chapter != null && chapter.downloadedCount > 0) {
                dao.updateChapterDownloadCount(chapter.id, chapter.downloadedCount - 1)
            }
        }
    }

    // Bookmarks
    fun getBookmarksForContent(contentId: String): Flow<List<BookmarkEntity>> = dao.getBookmarksForContent(contentId)

    suspend fun addBookmark(contentId: String, pageNumber: Int, note: String) {
        dao.insertBookmark(BookmarkEntity(contentId = contentId, pageNumber = pageNumber, note = note))
    }

    suspend fun removeBookmark(id: Int) = dao.deleteBookmark(id)

    suspend fun removeBookmarkForPage(contentId: String, pageNumber: Int) = dao.deleteBookmarkForPage(contentId, pageNumber)

    suspend fun isPageBookmarked(contentId: String, pageNumber: Int): Boolean = dao.isPageBookmarked(contentId, pageNumber)
}
