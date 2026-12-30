package com.neckplace.app.ui

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.neckplace.core.model.Necklace
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LostModeEditorSheet(
    necklace: Necklace,
    onDismiss: () -> Unit,
    onSave: (enabled: Boolean, lostMessage: String?) -> Unit,
    onPreviewFinderView: (previewMessage: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var enabled by rememberSaveable(necklace.serialNo, necklace.lostModeEnabled) {
        mutableStateOf(necklace.lostModeEnabled)
    }
    var message by rememberSaveable(necklace.serialNo, necklace.lostMessage) {
        mutableStateOf(necklace.lostMessage.orEmpty())
    }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val hasPiiWarning = LostAndTransferPolicy.containsPotentialPersonalInfo(message)
    val extended = NeckplaceThemeTokens.extendedColors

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
            SectionOverlineLabel(text = "KAYIP / ÇALINTI KORUMASI")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Kayıp Modu Ayarları",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(14.dp))

            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth(), accentBorder = enabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (enabled) "Kayıp Modu Açık" else "Kayıp Modu Kapalı",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Açıkken kolyeyi okutan herkes yalnızca aşağıdaki güvenli notu görür.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NeckplaceColors.ObsidianBackground,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = message,
                onValueChange = {
                    if (it.length <= LostAndTransferPolicy.MAX_LOST_MESSAGE_LENGTH + 20) {
                        message = it
                        error = LostAndTransferPolicy.validateLostMessage(it)
                    }
                },
                label = { Text("Bulan Kişiye Gösterilecek Mesaj") },
                placeholder = { Text(LostAndTransferPolicy.DEFAULT_LOST_MESSAGE) },
                minLines = 3,
                maxLines = 5,
                isError = error != null,
                supportingText = {
                    Text(error ?: "${message.trim().length}/${LostAndTransferPolicy.MAX_LOST_MESSAGE_LENGTH}")
                },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = extended.hairline,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Hazır güvenli mesajlar:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LostAndTransferPolicy.presetLostMessages.forEach { preset ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                message = preset
                                error = null
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, extended.hairline),
                    ) {
                        Text(
                            text = preset,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            if (hasPiiWarning) {
                Spacer(modifier = Modifier.height(12.dp))
                NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.PrivacyTip,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Gizlilik uyarısı: Mesajda telefon veya e-posta görünüyor. İstersen kişisel bilgi yerine Neckplace destek mesajı kullanabilirsin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            NeckplacePrimaryButton(
                text = "Kaydet",
                enabled = error == null,
                onClick = { onSave(enabled, LostAndTransferPolicy.normalizeLostMessage(message)) },
            )
            Spacer(modifier = Modifier.height(8.dp))
            NeckplaceSecondaryButton(
                text = "Bulan Kişi Ekranını Önizle",
                onClick = {
                    onPreviewFinderView(LostAndTransferPolicy.resolveFinderMessage(message))
                },
            )
            Spacer(modifier = Modifier.height(8.dp))
            NeckplaceSecondaryButton(
                text = "Kapat",
                onClick = onDismiss,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LostFoundSheet(
    serialNo: String,
    modelCode: String,
    message: String?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val modelLabel = ClaimWizardPolicy.formatModelLabel(modelCode)
    val safeMessage = LostAndTransferPolicy.resolveFinderMessage(message)
    val extended = NeckplaceThemeTokens.extendedColors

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
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            SectionOverlineLabel(text = "LOST & FOUND")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Bu Kolye Kayıp Modunda",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))

            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
                Text(
                    text = safeMessage,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                HorizontalDivider(color = extended.hairline, modifier = Modifier.padding(vertical = 12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Seri No",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = serialNo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Model",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = modelLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Gizlilik koruması gereği kolye sahibinin adı, e-posta adresi veya hesap bilgileri burada paylaşılmaz.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(20.dp))
            NeckplacePrimaryButton(
                text = "Neckplace Destek İle İletişime Geç",
                onClick = {
                    val uri = LostAndTransferPolicy.buildSupportMailtoUri(
                        subject = "Kayıp Kolye - $serialNo",
                        body = LostAndTransferPolicy.buildLostFoundSupportBody(serialNo, modelLabel),
                    )
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(uri)))
                    }
                },
            )
            Spacer(modifier = Modifier.height(8.dp))
            NeckplaceSecondaryButton(
                text = "Kapat",
                onClick = onDismiss,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LockedNecklaceSheet(
    serialNo: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = NeckplaceColors.ErrorCrimson,
                modifier = Modifier.size(48.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            SectionOverlineLabel(text = "GÜVENLİK KİLİDİ")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Kolye Donduruldu",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(12.dp))
            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "$serialNo seri numaralı kolye güvenlik veya devir süreci nedeniyle dondurulmuş durumda. Bu kolyede düzenleme veya sahiplenme işlemi yapılamaz.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            NeckplacePrimaryButton(
                text = "Destek Ekibine Ulaş",
                onClick = {
                    val uri = LostAndTransferPolicy.buildSupportMailtoUri(
                        subject = "Dondurulmuş Kolye - $serialNo",
                        body = LostAndTransferPolicy.buildLockedSupportBody(serialNo),
                    )
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(uri)))
                    }
                },
            )
            Spacer(modifier = Modifier.height(8.dp))
            NeckplaceSecondaryButton(
                text = "Kapat",
                onClick = onDismiss,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GiftTransferSheet(
    necklace: Necklace,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var confirmedOwner by rememberSaveable(necklace.serialNo) { mutableStateOf(false) }
    val modelLabel = ClaimWizardPolicy.formatModelLabel(necklace.modelCode)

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.CardGiftcard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                SectionOverlineLabel(text = "HEDİYE / DEVİR")
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Kolyeyi Devret veya Sıfırla",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(12.dp))

            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Güvenli Sahiplik Koruması",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Çalınma ve yetkisiz devirleri önlemek için kolye sıfırlama işlemi yalnızca sunucu (Cloud Run Admin SDK) / destek onayıyla yapılır. Kolyen yeni sahibi tarafından kaydedildiğinde önceki özel notlar ve çift geçmişi aktarılmaz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { confirmedOwner = !confirmedOwner },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = confirmedOwner,
                    onCheckedChange = { confirmedOwner = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.primary,
                        checkmarkColor = NeckplaceColors.ObsidianBackground,
                    ),
                )
                Text(
                    text = "${necklace.serialNo} kolyesinin bana ait olduğunu ve hediye/devir için sıfırlama talep ettiğimi onaylıyorum.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            NeckplacePrimaryButton(
                text = "Devir Talebi E-postası Hazırla",
                enabled = confirmedOwner,
                onClick = {
                    val uri = LostAndTransferPolicy.buildSupportMailtoUri(
                        subject = "Kolye Devir Talebi - ${necklace.serialNo}",
                        body = LostAndTransferPolicy.buildGiftTransferBody(
                            serialNo = necklace.serialNo,
                            chipType = necklace.chipType,
                            modelLabel = modelLabel,
                        ),
                    )
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(uri)))
                    }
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
