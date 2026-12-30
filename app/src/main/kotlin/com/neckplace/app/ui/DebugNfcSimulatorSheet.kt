package com.neckplace.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.neckplace.core.nfc.DebugNfcScenario
import com.neckplace.core.nfc.DebugNfcScenarios
import com.neckplace.core.nfc.NdefMessageParser
import com.neckplace.core.nfc.NdefTagExtractor
import com.neckplace.core.nfc.NfcProvisionSpec
import com.neckplace.core.nfc.NfcReadEvent
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugNfcSimulatorSheet(
    onDismiss: () -> Unit,
    onSimulateEvent: (NfcReadEvent, String?) -> Unit,
    onArmTagWrite: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customUrl by rememberSaveable {
        mutableStateOf("${NdefMessageParser.TAG_URL_PREFIX}NP-CUSTOM-001")
    }
    var provisionSerial by rememberSaveable { mutableStateOf("NP-TEST-000101") }
    var provisionError by rememberSaveable { mutableStateOf<String?>(null) }
    val extended = NeckplaceThemeTokens.extendedColors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NeckplaceColors.ObsidianBackground,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionOverlineLabel(text = "Yalnızca DEBUG derlemesi")
            Text(
                text = "NFC Simülatörü & Yazıcı",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Fiziksel kolye olmadan bir senaryoya dokun veya boş bir NTAG213 / 215 / 216 etikete Neckplace bağlantısı + AAR yaz.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(4.dp))
            SectionOverlineLabel(text = "Test Etiketi Yaz (Provizyon)")
            OutlinedTextField(
                value = provisionSerial,
                onValueChange = {
                    provisionSerial = it
                    provisionError = null
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = provisionError != null,
                label = { Text("Kolye Seri No") },
                supportingText = {
                    val errorText = provisionError
                    if (errorText != null) {
                        Text(errorText, color = NeckplaceColors.ErrorCrimson)
                    } else {
                        Text("${NdefMessageParser.TAG_URL_PREFIX}${provisionSerial.trim()} + AAR")
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = extended.hairline,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
            NeckplacePrimaryButton(
                text = "Etikete Yazma Modunu Başlat",
                onClick = {
                    val validation = NfcProvisionSpec.buildTagUrl(provisionSerial)
                    if (validation.isSuccess) {
                        onArmTagWrite(provisionSerial.trim())
                        onDismiss()
                    } else {
                        provisionError = validation.exceptionOrNull()?.message
                    }
                },
            )

            Spacer(modifier = Modifier.height(8.dp))
            SectionOverlineLabel(text = "Simülasyon Senaryoları")

            DebugNfcScenarios.all.forEach { scenario ->
                SimulatorScenarioRow(
                    scenario = scenario,
                    onClick = {
                        onSimulateEvent(
                            scenario.toReadEvent(),
                            scenario.expectedAction?.name ?: "INVALID_TAG",
                        )
                        onDismiss()
                    },
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            SectionOverlineLabel(text = "Özel URL Testi")
            OutlinedTextField(
                value = customUrl,
                onValueChange = { customUrl = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("NFC URI") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = extended.hairline,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
            NeckplaceSecondaryButton(
                text = "Özel URL Okut",
                onClick = {
                    if (customUrl.isNotBlank()) {
                        val event = NdefTagExtractor.extractNecklaceEvent(
                            uriCandidates = listOf(customUrl.trim()),
                            uidHex = "04C05700000001",
                        )
                        onSimulateEvent(event, "CUSTOM_URL")
                        onDismiss()
                    }
                },
            )
        }
    }
}

@Composable
private fun SimulatorScenarioRow(
    scenario: DebugNfcScenario,
    onClick: () -> Unit,
) {
    val badgeColor = if (scenario.expectedAction == null) {
        NeckplaceColors.ErrorCrimson
    } else {
        MaterialTheme.colorScheme.primary
    }
    NeckplaceMetalCard(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = scenario.id == "PARTNER" || scenario.id == "UNCLAIMED_PAIR",
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = scenario.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = scenario.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = scenario.expectedAction?.name ?: "INVALID",
                style = MaterialTheme.typography.labelSmall,
                color = badgeColor,
            )
        }
    }
}
