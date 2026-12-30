package com.neckplace.core.network

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.TimeCapsule
import com.neckplace.core.model.UnlockType
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Date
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
 * Coordinates time capsules under `/couples/{coupleId}/capsules/{capsuleId}` and `/payload/content`
 * on `neckplace-db`, using atomic `WriteBatch` creation (compatible with `existsAfter`/`getAfter`).
 */
@Singleton
class FirestoreCapsuleRepository @Inject constructor(
    private val firebaseRuntime: FirebaseRuntime,
) {
    private val _localCapsules = MutableStateFlow<List<TimeCapsule>>(emptyList())
    val localCapsules: Flow<List<TimeCapsule>> = _localCapsules.asStateFlow()

    fun clearLocalCapsules() {
        _localCapsules.value = emptyList()
    }

    fun seedDebugPreviewCapsuleIfEmpty(partnerUid: String = "partner_debug_demo") {
        if (_localCapsules.value.isNotEmpty()) return
        val nowMillis = System.currentTimeMillis()
        val futureEpochMillis = LocalDate.now(ZoneOffset.UTC)
            .plusDays(46)
            .atStartOfDay()
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()
        _localCapsules.value = listOf(
            TimeCapsule(
                id = "cap_local_demo_1",
                creatorUid = partnerUid,
                title = "Yıldönümü Kapsülü",
                unlockType = UnlockType.DATE,
                unlockAtEpochMillis = futureEpochMillis,
                body = "Zamanı geldiğinde bu mesaj seni bekliyor olacak. İyi ki varsın!",
                createdAtEpochMillis = nowMillis - 3 * 86_400_000L,
            ),
        )
    }

    fun observeCapsules(coupleId: String?): Flow<List<TimeCapsule>> {
        val cleanId = coupleId?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanId)) {
            return localCapsules
        }
        return callbackFlow {
            val reg = db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanId)
                .collection(SUBCOLLECTION_CAPSULES)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(TimeCapsuleDocumentMapper.MAX_OBSERVED_CAPSULES)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        trySend(_localCapsules.value)
                        return@addSnapshotListener
                    }
                    val mapped = snap?.documents?.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        TimeCapsuleDocumentMapper.mapToTimeCapsule(
                            metadata = data,
                            id = doc.id,
                            timestampMillisExtractor = { raw -> (raw as? Timestamp)?.toDate()?.time },
                        )
                    }.orEmpty()
                    _localCapsules.value = mapped
                    trySend(mapped)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun createCapsule(
        coupleId: String?,
        creatorUid: String,
        title: String,
        body: String,
        mediaUrl: String?,
        unlockType: UnlockType,
        unlockAtEpochMillis: Long?,
        unlockScanTarget: Int?,
        currentTotalScans: Int,
    ): NecklaceResult<TimeCapsule> {
        TimeCapsuleDocumentMapper.validateCapsuleDraft(
            title = title,
            body = body,
            mediaUrl = mediaUrl,
            unlockType = unlockType,
            unlockAtEpochMillis = unlockAtEpochMillis,
            unlockScanTarget = unlockScanTarget,
            currentTotalScans = currentTotalScans,
        )?.let { return NecklaceResult.Failure(it) }

        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        val cleanMediaUrl = MediaNotePolicy.sanitizeStrictHttpsUrl(mediaUrl)
        val nowMillis = System.currentTimeMillis()
        val localCapsule = TimeCapsule(
            id = "cap_local_${UUID.randomUUID().toString().take(8)}",
            creatorUid = creatorUid,
            title = cleanTitle,
            unlockType = unlockType,
            unlockAtEpochMillis = if (unlockType == UnlockType.DATE) unlockAtEpochMillis else null,
            unlockScanTarget = if (unlockType == UnlockType.SCAN_COUNT) unlockScanTarget else null,
            body = cleanBody,
            mediaUrl = cleanMediaUrl,
            createdAtEpochMillis = nowMillis,
        )

        val cleanCoupleId = coupleId?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanCoupleId)) {
            _localCapsules.value = listOf(localCapsule) + _localCapsules.value
            return NecklaceResult.Success(localCapsule)
        }

        return try {
            val capsulesCol = db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanCoupleId)
                .collection(SUBCOLLECTION_CAPSULES)
            val capsuleRef = capsulesCol.document()
            val payloadRef = capsuleRef.collection(SUBCOLLECTION_PAYLOAD)
                .document(TimeCapsuleDocumentMapper.PAYLOAD_DOC_ID)
            val serverTime = FieldValue.serverTimestamp()
            val unlockTimestamp = if (unlockType == UnlockType.DATE && unlockAtEpochMillis != null) {
                Timestamp(Date(unlockAtEpochMillis))
            } else {
                null
            }
            val batch = db.batch()
            batch.set(
                capsuleRef,
                TimeCapsuleDocumentMapper.buildCreateCapsuleMetadata(
                    creatorUid = creatorUid,
                    title = cleanTitle,
                    unlockType = unlockType,
                    unlockAtTimestamp = unlockTimestamp,
                    unlockScanTarget = unlockScanTarget,
                    serverTimestamp = serverTime,
                ),
            )
            batch.set(
                payloadRef,
                TimeCapsuleDocumentMapper.buildCreateCapsulePayload(
                    creatorUid = creatorUid,
                    body = cleanBody,
                    mediaUrl = cleanMediaUrl,
                    serverTimestamp = serverTime,
                ),
            )
            batch.commit().await()
            val created = localCapsule.copy(id = capsuleRef.id)
            _localCapsules.value = listOf(created) + _localCapsules.value.filterNot { it.id == created.id }
            NecklaceResult.Success(created)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toCapsuleFirestoreError())
        }
    }

    suspend fun loadCapsulePayload(
        coupleId: String?,
        capsule: TimeCapsule,
    ): NecklaceResult<Pair<String?, String?>> {
        if (capsule.body != null || capsule.id.startsWith("cap_local_")) {
            return NecklaceResult.Success(capsule.body to capsule.mediaUrl)
        }
        val cleanCoupleId = coupleId?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanCoupleId)) {
            return NecklaceResult.Success(capsule.body to capsule.mediaUrl)
        }
        return try {
            val snap = db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanCoupleId)
                .collection(SUBCOLLECTION_CAPSULES)
                .document(capsule.id)
                .collection(SUBCOLLECTION_PAYLOAD)
                .document(TimeCapsuleDocumentMapper.PAYLOAD_DOC_ID)
                .get()
                .await()
            NecklaceResult.Success(snap.getString("body") to snap.getString("mediaUrl"))
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toCapsuleFirestoreError())
        }
    }

    private fun isRemoteCoupleId(coupleId: String): Boolean =
        coupleId.isNotEmpty() &&
            !coupleId.startsWith("cpl_debug_") &&
            !coupleId.startsWith("cpl_pair_")

    private fun Throwable.toCapsuleFirestoreError(): NecklaceError = when (this) {
        is FirebaseFirestoreException -> when (code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                NecklaceError.PermissionDenied("Bu zaman kapsülünün kilidi henüz açılmadı.")
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                NecklaceError.NetworkUnavailable("Bağlantı kurulamadı, tekrar dene.")
            else -> NecklaceError.InternalError(
                message?.takeIf { it.isNotBlank() } ?: "Zaman kapsülü işlenemedi.",
            )
        }
        else -> NecklaceError.InternalError(
            message?.takeIf { it.isNotBlank() } ?: "Beklenmeyen bir hata oluştu.",
        )
    }

    companion object {
        const val SUBCOLLECTION_CAPSULES = "capsules"
        const val SUBCOLLECTION_PAYLOAD = "payload"
    }
}
