package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.widget.Toast
import androidx.camera.core.ImageProxy
import androidx.core.content.FileProvider
import com.example.data.RestaurantBranch
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream

object QrCodeUtils {

    const val DEFAULT_WEB_BASE_URL =
        "https://ais-pre-nok33s47udblkkjzmormvb-1063280901067.asia-east1.run.app"

    fun generateQrBitmap(
        content: String,
        sizePx: Int = 512,
        foregroundColor: Int = Color.parseColor("#24140B"),
        backgroundColor: Int = Color.parseColor("#FFFFFF")
    ): Bitmap? {
        if (content.isBlank()) return null
        return try {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 2,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            // Encode unscaled logical matrix so each QR module can be drawn cleanly rounded
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
            val cols = matrix.width
            val rows = matrix.height
            val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(backgroundColor)

            val cellSize = sizePx.toFloat() / cols.coerceAtLeast(rows).toFloat()
            val dotRadius = cellSize * 0.42f
            val inset = cellSize * 0.04f
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = foregroundColor }

            for (y in 0 until rows) {
                for (x in 0 until cols) {
                    if (matrix.get(x, y)) {
                        val l = x * cellSize + inset
                        val t = y * cellSize + inset
                        val r = (x + 1) * cellSize - inset
                        val b = (y + 1) * cellSize - inset
                        canvas.drawRoundRect(RectF(l, t, r, b), dotRadius, dotRadius, dotPaint)
                    }
                }
            }
            out
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Builds a universal HTTPS link that any smartphone camera or browser (iOS/Android/desktop)
     * can scan and open. Also parsed by this Android app when opened directly.
     */
    fun buildUniversalTableLink(
        tableNumber: Int,
        branch: RestaurantBranch = RestaurantBranch.VESU,
        baseUrl: String = DEFAULT_WEB_BASE_URL
    ): String {
        val safeBase = baseUrl.trim().trimEnd('/').ifBlank { DEFAULT_WEB_BASE_URL }
        val normalized = if (safeBase.startsWith("http://") || safeBase.startsWith("https://")) {
            safeBase
        } else {
            "https://$safeBase"
        }
        val separator = if (normalized.contains("?")) "&" else "?"
        return "${normalized}${separator}branch=${branch.name.lowercase()}&table=$tableNumber"
    }

    fun buildTableDeepLink(
        tableNumber: Int,
        branch: RestaurantBranch = RestaurantBranch.VESU
    ): String = "geetarestaurant://table/$tableNumber?branch=${branch.name.lowercase()}"

    /**
     * Generates a print-ready, luxury brown-and-gold branded QR card PNG suitable for sharing
     * via WhatsApp, SMS, email, or printing as table stands.
     */
    fun generateBrandedTableQrBitmap(
        tableNumber: Int,
        content: String,
        branch: RestaurantBranch = RestaurantBranch.VESU,
        qrSizePx: Int = 600
    ): Bitmap? {
        val qrBitmap = generateQrBitmap(content, sizePx = qrSizePx) ?: return null
        val width = 840
        val height = 1040
        return try {
            val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)

            // Sunlit silk-sandalwood card background with soft sculpted curves
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFEFB") }
            canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 72f, 72f, bgPaint)

            // Outer brushed antique-brass hairline border
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#C89328")
                style = Paint.Style.STROKE
                strokeWidth = 8f
            }
            canvas.drawRoundRect(RectF(18f, 18f, width - 18f, height - 18f), 64f, 64f, borderPaint)

            // Header prestigious rosewood-teak crown banner
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#5C2F14") }
            canvas.drawRoundRect(RectF(42f, 42f, width - 42f, 206f), 56f, 56f, headerPaint)

            // Draw exact GEETHA wordmark: G, 1st E, T, H, A in bright cobalt blue; 2nd E in signboard yellow
            val blueHex = Color.parseColor("#72BAFF")
            val yellowHex = Color.parseColor("#FFCA28")
            val lh = 46f
            val lsw = lh * 0.19f
            val lhalf = lsw / 2f
            val markTotalW = lh * 7.2f
            val ox = (width - markTotalW) / 2f
            val oy = 68f

            val strokeBlue = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = blueHex
                style = Paint.Style.STROKE
                strokeWidth = lsw
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val fillBlue = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blueHex }
            val fillYellow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = yellowHex }

            // G
            val gPath = android.graphics.Path().apply {
                moveTo(ox + 1.18f * lh - lhalf, oy + lhalf + lh * 0.08f)
                lineTo(ox + lhalf + lh * 0.24f, oy + lhalf)
                cubicTo(ox + lhalf, oy + lhalf, ox + lhalf, oy + lhalf + lh * 0.12f, ox + lhalf, oy + lh * 0.50f)
                cubicTo(ox + lhalf, oy + lh - lhalf - lh * 0.12f, ox + lhalf, oy + lh - lhalf, ox + lhalf + lh * 0.24f, oy + lh - lhalf)
                lineTo(ox + 1.18f * lh - lhalf - lh * 0.14f, oy + lh - lhalf)
                cubicTo(ox + 1.18f * lh - lhalf, oy + lh - lhalf, ox + 1.18f * lh - lhalf, oy + lh - lhalf - lh * 0.10f, ox + 1.18f * lh - lhalf, oy + lh * 0.56f)
                lineTo(ox + lhalf + lh * 0.54f, oy + lh * 0.56f)
            }
            canvas.drawPath(gPath, strokeBlue)

            fun drawQrThreeBarE(sx: Float, ew: Float, paint: Paint) {
                val barH = lsw * 0.92f
                val r = barH / 2f
                listOf(oy, oy + (lh - barH) / 2f, oy + lh - barH).forEach { yPos ->
                    canvas.drawRoundRect(RectF(sx, yPos, sx + ew, yPos + barH), r, r, paint)
                }
            }
            drawQrThreeBarE(ox + 1.38f * lh, 0.92f * lh, fillBlue)   // 1st E: Blue
            drawQrThreeBarE(ox + 2.54f * lh, 0.92f * lh, fillYellow) // 2nd E: Yellow

            // T
            val tL = ox + 3.68f * lh + lhalf
            val tR = ox + 4.74f * lh - lhalf
            val tM = (tL + tR) / 2f
            canvas.drawLine(tL, oy + lhalf, tR, oy + lhalf, strokeBlue)
            canvas.drawLine(tM, oy + lhalf, tM, oy + lh - lhalf, strokeBlue)

            // H
            val hL = ox + 4.94f * lh + lhalf
            val hR = ox + 5.96f * lh - lhalf
            canvas.drawLine(hL, oy + lhalf, hL, oy + lh - lhalf, strokeBlue)
            canvas.drawLine(hR, oy + lhalf, hR, oy + lh - lhalf, strokeBlue)
            canvas.drawLine(hL, oy + lh * 0.50f, hR, oy + lh * 0.50f, strokeBlue)

            // A (crossbar-less chevron)
            val aL = ox + 6.16f * lh + lhalf
            val aR = ox + 7.18f * lh - lhalf
            val aM = (aL + aR) / 2f
            val aPath = android.graphics.Path().apply {
                moveTo(aL, oy + lh - lhalf)
                lineTo(aM, oy + lhalf)
                lineTo(aR, oy + lh - lhalf)
            }
            canvas.drawPath(aPath, strokeBlue)

            val restPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = yellowHex
                textAlign = Paint.Align.CENTER
                textSize = 26f
                letterSpacing = 0.22f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText("RESTAURANT", width / 2f, 150f, restPaint)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F5ECE1")
                textAlign = Paint.Align.CENTER
                textSize = 22f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            canvas.drawText(
                "${branch.label.uppercase()} BRANCH  •  100% PURE VEG  •  TABLE $tableNumber",
                width / 2f,
                186f,
                subPaint
            )

            // Clean white QR container so all camera scanners read reliably
            val qrPad = 32f
            val qrLeft = (width - qrSizePx) / 2f
            val qrTop = 246f
            val qrBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(
                RectF(qrLeft - qrPad, qrTop - qrPad, qrLeft + qrSizePx + qrPad, qrTop + qrSizePx + qrPad),
                48f,
                48f,
                qrBoxPaint
            )
            canvas.drawBitmap(qrBitmap, qrLeft, qrTop, null)

            // Footer callout
            val ctaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#472716")
                textAlign = Paint.Align.CENTER
                textSize = 32f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText("Scan to View Menu & Order", width / 2f, 938f, ctaPaint)

            val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6B5141")
                textAlign = Paint.Align.CENTER
                textSize = 22f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            canvas.drawText("Works with Android, iPhone & any camera browser", width / 2f, 982f, hintPaint)

            qrBitmap.recycle()
            out
        } catch (_: Exception) {
            qrBitmap
        }
    }

    fun shareQrCard(
        context: Context,
        tableNumber: Int,
        link: String,
        bitmap: Bitmap
    ) {
        try {
            val dir = File(context.cacheDir, "shared_qr").apply { mkdirs() }
            val file = File(dir, "geetha_table_${tableNumber}_qr.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "Geetha Restaurant — Table $tableNumber QR Menu"
                )
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Scan this QR code or open the link for Geetha Restaurant (Table $tableNumber):\n$link"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(shareIntent, "Share Table $tableNumber QR Code")
            )
        } catch (_: Exception) {
            // Fallback to plain-text link share if file provider fails
            val textIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Geetha Restaurant (Table $tableNumber) Menu Link:\n$link"
                )
            }
            try {
                context.startActivity(Intent.createChooser(textIntent, "Share Table $tableNumber Link"))
            } catch (_: Exception) {
                Toast.makeText(context, "Unable to open share menu on this device.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun buildUpiPaymentUri(grandTotalInr: Int, tableNumber: Int): String {
        val note = "Geetha Restaurant Table $tableNumber".replace(" ", "%20")
        return "upi://pay?pa=geetarestaurant@upi&pn=Geetha%20Restaurant&am=$grandTotalInr&cu=INR&tn=$note"
    }

    fun parseTableNumber(rawPayload: String?): Int? {
        if (rawPayload.isNullOrBlank()) return null
        val trimmed = rawPayload.trim()
        val uriMatch = Regex("""geetarestaurant://table/(\d+)""", RegexOption.IGNORE_CASE)
            .find(trimmed)
        if (uriMatch != null) {
            return uriMatch.groupValues[1].toIntOrNull()?.takeIf { it in 1..12 }
        }
        val queryMatch = Regex("""table[=:/\-_\s]*(\d+)""", RegexOption.IGNORE_CASE)
            .find(trimmed)
        if (queryMatch != null) {
            return queryMatch.groupValues[1].toIntOrNull()?.takeIf { it in 1..12 }
        }
        return trimmed.toIntOrNull()?.takeIf { it in 1..12 }
    }

    fun parseBranch(rawPayload: String?): RestaurantBranch? {
        if (rawPayload.isNullOrBlank()) return null
        val match = Regex("""branch[=:/\-_\s]*(vesu|bhatar)""", RegexOption.IGNORE_CASE)
            .find(rawPayload)
        if (match != null) {
            return RestaurantBranch.fromRaw(match.groupValues[1])
        }
        return when {
            rawPayload.contains("bhatar", ignoreCase = true) -> RestaurantBranch.BHATAR
            rawPayload.contains("vesu", ignoreCase = true) -> RestaurantBranch.VESU
            else -> null
        }
    }

    private val reader by lazy {
        MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                    DecodeHintType.TRY_HARDER to true
                )
            )
        }
    }

    fun decodeQrFromImageProxy(imageProxy: ImageProxy): String? {
        val yPlane = imageProxy.planes.firstOrNull() ?: return null
        val buffer = yPlane.buffer
        val data = ByteArray(buffer.remaining())
        buffer.get(data)
        val source = PlanarYUVLuminanceSource(
            data,
            imageProxy.width,
            imageProxy.height,
            0,
            0,
            imageProxy.width,
            imageProxy.height,
            false
        )
        return try {
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            reader.decodeWithState(bitmap).text
        } catch (_: Exception) {
            null
        } finally {
            reader.reset()
        }
    }
}
