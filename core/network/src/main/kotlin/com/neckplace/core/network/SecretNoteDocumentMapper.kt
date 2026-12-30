package com.neckplace.core.network

import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NoteMediaType
import com.neckplace.core.model.SecretNote

/**
 * Pure Kotlin validation and document mapping for `/couples/{coupleId}/notes/{noteId}`
 * and `/payload/content`. Aligned strictly with hardened `firestore.rules` (ruleset `9f4ee93a`):
 * - `TEXT` payloads MUST omit `mediaUrl` and keep `body` in `1..4000`.
 * - Metadata create MUST omit `openedAt` and `nfcUnlockedAt`.
 * - Partner reveal requires `requireNfcReveal == false || nfcUnlockedAt != null`.
 */
object SecretNoteDocumentMapper {
    const val MAX_TITLE_LENGTH = 120
    const val MAX_BODY_LENGTH = 4000
    const val MAX_OBSERVED_NOTES = 30L
    const val PAYLOAD_DOC_ID = "content"

    fun validateNoteDraft(
        title: String?,
        body: String,
        mediaType: NoteMediaType = NoteMediaType.TEXT,
        mediaUrl: String? = null,
    ): NecklaceError? = MediaNotePolicy.validateMediaNote(
        title = title,
        body = body,
        mediaType = mediaType,
        mediaUrl = mediaUrl,
    )

    fun buildCreateNoteMetadata(
        authorUid: String,
        title: String?,
        mediaType: NoteMediaType,
        requireNfcReveal: Boolean,
        serverTimestamp: Any,
    ): Map<String, Any> {
        val map = linkedMapOf<String, Any>(
            "authorUid" to authorUid.trim(),
            "mediaType" to mediaType.name,
            "requireNfcReveal" to requireNfcReveal,
            "createdAt" to serverTimestamp,
        )
        title?.trim()?.takeIf { it.isNotEmpty() }?.let { map["title"] = it }
        return map
    }

    fun buildCreateNotePayload(
        authorUid: String,
        body: String,
        mediaType: NoteMediaType,
        mediaUrl: String?,
        serverTimestamp: Any,
    ): Map<String, Any> {
        val map = linkedMapOf<String, Any>(
            "authorUid" to authorUid.trim(),
            "body" to body.trim(),
            "createdAt" to serverTimestamp,
        )
        if (mediaType != NoteMediaType.TEXT) {
            MediaNotePolicy.sanitizeStrictHttpsUrl(mediaUrl)?.let { map["mediaUrl"] = it }
        }
        return map
    }

    fun buildMarkOpenedUpdate(serverTimestamp: Any): Map<String, Any> = linkedMapOf(
        "openedAt" to serverTimestamp,
    )

    fun mapToSecretNote(
        metadata: Map<String, Any?>,
        id: String,
        payload: Map<String, Any?>? = null,
        timestampMillisExtractor: (Any?) -> Long?,
    ): SecretNote? {
        val authorUid = (metadata["authorUid"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val mediaRaw = (metadata["mediaType"] as? String)?.uppercase() ?: return null
        val mediaType = NoteMediaType.entries.firstOrNull { it.name == mediaRaw } ?: return null
        val createdAtMillis = timestampMillisExtractor(metadata["createdAt"]) ?: return null
        return SecretNote(
            id = id,
            authorUid = authorUid,
            title = (metadata["title"] as? String)?.takeIf { it.isNotBlank() },
            mediaType = mediaType,
            requireNfcReveal = metadata["requireNfcReveal"] as? Boolean ?: true,
            body = payload?.get("body") as? String,
            mediaUrl = payload?.get("mediaUrl") as? String,
            nfcUnlockedAtEpochMillis = timestampMillisExtractor(metadata["nfcUnlockedAt"]),
            createdAtEpochMillis = createdAtMillis,
            openedAtEpochMillis = timestampMillisExtractor(metadata["openedAt"]),
        )
    }

    fun isLockedForPartner(note: SecretNote, currentUid: String): Boolean {
        if (note.authorUid == currentUid) return false
        return note.requireNfcReveal && note.nfcUnlockedAtEpochMillis == null
    }

    fun canMarkOpened(note: SecretNote, currentUid: String): Boolean {
        if (note.authorUid == currentUid) return false
        if (note.openedAtEpochMillis != null) return false
        return !isLockedForPartner(note, currentUid)
    }
}
