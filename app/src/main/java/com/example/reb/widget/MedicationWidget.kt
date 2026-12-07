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
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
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
import com.example.reb.data.local.entity.MedicationLog
import com.example.reb.data.remote.SupabaseClientProvider
import com.example.reb.data.repository.TrackerRepository
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.reb.util.PillFormatter
import java.time.LocalDate

val MEDICATION_ID_KEY = ActionParameters.Key<Long>("medication_id_key")
val PILLS_TAKEN_KEY = ActionParameters.Key<Double>("pills_taken_key")

class MedicationWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = AppDatabase.getDatabase(context)
        val today = LocalDate.now().toString()

        provideContent {
            // Reactive continuous state collection from Room database via collectAsState
            val medications by db.medicationDao().getAllMedications().collectAsState(initial = emptyList())
            val logs by db.medicationLogDao().getLogsForDate(today).collectAsState(initial = emptyList())

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Color(0xFFF5F4E8)))
                    .cornerRadius(24.dp)
                    .padding(12.dp)
            ) {
                // Header with Sync button
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = "PASTILLERO",
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ColorProvider(Color(0xFF5D4AC5))
                            )
                        )
                        Text(
                            text = "Tomas de hoy",
                            style = TextStyle(
                                fontSize = 10.sp,
                                color = ColorProvider(Color(0xFF6B7280))
                            )
                        )
                    }

                    // Sync / Refresh button
                    Box(
                        modifier = GlanceModifier
                            .clickable(actionRunCallback<SyncMedicationCallback>())
                            .background(ColorProvider(Color(0xFFE9E9DD)))
                            .cornerRadius(10.dp)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Actualizar",
                            style = TextStyle(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = ColorProvider(Color(0xFF5D4AC5))
                            )
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                if (medications.isEmpty()) {
                    Box(
                        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Sin medicamentos registrados.\nToca 'Actualizar' para sincronizar.",
                            style = TextStyle(
                                fontSize = 11.sp,
                                color = ColorProvider(Color(0xFF6B7280)),
                                textAlign = TextAlign.Center
                            )
                        )
                    }
                } else {
                    // Scrollable medication list using LazyColumn
                    LazyColumn(
                        modifier = GlanceModifier.fillMaxSize()
                    ) {
                        items(medications) { med ->
                            val log = logs.find { it.medicationId == med.id }
                            val taken = log?.pillsTaken ?: 0.0
                            val isComplete = taken >= med.targetPillsPerDay

                            Row(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .background(ColorProvider(if (isComplete) Color(0xFFE8F5E9) else Color(0xFFFBFAEE)))
                                    .cornerRadius(12.dp)
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = GlanceModifier.defaultWeight()) {
                                    Text(
                                        text = med.name,
                                        style = TextStyle(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ColorProvider(if (isComplete) Color(0xFF2E7D32) else Color(0xFF1B1C15))
                                        )
                                    )
                                    Text(
                                        text = "${PillFormatter.format(taken)} / ${PillFormatter.format(med.targetPillsPerDay)} pastillas",
                                        style = TextStyle(
                                            fontSize = 10.sp,
                                            color = ColorProvider(if (isComplete) Color(0xFF388E3C) else Color(0xFF6B7280))
                                        )
                                    )
                                }

                                Box(
                                    modifier = GlanceModifier
                                        .clickable(
                                            actionRunCallback<IncrementMedicationCallback>(
                                                actionParametersOf(
                                                    MEDICATION_ID_KEY to med.id,
                                                    PILLS_TAKEN_KEY to (if (isComplete) 0.0 else taken + 1.0)
                                                )
                                            )
                                        )
                                        .background(ColorProvider(if (isComplete) Color(0xFF2E7D32) else Color(0xFF5D4AC5)))
                                        .cornerRadius(10.dp)
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isComplete) "Listo" else "+1 Dosis",
                                        style = TextStyle(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ColorProvider(Color.White),
                                            textAlign = TextAlign.Center
                                        )
                                    )
                                }
                            }
                            Spacer(modifier = GlanceModifier.height(6.dp))
                        }
                    }
                }
            }
        }
    }
}

class SyncMedicationCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val db = AppDatabase.getDatabase(context)
        val repo = TrackerRepository(
            db.dailyRecordDao(),
            db.medicationDao(),
            db.medicationLogDao(),
            SupabaseClientProvider.client
        )
        try {
            repo.fetchFromRemote()
        } catch (_: Exception) {}

        MedicationWidget().update(context, glanceId)
        MedicationWidget().updateAll(context)
    }
}

class IncrementMedicationCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val medId = parameters[MEDICATION_ID_KEY] ?: return
        val newTaken = parameters[PILLS_TAKEN_KEY] ?: 1.0

        val db = AppDatabase.getDatabase(context)
        val today = LocalDate.now().toString()
        val currentUserId = try {
            SupabaseClientProvider.client?.auth?.currentUserOrNull()?.id
                ?: SupabaseClientProvider.client?.auth?.currentSessionOrNull()?.user?.id
                ?: "guest"
        } catch (_: Exception) {
            "guest"
        }

        val existing = db.medicationLogDao().getLogByDateAndMedication(today, medId)
        val log = if (existing != null) {
            existing.copy(
                pillsTaken = newTaken,
                isSynced = false,
                updatedAt = System.currentTimeMillis()
            )
        } else {
            MedicationLog(
                userId = currentUserId,
                dailyRecordDate = today,
                medicationId = medId,
                pillsTaken = newTaken,
                isSynced = false,
                updatedAt = System.currentTimeMillis()
            )
        }
        // 1. Local SQLite update (triggers Room reactive emission)
        val returnedId = db.medicationLogDao().insertOrUpdateLog(log)
        val resolvedId = if (returnedId != -1L) returnedId else log.id
        val localLog = log.copy(id = resolvedId)

        // 2. Explicit Glance update notification
        MedicationWidget().update(context, glanceId)
        MedicationWidget().updateAll(context)

        // 3. Asynchronous non-blocking background sync
        if (currentUserId != "guest" && SupabaseClientProvider.client != null) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    SupabaseClientProvider.client!!.postgrest["medication_logs"].upsert(localLog)
                    db.medicationLogDao().insertOrUpdateLog(localLog.copy(isSynced = true))
                } catch (_: Exception) {}
            }
        }
    }
}

class MedicationWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MedicationWidget()
}
