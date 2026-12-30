package com.neckplace.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.neckplace.core.model.Couple
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.SharedTheme
import com.neckplace.core.network.CoupleDocumentMapper
import com.neckplace.core.network.PairingService
import com.neckplace.core.network.RelationshipDates
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.PulseGlowRing
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairRitualSheet(
    serialNo: String,
    rawUrl: String,
    pairingService: PairingService,
    initialTheme: SharedTheme,
    initialDates: RelationshipDates,
    onCompleted: (couple: Couple, theme: SharedTheme, dates: RelationshipDates) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val extended = NeckplaceThemeTokens.extendedColors

    var selectedTheme by rememberSaveable { mutableStateOf(initialTheme) }
    var anniversaryText by rememberSaveable {
        mutableStateOf(CoupleDocumentMapper.formatEpochForInput(initialDates.anniversaryDateEpochMillis))
    }
    var firstMetText by rememberSaveable {
        mutableStateOf(CoupleDocumentMapper.formatEpochForInput(initialDates.firstMetDateEpochMillis))
    }
    var isWorking by rememberSaveable { mutableStateOf(false) }
    var isSuccess by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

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
            if (isSuccess) {
                Icon(
                    imageVector = Icons.Outlined.Verified,
                    contentDescription = null,
                    tint = extended.success,
                    modifier = Modifier.size(52.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                SectionOverlineLabel(text = "RİTÜEL TAMAMLANDI")
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Çift Bağı Kuruldu!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Ortak temanız ve özel günleriniz Biz ekranında canlı olarak görünecek.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(20.dp))
                NeckplacePrimaryButton(
                    text = "Harika, Devam Et",
                    onClick = onDismiss,
                )
                return@Column
            }

            PulseGlowRing(size = 112.dp, showPendantLineArt = true)
            Spacer(modifier = Modifier.height(12.dp))
            SectionOverlineLabel(text = "ÇİFT KOLYE RİTÜELİ")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Bağınızı Başlatın",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$serialNo eş kolyesi doğrulandı. Ortak temanızı ve özel tarihlerinizi seçebilirsiniz.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(18.dp))
            SharedThemePickerRow(
                selectedTheme = selectedTheme,
                onSelect = { selectedTheme = it },
            )

            Spacer(modifier = Modifier.height(16.dp))
            RelationshipDateFields(
                anniversaryText = anniversaryText,
                onAnniversaryChange = {
                    anniversaryText = it
                    errorMessage = null
                },
                firstMetText = firstMetText,
                onFirstMetChange = {
                    firstMetText = it
                    errorMessage = null
                },
            )

            errorMessage?.let { err ->
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = NeckplaceColors.ErrorCrimson,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            NeckplacePrimaryButton(
                text = if (isWorking) "Bağ Kuruluyor..." else "Bağı Tamamla",
                enabled = !isWorking,
                onClick = {
                    val annivRes = CoupleDocumentMapper.parseDateInputToEpochMillis(anniversaryText)
                    val metRes = CoupleDocumentMapper.parseDateInputToEpochMillis(firstMetText)
                    val dateError = annivRes.exceptionOrNull()?.message ?: metRes.exceptionOrNull()?.message
                    if (dateError != null) {
                        errorMessage = dateError
                        return@NeckplacePrimaryButton
                    }
                    isWorking = true
                    errorMessage = null
                    val dates = RelationshipDates(
                        anniversaryDateEpochMillis = annivRes.getOrNull(),
                        firstMetDateEpochMillis = metRes.getOrNull(),
                    )
                    scope.launch {
                        when (val res = pairingService.pairByPairGroup(serialNo, rawUrl)) {
                            is NecklaceResult.Success -> {
                                onCompleted(res.value, selectedTheme, dates)
                                isSuccess = true
                            }
                            is NecklaceResult.Failure -> errorMessage = res.error.message
                        }
                        isWorking = false
                    }
                },
            )
            Spacer(modifier = Modifier.height(8.dp))
            NeckplaceSecondaryButton(
                text = "Daha Sonra",
                onClick = onDismiss,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RelationshipDatesSheet(
    initialTheme: SharedTheme,
    initialDates: RelationshipDates,
    onSave: (theme: SharedTheme, dates: RelationshipDates) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTheme by rememberSaveable { mutableStateOf(initialTheme) }
    var anniversaryText by rememberSaveable {
        mutableStateOf(CoupleDocumentMapper.formatEpochForInput(initialDates.anniversaryDateEpochMillis))
    }
    var firstMetText by rememberSaveable {
        mutableStateOf(CoupleDocumentMapper.formatEpochForInput(initialDates.firstMetDateEpochMillis))
    }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val previewMillis = CoupleDocumentMapper.parseDateInputToEpochMillis(anniversaryText).getOrNull()
        ?: CoupleDocumentMapper.parseDateInputToEpochMillis(firstMetText).getOrNull()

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
            SectionOverlineLabel(text = "ÖZEL GÜNLER & TEMA")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Birlikte Geçen Zaman",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(14.dp))

            previewMillis?.let { millis ->
                NeckplaceMetalCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = true,
                ) {
                    Text(
                        text = "${CoupleDocumentMapper.daysTogetherSince(millis)} Gün",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Başlangıç: ${CoupleDocumentMapper.formatEpochForDisplay(millis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            SharedThemePickerRow(
                selectedTheme = selectedTheme,
                onSelect = { selectedTheme = it },
            )

            Spacer(modifier = Modifier.height(16.dp))
            RelationshipDateFields(
                anniversaryText = anniversaryText,
                onAnniversaryChange = {
                    anniversaryText = it
                    errorMessage = null
                },
                firstMetText = firstMetText,
                onFirstMetChange = {
                    firstMetText = it
                    errorMessage = null
                },
            )

            errorMessage?.let { err ->
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = NeckplaceColors.ErrorCrimson,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            NeckplacePrimaryButton(
                text = "Kaydet",
                onClick = {
                    val annivRes = CoupleDocumentMapper.parseDateInputToEpochMillis(anniversaryText)
                    val metRes = CoupleDocumentMapper.parseDateInputToEpochMillis(firstMetText)
                    val dateError = annivRes.exceptionOrNull()?.message ?: metRes.exceptionOrNull()?.message
                    if (dateError != null) {
                        errorMessage = dateError
                        return@NeckplacePrimaryButton
                    }
                    onSave(
                        selectedTheme,
                        RelationshipDates(
                            anniversaryDateEpochMillis = annivRes.getOrNull(),
                            firstMetDateEpochMillis = metRes.getOrNull(),
                        ),
                    )
                    onDismiss()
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

@Composable
private fun SharedThemePickerRow(
    selectedTheme: SharedTheme,
    onSelect: (SharedTheme) -> Unit,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionOverlineLabel(text = "ORTAK METALİK TEMA")
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                SharedTheme.OBSIDIAN_GOLD to "Gold",
                SharedTheme.SILVER_MOON to "Silver",
                SharedTheme.ROSE_QUARTZ to "Rose",
            ).forEach { (theme, label) ->
                val selected = selectedTheme == theme
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(theme) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else extended.hairline,
                    ),
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(vertical = 10.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RelationshipDateFields(
    anniversaryText: String,
    onAnniversaryChange: (String) -> Unit,
    firstMetText: String,
    onFirstMetChange: (String) -> Unit,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = extended.hairline,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        cursorColor = MaterialTheme.colorScheme.primary,
    )
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = anniversaryText,
            onValueChange = onAnniversaryChange,
            label = { Text("Yıldönümü Tarihi (Opsiyonel)") },
            placeholder = { Text("GG.AA.YYYY (ör. 14.02.2025)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
        )
        OutlinedTextField(
            value = firstMetText,
            onValueChange = onFirstMetChange,
            label = { Text("İlk Tanışma Tarihi (Opsiyonel)") },
            placeholder = { Text("GG.AA.YYYY (ör. 01.09.2024)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
        )
    }
}
