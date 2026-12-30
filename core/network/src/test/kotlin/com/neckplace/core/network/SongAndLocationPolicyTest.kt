package com.neckplace.core.network

import com.neckplace.core.model.TimelineMemory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SongAndLocationPolicyTest {
    @Test
    fun detectsKnownMusicProvidersWithoutSpoofingHost() {
        assertEquals(MusicProvider.SPOTIFY, SongAndLocationPolicy.detectMusicProvider("https://open.spotify.com/track/abc123"))
        assertEquals(MusicProvider.YOUTUBE_MUSIC, SongAndLocationPolicy.detectMusicProvider("https://music.youtube.com/watch?v=xyz"))
        assertEquals(MusicProvider.YOUTUBE, SongAndLocationPolicy.detectMusicProvider("https://youtu.be/abcDEF"))
        assertEquals(MusicProvider.APPLE_MUSIC, SongAndLocationPolicy.detectMusicProvider("https://music.apple.com/tr/album/1"))
        assertEquals(MusicProvider.DEEZER, SongAndLocationPolicy.detectMusicProvider("https://www.deezer.com/track/42"))
        assertEquals(MusicProvider.SOUNDCLOUD, SongAndLocationPolicy.detectMusicProvider("https://soundcloud.com/artist/song"))
        assertEquals(MusicProvider.OTHER, SongAndLocationPolicy.detectMusicProvider("https://evil.example.com/open.spotify.com/track/1"))
    }

    @Test
    fun validatesSongOfDayRejectingInsecureUrlAndBlankTitle() {
        assertNull(SongAndLocationPolicy.validateSongOfDay("https://open.spotify.com/track/123", "Bana Ellerini Ver", "Özdemir Erdoğan"))
        assertNotNull(SongAndLocationPolicy.validateSongOfDay("http://open.spotify.com/track/123", "Şarkı", null))
        assertNotNull(SongAndLocationPolicy.validateSongOfDay("https://open.spotify.com/track/123", "   ", null))
        assertNotNull(SongAndLocationPolicy.validateSongOfDay("https://open.spotify.com/track/123", "a".repeat(101), null))
    }

    @Test
    fun validatesOptionalLocationPinWithTurkishDecimalsAndBounds() {
        assertNull(SongAndLocationPolicy.validateLocationPin("  ", "", "").getOrThrow())

        val labelOnly = SongAndLocationPolicy.validateLocationPin("Kapadokya, Göreme", "", "").getOrThrow()
        assertEquals("Kapadokya, Göreme", labelOnly?.label)
        assertNull(labelOnly?.latitude)

        val coords = SongAndLocationPolicy.validateLocationPin("Göreme", "38,6431", "34,8289").getOrThrow()
        assertEquals(38.6431, coords?.latitude ?: 0.0, 0.0001)
        assertEquals(34.8289, coords?.longitude ?: 0.0, 0.0001)

        assertTrue(SongAndLocationPolicy.validateLocationPin("Göreme", "38.64", "").isFailure)
        assertTrue(SongAndLocationPolicy.validateLocationPin("Uzay", "120.0", "30.0").isFailure)
    }

    @Test
    fun buildsSafeGoogleMapsSearchUrl() {
        val coordUrl = SongAndLocationPolicy.buildExternalMapsUrl(OptionalLocationPin("Göreme", 38.6431, 34.8289))
        assertEquals("https://www.google.com/maps/search/?api=1&query=38.643100%2C34.828900", coordUrl)

        val labelUrl = SongAndLocationPolicy.buildExternalMapsUrl(OptionalLocationPin("Galata Kulesi"))
        assertTrue(labelUrl.startsWith("https://www.google.com/maps/search/?api=1&query="))
        assertTrue(labelUrl.contains("Galata+Kulesi"))
    }

    @Test
    fun resolvesActiveSongFromPinOrLatestTimelineMemory() {
        val memory = TimelineMemory(
            id = "m1",
            authorUid = "uid_partner",
            title = "Sahilde Gün Batımı",
            description = "Çok güzeldi",
            songUrl = "https://open.spotify.com/track/999",
            memoryDateEpochMillis = 100L,
            createdAtEpochMillis = 200L,
        )
        val fallback = SongAndLocationPolicy.resolveActiveSongOfDay(
            pinnedSong = null,
            memories = listOf(memory),
            currentUid = "uid_me",
            partnerDisplayName = "Ece",
        )
        assertEquals("Sahilde Gün Batımı", fallback?.title)
        assertEquals("Ece", fallback?.addedByName)
        assertEquals(MusicProvider.SPOTIFY, fallback?.provider)

        val pinned = SongOfDay("https://music.apple.com/tr/song/1", "Aşk", "Sanatçı", MusicProvider.APPLE_MUSIC, "Sen", 300L)
        assertEquals(pinned, SongAndLocationPolicy.resolveActiveSongOfDay(pinned, listOf(memory), "uid_me", "Ece"))
    }
}
