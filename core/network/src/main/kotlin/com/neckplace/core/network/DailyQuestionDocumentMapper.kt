package com.neckplace.core.network

import com.neckplace.core.model.DailyAnswer
import com.neckplace.core.model.NecklaceError
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

enum class DailyRevealStage {
    LOCKED_NEED_MY_ANSWER,
    WAITING_PARTNER,
    REVEALED,
}

data class DailyPrompt(
    val questionId: String,
    val dateLabelTr: String,
    val textTr: String,
)

data class DailyQuestionState(
    val prompt: DailyPrompt,
    val myAnswer: DailyAnswer? = null,
    val partnerAnswer: DailyAnswer? = null,
    val streakDays: Int = 0,
    val history: List<DailyAnswer> = emptyList(),
) {
    val revealStage: DailyRevealStage
        get() = DailyQuestionDocumentMapper.resolveRevealStage(myAnswer, partnerAnswer)
}

/**
 * Pure Kotlin contract for Blind Reveal daily questions under
 * `/couples/{coupleId}/daily_answers/{questionId}_{authorUid}`.
 * Strictly aligned with hardened `firestore.rules` (`ruleset 9f4ee93a`):
 * - `questionId` matches `^[A-Za-z0-9_-]{1,64}$`.
 * - `answer` length in `1..2000`.
 * - Deterministic document ID `{questionId}_{authorUid}`, immutable after create.
 */
object DailyQuestionDocumentMapper {
    const val MAX_ANSWER_LENGTH = 2000
    const val MAX_OBSERVED_ANSWERS = 60L

    private val ISTANBUL_ZONE: ZoneId = ZoneId.of("Europe/Istanbul")
    private val QUESTION_ID_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.BASIC_ISO_DATE
    private val QUESTION_ID_REGEX = Regex("^[A-Za-z0-9_-]{1,64}$")

    val PROMPTS_TR = listOf(
        "Bugün seni en çok gülümseten küçük an neydi?",
        "Birlikte gittiğimiz veya gitmek istediğimiz en huzurlu yer neresi?",
        "Sende en sevdiğim özelliğin ne olduğunu düşünüyorsun?",
        "İlk buluşmamızdan aklında kalan ilk detay ne?",
        "Bu hafta bana teşekkür etmek istediğin bir şey var mı?",
        "Aynı şarkıyı ömrün boyunca dinleyecek olsan hangisini seçerdin?",
        "Bir sonraki sürpriz randevumuzda ne yapmak isterdin?",
        "Bana en çok hangi anında kendini yakın hissediyorsun?",
        "Yarın tüm işleri bırakıp nereye kaçardık?",
        "Birlikte denemek isteyip henüz ertelediğimiz bir şey söyle.",
        "Hangi yemeği yerken mutlaka beni hatırlıyorsun?",
        "Seni en çok sakinleştiren ses veya koku nedir?",
        "Bugünkü ruh halini bir mevsimle anlatsan hangisi olurdu?",
        "İkimizi anlatan tek bir kelime seçsen ne olurdu?",
        "Gelecekteki kendimize bugünden ne not bırakırdın?",
        "En sevdiğin ortak fotoğrafımız hangisi ve neden?",
        "Zor bir günde benden beklediğin ilk şey nedir?",
        "Çocukluğundan bana anlatmayı sevdiğin bir anın var mı?",
        "Kolyemize dokunduğunda aklına gelen ilk düşünce ne oluyor?",
        "Bu ay birlikte başarmak istediğin küçük bir hedef nedir?",
        "Bir film karakteri olsak hangisi bizi en iyi anlatırdı?",
    )

    fun promptForDate(date: LocalDate = LocalDate.now(ISTANBUL_ZONE)): DailyPrompt {
        val index = Math.floorMod(date.toEpochDay(), PROMPTS_TR.size.toLong()).toInt()
        val epochMillis = date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        return DailyPrompt(
            questionId = "q_${date.format(QUESTION_ID_DATE_FORMATTER)}",
            dateLabelTr = CoupleDocumentMapper.formatEpochForDisplay(epochMillis),
            textTr = PROMPTS_TR[index],
        )
    }

    fun buildAnswerDocumentId(questionId: String, authorUid: String): String =
        "${questionId.trim()}_${authorUid.trim()}"

    fun isValidQuestionId(questionId: String): Boolean =
        QUESTION_ID_REGEX.matches(questionId.trim())

    fun validateAnswerDraft(questionId: String, answer: String): NecklaceError? {
        if (!isValidQuestionId(questionId)) {
            return NecklaceError.InvalidRequest("Geçersiz soru kimliği.")
        }
        val clean = answer.trim()
        if (clean.isEmpty()) {
            return NecklaceError.InvalidRequest("Lütfen bugünkü soruyu yanıtla.")
        }
        if (clean.length > MAX_ANSWER_LENGTH) {
            return NecklaceError.InvalidRequest("Yanıt en fazla $MAX_ANSWER_LENGTH karakter olabilir.")
        }
        return null
    }

    fun buildCreateAnswerDocument(
        authorUid: String,
        questionId: String,
        answer: String,
        serverTimestamp: Any,
    ): Map<String, Any> = linkedMapOf(
        "authorUid" to authorUid.trim(),
        "questionId" to questionId.trim(),
        "answer" to answer.trim(),
        "createdAt" to serverTimestamp,
    )

    fun mapToDailyAnswer(
        data: Map<String, Any?>,
        id: String,
        timestampMillisExtractor: (Any?) -> Long?,
    ): DailyAnswer? {
        val authorUid = (data["authorUid"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val questionId = (data["questionId"] as? String)?.takeIf { isValidQuestionId(it) } ?: return null
        val answer = (data["answer"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val createdAt = timestampMillisExtractor(data["createdAt"]) ?: return null
        return DailyAnswer(
            id = id,
            authorUid = authorUid,
            questionId = questionId,
            answer = answer,
            createdAtEpochMillis = createdAt,
        )
    }

    fun resolveRevealStage(
        myAnswer: DailyAnswer?,
        partnerAnswer: DailyAnswer?,
    ): DailyRevealStage {
        return when {
            myAnswer == null -> DailyRevealStage.LOCKED_NEED_MY_ANSWER
            partnerAnswer == null -> DailyRevealStage.WAITING_PARTNER
            else -> DailyRevealStage.REVEALED
        }
    }

    fun computePersonalStreakDays(
        myAnswers: List<DailyAnswer>,
        today: LocalDate = LocalDate.now(ISTANBUL_ZONE),
    ): Int {
        if (myAnswers.isEmpty()) return 0
        val answeredDates = myAnswers.mapNotNull { extractDateFromAnswer(it) }.toSet()
        if (answeredDates.isEmpty()) return 0

        var cursor = when {
            today in answeredDates -> today
            today.minusDays(1) in answeredDates -> today.minusDays(1)
            else -> return 0
        }
        var streak = 0
        while (cursor in answeredDates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    private fun extractDateFromAnswer(answer: DailyAnswer): LocalDate? {
        val qid = answer.questionId
        if (qid.startsWith("q_") && qid.length == 10) {
            val parsed = runCatching {
                LocalDate.parse(qid.removePrefix("q_"), QUESTION_ID_DATE_FORMATTER)
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return Instant.ofEpochMilli(answer.createdAtEpochMillis).atZone(ISTANBUL_ZONE).toLocalDate()
    }
}
