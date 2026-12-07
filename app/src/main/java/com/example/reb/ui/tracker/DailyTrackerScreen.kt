package com.example.reb.ui.tracker

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import kotlin.random.Random
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.reb.data.local.entity.MoodLevel
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.example.reb.R
import com.example.reb.data.local.entity.Medication
import com.example.reb.util.PillFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyTrackerScreen(
    profileViewModel: com.example.reb.ui.profile.ProfileViewModel,
    viewModel: TrackerViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val record = uiState.currentRecord

    LaunchedEffect(Unit) {
        viewModel.syncUnsyncedData()
    }

    val recordForSelectedDate = record?.takeIf { it.date == uiState.selectedDate }
    val sleepHours = recordForSelectedDate?.sleepHours ?: 8
    val initialMoodLevel = recordForSelectedDate?.moodLevel ?: MoodLevel.ESTABLE
    val irritableMania = recordForSelectedDate?.irritableMania ?: false
    val moodFluctuations = recordForSelectedDate?.moodFluctuations ?: 0
    
    val levels = remember { MoodLevel.values() }
    var currentMoodLevel by remember(uiState.selectedDate, initialMoodLevel) { mutableStateOf(initialMoodLevel) }
    var sliderPosition by remember(uiState.selectedDate, initialMoodLevel) {
        val idx = levels.indexOf(initialMoodLevel).coerceAtLeast(0)
        mutableFloatStateOf((levels.size - 1 - idx).toFloat())
    }

    var menstrualPeriodState by remember(uiState.selectedDate, recordForSelectedDate?.menstrualPeriod) {
        mutableStateOf(recordForSelectedDate?.menstrualPeriod ?: false)
    }
    var weightText by remember(uiState.selectedDate) { mutableStateOf("") }
    var weightEditedByUser by remember(uiState.selectedDate) { mutableStateOf(false) }

    // If today's record has no weight set, pre-fill with the latest recorded weight
    LaunchedEffect(uiState.selectedDate, recordForSelectedDate?.weight) {
        if (!weightEditedByUser) {
            val w = recordForSelectedDate?.weight
            if (w != null && w > 0f) {
                weightText = if (w % 1f == 0f) w.toInt().toString() else w.toString()
            } else {
                val prevWeight = viewModel.getPreviousDayWeight(uiState.selectedDate)
                weightText = if (prevWeight != null && prevWeight > 0f) {
                    if (prevWeight % 1f == 0f) prevWeight.toInt().toString() else prevWeight.toString()
                } else ""
            }
        }
    }

    var commentsText by remember(uiState.selectedDate) { mutableStateOf("") }
    var commentsHydrated by remember(uiState.selectedDate) { mutableStateOf(false) }
    LaunchedEffect(uiState.selectedDate, recordForSelectedDate?.additionalComments) {
        if (!commentsHydrated && recordForSelectedDate != null) {
            commentsText = recordForSelectedDate.additionalComments ?: ""
            commentsHydrated = true
        }
    }
    var showMedicationDialog by remember { mutableStateOf(false) }
    var showDatePickerDialog by remember { mutableStateOf(false) }
    var customPillDialogMed by remember { mutableStateOf<Pair<Medication, Double>?>(null) }

    val isRefreshing by viewModel.isRefreshing.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val profileState by profileViewModel.uiState.collectAsState()
                    val userName = profileState.userProfile?.patientName?.substringBefore(" ")?.takeIf { it.isNotBlank() } ?: "Corazón en calma"
                    
                    val hour = java.time.LocalTime.now().hour
                    val greeting = when {
                        hour in 5..11 -> "Buen día"
                        hour in 12..18 -> "Buena tarde"
                        else -> "Buena noche"
                    }
                    
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$greeting, $userName",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(onClick = { showMedicationDialog = true }) {
                                Icon(Icons.Default.MedicalServices, contentDescription = "Gestionar Medicamentos", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        
                        val today = java.time.LocalDate.now().toString()
                        val isToday = uiState.selectedDate == today
                        val parsedLocalDate = try { java.time.LocalDate.parse(uiState.selectedDate) } catch (_: Exception) { java.time.LocalDate.now() }
                        val formattedDateSpanish = parsedLocalDate.format(java.time.format.DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", java.util.Locale.forLanguageTag("es-ES"))).replaceFirstChar { it.uppercase() }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            IconButton(
                                onClick = { viewModel.selectDate(parsedLocalDate.minusDays(1).toString()) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Día anterior", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            Surface(
                                onClick = { showDatePickerDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        Icons.Default.CalendarToday,
                                        contentDescription = "Abrir calendario",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isToday) "Hoy • $formattedDateSpanish" else formattedDateSpanish,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            IconButton(
                                onClick = { 
                                    if (!isToday) viewModel.selectDate(parsedLocalDate.plusDays(1).toString()) 
                                },
                                enabled = !isToday,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = "Día siguiente",
                                    tint = if (isToday) Color.Transparent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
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
                    .imePadding()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            // 1. Sleep Tracking Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Bedtime,
                            contentDescription = "Sueño",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sueño",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { if (sleepHours > 0) viewModel.updateSleep(sleepHours - 1) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Remove, contentDescription = "Restar hora", tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$sleepHours",
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (sleepHours == 1) "hora" else "horas",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            onClick = { if (sleepHours < 24) viewModel.updateSleep(sleepHours + 1) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Add, contentDescription = "Sumar hora", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // 2. Mood & Energy Tracking Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Mood,
                            contentDescription = "Ánimo",
                            tint = MaterialTheme.colorScheme.tertiaryContainer
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Energía y Ánimo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Column {
                        val activeColor = getMoodLevelInfo(currentMoodLevel).third
                        Slider(
                            value = sliderPosition,
                            onValueChange = { valIndex ->
                                sliderPosition = valIndex
                                val nearestInt = kotlin.math.round(valIndex).toInt().coerceIn(0, levels.size - 1)
                                val targetIndex = levels.size - 1 - nearestInt
                                currentMoodLevel = levels[targetIndex]
                            },
                            onValueChangeFinished = {
                                val nearestInt = kotlin.math.round(sliderPosition).toInt().coerceIn(0, levels.size - 1)
                                sliderPosition = nearestInt.toFloat()
                                val targetIndex = levels.size - 1 - nearestInt
                                currentMoodLevel = levels[targetIndex]
                                viewModel.updateMood(currentMoodLevel, irritableMania)
                            },
                            valueRange = 0f..(levels.size - 1).toFloat(),
                            steps = levels.size - 2,
                            colors = SliderDefaults.colors(
                                thumbColor = activeColor,
                                activeTrackColor = activeColor,
                                inactiveTrackColor = activeColor.copy(alpha = 0.24f),
                                activeTickColor = activeColor.copy(alpha = 0.54f),
                                inactiveTickColor = activeColor.copy(alpha = 0.54f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Bajo (Depresión)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Alto (Manía)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val (title, description, color) = getMoodLevelInfo(currentMoodLevel)
                    Surface(
                        color = color.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(title, fontWeight = FontWeight.Bold, color = color, style = MaterialTheme.typography.titleMedium)
                            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Irritable Mania Checkbox
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable {
                                val nextVal = !irritableMania
                                viewModel.updateMood(currentMoodLevel, nextVal)
                            }
                            .padding(12.dp)
                    ) {
                        Checkbox(
                            checked = irritableMania,
                            onCheckedChange = { checked -> viewModel.updateMood(currentMoodLevel, checked) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Manía Irritable",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 3. Mood Fluctuations Card (Ocean Waves)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.WaterDrop,
                            contentDescription = "Fluctuaciones",
                            tint = Color(0xFF00ACC1),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                "Fluctuaciones del día",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "$moodFluctuations cambios de marea",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { viewModel.decrementFluctuations() },
                            enabled = moodFluctuations > 0,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.Remove,
                                contentDescription = "Restar cambio",
                                tint = if (moodFluctuations > 0) Color(0xFF006064) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Button(
                            onClick = { viewModel.incrementFluctuations() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE0F7FA),
                                contentColor = Color(0xFF006064)
                            ),
                            shape = RoundedCornerShape(percent = 50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Waves, contentDescription = "Registrar cambio", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("+1 Ola", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 4. Medicamentos Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Medication,
                            contentDescription = "Medicamentos",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Medicamentos",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val activeMedications = uiState.medications.filter { med ->
                        val hasLogForDay = uiState.medicationLogs.any { it.medicationId == med.id && it.pillsTaken > 0.0 }
                        if (hasLogForDay) return@filter true
                        if (med.isSuspended) return@filter false
                        val selectedLocalDate = try { java.time.LocalDate.parse(uiState.selectedDate) } catch (_: Exception) { java.time.LocalDate.now() }
                        val zone = java.time.ZoneId.systemDefault()
                        if (med.startDate > 0L) {
                            val startLocalDate = java.time.Instant.ofEpochMilli(med.startDate).atZone(zone).toLocalDate()
                            if (selectedLocalDate.isBefore(startLocalDate)) return@filter false
                        }
                        val eDate = med.endDate ?: return@filter true
                        val endLocalDate = java.time.Instant.ofEpochMilli(eDate).atZone(zone).toLocalDate()
                        !selectedLocalDate.isAfter(endLocalDate)
                    }

                    if (activeMedications.isEmpty()) {
                        Text(
                            if (uiState.medications.isEmpty()) "No hay medicamentos en el catálogo." else "No hay medicamentos activos para esta fecha.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        activeMedications.forEach { med ->
                            val log = uiState.medicationLogs.find { it.medicationId == med.id }
                            val taken = log?.pillsTaken ?: 0.0

                            val isCompleted = taken >= med.targetPillsPerDay && med.targetPillsPerDay > 0.0
                            val step = med.pillsPerDose?.takeIf { it > 0.0 } ?: if (med.targetPillsPerDay % 1.0 != 0.0) 0.5 else 1.0

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isCompleted) Color(0xFFE8F5E9) else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { customPillDialogMed = med to taken }
                                    ) {
                                        Text(
                                            text = med.name,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCompleted) Color(0xFF1B5E20) else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isCompleted) "Tomadas: ${PillFormatter.format(taken)} / ${PillFormatter.format(med.targetPillsPerDay)} pastillas (Completado ✓)" else "Tomadas: ${PillFormatter.format(taken)} / ${PillFormatter.format(med.targetPillsPerDay)} pastillas",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isCompleted) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = if (isCompleted) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { 
                                                val next = kotlin.math.max(0.0, kotlin.math.round((taken - step) * 100.0) / 100.0)
                                                viewModel.logMedication(med.id, next) 
                                            },
                                            enabled = taken > 0.0
                                        ) {
                                            Icon(
                                                Icons.Default.Remove,
                                                contentDescription = "Restar",
                                                tint = if (taken > 0.0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                            )
                                        }

                                        // Clickable pill counter to open custom dosage fraction selector
                                        Surface(
                                            onClick = { customPillDialogMed = med to taken },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isCompleted) Color(0xFFC8E6C9) else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier.padding(horizontal = 4.dp)
                                        ) {
                                            Text(
                                                text = PillFormatter.format(taken),
                                                fontWeight = FontWeight.Bold,
                                                color = if (isCompleted) Color(0xFF1B5E20) else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { 
                                                val next = kotlin.math.min(med.targetPillsPerDay, kotlin.math.round((taken + step) * 100.0) / 100.0)
                                                viewModel.logMedication(med.id, next) 
                                            },
                                            enabled = taken < med.targetPillsPerDay
                                        ) {
                                            Icon(
                                                Icons.Default.Add,
                                                contentDescription = "Sumar",
                                                tint = if (taken < med.targetPillsPerDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WaterDrop, contentDescription = "Menstruación", tint = Color(0xFFE53935))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Período Menstrual", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Switch(
                            checked = menstrualPeriodState,
                            onCheckedChange = { 
                                menstrualPeriodState = it
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.MonitorWeight, contentDescription = "Peso", tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Peso Corporal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("En kilogramos (opcional)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { input ->
                                if (input.isEmpty() || input.matches(Regex("""^\d{0,3}([.,]\d{0,2})?$"""))) {
                                    weightText = input
                                    weightEditedByUser = true
                                }
                            },
                            placeholder = { Text("Ej. 65") },
                            suffix = { Text("kg", style = MaterialTheme.typography.labelMedium) },
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.width(115.dp),
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                }
            }

            // 5. Daily Notes Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.EditNote,
                            contentDescription = "Notas",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Notas del Día",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = commentsText,
                        onValueChange = {
                            commentsText = it
                            commentsHydrated = true
                        },
                        placeholder = { Text("¿Cómo te sientes en este momento? No hay respuestas incorrectas...") },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            focusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        maxLines = 6
                    )
                }
            }

            var isSavingLocally by remember { mutableStateOf(false) }
            val configuration = androidx.compose.ui.platform.LocalConfiguration.current
            val isTabletOrLandscape = configuration.screenWidthDp >= 600 || configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

            LaunchedEffect(isTabletOrLandscape) {
                if (isTabletOrLandscape) isSavingLocally = false
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                contentAlignment = Alignment.Center
            ) {
                if ((uiState.isLoading || isSavingLocally) && !isTabletOrLandscape) {
                    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.turtle_loading))
                    val animatable = com.airbnb.lottie.compose.rememberLottieAnimatable()

                    LaunchedEffect(composition, isSavingLocally, uiState.isLoading) {
                        composition?.let { comp ->
                            if (uiState.isLoading) {
                                // Initial steady progress during local database persistence
                                animatable.animate(
                                    composition = comp,
                                    speed = 1.0f,
                                    clipSpec = com.airbnb.lottie.compose.LottieClipSpec.Progress(0f, 0.6f)
                                )
                            } else if (isSavingLocally) {
                                // Acceleration to 100% upon successful operation completion
                                animatable.animate(
                                    composition = comp,
                                    speed = 4.0f,
                                    clipSpec = com.airbnb.lottie.compose.LottieClipSpec.Progress(animatable.progress, 1.0f)
                                )
                                isSavingLocally = false
                            }
                        }
                    }

                    LottieAnimation(
                        composition = composition,
                        progress = { animatable.progress },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 10.dp),
                        contentScale = androidx.compose.ui.layout.ContentScale.FillBounds
                    )
                } else {
                    val isButtonLoading = if (isTabletOrLandscape) uiState.isLoading else (uiState.isLoading || isSavingLocally)
                    Button(
                        onClick = {
                            if (!isTabletOrLandscape) isSavingLocally = true
                            val parsedWeight = weightText.trim().replace(',', '.').toFloatOrNull()
                            viewModel.saveFullRecord(
                                sleepHours = sleepHours,
                                moodLevel = currentMoodLevel,
                                irritableMania = irritableMania,
                                menstrualPeriod = menstrualPeriodState,
                                comments = commentsText,
                                weight = parsedWeight
                            )
                        },
                        enabled = !isButtonLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(percent = 50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        if (isButtonLoading && isTabletOrLandscape) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                "Guardando...",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(Icons.Default.Check, contentDescription = "Guardar")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Guardar Registro del Día", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
    }

    if (showMedicationDialog) {
        MedicationManagerDialog(
            medications = uiState.medications,
            onDismiss = { showMedicationDialog = false },
            onSaveMedication = { med -> viewModel.saveMedication(med) },
            onDeleteMedication = { med -> viewModel.deleteMedication(med) }
        )
    }

    // Success Celebration Overlay (Marine life celebration animations)
    val savedAnimationList = remember {
        listOf(
            R.raw.sea_turtle,
            R.raw.meditating_turtle,
            R.raw.turtle_v2_pd_blue,
            R.raw.turtle,
            R.raw.dolphin_jumping,
            R.raw.crabbuty,
            R.raw.dancing_crab,
            R.raw.seal,
            R.raw.my_octopus_teacher,
            R.raw.my_theacher_octopus_2,
            R.raw.fishing_final,
            R.raw.jelly_spin,
            R.raw.jellyfish,
            R.raw.gato_con_pecera_get,
            R.raw.cat_tv_loading_animation,
            R.raw.marv_jump
        )
    }
    var lastAnimationRes by remember { mutableIntStateOf(-1) }
    var currentSuccessAnimationRes by remember { mutableIntStateOf(R.raw.sea_turtle) }

    LaunchedEffect(uiState.userMessage) {
        if (uiState.userMessage != null) {
            val available = savedAnimationList.filter { it != lastAnimationRes }
            val nextAnim = available.random()
            lastAnimationRes = nextAnim
            currentSuccessAnimationRes = nextAnim
        }
    }

    if (uiState.userMessage != null) {
        Dialog(
            onDismissRequest = { viewModel.clearUserMessage() },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable { viewModel.clearUserMessage() },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .padding(24.dp)
                ) {
                    val comp by rememberLottieComposition(LottieCompositionSpec.RawRes(currentSuccessAnimationRes))
                    val animState = animateLottieCompositionAsState(
                        composition = comp,
                        iterations = 1,
                        isPlaying = true
                    )

                    // Automatic dismissal upon completing the animation cycle
                    LaunchedEffect(animState.progress) {
                        if (animState.progress >= 0.99f) {
                            viewModel.clearUserMessage()
                        }
                    }

                    LottieAnimation(
                        composition = comp,
                        progress = { animState.progress },
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(300.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        shadowElevation = 6.dp
                    ) {
                        Text(
                            text = uiState.userMessage!!,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }

    // Full Calendar DatePicker Modal
    if (showDatePickerDialog) {
        val parsedLocalDate = try { java.time.LocalDate.parse(uiState.selectedDate) } catch (_: Exception) { java.time.LocalDate.now() }
        val initialMillis = parsedLocalDate
            .atStartOfDay(java.time.ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()

        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val tomorrowUtc = java.time.LocalDate.now().plusDays(1)
                        .atStartOfDay(java.time.ZoneOffset.UTC)
                        .toInstant()
                        .toEpochMilli()
                    return utcTimeMillis < tomorrowUtc
                }
            }
        )

        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = java.time.Instant.ofEpochMilli(millis)
                                .atZone(java.time.ZoneOffset.UTC)
                                .toLocalDate()
                            viewModel.selectDate(picked.toString())
                        }
                        showDatePickerDialog = false
                    }
                ) {
                    Text("Ir a fecha", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    val todayStr = java.time.LocalDate.now().toString()
                    if (uiState.selectedDate != todayStr) {
                        TextButton(
                            onClick = {
                                viewModel.selectDate(todayStr)
                                showDatePickerDialog = false
                            }
                        ) {
                            Text("Ir a Hoy")
                        }
                    }
                    TextButton(onClick = { showDatePickerDialog = false }) {
                        Text("Cancelar")
                    }
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Quick Fraction Selection and Custom Dosage Dialog
    if (customPillDialogMed != null) {
        val (med, currentTaken) = customPillDialogMed!!
        var inputAmount by remember(med.id, currentTaken) { mutableStateOf(PillFormatter.format(currentTaken)) }

        AlertDialog(
            onDismissRequest = { customPillDialogMed = null },
            title = {
                Text("Tomas de ${med.name}", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Meta diaria: ${PillFormatter.format(med.targetPillsPerDay)} pastilla(s)\nDosis prescrita: ${med.pillsPerDose?.let { PillFormatter.format(it) } ?: "1"} por toma",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text("Selección rápida:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("0", "1/4", "1/2", "3/4", "1", "1¼", "1½", "2").forEach { frac ->
                            FilterChip(
                                selected = inputAmount == frac || (frac == "1½" && (inputAmount == "1.5" || inputAmount == "1 1/2")),
                                onClick = { inputAmount = frac },
                                label = { Text(frac, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    val parsedInput = PillFormatter.parse(inputAmount)
                    val isInputInvalid = inputAmount.isNotBlank() && parsedInput == null

                    OutlinedTextField(
                        value = inputAmount,
                        onValueChange = { inputAmount = it },
                        label = { Text("Cantidad tomada") },
                        placeholder = { Text("Ej: 1/4, 1/2, 1, 1.5...") },
                        isError = isInputInvalid,
                        supportingText = if (isInputInvalid) {
                            { Text("Cantidad inválida (ej. 1/4, 1/2, 1, 1.5)", color = MaterialTheme.colorScheme.error) }
                        } else null,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                val parsed = PillFormatter.parse(inputAmount)
                Button(
                    enabled = parsed != null,
                    onClick = {
                        if (parsed != null) {
                            val bounded = kotlin.math.min(med.targetPillsPerDay, kotlin.math.max(0.0, parsed))
                            viewModel.logMedication(med.id, bounded)
                        }
                        customPillDialogMed = null
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { customPillDialogMed = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

private fun getMoodLevelInfo(level: MoodLevel): Triple<String, String, Color> {
    return when (level) {
        MoodLevel.MANIA_SEVERA -> Triple("Manía Severa", "Euforia extrema, nula necesidad de dormir, impulsividad alta.", Color(0xFF006064))
        MoodLevel.MANIA_MARCADA -> Triple("Manía Marcada", "Gran energía, verborrea, pensamientos acelerados.", Color(0xFF00838F))
        MoodLevel.MANIA_MODERADA -> Triple("Manía Moderada", "Optimismo excesivo, inquietud motora.", Color(0xFF0097A7))
        MoodLevel.MANIA_LEVE -> Triple("Manía Leve (Hipomanía)", "Ligero aumento de energía y creatividad.", Color(0xFF00ACC1))
        MoodLevel.ESTABLE -> Triple("Estable (Eutimia)", "Estado de ánimo equilibrado y funcional.", Color(0xFF29B6F6)) // Celeste/Cian luminoso
        MoodLevel.DEPRESION_LEVE -> Triple("Depresión Leve", "Leve apatía, menor motivación.", Color(0xFF0288D1)) // Azul medio suave
        MoodLevel.DEPRESION_MODERADA -> Triple("Depresión Moderada", "Tristeza persistente, fatiga constante.", Color(0xFF01579B)) // Azul profundo
        MoodLevel.DEPRESION_MARCADA -> Triple("Depresión Marcada", "Aislamiento, anhedonia intensa.", Color(0xFF0D47A1)) // Azul marino intenso
        MoodLevel.DEPRESION_SEVERA -> Triple("Depresión Severa", "Desesperanza total, dificultad para levantarse.", Color(0xFF1A237E)) // Azul abisal
    }
}
