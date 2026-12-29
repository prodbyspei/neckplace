package com.neckplace.core.nfc

import android.app.Activity
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Lifecycle-aware wrapper around [NfcAdapter.enableReaderMode] that reads NDEF URI records
 * from Neckplace NFC necklaces and emits typed [NfcReadEvent] updates.
 */
class NfcReaderController {
    private val _events = MutableSharedFlow<NfcReadEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<NfcReadEvent> = _events.asSharedFlow()

    private val readerCallback = NfcAdapter.ReaderCallback { tag ->
        _events.tryEmit(readTag(tag))
    }

    fun start(activity: Activity): NfcAvailability {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return NfcAvailability.UNSUPPORTED
        if (!adapter.isEnabled) return NfcAvailability.DISABLED

        return runCatching {
            adapter.enableReaderMode(activity, readerCallback, READER_FLAGS, null)
            NfcAvailability.AVAILABLE
        }.getOrElse { error ->
            _events.tryEmit(
                NfcReadEvent.Error(error.message ?: "NFC okuyucu başlatılamadı."),
            )
            NfcAvailability.DISABLED
        }
    }

    fun stop(activity: Activity) {
        val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return
        runCatching { adapter.disableReaderMode(activity) }
    }

    private fun readTag(tag: Tag): NfcReadEvent {
        val uidHex = NdefTagExtractor.bytesToHex(tag.id)
        val ndef = Ndef.get(tag) ?: return NfcReadEvent.EmptyTag(uidHex = uidHex)
        return runCatching {
            val message = ndef.cachedNdefMessage ?: run {
                ndef.connect()
                try {
                    ndef.ndefMessage
                } finally {
                    runCatching { ndef.close() }
                }
            }
            val uriCandidates = message?.records
                ?.mapNotNull { it.toUri()?.toString() }
                .orEmpty()
            NdefTagExtractor.extractNecklaceEvent(uriCandidates, uidHex)
        }.getOrElse { error ->
            NfcReadEvent.Error(error.message ?: "Etiket okunurken hata oluştu. Kolyeyi sabit tut.")
        }
    }

    companion object {
        private const val READER_FLAGS =
            NfcAdapter.FLAG_READER_NFC_A or
                NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_NFC_F or
                NfcAdapter.FLAG_READER_NFC_V or
                NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS
    }
}
