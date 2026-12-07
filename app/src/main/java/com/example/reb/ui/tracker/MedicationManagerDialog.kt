package com.example.reb.ui.tracker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.reb.data.local.entity.Medication
import com.example.reb.util.PillFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicationManagerDialog(
    medications: List<Medication>,
    onDismiss: () -> Unit,
    onSaveMedication: (Medication) -> Unit,
    onDeleteMedication: (Medication) -> Unit
) {
    var editingMedication by remember { mutableStateOf<Medication?>(null) }
    var medicationToDelete by remember { mutableStateOf<Medication?>(null) }
    
    // Form States
    var name by remember { mutableStateOf("") }
    var doseAmount by remember { mutableStateOf("") }
    var doseUnit by remember { mutableStateOf("mg") }
    var customUnit by remember { mutableStateOf("") }
    var unitExpanded by remember { mutableStateOf(false) }
    var frequencyHours by remember { mutableStateOf("") }
    var pillsPerDose by remember { mutableStateOf("1") }
    var durationDays by remember { mutableStateOf("") }

    // Populate form if editing existing item
    LaunchedEffect(editingMedication) {
        if (editingMedication != null) {
            name = editingMedication!!.name
            val rawDose = editingMedication!!.dailyDose.trim()
            val match = Regex("""^([\d.,]+)\s*(.*)$""").find(rawDose)
            val standardUnits = listOf("mg", "mcg", "ml", "gotas", "g", "UI", "comprimido(s)")
            if (match != null) {
                doseAmount = match.groupValues[1]
                val u = match.groupValues[2].trim()
                val found = standardUnits.find { it.equals(u, ignoreCase = true) }
                if (found != null) {
                    doseUnit = found
                    customUnit = ""
                } else if (u.isNotEmpty()) {
                    doseUnit = "Otro"
                    customUnit = u
                } else {
                    doseUnit = "mg"
                    customUnit = ""
                }
            } else {
                doseAmount = rawDose
                doseUnit = "mg"
                customUnit = ""
            }

            frequencyHours = editingMedication!!.frequencyHours?.toString() ?: ""
            pillsPerDose = editingMedication!!.pillsPerDose?.let { PillFormatter.format(it) } ?: "1"
            
            val eDate = editingMedication!!.endDate
            if (eDate != null) {
                val days = ((eDate - editingMedication!!.startDate) / (24L * 60 * 60 * 1000)).toInt()
                durationDays = days.toString()
            } else {
                durationDays = ""
            }
        } else {
            name = ""
            doseAmount = ""
            doseUnit = "mg"
            customUnit = ""
            frequencyHours = ""
            pillsPerDose = "1"
            durationDays = ""
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { 
                        Text(
                            "Gestión de Medicamentos", 
                            style = MaterialTheme.typography.headlineMedium, 
                            color = MaterialTheme.colorScheme.primary, 
                            fontWeight = FontWeight.Bold 
                        ) 
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                item {
                    Text(
                        text = "Registra y administra tus tratamientos con tranquilidad.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                item {
                    // Form Card Container
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        shape = RoundedCornerShape(24.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(if (editingMedication != null) Icons.Default.Edit else Icons.Default.AddCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    if (editingMedication != null) "Editar Medicamento" else "Añadir Nuevo Medicamento",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }

                            OutlinedTextField(
                                value = name, onValueChange = { name = it },
                                label = { Text("Nombre del Medicamento") },
                                placeholder = { Text("Ej. Sertralina, Clonazepam...") },
                                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)
                            )
                            
                            // Dose input with unit dropdown selector (mg, mcg, ml, etc.)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = doseAmount,
                                    onValueChange = { doseAmount = it },
                                    label = { Text("Dosis") },
                                    placeholder = { Text("Ej. 50, 0.5") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1.1f),
                                    shape = RoundedCornerShape(16.dp)
                                )

                                ExposedDropdownMenuBox(
                                    expanded = unitExpanded,
                                    onExpandedChange = { unitExpanded = !unitExpanded },
                                    modifier = Modifier.weight(0.9f)
                                ) {
                                    OutlinedTextField(
                                        value = doseUnit,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Unidad") },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
                                        modifier = Modifier.menuAnchor(),
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    ExposedDropdownMenu(
                                        expanded = unitExpanded,
                                        onDismissRequest = { unitExpanded = false }
                                    ) {
                                        val standardUnits = listOf("mg", "mcg", "ml", "gotas", "g", "UI", "comprimido(s)", "Otro")
                                        standardUnits.forEach { u ->
                                            DropdownMenuItem(
                                                text = { Text(u) },
                                                onClick = {
                                                    doseUnit = u
                                                    unitExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            if (doseUnit == "Otro") {
                                OutlinedTextField(
                                    value = customUnit,
                                    onValueChange = { customUnit = it },
                                    label = { Text("Especifica la unidad personalizada") },
                                    placeholder = { Text("Ej. parches, cucharaditas...") },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp)
                                )
                            }

                            val parsedPillDose = PillFormatter.parse(pillsPerDose)
                            val isPillInvalid = pillsPerDose.isNotBlank() && (parsedPillDose == null || parsedPillDose <= 0.0 || parsedPillDose > 20.0)

                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedTextField(
                                    value = frequencyHours, onValueChange = { frequencyHours = it },
                                    label = { Text("Cada cuántas horas") },
                                    placeholder = { Text("Ej. 8, 12, 24...") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)
                                )
                                OutlinedTextField(
                                    value = pillsPerDose, onValueChange = { pillsPerDose = it },
                                    label = { Text("Pastillas por toma") },
                                    placeholder = { Text("Ej. 1/4, 1/2, 1, 1.5...") },
                                    isError = isPillInvalid,
                                    supportingText = if (isPillInvalid) {
                                        { Text("Fracción inválida (ej. 1/4, 1/2, 1, 1.5)", color = MaterialTheme.colorScheme.error) }
                                    } else null,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                    modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp)
                                )
                            }

                            // Quick selection chips for standard fraction dosages
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Dosis común:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    listOf("1/4", "1/2", "3/4", "1", "1½", "2").forEach { fraction ->
                                        FilterChip(
                                            selected = pillsPerDose == fraction || (fraction == "1½" && (pillsPerDose == "1.5" || pillsPerDose == "1 1/2")),
                                            onClick = { pillsPerDose = fraction },
                                            label = { Text(fraction, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = durationDays, onValueChange = { durationDays = it },
                                label = { Text("Duración en días (Opcional)") },
                                placeholder = { Text("Ej. 30") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)
                            )

                            val finalUnit = if (doseUnit == "Otro") customUnit.trim() else doseUnit
                            val isFormValid = name.isNotBlank() && doseAmount.isNotBlank() && parsedPillDose != null && parsedPillDose > 0.0 && parsedPillDose <= 20.0

                            Button(
                                enabled = isFormValid,
                                onClick = {
                                    if (!isFormValid) return@Button
                                    val fHours = frequencyHours.toIntOrNull() ?: 24
                                    val pDose = parsedPillDose!!
                                    val calculatedTarget = if (fHours > 0) kotlin.math.round(((24.0 / fHours) * pDose) * 100.0) / 100.0 else pDose
                                    val finalDailyDose = if (finalUnit.isNotBlank()) "$doseAmount $finalUnit".trim() else doseAmount.trim()

                                    val sDate = editingMedication?.startDate ?: System.currentTimeMillis()
                                    val days = durationDays.toIntOrNull()
                                    val eDate = if (days != null && days > 0) sDate + (days * 24L * 60 * 60 * 1000) else null

                                    val newMed = editingMedication?.copy(
                                        name = name.trim(),
                                        dailyDose = finalDailyDose,
                                        frequencyHours = frequencyHours.toIntOrNull(),
                                        pillsPerDose = pDose,
                                        startDate = sDate,
                                        endDate = eDate,
                                        targetPillsPerDay = calculatedTarget
                                    ) ?: Medication(
                                        name = name.trim(),
                                        dailyDose = finalDailyDose,
                                        frequencyHours = frequencyHours.toIntOrNull(),
                                        pillsPerDose = pDose,
                                        startDate = sDate,
                                        endDate = eDate,
                                        targetPillsPerDay = calculatedTarget
                                    )
                                    
                                    onSaveMedication(newMed)
                                    editingMedication = null // clear form
                                    name = ""
                                    doseAmount = ""
                                    doseUnit = "mg"
                                    customUnit = ""
                                    frequencyHours = ""
                                    pillsPerDose = "1"
                                    durationDays = ""
                                },
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Text("Guardar Medicamento", style = MaterialTheme.typography.titleMedium)
                            }
                            
                            if (editingMedication != null) {
                                TextButton(
                                    onClick = { editingMedication = null },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Cancelar Edición", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.ListAlt, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text(
                            "Mis Medicamentos Actuales",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                if (medications.isEmpty()) {
                    item {
                        Text(
                            "Aún no tienes medicamentos registrados.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    }
                } else {
                    items(medications, key = { it.id }) { med ->
                        MedicationItemCard(
                            medication = med,
                            onEdit = { editingMedication = med },
                            onDelete = { medicationToDelete = med },
                            onToggleSuspend = { 
                                onSaveMedication(med.copy(isSuspended = !med.isSuspended))
                            }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(40.dp))
                }
            }
        }

        medicationToDelete?.let { med ->
            AlertDialog(
                onDismissRequest = { medicationToDelete = null },
                title = { Text("¿Eliminar medicamento?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Al eliminar \"${med.name}\" también se borrará su historial de tomas de forma permanente. Si solo dejaste de tomarlo, puedes usar el botón de pausa."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (editingMedication?.id == med.id) {
                                editingMedication = null
                            }
                            onDeleteMedication(med)
                            medicationToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text("Eliminar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { medicationToDelete = null }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

@Composable
fun MedicationItemCard(
    medication: Medication,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleSuspend: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(percent = 50)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Medication,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = medication.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (medication.isSuspended) Color.Gray else MaterialTheme.colorScheme.onBackground
                        )
                        var details = "${medication.dailyDose}"
                        if (medication.frequencyHours != null) details += " • Cada ${medication.frequencyHours}h"
                        if (medication.pillsPerDose != null) {
                            val pDoseStr = PillFormatter.format(medication.pillsPerDose)
                            val pillWord = if (medication.pillsPerDose == 1.0) "pastilla" else "pastillas"
                            details += " • $pDoseStr $pillWord"
                        }
                        details += " (Meta: ${PillFormatter.format(medication.targetPillsPerDay)} past/día)"
                        
                        val eDate = medication.endDate
                        if (eDate != null) {
                            val now = System.currentTimeMillis()
                            if (now > eDate) {
                                details += "\n¡Tratamiento finalizado!"
                            } else {
                                val remainingDays = ((eDate - now) / (24L * 60 * 60 * 1000)).toInt()
                                details += "\nQuedan $remainingDays días"
                            }
                        }

                        Text(
                            text = details,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(50)).size(40.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(50)).size(40.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onToggleSuspend,
                    modifier = Modifier.background(if (medication.isSuspended) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(50)).size(40.dp)
                ) {
                    Icon(
                        if (medication.isSuspended) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = "Pausar/Reanudar",
                        tint = if (medication.isSuspended) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
