package com.neckplace.app

import android.app.Application
import com.neckplace.app.notifications.NeckplaceNotificationManager
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class NeckplaceApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NeckplaceNotificationManager(this).ensureChannels()
    }
}
