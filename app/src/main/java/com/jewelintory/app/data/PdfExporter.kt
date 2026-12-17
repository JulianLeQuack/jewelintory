package com.jewelintory.app.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.util.Log
import com.jewelintory.app.util.formatEuro
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Ergebnis eines PDF-Exports. */
data class PdfExport(val items: Int, val pages: Int)

/**
 * Druckbare Liste aller Artikel als PDF (A4 hoch) mit [PdfDocument] aus dem Android-SDK, ohne weitere
 * Bibliothek. Kopf mit Datum, Anzahl und Gesamtwert; je Artikel ein Block mit Foto links und den Angaben
 * rechts; ein Block wird nie über zwei Seiten geteilt; unten "Seite x von n".
 */
class PdfExporter(private val photos: PhotoStore) {
    private val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 20f
        color = GREEN
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    private val subtitle = text(10f, GREY)
    private val itemTitle = text(13f, GREEN, bold = true)
    private val label = text(9f, GREY, bold = true)
    private val body = text(10f, Color.BLACK)
    private val footer = text(8f, GREY)
    private val line = Paint().apply {
        color = LINE
        strokeWidth = 0.75f
    }
    private val goldLine = Paint().apply {
        color = GOLD
        strokeWidth = 2f
    }
    private val photoFrame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = LINE
        strokeWidth = 0.75f
    }
    private val placeholder = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PLACEHOLDER }
    private val photoPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

    private val textX = MARGIN + PHOTO + GAP
    private val textWidth = PAGE_WIDTH - MARGIN - textX

    /** Schreibt das PDF nach [out]; [today] steht im Kopf. */
    fun write(items: List<Item>, out: OutputStream, today: LocalDate = LocalDate.now()): PdfExport {
        val parts = items.flatMap { item -> layout(item).map { item to it } }
        val blocks = parts.map { it.second }
        val available = PAGE_HEIGHT - MARGIN - FOOTER
        val pages = paginate(
            blocks.map { it.height },
            firstPage = available - MARGIN - FIRST_HEADER,
            otherPages = available - MARGIN - HEADER
        )
        val stand = "Stand ${today.format(DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.GERMANY))}"
        val total = items.totalEuro()
        val summary = buildString {
            append(stand).append(" · ").append(items.size).append(" Artikel")
            if (total.signum() > 0) append(" · Gesamtwert ").append(formatEuro(total))
        }
        val document = PdfDocument()
        try {
            pages.forEachIndexed { index, indices ->
                val page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, index + 1).create())
                val canvas = page.canvas
                var y = MARGIN
                if (index == 0) {
                    canvas.drawText("Schmuckinventar", MARGIN, y + 20f, title)
                    canvas.drawText(summary, MARGIN, y + 38f, subtitle)
                    y += FIRST_HEADER
                } else {
                    canvas.drawText("Schmuckinventar · $stand", MARGIN, y + 10f, subtitle)
                    y += HEADER
                }
                canvas.drawLine(MARGIN, y - 10f, PAGE_WIDTH - MARGIN, y - 10f, goldLine)
                indices.forEach { i ->
                    draw(canvas, parts[i].first, blocks[i], y)
                    y += blocks[i].height
                    canvas.drawLine(MARGIN, y - BLOCK_GAP / 2, PAGE_WIDTH - MARGIN, y - BLOCK_GAP / 2, line)
                }
                val pageText = "Seite ${index + 1} von ${pages.size}"
                canvas.drawText(
                    pageText,
                    (PAGE_WIDTH - footer.measureText(pageText)) / 2,
                    PAGE_HEIGHT - MARGIN / 2,
                    footer
                )
                document.finishPage(page)
            }
            document.writeTo(out)
        } finally {
            document.close()
        }
        return PdfExport(items.size, pages.size)
    }

    /** Zeilen eines Blocks und seine Höhe; lange Werte werden umgebrochen. */
    private class Block(val title: List<String>, val details: List<Pair<String, List<String>>>, val height: Float)

    private fun layout(item: Item): List<Block> {
        val titleLines = wrap(item.pdfTitle(), itemTitle, textWidth)
        val details = item.pdfDetails().map { (name, value) ->
            name to wrap(value, body, textWidth - LABEL_WIDTH)
        }
        val limit = PAGE_HEIGHT - 2 * MARGIN - FOOTER - FIRST_HEADER - BLOCK_GAP
        val chunks = mutableListOf<Block>()
        val titles = mutableListOf<String>()
        val fields = mutableListOf<Pair<String, List<String>>>()
        var height = 4f

        fun finish() {
            chunks += Block(titles.toList(), fields.toList(), maxOf(PHOTO, height) + BLOCK_GAP)
            titles.clear()
            fields.clear()
            height = 4f
        }

        titleLines.forEach {
            if (height + TITLE_LINE > limit) finish()
            titles += it
            height += TITLE_LINE
        }
        details.forEach { (name, lines) ->
            var offset = 0
            while (offset < lines.size) {
                if (height + LINE_HEIGHT > limit) finish()
                val end = minOf(lines.size, offset + ((limit - height) / LINE_HEIGHT).toInt())
                fields += name to lines.subList(offset, end)
                height += (end - offset) * LINE_HEIGHT
                offset = end
            }
        }
        finish()
        return chunks
    }

    private fun draw(canvas: Canvas, item: Item, block: Block, top: Float) {
        drawPhoto(canvas, item.photoFile, RectF(MARGIN, top, MARGIN + PHOTO, top + PHOTO))
        var y = top
        block.title.forEach {
            y += TITLE_LINE
            canvas.drawText(it, textX, y - 4f, itemTitle)
        }
        y += 4f
        block.details.forEach { (name, lines) ->
            canvas.drawText(name, textX, y + LINE_HEIGHT - 4f, label)
            lines.forEach {
                y += LINE_HEIGHT
                canvas.drawText(it, textX + LABEL_WIDTH, y - 4f, body)
            }
        }
    }

    private fun drawPhoto(canvas: Canvas, photoFile: String?, box: RectF) {
        val bitmap = photoFile?.let { loadPhoto(it) }
        if (bitmap == null) {
            canvas.drawRoundRect(box, 6f, 6f, placeholder)
            val text = "Kein Foto"
            canvas.drawText(text, box.centerX() - footer.measureText(text) / 2, box.centerY() + 3f, footer)
        } else {
            // Seitenverhältnis bleibt, das Foto wird im Feld zentriert.
            val scale = minOf(box.width() / bitmap.width, box.height() / bitmap.height)
            val w = bitmap.width * scale
            val h = bitmap.height * scale
            val target = RectF(
                box.centerX() - w / 2,
                box.centerY() - h / 2,
                box.centerX() + w / 2,
                box.centerY() + h / 2
            )
            canvas.drawBitmap(bitmap, null, target, photoPaint)
            bitmap.recycle()
        }
        canvas.drawRoundRect(box, 6f, 6f, photoFrame)
    }

    /** Lädt das Foto verkleinert (lange Kante etwa [PHOTO_PX]), damit das PDF klein bleibt. Fehler: kein Foto. */
    private fun loadPhoto(name: String): Bitmap? {
        val file = photos.file(name)
        if (!file.isFile) {
            Log.w(TAG, "Foto fehlt: $name")
            return null
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= PHOTO_PX) sample *= 2
        val bitmap = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
        if (bitmap == null) Log.w(TAG, "Foto nicht lesbar: $name")
        return bitmap
    }

    /** Bricht [text] an Leerzeichen um; ein zu langes Wort wird hart geteilt. */
    private fun wrap(text: String, paint: Paint, width: Float): List<String> {
        val lines = mutableListOf<String>()
        var current = ""
        text.split(' ').filter { it.isNotEmpty() }.forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= width) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines += current
                var rest = word
                while (paint.measureText(rest) > width && rest.length > 1) {
                    val fit = paint.breakText(rest, true, width, null).coerceAtLeast(1)
                    lines += rest.substring(0, fit)
                    rest = rest.substring(fit)
                }
                current = rest
            }
        }
        if (current.isNotEmpty()) lines += current
        return lines.ifEmpty { listOf("") }
    }

    private fun text(size: Float, color: Int, bold: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private companion object {
        const val TAG = "PdfExporter"

        // A4 in PostScript-Punkten (1/72 Zoll).
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val MARGIN = 40f
        const val FIRST_HEADER = 56f
        const val HEADER = 26f
        const val FOOTER = 10f
        const val PHOTO = 110f
        const val PHOTO_PX = 400
        const val GAP = 16f
        const val LABEL_WIDTH = 70f
        const val TITLE_LINE = 18f
        const val LINE_HEIGHT = 14f
        const val BLOCK_GAP = 18f

        // Farben der App: Dunkelgrün und Gold; Grau für Nebentext.
        val GREEN = Color.rgb(0x0B, 0x33, 0x26)
        val GOLD = Color.rgb(0xEB, 0xC8, 0x5F)
        val GREY = Color.rgb(0x55, 0x5E, 0x59)
        val LINE = Color.rgb(0xCF, 0xCB, 0xC0)
        val PLACEHOLDER = Color.rgb(0xEC, 0xE9, 0xE0)
    }
}
