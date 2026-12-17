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
        val att = participant.attendance
        val width = 800
        val height = 1080
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        // Header Band (Medical Blue)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B57D0")
        }
        canvas.drawRect(0f, 0f, width.toFloat(), 175f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 38f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("MEDICAMP PASS", 44f, 66f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DBEAFE")
            textSize = 22f
        }
        val campTitle = if (language == AppLanguage.ML) settings.banner.titleMl else settings.banner.titleEn
        canvas.drawText(campTitle.take(48), 44f, 108f, subPaint)

        val dateVenue = if (language == AppLanguage.ML) {
            "${settings.banner.dateMl} · ${settings.banner.venueMl}"
        } else {
            "${settings.banner.dateEn} · ${settings.banner.venueEn}"
        }
        subPaint.textSize = 18f
        canvas.drawText(dateVenue.take(58), 44f, 144f, subPaint)

        // QR Code Box
        val payload = QrPayloadParser.buildWebsiteCompatibleQrPayload(
            registrationId = reg.registrationId,
            qrToken = reg.qrToken,
            fullName = reg.fullName,
            selectedDepartments = reg.selectedDepartments
        )
        val qrBitmap = QrBitmapGenerator.generate(payload, 340)
        val qrLeft = (width - 340) / 2f
        val qrTop = 210f
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(
            RectF(qrLeft - 18f, qrTop - 18f, qrLeft + 358f, qrTop + 358f),
            18f,
            18f,
            borderPaint
        )
        canvas.drawBitmap(qrBitmap, qrLeft, qrTop, null)

        // Registration ID
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 18f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("REGISTRATION ID", width / 2f, 615f, labelPaint)

        val idPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 38f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText(reg.registrationId, width / 2f, 662f, idPaint)

        // Divider
        val divPaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 2f
        }
        canvas.drawLine(44f, 695f, width - 44f, 695f, divPaint)

        // Participant Details
        val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 18f
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val deptNames = if (language == AppLanguage.ML) {
            reg.selectedDepartmentNamesMl.ifEmpty { reg.selectedDepartments }
        } else {
            reg.selectedDepartmentNamesEn.ifEmpty { reg.selectedDepartments }
        }.joinToString(" · ")

        val verifiedBg = att.verifiedBloodGroup?.let { "Verified: $it" } ?: "Reg: ${reg.bloodGroup}"

        val rows = listOf(
            "Participant" to "${reg.fullName} (${reg.age} yrs · ${reg.gender})",
            "Mobile & Place" to "${reg.mobile} · ${reg.place}",
            "Clinics (Max 2)" to deptNames,
            "Blood Group & Donor" to "$verifiedBg · Donor: ${reg.bloodDonationWillingness.uppercase()}",
            "Attendance Status" to if (participant.isCampAttended) "CHECKED IN" else "REGISTERED"
        )

        var y = 738f
        for ((k, v) in rows) {
            canvas.drawText(k, 44f, y, keyPaint)
            canvas.drawText(v.take(54), 44f, y + 30f, valPaint)
            y += 66f
        }

        return bitmap
    }

    fun saveIdCardPng(
        context: Context,
        participant: ParticipantWithAttendance,
        settings: CampSettings,
        language: AppLanguage
    ): File {
        val bitmap = generateIdCardBitmap(participant, settings, language)
        val file = File(exportDir(context), "MEDICAMP-${participant.registration.registrationId}.png")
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

        val file = File(exportDir(context), "MEDICAMP-${participant.registration.registrationId}.pdf")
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

            canvas.drawText("MEDICAMP — $title", margin, 36f, titlePaint)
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

    fun csvEscape(value: String): String {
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
