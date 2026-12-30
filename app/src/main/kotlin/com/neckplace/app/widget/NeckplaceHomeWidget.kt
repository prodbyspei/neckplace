package com.neckplace.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.neckplace.app.MainActivity
import com.neckplace.app.haptics.PulseHapticPlayer
import com.neckplace.core.database.CoupleWidgetPolicy
import com.neckplace.core.database.CoupleWidgetSnapshot
import com.neckplace.core.model.NecklaceResult
import com.neckplace.core.model.PulseType
import com.neckplace.core.network.NotificationContract
import dagger.hilt.android.EntryPointAccessors

class NeckplaceHomeWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            NeckplaceWidgetEntryPoint::class.java,
        )
        val snapshot = entryPoint.widgetPreferences().loadSnapshot()
        provideContent {
            NeckplaceWidgetContent(
                context = context,
                snapshot = snapshot,
            )
        }
    }
}

@Composable
private fun NeckplaceWidgetContent(
    context: Context,
    snapshot: CoupleWidgetSnapshot,
) {
    val palette = resolveWidgetPalette(CoupleWidgetPolicy.resolveTheme(snapshot.sharedThemeName))
    val activeFeedback = CoupleWidgetPolicy.resolveActiveFeedback(snapshot)
    val canSendPulse = CoupleWidgetPolicy.canSendQuickPulse(snapshot)
    val statusBadge = CoupleWidgetPolicy.statusBadgeText(snapshot)
    val launchIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(NotificationContract.EXTRA_ROUTE, "biz")
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(palette.background)
            .cornerRadius(22.dp)
            .clickable(actionStartActivity(launchIntent))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "NECKPLACE",
                style = TextStyle(
                    color = ColorProvider(palette.primary),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            Box(
                modifier = GlanceModifier
                    .background(palette.surfaceElevated)
                    .cornerRadius(10.dp)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = statusBadge,
                    style = TextStyle(
                        color = ColorProvider(
                            if (CoupleWidgetPolicy.isRemoteCoupleId(snapshot.coupleId) && snapshot.isSignedIn) {
                                palette.success
                            } else {
                                palette.onSurfaceMuted
                            },
                        ),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = snapshot.daysLabel,
                    style = TextStyle(
                        color = ColorProvider(palette.onSurface),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = snapshot.daysSubtitle,
                    style = TextStyle(
                        color = ColorProvider(palette.onSurfaceMuted),
                        fontSize = 11.sp,
                    ),
                    maxLines = 1,
                )
            }

            Spacer(modifier = GlanceModifier.width(10.dp))

            Column(
                modifier = GlanceModifier
                    .background(palette.surfaceElevated)
                    .cornerRadius(14.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = snapshot.partnerName,
                    style = TextStyle(
                        color = ColorProvider(palette.onSurface),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = snapshot.partnerMoodLabel,
                    style = TextStyle(
                        color = ColorProvider(palette.primary),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(12.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val actionModifier = if (canSendPulse) {
                GlanceModifier
                    .defaultWeight()
                    .background(palette.primary)
                    .cornerRadius(14.dp)
                    .clickable(actionRunCallback<SendThinkingPulseAction>())
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            } else {
                GlanceModifier
                    .defaultWeight()
                    .background(palette.primaryContainer)
                    .cornerRadius(14.dp)
                    .clickable(actionStartActivity(launchIntent))
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            }

            Box(
                modifier = actionModifier,
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (canSendPulse) {
                        "Seni Düşünüyorum"
                    } else {
                        "Neckplace'i Aç"
                    },
                    style = TextStyle(
                        color = ColorProvider(
                            if (canSendPulse) palette.onPrimary else palette.primary,
                        ),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
        }

        if (activeFeedback != null) {
            Spacer(modifier = GlanceModifier.height(5.dp))
            Text(
                text = activeFeedback,
                style = TextStyle(
                    color = ColorProvider(palette.success),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
        }
    }
}

class SendThinkingPulseAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val appContext = context.applicationContext
        val entryPoint = EntryPointAccessors.fromApplication(
            appContext,
            NeckplaceWidgetEntryPoint::class.java,
        )
        val widgetPrefs = entryPoint.widgetPreferences()
        val pulseRepo = entryPoint.pulseRepository()
        val snapshot = widgetPrefs.loadSnapshot()

        if (!CoupleWidgetPolicy.canSendQuickPulse(snapshot)) {
            widgetPrefs.updateLastFeedback("Önce uygulamada çiftini eşleştir")
            NeckplaceHomeWidget().updateAll(appContext)
            return
        }

        PulseHapticPlayer(appContext).play(PulseType.THINKING, enabled = snapshot.hapticEnabled)
        val isRemote = CoupleWidgetPolicy.isRemoteCoupleId(snapshot.coupleId)
        val result = pulseRepo.sendPulse(
            coupleId = snapshot.coupleId,
            senderUid = snapshot.currentUid,
            type = PulseType.THINKING,
        )
        val feedback = when (result) {
            is NecklaceResult.Success -> CoupleWidgetPolicy.formatPulseSentFeedback(isRemote)
            is NecklaceResult.Failure -> "Gönderilemedi · tekrar dene"
        }
        widgetPrefs.updateLastFeedback(feedback)
        NeckplaceHomeWidget().updateAll(appContext)
    }
}
