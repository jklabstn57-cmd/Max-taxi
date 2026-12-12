package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.FleetVehicle
import com.example.data.model.VehicleAvailability
import com.example.location.DriverGpsController
import com.example.location.DriverLocationForegroundService
import com.example.location.LiveGpsReading
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.dialPhoneNumber
import com.example.ui.components.openLocationInMaps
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
import kotlin.math.hypot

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
    selectedDriverVehicleId: String,
    focusedBookingId: String?,
    onSelectDriverVehicle: (String) -> Unit,
    onToggleVehicleDuty: (FleetVehicle, Boolean) -> Unit,
    onStartTrip: (Booking) -> Unit,
    onAdvanceTripProgress: (Booking, Long, Long) -> Unit,
    onCompleteTrip: (Booking, Long) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current

    var viewMode by remember(focusedBookingId) {
        mutableStateOf(if (focusedBookingId != null) TrackViewMode.CUSTOMER else TrackViewMode.OWNER)
    }
    var mapFilter by remember { mutableStateOf(TrackFilter.ALL) }
    var selectedVehicleId by remember { mutableStateOf<String?>(null) }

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

            // Dindigul Sector Map
            GlassCard(goldAccent = true, contentPadding = PaddingValues(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    DindigulTacticalMap(
                        vehicles = visibleVehicles,
                        selectedVehicleId = selectedVehicle?.id,
                        liveDeviceGps = fgGpsState.lastReading,
                        onSelectVehicle = { selectedVehicleId = it }
                    )

                    Surface(
                        color = MidnightNavy.copy(alpha = 0.85f),
                        border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "DINDIGUL • 10.3673°N 77.9803°E",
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
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "TRIP ${matchingBooking.bookingRef}: ${matchingBooking.pickupLocation} → ${matchingBooking.dropLocation}",
                                style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${matchingBooking.progressPercent}%",
                                style = MaterialTheme.typography.labelMedium.copy(color = MaxGold)
                            )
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

                        // Live Trip Status Control Actions
                        Spacer(Modifier.height(10.dp))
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

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DindigulTacticalMap(
    vehicles: List<FleetVehicle>,
    selectedVehicleId: String?,
    liveDeviceGps: LiveGpsReading?,
    onSelectVehicle: (String) -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "radar_pulse")
    val pulseRadius by pulse.animateFloat(
        initialValue = 10f,
        targetValue = 26f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_radius"
    )
    val pulseAlpha by pulse.animateFloat(
        initialValue = 0.7f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    val minLat = 10.22
    val maxLat = 10.48
    val minLng = 77.70
    val maxLng = 78.08

    fun project(lat: Double, lng: Double, width: Float, height: Float): Offset {
        val xNorm = ((lng - minLng) / (maxLng - minLng)).coerceIn(0.06, 0.94).toFloat()
        val yNorm = (1.0 - ((lat - minLat) / (maxLat - minLat))).coerceIn(0.08, 0.92).toFloat()
        return Offset(xNorm * width, yNorm * height)
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0A2463), Color(0xFF030C29))
                )
            )
            .pointerInput(vehicles) {
                detectTapGestures { tapOffset ->
                    val nearest = vehicles.minByOrNull { v ->
                        val p = project(v.latitude, v.longitude, size.width.toFloat(), size.height.toFloat())
                        hypot(p.x - tapOffset.x, p.y - tapOffset.y)
                    }
                    if (nearest != null) {
                        val p = project(nearest.latitude, nearest.longitude, size.width.toFloat(), size.height.toFloat())
                        if (hypot(p.x - tapOffset.x, p.y - tapOffset.y) <= 44.dp.toPx()) {
                            onSelectVehicle(nearest.id)
                        }
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height

        val step = 34.dp.toPx()
        var gx = 0f
        while (gx < w) {
            drawLine(ElectricCyan.copy(alpha = 0.08f), Offset(gx, 0f), Offset(gx, h), 1f)
            gx += step
        }
        var gy = 0f
        while (gy < h) {
            drawLine(ElectricCyan.copy(alpha = 0.08f), Offset(0f, gy), Offset(w, gy), 1f)
            gy += step
        }

        val hub = project(10.3673, 77.9803, w, h)

        listOf(42.dp, 86.dp, 130.dp).forEach { r ->
            drawCircle(
                color = ElectricCyan.copy(alpha = 0.14f),
                radius = r.toPx(),
                center = hub,
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            )
        }

        val highways = listOf(
            project(10.47, 77.97, w, h) to project(10.23, 77.93, w, h),
            hub to project(10.46, 77.72, w, h),
            hub to project(10.44, 78.06, w, h),
            hub to project(10.23, 77.74, w, h),
            hub to project(10.37, 78.06, w, h)
        )
        highways.forEach { (start, end) ->
            drawLine(ElectricBlue.copy(alpha = 0.55f), start, end, 3.dp.toPx(), StrokeCap.Round)
            drawLine(ElectricCyan.copy(alpha = 0.25f), start, end, 1.dp.toPx(), StrokeCap.Round)
        }

        drawCircle(MaxGold.copy(alpha = 0.28f), radius = 14.dp.toPx(), center = hub)
        drawCircle(MaxGold, radius = 4.dp.toPx(), center = hub)

        vehicles.forEach { vehicle ->
            val pos = project(vehicle.latitude, vehicle.longitude, w, h)
            val isTrip = vehicle.resolvedAvailability() == VehicleAvailability.ON_TRIP
            val markerColor = if (vehicle.gpsActive) ElectricCyan else if (isTrip) StatusRed else StatusGreen
            val isSelected = vehicle.id == selectedVehicleId

            if (isSelected || vehicle.gpsActive) {
                drawCircle(
                    color = markerColor.copy(alpha = pulseAlpha),
                    radius = pulseRadius.dp.toPx(),
                    center = pos
                )
            }
            if (isSelected) {
                drawCircle(
                    color = MaxGold,
                    radius = 11.dp.toPx(),
                    center = pos,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
            drawCircle(color = MidnightNavy, radius = 8.dp.toPx(), center = pos)
            drawCircle(color = markerColor, radius = 5.5.dp.toPx(), center = pos)
        }

        if (liveDeviceGps != null) {
            val gpsPos = project(liveDeviceGps.latitude, liveDeviceGps.longitude, w, h)
            drawCircle(ElectricCyan.copy(alpha = pulseAlpha), radius = (pulseRadius + 4f).dp.toPx(), center = gpsPos)
            drawCircle(TextPureWhite, radius = 7.dp.toPx(), center = gpsPos)
            drawCircle(ElectricCyan, radius = 4.5.dp.toPx(), center = gpsPos)
        }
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
