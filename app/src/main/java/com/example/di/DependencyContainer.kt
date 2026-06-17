package com.example.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.PreferenceManager
import com.example.database.AppDatabase
import com.example.database.AppDao
import com.example.repository.StudyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class DependencyContainer(private val context: Context) {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val preferenceManager: PreferenceManager by lazy {
        PreferenceManager(context)
    }

    val database: AppDatabase by lazy {
        Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            AppDatabase.DB_NAME
        )
        .fallbackToDestructiveMigration()
        .addCallback(object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                // Prepopulate database inside a coroutine
                AppDatabase.prepopulateDatabase(database.dao(), applicationScope)
            }
        })
        .build()
    }

    val repository: StudyRepository by lazy {
        StudyRepository(context, database.dao())
    }
}
