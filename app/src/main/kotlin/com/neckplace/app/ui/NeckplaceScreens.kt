package com.neckplace.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.neckplace.app.R
import com.neckplace.core.model.PulseEvent
import com.neckplace.core.model.PulseType
import com.neckplace.core.model.SecretNote
import com.neckplace.core.model.SharedTheme
import com.neckplace.core.model.TimeCapsule
import com.neckplace.core.model.TimelineMemory
import com.neckplace.core.model.WishItem
import com.neckplace.core.network.DailyQuestionState
import com.neckplace.core.network.HomeDashboardState
import com.neckplace.core.network.MilestoneCountdown
import com.neckplace.core.network.PulseDocumentMapper
import com.neckplace.core.network.SongOfDay
import com.neckplace.core.ui.components.CertificateHeroCard
import com.neckplace.core.ui.components.MoodChip
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.NeckplacePrimaryButton
import com.neckplace.core.ui.components.NeckplaceSecondaryButton
import com.neckplace.core.ui.components.PulseGlowRing
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NecklaceMaterialAccent
import com.neckplace.core.ui.theme.NecklaceMaterialThemeResolver
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens
import com.neckplace.core.ui.theme.previewColorFor

@Composable
fun HomeScreen(
    onOpenScan: () -> Unit,
    currentMoodLabel: String = "Mutlu",
    onEditMood: () -> Unit = {},
    dashboard: HomeDashboardState = HomeDashboardState(),
    onOpenPairing: () -> Unit = {},
    onEditDates: () -> Unit = {},
    onOpenCertificate: () -> Unit = {},
    selectedPulseType: PulseType = PulseType.HEARTBEAT,
    onSelectPulseType: (PulseType) -> Unit = {},
    recentPulses: List<PulseEvent> = emptyList(),
    currentUid: String = "",
    onPulseEventClick: (PulseEvent) -> Unit = {},
    onPulseSent: () -> Unit = {},
    upcomingMilestone: MilestoneCountdown? = null,
    onOpenMilestones: () -> Unit = {},
    dailyQuestionState: DailyQuestionState? = null,
    onOpenDailyQuestion: () -> Unit = {},
    songOfDay: SongOfDay? = null,
    onEditSongOfDay: () -> Unit = {},
) {
    var pulseCount by rememberSaveable { mutableIntStateOf(0) }
    val scroll = rememberScrollState()
    val extended = NeckplaceThemeTokens.extendedColors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                SectionOverlineLabel(text = stringResource(R.string.home_overline))
                Text(
                    text = stringResource(R.string.home_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
            }
            IconButton(onClick = onOpenScan) {
                Icon(
                    imageVector = Icons.Outlined.Nfc,
                    contentDescription = stringResource(R.string.home_nfc_scan_cd),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        val daysCd = stringResource(R.string.home_days_cd, dashboard.daysTogetherLabel)
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .semantics {
                    role = Role.Button
                    contentDescription = daysCd
                }
                .clickable(onClick = onEditDates)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = dashboard.daysTogetherLabel,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = dashboard.daysTogetherSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MoodChip(
                label = currentMoodLabel,
                contentDescriptionText = stringResource(R.string.home_mood_cd, currentMoodLabel),
                onClick = onEditMood,
            )
            PairingStatusPill(
                isPaired = dashboard.isPaired,
                onClick = onOpenPairing,
            )
        }

        if (dashboard.isPaired) {
            Spacer(modifier = Modifier.height(16.dp))
            PartnerDashboardCard(
                dashboard = dashboard,
                onClick = onOpenPairing,
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        val pulseActionLabel = PulseDocumentMapper.displayLabelTr(selectedPulseType)
        val pulseHintText = if (pulseCount == 0) {
            stringResource(R.string.home_pulse_tap_hint, pulseActionLabel)
        } else {
            stringResource(R.string.home_pulse_sent_count, pulseActionLabel, pulseCount)
        }

        PulseGlowRing(
            size = 196.dp,
            contentDescriptionText = pulseHintText,
            onClick = {
                pulseCount += 1
                onPulseSent()
            },
        )
        Text(
            text = pulseHintText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))
        PulseTypeSelectorRow(
            selectedType = selectedPulseType,
            onSelectType = onSelectPulseType,
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NeckplaceMetalCard(modifier = Modifier.weight(1f)) {
                Text(
                    text = dashboard.lastTouchTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = dashboard.lastTouchLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = dashboard.lastTouchStatusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (dashboard.lastTouchActive) {
                        extended.success
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            NeckplaceMetalCard(modifier = Modifier.weight(1f), accentBorder = true, onClick = onOpenScan) {
                Text(
                    text = dashboard.quickNoteTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = dashboard.quickNoteLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = dashboard.quickNoteSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        QuickActionsRow(
            onOpenScan = onOpenScan,
            onEditDates = onEditDates,
            onOpenCertificate = onOpenCertificate,
        )

        Spacer(modifier = Modifier.height(12.dp))
        if (upcomingMilestone != null) {
            UpcomingMilestoneCard(
                milestone = upcomingMilestone,
                onClick = onOpenMilestones,
            )
        } else {
            NeckplaceMetalCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenMilestones,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Özel Günler & Hatırlatmalar",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Dönüm sayaçları ve doğum günü eklemek için dokun",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        if (dailyQuestionState != null) {
            Spacer(modifier = Modifier.height(12.dp))
            DailyQuestionCard(
                state = dailyQuestionState,
                onClick = onOpenDailyQuestion,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        SongOfDayCard(
            song = songOfDay,
            onEditSong = onEditSongOfDay,
        )

        if (recentPulses.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            RecentPulsesCard(
                pulses = recentPulses,
                currentUid = currentUid,
                partnerDisplayName = dashboard.partnerDisplayName,
                onPulseClick = onPulseEventClick,
            )
        }

        if (!dashboard.isPaired) {
            Spacer(modifier = Modifier.height(14.dp))
            PairingInviteBannerCard(onClick = onOpenPairing)
        }

        Spacer(modifier = Modifier.height(14.dp))

        NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SectionOverlineLabel(text = "GÜNÜN SORUSU")
                Text(
                    text = dashboard.streakLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "İlk buluşmamızda aklından geçen ilk şey neydi?",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "İkiniz de yanıtladığınızda cevaplar açılır.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PartnerDashboardCard(
    dashboard: HomeDashboardState,
    onClick: () -> Unit,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    val primary = MaterialTheme.colorScheme.primary
    NeckplaceMetalCard(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = dashboard.isCoupleActive,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = dashboard.partnerInitials ?: "NP",
                    style = MaterialTheme.typography.titleMedium,
                    color = primary,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dashboard.partnerDisplayName ?: "Partner Bağlı",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = dashboard.partnerStatusLabel ?: "Ortak tema: ${dashboard.sharedThemeLabel}",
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
                    text = dashboard.partnerMoodLabel ?: "${dashboard.totalScanCount} okutma",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun QuickActionsRow(
    onOpenScan: () -> Unit,
    onEditDates: () -> Unit,
    onOpenCertificate: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QuickActionChip(
            label = "NFC Tara",
            icon = Icons.Outlined.Nfc,
            modifier = Modifier.weight(1f),
            onClick = onOpenScan,
        )
        QuickActionChip(
            label = "Özel Günler",
            icon = Icons.Outlined.CalendarToday,
            modifier = Modifier.weight(1f),
            onClick = onEditDates,
        )
        QuickActionChip(
            label = "Sertifika",
            icon = Icons.Outlined.AutoAwesome,
            modifier = Modifier.weight(1f),
            onClick = onOpenCertificate,
        )
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extended.hairline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PairingStatusPill(
    isPaired: Boolean,
    onClick: () -> Unit,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    val primary = MaterialTheme.colorScheme.primary
    val borderColor = if (isPaired) {
        extended.success.copy(alpha = 0.55f)
    } else {
        extended.borderAccent.copy(alpha = 0.70f)
    }
    val containerColor = if (isPaired) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    }
    val contentColor = if (isPaired) extended.success else primary
    val pillLabel = if (isPaired) {
        stringResource(R.string.home_paired_label)
    } else {
        stringResource(R.string.home_unpaired_label)
    }
    val pillCd = if (isPaired) {
        stringResource(R.string.home_paired_cd)
    } else {
        stringResource(R.string.home_unpaired_cd)
    }

    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .semantics {
                role = Role.Button
                contentDescription = pillCd
            }
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = if (isPaired) Icons.Outlined.Verified else Icons.Outlined.Link,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = pillLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isPaired) MaterialTheme.colorScheme.onSurface else primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PairingInviteBannerCard(
    onClick: () -> Unit,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    val primary = MaterialTheme.colorScheme.primary

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    extended.borderAccent,
                    primary.copy(alpha = 0.25f),
                    extended.hairline,
                ),
            ),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.10f),
                            MaterialTheme.colorScheme.surface,
                        ),
                    ),
                )
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Link,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Partnerinle Bağ Kur",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "6 haneli kod veya davet bağlantısıyla eşleş",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = "Eşleştirme ekranını aç",
                tint = primary,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
fun NecklaceScreen(
    onOpenScan: () -> Unit,
) {
    var lostModeEnabled by rememberSaveable { mutableStateOf(false) }
    val extended = NeckplaceThemeTokens.extendedColors
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                SectionOverlineLabel(text = "DİJİTAL SERTİFİKA")
                Text(
                    text = "Kolyem",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            IconButton(onClick = onOpenScan) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = "Kolye Tara",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        CertificateHeroCard(
            title = "NECKPLACE OFFICIAL",
            subtitle = "Silver Heart v1 · Prototip Görünümü",
        )

        Spacer(modifier = Modifier.height(20.dp))

        NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
            CertificateRow("Model", "Silver Heart v1")
            HorizontalDivider(color = extended.hairline, modifier = Modifier.padding(vertical = 12.dp))
            CertificateRow("Seri Numarası", "NP-2026-000123")
            HorizontalDivider(color = extended.hairline, modifier = Modifier.padding(vertical = 12.dp))
            CertificateRow("Çip Türü", "NTAG 213 / 215 / 216")
            HorizontalDivider(color = extended.hairline, modifier = Modifier.padding(vertical = 12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Orijinallik",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = null,
                        tint = extended.success,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Örnek Sertifika",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extended.success,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kayıp Modu",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Bulan kişi güvenli iletişim mesajını görür",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = lostModeEnabled,
                    onCheckedChange = { lostModeEnabled = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = NeckplaceColors.ObsidianBackground,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        NeckplacePrimaryButton(
            text = "Kolyeyi Tara (NFC)",
            onClick = onOpenScan,
        )
    }
}

@Composable
private fun CertificateRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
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

@Composable
fun MemoriesScreen(
    onOpenScan: () -> Unit,
    timelineMemories: List<TimelineMemory> = emptyList(),
    offlineCacheStatusLabel: String? = null,
    secretNotes: List<SecretNote> = emptyList(),
    timeCapsules: List<TimeCapsule> = emptyList(),
    currentTotalScans: Int = 0,
    currentUid: String = "",
    partnerDisplayName: String? = null,
    onCreateMemory: () -> Unit = {},
    onDeleteMemory: (TimelineMemory) -> Unit = {},
    onMemoryClick: (TimelineMemory) -> Unit = {},
    onCreateSecretNote: () -> Unit = {},
    onSecretNoteClick: (SecretNote) -> Unit = {},
    onCreateTimeCapsule: () -> Unit = {},
    onTimeCapsuleClick: (TimeCapsule) -> Unit = {},
    wishes: List<WishItem> = emptyList(),
    onCreateWish: () -> Unit = {},
    onToggleWishCompleted: (WishItem, Boolean) -> Unit = { _, _ -> },
    onDeleteWish: (WishItem) -> Unit = {},
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val subTabs = listOf("Tünel", "Not & Kapsül", "İstekler")
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        SectionOverlineLabel(text = "ORTAK DÜNYA")
        Text(
            text = "Anılar",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            subTabs.forEachIndexed { index, title ->
                val selected = selectedTab == index
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedTab = index },
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        1.dp,
                        if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            NeckplaceThemeTokens.extendedColors.hairline
                        },
                    ),
                ) {
                    Text(
                        text = title,
                        modifier = Modifier.padding(vertical = 10.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        when (selectedTab) {
            0 -> {
                TimelineSection(
                    items = timelineMemories,
                    currentUid = currentUid,
                    partnerDisplayName = partnerDisplayName,
                    offlineCacheStatusLabel = offlineCacheStatusLabel,
                    onCreateMemory = onCreateMemory,
                    onDeleteMemory = onDeleteMemory,
                    onMemoryClick = onMemoryClick,
                )
            }
            1 -> {
                SecretNotesSection(
                    notes = secretNotes,
                    currentUid = currentUid,
                    partnerDisplayName = partnerDisplayName,
                    onCreateNote = onCreateSecretNote,
                    onNoteClick = onSecretNoteClick,
                )
                Spacer(modifier = Modifier.height(22.dp))
                TimeCapsulesSection(
                    capsules = timeCapsules,
                    currentUid = currentUid,
                    partnerDisplayName = partnerDisplayName,
                    currentTotalScans = currentTotalScans,
                    onCreateCapsule = onCreateTimeCapsule,
                    onCapsuleClick = onTimeCapsuleClick,
                )
            }
            else -> {
                WishBoardSection(
                    wishes = wishes,
                    currentUid = currentUid,
                    partnerDisplayName = partnerDisplayName,
                    onCreateWish = onCreateWish,
                    onToggleCompleted = onToggleWishCompleted,
                    onDeleteWish = onDeleteWish,
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(
    selectedTheme: SharedTheme,
    onSelectTheme: (SharedTheme) -> Unit,
    selectedMaterialAccent: NecklaceMaterialAccent = NecklaceMaterialThemeResolver.fromSharedTheme(selectedTheme),
    onSelectMaterialAccent: (NecklaceMaterialAccent) -> Unit = { onSelectTheme(it.sharedTheme) },
    detectedNecklaceMaterial: NecklaceMaterialAccent? = null,
    backendStatusText: String = "Yerel Önizleme (google-services.json yok)",
    isBackendConnected: Boolean = false,
    accountDisplayName: String = "Önizleme Kullanıcısı",
    accountStatusLabel: String = "Yerel oturum",
    profileLocaleLabel: String = "Türkçe",
    onEditProfile: () -> Unit = {},
    datesSummaryLabel: String = "Yıldönümü ve tanışma tarihi ekle",
    onEditDates: () -> Unit = {},
    hapticEnabled: Boolean = true,
    onHapticEnabledChange: (Boolean) -> Unit = {},
    notificationsEnabled: Boolean = true,
    notificationStatusText: String = "FCM kanalları hazır",
    onRequestNotificationPermission: () -> Unit = {},
    onOpenArchiveAndExport: () -> Unit = {},
    onPinHomeWidget: () -> Unit = {},
    biometricLockEnabled: Boolean = false,
    onToggleBiometricLock: (Boolean) -> Unit = {},
    onOpenSecurityPrivacy: () -> Unit = {},
    pendingSyncCount: Int = 0,
    onSyncNow: () -> Unit = {},
    onSignOut: () -> Unit = {},
) {
    val extended = NeckplaceThemeTokens.extendedColors
    val scroll = rememberScrollState()
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val languageFallbackToast = stringResource(R.string.settings_language_fallback_toast)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
        SectionOverlineLabel(text = stringResource(R.string.settings_overline))
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )

        Spacer(modifier = Modifier.height(20.dp))

        NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.PersonOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = accountDisplayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = accountStatusLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            NeckplacePrimaryButton(
                text = stringResource(R.string.settings_profile_btn),
                onClick = onEditProfile,
            )
            Spacer(modifier = Modifier.height(8.dp))
            NeckplaceSecondaryButton(
                text = stringResource(R.string.settings_sign_out),
                onClick = onSignOut,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        SectionOverlineLabel(text = stringResource(R.string.settings_theme_overline))
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = selectedMaterialAccent.fullLabelTr,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NecklaceMaterialAccent.entries.forEach { accent ->
                ThemePill(
                    label = accent.shortLabelTr,
                    swatchColor = previewColorFor(accent),
                    selected = selectedMaterialAccent == accent,
                    modifier = Modifier.weight(1f),
                ) {
                    if (hapticEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onSelectMaterialAccent(accent)
                }
            }
        }

        if (NecklaceMaterialThemeResolver.shouldSuggestAutoMatch(detectedNecklaceMaterial, selectedMaterialAccent) &&
            detectedNecklaceMaterial != null
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (hapticEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onSelectMaterialAccent(detectedNecklaceMaterial)
                    },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, extended.borderAccent),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(previewColorFor(detectedNecklaceMaterial)),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                R.string.settings_theme_match_prefix,
                                detectedNecklaceMaterial.fullLabelTr,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.settings_theme_match_action),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        NeckplaceMetalCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = onEditDates,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_dates_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = datesSummaryLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = stringResource(R.string.settings_dates_cd),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        NeckplaceMetalCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val intent = Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    runCatching {
                        context.startActivity(intent)
                    }.onFailure {
                        Toast.makeText(context, languageFallbackToast, Toast.LENGTH_LONG).show()
                    }
                } else {
                    Toast.makeText(context, languageFallbackToast, Toast.LENGTH_LONG).show()
                }
            },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.settings_language_subtitle, profileLocaleLabel),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = stringResource(R.string.settings_language_cd),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        NeckplaceMetalCard(modifier = Modifier.fillMaxWidth()) {
            ToggleRow(
                title = stringResource(R.string.settings_haptic_title),
                subtitle = stringResource(R.string.settings_haptic_subtitle),
                checked = hapticEnabled,
                onCheckedChange = onHapticEnabledChange,
            )
            HorizontalDivider(color = extended.hairline, modifier = Modifier.padding(vertical = 12.dp))
            ToggleRow(
                title = stringResource(R.string.settings_biometric_title),
                subtitle = stringResource(R.string.settings_biometric_subtitle),
                checked = biometricLockEnabled,
                onCheckedChange = onToggleBiometricLock,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        NeckplaceMetalCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = notificationsEnabled,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsNone,
                    contentDescription = null,
                    tint = if (notificationsEnabled) extended.success else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (notificationsEnabled) {
                        stringResource(R.string.settings_notifications_on)
                    } else {
                        stringResource(R.string.settings_notifications_off)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (notificationsEnabled) extended.success else MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = notificationStatusText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!notificationsEnabled) {
                Spacer(modifier = Modifier.height(12.dp))
                NeckplacePrimaryButton(
                    text = stringResource(R.string.settings_notifications_grant),
                    onClick = onRequestNotificationPermission,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        NeckplaceMetalCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = isBackendConnected,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsNone,
                    contentDescription = null,
                    tint = if (isBackendConnected) extended.success else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isBackendConnected) {
                        stringResource(R.string.settings_firebase_on)
                    } else {
                        stringResource(R.string.settings_firebase_local)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isBackendConnected) extended.success else MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = backendStatusText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        NeckplaceMetalCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = onPinHomeWidget,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_widget_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.settings_widget_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = stringResource(R.string.settings_widget_cd),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        NeckplaceMetalCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = onOpenArchiveAndExport,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_archive_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.settings_archive_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = stringResource(R.string.settings_archive_cd),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        NeckplaceMetalCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = onOpenSecurityPrivacy,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_security_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.settings_security_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = stringResource(R.string.settings_security_cd),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        NeckplaceMetalCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = pendingSyncCount > 0,
        ) {
            Text(
                text = stringResource(R.string.settings_sync_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when {
                    pendingSyncCount <= 0 -> stringResource(R.string.settings_sync_synced)
                    pendingSyncCount == 1 -> stringResource(R.string.settings_sync_pending_one)
                    else -> stringResource(R.string.settings_sync_pending_many, pendingSyncCount)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (pendingSyncCount > 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    extended.success
                },
            )
            if (pendingSyncCount > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                NeckplaceSecondaryButton(
                    text = stringResource(R.string.settings_sync_now_btn),
                    onClick = onSyncNow,
                )
            }
        }
    }
}

@Composable
private fun ThemePill(
    label: String,
    swatchColor: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(durationMillis = 280),
        label = "themePillContainer",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            NeckplaceThemeTokens.extendedColors.hairline
        },
        animationSpec = tween(durationMillis = 280),
        label = "themePillBorder",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 280),
        label = "themePillText",
    )
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(swatchColor),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
            )
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = NeckplaceColors.ObsidianBackground,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
    }
}

