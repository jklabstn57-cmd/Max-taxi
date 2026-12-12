package com.example.data.model

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import kotlin.math.roundToInt

data class OwnerPaymentMasterConfig(
    val advancePercent: Int = 25,
    val requireAdvanceBeforeRide: Boolean = true,
    val upiId: String = "jkrd999444@okicici",
    val merchantName: String = "MAX TRACK CALL TAXI",
    val qrImagePath: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class AdvanceFareBreakdown(
    val totalFareInr: Int,
    val advancePercent: Int,
    val advanceAmountInr: Int,
    val balanceAfterRideInr: Int
)

enum class BookingAdvanceStatus {
    PAID,
    PENDING
}

data class ParsedAdvancePayment(
    val status: BookingAdvanceStatus,
    val advanceAmountInr: Int,
    val balanceAfterRideInr: Int,
    val utrRef: String,
    val explicitlyTagged: Boolean
)

data class BookingPaymentVerification(
    val status: BookingAdvanceStatus,
    val advanceAmountInr: Int,
    val utrRef: String = "",
    val verifiedAtMillis: Long = System.currentTimeMillis()
)

object OwnerPaymentMasterEngine {
    val DEFAULT_CONFIG = OwnerPaymentMasterConfig()

    private val PAY_TAG_REGEX = Regex(
        "\\[PAY:(PAID|PEND)\\|ADV:(\\d+)(?:\\|UTR:([A-Za-z0-9_-]+))?]",
        RegexOption.IGNORE_CASE
    )

    fun sanitizeConfig(raw: OwnerPaymentMasterConfig): OwnerPaymentMasterConfig {
        return OwnerPaymentMasterConfig(
            advancePercent = raw.advancePercent.coerceIn(0, 100),
            requireAdvanceBeforeRide = raw.requireAdvanceBeforeRide,
            upiId = raw.upiId.trim().take(80).ifBlank { DEFAULT_CONFIG.upiId },
            merchantName = raw.merchantName.trim().take(60).ifBlank { DEFAULT_CONFIG.merchantName },
            qrImagePath = raw.qrImagePath?.takeIf { it.isNotBlank() },
            updatedAtMillis = if (raw.updatedAtMillis > 0L) raw.updatedAtMillis else System.currentTimeMillis()
        )
    }

    fun computeAdvanceBreakdown(
        totalFareInr: Int,
        config: OwnerPaymentMasterConfig = OwnerPaymentMasterStore.activeConfigFlow.value
    ): AdvanceFareBreakdown {
        val safeTotal = totalFareInr.coerceAtLeast(0)
        val pct = config.advancePercent.coerceIn(0, 100)
        val advance = ((safeTotal * pct) / 100.0).roundToInt()
        val balance = (safeTotal - advance).coerceAtLeast(0)
        return AdvanceFareBreakdown(
            totalFareInr = safeTotal,
            advancePercent = pct,
            advanceAmountInr = advance,
            balanceAfterRideInr = balance
        )
    }

    fun buildUpiPaymentUri(
        upiId: String,
        merchantName: String,
        amountInr: Int,
        bookingRef: String? = null,
        note: String? = null
    ): String {
        val pa = URLEncoder.encode(upiId.trim().ifBlank { DEFAULT_CONFIG.upiId }, "UTF-8")
        val pn = URLEncoder.encode(merchantName.trim().ifBlank { DEFAULT_CONFIG.merchantName }, "UTF-8")
        val am = String.format(java.util.Locale.US, "%.2f", amountInr.coerceAtLeast(1).toDouble())
        val tr = if (!bookingRef.isNullOrBlank()) "&tr=${URLEncoder.encode(bookingRef, "UTF-8")}" else ""
        val tnText = note ?: "MAX TRACK Cab Advance${if (!bookingRef.isNullOrBlank()) " $bookingRef" else ""}"
        val tn = URLEncoder.encode(tnText, "UTF-8")
        return "upi://pay?pa=$pa&pn=$pn&am=$am&cu=INR$tr&tn=$tn"
    }

    fun buildAdvancePaymentTag(
        paid: Boolean,
        advanceAmountInr: Int,
        utrRef: String = ""
    ): String {
        val adv = advanceAmountInr.coerceAtLeast(0)
        val cleanUtr = utrRef.trim().replace(Regex("[^A-Za-z0-9_-]"), "").take(22)
        return if (paid) {
            if (cleanUtr.isNotEmpty()) "[PAY:PAID|ADV:$adv|UTR:$cleanUtr]" else "[PAY:PAID|ADV:$adv]"
        } else {
            "[PAY:PEND|ADV:$adv]"
        }
    }

    fun parseAdvancePaymentInfo(
        booking: Booking,
        config: OwnerPaymentMasterConfig = OwnerPaymentMasterStore.activeConfigFlow.value,
        verifications: Map<String, BookingPaymentVerification> = OwnerPaymentMasterStore.verificationsFlow.value
    ): ParsedAdvancePayment {
        val totalFare = booking.effectiveFareInr().toInt().coerceAtLeast(0)
        val override = verifications[booking.bookingRef]
        if (override != null) {
            val adv = override.advanceAmountInr.coerceIn(0, totalFare)
            return ParsedAdvancePayment(
                status = override.status,
                advanceAmountInr = adv,
                balanceAfterRideInr = (totalFare - adv).coerceAtLeast(0),
                utrRef = override.utrRef,
                explicitlyTagged = true
            )
        }

        val match = PAY_TAG_REGEX.find(booking.notes)
        if (match != null) {
            val status = if (match.groupValues[1].equals("PAID", ignoreCase = true)) {
                BookingAdvanceStatus.PAID
            } else {
                BookingAdvanceStatus.PENDING
            }
            val adv = (match.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, totalFare)
            val utr = match.groupValues.getOrElse(3) { "" }
            return ParsedAdvancePayment(
                status = status,
                advanceAmountInr = adv,
                balanceAfterRideInr = (totalFare - adv).coerceAtLeast(0),
                utrRef = utr,
                explicitlyTagged = true
            )
        }

        val breakdown = computeAdvanceBreakdown(totalFare, config)
        return ParsedAdvancePayment(
            status = BookingAdvanceStatus.PENDING,
            advanceAmountInr = breakdown.advanceAmountInr,
            balanceAfterRideInr = breakdown.balanceAfterRideInr,
            utrRef = "",
            explicitlyTagged = false
        )
    }

    fun buildDeterministicQrMatrix(seedText: String): Array<BooleanArray> {
        val size = 21
        val grid = Array(size) { BooleanArray(size) }

        fun placeFinder(row0: Int, col0: Int) {
            for (r in 0 until 7) {
                for (c in 0 until 7) {
                    val isBorder = r == 0 || r == 6 || c == 0 || c == 6
                    val isCore = r in 2..4 && c in 2..4
                    grid[row0 + r][col0 + c] = isBorder || isCore
                }
            }
        }

        placeFinder(0, 0)
        placeFinder(0, size - 7)
        placeFinder(size - 7, 0)

        for (i in 8 until size - 8) {
            grid[6][i] = i % 2 == 0
            grid[i][6] = i % 2 == 0
        }

        var hash = 2166136261L
        for (ch in seedText) {
            hash = (hash xor ch.code.toLong()) * 16777619L and 0xFFFFFFFFL
        }

        for (r in 0 until size) {
            for (c in 0 until size) {
                val inTopLeft = r < 8 && c < 8
                val inTopRight = r < 8 && c >= size - 8
                val inBottomLeft = r >= size - 8 && c < 8
                val onTiming = r == 6 || c == 6
                if (inTopLeft || inTopRight || inBottomLeft || onTiming) continue
                hash = (hash xor ((r * 31 + c * 17).toLong() and 0xFFL)) * 16777619L and 0xFFFFFFFFL
                grid[r][c] = (hash and 1L) == 1L
            }
        }
        return grid
    }
}

object OwnerPaymentMasterStore {
    private const val PREFS_NAME = "maxtrack_owner_payment_prefs"
    private const val KEY_CONFIG_JSON = "owner_payment_master_json"
    private const val KEY_VERIFICATIONS_JSON = "booking_payment_verifications_json"

    private val _activeConfigFlow = MutableStateFlow(OwnerPaymentMasterConfig())
    val activeConfigFlow: StateFlow<OwnerPaymentMasterConfig> = _activeConfigFlow.asStateFlow()

    private val _verificationsFlow = MutableStateFlow<Map<String, BookingPaymentVerification>>(emptyMap())
    val verificationsFlow: StateFlow<Map<String, BookingPaymentVerification>> = _verificationsFlow.asStateFlow()

    fun init(context: Context): OwnerPaymentMasterConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawCfg = prefs.getString(KEY_CONFIG_JSON, null)
        val loadedCfg = if (!rawCfg.isNullOrBlank()) {
            runCatching {
                val obj = JSONObject(rawCfg)
                OwnerPaymentMasterEngine.sanitizeConfig(
                    OwnerPaymentMasterConfig(
                        advancePercent = obj.optInt("advancePercent", 25),
                        requireAdvanceBeforeRide = obj.optBoolean("requireAdvanceBeforeRide", true),
                        upiId = obj.optString("upiId", OwnerPaymentMasterEngine.DEFAULT_CONFIG.upiId),
                        merchantName = obj.optString("merchantName", OwnerPaymentMasterEngine.DEFAULT_CONFIG.merchantName),
                        qrImagePath = obj.optString("qrImagePath", "").takeIf { path ->
                            path.isNotBlank() && File(path).exists()
                        },
                        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                )
            }.getOrDefault(OwnerPaymentMasterConfig())
        } else {
            OwnerPaymentMasterConfig()
        }
        _activeConfigFlow.value = loadedCfg

        val rawVer = prefs.getString(KEY_VERIFICATIONS_JSON, null)
        if (!rawVer.isNullOrBlank()) {
            val map = runCatching {
                val obj = JSONObject(rawVer)
                val out = mutableMapOf<String, BookingPaymentVerification>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val ref = keys.next()
                    val item = obj.optJSONObject(ref) ?: continue
                    val st = if (item.optString("status") == BookingAdvanceStatus.PAID.name) {
                        BookingAdvanceStatus.PAID
                    } else {
                        BookingAdvanceStatus.PENDING
                    }
                    out[ref] = BookingPaymentVerification(
                        status = st,
                        advanceAmountInr = item.optInt("advanceAmountInr", 0),
                        utrRef = item.optString("utrRef", ""),
                        verifiedAtMillis = item.optLong("verifiedAtMillis", System.currentTimeMillis())
                    )
                }
                out.toMap()
            }.getOrDefault(emptyMap())
            _verificationsFlow.value = map
        }

        return loadedCfg
    }

    fun saveConfig(context: Context?, config: OwnerPaymentMasterConfig): OwnerPaymentMasterConfig {
        val clean = OwnerPaymentMasterEngine.sanitizeConfig(
            config.copy(updatedAtMillis = System.currentTimeMillis())
        )
        _activeConfigFlow.value = clean
        if (context != null) {
            runCatching {
                val obj = JSONObject().apply {
                    put("advancePercent", clean.advancePercent)
                    put("requireAdvanceBeforeRide", clean.requireAdvanceBeforeRide)
                    put("upiId", clean.upiId)
                    put("merchantName", clean.merchantName)
                    put("qrImagePath", clean.qrImagePath ?: "")
                    put("updatedAtMillis", clean.updatedAtMillis)
                }
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_CONFIG_JSON, obj.toString())
                    .apply()
            }
        }
        return clean
    }

    fun updateInMemoryConfig(config: OwnerPaymentMasterConfig): OwnerPaymentMasterConfig {
        val clean = OwnerPaymentMasterEngine.sanitizeConfig(config)
        _activeConfigFlow.value = clean
        return clean
    }

    fun markBookingPaymentVerified(
        context: Context?,
        bookingRef: String,
        advanceAmountInr: Int,
        utrRef: String = ""
    ) {
        val next = _verificationsFlow.value.toMutableMap()
        next[bookingRef] = BookingPaymentVerification(
            status = BookingAdvanceStatus.PAID,
            advanceAmountInr = advanceAmountInr.coerceAtLeast(0),
            utrRef = utrRef.trim().take(22),
            verifiedAtMillis = System.currentTimeMillis()
        )
        _verificationsFlow.value = next.toMap()
        if (context != null) {
            runCatching {
                val root = JSONObject()
                next.forEach { (k, v) ->
                    root.put(k, JSONObject().apply {
                        put("status", v.status.name)
                        put("advanceAmountInr", v.advanceAmountInr)
                        put("utrRef", v.utrRef)
                        put("verifiedAtMillis", v.verifiedAtMillis)
                    })
                }
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_VERIFICATIONS_JSON, root.toString())
                    .apply()
            }
        }
    }

    /**
     * Copies a zero-permission Photo Picker image URI into app-private storage as PNG
     * so no storage permission is ever required.
     */
    fun savePickedQrImage(context: Context, uri: Uri): String? {
        return runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / sample > 720) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
                ?: return null
            val outFile = File(context.filesDir, "maxtrack_company_qr.png")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 92, fos)
            }
            outFile.absolutePath
        }.getOrNull()
    }
}
