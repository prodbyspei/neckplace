package com.neckplace.core.network

import android.net.Uri
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.neckplace.core.model.AuthRepository
import com.neckplace.core.model.Mood
import com.neckplace.core.model.NecklaceError
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.UserProfile
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await

/**
 * Pure Kotlin mapper translating Firebase Auth error codes into domain [NecklaceError] values.
 * Tested directly on the JVM without requiring Android or Firebase runtime classes.
 */
object FirebaseAuthErrorMapper {
    fun map(
        errorCode: String?,
        rawMessage: String?,
        isNetworkError: Boolean = false,
    ): NecklaceError {
        if (isNetworkError) {
            return NecklaceError.NetworkUnavailable("İnternet bağlantını kontrol edip tekrar dene.")
        }
        return when (errorCode?.trim()?.uppercase()) {
            "ERROR_NETWORK_REQUEST_FAILED" ->
                NecklaceError.NetworkUnavailable("İnternet bağlantını kontrol edip tekrar dene.")
            "ERROR_INVALID_CREDENTIAL",
            "ERROR_INVALID_ID_TOKEN",
            "ERROR_MALFORMED_TOKEN",
            -> NecklaceError.InvalidRequest("Google oturum belirteci doğrulanamadı. Lütfen tekrar dene.")
            "ERROR_USER_DISABLED" ->
                NecklaceError.PermissionDenied("Bu hesap devre dışı bırakılmış.")
            "ERROR_REQUIRES_RECENT_LOGIN" ->
                NecklaceError.Unauthenticated("Bu işlem için yeniden giriş yapman gerekiyor.")
            "ERROR_TOO_MANY_REQUESTS" ->
                NecklaceError.RateLimited("Çok fazla deneme yapıldı. Lütfen biraz bekleyip tekrar dene.")
            "ERROR_USER_NOT_FOUND" ->
                NecklaceError.NotFound("Hesap bulunamadı.")
            else -> NecklaceError.InternalError(
                message = rawMessage?.takeIf { it.isNotBlank() }
                    ?: "Giriş sırasında beklenmeyen bir hata oluştu.",
            )
        }
    }
}

/**
 * Production [AuthRepository] backed by Firebase Authentication.
 * Safely emits `null` and returns typed failures when `google-services.json` is absent
 * (e.g., public CI or unconfigured local preview builds).
 */
@Singleton
class FirebaseAuthRepository @Inject constructor(
    private val firebaseRuntime: FirebaseRuntime,
) : AuthRepository {
    private val localMoodOverride = MutableStateFlow<Mood?>(null)
    private val profileVersion = MutableStateFlow(0)

    private val authStateFlow: Flow<UserProfile?> = callbackFlow {
        val auth = firebaseRuntime.auth
        if (auth == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val listener = FirebaseAuth.AuthStateListener { instance ->
            trySend(instance.currentUser?.toUserProfile())
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser?.toUserProfile())
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override val currentUser: Flow<UserProfile?> = if (firebaseRuntime.auth == null) {
        flowOf(null)
    } else {
        combine(authStateFlow, localMoodOverride, profileVersion) { user, moodOverride, _ ->
            val freshUser = firebaseRuntime.auth?.currentUser?.toUserProfile(moodOverride)
            freshUser ?: user?.copy(mood = moodOverride ?: user.mood)
        }
    }

    override suspend fun signInWithGoogle(idToken: String): NecklaceResult<UserProfile> {
        val cleanToken = idToken.trim()
        if (cleanToken.isEmpty()) {
            return NecklaceResult.Failure(
                NecklaceError.InvalidRequest("Google oturum belirteci boş olamaz."),
            )
        }
        val auth = firebaseRuntime.auth ?: return NecklaceResult.Failure(
            NecklaceError.InternalError(
                "Firebase bağlantısı henüz yapılandırılmadı (google-services.json eksik).",
            ),
        )
        return try {
            val credential = GoogleAuthProvider.getCredential(cleanToken, null)
            val result = auth.signInWithCredential(credential).await()
            val user = result.user ?: return NecklaceResult.Failure(
                NecklaceError.Unauthenticated("Google oturumu başlatılamadı."),
            )
            NecklaceResult.Success(user.toUserProfile(localMoodOverride.value))
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toNecklaceAuthError())
        }
    }

    override suspend fun updateProfile(
        displayName: String,
        photoUrl: String?,
    ): NecklaceResult<UserProfile> {
        val cleanName = displayName.trim()
        if (cleanName.length < 2) {
            return NecklaceResult.Failure(
                NecklaceError.InvalidRequest("Görünen ad en az 2 karakter olmalıdır."),
            )
        }
        val user = firebaseRuntime.auth?.currentUser ?: return NecklaceResult.Failure(
            NecklaceError.Unauthenticated("Profil güncellemek için önce giriş yapmalısın."),
        )
        return try {
            val request = UserProfileChangeRequest.Builder()
                .setDisplayName(cleanName)
                .apply {
                    if (!photoUrl.isNullOrBlank()) {
                        setPhotoUri(Uri.parse(photoUrl.trim()))
                    }
                }
                .build()
            user.updateProfile(request).await()
            profileVersion.value += 1
            NecklaceResult.Success(user.toUserProfile(localMoodOverride.value))
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toNecklaceAuthError())
        }
    }

    override suspend fun updateMood(mood: Mood): NecklaceResult<Unit> {
        // Full Firestore /users/{uid} sync arrives in Day 15 (#28) / Phase 3.
        localMoodOverride.value = mood
        return NecklaceResult.Success(Unit)
    }

    override suspend fun signOut() {
        localMoodOverride.value = null
        firebaseRuntime.auth?.signOut()
    }

    override suspend fun deleteAccount(releaseNecklaces: Boolean): NecklaceResult<Unit> {
        val user = firebaseRuntime.auth?.currentUser ?: return NecklaceResult.Failure(
            NecklaceError.Unauthenticated("Aktif oturum bulunamadı."),
        )
        return try {
            // Note: Server-side Cloud Run necklace release orchestration is scheduled for Phase 5.
            user.delete().await()
            localMoodOverride.value = null
            NecklaceResult.Success(Unit)
        } catch (t: Throwable) {
            NecklaceResult.Failure(t.toNecklaceAuthError())
        }
    }

    private fun FirebaseUser.toUserProfile(moodOverride: Mood? = null): UserProfile = UserProfile(
        uid = uid,
        displayName = displayName?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_DISPLAY_NAME,
        photoUrl = photoUrl?.toString(),
        mood = moodOverride ?: Mood.NONE,
        coupleId = "",
    )

    private fun Throwable.toNecklaceAuthError(): NecklaceError = when (this) {
        is FirebaseNetworkException -> FirebaseAuthErrorMapper.map(
            errorCode = null,
            rawMessage = message,
            isNetworkError = true,
        )
        is FirebaseAuthException -> FirebaseAuthErrorMapper.map(
            errorCode = errorCode,
            rawMessage = message,
        )
        else -> FirebaseAuthErrorMapper.map(
            errorCode = null,
            rawMessage = message,
        )
    }

    companion object {
        private const val DEFAULT_DISPLAY_NAME = "Neckplace Kullanıcısı"
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkBindingsModule {
    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: FirebaseAuthRepository,
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindNecklaceRepository(
        impl: FirestoreNecklaceRepository,
    ): com.neckplace.core.model.NecklaceRepository
}
