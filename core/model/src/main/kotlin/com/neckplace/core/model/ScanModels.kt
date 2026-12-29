package com.neckplace.core.model

enum class ScanAction {
    CLAIM_WIZARD,
    SELF_ACTIONS,
    PARTNER_ACTIONS,
    PAIR_RITUAL,
    ALREADY_OWNED,
    LOST_FOUND,
    LOCKED,
}

enum class ScanSource {
    APP_LINK,
    READER_MODE,
    SIMULATOR,
}

data class ScannedNecklaceSummary(
    val serialNo: String,
    val modelCode: String,
    val chipType: ChipType,
    val status: NecklaceStatus,
    val hasPairGroup: Boolean,
)

data class ScanUpdateInfo(
    val scanCount: Int,
    val coupleTotalScanCount: Int? = null,
    val unlockedNoteIds: List<String> = emptyList(),
)

data class LostFoundInfo(
    val message: String,
)

data class ScanOutcome(
    val action: ScanAction,
    val necklace: ScannedNecklaceSummary,
    val scanUpdate: ScanUpdateInfo? = null,
    val lostFound: LostFoundInfo? = null,
)

data class PairCandidate(
    val mateClaimed: Boolean,
    val canStartPairRitual: Boolean,
)

data class ClaimResult(
    val necklace: Necklace,
    val pairCandidate: PairCandidate,
)

data class InviteDetails(
    val inviteCode: String,
    val qrPayload: String,
    val expiresAtEpochMillis: Long,
)

enum class PairingMethod {
    INVITE_CODE,
    PAIR_GROUP,
}
