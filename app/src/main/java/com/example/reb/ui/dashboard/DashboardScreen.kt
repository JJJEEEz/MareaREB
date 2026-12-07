package com.example.reb.ui.dashboard

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.Paint as AndroidPaint
import android.graphics.Typeface
import com.example.reb.data.local.entity.DailyRecord
import com.example.reb.data.local.entity.MoodLevel
import com.example.reb.service.PdfExportService
import com.example.reb.ui.profile.ProfileViewModel
import com.example.reb.ui.tracker.TrackerViewModel
import com.example.reb.util.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: TrackerViewModel,
    profileViewModel: ProfileViewModel,
    onOpenGuide: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val profileState by profileViewModel.uiState.collectAsState()
    val context = LocalContext.current
    val userPreferences = remember { UserPreferences(context) }
    val pdfExportService = remember { PdfExportService(context) }
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var pdfSuccessResult by remember { mutableStateOf<Pair<java.io.File, android.net.Uri>?>(null) }
    var showExportMenu by remember { mutableStateOf(false) }
    var isGeneratingPdf by remember { mutableStateOf(false) }

    // Month selection
    var selectedYearMonth by remember { mutableStateOf(YearMonth.now()) }

    // Read all records and medication logs from Room database
    val allRecords by viewModel.allRecordsFlow.collectAsState(initial = emptyList())
    val allMedicationLogs by viewModel.allMedicationLogsFlow.collectAsState(initial = emptyList())

    val isRefreshing by viewModel.isRefreshing.collectAsState()

    // Filter records and logs for the currently selected month
    val targetPrefix = String.format(Locale.US, "%04d-%02d", selectedYearMonth.year, selectedYearMonth.monthValue)
    val monthRecords = allRecords.filter { it.date.startsWith(targetPrefix) }
    val monthLogs = allMedicationLogs.filter { it.dailyRecordDate.startsWith(targetPrefix) }

    val fallbackCurrent = uiState.currentRecord?.takeIf { it.date.startsWith(targetPrefix) }
    val recordsToAnalyze = if (monthRecords.isNotEmpty()) monthRecords else listOfNotNull(fallbackCurrent)

    val avgSleepHours = if (recordsToAnalyze.isNotEmpty()) {
        val totalSleep = recordsToAnalyze.mapNotNull { it.sleepHours }.sum()
        val count = recordsToAnalyze.count { it.sleepHours != null }
        if (count > 0) String.format(Locale.getDefault(), "%.1f", totalSleep.toFloat() / count) else "0.0"
    } else "0.0"

    val totalFluctuations = recordsToAnalyze.sumOf { it.moodFluctuations ?: 0 }

    val predominantMood = if (recordsToAnalyze.isNotEmpty()) {
        val moodCounts = recordsToAnalyze.mapNotNull { it.moodLevel }.groupingBy { it }.eachCount()
        moodCounts.maxByOrNull { it.value }?.key ?: MoodLevel.ESTABLE
    } else MoodLevel.ESTABLE

    val predominantMoodLabel = when (predominantMood) {
        MoodLevel.MANIA_SEVERA, MoodLevel.MANIA_MARCADA -> "Manía Marcada"
        MoodLevel.MANIA_MODERADA, MoodLevel.MANIA_LEVE -> "Hipomanía Leve"
        MoodLevel.ESTABLE -> if (recordsToAnalyze.isEmpty()) "Sin datos" else "Estable"
        MoodLevel.DEPRESION_LEVE, MoodLevel.DEPRESION_MODERADA -> "Depresión Leve"
        MoodLevel.DEPRESION_MARCADA, MoodLevel.DEPRESION_SEVERA -> "Depresión Marcada"
    }

    val adherencePercent = if (uiState.medications.isNotEmpty() && recordsToAnalyze.isNotEmpty()) {
        val zone = java.time.ZoneId.systemDefault()
        val totalExpected = recordsToAnalyze.sumOf { rec ->
            val recDate = try { LocalDate.parse(rec.date) } catch (_: Exception) { null }
            uiState.medications.filter { med ->
                if (med.isSuspended) return@filter false
                if (recDate == null) return@filter true
                val startOk = if (med.startDate > 0L) {
                    val sDate = java.time.Instant.ofEpochMilli(med.startDate).atZone(zone).toLocalDate()
                    !recDate.isBefore(sDate)
                } else true
                val endOk = med.endDate?.let { eMillis ->
                    val eDate = java.time.Instant.ofEpochMilli(eMillis).atZone(zone).toLocalDate()
                    !recDate.isAfter(eDate)
                } ?: true
                startOk && endOk
            }.sumOf { it.targetPillsPerDay }
        }
        val analyzedDates = recordsToAnalyze.map { it.date }.toSet()
        val totalTaken = monthLogs.filter { it.dailyRecordDate in analyzedDates }.sumOf { it.pillsTaken }
        if (totalExpected > 0.0) {
            val pct = ((totalTaken / totalExpected) * 100).toInt().coerceIn(0, 100)
            "$pct%"
        } else "100%"
    } else if (recordsToAnalyze.isEmpty()) "0%" else "100%"

    val monthFormattedName = selectedYearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es-ES"))).replaceFirstChar { it.uppercase() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Panel de Control",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                actions = {
                    IconButton(
                        onClick = onOpenGuide,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = "Guía Clínica del Ánimo"
                        )
                    }

                    Box {
                        Button(
                            onClick = { showExportMenu = true },
                            enabled = !isGeneratingPdf,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            shape = RoundedCornerShape(percent = 50),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            if (isGeneratingPdf) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Generando...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.Download, contentDescription = "Descargar PDF")
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Descargar PDF", fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        }

                        DropdownMenu(
                            expanded = showExportMenu,
                            onDismissRequest = { showExportMenu = false },
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = "Mes seleccionado",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = monthFormattedName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    showExportMenu = false
                                    coroutineScope.launch {
                                        isGeneratingPdf = true
                                        try {
                                            val freshRecords = viewModel.getAllRecordsOnce()
                                            val freshLogs = viewModel.getAllMedicationLogsOnce()
                                            val recordsToUse = if (freshRecords.isNotEmpty()) freshRecords else allRecords
                                            val logsToUse = if (freshLogs.isNotEmpty()) freshLogs else allMedicationLogs
                                            val result = withContext(Dispatchers.IO) {
                                                pdfExportService.generateAndSavePdf(
                                                    profile = profileState.userProfile,
                                                    records = recordsToUse,
                                                    medications = uiState.medications,
                                                    medicationLogs = logsToUse,
                                                    yearMonth = selectedYearMonth
                                                )
                                            }
                                            if (result != null) {
                                                pdfSuccessResult = result
                                            } else {
                                                snackbarHostState.showSnackbar("Error al generar el PDF del mes")
                                            }
                                        } finally {
                                            isGeneratingPdf = false
                                        }
                                    }
                                }
                            )

                            HorizontalDivider()

                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = "Histórico completo",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = "Todos los meses con registros",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.HistoryEdu,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                },
                                onClick = {
                                    showExportMenu = false
                                    coroutineScope.launch {
                                        isGeneratingPdf = true
                                        try {
                                            val freshRecords = viewModel.getAllRecordsOnce()
                                            val freshLogs = viewModel.getAllMedicationLogsOnce()
                                            val recordsToUse = if (freshRecords.isNotEmpty()) freshRecords else allRecords
                                            val logsToUse = if (freshLogs.isNotEmpty()) freshLogs else allMedicationLogs
                                            val result = withContext(Dispatchers.IO) {
                                                pdfExportService.generateHistoricalPdf(
                                                    profile = profileState.userProfile,
                                                    records = recordsToUse,
                                                    medications = uiState.medications,
                                                    medicationLogs = logsToUse
                                                )
                                            }
                                            if (result != null) {
                                                pdfSuccessResult = result
                                            } else {
                                                snackbarHostState.showSnackbar("Error al generar el histórico en PDF")
                                            }
                                        } finally {
                                            isGeneratingPdf = false
                                        }
                                    }
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier
    ) { innerPadding ->
        if (pdfSuccessResult != null) {
            AlertDialog(
                onDismissRequest = { pdfSuccessResult = null },
                icon = {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                },
                title = {
                    Text(
                        text = "Reporte PDF Generado",
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "El documento '${pdfSuccessResult?.first?.name}' se ha guardado exitosamente en tu carpeta de Descargas.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "¿Deseas abrir el archivo ahora para visualizarlo o compartirlo?",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val uri = pdfSuccessResult?.second
                            pdfSuccessResult = null
                            if (uri != null) {
                                pdfExportService.openPdf(uri)
                            }
                        }
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Abrir PDF")
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { pdfSuccessResult = null }) {
                            Text("Cerrar")
                        }
                        FilledTonalButton(
                            onClick = {
                                val uri = pdfSuccessResult?.second
                                pdfSuccessResult = null
                                if (uri != null) {
                                    pdfExportService.sharePdf(uri)
                                }
                            }
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Compartir")
                        }
                    }
                }
            )
        }

        com.example.reb.ui.common.PullToRefreshFishBox(
            isRefreshing = isRefreshing,
            onRefresh = { viewModel.forceRefresh() },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Interactive Month Selector
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { selectedYearMonth = selectedYearMonth.minusMonths(1) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Mes Anterior", tint = MaterialTheme.colorScheme.primary)
                        }

                        Text(
                            text = monthFormattedName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        IconButton(onClick = { selectedYearMonth = selectedYearMonth.plusMonths(1) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Mes Siguiente", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                // Cloud Synchronization Status Indicator
                val allSynced = allRecords.all { it.isSynced } && uiState.medications.all { it.isSynced } && allMedicationLogs.all { it.isSynced }
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (allSynced) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.secondaryContainer
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (allSynced) Icons.Default.CloudDone else Icons.Default.CloudOff,
                            contentDescription = "Estado de Sincronización",
                            tint = if (allSynced) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (allSynced) "Datos sincronizados en la nube" else "Cambios Pendientes de sincronizar",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (allSynced) Color(0xFF1B5E20) else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                // 1. Quick Stats Bento (4 Key Metric Cards)
                Text(
                    text = "Resumen de $monthFormattedName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoStatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Mood,
                        iconBg = Color(0xFFE5DEFF),
                        iconTint = Color(0xFF5D4AC5),
                        label = "Ánimo Promedio",
                        value = predominantMoodLabel
                    )
                    BentoStatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Bedtime,
                        iconBg = Color(0xFFFFDCC3),
                        iconTint = Color(0xFF8D4F11),
                        label = "Sueño Promedio",
                        value = "${avgSleepHours}h"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoStatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Waves,
                        iconBg = Color(0xFFE0F7FA),
                        iconTint = Color(0xFF00838F),
                        label = "Ondas / Cambios",
                        value = "$totalFluctuations reg."
                    )
                    BentoStatCard(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Medication,
                        iconBg = Color(0xFFE8E0BA),
                        iconTint = Color(0xFF686344),
                        label = "Toma Pastillero",
                        value = adherencePercent
                    )
                }

                // 2. Smooth Mood Trend Curve Chart
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "Fluctuaciones de $monthFormattedName",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Curva suavizada de tendencia general",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        SmoothMoodLineChart(
                            records = monthRecords,
                            yearMonth = selectedYearMonth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                        )
                    }
                }

                // 3. Body Weight Trend Chart (Optionally enabled from Settings)
                if (userPreferences.showWeightChart) {
                    val weightRecords = monthRecords.filter { (it.weight ?: 0f) > 0f }.sortedBy { it.date }
                    val latestWeight = weightRecords.lastOrNull()?.weight
                    val minWeight = weightRecords.minOfOrNull { it.weight!! }
                    val maxWeight = weightRecords.maxOfOrNull { it.weight!! }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        shape = RoundedCornerShape(28.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .background(Color(0xFFE0F2F1), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MonitorWeight,
                                            contentDescription = null,
                                            tint = Color(0xFF00695C),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Peso Corporal en $monthFormattedName",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Evolución en kilogramos (Kg)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            if (weightRecords.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    WeightMiniStat(
                                        label = "Último",
                                        value = "${latestWeight?.let { if (it % 1f == 0f) it.toInt().toString() else it.toString() }} kg"
                                    )
                                    WeightMiniStat(
                                        label = "Mínimo",
                                        value = "${minWeight?.let { if (it % 1f == 0f) it.toInt().toString() else it.toString() }} kg"
                                    )
                                    WeightMiniStat(
                                        label = "Máximo",
                                        value = "${maxWeight?.let { if (it % 1f == 0f) it.toInt().toString() else it.toString() }} kg"
                                    )
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                SmoothWeightLineChart(
                                    records = monthRecords,
                                    yearMonth = selectedYearMonth,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(240.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No hay registros de peso en $monthFormattedName.\nPuedes registrarlo en la sección de Salud Física del día a día.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun BentoStatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    label: String,
    value: String
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(iconBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Text(
                text = label.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 0.5.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun getSliderMoodColor(level: MoodLevel?): Color {
    return when (level) {
        MoodLevel.MANIA_SEVERA -> Color(0xFF006064)
        MoodLevel.MANIA_MARCADA -> Color(0xFF00838F)
        MoodLevel.MANIA_MODERADA -> Color(0xFF0097A7)
        MoodLevel.MANIA_LEVE -> Color(0xFF00ACC1)
        MoodLevel.ESTABLE -> Color(0xFF29B6F6)
        MoodLevel.DEPRESION_LEVE -> Color(0xFF0288D1)
        MoodLevel.DEPRESION_MODERADA -> Color(0xFF01579B)
        MoodLevel.DEPRESION_MARCADA -> Color(0xFF0D47A1)
        MoodLevel.DEPRESION_SEVERA -> Color(0xFF1A237E)
        null -> Color(0xFF78909C)
    }
}

private fun getMoodTitle(level: MoodLevel?): String {
    return when (level) {
        MoodLevel.MANIA_SEVERA -> "Manía Severa"
        MoodLevel.MANIA_MARCADA -> "Manía Marcada"
        MoodLevel.MANIA_MODERADA -> "Manía Moderada"
        MoodLevel.MANIA_LEVE -> "Manía Leve"
        MoodLevel.ESTABLE -> "Estable"
        MoodLevel.DEPRESION_LEVE -> "Depresión Leve"
        MoodLevel.DEPRESION_MODERADA -> "Depresión Moderada"
        MoodLevel.DEPRESION_MARCADA -> "Depresión Marcada"
        MoodLevel.DEPRESION_SEVERA -> "Depresión Severa"
        null -> "Sin registro"
    }
}

@Composable
fun SmoothMoodLineChart(
    records: List<DailyRecord>,
    yearMonth: YearMonth,
    modifier: Modifier = Modifier
) {
    val levels = MoodLevel.values()
    val sortedRecords = remember(records) { records.sortedBy { it.date } }
    var selectedPointIndex by remember { mutableStateOf<Int?>(null) }

    val axisTextPaint = remember {
        AndroidPaint().apply {
            isAntiAlias = true
            textSize = 21f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    val tooltipTextPaint = remember {
        AndroidPaint().apply {
            isAntiAlias = true
            textSize = 25f
            color = android.graphics.Color.WHITE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = AndroidPaint.Align.CENTER
        }
    }

    val dayAxisPaint = remember {
        AndroidPaint().apply {
            isAntiAlias = true
            textSize = 22f
            color = android.graphics.Color.parseColor("#78909C")
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = AndroidPaint.Align.CENTER
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        val paddingLeft = 100f
        val paddingRight = 35f
        val paddingTop = 40f
        val paddingBottom = 55f

        val availableWidth = widthPx - paddingLeft - paddingRight
        val availableHeight = heightPx - paddingTop - paddingBottom

        val daysInMonth = yearMonth.lengthOfMonth()
        val points = remember(sortedRecords, widthPx, heightPx, daysInMonth) {
            sortedRecords.map { record ->
                val dayOfMonth = try {
                    LocalDate.parse(record.date).dayOfMonth
                } catch (_: Exception) { 1 }
                val x = if (daysInMonth > 1) {
                    paddingLeft + ((dayOfMonth - 1).toFloat() / (daysInMonth - 1)) * availableWidth
                } else {
                    paddingLeft + availableWidth / 2f
                }
                val levelIndex = if (record.moodLevel != null) levels.indexOf(record.moodLevel) else 4
                val y = paddingTop + (levelIndex.toFloat() / (levels.size - 1)) * availableHeight
                Offset(x, y)
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(points) {
                    detectTapGestures { tapOffset ->
                        if (points.isEmpty()) return@detectTapGestures
                        val closestIndex = points.indices.minByOrNull { i ->
                            val p = points[i]
                            val dx = p.x - tapOffset.x
                            val dy = p.y - tapOffset.y
                            dx * dx + dy * dy
                        }
                        if (closestIndex != null) {
                            val p = points[closestIndex]
                            val dist = kotlin.math.hypot(p.x - tapOffset.x, p.y - tapOffset.y)
                            selectedPointIndex = if (dist <= 36.dp.toPx()) {
                                if (selectedPointIndex == closestIndex) null else closestIndex
                            } else {
                                null
                            }
                        }
                    }
                }
        ) {
            // 1. Draw horizontal grid lines and clinical scale in two lines
            val clinicalLevels = listOf(
                0 to Pair(listOf("Manía", "Severa"), android.graphics.Color.parseColor("#006064")),
                1 to Pair(listOf("Manía", "Marcada"), android.graphics.Color.parseColor("#00838F")),
                2 to Pair(listOf("Manía", "Moderada"), android.graphics.Color.parseColor("#0097A7")),
                3 to Pair(listOf("Manía", "Leve"), android.graphics.Color.parseColor("#00ACC1")),
                4 to Pair(listOf("Estable"), android.graphics.Color.parseColor("#29B6F6")),
                5 to Pair(listOf("Depresión", "Leve"), android.graphics.Color.parseColor("#0288D1")),
                6 to Pair(listOf("Depresión", "Moderada"), android.graphics.Color.parseColor("#01579B")),
                7 to Pair(listOf("Depresión", "Marcada"), android.graphics.Color.parseColor("#0D47A1")),
                8 to Pair(listOf("Depresión", "Severa"), android.graphics.Color.parseColor("#1A237E"))
            )

            clinicalLevels.forEach { (index, data) ->
                val (lines, colorInt) = data
                val y = paddingTop + (index.toFloat() / (levels.size - 1)) * availableHeight
                val isMain = index % 2 == 0 || index == 4

                drawLine(
                    color = if (index == 4) Color(0xFF29B6F6).copy(alpha = 0.50f)
                            else if (isMain) Color(0xFF90A4AE).copy(alpha = 0.35f)
                            else Color(0xFFCFD8DC).copy(alpha = 0.20f),
                    start = Offset(paddingLeft, y),
                    end = Offset(size.width - paddingRight, y),
                    strokeWidth = if (index == 4) 1.8.dp.toPx() else 1f
                )

                if (isMain) {
                    axisTextPaint.color = colorInt
                    if (lines.size == 1) {
                        drawContext.canvas.nativeCanvas.drawText(
                            lines[0],
                            8f,
                            y + 7f,
                            axisTextPaint
                        )
                    } else if (lines.size == 2) {
                        drawContext.canvas.nativeCanvas.drawText(
                            lines[0],
                            8f,
                            y - 3f,
                            axisTextPaint
                        )
                        drawContext.canvas.nativeCanvas.drawText(
                            lines[1],
                            8f,
                            y + 19f,
                            axisTextPaint
                        )
                    }
                }
            }

            if (points.isEmpty()) return@Canvas

            if (points.size == 1) {
                val singlePoint = points.first()
                val record = sortedRecords.first()
                val pointColor = getSliderMoodColor(record.moodLevel)
                val dayNumber = try { LocalDate.parse(record.date).dayOfMonth.toString() } catch (_: Exception) { "" }

                drawLine(
                    color = pointColor.copy(alpha = 0.4f),
                    start = Offset(paddingLeft, singlePoint.y),
                    end = Offset(size.width - paddingRight, singlePoint.y),
                    strokeWidth = 2.dp.toPx()
                )
                drawCircle(color = pointColor, radius = 6.dp.toPx(), center = singlePoint)
                drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = singlePoint)

                if (dayNumber.isNotEmpty()) {
                    drawContext.canvas.nativeCanvas.drawText(
                        "d.$dayNumber",
                        singlePoint.x,
                        size.height - 15f,
                        dayAxisPaint
                    )
                }

                if (selectedPointIndex == 0) {
                    val moodTitle = getMoodTitle(record.moodLevel)
                    val tooltipText = if (dayNumber.isNotEmpty()) "$moodTitle • Día $dayNumber" else moodTitle
                    val textWidth = tooltipTextPaint.measureText(tooltipText)
                    val bubbleWidth = textWidth + 32f
                    val bubbleHeight = 44f
                    val maxLeft = (size.width - paddingRight - bubbleWidth).coerceAtLeast(paddingLeft)
                    val bubbleLeft = (singlePoint.x - bubbleWidth / 2f).coerceIn(paddingLeft, maxLeft)
                    val bubbleTop = (singlePoint.y - 56f).coerceAtLeast(10f)

                    drawRoundRect(
                        color = Color(0xFF1E293B),
                        topLeft = Offset(bubbleLeft, bubbleTop),
                        size = Size(bubbleWidth, bubbleHeight),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        tooltipText,
                        bubbleLeft + bubbleWidth / 2f,
                        bubbleTop + 29f,
                        tooltipTextPaint
                    )
                }
                return@Canvas
            }

            // 2. Build smoothed cubic spline curve
            val strokePath = Path()
            val fillPath = Path()

            strokePath.moveTo(points.first().x, points.first().y)
            fillPath.moveTo(points.first().x, size.height - paddingBottom)
            fillPath.lineTo(points.first().x, points.first().y)

            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val controlPoint1 = Offset(p0.x + (p1.x - p0.x) / 2f, p0.y)
                val controlPoint2 = Offset(p0.x + (p1.x - p0.x) / 2f, p1.y)

                strokePath.cubicTo(
                    controlPoint1.x, controlPoint1.y,
                    controlPoint2.x, controlPoint2.y,
                    p1.x, p1.y
                )
                fillPath.cubicTo(
                    controlPoint1.x, controlPoint1.y,
                    controlPoint2.x, controlPoint2.y,
                    p1.x, p1.y
                )
            }

            fillPath.lineTo(points.last().x, size.height - paddingBottom)
            fillPath.close()

            // 3. Gradient fill under curve matching theme palette
            val gradientBrush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF29B6F6).copy(alpha = 0.25f),
                    Color(0xFF29B6F6).copy(alpha = 0.00f)
                ),
                startY = paddingTop,
                endY = size.height - paddingBottom
            )
            drawPath(path = fillPath, brush = gradientBrush)

            // 4. Main smoothed line stroke
            drawPath(
                path = strokePath,
                color = Color(0xFF00838F),
                style = Stroke(
                    width = 3.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // 5. Data points with slider palette colors
            points.forEachIndexed { i, point ->
                val record = sortedRecords[i]
                val pointColor = getSliderMoodColor(record.moodLevel)

                drawCircle(
                    color = pointColor,
                    radius = 5.5.dp.toPx(),
                    center = point
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.5.dp.toPx(),
                    center = point
                )

                // Day of month on X axis
                val dayNumber = try {
                    LocalDate.parse(record.date).dayOfMonth.toString()
                } catch (_: Exception) { "" }
                if (dayNumber.isNotEmpty()) {
                    drawContext.canvas.nativeCanvas.drawText(
                        "d.$dayNumber",
                        point.x,
                        size.height - 15f,
                        dayAxisPaint
                    )
                }
            }

            // 6. Interactive tooltip on point selection
            if (selectedPointIndex != null && selectedPointIndex in points.indices) {
                val selPoint = points[selectedPointIndex!!]
                val selRecord = sortedRecords[selectedPointIndex!!]
                val moodTitle = getMoodTitle(selRecord.moodLevel)
                val dayNumber = try { LocalDate.parse(selRecord.date).dayOfMonth.toString() } catch (_: Exception) { "" }
                val tooltipText = if (dayNumber.isNotEmpty()) "$moodTitle • Día $dayNumber" else moodTitle

                // Outer highlight ring on selected point
                val pointColor = getSliderMoodColor(selRecord.moodLevel)
                drawCircle(
                    color = pointColor,
                    radius = 10.dp.toPx(),
                    center = selPoint,
                    style = Stroke(width = 2.5.dp.toPx())
                )

                // Floating informational bubble
                val textWidth = tooltipTextPaint.measureText(tooltipText)
                val bubbleWidth = textWidth + 32f
                val bubbleHeight = 44f
                val maxLeft = (size.width - paddingRight - bubbleWidth).coerceAtLeast(paddingLeft)
                val bubbleLeft = (selPoint.x - bubbleWidth / 2f).coerceIn(paddingLeft, maxLeft)
                val bubbleTop = (selPoint.y - 56f).coerceAtLeast(10f)

                drawRoundRect(
                    color = Color(0xFF1E293B),
                    topLeft = Offset(bubbleLeft, bubbleTop),
                    size = Size(bubbleWidth, bubbleHeight),
                    cornerRadius = CornerRadius(12f, 12f)
                )

                drawContext.canvas.nativeCanvas.drawText(
                    tooltipText,
                    bubbleLeft + bubbleWidth / 2f,
                    bubbleTop + 29f,
                    tooltipTextPaint
                )
            }
        }
    }
}

@Composable
private fun WeightMiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun SmoothWeightLineChart(
    records: List<DailyRecord>,
    yearMonth: YearMonth,
    modifier: Modifier = Modifier
) {
    val weightRecords = remember(records) {
        records
            .filter { (it.weight ?: 0f) > 0f }
            .sortedBy { it.date }
    }

    if (weightRecords.isEmpty()) return

    val minWeight = weightRecords.minOf { it.weight!! }
    val maxWeight = weightRecords.maxOf { it.weight!! }
    val yMin = (minWeight - 1f).coerceAtLeast(0f)
    val yMax = if (maxWeight == minWeight) minWeight + 2f else maxWeight + 1f
    val weightRange = (yMax - yMin).coerceAtLeast(1f)

    var selectedPointIndex by remember { mutableStateOf<Int?>(null) }

    val axisTextPaint = remember {
        AndroidPaint().apply {
            isAntiAlias = true
            textSize = 25f
            color = android.graphics.Color.parseColor("#004D40")
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    val tooltipTextPaint = remember {
        AndroidPaint().apply {
            isAntiAlias = true
            textSize = 25f
            color = android.graphics.Color.WHITE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = AndroidPaint.Align.CENTER
        }
    }

    val dayAxisPaint = remember {
        AndroidPaint().apply {
            isAntiAlias = true
            textSize = 22f
            color = android.graphics.Color.parseColor("#78909C")
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = AndroidPaint.Align.CENTER
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        val paddingLeft = 115f
        val paddingRight = 35f
        val paddingTop = 40f
        val paddingBottom = 55f

        val availableWidth = widthPx - paddingLeft - paddingRight
        val availableHeight = heightPx - paddingTop - paddingBottom

        val daysInMonth = yearMonth.lengthOfMonth()
        val points = remember(weightRecords, widthPx, heightPx) {
            weightRecords.map { record ->
                val dayOfMonth = try {
                    LocalDate.parse(record.date).dayOfMonth
                } catch (_: Exception) { 1 }

                val x = if (daysInMonth > 1) {
                    paddingLeft + ((dayOfMonth - 1).toFloat() / (daysInMonth - 1)) * availableWidth
                } else {
                    paddingLeft + availableWidth / 2f
                }

                val fraction = (record.weight!! - yMin) / weightRange
                val y = paddingTop + (1f - fraction) * availableHeight
                Offset(x, y)
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(points) {
                    detectTapGestures { tapOffset ->
                        if (points.isEmpty()) return@detectTapGestures
                        val closestIndex = points.indices.minByOrNull { i ->
                            val p = points[i]
                            val dx = p.x - tapOffset.x
                            val dy = p.y - tapOffset.y
                            dx * dx + dy * dy
                        }
                        if (closestIndex != null) {
                            val p = points[closestIndex]
                            val dist = kotlin.math.hypot(p.x - tapOffset.x, p.y - tapOffset.y)
                            selectedPointIndex = if (dist <= 36.dp.toPx()) {
                                if (selectedPointIndex == closestIndex) null else closestIndex
                            } else {
                                null
                            }
                        }
                    }
                }
        ) {
            // 1. Horizontal grid lines and kg scale
            val gridSteps = 3
            for (i in 0..gridSteps) {
                val weightValue = yMax - (i.toFloat() / gridSteps) * weightRange
                val y = paddingTop + (i.toFloat() / gridSteps) * availableHeight
                drawLine(
                    color = Color(0xFF00695C).copy(alpha = 0.18f),
                    start = Offset(paddingLeft, y),
                    end = Offset(size.width - paddingRight, y),
                    strokeWidth = 1f
                )

                val weightLabel = String.format(Locale.US, "%.1f kg", weightValue)
                drawContext.canvas.nativeCanvas.drawText(
                    weightLabel,
                    8f,
                    y + 8f,
                    axisTextPaint
                )
            }

            if (points.isEmpty()) return@Canvas

            val strokePath = Path()
            val fillPath = Path()

            if (points.size == 1) {
                val singlePoint = points.first()
                val record = weightRecords.first()
                val dayOfMonth = try { LocalDate.parse(record.date).dayOfMonth.toString() } catch (_: Exception) { "" }

                drawLine(
                    color = Color(0xFF00897B).copy(alpha = 0.4f),
                    start = Offset(paddingLeft, singlePoint.y),
                    end = Offset(size.width - paddingRight, singlePoint.y),
                    strokeWidth = 2.dp.toPx()
                )
                drawCircle(
                    color = Color(0xFF00695C),
                    radius = 6.dp.toPx(),
                    center = singlePoint
                )
                drawCircle(
                    color = Color.White,
                    radius = 3.dp.toPx(),
                    center = singlePoint
                )
                if (dayOfMonth.isNotEmpty()) {
                    drawContext.canvas.nativeCanvas.drawText(
                        "d.$dayOfMonth",
                        singlePoint.x,
                        size.height - 15f,
                        dayAxisPaint
                    )
                }

                // Tooltip when single point is selected
                if (selectedPointIndex == 0) {
                    val weightText = String.format(Locale.US, "%.1f kg", record.weight)
                    val tooltipText = if (dayOfMonth.isNotEmpty()) "$weightText • Día $dayOfMonth" else weightText
                    val textWidth = tooltipTextPaint.measureText(tooltipText)
                    val bubbleWidth = textWidth + 32f
                    val bubbleHeight = 44f
                    val maxLeft = (size.width - paddingRight - bubbleWidth).coerceAtLeast(paddingLeft)
                    val bubbleLeft = (singlePoint.x - bubbleWidth / 2f).coerceIn(paddingLeft, maxLeft)
                    val bubbleTop = (singlePoint.y - 56f).coerceAtLeast(10f)

                    drawRoundRect(
                        color = Color(0xFF004D40),
                        topLeft = Offset(bubbleLeft, bubbleTop),
                        size = Size(bubbleWidth, bubbleHeight),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        tooltipText,
                        bubbleLeft + bubbleWidth / 2f,
                        bubbleTop + 29f,
                        tooltipTextPaint
                    )
                }
                return@Canvas
            }

            strokePath.moveTo(points.first().x, points.first().y)
            fillPath.moveTo(points.first().x, size.height - paddingBottom)
            fillPath.lineTo(points.first().x, points.first().y)

            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val controlPoint1 = Offset(p0.x + (p1.x - p0.x) / 2f, p0.y)
                val controlPoint2 = Offset(p0.x + (p1.x - p0.x) / 2f, p1.y)

                strokePath.cubicTo(
                    controlPoint1.x, controlPoint1.y,
                    controlPoint2.x, controlPoint2.y,
                    p1.x, p1.y
                )
                fillPath.cubicTo(
                    controlPoint1.x, controlPoint1.y,
                    controlPoint2.x, controlPoint2.y,
                    p1.x, p1.y
                )
            }

            fillPath.lineTo(points.last().x, size.height - paddingBottom)
            fillPath.close()

            // 2. Teal gradient fill under weight curve
            val gradientBrush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF00897B).copy(alpha = 0.25f),
                    Color(0xFF00897B).copy(alpha = 0.00f)
                ),
                startY = paddingTop,
                endY = size.height - paddingBottom
            )
            drawPath(path = fillPath, brush = gradientBrush)

            // 3. Main smoothed line stroke
            drawPath(
                path = strokePath,
                color = Color(0xFF00695C),
                style = Stroke(
                    width = 3.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // 4. Circular data points
            points.forEachIndexed { i, point ->
                val record = weightRecords[i]
                val dayOfMonth = try { LocalDate.parse(record.date).dayOfMonth.toString() } catch (_: Exception) { "" }

                drawCircle(
                    color = Color(0xFF00695C),
                    radius = 5.dp.toPx(),
                    center = point
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.5.dp.toPx(),
                    center = point
                )

                // Day of month on X axis
                if (dayOfMonth.isNotEmpty()) {
                    drawContext.canvas.nativeCanvas.drawText(
                        "d.$dayOfMonth",
                        point.x,
                        size.height - 15f,
                        dayAxisPaint
                    )
                }
            }

            // 5. Tooltip on point tap
            if (selectedPointIndex != null && selectedPointIndex in points.indices) {
                val selPoint = points[selectedPointIndex!!]
                val selRecord = weightRecords[selectedPointIndex!!]
                val weightText = String.format(Locale.US, "%.1f kg", selRecord.weight)
                val dayOfMonth = try { LocalDate.parse(selRecord.date).dayOfMonth.toString() } catch (_: Exception) { "" }
                val tooltipText = if (dayOfMonth.isNotEmpty()) "$weightText • Día $dayOfMonth" else weightText

                drawCircle(
                    color = Color(0xFF00897B),
                    radius = 9.dp.toPx(),
                    center = selPoint,
                    style = Stroke(width = 2.5.dp.toPx())
                )

                val textWidth = tooltipTextPaint.measureText(tooltipText)
                val bubbleWidth = textWidth + 32f
                val bubbleHeight = 44f
                val maxLeft = (size.width - paddingRight - bubbleWidth).coerceAtLeast(paddingLeft)
                val bubbleLeft = (selPoint.x - bubbleWidth / 2f).coerceIn(paddingLeft, maxLeft)
                val bubbleTop = (selPoint.y - 56f).coerceAtLeast(10f)

                drawRoundRect(
                    color = Color(0xFF004D40),
                    topLeft = Offset(bubbleLeft, bubbleTop),
                    size = Size(bubbleWidth, bubbleHeight),
                    cornerRadius = CornerRadius(12f, 12f)
                )

                drawContext.canvas.nativeCanvas.drawText(
                    tooltipText,
                    bubbleLeft + bubbleWidth / 2f,
                    bubbleTop + 29f,
                    tooltipTextPaint
                )
            }
        }
    }
}
