package com.neckplace.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FirebaseEnvironmentResolverTest {
    @Test
    fun resolvesConnectedModeWhenProjectIdIsPresent() {
        val env = FirebaseEnvironmentResolver.resolve(
            environmentName = "dev",
            databaseId = "neckplace-db",
            region = "europe-west2",
            configuredProjectId = "utopian-pipe-2tpdm",
            apiBaseUrl = "https://neckplace-api-dev.local",
        )
        assertEquals(BackendMode.CONNECTED, env.mode)
        assertEquals("utopian-pipe-2tpdm", env.projectId)
        assertEquals("neckplace-db", env.databaseId)
        assertTrue(env.statusSummary().contains("Bağlı"))
        assertTrue(env.statusSummary().contains("neckplace-db"))
    }

    @Test
    fun fallsBackToLocalPreviewWhenProjectIdMissingOrBlank() {
        val env = FirebaseEnvironmentResolver.resolve(
            environmentName = "dev",
            databaseId = "neckplace-db",
            region = "europe-west2",
            configuredProjectId = "   ",
            apiBaseUrl = "https://neckplace-api-dev.local",
        )
        assertEquals(BackendMode.LOCAL_PREVIEW, env.mode)
        assertNull(env.projectId)
        assertTrue(env.statusSummary().contains("Yerel Önizleme"))
    }

    @Test
    fun appliesSafeDefaultsForBlankConfigValues() {
        val env = FirebaseEnvironmentResolver.resolve(
            environmentName = "",
            databaseId = "",
            region = "",
            configuredProjectId = null,
            apiBaseUrl = " https://api.neckplace.app ",
        )
        assertEquals("dev", env.environmentName)
        assertEquals("neckplace-db", env.databaseId)
        assertEquals("europe-west2", env.region)
        assertEquals("https://api.neckplace.app", env.apiBaseUrl)
    }
}
