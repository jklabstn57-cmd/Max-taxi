package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.FleetVehicle
import com.example.data.model.TariffPlan
import com.example.data.model.UserRole
import com.example.ui.components.DeveloperPartnerFooter
import com.example.ui.components.FareAdvisorDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.MaxTrackWordmark
import com.example.ui.components.dialPhoneNumber
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DeepRoyalBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.TextOffWhite
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue

enum class DrawerModalType {
    TARIFF,
    DRIVER_DUTY,
    PROFILES,
    ABOUT,
    TERMS
}

@Composable
fun MaxTrackDrawerContent(
    activeRole: UserRole,
    activeDriverVehicle: FleetVehicle?,
    onOpenProfiles: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenTariff: () -> Unit,
    onToggleDriverDuty: (FleetVehicle, Boolean) -> Unit,
    onOpenDriverDutyPicker: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenTerms: () -> Unit,
    onShareApp: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    ModalDrawerSheet(
        drawerContainerColor = MidnightNavy,
        drawerContentColor = TextOffWhite,
        modifier = Modifier.width(305.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.max_track_logo),
                        contentDescription = stringResource(R.string.cd_brand_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.2.dp, MaxGold, RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        MaxTrackWordmark(fontSize = 18.sp)
                        Text(
                            text = strings.tagline,
                            style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan, fontSize = 8.5.sp)
                        )
                        Text(
                            text = "Phase 1 Operational Trial • ${activeRole.displayName}",
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                        )
                    }
                }

                HorizontalDivider(color = ElectricCyan.copy(alpha = 0.25f))

                if (activeDriverVehicle != null) {
                    Surface(
                        color = GlassSurfaceElevated,
                        border = BorderStroke(1.dp, if (activeDriverVehicle.onDuty) StatusGreen.copy(alpha = 0.6f) else ElectricCyan.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "DRIVER DUTY TOGGLE",
                                    style = MaterialTheme.typography.labelSmall.copy(color = MaxGold)
                                )
                                Text(
                                    text = "${activeDriverVehicle.regNumber} • ${activeDriverVehicle.driverName}",
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextPureWhite)
                                )
                            }
                            Switch(
                                checked = activeDriverVehicle.onDuty,
                                onCheckedChange = { onToggleDriverDuty(activeDriverVehicle, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MidnightNavy,
                                    checkedTrackColor = StatusGreen
                                ),
                                modifier = Modifier.testTag("drawer_quick_duty_switch")
                            )
                        }
                    }
                }

                DrawerMenuItem(
                    icon = Icons.Rounded.AccountCircle,
                    title = strings.drawerProfiles,
                    subtitle = "Customer, Driver, Manager & Owner profiles",
                    testTag = "drawer_item_profiles",
                    onClick = onOpenProfiles
                )
                DrawerMenuItem(
                    icon = Icons.Rounded.Language,
                    title = strings.drawerLanguage,
                    subtitle = "Current: ${strings.language.fullName} (Tap to switch live)",
                    testTag = "drawer_item_language",
                    onClick = onToggleLanguage
                )
                DrawerMenuItem(
                    icon = Icons.Rounded.CurrencyRupee,
                    title = strings.drawerTariff,
                    subtitle = "4S, 7S & 12+ Seater local & outstation rates",
                    testTag = "drawer_item_tariff",
                    onClick = onOpenTariff
                )
                DrawerMenuItem(
                    icon = Icons.Rounded.ToggleOn,
                    title = strings.drawerDuty,
                    subtitle = "Switch active vehicle & duty status",
                    testTag = "drawer_item_duty",
                    onClick = onOpenDriverDutyPicker
                )
                DrawerMenuItem(
                    icon = Icons.Rounded.Info,
                    title = strings.drawerAbout,
                    subtitle = "Dindigul next-generation mobility",
                    testTag = "drawer_item_about",
                    onClick = onOpenAbout
                )
                DrawerMenuItem(
                    icon = Icons.Rounded.Gavel,
                    title = strings.drawerTerms,
                    subtitle = "Billing, waiting, toll & cancellation policy",
                    testTag = "drawer_item_terms",
                    onClick = onOpenTerms
                )
                DrawerMenuItem(
                    icon = Icons.Rounded.Share,
                    title = strings.drawerShare,
                    subtitle = "Send Max Track booking desk info",
                    testTag = "drawer_item_share",
                    onClick = onShareApp
                )
            }

            Spacer(Modifier.height(16.dp))

            DeveloperPartnerFooter(
                onCallPartner = { dialPhoneNumber(context, "9600664552") },
                compact = true
            )
        }
    }
}

@Composable
private fun DrawerMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = GlassSurfaceDark,
        border = BorderStroke(0.7.dp, ElectricCyan.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaxGold,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = TextPureWhite,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 10.5.sp)
                )
            }
        }
    }
}

@Composable
fun EditableTariffDialog(
    tariffs: List<TariffPlan>,
    onUpdateTariff: (
        tariff: TariffPlan,
        baseFareInr: Long,
        baseKmIncluded: Long,
        perKmRateInr: Long,
        outstationPerKmInr: Long,
        driverBattaInr: Long,
        waitingChargePerHourInr: Long,
        airportFlatFareInr: Long,
        hillChargeInr: Long?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var editingTariff by remember { mutableStateOf<TariffPlan?>(null) }
    var showFareAdvisor by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        title = {
            Column {
                Text("MAX TRACK TARIFF CARD", style = MaterialTheme.typography.headlineMedium.copy(color = MaxGold))
                Text("Tap any category to edit live Dindigul rates", style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan))
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                tariffs.forEach { plan ->
                    val hillFee = com.example.data.model.TourAndTariffEngine.extractHillChargeInr(plan)
                    GlassCard(
                        goldAccent = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editingTariff = plan }
                            .testTag("tariff_edit_card_${plan.category.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plan.title, style = MaterialTheme.typography.titleSmall.copy(color = MaxGold, fontWeight = FontWeight.Bold))
                                Text(plan.subtitle, style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 10.sp))
                            }
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit tariff", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        TariffStatLine("Local Base (${plan.baseKmIncluded} km)", "₹${plan.baseFareInr}")
                        TariffStatLine("Extra Local / km", "₹${plan.perKmRateInr}/km")
                        TariffStatLine("Outstation / km", "₹${plan.outstationPerKmInr}/km")
                        TariffStatLine("Driver Batta / day", "₹${plan.driverBattaInr}")
                        TariffStatLine("Hill Charge / day", "₹$hillFee")
                        TariffStatLine("Waiting / hour", "₹${plan.waitingChargePerHourInr}")
                        TariffStatLine("Madurai Airport Flat", "₹${plan.airportFlatFareInr}")
                    }
                }

                OutlinedButton(
                    onClick = { showFareAdvisor = true },
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.75f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("tariff_open_fare_advisor_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaxGold, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.aiFareAdvisorCta, color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("DONE", color = MaxGold, fontWeight = FontWeight.Bold)
            }
        }
    )

    if (showFareAdvisor) {
        FareAdvisorDialog(
            tariffs = tariffs,
            onDismiss = { showFareAdvisor = false }
        )
    }

    if (editingTariff != null) {
        val t = editingTariff!!
        val initialHill = com.example.data.model.TourAndTariffEngine.extractHillChargeInr(t)
        var baseFare by remember(t.id) { mutableStateOf(t.baseFareInr.toString()) }
        var baseKm by remember(t.id) { mutableStateOf(t.baseKmIncluded.toString()) }
        var perKm by remember(t.id) { mutableStateOf(t.perKmRateInr.toString()) }
        var outKm by remember(t.id) { mutableStateOf(t.outstationPerKmInr.toString()) }
        var batta by remember(t.id) { mutableStateOf(t.driverBattaInr.toString()) }
        var hill by remember(t.id) { mutableStateOf(initialHill.toString()) }
        var waiting by remember(t.id) { mutableStateOf(t.waitingChargePerHourInr.toString()) }
        var airport by remember(t.id) { mutableStateOf(t.airportFlatFareInr.toString()) }

        AlertDialog(
            onDismissRequest = { editingTariff = null },
            containerColor = MidnightNavy,
            title = { Text("EDIT ${t.title.uppercase()}", style = MaterialTheme.typography.titleMedium.copy(color = MaxGold)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NumericTariffInput("Base Fare (₹)", baseFare) { baseFare = it }
                    NumericTariffInput("Included Base Km", baseKm) { baseKm = it }
                    NumericTariffInput("Local Extra / km (₹)", perKm) { perKm = it }
                    NumericTariffInput("Outstation / km (₹)", outKm) { outKm = it }
                    NumericTariffInput("Driver Batta / day (₹)", batta) { batta = it }
                    NumericTariffInput("Hill Charge / day (₹)", hill) { hill = it }
                    NumericTariffInput("Waiting / hr (₹)", waiting) { waiting = it }
                    NumericTariffInput("Airport Flat Package (₹)", airport) { airport = it }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateTariff(
                            t,
                            baseFare.toLongOrNull() ?: t.baseFareInr,
                            baseKm.toLongOrNull() ?: t.baseKmIncluded,
                            perKm.toLongOrNull() ?: t.perKmRateInr,
                            outKm.toLongOrNull() ?: t.outstationPerKmInr,
                            batta.toLongOrNull() ?: t.driverBattaInr,
                            waiting.toLongOrNull() ?: t.waitingChargePerHourInr,
                            airport.toLongOrNull() ?: t.airportFlatFareInr,
                            hill.toLongOrNull() ?: initialHill
                        )
                        editingTariff = null
                    },
                    modifier = Modifier.testTag("save_tariff_changes_button")
                ) {
                    Text("SAVE & SYNC", color = MaxGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTariff = null }) {
                    Text("CANCEL", color = TextSilverBlue)
                }
            }
        )
    }
}

@Composable
private fun TariffStatLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue))
        Text(value, style = MaterialTheme.typography.bodySmall.copy(color = TextPureWhite, fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun NumericTariffInput(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.all(Char::isDigit) && it.length <= 6) onValueChange(it) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaxGold,
            unfocusedBorderColor = ElectricCyan.copy(alpha = 0.45f),
            focusedTextColor = TextPureWhite,
            unfocusedTextColor = TextOffWhite
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun DriverDutyManagerDialog(
    vehicles: List<FleetVehicle>,
    selectedDriverVehicleId: String,
    onSelectDriverVehicle: (String) -> Unit,
    onToggleDuty: (FleetVehicle, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        title = { Text("DRIVER DUTY CONTROL", style = MaterialTheme.typography.headlineMedium.copy(color = MaxGold)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                vehicles.forEach { v ->
                    val isActive = v.id == selectedDriverVehicleId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectDriverVehicle(v.id) },
                        color = if (isActive) GlassSurfaceElevated else GlassSurfaceDark,
                        border = BorderStroke(1.dp, if (isActive) MaxGold else ElectricCyan.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(v.regNumber, style = MaterialTheme.typography.titleSmall.copy(color = MaxGold))
                                Text("${v.driverName} • ${v.modelName}", style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite))
                            }
                            Switch(
                                checked = v.onDuty,
                                onCheckedChange = { onToggleDuty(v, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MidnightNavy,
                                    checkedTrackColor = StatusGreen,
                                    uncheckedTrackColor = DeepRoyalBlue
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("CLOSE", color = MaxGold) }
        }
    )
}

@Composable
fun AboutMaxTrackDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        title = {
            Column {
                MaxTrackWordmark(fontSize = 20.sp)
                Text("NEXT GENERATION MOBILITY • DINDIGUL", style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "MAX TRACK CALL TAXI & CAB SERVICE is Dindigul's modern mobility and fleet dispatch platform serving local town commutes, Palani & Kodaikanal hill tours, corporate travel, and 24x7 Madurai & Trichy airport transfers.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextOffWhite)
                )
                Text(
                    "Phase 1 Operational Trial edition for Owner & Manager evaluation with Cloud Firestore real-time dispatch, genuine Android GPS tracking, Tamil & English support, and expandable TN57 fleet control.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                )
                HorizontalDivider(color = MaxGold.copy(alpha = 0.4f))
                Text(
                    "DIGITAL PARTNER: JK LABS TN57\nContact: 9600664552",
                    style = MaterialTheme.typography.labelMedium.copy(color = MaxGold)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("CLOSE", color = MaxGold) }
        }
    )
}

@Composable
fun TermsAndConditionsDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        title = { Text("TERMS & CONDITIONS", style = MaterialTheme.typography.headlineMedium.copy(color = MaxGold)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("1. Fare Calculation: Local trips are billed from base km + extra km rate. Outstation trips include minimum daily billing and driver batta.", style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite))
                Text("2. Toll, Parking & Permit: Highway tolls, hill entry permits (Kodaikanal/inter-state), and airport parking fees are payable at actuals.", style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite))
                Text("3. Waiting Charges: Complimentary 15 minutes at pickup; waiting beyond 15 minutes is billed per active tariff.", style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite))
                Text("4. Cancellations: Free cancellation before cab dispatch. Contact 0451-2 888 777 for schedule changes.", style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite))
                Text("5. Safety & GPS: Vehicles carry genuine Android GPS telemetry when driver GPS tracking is active.", style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("UNDERSTOOD", color = MaxGold) }
        }
    )
}
