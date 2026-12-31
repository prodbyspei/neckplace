package com.neckplace.core.database

import java.util.Locale

enum class PendingSyncKind {
    PULSE,
    MOOD,
    WISH,
    SECRET_NOTE,
}

data class PendingSyncAction(
    val id: String,
    val kind: PendingSyncKind,
    val coupleId: String,
    val ownerUid: String,
    val payloadPrimary: String,
    val payloadSecondary: String = "",
    val payloadTertiary: String = "",
    val flag: Boolean = false,
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val attempts: Int = 0,
)

/**
 * Pure Kotlin retry, deduplication, and queue-cap rules for Neckplace's offline draft queue.
 * Ensures transient network errors retry via WorkManager while permission/validation errors
 * never loop forever.
 */
object OfflineSyncPolicy {
    const val MAX_QUEUE_SIZE = 50
    const val MAX_ATTEMPTS = 5

    private val RETRYABLE_MARKERS = listOf(
        "unavailable",
        "network",
        "timeout",
        "timed out",
        "offline",
        "bağlantı",
        "internet",
        "zaman aşımı",
        "ağ",
        "erişilemiyor",
    )

    fun isRetryableErrorMessage(message: String?): Boolean {
        val clean = message?.trim()?.lowercase(Locale.forLanguageTag("tr-TR")).orEmpty()
        if (clean.isEmpty()) return false
        return RETRYABLE_MARKERS.any { clean.contains(it) }
    }

    fun shouldRetry(action: PendingSyncAction): Boolean = action.attempts < MAX_ATTEMPTS

    fun computeNextAttempt(action: PendingSyncAction): PendingSyncAction =
        action.copy(attempts = (action.attempts + 1).coerceAtMost(MAX_ATTEMPTS))

    /**
     * Deduplicates pending mood updates per user so only the latest mood replays,
     * and caps total queue size by evicting the oldest entries first.
     */
    fun enqueueWithCap(
        existing: List<PendingSyncAction>,
        newAction: PendingSyncAction,
    ): List<PendingSyncAction> {
        val filtered = if (newAction.kind == PendingSyncKind.MOOD) {
            existing.filterNot {
                it.kind == PendingSyncKind.MOOD && it.ownerUid == newAction.ownerUid
            }
        } else {
            existing.filterNot { it.id == newAction.id }
        }
        val combined = (filtered + newAction).sortedBy { it.createdAtEpochMillis }
        return if (combined.size > MAX_QUEUE_SIZE) {
            combined.takeLast(MAX_QUEUE_SIZE)
        } else {
            combined
        }
    }

    fun summarizeQueueTr(pendingCount: Int): String = when {
        pendingCount <= 0 -> "Senkronize · bekleyen taslak yok"
        pendingCount == 1 -> "1 işlem bekliyor · internet gelince gönderilecek"
        else -> "$pendingCount işlem bekliyor · internet gelince gönderilecek"
    }

    fun summarizeQueueEn(pendingCount: Int): String = when {
        pendingCount <= 0 -> "Synced · no pending drafts"
        pendingCount == 1 -> "1 action queued · will send when online"
        else -> "$pendingCount actions queued · will send when online"
    }
}
