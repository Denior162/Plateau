package com.zghonnyk.plateau.ui.report

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.graphics.withTranslation
import com.zghonnyk.plateau.data.db.SelectPlantCareTimeline
import com.zghonnyk.plateau.data.db.SelectPlantReportPhotos
import com.zghonnyk.plateau.data.db.SelectPlantReportSummary
import com.zghonnyk.plateau.feature.main.R
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PlantReportPdfGenerator(private val context: Context) {

    private val pageWidth = 595
    private val pageHeight = 842
    private val margin = 40f
    private val contentWidth = pageWidth - margin * 2

    private val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
    private val dateTimeFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())

    private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1B3B2B")
        textSize = 18f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#244D38")
        textSize = 13f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1F2421")
        textSize = 10f
    }

    private val boldBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1F2421")
        textSize = 10f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#5C6B63")
        textSize = 9f
    }

    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D0DDD6")
        strokeWidth = 1f
    }

    private val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EAF2EE")
        style = Paint.Style.FILL
    }

    private val zebraBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F7FAF8")
        style = Paint.Style.FILL
    }

    fun generate(
        summary: SelectPlantReportSummary,
        timeline: List<SelectPlantCareTimeline>,
        photos: List<SelectPlantReportPhotos>
    ): File {
        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(
            PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        )
        var canvas = page.canvas
        var y = margin

        fun newPage() {
            drawFooter(canvas, pageNumber)
            document.finishPage(page)
            pageNumber++
            page = document.startPage(
                PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            )
            canvas = page.canvas
            y = margin
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > pageHeight - margin - 20f) {
                newPage()
            }
        }

        // 1. Заголовок отчёта
        y += drawWrappedText(
            canvas,
            context.getString(R.string.report_title),
            titlePaint,
            margin,
            y,
            contentWidth
        ) + 4f

        y += drawWrappedText(
            canvas,
            context.getString(
                R.string.report_generated_at,
                dateTimeFormat.format(Date())
            ),
            mutedPaint,
            margin,
            y,
            contentWidth
        ) + 10f

        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 14f

        // 2. Паспорт растения
        val speciesTitle = listOfNotNull(
            summary.species_common?.takeIf { it.isNotBlank() },
            summary.species_latin?.takeIf { it.isNotBlank() }
        ).joinToString(" — ").ifBlank {
            context.getString(R.string.report_unknown_value)
        }

        val passportRows = buildList {
            add(context.getString(R.string.report_field_plant) to summary.plant_name)
            add(context.getString(R.string.report_field_species) to speciesTitle)
            summary.species_family?.takeIf { it.isNotBlank() }?.let {
                add(context.getString(R.string.report_field_family) to it)
            }
            add(
                context.getString(R.string.report_field_room) to
                        (summary.room_name ?: context.getString(R.string.report_unknown_value))
            )
            add(
                context.getString(R.string.report_field_acquired) to
                        dateFormat.format(Date(summary.acquisition_date))
            )
            val potText = buildString {
                append(summary.current_pot_name ?: context.getString(R.string.report_unknown_value))
                summary.current_pot_mass?.let {
                    append(" (${formatNumber(it)} ${context.getString(R.string.unit_grams)})")
                }
            }
            add(context.getString(R.string.report_field_pot) to potText)
            add(
                context.getString(R.string.report_field_soil) to
                        (summary.current_soil_name ?: context.getString(R.string.report_unknown_value))
            )
            summary.plant_notes?.takeIf { it.isNotBlank() }?.let {
                add(context.getString(R.string.report_field_notes) to it)
            }
        }

        for ((label, value) in passportRows) {
            val h = measureTextHeight(value, bodyPaint, contentWidth - 150f).coerceAtLeast(14f) + 4f
            ensureSpace(h)
            drawWrappedText(canvas, label, boldBodyPaint, margin, y, 145f)
            drawWrappedText(canvas, value, bodyPaint, margin + 150f, y, contentWidth - 150f)
            y += h
        }

        y += 10f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 14f

        // 3. Сводные показатели (SQL агрегации)
        ensureSpace(90f)
        y += drawWrappedText(
            canvas,
            context.getString(R.string.report_section_summary),
            sectionPaint,
            margin,
            y,
            contentWidth
        ) + 8f

        val gUnit = context.getString(R.string.unit_grams)
        val mlUnit = context.getString(R.string.unit_ml)

        val weightStats = if (summary.measurements_count > 0) {
            context.getString(
                R.string.report_summary_weight_fmt,
                summary.measurements_count,
                formatNumber(summary.min_weight_grams),
                formatNumber(summary.max_weight_grams),
                formatNumber(summary.avg_weight_grams),
                gUnit
            )
        } else {
            context.getString(R.string.report_no_data)
        }

        val waterStats = if (summary.waterings_count > 0) {
            context.getString(
                R.string.report_summary_water_fmt,
                summary.waterings_count,
                formatNumber(summary.total_water_ml),
                formatNumber(summary.avg_water_ml),
                mlUnit
            )
        } else {
            context.getString(R.string.report_no_data)
        }

        val eventsStats = context.getString(
            R.string.report_summary_events_fmt,
            summary.repottings_count,
            summary.removals_count
        )

        listOf(weightStats, waterStats, eventsStats).forEach { line ->
            val h = measureTextHeight(line, bodyPaint, contentWidth) + 5f
            ensureSpace(h)
            y += drawWrappedText(canvas, "• $line", bodyPaint, margin, y, contentWidth) + 5f
        }

        y += 12f

        // 4. Хронологическая таблица событий
        ensureSpace(50f)
        y += drawWrappedText(
            canvas,
            context.getString(R.string.report_section_timeline),
            sectionPaint,
            margin,
            y,
            contentWidth
        ) + 8f

        val colDateW = 95f
        val colTypeW = 120f
        val colDetailsW = contentWidth - colDateW - colTypeW

        fun drawTableHeader() {
            val headerH = 22f
            canvas.drawRect(margin, y, pageWidth - margin, y + headerH, headerBgPaint)
            drawWrappedText(
                canvas,
                context.getString(R.string.report_col_date),
                boldBodyPaint,
                margin + 4f,
                y + 5f,
                colDateW - 8f
            )
            drawWrappedText(
                canvas,
                context.getString(R.string.report_col_event),
                boldBodyPaint,
                margin + colDateW + 4f,
                y + 5f,
                colTypeW - 8f
            )
            drawWrappedText(
                canvas,
                context.getString(R.string.report_col_details),
                boldBodyPaint,
                margin + colDateW + colTypeW + 4f,
                y + 5f,
                colDetailsW - 8f
            )
            y += headerH
        }

        drawTableHeader()

        timeline.forEachIndexed { index, item ->
            val dateStr = dateTimeFormat.format(Date(item.event_timestamp))
            val (typeLabel, detailsLabel) = formatTimelineEvent(item)

            val rowH = maxOf(
                measureTextHeight(dateStr, bodyPaint, colDateW - 8f),
                measureTextHeight(typeLabel, boldBodyPaint, colTypeW - 8f),
                measureTextHeight(detailsLabel, bodyPaint, colDetailsW - 8f)
            ) + 10f

            if (y + rowH > pageHeight - margin - 20f) {
                newPage()
                drawTableHeader()
            }

            if (index % 2 == 1) {
                canvas.drawRect(margin, y, pageWidth - margin, y + rowH, zebraBgPaint)
            }

            drawWrappedText(canvas, dateStr, bodyPaint, margin + 4f, y + 5f, colDateW - 8f)
            drawWrappedText(canvas, typeLabel, boldBodyPaint, margin + colDateW + 4f, y + 5f, colTypeW - 8f)
            drawWrappedText(
                canvas,
                detailsLabel,
                bodyPaint,
                margin + colDateW + colTypeW + 4f,
                y + 5f,
                colDetailsW - 8f
            )

            y += rowH
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        }

        // 5. Фотохронология (сетка 2 колонки)
        if (photos.isNotEmpty()) {
            y += 16f
            ensureSpace(40f)
            y += drawWrappedText(
                canvas,
                context.getString(R.string.report_section_photos),
                sectionPaint,
                margin,
                y,
                contentWidth
            ) + 10f

            val gap = 15f
            val cardW = (contentWidth - gap) / 2f
            val imgH = 165f

            photos.chunked(2).forEach { pair ->
                val maxCaptionH = pair.maxOf { photo ->
                    val label = buildPhotoCaption(photo)
                    measureTextHeight(label, mutedPaint, cardW)
                }
                val blockH = imgH + maxCaptionH + 16f
                ensureSpace(blockH)

                pair.forEachIndexed { colIdx, photo ->
                    val x = margin + colIdx * (cardW + gap)
                    val bitmap = loadScaledBitmap(photo.file_path, cardW.toInt() * 2, imgH.toInt() * 2)
                    if (bitmap != null) {
                        drawCenterCroppedBitmap(canvas, bitmap, x, y, cardW, imgH)
                        bitmap.recycle()
                    } else {
                        canvas.drawRect(x, y, x + cardW, y + imgH, zebraBgPaint)
                    }

                    drawWrappedText(
                        canvas,
                        buildPhotoCaption(photo),
                        mutedPaint,
                        x,
                        y + imgH + 4f,
                        cardW
                    )
                }
                y += blockH
            }
        }

        drawFooter(canvas, pageNumber)
        document.finishPage(page)

        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val safeName = summary.plant_name
            .replace(Regex("[^\\p{L}\\p{Nd}_-]"), "_")
            .take(32)
            .ifBlank { "plant_${summary.id}" }
        val outputFile = File(reportsDir, "report_${safeName}_${summary.id}.pdf")

        FileOutputStream(outputFile).use { out ->
            document.writeTo(out)
        }
        document.close()

        return outputFile
    }

    private fun formatTimelineEvent(item: SelectPlantCareTimeline): Pair<String, String> {
        val gUnit = context.getString(R.string.unit_grams)
        val mlUnit = context.getString(R.string.unit_ml)
        val primary = item.primary_value.orEmpty()
        val secondary = item.secondary_value.orEmpty()
        val note = item.note.orEmpty()

        return when (item.event_kind) {
            "measurement" -> {
                val type = context.getString(R.string.report_event_measurement)
                val excludedTag = if (secondary == "excluded") {
                    " (${context.getString(R.string.report_measurement_excluded)})"
                } else {
                    ""
                }
                type to "$primary $gUnit$excludedTag"
            }
            "watering" -> {
                val type = context.getString(R.string.report_event_watering)
                val vol = primary.toDoubleOrNull() ?: 0.0
                val details = if (vol > 0.0) {
                    "${formatNumber(vol)} $mlUnit"
                } else {
                    context.getString(R.string.report_watering_no_volume)
                }
                type to details
            }
            "repotting" -> {
                val type = context.getString(R.string.report_event_repotting)
                val parts = buildList {
                    if (primary.isNotBlank()) {
                        add("${context.getString(R.string.report_repotting_pot)}: $primary")
                    }
                    if (secondary.isNotBlank()) {
                        add("${context.getString(R.string.report_repotting_soil)}: $secondary")
                    }
                    if (note.isNotBlank()) add(note)
                }
                type to parts.joinToString("; ").ifBlank { "—" }
            }
            "mass_removal" -> {
                val type = context.getString(R.string.report_event_removal)
                val subType = when (secondary) {
                    "harvest" -> context.getString(R.string.removal_type_harvest)
                    else -> context.getString(R.string.removal_type_pruning)
                }
                val grams = primary.toDoubleOrNull() ?: 0.0
                val parts = buildList {
                    add(subType)
                    if (grams > 0.0) add("${formatNumber(grams)} $gUnit")
                    if (note.isNotBlank()) add(note)
                }
                type to parts.joinToString("; ")
            }
            else -> item.event_kind to primary
        }
    }

    private fun buildPhotoCaption(photo: SelectPlantReportPhotos): String {
        val date = dateTimeFormat.format(Date(photo.timestamp))
        val caption = photo.caption?.takeIf { it.isNotBlank() }
        return if (caption != null) "$date — $caption" else date
    }

    private fun loadScaledBitmap(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val uri = Uri.parse(path)

            if (uri.scheme == "content") {
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, options)
                }
            } else {
                val file = if (uri.scheme == "file") File(uri.path.orEmpty()) else File(path)
                if (!file.exists()) return null
                BitmapFactory.decodeFile(file.absolutePath, options)
            }

            if (options.outWidth <= 0 || options.outHeight <= 0) return null

            var inSampleSize = 1
            while (options.outHeight / inSampleSize > reqHeight ||
                options.outWidth / inSampleSize > reqWidth
            ) {
                inSampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }

            if (uri.scheme == "content") {
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOptions)
                }
            } else {
                val file = if (uri.scheme == "file") File(uri.path.orEmpty()) else File(path)
                BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun drawCenterCroppedBitmap(
        canvas: Canvas,
        bitmap: Bitmap,
        left: Float,
        top: Float,
        targetW: Float,
        targetH: Float
    ) {
        val srcRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
        val dstRatio = targetW / targetH

        val srcRect = if (srcRatio > dstRatio) {
            val newW = (bitmap.height * dstRatio).toInt()
            val offsetX = (bitmap.width - newW) / 2
            Rect(offsetX, 0, offsetX + newW, bitmap.height)
        } else {
            val newH = (bitmap.width / dstRatio).toInt()
            val offsetY = (bitmap.height - newH) / 2
            Rect(0, offsetY, bitmap.width, offsetY + newH)
        }

        val dstRect = Rect(
            left.toInt(),
            top.toInt(),
            (left + targetW).toInt(),
            (top + targetH).toInt()
        )
        canvas.drawBitmap(bitmap, srcRect, dstRect, null)
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Float
    ): Float {
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()
        canvas.withTranslation(x, y) {
            layout.draw(this)
        }
        return layout.height.toFloat()
    }

    private fun measureTextHeight(text: String, paint: TextPaint, width: Float): Float {
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()
        return layout.height.toFloat()
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int) {
        val footerText = context.getString(R.string.report_page_footer, pageNumber)
        canvas.drawText(footerText, pageWidth - margin - 55f, pageHeight - 20f, mutedPaint)
    }

    private fun formatNumber(value: Double?): String {
        if (value == null) return "—"
        return if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.getDefault(), "%.1f", value)
        }
    }
}