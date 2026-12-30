package com.neckplace.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.TimeCapsule
import com.neckplace.core.model.UnlockType
import com.neckplace.core.network.CoupleDashboardMapper
import com.neckplace.core.network.TimeCapsuleDocumentMapper
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.PulseGlowRing
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.launch

@Composable
fun TimeCapsulesSection(
    capsules: List<TimeCapsule>,
    currentUid: String,
    partnerDisplayName: String?,
    currentTotalScans: Int,
    onCreateCapsule: () -> Unit,
    onCapsuleClick: (TimeCapsule) -> Unit,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    val nowMillis = System.currentTimeMillis()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionOverlineLabel(text = "ZAMAN KAPSÜLLERİ")
            Text(
                text = "${capsules.size} kapsül",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (capsules.isEmpty()) {
            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Henüz zaman kapsülü yok",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Yıldönümünde ya da belirli bir kolye okutma sayısına ulaştığınızda açılacak bir mesaj kilitle.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            capsules.forEach { capsule ->
                val unlocked = TimeCapsuleDocumentMapper.isUnlocked(capsule, currentTotalScans, nowMillis)
                val progress = TimeCapsuleDocumentMapper.progressFraction(capsule, currentTotalScans, nowMillis)
                val isMine = capsule.creatorUid == currentUid
                val senderLabel = if (isMine) "Sen" else (partnerDisplayName ?: "Partner")
                val statusLabel = when {
                    unlocked -> "Açık"
                    isMine -> "Senin · Kilitli"
                    else -> "Kilitli"
                }

                NeckplaceMetalCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = unlocked,
                    onClick = { onCapsuleClick(capsule) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (unlocked) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = when {
                                    unlocked -> Icons.Outlined.LockOpen
                                    capsule.unlockType == UnlockType.SCAN_COUNT -> Icons.Outlined.Nfc
                                    else -> Icons.Outlined.LockClock
                                },
                                contentDescription = null,
                                tint = if (unlocked) extended.success else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = capsule.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${TimeCapsuleDocumentMapper.unlockTypeLabelTr(capsule.unlockType)} · $senderLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, extended.hairline),
                        ) {
                            Text(
                                text = statusLabel,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unlocked) extended.success else MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = if (unlocked) extended.success else MaterialTheme.colorScheme.primary,
                        trackColor = NeckplaceColors.ObsidianSurfaceElevated,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = TimeCapsuleDocumentMapper.formatCountdownLabelTr(capsule, currentTotalScans, nowMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        NeckplaceSecondaryButton(
            text = "Zaman Kapsülü Oluştur",
            onClick = onCreateCapsule,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTimeCapsuleSheet(
    currentTotalScans: Int,
    onSubmit: suspend (
        title: String,
        body: String,
        mediaUrl: String?,
        unlockType: UnlockType,
        unlockAtEpochMillis: Long?,
        unlockScanTarget: Int?,
    ) -> NecklaceResult<TimeCapsule>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val extended = NeckplaceThemeTokens.extendedColors

    var selectedTypeName by rememberSaveable { mutableStateOf(UnlockType.DATE.name) }
    val selectedType = UnlockType.entries.firstOrNull { it.name == selectedTypeName } ?: UnlockType.DATE
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var mediaUrl by rememberSaveable { mutableStateOf("") }
    var dateInput by rememberSaveable {
        val defaultDate = LocalDate.now(ZoneOffset.UTC)
            .plusMonths(1)
            .atStartOfDay()
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()
        mutableStateOf(TimeCapsuleDocumentMapper.formatDateForInput(defaultDate))
    }
    var scanTargetInput by rememberSaveable {
        mutableStateOf((currentTotalScans + 25).toString())
    }
    var isSaving by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = extended.hairline,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        cursorColor = MaterialTheme.colorScheme.primary,
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NeckplaceColors.ObsidianSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            SectionOverlineLabel(text = "YENİ ZAMAN KAPSÜLÜ")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Geleceğe Mesaj Kilitle",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                UnlockType.entries.forEach { type ->
                    val selected = type == selectedType
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedTypeName = type.name
                                errorMessage = null
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else extended.hairline,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (type == UnlockType.DATE) {
                                    Icons.Outlined.Schedule
                                } else {
                                    Icons.Outlined.Nfc
                                },
                                contentDescription = null,
                                tint = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = TimeCapsuleDocumentMapper.unlockTypeLabelTr(type),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= TimeCapsuleDocumentMapper.MAX_TITLE_LENGTH) {
                        title = it
                        errorMessage = null
                    }
                },
                label = { Text("Kapsül Başlığı") },
                placeholder = { Text("Örn. 1. Yıl Mektubumuz") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = colors,
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (selectedType == UnlockType.DATE) {
                OutlinedTextField(
                    value = dateInput,
                    onValueChange = {
                        dateInput = it
                        errorMessage = null
                    },
                    label = { Text("Açılış Tarihi (GG.AA.YYYY)") },
                    placeholder = { Text("14.02.2027") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = colors,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "+1 Hafta" to 7L,
                        "+1 Ay" to 30L,
                        "+1 Yıl" to 365L,
                    ).forEach { (label, days) ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    val epoch = LocalDate.now(ZoneOffset.UTC)
                                        .plusDays(days)
                                        .atStartOfDay()
                                        .toInstant(ZoneOffset.UTC)
                                        .toEpochMilli()
                                    dateInput = TimeCapsuleDocumentMapper.formatDateForInput(epoch)
                                    errorMessage = null
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, extended.hairline),
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = scanTargetInput,
                    onValueChange = { next ->
                        scanTargetInput = next.filter { it.isDigit() }.take(7)
                        errorMessage = null
                    },
                    label = { Text("Hedef Toplam Okutma Sayısı") },
                    placeholder = { Text((currentTotalScans + 25).toString()) },
                    supportingText = {
                        Text("Mevcut toplam okutma: $currentTotalScans (hedef bundan büyük olmalı)")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = colors,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(5, 25, 100).forEach { delta ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    scanTargetInput = (currentTotalScans + delta).toString()
                                    errorMessage = null
                                },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, extended.hairline),
                        ) {
                            Text(
                                text = "+$delta okutma",
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = body,
                onValueChange = {
                    if (it.length <= TimeCapsuleDocumentMapper.MAX_BODY_LENGTH) {
                        body = it
                        errorMessage = null
                    }
                },
                label = { Text("Geleceğe Mesajın") },
                placeholder = { Text("Kilit açıldığında okuyacağı sözler...") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
                supportingText = {
                    Text("${body.trim().length}/${TimeCapsuleDocumentMapper.MAX_BODY_LENGTH}")
                },
                colors = colors,
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = mediaUrl,
                onValueChange = {
                    if (it.length <= 2048) {
                        mediaUrl = it
                        errorMessage = null
                    }
                },
                label = { Text("Fotoğraf HTTPS Bağlantısı (Opsiyonel)") },
                placeholder = { Text("https://.../ani.jpg") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = colors,
            )

            errorMessage?.let { err ->
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = NeckplaceColors.ErrorCrimson,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            NeckplacePrimaryButton(
                text = if (isSaving) "Kilitleniyor..." else "Kapsülü Kilitle",
                enabled = !isSaving,
                onClick = {
                    val nowMillis = System.currentTimeMillis()
                    val unlockAtMillis = if (selectedType == UnlockType.DATE) {
                        val parsed = TimeCapsuleDocumentMapper.parseFutureDateToEpochMillis(dateInput, nowMillis)
                        if (parsed.isFailure) {
                            errorMessage = parsed.exceptionOrNull()?.message
                            return@NeckplacePrimaryButton
                        }
                        parsed.getOrNull()
                    } else {
                        null
                    }
                    val scanTarget = if (selectedType == UnlockType.SCAN_COUNT) {
                        scanTargetInput.toIntOrNull()
                    } else {
                        null
                    }
                    val validation = TimeCapsuleDocumentMapper.validateCapsuleDraft(
                        title = title,
                        body = body,
                        mediaUrl = mediaUrl.trim().takeIf { it.isNotEmpty() },
                        unlockType = selectedType,
                        unlockAtEpochMillis = unlockAtMillis,
                        unlockScanTarget = scanTarget,
                        currentTotalScans = currentTotalScans,
                        nowEpochMillis = nowMillis,
                    )
                    if (validation != null) {
                        errorMessage = validation.message
                        return@NeckplacePrimaryButton
                    }
                    isSaving = true
                    errorMessage = null
                    scope.launch {
                        val res = onSubmit(
                            title.trim(),
                            body.trim(),
                            mediaUrl.trim().takeIf { it.isNotEmpty() },
                            selectedType,
                            unlockAtMillis,
                            scanTarget,
                        )
                        when (res) {
                            is NecklaceResult.Success -> onDismiss()
                            is NecklaceResult.Failure -> errorMessage = res.error.message
                        }
                        isSaving = false
                    }
                },
            )
            Spacer(modifier = Modifier.height(8.dp))
            NeckplaceSecondaryButton(
                text = "Vazgeç",
                onClick = onDismiss,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewTimeCapsuleSheet(
    capsule: TimeCapsule,
    currentUid: String,
    partnerDisplayName: String?,
    currentTotalScans: Int,
    onLoadPayload: suspend (TimeCapsule) -> NecklaceResult<Pair<String?, String?>>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = NeckplaceThemeTokens.extendedColors
    val nowMillis = System.currentTimeMillis()
    val isMine = capsule.creatorUid == currentUid
    val isUnlocked = TimeCapsuleDocumentMapper.isUnlocked(capsule, currentTotalScans, nowMillis)
    val canRead = isMine || isUnlocked
    val progress = TimeCapsuleDocumentMapper.progressFraction(capsule, currentTotalScans, nowMillis)

    var loadedBody by rememberSaveable(capsule.id) { mutableStateOf(capsule.body) }
    var loadedMediaUrl by rememberSaveable(capsule.id) { mutableStateOf(capsule.mediaUrl) }
    var errorMessage by rememberSaveable(capsule.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(capsule.id, canRead) {
        if (canRead && loadedBody == null) {
            when (val res = onLoadPayload(capsule)) {
                is NecklaceResult.Success -> {
                    loadedBody = res.value.first
                    loadedMediaUrl = res.value.second
                }
                is NecklaceResult.Failure -> {
                    errorMessage = res.error.message
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NeckplaceColors.ObsidianSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val senderLabel = if (isMine) "Sen" else (partnerDisplayName ?: "Partnerin")
            if (!canRead) {
                PulseGlowRing(size = 128.dp, showPendantLineArt = true)
                Spacer(modifier = Modifier.height(14.dp))
                SectionOverlineLabel(text = "KİLİTLİ ZAMAN KAPSÜLÜ")
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = capsule.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "$senderLabel tarafından mühürlendi. Zamanı veya okutma hedefi gelince otomatik açılacak.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(16.dp))
                NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = TimeCapsuleDocumentMapper.formatCountdownLabelTr(capsule, currentTotalScans, nowMillis),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = NeckplaceColors.ObsidianSurfaceElevated,
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                NeckplacePrimaryButton(
                    text = "Anladım",
                    onClick = onDismiss,
                )
            } else {
                Icon(
                    imageVector = if (isUnlocked) Icons.Outlined.LockOpen else Icons.Outlined.LockClock,
                    contentDescription = null,
                    tint = if (isUnlocked) extended.success else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                SectionOverlineLabel(
                    text = when {
                        isUnlocked -> "AÇILAN ZAMAN KAPSÜLÜ"
                        else -> "KENDİ KAPSÜLÜN (ÖNİZLEME)"
                    },
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = capsule.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                if (!isUnlocked && isMine) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Partnerin kilit açılana kadar bu içeriği göremez (${TimeCapsuleDocumentMapper.formatCountdownLabelTr(capsule, currentTotalScans, nowMillis)}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))

                if (errorMessage == null && !loadedMediaUrl.isNullOrBlank()) {
                    PhotoNotePreviewCard(
                        imageUrl = loadedMediaUrl!!,
                        contentDescription = capsule.title,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                NeckplaceMetalCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = true,
                ) {
                    Text(
                        text = loadedBody ?: errorMessage ?: "Kapsül açılıyor...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (errorMessage != null) {
                            NeckplaceColors.ErrorCrimson
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "$senderLabel · ${CoupleDashboardMapper.formatRelativeTimeTr(capsule.createdAtEpochMillis)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.success,
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                NeckplacePrimaryButton(
                    text = "Kapat",
                    onClick = onDismiss,
                )
            }
        }
    }
}
