package com.neckplace.core.network

import com.neckplace.core.model.Mood
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.UserProfile

enum class AppLocale(val code: String, val label: String) {
    TR("tr", "Türkçe"),
    EN("en", "English");

    companion object {
        fun fromCode(code: String?): AppLocale =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: TR
    }
}

data class UserPrivateSettings(
    val uid: String,
    val email: String? = null,
    val locale: AppLocale = AppLocale.TR,
    val biometricLockEnabled: Boolean = false,
)

/**
 * Builds strict `/users/{uid}` and `/users_private/{uid}` payloads aligned 1:1 with
 * `firestore.rules` (no extra keys, no empty/null optional URLs, immutable fields protected).
 */
object UserProfileDocumentMapper {
    const val MIN_DISPLAY_NAME_LENGTH = 1
    const val MAX_DISPLAY_NAME_LENGTH = 100

    private val HTTPS_URL_REGEX = Regex(
        "^https://[A-Za-z0-9.-]+(:[0-9]+)?(/[A-Za-z0-9._~:?#@!$&'()*+,;=%/-]*)?$",
    )
    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9][A-Za-z0-9._%+-]*@[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?([.][A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?)*[.][A-Za-z]{2,}$",
    )

    fun validateDisplayName(rawName: String): NecklaceError? {
        val clean = rawName.trim()
        return when {
            clean.length < MIN_DISPLAY_NAME_LENGTH ->
                NecklaceError.InvalidRequest("Lütfen bir görünen ad gir.")
            clean.length > MAX_DISPLAY_NAME_LENGTH ->
                NecklaceError.InvalidRequest("Görünen ad en fazla 100 karakter olabilir.")
            else -> null
        }
    }

    fun sanitizeHttpsUrl(rawUrl: String?): String? {
        val clean = rawUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (clean.length !in 10..2048 || !HTTPS_URL_REGEX.matches(clean)) return null
        return clean
    }

    fun validateOptionalPhotoUrl(rawUrl: String?): NecklaceError? {
        val clean = rawUrl?.trim().orEmpty()
        if (clean.isEmpty()) return null
        return if (sanitizeHttpsUrl(clean) == null) {
            NecklaceError.InvalidRequest("Profil fotoğrafı bağlantısı geçerli bir https:// adresi olmalı.")
        } else {
            null
        }
    }

    fun sanitizeEmail(rawEmail: String?): String? {
        val clean = rawEmail?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (clean.length > 320 || clean.contains("..") || !EMAIL_REGEX.matches(clean)) return null
        return clean
    }

    fun buildCreateUserDocument(
        uid: String,
        displayName: String,
        photoUrl: String?,
        mood: Mood,
        serverTimestamp: Any,
    ): Map<String, Any> {
        val map = linkedMapOf<String, Any>(
            "uid" to uid.trim(),
            "displayName" to displayName.trim(),
            "mood" to mood.name,
            "moodUpdatedAt" to serverTimestamp,
            "coupleId" to "",
            "createdAt" to serverTimestamp,
            "updatedAt" to serverTimestamp,
        )
        sanitizeHttpsUrl(photoUrl)?.let { map["photoUrl"] = it }
        return map
    }

    fun buildUpdateUserDocument(
        displayName: String,
        photoUrl: String?,
        mood: Mood,
        includeMoodUpdatedAt: Boolean,
        serverTimestamp: Any,
    ): Map<String, Any> {
        val map = linkedMapOf<String, Any>(
            "displayName" to displayName.trim(),
            "mood" to mood.name,
            "updatedAt" to serverTimestamp,
        )
        if (includeMoodUpdatedAt) {
            map["moodUpdatedAt"] = serverTimestamp
        }
        sanitizeHttpsUrl(photoUrl)?.let { map["photoUrl"] = it }
        return map
    }

    fun buildCreateUserPrivateDocument(
        uid: String,
        email: String?,
        locale: AppLocale,
        biometricLockEnabled: Boolean,
        serverTimestamp: Any,
    ): Map<String, Any> {
        val map = linkedMapOf<String, Any>(
            "uid" to uid.trim(),
            "locale" to locale.code,
            "biometricLockEnabled" to biometricLockEnabled,
            "createdAt" to serverTimestamp,
            "updatedAt" to serverTimestamp,
        )
        sanitizeEmail(email)?.let { map["email"] = it }
        return map
    }

    fun buildUpdateUserPrivateDocument(
        locale: AppLocale,
        biometricLockEnabled: Boolean,
        serverTimestamp: Any,
    ): Map<String, Any> = linkedMapOf(
        "locale" to locale.code,
        "biometricLockEnabled" to biometricLockEnabled,
        "updatedAt" to serverTimestamp,
    )

    fun mapToUserProfile(data: Map<String, Any?>, fallbackUid: String): UserProfile {
        val uid = (data["uid"] as? String)?.takeIf { it.isNotBlank() } ?: fallbackUid
        val displayName = (data["displayName"] as? String)?.takeIf { it.isNotBlank() }
            ?: "Neckplace Kullanıcısı"
        val photoUrl = sanitizeHttpsUrl(data["photoUrl"] as? String)
        val moodName = data["mood"] as? String
        val mood = Mood.entries.firstOrNull { it.name == moodName } ?: Mood.NONE
        val coupleId = (data["coupleId"] as? String).orEmpty()
        return UserProfile(
            uid = uid,
            displayName = displayName,
            photoUrl = photoUrl,
            mood = mood,
            coupleId = coupleId,
        )
    }

    fun mapToPrivateSettings(data: Map<String, Any?>, fallbackUid: String): UserPrivateSettings {
        val uid = (data["uid"] as? String)?.takeIf { it.isNotBlank() } ?: fallbackUid
        val email = sanitizeEmail(data["email"] as? String)
        val locale = AppLocale.fromCode(data["locale"] as? String)
        val biometric = data["biometricLockEnabled"] as? Boolean ?: false
        return UserPrivateSettings(
            uid = uid,
            email = email,
            locale = locale,
            biometricLockEnabled = biometric,
        )
    }

    fun extractInitials(displayName: String): String {
        val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "NP"
            parts.size == 1 -> parts.first().take(2).uppercase()
            else -> "${parts.first().first()}${parts.last().first()}".uppercase()
        }
    }
}
