package com.neckplace.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.neckplace.core.model.Necklace
import com.neckplace.core.model.NecklaceStatus
import com.neckplace.core.network.NecklaceDocumentMapper
import com.neckplace.core.ui.components.CertificateHeroCard
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens

@Composable
fun NecklaceCertificateScreen(
    necklaces: List<Necklace>,
    isSamplePreview: Boolean,
    errorMessage: String?,
    onOpenScan: () -> Unit,
    onUpdatePreferences: (
        serialNo: String,
        nickname: String?,
        lostModeEnabled: Boolean,
        lostMessage: String?,
    ) -> Unit,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    val scroll = rememberScrollState()
    var selectedIndex by rememberSaveable(necklaces.size) { mutableIntStateOf(0) }
    var showCareGuide by rememberSaveable { mutableStateOf(false) }
    var showNicknameEditor by rememberSaveable { mutableStateOf(false) }
    var showLostModeEditor by rememberSaveable { mutableStateOf(false) }
    var showLostPreviewMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var showGiftTransfer by rememberSaveable { mutableStateOf(false) }

    val safeIndex = selectedIndex.coerceIn(0, (necklaces.size - 1).coerceAtLeast(0))
    val activeNecklace = necklaces.getOrNull(safeIndex)
    val canEditActive = activeNecklace?.let {
        LostAndTransferPolicy.canOwnerEditPreferences(it.status)
    } ?: false

    if (showCareGuide) {
        CareGuideBottomSheet(onDismiss = { showCareGuide = false })
    }

    if (showNicknameEditor && activeNecklace != null && canEditActive) {
        NicknameEditorBottomSheet(
            necklace = activeNecklace,
            onDismiss = { showNicknameEditor = false },
            onSave = { newNickname ->
                onUpdatePreferences(
                    activeNecklace.serialNo,
                    newNickname,
                    activeNecklace.lostModeEnabled,
                    activeNecklace.lostMessage,
                )
                showNicknameEditor = false
            },
        )
    }

    if (showLostModeEditor && activeNecklace != null && canEditActive) {
        LostModeEditorSheet(
            necklace = activeNecklace,
            onDismiss = { showLostModeEditor = false },
            onSave = { enabled, lostMessage ->
                onUpdatePreferences(
                    activeNecklace.serialNo,
                    activeNecklace.nickname,
                    enabled,
                    lostMessage,
                )
                showLostModeEditor = false
            },
            onPreviewFinderView = { preview ->
                showLostModeEditor = false
                showLostPreviewMessage = preview
            },
        )
    }

    if (showLostPreviewMessage != null && activeNecklace != null) {
        LostFoundSheet(
            serialNo = activeNecklace.serialNo,
            modelCode = activeNecklace.modelCode,
            message = showLostPreviewMessage,
            onDismiss = { showLostPreviewMessage = null },
        )
    }

    if (showGiftTransfer && activeNecklace != null) {
        GiftTransferSheet(
            necklace = activeNecklace,
            onDismiss = { showGiftTransfer = false },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                SectionOverlineLabel(text = "DİJİTAL SERTİFİKA")
                Text(
                    text = "Kolyem",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            IconButton(onClick = onOpenScan) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = "Kolye Tara",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        if (activeNecklace == null) {
            Spacer(modifier = Modifier.height(28.dp))
            CertificateHeroCard(
                title = "HENÜZ KOLYE KAYITLI DEĞİL",
                subtitle = "Kolyeni telefonuna yaklaştırarak dijital sertifikanı aktive et",
            )
            Spacer(modifier = Modifier.height(20.dp))
            NeckplacePrimaryButton(
                text = "İlk Kolyeni Tara (NFC)",
                onClick = onOpenScan,
            )
            Spacer(modifier = Modifier.height(10.dp))
            NeckplaceSecondaryButton(
                text = "Bakım Rehberini İncele",
                onClick = { showCareGuide = true },
            )
            return
        }

        if (necklaces.size > 1) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                necklaces.forEachIndexed { index, item ->
                    val selected = index == safeIndex
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { selectedIndex = index },
                        shape = RoundedCornerShape(999.dp),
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
                            text = item.nickname ?: ClaimWizardPolicy.formatModelLabel(item.modelCode),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelMedium,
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

        Spacer(modifier = Modifier.height(18.dp))

        val modelLabel = ClaimWizardPolicy.formatModelLabel(activeNecklace.modelCode)
        val displayTitle = activeNecklace.nickname ?: modelLabel
        CertificateHeroCard(
            title = displayTitle.uppercase(),
            subtitle = buildString {
                append(modelLabel)
                if (isSamplePreview) {
                    append(" · Örnek Sertifika")
                } else if (activeNecklace.pairGroupId != null) {
                    append(" · Çift Seti")
                }
            },
        )

        Spacer(modifier = Modifier.height(18.dp))

        NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
            CertificateDetailRow("Model", modelLabel)
            HorizontalDivider(color = extended.hairline, modifier = Modifier.padding(vertical = 12.dp))
            CertificateDetailRow("Seri Numarası", activeNecklace.serialNo)
            HorizontalDivider(color = extended.hairline, modifier = Modifier.padding(vertical = 12.dp))
            CertificateDetailRow("Çip Türü", ClaimWizardPolicy.formatChipLabel(activeNecklace.chipType))
            HorizontalDivider(color = extended.hairline, modifier = Modifier.padding(vertical = 12.dp))
            CertificateDetailRow("Toplam Okutma", activeNecklace.scanCount.toString())
            activeNecklace.pairGroupId?.let { pairId ->
                HorizontalDivider(color = extended.hairline, modifier = Modifier.padding(vertical = 12.dp))
                CertificateDetailRow("Set Kodu", pairId)
            }
            HorizontalDivider(color = extended.hairline, modifier = Modifier.padding(vertical = 12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Durum",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = null,
                        tint = when (activeNecklace.status) {
                            NecklaceStatus.ACTIVE -> extended.success
                            NecklaceStatus.LOST -> MaterialTheme.colorScheme.primary
                            else -> NeckplaceColors.ErrorCrimson
                        },
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (activeNecklace.status) {
                            NecklaceStatus.ACTIVE -> if (isSamplePreview) "Örnek Aktif" else "Doğrulandı"
                            NecklaceStatus.LOST -> "Kayıp Modunda"
                            NecklaceStatus.LOCKED -> "Donduruldu"
                            NecklaceStatus.UNCLAIMED -> "Kayıtsız"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = when (activeNecklace.status) {
                            NecklaceStatus.ACTIVE -> extended.success
                            NecklaceStatus.LOST -> MaterialTheme.colorScheme.primary
                            else -> NeckplaceColors.ErrorCrimson
                        },
                    )
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = NeckplaceColors.ErrorCrimson,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        NeckplaceMetalCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = if (canEditActive) ({ showNicknameEditor = true }) else null,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Takma Ad",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (!canEditActive) {
                            "Dondurulmuş kolyede düzenleme yapılamaz"
                        } else {
                            activeNecklace.nickname ?: "Kolyene özel bir isim eklemek için dokun"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (canEditActive) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Takma Adı Düzenle",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        NeckplaceMetalCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = activeNecklace.lostModeEnabled,
            onClick = if (canEditActive) ({ showLostModeEditor = true }) else null,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kayıp / Çalıntı Modu",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = when {
                            !canEditActive -> "Dondurulmuş kolyede değiştirilemez"
                            activeNecklace.lostModeEnabled -> "Açık · Mesajı düzenlemek veya önizlemek için dokun"
                            else -> "Kapalı · Güvenli iletişim mesajı ayarlamak için dokun"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = activeNecklace.lostModeEnabled,
                    enabled = canEditActive,
                    onCheckedChange = { enabled ->
                        onUpdatePreferences(
                            activeNecklace.serialNo,
                            activeNecklace.nickname,
                            enabled,
                            activeNecklace.lostMessage,
                        )
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NeckplaceColors.ObsidianBackground,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        NeckplacePrimaryButton(
            text = "Kolyeyi Tara (NFC)",
            onClick = onOpenScan,
        )
        Spacer(modifier = Modifier.height(10.dp))
        NeckplaceSecondaryButton(
            text = "Bakım Rehberi",
            onClick = { showCareGuide = true },
        )
        Spacer(modifier = Modifier.height(10.dp))
        NeckplaceSecondaryButton(
            text = "Hediye / Devir ve Sıfırlama",
            onClick = { showGiftTransfer = true },
        )
    }
}

@Composable
private fun CertificateDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NicknameEditorBottomSheet(
    necklace: Necklace,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var value by rememberSaveable(necklace.serialNo, necklace.nickname) {
        mutableStateOf(necklace.nickname.orEmpty())
    }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val extended = NeckplaceThemeTokens.extendedColors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NeckplaceColors.ObsidianSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            SectionOverlineLabel(text = necklace.serialNo)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Kolye Takma Adı",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = value,
                onValueChange = {
                    if (it.length <= NecklaceDocumentMapper.MAX_NICKNAME_LENGTH + 5) {
                        value = it
                        error = ClaimWizardPolicy.validateNickname(it)
                    }
                },
                label = { Text("Takma Ad (Opsiyonel)") },
                singleLine = true,
                isError = error != null,
                supportingText = {
                    Text(error ?: "${value.trim().length}/${NecklaceDocumentMapper.MAX_NICKNAME_LENGTH}")
                },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = extended.hairline,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
            )
            Spacer(modifier = Modifier.height(18.dp))
            NeckplacePrimaryButton(
                text = "Kaydet",
                enabled = error == null,
                onClick = { onSave(ClaimWizardPolicy.normalizeNickname(value)) },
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
private fun CareGuideBottomSheet(
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionOverlineLabel(text = "NECKPLACE BAKIM")
            Text(
                text = "Takı & NFC Bakım Rehberi",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Spa,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Parlaklığı Koruma",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Parfüm, krem, deniz suyu ve deterjanla doğrudan temastan kaçın. Kullanım sonrası yumuşak mikrofiber bezle hafifçe sil.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "NFC Çip Dayanıklılığı",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "NTAG 213, 215, 216 ve 424 DNA çipleri pil gerektirmez. Sert darbelerden ve yüksek ısıdan uzak tut; okuturken telefonun üst arka kısmına 1–2 cm yaklaştır.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            NeckplacePrimaryButton(
                text = "Anladım",
                onClick = onDismiss,
            )
        }
    }
}
