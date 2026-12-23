package com.yochanan.pushup

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.Signature
import java.security.interfaces.ECPublicKey
import java.time.LocalDate

/**
 * אישור מאומת: חתימת ECDSA ממפתח במכשיר (Android Keystore, לא ניתן לייצוא).
 * ה-QR מכיל: שם|תאריך|מספר|מפתח ציבורי|חתימה. מי שסורק יכול לאמת
 * שהחתימה תקפה למפתח - תמונה מזויפת לא יכולה לזייף חתימה.
 */
object VerifiedBadge {
    private const val ALIAS = "pushup_signing_key"

    private fun keyPair(): java.security.KeyPair {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.PrivateKeyEntry)?.let {
            return java.security.KeyPair(it.certificate.publicKey, it.privateKey)
        }
        val gen = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore")
        gen.initialize(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_SIGN)
            .setDigests(KeyProperties.DIGEST_SHA256).build())
        return gen.generateKeyPair()
    }

    fun payload(name: String, count: Int, date: LocalDate = LocalDate.now()): String {
        val kp = keyPair()
        val data = "$name|$date|$count"
        val sig = Signature.getInstance("SHA256withECDSA").apply {
            initSign(kp.private); update(data.toByteArray())
        }.sign()
        val pub = Base64.encodeToString((kp.public as ECPublicKey).encoded, Base64.NO_WRAP)
        val sigB64 = Base64.encodeToString(sig, Base64.NO_WRAP)
        return "PUSHUP1|$data|$pub|$sigB64"
    }

    fun badgeBitmap(ctx: Context, name: String, count: Int): Bitmap {
        val bmp = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#0B0F14"))
        val green = Paint().apply { color = Color.parseColor("#00E5A0"); isAntiAlias = true }
        val white = Paint().apply { color = Color.WHITE; isAntiAlias = true; textAlign = Paint.Align.CENTER }
        // וי גדול
        green.style = Paint.Style.STROKE; green.strokeWidth = 36f; green.strokeCap = Paint.Cap.ROUND
        c.drawLine(390f, 300f, 500f, 420f, green); c.drawLine(500f, 420f, 710f, 190f, green)
        white.textSize = 84f; white.typeface = Typeface.DEFAULT_BOLD
        c.drawText("$count שכיבות סמיכה", 540f, 580f, white)
        white.textSize = 52f; white.typeface = Typeface.DEFAULT
        c.drawText(name, 540f, 670f, white)
        c.drawText(LocalDate.now().toString(), 540f, 745f, white)
        // QR לאימות
        val bits = QRCodeWriter().encode(payload(name, count), BarcodeFormat.QR_CODE, 440, 440)
        val qrPaint = Paint().apply { color = Color.WHITE }
        c.drawRect(300f, 820f, 780f, 1300f, qrPaint)
        val black = Paint().apply { color = Color.BLACK }
        for (x in 0 until bits.width) for (y in 0 until bits.height)
            if (bits[x, y]) c.drawRect(320f + x, 840f + y, 321f + x, 841f + y, black)
        return bmp
    }
}
