package com.medicamp.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.medicamp.app.data.model.AppLanguage
import com.medicamp.app.data.model.CampSettings
import com.medicamp.app.data.model.ParticipantWithAttendance
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PassExportManager {

    private fun exportDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun getUriForFile(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun generateIdCardBitmap(
        participant: ParticipantWithAttendance,
        settings: CampSettings,
        language: AppLanguage
    ): Bitmap {
        val reg = participant.registration
        val ml = language == AppLanguage.ML
        val bitmap = Bitmap.createBitmap(800, 1080, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#EAF2FF"))
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)

        fun text(value: String, y: Float, size: Float, color: String, bold: Boolean = false) {
            val paint = android.text.TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size
                this.color = Color.parseColor(color)
                typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
            }
            val layout = android.text.StaticLayout.Builder.obtain(value, 0, value.length, paint, 680)
                .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(2)
                .setEllipsize(android.text.TextUtils.TruncateAt.END)
                .build()
            canvas.save()
            canvas.translate(60f, y)
            layout.draw(canvas)
            canvas.restore()
        }

        fill.color = Color.parseColor("#0B57D0")
        canvas.drawRoundRect(RectF(0f, -40f, 800f, 260f), 40f, 40f, fill)
        text("MEDCAMP", 36f, 46f, "#FFFFFF", true)
        text(if (ml) settings.banner.titleMl else settings.banner.titleEn, 110f, 28f, "#DBEAFE")

        fill.color = Color.WHITE
        canvas.drawRoundRect(RectF(40f, 290f, 760f, 1040f), 36f, 36f, fill)
        text(reg.fullName, 320f, 42f, "#0F172A", true)
        text("${reg.age} yrs, ${reg.gender}, ${reg.place}", 420f, 24f, "#475569")

        val payload = QrPayloadParser.buildWebsiteCompatibleQrPayload(
            reg.registrationId, reg.qrToken, reg.fullName, reg.selectedDepartments
        )
        canvas.drawBitmap(QrBitmapGenerator.generate(payload, 360), 220f, 475f, null)

        fill.color = Color.parseColor("#DBEAFE")
        canvas.drawRoundRect(RectF(170f, 852f, 630f, 912f), 30f, 30f, fill)
        text(reg.registrationId, 862f, 30f, "#0B57D0", true)
        text(if (ml) "${settings.banner.dateMl}, ${settings.banner.hoursMl}" else "${settings.banner.dateEn}, ${settings.banner.hoursEn}", 930f, 24f, "#0F172A", true)
        text(if (ml) settings.banner.venueMl else settings.banner.venueEn, 968f, 22f, "#475569")
        return bitmap
    }

    fun saveIdCardPng(
        context: Context,
        participant: ParticipantWithAttendance,
        settings: CampSettings,
        language: AppLanguage
    ): File {
        val bitmap = generateIdCardBitmap(participant, settings, language)
        val file = File(exportDir(context), "MEDCAMP-${participant.registration.registrationId}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file
    }

    fun saveIdCardPdf(
        context: Context,
        participant: ParticipantWithAttendance,
        settings: CampSettings,
        language: AppLanguage
    ): File {
        val bitmap = generateIdCardBitmap(participant, settings, language)
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 points
        val page = doc.startPage(pageInfo)
        val scaled = Bitmap.createScaledBitmap(bitmap, 515, 695, true)
        page.canvas.drawColor(Color.WHITE)
        page.canvas.drawBitmap(scaled, 40f, 40f, null)
        doc.finishPage(page)

        val file = File(exportDir(context), "MEDCAMP-${participant.registration.registrationId}.pdf")
        FileOutputStream(file).use { out ->
            doc.writeTo(out)
        }
        doc.close()
        return file
    }

    fun saveReportPdf(
        context: Context,
        fileNamePrefix: String,
        title: String,
        headers: List<String>,
        rows: List<List<String>>
    ): File {
        val doc = PdfDocument()
        val pageWidth = 842 // Landscape A4
        val pageHeight = 595
        val margin = 32f
        val lineHeight = 20f
        val colWidth = (pageWidth - margin * 2) / headers.size.coerceAtLeast(1)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B57D0")
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 9.5f
        }
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())

        var rowIndex = 0
        var pageNum = 1
        while (rowIndex < rows.size || pageNum == 1) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            canvas.drawText("MEDCAMP — $title", margin, 36f, titlePaint)
            canvas.drawText("Generated: $dateStr · Total rows: ${rows.size}", margin, 54f, cellPaint)

            var y = 82f
            headers.forEachIndexed { idx, h ->
                canvas.drawText(h.take(18), margin + idx * colWidth, y, headerPaint)
            }
            y += 8f
            canvas.drawLine(margin, y, pageWidth - margin, y, Paint().apply { color = Color.LTGRAY })
            y += 16f

            while (rowIndex < rows.size && y < pageHeight - margin) {
                val row = rows[rowIndex]
                row.forEachIndexed { idx, cell ->
                    canvas.drawText(cell.take(20), margin + idx * colWidth, y, cellPaint)
                }
                y += lineHeight
                rowIndex++
            }
            doc.finishPage(page)
            pageNum++
            if (rows.isEmpty()) break
        }

        val file = File(exportDir(context), "${fileNamePrefix}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun saveCsvFile(
        context: Context,
        fileNamePrefix: String,
        headers: List<String>,
        rows: List<List<String>>,
        extension: String = "csv"
    ): File {
        val file = File(exportDir(context), "${fileNamePrefix}_${System.currentTimeMillis()}.$extension")
        FileOutputStream(file).use { out ->
            // UTF-8 BOM for Excel compatibility
            out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            val sb = StringBuilder()
            sb.appendLine(headers.joinToString(",") { csvEscape(it) })
            rows.forEach { row ->
                sb.appendLine(row.joinToString(",") { csvEscape(it) })
            }
            out.write(sb.toString().toByteArray(Charsets.UTF_8))
        }
        return file
    }

    fun csvEscape(input: String): String {
        // Stop spreadsheet apps running registration text as a formula
        val value = if (input.length > 1 && input.first() in "=+-@\t\r") "'$input" else input
        return if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = getUriForFile(context, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun printPdf(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }
}
