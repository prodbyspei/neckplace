package com.neckplace.core.network

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.neckplace.core.model.Necklace
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceRepository
import com.neckplace.core.model.NecklaceResult
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Production [NecklaceRepository] backed by the named `neckplace-db` Firestore database.
 * Also maintains a lightweight session cache so necklaces claimed via debug simulation
 * immediately appear in the Kolyem screen without requiring a deployed Cloud Run service.
 */
@Singleton
class FirestoreNecklaceRepository @Inject constructor(
    private val firebaseRuntime: FirebaseRuntime,
) : NecklaceRepository {
    private val localOverrides = MutableStateFlow<Map<String, Necklace>>(emptyMap())

    fun recordClaimedLocalNecklace(necklace: Necklace) {
        localOverrides.value = localOverrides.value + (necklace.serialNo to necklace)
    }

    override fun observeMyNecklaces(ownerUid: String): Flow<List<Necklace>> {
        val db = firebaseRuntime.firestore
        if (db == null || ownerUid.isBlank()) {
            return localOverrides.map { overrides ->
                overrides.values.filter { it.ownerUid == ownerUid }.sortedBy { it.serialNo }
            }
        }

        val remoteFlow: Flow<List<Necklace>> = callbackFlow {
            val registration = db.collection(COLLECTION_NECKLACES)
                .whereEqualTo("ownerUid", ownerUid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents?.mapNotNull { doc ->
                        doc.data?.let { NecklaceDocumentMapper.mapToNecklace(it, doc.id) }
                    }.orEmpty()
                    trySend(list)
                }
            awaitClose { registration.remove() }
        }

        return combine(remoteFlow, localOverrides) { remote, overrides ->
            val merged = linkedMapOf<String, Necklace>()
            remote.forEach { merged[it.serialNo] = it }
            overrides.values.filter { it.ownerUid == ownerUid }.forEach { local ->
                if (!merged.containsKey(local.serialNo)) {
                    merged[local.serialNo] = local
                }
            }
            merged.values.sortedBy { it.serialNo }
        }
    }

    override suspend fun updateNecklacePreferences(
        serialNo: String,
        nickname: String?,
        lostModeEnabled: Boolean,
        lostMessage: String?,
    ): NecklaceResult<Unit> {
        NecklaceDocumentMapper.validatePreferences(nickname, lostMessage)?.let {
            return NecklaceResult.Failure(it)
        }
        val cleanSerial = serialNo.trim()
        if (cleanSerial.isEmpty()) {
            return NecklaceResult.Failure(NecklaceError.InvalidRequest("Geçersiz seri numarası."))
        }

        // Update local cache if this necklace was claimed locally during debug testing.
        val existingLocal = localOverrides.value[cleanSerial]
        val db = firebaseRuntime.firestore
        if (db == null || existingLocal != null) {
            if (existingLocal != null) {
                localOverrides.value = localOverrides.value + (
                    cleanSerial to existingLocal.copy(
                        nickname = nickname?.trim()?.takeIf { it.isNotEmpty() },
                        lostModeEnabled = lostModeEnabled,
                        lostMessage = lostMessage?.trim()?.takeIf { it.isNotEmpty() },
                    )
                )
            }
            if (db == null) return NecklaceResult.Success(Unit)
        }

        return try {
            val payload = NecklaceDocumentMapper.buildOwnerPreferencesUpdate(
                nickname = nickname,
                lostModeEnabled = lostModeEnabled,
                lostMessage = lostMessage,
                serverTimestamp = FieldValue.serverTimestamp(),
                deleteSentinel = FieldValue.delete(),
            )
            db.collection(COLLECTION_NECKLACES)
                .document(cleanSerial)
                .update(payload)
                .await()
            NecklaceResult.Success(Unit)
        } catch (t: Throwable) {
            if (existingLocal != null) {
                // Local debug claim won't exist in Firestore yet until Cloud Run writes it.
                NecklaceResult.Success(Unit)
            } else {
                NecklaceResult.Failure(t.toNecklaceFirestoreError())
            }
        }
    }

    private fun Throwable.toNecklaceFirestoreError(): NecklaceError = when (this) {
        is FirebaseFirestoreException -> when (code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                NecklaceError.PermissionDenied("Bu kolyeyi güncelleme yetkiniz yok veya kolye dondurulmuş.")
            FirebaseFirestoreException.Code.NOT_FOUND ->
                NecklaceError.NotFound("Kolye kaydı bulunamadı.")
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                NecklaceError.NetworkUnavailable("İnternet bağlantısı kurulamadı.")
            else -> NecklaceError.InternalError(
                message?.takeIf { it.isNotBlank() } ?: "Kolye güncellenirken bir hata oluştu.",
            )
        }
        else -> NecklaceError.InternalError(
            message?.takeIf { it.isNotBlank() } ?: "Beklenmeyen bir hata oluştu.",
        )
    }

    companion object {
        const val COLLECTION_NECKLACES = "necklaces"
    }
}
