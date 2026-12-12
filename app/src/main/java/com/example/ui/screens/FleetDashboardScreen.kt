package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.FleetAiInsights
import com.example.ai.MaxTrackAiService
import com.example.data.model.Booking
import com.example.data.model.BookingAdvanceStatus
import com.example.data.model.BookingPaymentVerification
import com.example.data.model.BookingStatus
import com.example.data.model.FleetCategory
import com.example.data.model.FleetExpansionConfig
import com.example.data.model.FleetTier
import com.example.data.model.FleetVehicle
import com.example.data.model.OwnerPaymentMasterConfig
import com.example.data.model.OwnerPaymentMasterEngine
import com.example.data.model.OwnerPaymentMasterStore
import com.example.data.model.TripType
import com.example.data.model.VehicleAvailability
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.WhatsAppDispatchDialog
import com.example.ui.components.dialPhoneNumber
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DeepRoyalBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassInputBackground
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
import com.example.ui.viewmodel.FleetSummaryMetrics
import kotlinx.coroutines.launch

private enum class FleetSection {
    DISPATCH, VEHICLES, CONTROL, REPORTS;

    fun label(strings: AppStrings, count: Int): String = when (this) {
        DISPATCH -> strings.fleetTabDispatch
        VEHICLES -> "${strings.fleetTabVehicles} ($count)"
        CONTROL -> strings.fleetTabControl
        REPORTS -> strings.fleetTabReports
    }
}

private enum class VehicleCategoryFilter(val label: String) {
    ALL("All"),
    SEDAN("Sedan"),
    SUV("SUV / Innova"),
    TEMPO("Tempo"),
    ALERTS("Alerts")
}

@Composable
fun FleetDashboardScreen(
    summary: FleetSummaryMetrics,
    vehicles: List<FleetVehicle>,
    bookings: List<Booking>,
    expansionConfig: FleetExpansionConfig,
    paymentConfig: OwnerPaymentMasterConfig = OwnerPaymentMasterStore.activeConfigFlow.value,
    paymentVerifications: Map<String, BookingPaymentVerification> = emptyMap(),
    onVerifyBookingAdvance: (String, Int, String) -> Unit = { _, _, _ -> },
    onAssignBooking: (Booking, FleetVehicle) -> Unit,
    onStartTrip: (Booking) -> Unit,
    onCompleteTrip: (Booking, Long) -> Unit,
    onCancelBooking: (Booking) -> Unit,
    onToggleVehicleDuty: (FleetVehicle, Boolean) -> Unit,
    onAddVehicle: (
        regNumber: String,
        modelName: String,
        category: FleetCategory,
        fleetTier: FleetTier,
        seatCapacity: Long,
        driverName: String,
        driverMobile: String,
        driverLicense: String,
        insuranceExpiry: String,
        permitExpiry: String,
        fitnessExpiry: String,
        nextServiceDue: String
    ) -> Unit,
    onUpdateVehicleDetails: (
        vehicle: FleetVehicle,
        modelName: String,
        category: FleetCategory,
        fleetTier: FleetTier,
        seatCapacity: Long,
        driverName: String,
        driverMobile: String,
        driverLicense: String,
        availabilityStatus: VehicleAvailability
    ) -> Unit,
    onUpdateVehicleCompliance: (
        vehicle: FleetVehicle,
        insuranceExpiry: String,
        permitExpiry: String,
        fitnessExpiry: String,
        nextServiceDue: String,
        serviceAlert: Boolean,
        availabilityStatus: VehicleAvailability
    ) -> Unit,
    onUpdateFleetExpansion: (
        ownEnabled: Boolean,
        partnerEnabled: Boolean,
        independentEnabled: Boolean
    ) -> Unit,
    onOpenTariffManager: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isTamil = strings.language == AppLanguage.TA
    val scope = rememberCoroutineScope()
    var activeSection by remember { mutableStateOf(FleetSection.DISPATCH) }
    var searchQuery by remember { mutableStateOf("") }
    var vehicleFilter by remember { mutableStateOf(VehicleCategoryFilter.ALL) }

    var bookingToAssign by remember { mutableStateOf<Booking?>(null) }
    var bookingToComplete by remember { mutableStateOf<Booking?>(null) }
    var vehicleToEditCompliance by remember { mutableStateOf<FleetVehicle?>(null) }
    var vehicleToEditDetails by remember { mutableStateOf<FleetVehicle?>(null) }
    var showAddVehicleModal by remember { mutableStateOf(false) }
    var invoiceBooking by remember { mutableStateOf<Booking?>(null) }
    var whatsAppBooking by remember { mutableStateOf<Booking?>(null) }
    var aiInsights by remember { mutableStateOf<FleetAiInsights?>(null) }
    var aiInsightsLoading by remember { mutableStateOf(false) }

    val dispatchBookings = remember(bookings) {
        bookings.filter {
            val s = it.resolvedStatus()
            s == BookingStatus.PENDING || s == BookingStatus.ASSIGNED || s == BookingStatus.ACTIVE
        }
    }

    val filteredVehicles = remember(vehicles, searchQuery, vehicleFilter) {
        vehicles.filter { v ->
            val matchesCat = when (vehicleFilter) {
                VehicleCategoryFilter.ALL -> true
                VehicleCategoryFilter.SEDAN -> v.resolvedCategory() == FleetCategory.SEDAN
                VehicleCategoryFilter.SUV -> v.resolvedCategory() == FleetCategory.SUV_INNOVA
                VehicleCategoryFilter.TEMPO -> v.resolvedCategory() == FleetCategory.TEMPO_TRAVELLER
                VehicleCategoryFilter.ALERTS -> v.serviceAlert || v.resolvedAvailability() == VehicleAvailability.MAINTENANCE
            }
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                v.regNumber.contains(q, ignoreCase = true) ||
                v.driverName.contains(q, ignoreCase = true) ||
                v.modelName.contains(q, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("fleet_dashboard_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.fleetHeaderSubtitle,
                                style = MaterialTheme.typography.labelSmall.copy(color = MaxGold)
                            )
                            Text(
                                text = strings.fleetHeaderTitle,
                                style = MaterialTheme.typography.headlineMedium.copy(color = TextPureWhite)
                            )
                        }
                        if (summary.serviceAlerts > 0) {
                            StatusBadge(
                                label = "${summary.serviceAlerts} Alerts",
                                color = StatusAmber,
                                backgroundColor = StatusAmberBg
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KpiMiniCard(strings.kpiTotalCabs, summary.totalVehicles.toString(), ElectricCyan, Modifier.weight(1f))
                        KpiMiniCard(strings.kpiAvailable, summary.availableVehicles.toString(), StatusGreen, Modifier.weight(1f))
                        KpiMiniCard(strings.kpiOnTrip, summary.vehiclesOnTrip.toString(), StatusRed, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KpiMiniCard(strings.kpiOnDuty, summary.driversOnDuty.toString(), StatusGreen, Modifier.weight(1f))
                        KpiMiniCard(strings.kpiPending, summary.pendingBookings.toString(), StatusAmber, Modifier.weight(1f))
                        KpiMiniCard(strings.kpiActiveTrips, summary.activeTrips.toString(), MaxGold, Modifier.weight(1f))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FleetSection.entries.forEach { section ->
                            val selected = activeSection == section
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { activeSection = section }
                                    .testTag("fleet_section_${section.name.lowercase()}"),
                                color = if (selected) MaxGold else MidnightNavy.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, if (selected) MaxGold else ElectricCyan.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = section.label(strings, vehicles.size),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (selected) MidnightNavy else TextPureWhite,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.5.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (activeSection) {
                FleetSection.DISPATCH -> {
                    if (dispatchBookings.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Rounded.AssignmentTurnedIn, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(44.dp))
                                    Spacer(Modifier.height(8.dp))
                                    Text("Dispatch Queue Clear", style = MaterialTheme.typography.titleMedium.copy(color = TextPureWhite))
                                    Text(
                                        "New bookings from customers appear here in real time.",
                                        style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                                    )
                                }
                            }
                        }
                    } else {
                        items(dispatchBookings, key = { it.id.ifBlank { it.bookingRef } }) { booking ->
                            DispatchBookingCard(
                                booking = booking,
                                paymentConfig = paymentConfig,
                                paymentVerifications = paymentVerifications,
                                isTamil = isTamil,
                                onVerifyAdvance = { advAmt, utr ->
                                    onVerifyBookingAdvance(booking.bookingRef, advAmt, utr)
                                },
                                onAssignClick = { bookingToAssign = booking },
                                onStartTripClick = { onStartTrip(booking) },
                                onCompleteTripClick = { bookingToComplete = booking },
                                onWhatsAppClick = { whatsAppBooking = booking },
                                onCancelClick = { onCancelBooking(booking) }
                            )
                        }
                    }
                }

                FleetSection.VEHICLES -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GoldGradientButton(
                                text = "+ ${strings.addVehicleCta}",
                                icon = Icons.Rounded.Add,
                                testTag = "fleet_add_vehicle_button",
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { showAddVehicleModal = true }
                            )

                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search TN57 reg, driver, or model...") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaxGold) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaxGold,
                                    unfocusedBorderColor = ElectricCyan.copy(alpha = 0.4f),
                                    focusedContainerColor = GlassInputBackground,
                                    unfocusedContainerColor = GlassInputBackground,
                                    focusedTextColor = TextPureWhite,
                                    unfocusedTextColor = TextOffWhite
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("fleet_vehicle_search")
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VehicleCategoryFilter.entries.forEach { f ->
                                    val sel = vehicleFilter == f
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable { vehicleFilter = f }
                                            .testTag("fleet_filter_${f.name.lowercase()}"),
                                        color = if (sel) ElectricCyan else MidnightNavy.copy(alpha = 0.7f),
                                        border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.45f)),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = f.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (sel) MidnightNavy else TextPureWhite
                                            ),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(filteredVehicles, key = { it.id.ifBlank { it.regNumber } }) { vehicle ->
                        FleetVehicleCard(
                            vehicle = vehicle,
                            onCallDriver = { dialPhoneNumber(context, vehicle.driverMobile) },
                            onToggleDuty = { checked -> onToggleVehicleDuty(vehicle, checked) },
                            onEditDetails = { vehicleToEditDetails = vehicle },
                            onEditCompliance = { vehicleToEditCompliance = vehicle }
                        )
                    }
                }

                FleetSection.CONTROL -> {
                    item {
                        GlassCard(goldAccent = true) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaxGold, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = strings.expansionTitle,
                                    style = MaterialTheme.typography.labelLarge.copy(color = MaxGold)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Configure active fleet tiers dynamically without rebuilding. Own TN57 fleet is enabled; Partner and Independent tiers start disabled and can be enabled anytime.",
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                            )
                            Spacer(Modifier.height(12.dp))

                            ExpansionToggleRow(
                                title = strings.ownFleetLabel,
                                subtitle = "Company-owned TN57 Sedans, Innovas & Tempo Travellers (${vehicles.count { it.resolvedTier() == FleetTier.OWN }} cabs)",
                                checked = expansionConfig.ownFleetEnabled,
                                testTag = "expansion_toggle_own",
                                onCheckedChange = { enabled ->
                                    onUpdateFleetExpansion(
                                        enabled,
                                        expansionConfig.partnerFleetEnabled,
                                        expansionConfig.independentFleetEnabled
                                    )
                                }
                            )
                            Spacer(Modifier.height(8.dp))
                            ExpansionToggleRow(
                                title = strings.partnerFleetLabel,
                                subtitle = "Attached travel agency partner cabs (${vehicles.count { it.resolvedTier() == FleetTier.PARTNER }} cabs)",
                                checked = expansionConfig.partnerFleetEnabled,
                                testTag = "expansion_toggle_partner",
                                onCheckedChange = { enabled ->
                                    onUpdateFleetExpansion(
                                        expansionConfig.ownFleetEnabled,
                                        enabled,
                                        expansionConfig.independentFleetEnabled
                                    )
                                }
                            )
                            Spacer(Modifier.height(8.dp))
                            ExpansionToggleRow(
                                title = strings.independentFleetLabel,
                                subtitle = "Verified independent owner-drivers (${vehicles.count { it.resolvedTier() == FleetTier.INDEPENDENT }} cabs)",
                                checked = expansionConfig.independentFleetEnabled,
                                testTag = "expansion_toggle_independent",
                                onCheckedChange = { enabled ->
                                    onUpdateFleetExpansion(
                                        expansionConfig.ownFleetEnabled,
                                        expansionConfig.partnerFleetEnabled,
                                        enabled
                                    )
                                }
                            )

                            Spacer(Modifier.height(12.dp))
                            Surface(
                                color = StatusGreenBg,
                                border = BorderStroke(0.8.dp, StatusGreen.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Unlimited Bookings & Expandable Fleet Capacity: ENABLED (Current: ${vehicles.size} vehicles, ${bookings.size} bookings)",
                                    style = MaterialTheme.typography.bodySmall.copy(color = StatusGreen, fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    item {
                        GlassCard {
                            Text(
                                text = "TARIFF & FLEET OPERATIONS",
                                style = MaterialTheme.typography.labelLarge.copy(color = ElectricCyan)
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onOpenTariffManager,
                                    border = BorderStroke(1.dp, MaxGold),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("control_manage_tariffs_button")
                                ) {
                                    Icon(Icons.Rounded.CurrencyRupee, contentDescription = null, tint = MaxGold, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("TARIFFS", color = MaxGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                                OutlinedButton(
                                    onClick = { showAddVehicleModal = true },
                                    border = BorderStroke(1.dp, ElectricCyan),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.addVehicleCta, color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                FleetSection.REPORTS -> {
                    item {
                        val completedBookings = bookings.filter { it.resolvedStatus() == BookingStatus.COMPLETED }
                        val completedTripSum = completedBookings.sumOf { it.effectiveFareInr() }
                        val pipelineSum = dispatchBookings.sumOf { it.estimatedFareInr }
                        val localCount = bookings.count { it.resolvedTripType() == TripType.LOCAL }
                        val outstationCount = bookings.count { it.resolvedTripType() == TripType.OUTSTATION }
                        val airportCount = bookings.count { it.resolvedTripType() == TripType.AIRPORT }

                        GlassCard(goldAccent = true) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = MaxGold, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "ACCOUNTS & OPERATIONAL REPORT",
                                    style = MaterialTheme.typography.labelLarge.copy(color = MaxGold)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KpiMiniCard("Fleet YTD", "₹${summary.totalFleetRevenueInr / 1000}K", MaxGold, Modifier.weight(1f))
                                KpiMiniCard("Billed Trips", "₹$completedTripSum", StatusGreen, Modifier.weight(1f))
                                KpiMiniCard("Active Value", "₹$pipelineSum", ElectricCyan, Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = ElectricCyan.copy(alpha = 0.25f))
                            Spacer(Modifier.height(8.dp))
                            DocRow("Local Bookings", "$localCount trips")
                            DocRow("Outstation Bookings", "$outstationCount trips")
                            DocRow("Airport Transfers", "$airportCount trips")
                            DocRow("Service / Compliance Alerts", "${summary.serviceAlerts} vehicles", alert = summary.serviceAlerts > 0)
                            Spacer(Modifier.height(12.dp))
                            GoldGradientButton(
                                text = strings.shareReportCta,
                                icon = Icons.Rounded.Share,
                                testTag = "share_operational_report_button",
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    shareOperationalReport(context, summary, vehicles, bookings, completedTripSum)
                                }
                            )
                        }
                    }

                    // Owner Fleet & Revenue AI Business Insights Card
                    item {
                        GlassCard(
                            goldAccent = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fleet_ai_insights_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaxGold, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = strings.aiBusinessInsightsTitle,
                                            style = MaterialTheme.typography.labelLarge.copy(color = MaxGold)
                                        )
                                        Text(
                                            text = strings.aiBusinessInsightsSubtitle,
                                            style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 11.sp)
                                        )
                                    }
                                }
                                aiInsights?.let { ins ->
                                    StatusBadge(ins.generatedAt, ElectricCyan, StatusCyanBg)
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        aiInsightsLoading = true
                                        aiInsights = MaxTrackAiService.generateFleetInsights(
                                            vehicles = vehicles,
                                            bookings = bookings,
                                            language = strings.language
                                        )
                                        aiInsightsLoading = false
                                    }
                                },
                                enabled = !aiInsightsLoading,
                                border = BorderStroke(1.2.dp, ElectricCyan),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("generate_ai_insights_button")
                            ) {
                                Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = MaxGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (aiInsightsLoading) strings.aiThinkingLabel else strings.aiGenerateInsightsCta,
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }

                            aiInsights?.let { ins ->
                                Spacer(Modifier.height(12.dp))
                                Surface(
                                    color = MidnightNavy.copy(alpha = 0.85f),
                                    border = BorderStroke(0.9.dp, MaxGold.copy(alpha = 0.55f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        StatusBadge(ins.engineLabel, ElectricCyan, StatusCyanBg)
                                        Text(
                                            text = ins.executiveSummary,
                                            style = MaterialTheme.typography.bodySmall.copy(color = TextPureWhite, lineHeight = 18.sp)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                Text("TOP EARNING CABS", style = MaterialTheme.typography.labelSmall.copy(color = MaxGold))
                                ins.topEarners.forEach { earner ->
                                    DocRow("${earner.regNumber} (${earner.driverName})", "₹${earner.revenueInr}")
                                }

                                if (ins.topRoutes.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("MOST BOOKED ROUTES", style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan))
                                    ins.topRoutes.forEach { route ->
                                        DocRow(route.route, "${route.count} trips")
                                    }
                                }

                                if (ins.idlePriorityCabs.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("IDLE ON-DUTY PRIORITY CABS", style = MaterialTheme.typography.labelSmall.copy(color = StatusGreen))
                                    ins.idlePriorityCabs.forEach { cab ->
                                        DocRow("${cab.regNumber} (${cab.location})", "${cab.trips} trips")
                                    }
                                }

                                if (ins.serviceDueAlerts.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("SERVICE / COMPLIANCE ALERTS", style = MaterialTheme.typography.labelSmall.copy(color = StatusAmber))
                                    ins.serviceDueAlerts.forEach { al ->
                                        DocRow(al.regNumber, al.reason, alert = true)
                                    }
                                }

                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    color = StatusGreenBg,
                                    border = BorderStroke(0.8.dp, StatusGreen.copy(alpha = 0.55f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text("RECOMMENDED ACTIONS", style = MaterialTheme.typography.labelSmall.copy(color = StatusGreen))
                                        ins.actionRecommendations.forEach { rec ->
                                            Text(
                                                text = "• $rec",
                                                style = MaterialTheme.typography.bodySmall.copy(color = TextPureWhite, fontSize = 11.5.sp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(bookings, key = { "acct_${it.id.ifBlank { it.bookingRef }}" }) { booking ->
                        GlassCard(
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { invoiceBooking = booking }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${booking.bookingRef} • ${booking.customerName}",
                                        style = MaterialTheme.typography.titleSmall.copy(color = TextPureWhite),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${booking.pickupLocation} → ${booking.dropLocation}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${booking.journeyDate} • ${booking.assignedVehicleReg.ifBlank { "Unassigned" }}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan, fontSize = 10.sp)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "₹${booking.effectiveFareInr()}",
                                        style = MaterialTheme.typography.titleMedium.copy(color = MaxGold, fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = booking.resolvedStatus().displayName,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = when (booking.resolvedStatus()) {
                                                BookingStatus.COMPLETED -> StatusGreen
                                                BookingStatus.CANCELLED -> TextSilverBlue
                                                BookingStatus.ACTIVE -> StatusRed
                                                else -> StatusAmber
                                            }
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Assign Vehicle & Driver Modal (respects FleetExpansionConfig!)
    if (bookingToAssign != null) {
        val booking = bookingToAssign!!
        val availableVehicles = vehicles.filter { v ->
            val tierActive = when (v.resolvedTier()) {
                FleetTier.OWN -> expansionConfig.ownFleetEnabled
                FleetTier.PARTNER -> expansionConfig.partnerFleetEnabled
                FleetTier.INDEPENDENT -> expansionConfig.independentFleetEnabled
            }
            tierActive && v.resolvedAvailability() == VehicleAvailability.AVAILABLE && v.onDuty
        }
        val preferredCategory = booking.resolvedVehicleCategory().fleetCategory
        val sortedCandidates = availableVehicles.sortedByDescending { it.resolvedCategory() == preferredCategory }

        AlertDialog(
            onDismissRequest = { bookingToAssign = null },
            containerColor = MidnightNavy,
            title = {
                Column {
                    Text(strings.assignCabCta, style = MaterialTheme.typography.headlineMedium.copy(color = MaxGold))
                    Text(
                        text = "${booking.bookingRef} • ${booking.resolvedVehicleCategory().displayName} (${booking.pickupLocation})",
                        style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan)
                    )
                }
            },
            text = {
                if (sortedCandidates.isEmpty()) {
                    Text(
                        "No on-duty vehicles are currently available in enabled fleet tiers.",
                        color = StatusAmber
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sortedCandidates.forEach { vehicle ->
                            val isExactMatch = vehicle.resolvedCategory() == preferredCategory
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onAssignBooking(booking, vehicle)
                                        bookingToAssign = null
                                    }
                                    .testTag("assign_candidate_${vehicle.id}"),
                                color = GlassSurfaceElevated,
                                border = BorderStroke(1.dp, if (isExactMatch) MaxGold else ElectricCyan.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = if (isExactMatch) MaxGold else ElectricCyan)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(vehicle.regNumber, style = MaterialTheme.typography.titleSmall.copy(color = MaxGold))
                                        Text("${vehicle.modelName} • ${vehicle.driverName}", style = MaterialTheme.typography.bodySmall.copy(color = TextPureWhite))
                                        Text(
                                            "${vehicle.resolvedTier().displayName} • ${vehicle.currentLocationName}",
                                            style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 10.sp)
                                        )
                                    }
                                    if (isExactMatch) {
                                        StatusBadge("MATCH", StatusGreen, StatusGreenBg)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { bookingToAssign = null }) {
                    Text(strings.closeCta, color = TextSilverBlue)
                }
            }
        )
    }

    // Complete Trip Billing Modal
    if (bookingToComplete != null) {
        val booking = bookingToComplete!!
        var fareInput by remember(booking.id) { mutableStateOf(booking.estimatedFareInr.toString()) }
        AlertDialog(
            onDismissRequest = { bookingToComplete = null },
            containerColor = MidnightNavy,
            title = { Text("COMPLETE TRIP & BILLING", style = MaterialTheme.typography.headlineMedium.copy(color = MaxGold)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${booking.bookingRef} • ${booking.customerName}\n${booking.pickupLocation} → ${booking.dropLocation}",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                    )
                    OutlinedTextField(
                        value = fareInput,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 6) fareInput = it },
                        label = { Text("Final Billed Fare (INR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaxGold,
                            unfocusedBorderColor = ElectricCyan.copy(alpha = 0.5f),
                            focusedTextColor = TextPureWhite,
                            unfocusedTextColor = TextOffWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val finalFare = fareInput.toLongOrNull() ?: booking.estimatedFareInr
                        onCompleteTrip(booking, finalFare)
                        bookingToComplete = null
                    },
                    modifier = Modifier.testTag("confirm_complete_trip_button")
                ) {
                    Text("MARK COMPLETED", color = StatusGreen, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { bookingToComplete = null }) {
                    Text(strings.cancelCta, color = TextSilverBlue)
                }
            }
        )
    }

    // Add New Vehicle Modal (Expandable Fleet beyond 20 TN57)
    if (showAddVehicleModal) {
        AddVehicleDialog(
            onAdd = { reg, model, cat, tier, seats, driver, mobile, license, ins, perm, fc, srv ->
                onAddVehicle(reg, model, cat, tier, seats, driver, mobile, license, ins, perm, fc, srv)
                showAddVehicleModal = false
            },
            onDismiss = { showAddVehicleModal = false }
        )
    }

    // Edit Vehicle & Driver Details Modal
    if (vehicleToEditDetails != null) {
        EditVehicleDetailsDialog(
            vehicle = vehicleToEditDetails!!,
            onSave = { model, cat, tier, seats, driver, mobile, license, avail ->
                onUpdateVehicleDetails(vehicleToEditDetails!!, model, cat, tier, seats, driver, mobile, license, avail)
                vehicleToEditDetails = null
            },
            onDismiss = { vehicleToEditDetails = null }
        )
    }

    // Vehicle Document & Service Compliance Editor
    if (vehicleToEditCompliance != null) {
        val v = vehicleToEditCompliance!!
        var insExp by remember(v.id) { mutableStateOf(v.insuranceExpiry) }
        var permExp by remember(v.id) { mutableStateOf(v.permitExpiry) }
        var fcExp by remember(v.id) { mutableStateOf(v.fitnessExpiry) }
        var nextSrv by remember(v.id) { mutableStateOf(v.nextServiceDue) }
        var alertFlag by remember(v.id) { mutableStateOf(v.serviceAlert) }
        var inMaintenance by remember(v.id) { mutableStateOf(v.resolvedAvailability() == VehicleAvailability.MAINTENANCE) }

        AlertDialog(
            onDismissRequest = { vehicleToEditCompliance = null },
            containerColor = MidnightNavy,
            title = {
                Column {
                    Text("COMPLIANCE & SERVICE", style = MaterialTheme.typography.headlineMedium.copy(color = MaxGold))
                    Text("${v.regNumber} • ${v.modelName}", style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan))
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ComplianceField("Insurance Expiry", insExp) { insExp = it }
                    ComplianceField("Permit Expiry", permExp) { permExp = it }
                    ComplianceField("Fitness Certificate (FC) Expiry", fcExp) { fcExp = it }
                    ComplianceField("Next Service Reminder", nextSrv) { nextSrv = it }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Service / Doc Alert Flag", color = StatusAmber, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = alertFlag, onCheckedChange = { alertFlag = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Under Maintenance Bay", color = StatusRed, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = inMaintenance, onCheckedChange = { inMaintenance = it })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val nextAvail = when {
                        inMaintenance -> VehicleAvailability.MAINTENANCE
                        v.resolvedAvailability() == VehicleAvailability.MAINTENANCE -> VehicleAvailability.AVAILABLE
                        else -> v.resolvedAvailability()
                    }
                    onUpdateVehicleCompliance(
                        v,
                        insExp.ifBlank { v.insuranceExpiry },
                        permExp.ifBlank { v.permitExpiry },
                        fcExp.ifBlank { v.fitnessExpiry },
                        nextSrv.ifBlank { v.nextServiceDue },
                        alertFlag,
                        nextAvail
                    )
                    vehicleToEditCompliance = null
                }) {
                    Text("SAVE RECORD", color = MaxGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { vehicleToEditCompliance = null }) {
                    Text(strings.cancelCta, color = TextSilverBlue)
                }
            }
        )
    }

    if (invoiceBooking != null) {
        PrintableInvoiceDialog(
            booking = invoiceBooking!!,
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
private fun ExpansionToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        color = MidnightNavy.copy(alpha = 0.78f),
        border = BorderStroke(0.9.dp, if (checked) StatusGreen.copy(alpha = 0.65f) else ElectricCyan.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(color = TextPureWhite, fontWeight = FontWeight.Bold))
                Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 10.5.sp))
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MidnightNavy,
                    checkedTrackColor = StatusGreen,
                    uncheckedTrackColor = DeepRoyalBlue
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
private fun AddVehicleDialog(
    onAdd: (
        regNumber: String,
        modelName: String,
        category: FleetCategory,
        fleetTier: FleetTier,
        seatCapacity: Long,
        driverName: String,
        driverMobile: String,
        driverLicense: String,
        insuranceExpiry: String,
        permitExpiry: String,
        fitnessExpiry: String,
        nextServiceDue: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var regNumber by remember { mutableStateOf("TN 57 AX ") }
    var modelName by remember { mutableStateOf("Toyota Innova Crysta") }
    var category by remember { mutableStateOf(FleetCategory.SUV_INNOVA) }
    var tier by remember { mutableStateOf(FleetTier.OWN) }
    var seats by remember { mutableStateOf("7") }
    var driverName by remember { mutableStateOf("") }
    var driverMobile by remember { mutableStateOf("") }
    var driverLicense by remember { mutableStateOf("TN57-202400") }
    var insExp by remember { mutableStateOf("31 Dec 2027") }
    var permExp by remember { mutableStateOf("31 Dec 2027") }
    var fcExp by remember { mutableStateOf("31 Dec 2027") }
    var srvDue by remember { mutableStateOf("15 Jul 2027") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        title = { Text("ADD NEW VEHICLE", style = MaterialTheme.typography.headlineMedium.copy(color = MaxGold)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ComplianceField("Registration No. (e.g., TN 57 AX 1234)", regNumber) { regNumber = it }
                ComplianceField("Vehicle Model", modelName) { modelName = it }
                Text("Category", style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FleetCategory.entries.forEach { cat ->
                        val sel = category == cat
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    category = cat
                                    seats = when (cat) {
                                        FleetCategory.SEDAN -> "4"
                                        FleetCategory.SUV_INNOVA -> "7"
                                        FleetCategory.TEMPO_TRAVELLER -> "14"
                                    }
                                },
                            color = if (sel) MaxGold else DeepRoyalBlue,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                cat.displayName,
                                color = if (sel) MidnightNavy else TextPureWhite,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Text("Fleet Tier", style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FleetTier.entries.forEach { t ->
                        val sel = tier == t
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { tier = t },
                            color = if (sel) ElectricCyan else DeepRoyalBlue,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                t.name,
                                color = if (sel) MidnightNavy else TextPureWhite,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                ComplianceField("Seat Capacity", seats) { if (it.all(Char::isDigit)) seats = it }
                ComplianceField("Driver Name", driverName) { driverName = it }
                ComplianceField("Driver Mobile (10 digits)", driverMobile) { driverMobile = it }
                ComplianceField("Driver License / Badge", driverLicense) { driverLicense = it }
                ComplianceField("Insurance Expiry", insExp) { insExp = it }
                ComplianceField("Permit Expiry", permExp) { permExp = it }
                ComplianceField("FC Expiry", fcExp) { fcExp = it }
                ComplianceField("Next Service Due", srvDue) { srvDue = it }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onAdd(
                        regNumber,
                        modelName,
                        category,
                        tier,
                        seats.toLongOrNull() ?: 4L,
                        driverName,
                        driverMobile,
                        driverLicense,
                        insExp,
                        permExp,
                        fcExp,
                        srvDue
                    )
                },
                modifier = Modifier.testTag("confirm_add_vehicle_button")
            ) {
                Text("ADD TO FLEET", color = MaxGold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = TextSilverBlue) }
        }
    )
}

@Composable
private fun EditVehicleDetailsDialog(
    vehicle: FleetVehicle,
    onSave: (
        modelName: String,
        category: FleetCategory,
        fleetTier: FleetTier,
        seatCapacity: Long,
        driverName: String,
        driverMobile: String,
        driverLicense: String,
        availabilityStatus: VehicleAvailability
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var modelName by remember(vehicle.id) { mutableStateOf(vehicle.modelName) }
    var category by remember(vehicle.id) { mutableStateOf(vehicle.resolvedCategory()) }
    var tier by remember(vehicle.id) { mutableStateOf(vehicle.resolvedTier()) }
    var seats by remember(vehicle.id) { mutableStateOf(vehicle.seatCapacity.toString()) }
    var driverName by remember(vehicle.id) { mutableStateOf(vehicle.driverName) }
    var driverMobile by remember(vehicle.id) { mutableStateOf(vehicle.driverMobile) }
    var driverLicense by remember(vehicle.id) { mutableStateOf(vehicle.driverLicense) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        title = {
            Column {
                Text("EDIT VEHICLE & DRIVER", style = MaterialTheme.typography.headlineMedium.copy(color = MaxGold))
                Text(vehicle.regNumber, style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan))
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ComplianceField("Model Name", modelName) { modelName = it }
                ComplianceField("Seat Capacity", seats) { if (it.all(Char::isDigit)) seats = it }
                ComplianceField("Driver Name", driverName) { driverName = it }
                ComplianceField("Driver Mobile", driverMobile) { driverMobile = it }
                ComplianceField("Driver License", driverLicense) { driverLicense = it }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FleetTier.entries.forEach { t ->
                        val sel = tier == t
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { tier = t },
                            color = if (sel) ElectricCyan else DeepRoyalBlue,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                t.name,
                                color = if (sel) MidnightNavy else TextPureWhite,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        modelName,
                        category,
                        tier,
                        seats.toLongOrNull() ?: vehicle.seatCapacity,
                        driverName,
                        driverMobile,
                        driverLicense,
                        vehicle.resolvedAvailability()
                    )
                },
                modifier = Modifier.testTag("confirm_edit_vehicle_button")
            ) {
                Text("SAVE CHANGES", color = MaxGold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = TextSilverBlue) }
        }
    )
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MidnightNavy.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = accent,
                    fontWeight = FontWeight.ExtraBold
                ),
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = TextSilverBlue,
                    fontSize = 8.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DispatchBookingCard(
    booking: Booking,
    paymentConfig: OwnerPaymentMasterConfig,
    paymentVerifications: Map<String, BookingPaymentVerification>,
    isTamil: Boolean,
    onVerifyAdvance: (Int, String) -> Unit,
    onAssignClick: () -> Unit,
    onStartTripClick: () -> Unit,
    onCompleteTripClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val status = booking.resolvedStatus()
    val (color, bg) = when (status) {
        BookingStatus.PENDING -> StatusAmber to StatusAmberBg
        BookingStatus.ASSIGNED -> ElectricCyan to StatusCyanBg
        else -> StatusRed to StatusRedBg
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

    GlassCard(goldAccent = status == BookingStatus.PENDING) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${booking.bookingRef} • ₹${booking.effectiveFareInr()}",
                    style = MaterialTheme.typography.titleMedium.copy(color = MaxGold, fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "${booking.customerName} (${booking.customerMobile})",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite)
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusBadge(status.displayName, color, bg)
                StatusBadge(
                    label = if (isPaid) "ADVANCE PAID ✔ (₹${payInfo.advanceAmountInr})" else "PAYMENT PENDING (₹${payInfo.advanceAmountInr})",
                    color = if (isPaid) StatusGreen else StatusAmber,
                    backgroundColor = if (isPaid) StatusGreenBg else StatusAmberBg,
                    modifier = Modifier.testTag("dispatch_payment_badge_${booking.bookingRef}")
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = "${booking.pickupLocation} → ${booking.dropLocation}",
            style = MaterialTheme.typography.titleSmall.copy(color = TextPureWhite)
        )
        Text(
            text = "${booking.resolvedTripType().displayName} • ${booking.resolvedVehicleCategory().displayName} • ${booking.journeyDate} ${booking.pickupTime} • ${booking.passengerCount} Pax",
            style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
        )
        Text(
            text = if (isTamil) {
                "பயண முடிவில் மீதி: ₹$balanceDue${if (payInfo.utrRef.isNotBlank()) " • UTR ${payInfo.utrRef}" else ""}"
            } else {
                "Balance Due: ₹$balanceDue${if (payInfo.utrRef.isNotBlank()) " • UTR ${payInfo.utrRef}" else ""}"
            },
            style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan, fontSize = 10.5.sp)
        )

        if (booking.assignedVehicleReg.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Assigned: ${booking.assignedVehicleReg} • ${booking.assignedDriverName}",
                style = MaterialTheme.typography.labelMedium.copy(color = ElectricCyan)
            )
        }

        if (!isPaid) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { onVerifyAdvance(payInfo.advanceAmountInr, payInfo.utrRef) },
                border = BorderStroke(1.dp, StatusGreen),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dispatch_verify_advance_${booking.bookingRef}")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isTamil) "முன்பணம் உறுதி (Verify Advance)" else "Verify Advance (₹${payInfo.advanceAmountInr})",
                    color = StatusGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (status) {
                BookingStatus.PENDING -> {
                    GoldGradientButton(
                        text = strings.assignCabCta,
                        icon = Icons.Rounded.DirectionsCar,
                        onClick = onAssignClick,
                        testTag = "dispatch_assign_${booking.bookingRef}",
                        modifier = Modifier.weight(1f)
                    )
                }
                BookingStatus.ASSIGNED -> {
                    GoldGradientButton(
                        text = strings.startTripCta,
                        icon = Icons.Rounded.PlayArrow,
                        onClick = onStartTripClick,
                        testTag = "dispatch_start_${booking.bookingRef}",
                        modifier = Modifier.weight(1f)
                    )
                }
                BookingStatus.ACTIVE -> {
                    GoldGradientButton(
                        text = strings.completeBillCta,
                        icon = Icons.Rounded.CheckCircle,
                        onClick = onCompleteTripClick,
                        testTag = "dispatch_complete_${booking.bookingRef}",
                        modifier = Modifier.weight(1f)
                    )
                }
                else -> {}
            }

            if (status != BookingStatus.ACTIVE) {
                OutlinedButton(
                    onClick = onCancelClick,
                    border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(54.dp)
                ) {
                    Text(strings.cancelCta, color = StatusRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onWhatsAppClick,
            border = BorderStroke(1.dp, Color(0xFF25D366)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("dispatch_whatsapp_${booking.bookingRef}")
        ) {
            Icon(Icons.Rounded.Chat, contentDescription = strings.whatsappCardCta, tint = Color(0xFF25D366), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.whatsappCardCta, color = Color(0xFF25D366), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun FleetVehicleCard(
    vehicle: FleetVehicle,
    onCallDriver: () -> Unit,
    onToggleDuty: (Boolean) -> Unit,
    onEditDetails: () -> Unit,
    onEditCompliance: () -> Unit
) {
    var expandedDocs by remember { mutableStateOf(false) }
    val avail = vehicle.resolvedAvailability()
    val (availColor, availBg) = when (avail) {
        VehicleAvailability.AVAILABLE -> StatusGreen to StatusGreenBg
        VehicleAvailability.ON_TRIP -> StatusRed to StatusRedBg
        VehicleAvailability.MAINTENANCE -> StatusAmber to StatusAmberBg
        VehicleAvailability.OFFLINE -> TextSilverBlue to MidnightNavy.copy(alpha = 0.7f)
    }

    GlassCard(goldAccent = vehicle.serviceAlert) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = vehicle.regNumber,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaxGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "[${vehicle.resolvedTier().name}]",
                        style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan, fontSize = 9.sp)
                    )
                    if (vehicle.serviceAlert) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = "Service alert",
                            tint = StatusAmber,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = "${vehicle.modelName} • ${vehicle.resolvedCategory().displayName} (${vehicle.seatCapacity}S)",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite)
                )
            }
            StatusBadge(avail.displayName, availColor, availBg)
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Driver: ${vehicle.driverName}",
                    style = MaterialTheme.typography.titleSmall.copy(color = TextPureWhite)
                )
                Text(
                    text = "${vehicle.driverMobile} • ${vehicle.currentLocationName}",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (vehicle.currentTripRef.isNotBlank()) {
                    Text(
                        text = "Active Trip: ${vehicle.currentTripRef}",
                        style = MaterialTheme.typography.labelSmall.copy(color = StatusRed)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onCallDriver,
                    border = BorderStroke(1.dp, StatusGreen.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = "Call driver", tint = StatusGreen, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (vehicle.onDuty) "DUTY ON" else "OFF",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (vehicle.onDuty) StatusGreen else TextSilverBlue,
                            fontSize = 8.sp
                        )
                    )
                    Switch(
                        checked = vehicle.onDuty,
                        onCheckedChange = onToggleDuty,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MidnightNavy,
                            checkedTrackColor = StatusGreen,
                            uncheckedTrackColor = DeepRoyalBlue
                        )
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (expandedDocs) "Hide Documents & Edit ▲" else "Documents, Driver Edit & Service ▼",
                style = MaterialTheme.typography.labelMedium.copy(color = ElectricCyan),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { expandedDocs = !expandedDocs }
                    .padding(vertical = 6.dp)
            )
            Text(
                text = "${vehicle.totalTripsCount} Trips • ₹${vehicle.totalRevenueInr / 1000}K",
                style = MaterialTheme.typography.bodySmall.copy(color = MaxGold)
            )
        }

        if (expandedDocs) {
            HorizontalDivider(color = ElectricCyan.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DocRow("Driver License", vehicle.driverLicense.ifBlank { "—" })
                DocRow("Insurance Expiry", vehicle.insuranceExpiry)
                DocRow("Commercial Permit Expiry", vehicle.permitExpiry)
                DocRow("Fitness Certificate (FC)", vehicle.fitnessExpiry)
                DocRow("Service Reminder", vehicle.nextServiceDue, alert = vehicle.serviceAlert)
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEditDetails,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("EDIT CAB/DRIVER", color = ElectricCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onEditCompliance,
                    border = BorderStroke(1.dp, MaxGold.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Build, contentDescription = null, tint = MaxGold, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("DOCS / SERVICE", color = MaxGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DocRow(label: String, value: String, alert: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall.copy(
                color = if (alert) StatusAmber else TextPureWhite,
                fontWeight = if (alert) FontWeight.Bold else FontWeight.Medium
            )
        )
    }
}

@Composable
private fun ComplianceField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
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

private fun shareOperationalReport(
    context: Context,
    summary: FleetSummaryMetrics,
    vehicles: List<FleetVehicle>,
    bookings: List<Booking>,
    billedTripSum: Long
) {
    val report = buildString {
        appendLine("MAX TRACK CALL TAXI & CAB SERVICE — OPERATIONAL REPORT")
        appendLine("Location: Dindigul, Tamil Nadu")
        appendLine("Fleet Size: ${summary.totalVehicles} vehicles (${summary.availableVehicles} Available, ${summary.vehiclesOnTrip} On Trip, ${summary.driversOnDuty} On Duty)")
        appendLine("Bookings: ${bookings.size} total (${summary.pendingBookings} Pending, ${summary.activeTrips} Active/Assigned, ${summary.completedTrips} Completed)")
        appendLine("Billed Trip Revenue: ₹$billedTripSum | Cumulative Fleet Ledger: ₹${summary.totalFleetRevenueInr}")
        appendLine("Service / Compliance Alerts: ${summary.serviceAlerts} vehicle(s)")
        val alerts = vehicles.filter { it.serviceAlert || it.resolvedAvailability() == VehicleAvailability.MAINTENANCE }
        alerts.forEach { v ->
            appendLine("  - ${v.regNumber} (${v.driverName}): ${v.nextServiceDue}")
        }
        append("Digital Partner: JK LABS TN57 (9600664552)")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "MAX TRACK Dindigul — Operational Report")
        putExtra(Intent.EXTRA_TEXT, report)
    }
    context.startActivity(Intent.createChooser(intent, "Share Operational Report"))
}
