package com.example.reb.ui.security

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityPlanScreen(
    viewModel: SecurityPlanViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val plan = uiState.securityPlan

    val warningSigns = if (!plan?.warningSigns.isNullOrEmpty()) plan!!.warningSigns else listOf("Sentirse desconectado o entumecido", "Patrones de sueño alterados por 2 días", "Aumento del ritmo cardíaco sin esfuerzo")
    val distractions = if (!plan?.distractions.isNullOrEmpty()) plan!!.distractions else listOf("Escuchar lista de reproducción relajante", "Ir a caminar 15 minutos", "Dibujar en el diario")
    val reasonsToLive = if (!plan?.reasonsToLive.isNullOrEmpty()) plan!!.reasonsToLive else listOf("Mi perro, Max", "Terminar mi carrera de arte", "Mis seres queridos")
    val safeEnvironment = if (!plan?.safeEnvironment.isNullOrEmpty()) plan!!.safeEnvironment else listOf(
        "Entregar medicamentos a un familiar para que los administre",
        "Retirar armas de fuego, cuchillos u objetos punzocortantes del hogar",
        "Alejar cuerdas, cinturones o sustancias tóxicas",
        "Moverse a un espacio común de la casa, no encerrarse en la habitación",
        "Mantenerse acompañado/a, llamar a alguien para no estar a solas",
        "Entregar las llaves del auto a otra persona"
    )

    var expandedWarningSigns by remember { mutableStateOf(true) }
    var expandedDistractions by remember { mutableStateOf(false) }
    var expandedReasons by remember { mutableStateOf(false) }
    var expandedEnvironment by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Seguridad",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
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
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Emergency Contacts (Quick Action Buttons)
            Text(
                text = "Contactos de Emergencia",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )

            // Button 1: Therapist / Psychologist (Tertiary Container)
            Button(
                onClick = {
                    val contact = uiState.emergencyContacts.find { it.role == "Psicólogo" || it.role.contains("psicolog", ignoreCase = true) }
                    val phone = contact?.phone?.takeIf { it.isNotBlank() } ?: "911"
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                ),
                shape = RoundedCornerShape(percent = 50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Psychology, contentDescription = "Psicólogo")
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Psicólogo / Terapeuta", style = MaterialTheme.typography.titleMedium)
                    }
                    Icon(Icons.Default.Call, contentDescription = "Llamar")
                }
            }

            // Button 2: Psychiatrist / Doctor (Secondary Container)
            Button(
                onClick = {
                    val contact = uiState.emergencyContacts.find { it.role == "Psiquiatra" || it.role.contains("psiquiatra", ignoreCase = true) }
                    val phone = contact?.phone?.takeIf { it.isNotBlank() } ?: "911"
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                shape = RoundedCornerShape(percent = 50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MedicalServices, contentDescription = "Psiquiatra")
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Psiquiatra / Médico", style = MaterialTheme.typography.titleMedium)
                    }
                    Icon(Icons.Default.Call, contentDescription = "Llamar")
                }
            }

            // Button 3: Emergency Crisis Services (Error Container)
            Button(
                onClick = {
                    val contact = uiState.emergencyContacts.find { it.role == "Emergencia" || it.role.contains("emergencia", ignoreCase = true) }
                    val phone = contact?.phone?.takeIf { it.isNotBlank() } ?: "911"
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                ),
                shape = RoundedCornerShape(percent = 50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Emergency, contentDescription = "Emergencia")
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Contacto de Emergencia", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Icon(Icons.Default.Call, contentDescription = "Llamar")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Expandable section cards
            AccordionSection(
                title = "Señales de Alerta",
                description = "Reconocer estas señales a tiempo puede ayudarte a actuar más rápido.",
                icon = Icons.Default.Warning,
                iconTint = MaterialTheme.colorScheme.primary,
                items = warningSigns,
                isExpanded = expandedWarningSigns,
                onToggle = { expandedWarningSigns = !expandedWarningSigns }
            )

            AccordionSection(
                title = "Distracciones y Estrategias",
                description = "Cosas que puedo hacer por mí mismo/a para distraerme.",
                icon = Icons.Default.SelfImprovement,
                iconTint = MaterialTheme.colorScheme.tertiary,
                items = distractions,
                isExpanded = expandedDistractions,
                onToggle = { expandedDistractions = !expandedDistractions }
            )

            AccordionSection(
                title = "Razones para Vivir",
                description = "Recordatorios de lo que más me importa.",
                icon = Icons.Default.Favorite,
                iconTint = MaterialTheme.colorScheme.secondary,
                items = reasonsToLive,
                isExpanded = expandedReasons,
                onToggle = { expandedReasons = !expandedReasons }
            )

            AccordionSection(
                title = "Hacer el Entorno Seguro",
                description = "Pasos para garantizar la seguridad en mi entorno.",
                icon = Icons.Default.Security,
                iconTint = MaterialTheme.colorScheme.primary,
                items = safeEnvironment,
                isExpanded = expandedEnvironment,
                onToggle = { expandedEnvironment = !expandedEnvironment }
            )
        }
    }
}

@Composable
fun AccordionSection(
    title: String,
    description: String,
    icon: ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    items: List<String>,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = title, tint = iconTint)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Expandir",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )

                    items.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(
                                    Icons.Default.Circle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
