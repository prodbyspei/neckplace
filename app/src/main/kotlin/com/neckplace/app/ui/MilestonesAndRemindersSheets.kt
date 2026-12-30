package com.neckplace.app.ui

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
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.neckplace.core.database.ReminderSettings
import com.neckplace.core.network.CustomSpecialDay
import com.neckplace.core.network.MilestoneCountdown
import com.neckplace.core.network.MilestoneKind
import com.neckplace.core.network.MilestonesCalculator
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens

@Composable
fun UpcomingMilestoneCard(
    milestone: MilestoneCountdown,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    val isUrgent = milestone.daysRemaining <= 3

    NeckplaceMetalCard(
        modifier = modifier.fillMaxWidth(),
        accentBorder = isUrgent,
        onClick = onClick,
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
                        if (isUrgent) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when (milestone.kind) {
                        MilestoneKind.CUSTOM_ANNUAL -> Icons.Outlined.Cake
                        MilestoneKind.DAY_COUNT -> Icons.Outlined.StarOutline
                        MilestoneKind.YEARLY_ANNIVERSARY,
                        MilestoneKind.MONTHLY_ANNIVERSARY,
                        -> Icons.Outlined.CalendarToday
                    },
                    contentDescription = null,
                    tint = if (isUrgent) extended.success else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                SectionOverlineLabel(text = "YAKLAŞAN ÖZEL GÜN")
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = milestone.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${milestone.dateLabelTr} · ${milestone.kind.labelTr}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isUrgent) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                border = BorderStroke(
                    1.dp,
                    if (isUrgent) MaterialTheme.colorScheme.primary else extended.hairline,
                ),
            ) {
                Text(
                    text = MilestonesCalculator.formatRemainingLabelTr(milestone.daysRemaining),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUrgent) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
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
fun MilestonesAndRemindersSheet(
    milestones: List<MilestoneCountdown>,
    customDays: List<CustomSpecialDay>,
    reminderSettings: ReminderSettings,
    hasNotificationPermission: Boolean,
    onToggleReminders: (Boolean) -> Unit,
    onSelectDaysBefore: (Int) -> Unit,
    onAddCustomDay: (title: String, dayOfMonth: Int, month: Int) -> Unit,
    onDeleteCustomDay: (String) -> Unit,
    onEditDates: () -> Unit,
    onPreviewReminder: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extended = NeckplaceThemeTokens.extendedColors

    var newTitle by rememberSaveable { mutableStateOf("") }
    var newDayMonth by rememberSaveable { mutableStateOf("") }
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
            SectionOverlineLabel(text = "ÖZEL GÜNLER & HATIRLATMALAR")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Dönüm Sayaçları",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (milestones.isEmpty()) {
                NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Henüz tarih tanımlanmadı",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Yıldönümü veya tanışma tarihinizi girerek aylık/yıllık sayaçları otomatik başlatabilirsin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    milestones.forEach { item ->
                        val isUrgent = item.daysRemaining <= 3
                        NeckplaceMetalCard(
                            modifier = Modifier.fillMaxWidth(),
                            accentBorder = isUrgent,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "${item.dateLabelTr} · ${item.kind.labelTr}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isUrgent) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isUrgent) MaterialTheme.colorScheme.primary else extended.hairline,
                                    ),
                                ) {
                                    Text(
                                        text = MilestonesCalculator.formatRemainingLabelTr(item.daysRemaining),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isUrgent) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            SectionOverlineLabel(text = "YEREL HATIRLATICI PLANLAYICI")
            Spacer(modifier = Modifier.height(8.dp))
            NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Özel Gün Bildirimleri",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (hasNotificationPermission) {
                                    "Sabah 09:00'da ücretsiz yerel hatırlatma"
                                } else {
                                    "Bildirim iznini Ayarlar'dan açabilirsin"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = reminderSettings.enabled,
                        onCheckedChange = onToggleReminders,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NeckplaceColors.ObsidianBackground,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        0 to "Aynı gün",
                        1 to "1 gün önce",
                        3 to "3 gün önce",
                    ).forEach { (days, label) ->
                        val selected = reminderSettings.daysBefore == days
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSelectDaysBefore(days) },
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
                            Text(
                                text = label,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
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

            Spacer(modifier = Modifier.height(16.dp))
            SectionOverlineLabel(text = "ÖZEL GÜN EKLE (DOĞUM GÜNÜ VB.)")
            Spacer(modifier = Modifier.height(8.dp))

            if (customDays.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    customDays.forEach { day ->
                        NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${day.title} (${"%02d.%02d".format(day.dayOfMonth, day.month)})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onDeleteCustomDay(day.id) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Özel günü sil",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            OutlinedTextField(
                value = newTitle,
                onValueChange = {
                    if (it.length <= MilestonesCalculator.MAX_CUSTOM_TITLE_LENGTH) {
                        newTitle = it
                        errorMessage = null
                    }
                },
                label = { Text("Başlık") },
                placeholder = { Text("Örn. Ece'nin Doğum Günü") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors,
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = newDayMonth,
                onValueChange = {
                    newDayMonth = it
                    errorMessage = null
                },
                label = { Text("Gün ve Ay (GG.AA)") },
                placeholder = { Text("Örn. 14.02") },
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

            Spacer(modifier = Modifier.height(12.dp))
            NeckplacePrimaryButton(
                text = "Özel Gün Ekle",
                onClick = {
                    val cleanTitle = newTitle.trim()
                    if (cleanTitle.isEmpty()) {
                        errorMessage = "Lütfen özel gün için bir başlık yaz."
                        return@NeckplacePrimaryButton
                    }
                    if (customDays.size >= MilestonesCalculator.MAX_CUSTOM_DAYS) {
                        errorMessage = "En fazla ${MilestonesCalculator.MAX_CUSTOM_DAYS} özel gün ekleyebilirsin."
                        return@NeckplacePrimaryButton
                    }
                    val parsed = MilestonesCalculator.parseDayMonthInput(newDayMonth)
                    if (parsed.isFailure) {
                        errorMessage = parsed.exceptionOrNull()?.message
                        return@NeckplacePrimaryButton
                    }
                    val (day, month) = parsed.getOrThrow()
                    onAddCustomDay(cleanTitle, day, month)
                    newTitle = ""
                    newDayMonth = ""
                    errorMessage = null
                },
            )
            Spacer(modifier = Modifier.height(8.dp))
            NeckplaceSecondaryButton(
                text = "Bildirimi Önizle",
                onClick = onPreviewReminder,
            )
            Spacer(modifier = Modifier.height(8.dp))
            NeckplaceSecondaryButton(
                text = "Yıldönümü & Tanışma Tarihini Düzenle",
                onClick = {
                    onDismiss()
                    onEditDates()
                },
            )
        }
    }
}
