package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.data.MaxTrackDataSource
import com.example.data.MaxTrackRepository
import com.example.data.model.CorporateAccountRecord
import com.example.data.model.CustomerProfileStore
import com.example.data.model.FleetExpenseEntry
import com.example.data.model.OwnerPaymentMasterStore
import com.example.data.model.RebookRoutePreset
import com.example.data.model.TaxiMasterTelemetry
import com.example.data.model.TaxiServiceEntry
import com.example.data.model.TourAndTariffEngine
import com.example.data.model.UserRole
import com.example.location.NetworkStatusMonitor
import com.example.ui.components.MainNavTab
import com.example.ui.components.MaxTrackBottomBar
import com.example.ui.components.MaxTrackFuturisticBackground
import com.example.ui.components.MaxTrackNavigationRail
import com.example.ui.components.MaxTrackTopHeader
import com.example.ui.components.NetworkStatusBanner
import com.example.ui.components.dialPhoneNumber
import com.example.ui.components.shareMaxTrackApp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AboutMaxTrackDialog
import com.example.ui.screens.AppDownloadDialog
import com.example.ui.screens.BookCabScreen
import com.example.ui.screens.DrawerModalType
import com.example.ui.screens.DriverDutyManagerDialog
import com.example.ui.screens.EditableTariffDialog
import com.example.ui.screens.FleetCommandCenterScreen
import com.example.ui.screens.JkRdPartnerDialog
import com.example.ui.screens.LiveTrackScreen
import com.example.ui.screens.MaxTrackDrawerContent
import com.example.ui.screens.MaxTrackSplashScreen
import com.example.ui.screens.MyBookingsInvoicesDialog
import com.example.ui.screens.PrivacyPolicyDialog
import com.example.ui.screens.TermsAndConditionsDialog
import com.example.ui.screens.TourPackagesScreen
import com.example.ui.screens.UserProfilesScreen
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MaxTrackTheme
import com.example.ui.theme.TextPureWhite
import com.example.ui.viewmodel.DataUiState
import com.example.ui.viewmodel.MaxTrackViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            val appContext = applicationContext
            val repository = remember(appContext) { MaxTrackRepository(appContext) }
            MaxTrackTheme {
                MaxTrackAppRoot(dataSource = repository)
            }
        }
    }
}

@Composable
fun MaxTrackAppRoot(
    dataSource: MaxTrackDataSource,
    startOnSplash: Boolean = true,
    splashDurationMillis: Long = 2200L
) {
    val context = LocalContext.current
    val viewModel: MaxTrackViewModel = viewModel(
        factory = MaxTrackViewModel.Factory(dataSource)
    )
    val language by viewModel.language.collectAsStateWithLifecycle()
    val appStrings = remember(language) { stringsFor(language) }
    var showSplash by remember { mutableStateOf(startOnSplash) }

    // Load persisted Owner Payment & QR config + Customer Profile store plus monitor Android connectivity
    LaunchedEffect(context) {
        runCatching { OwnerPaymentMasterStore.init(context) }
        runCatching { viewModel.initCustomerProfileStore(context) }
        runCatching {
            NetworkStatusMonitor(context).observeOnline().collect { online ->
                viewModel.updateNetworkStatus(online)
            }
        }
    }

    CompositionLocalProvider(LocalAppStrings provides appStrings) {
        // Phase 1 Operational Trial: opens directly from Splash Screen -> Home Screen (zero login/auth gate)
        if (showSplash) {
            MaxTrackSplashScreen(
                onSplashFinished = { showSplash = false },
                autoAdvanceMillis = splashDurationMillis
            )
        } else {
            MaxTrackMainShell(viewModel = viewModel)
        }
    }
}

@Composable
fun MaxTrackMainShell(
    viewModel: MaxTrackViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val activeRole by viewModel.activeProfileRole.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val bookingsState by viewModel.bookingsState.collectAsStateWithLifecycle()
    val vehiclesState by viewModel.vehiclesState.collectAsStateWithLifecycle()
    val tariffsState by viewModel.tariffsState.collectAsStateWithLifecycle()
    val profilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    val expansionConfig by viewModel.expansionConfig.collectAsStateWithLifecycle()
    val tollgateConfig by viewModel.tollgateConfig.collectAsStateWithLifecycle()
    val paymentConfig by viewModel.paymentConfig.collectAsStateWithLifecycle()
    val paymentVerifications by viewModel.paymentVerifications.collectAsStateWithLifecycle()
    val vehicleTelemetryMap by viewModel.vehicleTelemetryMap.collectAsStateWithLifecycle()
    val summary by viewModel.fleetSummary.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmittingBooking.collectAsStateWithLifecycle()
    val selectedDriverVehicleId by viewModel.selectedDriverVehicleId.collectAsStateWithLifecycle()
    val focusedTrackBookingId by viewModel.focusedTrackBookingId.collectAsStateWithLifecycle()
    val activeCustomerPhone by viewModel.activeCustomerPhone.collectAsStateWithLifecycle()
    val localCustomerProfiles by viewModel.localCustomerProfiles.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val bookings = (bookingsState as? DataUiState.Success)?.data.orEmpty()
    val vehicles = (vehiclesState as? DataUiState.Success)?.data.orEmpty()
    val tariffs = (tariffsState as? DataUiState.Success)?.data.orEmpty()
    val remoteProfiles = (profilesState as? DataUiState.Success)?.data.orEmpty()
    val profiles = remember(remoteProfiles, localCustomerProfiles) {
        val nonCust = remoteProfiles.filter { it.resolvedRole() != UserRole.CUSTOMER }
        val custMap = linkedMapOf<String, com.example.data.model.UserProfileRecord>()
        (localCustomerProfiles + remoteProfiles.filter { it.resolvedRole() == UserRole.CUSTOMER }).forEach { p ->
            val key = CustomerProfileStore.normalizePhone10(p.phone).ifBlank { p.id }
            custMap[key] = p
        }
        custMap.values.toList() + nonCust
    }
    val activeCustomerProfile = remember(profiles, activeCustomerPhone) {
        CustomerProfileStore.resolveActiveCustomer(profiles, activeCustomerPhone)
    }

    val activeDriverVehicle = remember(vehicles, selectedDriverVehicleId) {
        vehicles.firstOrNull { it.id == selectedDriverVehicleId } ?: vehicles.firstOrNull()
    }

    var activeModal by remember { mutableStateOf<DrawerModalType?>(null) }
    var rebookPreset by remember { mutableStateOf<RebookRoutePreset?>(null) }
    var tourPackages by remember { mutableStateOf(TourAndTariffEngine.defaultTourPackages) }
    var expenses by remember { mutableStateOf(TourAndTariffEngine.initialExpenses) }
    var corporateAccounts by remember { mutableStateOf(TourAndTariffEngine.initialCorporateAccounts) }
    var taxiTelemetry by remember { mutableStateOf<Map<String, TaxiMasterTelemetry>>(emptyMap()) }

    LaunchedEffect(vehicles) {
        if (vehicles.isNotEmpty()) {
            val defaults = TourAndTariffEngine.buildDefaultTaxiTelemetry(vehicles)
            val mergedTaxi = vehicles.associate { v -> v.id to (taxiTelemetry[v.id] ?: defaults[v.id]!!) }
            taxiTelemetry = mergedTaxi
            viewModel.ensureTelemetryInitialized(vehicles, mergedTaxi)
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    LaunchedEffect(bookingsState, vehiclesState, tariffsState) {
        val errMsg = (bookingsState as? DataUiState.Error)?.message
            ?: (vehiclesState as? DataUiState.Error)?.message
            ?: (tariffsState as? DataUiState.Error)?.message
        if (!errMsg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(errMsg)
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = activeModal != null) {
        activeModal = null
    }
    BackHandler(enabled = !drawerState.isOpen && activeModal == null && selectedTab != MainNavTab.BOOK) {
        viewModel.selectTab(MainNavTab.BOOK)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = activeModal != DrawerModalType.PROFILES,
        drawerContent = {
            MaxTrackDrawerContent(
                activeRole = activeRole,
                activeDriverVehicle = activeDriverVehicle,
                onOpenAbout = {
                    scope.launch { drawerState.close() }
                    activeModal = DrawerModalType.ABOUT
                },
                onOpenBookings = {
                    scope.launch { drawerState.close() }
                    activeModal = DrawerModalType.MY_BOOKINGS
                },
                onOpenTariff = {
                    scope.launch { drawerState.close() }
                    activeModal = DrawerModalType.TARIFF
                },
                onOpenTerms = {
                    scope.launch { drawerState.close() }
                    activeModal = DrawerModalType.TERMS
                },
                onOpenPrivacy = {
                    scope.launch { drawerState.close() }
                    activeModal = DrawerModalType.PRIVACY
                },
                onOpenProfiles = {
                    scope.launch { drawerState.close() }
                    activeModal = DrawerModalType.PROFILES
                },
                onToggleLanguage = {
                    viewModel.toggleLanguage()
                },
                onToggleDriverDuty = { v, onDuty ->
                    viewModel.toggleVehicleDuty(v, onDuty)
                },
                onOpenDriverDutyPicker = {
                    scope.launch { drawerState.close() }
                    activeModal = DrawerModalType.DRIVER_DUTY
                },
                onOpenPartnerProfile = {
                    scope.launch { drawerState.close() }
                    activeModal = DrawerModalType.PARTNER
                },
                onShareApp = {
                    scope.launch { drawerState.close() }
                    shareMaxTrackApp(context)
                }
            )
        }
    ) {
        MaxTrackFuturisticBackground {
            if (activeModal == DrawerModalType.PROFILES) {
                UserProfilesScreen(
                    profiles = profiles,
                    initialRole = activeRole,
                    snackbarHostState = snackbarHostState,
                    onSelectRole = { viewModel.setActiveProfileRole(it) },
                    onSaveProfile = { role, name, phone, email, addr, badge, vehReg, photo, notes ->
                        val docId = if (role == UserRole.CUSTOMER) CustomerProfileStore.profileDocId(phone) else null
                        viewModel.saveProfile(role, name, phone, email, addr, badge, vehReg, photo, notes, docId)
                    },
                    onBack = { activeModal = null },
                    activeCustomerPhone = activeCustomerPhone,
                    bookings = bookings,
                    onOpenLiveTrack = { bookingId ->
                        activeModal = null
                        viewModel.focusBookingOnLiveTrack(bookingId)
                        viewModel.selectTab(MainNavTab.LIVE_TRACK)
                    },
                    onRebook = { bk ->
                        activeModal = null
                        rebookPreset = RebookRoutePreset(bk.pickupLocation, bk.dropLocation, bk.passengerCount.toInt())
                        viewModel.selectTab(MainNavTab.BOOK)
                    }
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavigationRail = maxWidth >= 660.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = GlassSurfaceElevated,
                                contentColor = TextPureWhite,
                                actionColor = MaxGold
                            )
                        }
                    },
                    topBar = {
                        Column {
                            MaxTrackTopHeader(
                                onMenuClick = { scope.launch { drawerState.open() } },
                                onInstallClick = { activeModal = DrawerModalType.APP_DOWNLOAD },
                                onToggleLanguage = { viewModel.toggleLanguage() },
                                onEmergencyCallClick = { dialPhoneNumber(context, "04512888777") },
                                onProfileClick = {
                                    viewModel.setActiveProfileRole(UserRole.CUSTOMER)
                                    activeModal = DrawerModalType.PROFILES
                                }
                            )
                            NetworkStatusBanner(isOnline = isOnline)
                        }
                    },
                    bottomBar = {
                        if (!useNavigationRail) {
                            MaxTrackBottomBar(
                                selectedTab = selectedTab,
                                pendingDispatchCount = summary.pendingBookings,
                                onSelectTab = { viewModel.selectTab(it) }
                            )
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavigationRail) {
                            MaxTrackNavigationRail(
                                selectedTab = selectedTab,
                                onSelectTab = { viewModel.selectTab(it) }
                            )
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            when (selectedTab) {
                                MainNavTab.BOOK -> BookCabScreen(
                                    tariffs = tariffs,
                                    vehicles = vehicles,
                                    existingBookings = bookings,
                                    availableCabsCount = summary.availableVehicles,
                                    isSubmitting = isSubmitting,
                                    defaultCustomerName = if (
                                        activeCustomerProfile != null &&
                                        (activeCustomerPhone.length == 10 || activeCustomerProfile.id.startsWith("cust_"))
                                    ) activeCustomerProfile.fullName else "",
                                    defaultCustomerMobile = if (
                                        activeCustomerProfile != null &&
                                        (activeCustomerPhone.length == 10 || activeCustomerProfile.id.startsWith("cust_"))
                                    ) activeCustomerProfile.phone.ifBlank { activeCustomerPhone } else "",
                                    defaultSavedPickup = if (
                                        activeCustomerProfile != null &&
                                        (activeCustomerPhone.length == 10 || activeCustomerProfile.id.startsWith("cust_")) &&
                                        activeCustomerProfile.addressOrBranch != "Dindigul, Tamil Nadu"
                                    ) activeCustomerProfile.addressOrBranch else "",
                                    onCreateBooking = { name, mobile, pickup, drop, type, date, epochDay, time, pax, cat, notes, distKm, fareInr, selectedVehicle, onCreated ->
                                        viewModel.createBooking(
                                            customerName = name,
                                            customerMobile = mobile,
                                            pickupLocation = pickup,
                                            dropLocation = drop,
                                            tripType = type,
                                            journeyDate = date,
                                            journeyDateEpochDay = epochDay,
                                            pickupTime = time,
                                            passengerCount = pax,
                                            vehicleCategory = cat,
                                            notes = notes,
                                            estimatedDistanceOverrideKm = distKm,
                                            estimatedFareOverrideInr = fareInr,
                                            autoAssignVehicle = selectedVehicle,
                                            onCreated = onCreated
                                        )
                                    },
                                    onReassignFallback = { booking, nextVehicle, note ->
                                        viewModel.reassignBookingFallback(booking, nextVehicle, note)
                                    },
                                    onNavigateToTrips = { viewModel.selectTab(MainNavTab.LIVE_TRACK) },
                                    onNavigateToTrack = { bookingId ->
                                        viewModel.focusBookingOnLiveTrack(bookingId)
                                        viewModel.selectTab(MainNavTab.LIVE_TRACK)
                                    },
                                    onNavigateToTour = { viewModel.selectTab(MainNavTab.TOUR) },
                                    onNavigateToFleet = { viewModel.selectTab(MainNavTab.FLEET) },
                                    onNotify = { viewModel.postStatusBanner(it) },
                                    rebookPreset = rebookPreset,
                                    onConsumeRebookPreset = { rebookPreset = null },
                                    tollgateConfig = tollgateConfig,
                                    paymentConfig = paymentConfig,
                                    paymentVerifications = paymentVerifications,
                                    onVerifyBookingAdvance = { ref, adv, utr ->
                                        viewModel.verifyBookingAdvance(context, ref, adv, utr)
                                    }
                                )

                                MainNavTab.LIVE_TRACK -> LiveTrackScreen(
                                    vehicles = vehicles,
                                    bookings = bookings,
                                    tariffs = tariffs,
                                    tollgateConfig = tollgateConfig,
                                    paymentConfig = paymentConfig,
                                    paymentVerifications = paymentVerifications,
                                    onVerifyBookingAdvance = { ref, adv, utr ->
                                        viewModel.verifyBookingAdvance(context, ref, adv, utr)
                                    },
                                    telemetryMap = vehicleTelemetryMap,
                                    selectedDriverVehicleId = selectedDriverVehicleId,
                                    focusedBookingId = focusedTrackBookingId,
                                    onSelectDriverVehicle = { viewModel.selectDriverVehicle(it) },
                                    onToggleVehicleDuty = { v, duty -> viewModel.toggleVehicleDuty(v, duty) },
                                    onStartTrip = { viewModel.startTrip(it) },
                                    onAdvanceTripProgress = { bk, prog, eta ->
                                        viewModel.advanceTripProgress(bk, prog, eta)
                                    },
                                    onCompleteTrip = { bk, fare -> viewModel.completeTrip(bk, fare) },
                                    onStartDriverShift = { veh, odo -> viewModel.startDriverShift(veh, odo) },
                                    onEndDriverShift = { vid -> viewModel.endDriverShift(vid) },
                                    onRecordGpsFix = { vid, fix -> viewModel.recordGpsFix(vid, fix) },
                                    onPushDriverGps = { veh, lat, lng, spd, ts ->
                                        viewModel.pushDriverLiveGps(veh, lat, lng, spd, ts)
                                    }
                                )

                                MainNavTab.TOUR -> TourPackagesScreen(
                                    packages = tourPackages,
                                    tariffs = tariffs,
                                    tollgateConfig = tollgateConfig,
                                    paymentConfig = paymentConfig,
                                    onBookTour = { pickup, drop, pax ->
                                        rebookPreset = RebookRoutePreset(pickup, drop, pax)
                                        viewModel.selectTab(MainNavTab.BOOK)
                                        viewModel.postStatusBanner(
                                            if (viewModel.language.value == com.example.ui.i18n.AppLanguage.TA) {
                                                "பயண இடம் நிரப்பப்பட்டது: $drop"
                                            } else {
                                                "Destination loaded: $pickup ➔ $drop"
                                            }
                                        )
                                    }
                                )

                                MainNavTab.FLEET -> FleetCommandCenterScreen(
                                    summary = summary,
                                    vehicles = vehicles,
                                    bookings = bookings,
                                    tariffs = tariffs,
                                    profiles = profiles,
                                    expansionConfig = expansionConfig,
                                    tollgateConfig = tollgateConfig,
                                    onSaveTollgateConfig = { viewModel.updateTollgateConfig(it) },
                                    paymentConfig = paymentConfig,
                                    paymentVerifications = paymentVerifications,
                                    onSavePaymentConfig = { viewModel.updatePaymentConfig(context, it) },
                                    onVerifyBookingAdvance = { ref, adv, utr ->
                                        viewModel.verifyBookingAdvance(context, ref, adv, utr)
                                    },
                                    tourPackages = tourPackages,
                                    expenses = expenses,
                                    corporateAccounts = corporateAccounts,
                                    taxiTelemetry = taxiTelemetry,
                                    vehicleTelemetryMap = vehicleTelemetryMap,
                                    onStartDriverShift = { veh, odo -> viewModel.startDriverShift(veh, odo) },
                                    onEndDriverShift = { vid -> viewModel.endDriverShift(vid) },
                                    onRecordGpsFix = { vid, fix -> viewModel.recordGpsFix(vid, fix) },
                                    onPushDriverGps = { veh, lat, lng, spd, ts ->
                                        viewModel.pushDriverLiveGps(veh, lat, lng, spd, ts)
                                    },
                                    onUpdateManualClosingOdometer = { vid, closing ->
                                        viewModel.updateManualClosingOdometer(vid, closing)
                                    },
                                    onVerifyShiftAudit = { vid -> viewModel.verifyShiftAudit(vid) },
                                    onFlagShiftDiscrepancy = { vid, note -> viewModel.flagShiftDiscrepancy(vid, note) },
                                    onResetDailyShift = { veh ->
                                        val baseOdo = vehicleTelemetryMap[veh.id]?.morningOdometerKm
                                            ?: taxiTelemetry[veh.id]?.odometerKm
                                            ?: 42000
                                        viewModel.resetDailyShift(veh, baseOdo)
                                    },
                                    selectedDriverVehicleId = selectedDriverVehicleId,
                                    onSelectDriverVehicle = { viewModel.selectDriverVehicle(it) },
                                    onAssignBooking = { bk, veh -> viewModel.assignCab(bk, veh) },
                                    onStartTrip = { viewModel.startTrip(it) },
                                    onAdvanceTripProgress = { bk, prog, eta -> viewModel.advanceTripProgress(bk, prog, eta) },
                                    onCompleteTrip = { bk, fare -> viewModel.completeTrip(bk, fare) },
                                    onCancelBooking = { viewModel.cancelBooking(it) },
                                    onToggleVehicleDuty = { veh, duty -> viewModel.toggleVehicleDuty(veh, duty) },
                                    onAddVehicle = { reg, model, cat, tier, seats, driver, mobile, license, ins, perm, fc, srv ->
                                        viewModel.addVehicle(reg, model, cat, tier, seats, driver, mobile, license, ins, perm, fc, srv)
                                    },
                                    onUpdateVehicleDetails = { veh, model, cat, tier, seats, driver, mobile, license, avail ->
                                        viewModel.updateVehicleDetails(veh, model, cat, tier, seats, driver, mobile, license, avail)
                                    },
                                    onUpdateVehicleCompliance = { veh, ins, perm, fc, srv, alert, avail ->
                                        viewModel.updateVehicleCompliance(veh, ins, perm, fc, srv, alert, avail)
                                    },
                                    onUpdateFleetExpansion = { own, partner, indep ->
                                        viewModel.updateFleetExpansion(own, partner, indep, true)
                                    },
                                    onUpdateTariff = { t, base, km, perKm, outKm, batta, wait, airport, hill ->
                                        viewModel.updateTariff(t, base, km, perKm, outKm, batta, wait, airport, hill)
                                    },
                                    onUpdateTourPackage = { pkgId, updated ->
                                        tourPackages = tourPackages.map { if (it.id == pkgId) updated else it }
                                    },
                                    onAddExpense = { reg, cat, desc, amt ->
                                        expenses = listOf(
                                            FleetExpenseEntry("exp_${System.currentTimeMillis()}", "12 Dec 2026", reg, cat, desc, amt)
                                        ) + expenses
                                        viewModel.postStatusBanner("Expense ₹$amt recorded in Accounts.")
                                    },
                                    onLogSparePart = { vehicleId, odo, kmpl, part, cost ->
                                        val cur = taxiTelemetry[vehicleId] ?: TaxiMasterTelemetry(odo, kmpl, odo, emptyList())
                                        taxiTelemetry = taxiTelemetry + (vehicleId to cur.copy(
                                            odometerKm = odo,
                                            fuelEfficiencyKmpl = kmpl,
                                            spareLogs = listOf(
                                                TaxiServiceEntry("sp_${System.currentTimeMillis()}", "12 Dec 2026", odo, part, cost)
                                            ) + cur.spareLogs
                                        ))
                                        viewModel.postStatusBanner("Logged $part in Taxi Master.")
                                    },
                                    onAddCorporateAccount = { name, type, contact, phone, limit ->
                                        corporateAccounts = listOf(
                                            CorporateAccountRecord("corp_${System.currentTimeMillis()}", name, type, contact, phone, limit, 0L, 0)
                                        ) + corporateAccounts
                                        viewModel.postStatusBanner("Added $name corporate account.")
                                    },
                                    onRecordCorporatePayment = { accId, amt ->
                                        corporateAccounts = corporateAccounts.map {
                                            if (it.id == accId) it.copy(outstandingCreditInr = (it.outstandingCreditInr - amt).coerceAtLeast(0L))
                                            else it
                                        }
                                        viewModel.postStatusBanner("Settled ₹$amt credit balance.")
                                    },
                                    onOpenTariffManager = { activeModal = DrawerModalType.TARIFF },
                                    onBookNewClick = { viewModel.selectTab(MainNavTab.BOOK) },
                                    onRebookRoute = { pickup, drop, pax ->
                                        rebookPreset = RebookRoutePreset(pickup, drop, pax)
                                        viewModel.selectTab(MainNavTab.BOOK)
                                    }
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }

    when (activeModal) {
        DrawerModalType.PROFILES -> Unit

        DrawerModalType.MY_BOOKINGS -> MyBookingsInvoicesDialog(
            bookings = bookings,
            activeCustomerPhone = activeCustomerPhone,
            onOpenLiveTrack = { bookingId ->
                activeModal = null
                viewModel.focusBookingOnLiveTrack(bookingId)
                viewModel.selectTab(MainNavTab.LIVE_TRACK)
            },
            onDismiss = { activeModal = null }
        )

        DrawerModalType.TARIFF -> EditableTariffDialog(
            tariffs = tariffs,
            onUpdateTariff = { t, base, km, perKm, outKm, batta, wait, airport, hill ->
                viewModel.updateTariff(t, base, km, perKm, outKm, batta, wait, airport, hill)
            },
            onDismiss = { activeModal = null }
        )

        DrawerModalType.DRIVER_DUTY -> DriverDutyManagerDialog(
            vehicles = vehicles,
            selectedDriverVehicleId = selectedDriverVehicleId,
            onSelectDriverVehicle = { viewModel.selectDriverVehicle(it) },
            onToggleDuty = { v, onDuty -> viewModel.toggleVehicleDuty(v, onDuty) },
            onDismiss = { activeModal = null }
        )

        DrawerModalType.APP_DOWNLOAD -> AppDownloadDialog(
            onShareApp = {
                activeModal = null
                shareMaxTrackApp(context)
            },
            onDismiss = { activeModal = null }
        )
        DrawerModalType.ABOUT -> AboutMaxTrackDialog(onDismiss = { activeModal = null })
        DrawerModalType.TERMS -> TermsAndConditionsDialog(onDismiss = { activeModal = null })
        DrawerModalType.PRIVACY -> PrivacyPolicyDialog(onDismiss = { activeModal = null })
        DrawerModalType.PARTNER -> JkRdPartnerDialog(onDismiss = { activeModal = null })
        null -> {}
    }
}
