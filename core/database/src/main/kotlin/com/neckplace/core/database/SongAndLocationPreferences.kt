package com.neckplace.core.database

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class StoredSongOfDay(
    val url: String,
    val title: String,
    val artist: String?,
    val addedByName: String,
    val updatedAtEpochMillis: Long,
)

data class StoredLocationPin(
    val label: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

/**
 * Local zero-dependency persistence for "Günün Şarkımız" and opt-in manual memory
 * location labels/coordinates (no automatic GPS, no live Firestore rule changes).
 */
@Singleton
class SongAndLocationPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSongOfDay(): StoredSongOfDay? {
        val raw = prefs.getString(KEY_SONG_OF_DAY, null) ?: return null
        val fields = MemoryInteractionPolicy.decodeStringList(raw)
        if (fields.size < 5) return null
        val url = fields[0].takeIf { MemoryInteractionPolicy.isSafeHttpsLink(it) } ?: return null
        val title = fields[1].takeIf { it.isNotBlank() } ?: return null
        val artist = fields[2].takeIf { it.isNotBlank() }
        val addedBy = fields[3].ifBlank { "Sen" }
        val updatedAt = fields[4].toLongOrNull() ?: System.currentTimeMillis()
        return StoredSongOfDay(url, title, artist, addedBy, updatedAt)
    }

    fun saveSongOfDay(song: StoredSongOfDay?) {
        if (song == null) {
            prefs.edit().remove(KEY_SONG_OF_DAY).apply()
            return
        }
        val encoded = MemoryInteractionPolicy.encodeStringList(
            listOf(
                song.url,
                song.title,
                song.artist.orEmpty(),
                song.addedByName,
                song.updatedAtEpochMillis.toString(),
            ),
        )
        prefs.edit().putString(KEY_SONG_OF_DAY, encoded).apply()
    }

    fun loadLocationPins(): Map<String, StoredLocationPin> {
        val raw = prefs.getString(KEY_LOCATION_PINS, null) ?: return emptyMap()
        val flat = MemoryInteractionPolicy.decodeStringList(raw)
        val map = linkedMapOf<String, StoredLocationPin>()
        var i = 0
        while (i + 3 < flat.size) {
            val memoryId = flat[i]
            val label = flat[i + 1]
            val lat = flat[i + 2].toDoubleOrNull()
            val lon = flat[i + 3].toDoubleOrNull()
            if (memoryId.isNotBlank() && label.isNotBlank()) {
                map[memoryId] = StoredLocationPin(label = label, latitude = lat, longitude = lon)
            }
            i += 4
        }
        return map
    }

    fun saveLocationPins(pins: Map<String, StoredLocationPin>) {
        val flat = pins.entries.flatMap { (memoryId, pin) ->
            listOf(
                memoryId,
                pin.label,
                pin.latitude?.toString().orEmpty(),
                pin.longitude?.toString().orEmpty(),
            )
        }
        prefs.edit()
            .putString(KEY_LOCATION_PINS, MemoryInteractionPolicy.encodeStringList(flat))
            .apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "neckplace_song_and_location"
        private const val KEY_SONG_OF_DAY = "song_of_day"
        private const val KEY_LOCATION_PINS = "location_pins"
    }
}
