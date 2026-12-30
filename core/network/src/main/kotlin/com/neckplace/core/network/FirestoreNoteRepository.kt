package com.neckplace.core.network

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.NoteMediaType
import com.neckplace.core.model.SecretNote
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Coordinates secret notes under `/couples/{coupleId}/notes/{noteId}` and `/payload/content`
 * on `neckplace-db`, using atomic `WriteBatch` creation (compatible with `existsAfter`/`getAfter`).
 */
@Singleton
class FirestoreNoteRepository @Inject constructor(
    private val firebaseRuntime: FirebaseRuntime,
) {
    private val _localNotes = MutableStateFlow<List<SecretNote>>(emptyList())
    val localNotes: Flow<List<SecretNote>> = _localNotes.asStateFlow()

    fun clearLocalNotes() {
        _localNotes.value = emptyList()
    }

    fun seedDebugPreviewNoteIfEmpty(partnerUid: String = "partner_debug_demo") {
        if (_localNotes.value.isNotEmpty()) return
        _localNotes.value = listOf(
            SecretNote(
                id = "note_local_demo_1",
                authorUid = partnerUid,
                title = "İlk Sürpriz Notun",
                mediaType = NoteMediaType.TEXT,
                requireNfcReveal = true,
                body = "Bu kolyeyi her taktığında yanında olduğumu hatırla. Bugün gülümsemeyi unutma!",
                createdAtEpochMillis = System.currentTimeMillis() - 18 * 60_000L,
            ),
        )
    }

    fun unlockLocalPreviewNotes() {
        val now = System.currentTimeMillis()
        _localNotes.value = _localNotes.value.map { note ->
            if (note.id.startsWith("note_local_") && note.requireNfcReveal && note.nfcUnlockedAtEpochMillis == null) {
                note.copy(nfcUnlockedAtEpochMillis = now)
            } else {
                note
            }
        }
    }

    fun observeNotes(coupleId: String?): Flow<List<SecretNote>> {
        val cleanId = coupleId?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanId)) {
            return localNotes
        }
        return callbackFlow {
            val reg = db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanId)
                .collection(SUBCOLLECTION_NOTES)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(SecretNoteDocumentMapper.MAX_OBSERVED_NOTES)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        trySend(_localNotes.value)
                        return@addSnapshotListener
                    }
                    val mapped = snap?.documents?.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        SecretNoteDocumentMapper.mapToSecretNote(
                            metadata = data,
                            id = doc.id,
                            timestampMillisExtractor = { raw -> (raw as? Timestamp)?.toDate()?.time },
                        )
                    }.orEmpty()
                    _localNotes.value = mapped
                    trySend(mapped)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun createTextNote(
        coupleId: String?,
        authorUid: String,
        title: String?,
        body: String,
        requireNfcReveal: Boolean,
    ): NecklaceResult<SecretNote> = createMediaNote(
        coupleId = coupleId,
        authorUid = authorUid,
        title = title,
        body = body,
        mediaType = NoteMediaType.TEXT,
        mediaUrl = null,
        requireNfcReveal = requireNfcReveal,
    )

    suspend fun createMediaNote(
        coupleId: String?,
        authorUid: String,
        title: String?,
        body: String,
        mediaType: NoteMediaType,
        mediaUrl: String?,
        requireNfcReveal: Boolean,
    ): NecklaceResult<SecretNote> {
        MediaNotePolicy.validateMediaNote(
            title = title,
            body = body,
            mediaType = mediaType,
            mediaUrl = mediaUrl,
        )?.let { return NecklaceResult.Failure(it) }

        val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() }
        val cleanBody = body.trim()
        val cleanMediaUrl = if (mediaType == NoteMediaType.TEXT) {
            null
        } else {
            MediaNotePolicy.sanitizeStrictHttpsUrl(mediaUrl)
        }
        val nowMillis = System.currentTimeMillis()
        val localNote = SecretNote(
            id = "note_local_${UUID.randomUUID().toString().take(8)}",
            authorUid = authorUid,
            title = cleanTitle,
            mediaType = mediaType,
            requireNfcReveal = requireNfcReveal,
            body = cleanBody,
            mediaUrl = cleanMediaUrl,
            createdAtEpochMillis = nowMillis,
        )

        val cleanCoupleId = coupleId?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanCoupleId)) {
            _localNotes.value = listOf(localNote) + _localNotes.value
            return NecklaceResult.Success(localNote)
        }

        return try {
            val notesCol = db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanCoupleId)
                .collection(SUBCOLLECTION_NOTES)
            val noteRef = notesCol.document()
            val payloadRef = noteRef.collection(SUBCOLLECTION_PAYLOAD)
                .document(SecretNoteDocumentMapper.PAYLOAD_DOC_ID)
            val serverTime = FieldValue.serverTimestamp()
            val batch = db.batch()
            batch.set(
                noteRef,
                SecretNoteDocumentMapper.buildCreateNoteMetadata(
                    authorUid = authorUid,
                    title = cleanTitle,
                    mediaType = mediaType,
                    requireNfcReveal = requireNfcReveal,
                    serverTimestamp = serverTime,
                ),
            )
            batch.set(
                payloadRef,
                SecretNoteDocumentMapper.buildCreateNotePayload(
                    authorUid = authorUid,
                    body = cleanBody,
                    mediaType = mediaType,
                    mediaUrl = cleanMediaUrl,
                    serverTimestamp = serverTime,
                ),
            )
            batch.commit().await()
            val created = localNote.copy(id = noteRef.id)
            _localNotes.value = listOf(created) + _localNotes.value.filterNot { it.id == created.id }
            NecklaceResult.Success(created)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toNoteFirestoreError())
        }
    }

    suspend fun loadNotePayload(
        coupleId: String?,
        note: SecretNote,
    ): NecklaceResult<Pair<String?, String?>> {
        if (note.body != null || note.id.startsWith("note_local_")) {
            return NecklaceResult.Success(note.body to note.mediaUrl)
        }
        val cleanCoupleId = coupleId?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanCoupleId)) {
            return NecklaceResult.Success(note.body to note.mediaUrl)
        }
        return try {
            val snap = db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanCoupleId)
                .collection(SUBCOLLECTION_NOTES)
                .document(note.id)
                .collection(SUBCOLLECTION_PAYLOAD)
                .document(SecretNoteDocumentMapper.PAYLOAD_DOC_ID)
                .get()
                .await()
            val body = snap.getString("body")
            val mediaUrl = snap.getString("mediaUrl")
            NecklaceResult.Success(body to mediaUrl)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toNoteFirestoreError())
        }
    }

    suspend fun markNoteOpened(
        coupleId: String?,
        noteId: String,
    ): NecklaceResult<Unit> {
        val nowMillis = System.currentTimeMillis()
        _localNotes.value = _localNotes.value.map { note ->
            if (note.id == noteId && note.openedAtEpochMillis == null) {
                note.copy(openedAtEpochMillis = nowMillis)
            } else {
                note
            }
        }
        val cleanCoupleId = coupleId?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanCoupleId) || noteId.startsWith("note_local_")) {
            return NecklaceResult.Success(Unit)
        }
        return try {
            db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanCoupleId)
                .collection(SUBCOLLECTION_NOTES)
                .document(noteId)
                .update(SecretNoteDocumentMapper.buildMarkOpenedUpdate(FieldValue.serverTimestamp()))
                .await()
            NecklaceResult.Success(Unit)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toNoteFirestoreError())
        }
    }

    private fun isRemoteCoupleId(coupleId: String): Boolean =
        coupleId.isNotEmpty() &&
            !coupleId.startsWith("cpl_debug_") &&
            !coupleId.startsWith("cpl_pair_")

    private fun Throwable.toNoteFirestoreError(): NecklaceError = when (this) {
        is FirebaseFirestoreException -> when (code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                NecklaceError.PermissionDenied("Bu gizli notu görmek için önce kolyeyi NFC ile okutmalısın.")
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                NecklaceError.NetworkUnavailable("Bağlantı kurulamadı, tekrar dene.")
            else -> NecklaceError.InternalError(
                message?.takeIf { it.isNotBlank() } ?: "Gizli not işlenemedi.",
            )
        }
        else -> NecklaceError.InternalError(
            message?.takeIf { it.isNotBlank() } ?: "Beklenmeyen bir hata oluştu.",
        )
    }

    companion object {
        const val SUBCOLLECTION_NOTES = "notes"
        const val SUBCOLLECTION_PAYLOAD = "payload"
    }
}
