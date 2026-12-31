package com.neckplace.core.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

interface OfflineSyncQueueStore {
    val pendingCount: StateFlow<Int>
    suspend fun enqueue(action: PendingSyncAction)
    suspend fun loadAll(): List<PendingSyncAction>
    suspend fun remove(id: String)
    suspend fun incrementAttempt(id: String)
    suspend fun clearAll()
}

/**
 * Persistent SQLite-backed queue for offline Pulse, Mood, Wish, and Secret Note drafts.
 * Replayed automatically by `OfflineSyncWorker` when connectivity returns.
 */
@Singleton
class SqliteOfflineSyncQueueStore @Inject constructor(
    @ApplicationContext context: Context,
) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION), OfflineSyncQueueStore {

    private val _pendingCount = MutableStateFlow(readCountUnsafe())
    override val pendingCount: StateFlow<Int> = _pendingCount.asStateFlow()

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_QUEUE (
                id TEXT PRIMARY KEY NOT NULL,
                kind TEXT NOT NULL,
                couple_id TEXT NOT NULL,
                owner_uid TEXT NOT NULL,
                payload_primary TEXT NOT NULL,
                payload_secondary TEXT NOT NULL,
                payload_tertiary TEXT NOT NULL,
                flag INTEGER NOT NULL,
                created_at_ms INTEGER NOT NULL,
                attempts INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_QUEUE")
        onCreate(db)
    }

    override suspend fun enqueue(action: PendingSyncAction) = withContext(Dispatchers.IO) {
        val current = loadAllInternal()
        val updated = OfflineSyncPolicy.enqueueWithCap(current, action)
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_QUEUE, null, null)
            for (item in updated) {
                db.insert(TABLE_QUEUE, null, item.toContentValues())
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        _pendingCount.value = updated.size
    }

    override suspend fun loadAll(): List<PendingSyncAction> = withContext(Dispatchers.IO) {
        val list = loadAllInternal()
        _pendingCount.value = list.size
        list
    }

    override suspend fun remove(id: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete(TABLE_QUEUE, "id = ?", arrayOf(id))
        _pendingCount.value = readCountUnsafe()
    }

    override suspend fun incrementAttempt(id: String) = withContext(Dispatchers.IO) {
        val existing = loadAllInternal().firstOrNull { it.id == id } ?: return@withContext
        val next = OfflineSyncPolicy.computeNextAttempt(existing)
        writableDatabase.update(
            TABLE_QUEUE,
            next.toContentValues(),
            "id = ?",
            arrayOf(id),
        )
        _pendingCount.value = readCountUnsafe()
    }

    override suspend fun clearAll() = withContext(Dispatchers.IO) {
        writableDatabase.delete(TABLE_QUEUE, null, null)
        _pendingCount.value = 0
    }

    private fun readCountUnsafe(): Int = runCatching {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_QUEUE", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }.getOrDefault(0)

    private fun loadAllInternal(): List<PendingSyncAction> {
        val rows = mutableListOf<PendingSyncAction>()
        readableDatabase.query(
            TABLE_QUEUE,
            null,
            null,
            null,
            null,
            null,
            "created_at_ms ASC",
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val rawKind = cursor.getString(cursor.getColumnIndexOrThrow("kind"))
                val kind = PendingSyncKind.entries.firstOrNull { it.name == rawKind } ?: continue
                rows += PendingSyncAction(
                    id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                    kind = kind,
                    coupleId = cursor.getString(cursor.getColumnIndexOrThrow("couple_id")),
                    ownerUid = cursor.getString(cursor.getColumnIndexOrThrow("owner_uid")),
                    payloadPrimary = cursor.getString(cursor.getColumnIndexOrThrow("payload_primary")),
                    payloadSecondary = cursor.getString(cursor.getColumnIndexOrThrow("payload_secondary")),
                    payloadTertiary = cursor.getString(cursor.getColumnIndexOrThrow("payload_tertiary")),
                    flag = cursor.getInt(cursor.getColumnIndexOrThrow("flag")) == 1,
                    createdAtEpochMillis = cursor.getLong(cursor.getColumnIndexOrThrow("created_at_ms")),
                    attempts = cursor.getInt(cursor.getColumnIndexOrThrow("attempts")),
                )
            }
        }
        return rows
    }

    private fun PendingSyncAction.toContentValues(): ContentValues = ContentValues().apply {
        put("id", id)
        put("kind", kind.name)
        put("couple_id", coupleId)
        put("owner_uid", ownerUid)
        put("payload_primary", payloadPrimary)
        put("payload_secondary", payloadSecondary)
        put("payload_tertiary", payloadTertiary)
        put("flag", if (flag) 1 else 0)
        put("created_at_ms", createdAtEpochMillis)
        put("attempts", attempts)
    }

    companion object {
        private const val DB_NAME = "neckplace_offline_sync.db"
        private const val DB_VERSION = 1
        private const val TABLE_QUEUE = "pending_sync_actions"
    }
}
