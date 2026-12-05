package com.example.prelimproject.models

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.tasks.await

/** Class sections ("BSIT 2A") stored in the `groups` collection. */
class GroupRepository(db: FirebaseFirestore = FirebaseFirestore.getInstance()) {
    private val collection = db.collection("groups")

    fun observeAll(): Flow<List<StudentGroup>> = callbackFlow {
        val registration = collection.orderBy(Keys.CREATED_AT, Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot == null) return@addSnapshotListener
                trySend(snapshot.documents.mapNotNull(::fromDocument))
            }
        awaitClose { registration.remove() }
    }

    suspend fun save(group: StudentGroup) {
        collection.document(group.id).set(
            mapOf(
                Keys.NAME to group.name,
                Keys.MEMBER_IDS to group.memberIds,
                Keys.CREATED_AT to group.createdAt
            )
        ).await()
    }

    suspend fun delete(id: String) {
        collection.document(id).delete().await()
    }

    private fun fromDocument(document: DocumentSnapshot): StudentGroup? {
        if (!document.exists()) return null
        return StudentGroup(
            id = document.id,
            name = document.getString(Keys.NAME) ?: return null,
            memberIds = (document.get(Keys.MEMBER_IDS) as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
            createdAt = document.getLong(Keys.CREATED_AT) ?: 0L
        )
    }
}

class GroupViewModel(
    private val repository: GroupRepository = GroupRepository()
) : ViewModel() {
    val groups: StateFlow<List<StudentGroup>> =
        repository.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    suspend fun save(group: StudentGroup): Result<Unit> = runCatching { repository.save(group) }
    suspend fun delete(id: String): Result<Unit> = runCatching { repository.delete(id) }
}
