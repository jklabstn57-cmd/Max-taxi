package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.model.ShiftAuditStatus
import com.example.data.model.TelemetryLogType
import com.example.data.model.VehicleShiftTelemetry
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun TaxiOdometerAuditSectionAndroid(
    vehicle: FleetVehicle,
    telemetry: VehicleShiftTelemetry,
    onUpdateManualClosingOdometer: (String, Int) -> Unit,
    onVerifyShiftAudit: (String) -> Unit,
    onFlagShiftDiscrepancy: (String, String?) -> Unit,
    onResetDailyShift: (FleetVehicle) -> Unit
) {
    val isTa = LocalAppStrings.current.language == AppLanguage.TA
    var closingText by remember(vehicle.id, telemetry.manualClosingOdometerKm, telemetry.liveCurrentOdometerKm) {
        mutableStateOf(
            (telemetry.manualClosingOdometerKm ?: telemetry.liveCurrentOdometerKm.roundToInt()).toString()
        )
    }

    LaunchedEffect(telemetry.manualClosingOdometerKm, telemetry.liveCurrentOdometerKm) {
        closingText = (telemetry.manualClosingOdometerKm ?: telemetry.liveCurrentOdometerKm.roundToInt()).toString()
    }

    val isMoving = telemetry.motionState == MotionState.MOVING &&
        telemetry.currentSpeedKmh > GpsTelemetryEngine.MOVING_SPEED_THRESHOLD_KMH

    val borderColor = when (telemetry.auditStatus) {
        ShiftAuditStatus.DISCREPANCY_FLAGGED -> StatusRed.copy(alpha = 0.78f)
        ShiftAuditStatus.VERIFIED -> StatusGreen.copy(alpha = 0.65f)
        ShiftAuditStatus.PENDING -> MaxGold.copy(alpha = 0.38f)
    }

    val auditLabel = when (telemetry.auditStatus) {
        ShiftAuditStatus.VERIFIED -> if (isTa) "சரிபார்க்கப்பட்டது" else "VERIFIED"
        ShiftAuditStatus.DISCREPANCY_FLAGGED -> if (isTa) "முரண்பாடு (FLAGGED)" else "FLAGGED"
        ShiftAuditStatus.PENDING -> if (isTa) "தணிக்கை நிலுவை" else "PENDING"
    }
    val auditColor = when (telemetry.auditStatus) {
        ShiftAuditStatus.VERIFIED -> StatusGreen
        ShiftAuditStatus.DISCREPANCY_FLAGGED -> StatusRed
        ShiftAuditStatus.PENDING -> ElectricCyan
    }
    val auditBg = when (telemetry.auditStatus) {
        ShiftAuditStatus.VERIFIED -> StatusGreenBg
        ShiftAuditStatus.DISCREPANCY_FLAGGED -> StatusRedBg
        ShiftAuditStatus.PENDING -> ElectricCyan.copy(alpha = 0.14f)
    }

    Surface(
        color = MidnightNavy.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("taxi_audit_section_${vehicle.id}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isTa) "GPS ஓடோமீட்டர் தணிக்கை" else "GPS ODOMETER AUDIT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaxGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
                StatusBadge(
                    label = auditLabel,
                    color = auditColor,
                    backgroundColor = auditBg,
                    modifier = Modifier.testTag("audit_status_badge_${vehicle.id}")
                )
            }

            // Live Motion Status Chip
            StatusBadge(
                label = GpsTelemetryEngine.formatRadarBadgeText(telemetry, isTa),
                color = if (isMoving) StatusGreen else MaxGold,
                backgroundColor = if (isMoving) StatusGreenBg else StatusAmberBg
            )

            // 3-Metric Odometer Row: Morning / +GPS / Est. Closing
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AuditMiniTile(
                    label = if (isTa) "காலை ஓடோமீட்டர்" else "Morning Odo",
                    value = "${telemetry.morningOdometerKm} km",
                    accent = TextPureWhite,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audit_morning_odo_${vehicle.id}")
                )
                AuditMiniTile(
                    label = if (isTa) "+GPS தூரம்" else "+GPS Today",
                    value = "+${"%.1f".format(telemetry.gpsDistanceKm)} km",
                    accent = ElectricCyan,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audit_gps_km_${vehicle.id}")
                )
                AuditMiniTile(
                    label = if (isTa) "இறுதி ஓடோமீட்டர்" else "Est. Closing",
                    value = "${"%.1f".format(telemetry.liveCurrentOdometerKm)} km",
                    accent = MaxGold,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audit_closing_odo_${vehicle.id}")
                )
            }

            // 2-Metric Time Row: Total Moving Time & Total Stoppage Time
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AuditMiniTile(
                    label = if (isTa) "மொத்த ஓடிய நேரம்" else "Total Moving Time",
                    value = GpsTelemetryEngine.formatDurationCompact(telemetry.movingSeconds, isTa),
                    accent = StatusGreen,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audit_moving_time_${vehicle.id}")
                )
                AuditMiniTile(
                    label = if (isTa) "மொத்த நின்ற நேரம்" else "Total Stoppage Time",
                    value = GpsTelemetryEngine.formatDurationCompact(telemetry.stoppageSeconds, isTa),
                    accent = MaxGold,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audit_stoppage_time_${vehicle.id}")
                )
            }

            // Manual Closing Odometer Discrepancy Check Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = closingText,
                    onValueChange = { raw -> closingText = raw.filter { it.isDigit() }.take(7) },
                    label = {
                        Text(
                            if (isTa) "இறுதி ஓடோமீட்டர் சோதனை" else "Manual Closing Odo",
                            fontSize = 10.sp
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
                        unfocusedLabelColor = TextSilverBlue,
                        focusedContainerColor = MidnightNavy,
                        unfocusedContainerColor = MidnightNavy
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audit_closing_odo_input_${vehicle.id}")
                )
                OutlinedButton(
                    onClick = {
                        val parsed = closingText.toIntOrNull()
                        if (parsed != null && parsed > 0) {
                            onUpdateManualClosingOdometer(vehicle.id, parsed)
                        }
                    },
                    border = BorderStroke(1.dp, ElectricCyan),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("audit_check_discrepancy_btn_${vehicle.id}")
                ) {
                    Text(if (isTa) "ஒப்பிடு" else "CHECK", color = ElectricCyan, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (telemetry.auditStatus == ShiftAuditStatus.DISCREPANCY_FLAGGED ||
                abs(telemetry.discrepancyKm) > GpsTelemetryEngine.DISCREPANCY_TOLERANCE_KM ||
                telemetry.discrepancyNote.isNotBlank()
            ) {
                val isFlagged = telemetry.auditStatus == ShiftAuditStatus.DISCREPANCY_FLAGGED
                Surface(
                    color = if (isFlagged) StatusRedBg else StatusGreenBg,
                    border = BorderStroke(0.9.dp, if (isFlagged) StatusRed else StatusGreen),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audit_discrepancy_banner_${vehicle.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isFlagged) Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (isFlagged) StatusRed else StatusGreen,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = telemetry.discrepancyNote.ifBlank {
                                if (isTa) {
                                    "ஓடோமீட்டர் வேறுபாடு: ${if (telemetry.discrepancyKm > 0) "+" else ""}${telemetry.discrepancyKm} கி.மீ"
                                } else {
                                    "Manual vs GPS variance: ${if (telemetry.discrepancyKm > 0) "+" else ""}${telemetry.discrepancyKm} km"
                                }
                            },
                            style = MaterialTheme.typography.bodySmall.copy(color = TextPureWhite, fontSize = 10.5.sp)
                        )
                    }
                }
            }

            // Chronological Stoppage & Movement Log
            Surface(
                color = MidnightNavy,
                border = BorderStroke(0.7.dp, ElectricCyan.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("taxi_stoppage_log_${vehicle.id}")
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isTa) {
                            "நிறுத்தம் & இயக்கப் பதிவேடு (${telemetry.logs.size})"
                        } else {
                            "STOPPAGE & MOVEMENT LOG (${telemetry.logs.size})"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan, fontSize = 9.5.sp)
                    )
                    if (telemetry.logs.isEmpty()) {
                        Text(
                            text = if (isTa) "இன்று நிறுத்தப் பதிவு இல்லை." else "No stoppage or movement logs today.",
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 10.5.sp)
                        )
                    } else {
                        telemetry.logs.takeLast(4).reversed().forEach { entry ->
                            val isStop = entry.type == TelemetryLogType.STOPPAGE
                            val isMove = entry.type == TelemetryLogType.MOVEMENT
                            val rowText = when {
                                isStop -> GpsTelemetryEngine.formatStoppageDescription(entry, isTa)
                                isMove -> if (isTa) {
                                    "${entry.locationNameTa} — ${"%.1f".format(entry.distanceKm)} கி.மீ (${entry.avgSpeedKmh} km/h)"
                                } else {
                                    "Moved ${"%.1f".format(entry.distanceKm)} km near ${entry.locationNameEn} (${entry.avgSpeedKmh} km/h)"
                                }
                                entry.type == TelemetryLogType.SHIFT_START -> if (isTa) {
                                    "ஷிப்ட் தொடக்கம் @ ${entry.locationNameTa}"
                                } else {
                                    "Shift Started @ ${entry.locationNameEn}"
                                }
                                else -> if (isTa) {
                                    "ஷிப்ட் முடிவு @ ${entry.locationNameTa}"
                                } else {
                                    "Shift Ended @ ${entry.locationNameEn}"
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (isStop) StatusAmberBg else StatusGreenBg.copy(alpha = 0.5f))
                                    .padding(horizontal = 7.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = if (isStop) Icons.Rounded.LocationOn else Icons.Rounded.Navigation,
                                        contentDescription = null,
                                        tint = if (isStop) MaxGold else StatusGreen,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = rowText,
                                        style = MaterialTheme.typography.bodySmall.copy(color = TextPureWhite, fontSize = 10.5.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = GpsTelemetryEngine.formatTimeHhMm(entry.startTimestampMillis),
                                    color = ElectricCyan,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Owner/Admin Remote Audit Actions: Verify / Flag / Reset Shift
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { onVerifyShiftAudit(vehicle.id) },
                    border = BorderStroke(0.9.dp, StatusGreen),
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audit_verify_btn_${vehicle.id}")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(if (isTa) "சரிபார்" else "VERIFY", color = StatusGreen, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onFlagShiftDiscrepancy(vehicle.id, null) },
                    border = BorderStroke(0.9.dp, StatusRed),
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audit_flag_btn_${vehicle.id}")
                ) {
                    Icon(Icons.Rounded.Flag, contentDescription = null, tint = StatusRed, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(if (isTa) "தவறு" else "FLAG", color = StatusRed, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onResetDailyShift(vehicle) },
                    border = BorderStroke(0.9.dp, MaxGold),
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("audit_reset_btn_${vehicle.id}")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = MaxGold, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(if (isTa) "மீட்டமை" else "RESET", color = MaxGold, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun AuditMiniTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MidnightNavy,
        border = BorderStroke(0.7.dp, accent.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(color = TextSilverBlue, fontSize = 8.5.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
