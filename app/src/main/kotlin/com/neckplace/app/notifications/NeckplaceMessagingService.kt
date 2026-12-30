package com.neckplace.app.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.neckplace.core.model.AuthRepository
import com.neckplace.core.network.FirestoreUserRepository
import com.neckplace.core.network.NotificationContract
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/**
 * Handles incoming Firebase Cloud Messaging events and token refreshes.
 * Saves refreshed tokens to `/users_private/{uid}.fcmToken` when a user is signed in.
 */
@AndroidEntryPoint
class NeckplaceMessagingService : FirebaseMessagingService() {
    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    lateinit var userRepository: FirestoreUserRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        serviceScope.launch {
            val uid = runCatching { authRepository.currentUser.firstOrNull()?.uid }.getOrNull()
                ?: return@launch
            userRepository.updateFcmToken(uid, token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val payload = NotificationContract.parseFcmData(
            data = message.data,
            fallbackTitle = message.notification?.title,
            fallbackBody = message.notification?.body,
        )
        NeckplaceNotificationManager(this).showNotification(payload)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
