package com.example.reb.service

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.reb.data.local.entity.DailyRecord
import com.example.reb.data.local.entity.Medication
import com.example.reb.data.local.entity.MedicationLog
import com.example.reb.data.local.entity.MoodLevel
import com.example.reb.data.local.entity.UserProfile
import java.io.File
import java.io.FileOutputStream
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.example.reb.util.PillFormatter

class PdfExportService(private val context: Context) {

    fun generateAndSavePdf(
        profile: UserProfile?,
        records: List<DailyRecord>,
        medications: List<Medication>,
        medicationLogs: List<MedicationLog>,
        yearMonth: YearMonth = YearMonth.now()
    ): Pair<File, Uri>? {
        val pdfDocument = PdfDocument()
        val monthYearFormatted = yearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es-ES"))).replaceFirstChar { it.uppercase() }

        // Page 1: Monthly Clinical Grid (A4 Landscape - 1191 x 842 pt)
        val pageInfo1 = PdfDocument.PageInfo.Builder(1191, 842, 1).create()
        val page1 = pdfDocument.startPage(pageInfo1)
        drawCalendarPage(page1.canvas, profile, records, medications, medicationLogs, yearMonth, monthYearFormatted)
        pdfDocument.finishPage(page1)

        // Page 2+: Clinical Notes and Profile Configuration Annex
        val targetPrefix = String.format(Locale.US, "%04d-%02d", yearMonth.year, yearMonth.monthValue)
        val commentsRecords = records.filter { it.date.startsWith(targetPrefix) && !it.additionalComments.isNullOrBlank() }
        if (commentsRecords.isNotEmpty() || profile != null) {
            addCommentsPages(pdfDocument, 2, profile, commentsRecords, monthYearFormatted, showEmptyState = true)
        }

        val safeMonthYear = monthYearFormatted.replace(" ", "_")
        val fileName = "Registro_Clinico_$safeMonthYear.pdf"
        return savePdfDocument(pdfDocument, fileName)
    }

    fun generateHistoricalPdf(
        profile: UserProfile?,
        records: List<DailyRecord>,
        medications: List<Medication>,
        medicationLogs: List<MedicationLog>
    ): Pair<File, Uri>? {
        val pdfDocument = PdfDocument()

        // Filter all unique months containing at least one recorded entry
        val distinctMonths = records.mapNotNull { record ->
            try {
                val parts = record.date.split("-")
                if (parts.size >= 2) YearMonth.of(parts[0].toInt(), parts[1].toInt()) else null
            } catch (_: Exception) {
                null
            }
        }.distinct().sorted()

        val monthsToExport = if (distinctMonths.isNotEmpty()) distinctMonths else listOf(YearMonth.now())

        var pageIndex = 1
        for (ym in monthsToExport) {
            val monthYearFormatted = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("es-ES"))).replaceFirstChar { it.uppercase() }

            // Monthly Clinical Grid Page (A4 Landscape - 1191 x 842 pt)
            val pageInfo1 = PdfDocument.PageInfo.Builder(1191, 842, pageIndex++).create()
            val page1 = pdfDocument.startPage(pageInfo1)
            drawCalendarPage(page1.canvas, profile, records, medications, medicationLogs, ym, monthYearFormatted)
            pdfDocument.finishPage(page1)

            // Monthly Clinical Comments Page(s) (if any comments exist)
            val targetPrefix = String.format(Locale.US, "%04d-%02d", ym.year, ym.monthValue)
            val commentsRecords = records.filter { it.date.startsWith(targetPrefix) && !it.additionalComments.isNullOrBlank() }
            if (commentsRecords.isNotEmpty()) {
                pageIndex = addCommentsPages(pdfDocument, pageIndex, profile, commentsRecords, monthYearFormatted, showEmptyState = false)
            }
        }

        val fileName = "Registro_Clinico_Historico_Completo.pdf"
        return savePdfDocument(pdfDocument, fileName)
    }

    private fun savePdfDocument(pdfDocument: PdfDocument, fileName: String): Pair<File, Uri>? {
        val baseDir = context.getExternalFilesDir(null) ?: context.filesDir
        val appFile = File(baseDir, fileName)
        return try {
            FileOutputStream(appFile).use { out ->
                pdfDocument.writeTo(out)
            }
            copyToPublicDownloads(appFile, fileName)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                appFile
            )
            Pair(appFile, uri)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            try {
                pdfDocument.close()
            } catch (_: Exception) {}
        }
    }

    private fun copyToPublicDownloads(sourceFile: File, fileName: String) {
        try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
            try {
                resolver.openOutputStream(itemUri)?.use { out ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(out)
                    }
                }
                val doneValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(itemUri, doneValues, null, null)
            } catch (e: Exception) {
                resolver.delete(itemUri, null, null)
                throw e
            }
        } catch (_: Exception) {
            // Best-effort copy to public Downloads; FileProvider URI from app-private storage still succeeds.
        }
    }

    fun openPdf(uri: Uri) {
        try {
            val openIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(openIntent, "Abrir Reporte PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback: share if no direct PDF viewer is available
            sharePdf(uri)
        }
    }

    fun sharePdf(uri: Uri) {
        try {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Compartir Reporte de Ánimo PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun drawCalendarPage(
        canvas: Canvas,
        profile: UserProfile?,
        records: List<DailyRecord>,
        medications: List<Medication>,
        medicationLogs: List<MedicationLog>,
        yearMonth: YearMonth,
        monthYearTitle: String
    ) {
        val paint = Paint().apply { isAntiAlias = true }

        val primaryBrandColor = Color.parseColor("#00695C")
        val tealHeaderColor = Color.parseColor("#00838F")
        val coralHeaderColor = Color.parseColor("#C62828")
        val stableGrayColor = Color.parseColor("#455A64")
        val gridLineColor = Color.parseColor("#78909C")
        val lightGridLineColor = Color.parseColor("#CFD8DC")
        val pinkAltColor = Color.parseColor("#FCE4EC")
        val disabledDayBg = Color.parseColor("#ECEFF1")
        val cardBg = Color.parseColor("#F5F7F8")

        val daysInMonth = yearMonth.lengthOfMonth()
        val targetPrefix = String.format(Locale.US, "%04d-%02d", yearMonth.year, yearMonth.monthValue)

        // Group and resolve records by date prioritizing profile user and non-empty valid entries
        val recordsByDate = records.groupBy { it.date }.mapValues { (_, dayRecords) ->
            val profileUserRecord = if (profile != null) dayRecords.firstOrNull { it.userId == profile.userId } else null
            profileUserRecord ?: dayRecords.maxByOrNull { (if ((it.weight ?: 0f) > 0f) 100000 else 0) + it.updatedAt } ?: dayRecords.first()
        }

        // 1. Modern Header with Title and Month
        paint.color = primaryBrandColor
        canvas.drawRoundRect(RectF(30f, 14f, 1161f, 50f), 8f, 8f, paint)

        paint.color = Color.WHITE
        paint.textSize = 15f
        paint.isFakeBoldText = true
        canvas.drawText("REB • REGISTRO CLÍNICO DE ESTADO DE ÁNIMO Y SEGUIMIENTO MENSUAL", 45f, 37f, paint)

        paint.textSize = 12f
        paint.isFakeBoldText = false
        val monthStr = monthYearTitle.uppercase(Locale.getDefault())
        val monthWidth = paint.measureText(monthStr)
        canvas.drawText(monthStr, 1145f - monthWidth, 37f, paint)

        // 2. Patient and Clinical Contact Card (compact display omitting blank values)
        val elementsL1 = mutableListOf<String>()
        val elementsL2 = mutableListOf<String>()

        profile?.patientName?.trim()?.takeIf { it.isNotEmpty() }?.let { elementsL1.add("Paciente: $it") }
        profile?.patientPhone?.trim()?.takeIf { it.isNotEmpty() }?.let { elementsL1.add("Tel: $it") }
        profile?.doctorName?.trim()?.takeIf { it.isNotEmpty() }?.let { elementsL1.add("Psiquiatra / Médico: $it") }

        profile?.therapistName?.trim()?.takeIf { it.isNotEmpty() }?.let { elementsL2.add("Psicólogo / Terapeuta: $it") }
        profile?.pharmacyName?.trim()?.takeIf { it.isNotEmpty() }?.let { elementsL2.add("Farmacia: $it") }

        val infoLine1 = elementsL1.joinToString("   |   ")
        val infoLine2 = elementsL2.joinToString("   |   ")

        if (infoLine1.isNotEmpty() || infoLine2.isNotEmpty()) {
            paint.color = cardBg
            canvas.drawRoundRect(RectF(30f, 54f, 1161f, 88f), 6f, 6f, paint)

            paint.color = Color.parseColor("#263238")
            paint.textSize = 9.5f
            paint.isFakeBoldText = false

            if (infoLine1.isNotEmpty() && infoLine2.isNotEmpty()) {
                canvas.drawText(infoLine1, 42f, 68f, paint)
                canvas.drawText(infoLine2, 42f, 82f, paint)
            } else {
                val singleLine = if (infoLine1.isNotEmpty()) infoLine1 else infoLine2
                canvas.drawText(singleLine, 42f, 75f, paint)
            }
        }

        // 3. Table Layout Geometry Coordinates (scales rowHeight dynamically for many medications)
        val medList = medications.ifEmpty {
            listOf(Medication(name = "Medicamento Habitual", dailyDose = "1 dosis", targetPillsPerDay = 1.0))
        }
        val startX = 30f
        val startY = 94f
        val labelWidth = 260f
        val dayWidth = 28f
        val totalRows = 18 + medList.size
        val rowHeight = minOf(22f, 712f / totalRows)
        val textBaselineOffset = rowHeight * 0.68f
        val totalTableWidth = labelWidth + (31 * dayWidth)
        val endX = startX + totalTableWidth

        val rowYPositions = mutableListOf<Float>()
        rowYPositions.add(startY)

        // Day of month header row (1..31)
        paint.color = tealHeaderColor
        canvas.drawRect(RectF(startX, startY, startX + labelWidth, startY + rowHeight), paint)
        paint.color = Color.WHITE
        paint.textSize = if (rowHeight < 18f) 8.5f else 10f
        paint.isFakeBoldText = true
        canvas.drawText("PARÁMETRO / DÍAS DEL MES", startX + 8f, startY + textBaselineOffset, paint)

        for (day in 1..31) {
            val cellLeft = startX + labelWidth + (day - 1) * dayWidth
            val isOutOfMonth = day > daysInMonth
            paint.color = if (isOutOfMonth) Color.parseColor("#006064") else tealHeaderColor
            canvas.drawRect(RectF(cellLeft, startY, cellLeft + dayWidth, startY + rowHeight), paint)
            paint.color = if (isOutOfMonth) Color.LTGRAY else Color.WHITE
            canvas.drawText(day.toString(), cellLeft + (if (day < 10) 9f else 5f), startY + textBaselineOffset, paint)
        }

        var currentY = startY + rowHeight
        rowYPositions.add(currentY)

        // SECTION A: MEDICATIONS (with prescribed daily dosage)
        paint.color = coralHeaderColor
        canvas.drawRect(RectF(startX, currentY, endX, currentY + rowHeight), paint)
        paint.color = Color.WHITE
        paint.textSize = if (rowHeight < 18f) 8.5f else 10f
        paint.isFakeBoldText = true
        canvas.drawText("MEDICAMENTO - (DOSIS DIARIA) [TABLETAS DIARIAS]", startX + 8f, currentY + textBaselineOffset, paint)
        currentY += rowHeight
        rowYPositions.add(currentY)

        medList.forEachIndexed { index, med ->
            paint.color = if (index % 2 == 0) Color.WHITE else Color.parseColor("#F9FBE7")
            canvas.drawRect(RectF(startX, currentY, startX + labelWidth, currentY + rowHeight), paint)
            paint.color = Color.parseColor("#1B1C15")
            paint.isFakeBoldText = false
            paint.textSize = if (rowHeight < 18f) 8f else 9f
            val medLabel = "${med.name} - (${med.dailyDose}) [${PillFormatter.format(med.targetPillsPerDay)} past/día]"
            canvas.drawText(medLabel.take(48), startX + 8f, currentY + textBaselineOffset, paint)

            for (day in 1..31) {
                val cellLeft = startX + labelWidth + (day - 1) * dayWidth
                val isOutOfMonth = day > daysInMonth
                paint.color = if (isOutOfMonth) disabledDayBg else if (day % 2 == 0) pinkAltColor else Color.WHITE
                canvas.drawRect(RectF(cellLeft, currentY, cellLeft + dayWidth, currentY + rowHeight), paint)

                if (!isOutOfMonth) {
                    val fullDate = String.format(Locale.US, "%s-%02d", targetPrefix, day)
                    val log = medicationLogs.find { it.medicationId == med.id && it.dailyRecordDate == fullDate }
                    if (log != null && log.pillsTaken > 0.0) {
                        paint.color = if (log.pillsTaken >= med.targetPillsPerDay) Color.parseColor("#1B5E20") else Color.parseColor("#B71C1C")
                        paint.isFakeBoldText = true
                        val compactPill = PillFormatter.formatCompact(log.pillsTaken)
                        val textOffset = if (compactPill.length > 1) 5f else 8f
                        canvas.drawText(compactPill, cellLeft + textOffset, currentY + textBaselineOffset, paint)
                    }
                }
            }
            currentY += rowHeight
            rowYPositions.add(currentY)
        }

        // SLEEP HOURS ROW
        paint.color = primaryBrandColor
        canvas.drawRect(RectF(startX, currentY, startX + labelWidth, currentY + rowHeight), paint)
        paint.color = Color.WHITE
        paint.isFakeBoldText = true
        paint.textSize = if (rowHeight < 18f) 8.5f else 10f
        canvas.drawText("HORAS DE SUEÑO", startX + 8f, currentY + textBaselineOffset, paint)

        for (day in 1..31) {
            val cellLeft = startX + labelWidth + (day - 1) * dayWidth
            val isOutOfMonth = day > daysInMonth
            paint.color = if (isOutOfMonth) disabledDayBg else if (day % 2 == 0) pinkAltColor else Color.WHITE
            canvas.drawRect(RectF(cellLeft, currentY, cellLeft + dayWidth, currentY + rowHeight), paint)

            if (!isOutOfMonth) {
                val fullDate = String.format(Locale.US, "%s-%02d", targetPrefix, day)
                val record = recordsByDate[fullDate]
                if (record?.sleepHours != null) {
                    paint.color = Color.parseColor("#0D47A1")
                    paint.isFakeBoldText = true
                    canvas.drawText(record.sleepHours.toString(), cellLeft + 8f, currentY + textBaselineOffset, paint)
                }
            }
        }
        currentY += rowHeight
        rowYPositions.add(currentY)

        // SECTION B: MANIA / HYPOMANIA
        val maniaLevels = listOf(
            MoodLevel.MANIA_SEVERA to "Manía Severa",
            MoodLevel.MANIA_MARCADA to "Manía Marcada",
            MoodLevel.MANIA_MODERADA to "Manía Moderada",
            MoodLevel.MANIA_LEVE to "Manía Leve / Hipomanía"
        )

        paint.color = coralHeaderColor
        canvas.drawRect(RectF(startX, currentY, endX, currentY + rowHeight), paint)
        paint.color = Color.WHITE
        paint.isFakeBoldText = true
        paint.textSize = if (rowHeight < 18f) 8.5f else 10f
        canvas.drawText("MANÍA / HIPOMANÍA", startX + 8f, currentY + textBaselineOffset, paint)
        currentY += rowHeight
        rowYPositions.add(currentY)

        maniaLevels.forEach { (levelEnum, levelLabel) ->
            paint.color = Color.parseColor("#FFEBEE")
            canvas.drawRect(RectF(startX, currentY, startX + labelWidth, currentY + rowHeight), paint)
            paint.color = Color.parseColor("#B71C1C")
            paint.isFakeBoldText = false
            paint.textSize = if (rowHeight < 18f) 8f else 9f
            canvas.drawText(levelLabel, startX + 16f, currentY + textBaselineOffset, paint)

            for (day in 1..31) {
                val cellLeft = startX + labelWidth + (day - 1) * dayWidth
                val isOutOfMonth = day > daysInMonth
                paint.color = if (isOutOfMonth) disabledDayBg else if (day % 2 == 0) pinkAltColor else Color.WHITE
                canvas.drawRect(RectF(cellLeft, currentY, cellLeft + dayWidth, currentY + rowHeight), paint)

                if (!isOutOfMonth) {
                    val fullDate = String.format(Locale.US, "%s-%02d", targetPrefix, day)
                    val record = recordsByDate[fullDate]
                    if (record != null && record.moodLevel == levelEnum) {
                        paint.color = Color.parseColor("#D50000")
                        paint.isFakeBoldText = true
                        canvas.drawText("X", cellLeft + 9f, currentY + textBaselineOffset, paint)
                    }
                }
            }
            currentY += rowHeight
            rowYPositions.add(currentY)
        }

        // STABLE MOOD ROW
        paint.color = stableGrayColor
        canvas.drawRect(RectF(startX, currentY, startX + labelWidth, currentY + rowHeight), paint)
        paint.color = Color.WHITE
        paint.isFakeBoldText = true
        paint.textSize = if (rowHeight < 18f) 8.5f else 10f
        canvas.drawText("ÁNIMO ESTABLE", startX + 8f, currentY + textBaselineOffset, paint)

        for (day in 1..31) {
            val cellLeft = startX + labelWidth + (day - 1) * dayWidth
            val isOutOfMonth = day > daysInMonth
            paint.color = if (isOutOfMonth) disabledDayBg else Color.parseColor("#ECEFF1")
            canvas.drawRect(RectF(cellLeft, currentY, cellLeft + dayWidth, currentY + rowHeight), paint)

            if (!isOutOfMonth) {
                val fullDate = String.format(Locale.US, "%s-%02d", targetPrefix, day)
                val record = recordsByDate[fullDate]
                if (record != null && record.moodLevel == MoodLevel.ESTABLE) {
                    paint.color = Color.parseColor("#2E7D32")
                    paint.isFakeBoldText = true
                    canvas.drawText("X", cellLeft + 9f, currentY + textBaselineOffset, paint)
                }
            }
        }
        currentY += rowHeight
        rowYPositions.add(currentY)

        // SECTION C: DEPRESSION
        val depressionLevels = listOf(
            MoodLevel.DEPRESION_LEVE to "Depresión Leve",
            MoodLevel.DEPRESION_MODERADA to "Depresión Moderada",
            MoodLevel.DEPRESION_MARCADA to "Depresión Marcada",
            MoodLevel.DEPRESION_SEVERA to "Depresión Severa"
        )

        paint.color = tealHeaderColor
        canvas.drawRect(RectF(startX, currentY, endX, currentY + rowHeight), paint)
        paint.color = Color.WHITE
        paint.isFakeBoldText = true
        paint.textSize = if (rowHeight < 18f) 8.5f else 10f
        canvas.drawText("DEPRESIÓN", startX + 8f, currentY + textBaselineOffset, paint)
        currentY += rowHeight
        rowYPositions.add(currentY)

        depressionLevels.forEach { (levelEnum, levelLabel) ->
            paint.color = Color.parseColor("#E0F7FA")
            canvas.drawRect(RectF(startX, currentY, startX + labelWidth, currentY + rowHeight), paint)
            paint.color = Color.parseColor("#006064")
            paint.isFakeBoldText = false
            paint.textSize = if (rowHeight < 18f) 8f else 9f
            canvas.drawText(levelLabel, startX + 16f, currentY + textBaselineOffset, paint)

            for (day in 1..31) {
                val cellLeft = startX + labelWidth + (day - 1) * dayWidth
                val isOutOfMonth = day > daysInMonth
                paint.color = if (isOutOfMonth) disabledDayBg else if (day % 2 == 0) pinkAltColor else Color.WHITE
                canvas.drawRect(RectF(cellLeft, currentY, cellLeft + dayWidth, currentY + rowHeight), paint)

                if (!isOutOfMonth) {
                    val fullDate = String.format(Locale.US, "%s-%02d", targetPrefix, day)
                    val record = recordsByDate[fullDate]
                    if (record != null && record.moodLevel == levelEnum) {
                        paint.color = Color.parseColor("#01579B")
                        paint.isFakeBoldText = true
                        canvas.drawText("X", cellLeft + 9f, currentY + textBaselineOffset, paint)
                    }
                }
            }
            currentY += rowHeight
            rowYPositions.add(currentY)
        }

        // AUXILIARY CLINICAL TRACKING ROWS
        val auxRows = listOf(
            "MANÍA IRRITABLE (✓)" to Color.parseColor("#FFEBEE"),
            "NÚMERO DE FLUCTUACIONES/DÍA" to Color.parseColor("#EDE7F6"),
            "PESO (Kg)" to Color.WHITE,
            "PERÍODO MENSTRUAL (✓)" to Color.parseColor("#FFF3E0")
        )

        auxRows.forEach { (rowName, rowBg) ->
            paint.color = primaryBrandColor
            canvas.drawRect(RectF(startX, currentY, startX + labelWidth, currentY + rowHeight), paint)
            paint.color = Color.WHITE
            paint.isFakeBoldText = true
            paint.textSize = if (rowHeight < 18f) 8f else 9f
            canvas.drawText(rowName, startX + 8f, currentY + textBaselineOffset, paint)

            for (day in 1..31) {
                val cellLeft = startX + labelWidth + (day - 1) * dayWidth
                val isOutOfMonth = day > daysInMonth
                paint.color = if (isOutOfMonth) disabledDayBg else if (day % 2 == 0) pinkAltColor else rowBg
                canvas.drawRect(RectF(cellLeft, currentY, cellLeft + dayWidth, currentY + rowHeight), paint)

                if (!isOutOfMonth) {
                    val fullDate = String.format(Locale.US, "%s-%02d", targetPrefix, day)
                    val record = recordsByDate[fullDate]
                    if (record != null) {
                        paint.color = Color.BLACK
                        paint.isFakeBoldText = false
                        paint.textSize = if (rowHeight < 18f) 8f else 9f
                        val textToDraw = when (rowName) {
                            "MANÍA IRRITABLE (✓)" -> if (record.irritableMania == true) "✓" else ""
                            "NÚMERO DE FLUCTUACIONES/DÍA" -> if ((record.moodFluctuations ?: 0) > 0) record.moodFluctuations.toString() else ""
                            "PESO (Kg)" -> record.weight?.let { if (it % 1f == 0f) it.toInt().toString() else it.toString() } ?: ""
                            "PERÍODO MENSTRUAL (✓)" -> if (record.menstrualPeriod == true) "✓" else ""
                            else -> ""
                        }
                        if (textToDraw.isNotEmpty()) {
                            canvas.drawText(textToDraw, cellLeft + (if (textToDraw.length > 1) 4f else 8f), currentY + textBaselineOffset, paint)
                        }
                    }
                }
            }
            currentY += rowHeight
            rowYPositions.add(currentY)
        }

        // 4. Clean Grid Delineation (Crisp lines for rows and columns)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.75f
        paint.color = lightGridLineColor

        // Horizontal lines
        rowYPositions.forEach { y ->
            canvas.drawLine(startX, y, endX, y, paint)
        }

        // Vertical lines (Label column and days 1..31)
        canvas.drawLine(startX, startY, startX, currentY, paint)
        canvas.drawLine(startX + labelWidth, startY, startX + labelWidth, currentY, paint)

        for (day in 1..31) {
            val lineX = startX + labelWidth + day * dayWidth
            canvas.drawLine(lineX, startY, lineX, currentY, paint)
        }

        // Outer reinforced border
        paint.strokeWidth = 1.5f
        paint.color = gridLineColor
        canvas.drawRect(RectF(startX, startY, endX, currentY), paint)

        // 5. Clinical Symbology Footer
        val legendY = currentY + 18f
        paint.style = Paint.Style.FILL
        paint.textSize = 9f
        paint.isFakeBoldText = true
        paint.color = Color.parseColor("#00695C")
        canvas.drawText("SIMBOLOGÍA:", startX + 4f, legendY, paint)

        paint.isFakeBoldText = false
        paint.color = Color.parseColor("#37474F")
        canvas.drawText("[X] Nivel de Ánimo Registrado    •    [✓] Marcador Positivo (Manía Irritable / Período Menstrual)    •    Tabletas: Tomas registradas", startX + 76f, legendY, paint)
    }

    private fun drawCommentsHeader(
        canvas: Canvas,
        profile: UserProfile?,
        monthYear: String,
        continuation: Boolean
    ): Float {
        val paint = Paint().apply { isAntiAlias = true }

        paint.color = Color.parseColor("#00695C")
        canvas.drawRoundRect(RectF(30f, 25f, 565f, 65f), 8f, 8f, paint)

        paint.color = Color.WHITE
        paint.textSize = 14f
        paint.isFakeBoldText = true
        val title = if (continuation) "REB • NOTAS CLÍNICAS (CONTINUACIÓN)" else "REB • NOTAS CLÍNICAS Y OBSERVACIONES DIARIAS"
        canvas.drawText(title, 45f, 50f, paint)

        if (continuation) {
            return 85f
        }

        val patientName = profile?.patientName?.trim()?.takeIf { it.isNotEmpty() }
        val doctorName = profile?.doctorName?.trim()?.takeIf { it.isNotEmpty() }
        val therapistName = profile?.therapistName?.trim()?.takeIf { it.isNotEmpty() }

        val line1 = listOfNotNull(
            patientName?.let { "Paciente: $it" },
            "Período: $monthYear"
        ).joinToString("   |   ")

        val line2 = listOfNotNull(
            doctorName?.let { "Médico Tratante: $it" },
            therapistName?.let { "Terapeuta: $it" }
        ).joinToString("   |   ")

        paint.color = Color.parseColor("#F5F7F8")
        canvas.drawRoundRect(RectF(30f, 75f, 565f, 120f), 6f, 6f, paint)

        paint.color = Color.parseColor("#263238")
        paint.textSize = 9.5f
        paint.isFakeBoldText = false

        if (line1.isNotEmpty() && line2.isNotEmpty()) {
            canvas.drawText(line1, 42f, 94f, paint)
            canvas.drawText(line2, 42f, 109f, paint)
        } else {
            val singleLine = if (line1.isNotEmpty()) line1 else line2
            canvas.drawText(singleLine, 42f, 102f, paint)
        }
        return 140f
    }

    private fun addCommentsPages(
        pdfDocument: PdfDocument,
        startPageNumber: Int,
        profile: UserProfile?,
        commentsRecords: List<DailyRecord>,
        monthYear: String,
        showEmptyState: Boolean
    ): Int {
        var pageNumber = startPageNumber
        val sortedRecords = commentsRecords
            .filter { !it.additionalComments.isNullOrBlank() }
            .sortedBy { it.date }

        if (sortedRecords.isEmpty()) {
            if (showEmptyState) {
                val pageInfo = PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create()
                val page = pdfDocument.startPage(pageInfo)
                drawCommentsHeader(page.canvas, profile, monthYear, continuation = false)
                val emptyPaint = Paint().apply {
                    isAntiAlias = true
                    color = Color.GRAY
                    textSize = 10f
                }
                page.canvas.drawText("No se registraron notas adicionales en este período.", 45f, 140f, emptyPaint)
                pdfDocument.finishPage(page)
            }
            return pageNumber
        }

        val paint = Paint().apply { isAntiAlias = true }
        val cardLeft = 35f
        val cardRight = 560f
        val maxTextWidth = cardRight - cardLeft - 100f

        var currentPage = pdfDocument.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create())
        var y = drawCommentsHeader(currentPage.canvas, profile, monthYear, continuation = false)

        for (record in sortedRecords) {
            val commentText = record.additionalComments?.trim() ?: continue
            if (commentText.isBlank()) continue

            paint.textSize = 9.5f
            paint.isFakeBoldText = false
            val lines = splitTextIntoLines(commentText, maxTextWidth, paint)
            val cardHeight = maxOf(34f, 18f + lines.size * 14f)

            if (y + cardHeight > 800f) {
                pdfDocument.finishPage(currentPage)
                currentPage = pdfDocument.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber++).create())
                y = drawCommentsHeader(currentPage.canvas, profile, monthYear, continuation = true)
            }

            val canvas = currentPage.canvas
            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#FAFAFA")
            canvas.drawRoundRect(RectF(cardLeft, y, cardRight, y + cardHeight), 6f, 6f, paint)

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 0.8f
            paint.color = Color.parseColor("#CFD8DC")
            canvas.drawRoundRect(RectF(cardLeft, y, cardRight, y + cardHeight), 6f, 6f, paint)
            paint.style = Paint.Style.FILL

            paint.color = Color.parseColor("#00897B")
            canvas.drawRoundRect(RectF(cardLeft + 8f, y + 8f, cardLeft + 88f, y + 26f), 4f, 4f, paint)
            paint.color = Color.WHITE
            paint.isFakeBoldText = true
            paint.textSize = 9f
            canvas.drawText(record.date, cardLeft + 14f, y + 20f, paint)

            paint.color = Color.parseColor("#212121")
            paint.isFakeBoldText = false
            paint.textSize = 9.5f
            var textY = y + 19f
            lines.forEach { line ->
                canvas.drawText(line, cardLeft + 98f, textY, paint)
                textY += 14f
            }

            y += cardHeight + 10f
        }

        pdfDocument.finishPage(currentPage)
        return pageNumber
    }

    private fun splitTextIntoLines(text: String, maxWidth: Float, paint: Paint): List<String> {
        val lines = mutableListOf<String>()
        val paragraphs = text.replace("\r\n", "\n").split('\n')
        for (paragraph in paragraphs) {
            if (paragraph.isBlank()) {
                lines.add("")
                continue
            }
            val words = paragraph.trim().split(Regex("\\s+"))
            var currentLine = StringBuilder()
            for (word in words) {
                val potentialLine = if (currentLine.isEmpty()) word else "$currentLine $word"
                if (paint.measureText(potentialLine) <= maxWidth) {
                    currentLine = StringBuilder(potentialLine)
                } else {
                    if (currentLine.isNotEmpty()) {
                        lines.add(currentLine.toString())
                        currentLine = StringBuilder()
                    }
                    if (paint.measureText(word) <= maxWidth) {
                        currentLine.append(word)
                    } else {
                        for (ch in word) {
                            val test = currentLine.toString() + ch
                            if (paint.measureText(test) <= maxWidth) {
                                currentLine.append(ch)
                            } else {
                                if (currentLine.isNotEmpty()) lines.add(currentLine.toString())
                                currentLine = StringBuilder(ch.toString())
                            }
                        }
                    }
                }
            }
            if (currentLine.isNotEmpty()) {
                lines.add(currentLine.toString())
            }
        }
        return lines
    }
}
