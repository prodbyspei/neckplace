package com.neckplace.core.network

import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.WishCategory
import com.neckplace.core.model.WishItem

/**
 * Pure Kotlin validation, filtering, sorting, and document mapping for
 * `/couples/{coupleId}/wishes/{wishId}`. Aligned strictly with hardened
 * `firestore.rules` (`ruleset 9f4ee93a`):
 * - Required: `addedByUid`, `title` (1..150), `category`, `completed`, `createdAt`, `updatedAt`.
 * - Optional: `notes` (<= 1000).
 * - Partner update allows ONLY `['completed', 'updatedAt']`.
 */
object WishDocumentMapper {
    const val MAX_TITLE_LENGTH = 150
    const val MAX_NOTES_LENGTH = 1000
    const val MAX_OBSERVED_WISHES = 80L

    fun categoryLabelTr(category: WishCategory): String {
        return when (category) {
            WishCategory.TRAVEL -> "Seyahat"
            WishCategory.MOVIE -> "Film"
            WishCategory.ACTIVITY -> "Aktivite"
            WishCategory.GIFT -> "Hediye"
            WishCategory.OTHER -> "Diğer"
        }
    }

    fun validateWishDraft(
        title: String,
        notes: String?,
    ): NecklaceError? {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return NecklaceError.InvalidRequest("Lütfen ortak hayal veya hedef başlığını yaz.")
        }
        if (cleanTitle.length > MAX_TITLE_LENGTH) {
            return NecklaceError.InvalidRequest("Başlık en fazla $MAX_TITLE_LENGTH karakter olabilir.")
        }
        val cleanNotes = notes?.trim().orEmpty()
        if (cleanNotes.length > MAX_NOTES_LENGTH) {
            return NecklaceError.InvalidRequest("Notlar en fazla $MAX_NOTES_LENGTH karakter olabilir.")
        }
        return null
    }

    fun buildCreateWishDocument(
        addedByUid: String,
        title: String,
        notes: String?,
        category: WishCategory,
        serverTimestamp: Any,
    ): Map<String, Any> {
        val map = linkedMapOf<String, Any>(
            "addedByUid" to addedByUid.trim(),
            "title" to title.trim(),
            "category" to category.name,
            "completed" to false,
            "createdAt" to serverTimestamp,
            "updatedAt" to serverTimestamp,
        )
        notes?.trim()?.takeIf { it.isNotEmpty() }?.let { map["notes"] = it }
        return map
    }

    fun buildToggleCompletedUpdate(
        completed: Boolean,
        serverTimestamp: Any,
    ): Map<String, Any> = linkedMapOf(
        "completed" to completed,
        "updatedAt" to serverTimestamp,
    )

    fun mapToWishItem(
        data: Map<String, Any?>,
        id: String,
        timestampMillisExtractor: (Any?) -> Long?,
    ): WishItem? {
        val addedByUid = (data["addedByUid"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val title = (data["title"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val categoryRaw = (data["category"] as? String)?.uppercase() ?: return null
        val category = WishCategory.entries.firstOrNull { it.name == categoryRaw } ?: return null
        val completed = data["completed"] as? Boolean ?: return null
        val createdAt = timestampMillisExtractor(data["createdAt"]) ?: return null
        val updatedAt = timestampMillisExtractor(data["updatedAt"]) ?: createdAt
        return WishItem(
            id = id,
            addedByUid = addedByUid,
            title = title,
            notes = (data["notes"] as? String)?.takeIf { it.isNotBlank() },
            category = category,
            completed = completed,
            createdAtEpochMillis = createdAt,
            updatedAtEpochMillis = updatedAt,
        )
    }

    fun filterAndSortWishes(
        items: List<WishItem>,
        selectedCategory: WishCategory?,
    ): List<WishItem> {
        val filtered = if (selectedCategory == null) {
            items
        } else {
            items.filter { it.category == selectedCategory }
        }
        return filtered.sortedWith(
            compareBy<WishItem> { it.completed }
                .thenByDescending { it.updatedAtEpochMillis }
                .thenByDescending { it.createdAtEpochMillis },
        )
    }

    fun completionSummary(items: List<WishItem>): Pair<Int, Int> =
        items.count { it.completed } to items.size
}
