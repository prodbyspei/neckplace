package com.neckplace.app.ui

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.neckplace.app.R
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.network.KvkkDataSummaryItem
import com.neckplace.core.network.SecurityAndPrivacyPolicy
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.PulseGlowRing
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens
import kotlinx.coroutines.launch

@Composable
fun BiometricLockOverlay(
    statusMessage: String?,
    onUnlockClick: () -> Unit,
    onSignOutClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NeckplaceColors.ObsidianBackground)
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SectionOverlineLabel(text = stringResource(R.string.lock_overline))
            Spacer(modifier = Modifier.height(10.dp))
            PulseGlowRing(
                size = 152.dp,
                icon = Icons.Outlined.Lock,
                contentDescriptionText = stringResource(R.string.lock_unlock_cd),
                onClick = onUnlockClick,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = stringResource(R.string.lock_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.lock_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (!statusMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(modifier = Modifier.height(28.dp))
            NeckplacePrimaryButton(
                text = stringResource(R.string.lock_unlock_btn),
                onClick = onUnlockClick,
            )
            Spacer(modifier = Modifier.height(10.dp))
            NeckplaceSecondaryButton(
                text = stringResource(R.string.settings_sign_out),
                onClick = onSignOutClick,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityAndPrivacySheet(
    biometricLockEnabled: Boolean,
    isPaired: Boolean,
    isDebugPreview: Boolean,
    lastExportLabel: String?,
    kvkkSummaryItems: List<KvkkDataSummaryItem>,
    exportFilename: String,
    buildFullExportJson: () -> String,
    onExportCompleted: () -> Unit,
    onToggleBiometricLock: (Boolean) -> Unit,
    onClearLocalCache: () -> Unit,
    onOpenArchiveSheet: () -> Unit,
    onDeleteAccount: suspend () -> NecklaceResult<Unit>,
    onAccountDeleted: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val extended = NeckplaceThemeTokens.extendedColors

    var exportStatus by rememberSaveable { mutableStateOf<String?>(null) }
    var cacheStatus by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmKeyword by rememberSaveable { mutableStateOf("") }
    var acknowledgedIrreversible by rememberSaveable { mutableStateOf(false) }
    var isDeleting by rememberSaveable { mutableStateOf(false) }
    var deleteError by rememberSaveable { mutableStateOf<String?>(null) }

    val canDeleteNow = SecurityAndPrivacyPolicy.validateDeleteConfirmation(
        rawKeyword = confirmKeyword,
        acknowledgedIrreversible = acknowledgedIrreversible,
        isPaired = isPaired,
    ) == null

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
            SectionOverlineLabel(text = "GÜVENLİK, GİZLİLİK & KVKK")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Gizlilik Merkezi",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(16.dp))

            NeckplaceMetalCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = biometricLockEnabled,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = null,
                        tint = if (biometricLockEnabled) extended.success else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (biometricLockEnabled) {
                            "Biyometrik Uygulama Kilidi Açık"
                        } else {
                            "Biyometrik Uygulama Kilidi Kapalı"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Uygulama arka plana alındığında anılar ve gizli notlar otomatik kilitlenir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                NeckplaceSecondaryButton(
                    text = if (biometricLockEnabled) "Kilidi Kapat" else "Kilidi Etkinleştir",
                    onClick = { onToggleBiometricLock(!biometricLockEnabled) },
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.PrivacyTip,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "KVKK Veri Özeti",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                kvkkSummaryItems.forEachIndexed { index, item ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = extended.hairline,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tam Kişisel Veri İndir (JSON)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Dosya: $exportFilename",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (!lastExportLabel.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Son dışa aktarım: $lastExportLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                NeckplacePrimaryButton(
                    text = "Veri Paketini Paylaş",
                    onClick = {
                        val payload = buildFullExportJson()
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, exportFilename)
                            putExtra(Intent.EXTRA_TEXT, payload)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(shareIntent, "KVKK Veri Paketi"))
                            onExportCompleted()
                            exportStatus = "Paylaşım menüsü açıldı ($exportFilename)."
                        }.onFailure {
                            clipboard.setText(AnnotatedString(payload))
                            onExportCompleted()
                            exportStatus = "JSON veri paketi panoya kopyalandı."
                        }
                    },
                )
                Spacer(modifier = Modifier.height(8.dp))
                NeckplaceSecondaryButton(
                    text = "JSON'u Panoya Kopyala",
                    onClick = {
                        clipboard.setText(AnnotatedString(buildFullExportJson()))
                        onExportCompleted()
                        exportStatus = "Kişisel veri paketi panoya kopyalandı."
                    },
                )
                if (!exportStatus.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = exportStatus.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.success,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Yerel Önbellek Temizliği",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Hesabını silmeden cihazdaki çevrimdışı anıları, şarkı/konum pinlerini ve widget önbelleğini temizler.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(10.dp))
                NeckplaceSecondaryButton(
                    text = "Yerel Önbelleği Temizle",
                    onClick = {
                        onClearLocalCache()
                        cacheStatus = "Cihazdaki yerel önbellek temizlendi."
                    },
                )
                if (!cacheStatus.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = cacheStatus.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.success,
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteForever,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Kalıcı Hesap Silme",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    if (isPaired) {
                        Text(
                            text = "Güvenlik kuralları gereği hesabını silmeden önce aktif çift bağını arşivlemen gerekiyor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        NeckplaceSecondaryButton(
                            text = "Bağ Yönetimine Git",
                            onClick = {
                                onDismiss()
                                onOpenArchiveSheet()
                            },
                        )
                    } else {
                        Text(
                            text = if (isDebugPreview) {
                                "Önizleme modundasın: bu işlem cihazdaki tüm yerel verileri ve önizleme oturumunu temizler."
                            } else {
                                "Profil belgelerin (/users ve /users_private), cihaz önbelleğin ve Firebase Auth hesabın kalıcı olarak silinir."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = confirmKeyword,
                            onValueChange = {
                                confirmKeyword = it
                                deleteError = null
                            },
                            singleLine = true,
                            label = { Text("Onaylamak için SİL yaz") },
                            placeholder = { Text("SİL") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.error,
                                unfocusedBorderColor = extended.hairline,
                                focusedLabelColor = MaterialTheme.colorScheme.error,
                                cursorColor = MaterialTheme.colorScheme.error,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Start,
                        ) {
                            Checkbox(
                                checked = acknowledgedIrreversible,
                                onCheckedChange = {
                                    acknowledgedIrreversible = it
                                    deleteError = null
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = MaterialTheme.colorScheme.error,
                                    checkmarkColor = NeckplaceColors.ObsidianBackground,
                                ),
                            )
                            Text(
                                text = "Bu işlemin geri alınamayacağını anlıyorum.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (!deleteError.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = deleteError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val validation = SecurityAndPrivacyPolicy.validateDeleteConfirmation(
                                    rawKeyword = confirmKeyword,
                                    acknowledgedIrreversible = acknowledgedIrreversible,
                                    isPaired = isPaired,
                                )
                                if (validation != null) {
                                    deleteError = validation.message
                                    return@Button
                                }
                                if (isDeleting) return@Button
                                isDeleting = true
                                deleteError = null
                                scope.launch {
                                    when (val result = onDeleteAccount()) {
                                        is NecklaceResult.Success -> {
                                            onDismiss()
                                            onAccountDeleted()
                                        }
                                        is NecklaceResult.Failure -> {
                                            deleteError = result.error.message
                                        }
                                    }
                                    isDeleting = false
                                }
                            },
                            enabled = canDeleteNow && !isDeleting,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = NeckplaceColors.ObsidianBackground,
                                disabledContainerColor = NeckplaceColors.ObsidianSurfaceElevated,
                                disabledContentColor = NeckplaceColors.AshMuted,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                        ) {
                            Text(
                                text = if (isDeleting) "Hesap Siliniyor…" else "Hesabımı Kalıcı Olarak Sil",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}
