package com.neckplace.app.ui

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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.WishCategory
import com.neckplace.core.model.WishItem
import com.neckplace.core.network.WishDocumentMapper
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens
import kotlinx.coroutines.launch

@Composable
fun WishBoardSection(
    wishes: List<WishItem>,
    currentUid: String,
    partnerDisplayName: String?,
    onCreateWish: () -> Unit,
    onToggleCompleted: (WishItem, Boolean) -> Unit,
    onDeleteWish: (WishItem) -> Unit,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    var selectedCategoryName by rememberSaveable { mutableStateOf("ALL") }
    val selectedCategory = WishCategory.entries.firstOrNull { it.name == selectedCategoryName }

    val filtered = remember(wishes, selectedCategory) {
        WishDocumentMapper.filterAndSortWishes(wishes, selectedCategory)
    }
    val (doneCount, totalCount) = remember(wishes) {
        WishDocumentMapper.completionSummary(wishes)
    }
    val progress = if (totalCount > 0) doneCount.toFloat() / totalCount.toFloat() else 0f

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionOverlineLabel(text = "ORTAK HAYAL PANOSU")
            Text(
                text = if (totalCount == 0) "0 hedef" else "$doneCount / $totalCount tamamlandı",
                style = MaterialTheme.typography.labelSmall,
                color = if (totalCount > 0 && doneCount == totalCount) {
                    extended.success
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }

        if (totalCount > 0) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (doneCount == totalCount) extended.success else MaterialTheme.colorScheme.primary,
                trackColor = NeckplaceColors.ObsidianSurfaceElevated,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val allSelected = selectedCategory == null
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { selectedCategoryName = "ALL" },
                shape = RoundedCornerShape(999.dp),
                color = if (allSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    1.dp,
                    if (allSelected) MaterialTheme.colorScheme.primary else extended.hairline,
                ),
            ) {
                Text(
                    text = "Tümü",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (allSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            WishCategory.entries.forEach { category ->
                val selected = selectedCategory == category
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { selectedCategoryName = category.name },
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
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = wishCategoryIcon(category),
                            contentDescription = null,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = WishDocumentMapper.categoryLabelTr(category),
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

        if (filtered.isEmpty()) {
            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (wishes.isEmpty()) "İlk ortak hayalinizi ekleyin" else "Bu kategoride hedef yok",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Gidilecek yerler, izlenecek filmler ve birlikte yapılacak tüm hayaller burada toplanır.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            filtered.forEach { wish ->
                val isMine = wish.addedByUid == currentUid
                val senderLabel = if (isMine) "Sen" else (partnerDisplayName ?: "Partner")
                NeckplaceMetalCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = !wish.completed,
                    onClick = { onToggleCompleted(wish, !wish.completed) },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (wish.completed) {
                                Icons.Outlined.CheckCircle
                            } else {
                                Icons.Outlined.RadioButtonUnchecked
                            },
                            contentDescription = if (wish.completed) "Tamamlandı" else "Tamamla",
                            tint = if (wish.completed) extended.success else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = wish.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    textDecoration = if (wish.completed) {
                                        TextDecoration.LineThrough
                                    } else {
                                        TextDecoration.None
                                    },
                                ),
                                color = if (wish.completed) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            wish.notes?.let { notes ->
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, extended.hairline),
                                ) {
                                    Text(
                                        text = WishDocumentMapper.categoryLabelTr(wish.category),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (wish.completed) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                    )
                                }
                                Text(
                                    text = senderLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (isMine) {
                            IconButton(
                                onClick = { onDeleteWish(wish) },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Hedefi sil",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        NeckplacePrimaryButton(
            text = "Yeni Hayal Ekle",
            onClick = onCreateWish,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateWishSheet(
    onSubmit: suspend (title: String, notes: String?, category: WishCategory) -> NecklaceResult<WishItem>,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val extended = NeckplaceThemeTokens.extendedColors

    var selectedCategoryName by rememberSaveable { mutableStateOf(WishCategory.TRAVEL.name) }
    val selectedCategory = WishCategory.entries.firstOrNull { it.name == selectedCategoryName }
        ?: WishCategory.TRAVEL
    var title by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var isSaving by rememberSaveable { mutableStateOf(false) }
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
            SectionOverlineLabel(text = "YENİ ORTAK HAYAL")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "İstek Listesine Ekle",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WishCategory.entries.forEach { category ->
                    val selected = category == selectedCategory
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                selectedCategoryName = category.name
                                errorMessage = null
                            },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else extended.hairline,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = wishCategoryIcon(category),
                                contentDescription = null,
                                tint = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = WishDocumentMapper.categoryLabelTr(category),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = title,
                onValueChange = {
                    if (it.length <= WishDocumentMapper.MAX_TITLE_LENGTH) {
                        title = it
                        errorMessage = null
                    }
                },
                label = { Text("Hayal / Hedef Başlığı") },
                placeholder = { Text("Örn. Kuzey Işıklarını Birlikte İzle") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = {
                    if (it.length <= WishDocumentMapper.MAX_NOTES_LENGTH) {
                        notes = it
                        errorMessage = null
                    }
                },
                label = { Text("Not (Opsiyonel)") },
                placeholder = { Text("Zaman, yer veya küçük detaylar...") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
                supportingText = {
                    Text("${notes.trim().length}/${WishDocumentMapper.MAX_NOTES_LENGTH}")
                },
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
                text = if (isSaving) "Ekleniyor..." else "Listeye Ekle",
                enabled = !isSaving,
                onClick = {
                    val validation = WishDocumentMapper.validateWishDraft(title, notes)
                    if (validation != null) {
                        errorMessage = validation.message
                        return@NeckplacePrimaryButton
                    }
                    isSaving = true
                    errorMessage = null
                    scope.launch {
                        val res = onSubmit(
                            title.trim(),
                            notes.trim().takeIf { it.isNotEmpty() },
                            selectedCategory,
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

private fun wishCategoryIcon(category: WishCategory): ImageVector {
    return when (category) {
        WishCategory.TRAVEL -> Icons.Outlined.Flight
        WishCategory.MOVIE -> Icons.Outlined.Movie
        WishCategory.ACTIVITY -> Icons.Outlined.Explore
        WishCategory.GIFT -> Icons.Outlined.CardGiftcard
        WishCategory.OTHER -> Icons.Outlined.AutoAwesome
    }
}
