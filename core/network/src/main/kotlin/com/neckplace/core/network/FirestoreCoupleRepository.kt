package com.neckplace.core.network

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.neckplace.core.model.Couple
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.SharedTheme
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Coordinates active couple state, relationship dates (`anniversaryDate` / `firstMetDate`),
 * and shared theme updates on the named `neckplace-db` Firestore database.
 * Keeps a session cache so debug preview pairing works seamlessly before Cloud Run deployment.
 */
@Singleton
class FirestoreCoupleRepository @Inject constructor(
    private val firebaseRuntime: FirebaseRuntime,
) {
    private val _localCouple = MutableStateFlow<Couple?>(null)
    val localCouple: Flow<Couple?> = _localCouple.asStateFlow()

    private val _localDates = MutableStateFlow(RelationshipDates())
    val localDates: Flow<RelationshipDates> = _localDates.asStateFlow()

    fun recordLocalCouple(couple: Couple?) {
        _localCouple.value = couple
    }

    fun observeActiveCouple(coupleId: String): Flow<Couple?> {
        val db = firebaseRuntime.firestore
        if (db == null || coupleId.isBlank() || coupleId.startsWith("cpl_debug_") || coupleId.startsWith("cpl_pair_")) {
            return localCouple
        }
        return callbackFlow {
            val reg = db.collection(COLLECTION_COUPLES)
                .document(coupleId)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        trySend(_localCouple.value)
                        return@addSnapshotListener
                    }
                    val data = snap?.data
                    if (data != null) {
                        val couple = CoupleDocumentMapper.mapToCouple(data, snap.id)
                        _localCouple.value = couple
                        val annivMillis = (data["anniversaryDate"] as? Timestamp)?.toDate()?.time
                        val metMillis = (data["firstMetDate"] as? Timestamp)?.toDate()?.time
                        if (annivMillis != null || metMillis != null) {
                            _localDates.value = RelationshipDates(
                                anniversaryDateEpochMillis = annivMillis,
                                firstMetDateEpochMillis = metMillis,
                            )
                        }
                        trySend(couple)
                    } else {
                        trySend(_localCouple.value)
                    }
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun updateCouplePreferences(
        coupleId: String?,
        sharedTheme: SharedTheme,
        anniversaryDateEpochMillis: Long?,
        firstMetDateEpochMillis: Long?,
    ): NecklaceResult<Unit> {
        _localDates.value = RelationshipDates(
            anniversaryDateEpochMillis = anniversaryDateEpochMillis,
            firstMetDateEpochMillis = firstMetDateEpochMillis,
        )
        _localCouple.value = _localCouple.value?.copy(sharedTheme = sharedTheme)

        val db = firebaseRuntime.firestore
        val cleanId = coupleId?.trim().orEmpty()
        if (db == null || cleanId.isEmpty() || cleanId.startsWith("cpl_debug_") || cleanId.startsWith("cpl_pair_")) {
            return NecklaceResult.Success(Unit)
        }

        return try {
            val payload = CoupleDocumentMapper.buildPreferencesUpdate(
                sharedTheme = sharedTheme,
                anniversaryTimestamp = anniversaryDateEpochMillis?.let { Timestamp(Date(it)) },
                firstMetTimestamp = firstMetDateEpochMillis?.let { Timestamp(Date(it)) },
                serverTimestamp = FieldValue.serverTimestamp(),
                deleteSentinel = FieldValue.delete(),
            )
            db.collection(COLLECTION_COUPLES)
                .document(cleanId)
                .update(payload)
                .await()
            NecklaceResult.Success(Unit)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toCoupleFirestoreError())
        }
    }

    private fun Throwable.toCoupleFirestoreError(): NecklaceError = when (this) {
        is FirebaseFirestoreException -> when (code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                NecklaceError.PermissionDenied("Çift ayarlarını güncellemek için aktif eşleşme gerekir.")
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                NecklaceError.NetworkUnavailable("İnternet bağlantısı kurulamadı.")
            else -> NecklaceError.InternalError(
                message?.takeIf { it.isNotBlank() } ?: "Tarihler kaydedilemedi.",
            )
        }
        else -> NecklaceError.InternalError(
            message?.takeIf { it.isNotBlank() } ?: "Beklenmeyen bir hata oluştu.",
        )
    }

    companion object {
        const val COLLECTION_COUPLES = "couples"
    }
}
