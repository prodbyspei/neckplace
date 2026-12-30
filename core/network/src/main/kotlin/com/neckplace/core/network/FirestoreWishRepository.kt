package com.neckplace.core.network

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.WishCategory
import com.neckplace.core.model.WishItem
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
 * Coordinates the shared couple wish board under `/couples/{coupleId}/wishes/{wishId}` on `neckplace-db`.
 */
@Singleton
class FirestoreWishRepository @Inject constructor(
    private val firebaseRuntime: FirebaseRuntime,
) {
    private val _localWishes = MutableStateFlow<List<WishItem>>(emptyList())
    val localWishes: Flow<List<WishItem>> = _localWishes.asStateFlow()

    fun clearLocalWishes() {
        _localWishes.value = emptyList()
    }

    fun seedDebugPreviewWishesIfEmpty(partnerUid: String = "partner_debug_demo") {
        if (_localWishes.value.isNotEmpty()) return
        val nowMillis = System.currentTimeMillis()
        _localWishes.value = listOf(
            WishItem(
                id = "wish_local_demo_1",
                addedByUid = partnerUid,
                title = "Kuzey Işıklarını Birlikte İzle",
                notes = "Kışın Norveç veya İzlanda planı yapalım.",
                category = WishCategory.TRAVEL,
                completed = false,
                createdAtEpochMillis = nowMillis - 5 * 86_400_000L,
                updatedAtEpochMillis = nowMillis - 5 * 86_400_000L,
            ),
            WishItem(
                id = "wish_local_demo_2",
                addedByUid = "debug-preview-user",
                title = "Yağmurlu Günde Film Maratonu",
                notes = "Ev yapımı sıcak çikolata ile tamamlandı!",
                category = WishCategory.MOVIE,
                completed = true,
                createdAtEpochMillis = nowMillis - 9 * 86_400_000L,
                updatedAtEpochMillis = nowMillis - 2 * 86_400_000L,
            ),
        )
    }

    fun observeWishes(coupleId: String?): Flow<List<WishItem>> {
        val cleanId = coupleId?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanId)) {
            return localWishes
        }
        return callbackFlow {
            val reg = db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanId)
                .collection(SUBCOLLECTION_WISHES)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(WishDocumentMapper.MAX_OBSERVED_WISHES)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        trySend(_localWishes.value)
                        return@addSnapshotListener
                    }
                    val mapped = snap?.documents?.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        WishDocumentMapper.mapToWishItem(
                            data = data,
                            id = doc.id,
                            timestampMillisExtractor = { raw -> (raw as? Timestamp)?.toDate()?.time },
                        )
                    }.orEmpty()
                    _localWishes.value = mapped
                    trySend(mapped)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun createWish(
        coupleId: String?,
        addedByUid: String,
        title: String,
        notes: String?,
        category: WishCategory,
    ): NecklaceResult<WishItem> {
        WishDocumentMapper.validateWishDraft(title, notes)?.let {
            return NecklaceResult.Failure(it)
        }
        val cleanTitle = title.trim()
        val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }
        val nowMillis = System.currentTimeMillis()
        val localItem = WishItem(
            id = "wish_local_${UUID.randomUUID().toString().take(8)}",
            addedByUid = addedByUid,
            title = cleanTitle,
            notes = cleanNotes,
            category = category,
            completed = false,
            createdAtEpochMillis = nowMillis,
            updatedAtEpochMillis = nowMillis,
        )

        val cleanCoupleId = coupleId?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanCoupleId)) {
            _localWishes.value = listOf(localItem) + _localWishes.value
            return NecklaceResult.Success(localItem)
        }

        return try {
            val docRef = db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanCoupleId)
                .collection(SUBCOLLECTION_WISHES)
                .document()
            docRef.set(
                WishDocumentMapper.buildCreateWishDocument(
                    addedByUid = addedByUid,
                    title = cleanTitle,
                    notes = cleanNotes,
                    category = category,
                    serverTimestamp = FieldValue.serverTimestamp(),
                ),
            ).await()
            val created = localItem.copy(id = docRef.id)
            _localWishes.value = listOf(created) + _localWishes.value.filterNot { it.id == created.id }
            NecklaceResult.Success(created)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toWishFirestoreError())
        }
    }

    suspend fun toggleWishCompleted(
        coupleId: String?,
        wishId: String,
        completed: Boolean,
    ): NecklaceResult<Unit> {
        val nowMillis = System.currentTimeMillis()
        val cleanCoupleId = coupleId?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanCoupleId) || wishId.startsWith("wish_local_")) {
            _localWishes.value = _localWishes.value.map { item ->
                if (item.id == wishId) item.copy(completed = completed, updatedAtEpochMillis = nowMillis) else item
            }
            return NecklaceResult.Success(Unit)
        }
        return try {
            db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanCoupleId)
                .collection(SUBCOLLECTION_WISHES)
                .document(wishId)
                .update(WishDocumentMapper.buildToggleCompletedUpdate(completed, FieldValue.serverTimestamp()))
                .await()
            NecklaceResult.Success(Unit)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toWishFirestoreError())
        }
    }

    suspend fun deleteWish(
        coupleId: String?,
        wishId: String,
    ): NecklaceResult<Unit> {
        val cleanCoupleId = coupleId?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanCoupleId) || wishId.startsWith("wish_local_")) {
            _localWishes.value = _localWishes.value.filterNot { it.id == wishId }
            return NecklaceResult.Success(Unit)
        }
        return try {
            db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanCoupleId)
                .collection(SUBCOLLECTION_WISHES)
                .document(wishId)
                .delete()
                .await()
            _localWishes.value = _localWishes.value.filterNot { it.id == wishId }
            NecklaceResult.Success(Unit)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toWishFirestoreError())
        }
    }

    private fun isRemoteCoupleId(coupleId: String): Boolean =
        coupleId.isNotEmpty() &&
            !coupleId.startsWith("cpl_debug_") &&
            !coupleId.startsWith("cpl_pair_")

    private fun Throwable.toWishFirestoreError(): NecklaceError = when (this) {
        is FirebaseFirestoreException -> when (code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                NecklaceError.PermissionDenied("Bu hedef üzerinde işlem yapma yetkin yok.")
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                NecklaceError.NetworkUnavailable("Bağlantı kurulamadı, tekrar dene.")
            else -> NecklaceError.InternalError(
                message?.takeIf { it.isNotBlank() } ?: "İstek kaydedilemedi.",
            )
        }
        else -> NecklaceError.InternalError(
            message?.takeIf { it.isNotBlank() } ?: "Beklenmeyen bir hata oluştu.",
        )
    }

    companion object {
        const val SUBCOLLECTION_WISHES = "wishes"
    }
}
