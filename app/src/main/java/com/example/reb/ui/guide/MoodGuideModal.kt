package com.example.reb.ui.guide

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoodGuideModal(
    onDismissRequest: () -> Unit
) {
    var selectedCategory by remember { mutableIntStateOf(0) }
    val categories = listOf("Estados de Ánimo", "Síntomas y Tipos", "Guía de Registro", "Plan de Seguridad")

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 28.dp, bottom = 16.dp, start = 12.dp, end = 12.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header with close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.MenuBook,
                                    contentDescription = "Guía Clínica",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Guía Clínica del Ánimo",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Basado en el Registro SOCHITAB / SAVAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismissRequest,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable tab row selector
                ScrollableTabRow(
                    selectedTabIndex = selectedCategory,
                    edgePadding = 0.dp,
                    containerColor = Color.Transparent,
                    divider = {},
                    modifier = Modifier.fillMaxWidth()
                ) {
                    categories.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedCategory == index,
                            onClick = { selectedCategory = index },
                            text = {
                                Text(
                                    text = title,
                                    fontWeight = if (selectedCategory == index) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                            }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                // Dynamic tab content based on selected category
                Box(modifier = Modifier.weight(1f)) {
                    when (selectedCategory) {
                        0 -> MoodDefinitionsContent()
                        1 -> SymptomsAndTypesContent()
                        2 -> DailyRecordGuideContent()
                        3 -> SecurityPlanAndProdromesContent()
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodDefinitionsContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Escala de Severidad e Incapacidad Funcional",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Indica cómo tu estado anímico afecta la capacidad de realizar tus roles cotidianos (hogar, trabajo, estudio).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Mania Section
        SectionHeader(title = "Fases de Manía / Hipomanía", color = Color(0xFF00838F), icon = Icons.Default.TrendingUp)
        MoodItemCard(
            level = "Manía Severa",
            color = Color(0xFF006064),
            description = "Euforia o irritabilidad extrema, sentimientos de grandiosidad o de capacidades inusuales. Familiares o médicos sugieren hospitalización."
        )
        MoodItemCard(
            level = "Manía Marcada",
            color = Color(0xFF00838F),
            description = "Euforia, irritabilidad, hiperactividad, aumento de proyectos, gastos inadecuados, disminución marcada de la necesidad de sueño (3 a 4 horas). Familiares sugieren consultar."
        )
        MoodItemCard(
            level = "Manía Moderada",
            color = Color(0xFF0097A7),
            description = "Aumento de actividad física y de energía, aceleración mental, verborrea, irritabilidad, conductas inadecuadas, necesidad de sueño reducida (4 a 5 horas), comentarios de familiares y amigos."
        )
        MoodItemCard(
            level = "Manía Leve (Hipomanía)",
            color = Color(0xFF00ACC1),
            description = "Aumento de la energía y bienestar, disminución de la necesidad de sueño, mayor sociabilidad y verborrea, sentimientos de alta productividad o ligera irritabilidad."
        )

        // Stable Section
        SectionHeader(title = "Estado Equilibrado", color = Color(0xFF29B6F6), icon = Icons.Default.CheckCircle)
        MoodItemCard(
            level = "Ánimo Estable (Eutimia)",
            color = Color(0xFF0288D1),
            description = "Estado de ánimo equilibrado, regulado y funcional sin impedimentos clínicos."
        )

        // Depression Section
        SectionHeader(title = "Fases de Depresión", color = Color(0xFF0D47A1), icon = Icons.Default.TrendingDown)
        MoodItemCard(
            level = "Depresión Leve",
            color = Color(0xFF0288D1),
            description = "Disminución del ánimo y la motivación, alteraciones leves del sueño, aunque logra mantener sus actividades habituales."
        )
        MoodItemCard(
            level = "Depresión Moderada",
            color = Color(0xFF01579B),
            description = "Ánimo decaído, dificultad para realizar tareas cotidianas, pérdida de interés en aficiones, disminución notoria de energía y motivación, alteraciones del sueño."
        )
        MoodItemCard(
            level = "Depresión Marcada",
            color = Color(0xFF0D47A1),
            description = "Ánimo muy decaído, dificultad significativa para realizar actividades de la vida diaria (aunque las realice con gran esfuerzo), incapacidad de sentir placer (anhedonia), pensamientos de muerte sin plan activo."
        )
        MoodItemCard(
            level = "Depresión Severa",
            color = Color(0xFF1A237E),
            description = "Desánimo extremo, incapacidad de levantarse o realizar cuidados básicos (higiene, alimentación), aislamiento total, ideas recurrentes de muerte o suicidio."
        )
        
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun SymptomsAndTypesContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Usted no está solo",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "El 15% de las personas mayores de 15 años sufre alguna forma de enfermedad del ánimo. Con tratamiento adecuado (medicación + psicoterapia + higiene del sueño y ejercicio), es posible llevar una vida estable y productiva.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Comparative symptoms card
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Depresión",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0D47A1)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    BulletPoint("Tristeza y vacío")
                    BulletPoint("Pérdida de energía")
                    BulletPoint("Anhedonia (sin placer)")
                    BulletPoint("Dificultad de concentración")
                    BulletPoint("Cambio de peso/apetito")
                    BulletPoint("Insomnio o hipersomnio")
                    BulletPoint("Culpa o desvalorización")
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Manía / Hipomanía",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF00838F)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    BulletPoint("Ánimo exaltado o irritable")
                    BulletPoint("Grandiosidad")
                    BulletPoint("Poco sueño (3-5 hrs)")
                    BulletPoint("Presión para hablar")
                    BulletPoint("Pensamientos acelerados")
                    BulletPoint("Fácil distracción")
                    BulletPoint("Conductas impulsivas/gastos")
                }
            }
        }

        // Classification of mood disorders
        Text(
            text = "Clasificación de Trastornos del Ánimo",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        InfoCard(
            title = "Depresión Mayor Recurrente (Unipolar)",
            description = "Períodos prolongados de síntomas depresivos que se repiten a lo largo de la vida sin presencia de fases maníacas."
        )
        InfoCard(
            title = "Trastorno Bipolar",
            description = "Síntomas maníacos o hipomaníacos seguidos de cambios hacia la depresión o viceversa."
        )
        InfoCard(
            title = "Episodios Mixtos",
            description = "Presencia simultánea de síntomas de manía y depresión en el mismo día o período (por ejemplo, gran aceleración mental con tristeza profunda e irritabilidad)."
        )
        InfoCard(
            title = "Ciclos Rápidos",
            description = "Presentación de cuatro o más episodios de depresión, manía o hipomanía en el transcurso de un año."
        )
        
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun DailyRecordGuideContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Instrucciones para el Monitoreo Diario",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Se recomienda realizar el registro cada noche antes de la medicación nocturna, evaluando el impacto global del día.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        StepGuideCard(
            step = "1",
            title = "Medicamentos",
            description = "Registra los fármacos recetados por tu médico y la cantidad exacta de tomas o cápsulas consumidas cada día."
        )
        StepGuideCard(
            step = "2",
            title = "Horas de Sueño",
            description = "Estima con precisión las horas totales dormidas la noche anterior. La reducción abrupta del sueño puede ser señal temprana de manía."
        )
        StepGuideCard(
            step = "3",
            title = "Nivel de Ánimo y Severidad",
            description = "Selecciona el punto de la escala que mejor represente tu grado de funcionalidad o impedimento durante el día."
        )
        StepGuideCard(
            step = "4",
            title = "Cambios Bruscos de Ánimo (Fluctuaciones)",
            description = "Anota la cantidad de giros bruscos, claros y grandes ocurridos en el mismo día (no variaciones leves cotidianas)."
        )
        StepGuideCard(
            step = "5",
            title = "Manía Irritable",
            description = "Si estuviste acelerado/a pero con sensación hostil, desagradable o impaciente, activa la casilla de Manía Irritable."
        )
        StepGuideCard(
            step = "6",
            title = "Período Menstrual",
            description = "Marca los días del ciclo menstrual para que tu médico analice posibles patrones hormonales vinculados al estado anímico."
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun SecurityPlanAndProdromesContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Pródromos (Señales Tempranas de Recaída)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Pródromos Manía",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF00838F)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    BulletPoint("Menor necesidad de dormir")
                    BulletPoint("Muchos proyectos a la vez")
                    BulletPoint("Gastos impulsivos")
                    BulletPoint("Hablar más rápido")
                    BulletPoint("Inquietud o euforia")
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Pródromos Depresión",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0D47A1)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    BulletPoint("Ganas de aislarse")
                    BulletPoint("Cansancio sin motivo")
                    BulletPoint("Pérdida de entusiasmo")
                    BulletPoint("Despertar precoz")
                    BulletPoint("Dificultad de tomar decisiones")
                }
            }
        }

        Text(
            text = "Plan de Seguridad ante Crisis (6 Pasos)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        SecurityStepCard(num = "1", title = "Señales de Alerta", desc = "Identificar imágenes, pensamientos o conductas que anuncian crisis.")
        SecurityStepCard(num = "2", title = "Estrategias Propias", desc = "Acciones autónomas de alivio y distracción (caminar, música, respiración).")
        SecurityStepCard(num = "3", title = "Razones para Vivir", desc = "Recordar seres queridos, metas, proyectos de vida o mascotas.")
        SecurityStepCard(num = "4", title = "Red de Confianza", desc = "Contactar a familiares, amistades o grupos de ayuda mutua.")
        SecurityStepCard(num = "5", title = "Ayuda Profesional", desc = "Llamar a tu psiquiatra, psicólogo, centro de urgencias o líneas de crisis.")
        SecurityStepCard(num = "6", title = "Entorno Seguro", desc = "Alejar objetos de riesgo, delegar medicación y evitar estar a solas.")

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun SectionHeader(title: String, color: Color, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun MoodItemCard(level: String, color: Color, description: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(color, CircleShape)
                    .padding(top = 4.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = level,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
private fun BulletPoint(text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Text("•", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun InfoCard(title: String, description: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StepGuideCard(step: String, title: String, description: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = step,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SecurityStepCard(num: String, title: String, desc: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = num,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
