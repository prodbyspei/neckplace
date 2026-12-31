package com.neckplace.app.sync

import com.neckplace.core.database.OfflineSyncQueueStore
import com.neckplace.core.network.FirestoreNoteRepository
import com.neckplace.core.network.FirestorePulseRepository
import com.neckplace.core.network.FirestoreUserRepository
import com.neckplace.core.network.FirestoreWishRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface OfflineSyncEntryPoint {
    fun queueStore(): OfflineSyncQueueStore
    fun pulseRepository(): FirestorePulseRepository
    fun userRepository(): FirestoreUserRepository
    fun wishRepository(): FirestoreWishRepository
    fun noteRepository(): FirestoreNoteRepository
}
