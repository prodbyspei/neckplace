package com.neckplace.core.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.neckplace.core.model.TimelineMemory
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Zero-dependency persistent SQLite implementation of [TimelineOfflineCache].
 * Keeps APK lightweight while enabling real offline timeline caching, local reactions,
 * and local memory comments across app restarts.
 */
@Singleton
class SqliteTimelineOfflineCache @Inject constructor(
    @ApplicationContext context: Context,
) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION), TimelineOfflineCache {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_MEMORIES (
                couple_id TEXT NOT NULL,
                id TEXT NOT NULL,
                author_uid TEXT NOT NULL,
                title TEXT NOT NULL,
                description TEXT NOT NULL,
                media_urls TEXT NOT NULL,
                song_url TEXT,
                tags TEXT NOT NULL,
                memory_date_ms INTEGER NOT NULL,
                created_at_ms INTEGER NOT NULL,
                cached_at_ms INTEGER NOT NULL,
                PRIMARY KEY (couple_id, id)
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_REACTIONS (
                memory_id TEXT NOT NULL,
                reaction TEXT NOT NULL,
                PRIMARY KEY (memory_id, reaction)
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_COMMENTS (
                id TEXT PRIMARY KEY,
                memory_id TEXT NOT NULL,
                author_uid TEXT NOT NULL,
                author_name TEXT NOT NULL,
                body TEXT NOT NULL,
                created_at_ms INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Future schema migrations will be handled here cleanly.
    }

    override suspend fun loadMemories(coupleId: String): CachedTimelineState =
        withContext(Dispatchers.IO) {
            val cleanCoupleId = coupleId.trim().ifEmpty { LOCAL_SCOPE }
            val items = mutableListOf<TimelineMemory>()
            var newestCacheMs: Long? = null
            readableDatabase.rawQuery(
                """
                SELECT id, author_uid, title, description, media_urls, song_url, tags, memory_date_ms, created_at_ms, cached_at_ms
                FROM $TABLE_MEMORIES
                WHERE couple_id = ?
                ORDER BY memory_date_ms DESC, created_at_ms DESC
                """.trimIndent(),
                arrayOf(cleanCoupleId),
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val cachedAt = cursor.getLong(9)
                    if (newestCacheMs == null || cachedAt > newestCacheMs!!) {
                        newestCacheMs = cachedAt
                    }
                    items.add(
                        TimelineMemory(
                            id = cursor.getString(0),
                            authorUid = cursor.getString(1),
                            title = cursor.getString(2),
                            description = cursor.getString(3),
                            mediaUrls = MemoryInteractionPolicy.decodeStringList(cursor.getString(4)),
                            songUrl = cursor.getString(5)?.takeIf { it.isNotBlank() },
                            tags = MemoryInteractionPolicy.decodeStringList(cursor.getString(6)),
                            memoryDateEpochMillis = cursor.getLong(7),
                            createdAtEpochMillis = cursor.getLong(8),
                        ),
                    )
                }
            }
            CachedTimelineState(memories = items, cachedAtEpochMillis = newestCacheMs)
        }

    override suspend fun saveMemories(
        coupleId: String,
        memories: List<TimelineMemory>,
        cachedAtEpochMillis: Long,
    ) = withContext(Dispatchers.IO) {
        val cleanCoupleId = coupleId.trim().ifEmpty { LOCAL_SCOPE }
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_MEMORIES, "couple_id = ?", arrayOf(cleanCoupleId))
            memories.forEach { memory ->
                val values = ContentValues().apply {
                    put("couple_id", cleanCoupleId)
                    put("id", memory.id)
                    put("author_uid", memory.authorUid)
                    put("title", memory.title)
                    put("description", memory.description)
                    put("media_urls", MemoryInteractionPolicy.encodeStringList(memory.mediaUrls))
                    put("song_url", memory.songUrl)
                    put("tags", MemoryInteractionPolicy.encodeStringList(memory.tags))
                    put("memory_date_ms", memory.memoryDateEpochMillis)
                    put("created_at_ms", memory.createdAtEpochMillis)
                    put("cached_at_ms", cachedAtEpochMillis)
                }
                db.insertWithOnConflict(TABLE_MEMORIES, null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    override suspend fun clearMemories(coupleId: String?) = withContext(Dispatchers.IO) {
        val db = writableDatabase
        if (coupleId == null) {
            db.delete(TABLE_MEMORIES, null, null)
            db.delete(TABLE_REACTIONS, null, null)
            db.delete(TABLE_COMMENTS, null, null)
        } else {
            val cleanCoupleId = coupleId.trim().ifEmpty { LOCAL_SCOPE }
            db.delete(TABLE_MEMORIES, "couple_id = ?", arrayOf(cleanCoupleId))
        }
        Unit
    }

    override suspend fun getReactions(memoryId: String): Set<MemoryReaction> =
        withContext(Dispatchers.IO) {
            readReactionsSync(memoryId)
        }

    override suspend fun toggleReaction(memoryId: String, reaction: MemoryReaction): Set<MemoryReaction> =
        withContext(Dispatchers.IO) {
            val db = writableDatabase
            val current = readReactionsSync(memoryId)
            val updated = MemoryInteractionPolicy.toggleReaction(current, reaction)
            if (reaction in updated) {
                val values = ContentValues().apply {
                    put("memory_id", memoryId)
                    put("reaction", reaction.name)
                }
                db.insertWithOnConflict(TABLE_REACTIONS, null, values, SQLiteDatabase.CONFLICT_IGNORE)
            } else {
                db.delete(TABLE_REACTIONS, "memory_id = ? AND reaction = ?", arrayOf(memoryId, reaction.name))
            }
            updated
        }

    override suspend fun getComments(memoryId: String): List<LocalMemoryComment> =
        withContext(Dispatchers.IO) {
            val result = mutableListOf<LocalMemoryComment>()
            readableDatabase.rawQuery(
                """
                SELECT id, memory_id, author_uid, author_name, body, created_at_ms
                FROM $TABLE_COMMENTS
                WHERE memory_id = ?
                ORDER BY created_at_ms ASC
                LIMIT ${MemoryInteractionPolicy.MAX_COMMENTS_PER_MEMORY}
                """.trimIndent(),
                arrayOf(memoryId),
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    result.add(
                        LocalMemoryComment(
                            id = cursor.getString(0),
                            memoryId = cursor.getString(1),
                            authorUid = cursor.getString(2),
                            authorName = cursor.getString(3),
                            text = cursor.getString(4),
                            createdAtEpochMillis = cursor.getLong(5),
                        ),
                    )
                }
            }
            result
        }

    override suspend fun addComment(
        memoryId: String,
        authorUid: String,
        authorName: String,
        text: String,
    ): Result<LocalMemoryComment> = withContext(Dispatchers.IO) {
        MemoryInteractionPolicy.validateComment(text)?.let { msg ->
            return@withContext Result.failure(IllegalArgumentException(msg))
        }
        val cleanText = text.trim()
        val comment = LocalMemoryComment(
            id = "cmt_${UUID.randomUUID().toString().take(8)}",
            memoryId = memoryId,
            authorUid = authorUid,
            authorName = authorName.trim().ifEmpty { "Sen" },
            text = cleanText,
            createdAtEpochMillis = System.currentTimeMillis(),
        )
        val values = ContentValues().apply {
            put("id", comment.id)
            put("memory_id", comment.memoryId)
            put("author_uid", comment.authorUid)
            put("author_name", comment.authorName)
            put("body", comment.text)
            put("created_at_ms", comment.createdAtEpochMillis)
        }
        writableDatabase.insertOrThrow(TABLE_COMMENTS, null, values)
        Result.success(comment)
    }

    override suspend fun deleteComment(memoryId: String, commentId: String) =
        withContext(Dispatchers.IO) {
            writableDatabase.delete(
                TABLE_COMMENTS,
                "memory_id = ? AND id = ?",
                arrayOf(memoryId, commentId),
            )
            Unit
        }

    private fun readReactionsSync(memoryId: String): Set<MemoryReaction> {
        val result = mutableSetOf<MemoryReaction>()
        readableDatabase.rawQuery(
            "SELECT reaction FROM $TABLE_REACTIONS WHERE memory_id = ?",
            arrayOf(memoryId),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val name = cursor.getString(0)
                MemoryReaction.entries.firstOrNull { it.name == name }?.let { result.add(it) }
            }
        }
        return result
    }

    companion object {
        private const val DB_NAME = "neckplace_offline_cache.db"
        private const val DB_VERSION = 1
        private const val TABLE_MEMORIES = "cached_memories"
        private const val TABLE_REACTIONS = "memory_reactions"
        private const val TABLE_COMMENTS = "memory_comments"
        private const val LOCAL_SCOPE = "local_preview"
    }
}
