package com.paper.thaleia.ui.settings

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.paper.thaleia.data.local.DayEntry
import com.paper.thaleia.domain.ReproductiveEvent
import java.io.ByteArrayOutputStream
import java.util.Locale

/** Simple PDF list of every logged day, used for the PDF export option. */
internal object DataPdfExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val LINE = 13f

    fun export(
        entries: List<DayEntry>,
        exportDate: String,
        reproductiveEvents: List<ReproductiveEvent> = emptyList(),
    ): ByteArray {
        val document = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 8.5f
            color = Color.rgb(28, 27, 31)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val bold = Paint(paint).apply {
            textSize = 16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val header = Paint(paint).apply {
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        var pageNumber = 0
        var page: PdfDocument.Page? = null
        var y = MARGIN

        fun finishPage() {
            page?.let { document.finishPage(it) }
            page = null
        }

        fun startPage() {
            finishPage()
            pageNumber++
            val newPage = document.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create(),
            )
            page = newPage
            newPage.canvas.drawColor(Color.WHITE)
            y = MARGIN
            if (pageNumber == 1) {
                newPage.canvas.drawText("Thaleia data export", MARGIN, y + 14f, bold)
                y += 22f
                newPage.canvas.drawText("Exported: $exportDate", MARGIN, y + 8f, paint)
                y += 18f
            }
            newPage.canvas.drawText("Date", MARGIN, y + 9f, header)
            newPage.canvas.drawText("Period / Pregnancy", MARGIN + 78f, y + 9f, header)
            newPage.canvas.drawText("Flow", MARGIN + 190f, y + 9f, header)
            newPage.canvas.drawText("Labels / Note / Weight", MARGIN + 250f, y + 9f, header)
            y += 14f
        }

        startPage()
        entries.sortedBy { it.date }.forEach { entry ->
            if (y + LINE > PAGE_HEIGHT - MARGIN) startPage()
            val canvas = page?.canvas ?: return@forEach
            canvas.drawText(entry.date.toString(), MARGIN, y + 9f, paint)
            val flags = buildList {
                if (entry.isPeriodDay) add("Period")
                if (entry.isPregnancyDay) add("Pregnancy")
            }.joinToString(" / ")
            canvas.drawText(flags, MARGIN + 78f, y + 9f, paint)
            canvas.drawText(entry.flowLevel?.key.orEmpty(), MARGIN + 190f, y + 9f, paint)
            val details = buildList {
                if (entry.labels.isNotEmpty()) add(entry.labels.sortedBy { it.key }.joinToString(", ") { it.key })
                if (entry.customLabels.isNotEmpty()) add(entry.customLabels.sorted().joinToString(", "))
                entry.note?.takeIf { it.isNotBlank() }?.let { add(it.replace('\n', ' ')) }
                entry.weightKg?.let { add(String.format(Locale.US, "%.1f kg", it)) }
            }.joinToString(" · ")
            canvas.drawText(details.take(110), MARGIN + 250f, y + 9f, paint)
            y += LINE
        }
        if (reproductiveEvents.isNotEmpty()) {
            if (y + LINE * 3 > PAGE_HEIGHT - MARGIN) startPage()
            page?.canvas?.drawText("Reproductive history", MARGIN, y + 12f, header)
            y += 18f
            reproductiveEvents.forEach { event ->
                if (y + LINE > PAGE_HEIGHT - MARGIN) startPage()
                val canvas = page?.canvas ?: return@forEach
                val range = if (event.endDate != null) {
                    "${event.startDate} -> ${event.endDate}"
                } else {
                    "${event.startDate}"
                }
                val line = listOf(event.type.key, range, event.note.replace('\n', ' '))
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                canvas.drawText(line.take(120), MARGIN, y + 9f, paint)
                y += LINE
            }
        }
        finishPage()
        val output = ByteArrayOutputStream()
        document.writeTo(output)
        document.close()
        return output.toByteArray()
    }
}
