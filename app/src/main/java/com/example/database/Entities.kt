package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val bookName: String,
    val chapterCount: Int,
    val iconName: String
)

@Entity(tableName = "chapters")
data class ChapterEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val name: String,
    val orderIndex: Int,
    val progress: Float = 0f,
    val downloadedCount: Int = 0,
    val isCompleted: Boolean = false
)

@Entity(tableName = "contents")
data class ContentEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val chapterId: String,
    val title: String,
    val pdfPath: String, // Can be "assets/pdfs/..." or a downloaded local path
    val type: String,    // HANDWRITTEN_NOTES, CLASS_NOTES, MCQ, IMPORTANT_QUESTIONS, ANSWERS
    val dateAdded: Long = System.currentTimeMillis(),
    val isLocal: Boolean = false
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val id: String, // Maps to ContentEntity.id
    val title: String,
    val subjectId: String,
    val subjectName: String,
    val chapterId: String,
    val chapterName: String,
    val localPath: String,
    val downloadDate: Long = System.currentTimeMillis(),
    val type: String
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val contentId: String,
    val pageNumber: Int,
    val note: String,
    val timestamp: Long = System.currentTimeMillis()
)
