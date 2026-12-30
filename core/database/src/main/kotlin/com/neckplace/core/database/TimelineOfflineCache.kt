package com.neckplace.core.database

import com.neckplace.core.model.TimelineMemory

enum class MemoryReaction(val labelTr: String) {
    HEART("Kalp"),
    SPARKLE("Işıltı"),
    TOUCHED("Duygulandım"),
    FOREVER("Sonsuza Dek"),
}

data class LocalMemoryComment(
    val id: String,
    val memoryId: String,
    val authorUid: String,
    val authorName: String,
    val text: String,
    val createdAtEpochMillis: Long,
)

data class CachedTimelineState(
    val memories: List<TimelineMemory> = emptyList(),
    val cachedAtEpochMillis: Long? = null,
)

/**
 * Pure Kotlin validation, URL safety checks, and zero-dependency string-list JSON codec
 * used by [TimelineOfflineCache] so offline SQLite serialization is directly unit-testable on JVM.
 */
object MemoryInteractionPolicy {
    const val MAX_COMMENT_LENGTH = 500
    const val MAX_COMMENTS_PER_MEMORY = 100

    private val STRICT_HTTPS_URL_REGEX = Regex(
        "^https://[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?([.][A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?)+(:[0-9]+)?(/[A-Za-z0-9._~:?#@!$&'()*+,;=%/-]*)?$",
    )

    fun validateComment(rawText: String): String? {
        val clean = rawText.trim()
        return when {
            clean.isEmpty() -> "Lütfen kısa bir yorum veya not yaz."
            clean.length > MAX_COMMENT_LENGTH -> "Yorum en fazla $MAX_COMMENT_LENGTH karakter olabilir."
            else -> null
        }
    }

    fun isSafeHttpsLink(rawUrl: String?): Boolean {
        val clean = rawUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        return clean.length in 10..2048 && STRICT_HTTPS_URL_REGEX.matches(clean)
    }

    fun toggleReaction(current: Set<MemoryReaction>, target: MemoryReaction): Set<MemoryReaction> {
        return if (target in current) current - target else current + target
    }

    fun encodeStringList(items: List<String>): String {
        val sb = StringBuilder("[")
        items.forEachIndexed { index, value ->
            if (index > 0) sb.append(',')
            sb.append('"')
            value.forEach { ch ->
                when (ch) {
                    '\\' -> sb.append("\\\\")
                    '"' -> sb.append("\\\"")
                    '\n' -> sb.append("\\n")
                    '\r' -> sb.append("\\r")
                    '\t' -> sb.append("\\t")
                    else -> sb.append(ch)
                }
            }
            sb.append('"')
        }
        sb.append(']')
        return sb.toString()
    }

    fun decodeStringList(raw: String?): List<String> {
        val text = raw?.trim().orEmpty()
        if (text.length < 2 || !text.startsWith('[') || !text.endsWith(']')) return emptyList()
        val result = mutableListOf<String>()
        var i = 1
        while (i < text.length - 1) {
            while (i < text.length - 1 && (text[i] == ' ' || text[i] == ',' || text[i] == '\n' || text[i] == '\t')) {
                i++
            }
            if (i >= text.length - 1 || text[i] != '"') break
            i++
            val token = StringBuilder()
            var closed = false
            while (i < text.length) {
                val ch = text[i]
                if (ch == '\\' && i + 1 < text.length) {
                    val next = text[i + 1]
                    when (next) {
                        '\\' -> token.append('\\')
                        '"' -> token.append('"')
                        'n' -> token.append('\n')
                        'r' -> token.append('\r')
                        't' -> token.append('\t')
                        else -> token.append(next)
                    }
                    i += 2
                } else if (ch == '"') {
                    closed = true
                    i++
                    break
                } else {
                    token.append(ch)
                    i++
                }
            }
            if (!closed) return emptyList()
            result.add(token.toString())
        }
        return result
    }
}

/**
 * Persistent local cache for offline memory timeline viewing plus device-local
 * reactions and comments (does not require changing live Firestore security rules).
 */
interface TimelineOfflineCache {
    suspend fun loadMemories(coupleId: String): CachedTimelineState
    suspend fun saveMemories(
        coupleId: String,
        memories: List<TimelineMemory>,
        cachedAtEpochMillis: Long = System.currentTimeMillis(),
    )
    suspend fun clearMemories(coupleId: String? = null)
    suspend fun getReactions(memoryId: String): Set<MemoryReaction>
    suspend fun toggleReaction(memoryId: String, reaction: MemoryReaction): Set<MemoryReaction>
    suspend fun getComments(memoryId: String): List<LocalMemoryComment>
    suspend fun addComment(
        memoryId: String,
        authorUid: String,
        authorName: String,
        text: String,
    ): Result<LocalMemoryComment>
    suspend fun deleteComment(memoryId: String, commentId: String)
}
