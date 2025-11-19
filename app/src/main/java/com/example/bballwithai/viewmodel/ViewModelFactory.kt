package com.example.bballwithai.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.bballwithai.data.repository.BasketballRepository

class ViewModelFactory(
    private val application: Application,
    private val repository: BasketballRepository,
    private val geminiApiKey: String
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(RecordingViewModel::class.java) -> {
                RecordingViewModel(application, repository, geminiApiKey) as T
            }
            modelClass.isAssignableFrom(SessionHistoryViewModel::class.java) -> {
                SessionHistoryViewModel(repository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
