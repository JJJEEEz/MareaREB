package com.example.reb.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import com.example.reb.data.local.entity.EmergencyContact
import com.example.reb.data.local.entity.SecurityPlan
import com.example.reb.data.local.entity.UserProfile
import com.example.reb.ui.security.SecurityPlanViewModel
import com.example.reb.util.UserPreferences
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profileViewModel: ProfileViewModel,
    securityViewModel: SecurityPlanViewModel,
    onOpenGuide: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val profileState by profileViewModel.uiState.collectAsState()
    val securityState by securityViewModel.uiState.collectAsState()
    val context = LocalContext.current
    val userPreferences = remember { UserPreferences(context) }
    var showWeightChart by remember { mutableStateOf(userPreferences.showWeightChart) }
    
    val profile = profileState.userProfile
    val securityPlan = securityState.securityPlan
    val emergencyContacts = securityState.emergencyContacts
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var patientName by remember { mutableStateOf("") }
    var patientPhone by remember { mutableStateOf("") }
    var pharmacyName by remember { mutableStateOf("") }

    var psiquiatraName by remember { mutableStateOf("") }
    var psiquiatraPhone by remember { mutableStateOf("") }
    var psicologoName by remember { mutableStateOf("") }
    var psicologoPhone by remember { mutableStateOf("") }
    var emergenciaName by remember { mutableStateOf("") }
    var emergenciaPhone by remember { mutableStateOf("") }

    var phoneError by remember { mutableStateOf(false) }

    val warningSigns = remember { mutableStateListOf<String>() }
    val distractions = remember { mutableStateListOf<String>() }
    val reasonsToLive = remember { mutableStateListOf<String>() }

    LaunchedEffect(profile) {
        patientName = profile?.patientName ?: ""
        patientPhone = profile?.patientPhone ?: ""
        pharmacyName = profile?.pharmacyName ?: ""
    }

    LaunchedEffect(securityPlan) {
        warningSigns.clear()
        securityPlan?.warningSigns?.forEach { if (it.isNotBlank()) warningSigns.add(it) }
        distractions.clear()
        securityPlan?.distractions?.forEach { if (it.isNotBlank()) distractions.add(it) }
        reasonsToLive.clear()
        securityPlan?.reasonsToLive?.forEach { if (it.isNotBlank()) reasonsToLive.add(it) }
    }

    LaunchedEffect(emergencyContacts) {
        val psi = emergencyContacts.firstOrNull { it.role == "Psiquiatra" }
        psiquiatraName = psi?.name ?: ""
        psiquiatraPhone = psi?.phone ?: ""

        val psiCo = emergencyContacts.firstOrNull { it.role == "Psicólogo" }
        psicologoName = psiCo?.name ?: ""
        psicologoPhone = psiCo?.phone ?: ""
        
        val eme = emergencyContacts.firstOrNull { it.role == "Emergencia" }
        emergenciaName = eme?.name ?: ""
        emergenciaPhone = eme?.phone ?: ""
    }

    val validatePhone: (String) -> Boolean = { it.isBlank() || (it.all { char -> char.isDigit() } && it.length >= 8) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Configuración", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (!validatePhone(psiquiatraPhone) || !validatePhone(psicologoPhone) || !validatePhone(emergenciaPhone)) {
                        phoneError = true
                        scope.launch { snackbarHostState.showSnackbar("Revisa los números de teléfono (solo dígitos, min 8)") }
                        return@ExtendedFloatingActionButton
                    }
                    phoneError = false

                    val existingContactsSnapshot = emergencyContacts.toList()
                    val updatedProfile = UserProfile(
                        id = 1,
                        patientName = patientName.trim(),
                        patientPhone = patientPhone.trim(),
                        doctorName = psiquiatraName.trim(),
                        therapistName = psicologoName.trim(),
                        pharmacyName = pharmacyName.trim()
                    )
                    profileViewModel.saveUserProfile(updatedProfile)

                    val updatedPlan = SecurityPlan(
                        id = 1,
                        warningSigns = warningSigns.map { it.trim() }.filter { it.isNotBlank() },
                        distractions = distractions.map { it.trim() }.filter { it.isNotBlank() },
                        reasonsToLive = reasonsToLive.map { it.trim() }.filter { it.isNotBlank() },
                        safeEnvironment = securityPlan?.safeEnvironment ?: emptyList()
                    )
                    securityViewModel.saveSecurityPlan(updatedPlan)

                    val saveOrDeleteContact = { name: String, phone: String, role: String ->
                        val existingContact = existingContactsSnapshot.firstOrNull { it.role == role }
                        val trimmedName = name.trim()
                        val trimmedPhone = phone.trim()
                        if (trimmedName.isNotBlank() || trimmedPhone.isNotBlank()) {
                            securityViewModel.saveEmergencyContact(EmergencyContact(
                                id = existingContact?.id ?: 0L,
                                name = trimmedName,
                                phone = trimmedPhone,
                                role = role
                            ))
                        } else if (existingContact != null) {
                            securityViewModel.deleteEmergencyContact(existingContact)
                        }
                    }
                    saveOrDeleteContact(psiquiatraName, psiquiatraPhone, "Psiquiatra")
                    saveOrDeleteContact(psicologoName, psicologoPhone, "Psicólogo")
                    saveOrDeleteContact(emergenciaName, emergenciaPhone, "Emergencia")

                    scope.launch { snackbarHostState.showSnackbar("¡Configuración guardada con éxito!") }
                },
                icon = { Icon(Icons.Default.Save, contentDescription = "Guardar") },
                text = { Text("Guardar cambios") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(percent = 50)
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text("Ajusta tu espacio seguro. Tómate tu tiempo para personalizar tu experiencia.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

            // Safety Plan Section
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Text("Seguridad", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }

                    Text("Contactos de Apoyo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    ContactInputRow("Psicólogo / Terapeuta", psicologoName, psicologoPhone, { psicologoName = it }, { psicologoPhone = it }, phoneError && !validatePhone(psicologoPhone))
                    ContactInputRow("Psiquiatra / Médico", psiquiatraName, psiquiatraPhone, { psiquiatraName = it }, { psiquiatraPhone = it }, phoneError && !validatePhone(psiquiatraPhone))
                    ContactInputRow("Contacto de Emergencia", emergenciaName, emergenciaPhone, { emergenciaName = it }, { emergenciaPhone = it }, phoneError && !validatePhone(emergenciaPhone))

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Tus Estrategias", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    
                    DynamicListInput("Señales de alerta personales", warningSigns)
                    DynamicListInput("Distracciones que te ayudan", distractions)
                    DynamicListInput("Mis Razones para vivir", reasonsToLive)
                }
            }

            // Personal Information Section
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Text("Información Personal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }

                    OutlinedTextField(value = patientName, onValueChange = { patientName = it }, label = { Text("Tu nombre") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp))
                    OutlinedTextField(value = patientPhone, onValueChange = { patientPhone = it }, label = { Text("Tu teléfono") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp))
                    OutlinedTextField(value = pharmacyName, onValueChange = { pharmacyName = it }, label = { Text("Farmacia habitual") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp))
                }
            }

            // Display & Wellness Preferences Section
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.MonitorWeight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Text("Preferencias de Visualización", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                            Text(
                                text = "Gráfica de peso en Panel de Control",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Desactivada por defecto para proteger tu salud emocional y autoestima. Si el seguimiento numérico de peso te resulta útil junto a tu médico, puedes encenderla.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showWeightChart,
                            onCheckedChange = { isChecked ->
                                showWeightChart = isChecked
                                userPreferences.showWeightChart = isChecked
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (isChecked) "Gráfica de peso habilitada en el Panel" else "Gráfica de peso oculta en el Panel"
                                    )
                                }
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(64.dp))
        }
    }
}

@Composable
fun ContactInputRow(label: String, name: String, phone: String, onNameChange: (String) -> Unit, onPhoneChange: (String) -> Unit, isError: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = name, onValueChange = onNameChange, label = { Text("Nombre") },
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp), singleLine = true
            )
            OutlinedTextField(
                value = phone, onValueChange = onPhoneChange, label = { Text("Teléfono") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                isError = isError,
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp), singleLine = true
            )
        }
    }
}

@Composable
fun DynamicListInput(title: String, itemsList: androidx.compose.runtime.snapshots.SnapshotStateList<String>) {
    var newItem by remember { mutableStateOf("") }
    
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        
        itemsList.forEachIndexed { index, item ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.FiberManualRecord, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedTextField(
                    value = item,
                    onValueChange = { itemsList[index] = it },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color.Transparent, focusedBorderColor = MaterialTheme.colorScheme.primary)
                )
                IconButton(onClick = { itemsList.removeAt(index) }) {
                    Icon(Icons.Default.Close, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        if (itemsList.size < 5) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newItem,
                    onValueChange = { newItem = it },
                    placeholder = { Text("Añadir nuevo (max 5)") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    trailingIcon = {
                        IconButton(onClick = {
                            if (newItem.isNotBlank()) {
                                itemsList.add(newItem)
                                newItem = ""
                            }
                        }) {
                            Icon(Icons.Default.Add, contentDescription = "Añadir")
                        }
                    }
                )
            }
        }
    }
}
