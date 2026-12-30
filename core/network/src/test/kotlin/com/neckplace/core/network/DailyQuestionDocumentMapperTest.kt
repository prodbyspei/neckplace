package com.neckplace.core.network

import com.neckplace.core.model.DailyAnswer
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyQuestionDocumentMapperTest {
    @Test
    fun promptForDateIsDeterministicAndMatchesRulesRegex() {
        val today = LocalDate.of(2026, 12, 30)
        val first = DailyQuestionDocumentMapper.promptForDate(today)
        val same = DailyQuestionDocumentMapper.promptForDate(today)
        val tomorrow = DailyQuestionDocumentMapper.promptForDate(today.plusDays(1))

        assertEquals(first, same)
        assertNotEquals(first.questionId, tomorrow.questionId)
        assertTrue(DailyQuestionDocumentMapper.isValidQuestionId(first.questionId))
        assertEquals("q_20261230", first.questionId)
        assertTrue(first.textTr.isNotBlank())
    }

    @Test
    fun buildsDeterministicDocIdAndStrictAnswerPayload() {
        assertEquals(
            "q_20261230_uid_me",
            DailyQuestionDocumentMapper.buildAnswerDocumentId("q_20261230", "uid_me"),
        )
        assertNull(DailyQuestionDocumentMapper.validateAnswerDraft("q_20261230", "Gülüşün!"))
        assertNotNull(DailyQuestionDocumentMapper.validateAnswerDraft("q_20261230", "   "))
        assertNotNull(DailyQuestionDocumentMapper.validateAnswerDraft("bad id!", "Yanıt"))
        assertNotNull(DailyQuestionDocumentMapper.validateAnswerDraft("q_20261230", "a".repeat(2001)))

        val doc = DailyQuestionDocumentMapper.buildCreateAnswerDocument(
            authorUid = "uid_me",
            questionId = "q_20261230",
            answer = "  Seninle içtiğim kahve  ",
            serverTimestamp = "SERVER_TIME",
        )
        assertEquals(setOf("authorUid", "questionId", "answer", "createdAt"), doc.keys)
        assertEquals("Seninle içtiğim kahve", doc["answer"])
    }

    @Test
    fun computesStreakDaysIncludingTodayAndYesterdayGrace() {
        val today = LocalDate.of(2026, 12, 30)
        val aToday = DailyAnswer("1", "u", "q_20261230", "a", 300L)
        val aYesterday = DailyAnswer("2", "u", "q_20261229", "b", 200L)
        val aTwoDaysAgo = DailyAnswer("3", "u", "q_20261228", "c", 100L)
        val aGap = DailyAnswer("4", "u", "q_20261226", "d", 50L)

        assertEquals(3, DailyQuestionDocumentMapper.computePersonalStreakDays(listOf(aToday, aYesterday, aTwoDaysAgo, aGap), today))
        assertEquals(2, DailyQuestionDocumentMapper.computePersonalStreakDays(listOf(aYesterday, aTwoDaysAgo, aGap), today))
        assertEquals(0, DailyQuestionDocumentMapper.computePersonalStreakDays(listOf(aGap), today))
        assertEquals(0, DailyQuestionDocumentMapper.computePersonalStreakDays(emptyList(), today))
    }

    @Test
    fun resolvesBlindRevealStagesAccurately() {
        val mine = DailyAnswer("q_20261230_me", "me", "q_20261230", "Benim", 1L)
        val partner = DailyAnswer("q_20261230_p", "p", "q_20261230", "Partner", 2L)

        assertEquals(DailyRevealStage.LOCKED_NEED_MY_ANSWER, DailyQuestionDocumentMapper.resolveRevealStage(null, partner))
        assertEquals(DailyRevealStage.WAITING_PARTNER, DailyQuestionDocumentMapper.resolveRevealStage(mine, null))
        assertEquals(DailyRevealStage.REVEALED, DailyQuestionDocumentMapper.resolveRevealStage(mine, partner))
    }

    @Test
    fun mapsDailyAnswerDocumentSafely() {
        val mapped = DailyQuestionDocumentMapper.mapToDailyAnswer(
            data = mapOf(
                "authorUid" to "uid_partner",
                "questionId" to "q_20261230",
                "answer" to "Gülüşün bana hep iyi geliyor.",
                "createdAt" to 1_700_000_000_000L,
            ),
            id = "q_20261230_uid_partner",
            timestampMillisExtractor = { it as? Long },
        )
        assertNotNull(mapped)
        assertEquals("q_20261230_uid_partner", mapped?.id)
        assertEquals("Gülüşün bana hep iyi geliyor.", mapped?.answer)
    }
}
