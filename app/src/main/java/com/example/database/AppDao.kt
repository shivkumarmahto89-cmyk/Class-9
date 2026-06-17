package com.example.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // Subjects
    @Query("SELECT * FROM subjects ORDER BY name ASC")
    fun getAllSubjects(): Flow<List<SubjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: SubjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<SubjectEntity>)

    @Query("DELETE FROM subjects WHERE id = :id")
    suspend fun deleteSubject(id: String)

    // Chapters
    @Query("SELECT * FROM chapters WHERE subjectId = :subjectId ORDER BY orderIndex ASC")
    fun getChaptersForSubject(subjectId: String): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters WHERE id = :chapterId")
    suspend fun getChapterById(chapterId: String): ChapterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: ChapterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<ChapterEntity>)

    @Query("UPDATE chapters SET isCompleted = :isCompleted WHERE id = :chapterId")
    suspend fun updateChapterCompletion(chapterId: String, isCompleted: Boolean)

    @Query("UPDATE chapters SET progress = :progress WHERE id = :chapterId")
    suspend fun updateChapterProgress(chapterId: String, progress: Float)

    @Query("UPDATE chapters SET downloadedCount = :count WHERE id = :chapterId")
    suspend fun updateChapterDownloadCount(chapterId: String, count: Int)

    @Query("DELETE FROM chapters WHERE id = :id")
    suspend fun deleteChapter(id: String)

    // Contents (PDF Items)
    @Query("SELECT * FROM contents WHERE chapterId = :chapterId ORDER BY dateAdded DESC")
    fun getContentsForChapter(chapterId: String): Flow<List<ContentEntity>>

    @Query("SELECT * FROM contents ORDER BY dateAdded DESC")
    fun getAllContents(): Flow<List<ContentEntity>>

    @Query("SELECT * FROM contents WHERE id = :id")
    suspend fun getContentById(id: String): ContentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContent(content: ContentEntity)

    @Query("DELETE FROM contents WHERE id = :id")
    suspend fun deleteContent(id: String)

    // Downloads
    @Query("SELECT * FROM downloads ORDER BY downloadDate DESC")
    fun getAllDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id")
    suspend fun getDownloadById(id: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownload(download: DownloadEntity)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteDownload(id: String)

    // Bookmarks
    @Query("SELECT * FROM bookmarks WHERE contentId = :contentId ORDER BY pageNumber ASC")
    fun getBookmarksForContent(contentId: String): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Int)

    @Query("DELETE FROM bookmarks WHERE contentId = :contentId AND pageNumber = :pageNumber")
    suspend fun deleteBookmarkForPage(contentId: String, pageNumber: Int)

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE contentId = :contentId AND pageNumber = :pageNumber)")
    suspend fun isPageBookmarked(contentId: String, pageNumber: Int): Boolean
}
