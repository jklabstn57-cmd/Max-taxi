package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.FleetVehicle
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.MaxTrackWordmark
import com.example.ui.components.StatusBadge
import com.example.ui.components.WhatsAppDispatchDialog
import com.example.ui.components.dialPhoneNumber
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusCyanBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.TextOffWhite
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue

private enum class TripFilterTab {
    ALL, UPCOMING, ACTIVE, COMPLETED, CANCELLED;

    fun label(strings: AppStrings): String = when (this) {
        ALL -> strings.filterAll
        UPCOMING -> strings.filterUpcoming
        ACTIVE -> strings.filterActive
        COMPLETED -> strings.filterCompleted
        CANCELLED -> strings.filterCancelled
    }
}

@Composable
fun MyTripsScreen(
    bookings: List<Booking>,
    vehicles: List<FleetVehicle> = emptyList(),
    onCancelBooking: (Booking) -> Unit,
    onTrackTrip: (Booking) -> Unit,
    onBookNewClick: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var selectedFilter by remember { mutableStateOf(TripFilterTab.ALL) }
    var invoiceBooking by remember { mutableStateOf<Booking?>(null) }
    var whatsAppBooking by remember { mutableStateOf<Booking?>(null) }

    val filteredBookings = remember(bookings, selectedFilter) {
        when (selectedFilter) {
            TripFilterTab.ALL -> bookings
            TripFilterTab.UPCOMING -> bookings.filter {
                val s = it.resolvedStatus()
                s == BookingStatus.PENDING || s == BookingStatus.ASSIGNED
            }
            TripFilterTab.ACTIVE -> bookings.filter { it.resolvedStatus() == BookingStatus.ACTIVE }
            TripFilterTab.COMPLETED -> bookings.filter { it.resolvedStatus() == BookingStatus.COMPLETED }
            TripFilterTab.CANCELLED -> bookings.filter { it.resolvedStatus() == BookingStatus.CANCELLED }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.tripsHeaderSubtitle,
                        style = MaterialTheme.typography.labelSmall.copy(color = MaxGold)
                    )
                    Text(
                        text = "${strings.tripsHeaderTitle} (${bookings.size})",
                        style = MaterialTheme.typography.headlineMedium.copy(color = TextPureWhite)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TripFilterTab.entries.forEach { tab ->
                    val selected = selectedFilter == tab
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedFilter = tab }
                            .testTag("trips_filter_${tab.name.lowercase()}"),
                        shape = RoundedCornerShape(50),
                        color = if (selected) MaxGold else MidnightNavy.copy(alpha = 0.72f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaxGold else ElectricCyan.copy(alpha = 0.4f)
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label(strings),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected) MidnightNavy else TextPureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (filteredBookings.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = strings.noTripsTitle,
                            style = MaterialTheme.typography.titleMedium.copy(color = TextPureWhite)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = strings.noTripsSubtitle,
                            style = MaterialTheme.typography.bodyMedium.copy(color = TextSilverBlue)
                        )
                        Spacer(Modifier.height(16.dp))
                        GoldGradientButton(
                            text = strings.bookACabCta,
                            onClick = onBookNewClick,
                            modifier = Modifier.width(200.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(filteredBookings, key = { it.id.ifBlank { it.bookingRef } }) { booking ->
                        TripCard(
                            booking = booking,
                            onCallDriver = { mobile -> dialPhoneNumber(context, mobile) },
                            onTrack = { onTrackTrip(booking) },
                            onViewInvoice = { invoiceBooking = booking },
                            onWhatsAppCard = { whatsAppBooking = booking },
                            onCancel = { onCancelBooking(booking) }
                        )
                    }
                }
            }
        }
    }

    if (invoiceBooking != null) {
        PrintableInvoiceDialog(
            booking = invoiceBooking!!,
            onDismiss = { invoiceBooking = null }
        )
    }

    if (whatsAppBooking != null) {
        WhatsAppDispatchDialog(
            booking = whatsAppBooking!!,
            vehicles = vehicles,
            onDismiss = { whatsAppBooking = null }
        )
    }
}

@Composable
private fun TripCard(
    booking: Booking,
    onCallDriver: (String) -> Unit,
    onTrack: () -> Unit,
    onViewInvoice: () -> Unit,
    onWhatsAppCard: () -> Unit,
    onCancel: () -> Unit
) {
    val strings = LocalAppStrings.current
    val status = booking.resolvedStatus()
    val (statusLabel, statusColor, statusBg) = when (status) {
        BookingStatus.PENDING -> Triple(strings.statusPending, StatusAmber, StatusAmberBg)
        BookingStatus.ASSIGNED -> Triple(strings.statusAssigned, ElectricCyan, StatusCyanBg)
        BookingStatus.ACTIVE -> Triple(strings.statusActive, StatusRed, StatusRedBg)
        BookingStatus.COMPLETED -> Triple(strings.statusCompleted, StatusGreen, StatusGreenBg)
        BookingStatus.CANCELLED -> Triple(strings.statusCancelled, TextSilverBlue, MidnightNavy.copy(alpha = 0.7f))
    }

    GlassCard(
        goldAccent = status == BookingStatus.ACTIVE || status == BookingStatus.ASSIGNED,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trip_card_${booking.bookingRef}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = booking.bookingRef,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = MaxGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
                Text(
                    text = "${booking.resolvedTripType().displayName} • ${booking.resolvedVehicleCategory().displayName}",
                    style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan)
                )
            }
            StatusBadge(label = statusLabel, color = statusColor, backgroundColor = statusBg)
        }

        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.Top) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(StatusGreen)
                )
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(22.dp)
                        .background(ElectricCyan.copy(alpha = 0.5f))
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(MaxGold)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = booking.pickupLocation,
                    style = MaterialTheme.typography.titleSmall.copy(color = TextPureWhite),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = booking.dropLocation,
                    style = MaterialTheme.typography.titleSmall.copy(color = TextOffWhite),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "₹${booking.effectiveFareInr()}",
                    style = MaterialTheme.typography.headlineMedium.copy(color = MaxGold)
                )
                Text(
                    text = "${booking.estimatedDistanceKm.toInt()} km",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${booking.journeyDate} • ${booking.pickupTime}",
                style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
            )
            Text(
                text = "${booking.customerName} (${booking.passengerCount} Pax)",
                style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (status == BookingStatus.ACTIVE) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Trip Progress: ${booking.progressPercent}%",
                    style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                )
                Text(
                    text = "ETA ${booking.etaMinutes} mins",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaxGold)
                )
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { (booking.progressPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = MaxGold,
                trackColor = MidnightNavy
            )
        }

        if (booking.assignedVehicleReg.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Surface(
                color = MidnightNavy.copy(alpha = 0.72f),
                border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsCar,
                        contentDescription = null,
                        tint = MaxGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = booking.assignedVehicleReg,
                            style = MaterialTheme.typography.titleSmall.copy(color = MaxGold)
                        )
                        Text(
                            text = "${booking.assignedDriverName} • ${booking.assignedDriverMobile}",
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (booking.assignedDriverMobile.isNotBlank()) {
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable { onCallDriver(booking.assignedDriverMobile) }
                                .testTag("call_driver_${booking.bookingRef}"),
                            color = StatusGreenBg,
                            border = BorderStroke(1.dp, StatusGreen),
                            shape = CircleShape
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = strings.callDriverCta,
                                    tint = StatusGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (status == BookingStatus.ACTIVE || status == BookingStatus.ASSIGNED) {
                OutlinedButton(
                    onClick = onTrack,
                    border = BorderStroke(1.dp, ElectricCyan),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.liveTrackCta, color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = onViewInvoice,
                border = BorderStroke(1.dp, MaxGold.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("invoice_button_${booking.bookingRef}")
            ) {
                Icon(Icons.Rounded.Print, contentDescription = null, tint = MaxGold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.invoiceCta, color = MaxGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            if (status == BookingStatus.PENDING || status == BookingStatus.ASSIGNED) {
                OutlinedButton(
                    onClick = onCancel,
                    border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("cancel_trip_${booking.bookingRef}")
                ) {
                    Icon(Icons.Rounded.Cancel, contentDescription = strings.cancelCta, tint = StatusRed, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (status != BookingStatus.CANCELLED) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onWhatsAppCard,
                border = BorderStroke(1.dp, Color(0xFF25D366)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("trip_whatsapp_${booking.bookingRef}")
            ) {
                Icon(Icons.Rounded.Chat, contentDescription = strings.whatsappCardCta, tint = Color(0xFF25D366), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.whatsappCardCta, color = Color(0xFF25D366), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun PrintableInvoiceDialog(
    booking: Booking,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val totalFare = booking.effectiveFareInr()
    val basePortion = (totalFare * 0.82).toLong()
    val servicePortion = totalFare - basePortion

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        title = {
            Column {
                MaxTrackWordmark(fontSize = 18.sp)
                Text(
                    text = "TRIP TAX INVOICE • DINDIGUL",
                    style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = GlassSurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaxGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        InvoiceRow("Invoice / Ref", booking.bookingRef, highlight = true)
                        InvoiceRow("Status", booking.resolvedStatus().displayName)
                        InvoiceRow("Date & Time", "${booking.journeyDate} • ${booking.pickupTime}")
                        HorizontalDivider(color = ElectricCyan.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 4.dp))
                        InvoiceRow("Passenger", booking.customerName)
                        InvoiceRow("Mobile", booking.customerMobile)
                        InvoiceRow("Pickup", booking.pickupLocation)
                        InvoiceRow("Destination", booking.dropLocation)
                        InvoiceRow("Trip Type", booking.resolvedTripType().displayName)
                        InvoiceRow("Category", booking.resolvedVehicleCategory().displayName)
                        if (booking.assignedVehicleReg.isNotBlank()) {
                            InvoiceRow("Vehicle Reg", booking.assignedVehicleReg)
                            InvoiceRow("Driver", "${booking.assignedDriverName} (${booking.assignedDriverMobile})")
                        }
                        HorizontalDivider(color = ElectricCyan.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 4.dp))
                        InvoiceRow("Distance", "${booking.estimatedDistanceKm} km")
                        InvoiceRow("Base & Distance Charge", "₹$basePortion")
                        InvoiceRow("Toll / Driver Allowance", "₹$servicePortion")
                        HorizontalDivider(color = MaxGold.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 4.dp))
                        InvoiceRow("TOTAL PAYABLE", "₹$totalFare", highlight = true)
                    }
                }
                Text(
                    text = "MAX TRACK CALL TAXI & CAB SERVICE • Dindigul 624001\n24x7 Desk: 0451-2 888 777 | 7094888777\nDigital Partner: JK LABS TN57 (9600664552)",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 10.sp)
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    onClick = { shareInvoiceText(context, booking, totalFare) }
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.shareCta, color = ElectricCyan)
                }
                TextButton(
                    onClick = { printTripInvoice(context, booking, basePortion, servicePortion, totalFare) },
                    modifier = Modifier.testTag("print_invoice_confirm_button")
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, tint = MaxGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.printPdfCta, color = MaxGold, fontWeight = FontWeight.Bold)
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

@Composable
private fun InvoiceRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                color = if (highlight) MaxGold else TextSilverBlue,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal
            ),
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                color = if (highlight) MaxGold else TextPureWhite,
                fontWeight = if (highlight) FontWeight.ExtraBold else FontWeight.Medium
            ),
            modifier = Modifier.weight(0.55f)
        )
    }
}

private fun shareInvoiceText(context: Context, booking: Booking, totalFare: Long) {
    val text = buildString {
        appendLine("MAX TRACK CALL TAXI & CAB SERVICE — TRIP INVOICE")
        appendLine("Ref: ${booking.bookingRef} (${booking.resolvedStatus().displayName})")
        appendLine("Customer: ${booking.customerName} (${booking.customerMobile})")
        appendLine("Route: ${booking.pickupLocation} -> ${booking.dropLocation}")
        appendLine("Date/Time: ${booking.journeyDate} ${booking.pickupTime}")
        if (booking.assignedVehicleReg.isNotBlank()) {
            appendLine("Cab: ${booking.assignedVehicleReg} | Driver: ${booking.assignedDriverName}")
        }
        appendLine("Total Fare: ₹$totalFare")
        append("24x7 Helpline: 0451-2 888 777 | Dindigul")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Max Track Invoice ${booking.bookingRef}")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share Trip Invoice"))
}

private fun printTripInvoice(
    context: Context,
    booking: Booking,
    basePortion: Long,
    servicePortion: Long,
    totalFare: Long
) {
    val safeCustomer = escapeHtml(booking.customerName)
    val safePickup = escapeHtml(booking.pickupLocation)
    val safeDrop = escapeHtml(booking.dropLocation)
    val safeVehicle = escapeHtml(booking.assignedVehicleReg.ifBlank { "Pending Assignment" })
    val safeDriver = escapeHtml(booking.assignedDriverName.ifBlank { "Dispatch Queue" })

    val html = """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8" />
          <style>
            body { font-family: sans-serif; color: #0b1938; padding: 24px; }
            .header { background: #030B26; color: #fff; padding: 18px; border-radius: 10px; }
            .gold { color: #FFC107; font-weight: bold; }
            table { width: 100%; border-collapse: collapse; margin-top: 16px; }
            td { padding: 8px 6px; border-bottom: 1px solid #d7e2f5; font-size: 14px; }
            .total { font-size: 18px; font-weight: bold; background: #fff8e1; }
            .footer { margin-top: 24px; font-size: 12px; color: #4a5b7c; text-align: center; }
          </style>
        </head>
        <body>
          <div class="header">
            <h1 style="margin:0;"><span class="gold">MAX</span> TRACK CALL TAXI &amp; CAB SERVICE</h1>
            <p style="margin:4px 0 0 0; font-size:12px;">NEXT GENERATION MOBILITY • DINDIGUL, TAMIL NADU • 24x7: 0451-2 888 777</p>
          </div>
          <h3>Trip Invoice #${escapeHtml(booking.bookingRef)}</h3>
          <table>
            <tr><td>Status</td><td><b>${escapeHtml(booking.resolvedStatus().displayName)}</b></td></tr>
            <tr><td>Customer</td><td>$safeCustomer (${escapeHtml(booking.customerMobile)})</td></tr>
            <tr><td>Journey</td><td>${escapeHtml(booking.journeyDate)} at ${escapeHtml(booking.pickupTime)}</td></tr>
            <tr><td>Pickup</td><td>$safePickup</td></tr>
            <tr><td>Drop</td><td>$safeDrop</td></tr>
            <tr><td>Vehicle</td><td>$safeVehicle ($safeDriver)</td></tr>
            <tr><td>Base &amp; Distance (${booking.estimatedDistanceKm} km)</td><td>&#8377;$basePortion</td></tr>
            <tr><td>Allowance / Convenience</td><td>&#8377;$servicePortion</td></tr>
            <tr class="total"><td>TOTAL AMOUNT</td><td>&#8377;$totalFare</td></tr>
          </table>
          <div class="footer">
            Thank you for riding with MAX TRACK Dindigul.<br/>
            DIGITAL PARTNER: JK LABS TN57 • 9600664552
          </div>
        </body>
        </html>
    """.trimIndent()

    val webView = WebView(context)
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String?) {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            val jobName = "MaxTrack_Invoice_${booking.bookingRef}"
            val adapter = view.createPrintDocumentAdapter(jobName)
            printManager?.print(jobName, adapter, PrintAttributes.Builder().build())
        }
    }
    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
}

private fun escapeHtml(input: String): String =
    input.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
