package com.neckplace.core.network

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.TimelineMemory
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
 * Coordinates shared couple memories under `/couples/{coupleId}/timeline/{itemId}` on `neckplace-db`.
 */
@Singleton
class FirestoreTimelineRepository @Inject constructor(
    private val firebaseRuntime: FirebaseRuntime,
) {
    private val _localItems = MutableStateFlow<List<TimelineMemory>>(emptyList())
    val localItems: Flow<List<TimelineMemory>> = _localItems.asStateFlow()

    fun clearLocalItems() {
        _localItems.value = emptyList()
    }

    fun seedDebugPreviewMemoriesIfEmpty(partnerUid: String = "partner_debug_demo") {
        if (_localItems.value.isNotEmpty()) return
        val nowMillis = System.currentTimeMillis()
        val cappadociaMillis = LocalDate.of(2026, 9, 14)
            .atStartOfDay()
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()
        val firstCoffeeMillis = LocalDate.of(2026, 7, 2)
            .atStartOfDay()
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()
        _localItems.value = listOf(
            TimelineMemory(
                id = "mem_local_demo_1",
                authorUid = partnerUid,
                title = "Kapadokya Gün Doğumu",
                description = "Balonlar yükselirken içtiğimiz sabah kahvesi ve verdiğimiz sözler. En sevdiğim anılarımızdan biri.",
                tags = listOf("Seyahat", "İlkler"),
                memoryDateEpochMillis = cappadociaMillis,
                createdAtEpochMillis = nowMillis - 2 * 86_400_000L,
            ),
            TimelineMemory(
                id = "mem_local_demo_2",
                authorUid = "debug-preview-user",
                title = "İlk Kahve Buluşmamız",
                description = "Yağmur altında iki saat nasıl geçti anlamadık. Kolyelerimizin hikâyesi o gün başladı.",
                tags = listOf("İlkler", "Günlük"),
                memoryDateEpochMillis = firstCoffeeMillis,
                createdAtEpochMillis = nowMillis - 10 * 86_400_000L,
            ),
        )
    }

    fun observeTimeline(coupleId: String?): Flow<List<TimelineMemory>> {
        val cleanId = coupleId?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanId)) {
            return localItems
        }
        return callbackFlow {
            val reg = db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanId)
                .collection(SUBCOLLECTION_TIMELINE)
                .orderBy("memoryDate", Query.Direction.DESCENDING)
                .limit(TimelineDocumentMapper.MAX_OBSERVED_ITEMS)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        trySend(_localItems.value)
                        return@addSnapshotListener
                    }
                    val mapped = snap?.documents?.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        TimelineDocumentMapper.mapToTimelineMemory(
                            data = data,
                            id = doc.id,
                            timestampMillisExtractor = { raw -> (raw as? Timestamp)?.toDate()?.time },
                        )
                    }.orEmpty()
                    _localItems.value = mapped
                    trySend(mapped)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun createMemory(
        coupleId: String?,
        authorUid: String,
        title: String,
        description: String,
        mediaUrls: List<String>,
        songUrl: String?,
        tags: List<String>,
        memoryDateEpochMillis: Long,
    ): NecklaceResult<TimelineMemory> {
        TimelineDocumentMapper.validateTimelineDraft(
            title = title,
            description = description,
            mediaUrls = mediaUrls,
            songUrl = songUrl,
            tags = tags,
            memoryDateEpochMillis = memoryDateEpochMillis,
        )?.let { return NecklaceResult.Failure(it) }

        val cleanTitle = title.trim()
        val cleanDescription = description.trim()
        val cleanMediaUrls = mediaUrls.mapNotNull { MediaNotePolicy.sanitizeStrictHttpsUrl(it) }
            .take(TimelineDocumentMapper.MAX_MEDIA_URLS)
        val cleanSongUrl = MediaNotePolicy.sanitizeStrictHttpsUrl(songUrl)
        val cleanTags = tags.map { it.trim().trimStart('#').trim() }
            .filter { it.isNotEmpty() && it.length <= TimelineDocumentMapper.MAX_TAG_LENGTH }
            .take(TimelineDocumentMapper.MAX_TAGS)
        val nowMillis = System.currentTimeMillis()
        val localItem = TimelineMemory(
            id = "mem_local_${UUID.randomUUID().toString().take(8)}",
            authorUid = authorUid,
            title = cleanTitle,
            description = cleanDescription,
            mediaUrls = cleanMediaUrls,
            songUrl = cleanSongUrl,
            tags = cleanTags,
            memoryDateEpochMillis = memoryDateEpochMillis,
            createdAtEpochMillis = nowMillis,
        )

        val cleanCoupleId = coupleId?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanCoupleId)) {
            _localItems.value = listOf(localItem) + _localItems.value
            return NecklaceResult.Success(localItem)
        }

        return try {
            val docRef = db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanCoupleId)
                .collection(SUBCOLLECTION_TIMELINE)
                .document()
            docRef.set(
                TimelineDocumentMapper.buildCreateTimelineDocument(
                    authorUid = authorUid,
                    title = cleanTitle,
                    description = cleanDescription,
                    mediaUrls = cleanMediaUrls,
                    songUrl = cleanSongUrl,
                    tags = cleanTags,
                    memoryDateTimestamp = Timestamp(Date(memoryDateEpochMillis)),
                    serverTimestamp = FieldValue.serverTimestamp(),
                ),
            ).await()
            val created = localItem.copy(id = docRef.id)
            _localItems.value = listOf(created) + _localItems.value.filterNot { it.id == created.id }
            NecklaceResult.Success(created)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toTimelineFirestoreError())
        }
    }

    suspend fun deleteMemory(
        coupleId: String?,
        itemId: String,
    ): NecklaceResult<Unit> {
        val cleanCoupleId = coupleId?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanCoupleId) || itemId.startsWith("mem_local_")) {
            _localItems.value = _localItems.value.filterNot { it.id == itemId }
            return NecklaceResult.Success(Unit)
        }
        return try {
            db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanCoupleId)
                .collection(SUBCOLLECTION_TIMELINE)
                .document(itemId)
                .delete()
                .await()
            _localItems.value = _localItems.value.filterNot { it.id == itemId }
            NecklaceResult.Success(Unit)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toTimelineFirestoreError())
        }
    }

    private fun isRemoteCoupleId(coupleId: String): Boolean =
        coupleId.isNotEmpty() &&
            !coupleId.startsWith("cpl_debug_") &&
            !coupleId.startsWith("cpl_pair_")

    private fun Throwable.toTimelineFirestoreError(): NecklaceError = when (this) {
        is FirebaseFirestoreException -> when (code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                NecklaceError.PermissionDenied("Bu anı üzerinde işlem yapma yetkin yok.")
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                NecklaceError.NetworkUnavailable("Bağlantı kurulamadı, tekrar dene.")
            else -> NecklaceError.InternalError(
                message?.takeIf { it.isNotBlank() } ?: "Anı kaydedilemedi.",
            )
        }
        else -> NecklaceError.InternalError(
            message?.takeIf { it.isNotBlank() } ?: "Beklenmeyen bir hata oluştu.",
        )
    }

    companion object {
        const val SUBCOLLECTION_TIMELINE = "timeline"
    }
}
