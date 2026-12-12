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
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkHistory
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Booking
import com.example.data.model.BookingAdvanceStatus
import com.example.data.model.BookingPaymentVerification
import com.example.data.model.BookingStatus
import com.example.data.model.DriverOdometerMeta
import com.example.data.model.FleetVehicle
import com.example.data.model.MyTripsAnalytics
import com.example.data.model.MyTripsRoleTab
import com.example.data.model.OwnerPaymentMasterConfig
import com.example.data.model.OwnerPaymentMasterEngine
import com.example.data.model.OwnerPaymentMasterStore
import com.example.data.model.ParsedAdvancePayment
import com.example.data.model.TariffPlan
import com.example.data.model.UserProfileRecord
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.MaxTrackWordmark
import com.example.ui.components.OsmLiveMapView
import com.example.ui.components.StatusBadge
import com.example.ui.components.WhatsAppDispatchDialog
import com.example.ui.components.dialPhoneNumber
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MaxGoldDeep
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusCyanBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue

@Composable
fun MyTripsScreen(
    bookings: List<Booking>,
    vehicles: List<FleetVehicle> = emptyList(),
    tariffs: List<TariffPlan> = emptyList(),
    profiles: List<UserProfileRecord> = emptyList(),
    paymentConfig: OwnerPaymentMasterConfig = OwnerPaymentMasterStore.activeConfigFlow.value,
    paymentVerifications: Map<String, BookingPaymentVerification> = emptyMap(),
    onVerifyBookingAdvance: (String, Int, String) -> Unit = { _, _, _ -> },
    selectedDriverVehicleId: String = "veh_tn57_01",
    onSelectDriverVehicle: (String) -> Unit = {},
    onCancelBooking: (Booking) -> Unit,
    onTrackTrip: (Booking) -> Unit,
    onStartTrip: (Booking) -> Unit = {},
    onCompleteTrip: (Booking, Long) -> Unit = { _, _ -> },
    onBookNewClick: () -> Unit,
    onRebookRoute: (pickup: String, drop: String, passengers: Int) -> Unit = { _, _, _ -> onBookNewClick() }
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isTa = strings.language == AppLanguage.TA

    var roleTab by remember { mutableStateOf(MyTripsRoleTab.PASSENGER) }
    var odometerMap by remember { mutableStateOf<Map<String, DriverOdometerMeta>>(emptyMap()) }
    var invoiceBooking by remember { mutableStateOf<Booking?>(null) }
    var whatsAppBooking by remember { mutableStateOf<Booking?>(null) }

    // Concept 1: Strictly Passenger's Own Bookings (zero fleet/company financials)
    val passengerScope = remember(bookings, profiles) {
        MyTripsAnalytics.selectPassengerOwnBookings(bookings = bookings, profiles = profiles)
    }

    val activePassengerRide = remember(passengerScope.ownBookings) {
        passengerScope.ownBookings.firstOrNull { it.resolvedStatus() == BookingStatus.ACTIVE }
            ?: passengerScope.ownBookings.firstOrNull { it.resolvedStatus() == BookingStatus.ASSIGNED }
    }

    val lastCompletedPassengerTrip = remember(passengerScope.ownBookings, bookings) {
        passengerScope.ownBookings.firstOrNull { it.resolvedStatus() == BookingStatus.COMPLETED }
            ?: bookings.firstOrNull { it.resolvedStatus() == BookingStatus.COMPLETED }
    }

    val activeRideVehicle = remember(activePassengerRide, vehicles) {
        if (activePassengerRide == null) null
        else vehicles.firstOrNull {
            it.id == activePassengerRide.assignedVehicleId || it.regNumber == activePassengerRide.assignedVehicleReg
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
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Sleek Top Role Switcher Bar: [ Passenger ] | [ Driver ] | [ Management ]
            RoleSwitcherBar(
                selectedRole = roleTab,
                isTa = isTa,
                onSelectRole = { roleTab = it }
            )

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                when (roleTab) {
                    // ================================================================
                    // CONCEPT 1 — PASSENGER VIEW (Strictly Passenger Data Only)
                    // ================================================================
                    MyTripsRoleTab.PASSENGER -> {
                        item(key = "passenger_hero_card") {
                            if (activePassengerRide != null) {
                                PassengerActiveRideCard(
                                    booking = activePassengerRide,
                                    assignedVehicle = activeRideVehicle,
                                    fallbackVehicles = vehicles,
                                    paymentConfig = paymentConfig,
                                    paymentVerifications = paymentVerifications,
                                    isTa = isTa,
                                    onCallDriver = { mobile -> dialPhoneNumber(context, mobile) },
                                    onLiveTrack = { onTrackTrip(activePassengerRide) },
                                    onShareWhatsApp = { whatsAppBooking = activePassengerRide }
                                )
                            } else {
                                PassengerLastCompletedCard(
                                    lastCompleted = lastCompletedPassengerTrip,
                                    isTa = isTa,
                                    onRebook = {
                                        if (lastCompletedPassengerTrip != null) {
                                            onRebookRoute(
                                                lastCompletedPassengerTrip.pickupLocation,
                                                lastCompletedPassengerTrip.dropLocation,
                                                lastCompletedPassengerTrip.passengerCount.toInt().coerceIn(1, 16)
                                            )
                                        } else {
                                            onBookNewClick()
                                        }
                                    }
                                )
                            }
                        }

                        item(key = "passenger_history_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.WorkHistory,
                                        contentDescription = null,
                                        tint = MaxGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isTa) {
                                            "என் பயண வரலாறு (${passengerScope.ownBookings.size})"
                                        } else {
                                            "My Trip History (${passengerScope.ownBookings.size})"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = TextPureWhite,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    )
                                }
                                Text(
                                    text = passengerScope.passengerLabel,
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                                )
                            }
                        }

                        if (passengerScope.ownBookings.isEmpty()) {
                            item(key = "passenger_empty_history") {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = strings.noTripsSubtitle,
                                            style = MaterialTheme.typography.bodyMedium.copy(color = TextSilverBlue)
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        GoldGradientButton(
                                            text = strings.bookACabCta,
                                            onClick = onBookNewClick,
                                            modifier = Modifier.width(200.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            items(
                                items = passengerScope.ownBookings,
                                key = { it.id.ifBlank { it.bookingRef } }
                            ) { booking ->
                                PassengerHistoryTripCard(
                                    booking = booking,
                                    paymentConfig = paymentConfig,
                                    paymentVerifications = paymentVerifications,
                                    isTa = isTa,
                                    onViewInvoice = { invoiceBooking = booking },
                                    onWhatsAppReceipt = { whatsAppBooking = booking },
                                    onCancel = { onCancelBooking(booking) }
                                )
                            }
                        }
                    }

                    // ================================================================
                    // CONCEPT 2 — DRIVER VIEW (Daily Duty & A-to-Z Trip Log)
                    // ================================================================
                    MyTripsRoleTab.DRIVER -> {
                        item(key = "driver_section") {
                            DriverTripsSection(
                                vehicles = vehicles,
                                bookings = bookings,
                                tariffs = tariffs,
                                paymentConfig = paymentConfig,
                                paymentVerifications = paymentVerifications,
                                onVerifyBookingAdvance = onVerifyBookingAdvance,
                                selectedDriverVehicleId = selectedDriverVehicleId,
                                onSelectDriverVehicle = onSelectDriverVehicle,
                                odometerMap = odometerMap,
                                onUpdateOdometer = { id, meta ->
                                    odometerMap = odometerMap + (id to meta)
                                },
                                onStartTrip = onStartTrip,
                                onCompleteTrip = onCompleteTrip,
                                onOpenInvoice = { invoiceBooking = it }
                            )
                        }
                    }

                    // ================================================================
                    // CONCEPT 3 — MANAGEMENT VIEW (Owner & Manager Full Fleet Ops)
                    // ================================================================
                    MyTripsRoleTab.MANAGEMENT -> {
                        item(key = "management_section") {
                            ManagementTripsSection(
                                vehicles = vehicles,
                                bookings = bookings,
                                odometerMap = odometerMap,
                                onOpenInvoice = { invoiceBooking = it },
                                onOpenWhatsApp = { whatsAppBooking = it }
                            )
                        }
                    }
                }
            }
        }
    }

    if (invoiceBooking != null) {
        PrintableInvoiceDialog(
            booking = invoiceBooking!!,
            tariffs = tariffs,
            paymentConfig = paymentConfig,
            paymentVerifications = paymentVerifications,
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
private fun RoleSwitcherBar(
    selectedRole: MyTripsRoleTab,
    isTa: Boolean,
    onSelectRole: (MyTripsRoleTab) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("my_trips_role_switcher"),
        color = MidnightNavy.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MaxGold.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            RoleTabButton(
                label = if (isTa) "பயணி" else "Passenger",
                icon = Icons.Rounded.Person,
                selected = selectedRole == MyTripsRoleTab.PASSENGER,
                testTagName = "role_switch_passenger",
                onClick = { onSelectRole(MyTripsRoleTab.PASSENGER) },
                modifier = Modifier.weight(1f)
            )
            RoleTabButton(
                label = if (isTa) "ஓட்டுநர்" else "Driver",
                icon = Icons.Rounded.LocalTaxi,
                selected = selectedRole == MyTripsRoleTab.DRIVER,
                testTagName = "role_switch_driver",
                onClick = { onSelectRole(MyTripsRoleTab.DRIVER) },
                modifier = Modifier.weight(1f)
            )
            RoleTabButton(
                label = if (isTa) "நிர்வாகம்" else "Management",
                icon = Icons.Rounded.Shield,
                selected = selectedRole == MyTripsRoleTab.MANAGEMENT,
                testTagName = "role_switch_management",
                onClick = { onSelectRole(MyTripsRoleTab.MANAGEMENT) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RoleTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgModifier = if (selected) {
        Modifier.background(
            brush = Brush.horizontalGradient(listOf(MaxGold, MaxGoldDeep)),
            shape = RoundedCornerShape(10.dp)
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .then(bgModifier)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .testTag(testTagName),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MidnightNavy else TextSilverBlue,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (selected) MidnightNavy else TextSilverBlue,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PassengerActiveRideCard(
    booking: Booking,
    assignedVehicle: FleetVehicle?,
    fallbackVehicles: List<FleetVehicle>,
    paymentConfig: OwnerPaymentMasterConfig,
    paymentVerifications: Map<String, BookingPaymentVerification>,
    isTa: Boolean,
    onCallDriver: (String) -> Unit,
    onLiveTrack: () -> Unit,
    onShareWhatsApp: () -> Unit
) {
    val strings = LocalAppStrings.current
    val otpCode = remember(booking.bookingRef) {
        MyTripsAnalytics.deriveRideStartOtp(booking.bookingRef)
    }
    val mapVehicles = remember(assignedVehicle, fallbackVehicles) {
        if (assignedVehicle != null) listOf(assignedVehicle) else fallbackVehicles.take(1)
    }
    val payInfo = remember(booking, paymentConfig, paymentVerifications) {
        OwnerPaymentMasterEngine.parseAdvancePaymentInfo(
            booking = booking,
            config = paymentConfig,
            verifications = paymentVerifications
        )
    }
    val isPaid = payInfo.status == BookingAdvanceStatus.PAID
    val balanceDue = if (isPaid) payInfo.balanceAfterRideInr else booking.effectiveFareInr().toInt()

    GlassCard(
        goldAccent = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("passenger_active_ride_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isTa) "உங்கள் நேரடி பயணம்" else "YOUR ACTIVE RIDE",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaxGold)
                )
                Text(
                    text = "${booking.pickupLocation} ➔ ${booking.dropLocation}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = TextPureWhite,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusBadge(
                        label = if (isPaid) "ADVANCE PAID ✔ (₹${payInfo.advanceAmountInr})" else "PAYMENT PENDING",
                        color = if (isPaid) StatusGreen else StatusAmber,
                        backgroundColor = if (isPaid) StatusGreenBg else StatusAmberBg,
                        modifier = Modifier.testTag("passenger_active_payment_badge")
                    )
                    Text(
                        text = "${if (isTa) "மீதி:" else "Bal:"} ₹$balanceDue",
                        style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            // 4-Digit Ride Start OTP Pill
            Surface(
                color = MaxGold.copy(alpha = 0.16f),
                border = BorderStroke(1.2.dp, MaxGold),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("passenger_ride_otp")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = "Ride Start OTP",
                        tint = MaxGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "OTP $otpCode",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaxGold,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Live Mini Map
        OsmLiveMapView(
            vehicles = mapVehicles,
            selectedVehicleId = assignedVehicle?.id,
            activeBooking = booking,
            liveDeviceGps = null,
            onSelectVehicle = {},
            modifier = Modifier
                .fillMaxWidth()
                .height(165.dp)
                .clip(RoundedCornerShape(12.dp))
                .testTag("passenger_mini_map")
        )

        Spacer(Modifier.height(10.dp))

        // Driver & Cab Details Strip
        Surface(
            color = MidnightNavy.copy(alpha = 0.8f),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.32f)),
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
                        text = "${assignedVehicle?.modelName ?: booking.resolvedVehicleCategory().fleetLabel} • ${booking.assignedVehicleReg.ifBlank { "TN 57" }}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = MaxGold,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${booking.assignedDriverName} • ${booking.assignedDriverMobile} • ETA ${booking.etaMinutes} min",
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
                            .clickable { onCallDriver(booking.assignedDriverMobile) },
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

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GoldGradientButton(
                text = strings.liveTrackCta,
                icon = Icons.Rounded.MyLocation,
                onClick = onLiveTrack,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onShareWhatsApp,
                border = BorderStroke(1.dp, Color(0xFF25D366)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Chat,
                    contentDescription = null,
                    tint = Color(0xFF25D366),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isTa) "ரசீது பகிர்" else "Share Ride",
                    color = Color(0xFF25D366),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun PassengerLastCompletedCard(
    lastCompleted: Booking?,
    isTa: Boolean,
    onRebook: () -> Unit
) {
    GlassCard(
        goldAccent = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("passenger_last_completed_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isTa) "கடைசியாக முடிந்த பயணம்" else "LAST COMPLETED TRIP",
                style = MaterialTheme.typography.labelSmall.copy(color = MaxGold)
            )
            StatusBadge(
                label = if (lastCompleted != null) {
                    if (isTa) "முடிந்தது" else "COMPLETED"
                } else {
                    if (isTa) "தயார்" else "READY"
                },
                color = StatusGreen,
                backgroundColor = StatusGreenBg
            )
        }

        Spacer(Modifier.height(8.dp))

        if (lastCompleted != null) {
            Text(
                text = "${lastCompleted.pickupLocation} ➔ ${lastCompleted.dropLocation}",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = TextPureWhite,
                    fontWeight = FontWeight.ExtraBold
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${lastCompleted.journeyDate} • ${lastCompleted.assignedVehicleReg.ifBlank { "MAX TRACK Cab" }}",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                )
                Text(
                    text = "₹${lastCompleted.effectiveFareInr()}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = MaxGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
            }
        } else {
            Text(
                text = if (isTa) "திண்டுக்கல்லில் உங்கள் அடுத்த பயணத்திற்கு தயார்" else "Ready for your next Dindigul ride",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = TextPureWhite,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (isTa) {
                    "24x7 உடனடி கால் டாக்ஸி • பழனி, கொடைக்கானல் & மதுரை விமான நிலையம்"
                } else {
                    "24x7 instant call taxi for Dindigul, Palani, Kodaikanal & Madurai Airport."
                },
                style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
            )
        }

        Spacer(Modifier.height(12.dp))

        GoldGradientButton(
            text = if (isTa) "மீண்டும் முன்பதிவு செய் (RE-BOOK)" else "BOOK AGAIN / RE-BOOK",
            icon = Icons.Rounded.Refresh,
            onClick = onRebook,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("passenger_rebook_btn")
        )
    }
}

@Composable
private fun PassengerHistoryTripCard(
    booking: Booking,
    paymentConfig: OwnerPaymentMasterConfig,
    paymentVerifications: Map<String, BookingPaymentVerification>,
    isTa: Boolean,
    onViewInvoice: () -> Unit,
    onWhatsAppReceipt: () -> Unit,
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
    val payInfo = remember(booking, paymentConfig, paymentVerifications) {
        OwnerPaymentMasterEngine.parseAdvancePaymentInfo(
            booking = booking,
            config = paymentConfig,
            verifications = paymentVerifications
        )
    }
    val isPaid = payInfo.status == BookingAdvanceStatus.PAID
    val balanceDue = if (isPaid) payInfo.balanceAfterRideInr else booking.effectiveFareInr().toInt()

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trip_card_${booking.bookingRef}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = booking.bookingRef,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = MaxGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
                Text(
                    text = "${booking.journeyDate} • ${booking.pickupTime} • ${booking.resolvedTripType().shortLabel}",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 11.sp)
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                StatusBadge(label = statusLabel, color = statusColor, backgroundColor = statusBg)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "₹${booking.effectiveFareInr()}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = MaxGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = "${booking.pickupLocation} ➔ ${booking.dropLocation}",
            style = MaterialTheme.typography.bodyMedium.copy(
                color = TextPureWhite,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusBadge(
                label = if (isPaid) "ADVANCE PAID ✔ (₹${payInfo.advanceAmountInr})" else "PAYMENT PENDING (₹${payInfo.advanceAmountInr})",
                color = if (isPaid) StatusGreen else StatusAmber,
                backgroundColor = if (isPaid) StatusGreenBg else StatusAmberBg,
                modifier = Modifier.testTag("trip_payment_badge_${booking.bookingRef}")
            )
            Text(
                text = "${if (isTa) "மீதி:" else "Balance:"} ₹$balanceDue",
                style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan, fontSize = 11.sp)
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onViewInvoice,
                border = BorderStroke(1.dp, MaxGold.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("invoice_button_${booking.bookingRef}")
            ) {
                Icon(Icons.Rounded.Print, contentDescription = null, tint = MaxGold, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (isTa) "ரசீது PDF" else "Invoice PDF",
                    color = MaxGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            if (status != BookingStatus.CANCELLED) {
                OutlinedButton(
                    onClick = onWhatsAppReceipt,
                    border = BorderStroke(1.dp, Color(0xFF25D366)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("trip_whatsapp_${booking.bookingRef}")
                ) {
                    Icon(Icons.Rounded.Chat, contentDescription = null, tint = Color(0xFF25D366), modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isTa) "WhatsApp ரசீது" else "WhatsApp Receipt",
                        color = Color(0xFF25D366),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (status == BookingStatus.PENDING || status == BookingStatus.ASSIGNED) {
                OutlinedButton(
                    onClick = onCancel,
                    border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cancel_trip_${booking.bookingRef}")
                ) {
                    Icon(Icons.Rounded.Cancel, contentDescription = strings.cancelCta, tint = StatusRed, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
fun PrintableInvoiceDialog(
    booking: Booking,
    onDismiss: () -> Unit,
    tariffs: List<TariffPlan> = emptyList(),
    tollgateConfig: com.example.data.model.TollgateRemoteConfig = com.example.data.model.TollgateAnalyzer.getActiveConfig(),
    paymentConfig: OwnerPaymentMasterConfig = OwnerPaymentMasterStore.activeConfigFlow.value,
    paymentVerifications: Map<String, BookingPaymentVerification> = emptyMap()
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isTa = strings.language == com.example.ui.i18n.AppLanguage.TA
    val totalFare = booking.effectiveFareInr()
    val payInfo = remember(booking, paymentConfig, paymentVerifications) {
        OwnerPaymentMasterEngine.parseAdvancePaymentInfo(
            booking = booking,
            config = paymentConfig,
            verifications = paymentVerifications
        )
    }
    val balanceDue = if (payInfo.status == BookingAdvanceStatus.PAID) {
        payInfo.balanceAfterRideInr
    } else {
        totalFare.toInt()
    }
    val matchedTariff = tariffs.firstOrNull { it.resolvedCategory() == booking.resolvedVehicleCategory() }
    val appliedPerKm = if (booking.resolvedTripType() == com.example.data.model.TripType.LOCAL) {
        matchedTariff?.perKmRateInr ?: 16L
    } else {
        matchedTariff?.outstationPerKmInr ?: 14L
    }
    val isRound = Regex("ROUND_TRIP|ROUND TRIP|RETURN", RegexOption.IGNORE_CASE).containsMatchIn(booking.notes)
    val tollAnalysis = com.example.data.model.TollgateAnalyzer.analyzeRoute(
        pickup = booking.pickupLocation,
        drop = booking.dropLocation,
        routeMode = if (isRound) com.example.data.model.TripRouteMode.ROUND_TRIP else com.example.data.model.TripRouteMode.ONE_WAY,
        vehicleCategory = booking.resolvedVehicleCategory(),
        oneWayKmHint = if (isRound) (booking.estimatedDistanceKm / 2.0).toInt() else booking.estimatedDistanceKm.toInt(),
        config = tollgateConfig
    )
    val tollPortion = minOf(totalFare, tollAnalysis.totalTollWithBufferInr.toLong())
    val isHill = com.example.data.model.TourAndTariffEngine.isHillDestination("${booking.pickupLocation} ${booking.dropLocation}")
    val hillPart = if (isHill) com.example.data.model.TourAndTariffEngine.extractHillChargeInr(matchedTariff) else 0L
    val battaPart = if (booking.resolvedTripType() == com.example.data.model.TripType.OUTSTATION) (matchedTariff?.driverBattaInr ?: 400L) else 0L
    val remainingAfterToll = (totalFare - tollPortion).coerceAtLeast(0L)
    val fallbackAllowance = remainingAfterToll - (remainingAfterToll * 0.85).toLong()
    val servicePortion = minOf(remainingAfterToll, if (battaPart + hillPart > 0L) battaPart + hillPart else fallbackAllowance)
    val basePortion = (remainingAfterToll - servicePortion).coerceAtLeast(0L)
    val tollLabel = if (isTa) tollAnalysis.lineItemLabelTa else tollAnalysis.lineItemLabelEn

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
                        InvoiceRow("Distance", "${booking.estimatedDistanceKm} km (₹$appliedPerKm/km)")
                        InvoiceRow("Base & Distance Charge", "₹$basePortion")
                        InvoiceRow("Driver Allowance / Hill", "₹$servicePortion")
                        Column(modifier = Modifier.testTag("invoice_toll_line")) {
                            val invoicePlazas = if (isTa) tollAnalysis.plazaNamesTa else tollAnalysis.plazaNamesEn
                            InvoiceRow(
                                label = tollLabel,
                                value = if (tollAnalysis.autoIncluded && tollPortion > 0L) {
                                    "₹$tollPortion (+${tollAnalysis.bufferPercent}%)"
                                } else {
                                    "₹0"
                                }
                            )
                            if (invoicePlazas.isNotEmpty() && tollAnalysis.autoIncluded) {
                                Text(
                                    text = invoicePlazas.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan, fontSize = 9.5.sp)
                                )
                            }
                        }
                        HorizontalDivider(color = MaxGold.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 4.dp))
                        InvoiceRow("TOTAL PAYABLE", "₹$totalFare", highlight = true)
                        InvoiceRow(
                            label = if (payInfo.status == BookingAdvanceStatus.PAID) {
                                "Advance Paid ✔${if (payInfo.utrRef.isNotBlank()) " (${payInfo.utrRef})" else ""}"
                            } else {
                                "Advance (PAYMENT PENDING)"
                            },
                            value = if (payInfo.status == BookingAdvanceStatus.PAID) {
                                "-₹${payInfo.advanceAmountInr}"
                            } else {
                                "₹${payInfo.advanceAmountInr}"
                            }
                        )
                        InvoiceRow("Balance Due After Ride", "₹$balanceDue", highlight = true)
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
                    onClick = { shareInvoiceText(context, booking, totalFare, tollLabel, tollPortion, payInfo, balanceDue) }
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.shareCta, color = ElectricCyan)
                }
                TextButton(
                    onClick = { printTripInvoice(context, booking, basePortion, servicePortion, tollLabel, tollPortion, totalFare, payInfo, balanceDue) },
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
            modifier = Modifier.weight(0.55f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                color = if (highlight) MaxGold else TextPureWhite,
                fontWeight = if (highlight) FontWeight.ExtraBold else FontWeight.Medium
            ),
            modifier = Modifier.weight(0.45f)
        )
    }
}

private fun shareInvoiceText(
    context: Context,
    booking: Booking,
    totalFare: Long,
    tollLabel: String,
    tollPortion: Long,
    payInfo: ParsedAdvancePayment,
    balanceDue: Int
) {
    val advText = if (payInfo.status == BookingAdvanceStatus.PAID) {
        "ADVANCE PAID ✔ ₹${payInfo.advanceAmountInr}${if (payInfo.utrRef.isNotBlank()) " (UTR ${payInfo.utrRef})" else ""}"
    } else {
        "PAYMENT PENDING (Advance ₹${payInfo.advanceAmountInr})"
    }
    val text = buildString {
        appendLine("MAX TRACK CALL TAXI & CAB SERVICE — TRIP INVOICE")
        appendLine("Ref: ${booking.bookingRef} (${booking.resolvedStatus().displayName})")
        appendLine("Customer: ${booking.customerName} (${booking.customerMobile})")
        appendLine("Route: ${booking.pickupLocation} -> ${booking.dropLocation}")
        appendLine("Date/Time: ${booking.journeyDate} ${booking.pickupTime}")
        if (booking.assignedVehicleReg.isNotBlank()) {
            appendLine("Cab: ${booking.assignedVehicleReg} | Driver: ${booking.assignedDriverName}")
        }
        appendLine("$tollLabel: ₹$tollPortion")
        appendLine("Total Fare: ₹$totalFare")
        appendLine("Advance: $advText")
        appendLine("Balance Due: ₹$balanceDue")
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
    tollLabel: String,
    tollPortion: Long,
    totalFare: Long,
    payInfo: ParsedAdvancePayment,
    balanceDue: Int
) {
    val safeCustomer = escapeHtml(booking.customerName)
    val safePickup = escapeHtml(booking.pickupLocation)
    val safeDrop = escapeHtml(booking.dropLocation)
    val safeVehicle = escapeHtml(booking.assignedVehicleReg.ifBlank { "Pending Assignment" })
    val safeDriver = escapeHtml(booking.assignedDriverName.ifBlank { "Dispatch Queue" })
    val safeTollLabel = escapeHtml(tollLabel)
    val advRowText = if (payInfo.status == BookingAdvanceStatus.PAID) {
        "ADVANCE PAID ✔${if (payInfo.utrRef.isNotBlank()) " (UTR ${escapeHtml(payInfo.utrRef)})" else ""}"
    } else {
        "PAYMENT PENDING"
    }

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
            <tr><td>$safeTollLabel</td><td>&#8377;$tollPortion</td></tr>
            <tr class="total"><td>TOTAL AMOUNT</td><td>&#8377;$totalFare</td></tr>
            <tr><td>Advance ($advRowText)</td><td>&#8377;${payInfo.advanceAmountInr}</td></tr>
            <tr class="total"><td>BALANCE DUE</td><td>&#8377;$balanceDue</td></tr>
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
