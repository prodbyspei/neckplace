package com.neckplace.core.network

import com.neckplace.core.model.PulseType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationContractTest {
    @Test
    fun allNotificationChannelIdsAreUniqueAndNonBlank() {
        val ids = NotificationCategory.entries.map { it.channelId }
        assertEquals(ids.size, ids.toSet().size)
        ids.forEach { assert(it.isNotBlank()) }
    }

    @Test
    fun sanitizesFcmTokenWithinFirestoreMaxLength() {
        assertNull(NotificationContract.sanitizeFcmToken(null))
        assertNull(NotificationContract.sanitizeFcmToken("   "))
        assertNull(NotificationContract.sanitizeFcmToken("a".repeat(NotificationContract.MAX_FCM_TOKEN_LENGTH + 1)))
        val valid = "fcm_token_sample_123"
        assertEquals(valid, NotificationContract.sanitizeFcmToken("  $valid  "))

        val update = NotificationContract.buildFcmTokenUpdate(valid, "SERVER_TIME")
        assertEquals(setOf("fcmToken", "updatedAt"), update.keys)
        assertEquals(valid, update["fcmToken"])
        assertEquals("SERVER_TIME", update["updatedAt"])
    }

    @Test
    fun parsesPulseFcmPayloadWithTurkishDefaults() {
        val payload = NotificationContract.parseFcmData(
            data = mapOf("type" to "HEARTBEAT"),
        )
        assertEquals(NotificationCategory.PULSE, payload.category)
        assertEquals(PulseType.HEARTBEAT, payload.pulseType)
        assertEquals("biz", payload.targetRoute)
        assertEquals("Partnerinden Kalp Atışı", payload.title)
    }

    @Test
    fun enforcesRouteAllowlistAndNeckplaceDeepLinkOrigin() {
        val payload = NotificationContract.parseFcmData(
            data = mapOf(
                "category" to "NOTES",
                "title" to "Sürpriz Not",
                "body" to "Açmak için dokun",
                "route" to "evil_external_screen",
                "deepLink" to "https://evil.example.com/phish",
            ),
        )
        assertEquals(NotificationCategory.NOTES, payload.category)
        assertEquals("anilar", payload.targetRoute)
        assertNull(payload.deepLinkUri)

        val validLink = NotificationContract.parseFcmData(
            data = mapOf(
                "category" to "PAIRING",
                "route" to "kolyem",
                "deepLink" to "https://neckplace.app/pair?code=123456",
            ),
        )
        assertEquals("kolyem", validLink.targetRoute)
        assertEquals("https://neckplace.app/pair?code=123456", validLink.deepLinkUri)
    }
}
