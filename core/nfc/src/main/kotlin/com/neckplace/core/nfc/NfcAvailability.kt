package com.neckplace.core.nfc

import android.content.Context
import android.content.Intent
import android.nfc.NfcAdapter
import android.provider.Settings

enum class NfcAvailability {
    AVAILABLE,
    DISABLED,
    UNSUPPORTED,
}

class NfcAvailabilityChecker(
    private val context: Context,
) {
    fun check(): NfcAvailability {
        val adapter = NfcAdapter.getDefaultAdapter(context) ?: return NfcAvailability.UNSUPPORTED
        return if (adapter.isEnabled) NfcAvailability.AVAILABLE else NfcAvailability.DISABLED
    }

    fun createSettingsIntent(): Intent = Intent(Settings.ACTION_NFC_SETTINGS)
}
