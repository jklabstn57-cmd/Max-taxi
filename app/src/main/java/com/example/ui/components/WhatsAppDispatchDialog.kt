package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Booking
import com.example.data.model.DindigulLocations
import com.example.data.model.FleetVehicle
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.TextOffWhite
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue
import java.util.Locale

enum class WhatsAppCardLang(val label: String) {
    BILINGUAL("EN + தமிழ்"),
    EN("English"),
    TA("தமிழ்")
}

private enum class WhatsAppRecipient {
    CUSTOMER, DRIVER, ANY
}

fun buildOpenStreetMapUrl(lat: Double, lng: Double): String {
    val latStr = String.format(Locale.US, "%.5f", lat)
    val lngStr = String.format(Locale.US, "%.5f", lng)
    return "https://www.openstreetmap.org/?mlat=$latStr&mlon=$lngStr#map=15/$latStr/$lngStr"
}

fun buildWhatsAppDispatchMessage(
    booking: Booking,
    vehicles: List<FleetVehicle>,
    lang: WhatsAppCardLang
): String {
    val assignedVeh = vehicles.firstOrNull {
        (booking.assignedVehicleId.isNotBlank() && it.id == booking.assignedVehicleId) ||
            (booking.assignedVehicleReg.isNotBlank() && it.regNumber == booking.assignedVehicleReg)
    }
    val presetCoords = DindigulLocations.presets.firstOrNull {
        booking.pickupLocation.contains(it.name, ignoreCase = true)
    }
    val lat = assignedVeh?.latitude ?: presetCoords?.latitude ?: DindigulLocations.CENTER_LAT
    val lng = assignedVeh?.longitude ?: presetCoords?.longitude ?: DindigulLocations.CENTER_LNG
    val mapLabel = assignedVeh?.currentLocationName ?: booking.pickupLocation
    val osmUrl = buildOpenStreetMapUrl(lat, lng)

    val fare = "₹${booking.effectiveFareInr()}"
    val cabEn = if (booking.assignedVehicleReg.isNotBlank()) {
        "${booking.assignedVehicleReg} | ${booking.assignedDriverName} (${booking.assignedDriverMobile})"
    } else {
        "Assigning nearest TN57 Cab"
    }
    val cabTa = if (booking.assignedVehicleReg.isNotBlank()) {
        "${booking.assignedVehicleReg} | ${booking.assignedDriverName} (${booking.assignedDriverMobile})"
    } else {
        "அருகிலுள்ள TN57 வாகனம் ஒதுக்கப்படுகிறது"
    }

    return when (lang) {
        WhatsAppCardLang.EN -> buildString {
            appendLine("🚖 *MAX TRACK CALL TAXI & CAB SERVICE — DINDIGUL*")
            appendLine("_NEXT GENERATION MOBILITY_")
            appendLine("━━━━━━━━━━━━━━━━━━")
            appendLine("🆔 *Booking ID:* ${booking.bookingRef}")
            appendLine("👤 *Customer:* ${booking.customerName} (${booking.customerMobile})")
            appendLine("📍 *Pickup:* ${booking.pickupLocation}")
            appendLine("🏁 *Drop:* ${booking.dropLocation}")
            appendLine("🗓️ *Date & Time:* ${booking.journeyDate} • ${booking.pickupTime}")
            appendLine("🚕 *TN57 Cab & Driver:* $cabEn")
            appendLine("💰 *Estimated Fare:* $fare")
            appendLine("🗺️ *Live Map ($mapLabel):* $osmUrl")
            appendLine("━━━━━━━━━━━━━━━━━━")
            append("📞 24x7 Dispatch: 0451-2 888 777 | 7094888777")
        }
        WhatsAppCardLang.TA -> buildString {
            appendLine("🚖 *MAX TRACK கால் டாக்ஸி — திண்டுக்கல்*")
            appendLine("_அடுத்த தலைமுறை பயண சேவை_")
            appendLine("━━━━━━━━━━━━━━━━━━")
            appendLine("🆔 *முன்பதிவு எண்:* ${booking.bookingRef}")
            appendLine("👤 *வாடிக்கையாளர்:* ${booking.customerName} (${booking.customerMobile})")
            appendLine("📍 *ஏறும் இடம்:* ${booking.pickupLocation}")
            appendLine("🏁 *இறங்கும் இடம்:* ${booking.dropLocation}")
            appendLine("🗓️ *தேதி & நேரம்:* ${booking.journeyDate} • ${booking.pickupTime}")
            appendLine("🚕 *TN57 வாகனம் & ஓட்டுநர்:* $cabTa")
            appendLine("💰 *உத்தேச கட்டணம்:* $fare")
            appendLine("🗺️ *நேரடி மேப்:* $osmUrl")
            appendLine("━━━━━━━━━━━━━━━━━━")
            append("📞 24x7 உதவி எண்: 0451-2 888 777 | 7094888777")
        }
        WhatsAppCardLang.BILINGUAL -> buildString {
            appendLine("🚖 *MAX TRACK CALL TAXI — DINDIGUL / திண்டுக்கல்*")
            appendLine("━━━━━━━━━━━━━━━━━━")
            appendLine("🆔 *Booking ID / முன்பதிவு:* ${booking.bookingRef}")
            appendLine("👤 *Customer / பயணி:* ${booking.customerName} (${booking.customerMobile})")
            appendLine("📍 *Route / வழி:* ${booking.pickupLocation} ➡️ ${booking.dropLocation}")
            appendLine("🗓️ *Schedule / நேரம்:* ${booking.journeyDate} • ${booking.pickupTime}")
            appendLine("🚕 *Cab & Driver / வாகனம்:* $cabEn")
            appendLine("💰 *Fare / கட்டணம்:* $fare")
            appendLine("🗺️ *Live OpenStreetMap:* $osmUrl")
            appendLine("━━━━━━━━━━━━━━━━━━")
            append("📞 24x7 Desk: 0451-2 888 777 | 7094888777")
        }
    }
}

fun launchWhatsAppMessage(context: Context, message: String, rawPhone: String?) {
    val digits = rawPhone?.filter { it.isDigit() }.orEmpty()
    val intl = if (digits.length == 10) "91$digits" else digits
    val encoded = Uri.encode(message)
    val url = if (intl.isNotBlank()) "https://wa.me/$intl?text=$encoded" else "https://wa.me/?text=$encoded"
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.onFailure {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Trip Card"))
    }
}

@Composable
fun WhatsAppDispatchDialog(
    booking: Booking,
    vehicles: List<FleetVehicle>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var cardLang by remember { mutableStateOf(WhatsAppCardLang.BILINGUAL) }
    var recipient by remember { mutableStateOf(WhatsAppRecipient.CUSTOMER) }

    val message = remember(booking, vehicles, cardLang) {
        buildWhatsAppDispatchMessage(booking, vehicles, cardLang)
    }

    val targetPhone = when (recipient) {
        WhatsAppRecipient.CUSTOMER -> booking.customerMobile
        WhatsAppRecipient.DRIVER -> booking.assignedDriverMobile
        WhatsAppRecipient.ANY -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        title = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, tint = Color(0xFF25D366), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.whatsappCardTitle,
                        style = MaterialTheme.typography.titleMedium.copy(color = Color(0xFF25D366), fontWeight = FontWeight.Bold)
                    )
                }
                Text(
                    text = "${booking.bookingRef} • ${booking.pickupLocation} → ${booking.dropLocation}",
                    style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("whatsapp_dispatch_dialog"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Card Language", style = MaterialTheme.typography.labelSmall.copy(color = TextSilverBlue))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WhatsAppCardLang.entries.forEach { lang ->
                        val sel = cardLang == lang
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { cardLang = lang },
                            color = if (sel) MaxGold else GlassSurfaceElevated,
                            border = BorderStroke(0.8.dp, if (sel) MaxGold else ElectricCyan.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = lang.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (sel) MidnightNavy else TextPureWhite,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Text("Send Directly To", style = MaterialTheme.typography.labelSmall.copy(color = TextSilverBlue))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val options = buildList {
                        add(WhatsAppRecipient.CUSTOMER to "Customer (${booking.customerMobile})")
                        if (booking.assignedDriverMobile.isNotBlank()) {
                            add(WhatsAppRecipient.DRIVER to "Driver (${booking.assignedDriverMobile})")
                        }
                        add(WhatsAppRecipient.ANY to "Choose Contact")
                    }
                    options.forEach { (rec, lbl) ->
                        val sel = recipient == rec
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { recipient = rec },
                            color = if (sel) StatusGreen else GlassSurfaceElevated,
                            border = BorderStroke(0.8.dp, StatusGreen.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (sel) MidnightNavy else TextPureWhite,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Surface(
                    color = GlassSurfaceElevated,
                    border = BorderStroke(1.dp, Color(0xFF25D366).copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite, fontSize = 11.5.sp, lineHeight = 16.sp),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("MAX TRACK Trip Card", message))
                        Toast.makeText(context, "Trip card copied", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("COPY", color = ElectricCyan)
                }
                TextButton(
                    onClick = {
                        launchWhatsAppMessage(context, message, targetPhone)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("open_whatsapp_dispatch_confirm")
                ) {
                    Text(strings.openWhatsAppCta, color = Color(0xFF25D366), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.closeCta, color = TextSilverBlue)
            }
        }
    )
}
