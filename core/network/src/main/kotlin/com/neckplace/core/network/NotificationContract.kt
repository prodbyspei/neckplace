package com.neckplace.core.network

import com.neckplace.core.model.PulseType

enum class NotificationCategory(
    val channelId: String,
    val titleTr: String,
    val descriptionTr: String,
    val defaultRoute: String,
) {
    PULSE(
        channelId = "neckplace_pulse",
        titleTr = "Kalp Atışı & Dokunuş",
        descriptionTr = "Partnerinden gelen titreşim ve kalp atışı bildirimleri",
        defaultRoute = "biz",
    ),
    NOTES(
        channelId = "neckplace_notes",
        titleTr = "Gizli Notlar & Kapsüller",
        descriptionTr = "Yeni gizli not ve açılan zaman kapsülü bildirimleri",
        defaultRoute = "anilar",
    ),
    PAIRING(
        channelId = "neckplace_pairing",
        titleTr = "Eşleşme & Kolye",
        descriptionTr = "Çift eşleşmesi ve kolye güvenlik uyarıları",
        defaultRoute = "kolyem",
    ),
    REMINDERS(
        channelId = "neckplace_reminders",
        titleTr = "Özel Günler & Günlük Soru",
        descriptionTr = "Yıldönümü ve günlük soru hatırlatmaları",
        defaultRoute = "biz",
    ),
}

data class IncomingNotificationPayload(
    val category: NotificationCategory,
    val title: String,
    val body: String,
    val targetRoute: String,
    val pulseType: PulseType? = null,
    val deepLinkUri: String? = null,
)

/**
 * Pure Kotlin contract for FCM tokens, notification channels, and allowlisted deep-link routing.
 * Aligned strictly with `firestore.rules` (`fcmToken` max length 512 on `/users_private/{uid}`).
 */
object NotificationContract {
    const val MAX_FCM_TOKEN_LENGTH = 512
    const val EXTRA_ROUTE = "neckplace_route"
    const val EXTRA_PULSE_TYPE = "neckplace_pulse_type"
    const val EXTRA_DEEP_LINK = "neckplace_deep_link"

    private const val ALLOWED_DEEP_LINK_PREFIX = "https://neckplace.app/"
    private val ALLOWED_ROUTES = setOf("biz", "kolyem", "anilar", "ayarlar", "scan", "profil")

    fun sanitizeFcmToken(rawToken: String?): String? {
        val clean = rawToken?.trim().orEmpty()
        if (clean.isEmpty() || clean.length > MAX_FCM_TOKEN_LENGTH) return null
        return clean
    }

    fun buildFcmTokenUpdate(
        token: String,
        serverTimestamp: Any,
    ): Map<String, Any> = linkedMapOf(
        "fcmToken" to token,
        "updatedAt" to serverTimestamp,
    )

    fun resolveCategory(rawType: String?): NotificationCategory = when (rawType?.trim()?.uppercase()) {
        "PULSE", "HEARTBEAT", "MISS_YOU", "HUG", "THINKING" -> NotificationCategory.PULSE
        "NOTE", "NOTES", "CAPSULE", "MEMORY", "TIMELINE" -> NotificationCategory.NOTES
        "PAIR", "PAIRING", "NECKLACE", "LOST", "SECURITY" -> NotificationCategory.PAIRING
        "REMINDER", "REMINDERS", "DAILY_QUESTION", "ANNIVERSARY" -> NotificationCategory.REMINDERS
        else -> NotificationCategory.PULSE
    }

    fun resolveAllowedRoute(rawRoute: String?, fallback: String): String {
        val clean = rawRoute?.trim()?.lowercase().orEmpty()
        return if (clean in ALLOWED_ROUTES) clean else fallback
    }

    fun sanitizeDeepLinkUri(rawUri: String?): String? {
        val clean = rawUri?.trim().orEmpty()
        return if (clean.startsWith(ALLOWED_DEEP_LINK_PREFIX) && clean.length <= 2048) clean else null
    }

    fun parseFcmData(
        data: Map<String, String>,
        fallbackTitle: String? = null,
        fallbackBody: String? = null,
    ): IncomingNotificationPayload {
        val category = resolveCategory(data["category"] ?: data["type"])
        val pulseType = PulseType.entries.firstOrNull {
            it.name.equals(data["pulseType"] ?: data["type"], ignoreCase = true)
        }
        val title = (data["title"] ?: fallbackTitle)?.trim()?.takeIf { it.isNotEmpty() }
            ?: defaultTitleFor(category, pulseType)
        val body = (data["body"] ?: fallbackBody)?.trim()?.takeIf { it.isNotEmpty() }
            ?: defaultBodyFor(category, pulseType)
        val route = resolveAllowedRoute(data["route"], category.defaultRoute)
        val deepLink = sanitizeDeepLinkUri(data["deepLink"])

        return IncomingNotificationPayload(
            category = category,
            title = title,
            body = body,
            targetRoute = route,
            pulseType = pulseType,
            deepLinkUri = deepLink,
        )
    }

    private fun defaultTitleFor(category: NotificationCategory, pulseType: PulseType?): String =
        when (category) {
            NotificationCategory.PULSE ->
                pulseType?.let { "Partnerinden ${PulseDocumentMapper.displayLabelTr(it)}" }
                    ?: "Neckplace Dokunuş"
            NotificationCategory.NOTES -> "Yeni Gizli Not"
            NotificationCategory.PAIRING -> "Neckplace Eşleşme"
            NotificationCategory.REMINDERS -> "Neckplace Hatırlatma"
        }

    private fun defaultBodyFor(category: NotificationCategory, pulseType: PulseType?): String =
        when (category) {
            NotificationCategory.PULSE ->
                pulseType?.let { PulseDocumentMapper.descriptionTr(it) }
                    ?: "Hissetmek için bildirime dokun."
            NotificationCategory.NOTES -> "Kolyeni yaklaştırarak veya uygulamayı açarak gör."
            NotificationCategory.PAIRING -> "Kolye veya eşleşme durumunu görüntülemek için dokun."
            NotificationCategory.REMINDERS -> "Bugünkü özel anınıza göz at."
        }
}
