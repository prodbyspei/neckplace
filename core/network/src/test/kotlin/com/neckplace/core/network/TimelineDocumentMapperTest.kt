package com.neckplace.core.network

import com.neckplace.core.model.TimelineMemory
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineDocumentMapperTest {
    private val dateOct = Instant.parse("2026-10-12T00:00:00Z").toEpochMilli()
    private val dateSep = Instant.parse("2026-09-14T00:00:00Z").toEpochMilli()

    @Test
    fun validatesTimelineDraftStrictly() {
        assertNull(
            TimelineDocumentMapper.validateTimelineDraft(
                title = "Kapadokya Gün Doğumu",
                description = "Balonları izlerken içtiğimiz kahve unutulmazdı.",
                mediaUrls = listOf("https://cdn.neckplace.app/m1.jpg"),
                songUrl = "https://open.spotify.com/track/12345",
                tags = listOf("Seyahat", "İlkler"),
                memoryDateEpochMillis = dateSep,
            ),
        )
        assertNotNull(
            TimelineDocumentMapper.validateTimelineDraft(
                title = "   ",
                description = "Açıklama",
                mediaUrls = emptyList(),
                songUrl = null,
                tags = emptyList(),
                memoryDateEpochMillis = dateSep,
            ),
        )
        assertNotNull(
            TimelineDocumentMapper.validateTimelineDraft(
                title = "Çok Fotoğraf",
                description = "Açıklama",
                mediaUrls = List(11) { "https://cdn.neckplace.app/$it.jpg" },
                songUrl = null,
                tags = emptyList(),
                memoryDateEpochMillis = dateSep,
            ),
        )
        assertNotNull(
            TimelineDocumentMapper.validateTimelineDraft(
                title = "Güvensiz URL",
                description = "Açıklama",
                mediaUrls = listOf("http://cdn.neckplace.app/x.jpg"),
                songUrl = null,
                tags = emptyList(),
                memoryDateEpochMillis = dateSep,
            ),
        )
        assertNotNull(
            TimelineDocumentMapper.validateTimelineDraft(
                title = "Uzun Etiket",
                description = "Açıklama",
                mediaUrls = emptyList(),
                songUrl = null,
                tags = listOf("a".repeat(33)),
                memoryDateEpochMillis = dateSep,
            ),
        )
    }

    @Test
    fun buildsStrictCreateDocumentOmittingEmptyOptionals() {
        val minimal = TimelineDocumentMapper.buildCreateTimelineDocument(
            authorUid = "uid_me",
            title = "  İlk Yürüyüş  ",
            description = "  Sahilde gün batımı.  ",
            mediaUrls = emptyList(),
            songUrl = "  ",
            tags = emptyList(),
            memoryDateTimestamp = "MEM_TS",
            serverTimestamp = "SERVER_TIME",
        )
        assertEquals(
            setOf("authorUid", "title", "description", "memoryDate", "createdAt"),
            minimal.keys,
        )
        assertFalse(minimal.containsKey("mediaUrls"))
        assertFalse(minimal.containsKey("songUrl"))
        assertFalse(minimal.containsKey("tags"))

        val full = TimelineDocumentMapper.buildCreateTimelineDocument(
            authorUid = "uid_me",
            title = "Kapadokya",
            description = "Harika sabah",
            mediaUrls = listOf("https://cdn.neckplace.app/1.jpg", "http://bad.example.com/2.jpg"),
            songUrl = "https://music.example.com/song/1",
            tags = listOf("#Seyahat", "İlkler"),
            memoryDateTimestamp = "MEM_TS",
            serverTimestamp = "SERVER_TIME",
        )
        assertEquals(listOf("https://cdn.neckplace.app/1.jpg"), full["mediaUrls"])
        assertEquals("https://music.example.com/song/1", full["songUrl"])
        assertEquals(listOf("Seyahat", "İlkler"), full["tags"])
    }

    @Test
    fun parsesTagsStrippingHashAndDeduplicatingTurkishCase() {
        val parsed = TimelineDocumentMapper.parseTags("#Seyahat, seyahat, #İlkler  , #Kahve")
        assertEquals(listOf("Seyahat", "İlkler", "Kahve"), parsed)
    }

    @Test
    fun filtersAndSortsChronologicallyDescending() {
        val older = TimelineMemory(
            id = "m1",
            authorUid = "u1",
            title = "Eski",
            description = "d1",
            tags = listOf("Seyahat", "İlkler"),
            memoryDateEpochMillis = dateSep,
            createdAtEpochMillis = 100L,
        )
        val newerA = TimelineMemory(
            id = "m2",
            authorUid = "u2",
            title = "Yeni A",
            description = "d2",
            tags = listOf("Günlük"),
            memoryDateEpochMillis = dateOct,
            createdAtEpochMillis = 200L,
        )
        val newerB = TimelineMemory(
            id = "m3",
            authorUid = "u1",
            title = "Yeni B",
            description = "d3",
            tags = listOf("Seyahat"),
            memoryDateEpochMillis = dateOct,
            createdAtEpochMillis = 300L,
        )
        val allSorted = TimelineDocumentMapper.filterAndSortMemories(listOf(older, newerA, newerB), null)
        assertEquals(listOf("m3", "m2", "m1"), allSorted.map { it.id })

        val travelOnly = TimelineDocumentMapper.filterAndSortMemories(listOf(older, newerA, newerB), "seyahat")
        assertEquals(listOf("m3", "m1"), travelOnly.map { it.id })
        assertEquals(listOf("Günlük", "İlkler", "Seyahat"), TimelineDocumentMapper.collectAvailableTags(listOf(older, newerA, newerB)))
    }

    @Test
    fun mapsDocumentAndParsesDates() {
        assertTrue(TimelineDocumentMapper.parseMemoryDateToEpochMillis("14.09.2026").isSuccess)
        assertTrue(TimelineDocumentMapper.parseMemoryDateToEpochMillis("2026-09-14").isSuccess)
        assertTrue(TimelineDocumentMapper.parseMemoryDateToEpochMillis("geçersiz").isFailure)

        val mapped = TimelineDocumentMapper.mapToTimelineMemory(
            data = mapOf(
                "authorUid" to "uid_partner",
                "title" to "Sahil Akşamı",
                "description" to "Yıldızları saydık.",
                "tags" to listOf("Günlük"),
                "songUrl" to "https://open.spotify.com/track/abc",
                "memoryDate" to dateSep,
                "createdAt" to dateOct,
            ),
            id = "mem_1",
            timestampMillisExtractor = { it as? Long },
        )
        assertNotNull(mapped)
        assertEquals("mem_1", mapped?.id)
        assertEquals(listOf("Günlük"), mapped?.tags)
        assertEquals("https://open.spotify.com/track/abc", mapped?.songUrl)
    }
}
