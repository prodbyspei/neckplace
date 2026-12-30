package com.neckplace.core.network

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class BackendMode {
    CONNECTED,
    LOCAL_PREVIEW,
}

data class FirebaseEnvironment(
    val environmentName: String,
    val databaseId: String,
    val region: String,
    val projectId: String?,
    val apiBaseUrl: String,
    val mode: BackendMode,
) {
    fun statusSummary(): String = when (mode) {
        BackendMode.CONNECTED ->
            "Bağlı ($environmentName) · ${projectId.orEmpty()} · $databaseId · $region"
        BackendMode.LOCAL_PREVIEW ->
            "Yerel Önizleme ($environmentName) · google-services.json eklenmedi · hedef: $databaseId"
    }
}

/**
 * Pure Kotlin resolver so environment detection can be tested on the JVM without FirebaseApp.
 */
object FirebaseEnvironmentResolver {
    fun resolve(
        environmentName: String,
        databaseId: String,
        region: String,
        configuredProjectId: String?,
        apiBaseUrl: String,
    ): FirebaseEnvironment {
        val cleanProjectId = configuredProjectId?.trim()?.takeIf { it.isNotEmpty() }
        val mode = if (cleanProjectId != null) BackendMode.CONNECTED else BackendMode.LOCAL_PREVIEW
        return FirebaseEnvironment(
            environmentName = environmentName.trim().ifEmpty { "dev" },
            databaseId = databaseId.trim().ifEmpty { "neckplace-db" },
            region = region.trim().ifEmpty { "europe-west2" },
            projectId = cleanProjectId,
            apiBaseUrl = apiBaseUrl.trim(),
            mode = mode,
        )
    }
}

/**
 * Safe Hilt singleton exposing FirebaseAuth and the named Firestore database (`neckplace-db`).
 * Returns null clients instead of crashing when `google-services.json` is absent (e.g., public CI).
 */
@Singleton
class FirebaseRuntime @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val firebaseApp: FirebaseApp? = runCatching {
        FirebaseApp.getApps(context).firstOrNull()
    }.getOrNull()

    val environment: FirebaseEnvironment = FirebaseEnvironmentResolver.resolve(
        environmentName = BuildConfig.ENVIRONMENT_NAME,
        databaseId = BuildConfig.FIRESTORE_DATABASE_ID,
        region = BuildConfig.FIREBASE_REGION,
        configuredProjectId = firebaseApp?.options?.projectId,
        apiBaseUrl = BuildConfig.API_BASE_URL,
    )

    val auth: FirebaseAuth? by lazy {
        firebaseApp?.let { app ->
            runCatching { FirebaseAuth.getInstance(app) }.getOrNull()
        }
    }

    val firestore: FirebaseFirestore? by lazy {
        firebaseApp?.let { app ->
            runCatching {
                FirebaseFirestore.getInstance(app, environment.databaseId)
            }.getOrNull()
        }
    }

    val isConnected: Boolean
        get() = environment.mode == BackendMode.CONNECTED && auth != null && firestore != null
}
