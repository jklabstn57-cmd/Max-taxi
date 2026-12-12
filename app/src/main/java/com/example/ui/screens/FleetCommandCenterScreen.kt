package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Booking
import com.example.data.model.BookingPaymentVerification
import com.example.data.model.CorporateAccountRecord
import com.example.data.model.DocAlertSeverity
import com.example.data.model.ExpenseCategory
import com.example.data.model.FleetCategory
import com.example.data.model.FleetExpansionConfig
import com.example.data.model.FleetExpenseEntry
import com.example.ui.viewmodel.FleetSummaryMetrics
import com.example.data.model.FleetTier
import com.example.data.model.FleetVehicle
import com.example.data.model.OwnerPaymentMasterConfig
import com.example.data.model.OwnerPaymentMasterStore
import com.example.data.model.TariffPlan
import com.example.data.model.TaxiMasterTelemetry
import com.example.data.model.TollgateAnalyzer
import com.example.data.model.TollgateRemoteConfig
import com.example.data.model.TourAndTariffEngine
import com.example.data.model.TourPackageDefinition
import com.example.data.model.UserProfileRecord
import com.example.data.model.VehicleAvailability
import com.example.data.model.VehicleShiftTelemetry
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue

enum class FleetCommandTileId {
    MY_TRIP,
    LIVE_TRACK,
    TOUR,
    FLEET,
    TAXI,
    DRIVER,
    ACCOUNTS,
    DOCUMENTS,
    CUSTOMERS
}

private data class CommandTileSpec(
    val id: FleetCommandTileId,
    val testTag: String,
    val labelEn: String,
    val labelTa: String,
    val sub: String,
    val badge: String?,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun FleetCommandCenterScreen(
    summary: FleetSummaryMetrics,
    vehicles: List<FleetVehicle>,
    bookings: List<Booking>,
    tariffs: List<TariffPlan>,
    profiles: List<UserProfileRecord>,
    expansionConfig: FleetExpansionConfig,
    tollgateConfig: TollgateRemoteConfig = TollgateAnalyzer.getActiveConfig(),
    onSaveTollgateConfig: (TollgateRemoteConfig) -> Unit = { TollgateAnalyzer.updateActiveConfig(it) },
    paymentConfig: OwnerPaymentMasterConfig = OwnerPaymentMasterStore.activeConfigFlow.value,
    paymentVerifications: Map<String, BookingPaymentVerification> = emptyMap(),
    onSavePaymentConfig: (OwnerPaymentMasterConfig) -> Unit = { OwnerPaymentMasterStore.updateInMemoryConfig(it) },
    onVerifyBookingAdvance: (String, Int, String) -> Unit = { _, _, _ -> },
    tourPackages: List<TourPackageDefinition>,
    expenses: List<FleetExpenseEntry>,
    corporateAccounts: List<CorporateAccountRecord>,
    taxiTelemetry: Map<String, TaxiMasterTelemetry>,
    vehicleTelemetryMap: Map<String, VehicleShiftTelemetry> = emptyMap(),
    onStartDriverShift: (FleetVehicle, Int) -> Unit = { _, _ -> },
    onEndDriverShift: (String) -> Unit = {},
    onRecordGpsFix: (String, com.example.data.model.GpsFixSample) -> Unit = { _, _ -> },
    onPushDriverGps: (FleetVehicle, Double, Double, Long, Long) -> Unit = { _, _, _, _, _ -> },
    onUpdateManualClosingOdometer: (String, Int) -> Unit = { _, _ -> },
    onVerifyShiftAudit: (String) -> Unit = {},
    onFlagShiftDiscrepancy: (String, String?) -> Unit = { _, _ -> },
    onResetDailyShift: (FleetVehicle) -> Unit = {},
    selectedDriverVehicleId: String,
    onSelectDriverVehicle: (String) -> Unit,
    onAssignBooking: (Booking, FleetVehicle) -> Unit,
    onStartTrip: (Booking) -> Unit,
    onAdvanceTripProgress: (Booking, Long, Long) -> Unit,
    onCompleteTrip: (Booking, Long) -> Unit,
    onCancelBooking: (Booking) -> Unit,
    onToggleVehicleDuty: (FleetVehicle, Boolean) -> Unit,
    onAddVehicle: (String, String, FleetCategory, FleetTier, Long, String, String, String, String, String, String, String) -> Unit,
    onUpdateVehicleDetails: (FleetVehicle, String, FleetCategory, FleetTier, Long, String, String, String, VehicleAvailability) -> Unit,
    onUpdateVehicleCompliance: (FleetVehicle, String, String, String, String, Boolean, VehicleAvailability) -> Unit,
    onUpdateFleetExpansion: (Boolean, Boolean, Boolean) -> Unit,
    onUpdateTariff: (TariffPlan, Long, Long, Long, Long, Long, Long, Long, Long?) -> Unit,
    onUpdateTourPackage: (String, TourPackageDefinition) -> Unit,
    onAddExpense: (String, ExpenseCategory, String, Long) -> Unit,
    onLogSparePart: (String, Int, Double, String, Long) -> Unit,
    onAddCorporateAccount: (String, String, String, String, Long) -> Unit,
    onRecordCorporatePayment: (String, Long) -> Unit,
    onOpenTariffManager: () -> Unit,
    onBookNewClick: () -> Unit,
    onRebookRoute: (String, String, Int) -> Unit
) {
    val strings = LocalAppStrings.current
    val isTa = strings.language == AppLanguage.TA
    var activeTile by remember { mutableStateOf<FleetCommandTileId?>(null) }
    var tile1ShowRoles by remember { mutableStateOf(false) }

    BackHandler(enabled = activeTile != null) {
        activeTile = null
    }

    val urgentDocs = remember(vehicles) {
        TourAndTariffEngine.buildDocumentExpiryAlerts(vehicles).count { it.severity != DocAlertSeverity.OK }
    }

    val tiles = remember(summary, vehicles.size, urgentDocs, corporateAccounts.size) {
        listOf(
            CommandTileSpec(FleetCommandTileId.MY_TRIP, "fleet_tile_mytrip", "My Trip", "என் பயணம்", "Dispatch Queue", if (summary.pendingBookings > 0) "${summary.pendingBookings} New" else null, Icons.Rounded.ReceiptLong, MaxGold),
            CommandTileSpec(FleetCommandTileId.LIVE_TRACK, "fleet_tile_livetrack", "Live Track", "நேரடி GPS", "20 Cabs Radar", "${summary.vehiclesOnTrip} Live", Icons.Rounded.MyLocation, ElectricCyan),
            CommandTileSpec(FleetCommandTileId.TOUR, "fleet_tile_tour", "Tour", "சுற்றுலா", "5 Live Tours", null, Icons.Rounded.Explore, MaxGold),
            CommandTileSpec(FleetCommandTileId.FLEET, "fleet_tile_fleet", "Fleet", "ஸ்லாட் & கட்டணம்", "20 Slots & Tariff", "SYNC", Icons.Rounded.GridView, MaxGold),
            CommandTileSpec(FleetCommandTileId.TAXI, "fleet_tile_taxi", "Taxi", "டாக்ஸி", "TN57 A–Z Master", "${vehicles.size}", Icons.Rounded.DirectionsCar, ElectricCyan),
            CommandTileSpec(FleetCommandTileId.DRIVER, "fleet_tile_driver", "Driver", "ஓட்டுநர்", "Duty & Batta", "${summary.driversOnDuty} On", Icons.Rounded.Badge, StatusGreen),
            CommandTileSpec(FleetCommandTileId.ACCOUNTS, "fleet_tile_accounts", "Accounts", "கணக்குகள்", "Profit & Spares", null, Icons.Rounded.AccountBalanceWallet, MaxGold),
            CommandTileSpec(FleetCommandTileId.DOCUMENTS, "fleet_tile_documents", "Documents", "ஆவணங்கள்", "30-Day Alerts", if (urgentDocs > 0) "$urgentDocs!" else "OK", Icons.Rounded.Description, if (urgentDocs > 0) StatusAmber else StatusGreen),
            CommandTileSpec(FleetCommandTileId.CUSTOMERS, "fleet_tile_customers", "Customers", "வாடிக்கையாளர்", "Corporate Credit", "${corporateAccounts.size}", Icons.Rounded.Groups, ElectricCyan)
        )
    }

    if (activeTile != null) {
        val meta = tiles.first { it.id == activeTile }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("fleet_command_subscreen")
        ) {
            // Sticky Sub-Module Header Bar with Back to 9-Tile Grid
            Surface(
                color = MidnightNavy.copy(alpha = 0.92f),
                border = BorderStroke(0.9.dp, MaxGold.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { activeTile = null },
                        border = BorderStroke(1.dp, MaxGold),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("fleet_command_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MaxGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isTa) "9-டைல் முகப்பு" else "9-Tile Grid", color = MaxGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (isTa) meta.labelTa else meta.labelEn,
                            style = MaterialTheme.typography.titleSmall.copy(color = MaxGold, fontWeight = FontWeight.ExtraBold)
                        )
                        Text(meta.sub, style = MaterialTheme.typography.labelSmall.copy(color = TextSilverBlue))
                    }
                }
            }

            when (activeTile!!) {
                FleetCommandTileId.MY_TRIP -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { tile1ShowRoles = false },
                                border = BorderStroke(1.dp, if (!tile1ShowRoles) MaxGold else ElectricCyan.copy(alpha = 0.4f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Dispatch Queue", color = if (!tile1ShowRoles) MaxGold else TextPureWhite, fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = { tile1ShowRoles = true },
                                border = BorderStroke(1.dp, if (tile1ShowRoles) MaxGold else ElectricCyan.copy(alpha = 0.4f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Role Trip Logs", color = if (tile1ShowRoles) MaxGold else TextPureWhite, fontSize = 11.sp)
                            }
                        }
                        if (!tile1ShowRoles) {
                            FleetDashboardScreen(
                                summary = summary,
                                vehicles = vehicles,
                                bookings = bookings,
                                expansionConfig = expansionConfig,
                                paymentConfig = paymentConfig,
                                paymentVerifications = paymentVerifications,
                                onVerifyBookingAdvance = onVerifyBookingAdvance,
                                onAssignBooking = onAssignBooking,
                                onStartTrip = onStartTrip,
                                onCompleteTrip = onCompleteTrip,
                                onCancelBooking = onCancelBooking,
                                onToggleVehicleDuty = onToggleVehicleDuty,
                                onAddVehicle = onAddVehicle,
                                onUpdateVehicleDetails = onUpdateVehicleDetails,
                                onUpdateVehicleCompliance = onUpdateVehicleCompliance,
                                onUpdateFleetExpansion = onUpdateFleetExpansion,
                                onOpenTariffManager = onOpenTariffManager
                            )
                        } else {
                            MyTripsScreen(
                                bookings = bookings,
                                vehicles = vehicles,
                                tariffs = tariffs,
                                profiles = profiles,
                                paymentConfig = paymentConfig,
                                paymentVerifications = paymentVerifications,
                                onVerifyBookingAdvance = onVerifyBookingAdvance,
                                selectedDriverVehicleId = selectedDriverVehicleId,
                                onSelectDriverVehicle = onSelectDriverVehicle,
                                onCancelBooking = onCancelBooking,
                                onTrackTrip = { activeTile = FleetCommandTileId.LIVE_TRACK },
                                onStartTrip = onStartTrip,
                                onCompleteTrip = onCompleteTrip,
                                onBookNewClick = onBookNewClick,
                                onRebookRoute = onRebookRoute
                            )
                        }
                    }
                }

                FleetCommandTileId.LIVE_TRACK -> LiveTrackScreen(
                    vehicles = vehicles,
                    bookings = bookings,
                    tariffs = tariffs,
                    tollgateConfig = tollgateConfig,
                    paymentConfig = paymentConfig,
                    paymentVerifications = paymentVerifications,
                    onVerifyBookingAdvance = onVerifyBookingAdvance,
                    telemetryMap = vehicleTelemetryMap,
                    showFleetRadarList = true,
                    selectedDriverVehicleId = selectedDriverVehicleId,
                    focusedBookingId = null,
                    onSelectDriverVehicle = onSelectDriverVehicle,
                    onToggleVehicleDuty = onToggleVehicleDuty,
                    onStartTrip = onStartTrip,
                    onAdvanceTripProgress = onAdvanceTripProgress,
                    onCompleteTrip = onCompleteTrip,
                    onStartDriverShift = onStartDriverShift,
                    onEndDriverShift = onEndDriverShift,
                    onRecordGpsFix = onRecordGpsFix,
                    onPushDriverGps = onPushDriverGps
                )

                else -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        when (activeTile!!) {
                            FleetCommandTileId.TOUR -> TourManagerTilePanelAndroid(
                                tourPackages = tourPackages,
                                tariffs = tariffs,
                                onUpdateTourPackage = onUpdateTourPackage
                            )
                            FleetCommandTileId.FLEET -> FleetSlotsAndTariffPanelAndroid(
                                vehicles = vehicles,
                                tariffs = tariffs,
                                expansionConfig = expansionConfig,
                                tollgateConfig = tollgateConfig,
                                onSaveTollgateConfig = onSaveTollgateConfig,
                                paymentConfig = paymentConfig,
                                onSavePaymentConfig = onSavePaymentConfig,
                                onUpdateTariff = onUpdateTariff,
                                onToggleVehicleDuty = onToggleVehicleDuty,
                                onUpdateFleetExpansion = onUpdateFleetExpansion
                            )
                            FleetCommandTileId.TAXI -> TaxiMasterTilePanelAndroid(
                                vehicles = vehicles,
                                taxiTelemetry = taxiTelemetry,
                                vehicleTelemetryMap = vehicleTelemetryMap,
                                onLogSparePart = onLogSparePart,
                                onAddVehicle = onAddVehicle,
                                onUpdateManualClosingOdometer = onUpdateManualClosingOdometer,
                                onVerifyShiftAudit = onVerifyShiftAudit,
                                onFlagShiftDiscrepancy = onFlagShiftDiscrepancy,
                                onResetDailyShift = onResetDailyShift
                            )
                            FleetCommandTileId.DRIVER -> DriverManagerTilePanelAndroid(
                                vehicles = vehicles,
                                bookings = bookings,
                                tariffs = tariffs,
                                onToggleVehicleDuty = onToggleVehicleDuty
                            )
                            FleetCommandTileId.ACCOUNTS -> AccountsLedgerTilePanelAndroid(
                                summary = summary,
                                vehicles = vehicles,
                                bookings = bookings,
                                tariffs = tariffs,
                                expenses = expenses,
                                onAddExpense = onAddExpense
                            )
                            FleetCommandTileId.DOCUMENTS -> DocumentsAlertsTilePanelAndroid(
                                vehicles = vehicles,
                                onUpdateVehicleCompliance = onUpdateVehicleCompliance
                            )
                            FleetCommandTileId.CUSTOMERS -> CustomersDirectoryTilePanelAndroid(
                                bookings = bookings,
                                corporateAccounts = corporateAccounts,
                                onAddCorporateAccount = onAddCorporateAccount,
                                onRecordCorporatePayment = onRecordCorporatePayment
                            )
                            else -> Unit
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
        return
    }

    // 9-Tile 3x3 Gold-Bordered Dark Glassmorphic Owner Command Center Home
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("fleet_command_center_screen"),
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
            GlassCard(goldAccent = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isTa) "உரிமையாளர் & மேலாளர் கட்டுப்பாட்டு மையம்" else "OWNER & MANAGER COMMAND CENTER",
                            style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                        )
                        Text(
                            text = if (isTa) "MAX TRACK 9-டைல் மையம்" else "MAX TRACK Fleet Remote",
                            style = MaterialTheme.typography.headlineMedium.copy(color = TextPureWhite)
                        )
                    }
                    StatusBadge("9 TILES", MaxGold, MaxGold.copy(alpha = 0.16f))
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CommandKpiChip("Total", "${summary.totalVehicles}", ElectricCyan, Modifier.weight(1f))
                    CommandKpiChip("Avail", "${summary.availableVehicles}", StatusGreen, Modifier.weight(1f))
                    CommandKpiChip("On Trip", "${summary.vehiclesOnTrip}", StatusRed, Modifier.weight(1f))
                }
            }

            // 3x3 Grid
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.testTag("fleet_command_grid_9")
            ) {
                tiles.chunked(3).forEach { rowTiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowTiles.forEach { tile ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.95f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { activeTile = tile.id }
                                    .testTag(tile.testTag),
                                shape = RoundedCornerShape(16.dp),
                                color = GlassSurface,
                                border = BorderStroke(
                                    1.dp,
                                    Brush.linearGradient(
                                        listOf(MaxGold.copy(alpha = 0.8f), ElectricCyan.copy(alpha = 0.45f))
                                    )
                                )
                            ) {
                                Box(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                                    if (tile.badge != null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .clip(RoundedCornerShape(50))
                                                .background(MaxGold.copy(alpha = 0.18f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = tile.badge,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = MaxGold,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            )
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.align(Alignment.Center),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MidnightNavy.copy(alpha = 0.78f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = tile.icon,
                                                contentDescription = tile.labelEn,
                                                tint = tile.tint,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = if (isTa) tile.labelTa else tile.labelEn,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = TextPureWhite,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.5.sp
                                            ),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = tile.sub,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                color = TextSilverBlue,
                                                fontSize = 9.sp
                                            ),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CommandKpiChip(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MidnightNavy.copy(alpha = 0.76f),
        border = BorderStroke(0.7.dp, accent.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(color = accent, fontWeight = FontWeight.ExtraBold))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(color = TextSilverBlue, fontSize = 9.5.sp))
        }
    }
}
