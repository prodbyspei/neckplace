package com.neckplace.core.network

/**
 * Cloud Run Admin SDK API endpoints defined in docs/API_CONTRACT.md.
 */
object NeckplaceApiEndpoints {
    const val HEALTH = "/v1/health"
    const val NFC_SCAN = "/v1/nfc/scan"
    const val NFC_VERIFY_AND_CLAIM = "/v1/nfc/verify-and-claim"
    const val COUPLES_INVITE = "/v1/couples/invite"
    const val COUPLES_PAIR = "/v1/couples/pair"
    const val COUPLES_ARCHIVE = "/v1/couples/archive"
    const val ACCOUNT_DELETE = "/v1/account/delete"
}
