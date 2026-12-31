package com.neckplace.core.network

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.neckplace.core.model.Mood
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.UserProfile
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Syncs `/users/{uid}` (PII-free public profile shared only with active couple partner)
 * and `/users_private/{uid}` (owner-only email, locale, biometric setting) on `neckplace-db`.
 */
@Singleton
class FirestoreUserRepository @Inject constructor(
    private val firebaseRuntime: FirebaseRuntime,
) {
    private var cachedLocalProfile: UserProfile? = null
    private var cachedLocalSettings: UserPrivateSettings? = null

    val isRemoteAvailable: Boolean
        get() = firebaseRuntime.firestore != null

    fun observeUserWithMoodMeta(uid: String?): Flow<UserMoodObservation?> {
        val cleanUid = uid?.trim().orEmpty()
        val db = firebaseRuntime.firestore
        if (db == null || cleanUid.isEmpty() || cleanUid == "partner_debug_demo") {
            return flowOf(cachedLocalProfile?.takeIf { it.uid == cleanUid }?.let { UserMoodObservation(it) })
        }
        return callbackFlow {
            val reg = db.collection(COLLECTION_USERS)
                .document(cleanUid)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        trySend(null)
                        return@addSnapshotListener
                    }
                    val data = snap?.data
                    if (data != null) {
                        val profile = UserProfileDocumentMapper.mapToUserProfile(data, cleanUid)
                        val moodUpdatedAt = (data["moodUpdatedAt"] as? Timestamp)?.toDate()?.time
                        trySend(UserMoodObservation(profile = profile, moodUpdatedAtMillis = moodUpdatedAt))
                    } else {
                        trySend(null)
                    }
                }
            awaitClose { reg.remove() }
        }
    }

    fun observeUserProfile(uid: String?): Flow<UserProfile?> =
        observeUserWithMoodMeta(uid).map { it?.profile }

    suspend fun loadUserProfile(uid: String): NecklaceResult<UserProfile?> {
        val db = firebaseRuntime.firestore
            ?: return NecklaceResult.Success(cachedLocalProfile?.takeIf { it.uid == uid })
        return try {
            val snap = db.collection(COLLECTION_USERS).document(uid).get().await()
            val profile = snap.data?.let { UserProfileDocumentMapper.mapToUserProfile(it, uid) }
            cachedLocalProfile = profile
            NecklaceResult.Success(profile)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toFirestoreError())
        }
    }

    suspend fun loadPrivateSettings(uid: String): NecklaceResult<UserPrivateSettings?> {
        val db = firebaseRuntime.firestore
            ?: return NecklaceResult.Success(cachedLocalSettings?.takeIf { it.uid == uid })
        return try {
            val snap = db.collection(COLLECTION_USERS_PRIVATE).document(uid).get().await()
            val settings = snap.data?.let { UserProfileDocumentMapper.mapToPrivateSettings(it, uid) }
            cachedLocalSettings = settings
            NecklaceResult.Success(settings)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toFirestoreError())
        }
    }

    suspend fun saveProfile(
        uid: String,
        email: String?,
        displayName: String,
        photoUrl: String?,
        mood: Mood,
        locale: AppLocale,
        biometricLockEnabled: Boolean,
        isInitialCreate: Boolean,
    ): NecklaceResult<UserProfile> {
        UserProfileDocumentMapper.validateDisplayName(displayName)?.let {
            return NecklaceResult.Failure(it)
        }
        UserProfileDocumentMapper.validateOptionalPhotoUrl(photoUrl)?.let {
            return NecklaceResult.Failure(it)
        }

        val cleanName = displayName.trim()
        val cleanPhoto = UserProfileDocumentMapper.sanitizeHttpsUrl(photoUrl)
        val effectiveEmail = email ?: firebaseRuntime.auth?.currentUser?.email
        val optimisticProfile = UserProfile(
            uid = uid,
            displayName = cleanName,
            photoUrl = cleanPhoto,
            mood = mood,
            coupleId = cachedLocalProfile?.takeIf { it.uid == uid }?.coupleId.orEmpty(),
        )
        val optimisticSettings = UserPrivateSettings(
            uid = uid,
            email = UserProfileDocumentMapper.sanitizeEmail(effectiveEmail),
            locale = locale,
            biometricLockEnabled = biometricLockEnabled,
        )

        val db = firebaseRuntime.firestore
        if (db == null) {
            cachedLocalProfile = optimisticProfile
            cachedLocalSettings = optimisticSettings
            return NecklaceResult.Success(optimisticProfile)
        }

        return try {
            val serverTime = FieldValue.serverTimestamp()
            val userRef = db.collection(COLLECTION_USERS).document(uid)
            val privateRef = db.collection(COLLECTION_USERS_PRIVATE).document(uid)
            val batch = db.batch()
            if (isInitialCreate) {
                batch.set(
                    userRef,
                    UserProfileDocumentMapper.buildCreateUserDocument(
                        uid = uid,
                        displayName = cleanName,
                        photoUrl = cleanPhoto,
                        mood = mood,
                        serverTimestamp = serverTime,
                    ),
                )
                batch.set(
                    privateRef,
                    UserProfileDocumentMapper.buildCreateUserPrivateDocument(
                        uid = uid,
                        email = effectiveEmail,
                        locale = locale,
                        biometricLockEnabled = biometricLockEnabled,
                        serverTimestamp = serverTime,
                    ),
                )
            } else {
                batch.update(
                    userRef,
                    UserProfileDocumentMapper.buildUpdateUserDocument(
                        displayName = cleanName,
                        photoUrl = cleanPhoto,
                        mood = mood,
                        includeMoodUpdatedAt = true,
                        serverTimestamp = serverTime,
                    ),
                )
                batch.update(
                    privateRef,
                    UserProfileDocumentMapper.buildUpdateUserPrivateDocument(
                        locale = locale,
                        biometricLockEnabled = biometricLockEnabled,
                        serverTimestamp = serverTime,
                    ),
                )
            }
            batch.commit().await()
            cachedLocalProfile = optimisticProfile
            cachedLocalSettings = optimisticSettings
            NecklaceResult.Success(optimisticProfile)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toFirestoreError())
        }
    }

    suspend fun updateMood(
        uid: String,
        mood: Mood,
    ): NecklaceResult<Unit> {
        cachedLocalProfile = cachedLocalProfile?.let { existing ->
            if (existing.uid == uid) existing.copy(mood = mood) else existing
        }
        val db = firebaseRuntime.firestore
        if (db == null || uid.isBlank() || uid == "debug-preview-user") {
            return NecklaceResult.Success(Unit)
        }
        return try {
            db.collection(COLLECTION_USERS)
                .document(uid)
                .update(MoodSyncMapper.buildMoodUpdate(mood, FieldValue.serverTimestamp()))
                .await()
            NecklaceResult.Success(Unit)
        } catch (t: FirebaseFirestoreException) {
            if (t.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                NecklaceResult.Success(Unit)
            } else {
                NecklaceResult.Failure(t.toFirestoreError())
            }
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toFirestoreError())
        }
    }

    suspend fun updateFcmToken(
        uid: String,
        rawToken: String,
    ): NecklaceResult<Unit> {
        val cleanToken = NotificationContract.sanitizeFcmToken(rawToken)
            ?: return NecklaceResult.Failure(
                NecklaceError.InvalidRequest("Geçersiz bildirim anahtarı (FCM token)."),
            )
        val db = firebaseRuntime.firestore
        if (db == null || uid.isBlank() || uid == "debug-preview-user") {
            return NecklaceResult.Success(Unit)
        }
        return try {
            db.collection(COLLECTION_USERS_PRIVATE)
                .document(uid)
                .update(NotificationContract.buildFcmTokenUpdate(cleanToken, FieldValue.serverTimestamp()))
                .await()
            NecklaceResult.Success(Unit)
        } catch (t: FirebaseFirestoreException) {
            if (t.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                NecklaceResult.Success(Unit)
            } else {
                NecklaceResult.Failure(t.toFirestoreError())
            }
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toFirestoreError())
        }
    }

    suspend fun updateBiometricLock(
        uid: String,
        enabled: Boolean,
    ): NecklaceResult<Unit> {
        cachedLocalSettings = cachedLocalSettings?.let { existing ->
            if (existing.uid == uid) existing.copy(biometricLockEnabled = enabled) else existing
        }
        val db = firebaseRuntime.firestore
        if (db == null || uid.isBlank() || uid == "debug-preview-user") {
            return NecklaceResult.Success(Unit)
        }
        return try {
            db.collection(COLLECTION_USERS_PRIVATE)
                .document(uid)
                .update(
                    mapOf(
                        "biometricLockEnabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            NecklaceResult.Success(Unit)
        } catch (t: FirebaseFirestoreException) {
            if (t.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                NecklaceResult.Success(Unit)
            } else {
                NecklaceResult.Failure(t.toFirestoreError())
            }
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toFirestoreError())
        }
    }

    /**
     * Deletes owner `/users_private/{uid}` and `/users/{uid}` documents in a single batch.
     * Strictly mirrors `firestore.rules`: `/users/{uid}` can only be deleted once `coupleId == ''`.
     */
    suspend fun deleteUserDocuments(
        uid: String,
        isPaired: Boolean,
    ): NecklaceResult<Unit> {
        if (!SecurityAndPrivacyPolicy.canDeleteAccountDirectly(isPaired)) {
            return NecklaceResult.Failure(
                NecklaceError.InvalidRequest(
                    "Hesabını silmeden önce 'Veri Dışa Aktar & Bağ Yönetimi' üzerinden çift bağını arşivlemelisin.",
                ),
            )
        }
        val db = firebaseRuntime.firestore
        if (db == null || uid.isBlank() || uid == "debug-preview-user") {
            cachedLocalProfile = null
            cachedLocalSettings = null
            return NecklaceResult.Success(Unit)
        }
        return try {
            val userRef = db.collection(COLLECTION_USERS).document(uid)
            val privateRef = db.collection(COLLECTION_USERS_PRIVATE).document(uid)
            val userSnap = userRef.get().await()
            if (userSnap.exists()) {
                val remoteCoupleId = (userSnap.getString("coupleId") ?: "").trim()
                if (remoteCoupleId.isNotEmpty()) {
                    return NecklaceResult.Failure(
                        NecklaceError.InvalidRequest(
                            "Hesabın aktif bir çifte bağlı görünüyor. Önce çift bağını arşivlemelisin.",
                        ),
                    )
                }
            }
            val privateSnap = privateRef.get().await()
            if (userSnap.exists() || privateSnap.exists()) {
                val batch = db.batch()
                if (privateSnap.exists()) batch.delete(privateRef)
                if (userSnap.exists()) batch.delete(userRef)
                batch.commit().await()
            }
            cachedLocalProfile = null
            cachedLocalSettings = null
            NecklaceResult.Success(Unit)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toFirestoreError())
        }
    }

    private fun Throwable.toFirestoreError(): NecklaceError = when (this) {
        is FirebaseFirestoreException -> when (code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                NecklaceError.PermissionDenied("Profil kaydı için Firestore izni reddedildi.")
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                NecklaceError.NetworkUnavailable("İnternet bağlantısı sağlanamadı, tekrar dene.")
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                NecklaceError.Unauthenticated("Devam etmek için yeniden giriş yapmalısın.")
            else -> NecklaceError.InternalError(
                message?.takeIf { it.isNotBlank() } ?: "Profil kaydedilirken bir hata oluştu.",
            )
        }
        else -> NecklaceError.InternalError(
            message?.takeIf { it.isNotBlank() } ?: "Profil kaydedilirken beklenmeyen bir hata oluştu.",
        )
    }

    companion object {
        const val COLLECTION_USERS = "users"
        const val COLLECTION_USERS_PRIVATE = "users_private"
    }
}
