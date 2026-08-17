package com.zhk.faraid.data.export

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

/**
 * Renders the same plain-text report the share sheet uses, as a paginated PDF.
 *
 * One source of truth: [ReportBuilder.buildPlainText]. The PDF is a typeset copy, not a second
 * calculation, so a family comparing the two documents cannot get two different numbers.
 */
class PdfReportBuilder @Inject constructor() {

    fun write(target: File, body: String): File {
        val document = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(27, 27, 23)
            textSize = BODY_SIZE
            typeface = Typeface.MONOSPACE
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 105, 30)
            textSize = HEADER_SIZE
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(95, 93, 85)
            textSize = 9f
            typeface = Typeface.SANS_SERIF
        }

        val maxWidth = PAGE_WIDTH - MARGIN * 2
        val wrapped = body.split('\n').flatMap { line -> wrapLine(line, paint, maxWidth) }
        var index = 0
        var pageNumber = 1
        val linesPerPage = ((PAGE_HEIGHT - MARGIN - HEADER_BLOCK - MARGIN) / LINE_HEIGHT).toInt()

        while (index < wrapped.size || pageNumber == 1) {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH.toInt(), PAGE_HEIGHT.toInt(), pageNumber).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            canvas.drawText("Almirath", MARGIN, MARGIN + 16f, headerPaint)
            canvas.drawText("Page $pageNumber", PAGE_WIDTH - MARGIN - mutedPaint.measureText("Page $pageNumber"), MARGIN + 16f, mutedPaint)
            canvas.drawLine(MARGIN, MARGIN + 24f, PAGE_WIDTH - MARGIN, MARGIN + 24f, mutedPaint)

            var y = MARGIN + HEADER_BLOCK
            val end = (index + linesPerPage).coerceAtMost(wrapped.size)
            while (index < end) {
                canvas.drawText(wrapped[index], MARGIN, y, paint)
                y += LINE_HEIGHT
                index++
            }

            document.finishPage(page)
            pageNumber++
            if (index >= wrapped.size) break
        }

        target.parentFile?.mkdirs()
        FileOutputStream(target).use { document.writeTo(it) }
        document.close()
        return target
    }

    private fun wrapLine(line: String, paint: Paint, maxWidth: Float): List<String> {
        if (line.isEmpty()) return listOf("")
        val out = ArrayList<String>()
        var remaining = line
        while (remaining.isNotEmpty()) {
            val count = paint.breakText(remaining, true, maxWidth, null)
            if (count <= 0) {
                out += remaining
                break
            }
            out += remaining.substring(0, count)
            remaining = remaining.substring(count)
        }
        return out
    }

    companion object {
        private const val PAGE_WIDTH = 595f
        private const val PAGE_HEIGHT = 842f
        private const val MARGIN = 48f
        private const val HEADER_BLOCK = 44f
        private const val LINE_HEIGHT = 13f
        private const val BODY_SIZE = 9.5f
        private const val HEADER_SIZE = 14f
    }
}
