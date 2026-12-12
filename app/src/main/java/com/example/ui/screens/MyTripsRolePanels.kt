package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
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
import com.example.data.model.OwnerPaymentMasterConfig
import com.example.data.model.OwnerPaymentMasterEngine
import com.example.data.model.OwnerPaymentMasterStore
import com.example.data.model.PaymentMode
import com.example.data.model.TariffPlan
import com.example.data.model.TripType
import com.example.data.model.VehicleAvailability
import androidx.compose.material3.OutlinedButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MaxGold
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
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun DriverTripsSection(
    vehicles: List<FleetVehicle>,
    bookings: List<Booking>,
    tariffs: List<TariffPlan>,
    paymentConfig: OwnerPaymentMasterConfig = OwnerPaymentMasterStore.activeConfigFlow.value,
    paymentVerifications: Map<String, BookingPaymentVerification> = emptyMap(),
    onVerifyBookingAdvance: (String, Int, String) -> Unit = { _, _, _ -> },
    selectedDriverVehicleId: String,
    onSelectDriverVehicle: (String) -> Unit,
    odometerMap: Map<String, DriverOdometerMeta>,
    onUpdateOdometer: (String, DriverOdometerMeta) -> Unit,
    onStartTrip: (Booking) -> Unit,
    onCompleteTrip: (Booking, Long) -> Unit,
    onOpenInvoice: (Booking) -> Unit
) {
    val strings = LocalAppStrings.current
    val isTa = strings.language == AppLanguage.TA

    val activeDriverVehicle = remember(vehicles, bookings, selectedDriverVehicleId) {
        vehicles.firstOrNull { it.id == selectedDriverVehicleId }
            ?: vehicles.firstOrNull { v ->
                bookings.any { b ->
                    val st = b.resolvedStatus()
                    (st == BookingStatus.ACTIVE || st == BookingStatus.ASSIGNED) &&
                        (b.assignedVehicleId == v.id || b.assignedVehicleReg == v.regNumber)
                }
            }
            ?: vehicles.firstOrNull()
    }

    val metrics = remember(activeDriverVehicle, bookings, tariffs, odometerMap) {
        MyTripsAnalytics.computeDriverDutyMetrics(
            vehicle = activeDriverVehicle,
            bookings = bookings,
            tariffs = tariffs,
            odometerMap = odometerMap
        )
    }

    val activeTrip = metrics.activeOrAssignedTrip
    var vehicleMenuExpanded by remember { mutableStateOf(false) }
    var openingKmInput by remember { mutableStateOf("42150") }
    var closingKmInput by remember { mutableStateOf("") }
    var paymentMode by remember { mutableStateOf(PaymentMode.UPI) }
    var dutyError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(activeTrip?.id, odometerMap) {
        if (activeTrip != null) {
            val saved = odometerMap[activeTrip.id]
            val baseOpen = saved?.openingKm ?: 42150
            openingKmInput = baseOpen.toString()
            closingKmInput = (saved?.closingKm ?: (baseOpen + max(8, activeTrip.estimatedDistanceKm.roundToInt()))).toString()
            paymentMode = saved?.paymentMode ?: PaymentMode.UPI
            dutyError = null
        }
    }

    val parsedOpen = openingKmInput.trim().toIntOrNull()
    val parsedClose = closingKmInput.trim().toIntOrNull()
    val computedRunKm = when {
        parsedOpen != null && parsedClose != null && parsedClose > parsedOpen -> parsedClose - parsedOpen
        activeTrip != null -> activeTrip.estimatedDistanceKm.roundToInt()
        else -> 0
    }

    val computedCollectFare = remember(activeTrip, parsedOpen, parsedClose, computedRunKm, tariffs) {
        if (activeTrip == null) 0L
        else {
            val baseEst = activeTrip.effectiveFareInr()
            if (parsedOpen == null || parsedClose == null || parsedClose <= parsedOpen) {
                baseEst
            } else {
                val extraKm = max(0, computedRunKm - activeTrip.estimatedDistanceKm.roundToInt())
                val tariff = tariffs.firstOrNull { it.resolvedCategory() == activeTrip.resolvedVehicleCategory() }
                val rate = if (activeTrip.resolvedTripType() == TripType.LOCAL) {
                    tariff?.perKmRateInr ?: 16L
                } else {
                    tariff?.outstationPerKmInr ?: 14L
                }
                baseEst + (extraKm * rate)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("driver_trips_view"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Driver Cab Selector Header
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isTa) "ஓட்டுநர் பணி சுயவிவரம்" else "DRIVER DAILY DUTY LOG",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaxGold)
                    )
                    Text(
                        text = activeDriverVehicle?.let { "${it.driverName} • ${it.regNumber}" } ?: "Select Driver Cab",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = TextPureWhite,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (vehicles.isNotEmpty()) {
                    Box {
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { vehicleMenuExpanded = true }
                                .testTag("driver_vehicle_selector"),
                            color = MidnightNavy.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = activeDriverVehicle?.regNumber ?: "Switch Cab",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = vehicleMenuExpanded,
                            onDismissRequest = { vehicleMenuExpanded = false },
                            containerColor = MidnightNavy
                        ) {
                            vehicles.forEach { v ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "${v.regNumber} • ${v.driverName}",
                                            color = if (v.id == activeDriverVehicle?.id) MaxGold else TextPureWhite,
                                            fontSize = 12.sp
                                        )
                                    },
                                    onClick = {
                                        vehicleMenuExpanded = false
                                        onSelectDriverVehicle(v.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top 4-Metric Duty Strip (2x2 clean grid)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("driver_duty_metrics"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiMetricTile(
                    label = if (isTa) "இன்றைய பயணங்கள்" else "Today's Rides",
                    value = "${metrics.todayRidesCount}",
                    valueColor = MaxGold,
                    goldBorder = true,
                    modifier = Modifier.weight(1f).testTag("driver_kpi_rides")
                )
                KpiMetricTile(
                    label = if (isTa) "இன்று ஓடிய கி.மீ" else "Total KM Today",
                    value = "${metrics.totalKmToday} km",
                    valueColor = ElectricCyan,
                    goldBorder = false,
                    modifier = Modifier.weight(1f).testTag("driver_kpi_km")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiMetricTile(
                    label = if (isTa) "வசூல் (Cash/UPI)" else "Cash/UPI Collected",
                    value = "₹${metrics.totalCollectedInr}",
                    valueColor = MaxGold,
                    goldBorder = true,
                    modifier = Modifier.weight(1f).testTag("driver_kpi_collected")
                )
                KpiMetricTile(
                    label = if (isTa) "ஓட்டுநர் பட்டா" else "Driver Batta",
                    value = "₹${metrics.driverBattaInr}",
                    valueColor = StatusGreen,
                    goldBorder = false,
                    modifier = Modifier.weight(1f).testTag("driver_kpi_batta")
                )
            }
        }

        // Active Duty Card with Opening/Closing KM & Start/End Trip
        GlassCard(
            goldAccent = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("driver_active_duty_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = MaxGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isTa) "தற்போதைய பணி அட்டை" else "ACTIVE DUTY CARD",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaxGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }
                if (activeTrip != null) {
                    val isActive = activeTrip.resolvedStatus() == BookingStatus.ACTIVE
                    StatusBadge(
                        label = if (isActive) "ON TRIP" else "ASSIGNED",
                        color = if (isActive) StatusRed else ElectricCyan,
                        backgroundColor = if (isActive) StatusRedBg else StatusCyanBg
                    )
                } else {
                    StatusBadge(
                        label = "READY",
                        color = StatusGreen,
                        backgroundColor = StatusGreenBg
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (activeTrip != null) {
                val activePay = remember(activeTrip, paymentConfig, paymentVerifications) {
                    OwnerPaymentMasterEngine.parseAdvancePaymentInfo(
                        booking = activeTrip,
                        config = paymentConfig,
                        verifications = paymentVerifications
                    )
                }
                val isPaid = activePay.status == BookingAdvanceStatus.PAID
                val activeBalance = if (isPaid) activePay.balanceAfterRideInr else activeTrip.effectiveFareInr().toInt()
                Text(
                    text = "${activeTrip.pickupLocation} ➔ ${activeTrip.dropLocation}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = TextPureWhite,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${activeTrip.bookingRef} • ${activeTrip.customerName} (${activeTrip.customerMobile}) • ${activeTrip.pickupTime}",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusBadge(
                        label = if (isPaid) "ADVANCE PAID ✔ (₹${activePay.advanceAmountInr})" else "PAYMENT PENDING (₹${activePay.advanceAmountInr})",
                        color = if (isPaid) StatusGreen else StatusAmber,
                        backgroundColor = if (isPaid) StatusGreenBg else StatusAmberBg,
                        modifier = Modifier.testTag("driver_duty_payment_badge")
                    )
                    Text(
                        text = "${if (isTa) "மீதி:" else "Bal:"} ₹$activeBalance",
                        style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan, fontSize = 11.sp)
                    )
                }
                if (!isPaid) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            onVerifyBookingAdvance(
                                activeTrip.bookingRef,
                                activePay.advanceAmountInr,
                                activePay.utrRef
                            )
                        },
                        border = BorderStroke(1.dp, StatusGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("driver_verify_advance_btn")
                    ) {
                        Text(
                            text = if (isTa) "முன்பணம் உறுதி (Verify Advance)" else "Verify Advance (₹${activePay.advanceAmountInr})",
                            color = StatusGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (paymentConfig.requireAdvanceBeforeRide && activeTrip.resolvedStatus() == BookingStatus.ASSIGNED) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isTa) {
                                "பயணம் தொடங்கும் முன் ₹${activePay.advanceAmountInr} முன்பணம் நிலுவையில் உள்ளது."
                            } else {
                                "Pre-ride advance of ₹${activePay.advanceAmountInr} pending verification."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(color = StatusAmber, fontSize = 10.5.sp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = openingKmInput,
                        onValueChange = { openingKmInput = it.filter { ch -> ch.isDigit() } },
                        label = {
                            Text(
                                text = if (isTa) "தொடக்க கி.மீ" else "Opening KM",
                                fontSize = 11.sp
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaxGold,
                            unfocusedBorderColor = ElectricCyan.copy(alpha = 0.45f),
                            focusedTextColor = TextPureWhite,
                            unfocusedTextColor = TextPureWhite,
                            focusedLabelColor = MaxGold,
                            unfocusedLabelColor = TextSilverBlue
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("driver_opening_km_input")
                    )

                    OutlinedTextField(
                        value = closingKmInput,
                        onValueChange = { closingKmInput = it.filter { ch -> ch.isDigit() } },
                        label = {
                            Text(
                                text = if (isTa) "முடிவு கி.மீ" else "Closing KM",
                                fontSize = 11.sp
                            )
                        },
                        singleLine = true,
                        enabled = activeTrip.resolvedStatus() == BookingStatus.ACTIVE,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaxGold,
                            unfocusedBorderColor = ElectricCyan.copy(alpha = 0.45f),
                            focusedTextColor = TextPureWhite,
                            unfocusedTextColor = TextPureWhite,
                            disabledTextColor = TextSilverBlue.copy(alpha = 0.6f),
                            focusedLabelColor = MaxGold,
                            unfocusedLabelColor = TextSilverBlue
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("driver_closing_km_input")
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isTa) "கட்டணம்:" else "PAYMENT:",
                            style = MaterialTheme.typography.labelSmall.copy(color = TextSilverBlue)
                        )
                        PaymentMode.entries.forEach { mode ->
                            val selected = paymentMode == mode
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .clickable { paymentMode = mode }
                                    .testTag("driver_pay_${mode.name.lowercase()}"),
                                color = if (selected) MaxGold else MidnightNavy.copy(alpha = 0.8f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) MaxGold else ElectricCyan.copy(alpha = 0.45f)
                                ),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = mode.name,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (selected) MidnightNavy else TextPureWhite,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "$computedRunKm km • ₹$computedCollectFare",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = MaxGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }

                if (!dutyError.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = dutyError!!,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = StatusRed,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Spacer(Modifier.height(12.dp))

                if (activeTrip.resolvedStatus() == BookingStatus.ASSIGNED) {
                    GoldGradientButton(
                        text = if (isTa) "பயணத்தை தொடங்கு (START TRIP)" else "START TRIP",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = {
                            if (parsedOpen == null || parsedOpen <= 0) {
                                dutyError = if (isTa) "சரியான தொடக்க கி.மீ எண்ணை உள்ளிடவும்." else "Enter a valid Opening KM reading."
                            } else {
                                dutyError = null
                                onUpdateOdometer(
                                    activeTrip.id,
                                    DriverOdometerMeta(openingKm = parsedOpen, paymentMode = paymentMode)
                                )
                                onStartTrip(activeTrip)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("driver_start_trip_btn")
                    )
                } else {
                    GoldGradientButton(
                        text = if (isTa) {
                            "பயணத்தை முடி & வசூலி (₹$computedCollectFare)"
                        } else {
                            "END TRIP & COLLECT ₹$computedCollectFare"
                        },
                        icon = Icons.Rounded.Stop,
                        onClick = {
                            if (parsedOpen == null || parsedClose == null || parsedClose <= parsedOpen) {
                                dutyError = if (isTa) {
                                    "முடிவு கி.மீ தொடக்க கி.மீ-ஐ விட அதிகமாக இருக்க வேண்டும்."
                                } else {
                                    "Closing KM must be greater than Opening KM."
                                }
                            } else {
                                dutyError = null
                                onUpdateOdometer(
                                    activeTrip.id,
                                    DriverOdometerMeta(
                                        openingKm = parsedOpen,
                                        closingKm = parsedClose,
                                        paymentMode = paymentMode
                                    )
                                )
                                onCompleteTrip(activeTrip, computedCollectFare)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("driver_end_trip_btn")
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = StatusGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isTa) {
                            "${activeDriverVehicle?.driverName ?: "Driver"} தற்போது தயாராக உள்ளார் — புதிய பயணம் ஒதுக்கப்பட்டவுடன் இங்கே தோன்றும்."
                        } else {
                            "${activeDriverVehicle?.driverName ?: "Driver"} has no ongoing ride right now. Switch cab above or await next dispatch."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                    )
                }
            }
        }

        // Bottom Section: Today's A-to-Z Ride Log (Chronological)
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("driver_atoz_ride_log")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isTa) "இன்றைய A-to-Z பயணப் பதிவேடு" else "Today's A-to-Z Ride Log",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = TextPureWhite,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }
                StatusBadge(
                    label = "${metrics.todayCompletedLog.size} ${if (isTa) "முடிந்தது" else "DONE"}",
                    color = ElectricCyan,
                    backgroundColor = StatusCyanBg
                )
            }

            Spacer(Modifier.height(10.dp))

            if (metrics.todayCompletedLog.isEmpty()) {
                Text(
                    text = if (isTa) {
                        "இன்று முடிந்த பயணங்கள் எதுவும் இல்லை. மேலே உள்ள பயணத்தை முடித்தவுடன் காலவரிசையில் இங்கே பதிவாகும்."
                    } else {
                        "No trips completed yet today for this cab. Ending an active trip logs KM, fare & payment mode here chronologically."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    metrics.todayCompletedLog.forEach { entry ->
                        Surface(
                            color = MidnightNavy.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("driver_log_row_${entry.booking.bookingRef}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(MaxGold.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "#${entry.sequence}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = MaxGold,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${entry.booking.pickupLocation} ➔ ${entry.booking.dropLocation}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = TextPureWhite,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${entry.booking.pickupTime} • ${entry.kmRun} km • ${entry.booking.bookingRef}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 11.sp)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "₹${entry.fareInr}",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            color = MaxGold,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusBadge(
                                            label = entry.paymentMode.name,
                                            color = if (entry.paymentMode == PaymentMode.UPI) ElectricCyan else StatusGreen,
                                            backgroundColor = if (entry.paymentMode == PaymentMode.UPI) StatusCyanBg else StatusGreenBg
                                        )
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { onOpenInvoice(entry.booking) },
                                            color = MaxGold.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, MaxGold.copy(alpha = 0.6f)),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "PDF",
                                                color = MaxGold,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ManagementTripsSection(
    vehicles: List<FleetVehicle>,
    bookings: List<Booking>,
    odometerMap: Map<String, DriverOdometerMeta>,
    onOpenInvoice: (Booking) -> Unit,
    onOpenWhatsApp: (Booking) -> Unit
) {
    val strings = LocalAppStrings.current
    val isTa = strings.language == AppLanguage.TA

    val kpis = remember(vehicles, bookings, odometerMap) {
        MyTripsAnalytics.computeManagementFleetKpis(
            vehicles = vehicles,
            bookings = bookings,
            odometerMap = odometerMap
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("management_trips_view"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top 4-KPI Command Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("management_kpi_bar"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiMetricTile(
                    label = if (isTa) "இயங்கும் கார்கள்" else "Active Cars Running",
                    value = "${kpis.activeCarsRunning}/${kpis.totalCars}",
                    valueColor = MaxGold,
                    goldBorder = true,
                    modifier = Modifier.weight(1f).testTag("mgmt_kpi_running")
                )
                KpiMetricTile(
                    label = if (isTa) "தயார் கார்கள்" else "Idle / Available",
                    value = "${kpis.idleAvailableCars}",
                    valueColor = StatusGreen,
                    goldBorder = false,
                    modifier = Modifier.weight(1f).testTag("mgmt_kpi_idle")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiMetricTile(
                    label = if (isTa) "இன்றைய மொத்த வசூல்" else "Today's Collection",
                    value = "₹${kpis.todayTotalCollectionInr}",
                    valueColor = MaxGold,
                    goldBorder = true,
                    modifier = Modifier.weight(1f).testTag("mgmt_kpi_collection")
                )
                KpiMetricTile(
                    label = if (isTa) "இன்றைய மொத்த கி.மீ" else "Today's Fleet KM",
                    value = "${kpis.todayTotalFleetKm} km",
                    valueColor = ElectricCyan,
                    goldBorder = false,
                    modifier = Modifier.weight(1f).testTag("mgmt_kpi_km")
                )
            }
        }

        // Car-Wise Live Performance Table
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("management_car_performance_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Apartment,
                        contentDescription = null,
                        tint = MaxGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isTa) "கார் வாரியான நேரடி செயல்பாடு" else "Car-Wise Live Performance",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = TextPureWhite,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }
                StatusBadge(
                    label = "${kpis.carRows.size} TN57",
                    color = MaxGold,
                    backgroundColor = MaxGold.copy(alpha = 0.16f)
                )
            }

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("management_car_table")
            ) {
                // Header Row
                Row(
                    modifier = Modifier
                        .background(MidnightNavy.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TableHeaderCell(if (isTa) "வாகனம்" else "CAB", 122.dp)
                    TableHeaderCell(if (isTa) "ஓட்டுநர்" else "DRIVER", 96.dp)
                    TableHeaderCell(if (isTa) "நிலை" else "STATUS", 88.dp)
                    TableHeaderCell(if (isTa) "பயணம்" else "TRIPS", 48.dp)
                    TableHeaderCell(if (isTa) "கி.மீ" else "KM", 60.dp)
                    TableHeaderCell(if (isTa) "வசூல்" else "COLLECTION", 82.dp)
                }

                kpis.carRows.forEach { row ->
                    val avail = row.vehicle.resolvedAvailability()
                    val (statusText, statusColor, statusBg) = when (avail) {
                        VehicleAvailability.ON_TRIP -> Triple("ON TRIP", StatusRed, StatusRedBg)
                        VehicleAvailability.AVAILABLE -> Triple("AVAILABLE", StatusGreen, StatusGreenBg)
                        VehicleAvailability.MAINTENANCE -> Triple("SERVICE", StatusAmber, StatusAmberBg)
                        VehicleAvailability.OFFLINE -> Triple("OFF DUTY", ElectricCyan, StatusCyanBg)
                    }

                    Row(
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 7.dp)
                            .testTag("mgmt_car_row_${row.vehicle.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.width(122.dp)) {
                            Text(
                                text = row.vehicle.regNumber,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = MaxGold,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = row.vehicle.modelName,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = TextSilverBlue,
                                    fontSize = 10.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = row.vehicle.driverName,
                            style = MaterialTheme.typography.bodySmall.copy(color = TextPureWhite, fontSize = 11.5.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(96.dp)
                        )
                        Box(modifier = Modifier.width(88.dp)) {
                            StatusBadge(label = statusText, color = statusColor, backgroundColor = statusBg)
                        }
                        Text(
                            text = "${row.todayTripsCount}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = TextPureWhite,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.width(48.dp)
                        )
                        Text(
                            text = "${row.todayKmRun} km",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = ElectricCyan,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.width(60.dp)
                        )
                        Text(
                            text = "₹${row.todayCollectionInr}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaxGold,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            modifier = Modifier.width(82.dp)
                        )
                    }
                    HorizontalDivider(color = ElectricCyan.copy(alpha = 0.12f))
                }
            }
        }

        // Completed Trip Invoices Quick Access
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("management_completed_invoices")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.DirectionsCar,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isTa) "முடிந்த பயண ரசீதுகள் (Invoices)" else "Completed Trip Invoices",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = TextPureWhite,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }
                StatusBadge(
                    label = "${kpis.completedBookings.size}",
                    color = StatusGreen,
                    backgroundColor = StatusGreenBg
                )
            }

            Spacer(Modifier.height(10.dp))

            if (kpis.completedBookings.isEmpty()) {
                Text(
                    text = if (isTa) "முடிந்த பயண ரசீதுகள் எதுவும் இல்லை." else "No completed trip invoices recorded yet.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    kpis.completedBookings.forEach { bk ->
                        Surface(
                            color = MidnightNavy.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mgmt_invoice_row_${bk.bookingRef}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${bk.bookingRef} • ₹${bk.effectiveFareInr()}",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = MaxGold,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    )
                                    Text(
                                        text = "${bk.pickupLocation} ➔ ${bk.dropLocation}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = TextPureWhite,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${bk.journeyDate} • ${bk.assignedVehicleReg.ifBlank { "TN57" }} (${bk.assignedDriverName.ifBlank { bk.customerName }})",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = TextSilverBlue,
                                            fontSize = 10.5.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onOpenInvoice(bk) }
                                            .testTag("mgmt_invoice_pdf_${bk.bookingRef}"),
                                        color = MaxGold,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Print,
                                                contentDescription = "Invoice PDF",
                                                tint = MidnightNavy,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "PDF",
                                                color = MidnightNavy,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onOpenWhatsApp(bk) },
                                        color = Color(0xFF25D366).copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, Color(0xFF25D366)),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Chat,
                                                contentDescription = "WhatsApp Receipt",
                                                tint = Color(0xFF25D366),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    goldBorder: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MidnightNavy.copy(alpha = 0.78f),
        border = BorderStroke(
            1.dp,
            if (goldBorder) MaxGold.copy(alpha = 0.5f) else ElectricCyan.copy(alpha = 0.3f)
        ),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = TextSilverBlue,
                    fontSize = 10.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    color = valueColor,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TableHeaderCell(text: String, width: androidx.compose.ui.unit.Dp) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            color = ElectricCyan,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 10.sp
        ),
        modifier = Modifier.width(width)
    )
}
