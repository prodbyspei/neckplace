package com.neckplace.app.ui

import com.neckplace.core.model.ChipType
import com.neckplace.core.model.NecklaceStatus
import java.net.URLEncoder

/**
 * Pure Kotlin rules for Lost & Found mode, privacy warnings, LOCKED necklace freeze,
 * and gift/transfer support requests — aligned with `firestore.rules`.
 */
object LostAndTransferPolicy {
    const val SUPPORT_EMAIL = "destek@neckplace.app"
    const val MAX_LOST_MESSAGE_LENGTH = 300
    const val DEFAULT_LOST_MESSAGE =
        "Bu Neckplace kolye kayıp olarak işaretlendi. Güvenli teslim için lütfen Neckplace destek ile iletişime geçin."

    val presetLostMessages: List<String> = listOf(
        DEFAULT_LOST_MESSAGE,
        "Bu kolye benim için çok değerli. Lütfen Neckplace destek ekibi üzerinden ulaşın.",
    )

    private val EMAIL_LIKE_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val PHONE_LIKE_REGEX = Regex("(\\+?\\d[\\d\\s()-]{7,}\\d)")

    fun canOwnerEditPreferences(status: NecklaceStatus): Boolean =
        status == NecklaceStatus.ACTIVE || status == NecklaceStatus.LOST

    fun validateLostMessage(raw: String): String? = when {
        raw.trim().length > MAX_LOST_MESSAGE_LENGTH ->
            "Kayıp mesajı en fazla $MAX_LOST_MESSAGE_LENGTH karakter olabilir."
        else -> null
    }

    fun normalizeLostMessage(raw: String): String? =
        raw.trim().takeIf { it.isNotEmpty() }

    /**
     * Gentle warning so owners avoid exposing phone numbers or email addresses publicly
     * on the Lost & Found screen shown to anyone who taps the necklace.
     */
    fun containsPotentialPersonalInfo(message: String): Boolean {
        val text = message.trim()
        if (text.isEmpty()) return false
        return EMAIL_LIKE_REGEX.containsMatchIn(text) || PHONE_LIKE_REGEX.containsMatchIn(text)
    }

    fun resolveFinderMessage(rawMessage: String?): String =
        rawMessage?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_LOST_MESSAGE

    fun buildSupportMailtoUri(
        subject: String,
        body: String,
    ): String {
        val encodedSubject = URLEncoder.encode(subject, Charsets.UTF_8.name()).replace("+", "%20")
        val encodedBody = URLEncoder.encode(body, Charsets.UTF_8.name()).replace("+", "%20")
        return "mailto:$SUPPORT_EMAIL?subject=$encodedSubject&body=$encodedBody"
    }

    fun buildLostFoundSupportBody(serialNo: String, modelLabel: String): String =
        "Merhaba Neckplace Destek,\n\n" +
            "Kayıp olarak işaretlenmiş bir kolye buldum:\n" +
            "- Seri No: $serialNo\n" +
            "- Model: $modelLabel\n\n" +
            "Teslim konusunda bilgi alabilir miyim?"

    fun buildLockedSupportBody(serialNo: String): String =
        "Merhaba Neckplace Destek,\n\n" +
            "Dondurulmuş (LOCKED) durumdaki kolye hakkında bilgi almak istiyorum:\n" +
            "- Seri No: $serialNo\n"

    fun buildGiftTransferBody(serialNo: String, chipType: ChipType, modelLabel: String): String =
        "Merhaba Neckplace Destek,\n\n" +
            "Aşağıdaki kolyemi hediye/devir kapsamında sıfırlamak istiyorum:\n" +
            "- Seri No: $serialNo\n" +
            "- Model: $modelLabel\n" +
            "- Çip: ${ClaimWizardPolicy.formatChipLabel(chipType)}\n\n" +
            "Hesap doğrulama adımlarını başlatabilir misiniz?"
}
