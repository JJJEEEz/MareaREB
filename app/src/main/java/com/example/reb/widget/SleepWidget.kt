package com.example.reb.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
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

val SLEEP_DELTA_KEY = ActionParameters.Key<Int>("sleep_delta_key")

class SleepWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = AppDatabase.getDatabase(context)
        val today = LocalDate.now().toString()

        provideContent {
            // Reactive continuous state collection from Room database via collectAsState
            val record by db.dailyRecordDao().getDailyRecordByDate(today).collectAsState(initial = null)
            val sleepHours = record?.sleepHours ?: 8

            val widgetSize = LocalSize.current
            val isTaller = widgetSize.height >= 100.dp

            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Color(0xFFF0F4F8)))
                    .cornerRadius(24.dp)
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SUEÑO DE HOY",
                        style = TextStyle(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorProvider(Color(0xFF1E3A8A)),
                            textAlign = TextAlign.Center
                        )
                    )

                    Spacer(modifier = GlanceModifier.height(4.dp))

                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Decrement button ("-")
                        Box(
                            modifier = GlanceModifier
                                .size(36.dp)
                                .clickable(
                                    actionRunCallback<UpdateSleepCallback>(
                                        actionParametersOf(SLEEP_DELTA_KEY to -1)
                                    )
                                )
                                .background(ColorProvider(Color(0xFFDBEAFE)))
                                .cornerRadius(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "-",
                                style = TextStyle(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ColorProvider(Color(0xFF1E3A8A)),
                                    textAlign = TextAlign.Center
                                )
                            )
                        }

                        Spacer(modifier = GlanceModifier.width(12.dp))

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$sleepHours",
                                style = TextStyle(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ColorProvider(Color(0xFF1E3A8A)),
                                    textAlign = TextAlign.Center
                                )
                            )
                            Text(
                                text = if (sleepHours == 1) "hora" else "horas",
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    color = ColorProvider(Color(0xFF3B82F6)),
                                    textAlign = TextAlign.Center
                                )
                            )
                        }

                        Spacer(modifier = GlanceModifier.width(12.dp))

                        // Increment button ("+")
                        Box(
                            modifier = GlanceModifier
                                .size(36.dp)
                                .clickable(
                                    actionRunCallback<UpdateSleepCallback>(
                                        actionParametersOf(SLEEP_DELTA_KEY to 1)
                                    )
                                )
                                .background(ColorProvider(Color(0xFF3B82F6)))
                                .cornerRadius(18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+",
                                style = TextStyle(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ColorProvider(Color.White),
                                    textAlign = TextAlign.Center
                                )
                            )
                        }
                    }

                    if (isTaller) {
                        Spacer(modifier = GlanceModifier.height(6.dp))
                        Text(
                            text = if (sleepHours in 7..9) "Descanso óptimo (7-9 hrs)" else "Objetivo recomendado: 7-9 hrs",
                            style = TextStyle(
                                fontSize = 9.sp,
                                color = ColorProvider(if (sleepHours in 7..9) Color(0xFF15803D) else Color(0xFF6B7280)),
                                textAlign = TextAlign.Center
                            )
                        )
                    }
                }
            }
        }
    }
}

class UpdateSleepCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val delta = parameters[SLEEP_DELTA_KEY] ?: 0
        val db = AppDatabase.getDatabase(context)
        val today = LocalDate.now().toString()
        val currentUserId = try {
            SupabaseClientProvider.client?.auth?.currentUserOrNull()?.id
                ?: SupabaseClientProvider.client?.auth?.currentSessionOrNull()?.user?.id
                ?: "guest"
        } catch (_: Exception) {
            "guest"
        }

        val currentRecord = db.dailyRecordDao().getDailyRecordByDateOnce(today)
            ?: DailyRecord(
                userId = currentUserId,
                date = today,
                sleepHours = 8,
                moodLevel = MoodLevel.ESTABLE,
                irritableMania = false,
                moodFluctuations = 0
            )
        val newHours = ((currentRecord.sleepHours ?: 8) + delta).coerceIn(0, 24)
        val updated = currentRecord.copy(
            userId = currentUserId,
            sleepHours = newHours,
            isSynced = false,
            updatedAt = System.currentTimeMillis()
        )
        // 1. Local SQLite update (triggers Room reactive emission)
        db.dailyRecordDao().insertOrUpdateDailyRecord(updated)

        // 2. Explicit Glance update notification
        SleepWidget().update(context, glanceId)
        SleepWidget().updateAll(context)

        // 3. Asynchronous remote background sync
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

class SleepWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SleepWidget()
}
