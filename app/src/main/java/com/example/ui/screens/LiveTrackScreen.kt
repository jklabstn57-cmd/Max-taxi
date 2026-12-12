package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Booking
import com.example.data.model.BookingAdvanceStatus
import com.example.data.model.BookingPaymentVerification
import com.example.data.model.BookingStatus
import com.example.data.model.FleetVehicle
import com.example.data.model.GpsFixSample
import com.example.data.model.GpsTelemetryEngine
import com.example.data.model.OwnerPaymentMasterConfig
import com.example.data.model.OwnerPaymentMasterEngine
import com.example.data.model.OwnerPaymentMasterStore
import com.example.data.model.TariffPlan
import com.example.data.model.TollgateAnalyzer
import com.example.data.model.TollgateRemoteConfig
import com.example.data.model.VehicleAvailability
import com.example.data.model.VehicleShiftTelemetry
import com.example.ui.components.DriverMorningOdometerCardAndroid
import com.example.ui.components.Fleet20CabTelemetryRadarAndroid
import com.example.ui.components.WhatsAppDispatchDialog
import com.example.location.DriverGpsController
import com.example.location.DriverLocationForegroundService
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.OsmLiveMapView
import com.example.ui.components.StatusBadge
import com.example.ui.components.dialPhoneNumber
import com.example.ui.components.openLocationInMaps
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DeepRoyalBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.TextOffWhite
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue

private enum class TrackViewMode {
    OWNER, CUSTOMER;

    fun label(strings: AppStrings): String = when (this) {
        OWNER -> strings.modeOwnerManager
        CUSTOMER -> strings.modeCustomerTrip
    }
}

private enum class TrackFilter {
    ALL, AVAILABLE, ON_TRIP;

    fun label(strings: AppStrings): String = when (this) {
        ALL -> strings.filterAllCabs
        AVAILABLE -> strings.filterAvailCabs
        ON_TRIP -> strings.filterOnTripCabs
    }
}

@Composable
fun LiveTrackScreen(
    vehicles: List<FleetVehicle>,
    bookings: List<Booking>,
    tariffs: List<TariffPlan> = emptyList(),
    selectedDriverVehicleId: String,
    focusedBookingId: String?,
    onSelectDriverVehicle: (String) -> Unit,
    onToggleVehicleDuty: (FleetVehicle, Boolean) -> Unit,
    onStartTrip: (Booking) -> Unit,
    onAdvanceTripProgress: (Booking, Long, Long) -> Unit,
    onCompleteTrip: (Booking, Long) -> Unit,
    tollgateConfig: TollgateRemoteConfig = TollgateAnalyzer.getActiveConfig(),
    paymentConfig: OwnerPaymentMasterConfig = OwnerPaymentMasterStore.activeConfigFlow.value,
    paymentVerifications: Map<String, BookingPaymentVerification> = emptyMap(),
    onVerifyBookingAdvance: (String, Int, String) -> Unit = { _, _, _ -> },
    telemetryMap: Map<String, VehicleShiftTelemetry> = emptyMap(),
    showFleetRadarList: Boolean = false,
    onStartDriverShift: (FleetVehicle, Int) -> Unit = { _, _ -> },
    onEndDriverShift: (String) -> Unit = {},
    onRecordGpsFix: (String, GpsFixSample) -> Unit = { _, _ -> },
    onPushDriverGps: (FleetVehicle, Double, Double, Long, Long) -> Unit = { _, _, _, _, _ -> }
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isTamil = strings.language == AppLanguage.TA

    var viewMode by remember(focusedBookingId) {
        mutableStateOf(if (focusedBookingId != null) TrackViewMode.CUSTOMER else TrackViewMode.OWNER)
    }
    var mapFilter by remember { mutableStateOf(TrackFilter.ALL) }
    var selectedVehicleId by remember { mutableStateOf<String?>(null) }
    var invoiceBooking by remember { mutableStateOf<Booking?>(null) }
    var whatsAppBooking by remember { mutableStateOf<Booking?>(null) }
    var demoSimActive by remember { mutableStateOf(false) }
    var demoStepIndex by remember { mutableIntStateOf(0) }
    var trailPoints by remember { mutableStateOf<List<Pair<Double, Double>>>(emptyList()) }

    val fgGpsState by DriverLocationForegroundService.state.collectAsStateWithLifecycle()
    val isLocationEnabled = remember(fgGpsState.isRunning) {
        DriverGpsController.isLocationServiceEnabled(context)
    }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val driverVehicle = remember(vehicles, selectedDriverVehicleId) {
        vehicles.firstOrNull { it.id == selectedDriverVehicleId } ?: vehicles.firstOrNull()
    }

    LaunchedEffect(fgGpsState.lastReading) {
        val reading = fgGpsState.lastReading ?: return@LaunchedEffect
        trailPoints = (trailPoints + (reading.latitude to reading.longitude)).takeLast(40)
    }

    LaunchedEffect(demoSimActive, driverVehicle?.id) {
        if (!demoSimActive || driverVehicle == null) return@LaunchedEffect
        val waypoints = GpsTelemetryEngine.dindigulDemoRideWaypoints
        var idx = 0
        var prevLat: Double? = null
        var prevLng: Double? = null
        var simTs = System.currentTimeMillis()
        while (demoSimActive) {
            val wp = waypoints[idx % waypoints.size]
            val nextWp = waypoints[(idx + 1) % waypoints.size]
            val bearing = if (prevLat != null && prevLng != null) {
                GpsTelemetryEngine.computeBearingDegrees(prevLat, prevLng, wp.latitude, wp.longitude)
            } else {
                GpsTelemetryEngine.computeBearingDegrees(wp.latitude, wp.longitude, nextWp.latitude, nextWp.longitude)
            }
            prevLat = wp.latitude
            prevLng = wp.longitude
            demoStepIndex = idx % waypoints.size
            trailPoints = if (idx == 0) {
                listOf(wp.latitude to wp.longitude)
            } else {
                (trailPoints + (wp.latitude to wp.longitude)).takeLast(40)
            }
            onRecordGpsFix(
                driverVehicle.id,
                GpsFixSample(
                    latitude = wp.latitude,
                    longitude = wp.longitude,
                    speedKmh = wp.speedKmh.toDouble(),
                    timestampMillis = simTs,
                    bearingDegrees = bearing,
                    locationNameEn = wp.locationNameEn,
                    locationNameTa = wp.locationNameTa
                )
            )
            onPushDriverGps(driverVehicle, wp.latitude, wp.longitude, wp.speedKmh, simTs)
            idx += 1
            simTs += 180_000L
            delay(1500L)
        }
    }

    val bearingByVehicleId = remember(telemetryMap, fgGpsState.lastReading, driverVehicle?.id) {
        buildMap {
            telemetryMap.values.forEach { put(it.vehicleId, it.bearingDegrees) }
            val live = fgGpsState.lastReading
            if (live != null && driverVehicle != null) {
                put(driverVehicle.id, live.bearingDegrees)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        permissionDeniedNote = !granted
        if (granted && driverVehicle != null) {
            DriverLocationForegroundService.start(context, driverVehicle.id, driverVehicle.regNumber)
        }
    }

    val activeBookings = remember(bookings) {
        bookings.filter {
            val s = it.resolvedStatus()
            s == BookingStatus.ACTIVE || s == BookingStatus.ASSIGNED
        }
    }

    val trackedBooking = remember(activeBookings, focusedBookingId) {
        activeBookings.firstOrNull { it.id == focusedBookingId } ?: activeBookings.firstOrNull()
    }

    val visibleVehicles = remember(vehicles, viewMode, mapFilter, trackedBooking) {
        if (viewMode == TrackViewMode.CUSTOMER && trackedBooking != null) {
            vehicles.filter { it.id == trackedBooking.assignedVehicleId || it.regNumber == trackedBooking.assignedVehicleReg }
                .ifEmpty { vehicles.take(1) }
        } else {
            when (mapFilter) {
                TrackFilter.ALL -> vehicles.filter { it.onDuty || it.resolvedAvailability() == VehicleAvailability.ON_TRIP }
                TrackFilter.AVAILABLE -> vehicles.filter { it.resolvedAvailability() == VehicleAvailability.AVAILABLE && it.onDuty }
                TrackFilter.ON_TRIP -> vehicles.filter { it.resolvedAvailability() == VehicleAvailability.ON_TRIP }
            }
        }
    }

    val selectedVehicle = remember(visibleVehicles, selectedVehicleId, trackedBooking, viewMode) {
        if (viewMode == TrackViewMode.CUSTOMER && trackedBooking != null) {
            visibleVehicles.firstOrNull()
        } else {
            visibleVehicles.firstOrNull { it.id == selectedVehicleId }
                ?: visibleVehicles.firstOrNull { it.gpsActive }
                ?: visibleVehicles.firstOrNull { it.resolvedAvailability() == VehicleAvailability.ON_TRIP }
                ?: visibleVehicles.firstOrNull()
        }
    }

    val availableCount = vehicles.count { it.resolvedAvailability() == VehicleAvailability.AVAILABLE && it.onDuty }
    val onTripCount = vehicles.count { it.resolvedAvailability() == VehicleAvailability.ON_TRIP }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.liveHeaderSubtitle,
                        style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                    )
                    Text(
                        text = strings.liveHeaderTitle,
                        style = MaterialTheme.typography.headlineMedium.copy(color = TextPureWhite)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge("$availableCount ${strings.filterAvailCabs}", StatusGreen, StatusGreenBg)
                    StatusBadge("$onTripCount ${strings.filterOnTripCabs}", StatusRed, StatusRedBg)
                }
            }

            // System Location Disabled Warning (Real Android LocationManager check)
            if (!isLocationEnabled) {
                Surface(
                    color = StatusAmberBg,
                    border = BorderStroke(1.dp, StatusAmber),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gps_location_off_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.LocationOff, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.gpsLocationOffWarning,
                                style = MaterialTheme.typography.bodySmall.copy(color = TextPureWhite)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            },
                            border = BorderStroke(1.dp, MaxGold),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(strings.openLocationSettings, color = MaxGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Owner/Manager vs Customer View Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TrackViewMode.entries.forEach { mode ->
                    val selected = viewMode == mode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewMode = mode }
                            .testTag("track_mode_${mode.name.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaxGold else MidnightNavy.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, if (selected) MaxGold else ElectricCyan.copy(alpha = 0.4f))
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label(strings),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected) MidnightNavy else TextPureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            if (viewMode == TrackViewMode.OWNER) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrackFilter.entries.forEach { filter ->
                        val selected = mapFilter == filter
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { mapFilter = filter }
                                .testTag("track_filter_${filter.name.lowercase()}"),
                            color = if (selected) ElectricCyan else MidnightNavy.copy(alpha = 0.7f),
                            border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = filter.label(strings),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (selected) MidnightNavy else TextPureWhite
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Merged Active Trip Status + OTP + Digital Invoice + 24x7 Support Hub
            val highlightedTrip = remember(trackedBooking, bookings) {
                trackedBooking ?: bookings.firstOrNull { it.resolvedStatus() == BookingStatus.COMPLETED } ?: bookings.firstOrNull()
            }
            if (highlightedTrip != null) {
                val otpDigits = remember(highlightedTrip.id, highlightedTrip.bookingRef) {
                    val onlyDigits = highlightedTrip.bookingRef.filter { it.isDigit() }
                    if (onlyDigits.length >= 4) onlyDigits.takeLast(4)
                    else (1000 + (highlightedTrip.estimatedFareInr.toInt() * 13 % 9000)).toString()
                }
                val hubPay = remember(highlightedTrip, paymentConfig, paymentVerifications) {
                    OwnerPaymentMasterEngine.parseAdvancePaymentInfo(
                        booking = highlightedTrip,
                        config = paymentConfig,
                        verifications = paymentVerifications
                    )
                }
                val hubPaid = hubPay.status == BookingAdvanceStatus.PAID
                val hubBalance = if (hubPaid) hubPay.balanceAfterRideInr else highlightedTrip.effectiveFareInr().toInt()
                GlassCard(
                    goldAccent = true,
                    modifier = Modifier.testTag("live_trip_status_hub")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TRIP STATUS • DIGITAL INVOICE",
                                style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                            )
                            Text(
                                text = "${highlightedTrip.bookingRef} • ₹${highlightedTrip.effectiveFareInr()}",
                                style = MaterialTheme.typography.titleMedium.copy(color = MaxGold, fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = "${highlightedTrip.pickupLocation} ➔ ${highlightedTrip.dropLocation}",
                                style = MaterialTheme.typography.bodySmall.copy(color = TextPureWhite)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isTamil) {
                                    "மீதித் தொகை: ₹$hubBalance${if (hubPay.utrRef.isNotBlank()) " • UTR ${hubPay.utrRef}" else ""}"
                                } else {
                                    "Balance Due: ₹$hubBalance${if (hubPay.utrRef.isNotBlank()) " • UTR ${hubPay.utrRef}" else ""}"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan, fontSize = 10.5.sp)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusBadge(
                                label = highlightedTrip.resolvedStatus().displayName,
                                color = if (highlightedTrip.resolvedStatus() == BookingStatus.ACTIVE) StatusRed else StatusGreen,
                                backgroundColor = if (highlightedTrip.resolvedStatus() == BookingStatus.ACTIVE) StatusRedBg else StatusGreenBg
                            )
                            StatusBadge(
                                label = if (hubPaid) {
                                    "ADVANCE PAID ✔ (₹${hubPay.advanceAmountInr})"
                                } else {
                                    "PAYMENT PENDING (₹${hubPay.advanceAmountInr})"
                                },
                                color = if (hubPaid) StatusGreen else StatusAmber,
                                backgroundColor = if (hubPaid) StatusGreenBg else StatusAmberBg,
                                modifier = Modifier.testTag("live_hub_payment_badge")
                            )
                            if (highlightedTrip.resolvedStatus() == BookingStatus.ACTIVE || highlightedTrip.resolvedStatus() == BookingStatus.ASSIGNED) {
                                StatusBadge(
                                    label = "OTP $otpDigits",
                                    color = MaxGold,
                                    backgroundColor = MaxGold.copy(alpha = 0.16f)
                                )
                            }
                        }
                    }

                    if (!hubPaid) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                onVerifyBookingAdvance(
                                    highlightedTrip.bookingRef,
                                    hubPay.advanceAmountInr,
                                    hubPay.utrRef
                                )
                            },
                            border = BorderStroke(1.dp, StatusGreen),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("live_hub_verify_advance_btn")
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isTamil) "முன்பணம் உறுதி (Verify Advance)" else "Verify Advance (₹${hubPay.advanceAmountInr})",
                                color = StatusGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { invoiceBooking = highlightedTrip },
                            border = BorderStroke(1.dp, MaxGold),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("live_digital_invoice_btn")
                        ) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MaxGold, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("INVOICE", color = MaxGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { whatsAppBooking = highlightedTrip },
                            border = BorderStroke(1.dp, StatusGreen),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("live_whatsapp_receipt_btn")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("WHATSAPP", color = StatusGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { dialPhoneNumber(context, "04512888777") },
                            border = BorderStroke(1.dp, ElectricCyan),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("live_support_call_btn")
                        ) {
                            Icon(Icons.Rounded.HeadsetMic, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("SUPPORT", color = ElectricCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Real Zero-Cost OpenStreetMap Live GPS Map (osmdroid Dark Mode)
            val mapActiveBooking = remember(selectedVehicle, bookings, trackedBooking, viewMode) {
                if (viewMode == TrackViewMode.CUSTOMER && trackedBooking != null) trackedBooking
                else if (selectedVehicle != null) {
                    bookings.firstOrNull {
                        (it.assignedVehicleId == selectedVehicle.id || it.bookingRef == selectedVehicle.currentTripRef) &&
                            (it.resolvedStatus() == BookingStatus.ACTIVE || it.resolvedStatus() == BookingStatus.ASSIGNED)
                    }
                } else null
            }

            GlassCard(goldAccent = true, contentPadding = PaddingValues(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(265.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    OsmLiveMapView(
                        vehicles = visibleVehicles,
                        selectedVehicleId = selectedVehicle?.id,
                        activeBooking = mapActiveBooking,
                        liveDeviceGps = fgGpsState.lastReading,
                        onSelectVehicle = { selectedVehicleId = it },
                        bearingByVehicleId = bearingByVehicleId,
                        trailPoints = trailPoints,
                        isTamil = isTamil,
                        modifier = Modifier.fillMaxSize()
                    )

                    Surface(
                        color = MidnightNavy.copy(alpha = 0.88f),
                        border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "DINDIGUL OSM • 10.3673°N 77.9803°E",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.5.sp,
                                color = ElectricCyan
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        color = MidnightNavy.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MapLegendDot(StatusGreen, "Avail")
                            MapLegendDot(StatusRed, "On Trip")
                            MapLegendDot(ElectricCyan, "Live GPS")
                        }
                    }
                }

                if (driverVehicle != null) {
                    Spacer(Modifier.height(8.dp))
                    val curWp = GpsTelemetryEngine.dindigulDemoRideWaypoints[
                        demoStepIndex % GpsTelemetryEngine.dindigulDemoRideWaypoints.size
                    ]
                    Surface(
                        color = if (demoSimActive) ElectricCyan.copy(alpha = 0.12f) else MidnightNavy.copy(alpha = 0.72f),
                        border = BorderStroke(
                            1.dp,
                            if (demoSimActive) ElectricCyan else MaxGold.copy(alpha = 0.45f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("demo_live_ride_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isTamil) {
                                        "டெமோ நேரடி பயண சிமுலேஷன் (Dindigul ➔ Palani)"
                                    } else {
                                        "Demo Live Ride Simulation (Dindigul ➔ Palani)"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = MaxGold,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                                Text(
                                    text = if (demoSimActive) {
                                        "${driverVehicle.regNumber} • ${if (isTamil) curWp.locationNameTa else curWp.locationNameEn} (${curWp.speedKmh} km/h)"
                                    } else if (isTamil) {
                                        "நகரும் கார் அனிமேஷன் & நேரடி ஓடோமீட்டர் சோதனை"
                                    } else {
                                        "Test moving cab icon, heading rotation & glowing route"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = {
                                    if (!demoSimActive) {
                                        val tel = telemetryMap[driverVehicle.id]
                                        if (tel?.shiftActive != true) {
                                            onStartDriverShift(driverVehicle, tel?.morningOdometerKm ?: 45210)
                                        }
                                        if (!driverVehicle.onDuty) {
                                            onToggleVehicleDuty(driverVehicle, true)
                                        }
                                        selectedVehicleId = driverVehicle.id
                                    }
                                    demoSimActive = !demoSimActive
                                },
                                border = BorderStroke(1.dp, if (demoSimActive) StatusRed else MaxGold),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("demo_live_ride_toggle")
                            ) {
                                Icon(
                                    imageVector = if (demoSimActive) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = if (demoSimActive) StatusRed else MaxGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (demoSimActive) {
                                        if (isTamil) "நிறுத்து" else "Stop Demo"
                                    } else {
                                        "Demo Ride"
                                    },
                                    color = if (demoSimActive) StatusRed else MaxGold,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    visibleVehicles.forEach { vehicle ->
                        val isSel = vehicle.id == selectedVehicle?.id
                        val isTrip = vehicle.resolvedAvailability() == VehicleAvailability.ON_TRIP
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedVehicleId = vehicle.id },
                            color = if (isSel) GlassSurfaceElevated else MidnightNavy.copy(alpha = 0.65f),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isSel -> MaxGold
                                    vehicle.gpsActive -> ElectricCyan
                                    isTrip -> StatusRed.copy(alpha = 0.6f)
                                    else -> StatusGreen.copy(alpha = 0.5f)
                                }
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (vehicle.gpsActive) ElectricCyan else if (isTrip) StatusRed else StatusGreen)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = vehicle.regNumber,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (isSel) MaxGold else TextPureWhite
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // All 20 Cabs Live Telemetry Radar (MOVING emerald / IDLE amber + Today GPS KM)
            if ((showFleetRadarList || viewMode == TrackViewMode.OWNER) && vehicles.isNotEmpty()) {
                Fleet20CabTelemetryRadarAndroid(
                    vehicles = vehicles,
                    telemetryMap = telemetryMap,
                    selectedVehicleId = selectedVehicle?.id,
                    onSelectVehicle = { selectedVehicleId = it }
                )
            }

            // Selected Vehicle Telemetry Card (Distinguishes real GPS fix vs Depot/Last-known)
            if (selectedVehicle != null) {
                val matchingBooking = bookings.firstOrNull {
                    it.bookingRef == selectedVehicle.currentTripRef ||
                        (viewMode == TrackViewMode.CUSTOMER && it.id == trackedBooking?.id)
                }
                val isTrip = selectedVehicle.resolvedAvailability() == VehicleAvailability.ON_TRIP

                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedVehicle.regNumber,
                                style = MaterialTheme.typography.headlineMedium.copy(color = MaxGold)
                            )
                            Text(
                                text = "${selectedVehicle.modelName} • ${selectedVehicle.driverName}",
                                style = MaterialTheme.typography.bodyMedium.copy(color = TextOffWhite)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusBadge(
                                label = if (selectedVehicle.gpsActive) strings.gpsLiveBadge else strings.gpsStandbyBadge,
                                color = if (selectedVehicle.gpsActive) ElectricCyan else StatusAmber,
                                backgroundColor = if (selectedVehicle.gpsActive) ElectricBlue.copy(alpha = 0.3f) else StatusAmberBg
                            )
                            StatusBadge(
                                label = selectedVehicle.resolvedAvailability().displayName,
                                color = if (isTrip) StatusRed else StatusGreen,
                                backgroundColor = if (isTrip) StatusRedBg else StatusGreenBg
                            )
                        }
                    }

                    if (!selectedVehicle.gpsActive) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = StatusAmberBg,
                            border = BorderStroke(0.8.dp, StatusAmber.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gps_no_fix_notice")
                        ) {
                            Text(
                                text = strings.gpsNoFixNotice,
                                style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TelemetryBox(
                            label = "SPEED",
                            value = if (selectedVehicle.gpsActive) "${selectedVehicle.speedKmh} km/h" else "0 km/h (No Fix)",
                            icon = Icons.Rounded.Speed,
                            accent = ElectricCyan,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryBox(
                            label = "ETA",
                            value = if (matchingBooking != null) "${matchingBooking.etaMinutes} min" else "Standby",
                            icon = Icons.Rounded.Navigation,
                            accent = MaxGold,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Surface(
                        color = MidnightNavy.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "LOCATION: ${selectedVehicle.currentLocationName}",
                                style = MaterialTheme.typography.labelMedium.copy(color = TextPureWhite)
                            )
                            Text(
                                text = "ROAD / ROUTE: ${selectedVehicle.routeName}",
                                style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan)
                            )
                            Text(
                                text = "COORDS: ${"%.4f".format(selectedVehicle.latitude)}°N, ${"%.4f".format(selectedVehicle.longitude)}°E",
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                            )
                        }
                    }

                    if (matchingBooking != null) {
                        val matchPay = remember(matchingBooking, paymentConfig, paymentVerifications) {
                            OwnerPaymentMasterEngine.parseAdvancePaymentInfo(
                                booking = matchingBooking,
                                config = paymentConfig,
                                verifications = paymentVerifications
                            )
                        }
                        val matchPaid = matchPay.status == BookingAdvanceStatus.PAID
                        val matchBalance = if (matchPaid) matchPay.balanceAfterRideInr else matchingBooking.effectiveFareInr().toInt()
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TRIP ${matchingBooking.bookingRef}: ${matchingBooking.pickupLocation} → ${matchingBooking.dropLocation}",
                                style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            StatusBadge(
                                label = if (matchPaid) "ADVANCE PAID ✔" else "PAYMENT PENDING",
                                color = if (matchPaid) StatusGreen else StatusAmber,
                                backgroundColor = if (matchPaid) StatusGreenBg else StatusAmberBg,
                                modifier = Modifier.testTag("live_trip_payment_badge")
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isTamil) {
                                    "முன்பணம்: ₹${matchPay.advanceAmountInr} • மீதி: ₹$matchBalance"
                                } else {
                                    "Advance: ₹${matchPay.advanceAmountInr} • Balance: ₹$matchBalance"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 10.5.sp)
                            )
                            Text(
                                text = "${matchingBooking.progressPercent}%",
                                style = MaterialTheme.typography.labelMedium.copy(color = MaxGold)
                            )
                        }
                        if (paymentConfig.requireAdvanceBeforeRide &&
                            !matchPaid &&
                            matchingBooking.resolvedStatus() == BookingStatus.ASSIGNED
                        ) {
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                color = StatusAmberBg,
                                border = BorderStroke(0.8.dp, StatusAmber),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("live_advance_warning")
                            ) {
                                Text(
                                    text = if (isTamil) {
                                        "பயணம் தொடங்கும் முன் ₹${matchPay.advanceAmountInr} முன்பணம் நிலுவையில் உள்ளது."
                                    } else {
                                        "Pre-ride advance of ₹${matchPay.advanceAmountInr} is pending verification."
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(color = StatusAmber, fontSize = 10.5.sp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (matchingBooking.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = MaxGold,
                            trackColor = MidnightNavy
                        )

                        if (!matchPaid) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    onVerifyBookingAdvance(
                                        matchingBooking.bookingRef,
                                        matchPay.advanceAmountInr,
                                        matchPay.utrRef
                                    )
                                },
                                border = BorderStroke(1.dp, StatusGreen),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("live_verify_advance_btn")
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isTamil) "முன்பணம் உறுதி (Verify Advance)" else "Verify Advance (₹${matchPay.advanceAmountInr})",
                                    color = StatusGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Live Trip Status Control Actions
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val bStatus = matchingBooking.resolvedStatus()
                            if (bStatus == BookingStatus.ASSIGNED) {
                                OutlinedButton(
                                    onClick = { onStartTrip(matchingBooking) },
                                    border = BorderStroke(1.dp, MaxGold),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaxGold, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.startTripCta, color = MaxGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            } else if (bStatus == BookingStatus.ACTIVE) {
                                OutlinedButton(
                                    onClick = {
                                        val nextProg = (matchingBooking.progressPercent + 25L).coerceAtMost(95L)
                                        val nextEta = (matchingBooking.etaMinutes - 6L).coerceAtLeast(3L)
                                        onAdvanceTripProgress(matchingBooking, nextProg, nextEta)
                                    },
                                    border = BorderStroke(1.dp, ElectricCyan),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("+25% PROGRESS", color = ElectricCyan, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onCompleteTrip(matchingBooking, matchingBooking.estimatedFareInr) },
                                    border = BorderStroke(1.dp, StatusGreen),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("COMPLETE", color = StatusGreen, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { dialPhoneNumber(context, selectedVehicle.driverMobile) },
                            border = BorderStroke(1.dp, StatusGreen),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.callDriverCta, color = StatusGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                openLocationInMaps(
                                    context,
                                    selectedVehicle.latitude,
                                    selectedVehicle.longitude,
                                    "${selectedVehicle.regNumber} (${selectedVehicle.driverName})"
                                )
                            },
                            border = BorderStroke(1.dp, ElectricCyan),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Map, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.openMapsCta, color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Driver Morning Odometer & Real-Time GPS Motion/Stoppage Telemetry Card
            if (driverVehicle != null) {
                val activeDriverTel = telemetryMap[driverVehicle.id]
                    ?: GpsTelemetryEngine.resetDailyShift(driverVehicle, 45210)
                DriverMorningOdometerCardAndroid(
                    vehicle = driverVehicle,
                    telemetry = activeDriverTel,
                    isGpsRunning = fgGpsState.isRunning,
                    onStartShiftAndGps = { morningKm ->
                        onStartDriverShift(driverVehicle, morningKm)
                        if (!driverVehicle.onDuty) {
                            onToggleVehicleDuty(driverVehicle, true)
                        }
                        if (hasLocationPermission) {
                            DriverLocationForegroundService.start(context, driverVehicle.id, driverVehicle.regNumber)
                        } else {
                            val perms = buildList {
                                add(Manifest.permission.ACCESS_FINE_LOCATION)
                                add(Manifest.permission.ACCESS_COARSE_LOCATION)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    add(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                            permissionLauncher.launch(perms.toTypedArray())
                        }
                    },
                    onEndShiftAndGps = {
                        onEndDriverShift(driverVehicle.id)
                        if (fgGpsState.isRunning) {
                            DriverLocationForegroundService.stop(context)
                        }
                    }
                )
            }

            // Genuine Android Foreground Location Service & Duty Control Panel
            GlassCard(goldAccent = fgGpsState.isRunning) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (fgGpsState.isRunning) Icons.Rounded.GpsFixed else Icons.Rounded.GpsOff,
                            contentDescription = null,
                            tint = if (fgGpsState.isRunning) StatusGreen else MaxGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = strings.driverGpsPanelTitle,
                                style = MaterialTheme.typography.labelSmall.copy(color = MaxGold)
                            )
                            Text(
                                text = strings.driverGpsPanelSubtitle,
                                style = MaterialTheme.typography.titleSmall.copy(color = TextPureWhite)
                            )
                        }
                    }
                    StatusBadge(
                        label = if (fgGpsState.isRunning) strings.gpsLiveBadge else strings.gpsStandbyBadge,
                        color = if (fgGpsState.isRunning) StatusGreen else StatusAmber,
                        backgroundColor = if (fgGpsState.isRunning) StatusGreenBg else StatusAmberBg
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (driverVehicle != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        vehicles.forEach { v ->
                            val isSelected = v.id == driverVehicle.id
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectDriverVehicle(v.id) },
                                color = if (isSelected) MaxGold else MidnightNavy.copy(alpha = 0.7f),
                                border = BorderStroke(0.8.dp, if (isSelected) MaxGold else ElectricCyan.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${v.regNumber.takeLast(7)} • ${v.driverName.substringBefore(" ")}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (isSelected) MidnightNavy else TextPureWhite
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Driver Duty Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MidnightNavy.copy(alpha = 0.72f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${driverVehicle.regNumber} • ${driverVehicle.driverName}",
                                style = MaterialTheme.typography.titleSmall.copy(color = TextPureWhite)
                            )
                            Text(
                                text = if (driverVehicle.onDuty) "ON DUTY • Dispatchable" else "OFF DUTY",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = if (driverVehicle.onDuty) StatusGreen else TextSilverBlue
                                )
                            )
                        }
                        Switch(
                            checked = driverVehicle.onDuty,
                            onCheckedChange = { checked -> onToggleVehicleDuty(driverVehicle, checked) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MidnightNavy,
                                checkedTrackColor = StatusGreen,
                                uncheckedThumbColor = TextSilverBlue,
                                uncheckedTrackColor = DeepRoyalBlue
                            ),
                            modifier = Modifier.testTag("driver_duty_switch")
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    if (fgGpsState.statusMessage.isNotBlank()) {
                        Text(
                            text = fgGpsState.statusMessage,
                            style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan)
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    if (fgGpsState.isRunning) {
                        OutlinedButton(
                            onClick = { DriverLocationForegroundService.stop(context) },
                            border = BorderStroke(1.2.dp, StatusRed),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("stop_foreground_gps_button")
                        ) {
                            Icon(Icons.Rounded.GpsOff, contentDescription = null, tint = StatusRed)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.stopBackgroundGps, color = StatusRed, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        GoldGradientButton(
                            text = strings.startBackgroundGps,
                            icon = Icons.Rounded.GpsFixed,
                            testTag = "start_foreground_gps_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (hasLocationPermission) {
                                    DriverLocationForegroundService.start(context, driverVehicle.id, driverVehicle.regNumber)
                                } else {
                                    val perms = buildList {
                                        add(Manifest.permission.ACCESS_FINE_LOCATION)
                                        add(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            add(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }
                                    permissionLauncher.launch(perms.toTypedArray())
                                }
                            }
                        )
                    }

                    if (permissionDeniedNote) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Location permission denied. Grant precise GPS permission to stream genuine Android coordinates.",
                            style = MaterialTheme.typography.bodySmall.copy(color = StatusAmber),
                            modifier = Modifier.testTag("gps_permission_denied_notice")
                        )
                    }
                }
            }

            // 24x7 Dindigul Support Desk & Recent Digital Invoices
            GlassCard(modifier = Modifier.testTag("live_support_and_invoices")) {
                Text(
                    text = "24x7 DINDIGUL SUPPORT & RECENT INVOICES",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaxGold)
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("0451-2888777" to "04512888777", "7094888777" to "7094888777", "7603883344" to "7603883344").forEach { (label, tel) ->
                        OutlinedButton(
                            onClick = { dialPhoneNumber(context, tel) },
                            border = BorderStroke(0.9.dp, StatusGreen.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(label, color = StatusGreen, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }

                val recentInvoices = remember(bookings) {
                    bookings.filter { it.resolvedStatus() != BookingStatus.CANCELLED }.take(4)
                }
                if (recentInvoices.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    recentInvoices.forEach { bk ->
                        Surface(
                            color = MidnightNavy.copy(alpha = 0.72f),
                            border = BorderStroke(0.7.dp, ElectricCyan.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable { invoiceBooking = bk }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${bk.bookingRef} • ₹${bk.effectiveFareInr()}",
                                        style = MaterialTheme.typography.labelMedium.copy(color = MaxGold, fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "${bk.pickupLocation} ➔ ${bk.dropLocation}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 10.5.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text("PDF", color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    if (invoiceBooking != null) {
        PrintableInvoiceDialog(
            booking = invoiceBooking!!,
            tariffs = tariffs,
            tollgateConfig = tollgateConfig,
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
private fun MapLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite, fontSize = 9.sp)
        )
    }
}

@Composable
private fun TelemetryBox(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MidnightNavy.copy(alpha = 0.72f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(color = TextSilverBlue, fontSize = 8.5.sp)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(color = TextPureWhite, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
