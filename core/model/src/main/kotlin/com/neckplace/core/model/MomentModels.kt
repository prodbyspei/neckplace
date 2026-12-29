package com.neckplace.core.model

data class PulseEvent(
    val id: String,
    val senderUid: String,
    val type: PulseType,
    val createdAtEpochMillis: Long,
    val readAtEpochMillis: Long? = null,
)

data class SecretNote(
    val id: String,
    val authorUid: String,
    val title: String? = null,
    val mediaType: NoteMediaType,
    val requireNfcReveal: Boolean,
    val body: String? = null,
    val mediaUrl: String? = null,
    val nfcUnlockedAtEpochMillis: Long? = null,
    val createdAtEpochMillis: Long,
    val openedAtEpochMillis: Long? = null,
)

data class TimeCapsule(
    val id: String,
    val creatorUid: String,
    val title: String,
    val unlockType: UnlockType,
    val unlockAtEpochMillis: Long? = null,
    val unlockScanTarget: Int? = null,
    val body: String? = null,
    val mediaUrl: String? = null,
    val createdAtEpochMillis: Long,
)

data class TimelineMemory(
    val id: String,
    val authorUid: String,
    val title: String,
    val description: String,
    val mediaUrls: List<String> = emptyList(),
    val songUrl: String? = null,
    val tags: List<String> = emptyList(),
    val memoryDateEpochMillis: Long,
    val createdAtEpochMillis: Long,
)

data class WishItem(
    val id: String,
    val addedByUid: String,
    val title: String,
    val notes: String? = null,
    val category: WishCategory,
    val completed: Boolean = false,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
)

data class DailyAnswer(
    val id: String,
    val authorUid: String,
    val questionId: String,
    val answer: String,
    val createdAtEpochMillis: Long,
)
