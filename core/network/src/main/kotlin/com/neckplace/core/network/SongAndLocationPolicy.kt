package com.neckplace.core.network

import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.TimelineMemory
import java.net.URI
import java.net.URLEncoder
import java.util.Locale

enum class MusicProvider(val labelTr: String) {
    SPOTIFY("Spotify"),
    YOUTUBE_MUSIC("YouTube Music"),
    YOUTUBE("YouTube"),
    APPLE_MUSIC("Apple Music"),
    DEEZER("Deezer"),
    SOUNDCLOUD("SoundCloud"),
    OTHER("Müzik Linki"),
}

data class SongOfDay(
    val url: String,
    val title: String,
    val artist: String? = null,
    val provider: MusicProvider = MusicProvider.OTHER,
    val addedByName: String = "Sen",
    val updatedAtEpochMillis: Long = System.currentTimeMillis(),
)

data class OptionalLocationPin(
    val label: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

/**
 * Pure Kotlin validation and safe URL helpers for "Günün Şarkımız" and
 * opt-in, privacy-first manual memory location pins (zero Maps SDK billing,
 * zero automatic GPS permissions).
 */
object SongAndLocationPolicy {
    const val MAX_SONG_TITLE_LENGTH = 100
    const val MAX_ARTIST_LENGTH = 80
    const val MAX_LOCATION_LABEL_LENGTH = 80

    fun detectMusicProvider(rawUrl: String?): MusicProvider {
        val clean = MediaNotePolicy.sanitizeStrictHttpsUrl(rawUrl) ?: return MusicProvider.OTHER
        val host = runCatching { URI(clean).host?.lowercase(Locale.ROOT) }.getOrNull()
            ?: return MusicProvider.OTHER
        return when {
            host == "spotify.com" || host.endsWith(".spotify.com") || host == "spotify.link" ->
                MusicProvider.SPOTIFY
            host == "music.youtube.com" ->
                MusicProvider.YOUTUBE_MUSIC
            host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be" ->
                MusicProvider.YOUTUBE
            host == "music.apple.com" ->
                MusicProvider.APPLE_MUSIC
            host == "deezer.com" || host.endsWith(".deezer.com") || host == "deezer.page.link" ->
                MusicProvider.DEEZER
            host == "soundcloud.com" || host.endsWith(".soundcloud.com") || host == "on.soundcloud.com" ->
                MusicProvider.SOUNDCLOUD
            else -> MusicProvider.OTHER
        }
    }

    fun validateSongOfDay(
        rawUrl: String,
        title: String,
        artist: String?,
    ): NecklaceError? {
        if (MediaNotePolicy.sanitizeStrictHttpsUrl(rawUrl) == null) {
            return NecklaceError.InvalidRequest(
                "Lütfen geçerli bir https:// müzik bağlantısı gir (ör. Spotify / YouTube Music).",
            )
        }
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return NecklaceError.InvalidRequest("Lütfen şarkının adını yaz.")
        }
        if (cleanTitle.length > MAX_SONG_TITLE_LENGTH) {
            return NecklaceError.InvalidRequest("Şarkı adı en fazla $MAX_SONG_TITLE_LENGTH karakter olabilir.")
        }
        val cleanArtist = artist?.trim().orEmpty()
        if (cleanArtist.length > MAX_ARTIST_LENGTH) {
            return NecklaceError.InvalidRequest("Sanatçı adı en fazla $MAX_ARTIST_LENGTH karakter olabilir.")
        }
        return null
    }

    fun validateLocationPin(
        label: String,
        latitudeRaw: String?,
        longitudeRaw: String?,
    ): Result<OptionalLocationPin?> {
        val cleanLabel = label.trim()
        val cleanLat = latitudeRaw?.trim().orEmpty()
        val cleanLon = longitudeRaw?.trim().orEmpty()
        if (cleanLabel.isEmpty() && cleanLat.isEmpty() && cleanLon.isEmpty()) {
            return Result.success(null)
        }
        if (cleanLabel.isEmpty()) {
            return Result.failure(IllegalArgumentException("Lütfen yer veya şehir etiketi yaz (ör. Kapadokya, Göreme)."))
        }
        if (cleanLabel.length > MAX_LOCATION_LABEL_LENGTH) {
            return Result.failure(IllegalArgumentException("Konum etiketi en fazla $MAX_LOCATION_LABEL_LENGTH karakter olabilir."))
        }
        if (cleanLat.isEmpty() && cleanLon.isEmpty()) {
            return Result.success(OptionalLocationPin(label = cleanLabel))
        }
        if (cleanLat.isEmpty() || cleanLon.isEmpty()) {
            return Result.failure(IllegalArgumentException("Koordinat kullanacaksan hem enlem hem boylam girmelisin."))
        }
        val lat = cleanLat.replace(',', '.').toDoubleOrNull()
        val lon = cleanLon.replace(',', '.').toDoubleOrNull()
        if (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
            return Result.failure(IllegalArgumentException("Geçerli koordinat gir (enlem -90..90, boylam -180..180)."))
        }
        return Result.success(OptionalLocationPin(label = cleanLabel, latitude = lat, longitude = lon))
    }

    fun buildExternalMapsUrl(pin: OptionalLocationPin): String {
        val query = if (pin.latitude != null && pin.longitude != null) {
            String.format(Locale.ROOT, "%.6f,%.6f", pin.latitude, pin.longitude)
        } else {
            pin.label.trim()
        }
        val encoded = URLEncoder.encode(query, "UTF-8")
        return "https://www.google.com/maps/search/?api=1&query=$encoded"
    }

    fun resolveActiveSongOfDay(
        pinnedSong: SongOfDay?,
        memories: List<TimelineMemory>,
        currentUid: String,
        partnerDisplayName: String?,
    ): SongOfDay? {
        if (pinnedSong != null) return pinnedSong
        val memoryWithSong = memories
            .filter { !it.songUrl.isNullOrBlank() && MediaNotePolicy.sanitizeStrictHttpsUrl(it.songUrl) != null }
            .maxByOrNull { it.createdAtEpochMillis }
            ?: return null
        val safeUrl = MediaNotePolicy.sanitizeStrictHttpsUrl(memoryWithSong.songUrl) ?: return null
        val addedBy = if (memoryWithSong.authorUid == currentUid) "Sen" else (partnerDisplayName ?: "Partner")
        return SongOfDay(
            url = safeUrl,
            title = memoryWithSong.title,
            artist = "Anı şarkısı",
            provider = detectMusicProvider(safeUrl),
            addedByName = addedBy,
            updatedAtEpochMillis = memoryWithSong.createdAtEpochMillis,
        )
    }
}
