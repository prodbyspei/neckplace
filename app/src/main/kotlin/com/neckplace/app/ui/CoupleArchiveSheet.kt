package com.neckplace.app.ui

import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.network.CoupleArchivePolicy
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoupleArchiveAndExportSheet(
    isPaired: Boolean,
    isDebugPreview: Boolean,
    exportFilename: String,
    buildExportJson: () -> String,
    onArchiveCouple: suspend (confirmPhrase: String) -> NecklaceResult<Unit>,
    onArchivedSuccess: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val extended = NeckplaceThemeTokens.extendedColors

    var exportStatusText by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmInput by rememberSaveable { mutableStateOf("") }
    var isArchiving by rememberSaveable { mutableStateOf(false) }
    var archiveError by rememberSaveable { mutableStateOf<String?>(null) }
    val isConfirmationValid = CoupleArchivePolicy.validateConfirmation(confirmInput) == null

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
            SectionOverlineLabel(text = "VERİ & EŞLEŞME YÖNETİMİ")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Dışa Aktar ve Bağ Yönetimi",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(16.dp))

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
                        text = "Verilerini Dışa Aktar (JSON)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Çift bilgileri, özel tarihler, kayıtlı kolyeler ve son Pulse geçmişin paylaşılır. E-posta veya FCM token gibi gizli veriler eklenmez.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Dosya: $exportFilename",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(12.dp))
                NeckplacePrimaryButton(
                    text = "JSON Olarak Paylaş / Kaydet",
                    onClick = {
                        val json = buildExportJson()
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TITLE, exportFilename)
                            putExtra(Intent.EXTRA_SUBJECT, exportFilename)
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(shareIntent, "Veri Dışa Aktar"))
                            exportStatusText = "Paylaşım ekranı açıldı."
                        }.onFailure {
                            exportStatusText = "Paylaşım başlatılamadı."
                        }
                    },
                )
                Spacer(modifier = Modifier.height(8.dp))
                NeckplaceSecondaryButton(
                    text = "JSON İçeriğini Kopyala",
                    onClick = {
                        clipboard.setText(AnnotatedString(buildExportJson()))
                        exportStatusText = "JSON panoya kopyalandı."
                    },
                )
                exportStatusText?.let { status ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.success,
                    )
                }
            }

            if (isPaired) {
                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = extended.hairline)
                Spacer(modifier = Modifier.height(18.dp))

                NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.LinkOff,
                            contentDescription = null,
                            tint = NeckplaceColors.ErrorCrimson,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Çift Bağını Kopar ve Arşivle",
                            style = MaterialTheme.typography.titleMedium,
                            color = NeckplaceColors.ErrorCrimson,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "İlişki kaydınız arşivlenir, iki hesabın bağı güvenle ayrılır ve kolyen yeni bir eşleşmeye hazır hale gelir. İşlemden önce yukarıdan JSON yedeğini almanı öneririz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isDebugPreview) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Not: Debug önizlemede yerel eşleşme sıfırlanır; yayında POST /v1/couples/archive çağrılır.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = confirmInput,
                        onValueChange = {
                            confirmInput = it
                            archiveError = null
                        },
                        label = { Text("Onay için ${CoupleArchivePolicy.CONFIRMATION_KEYWORD} yaz") },
                        placeholder = { Text(CoupleArchivePolicy.CONFIRMATION_KEYWORD) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeckplaceColors.ErrorCrimson,
                            unfocusedBorderColor = extended.hairline,
                            focusedLabelColor = NeckplaceColors.ErrorCrimson,
                            cursorColor = NeckplaceColors.ErrorCrimson,
                        ),
                    )
                    archiveError?.let { err ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = NeckplaceColors.ErrorCrimson,
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    NeckplacePrimaryButton(
                        text = if (isArchiving) "Arşivleniyor..." else "Bağı Kopar ve Arşivle",
                        enabled = isConfirmationValid && !isArchiving,
                        onClick = {
                            isArchiving = true
                            archiveError = null
                            scope.launch {
                                when (val res = onArchiveCouple(confirmInput)) {
                                    is NecklaceResult.Success -> {
                                        onArchivedSuccess()
                                        onDismiss()
                                    }
                                    is NecklaceResult.Failure -> {
                                        archiveError = res.error.message
                                    }
                                }
                                isArchiving = false
                            }
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            NeckplaceSecondaryButton(
                text = "Kapat",
                onClick = onDismiss,
            )
        }
    }
}
