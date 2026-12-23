package com.medicamp.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.medicamp.app.data.model.AppLanguage
import com.medicamp.app.data.model.CampSettings
import com.medicamp.app.data.model.ParticipantWithAttendance
import java.io.File
import java.net.URLEncoder

object WhatsAppHelper {

    fun normalizeIndianWhatsAppNumber(mobile: String): String {
        val digits = mobile.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits"
            digits.length == 12 && digits.startsWith("91") -> digits
            digits.length == 11 && digits.startsWith("0") -> "91${digits.drop(1)}"
            else -> digits
        }
    }

    fun buildConfirmationMessage(
        participant: ParticipantWithAttendance,
        settings: CampSettings,
        language: AppLanguage
    ): String {
        val reg = participant.registration
        return if (language == AppLanguage.ML) {
            """
            നമസ്കാരം ${reg.fullName},
            *MEDCAMP* രജിസ്ട്രേഷൻ സ്ഥിരീകരിച്ചു.
            രജിസ്ട്രേഷൻ ഐഡി: ${reg.registrationId}
            തീയതി: ${settings.banner.dateMl}
            സ്ഥലം: ${settings.banner.venueMl}
            സമയം: ${settings.banner.hoursMl}
            നിർദ്ദേശങ്ങൾ: ${settings.extra.instructionsMl}
            """.trimIndent()
        } else {
            """
            Hello ${reg.fullName},
            Your *MEDCAMP* registration is *confirmed*.
            *Camp:* ${settings.banner.titleEn}
            *Registration ID:* ${reg.registrationId}
            *Age / Gender:* ${reg.age} / ${reg.gender}
            *Place:* ${reg.place}
            Date: ${settings.banner.dateEn}
            Venue: ${settings.banner.venueEn}
            Hours: ${settings.banner.hoursEn}
            _Instructions:_ ${settings.extra.instructionsEn}
            """.trimIndent()
        }
    }

    fun openWhatsAppChat(context: Context, mobile: String, message: String) {
        val waNumber = normalizeIndianWhatsAppNumber(mobile)
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://wa.me/$waNumber?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        context.startActivity(intent)
    }

    fun sharePdfViaWhatsApp(
        context: Context,
        pdfFile: File,
        message: String,
        mobile: String
    ) {
        val uri = PassExportManager.getUriForFile(context, pdfFile)
        val waIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra("jid", "${normalizeIndianWhatsAppNumber(mobile)}@s.whatsapp.net")
            setPackage("com.whatsapp")
        }
        try {
            context.startActivity(waIntent)
        } catch (_: Exception) {
            // WhatsApp not installed or WhatsApp Business used -> fall back to system share sheet
            val chooser = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(chooser, "Share MEDCAMP Pass"))
        }
    }

    fun shareQrViaWhatsApp(context: Context, mobile: String, qr: android.graphics.Bitmap, message: String) {
        val file = File(context.cacheDir, "exports/qr.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { qr.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, PassExportManager.getUriForFile(context, file))
            putExtra(Intent.EXTRA_TEXT, message)
            putExtra("jid", "${normalizeIndianWhatsAppNumber(mobile)}@s.whatsapp.net")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            setPackage("com.whatsapp")
        }
        try {
            context.startActivity(send)
        } catch (_: Exception) {
            send.setPackage(null)
            context.startActivity(Intent.createChooser(send, "Share MEDCAMP QR"))
        }
    }
}
