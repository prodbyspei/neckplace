package com.neckplace.app.widget

import com.neckplace.core.database.CoupleWidgetPreferences
import com.neckplace.core.network.FirestorePulseRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NeckplaceWidgetEntryPoint {
    fun widgetPreferences(): CoupleWidgetPreferences
    fun pulseRepository(): FirestorePulseRepository
}
