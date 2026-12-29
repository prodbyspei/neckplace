package com.neckplace.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.neckplace.app.BuildConfig
import com.neckplace.core.nfc.NfcAvailability
import com.neckplace.core.nfc.NfcAvailabilityChecker
import com.neckplace.core.nfc.NfcReadEvent
import com.neckplace.core.nfc.NfcReaderController
import com.neckplace.core.nfc.NfcWriteResult
import com.neckplace.core.ui.components.MoodChip
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.PulseGlowRing
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens

@Composable
fun ScanScreen(
    onClose: () -> Unit,
    initialEvent: NfcReadEvent? = null,
    onConsumeInitialEvent: () -> Unit = {},
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val availabilityChecker = remember(context) { NfcAvailabilityChecker(context) }
    val readerController = remember { NfcReaderController() }

    var availability by remember { mutableStateOf(availabilityChecker.check()) }
    var lastEvent by remember { mutableStateOf<NfcReadEvent?>(null) }
    var lastWriteResult by remember { mutableStateOf<NfcWriteResult?>(null) }
    var armedWriteSerial by remember { mutableStateOf<String?>(null) }
    var simulatedActionLabel by remember { mutableStateOf<String?>(null) }
    var showSimulator by remember { mutableStateOf(false) }

    fun handleEvent(event: NfcReadEvent, simLabel: String? = null) {
        lastWriteResult = null
        lastEvent = event
        simulatedActionLabel = simLabel
        if (event is NfcReadEvent.Success) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LaunchedEffect(initialEvent) {
        if (initialEvent != null) {
            handleEvent(initialEvent)
            onConsumeInitialEvent()
        }
    }

    LaunchedEffect(readerController) {
        readerController.events.collect { event ->
            handleEvent(event)
        }
    }

    LaunchedEffect(readerController) {
        readerController.writeResults.collect { result ->
            armedWriteSerial = null
            lastEvent = null
            lastWriteResult = result
            if (result is NfcWriteResult.Success) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    DisposableEffect(lifecycleOwner, activity, availabilityChecker, readerController) {
        fun syncReaderState() {
            val current = availabilityChecker.check()
            availability = current
            if (activity != null) {
                if (current == NfcAvailability.AVAILABLE) {
                    readerController.start(activity)
                } else {
                    readerController.stop(activity)
                }
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> syncReaderState()
                Lifecycle.Event.ON_PAUSE -> if (activity != null) readerController.stop(activity)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            syncReaderState()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            readerController.cancelWrite()
            if (activity != null) readerController.stop(activity)
        }
    }

    if (BuildConfig.DEBUG && showSimulator) {
        DebugNfcSimulatorSheet(
            onDismiss = { showSimulator = false },
            onSimulateEvent = { event, label -> handleEvent(event, simLabel = label) },
            onArmTagWrite = { serialNo ->
                lastEvent = null
                lastWriteResult = null
                armedWriteSerial = serialNo
                readerController.armWriteOnce(serialNo)
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Kapat",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Neckplace",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                SectionOverlineLabel(
                    text = if (armedWriteSerial != null) "NFC PROVİZYON" else "NFC CONNECT",
                )
            }
            if (BuildConfig.DEBUG) {
                IconButton(onClick = { showSimulator = true }) {
                    Icon(
                        imageVector = Icons.Outlined.BugReport,
                        contentDescription = "Debug NFC Simülatörü",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (availability) {
                NfcAvailability.AVAILABLE -> {
                    PulseGlowRing(
                        size = 236.dp,
                        showPendantLineArt = true,
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = if (armedWriteSerial != null) {
                            "Boş etiketi\ntelefona yaklaştır"
                        } else {
                            "Kolyeni telefona\nyaklaştır"
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (armedWriteSerial != null) {
                            "Seri No ($armedWriteSerial) + AAR etikete yazılıp doğrulanacak"
                        } else {
                            "Telefonun üst arka kısmına 1–2 saniye dokundur"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    MoodChip(
                        label = if (armedWriteSerial != null) {
                            "Yazma modu aktif"
                        } else {
                            "Taranmaya hazır"
                        },
                        dotColor = if (armedWriteSerial != null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            NeckplaceThemeTokens.extendedColors.success
                        },
                    )
                }

                NfcAvailability.DISABLED -> {
                    Icon(
                        imageVector = Icons.Outlined.Nfc,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(64.dp),
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "NFC şu an kapalı",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Neckplace kolyeni okumak için telefon ayarlarından NFC'yi açman gerekiyor.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    NeckplacePrimaryButton(
                        text = "NFC Ayarlarını Aç",
                        onClick = {
                            runCatching {
                                context.startActivity(availabilityChecker.createSettingsIntent())
                            }
                        },
                    )
                }

                NfcAvailability.UNSUPPORTED -> {
                    NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Bu cihazda NFC yok",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Endişelenme! QR kod veya 6 haneli davet koduyla eşleşip tüm çift özelliklerini kullanmaya devam edebilirsin.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            lastWriteResult?.let { result ->
                Spacer(modifier = Modifier.height(18.dp))
                WriteResultCard(result = result)
            }

            lastEvent?.let { event ->
                Spacer(modifier = Modifier.height(18.dp))
                ScanEventCard(
                    event = event,
                    simulatedActionLabel = simulatedActionLabel,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (armedWriteSerial != null) {
                NeckplacePrimaryButton(
                    text = "Yazma Modunu İptal Et",
                    onClick = {
                        readerController.cancelWrite()
                        armedWriteSerial = null
                    },
                )
            } else if (BuildConfig.DEBUG) {
                NeckplacePrimaryButton(
                    text = "Debug NFC Simülatörü & Yazıcı",
                    onClick = { showSimulator = true },
                )
            }
            NeckplaceSecondaryButton(
                text = "Geri Dön",
                onClick = onClose,
            )
        }
    }
}

@Composable
private fun WriteResultCard(result: NfcWriteResult) {
    val extended = NeckplaceThemeTokens.extendedColors
    when (result) {
        is NfcWriteResult.Success -> {
            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = null,
                        tint = extended.success,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (result.verified) {
                            "Yazıldı ve Doğrulandı"
                        } else {
                            "Etikete Yazıldı"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = extended.success,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${result.serialNo} · ${result.bytesWritten} bayt yazıldı",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                result.uidHex?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "UID: $it",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        is NfcWriteResult.ReadOnly -> WriteErrorCard(
            title = "Etiket Salt Okunur",
            message = "Bu NFC etiketi kilitli olduğu için üzerine yazılamadı.",
        )

        is NfcWriteResult.InsufficientCapacity -> WriteErrorCard(
            title = "Kapasite Yetersiz",
            message = "${result.requiredBytes} bayt gerekiyor ancak etiket maksimum ${result.maxBytes} bayt destekliyor.",
        )

        is NfcWriteResult.VerificationFailed -> WriteErrorCard(
            title = "Doğrulama Başarısız",
            message = result.reason,
        )

        is NfcWriteResult.UnsupportedTag -> WriteErrorCard(
            title = "Desteklenmeyen Etiket",
            message = "Bu etiket NDEF biçimini desteklemiyor.",
        )

        is NfcWriteResult.Error -> WriteErrorCard(
            title = "Yazma Hatası",
            message = result.message,
        )
    }
}

@Composable
private fun WriteErrorCard(
    title: String,
    message: String,
) {
    NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = NeckplaceColors.ErrorCrimson,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ScanEventCard(
    event: NfcReadEvent,
    simulatedActionLabel: String?,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    when (event) {
        is NfcReadEvent.Success -> {
            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Verified,
                            contentDescription = null,
                            tint = extended.success,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Neckplace Kolye Algılandı",
                            style = MaterialTheme.typography.titleMedium,
                            color = extended.success,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Seri No: ${event.payload.serialNo} · Çip: ${event.payload.chipType.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                event.uidHex?.let { uid ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "UID: $uid",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                simulatedActionLabel?.let { label ->
                    Spacer(modifier = Modifier.height(8.dp))
                    SectionOverlineLabel(text = "SİMÜLASYON AKSİYONU: $label")
                }
            }
        }

        is NfcReadEvent.InvalidTag -> {
            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Geçersiz Etiket",
                    style = MaterialTheme.typography.titleMedium,
                    color = NeckplaceColors.ErrorCrimson,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = event.reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                simulatedActionLabel?.let { label ->
                    Spacer(modifier = Modifier.height(8.dp))
                    SectionOverlineLabel(text = "SİMÜLASYON: $label")
                }
            }
        }

        is NfcReadEvent.EmptyTag -> {
            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Boş veya Desteklenmeyen Etiket",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Bu etikette Neckplace bağlantısı bulunamadı.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        is NfcReadEvent.Error -> {
            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Okuma Hatası",
                    style = MaterialTheme.typography.titleMedium,
                    color = NeckplaceColors.ErrorCrimson,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = event.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
