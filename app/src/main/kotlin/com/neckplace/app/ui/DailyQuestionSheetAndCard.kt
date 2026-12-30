package com.neckplace.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.QuestionAnswer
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.neckplace.core.model.DailyAnswer
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.network.CoupleDashboardMapper
import com.neckplace.core.network.DailyQuestionDocumentMapper
import com.neckplace.core.network.DailyQuestionState
import com.neckplace.core.network.DailyRevealStage
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens
import kotlinx.coroutines.launch

@Composable
fun DailyQuestionCard(
    state: DailyQuestionState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    val stage = state.revealStage
    val statusText = when (stage) {
        DailyRevealStage.LOCKED_NEED_MY_ANSWER -> "Yanıtla ve partneri aç"
        DailyRevealStage.WAITING_PARTNER -> "Partner bekleniyor"
        DailyRevealStage.REVEALED -> "İkiniz de yanıtladınız"
    }

    NeckplaceMetalCard(
        modifier = modifier.fillMaxWidth(),
        accentBorder = stage == DailyRevealStage.REVEALED,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.QuestionAnswer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                SectionOverlineLabel(text = "GÜNÜN SORUSU")
            }
            if (state.streakDays > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${state.streakDays} gün",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = state.prompt.textTr,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = when (stage) {
                    DailyRevealStage.LOCKED_NEED_MY_ANSWER -> Icons.Outlined.Lock
                    DailyRevealStage.WAITING_PARTNER -> Icons.Outlined.HourglassEmpty
                    DailyRevealStage.REVEALED -> Icons.Outlined.LockOpen
                },
                contentDescription = null,
                tint = if (stage == DailyRevealStage.REVEALED) extended.success else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = if (stage == DailyRevealStage.REVEALED) extended.success else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyQuestionSheet(
    state: DailyQuestionState,
    partnerDisplayName: String?,
    onSubmitAnswer: suspend (questionId: String, answer: String) -> NecklaceResult<DailyAnswer>,
    onRefreshPartnerAnswer: suspend () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val extended = NeckplaceThemeTokens.extendedColors
    val partnerLabel = partnerDisplayName ?: "Partnerin"

    var draftAnswer by rememberSaveable(state.prompt.questionId) { mutableStateOf("") }
    var isSubmitting by rememberSaveable { mutableStateOf(false) }
    var isRefreshing by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionOverlineLabel(text = "GÜNÜN ÇİFT SORUSU · ${state.prompt.dateLabelTr}")
                if (state.streakDays > 0) {
                    Text(
                        text = "Seri: ${state.streakDays} gün",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            NeckplaceMetalCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = true,
            ) {
                Text(
                    text = state.prompt.textTr,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            AnimatedContent(
                targetState = state.revealStage,
                transitionSpec = {
                    (fadeIn(tween(300)) + scaleIn(initialScale = 0.96f, animationSpec = tween(320)))
                        .togetherWith(fadeOut(tween(200)))
                },
                label = "dailyBlindReveal",
            ) { stage ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (stage) {
                        DailyRevealStage.LOCKED_NEED_MY_ANSWER -> {
                            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "$partnerLabel yanıtı gizli (Blind Reveal)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Kendi cevabını gönderdiğin an partnerinin yanıtı açılır. Cevaplar gönderildikten sonra değiştirilemez.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            OutlinedTextField(
                                value = draftAnswer,
                                onValueChange = {
                                    if (it.length <= DailyQuestionDocumentMapper.MAX_ANSWER_LENGTH) {
                                        draftAnswer = it
                                        errorMessage = null
                                    }
                                },
                                label = { Text("Senin Yanıtın") },
                                placeholder = { Text("İçinden geçenleri samimiyetle yaz...") },
                                minLines = 3,
                                maxLines = 6,
                                modifier = Modifier.fillMaxWidth(),
                                supportingText = {
                                    Text("${draftAnswer.trim().length}/${DailyQuestionDocumentMapper.MAX_ANSWER_LENGTH}")
                                },
                                colors = fieldColors,
                            )

                            errorMessage?.let { err ->
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NeckplaceColors.ErrorCrimson,
                                )
                            }

                            NeckplacePrimaryButton(
                                text = if (isSubmitting) "Gönderiliyor..." else "Yanıtla ve Partneri Gör",
                                enabled = !isSubmitting,
                                onClick = {
                                    val validation = DailyQuestionDocumentMapper.validateAnswerDraft(
                                        questionId = state.prompt.questionId,
                                        answer = draftAnswer,
                                    )
                                    if (validation != null) {
                                        errorMessage = validation.message
                                        return@NeckplacePrimaryButton
                                    }
                                    isSubmitting = true
                                    errorMessage = null
                                    scope.launch {
                                        val res = onSubmitAnswer(state.prompt.questionId, draftAnswer.trim())
                                        when (res) {
                                            is NecklaceResult.Success -> {
                                                draftAnswer = ""
                                                onRefreshPartnerAnswer()
                                            }
                                            is NecklaceResult.Failure -> errorMessage = res.error.message
                                        }
                                        isSubmitting = false
                                    }
                                },
                            )
                        }

                        DailyRevealStage.WAITING_PARTNER -> {
                            state.myAnswer?.let { mine ->
                                DailyAnswerCard(
                                    title = "Senin Yanıtın",
                                    answer = mine,
                                    accent = false,
                                )
                            }
                            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.HourglassEmpty,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "$partnerLabel henüz yanıtlamadı",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Partnerin soruyu yanıtladığında cevabı burada otomatik olarak açılacak.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            NeckplaceSecondaryButton(
                                text = if (isRefreshing) "Kontrol ediliyor..." else "Partner Yanıtını Yenile",
                                onClick = {
                                    if (!isRefreshing) {
                                        isRefreshing = true
                                        scope.launch {
                                            onRefreshPartnerAnswer()
                                            isRefreshing = false
                                        }
                                    }
                                },
                            )
                        }

                        DailyRevealStage.REVEALED -> {
                            state.myAnswer?.let { mine ->
                                DailyAnswerCard(
                                    title = "Senin Yanıtın",
                                    answer = mine,
                                    accent = false,
                                )
                            }
                            state.partnerAnswer?.let { partner ->
                                DailyAnswerCard(
                                    title = "$partnerLabel Yanıtı",
                                    answer = partner,
                                    accent = true,
                                )
                            }
                        }
                    }
                }
            }

            if (state.history.size > (if (state.myAnswer != null) 1 else 0)) {
                Spacer(modifier = Modifier.height(18.dp))
                SectionOverlineLabel(text = "GEÇMİŞ YANITLARIN")
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.history
                        .filterNot { it.questionId == state.prompt.questionId }
                        .take(5)
                        .forEach { past ->
                            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "${past.questionId.removePrefix("q_")} · ${CoupleDashboardMapper.formatRelativeTimeTr(past.createdAtEpochMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = past.answer,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            NeckplaceSecondaryButton(
                text = "Kapat",
                onClick = onDismiss,
            )
        }
    }
}

@Composable
private fun DailyAnswerCard(
    title: String,
    answer: DailyAnswer,
    accent: Boolean,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    NeckplaceMetalCard(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = accent,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = if (accent) extended.success else MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = answer.answer,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = CoupleDashboardMapper.formatRelativeTimeTr(answer.createdAtEpochMillis),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
