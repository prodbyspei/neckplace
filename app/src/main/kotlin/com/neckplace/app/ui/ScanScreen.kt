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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.neckplace.core.model.ClaimResult
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.ScanAction
import com.neckplace.core.model.ScanOutcome
import com.neckplace.core.model.ScanSource
import com.neckplace.core.model.ScannedNecklaceSummary
import com.neckplace.core.network.FakeTagVerificationService
import com.neckplace.core.network.TagVerificationRequest
import com.neckplace.core.network.TagVerificationService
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ScanScreen(
    onClose: () -> Unit,
    initialEvent: NfcReadEvent? = null,
    onConsumeInitialEvent: () -> Unit = {},
    cloudRunVerifier: TagVerificationService? = null,
    onNecklaceClaimed: (com.neckplace.core.model.Necklace) -> Unit = {},
    onStartPairRitual: (serialNo: String, rawUrl: String) -> Unit = { _, _ -> },
    onNecklaceScannedForReveal: () -> Unit = {},
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val availabilityChecker = remember(context) { NfcAvailabilityChecker(context) }
    val readerController = remember { NfcReaderController() }
    val fakeDebugVerifier = remember { if (BuildConfig.DEBUG) FakeTagVerificationService() else null }
    var useCloudRunInDebug by remember { mutableStateOf(false) }
    // Production Cloud Run verifier is ALWAYS enforced in release builds.
    val verifier: TagVerificationService? = if (BuildConfig.DEBUG && !useCloudRunInDebug) {
        fakeDebugVerifier
    } else {
        cloudRunVerifier
    }

    var availability by remember { mutableStateOf(availabilityChecker.check()) }
    var lastEvent by remember { mutableStateOf<NfcReadEvent?>(null) }
    var lastWriteResult by remember { mutableStateOf<NfcWriteResult?>(null) }
    var lastScanOutcome by remember { mutableStateOf<ScanOutcome?>(null) }
    var verifyErrorMessage by remember { mutableStateOf<String?>(null) }
    var armedWriteSerial by remember { mutableStateOf<String?>(null) }
    var simulatedActionLabel by remember { mutableStateOf<String?>(null) }
    var showSimulator by remember { mutableStateOf(false) }
    var showFieldTest by remember { mutableStateOf(false) }

    var showClaimWizard by remember { mutableStateOf(false) }
    var wizardStep by remember { mutableStateOf(ClaimWizardStep.VERIFYING) }
    var wizardSummary by remember { mutableStateOf<ScannedNecklaceSummary?>(null) }
    var wizardClaimResult by remember { mutableStateOf<ClaimResult?>(null) }
    var wizardError by remember { mutableStateOf<String?>(null) }
    var activeScanRequest by remember { mutableStateOf<TagVerificationRequest?>(null) }
    var showLostFoundSheet by remember { mutableStateOf(false) }
    var showLockedSheet by remember { mutableStateOf(false) }

    fun handleEvent(event: NfcReadEvent, simLabel: String? = null) {
        lastWriteResult = null
        lastScanOutcome = null
        verifyErrorMessage = null
        lastEvent = event
        simulatedActionLabel = simLabel
        if (event is NfcReadEvent.Success) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val request = TagVerificationRequest(
                payload = event.payload,
                source = if (simLabel != null) ScanSource.SIMULATOR else ScanSource.READER_MODE,
                uidHex = event.uidHex,
            )
            activeScanRequest = request
            if (verifier != null) {
                scope.launch {
                    when (val result = verifier.verifyScan(request)) {
                        is NecklaceResult.Success -> {
                            val outcome = result.value
                            lastScanOutcome = outcome
                            when (outcome.action) {
                                ScanAction.CLAIM_WIZARD -> {
                                    wizardSummary = outcome.necklace
                                    wizardClaimResult = null
                                    wizardError = null
                                    wizardStep = ClaimWizardStep.VERIFYING
                                    showClaimWizard = true
                                    delay(VERIFY_ANIMATION_DELAY_MS)
                                    if (showClaimWizard && wizardStep == ClaimWizardStep.VERIFYING) {
                                        wizardStep = ClaimWizardStep.PREVIEW
                                    }
                                }
                                ScanAction.LOST_FOUND -> showLostFoundSheet = true
                                ScanAction.LOCKED -> showLockedSheet = true
                                ScanAction.PAIR_RITUAL -> onStartPairRitual(
                                    outcome.necklace.serialNo,
                                    request.payload.rawUrl,
                                )
                                ScanAction.PARTNER_ACTIONS, ScanAction.SELF_ACTIONS ->
                                    onNecklaceScannedForReveal()
                                else -> Unit
                            }
                        }
                        is NecklaceResult.Failure -> {
                            verifyErrorMessage = result.error.message
                        }
                    }
                }
            }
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
            lastScanOutcome = null
            verifyErrorMessage = null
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
                lastScanOutcome = null
                verifyErrorMessage = null
                armedWriteSerial = serialNo
                readerController.armWriteOnce(serialNo)
            },
        )
    }

    if (BuildConfig.DEBUG && showFieldTest) {
        val lastChip = (lastEvent as? NfcReadEvent.Success)?.payload?.chipType
        NfcFieldTestSheet(
            nfcAvailability = availability,
            lastDetectedChip = lastChip,
            onDismiss = { showFieldTest = false },
        )
    }

    if (showClaimWizard) {
        NecklaceClaimWizardSheet(
            step = wizardStep,
            summary = wizardSummary,
            claimResult = wizardClaimResult,
            errorMessage = wizardError,
            onStepChange = { wizardStep = it },
            onConfirmClaim = { nickname ->
                val request = activeScanRequest
                val activeVerifier = verifier
                if (request == null || activeVerifier == null) {
                    wizardError = "Doğrulama servisi henüz hazır değil."
                    wizardStep = ClaimWizardStep.ERROR
                } else {
                    wizardStep = ClaimWizardStep.SUBMITTING
                    scope.launch {
                        delay(CLAIM_SUBMIT_DELAY_MS)
                        when (val res = activeVerifier.verifyAndClaim(request, nickname)) {
                            is NecklaceResult.Success -> {
                                wizardClaimResult = res.value
                                wizardError = null
                                lastScanOutcome = lastScanOutcome?.copy(
                                    action = ScanAction.SELF_ACTIONS,
                                    necklace = res.value.necklace.let { n ->
                                        ScannedNecklaceSummary(
                                            serialNo = n.serialNo,
                                            modelCode = n.modelCode,
                                            chipType = n.chipType,
                                            status = n.status,
                                            hasPairGroup = n.pairGroupId != null,
                                        )
                                    },
                                )
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onNecklaceClaimed(res.value.necklace)
                                wizardStep = ClaimWizardStep.SUCCESS
                            }
                            is NecklaceResult.Failure -> {
                                wizardError = res.error.message
                                wizardStep = ClaimWizardStep.ERROR
                            }
                        }
                    }
                }
            },
            onRetry = {
                wizardError = null
                wizardStep = ClaimWizardStep.NICKNAME
            },
            onDismiss = { showClaimWizard = false },
            onStartPairRitual = {
                val claimedSerial = wizardClaimResult?.necklace?.serialNo
                val rawUrl = activeScanRequest?.payload?.rawUrl
                if (claimedSerial != null && rawUrl != null) {
                    onStartPairRitual(claimedSerial, rawUrl)
                }
            },
        )
    }

    if (showLostFoundSheet && lastScanOutcome?.action == ScanAction.LOST_FOUND) {
        val outcome = lastScanOutcome!!
        LostFoundSheet(
            serialNo = outcome.necklace.serialNo,
            modelCode = outcome.necklace.modelCode,
            message = outcome.lostFound?.message,
            onDismiss = { showLostFoundSheet = false },
        )
    }

    if (showLockedSheet && lastScanOutcome?.action == ScanAction.LOCKED) {
        LockedNecklaceSheet(
            serialNo = lastScanOutcome!!.necklace.serialNo,
            onDismiss = { showLockedSheet = false },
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

        if (BuildConfig.DEBUG) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MoodChip(
                    label = if (useCloudRunInDebug) {
                        "Doğrulayıcı: Cloud Run HTTP"
                    } else {
                        "Doğrulayıcı: Debug Simülatör"
                    },
                    dotColor = if (useCloudRunInDebug) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        NeckplaceThemeTokens.extendedColors.success
                    },
                    onClick = { useCloudRunInDebug = !useCloudRunInDebug },
                )
                MoodChip(
                    label = "Saha Testi",
                    dotColor = MaterialTheme.colorScheme.primary,
                    onClick = { showFieldTest = true },
                )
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
                    outcome = lastScanOutcome,
                    verifyErrorMessage = verifyErrorMessage,
                    simulatedActionLabel = simulatedActionLabel,
                    onOpenClaimWizard = {
                        lastScanOutcome?.let { outcome ->
                            wizardSummary = outcome.necklace
                            wizardClaimResult = null
                            wizardError = null
                            wizardStep = ClaimWizardStep.PREVIEW
                            showClaimWizard = true
                        }
                    },
                    onOpenPairRitual = {
                        val serial = lastScanOutcome?.necklace?.serialNo
                        val rawUrl = activeScanRequest?.payload?.rawUrl
                        if (serial != null && rawUrl != null) {
                            onStartPairRitual(serial, rawUrl)
                        }
                    },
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
    outcome: ScanOutcome?,
    verifyErrorMessage: String?,
    simulatedActionLabel: String?,
    onOpenClaimWizard: () -> Unit,
    onOpenPairRitual: () -> Unit,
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
                    text = "Seri No: ${event.payload.serialNo} · Çip: ${ClaimWizardPolicy.formatChipLabel(event.payload.chipType)}",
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
                verifyErrorMessage?.let { error ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = NeckplaceColors.ErrorCrimson,
                    )
                }
                outcome?.let { result ->
                    Spacer(modifier = Modifier.height(10.dp))
                    val actionSummary = when (result.action) {
                        ScanAction.CLAIM_WIZARD -> "Kayıtsız kolye — hesabına tanımlanmaya hazır."
                        ScanAction.SELF_ACTIONS -> "Kendi kolyen doğrulandı." +
                            (result.scanUpdate?.let { " (Toplam okutma: ${it.scanCount})" } ?: "")
                        ScanAction.PARTNER_ACTIONS -> "Partnerinin kolyesi!" +
                            (result.scanUpdate?.unlockedNoteIds?.takeIf { it.isNotEmpty() }
                                ?.let { " ${it.size} gizli not açıldı." } ?: "")
                        ScanAction.PAIR_RITUAL -> "Eş kolye eşleşmeye hazır."
                        ScanAction.ALREADY_OWNED -> "Bu kolye başka bir hesaba kayıtlı."
                        ScanAction.LOST_FOUND -> result.lostFound?.message ?: "Bu kolye kayıp modunda."
                        ScanAction.LOCKED -> "Bu kolye güvenlik nedeniyle dondurulmuş."
                    }
                    SectionOverlineLabel(text = result.action.name)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = actionSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (result.action == ScanAction.CLAIM_WIZARD) {
                        Spacer(modifier = Modifier.height(12.dp))
                        NeckplacePrimaryButton(
                            text = "Kayıt Sihirbazını Aç",
                            onClick = onOpenClaimWizard,
                        )
                    } else if (result.action == ScanAction.PAIR_RITUAL) {
                        Spacer(modifier = Modifier.height(12.dp))
                        NeckplacePrimaryButton(
                            text = "Çift Ritüelini Başlat",
                            onClick = onOpenPairRitual,
                        )
                    }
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

private const val VERIFY_ANIMATION_DELAY_MS = 450L
private const val CLAIM_SUBMIT_DELAY_MS = 500L

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
