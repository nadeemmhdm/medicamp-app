package com.medicamp.app.util

import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

/**
 * RFC 6238 / RFC 4226 TOTP implementation (HMAC-SHA1, 6 digits, 30-second period).
 * Compatible with Google Authenticator, Authy, 1Password, and Microsoft Authenticator.
 */
object TotpHelper {

    private const val BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
    private const val TIME_STEP_SECONDS = 30L
    private const val DIGITS = 6

    fun generateSecret(byteLength: Int = 20): String {
        val bytes = ByteArray(byteLength)
        SecureRandom().nextBytes(bytes)
        return encodeBase32(bytes)
    }

    fun buildOtpAuthUri(email: String, secret: String, issuer: String = "MEDICAMP"): String {
        val label = "${issuer}:${email}".replace(" ", "%20")
        return "otpauth://totp/$label?secret=$secret&issuer=$issuer&algorithm=SHA1&digits=6&period=30"
    }

    fun generateCode(secret: String, timeMillis: Long = System.currentTimeMillis()): String {
        val key = decodeBase32(secret)
        val counter = (timeMillis / 1000L) / TIME_STEP_SECONDS
        val data = ByteBuffer.allocate(8).putLong(counter).array()
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(key, "HmacSHA1"))
        val hash = mac.doFinal(data)
        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)
        val mod = 10.0.pow(DIGITS).toInt()
        val otp = binary % mod
        return otp.toString().padStart(DIGITS, '0')
    }

    fun verifyCode(
        secret: String,
        code: String,
        timeMillis: Long = System.currentTimeMillis(),
        windowSteps: Int = 2
    ): Boolean {
        val normalized = code.trim()
        if (normalized.length != DIGITS || !normalized.all { it.isDigit() }) return false
        for (delta in -windowSteps..windowSteps) {
            val checkTime = timeMillis + (delta * TIME_STEP_SECONDS * 1000L)
            if (generateCode(secret, checkTime) == normalized) {
                return true
            }
        }
        return false
    }

    fun remainingSeconds(timeMillis: Long = System.currentTimeMillis()): Int {
        val elapsed = (timeMillis / 1000L) % TIME_STEP_SECONDS
        return (TIME_STEP_SECONDS - elapsed).toInt()
    }

    fun encodeBase32(data: ByteArray): String {
        val out = StringBuilder()
        var buffer = 0
        var bitsLeft = 0
        for (b in data) {
            buffer = (buffer shl 8) or (b.toInt() and 0xFF)
            bitsLeft += 8
            while (bitsLeft >= 5) {
                val index = (buffer shr (bitsLeft - 5)) and 0x1F
                bitsLeft -= 5
                out.append(BASE32_ALPHABET[index])
            }
        }
        if (bitsLeft > 0) {
            val index = (buffer shl (5 - bitsLeft)) and 0x1F
            out.append(BASE32_ALPHABET[index])
        }
        return out.toString()
    }

    fun decodeBase32(input: String): ByteArray {
        val clean = input.uppercase().filter { it in BASE32_ALPHABET }
        val out = ArrayList<Byte>(clean.length * 5 / 8)
        var buffer = 0
        var bitsLeft = 0
        for (ch in clean) {
            val value = BASE32_ALPHABET.indexOf(ch)
            if (value < 0) continue
            buffer = (buffer shl 5) or value
            bitsLeft += 5
            if (bitsLeft >= 8) {
                out.add(((buffer shr (bitsLeft - 8)) and 0xFF).toByte())
                bitsLeft -= 8
            }
        }
        return out.toByteArray()
    }
}
