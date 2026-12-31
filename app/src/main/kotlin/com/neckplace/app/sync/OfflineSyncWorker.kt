package com.neckplace.app.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.neckplace.core.database.MemoryInteractionPolicy
import com.neckplace.core.database.OfflineSyncPolicy
import com.neckplace.core.database.PendingSyncAction
import com.neckplace.core.database.PendingSyncKind
import com.neckplace.core.model.Mood
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.NoteMediaType
import com.neckplace.core.model.PulseType
import com.neckplace.core.model.WishCategory
import dagger.hilt.android.EntryPointAccessors

/**
 * Replays queued offline drafts (Pulse, Mood, Wish, Secret Note) FIFO once network returns.
 * Uses Hilt `@EntryPoint` so Glance's default WorkManager initializer remains untouched.
 */
class OfflineSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            OfflineSyncEntryPoint::class.java,
        )
        val queue = entryPoint.queueStore()
        val actions = queue.loadAll()
        if (actions.isEmpty()) return Result.success()

        var hasRetryableFailure = false
        for (action in actions) {
            val outcome = replayAction(entryPoint, action)
            when (outcome) {
                is NecklaceResult.Success -> queue.remove(action.id)
                is NecklaceResult.Failure -> {
                    if (
                        OfflineSyncPolicy.isRetryableErrorMessage(outcome.error.message) &&
                        OfflineSyncPolicy.shouldRetry(action)
                    ) {
                        queue.incrementAttempt(action.id)
                        hasRetryableFailure = true
                    } else {
                        // Drop permanent validation/permission errors so the queue never jams.
                        queue.remove(action.id)
                    }
                }
            }
        }
        return if (hasRetryableFailure) Result.retry() else Result.success()
    }

    private suspend fun replayAction(
        entryPoint: OfflineSyncEntryPoint,
        action: PendingSyncAction,
    ): NecklaceResult<*> {
        val coupleId = action.coupleId.takeIf { it.isNotBlank() }
        return when (action.kind) {
            PendingSyncKind.PULSE -> {
                val pulseType = PulseType.entries.firstOrNull { it.name == action.payloadPrimary }
                    ?: PulseType.THINKING
                entryPoint.pulseRepository().sendPulse(
                    coupleId = coupleId,
                    senderUid = action.ownerUid,
                    type = pulseType,
                )
            }
            PendingSyncKind.MOOD -> {
                val mood = Mood.entries.firstOrNull { it.name == action.payloadPrimary }
                    ?: Mood.HAPPY
                entryPoint.userRepository().updateMood(
                    uid = action.ownerUid,
                    mood = mood,
                )
            }
            PendingSyncKind.WISH -> {
                val category = WishCategory.entries.firstOrNull { it.name == action.payloadTertiary }
                    ?: WishCategory.PLACE
                entryPoint.wishRepository().createWish(
                    coupleId = coupleId,
                    addedByUid = action.ownerUid,
                    title = action.payloadPrimary,
                    notes = action.payloadSecondary.takeIf { it.isNotBlank() },
                    category = category,
                )
            }
            PendingSyncKind.SECRET_NOTE -> {
                val decoded = MemoryInteractionPolicy.decodeStringList(action.payloadPrimary)
                val title = decoded.getOrNull(0)?.takeIf { it.isNotBlank() }
                val body = decoded.getOrNull(1).orEmpty()
                val mediaType = NoteMediaType.entries.firstOrNull { it.name == decoded.getOrNull(2) }
                    ?: NoteMediaType.TEXT
                val mediaUrl = decoded.getOrNull(3)?.takeIf { it.isNotBlank() }
                entryPoint.noteRepository().createMediaNote(
                    coupleId = coupleId,
                    authorUid = action.ownerUid,
                    title = title,
                    body = body,
                    mediaType = mediaType,
                    mediaUrl = mediaUrl,
                    requireNfcReveal = action.flag,
                )
            }
        }
    }
}
