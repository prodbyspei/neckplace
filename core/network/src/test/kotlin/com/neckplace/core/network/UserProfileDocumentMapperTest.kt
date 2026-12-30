package com.neckplace.core.network

import com.neckplace.core.model.Mood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class UserProfileDocumentMapperTest {
    private val sentinelTime = "SERVER_TIME"

    @Test
    fun createUserPayloadMatchesFirestoreRulesExactly() {
        val doc = UserProfileDocumentMapper.buildCreateUserDocument(
            uid = "uid-123",
            displayName = " Deniz Yılmaz ",
            photoUrl = "   ",
            mood = Mood.LOVE,
            serverTimestamp = sentinelTime,
        )
        assertEquals(
            setOf("uid", "displayName", "mood", "moodUpdatedAt", "coupleId", "createdAt", "updatedAt"),
            doc.keys,
        )
        assertEquals("Deniz Yılmaz", doc["displayName"])
        assertEquals("", doc["coupleId"])
        assertEquals(sentinelTime, doc["createdAt"])
        assertEquals(sentinelTime, doc["updatedAt"])
        assertEquals(sentinelTime, doc["moodUpdatedAt"])
        assertFalse(doc.containsKey("photoUrl"))
    }

    @Test
    fun updateUserPayloadOmitsImmutableFieldsAndValidatesHttpsPhoto() {
        val doc = UserProfileDocumentMapper.buildUpdateUserDocument(
            displayName = "Deniz",
            photoUrl = "https://example.com/avatar.jpg",
            mood = Mood.HAPPY,
            includeMoodUpdatedAt = true,
            serverTimestamp = sentinelTime,
        )
        assertFalse(doc.containsKey("uid"))
        assertFalse(doc.containsKey("coupleId"))
        assertFalse(doc.containsKey("createdAt"))
        assertEquals("https://example.com/avatar.jpg", doc["photoUrl"])
        assertEquals(sentinelTime, doc["moodUpdatedAt"])
        assertEquals(sentinelTime, doc["updatedAt"])
    }

    @Test
    fun createPrivatePayloadOmitsInvalidEmailAndMatchesAllowedKeys() {
        val doc = UserProfileDocumentMapper.buildCreateUserPrivateDocument(
            uid = "uid-123",
            email = "not-an-email",
            locale = AppLocale.TR,
            biometricLockEnabled = false,
            serverTimestamp = sentinelTime,
        )
        assertEquals(setOf("uid", "locale", "biometricLockEnabled", "createdAt", "updatedAt"), doc.keys)
        assertEquals("tr", doc["locale"])
        assertEquals(false, doc["biometricLockEnabled"])

        val validDoc = UserProfileDocumentMapper.buildCreateUserPrivateDocument(
            uid = "uid-123",
            email = "deniz@neckplace.app",
            locale = AppLocale.EN,
            biometricLockEnabled = true,
            serverTimestamp = sentinelTime,
        )
        assertEquals("deniz@neckplace.app", validDoc["email"])
        assertEquals("en", validDoc["locale"])
    }

    @Test
    fun validatorsEnforceDisplayNameAndHttpsUrlConstraints() {
        assertNotNull(UserProfileDocumentMapper.validateDisplayName("   "))
        assertNotNull(UserProfileDocumentMapper.validateDisplayName("a".repeat(101)))
        assertNull(UserProfileDocumentMapper.validateDisplayName("Deniz"))

        assertNotNull(UserProfileDocumentMapper.validateOptionalPhotoUrl("http://insecure.example/a.png"))
        assertNull(UserProfileDocumentMapper.validateOptionalPhotoUrl(""))
        assertNull(UserProfileDocumentMapper.validateOptionalPhotoUrl("https://cdn.neckplace.app/u/1.png"))
    }

    @Test
    fun extractsInitialsSafely() {
        assertEquals("DY", UserProfileDocumentMapper.extractInitials("Deniz Yılmaz"))
        assertEquals("DE", UserProfileDocumentMapper.extractInitials("Deniz"))
        assertEquals("NP", UserProfileDocumentMapper.extractInitials("   "))
    }
}
