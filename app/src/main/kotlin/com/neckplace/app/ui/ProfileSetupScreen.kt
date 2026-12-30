package com.neckplace.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.neckplace.core.model.Mood
import com.neckplace.core.network.AppLocale
import com.neckplace.core.network.UserProfileDocumentMapper
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceThemeTokens

fun Mood.displayLabelTr(): String = when (this) {
    Mood.HAPPY -> "Mutlu"
    Mood.MISSING_YOU -> "Özledim"
    Mood.HUG -> "Sarıl"
    Mood.TIRED -> "Yorgun"
    Mood.BUSY -> "Meşgul"
    Mood.LOVE -> "Aşık"
    Mood.NONE -> "Nötr"
}

private val selectableMoodsRow1 = listOf(Mood.HAPPY, Mood.MISSING_YOU, Mood.LOVE)
private val selectableMoodsRow2 = listOf(Mood.HUG, Mood.TIRED, Mood.BUSY)

@Composable
fun ProfileSetupScreen(
    initialDisplayName: String,
    initialPhotoUrl: String?,
    initialMood: Mood,
    initialLocale: AppLocale,
    isEditingExisting: Boolean,
    isSaving: Boolean,
    errorMessage: String?,
    onSave: (displayName: String, photoUrl: String?, mood: Mood, locale: AppLocale) -> Unit,
    onClose: (() -> Unit)? = null,
) {
    var displayName by rememberSaveable(initialDisplayName) { mutableStateOf(initialDisplayName) }
    var photoUrl by rememberSaveable(initialPhotoUrl) { mutableStateOf(initialPhotoUrl.orEmpty()) }
    var selectedMood by rememberSaveable(initialMood) {
        mutableStateOf(if (initialMood == Mood.NONE) Mood.HAPPY else initialMood)
    }
    var selectedLocale by rememberSaveable(initialLocale) { mutableStateOf(initialLocale) }
    val scroll = rememberScrollState()
    val extended = NeckplaceThemeTokens.extendedColors
    val initials = UserProfileDocumentMapper.extractInitials(displayName)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionOverlineLabel(
                text = if (isEditingExisting) "PROFİL & DİL" else "PROFİL KURULUMU",
            )
            if (onClose != null) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Kapat",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Text(
            text = if (isEditingExisting) "Profilini Düzenle" else "Seni Tanıyalım",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Partnerin yalnızca görünen adını ve ruh halini görebilir; dil ve e-posta ayarların özel tutulur.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.size(92.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = displayName,
            onValueChange = { if (it.length <= 100) displayName = it },
            label = { Text("Görünen Ad") },
            placeholder = { Text("Örn. Deniz") },
            singleLine = true,
            supportingText = { Text("${displayName.trim().length}/100") },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = extended.hairline,
                focusedLabelColor = MaterialTheme.colorScheme.primary,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = photoUrl,
            onValueChange = { photoUrl = it },
            label = { Text("Avatar Bağlantısı (Opsiyonel)") },
            placeholder = { Text("https://...") },
            singleLine = true,
            supportingText = { Text("Boş bırakırsan altın monogram avatar kullanılır.") },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = extended.hairline,
                focusedLabelColor = MaterialTheme.colorScheme.primary,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
        )

        Spacer(modifier = Modifier.height(20.dp))

        SectionOverlineLabel(text = "UYGULAMA DİLİ")
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AppLocale.entries.forEach { locale ->
                val selected = selectedLocale == locale
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedLocale = locale },
                    shape = RoundedCornerShape(14.dp),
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
                        text = "${locale.code.uppercase()} · ${locale.label}",
                        modifier = Modifier.padding(vertical = 12.dp),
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

        Spacer(modifier = Modifier.height(20.dp))

        SectionOverlineLabel(text = "ANLIK RUH HALİ")
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            selectableMoodsRow1.forEach { mood ->
                SelectableMoodPill(
                    label = mood.displayLabelTr(),
                    selected = selectedMood == mood,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedMood = mood },
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            selectableMoodsRow2.forEach { mood ->
                SelectableMoodPill(
                    label = mood.displayLabelTr(),
                    selected = selectedMood == mood,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedMood = mood },
                )
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
            ) {
                Text(
                    text = errorMessage,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        NeckplacePrimaryButton(
            text = if (isSaving) "Kaydediliyor..." else "Kaydet ve Devam Et",
            enabled = !isSaving,
            onClick = {
                onSave(
                    displayName,
                    photoUrl.trim().takeIf { it.isNotEmpty() },
                    selectedMood,
                    selectedLocale,
                )
            },
        )
    }
}

@Composable
private fun SelectableMoodPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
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
            text = label,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}
