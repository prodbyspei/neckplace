package com.neckplace.core.network

import com.neckplace.core.model.WishCategory
import com.neckplace.core.model.WishItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WishDocumentMapperTest {
    @Test
    fun validatesWishDraftTitleAndNotesStrictly() {
        assertNull(WishDocumentMapper.validateWishDraft("Kuzey Işıkları", "Kış tatilinde"))
        assertNotNull(WishDocumentMapper.validateWishDraft("   ", "Not"))
        assertNotNull(WishDocumentMapper.validateWishDraft("a".repeat(151), null))
        assertNotNull(WishDocumentMapper.validateWishDraft("Başlık", "a".repeat(1001)))
    }

    @Test
    fun buildsStrictCreateAndToggleCompletedPayloads() {
        val minimal = WishDocumentMapper.buildCreateWishDocument(
            addedByUid = "uid_me",
            title = "  Roma Hafta Sonu  ",
            notes = "   ",
            category = WishCategory.TRAVEL,
            serverTimestamp = "SERVER_TIME",
        )
        assertEquals(
            setOf("addedByUid", "title", "category", "completed", "createdAt", "updatedAt"),
            minimal.keys,
        )
        assertFalse(minimal.containsKey("notes"))
        assertEquals(false, minimal["completed"])

        val toggle = WishDocumentMapper.buildToggleCompletedUpdate(
            completed = true,
            serverTimestamp = "SERVER_TIME",
        )
        assertEquals(setOf("completed", "updatedAt"), toggle.keys)
        assertEquals(true, toggle["completed"])
    }

    @Test
    fun mapsWishDocumentWithAllFieldsAndDefaults() {
        val mapped = WishDocumentMapper.mapToWishItem(
            data = mapOf(
                "addedByUid" to "uid_partner",
                "title" to "Birlikte seramik atölyesi",
                "notes" to "Hafta sonu rezervasyon yapalım",
                "category" to "ACTIVITY",
                "completed" to false,
                "createdAt" to 1000L,
                "updatedAt" to 2000L,
            ),
            id = "w1",
            timestampMillisExtractor = { it as? Long },
        )
        assertNotNull(mapped)
        assertEquals(WishCategory.ACTIVITY, mapped?.category)
        assertEquals("Hafta sonu rezervasyon yapalım", mapped?.notes)
        assertNull(
            WishDocumentMapper.mapToWishItem(
                data = mapOf("title" to "Eksik"),
                id = "bad",
                timestampMillisExtractor = { it as? Long },
            ),
        )
    }

    @Test
    fun filtersByCategoryAndSortsIncompleteFirst() {
        val doneTravel = WishItem("w1", "u1", "Kapadokya", null, WishCategory.TRAVEL, true, 100L, 500L)
        val openMovie = WishItem("w2", "u2", "Film Gecesi", null, WishCategory.MOVIE, false, 200L, 200L)
        val openTravel = WishItem("w3", "u1", "Kuzey Işıkları", null, WishCategory.TRAVEL, false, 300L, 300L)

        val all = WishDocumentMapper.filterAndSortWishes(listOf(doneTravel, openMovie, openTravel), null)
        assertEquals(listOf("w3", "w2", "w1"), all.map { it.id })

        val travelOnly = WishDocumentMapper.filterAndSortWishes(listOf(doneTravel, openMovie, openTravel), WishCategory.TRAVEL)
        assertEquals(listOf("w3", "w1"), travelOnly.map { it.id })
    }

    @Test
    fun computesCompletionSummaryAndTurkishLabels() {
        val items = listOf(
            WishItem("w1", "u1", "A", null, WishCategory.TRAVEL, true, 1L, 1L),
            WishItem("w2", "u1", "B", null, WishCategory.GIFT, false, 2L, 2L),
            WishItem("w3", "u2", "C", null, WishCategory.OTHER, true, 3L, 3L),
        )
        assertEquals(2 to 3, WishDocumentMapper.completionSummary(items))
        assertTrue(WishCategory.entries.map { WishDocumentMapper.categoryLabelTr(it) }.distinct().size == 5)
    }
}
