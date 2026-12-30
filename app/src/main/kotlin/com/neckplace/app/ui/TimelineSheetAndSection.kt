package com.neckplace.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.remember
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
import com.neckplace.core.model.TimelineMemory
import com.neckplace.core.network.TimelineDocumentMapper
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.launch

@Composable
fun TimelineSection(
    items: List<TimelineMemory>,
    currentUid: String,
    partnerDisplayName: String?,
    offlineCacheStatusLabel: String? = null,
    onCreateMemory: () -> Unit,
    onDeleteMemory: (TimelineMemory) -> Unit,
    onMemoryClick: (TimelineMemory) -> Unit = {},
) {
    val extended = NeckplaceThemeTokens.extendedColors
    var selectedTag by rememberSaveable { mutableStateOf(TimelineDocumentMapper.ALL_TAG_FILTER) }

    val availableTags = remember(items) {
        listOf(TimelineDocumentMapper.ALL_TAG_FILTER) + TimelineDocumentMapper.collectAvailableTags(items)
    }
    val effectiveSelectedTag = if (availableTags.any { it.equals(selectedTag, ignoreCase = true) }) {
        selectedTag
    } else {
        TimelineDocumentMapper.ALL_TAG_FILTER
    }
    val filteredItems = remember(items, effectiveSelectedTag) {
        TimelineDocumentMapper.filterAndSortMemories(items, effectiveSelectedTag)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionOverlineLabel(text = "ORTAK ANILAR")
            Text(
                text = buildString {
                    append("${filteredItems.size} anı")
                    if (!offlineCacheStatusLabel.isNullOrBlank()) {
                        append(" · $offlineCacheStatusLabel")
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (!offlineCacheStatusLabel.isNullOrBlank()) {
                    extended.success
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }

        if (availableTags.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                availableTags.forEach { tag ->
                    val selected = tag.equals(effectiveSelectedTag, ignoreCase = true)
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { selectedTag = tag },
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
                            text = if (tag == TimelineDocumentMapper.ALL_TAG_FILTER) tag else "#$tag",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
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

        if (filteredItems.isEmpty()) {
            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (items.isEmpty()) "İlk anınızı ekleyin" else "Bu etikette anı bulunamadı",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (items.isEmpty()) {
                        "Birlikte yaşadığınız özel günleri, fotoğrafları ve şarkıları kronolojik bir tünelde saklayın."
                    } else {
                        "Filtreyi temizleyip tüm anıları görebilirsin."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            filteredItems.forEach { memory ->
                val isMine = memory.authorUid == currentUid
                val senderLabel = if (isMine) "Sen" else (partnerDisplayName ?: "Partner")
                val dateLabel = TimelineDocumentMapper.formatMemoryDateTr(memory.memoryDateEpochMillis)

                NeckplaceMetalCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = memory.mediaUrls.isNotEmpty(),
                    onClick = { onMemoryClick(memory) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        SectionOverlineLabel(text = "$dateLabel · $senderLabel")
                        Spacer(modifier = Modifier.weight(1f))
                        if (isMine) {
                            IconButton(
                                onClick = { onDeleteMemory(memory) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Anıyı sil",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = memory.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = memory.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (memory.mediaUrls.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        PhotoNotePreviewCard(
                            imageUrl = memory.mediaUrls.first(),
                            contentDescription = memory.title,
                        )
                        if (memory.mediaUrls.size > 1) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "+${memory.mediaUrls.size - 1} fotoğraf daha",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (memory.tags.isNotEmpty() || memory.songUrl != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (memory.songUrl != null) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.MusicNote,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Anı şarkısı",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                            memory.tags.forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, extended.hairline),
                                ) {
                                    Text(
                                        text = "#$tag",
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        NeckplacePrimaryButton(
            text = "Yeni Anı Ekle",
            onClick = onCreateMemory,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateTimelineMemorySheet(
    onSubmit: suspend (
        title: String,
        description: String,
        mediaUrls: List<String>,
        songUrl: String?,
        tags: List<String>,
        memoryDateEpochMillis: Long,
    ) -> NecklaceResult<TimelineMemory>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val extended = NeckplaceThemeTokens.extendedColors

    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var dateInput by rememberSaveable {
        val todayMillis = LocalDate.now(ZoneOffset.UTC)
            .atStartOfDay()
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()
        mutableStateOf(TimelineDocumentMapper.formatDateForInput(todayMillis))
    }
    var tagsInput by rememberSaveable { mutableStateOf("") }
    var mediaUrlsInput by rememberSaveable { mutableStateOf("") }
    var songUrlInput by rememberSaveable { mutableStateOf("") }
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
            SectionOverlineLabel(text = "YENİ ORTAK ANI")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Zaman Tüneline Ekle",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= TimelineDocumentMapper.MAX_TITLE_LENGTH) {
                        title = it
                        errorMessage = null
                    }
                },
                label = { Text("Anı Başlığı") },
                placeholder = { Text("Örn. Kapadokya Gün Doğumu") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = colors,
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = dateInput,
                onValueChange = {
                    dateInput = it
                    errorMessage = null
                },
                label = { Text("Anı Tarihi (GG.AA.YYYY)") },
                placeholder = { Text("14.09.2026") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = colors,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Bugün" to 0L, "Dün" to 1L).forEach { (label, daysAgo) ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                val millis = LocalDate.now(ZoneOffset.UTC)
                                    .minusDays(daysAgo)
                                    .atStartOfDay()
                                    .toInstant(ZoneOffset.UTC)
                                    .toEpochMilli()
                                dateInput = TimelineDocumentMapper.formatDateForInput(millis)
                                errorMessage = null
                            },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, extended.hairline),
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(vertical = 7.dp),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = description,
                onValueChange = {
                    if (it.length <= TimelineDocumentMapper.MAX_DESCRIPTION_LENGTH) {
                        description = it
                        errorMessage = null
                    }
                },
                label = { Text("Anının Hikâyesi") },
                placeholder = { Text("O gün seni en çok gülümseten detay neydi?") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
                supportingText = {
                    Text("${description.trim().length}/${TimelineDocumentMapper.MAX_DESCRIPTION_LENGTH}")
                },
                colors = colors,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val currentTags = TimelineDocumentMapper.parseTags(tagsInput)
                TimelineDocumentMapper.PRESET_TAGS.forEach { preset ->
                    val alreadyAdded = currentTags.any { it.equals(preset, ignoreCase = true) }
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                val next = if (alreadyAdded) {
                                    currentTags.filterNot { it.equals(preset, ignoreCase = true) }
                                } else {
                                    (currentTags + preset).take(TimelineDocumentMapper.MAX_TAGS)
                                }
                                tagsInput = next.joinToString(", ")
                                errorMessage = null
                            },
                        shape = RoundedCornerShape(999.dp),
                        color = if (alreadyAdded) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            1.dp,
                            if (alreadyAdded) MaterialTheme.colorScheme.primary else extended.hairline,
                        ),
                    ) {
                        Text(
                            text = "#$preset",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (alreadyAdded) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = tagsInput,
                onValueChange = {
                    tagsInput = it
                    errorMessage = null
                },
                label = { Text("Etiketler (Opsiyonel)") },
                placeholder = { Text("Seyahat, İlkler") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = colors,
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = mediaUrlsInput,
                onValueChange = {
                    mediaUrlsInput = it
                    errorMessage = null
                },
                label = { Text("Fotoğraf HTTPS Bağlantıları (Opsiyonel)") },
                placeholder = { Text("Her satıra bir https:// adresi (en fazla 10)") },
                minLines = 1,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
                colors = colors,
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = songUrlInput,
                onValueChange = {
                    if (it.length <= 2048) {
                        songUrlInput = it
                        errorMessage = null
                    }
                },
                label = { Text("Anının Şarkısı HTTPS Bağlantısı (Opsiyonel)") },
                placeholder = { Text("https://open.spotify.com/...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = colors,
            )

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
                text = if (isSaving) "Kaydediliyor..." else "Anıyı Kaydet",
                enabled = !isSaving,
                onClick = {
                    val parsedDate = TimelineDocumentMapper.parseMemoryDateToEpochMillis(dateInput)
                    if (parsedDate.isFailure) {
                        errorMessage = parsedDate.exceptionOrNull()?.message
                        return@NeckplacePrimaryButton
                    }
                    val dateMillis = parsedDate.getOrThrow()
                    val tags = TimelineDocumentMapper.parseTags(tagsInput)
                    val mediaUrls = TimelineDocumentMapper.parseMediaUrls(mediaUrlsInput)
                    val songUrl = songUrlInput.trim().takeIf { it.isNotEmpty() }
                    val validation = TimelineDocumentMapper.validateTimelineDraft(
                        title = title,
                        description = description,
                        mediaUrls = mediaUrls,
                        songUrl = songUrl,
                        tags = tags,
                        memoryDateEpochMillis = dateMillis,
                    )
                    if (validation != null) {
                        errorMessage = validation.message
                        return@NeckplacePrimaryButton
                    }
                    isSaving = true
                    errorMessage = null
                    scope.launch {
                        val res = onSubmit(title.trim(), description.trim(), mediaUrls, songUrl, tags, dateMillis)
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
