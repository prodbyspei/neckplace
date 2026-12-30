package com.neckplace.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.NoteMediaType
import com.neckplace.core.model.SecretNote
import com.neckplace.core.network.CoupleDashboardMapper
import com.neckplace.core.network.MediaNotePolicy
import com.neckplace.core.network.SecretNoteDocumentMapper
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.PulseGlowRing
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens
import kotlinx.coroutines.launch

@Composable
fun SecretNotesSection(
    notes: List<SecretNote>,
    currentUid: String,
    partnerDisplayName: String?,
    onCreateNote: () -> Unit,
    onNoteClick: (SecretNote) -> Unit,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionOverlineLabel(text = "GİZLİ NOTLAR (NFC REVEAL)")
            Text(
                text = "${notes.size} not",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (notes.isEmpty()) {
            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Henüz gizli not yok",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Partnerinin yalnızca kolyesini okutarak açabileceği sürpriz metin, fotoğraf veya sesli not bırak.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            notes.forEach { note ->
                val isMine = note.authorUid == currentUid
                val isLocked = SecretNoteDocumentMapper.isLockedForPartner(note, currentUid)
                val isOpened = note.openedAtEpochMillis != null
                val senderLabel = if (isMine) "Sen" else (partnerDisplayName ?: "Partner")
                val mediaPrefix = if (note.mediaType == NoteMediaType.TEXT) {
                    ""
                } else {
                    "${MediaNotePolicy.mediaTypeLabelTr(note.mediaType)} · "
                }
                val statusLabel = when {
                    isLocked -> "NFC Kilitli"
                    isOpened -> "Açıldı"
                    isMine -> "Gönderildi"
                    else -> "Açılmaya hazır"
                }

                NeckplaceMetalCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = !isOpened && !isMine,
                    onClick = { onNoteClick(note) },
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
                                    if (isLocked) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = when {
                                    isLocked -> Icons.Outlined.Lock
                                    note.mediaType == NoteMediaType.PHOTO -> Icons.Outlined.Image
                                    note.mediaType == NoteMediaType.AUDIO -> Icons.Outlined.GraphicEq
                                    isOpened -> Icons.Outlined.MarkEmailRead
                                    else -> Icons.Outlined.MailOutline
                                },
                                contentDescription = null,
                                tint = if (isLocked || (!isMine && !isOpened)) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    extended.success
                                },
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = note.title ?: "Gizli Mesaj",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$mediaPrefix$senderLabel · ${CoupleDashboardMapper.formatRelativeTimeTr(note.createdAtEpochMillis)}",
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
                                color = if (isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        NeckplacePrimaryButton(
            text = "Gizli Not Bırak",
            onClick = onCreateNote,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSecretNoteSheet(
    onSubmit: suspend (
        title: String?,
        body: String,
        mediaType: NoteMediaType,
        mediaUrl: String?,
        requireNfcReveal: Boolean,
    ) -> NecklaceResult<SecretNote>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val extended = NeckplaceThemeTokens.extendedColors

    var selectedMediaTypeName by rememberSaveable { mutableStateOf(NoteMediaType.TEXT.name) }
    val selectedMediaType = NoteMediaType.entries.firstOrNull { it.name == selectedMediaTypeName }
        ?: NoteMediaType.TEXT
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var mediaUrl by rememberSaveable { mutableStateOf("") }
    var requireNfc by rememberSaveable { mutableStateOf(true) }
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
            SectionOverlineLabel(text = "YENİ GİZLİ NOT")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Sürpriz Mesaj Bırak",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NoteMediaType.entries.forEach { type ->
                    val selected = type == selectedMediaType
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedMediaTypeName = type.name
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
                                imageVector = when (type) {
                                    NoteMediaType.TEXT -> Icons.Outlined.MailOutline
                                    NoteMediaType.PHOTO -> Icons.Outlined.Image
                                    NoteMediaType.AUDIO -> Icons.Outlined.GraphicEq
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
                                text = MediaNotePolicy.mediaTypeLabelTr(type),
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
                    if (it.length <= SecretNoteDocumentMapper.MAX_TITLE_LENGTH) {
                        title = it
                        errorMessage = null
                    }
                },
                label = { Text("Başlık (Opsiyonel)") },
                placeholder = { Text("Örn. Bugünkü Sürprizim") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = colors,
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (selectedMediaType != NoteMediaType.TEXT) {
                OutlinedTextField(
                    value = mediaUrl,
                    onValueChange = {
                        if (it.length <= 2048) {
                            mediaUrl = it
                            errorMessage = null
                        }
                    },
                    label = {
                        Text(
                            if (selectedMediaType == NoteMediaType.PHOTO) {
                                "Fotoğraf HTTPS Bağlantısı"
                            } else {
                                "Ses Dosyası HTTPS Bağlantısı (.mp3 / .m4a)"
                            },
                        )
                    },
                    placeholder = {
                        Text(
                            if (selectedMediaType == NoteMediaType.PHOTO) {
                                "https://.../foto.jpg"
                            } else {
                                "https://.../sesli-not.m4a"
                            },
                        )
                    },
                    supportingText = {
                        Text("Ücretsiz kullanım için doğrudan https:// adresi gir (localhost ve boşluk içeremez).")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = colors,
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
            OutlinedTextField(
                value = body,
                onValueChange = {
                    if (it.length <= SecretNoteDocumentMapper.MAX_BODY_LENGTH) {
                        body = it
                        errorMessage = null
                    }
                },
                label = {
                    Text(if (selectedMediaType == NoteMediaType.TEXT) "Gizli Mesajın" else "Açıklama (Opsiyonel)")
                },
                placeholder = { Text("Kolyeyi okuttuğunda kalbini ısıtacak birkaç satır...") },
                minLines = if (selectedMediaType == NoteMediaType.TEXT) 3 else 2,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
                supportingText = {
                    Text("${body.trim().length}/${SecretNoteDocumentMapper.MAX_BODY_LENGTH}")
                },
                colors = colors,
            )
            Spacer(modifier = Modifier.height(8.dp))
            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NFC ile Açılma Zorunluluğu",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Açıkken partnerin kolyeyi yaklaştırmadan notu okuyamaz",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = requireNfc,
                        onCheckedChange = { requireNfc = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NeckplaceColors.ObsidianBackground,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }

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
                text = if (isSaving) "Mühürleniyor..." else "Notu Mühürle ve Gönder",
                enabled = !isSaving,
                onClick = {
                    val effectiveMediaUrl = if (selectedMediaType == NoteMediaType.TEXT) {
                        null
                    } else {
                        mediaUrl.trim()
                    }
                    val validation = MediaNotePolicy.validateMediaNote(
                        title = title,
                        body = body,
                        mediaType = selectedMediaType,
                        mediaUrl = effectiveMediaUrl,
                    )
                    if (validation != null) {
                        errorMessage = validation.message
                        return@NeckplacePrimaryButton
                    }
                    isSaving = true
                    errorMessage = null
                    scope.launch {
                        val res = onSubmit(
                            title.trim().takeIf { it.isNotEmpty() },
                            body.trim(),
                            selectedMediaType,
                            effectiveMediaUrl,
                            requireNfc,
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
fun RevealSecretNoteSheet(
    note: SecretNote,
    currentUid: String,
    partnerDisplayName: String?,
    onLoadPayload: suspend (SecretNote) -> NecklaceResult<Pair<String?, String?>>,
    onMarkOpened: suspend (SecretNote) -> Unit,
    onOpenScan: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = NeckplaceThemeTokens.extendedColors
    val isLocked = SecretNoteDocumentMapper.isLockedForPartner(note, currentUid)
    val isMine = note.authorUid == currentUid

    var isOpenedVisual by rememberSaveable(note.id) {
        mutableStateOf(isMine || note.openedAtEpochMillis != null)
    }
    var loadedBody by rememberSaveable(note.id) { mutableStateOf(note.body) }
    var loadedMediaUrl by rememberSaveable(note.id) { mutableStateOf(note.mediaUrl) }
    var errorMessage by rememberSaveable(note.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(note.id, isOpenedVisual, isLocked) {
        if (!isLocked && isOpenedVisual) {
            val needsMedia = note.mediaType != NoteMediaType.TEXT && loadedMediaUrl == null
            if (loadedBody == null || needsMedia) {
                when (val res = onLoadPayload(note)) {
                    is NecklaceResult.Success -> {
                        loadedBody = res.value.first
                        loadedMediaUrl = res.value.second
                    }
                    is NecklaceResult.Failure -> {
                        errorMessage = res.error.message
                        return@LaunchedEffect
                    }
                }
            }
            if (SecretNoteDocumentMapper.canMarkOpened(note, currentUid)) {
                onMarkOpened(note)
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
            AnimatedContent(
                targetState = when {
                    isLocked -> "LOCKED"
                    isOpenedVisual -> "OPENED"
                    else -> "SEALED"
                },
                transitionSpec = {
                    (fadeIn(tween(340)) + scaleIn(initialScale = 0.92f, animationSpec = tween(360)))
                        .togetherWith(fadeOut(tween(220)))
                },
                label = "secretNoteEnvelope",
            ) { stage ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    when (stage) {
                        "LOCKED" -> {
                            PulseGlowRing(size = 128.dp, showPendantLineArt = true)
                            Spacer(modifier = Modifier.height(14.dp))
                            SectionOverlineLabel(text = "NFC MÜHÜRLÜ NOT")
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = note.title ?: "Gizli Mesaj",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "$senderLabel sana NFC kilitli bir sürpriz bıraktı. Zarfın mührünü açmak için kolyeni telefona yaklaştır.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            NeckplacePrimaryButton(
                                text = "Kolyeyi Tara ve Mührü Aç",
                                onClick = {
                                    onDismiss()
                                    onOpenScan()
                                },
                            )
                        }
                        "SEALED" -> {
                            PulseGlowRing(size = 140.dp, showPendantLineArt = true)
                            Spacer(modifier = Modifier.height(14.dp))
                            SectionOverlineLabel(text = "MÜHÜR ÇÖZÜLDÜ")
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = note.title ?: "Gizli Mesaj",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Zarf hazır! Işık mührünü açıp içeriği görmek için dokun.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            NeckplacePrimaryButton(
                                text = "Zarfı Aç",
                                onClick = { isOpenedVisual = true },
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = if (isLocked) Icons.Outlined.Nfc else Icons.Outlined.LockOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            SectionOverlineLabel(text = if (isMine) "GÖNDERDİĞİN NOT" else "SANA ÖZEL MESAJ")
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = note.title ?: "Gizli Mesaj",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            if (errorMessage == null && !loadedMediaUrl.isNullOrBlank()) {
                                when (note.mediaType) {
                                    NoteMediaType.PHOTO -> {
                                        PhotoNotePreviewCard(
                                            imageUrl = loadedMediaUrl!!,
                                            contentDescription = note.title ?: "Fotoğraf notu",
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                    }
                                    NoteMediaType.AUDIO -> {
                                        WaveformAudioPlayerCard(
                                            audioUrl = loadedMediaUrl!!,
                                            seed = note.id,
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                    }
                                    NoteMediaType.TEXT -> Unit
                                }
                            }

                            NeckplaceMetalCard(
                                modifier = Modifier.fillMaxWidth(),
                                accentBorder = true,
                            ) {
                                val captionText = when {
                                    errorMessage != null -> errorMessage
                                    loadedBody == null -> "Mesaj açılıyor..."
                                    loadedBody!!.isNotBlank() -> loadedBody
                                    else -> null
                                }
                                if (captionText != null) {
                                    Text(
                                        text = captionText,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (errorMessage != null) {
                                            NeckplaceColors.ErrorCrimson
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                                Text(
                                    text = "$senderLabel · ${CoupleDashboardMapper.formatRelativeTimeTr(note.createdAtEpochMillis)}",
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
            if (isLocked || !isOpenedVisual) {
                Spacer(modifier = Modifier.height(8.dp))
                NeckplaceSecondaryButton(
                    text = "Daha Sonra",
                    onClick = onDismiss,
                )
            }
        }
    }
}
