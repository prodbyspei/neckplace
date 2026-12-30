package com.neckplace.core.network

import com.neckplace.core.model.Mood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoodSyncMapperTest {
    @Test
    fun moodUpdateContainsRequiredServerTimestampKeys() {
        val payload = MoodSyncMapper.buildMoodUpdate(Mood.LOVE, "SERVER_TIME")
        assertEquals(setOf("mood", "moodUpdatedAt", "updatedAt"), payload.keys)
        assertEquals("LOVE", payload["mood"])
        assertEquals("SERVER_TIME", payload["moodUpdatedAt"])
        assertEquals("SERVER_TIME", payload["updatedAt"])
    }

    @Test
    fun selectableMoodsCoverSixActiveStates() {
        assertEquals(
            listOf(Mood.HAPPY, Mood.MISSING_YOU, Mood.LOVE, Mood.HUG, Mood.TIRED, Mood.BUSY),
            MoodSyncMapper.SELECTABLE_MOODS,
        )
        MoodSyncMapper.SELECTABLE_MOODS.forEach { mood ->
            assertTrue(MoodSyncMapper.shortLabelTr(mood).isNotBlank())
            assertTrue(MoodSyncMapper.descriptionTr(mood).isNotBlank())
        }
    }

    @Test
    fun formatsBadgeLabelWithOptionalRelativeTimestamp() {
        val now = 10L * 86_400_000L
        assertEquals("Özledim", MoodSyncMapper.formatMoodBadgeLabelTr(Mood.MISSING_YOU, null, now))
        assertEquals(
            "Özledim · 5 dk önce",
            MoodSyncMapper.formatMoodBadgeLabelTr(Mood.MISSING_YOU, now - 5 * 60_000L, now),
        )
    }

    @Test
    fun detectsFreshMoodWithinTwoHours() {
        val now = 10L * 86_400_000L
        assertTrue(MoodSyncMapper.isFreshMood(now - 30 * 60_000L, now))
        assertFalse(MoodSyncMapper.isFreshMood(now - 3 * 3_600_000L, now))
        assertFalse(MoodSyncMapper.isFreshMood(null, now))
    }
}
