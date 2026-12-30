package com.neckplace.core.network

import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.TimelineMemory
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pure Kotlin validation, tag filtering, sorting, and document mapping for
 * `/couples/{coupleId}/timeline/{itemId}`. Aligned strictly with hardened
 * `firestore.rules` (`ruleset 9f4ee93a`):
 * - Required: `authorUid`, `title` (1..120), `description` (1..4000), `memoryDate`, `createdAt`.
 * - Optional: `mediaUrls` (<= 10 strict https URLs), `songUrl` (strict https URL), `tags` (<= 10, 1..32 chars).
 */
object TimelineDocumentMapper {
    const val ALL_TAG_FILTER = "Tümü"
    const val MAX_TITLE_LENGTH = 120
    const val MAX_DESCRIPTION_LENGTH = 4000
    const val MAX_MEDIA_URLS = 10
    const val MAX_TAGS = 10
    const val MAX_TAG_LENGTH = 32
    const val MAX_OBSERVED_ITEMS = 50L

    val PRESET_TAGS = listOf("Seyahat", "Yıldönümü", "İlkler", "Günlük", "Kutlama", "Fotoğraf")

    private val TR_LOCALE = Locale.forLanguageTag("tr-TR")
    private val INPUT_TR_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy")
    private val INPUT_ISO_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun parseMemoryDateToEpochMillis(raw: String): Result<Long> {
        val clean = raw.trim()
        if (clean.isEmpty()) {
            return Result.failure(IllegalArgumentException("Lütfen anının tarihini gir (ör. 14.09.2026)."))
        }
        val parsed = runCatching {
            when {
                clean.contains('.') -> LocalDate.parse(clean, INPUT_TR_FORMATTER)
                clean.contains('-') -> LocalDate.parse(clean, INPUT_ISO_FORMATTER)
                else -> throw IllegalArgumentException("Biçim GG.AA.YYYY olmalı.")
            }
        }.getOrElse {
            return Result.failure(IllegalArgumentException("Geçerli bir tarih gir (ör. 14.09.2026)."))
        }
        return Result.success(parsed.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
    }

    fun formatDateForInput(epochMillis: Long): String =
        Instant.ofEpochMilli(epochMillis).atZone(ZoneOffset.UTC).toLocalDate().format(INPUT_TR_FORMATTER)

    fun formatMemoryDateTr(epochMillis: Long): String =
        CoupleDocumentMapper.formatEpochForDisplay(epochMillis)

    fun parseTags(raw: String): List<String> {
        val seen = mutableSetOf<String>()
        val result = mutableListOf<String>()
        raw.split(Regex("[,\\n]+|\\s+")).forEach { token ->
            val cleaned = token.trim().trimStart('#').trim()
            if (cleaned.isNotEmpty() && cleaned.length <= MAX_TAG_LENGTH) {
                val key = cleaned.lowercase(TR_LOCALE)
                if (seen.add(key)) {
                    result.add(cleaned)
                }
            }
        }
        return result.take(MAX_TAGS)
    }

    fun parseMediaUrls(raw: String): List<String> = raw
        .split(Regex("[\\n,\\s]+"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    fun validateTimelineDraft(
        title: String,
        description: String,
        mediaUrls: List<String>,
        songUrl: String?,
        tags: List<String>,
        memoryDateEpochMillis: Long?,
    ): NecklaceError? {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return NecklaceError.InvalidRequest("Lütfen anı için bir başlık yaz.")
        }
        if (cleanTitle.length > MAX_TITLE_LENGTH) {
            return NecklaceError.InvalidRequest("Başlık en fazla $MAX_TITLE_LENGTH karakter olabilir.")
        }
        val cleanDesc = description.trim()
        if (cleanDesc.isEmpty()) {
            return NecklaceError.InvalidRequest("Lütfen anının hikâyesini veya kısa bir not yaz.")
        }
        if (cleanDesc.length > MAX_DESCRIPTION_LENGTH) {
            return NecklaceError.InvalidRequest("Açıklama en fazla $MAX_DESCRIPTION_LENGTH karakter olabilir.")
        }
        if (memoryDateEpochMillis == null) {
            return NecklaceError.InvalidRequest("Lütfen geçerli bir anı tarihi seç.")
        }
        if (mediaUrls.size > MAX_MEDIA_URLS) {
            return NecklaceError.InvalidRequest("Bir anıya en fazla $MAX_MEDIA_URLS fotoğraf bağlantısı eklenebilir.")
        }
        mediaUrls.forEach { url ->
            if (MediaNotePolicy.sanitizeStrictHttpsUrl(url) == null) {
                return NecklaceError.InvalidRequest(
                    "Fotoğraf bağlantıları geçerli https:// adresleri olmalı (localhost ve boşluk içeremez).",
                )
            }
        }
        if (!songUrl.isNullOrBlank() && MediaNotePolicy.sanitizeStrictHttpsUrl(songUrl) == null) {
            return NecklaceError.InvalidRequest(
                "Şarkı bağlantısı geçerli bir https:// adresi olmalı.",
            )
        }
        if (tags.size > MAX_TAGS) {
            return NecklaceError.InvalidRequest("Bir anıya en fazla $MAX_TAGS etiket eklenebilir.")
        }
        tags.forEach { tag ->
            val cleanTag = tag.trim()
            if (cleanTag.isEmpty() || cleanTag.length > MAX_TAG_LENGTH) {
                return NecklaceError.InvalidRequest("Her etiket 1 ile $MAX_TAG_LENGTH karakter arasında olmalı.")
            }
        }
        return null
    }

    fun buildCreateTimelineDocument(
        authorUid: String,
        title: String,
        description: String,
        mediaUrls: List<String>,
        songUrl: String?,
        tags: List<String>,
        memoryDateTimestamp: Any,
        serverTimestamp: Any,
    ): Map<String, Any> {
        val map = linkedMapOf<String, Any>(
            "authorUid" to authorUid.trim(),
            "title" to title.trim(),
            "description" to description.trim(),
            "memoryDate" to memoryDateTimestamp,
            "createdAt" to serverTimestamp,
        )
        val cleanMedia = mediaUrls.mapNotNull { MediaNotePolicy.sanitizeStrictHttpsUrl(it) }.take(MAX_MEDIA_URLS)
        if (cleanMedia.isNotEmpty()) {
            map["mediaUrls"] = cleanMedia
        }
        MediaNotePolicy.sanitizeStrictHttpsUrl(songUrl)?.let { map["songUrl"] = it }
        val cleanTags = tags.map { it.trim().trimStart('#').trim() }
            .filter { it.isNotEmpty() && it.length <= MAX_TAG_LENGTH }
            .take(MAX_TAGS)
        if (cleanTags.isNotEmpty()) {
            map["tags"] = cleanTags
        }
        return map
    }

    @Suppress("UNCHECKED_CAST")
    fun mapToTimelineMemory(
        data: Map<String, Any?>,
        id: String,
        timestampMillisExtractor: (Any?) -> Long?,
    ): TimelineMemory? {
        val authorUid = (data["authorUid"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val title = (data["title"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val description = (data["description"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val memoryDate = timestampMillisExtractor(data["memoryDate"]) ?: return null
        val createdAt = timestampMillisExtractor(data["createdAt"]) ?: return null
        val mediaUrls = (data["mediaUrls"] as? List<Any?>)
            ?.mapNotNull { it as? String }
            .orEmpty()
        val tags = (data["tags"] as? List<Any?>)
            ?.mapNotNull { it as? String }
            .orEmpty()
        return TimelineMemory(
            id = id,
            authorUid = authorUid,
            title = title,
            description = description,
            mediaUrls = mediaUrls,
            songUrl = (data["songUrl"] as? String)?.takeIf { it.isNotBlank() },
            tags = tags,
            memoryDateEpochMillis = memoryDate,
            createdAtEpochMillis = createdAt,
        )
    }

    fun collectAvailableTags(items: List<TimelineMemory>): List<String> {
        val seen = mutableMapOf<String, String>()
        items.forEach { item ->
            item.tags.forEach { raw ->
                val clean = raw.trim().trimStart('#').trim()
                if (clean.isNotEmpty()) {
                    seen.putIfAbsent(clean.lowercase(TR_LOCALE), clean)
                }
            }
        }
        return seen.values.sortedBy { it.lowercase(TR_LOCALE) }
    }

    fun filterAndSortMemories(
        items: List<TimelineMemory>,
        selectedTag: String?,
    ): List<TimelineMemory> {
        val activeFilter = selectedTag?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals(ALL_TAG_FILTER, ignoreCase = true)
        }?.lowercase(TR_LOCALE)
        val filtered = if (activeFilter == null) {
            items
        } else {
            items.filter { memory ->
                memory.tags.any { it.trim().trimStart('#').lowercase(TR_LOCALE) == activeFilter }
            }
        }
        return filtered.sortedWith(
            compareByDescending<TimelineMemory> { it.memoryDateEpochMillis }
                .thenByDescending { it.createdAtEpochMillis },
        )
    }
}
