package com.neckplace.core.network

import com.neckplace.core.model.NoteMediaType
import com.neckplace.core.model.SecretNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecretNoteDocumentMapperTest {
    @Test
    fun validatesTextAndMediaNoteDraftsStrictly() {
        assertNull(SecretNoteDocumentMapper.validateNoteDraft("Başlık", "Seni seviyorum"))
        assertNotNull(SecretNoteDocumentMapper.validateNoteDraft("a".repeat(121), "Mesaj"))
        assertNotNull(SecretNoteDocumentMapper.validateNoteDraft("Başlık", "   "))
        assertNotNull(
            SecretNoteDocumentMapper.validateNoteDraft(
                title = "Başlık",
                body = "Metin",
                mediaType = NoteMediaType.TEXT,
                mediaUrl = "https://example.com/a.jpg",
            ),
        )
        assertNull(
            SecretNoteDocumentMapper.validateNoteDraft(
                title = "Fotoğraf",
                body = "",
                mediaType = NoteMediaType.PHOTO,
                mediaUrl = "https://neckplace.app/media/p1.jpg",
            ),
        )
    }

    @Test
    fun buildsMetadataAndPayloadStrictlyAlignedWithHardenedRules() {
        val meta = SecretNoteDocumentMapper.buildCreateNoteMetadata(
            authorUid = "uid_me",
            title = "   ",
            mediaType = NoteMediaType.TEXT,
            requireNfcReveal = true,
            serverTimestamp = "SERVER_TIME",
        )
        assertEquals(setOf("authorUid", "mediaType", "requireNfcReveal", "createdAt"), meta.keys)
        assertFalse(meta.containsKey("openedAt"))
        assertFalse(meta.containsKey("nfcUnlockedAt"))

        val payload = SecretNoteDocumentMapper.buildCreateNotePayload(
            authorUid = "uid_me",
            body = "  Sürpriz!  ",
            mediaType = NoteMediaType.TEXT,
            mediaUrl = "https://should-be-dropped.example.com/x.jpg",
            serverTimestamp = "SERVER_TIME",
        )
        assertEquals(setOf("authorUid", "body", "createdAt"), payload.keys)
        assertEquals("Sürpriz!", payload["body"])
        assertFalse(payload.containsKey("mediaUrl"))

        val opened = SecretNoteDocumentMapper.buildMarkOpenedUpdate("SERVER_TIME")
        assertEquals(setOf("openedAt"), opened.keys)
    }

    @Test
    fun evaluatesNfcLockAndMarkOpenedStateAccurately() {
        val locked = SecretNote(
            id = "n1",
            authorUid = "uid_partner",
            title = "Gizli",
            mediaType = NoteMediaType.TEXT,
            requireNfcReveal = true,
            createdAtEpochMillis = 100L,
        )
        assertTrue(SecretNoteDocumentMapper.isLockedForPartner(locked, "uid_me"))
        assertFalse(SecretNoteDocumentMapper.canMarkOpened(locked, "uid_me"))
        assertFalse(SecretNoteDocumentMapper.isLockedForPartner(locked, "uid_partner"))

        val unlocked = locked.copy(nfcUnlockedAtEpochMillis = 200L)
        assertFalse(SecretNoteDocumentMapper.isLockedForPartner(unlocked, "uid_me"))
        assertTrue(SecretNoteDocumentMapper.canMarkOpened(unlocked, "uid_me"))

        val opened = unlocked.copy(openedAtEpochMillis = 300L)
        assertFalse(SecretNoteDocumentMapper.canMarkOpened(opened, "uid_me"))
    }

    @Test
    fun mapsNoteMetadataAndOptionalPayload() {
        val note = SecretNoteDocumentMapper.mapToSecretNote(
            metadata = mapOf(
                "authorUid" to "uid_partner",
                "title" to "Kalpten Not",
                "mediaType" to "TEXT",
                "requireNfcReveal" to true,
                "createdAt" to 1_700_000_000_000L,
                "nfcUnlockedAt" to 1_700_000_005_000L,
            ),
            id = "note_42",
            payload = mapOf("body" to "Merhaba aşkım"),
            timestampMillisExtractor = { it as? Long },
        )
        assertNotNull(note)
        assertEquals("note_42", note?.id)
        assertEquals("Kalpten Not", note?.title)
        assertEquals("Merhaba aşkım", note?.body)
        assertEquals(1_700_000_005_000L, note?.nfcUnlockedAtEpochMillis)
    }
}
