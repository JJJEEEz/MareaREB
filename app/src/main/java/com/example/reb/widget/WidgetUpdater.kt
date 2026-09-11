package com.example.reb.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object WidgetUpdater {
    suspend fun updateAllWidgets(context: Context) = withContext(Dispatchers.IO) {
        try {
            SOSWidget().updateAll(context)
        } catch (_: Exception) {
            // Gracefully ignore exceptions if glanceId is not yet active
        }
    }
}
