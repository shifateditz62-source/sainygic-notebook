package com.example.utils

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.local.NoteWithDetails
import com.example.data.model.BlockType
import com.example.data.model.RichContentSerializer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportHelper {

    private val dateFormatter = SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault())

    fun formatNoteAsText(item: NoteWithDetails): String {
        val title = item.note.title.ifBlank { "Untitled Note" }
        val folderName = item.folder?.name ?: "Unassigned"
        val updated = dateFormatter.format(Date(item.note.updatedAt))
        val blocks = RichContentSerializer.fromJson(item.note.contentBlocksJson)
        val body = RichContentSerializer.toPlainText(blocks)

        return buildString {
            appendLine(title)
            appendLine("=".repeat(title.length.coerceAtMost(48).coerceAtLeast(12)))
            appendLine("Folder: $folderName | Updated: $updated")
            appendLine()
            appendLine(body)
        }
    }

    fun formatBulkNotesAsText(items: List<NoteWithDetails>): String {
        return buildString {
            appendLine("SAINYGIC NOTEBOOK EXPORT")
            appendLine("Exported: ${dateFormatter.format(Date())}")
            appendLine("Total Notes: ${items.size}")
            appendLine()
            items.forEachIndexed { index, note ->
                append(formatNoteAsText(note))
                if (index < items.lastIndex) {
                    appendLine()
                    appendLine("----------------------------------------")
                    appendLine()
                }
            }
        }
    }

    suspend fun writeTextToUri(context: Context, uri: Uri, content: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open output stream")
                Unit
            }
        }

    suspend fun writeNotesPdfToUri(
        context: Context,
        uri: Uri,
        notes: List<NoteWithDetails>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val document = PdfDocument()
            val pageWidth = 595 // A4 points
            val pageHeight = 842
            val margin = 44f
            val contentWidth = (pageWidth - margin * 2).toInt()

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY
                textSize = 10f
            }
            val h1Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 16f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val h2Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 14f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 30, 35)
                textSize = 12f
            }
            val dividerPaint = Paint().apply {
                color = Color.LTGRAY
                strokeWidth = 1f
            }

            var pageNum = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            var canvas = page.canvas
            var y = margin

            fun newPageIfNeeded(requiredHeight: Float) {
                if (y + requiredHeight > pageHeight - margin) {
                    document.finishPage(page)
                    pageNum++
                    page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    y = margin
                }
            }

            fun drawWrapped(text: String, paint: TextPaint, extraSpacing: Float = 8f) {
                val safeText = if (text.isEmpty()) " " else text
                val layout = StaticLayout.Builder
                    .obtain(safeText, 0, safeText.length, paint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(2f, 1.15f)
                    .build()
                newPageIfNeeded(layout.height + extraSpacing)
                canvas.save()
                canvas.translate(margin, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + extraSpacing
            }

            notes.forEachIndexed { idx, item ->
                val title = item.note.title.ifBlank { "Untitled Note" }
                val folderName = item.folder?.name ?: "Unassigned"
                val updated = dateFormatter.format(Date(item.note.updatedAt))

                drawWrapped(title, titlePaint, 4f)
                drawWrapped("Folder: $folderName  •  Updated: $updated", metaPaint, 12f)

                val blocks = RichContentSerializer.fromJson(item.note.contentBlocksJson)
                var numCounter = 0
                blocks.forEach { block ->
                    if (block.type == BlockType.NUMBERED) numCounter++ else numCounter = 0
                    when (block.type) {
                        BlockType.H1 -> drawWrapped(block.text, h1Paint, 8f)
                        BlockType.H2 -> drawWrapped(block.text, h2Paint, 6f)
                        BlockType.BULLET -> drawWrapped("•  ${block.text}", bodyPaint, 5f)
                        BlockType.NUMBERED -> drawWrapped("$numCounter.  ${block.text}", bodyPaint, 5f)
                        BlockType.CHECKLIST -> {
                            val mark = if (block.checked) "☑" else "☐"
                            drawWrapped("$mark  ${block.text}", bodyPaint, 5f)
                        }
                        BlockType.PARAGRAPH -> drawWrapped(block.text, bodyPaint, 6f)
                        BlockType.IMAGE -> drawWrapped("[Image Attachment]", metaPaint, 6f)
                    }
                }

                if (idx < notes.lastIndex) {
                    newPageIfNeeded(24f)
                    y += 8f
                    canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
                    y += 16f
                }
            }

            document.finishPage(page)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                document.writeTo(out)
            } ?: error("Cannot open PDF output stream")
            document.close()
        }
    }
}
