package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FleetVehicle
import com.example.data.model.GpsTelemetryEngine
import com.example.data.model.MotionState
import com.example.data.model.TelemetryLogType
import com.example.data.model.VehicleShiftTelemetry
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.TextOffWhite
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue
import kotlin.math.roundToInt

@Composable
fun DriverMorningOdometerCardAndroid(
    vehicle: FleetVehicle,
    telemetry: VehicleShiftTelemetry,
    isGpsRunning: Boolean,
    onStartShiftAndGps: (Int) -> Unit,
    onEndShiftAndGps: () -> Unit
) {
    val isTa = LocalAppStrings.current.language == AppLanguage.TA
    var odoText by remember(vehicle.id, telemetry.morningOdometerKm) {
        mutableStateOf(telemetry.morningOdometerKm.toString())
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(vehicle.id, telemetry.morningOdometerKm) {
        odoText = telemetry.morningOdometerKm.toString()
        validationError = null
    }

    val isMoving = telemetry.motionState == MotionState.MOVING &&
        telemetry.currentSpeedKmh > GpsTelemetryEngine.MOVING_SPEED_THRESHOLD_KMH
    val stoppageLogs = remember(telemetry.logs) {
        telemetry.logs.filter { it.type == TelemetryLogType.STOPPAGE }.takeLast(4).reversed()
    }

    GlassCard(
        goldAccent = true,
        modifier = Modifier.testTag("driver_morning_odometer_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isTa) {
                        "காலை ஓடோமீட்டர் & GPS தொடக்கம்"
                    } else {
                        "MORNING ODOMETER & START SHIFT GPS"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaxGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
                Text(
                    text = "${vehicle.regNumber} • ${vehicle.driverName}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = TextPureWhite,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = if (isTa) {
                        "ஜீரோ-ஹார்டுவேர் GPS ஓடோமீட்டர், வேகம், ஓடிய & நின்ற நேரம்"
                    } else {
                        "Zero-Hardware GPS Odometer, Speed, Moving & Stoppage Telemetry"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 10.5.sp)
                )
            }
            Spacer(Modifier.width(6.dp))
            StatusBadge(
                label = GpsTelemetryEngine.formatRadarBadgeText(telemetry, isTa),
                color = if (isMoving) StatusGreen else MaxGold,
                backgroundColor = if (isMoving) StatusGreenBg else StatusAmberBg,
                modifier = Modifier.testTag("driver_motion_state_badge")
            )
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = odoText,
            onValueChange = { raw ->
                odoText = raw.filter { it.isDigit() }.take(7)
                validationError = null
            },
            label = {
                Text(
                    if (isTa) "காலை டாஷ்போர்டு ஓடோமீட்டர் (Opening KM)" else "Morning Dashboard Odometer (Opening KM)",
                    fontSize = 11.sp
                )
            },
            placeholder = { Text("45210", color = TextSilverBlue) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaxGold,
                unfocusedBorderColor = ElectricCyan.copy(alpha = 0.5f),
                focusedTextColor = TextPureWhite,
                unfocusedTextColor = TextPureWhite,
                focusedLabelColor = MaxGold,
                unfocusedLabelColor = TextSilverBlue,
                focusedContainerColor = MidnightNavy.copy(alpha = 0.78f),
                unfocusedContainerColor = MidnightNavy.copy(alpha = 0.78f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("morning_odometer_input")
        )

        if (validationError != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = validationError!!,
                style = MaterialTheme.typography.bodySmall.copy(color = StatusRed, fontSize = 11.sp)
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GoldGradientButton(
                text = if (isTa) "ஷிப்ட் & GPS தொடங்கு" else "START SHIFT & LIVE GPS",
                icon = Icons.Rounded.PlayArrow,
                testTag = "start_shift_gps_btn",
                modifier = Modifier.weight(1.4f),
                onClick = {
                    val parsed = odoText.toIntOrNull()
                    if (parsed == null || parsed <= 0) {
                        validationError = if (isTa) {
                            "சரியான காலை ஓடோமீட்டர் எண்ணை உள்ளிடவும் (எ.கா. 45210)"
                        } else {
                            "Enter a valid morning odometer reading (e.g., 45210)."
                        }
                    } else {
                        onStartShiftAndGps(parsed)
                    }
                }
            )
            OutlinedButton(
                onClick = onEndShiftAndGps,
                enabled = telemetry.shiftActive || isGpsRunning,
                border = BorderStroke(1.dp, StatusRed.copy(alpha = if (telemetry.shiftActive || isGpsRunning) 0.9f else 0.35f)),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(0.8f)
                    .height(48.dp)
                    .testTag("end_shift_gps_btn")
            ) {
                Icon(Icons.Rounded.Stop, contentDescription = null, tint = StatusRed, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(3.dp))
                Text(if (isTa) "முடி" else "END", color = StatusRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(10.dp))

        // Opening KM + GPS KM = Live Current KM Strip
        Surface(
            color = MidnightNavy.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, MaxGold.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("live_odometer_equation")
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = if (isTa) {
                        "நேரடி ஓடோமீட்டர் கணக்கீடு (OPENING + GPS = LIVE KM)"
                    } else {
                        "LIVE ODOMETER ACCUMULATOR (OPENING + GPS KM = LIVE KM)"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan, fontSize = 9.sp)
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${telemetry.morningOdometerKm} + ${"%.1f".format(telemetry.gpsDistanceKm)} GPS =",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${"%.1f".format(telemetry.liveCurrentOdometerKm)} km",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaxGold,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        modifier = Modifier.testTag("driver_live_odometer_value")
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // 4 Motion & Stoppage Telemetry Tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TelemetryMiniCard(
                label = if (isTa) "நேரடி வேகம்" else "LIVE SPEED",
                value = "${telemetry.currentSpeedKmh.roundToInt()} km/h",
                accent = if (isMoving) StatusGreen else MaxGold,
                icon = Icons.Rounded.Speed,
                modifier = Modifier
                    .weight(1f)
                    .testTag("driver_live_speed_tile")
            )
            TelemetryMiniCard(
                label = if (isTa) "இன்றைய GPS கி.மீ" else "TODAY GPS KM",
                value = "+${"%.1f".format(telemetry.gpsDistanceKm)} km",
                accent = ElectricCyan,
                icon = Icons.Rounded.DirectionsCar,
                modifier = Modifier
                    .weight(1f)
                    .testTag("driver_gps_km_tile")
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TelemetryMiniCard(
                label = if (isTa) "ஓடிய நேரம் (Moving)" else "MOVING TIME",
                value = GpsTelemetryEngine.formatDurationCompact(telemetry.movingSeconds, isTa),
                accent = StatusGreen,
                icon = Icons.Rounded.AccessTime,
                modifier = Modifier
                    .weight(1f)
                    .testTag("driver_moving_time")
            )
            TelemetryMiniCard(
                label = if (isTa) "நின்ற நேரம் (Stoppage)" else "IDLE / STOPPAGE",
                value = GpsTelemetryEngine.formatDurationCompact(telemetry.stoppageSeconds, isTa),
                accent = MaxGold,
                icon = Icons.Rounded.PauseCircle,
                modifier = Modifier
                    .weight(1f)
                    .testTag("driver_stoppage_time")
            )
        }

        Spacer(Modifier.height(8.dp))

        // Automatic Stoppage Log
        Surface(
            color = MidnightNavy.copy(alpha = 0.76f),
            border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.25f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("driver_stoppage_log")
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = if (isTa) {
                        "நிறுத்தப் பதிவேடு (தானியங்கி ≤ 3 km/h கண்டறிதல்)"
                    } else {
                        "AUTOMATIC STOPPAGE LOG (SPEED ≤ 3 KM/H)"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(color = MaxGold, fontWeight = FontWeight.Bold)
                )
                if (stoppageLogs.isEmpty()) {
                    Text(
                        text = if (isTa) {
                            "வாகனம் ≤ 3 km/h வேகத்தில் நின்றால் இடத்தின் பெயருடன் தானாக பதிவாகும்."
                        } else {
                            "No stoppages logged yet. Idle durations ≤ 3 km/h are automatically logged with location."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 11.sp)
                    )
                } else {
                    stoppageLogs.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(StatusAmberBg)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaxGold, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = GpsTelemetryEngine.formatStoppageDescription(entry, isTa),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = TextPureWhite,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${GpsTelemetryEngine.formatTimeHhMm(entry.startTimestampMillis)}–${GpsTelemetryEngine.formatTimeHhMm(entry.endTimestampMillis)}",
                                color = ElectricCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryMiniCard(
    label: String,
    value: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MidnightNavy.copy(alpha = 0.78f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(color = TextSilverBlue, fontSize = 9.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(color = accent, fontWeight = FontWeight.ExtraBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/* ============================================================================
 * ALL 20 CABS LIVE TELEMETRY RADAR (TILE 2 FLEET RADAR + MANAGER MODE)
 * ========================================================================== */
@Composable
fun Fleet20CabTelemetryRadarAndroid(
    vehicles: List<FleetVehicle>,
    telemetryMap: Map<String, VehicleShiftTelemetry>,
    selectedVehicleId: String?,
    onSelectVehicle: (String) -> Unit
) {
    val isTa = LocalAppStrings.current.language == AppLanguage.TA
    val movingCount = vehicles.count { v ->
        val t = telemetryMap[v.id]
        t != null && t.motionState == MotionState.MOVING && t.currentSpeedKmh > GpsTelemetryEngine.MOVING_SPEED_THRESHOLD_KMH
    }
    val idleCount = vehicles.size - movingCount

    GlassCard(
        goldAccent = true,
        modifier = Modifier.testTag("fleet_radar_20_cabs")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isTa) "20 கார்கள் நேரடி GPS ரேடார்" else "ALL 20 CABS LIVE TELEMETRY RADAR",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaxGold, fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    text = if (isTa) {
                        "பச்சை = ஓடுகிறது • தங்க மஞ்சள் = நிறுத்தம் + இன்றைய GPS கி.மீ"
                    } else {
                        "Emerald = MOVING (>3 km/h) • Amber = IDLE / PARKED + Today GPS KM"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 10.5.sp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                StatusBadge("$movingCount ${if (isTa) "ஓடு" else "MOV"}", StatusGreen, StatusGreenBg)
                StatusBadge("$idleCount ${if (isTa) "நில்" else "IDLE"}", MaxGold, StatusAmberBg)
            }
        }

        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            vehicles.forEach { v ->
                val tel = telemetryMap[v.id]
                val isMoving = tel != null &&
                    tel.motionState == MotionState.MOVING &&
                    tel.currentSpeedKmh > GpsTelemetryEngine.MOVING_SPEED_THRESHOLD_KMH
                val isSel = selectedVehicleId == v.id
                val badgeText = if (tel != null) {
                    GpsTelemetryEngine.formatRadarBadgeText(tel, isTa)
                } else {
                    if (isTa) "நிறுத்தம்" else "IDLE / PARKED"
                }
                val gpsKm = tel?.gpsDistanceKm ?: 0.0
                val liveOdo = tel?.liveCurrentOdometerKm ?: 0.0

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectVehicle(v.id) }
                        .testTag("radar_cab_row_${v.id}"),
                    color = if (isSel) MaxGold.copy(alpha = 0.14f) else MidnightNavy.copy(alpha = 0.78f),
                    border = BorderStroke(
                        if (isSel) 1.2.dp else 0.9.dp,
                        when {
                            isSel -> MaxGold
                            isMoving -> StatusGreen.copy(alpha = 0.55f)
                            else -> StatusAmber.copy(alpha = 0.38f)
                        }
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${v.regNumber} • ${v.driverName}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = MaxGold,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${v.modelName} • Odo: ${"%.1f".format(liveOdo)} km",
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 10.sp)
                                )
                            }
                            Text(
                                text = if (isTa) "GPS: ${"%.1f".format(gpsKm)} கி.மீ" else "GPS: ${"%.1f".format(gpsKm)} km",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                modifier = Modifier.testTag("radar_gps_km_${v.id}")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = if (isMoving) StatusGreenBg else StatusAmberBg,
                                border = BorderStroke(0.8.dp, if (isMoving) StatusGreen else MaxGold),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("radar_badge_${v.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (isMoving) StatusGreen else MaxGold)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (isMoving) StatusGreen else MaxGold,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (tel != null) {
                                Text(
                                    text = if (isTa) {
                                        "ஓடு ${GpsTelemetryEngine.formatDurationCompact(tel.movingSeconds, true)} • நில் ${GpsTelemetryEngine.formatDurationCompact(tel.stoppageSeconds, true)}"
                                    } else {
                                        "Run ${GpsTelemetryEngine.formatDurationCompact(tel.movingSeconds)} • Idle ${GpsTelemetryEngine.formatDurationCompact(tel.stoppageSeconds)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 9.5.sp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
