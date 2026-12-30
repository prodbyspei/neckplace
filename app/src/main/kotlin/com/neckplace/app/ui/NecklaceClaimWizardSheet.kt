package com.neckplace.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Verified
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.neckplace.core.model.ClaimResult
import com.neckplace.core.model.ScannedNecklaceSummary
import com.neckplace.core.ui.components.CertificateHeroCard
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.PulseGlowRing
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NecklaceClaimWizardSheet(
    step: ClaimWizardStep,
    summary: ScannedNecklaceSummary?,
    claimResult: ClaimResult?,
    errorMessage: String?,
    onStepChange: (ClaimWizardStep) -> Unit,
    onConfirmClaim: (nickname: String?) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onStartPairRitual: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nickname by rememberSaveable(summary?.serialNo) { mutableStateOf("") }
    var nicknameError by rememberSaveable { mutableStateOf<String?>(null) }
    val extended = NeckplaceThemeTokens.extendedColors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NeckplaceColors.ObsidianSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WizardProgressRow(currentStep = step.stepIndex)
            Spacer(modifier = Modifier.height(18.dp))

            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                label = "claimWizardStep",
            ) { current ->
                when (current) {
                    ClaimWizardStep.VERIFYING -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            PulseGlowRing(size = 138.dp, showPendantLineArt = true)
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "Kolye Doğrulanıyor...",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Seri numarası ve NFC çip türü kontrol ediliyor.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    ClaimWizardStep.PREVIEW -> {
                        val safeSummary = summary ?: return@AnimatedContent
                        val modelLabel = ClaimWizardPolicy.formatModelLabel(safeSummary.modelCode)
                        val chipLabel = ClaimWizardPolicy.formatChipLabel(safeSummary.chipType)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SectionOverlineLabel(text = "ORİJİNAL NECKPLACE BULUNDU")
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Kolyeni Kaydet",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            CertificateHeroCard(
                                title = modelLabel,
                                subtitle = ClaimWizardPolicy.buildPreviewSubtitle(safeSummary.hasPairGroup),
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                                WizardInfoRow("Seri Numarası", safeSummary.serialNo)
                                HorizontalDivider(color = extended.hairline, modifier = Modifier.padding(vertical = 10.dp))
                                WizardInfoRow("Çip Türü", chipLabel)
                                HorizontalDivider(color = extended.hairline, modifier = Modifier.padding(vertical = 10.dp))
                                WizardInfoRow(
                                    "Set Türü",
                                    if (safeSummary.hasPairGroup) "Çift Seti (Eşli)" else "Tekli Kolye",
                                )
                            }

                            if (safeSummary.hasPairGroup) {
                                Spacer(modifier = Modifier.height(12.dp))
                                NeckplaceMetalCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Bu kolye bir çift setinin parçası. Eş kolye kaydedildiğinde otomatik eşleşme önerisi açılır.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))
                            NeckplacePrimaryButton(
                                text = "Takma Ad Ver ve Devam Et",
                                onClick = { onStepChange(ClaimWizardStep.NICKNAME) },
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            NeckplaceSecondaryButton(
                                text = "Şimdi Değil",
                                onClick = onDismiss,
                            )
                        }
                    }

                    ClaimWizardStep.NICKNAME -> {
                        val safeSummary = summary ?: return@AnimatedContent
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SectionOverlineLabel(text = "KİŞİSELLEŞTİRME")
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Kolyene Bir İsim Ver",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${safeSummary.serialNo} için opsiyonel bir takma ad ekleyebilirsin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(18.dp))

                            OutlinedTextField(
                                value = nickname,
                                onValueChange = {
                                    if (it.length <= ClaimWizardPolicy.MAX_NICKNAME_LENGTH + 5) {
                                        nickname = it
                                        nicknameError = ClaimWizardPolicy.validateNickname(it)
                                    }
                                },
                                label = { Text("Kolye Takma Adı (Opsiyonel)") },
                                placeholder = { Text("Örn. Kalbimin Yarısı") },
                                singleLine = true,
                                isError = nicknameError != null,
                                supportingText = {
                                    Text(
                                        nicknameError
                                            ?: "${nickname.trim().length}/${ClaimWizardPolicy.MAX_NICKNAME_LENGTH}",
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = extended.hairline,
                                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                                    cursorColor = MaterialTheme.colorScheme.primary,
                                ),
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ClaimWizardPolicy.suggestedNicknames.forEach { suggestion ->
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable {
                                                nickname = suggestion
                                                nicknameError = null
                                            },
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, extended.hairline),
                                    ) {
                                        Text(
                                            text = suggestion,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(22.dp))
                            NeckplacePrimaryButton(
                                text = "Kolyeyi Hesabıma Kaydet",
                                enabled = nicknameError == null,
                                onClick = {
                                    val error = ClaimWizardPolicy.validateNickname(nickname)
                                    if (error != null) {
                                        nicknameError = error
                                    } else {
                                        onConfirmClaim(ClaimWizardPolicy.normalizeNickname(nickname))
                                    }
                                },
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            NeckplaceSecondaryButton(
                                text = "Geri",
                                onClick = { onStepChange(ClaimWizardStep.PREVIEW) },
                            )
                        }
                    }

                    ClaimWizardStep.SUBMITTING -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            PulseGlowRing(size = 138.dp, showPendantLineArt = true)
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "Sertifika Oluşturuluyor...",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Kolye sahipliğin hesabına tanımlanıyor.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    ClaimWizardStep.SUCCESS -> {
                        val claimed = claimResult?.necklace
                        val pairCandidate = claimResult?.pairCandidate
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Verified,
                                contentDescription = null,
                                tint = extended.success,
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Kolye Kaydedildi!",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            claimed?.let { necklace ->
                                Text(
                                    text = buildString {
                                        necklace.nickname?.let {
                                            append(it)
                                            append(" · ")
                                        }
                                        append(necklace.serialNo)
                                        append(" · ")
                                        append(ClaimWizardPolicy.formatChipLabel(necklace.chipType))
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            NeckplaceMetalCard(
                                modifier = Modifier.fillMaxWidth(),
                                accentBorder = pairCandidate?.canStartPairRitual == true,
                            ) {
                                when {
                                    pairCandidate?.canStartPairRitual == true -> {
                                        SectionOverlineLabel(text = "ÇİFT SETİ EŞLEŞME FIRSATI")
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Eş kolye başka bir hesapta aktif! Tek dokunuşla çift ritüelini başlatıp ortak temanızı seçebilirsiniz.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    claimed?.pairGroupId != null -> {
                                        SectionOverlineLabel(text = "ÇİFT SETİ BEKLİYOR")
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Eş kolye henüz kaydedilmemiş. Partnerin kendi kolyesini okuttuğunda otomatik eşleşebileceksiniz.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    else -> {
                                        SectionOverlineLabel(text = "TEKLİ SERTİFİKA AKTİF")
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Kolyen başarıyla hesabına bağlandı. İstersen QR veya 6 haneli davet koduyla partnerinle eşleşebilirsin.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))
                            if (pairCandidate?.canStartPairRitual == true && onStartPairRitual != null) {
                                NeckplacePrimaryButton(
                                    text = "Çift Ritüelini Başlat",
                                    onClick = {
                                        onDismiss()
                                        onStartPairRitual()
                                    },
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                NeckplaceSecondaryButton(
                                    text = "Daha Sonra",
                                    onClick = onDismiss,
                                )
                            } else {
                                NeckplacePrimaryButton(
                                    text = "Harika, Tamam",
                                    onClick = onDismiss,
                                )
                            }
                        }
                    }

                    ClaimWizardStep.ERROR -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = NeckplaceColors.ErrorCrimson,
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Kayıt Tamamlanamadı",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = errorMessage ?: "Beklenmeyen bir hata oluştu.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            NeckplacePrimaryButton(
                                text = "Tekrar Dene",
                                onClick = onRetry,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            NeckplaceSecondaryButton(
                                text = "Kapat",
                                onClick = onDismiss,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WizardProgressRow(currentStep: Int) {
    val extended = NeckplaceThemeTokens.extendedColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(4) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (index <= currentStep) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            extended.hairline
                        },
                    ),
            )
        }
    }
}

@Composable
private fun WizardInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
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
