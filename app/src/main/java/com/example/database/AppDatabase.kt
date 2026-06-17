package com.example.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        SubjectEntity::class,
        ChapterEntity::class,
        ContentEntity::class,
        DownloadEntity::class,
        BookmarkEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        const val DB_NAME = "class9_study_hub.db"

        fun prepopulateDatabase(dao: AppDao, scope: CoroutineScope) {
            scope.launch(Dispatchers.IO) {
                // Check if already populated
                // Since this is a Flow, we can do a simple check or insert on conflict replace safely.
                val subjects = listOf(
                    SubjectEntity("sub_hindi", "Hindi", "Ganga", 2, "ic_book_hindi"),
                    SubjectEntity("sub_english", "English", "Kaveri", 2, "ic_book_english"),
                    SubjectEntity("sub_math", "Mathematics", "Ganita Manjari", 2, "ic_book_math"),
                    SubjectEntity("sub_science", "Science", "Exploration", 5, "ic_book_science"),
                    SubjectEntity("sub_sst", "Social Science", "India & Contemporary World", 2, "ic_book_sst")
                )
                dao.insertSubjects(subjects)

                // Populate Chapters
                val chapters = listOf(
                    // Science Chapters
                    ChapterEntity("ch_sci_1", "sub_science", "1. Matter Around Us", 1, 0.0f, 0, false),
                    ChapterEntity("ch_sci_2", "sub_science", "2. Cells and Tissues", 2, 0.0f, 0, false),
                    ChapterEntity("ch_sci_3", "sub_science", "3. Motion", 3, 0.0f, 0, false),
                    ChapterEntity("ch_sci_4", "sub_science", "4. Force and Laws of Motion", 4, 0.0f, 0, false),
                    ChapterEntity("ch_sci_5", "sub_science", "5. Natural Resources", 5, 0.0f, 0, false),

                    // Hindi Chapters
                    ChapterEntity("ch_hin_1", "sub_hindi", "1. Do Bailon Ki Katha", 1, 0.0f, 0, false),
                    ChapterEntity("ch_hin_2", "sub_hindi", "2. Lhasa Ki Aur", 2, 0.0f, 0, false),

                    // English Chapters
                    ChapterEntity("ch_eng_1", "sub_english", "1. The Fun They Had", 1, 0.0f, 0, false),
                    ChapterEntity("ch_eng_2", "sub_english", "2. The Sound of Music", 2, 0.0f, 0, false),

                    // Math Chapters
                    ChapterEntity("ch_mat_1", "sub_math", "1. Number Systems", 1, 0.0f, 0, false),
                    ChapterEntity("ch_mat_2", "sub_math", "2. Polynomials", 2, 0.0f, 0, false),

                    // SST Chapters
                    ChapterEntity("ch_sst_1", "sub_sst", "1. The French Revolution", 1, 0.0f, 0, false),
                    ChapterEntity("ch_sst_2", "sub_sst", "2. What is Democracy? Why Democracy?", 2, 0.0f, 0, false)
                )
                dao.insertChapters(chapters)

                // Prepopulate PDF Content items for Science Chapter 1 & 2
                val contents = listOf(
                    ContentEntity(
                        id = "pdf_sci_ch1_notes",
                        subjectId = "sub_science",
                        chapterId = "ch_sci_1",
                        title = "Matter Around Us - Handwritten Notes",
                        pdfPath = "assets/pdfs/science/ch1_handwritten.pdf",
                        type = "HANDWRITTEN_NOTES",
                        dateAdded = System.currentTimeMillis() - 86400000 * 5,
                        isLocal = true
                    ),
                    ContentEntity(
                        id = "pdf_sci_ch1_class",
                        subjectId = "sub_science",
                        chapterId = "ch_sci_1",
                        title = "Matter Around Us - Detailed Class Slides",
                        pdfPath = "assets/pdfs/science/ch1_classnotes.pdf",
                        type = "CLASS_NOTES",
                        dateAdded = System.currentTimeMillis() - 86400000 * 4,
                        isLocal = true
                    ),
                    ContentEntity(
                        id = "pdf_sci_ch1_mcq",
                        subjectId = "sub_science",
                        chapterId = "ch_sci_1",
                        title = "Matter Around Us - MCQ Question Pool",
                        pdfPath = "assets/pdfs/science/ch1_mcq.pdf",
                        type = "MCQ",
                        dateAdded = System.currentTimeMillis() - 86400000 * 3,
                        isLocal = true
                    ),
                    ContentEntity(
                        id = "pdf_sci_ch1_questions",
                        subjectId = "sub_science",
                        chapterId = "ch_sci_1",
                        title = "Matter Around Us - NCERT Important Questions",
                        pdfPath = "assets/pdfs/science/ch1_questions.pdf",
                        type = "IMPORTANT_QUESTIONS",
                        dateAdded = System.currentTimeMillis() - 86400000 * 2,
                        isLocal = true
                    ),
                    ContentEntity(
                        id = "pdf_sci_ch1_answers",
                        subjectId = "sub_science",
                        chapterId = "ch_sci_1",
                        title = "Matter Around Us - Verified Solutions & Answers",
                        pdfPath = "assets/pdfs/science/ch1_answers.pdf",
                        type = "ANSWERS",
                        dateAdded = System.currentTimeMillis() - 86400000 * 1,
                        isLocal = true
                    ),

                    // Science Chapter 2
                    ContentEntity(
                        id = "pdf_sci_ch2_notes",
                        subjectId = "sub_science",
                        chapterId = "ch_sci_2",
                        title = "Cells and Tissues - Core Diagrams & Notes",
                        pdfPath = "assets/pdfs/science/ch2_handwritten.pdf",
                        type = "HANDWRITTEN_NOTES",
                        dateAdded = System.currentTimeMillis() - 86400000 * 3,
                        isLocal = true
                    ),
                    ContentEntity(
                        id = "pdf_sci_ch2_mcq",
                        subjectId = "sub_science",
                        chapterId = "ch_sci_2",
                        title = "Cells and Tissues - MCQ Chapter Test",
                        pdfPath = "assets/pdfs/science/ch2_mcq.pdf",
                        type = "MCQ",
                        dateAdded = System.currentTimeMillis() - 86400000 * 2,
                        isLocal = true
                    )
                )

                for (content in contents) {
                    dao.insertContent(content)
                }
            }
        }
    }
}
