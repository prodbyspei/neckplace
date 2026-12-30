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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.neckplace.core.model.PulseEvent
import com.neckplace.core.model.PulseType
import com.neckplace.core.network.CoupleDashboardMapper
import com.neckplace.core.network.PulseDocumentMapper
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.components.SectionOverlineLabel
import com.neckplace.core.ui.theme.NeckplaceThemeTokens

fun PulseType.iconVector(): ImageVector = when (this) {
    PulseType.HEARTBEAT -> Icons.Outlined.FavoriteBorder
    PulseType.MISS_YOU -> Icons.Outlined.AutoAwesome
    PulseType.HUG -> Icons.Outlined.VolunteerActivism
    PulseType.THINKING -> Icons.Outlined.CloudQueue
}

@Composable
fun PulseTypeSelectorRow(
    selectedType: PulseType,
    onSelectType: (PulseType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PulseType.entries.forEach { type ->
            val selected = type == selectedType
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectType(type) },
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
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = type.iconVector(),
                        contentDescription = PulseDocumentMapper.displayLabelTr(type),
                        tint = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = PulseDocumentMapper.shortLabelTr(type),
                        style = MaterialTheme.typography.labelSmall,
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
    }
}

@Composable
fun RecentPulsesCard(
    pulses: List<PulseEvent>,
    currentUid: String,
    partnerDisplayName: String?,
    onPulseClick: (PulseEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    val visible = pulses.take(3)
    if (visible.isEmpty()) return

    NeckplaceMetalCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionOverlineLabel(text = "SON DOKUNUŞLAR")
            Text(
                text = "Tekrar hissetmek için dokun",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        visible.forEachIndexed { index, event ->
            val isMine = event.senderUid == currentUid
            val isUnreadIncoming = PulseDocumentMapper.isIncomingUnread(event, currentUid)
            val senderLabel = if (isMine) "Sen" else (partnerDisplayName ?: "Partner")
            val timeLabel = CoupleDashboardMapper.formatRelativeTimeTr(event.createdAtEpochMillis)
            val statusLabel = when {
                isUnreadIncoming -> "Yeni"
                event.readAtEpochMillis != null -> "Okundu"
                else -> "Gönderildi"
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPulseClick(event) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (isUnreadIncoming) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = event.type.iconVector(),
                        contentDescription = null,
                        tint = if (isUnreadIncoming) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$senderLabel · ${PulseDocumentMapper.displayLabelTr(event.type)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$timeLabel · $statusLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUnreadIncoming) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                Text(
                    text = if (isUnreadIncoming) "Hisset" else "Tekrar",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUnreadIncoming) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            if (index < visible.lastIndex) {
                HorizontalDivider(
                    color = extended.hairline,
                    modifier = Modifier.padding(vertical = 2.dp),
                )
            }
        }
    }
}
