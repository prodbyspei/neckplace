package com.neckplace.core.network

import com.neckplace.core.model.ChipType
import com.neckplace.core.model.Necklace
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceStatus

/**
 * Pure Kotlin mapper and validator for `/necklaces/{serialNo}` documents, aligned with
 * `firestore.rules` (`nickname <= 60`, `lostMessage <= 300`, owner update keys only).
 */
object NecklaceDocumentMapper {
    const val MAX_NICKNAME_LENGTH = 60
    const val MAX_LOST_MESSAGE_LENGTH = 300

    fun validatePreferences(
        nickname: String?,
        lostMessage: String?,
    ): NecklaceError? {
        val nickLen = nickname?.trim()?.length ?: 0
        if (nickLen > MAX_NICKNAME_LENGTH) {
            return NecklaceError.InvalidRequest("Kolye takma adı en fazla $MAX_NICKNAME_LENGTH karakter olabilir.")
        }
        val msgLen = lostMessage?.trim()?.length ?: 0
        if (msgLen > MAX_LOST_MESSAGE_LENGTH) {
            return NecklaceError.InvalidRequest("Kayıp mesajı en fazla $MAX_LOST_MESSAGE_LENGTH karakter olabilir.")
        }
        return null
    }

    fun buildOwnerPreferencesUpdate(
        nickname: String?,
        lostModeEnabled: Boolean,
        lostMessage: String?,
        serverTimestamp: Any,
        deleteSentinel: Any,
    ): Map<String, Any> {
        val cleanNick = nickname?.trim()?.takeIf { it.isNotEmpty() }
        val cleanLostMsg = lostMessage?.trim()?.takeIf { it.isNotEmpty() }
        return linkedMapOf(
            "nickname" to (cleanNick ?: deleteSentinel),
            "lostModeEnabled" to lostModeEnabled,
            "lostMessage" to (cleanLostMsg ?: deleteSentinel),
            "updatedAt" to serverTimestamp,
        )
    }

    fun mapToNecklace(
        data: Map<String, Any?>,
        fallbackSerial: String,
    ): Necklace {
        val serial = (data["serialNo"] as? String)?.takeIf { it.isNotBlank() } ?: fallbackSerial
        val chipName = data["chipType"] as? String
        val chipType = ChipType.entries.firstOrNull { it.name == chipName?.uppercase() }
            ?: ChipType.NTAG_GENERIC
        val statusName = data["status"] as? String
        val status = NecklaceStatus.entries.firstOrNull { it.name == statusName?.uppercase() }
            ?: NecklaceStatus.UNCLAIMED
        return Necklace(
            serialNo = serial,
            chipType = chipType,
            modelCode = (data["modelCode"] as? String).orEmpty(),
            pairGroupId = (data["pairGroupId"] as? String)?.takeIf { it.isNotBlank() },
            ownerUid = (data["ownerUid"] as? String).orEmpty(),
            status = status,
            nickname = (data["nickname"] as? String)?.takeIf { it.isNotBlank() },
            lostModeEnabled = data["lostModeEnabled"] as? Boolean ?: false,
            lostMessage = (data["lostMessage"] as? String)?.takeIf { it.isNotBlank() },
            scanCount = (data["scanCount"] as? Number)?.toInt() ?: 0,
        )
    }
}
