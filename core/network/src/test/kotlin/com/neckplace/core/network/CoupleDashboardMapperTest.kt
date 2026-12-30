package com.neckplace.core.network

import com.neckplace.core.model.Couple
import com.neckplace.core.model.CoupleStatus
import com.neckplace.core.model.Mood
import com.neckplace.core.model.SharedTheme
import com.neckplace.core.model.UserProfile
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoupleDashboardMapperTest {
    @Test
    fun resolvesPartnerUidExcludingCurrentUser() {
        val couple = Couple(
            coupleId = "cpl_1",
            memberIds = listOf("uid_me", "uid_partner"),
            status = CoupleStatus.ACTIVE,
        )
        assertEquals("uid_partner", CoupleDashboardMapper.resolvePartnerUid(couple, "uid_me"))
        assertEquals("uid_me", CoupleDashboardMapper.resolvePartnerUid(couple, "uid_partner"))
        assertNull(CoupleDashboardMapper.resolvePartnerUid(null, "uid_me"))
    }

    @Test
    fun formatsRelativeTurkishTimeAccurately() {
        val now = 10L * 86_400_000L
        assertEquals("Henüz yok", CoupleDashboardMapper.formatRelativeTimeTr(null, now))
        assertEquals("Az önce", CoupleDashboardMapper.formatRelativeTimeTr(now - 20_000L, now))
        assertEquals("5 dk önce", CoupleDashboardMapper.formatRelativeTimeTr(now - 5 * 60_000L, now))
        assertEquals("3 sa önce", CoupleDashboardMapper.formatRelativeTimeTr(now - 3 * 3_600_000L, now))
        assertEquals("Dün", CoupleDashboardMapper.formatRelativeTimeTr(now - 26 * 3_600_000L, now))
        assertEquals("4 gün önce", CoupleDashboardMapper.formatRelativeTimeTr(now - 4 * 86_400_000L, now))
    }

    @Test
    fun extractsTurkishSafeInitials() {
        assertEquals("NP", CoupleDashboardMapper.extractInitials("   "))
        assertEquals("EL", CoupleDashboardMapper.extractInitials("Elif"))
        assertEquals("İA", CoupleDashboardMapper.extractInitials("irem ak"))
    }

    @Test
    fun buildsRealPairedDashboardStateWithoutSampleFlags() {
        val anniv = LocalDate.of(2026, 12, 20).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val now = LocalDate.of(2026, 12, 30).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val couple = Couple(
            coupleId = "cpl_live",
            memberIds = listOf("uid_me", "uid_ece"),
            status = CoupleStatus.ACTIVE,
            sharedTheme = SharedTheme.ROSE_QUARTZ,
            streakCount = 9,
            totalScanCount = 24,
        )
        val partner = UserProfile(
            uid = "uid_ece",
            displayName = "Ece Kaya",
            mood = Mood.MISSING_YOU,
            coupleId = "cpl_live",
        )
        val state = CoupleDashboardMapper.buildDashboardState(
            couple = couple,
            partnerProfile = partner,
            dates = RelationshipDates(anniversaryDateEpochMillis = anniv),
            totalNecklaceScans = 12,
            lastPulseEpochMillis = now - 120_000L,
            nowMillis = now,
        )
        assertTrue(state.isPaired)
        assertTrue(state.isCoupleActive)
        assertFalse(state.isUsingSampleData)
        assertEquals("10 Gün", state.daysTogetherLabel)
        assertEquals("Yıldönümü: 20 Ara 2026", state.daysTogetherSubtitle)
        assertEquals("Seri: 9", state.streakLabel)
        assertEquals(24, state.totalScanCount)
        assertEquals("2 dk önce", state.lastTouchLabel)
        assertEquals("Ece Kaya", state.partnerDisplayName)
        assertEquals("EK", state.partnerInitials)
        assertEquals("Özledim", state.partnerMoodLabel)
        assertEquals("Ortak tema: Rose Kuvars", state.partnerStatusLabel)
        assertEquals("Not Bırak", state.quickNoteLabel)
    }

    @Test
    fun buildsUnpairedFallbackWithExplicitSampleFlag() {
        val state = CoupleDashboardMapper.buildDashboardState(
            couple = null,
            partnerProfile = null,
            dates = RelationshipDates(),
            totalNecklaceScans = 0,
            lastPulseEpochMillis = null,
            nowMillis = 10_000_000L,
        )
        assertFalse(state.isPaired)
        assertTrue(state.isUsingSampleData)
        assertEquals("342 Gün", state.daysTogetherLabel)
        assertEquals("Henüz yok", state.lastTouchLabel)
        assertEquals("Seri: 0", state.streakLabel)
        assertNull(state.partnerDisplayName)
    }
}
