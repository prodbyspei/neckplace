package com.neckplace.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.neckplace.core.model.Couple
import com.neckplace.core.model.InviteDetails
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.network.PairingCodePolicy
import com.neckplace.core.network.PairingService
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairingBottomSheet(
    pairingService: PairingService,
    initialInviteCode: String? = null,
    isDebugPreview: Boolean,
    onPaired: (Couple) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = NeckplaceThemeTokens.extendedColors

    var selectedTab by rememberSaveable(initialInviteCode) {
        mutableIntStateOf(if (!initialInviteCode.isNullOrBlank()) 1 else 0)
    }
    var invite by remember { mutableStateOf<InviteDetails?>(null) }
    var codeInput by rememberSaveable(initialInviteCode) {
        mutableStateOf(PairingCodePolicy.normalizeCode(initialInviteCode.orEmpty()))
    }
    var isWorking by rememberSaveable { mutableStateOf(false) }
    var feedbackMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var pairedCouple by remember { mutableStateOf<Couple?>(null) }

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
            SectionOverlineLabel(text = "ÇİFT EŞLEŞTİRME")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Partnerinle Bağlan",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (isDebugPreview) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Debug önizleme eşleştirme modu aktif",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (pairedCouple != null) {
                val activeCouple = pairedCouple!!
                Icon(
                    imageVector = Icons.Outlined.Verified,
                    contentDescription = null,
                    tint = extended.success,
                    modifier = Modifier.size(48.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Eşleşme Tamamlandı!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Artık ${activeCouple.coupleId} alanında yalnızca ikinizin görebileceği bağ kuruldu.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(20.dp))
                NeckplacePrimaryButton(
                    text = "Harika, Biz Ekranına Dön",
                    onClick = onDismiss,
                )
                return@Column
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Kod Üret", "Kod Gir").forEachIndexed { index, title ->
                    val selected = selectedTab == index
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                selectedTab = index
                                errorMessage = null
                                feedbackMessage = null
                            },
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
                            text = title,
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

            Spacer(modifier = Modifier.height(18.dp))

            if (selectedTab == 0) {
                val activeInvite = invite
                if (activeInvite == null) {
                    NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Tek kullanımlık 6 haneli kod",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Ürettiğin davet kodu 24 saat geçerlidir ve sunucuda yalnızca SHA-256 özeti saklanır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    NeckplacePrimaryButton(
                        text = if (isWorking) "Kod Üretiliyor..." else "6 Haneli Davet Kodu Üret",
                        enabled = !isWorking,
                        onClick = {
                            isWorking = true
                            errorMessage = null
                            feedbackMessage = null
                            scope.launch {
                                when (val res = pairingService.createInvite()) {
                                    is NecklaceResult.Success -> invite = res.value
                                    is NecklaceResult.Failure -> errorMessage = res.error.message
                                }
                                isWorking = false
                            }
                        },
                    )
                } else {
                    NeckplaceMetalCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentBorder = true,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            SectionOverlineLabel(text = "DAVET KODUN (24 SAAT GEÇERLİ)")
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = PairingCodePolicy.formatSpacedCode(activeInvite.inviteCode),
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = activeInvite.qrPayload,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(
                                        ClipData.newPlainText("Neckplace Davet Kodu", activeInvite.inviteCode),
                                    )
                                    feedbackMessage = "Kod panoya kopyalandı."
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, extended.hairline),
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Kopyala", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Neckplace'te benimle eşleşmek için davet kodum: ${activeInvite.inviteCode}\n${activeInvite.qrPayload}",
                                        )
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(sendIntent, "Davet Bağlantısını Paylaş"))
                                    }
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Paylaş",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    NeckplaceSecondaryButton(
                        text = "Yeni Kod Üret",
                        onClick = {
                            if (!isWorking) {
                                isWorking = true
                                errorMessage = null
                                feedbackMessage = null
                                scope.launch {
                                    when (val res = pairingService.createInvite()) {
                                        is NecklaceResult.Success -> invite = res.value
                                        is NecklaceResult.Failure -> errorMessage = res.error.message
                                    }
                                    isWorking = false
                                }
                            }
                        },
                    )
                }
            } else {
                Text(
                    text = "Partnerinin paylaştığı 6 haneli kodu gir veya App Link ile otomatik doldur.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = {
                        codeInput = PairingCodePolicy.normalizeCode(it)
                        errorMessage = null
                    },
                    label = { Text("6 Haneli Davet Kodu") },
                    placeholder = { Text("482913") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = { Text("${codeInput.length}/6") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = extended.hairline,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    ),
                )
                Spacer(modifier = Modifier.height(16.dp))
                NeckplacePrimaryButton(
                    text = if (isWorking) "Eşleştiriliyor..." else "Eşleşmeyi Tamamla",
                    enabled = !isWorking && codeInput.length == PairingCodePolicy.CODE_LENGTH,
                    onClick = {
                        isWorking = true
                        errorMessage = null
                        feedbackMessage = null
                        scope.launch {
                            when (val res = pairingService.pairByInviteCode(codeInput)) {
                                is NecklaceResult.Success -> {
                                    pairedCouple = res.value
                                    onPaired(res.value)
                                }
                                is NecklaceResult.Failure -> errorMessage = res.error.message
                            }
                            isWorking = false
                        }
                    },
                )
            }

            feedbackMessage?.let { msg ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.success,
                    textAlign = TextAlign.Center,
                )
            }

            errorMessage?.let { err ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = NeckplaceColors.ErrorCrimson,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            NeckplaceSecondaryButton(
                text = "Kapat",
                onClick = onDismiss,
            )
        }
    }
}
