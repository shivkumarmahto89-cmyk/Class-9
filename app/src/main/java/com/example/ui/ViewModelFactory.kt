package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.PreferenceManager
import com.example.repository.StudyRepository

class ViewModelFactory(
    private val repository: StudyRepository,
    private val preferenceManager: PreferenceManager
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(repository, preferenceManager) as T
        }
        if (modelClass.isAssignableFrom(com.example.ui.admin.AdminViewModel::class.java)) {
            return com.example.ui.admin.AdminViewModel(repository, preferenceManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
