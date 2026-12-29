package com.neckplace.core.nfc

import android.app.Activity
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Lifecycle-aware wrapper around [NfcAdapter.enableReaderMode] that reads NDEF URI + AAR records
 * from Neckplace necklaces and supports one-shot debug provisioning via [NfcTagWriter].
 */
class NfcReaderController(
    private val tagWriter: NfcTagWriter = NfcTagWriter(),
) {
    private val _events = MutableSharedFlow<NfcReadEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<NfcReadEvent> = _events.asSharedFlow()

    private val _writeResults = MutableSharedFlow<NfcWriteResult>(extraBufferCapacity = 2)
    val writeResults: SharedFlow<NfcWriteResult> = _writeResults.asSharedFlow()

    private val pendingWriteSerial = AtomicReference<String?>(null)

    private val readerCallback = NfcAdapter.ReaderCallback { tag ->
        val writeSerial = pendingWriteSerial.getAndSet(null)
        if (writeSerial != null) {
            _writeResults.tryEmit(tagWriter.writeProvisionTag(tag, writeSerial))
        } else {
            _events.tryEmit(readTag(tag))
        }
    }

    fun armWriteOnce(serialNo: String) {
        pendingWriteSerial.set(serialNo.trim())
    }

    fun cancelWrite() {
        pendingWriteSerial.set(null)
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
            val maxBytes = runCatching { ndef.maxSize }.getOrNull()
            NdefMessageParser.parseMessage(
                message = message,
                uidHex = uidHex,
                detectedNdefMaxBytes = maxBytes,
            ).event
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
