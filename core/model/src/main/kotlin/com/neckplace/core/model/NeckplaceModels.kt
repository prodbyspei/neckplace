package com.neckplace.core.model

enum class ChipType {
    NTAG213,
    NTAG215,
    NTAG216,
    NTAG_GENERIC,
    NTAG424_DNA,
    SIMULATOR,
}

enum class NecklaceStatus {
    UNCLAIMED,
    ACTIVE,
    LOST,
    LOCKED,
}

enum class CoupleStatus {
    PENDING,
    ACTIVE,
    ARCHIVED,
}

enum class SharedTheme {
    OBSIDIAN_GOLD,
    SILVER_MOON,
    ROSE_QUARTZ,
}

enum class Mood {
    HAPPY,
    MISSING_YOU,
    HUG,
    TIRED,
    BUSY,
    LOVE,
    NONE,
}

enum class PulseType {
    HEARTBEAT,
    MISS_YOU,
    HUG,
    THINKING,
}

enum class UnlockType {
    DATE,
    SCAN_COUNT,
}

enum class NoteMediaType {
    TEXT,
    PHOTO,
    AUDIO,
}

enum class WishCategory {
    TRAVEL,
    MOVIE,
    ACTIVITY,
    GIFT,
    OTHER,
}

data class UserProfile(
    val uid: String,
    val displayName: String,
    val photoUrl: String? = null,
    val mood: Mood = Mood.NONE,
    val coupleId: String = "",
)

data class Necklace(
    val serialNo: String,
    val chipType: ChipType,
    val modelCode: String,
    val pairGroupId: String? = null,
    val ownerUid: String,
    val status: NecklaceStatus,
    val nickname: String? = null,
    val lostModeEnabled: Boolean = false,
    val lostMessage: String? = null,
    val scanCount: Int = 0,
)

data class Couple(
    val coupleId: String,
    val memberIds: List<String>,
    val status: CoupleStatus,
    val sharedTheme: SharedTheme = SharedTheme.OBSIDIAN_GOLD,
    val streakCount: Int = 0,
    val totalScanCount: Int = 0,
)

data class NecklaceTagPayload(
    val rawUrl: String,
    val serialNo: String,
    val chipType: ChipType = ChipType.NTAG_GENERIC,
    val piccData: String? = null,
    val cmac: String? = null,
)
