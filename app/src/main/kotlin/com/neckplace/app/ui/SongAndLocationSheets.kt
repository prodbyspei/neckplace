package com.neckplace.app.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Place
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.neckplace.core.network.MediaNotePolicy
import com.neckplace.core.network.MusicProvider
import com.neckplace.core.network.OptionalLocationPin
import com.neckplace.core.network.SongAndLocationPolicy
import com.neckplace.core.network.SongOfDay
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens

@Composable
fun SongOfDayCard(
    song: SongOfDay?,
    onEditSong: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val extended = NeckplaceThemeTokens.extendedColors

    NeckplaceMetalCard(
        modifier = modifier.fillMaxWidth(),
        accentBorder = song != null,
        onClick = onEditSong,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (song != null) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.MusicNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                SectionOverlineLabel(
                    text = if (song != null) {
                        "GÜNÜN ŞARKIMIZ · ${song.provider.labelTr.uppercase()}"
                    } else {
                        "GÜNÜN ŞARKIMIZ"
                    },
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = song?.title ?: "Bugünün şarkısını paylaş",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (song != null) {
                        buildString {
                            song.artist?.let { append("$it · ") }
                            append(song.addedByName)
                        }
                    } else {
                        "Spotify, Apple Music veya YouTube Music bağlantısı ekle"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (song != null) {
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val safeUrl = MediaNotePolicy.sanitizeStrictHttpsUrl(song.url)
                        if (safeUrl == null) {
                            Toast.makeText(context, "Geçersiz müzik bağlantısı.", Toast.LENGTH_SHORT).show()
                            return@IconButton
                        }
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                        }.onFailure {
                            Toast.makeText(
                                context,
                                "Bağlantıyı açacak uygulama bulunamadı.",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OpenInNew,
                        contentDescription = "Şarkıyı aç",
                        tint = extended.success,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongOfDaySheet(
    currentSong: SongOfDay?,
    onSaveSong: (url: String, title: String, artist: String?) -> Unit,
    onClearSong: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = NeckplaceThemeTokens.extendedColors

    var url by rememberSaveable { mutableStateOf(currentSong?.url.orEmpty()) }
    var title by rememberSaveable { mutableStateOf(currentSong?.title.orEmpty()) }
    var artist by rememberSaveable { mutableStateOf(currentSong?.artist.orEmpty()) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val detectedProvider = SongAndLocationPolicy.detectMusicProvider(url)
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
            SectionOverlineLabel(text = "GÜNÜN ŞARKIMIZ")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Müzik Bağlantısı Paylaş",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = url,
                onValueChange = {
                    if (it.length <= 2048) {
                        url = it
                        errorMessage = null
                    }
                },
                label = { Text("HTTPS Müzik Bağlantısı") },
                placeholder = { Text("https://open.spotify.com/track/...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                supportingText = {
                    val label = if (url.isNotBlank() && detectedProvider != MusicProvider.OTHER) {
                        "Algılanan platform: ${detectedProvider.labelTr}"
                    } else {
                        "Spotify, Apple Music, YouTube Music, Deezer veya SoundCloud"
                    }
                    Text(label)
                },
                colors = fieldColors,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= SongAndLocationPolicy.MAX_SONG_TITLE_LENGTH) {
                        title = it
                        errorMessage = null
                    }
                },
                label = { Text("Şarkı Adı") },
                placeholder = { Text("Örn. Bana Ellerini Ver") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = artist,
                onValueChange = {
                    if (it.length <= SongAndLocationPolicy.MAX_ARTIST_LENGTH) {
                        artist = it
                        errorMessage = null
                    }
                },
                label = { Text("Sanatçı (Opsiyonel)") },
                placeholder = { Text("Örn. Özdemir Erdoğan") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors,
            )

            errorMessage?.let { err ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = NeckplaceColors.ErrorCrimson,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            NeckplacePrimaryButton(
                text = "Günün Şarkısı Olarak Kaydet",
                onClick = {
                    val err = SongAndLocationPolicy.validateSongOfDay(url, title, artist)
                    if (err != null) {
                        errorMessage = err.message
                        return@NeckplacePrimaryButton
                    }
                    onSaveSong(
                        url.trim(),
                        title.trim(),
                        artist.trim().takeIf { it.isNotEmpty() },
                    )
                    onDismiss()
                },
            )
            if (currentSong != null) {
                Spacer(modifier = Modifier.height(8.dp))
                NeckplaceSecondaryButton(
                    text = "Şarkıyı Kaldır",
                    onClick = {
                        onClearSong()
                        onDismiss()
                    },
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            NeckplaceSecondaryButton(
                text = "Vazgeç",
                onClick = onDismiss,
            )
        }
    }
}

@Composable
fun LocationPinEditorCard(
    memoryId: String,
    currentPin: OptionalLocationPin?,
    onSavePin: (OptionalLocationPin) -> Unit,
    onRemovePin: () -> Unit,
) {
    val context = LocalContext.current
    val extended = NeckplaceThemeTokens.extendedColors

    var isEditing by rememberSaveable(memoryId) { mutableStateOf(false) }
    var labelInput by rememberSaveable(memoryId, currentPin?.label) {
        mutableStateOf(currentPin?.label.orEmpty())
    }
    var latInput by rememberSaveable(memoryId, currentPin?.latitude) {
        mutableStateOf(currentPin?.latitude?.toString().orEmpty())
    }
    var lonInput by rememberSaveable(memoryId, currentPin?.longitude) {
        mutableStateOf(currentPin?.longitude?.toString().orEmpty())
    }
    var errorMessage by rememberSaveable(memoryId) { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = extended.hairline,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        cursorColor = MaterialTheme.colorScheme.primary,
    )

    NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Place,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currentPin?.label ?: "Konum Etiketi (Opsiyonel)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Otomatik GPS izni gerekmez; yalnızca elle eklendiğinde cihazda saklanır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (currentPin != null && !isEditing) {
                IconButton(
                    onClick = onRemovePin,
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Konumu kaldır",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        if (!isEditing) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (currentPin != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        onClick = {
                            val mapsUrl = SongAndLocationPolicy.buildExternalMapsUrl(currentPin)
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mapsUrl)))
                            }.onFailure {
                                Toast.makeText(
                                    context,
                                    "Harita uygulaması bulunamadı.",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInNew,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Haritada Aç",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, extended.hairline),
                    onClick = {
                        isEditing = true
                        errorMessage = null
                    },
                ) {
                    Text(
                        text = if (currentPin == null) "Konum Ekle" else "Düzenle",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = labelInput,
                onValueChange = {
                    if (it.length <= SongAndLocationPolicy.MAX_LOCATION_LABEL_LENGTH) {
                        labelInput = it
                        errorMessage = null
                    }
                },
                label = { Text("Yer / Şehir") },
                placeholder = { Text("Örn. Kapadokya, Göreme") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = latInput,
                    onValueChange = {
                        latInput = it
                        errorMessage = null
                    },
                    label = { Text("Enlem (Ops.)") },
                    placeholder = { Text("38.6431") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = fieldColors,
                )
                OutlinedTextField(
                    value = lonInput,
                    onValueChange = {
                        lonInput = it
                        errorMessage = null
                    },
                    label = { Text("Boylam (Ops.)") },
                    placeholder = { Text("34.8289") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = fieldColors,
                )
            }
            errorMessage?.let { err ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = NeckplaceColors.ErrorCrimson,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    onClick = {
                        val parsed = SongAndLocationPolicy.validateLocationPin(labelInput, latInput, lonInput)
                        if (parsed.isFailure) {
                            errorMessage = parsed.exceptionOrNull()?.message
                            return@Surface
                        }
                        val pin = parsed.getOrNull()
                        if (pin == null) {
                            onRemovePin()
                        } else {
                            onSavePin(pin)
                        }
                        isEditing = false
                        errorMessage = null
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "Kaydet",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, extended.hairline),
                    onClick = {
                        isEditing = false
                        errorMessage = null
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "Vazgeç",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}
