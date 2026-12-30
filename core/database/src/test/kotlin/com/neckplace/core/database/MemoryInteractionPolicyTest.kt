package com.neckplace.core.database

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryInteractionPolicyTest {
    @Test
    fun validatesCommentsRejectingBlankAndTooLong() {
        assertNull(MemoryInteractionPolicy.validateComment("Çok güzel bir gündü!"))
        assertNotNull(MemoryInteractionPolicy.validateComment("   "))
        assertNotNull(MemoryInteractionPolicy.validateComment("a".repeat(501)))
    }

    @Test
    fun encodesAndDecodesStringListsWithEscapesSafely() {
        val original = listOf(
            "Seyahat",
            "İlkler, \"Özel\"",
            "Satır1\nSatır2\\Son",
        )
        val encoded = MemoryInteractionPolicy.encodeStringList(original)
        assertEquals(original, MemoryInteractionPolicy.decodeStringList(encoded))
        assertEquals(emptyList<String>(), MemoryInteractionPolicy.decodeStringList(null))
        assertEquals(emptyList<String>(), MemoryInteractionPolicy.decodeStringList("bozuk"))
        assertEquals(emptyList<String>(), MemoryInteractionPolicy.decodeStringList("[\"açık"))
    }

    @Test
    fun acceptsOnlyStrictHttpsSongLinks() {
        assertTrue(MemoryInteractionPolicy.isSafeHttpsLink("https://open.spotify.com/track/12345"))
        assertFalse(MemoryInteractionPolicy.isSafeHttpsLink("http://open.spotify.com/track/12345"))
        assertFalse(MemoryInteractionPolicy.isSafeHttpsLink("https://localhost/song.mp3"))
        assertFalse(MemoryInteractionPolicy.isSafeHttpsLink("javascript:alert(1)"))
        assertFalse(MemoryInteractionPolicy.isSafeHttpsLink("   "))
    }

    @Test
    fun reactionLabelsAreTurkishAndUnique() {
        val labels = MemoryReaction.entries.map { it.labelTr }
        assertEquals(labels.size, labels.distinct().size)
        assertTrue(labels.all { it.isNotBlank() })
    }

    @Test
    fun togglesReactionSetDeterministically() {
        val added = MemoryInteractionPolicy.toggleReaction(emptySet(), MemoryReaction.HEART)
        assertEquals(setOf(MemoryReaction.HEART), added)
        val addedTwo = MemoryInteractionPolicy.toggleReaction(added, MemoryReaction.FOREVER)
        assertEquals(setOf(MemoryReaction.HEART, MemoryReaction.FOREVER), addedTwo)
        val removed = MemoryInteractionPolicy.toggleReaction(addedTwo, MemoryReaction.HEART)
        assertEquals(setOf(MemoryReaction.FOREVER), removed)
    }
}
