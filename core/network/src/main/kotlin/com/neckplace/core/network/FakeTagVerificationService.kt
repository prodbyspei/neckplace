package com.neckplace.core.network

import com.neckplace.core.model.ChipType
import com.neckplace.core.model.ClaimResult
import com.neckplace.core.model.LostFoundInfo
import com.neckplace.core.model.Necklace
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.NecklaceStatus
import com.neckplace.core.model.PairCandidate
import com.neckplace.core.model.ScanAction
import com.neckplace.core.model.ScanOutcome
import com.neckplace.core.model.ScanSource
import com.neckplace.core.model.ScanUpdateInfo
import com.neckplace.core.model.ScannedNecklaceSummary

/**
 * In-memory debug/test implementation of [TagVerificationService].
 * NEVER bind this class as the production verifier in release builds.
 */
class FakeTagVerificationService(
    private val currentUid: String = "uid_debug_me",
) : TagVerificationService {
    private val claimedSerials = mutableSetOf(
        "NP-SIM-SELF-001",
        "NP-SIM-PARTNER-001",
        "NP-SIM-OWNED-001",
    )
    private val lastCounters = mutableMapOf<String, Long>()
    private val scanCounts = mutableMapOf(
        "NP-SIM-SELF-001" to 12,
        "NP-SIM-PARTNER-001" to 42,
    )

    override suspend fun verifyScan(request: TagVerificationRequest): NecklaceResult<ScanOutcome> {
        val serial = request.payload.serialNo
        val isSimulatorBypass = request.source == ScanSource.SIMULATOR || serial.startsWith("NP-SIM-")

        if (!isSimulatorBypass && request.payload.chipType == ChipType.NTAG424_DNA) {
            val sunError = Ntag424SunPolicy.validateSunParameters(
                piccData = request.payload.piccData,
                cmac = request.payload.cmac,
            )
            if (sunError != null) return NecklaceResult.Failure(sunError)
        }

        request.simulatedReadCounter?.let { incoming ->
            val previous = lastCounters[serial] ?: 0L
            val replayError = Ntag424SunPolicy.checkReadCounter(previous, incoming)
            if (replayError != null) return NecklaceResult.Failure(replayError)
            lastCounters[serial] = incoming
        }

        return when (serial) {
            "NP-SIM-SINGLE-001" -> successOutcome(
                serial = serial,
                chipType = request.payload.chipType,
                status = if (serial in claimedSerials) NecklaceStatus.ACTIVE else NecklaceStatus.UNCLAIMED,
                action = if (serial in claimedSerials) ScanAction.SELF_ACTIONS else ScanAction.CLAIM_WIZARD,
                hasPairGroup = false,
            )

            "NP-SIM-PAIR-001" -> successOutcome(
                serial = serial,
                chipType = request.payload.chipType,
                status = if (serial in claimedSerials) NecklaceStatus.ACTIVE else NecklaceStatus.UNCLAIMED,
                action = if (serial in claimedSerials) ScanAction.SELF_ACTIONS else ScanAction.CLAIM_WIZARD,
                hasPairGroup = true,
            )

            "NP-SIM-SELF-001" -> {
                val updated = (scanCounts[serial] ?: 0) + 1
                scanCounts[serial] = updated
                NecklaceResult.Success(
                    ScanOutcome(
                        action = ScanAction.SELF_ACTIONS,
                        necklace = ScannedNecklaceSummary(serial, "SILVER_HEART_V1", request.payload.chipType, NecklaceStatus.ACTIVE, true),
                        scanUpdate = ScanUpdateInfo(scanCount = updated, coupleTotalScanCount = updated + 42),
                    ),
                )
            }

            "NP-SIM-PARTNER-001" -> {
                val updated = (scanCounts[serial] ?: 0) + 1
                scanCounts[serial] = updated
                NecklaceResult.Success(
                    ScanOutcome(
                        action = ScanAction.PARTNER_ACTIONS,
                        necklace = ScannedNecklaceSummary(serial, "GOLD_MOON_V1", request.payload.chipType, NecklaceStatus.ACTIVE, true),
                        scanUpdate = ScanUpdateInfo(
                            scanCount = updated,
                            coupleTotalScanCount = updated + 12,
                            unlockedNoteIds = listOf("note_sim_001"),
                        ),
                    ),
                )
            }

            "NP-SIM-OWNED-001" -> successOutcome(
                serial = serial,
                chipType = request.payload.chipType,
                status = NecklaceStatus.ACTIVE,
                action = ScanAction.ALREADY_OWNED,
                hasPairGroup = false,
            )

            "NP-SIM-LOST-001" -> NecklaceResult.Success(
                ScanOutcome(
                    action = ScanAction.LOST_FOUND,
                    necklace = ScannedNecklaceSummary(serial, "SILVER_HEART_V1", request.payload.chipType, NecklaceStatus.LOST, false),
                    lostFound = LostFoundInfo(message = "Bu kolye kayıp olarak işaretlendi. Lütfen Neckplace destek ile iletişime geçin."),
                ),
            )

            "NP-SIM-LOCKED-001" -> successOutcome(
                serial = serial,
                chipType = request.payload.chipType,
                status = NecklaceStatus.LOCKED,
                action = ScanAction.LOCKED,
                hasPairGroup = false,
            )

            else -> {
                if (!serial.startsWith("NP-")) {
                    NecklaceResult.Failure(NecklaceError.InvalidTag("Doğrulanmamış Neckplace seri numarası."))
                } else {
                    successOutcome(
                        serial = serial,
                        chipType = request.payload.chipType,
                        status = if (serial in claimedSerials) NecklaceStatus.ACTIVE else NecklaceStatus.UNCLAIMED,
                        action = if (serial in claimedSerials) ScanAction.SELF_ACTIONS else ScanAction.CLAIM_WIZARD,
                        hasPairGroup = false,
                    )
                }
            }
        }
    }

    override suspend fun verifyAndClaim(
        request: TagVerificationRequest,
        nickname: String?,
    ): NecklaceResult<ClaimResult> {
        val serial = request.payload.serialNo
        if (!serial.startsWith("NP-")) {
            return NecklaceResult.Failure(NecklaceError.InvalidTag("Doğrulanmamış Neckplace etiketi."))
        }
        if (serial in claimedSerials) {
            return NecklaceResult.Failure(NecklaceError.AlreadyClaimed("Bu kolye başka bir hesaba kayıtlı."))
        }
        if (serial == "NP-SIM-LOCKED-001") {
            return NecklaceResult.Failure(NecklaceError.NecklaceLocked("Bu kolye dondurulmuş durumda."))
        }

        claimedSerials.add(serial)
        scanCounts[serial] = 1
        val isPair = serial == "NP-SIM-PAIR-001"
        return NecklaceResult.Success(
            ClaimResult(
                necklace = Necklace(
                    serialNo = serial,
                    chipType = request.payload.chipType,
                    modelCode = if (isPair) "PAIR_SET_GOLD_V1" else "SILVER_HEART_V1",
                    pairGroupId = if (isPair) "PG-SIM-0042" else null,
                    ownerUid = currentUid,
                    status = NecklaceStatus.ACTIVE,
                    nickname = nickname,
                    scanCount = 1,
                ),
                pairCandidate = PairCandidate(
                    mateClaimed = isPair,
                    canStartPairRitual = isPair,
                ),
            ),
        )
    }

    private fun successOutcome(
        serial: String,
        chipType: ChipType,
        status: NecklaceStatus,
        action: ScanAction,
        hasPairGroup: Boolean,
    ): NecklaceResult<ScanOutcome> = NecklaceResult.Success(
        ScanOutcome(
            action = action,
            necklace = ScannedNecklaceSummary(
                serialNo = serial,
                modelCode = if (hasPairGroup) "PAIR_SET_GOLD_V1" else "SILVER_HEART_V1",
                chipType = chipType,
                status = status,
                hasPairGroup = hasPairGroup,
            ),
        ),
    )
}
