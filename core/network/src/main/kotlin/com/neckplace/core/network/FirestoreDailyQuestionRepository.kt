package com.neckplace.core.network

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.neckplace.core.model.DailyAnswer
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Coordinates Blind Reveal daily answers under `/couples/{coupleId}/daily_answers/{questionId}_{authorUid}`
 * on `neckplace-db`.
 *
 * Security alignment:
 * - List query MUST filter `whereEqualTo("authorUid", myUid)`.
 * - Partner `get` returns `PERMISSION_DENIED` until both submit, which is mapped cleanly to `null`.
 */
@Singleton
class FirestoreDailyQuestionRepository @Inject constructor(
    private val firebaseRuntime: FirebaseRuntime,
) {
    private val _localAnswers = MutableStateFlow<List<DailyAnswer>>(emptyList())
    val localAnswers: Flow<List<DailyAnswer>> = _localAnswers.asStateFlow()

    fun clearLocalAnswers() {
        _localAnswers.value = emptyList()
    }

    fun seedDebugPreviewAnswersIfEmpty(
        myUid: String = "debug-preview-user",
        partnerUid: String = "partner_debug_demo",
    ) {
        if (_localAnswers.value.isNotEmpty()) return
        val today = LocalDate.now(ZoneId.of("Europe/Istanbul"))
        val todayPrompt = DailyQuestionDocumentMapper.promptForDate(today)
        val yesterdayPrompt = DailyQuestionDocumentMapper.promptForDate(today.minusDays(1))
        val nowMillis = System.currentTimeMillis()
        _localAnswers.value = listOf(
            DailyAnswer(
                id = DailyQuestionDocumentMapper.buildAnswerDocumentId(todayPrompt.questionId, partnerUid),
                authorUid = partnerUid,
                questionId = todayPrompt.questionId,
                answer = "Sabah kolyene dokunduğunu gördüğüm an bütün günüm güzelleşti!",
                createdAtEpochMillis = nowMillis - 35 * 60_000L,
            ),
            DailyAnswer(
                id = DailyQuestionDocumentMapper.buildAnswerDocumentId(yesterdayPrompt.questionId, myUid),
                authorUid = myUid,
                questionId = yesterdayPrompt.questionId,
                answer = "Birlikte güldüğümüz her küçük an benim için çok kıymetli.",
                createdAtEpochMillis = nowMillis - 86_400_000L,
            ),
        )
    }

    fun observeMyAnswers(
        coupleId: String?,
        myUid: String,
    ): Flow<List<DailyAnswer>> {
        val cleanCoupleId = coupleId?.trim().orEmpty()
        val cleanUid = myUid.trim()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanCoupleId) || cleanUid.isEmpty()) {
            return localAnswers.map { list ->
                list.filter { it.authorUid == cleanUid }
                    .sortedByDescending { it.createdAtEpochMillis }
            }
        }
        return callbackFlow {
            val reg = db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanCoupleId)
                .collection(SUBCOLLECTION_DAILY_ANSWERS)
                .whereEqualTo("authorUid", cleanUid)
                .limit(DailyQuestionDocumentMapper.MAX_OBSERVED_ANSWERS)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        trySend(
                            _localAnswers.value.filter { it.authorUid == cleanUid }
                                .sortedByDescending { it.createdAtEpochMillis },
                        )
                        return@addSnapshotListener
                    }
                    val mapped = snap?.documents?.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        DailyQuestionDocumentMapper.mapToDailyAnswer(
                            data = data,
                            id = doc.id,
                            timestampMillisExtractor = { raw -> (raw as? Timestamp)?.toDate()?.time },
                        )
                    }.orEmpty().sortedByDescending { it.createdAtEpochMillis }
                    val partnerLocal = _localAnswers.value.filter { it.authorUid != cleanUid }
                    _localAnswers.value = mapped + partnerLocal
                    trySend(mapped)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun fetchPartnerAnswerForQuestion(
        coupleId: String?,
        partnerUid: String?,
        questionId: String,
        hasMyAnswer: Boolean,
    ): NecklaceResult<DailyAnswer?> {
        if (!hasMyAnswer) return NecklaceResult.Success(null)
        val cleanPartnerUid = partnerUid?.trim().orEmpty()
        if (cleanPartnerUid.isEmpty() || !DailyQuestionDocumentMapper.isValidQuestionId(questionId)) {
            return NecklaceResult.Success(null)
        }
        val docId = DailyQuestionDocumentMapper.buildAnswerDocumentId(questionId, cleanPartnerUid)
        val cleanCoupleId = coupleId?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanCoupleId) || cleanPartnerUid == "partner_debug_demo") {
            val local = _localAnswers.value.firstOrNull { it.id == docId }
            return NecklaceResult.Success(local)
        }
        return try {
            val snap = db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanCoupleId)
                .collection(SUBCOLLECTION_DAILY_ANSWERS)
                .document(docId)
                .get()
                .await()
            val data = snap.data ?: return NecklaceResult.Success(null)
            val mapped = DailyQuestionDocumentMapper.mapToDailyAnswer(
                data = data,
                id = snap.id,
                timestampMillisExtractor = { raw -> (raw as? Timestamp)?.toDate()?.time },
            )
            NecklaceResult.Success(mapped)
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                // Per hardened firestore.rules, partner answer returns PERMISSION_DENIED before reveal.
                NecklaceResult.Success(null)
            } else {
                NecklaceResult.Failure(e.toDailyQuestionError())
            }
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toDailyQuestionError())
        }
    }

    suspend fun submitAnswer(
        coupleId: String?,
        authorUid: String,
        questionId: String,
        answer: String,
    ): NecklaceResult<DailyAnswer> {
        DailyQuestionDocumentMapper.validateAnswerDraft(questionId, answer)?.let {
            return NecklaceResult.Failure(it)
        }
        val cleanUid = authorUid.trim()
        val cleanQuestionId = questionId.trim()
        val cleanAnswer = answer.trim()
        val docId = DailyQuestionDocumentMapper.buildAnswerDocumentId(cleanQuestionId, cleanUid)
        val localItem = DailyAnswer(
            id = docId,
            authorUid = cleanUid,
            questionId = cleanQuestionId,
            answer = cleanAnswer,
            createdAtEpochMillis = System.currentTimeMillis(),
        )

        val cleanCoupleId = coupleId?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || !isRemoteCoupleId(cleanCoupleId)) {
            if (_localAnswers.value.any { it.id == docId }) {
                return NecklaceResult.Failure(
                    NecklaceError.InvalidRequest("Bugünkü soruyu zaten yanıtladın. Yanıtlar kilitlidir."),
                )
            }
            _localAnswers.value = listOf(localItem) + _localAnswers.value
            return NecklaceResult.Success(localItem)
        }

        return try {
            db.collection(FirestoreCoupleRepository.COLLECTION_COUPLES)
                .document(cleanCoupleId)
                .collection(SUBCOLLECTION_DAILY_ANSWERS)
                .document(docId)
                .set(
                    DailyQuestionDocumentMapper.buildCreateAnswerDocument(
                        authorUid = cleanUid,
                        questionId = cleanQuestionId,
                        answer = cleanAnswer,
                        serverTimestamp = FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            _localAnswers.value = listOf(localItem) + _localAnswers.value.filterNot { it.id == docId }
            NecklaceResult.Success(localItem)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toDailyQuestionError())
        }
    }

    private fun isRemoteCoupleId(coupleId: String): Boolean =
        coupleId.isNotEmpty() &&
            !coupleId.startsWith("cpl_debug_") &&
            !coupleId.startsWith("cpl_pair_")

    private fun Throwable.toDailyQuestionError(): NecklaceError = when (this) {
        is FirebaseFirestoreException -> when (code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                NecklaceError.PermissionDenied("Bugünkü soruyu zaten yanıtladın veya erişim iznin yok.")
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                NecklaceError.NetworkUnavailable("Bağlantı kurulamadı, tekrar dene.")
            else -> NecklaceError.InternalError(
                message?.takeIf { it.isNotBlank() } ?: "Günlük soru yanıtı kaydedilemedi.",
            )
        }
        else -> NecklaceError.InternalError(
            message?.takeIf { it.isNotBlank() } ?: "Beklenmeyen bir hata oluştu.",
        )
    }

    companion object {
        const val SUBCOLLECTION_DAILY_ANSWERS = "daily_answers"
    }
}
