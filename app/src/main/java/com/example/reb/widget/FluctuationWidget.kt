package com.example.reb.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.reb.data.local.AppDatabase
import com.example.reb.data.local.entity.DailyRecord
import com.example.reb.data.local.entity.MoodLevel
import com.example.reb.data.remote.SupabaseClientProvider
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class FluctuationWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = AppDatabase.getDatabase(context)
        val today = LocalDate.now().toString()

        provideContent {
            // Reactive continuous state collection from Room database via collectAsState
            val record by db.dailyRecordDao().getDailyRecordByDate(today).collectAsState(initial = null)
            val count = record?.moodFluctuations ?: 0

            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Color(0xFFEBF8FA)))
                    .cornerRadius(24.dp)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ONDAS",
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorProvider(Color(0xFF00838F)),
                            textAlign = TextAlign.Center
                        )
                    )

                    Spacer(modifier = GlanceModifier.height(2.dp))

                    Text(
                        text = "$count",
                        style = TextStyle(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorProvider(Color(0xFF004D40)),
                            textAlign = TextAlign.Center
                        )
                    )

                    Spacer(modifier = GlanceModifier.height(4.dp))

                    // Interactive touch buttons
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (count > 0) {
                            Box(
                                modifier = GlanceModifier
                                    .clickable(actionRunCallback<DecrementFluctuationCallback>())
                                    .background(ColorProvider(Color(0xFFB2EBF2)))
                                    .cornerRadius(12.dp)
                                    .padding(vertical = 8.dp, horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "-1",
                                    style = TextStyle(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ColorProvider(Color(0xFF006064)),
                                        textAlign = TextAlign.Center
                                    )
                                )
                            }
                            Spacer(modifier = GlanceModifier.width(4.dp))
                        }

                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .clickable(actionRunCallback<IncrementFluctuationCallback>())
                                .background(ColorProvider(Color(0xFF00ACC1)))
                                .cornerRadius(12.dp)
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+1 Cambio",
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ColorProvider(Color.White),
                                    textAlign = TextAlign.Center
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

class IncrementFluctuationCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val db = AppDatabase.getDatabase(context)
        val today = LocalDate.now().toString()
        val currentUserId = try {
            SupabaseClientProvider.client?.auth?.currentUserOrNull()?.id
                ?: SupabaseClientProvider.client?.auth?.currentSessionOrNull()?.user?.id
                ?: "guest"
        } catch (_: Exception) {
            "guest"
        }

        val existing = db.dailyRecordDao().getDailyRecordByDateOnce(today)
            ?: DailyRecord(
                userId = currentUserId,
                date = today,
                sleepHours = 8,
                moodLevel = MoodLevel.ESTABLE,
                irritableMania = false,
                moodFluctuations = 0
            )
        val updated = existing.copy(
            userId = currentUserId,
            moodFluctuations = (existing.moodFluctuations ?: 0) + 1,
            isSynced = false,
            updatedAt = System.currentTimeMillis()
        )
        // 1. Local SQLite update (triggers Room reactive emission)
        db.dailyRecordDao().insertOrUpdateDailyRecord(updated)

        // 2. Explicit Glance update notification
        FluctuationWidget().update(context, glanceId)
        FluctuationWidget().updateAll(context)

        // 3. Asynchronous background sync with Supabase
        if (currentUserId != "guest" && SupabaseClientProvider.client != null) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    SupabaseClientProvider.client!!.postgrest["daily_records"].upsert(updated)
                    db.dailyRecordDao().insertOrUpdateDailyRecord(updated.copy(isSynced = true))
                } catch (_: Exception) {}
            }
        }
    }
}

class DecrementFluctuationCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val db = AppDatabase.getDatabase(context)
        val today = LocalDate.now().toString()
        val currentUserId = try {
            SupabaseClientProvider.client?.auth?.currentUserOrNull()?.id
                ?: SupabaseClientProvider.client?.auth?.currentSessionOrNull()?.user?.id
                ?: "guest"
        } catch (_: Exception) {
            "guest"
        }

        val existing = db.dailyRecordDao().getDailyRecordByDateOnce(today) ?: return
        val currentCount = existing.moodFluctuations ?: 0
        if (currentCount <= 0) return

        val updated = existing.copy(
            userId = currentUserId,
            moodFluctuations = currentCount - 1,
            isSynced = false,
            updatedAt = System.currentTimeMillis()
        )
        // 1. Local SQLite update (triggers Room reactive emission)
        db.dailyRecordDao().insertOrUpdateDailyRecord(updated)

        // 2. Explicit Glance update notification
        FluctuationWidget().update(context, glanceId)
        FluctuationWidget().updateAll(context)

        // 3. Asynchronous background sync with Supabase
        if (currentUserId != "guest" && SupabaseClientProvider.client != null) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    SupabaseClientProvider.client!!.postgrest["daily_records"].upsert(updated)
                    db.dailyRecordDao().insertOrUpdateDailyRecord(updated.copy(isSynced = true))
                } catch (_: Exception) {}
            }
        }
    }
}

class FluctuationWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FluctuationWidget()
}
