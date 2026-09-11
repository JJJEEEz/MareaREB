package com.example.reb.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.reb.MainActivity
import com.example.reb.data.local.AppDatabase

val NAVIGATE_TO_KEY = ActionParameters.Key<String>("NAVIGATE_TO")

class SOSWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = AppDatabase.getDatabase(context)
        val contacts = db.emergencyContactDao().getAllContactsOnce()
        val firstContact = contacts.firstOrNull()

        provideContent {
            val widgetSize = LocalSize.current
            val isExpanded = widgetSize.height >= 120.dp && widgetSize.width >= 120.dp

            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Color(0xFFFAF5FF)))
                    .cornerRadius(24.dp)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isExpanded) {
                    // Expanded view (2x2 or larger): Emotional support badge + safety plan direct action
                    Column(
                        modifier = GlanceModifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PLAN DE SEGURIDAD",
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = ColorProvider(Color(0xFF6D28D9)),
                                textAlign = TextAlign.Center
                            )
                        )

                        Spacer(modifier = GlanceModifier.height(6.dp))

                        // Central support badge button
                        SupportBadgeButton()

                        Spacer(modifier = GlanceModifier.height(8.dp))

                        // Direct access button to Safety Plan and emergency contacts
                        Box(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .clickable(
                                    actionStartActivity<MainActivity>(
                                        actionParametersOf(NAVIGATE_TO_KEY to "SECURITY_PLAN")
                                    )
                                )
                                .background(ColorProvider(Color(0xFF7C3AED)))
                                .cornerRadius(12.dp)
                                .padding(vertical = 6.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (firstContact != null) "Contactar: ${firstContact.name.ifBlank { firstContact.role }}" else "Abrir Plan de Seguridad",
                                style = TextStyle(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ColorProvider(Color.White),
                                    textAlign = TextAlign.Center
                                )
                            )
                        }
                    }
                } else {
                    // Compact view (1x1): Emotional support badge
                    Column(
                        modifier = GlanceModifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "APOYO",
                            style = TextStyle(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = ColorProvider(Color(0xFF6D28D9)),
                                textAlign = TextAlign.Center
                            )
                        )

                        Spacer(modifier = GlanceModifier.height(3.dp))

                        SupportBadgeButton()
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun SupportBadgeButton() {
    // Empathetic and accessible emotional support badge button
    Box(
        modifier = GlanceModifier
            .size(56.dp)
            .clickable(
                actionStartActivity<MainActivity>(
                    actionParametersOf(NAVIGATE_TO_KEY to "SECURITY_PLAN")
                )
            )
            .background(ColorProvider(Color(0xFF8B5CF6)))
            .cornerRadius(28.dp)
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = GlanceModifier
                .size(46.dp)
                .background(ColorProvider(Color.White))
                .cornerRadius(23.dp)
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = GlanceModifier
                    .size(34.dp)
                    .background(ColorProvider(Color(0xFF7C3AED)))
                    .cornerRadius(17.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SOS",
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColorProvider(Color.White),
                        textAlign = TextAlign.Center
                    )
                )
            }
        }
    }
}

class SOSWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SOSWidget()
}
