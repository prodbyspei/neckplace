package com.neckplace.core.network

import com.neckplace.core.model.NecklaceError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FirebaseAuthErrorMapperTest {
    @Test
    fun mapsNetworkFailuresToNetworkUnavailable() {
        val fromFlag = FirebaseAuthErrorMapper.map(errorCode = null, rawMessage = "offline", isNetworkError = true)
        val fromCode = FirebaseAuthErrorMapper.map(errorCode = "ERROR_NETWORK_REQUEST_FAILED", rawMessage = null)
        assertTrue(fromFlag is NecklaceError.NetworkUnavailable)
        assertTrue(fromCode is NecklaceError.NetworkUnavailable)
    }

    @Test
    fun mapsCredentialAndSecurityErrorsToTypedDomainErrors() {
        assertTrue(
            FirebaseAuthErrorMapper.map("ERROR_INVALID_CREDENTIAL", null) is NecklaceError.InvalidRequest,
        )
        assertTrue(
            FirebaseAuthErrorMapper.map("ERROR_USER_DISABLED", null) is NecklaceError.PermissionDenied,
        )
        assertTrue(
            FirebaseAuthErrorMapper.map("ERROR_REQUIRES_RECENT_LOGIN", null) is NecklaceError.Unauthenticated,
        )
        assertTrue(
            FirebaseAuthErrorMapper.map("ERROR_TOO_MANY_REQUESTS", null) is NecklaceError.RateLimited,
        )
        assertTrue(
            FirebaseAuthErrorMapper.map("ERROR_USER_NOT_FOUND", null) is NecklaceError.NotFound,
        )
    }

    @Test
    fun fallsBackToInternalErrorWithTurkishDefault() {
        val mapped = FirebaseAuthErrorMapper.map("UNKNOWN_CODE", "  ")
        assertTrue(mapped is NecklaceError.InternalError)
        assertEquals("INTERNAL_ERROR", mapped.code)
        assertTrue(mapped.message.contains("beklenmeyen"))
    }
}
