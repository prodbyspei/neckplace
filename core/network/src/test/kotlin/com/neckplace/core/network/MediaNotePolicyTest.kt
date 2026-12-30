package com.neckplace.core.network

import com.neckplace.core.model.NoteMediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaNotePolicyTest {
    @Test
    fun strictHttpsUrlMatchesHardenedFirestoreRules() {
        assertEquals(
            "https://cdn.neckplace.app/notes/photo_1.jpg?v=2",
            MediaNotePolicy.sanitizeStrictHttpsUrl("  https://cdn.neckplace.app/notes/photo_1.jpg?v=2  "),
        )
        assertEquals(
            "https://media.example.org:8443/audio/love.m4a",
            MediaNotePolicy.sanitizeStrictHttpsUrl("https://media.example.org:8443/audio/love.m4a"),
        )
        assertNull(MediaNotePolicy.sanitizeStrictHttpsUrl(null))
        assertNull(MediaNotePolicy.sanitizeStrictHttpsUrl("   "))
        assertNull(MediaNotePolicy.sanitizeStrictHttpsUrl("http://cdn.neckplace.app/a.jpg"))
        assertNull(MediaNotePolicy.sanitizeStrictHttpsUrl("https://localhost/a.mp3"))
        assertNull(MediaNotePolicy.sanitizeStrictHttpsUrl("https://example.com?a=1"))
        assertNull(MediaNotePolicy.sanitizeStrictHttpsUrl("https://a..b.com/x.jpg"))
        assertNull(MediaNotePolicy.sanitizeStrictHttpsUrl("https://example.com./x.jpg"))
        assertNull(MediaNotePolicy.sanitizeStrictHttpsUrl("https://cdn.example.com/has space.jpg"))
        assertNull(MediaNotePolicy.sanitizeStrictHttpsUrl("https://example.com/" + "a".repeat(2040)))
    }

    @Test
    fun validateMediaNoteAcceptsValidAndRejectsMismatchedTypes() {
        assertNull(
            MediaNotePolicy.validateMediaNote(
                title = "Gün batımı",
                body = "",
                mediaType = NoteMediaType.PHOTO,
                mediaUrl = "https://cdn.neckplace.app/sunset.jpg",
            ),
        )
        assertNull(
            MediaNotePolicy.validateMediaNote(
                title = "Sesimden",
                body = "Uyumadan önce dinle",
                mediaType = NoteMediaType.AUDIO,
                mediaUrl = "https://cdn.neckplace.app/voice.m4a",
            ),
        )
        assertNotNull(
            MediaNotePolicy.validateMediaNote(
                title = "Fotoğraf",
                body = "Açıklama",
                mediaType = NoteMediaType.PHOTO,
                mediaUrl = "http://insecure.example.com/photo.jpg",
            ),
        )
        assertNotNull(
            MediaNotePolicy.validateMediaNote(
                title = "Metin",
                body = "Merhaba",
                mediaType = NoteMediaType.TEXT,
                mediaUrl = "https://cdn.neckplace.app/not-allowed.jpg",
            ),
        )
    }

    @Test
    fun calculateDownsampleSizeCapsDimensionsWithPowerOfTwo() {
        assertEquals(4, MediaNotePolicy.calculateDownsampleSize(width = 4000, height = 3000))
        assertEquals(2, MediaNotePolicy.calculateDownsampleSize(width = 2560, height = 1000))
        assertEquals(1, MediaNotePolicy.calculateDownsampleSize(width = 1280, height = 720))
        assertEquals(1, MediaNotePolicy.calculateDownsampleSize(width = 0, height = -1))
    }

    @Test
    fun generateDeterministicWaveformIsStableAndBounded() {
        val first = MediaNotePolicy.generateDeterministicWaveform("note_audio_1")
        val second = MediaNotePolicy.generateDeterministicWaveform("note_audio_1")
        val other = MediaNotePolicy.generateDeterministicWaveform("note_audio_2")

        assertEquals(MediaNotePolicy.DEFAULT_WAVEFORM_BARS, first.size)
        assertEquals(first, second)
        assertNotEquals(first, other)
        assertTrue(first.all { it in 0.18f..1.0f })
        assertTrue(MediaNotePolicy.generateDeterministicWaveform("x", barCount = 0).isEmpty())
    }

    @Test
    fun formatDurationMsFormatsMinutesAndSecondsSafely() {
        assertEquals("00:00", MediaNotePolicy.formatDurationMs(-500L))
        assertEquals("00:00", MediaNotePolicy.formatDurationMs(0L))
        assertEquals("00:09", MediaNotePolicy.formatDurationMs(9_900L))
        assertEquals("01:15", MediaNotePolicy.formatDurationMs(75_000L))
        assertEquals("61:01", MediaNotePolicy.formatDurationMs(3_661_000L))
    }
}
