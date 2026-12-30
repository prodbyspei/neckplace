package com.neckplace.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.updateAll

object NeckplaceWidgetUpdater {
    suspend fun refreshAll(context: Context) {
        runCatching {
            NeckplaceHomeWidget().updateAll(context.applicationContext)
        }
    }

    fun requestPinWidget(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context) ?: return false
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, NeckplaceHomeWidgetReceiver::class.java)
        return runCatching {
            manager.requestPinAppWidget(provider, null, null)
        }.getOrDefault(false)
    }
}
