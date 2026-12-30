package com.neckplace.core.network

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.PulseEvent
import com.neckplace.core.model.PulseType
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
 * Streams and sends Pulse touch events under `/couples/{coupleId}/pulses/{pulseId}` on `neckplace-db`.
 * Keeps an in-memory session cache so debug preview pairing works offline without violating Firestore rules.
 */
@Singleton
class FirestorePulseRepository @Inject constructor(
    private val firebaseRuntime: FirebaseRuntime,
) {
    private val _localPulses = MutableStateFlow<List<PulseEvent>>(emptyList())
    val localPulses: Flow<List<PulseEvent>> = _localPulses.asStateFlow()

    fun clearLocalPulses() {
        _localPulses.value = emptyList()
    }

    fun observePulses(coupleId: String?): Flow<List<PulseEvent>> {
        val cleanId = coupleId?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanId)) {
            return localPulses
        }
        return callbackFlow {
            val reg = db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanId)
                .collection(SUBCOLLECTION_PULSES)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(PulseDocumentMapper.MAX_OBSERVED_PULSES)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        trySend(_localPulses.value)
                        return@addSnapshotListener
                    }
                    val mapped = snap?.documents?.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        PulseDocumentMapper.mapToPulseEvent(
                            data = data,
                            id = doc.id,
                            timestampMillisExtractor = { raw -> (raw as? Timestamp)?.toDate()?.time },
                        )
                    }.orEmpty()
                    _localPulses.value = mapped
                    trySend(mapped)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun sendPulse(
        coupleId: String?,
        senderUid: String,
        type: PulseType,
    ): NecklaceResult<PulseEvent> {
        val cleanCoupleId = coupleId?.trim().orEmpty()
        val nowMillis = System.currentTimeMillis()
        val localEvent = PulseEvent(
            id = "pulse_local_${UUID.randomUUID().toString().take(8)}",
            senderUid = senderUid,
            type = type,
            createdAtEpochMillis = nowMillis,
        )
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanCoupleId)) {
            _localPulses.value = (listOf(localEvent) + _localPulses.value)
                .take(PulseDocumentMapper.MAX_OBSERVED_PULSES.toInt())
            return NecklaceResult.Success(localEvent)
        }

        return try {
            val docRef = db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanCoupleId)
                .collection(SUBCOLLECTION_PULSES)
                .document()
            val payload = PulseDocumentMapper.buildCreatePulseDocument(
                senderUid = senderUid,
                type = type,
                serverTimestamp = FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            val sent = localEvent.copy(id = docRef.id)
            _localPulses.value = (listOf(sent) + _localPulses.value.filterNot { it.id == sent.id })
                .take(PulseDocumentMapper.MAX_OBSERVED_PULSES.toInt())
            NecklaceResult.Success(sent)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toPulseFirestoreError())
        }
    }

    suspend fun markPulseRead(
        coupleId: String?,
        pulseId: String,
    ): NecklaceResult<Unit> {
        val cleanCoupleId = coupleId?.trim().orEmpty()
        val nowMillis = System.currentTimeMillis()
        _localPulses.value = _localPulses.value.map { event ->
            if (event.id == pulseId && event.readAtEpochMillis == null) {
                event.copy(readAtEpochMillis = nowMillis)
            } else {
                event
            }
        }
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanCoupleId) || pulseId.startsWith("pulse_local_")) {
            return NecklaceResult.Success(Unit)
        }
        return try {
            db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanCoupleId)
                .collection(SUBCOLLECTION_PULSES)
                .document(pulseId)
                .update(PulseDocumentMapper.buildMarkReadUpdate(FieldValue.serverTimestamp()))
                .await()
            NecklaceResult.Success(Unit)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toPulseFirestoreError())
        }
    }

    private fun isRemoteCoupleId(coupleId: String): Boolean =
        coupleId.isNotEmpty() &&
            !coupleId.startsWith("cpl_debug_") &&
            !coupleId.startsWith("cpl_pair_")

    private fun Throwable.toPulseFirestoreError(): NecklaceError = when (this) {
        is FirebaseFirestoreException -> when (code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                NecklaceError.PermissionDenied("Pulse göndermek için aktif bir çift eşleşmesi gerekir.")
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                NecklaceError.NetworkUnavailable("Bağlantı kurulamadı, tekrar dene.")
            else -> NecklaceError.InternalError(
                message?.takeIf { it.isNotBlank() } ?: "Pulse gönderilemedi.",
            )
        }
        else -> NecklaceError.InternalError(
            message?.takeIf { it.isNotBlank() } ?: "Beklenmeyen bir hata oluştu.",
        )
    }

    companion object {
        const val SUBCOLLECTION_PULSES = "pulses"
    }
}
