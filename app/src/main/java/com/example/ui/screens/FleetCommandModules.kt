package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.data.model.BookingStatus
import com.example.data.model.CorporateAccountRecord
import com.example.data.model.DocAlertSeverity
import com.example.data.model.ExpenseCategory
import com.example.data.model.FleetCategory
import com.example.data.model.FleetExpansionConfig
import com.example.data.model.FleetExpenseEntry
import com.example.ui.viewmodel.FleetSummaryMetrics
import com.example.data.model.FleetTier
import com.example.data.model.FleetVehicle
import com.example.data.model.GpsTelemetryEngine
import com.example.data.model.OwnerPaymentMasterConfig
import com.example.data.model.OwnerPaymentMasterEngine
import com.example.data.model.OwnerPaymentMasterStore
import com.example.data.model.TariffPlan
import com.example.data.model.TaxiMasterTelemetry
import com.example.data.model.TollCorridorConfig
import com.example.data.model.TollgateAnalyzer
import com.example.data.model.TollgateRemoteConfig
import com.example.data.model.TourAndTariffEngine
import com.example.ui.components.MerchantQrCardAndroid
import com.example.data.model.TourPackageDefinition
import com.example.data.model.VehicleAvailability
import com.example.data.model.VehicleSeatCategory
import com.example.data.model.VehicleShiftTelemetry
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.TaxiOdometerAuditSectionAndroid
import com.example.ui.components.dialPhoneNumber
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DeepRoyalBlue
import com.example.ui.theme.ElectricCyan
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
import kotlinx.coroutines.launch

@Composable
private fun CommandField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    testTag: String = ""
) {
    OutlinedTextField(
        value = value,
        onValueChange = { next ->
            onValueChange(if (numeric) next.filter { it.isDigit() || it == '.' } else next)
        },
        label = { Text(label, fontSize = 11.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaxGold,
            unfocusedBorderColor = ElectricCyan.copy(alpha = 0.45f),
            focusedTextColor = TextPureWhite,
            unfocusedTextColor = TextPureWhite,
            focusedLabelColor = MaxGold,
            unfocusedLabelColor = TextSilverBlue,
            focusedContainerColor = MidnightNavy.copy(alpha = 0.72f),
            unfocusedContainerColor = MidnightNavy.copy(alpha = 0.72f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
    )
}

/* ============================================================================
 * TILE 3: TOUR PACKAGES MANAGER (ANDROID)
 * ========================================================================== */
@Composable
fun TourManagerTilePanelAndroid(
    tourPackages: List<TourPackageDefinition>,
    tariffs: List<TariffPlan>,
    onUpdateTourPackage: (String, TourPackageDefinition) -> Unit
) {
    val isTa = LocalAppStrings.current.language == AppLanguage.TA
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.testTag("tile_panel_tour")
    ) {
        GlassCard(goldAccent = true) {
            Text(
                text = if (isTa) "சுற்றுலா தொகுப்பு கட்டுப்பாடு" else "TOUR PACKAGES MANAGER (AUTO-PRICED)",
                style = MaterialTheme.typography.labelSmall.copy(color = MaxGold)
            )
            Text(
                text = "Toggle active tours or adjust KM & days. Rates recalculate automatically from Owner Tariff.",
                style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
            )
        }

        tourPackages.forEach { pkg ->
            val sedan = TourAndTariffEngine.computeDynamicTourPackage(pkg, VehicleSeatCategory.SEATER_4, tariffs)
            val suv = TourAndTariffEngine.computeDynamicTourPackage(pkg, VehicleSeatCategory.SEATER_7, tariffs)
            val tempo = TourAndTariffEngine.computeDynamicTourPackage(pkg, VehicleSeatCategory.SEATER_12_PLUS, tariffs)

            GlassCard(modifier = Modifier.testTag("tour_mgr_card_${pkg.id}")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isTa) pkg.titleTa else pkg.titleEn,
                            style = MaterialTheme.typography.titleSmall.copy(color = MaxGold, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${pkg.destination} • ${pkg.roundTripKm} km • ${pkg.days}D",
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                        )
                    }
                    Switch(
                        checked = pkg.enabled,
                        onCheckedChange = { enabled -> onUpdateTourPackage(pkg.id, pkg.copy(enabled = enabled)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = MidnightNavy, checkedTrackColor = StatusGreen)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniStatTile("4S Sedan", "₹${sedan.totalPackageFareInr}", MaxGold, Modifier.weight(1f))
                    MiniStatTile("7S Innova", "₹${suv.totalPackageFareInr}", ElectricCyan, Modifier.weight(1f))
                    MiniStatTile("12S+ Tempo", "₹${tempo.totalPackageFareInr}", StatusGreen, Modifier.weight(1f))
                }
            }
        }
    }
}

/* ============================================================================
 * TILE 4: FLEET 20-CAR SLOTS (SLOT 01..20) & DYNAMIC OWNER TARIFF MASTER
 * ========================================================================== */
@Composable
fun FleetSlotsAndTariffPanelAndroid(
    vehicles: List<FleetVehicle>,
    tariffs: List<TariffPlan>,
    expansionConfig: FleetExpansionConfig,
    tollgateConfig: TollgateRemoteConfig = TollgateAnalyzer.getActiveConfig(),
    onSaveTollgateConfig: (TollgateRemoteConfig) -> Unit = { TollgateAnalyzer.updateActiveConfig(it) },
    paymentConfig: OwnerPaymentMasterConfig = OwnerPaymentMasterStore.activeConfigFlow.value,
    onSavePaymentConfig: (OwnerPaymentMasterConfig) -> Unit = { OwnerPaymentMasterStore.updateInMemoryConfig(it) },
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
    onToggleVehicleDuty: (FleetVehicle, Boolean) -> Unit,
    onUpdateFleetExpansion: (Boolean, Boolean, Boolean) -> Unit
) {
    val context = LocalContext.current
    val isTa = LocalAppStrings.current.language == AppLanguage.TA
    var selectedCat by remember { mutableStateOf(VehicleSeatCategory.SEATER_4) }
    val activeTariff = remember(tariffs, selectedCat) {
        tariffs.firstOrNull { it.resolvedCategory() == selectedCat } ?: tariffs.firstOrNull()
    }

    var baseFare by remember { mutableStateOf("250") }
    var baseKm by remember { mutableStateOf("5") }
    var perKm by remember { mutableStateOf("16") }
    var outstationKm by remember { mutableStateOf("14") }
    var batta by remember { mutableStateOf("400") }
    var hillCharge by remember { mutableStateOf("350") }
    var waitingHr by remember { mutableStateOf("120") }
    var airportFlat by remember { mutableStateOf("1650") }
    var syncNotice by remember { mutableStateOf<String?>(null) }

    // Owner Admin Tollgate & Buffer Remote Control state
    var tollAutoInclude by remember(tollgateConfig) { mutableStateOf(tollgateConfig.autoIncludeToll) }
    var tollBufferText by remember(tollgateConfig) { mutableStateOf(tollgateConfig.tollBufferPercent.toString()) }
    var draftCorridors by remember(tollgateConfig) { mutableStateOf(tollgateConfig.corridors) }
    var tollSyncNotice by remember { mutableStateOf<String?>(null) }

    // Owner Advance Payment & Company Merchant QR Setup state
    var advPercentText by remember(paymentConfig) { mutableStateOf(paymentConfig.advancePercent.toString()) }
    var requireAdvanceBeforeRide by remember(paymentConfig) {
        mutableStateOf(paymentConfig.requireAdvanceBeforeRide)
    }
    var upiIdText by remember(paymentConfig) { mutableStateOf(paymentConfig.upiId) }
    var merchantNameText by remember(paymentConfig) { mutableStateOf(paymentConfig.merchantName) }
    var draftQrPath by remember(paymentConfig) { mutableStateOf(paymentConfig.qrImagePath) }
    var paymentSyncNotice by remember { mutableStateOf<String?>(null) }

    val qrPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = OwnerPaymentMasterStore.savePickedQrImage(context, uri)
            if (savedPath != null) {
                draftQrPath = savedPath
                paymentSyncNotice = null
            }
        }
    }

    LaunchedEffect(activeTariff) {
        if (activeTariff != null) {
            baseFare = activeTariff.baseFareInr.toString()
            baseKm = activeTariff.baseKmIncluded.toString()
            perKm = activeTariff.perKmRateInr.toString()
            outstationKm = activeTariff.outstationPerKmInr.toString()
            batta = activeTariff.driverBattaInr.toString()
            hillCharge = TourAndTariffEngine.extractHillChargeInr(activeTariff).toString()
            waitingHr = activeTariff.waitingChargePerHourInr.toString()
            airportFlat = activeTariff.airportFlatFareInr.toString()
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("tile_panel_fleet")
    ) {
        // Dynamic Owner Tariff Master Form
        GlassCard(goldAccent = true, modifier = Modifier.testTag("dynamic_tariff_master_card")) {
            Text(
                text = if (isTa) "உரிமையாளர் நேரடி கட்டண கட்டுப்பாடு" else "DYNAMIC OWNER TARIFF MASTER",
                style = MaterialTheme.typography.labelSmall.copy(color = MaxGold)
            )
            Text(
                text = "Save & Sync propagates immediately to Booking Wizard, Tour Packages, AI Fare Advisor & Invoices.",
                style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
            )
            Spacer(Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VehicleSeatCategory.entries.forEach { cat ->
                    val sel = selectedCat == cat
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectedCat = cat
                                syncNotice = null
                            }
                            .testTag("tariff_master_cat_${cat.name.lowercase()}"),
                        color = if (sel) MaxGold else MidnightNavy.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, if (sel) MaxGold else ElectricCyan.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = cat.displayName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (sel) MidnightNavy else TextPureWhite,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        }
                    }
                }
            }

            if (syncNotice != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = StatusGreenBg,
                    border = BorderStroke(0.9.dp, StatusGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("tariff_master_sync_banner")
                ) {
                    Text(
                        text = syncNotice!!,
                        style = MaterialTheme.typography.bodySmall.copy(color = TextPureWhite),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CommandField("Base Fare (₹)", baseFare, { baseFare = it }, Modifier.weight(1f), numeric = true, testTag = "tariff_master_base_fare")
                CommandField("Local ₹/km", perKm, { perKm = it }, Modifier.weight(1f), numeric = true, testTag = "tariff_master_per_km")
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CommandField("Outstation ₹/km", outstationKm, { outstationKm = it }, Modifier.weight(1f), numeric = true, testTag = "tariff_master_outstation_km")
                CommandField("Driver Batta (₹)", batta, { batta = it }, Modifier.weight(1f), numeric = true, testTag = "tariff_master_batta")
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CommandField("Hill Charge (₹)", hillCharge, { hillCharge = it }, Modifier.weight(1f), numeric = true, testTag = "tariff_master_hill")
                CommandField("Airport Flat (₹)", airportFlat, { airportFlat = it }, Modifier.weight(1f), numeric = true, testTag = "tariff_master_airport")
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CommandField("Base KM", baseKm, { baseKm = it }, Modifier.weight(1f), numeric = true)
                CommandField("Waiting ₹/hr", waitingHr, { waitingHr = it }, Modifier.weight(1f), numeric = true)
            }

            Spacer(Modifier.height(12.dp))
            GoldGradientButton(
                text = if (isTa) "சேமி & புதுப்பி (SAVE & SYNC)" else "SAVE & SYNC ALL RATES",
                icon = Icons.Rounded.Save,
                testTag = "tariff_master_save_sync_btn",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val t = activeTariff ?: return@GoldGradientButton
                    onUpdateTariff(
                        t,
                        baseFare.toLongOrNull() ?: t.baseFareInr,
                        baseKm.toLongOrNull() ?: t.baseKmIncluded,
                        perKm.toLongOrNull() ?: t.perKmRateInr,
                        outstationKm.toLongOrNull() ?: t.outstationPerKmInr,
                        batta.toLongOrNull() ?: t.driverBattaInr,
                        waitingHr.toLongOrNull() ?: t.waitingChargePerHourInr,
                        airportFlat.toLongOrNull() ?: t.airportFlatFareInr,
                        hillCharge.toLongOrNull() ?: TourAndTariffEngine.extractHillChargeInr(t)
                    )
                    syncNotice = "Synced ${t.title} across Booking, Tour Packages, AI Advisor & Invoices!"
                }
            )
        }

        // Dedicated Owner Admin Remote Control: டோல்கேட் ரிமோட் கண்ட்ரோல் (Tollgate & Buffer Remote Control)
        GlassCard(goldAccent = true, modifier = Modifier.testTag("tollgate_remote_control_card")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isTa) {
                            "டோல்கேட் ரிமோட் கண்ட்ரோல் (Tollgate & Buffer Remote Control)"
                        } else {
                            "TOLLGATE & BUFFER REMOTE CONTROL"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(color = MaxGold, fontWeight = FontWeight.ExtraBold)
                    )
                    Text(
                        text = if (isTa) {
                            "உரிமையாளர் +${tollBufferText.toIntOrNull() ?: 10}% டோல்கேட் பஃபர் • சேமி & புதுப்பி அழுத்தினால் என் பயணம், சுற்றுலா, AI & பில் அனைத்திலும் உடனே மாறும்."
                        } else {
                            "Configure owner toll buffer margin (+${tollBufferText.toIntOrNull() ?: 10}%) & NHAI corridor rates. Save & Sync updates My Trip, Tour, AI & Invoices."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 11.sp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                StatusBadge(
                    label = if (tollAutoInclude) "+${tollBufferText.toIntOrNull() ?: 10}%" else "OFF",
                    color = if (tollAutoInclude) StatusGreen else StatusAmber,
                    backgroundColor = if (tollAutoInclude) StatusGreenBg else StatusAmberBg
                )
            }

            Spacer(Modifier.height(10.dp))

            // Auto-Include Toll Toggle + Toll Buffer Margin (%) Input
            Surface(
                color = MidnightNavy.copy(alpha = 0.78f),
                border = BorderStroke(0.9.dp, if (tollAutoInclude) StatusGreen.copy(alpha = 0.6f) else ElectricCyan.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isTa) "தானியங்கி டோல்கேட் சேர்ப்பு (Auto-Include Toll)" else "Auto-Include Toll Per Trip",
                            style = MaterialTheme.typography.labelMedium.copy(color = TextPureWhite, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (isTa) {
                                if (tollAutoInclude) "இயக்கத்தில் உள்ளது (FASTag + பஃபர் சேர்க்கப்படும்)" else "நிறுத்தப்பட்டுள்ளது (டோல் தனியாக)"
                            } else {
                                if (tollAutoInclude) "Active — FASTag + Owner Buffer included in fares" else "Disabled — tolls excluded from trip estimates"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 10.sp)
                        )
                    }
                    Switch(
                        checked = tollAutoInclude,
                        onCheckedChange = {
                            tollAutoInclude = it
                            tollSyncNotice = null
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MidnightNavy,
                            checkedTrackColor = StatusGreen
                        ),
                        modifier = Modifier.testTag("tollgate_auto_include_toggle")
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            CommandField(
                label = if (isTa) "டோல்கேட் பஃபர் மார்ஜின் (%) — Toll Buffer Margin (%)" else "Toll Buffer Margin (%)",
                value = tollBufferText,
                onValueChange = {
                    tollBufferText = it.filter { ch -> ch.isDigit() }.take(2)
                    tollSyncNotice = null
                },
                numeric = true,
                testTag = "tollgate_buffer_percent_input"
            )

            if (tollSyncNotice != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = StatusGreenBg,
                    border = BorderStroke(0.9.dp, StatusGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tollgate_sync_banner")
                ) {
                    Text(
                        text = tollSyncNotice!!,
                        style = MaterialTheme.typography.bodySmall.copy(color = TextPureWhite),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = if (isTa) "நெடுஞ்சாலை டோல்கேட் கட்டண அட்டவணை (ஒரு வழி FASTag ₹)" else "CORRIDOR TOLLGATE RATE TABLE (ONE-WAY FASTAG ₹)",
                style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan, fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(6.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("toll_corridor_rate_table")
            ) {
                draftCorridors.filter { !it.isGhatNoNhToll }.forEach { corridor ->
                    fun updateCorridor(transform: (TollCorridorConfig) -> TollCorridorConfig) {
                        draftCorridors = draftCorridors.map { if (it.id == corridor.id) transform(it) else it }
                        tollSyncNotice = null
                    }
                    Surface(
                        color = MidnightNavy.copy(alpha = 0.72f),
                        border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toll_corridor_row_${corridor.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isTa) "${corridor.corridorNameTa} (${corridor.highwayCode})" else "${corridor.corridorNameEn} (${corridor.highwayCode})",
                                    style = MaterialTheme.typography.labelMedium.copy(color = MaxGold, fontWeight = FontWeight.ExtraBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${corridor.oneWayPlazaCount} Plazas",
                                    color = ElectricCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CommandField(
                                    label = if (isTa) "சாவடி" else "Plazas",
                                    value = corridor.oneWayPlazaCount.toString(),
                                    onValueChange = { txt ->
                                        val v = txt.toIntOrNull()?.coerceIn(0, 20) ?: 0
                                        updateCorridor { it.copy(oneWayPlazaCount = v) }
                                    },
                                    modifier = Modifier.weight(0.8f),
                                    numeric = true,
                                    testTag = "toll_plaza_input_${corridor.id}"
                                )
                                CommandField(
                                    label = "4S ₹",
                                    value = corridor.sedanOneWayInr.toString(),
                                    onValueChange = { txt ->
                                        val v = txt.toIntOrNull()?.coerceIn(0, 5000) ?: 0
                                        updateCorridor {
                                            it.copy(
                                                sedanOneWayInr = v,
                                                sedanRoundTripInr = kotlin.math.round(v * 1.55).toInt()
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1.1f),
                                    numeric = true,
                                    testTag = "toll_sedan_ow_input_${corridor.id}"
                                )
                                CommandField(
                                    label = "7S ₹",
                                    value = corridor.suvOneWayInr.toString(),
                                    onValueChange = { txt ->
                                        val v = txt.toIntOrNull()?.coerceIn(0, 5000) ?: 0
                                        updateCorridor {
                                            it.copy(
                                                suvOneWayInr = v,
                                                suvRoundTripInr = kotlin.math.round(v * 1.55).toInt()
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1.1f),
                                    numeric = true,
                                    testTag = "toll_suv_ow_input_${corridor.id}"
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            GoldGradientButton(
                text = if (isTa) "டோல்கேட் விதிகளை சேமி & புதுப்பி (SAVE & SYNC)" else "SAVE & SYNC TOLLGATE RULES",
                icon = Icons.Rounded.Save,
                testTag = "tollgate_save_sync_btn",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val safeBuffer = (tollBufferText.toIntOrNull() ?: 10).coerceIn(0, 50)
                    tollBufferText = safeBuffer.toString()
                    val next = TollgateRemoteConfig(
                        autoIncludeToll = tollAutoInclude,
                        tollBufferPercent = safeBuffer,
                        corridors = draftCorridors,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    onSaveTollgateConfig(next)
                    tollSyncNotice = if (isTa) {
                        "டோல்கேட் விதிகள் (+$safeBuffer% பஃபர்) என் பயணம், சுற்றுலா, AI & பில் அனைத்திலும் உடனே புதுப்பிக்கப்பட்டது!"
                    } else {
                        "Tollgate rules (+$safeBuffer% buffer) synced live across My Trip, Tour, AI Consultant & Invoices!"
                    }
                }
            )
        }

        // Owner Advance Payment Rule & Company Merchant QR Code Setup
        val draftPctSafe = (advPercentText.toIntOrNull() ?: 25).coerceIn(0, 100)
        val draftPaymentConfig = OwnerPaymentMasterConfig(
            advancePercent = draftPctSafe,
            requireAdvanceBeforeRide = requireAdvanceBeforeRide,
            upiId = upiIdText.trim().ifBlank { OwnerPaymentMasterEngine.DEFAULT_CONFIG.upiId },
            merchantName = merchantNameText.trim().ifBlank { OwnerPaymentMasterEngine.DEFAULT_CONFIG.merchantName },
            qrImagePath = draftQrPath
        )

        GlassCard(goldAccent = true, modifier = Modifier.testTag("owner_payment_qr_master_card")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isTa) "முன்பண விதி & நிறுவன QR கட்டமைப்பு" else "ADVANCE PAYMENT RULE & COMPANY QR",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaxGold, fontWeight = FontWeight.ExtraBold)
                    )
                    Text(
                        text = if (isTa) {
                            "பயணம் தொடங்கும் முன் முன்பணம் (%) மற்றும் நிறுவன QR படத்தை அமைக்கவும்."
                        } else {
                            "Set pre-ride advance % rule and upload official Company Merchant QR code."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 11.sp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                StatusBadge(
                    label = "$draftPctSafe% ADV",
                    color = MaxGold,
                    backgroundColor = MaxGold.copy(alpha = 0.16f)
                )
            }

            Spacer(Modifier.height(8.dp))

            // Quick Advance % Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(20, 25, 30, 50).forEach { pct ->
                    val sel = advPercentText.toIntOrNull() == pct
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                advPercentText = pct.toString()
                                paymentSyncNotice = null
                            }
                            .testTag("owner_adv_pill_$pct"),
                        color = if (sel) MaxGold else MidnightNavy.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, if (sel) MaxGold else ElectricCyan.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (sel) MidnightNavy else TextPureWhite,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CommandField(
                    label = if (isTa) "முன்பணம் (%)" else "Advance %",
                    value = advPercentText,
                    onValueChange = {
                        advPercentText = it.filter { ch -> ch.isDigit() }.take(3)
                        paymentSyncNotice = null
                    },
                    modifier = Modifier.weight(1f),
                    numeric = true,
                    testTag = "owner_advance_percent_input"
                )
                Surface(
                    color = MidnightNavy.copy(alpha = 0.78f),
                    border = BorderStroke(
                        0.9.dp,
                        if (requireAdvanceBeforeRide) StatusGreen.copy(alpha = 0.6f) else ElectricCyan.copy(alpha = 0.35f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.2f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTa) "பயண முன் முன்பணம்" else "Pre-Ride Adv",
                                style = MaterialTheme.typography.labelSmall.copy(color = TextPureWhite, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (requireAdvanceBeforeRide) (if (isTa) "அவசியம்" else "Required") else (if (isTa) "விருப்பம்" else "Optional"),
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 9.5.sp)
                            )
                        }
                        Switch(
                            checked = requireAdvanceBeforeRide,
                            onCheckedChange = {
                                requireAdvanceBeforeRide = it
                                paymentSyncNotice = null
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = MidnightNavy, checkedTrackColor = StatusGreen),
                            modifier = Modifier.testTag("owner_require_advance_toggle")
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            CommandField(
                label = if (isTa) "அதிகாரப்பூர்வ UPI ID" else "Official Company UPI ID",
                value = upiIdText,
                onValueChange = {
                    upiIdText = it
                    paymentSyncNotice = null
                },
                testTag = "owner_upi_id_input"
            )
            Spacer(Modifier.height(8.dp))
            CommandField(
                label = if (isTa) "நிறுவன பெயர் (Merchant Name)" else "Merchant Display Name",
                value = merchantNameText,
                onValueChange = {
                    merchantNameText = it
                    paymentSyncNotice = null
                },
                testTag = "owner_merchant_name_input"
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        qrPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    border = BorderStroke(1.dp, ElectricCyan),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("owner_qr_upload_btn")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isTa) "நிறுவன QR படம் பதிவேற்று" else "Upload Company QR",
                        color = ElectricCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                if (!draftQrPath.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = {
                            draftQrPath = null
                            paymentSyncNotice = null
                        },
                        border = BorderStroke(1.dp, StatusAmber),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("owner_qr_clear_btn")
                    ) {
                        Text(
                            text = if (isTa) "நீக்கு" else "Clear",
                            color = StatusAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            MerchantQrCardAndroid(
                config = draftPaymentConfig,
                amountInr = (2000 * draftPctSafe) / 100,
                isTa = isTa,
                showPayButton = false
            )

            if (paymentSyncNotice != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = StatusGreenBg,
                    border = BorderStroke(0.9.dp, StatusGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_payment_sync_banner")
                ) {
                    Text(
                        text = paymentSyncNotice!!,
                        style = MaterialTheme.typography.bodySmall.copy(color = TextPureWhite),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            GoldGradientButton(
                text = if (isTa) "முன்பணம் & QR சேமி & புதுப்பி (SAVE & SYNC)" else "SAVE & SYNC ADVANCE & QR",
                icon = Icons.Rounded.Save,
                testTag = "owner_payment_save_sync_btn",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val safePct = (advPercentText.toIntOrNull() ?: 25).coerceIn(0, 100)
                    advPercentText = safePct.toString()
                    val savedCfg = OwnerPaymentMasterConfig(
                        advancePercent = safePct,
                        requireAdvanceBeforeRide = requireAdvanceBeforeRide,
                        upiId = upiIdText.trim().ifBlank { OwnerPaymentMasterEngine.DEFAULT_CONFIG.upiId },
                        merchantName = merchantNameText.trim().ifBlank { OwnerPaymentMasterEngine.DEFAULT_CONFIG.merchantName },
                        qrImagePath = draftQrPath
                    )
                    onSavePaymentConfig(savedCfg)
                    paymentSyncNotice = if (isTa) {
                        "முன்பணம் ($safePct%) & நிறுவன QR அனைத்து பக்கங்களிலும் புதுப்பிக்கப்பட்டது!"
                    } else {
                        "Advance rule ($safePct%) & Company QR synced across Booking, Tours, Live Track & Invoices!"
                    }
                }
            )
        }

        // 20-Car Slot Allocation Grid (Slot 01 to Slot 20)
        GlassCard(modifier = Modifier.testTag("fleet_20_slot_grid")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "20-CAR SLOT ALLOCATION (SLOT 01 – 20)",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaxGold)
                )
                StatusBadge("${vehicles.size}/20", ElectricCyan, ElectricCyan.copy(alpha = 0.14f))
            }
            Spacer(Modifier.height(8.dp))

            val rows = (0 until 20).chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { idx ->
                            val v = vehicles.getOrNull(idx)
                            val slotTag = "Slot %02d".format(idx + 1)
                            val dotColor = when {
                                v == null -> TextSilverBlue.copy(alpha = 0.4f)
                                v.resolvedAvailability() == VehicleAvailability.ON_TRIP -> StatusRed
                                v.onDuty -> StatusGreen
                                else -> StatusAmber
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = v != null) {
                                        if (v != null) onToggleVehicleDuty(v, !v.onDuty)
                                    }
                                    .testTag("fleet_slot_%02d".format(idx + 1)),
                                color = MidnightNavy.copy(alpha = 0.78f),
                                border = BorderStroke(
                                    0.9.dp,
                                    if (v?.onDuty == true) MaxGold.copy(alpha = 0.65f) else ElectricCyan.copy(alpha = 0.28f)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(slotTag, color = ElectricCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = v?.regNumber ?: "Open Slot",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = if (v != null) MaxGold else TextSilverBlue,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (v != null) "${v.driverName} • ${if (v.onDuty) "ON" else "OFF"}" else "Available",
                                        style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 10.sp),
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

        // Expansion Toggles
        GlassCard {
            Text("FLEET EXPANSION TIERS", style = MaterialTheme.typography.labelSmall.copy(color = MaxGold))
            Spacer(Modifier.height(6.dp))
            TierToggleRow("Own TN57 Fleet", expansionConfig.ownFleetEnabled) {
                onUpdateFleetExpansion(it, expansionConfig.partnerFleetEnabled, expansionConfig.independentFleetEnabled)
            }
            TierToggleRow("Partner Agency Fleet", expansionConfig.partnerFleetEnabled) {
                onUpdateFleetExpansion(expansionConfig.ownFleetEnabled, it, expansionConfig.independentFleetEnabled)
            }
            TierToggleRow("Independent Owner-Drivers", expansionConfig.independentFleetEnabled) {
                onUpdateFleetExpansion(expansionConfig.ownFleetEnabled, expansionConfig.partnerFleetEnabled, it)
            }
        }
    }
}

/* ============================================================================
 * TILE 5: TAXI A-TO-Z VEHICLE MASTER (ODOMETER, FUEL KM/L, SPARE LOG)
 * ========================================================================== */
@Composable
fun TaxiMasterTilePanelAndroid(
    vehicles: List<FleetVehicle>,
    taxiTelemetry: Map<String, TaxiMasterTelemetry>,
    vehicleTelemetryMap: Map<String, VehicleShiftTelemetry> = emptyMap(),
    onLogSparePart: (String, Int, Double, String, Long) -> Unit,
    onAddVehicle: (String, String, FleetCategory, FleetTier, Long, String, String, String, String, String, String, String) -> Unit,
    onUpdateManualClosingOdometer: (String, Int) -> Unit = { _, _ -> },
    onVerifyShiftAudit: (String) -> Unit = {},
    onFlagShiftDiscrepancy: (String, String?) -> Unit = { _, _ -> },
    onResetDailyShift: (FleetVehicle) -> Unit = {}
) {
    var search by remember { mutableStateOf("") }
    var activeLogVehicleId by remember { mutableStateOf<String?>(null) }
    var odoText by remember { mutableStateOf("") }
    var fuelText by remember { mutableStateOf("") }
    var partText by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }
    var showAddForm by remember { mutableStateOf(false) }
    var newReg by remember { mutableStateOf("TN 57 AX 9021") }
    var newModel by remember { mutableStateOf("Toyota Innova Crysta") }
    var newDriver by remember { mutableStateOf("") }
    var newMobile by remember { mutableStateOf("") }

    val filtered = remember(vehicles, search) {
        val q = search.trim().lowercase()
        vehicles.filter { q.isBlank() || it.regNumber.lowercase().contains(q) || it.driverName.lowercase().contains(q) || it.modelName.lowercase().contains(q) }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.testTag("tile_panel_taxi")
    ) {
        GlassCard(goldAccent = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("TAXI A-TO-Z VEHICLE MASTER", style = MaterialTheme.typography.labelSmall.copy(color = MaxGold))
                    Text("TN 57 Reg • Odometer • Mileage • Spares Log", style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue))
                }
                OutlinedButton(
                    onClick = { showAddForm = !showAddForm },
                    border = BorderStroke(1.dp, MaxGold),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = MaxGold, modifier = Modifier.size(16.dp))
                    Text(if (showAddForm) "CLOSE" else "ADD CAB", color = MaxGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))
            CommandField("Search TN 57 reg, model, driver...", search, { search = it })
        }

        if (showAddForm) {
            GlassCard {
                Text("REGISTER NEW TN57 TAXI", style = MaterialTheme.typography.labelSmall.copy(color = MaxGold))
                Spacer(Modifier.height(6.dp))
                CommandField("Reg Number", newReg, { newReg = it })
                Spacer(Modifier.height(6.dp))
                CommandField("Model", newModel, { newModel = it })
                Spacer(Modifier.height(6.dp))
                CommandField("Driver Name", newDriver, { newDriver = it })
                Spacer(Modifier.height(6.dp))
                CommandField("Driver Mobile", newMobile, { newMobile = it }, numeric = true)
                Spacer(Modifier.height(8.dp))
                GoldGradientButton(
                    text = "SAVE TAXI TO FLEET",
                    onClick = {
                        if (newReg.isNotBlank() && newDriver.isNotBlank()) {
                            onAddVehicle(
                                newReg.trim(), newModel.trim(), FleetCategory.SUV_INNOVA, FleetTier.OWN,
                                7L, newDriver.trim(), newMobile.ifBlank { "9842100000" },
                                "TN57-2026-NEW", "31 Dec 2027", "31 Dec 2027", "31 Dec 2027", "15 Jun 2027"
                            )
                            showAddForm = false
                            newDriver = ""
                            newMobile = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        filtered.forEach { v ->
            val tel = taxiTelemetry[v.id] ?: TaxiMasterTelemetry(42500, 18.2, 39800, emptyList())
            val logging = activeLogVehicleId == v.id

            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(v.regNumber, style = MaterialTheme.typography.titleMedium.copy(color = MaxGold, fontWeight = FontWeight.ExtraBold))
                        Text("${v.modelName} (${v.seatCapacity}S) • ${v.driverName}", style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue))
                    }
                    StatusBadge(v.fleetTier, ElectricCyan, ElectricCyan.copy(alpha = 0.14f))
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniStatTile("Odometer", "${tel.odometerKm} km", MaxGold, Modifier.weight(1f))
                    MiniStatTile("Mileage", "${tel.fuelEfficiencyKmpl} km/L", ElectricCyan, Modifier.weight(1f))
                    MiniStatTile("Service", v.nextServiceDue, StatusGreen, Modifier.weight(1f))
                }

                Spacer(Modifier.height(8.dp))
                TaxiOdometerAuditSectionAndroid(
                    vehicle = v,
                    telemetry = vehicleTelemetryMap[v.id] ?: GpsTelemetryEngine.resetDailyShift(v, tel.odometerKm),
                    onUpdateManualClosingOdometer = onUpdateManualClosingOdometer,
                    onVerifyShiftAudit = onVerifyShiftAudit,
                    onFlagShiftDiscrepancy = onFlagShiftDiscrepancy,
                    onResetDailyShift = onResetDailyShift
                )

                tel.spareLogs.take(2).forEach { log ->
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MidnightNavy.copy(alpha = 0.72f))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${log.partOrService} (${log.odometerKm} km)",
                            style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite, fontSize = 11.sp),
                            modifier = Modifier.weight(1f)
                        )
                        Text("₹${log.costInr}", color = MaxGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }

                Spacer(Modifier.height(8.dp))
                if (logging) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CommandField("Odometer", odoText, { odoText = it }, Modifier.weight(1f), numeric = true)
                        CommandField("km/L", fuelText, { fuelText = it }, Modifier.weight(1f), numeric = true)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CommandField("Spare / Service", partText, { partText = it }, Modifier.weight(1.3f))
                        CommandField("Cost ₹", costText, { costText = it }, Modifier.weight(0.7f), numeric = true)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { activeLogVehicleId = null }, modifier = Modifier.weight(1f)) {
                            Text("CANCEL", color = TextSilverBlue)
                        }
                        GoldGradientButton(
                            text = "SAVE LOG",
                            onClick = {
                                onLogSparePart(
                                    v.id,
                                    odoText.toIntOrNull() ?: tel.odometerKm,
                                    fuelText.toDoubleOrNull() ?: tel.fuelEfficiencyKmpl,
                                    partText.ifBlank { "Routine Oil & Filter Service" },
                                    costText.toLongOrNull() ?: 0L
                                )
                                activeLogVehicleId = null
                                partText = ""
                                costText = ""
                            },
                            modifier = Modifier.weight(1f).height(44.dp)
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            activeLogVehicleId = v.id
                            odoText = (tel.odometerKm + 250).toString()
                            fuelText = tel.fuelEfficiencyKmpl.toString()
                        },
                        border = BorderStroke(0.9.dp, ElectricCyan.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Build, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("+ LOG SPARE PART / ODOMETER", color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/* ============================================================================
 * TILE 6: DRIVER MANAGEMENT (DUTY LINE, ATTENDANCE & BATTA)
 * ========================================================================== */
@Composable
fun DriverManagerTilePanelAndroid(
    vehicles: List<FleetVehicle>,
    bookings: List<Booking>,
    tariffs: List<TariffPlan>,
    onToggleVehicleDuty: (FleetVehicle, Boolean) -> Unit
) {
    val context = LocalContext.current
    val battaRate = tariffs.firstOrNull { it.resolvedCategory() == VehicleSeatCategory.SEATER_4 }?.driverBattaInr ?: 400L
    val onDutyCount = vehicles.count { it.onDuty }
    val onTripCount = vehicles.count { it.resolvedAvailability() == VehicleAvailability.ON_TRIP }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.testTag("tile_panel_driver")
    ) {
        GlassCard(goldAccent = true) {
            Text("DRIVER DUTY LINE, ATTENDANCE & BATTA", style = MaterialTheme.typography.labelSmall.copy(color = MaxGold))
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniStatTile("Drivers", "${vehicles.size}", MaxGold, Modifier.weight(1f))
                MiniStatTile("Present/On", "$onDutyCount", StatusGreen, Modifier.weight(1f))
                MiniStatTile("On Trip", "$onTripCount", ElectricCyan, Modifier.weight(1f))
            }
        }

        vehicles.forEach { v ->
            val tripsCount = bookings.count { it.assignedVehicleId == v.id && it.resolvedStatus() != BookingStatus.CANCELLED }
            val battaEarned = maxOf(tripsCount, if (v.onDuty) 1 else 0) * battaRate
            val attendance = when {
                v.resolvedAvailability() == VehicleAvailability.ON_TRIP -> "ON TRIP"
                v.onDuty -> "PRESENT • LINE READY"
                else -> "OFF SHIFT"
            }

            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(v.driverName, style = MaterialTheme.typography.titleSmall.copy(color = TextPureWhite, fontWeight = FontWeight.Bold))
                        Text("${v.regNumber} • ${v.modelName}", style = MaterialTheme.typography.bodySmall.copy(color = MaxGold))
                        Text("Lic: ${v.driverLicense.ifBlank { "TN57-VERIFIED" }} • Batta ₹$battaEarned", style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 11.sp))
                    }
                    Switch(
                        checked = v.onDuty,
                        onCheckedChange = { onToggleVehicleDuty(v, it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = MidnightNavy, checkedTrackColor = StatusGreen)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        label = attendance,
                        color = if (v.resolvedAvailability() == VehicleAvailability.ON_TRIP) StatusRed else if (v.onDuty) StatusGreen else StatusAmber,
                        backgroundColor = if (v.resolvedAvailability() == VehicleAvailability.ON_TRIP) StatusRedBg else if (v.onDuty) StatusGreenBg else StatusAmberBg
                    )
                    OutlinedButton(
                        onClick = { dialPhoneNumber(context, v.driverMobile) },
                        border = BorderStroke(0.9.dp, StatusGreen),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("CALL", color = StatusGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/* ============================================================================
 * TILE 7: ACCOUNTS & NET PROFIT LEDGER (COLLECTION, DIESEL, SPARES, INVOICES)
 * ========================================================================== */
@Composable
fun AccountsLedgerTilePanelAndroid(
    summary: FleetSummaryMetrics,
    vehicles: List<FleetVehicle>,
    bookings: List<Booking>,
    tariffs: List<TariffPlan>,
    expenses: List<FleetExpenseEntry>,
    onAddExpense: (String, ExpenseCategory, String, Long) -> Unit
) {
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    var showExpenseForm by remember { mutableStateOf(false) }
    var expDesc by remember { mutableStateOf("") }
    var expAmount by remember { mutableStateOf("") }
    var invoiceBooking by remember { mutableStateOf<Booking?>(null) }
    var aiInsights by remember { mutableStateOf<FleetAiInsights?>(null) }
    var aiLoading by remember { mutableStateOf(false) }

    val gross = bookings.filter { it.resolvedStatus() != BookingStatus.CANCELLED }.sumOf { it.effectiveFareInr() }
    val totalExp = expenses.sumOf { it.amountInr }
    val battaRate = tariffs.firstOrNull { it.resolvedCategory() == VehicleSeatCategory.SEATER_4 }?.driverBattaInr ?: 400L
    val battaTotal = bookings.count { it.resolvedStatus() == BookingStatus.COMPLETED || it.resolvedStatus() == BookingStatus.ACTIVE } * battaRate
    val netProfit = gross - totalExp - battaTotal

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.testTag("tile_panel_accounts")
    ) {
        GlassCard(goldAccent = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("ACCOUNTS & NET PROFIT LEDGER", style = MaterialTheme.typography.labelSmall.copy(color = MaxGold))
                    Text("Fleet YTD: ₹${summary.totalFleetRevenueInr / 1000}K", style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue))
                }
                OutlinedButton(
                    onClick = { showExpenseForm = !showExpenseForm },
                    border = BorderStroke(1.dp, MaxGold),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (showExpenseForm) "CLOSE" else "+ EXPENSE", color = MaxGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniStatTile("Gross Collection", "₹$gross", MaxGold, Modifier.weight(1f))
                MiniStatTile("Diesel & Spares", "₹$totalExp", StatusRed, Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MiniStatTile("Driver Batta", "₹$battaTotal", ElectricCyan, Modifier.weight(1f))
                MiniStatTile("Net Profit", "₹$netProfit", if (netProfit >= 0) StatusGreen else StatusRed, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    scope.launch {
                        aiLoading = true
                        aiInsights = MaxTrackAiService.generateFleetInsights(vehicles, bookings, strings.language)
                        aiLoading = false
                    }
                },
                border = BorderStroke(1.dp, ElectricCyan),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaxGold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (aiLoading) strings.aiThinkingLabel else strings.aiGenerateInsightsCta, color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
            if (aiInsights != null) {
                Spacer(Modifier.height(8.dp))
                Text(aiInsights!!.executiveSummary, style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite))
            }
        }

        if (showExpenseForm) {
            GlassCard {
                Text("LOG DIESEL / SPARE EXPENSE", style = MaterialTheme.typography.labelSmall.copy(color = MaxGold))
                Spacer(Modifier.height(6.dp))
                CommandField("Description (Diesel / Spares)", expDesc, { expDesc = it })
                Spacer(Modifier.height(6.dp))
                CommandField("Amount (₹)", expAmount, { expAmount = it }, numeric = true)
                Spacer(Modifier.height(8.dp))
                GoldGradientButton(
                    text = "ADD EXPENSE ENTRY",
                    onClick = {
                        val amt = expAmount.toLongOrNull() ?: 0L
                        if (amt > 0L) {
                            onAddExpense(vehicles.firstOrNull()?.regNumber ?: "TN 57 AC 7824", ExpenseCategory.DIESEL, expDesc.ifBlank { "Diesel Fill" }, amt)
                            expDesc = ""
                            expAmount = ""
                            showExpenseForm = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        GlassCard {
            Text("DIESEL & SPARE EXPENSES (${expenses.size})", style = MaterialTheme.typography.labelSmall.copy(color = MaxGold))
            Spacer(Modifier.height(6.dp))
            expenses.forEach { exp ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(exp.description, style = MaterialTheme.typography.bodySmall.copy(color = TextPureWhite, fontWeight = FontWeight.Bold))
                        Text("${exp.vehicleReg} • ${exp.category.label} • ${exp.dateLabel}", style = MaterialTheme.typography.labelSmall.copy(color = TextSilverBlue, fontSize = 10.sp))
                    }
                    Text("-₹${exp.amountInr}", color = StatusRed, fontWeight = FontWeight.Bold)
                }
            }
        }

        GlassCard {
            Text("TRIP INVOICES LEDGER (${bookings.size})", style = MaterialTheme.typography.labelSmall.copy(color = MaxGold))
            Spacer(Modifier.height(6.dp))
            bookings.take(8).forEach { b ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { invoiceBooking = b }
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${b.bookingRef} • ${b.customerName}", style = MaterialTheme.typography.labelMedium.copy(color = MaxGold))
                        Text("${b.pickupLocation} ➔ ${b.dropLocation}", style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 11.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("₹${b.effectiveFareInr()} PDF", color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }

    if (invoiceBooking != null) {
        PrintableInvoiceDialog(booking = invoiceBooking!!, tariffs = tariffs, onDismiss = { invoiceBooking = null })
    }
}

/* ============================================================================
 * TILE 8: DOCUMENTS 30-DAY EXPIRY ALERTS (INSURANCE, FC, PERMIT, TAX, LICENSE)
 * ========================================================================== */
@Composable
fun DocumentsAlertsTilePanelAndroid(
    vehicles: List<FleetVehicle>,
    onUpdateVehicleCompliance: (FleetVehicle, String, String, String, String, Boolean, VehicleAvailability) -> Unit
) {
    var urgentOnly by remember { mutableStateOf(false) }
    val alerts = remember(vehicles) { TourAndTariffEngine.buildDocumentExpiryAlerts(vehicles) }
    val urgentCount = alerts.count { it.severity != DocAlertSeverity.OK }
    val visible = if (urgentOnly) alerts.filter { it.severity != DocAlertSeverity.OK } else alerts.take(25)

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.testTag("tile_panel_documents")
    ) {
        GlassCard(goldAccent = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("30-DAY DOCUMENT EXPIRY ALERTS", style = MaterialTheme.typography.labelSmall.copy(color = MaxGold))
                    Text("Insurance • FC • Permit • Road Tax • License", style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue))
                }
                StatusBadge("$urgentCount Urgent", if (urgentCount > 0) StatusAmber else StatusGreen, if (urgentCount > 0) StatusAmberBg else StatusGreenBg)
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { urgentOnly = false },
                    border = BorderStroke(1.dp, if (!urgentOnly) MaxGold else ElectricCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f)
                ) { Text("All (${alerts.size})", color = if (!urgentOnly) MaxGold else TextPureWhite, fontSize = 11.sp) }
                OutlinedButton(
                    onClick = { urgentOnly = true },
                    border = BorderStroke(1.dp, if (urgentOnly) MaxGold else ElectricCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f)
                ) { Text("≤30d / Expired ($urgentCount)", color = if (urgentOnly) MaxGold else TextPureWhite, fontSize = 11.sp) }
            }
        }

        if (visible.isEmpty()) {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusGreen)
                    Spacer(Modifier.width(8.dp))
                    Text("All Fleet Documents Valid!", color = TextPureWhite, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            visible.forEach { item ->
                val v = vehicles.firstOrNull { it.id == item.vehicleId }
                GlassCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${item.regNumber} • ${item.docType}", style = MaterialTheme.typography.titleSmall.copy(color = MaxGold, fontWeight = FontWeight.Bold))
                            Text("Driver: ${item.driverName} • Exp: ${item.expiryLabel}", style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 11.sp))
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusBadge(
                                label = when (item.severity) {
                                    DocAlertSeverity.EXPIRED -> "EXPIRED"
                                    DocAlertSeverity.URGENT_30D -> "${item.daysRemaining}D LEFT"
                                    DocAlertSeverity.OK -> "${item.daysRemaining}D OK"
                                },
                                color = when (item.severity) {
                                    DocAlertSeverity.EXPIRED -> StatusRed
                                    DocAlertSeverity.URGENT_30D -> StatusAmber
                                    DocAlertSeverity.OK -> StatusGreen
                                },
                                backgroundColor = when (item.severity) {
                                    DocAlertSeverity.EXPIRED -> StatusRedBg
                                    DocAlertSeverity.URGENT_30D -> StatusAmberBg
                                    DocAlertSeverity.OK -> StatusGreenBg
                                }
                            )
                            if (v != null && (item.docType == "Insurance" || item.docType == "FC (Fitness)" || item.docType == "Permit")) {
                                OutlinedButton(
                                    onClick = {
                                        val nextDate = "31 Dec 2028"
                                        onUpdateVehicleCompliance(
                                            v,
                                            if (item.docType == "Insurance") nextDate else v.insuranceExpiry,
                                            if (item.docType == "Permit") nextDate else v.permitExpiry,
                                            if (item.docType == "FC (Fitness)") nextDate else v.fitnessExpiry,
                                            v.nextServiceDue,
                                            false,
                                            if (v.resolvedAvailability() == VehicleAvailability.MAINTENANCE) VehicleAvailability.AVAILABLE else v.resolvedAvailability()
                                        )
                                    },
                                    border = BorderStroke(0.8.dp, ElectricCyan),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("Renew", color = ElectricCyan, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ============================================================================
 * TILE 9: CUSTOMERS DIRECTORY (REPEAT + CORPORATE/HOTEL CREDIT TRACKER)
 * ========================================================================== */
@Composable
fun CustomersDirectoryTilePanelAndroid(
    bookings: List<Booking>,
    corporateAccounts: List<CorporateAccountRecord>,
    onAddCorporateAccount: (String, String, String, String, Long) -> Unit,
    onRecordCorporatePayment: (String, Long) -> Unit
) {
    val context = LocalContext.current
    var showCorporate by remember { mutableStateOf(true) }
    var showAddForm by remember { mutableStateOf(false) }
    var compName by remember { mutableStateOf("") }
    var contactPerson by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var limitText by remember { mutableStateOf("50000") }

    val repeatCustomers = remember(bookings) { TourAndTariffEngine.aggregateRepeatCustomers(bookings) }
    val totalDue = corporateAccounts.sumOf { it.outstandingCreditInr }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.testTag("tile_panel_customers")
    ) {
        GlassCard(goldAccent = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("CUSTOMERS & CORPORATE CREDIT", style = MaterialTheme.typography.labelSmall.copy(color = MaxGold))
                    Text("Repeat Directory • Hotel & Corporate Credit", style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue))
                }
                StatusBadge("Due ₹$totalDue", StatusAmber, StatusAmberBg)
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showCorporate = true },
                    border = BorderStroke(1.dp, if (showCorporate) MaxGold else ElectricCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f)
                ) { Text("Corporate (${corporateAccounts.size})", color = if (showCorporate) MaxGold else TextPureWhite, fontSize = 11.sp) }
                OutlinedButton(
                    onClick = { showCorporate = false },
                    border = BorderStroke(1.dp, if (!showCorporate) MaxGold else ElectricCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f)
                ) { Text("Repeat (${repeatCustomers.size})", color = if (!showCorporate) MaxGold else TextPureWhite, fontSize = 11.sp) }
            }
        }

        if (showCorporate) {
            GoldGradientButton(
                text = if (showAddForm) "CLOSE FORM" else "+ ADD CORPORATE / HOTEL TIE-UP",
                onClick = { showAddForm = !showAddForm },
                modifier = Modifier.fillMaxWidth().height(46.dp)
            )
            if (showAddForm) {
                GlassCard {
                    CommandField("Company / Hotel Name", compName, { compName = it })
                    Spacer(Modifier.height(6.dp))
                    CommandField("Contact Person", contactPerson, { contactPerson = it })
                    Spacer(Modifier.height(6.dp))
                    CommandField("Phone", phone, { phone = it }, numeric = true)
                    Spacer(Modifier.height(6.dp))
                    CommandField("Credit Limit (₹)", limitText, { limitText = it }, numeric = true)
                    Spacer(Modifier.height(8.dp))
                    GoldGradientButton(
                        text = "SAVE CORPORATE ACCOUNT",
                        onClick = {
                            if (compName.isNotBlank()) {
                                onAddCorporateAccount(compName.trim(), "HOTEL", contactPerson.ifBlank { "Admin Desk" }, phone.ifBlank { "9842100000" }, limitText.toLongOrNull() ?: 50000L)
                                compName = ""
                                contactPerson = ""
                                phone = ""
                                showAddForm = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            corporateAccounts.forEach { acc ->
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(acc.companyName, style = MaterialTheme.typography.titleSmall.copy(color = MaxGold, fontWeight = FontWeight.Bold))
                            Text("${acc.contactPerson} • ${acc.phone} • ${acc.totalRides} Rides", style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 11.sp))
                        }
                        StatusBadge(acc.accountType, ElectricCyan, ElectricCyan.copy(alpha = 0.14f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MiniStatTile("Credit Due", "₹${acc.outstandingCreditInr}", if (acc.outstandingCreditInr > 0) StatusAmber else StatusGreen, Modifier.weight(1f))
                        MiniStatTile("Credit Limit", "₹${acc.creditLimitInr}", ElectricCyan, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { dialPhoneNumber(context, acc.phone) },
                            border = BorderStroke(0.9.dp, StatusGreen),
                            modifier = Modifier.weight(1f)
                        ) { Text("CALL DESK", color = StatusGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                        if (acc.outstandingCreditInr > 0L) {
                            val settle = minOf(2000L, acc.outstandingCreditInr)
                            GoldGradientButton(
                                text = "SETTLE ₹$settle",
                                onClick = { onRecordCorporatePayment(acc.id, settle) },
                                modifier = Modifier.weight(1f).height(40.dp)
                            )
                        }
                    }
                }
            }
        } else {
            repeatCustomers.forEach { c ->
                GlassCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.customerName, style = MaterialTheme.typography.titleSmall.copy(color = MaxGold, fontWeight = FontWeight.Bold))
                            Text("${c.customerMobile} • ${c.lastRoute}", style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 11.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${c.ridesCount} Rides", color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("₹${c.totalSpentInr}", color = MaxGold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MidnightNavy.copy(alpha = 0.72f),
        border = BorderStroke(0.7.dp, accent.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(color = TextSilverBlue, fontSize = 9.sp), maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleSmall.copy(color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp), maxLines = 1)
        }
    }
}

@Composable
private fun TierToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium.copy(color = TextPureWhite, fontWeight = FontWeight.Bold))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MidnightNavy,
                checkedTrackColor = StatusGreen,
                uncheckedThumbColor = TextSilverBlue,
                uncheckedTrackColor = DeepRoyalBlue
            )
        )
    }
}
