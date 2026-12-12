package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AdvisorTripMode
import com.example.ai.FareAdvisorResult
import com.example.ai.MaxTrackAiService
import com.example.data.model.TariffPlan
import com.example.data.model.TripType
import com.example.data.model.VehicleSeatCategory
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassInputBackground
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.StatusCyanBg
import com.example.ui.theme.TextOffWhite
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue
import kotlinx.coroutines.launch

@Composable
fun FareAdvisorDialog(
    tariffs: List<TariffPlan>,
    initialPickup: String = "Dindigul Bus Stand",
    initialDrop: String = "Kodaikanal Hill Station",
    initialTripType: TripType = TripType.OUTSTATION,
    initialCategory: VehicleSeatCategory = VehicleSeatCategory.SEATER_4,
    onApplyRoute: ((String, String, TripType, VehicleSeatCategory) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var pickup by remember { mutableStateOf(initialPickup.ifBlank { "Dindigul Bus Stand" }) }
    var drop by remember { mutableStateOf(initialDrop.ifBlank { "Kodaikanal Hill Station" }) }
    var tripMode by remember {
        mutableStateOf(
            when (initialTripType) {
                TripType.AIRPORT -> AdvisorTripMode.AIRPORT
                TripType.LOCAL -> AdvisorTripMode.LOCAL_PACKAGE
                TripType.OUTSTATION -> AdvisorTripMode.ONE_WAY
            }
        )
    }
    var category by remember { mutableStateOf(initialCategory) }
    var isLoading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<FareAdvisorResult?>(null) }

    fun calculate() {
        scope.launch {
            isLoading = true
            result = MaxTrackAiService.adviseTripFare(
                pickup = pickup,
                drop = drop,
                tripMode = tripMode,
                vehicleCategory = category,
                tariffs = tariffs,
                language = strings.language
            )
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        calculate()
    }

    val mappedTripType = when (tripMode) {
        AdvisorTripMode.AIRPORT -> TripType.AIRPORT
        AdvisorTripMode.LOCAL_PACKAGE -> TripType.LOCAL
        else -> TripType.OUTSTATION
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaxGold,
        unfocusedBorderColor = ElectricCyan.copy(alpha = 0.4f),
        focusedContainerColor = GlassInputBackground,
        unfocusedContainerColor = GlassInputBackground,
        focusedTextColor = TextPureWhite,
        unfocusedTextColor = TextOffWhite,
        focusedLabelColor = MaxGold,
        unfocusedLabelColor = TextSilverBlue
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        title = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaxGold, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.aiFareAdvisorTitle,
                        style = MaterialTheme.typography.titleMedium.copy(color = MaxGold, fontWeight = FontWeight.Bold)
                    )
                }
                Text(
                    text = strings.aiFareAdvisorSubtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("fare_advisor_dialog"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = pickup,
                    onValueChange = { pickup = it },
                    label = { Text(strings.pickupLabel) },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = drop,
                    onValueChange = { drop = it },
                    label = { Text(strings.dropLabel) },
                    placeholder = { Text("Palani, Kodaikanal, Munnar, Madurai Airport...") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AdvisorTripMode.entries.forEach { mode ->
                        val sel = tripMode == mode
                        val label = when {
                            strings.language == AppLanguage.TA && mode == AdvisorTripMode.ONE_WAY -> "ஒரு வழி"
                            strings.language == AppLanguage.TA && mode == AdvisorTripMode.ROUND_TRIP -> "போய் வர"
                            strings.language == AppLanguage.TA && mode == AdvisorTripMode.LOCAL_PACKAGE -> "உள்ளூர்"
                            strings.language == AppLanguage.TA && mode == AdvisorTripMode.AIRPORT -> "விமான நிலையம்"
                            else -> mode.displayName
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { tripMode = mode },
                            color = if (sel) MaxGold else GlassSurfaceElevated,
                            border = BorderStroke(0.8.dp, if (sel) MaxGold else ElectricCyan.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (sel) MidnightNavy else TextPureWhite,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VehicleSeatCategory.entries.forEach { cat ->
                        val sel = category == cat
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { category = cat },
                            color = if (sel) ElectricCyan else GlassSurfaceElevated,
                            border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = cat.displayName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (sel) MidnightNavy else TextPureWhite,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                GoldGradientButton(
                    text = if (isLoading) strings.aiThinkingLabel else strings.aiCalculateRouteCta,
                    icon = Icons.Rounded.Calculate,
                    loading = isLoading,
                    testTag = "advisor_calculate_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { calculate() }
                )

                if (isLoading && result == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = MaxGold, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                }

                result?.let { res ->
                    Surface(
                        color = GlassSurfaceElevated,
                        border = BorderStroke(1.dp, MaxGold.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusBadge(res.engineLabel, ElectricCyan, StatusCyanBg)
                                Text(
                                    text = "${res.distanceKm} km • ${res.estimatedDuration}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = MaxGold, fontWeight = FontWeight.Bold)
                                )
                            }

                            AdvisorFareRow("Tariff Fare (${res.billedKm} km)", "₹${res.baseOrDistanceFareInr}")
                            if (res.driverBattaInr > 0L) {
                                AdvisorFareRow("Driver Batta", "₹${res.driverBattaInr}")
                            }
                            AdvisorFareRow("Est. Tolls / Permits", "₹${res.estimatedTollPermitInr}")
                            HorizontalDivider(color = MaxGold.copy(alpha = 0.35f))
                            AdvisorFareRow("TOTAL ESTIMATE", "₹${res.totalEstimatedFareInr}", highlight = true)

                            Text(
                                text = "Live Tariff: ${res.tariffRuleApplied}",
                                style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan, fontSize = 10.sp)
                            )

                            res.tollPermitNotes.forEach { note ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaxGold, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(note, style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite, fontSize = 11.sp))
                                }
                            }

                            res.routeHighlights.forEach { hl ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(Icons.Rounded.Place, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(hl, style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 11.sp))
                                }
                            }

                            Surface(
                                color = MidnightNavy.copy(alpha = 0.85f),
                                border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "✨ ${res.aiAdvice}",
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextPureWhite, fontSize = 11.5.sp),
                                    modifier = Modifier.padding(9.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (onApplyRoute != null) {
                TextButton(
                    onClick = {
                        onApplyRoute(pickup, drop, mappedTripType, category)
                        onDismiss()
                    }
                ) {
                    Text(strings.aiApplyToBookingCta, color = MaxGold, fontWeight = FontWeight.Bold)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(strings.closeCta, color = MaxGold, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            if (onApplyRoute != null) {
                TextButton(onClick = onDismiss) {
                    Text(strings.closeCta, color = TextSilverBlue)
                }
            }
        }
    )
}

@Composable
private fun AdvisorFareRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                color = if (highlight) MaxGold else TextSilverBlue,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal
            )
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                color = if (highlight) MaxGold else TextPureWhite,
                fontWeight = FontWeight.Bold,
                fontSize = if (highlight) 14.sp else 12.sp
            )
        )
    }
}
