package com.example.prelimproject.models

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class SubjectViewModel(
    private val repository: SubjectRepository = SubjectRepository()
) : ViewModel() {

    val subjects: StateFlow<List<Subject>> =
        repository.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Creates a deck and returns its id. */
    suspend fun add(
        title: String,
        description: String,
        color: String = "#007AFF",
        icon: String = "cards",
        dueDate: Long = 0L
    ): Result<String> = runCatching {
        repository.add(SubjectFactory.create(title, description, color, icon = icon, dueDate = dueDate)).id
    }

    suspend fun save(subject: Subject): Result<Unit> = runCatching {
        repository.add(subject)
        Unit
    }

    suspend fun remove(id: String): Result<Unit> = runCatching {
        repository.delete(id)
    }
}
