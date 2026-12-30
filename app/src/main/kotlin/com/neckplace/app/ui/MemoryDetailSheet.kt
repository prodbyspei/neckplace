package com.neckplace.app.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.outlined.AllInclusive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.SentimentSatisfied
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.neckplace.core.database.LocalMemoryComment
import com.neckplace.core.database.MemoryInteractionPolicy
import com.neckplace.core.database.MemoryReaction
import com.neckplace.core.model.TimelineMemory
import com.neckplace.core.network.CoupleDashboardMapper
import com.neckplace.core.network.OptionalLocationPin
import com.neckplace.core.network.TimelineDocumentMapper
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryDetailSheet(
    memory: TimelineMemory,
    currentUid: String,
    partnerDisplayName: String?,
    isOfflineCached: Boolean,
    locationPin: OptionalLocationPin? = null,
    onSaveLocationPin: (String, OptionalLocationPin) -> Unit = { _, _ -> },
    onRemoveLocationPin: (String) -> Unit = {},
    onLoadReactions: suspend (String) -> Set<MemoryReaction>,
    onToggleReaction: suspend (String, MemoryReaction) -> Set<MemoryReaction>,
    onLoadComments: suspend (String) -> List<LocalMemoryComment>,
    onAddComment: suspend (String, String) -> Result<LocalMemoryComment>,
    onDeleteComment: suspend (String, String) -> Unit,
    onDeleteMemory: (TimelineMemory) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val extended = NeckplaceThemeTokens.extendedColors

    val isMine = memory.authorUid == currentUid
    val senderLabel = if (isMine) "Sen" else (partnerDisplayName ?: "Partnerin")
    val dateLabel = TimelineDocumentMapper.formatMemoryDateTr(memory.memoryDateEpochMillis)

    var reactions by remember(memory.id) { mutableStateOf<Set<MemoryReaction>>(emptySet()) }
    var comments by remember(memory.id) { mutableStateOf<List<LocalMemoryComment>>(emptyList()) }
    var commentDraft by rememberSaveable(memory.id) { mutableStateOf("") }
    var commentError by rememberSaveable(memory.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(memory.id) {
        reactions = onLoadReactions(memory.id)
        comments = onLoadComments(memory.id)
    }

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
                SectionOverlineLabel(text = "$dateLabel · $senderLabel")
                if (isOfflineCached) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, extended.hairline),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudDone,
                                contentDescription = null,
                                tint = extended.success,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Çevrimdışı",
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.success,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = memory.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(10.dp))

            NeckplaceMetalCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = true,
            ) {
                Text(
                    text = memory.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (memory.mediaUrls.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                SectionOverlineLabel(text = "FOTOĞRAFLAR (${memory.mediaUrls.size})")
                Spacer(modifier = Modifier.height(8.dp))
                memory.mediaUrls.forEachIndexed { index, url ->
                    PhotoNotePreviewCard(
                        imageUrl = url,
                        contentDescription = "${memory.title} (${index + 1}/${memory.mediaUrls.size})",
                    )
                    if (memory.mediaUrls.size > 1) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${index + 1} / ${memory.mediaUrls.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            if (!memory.songUrl.isNullOrBlank() && MemoryInteractionPolicy.isSafeHttpsLink(memory.songUrl)) {
                Spacer(modifier = Modifier.height(8.dp))
                NeckplaceMetalCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val safeSongUrl = memory.songUrl!!.trim()
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeSongUrl)))
                        }.onFailure {
                            Toast.makeText(
                                context,
                                "Bağlantıyı açacak uygulama bulunamadı.",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Anının Şarkısını Aç",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Dış uygulamada güvenli https:// bağlantısıyla dinle",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (memory.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    memory.tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, extended.hairline),
                        ) {
                            Text(
                                text = "#$tag",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            LocationPinEditorCard(
                memoryId = memory.id,
                currentPin = locationPin,
                onSavePin = { pin -> onSaveLocationPin(memory.id, pin) },
                onRemovePin = { onRemoveLocationPin(memory.id) },
            )

            Spacer(modifier = Modifier.height(18.dp))
            SectionOverlineLabel(text = "TEPKİLER (CİHAZDA SAKLANIR)")
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MemoryReaction.entries.forEach { reaction ->
                    val active = reaction in reactions
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                scope.launch {
                                    reactions = onToggleReaction(memory.id, reaction)
                                }
                            },
                        shape = RoundedCornerShape(999.dp),
                        color = if (active) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            1.dp,
                            if (active) MaterialTheme.colorScheme.primary else extended.hairline,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = when (reaction) {
                                    MemoryReaction.HEART -> Icons.Outlined.Favorite
                                    MemoryReaction.SPARKLE -> Icons.Outlined.AutoAwesome
                                    MemoryReaction.TOUCHED -> Icons.Outlined.SentimentSatisfied
                                    MemoryReaction.FOREVER -> Icons.Outlined.AllInclusive
                                },
                                contentDescription = null,
                                tint = if (active) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = reaction.labelTr,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            SectionOverlineLabel(text = "KİŞİSEL NOTLAR & YORUMLAR (${comments.size})")
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tepkiler ve yorumlar bu cihazdaki SQLite çevrimdışı önbelleğinde güvenle saklanır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (comments.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    comments.forEach { comment ->
                        NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${comment.authorName} · ${CoupleDashboardMapper.formatRelativeTimeTr(comment.createdAtEpochMillis)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            onDeleteComment(memory.id, comment.id)
                                            comments = comments.filterNot { it.id == comment.id }
                                        }
                                    },
                                    modifier = Modifier.size(26.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Notu sil",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = comment.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            OutlinedTextField(
                value = commentDraft,
                onValueChange = {
                    if (it.length <= MemoryInteractionPolicy.MAX_COMMENT_LENGTH) {
                        commentDraft = it
                        commentError = null
                    }
                },
                label = { Text("Bu anıya küçük bir not ekle") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
                supportingText = {
                    Text("${commentDraft.trim().length}/${MemoryInteractionPolicy.MAX_COMMENT_LENGTH}")
                },
                colors = fieldColors,
            )

            commentError?.let { err ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = NeckplaceColors.ErrorCrimson,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            NeckplacePrimaryButton(
                text = "Notu Kaydet",
                onClick = {
                    val err = MemoryInteractionPolicy.validateComment(commentDraft)
                    if (err != null) {
                        commentError = err
                        return@NeckplacePrimaryButton
                    }
                    scope.launch {
                        val res = onAddComment(memory.id, commentDraft.trim())
                        res.onSuccess { created ->
                            comments = comments + created
                            commentDraft = ""
                            commentError = null
                        }.onFailure { failure ->
                            commentError = failure.message ?: "Not kaydedilemedi."
                        }
                    }
                },
            )

            if (isMine) {
                Spacer(modifier = Modifier.height(10.dp))
                NeckplaceSecondaryButton(
                    text = "Anıyı Sil",
                    onClick = {
                        onDeleteMemory(memory)
                        onDismiss()
                    },
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            NeckplaceSecondaryButton(
                text = "Kapat",
                onClick = onDismiss,
            )
        }
    }
}
