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
import com.example.ui.screens.BookCabScreen
import com.example.ui.screens.ContactScreen
import com.example.ui.screens.DrawerModalType
import com.example.ui.screens.DriverDutyManagerDialog
import com.example.ui.screens.EditableTariffDialog
import com.example.ui.screens.FleetDashboardScreen
import com.example.ui.screens.LiveTrackScreen
import com.example.ui.screens.MaxTrackDrawerContent
import com.example.ui.screens.MaxTrackSplashScreen
import com.example.ui.screens.MyTripsScreen
import com.example.ui.screens.TermsAndConditionsDialog
import com.example.ui.screens.UserProfilesDialog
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

    // Monitor real Android network connectivity for offline banner & auto-reconnect sync
    LaunchedEffect(context) {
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
    val summary by viewModel.fleetSummary.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmittingBooking.collectAsStateWithLifecycle()
    val selectedDriverVehicleId by viewModel.selectedDriverVehicleId.collectAsStateWithLifecycle()
    val focusedTrackBookingId by viewModel.focusedTrackBookingId.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val bookings = (bookingsState as? DataUiState.Success)?.data.orEmpty()
    val vehicles = (vehiclesState as? DataUiState.Success)?.data.orEmpty()
    val tariffs = (tariffsState as? DataUiState.Success)?.data.orEmpty()
    val profiles = (profilesState as? DataUiState.Success)?.data.orEmpty()

    val activeDriverVehicle = remember(vehicles, selectedDriverVehicleId) {
        vehicles.firstOrNull { it.id == selectedDriverVehicleId } ?: vehicles.firstOrNull()
    }

    var activeModal by remember { mutableStateOf<DrawerModalType?>(null) }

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
        drawerContent = {
            MaxTrackDrawerContent(
                activeRole = activeRole,
                activeDriverVehicle = activeDriverVehicle,
                onOpenProfiles = {
                    scope.launch { drawerState.close() }
                    activeModal = DrawerModalType.PROFILES
                },
                onToggleLanguage = {
                    viewModel.toggleLanguage()
                },
                onOpenTariff = {
                    scope.launch { drawerState.close() }
                    activeModal = DrawerModalType.TARIFF
                },
                onToggleDriverDuty = { v, onDuty ->
                    viewModel.toggleVehicleDuty(v, onDuty)
                },
                onOpenDriverDutyPicker = {
                    scope.launch { drawerState.close() }
                    activeModal = DrawerModalType.DRIVER_DUTY
                },
                onOpenAbout = {
                    scope.launch { drawerState.close() }
                    activeModal = DrawerModalType.ABOUT
                },
                onOpenTerms = {
                    scope.launch { drawerState.close() }
                    activeModal = DrawerModalType.TERMS
                },
                onShareApp = {
                    scope.launch { drawerState.close() }
                    shareMaxTrackApp(context)
                }
            )
        }
    ) {
        MaxTrackFuturisticBackground {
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
                                activeRole = activeRole,
                                onMenuClick = { scope.launch { drawerState.open() } },
                                onProfileClick = { activeModal = DrawerModalType.PROFILES },
                                onToggleLanguage = { viewModel.toggleLanguage() },
                                onEmergencyCallClick = { dialPhoneNumber(context, "04512888777") }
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
                                    existingBookings = bookings,
                                    availableCabsCount = summary.availableVehicles,
                                    isSubmitting = isSubmitting,
                                    defaultCustomerName = "",
                                    onCreateBooking = { name, mobile, pickup, drop, type, date, epochDay, time, pax, cat, notes, onCreated ->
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
                                            onCreated = onCreated
                                        )
                                    },
                                    onNavigateToTrips = { viewModel.selectTab(MainNavTab.MY_TRIPS) },
                                    onNavigateToFleet = { viewModel.selectTab(MainNavTab.FLEET) },
                                    onNotify = { viewModel.postStatusBanner(it) }
                                )

                                MainNavTab.MY_TRIPS -> MyTripsScreen(
                                    bookings = bookings,
                                    vehicles = vehicles,
                                    onCancelBooking = { viewModel.cancelBooking(it) },
                                    onTrackTrip = { booking ->
                                        viewModel.focusBookingOnLiveTrack(booking.id)
                                        viewModel.selectTab(MainNavTab.LIVE_TRACK)
                                    },
                                    onBookNewClick = { viewModel.selectTab(MainNavTab.BOOK) }
                                )

                                MainNavTab.LIVE_TRACK -> LiveTrackScreen(
                                    vehicles = vehicles,
                                    bookings = bookings,
                                    selectedDriverVehicleId = selectedDriverVehicleId,
                                    focusedBookingId = focusedTrackBookingId,
                                    onSelectDriverVehicle = { viewModel.selectDriverVehicle(it) },
                                    onToggleVehicleDuty = { v, duty -> viewModel.toggleVehicleDuty(v, duty) },
                                    onStartTrip = { viewModel.startTrip(it) },
                                    onAdvanceTripProgress = { bk, prog, eta ->
                                        viewModel.advanceTripProgress(bk, prog, eta)
                                    },
                                    onCompleteTrip = { bk, fare -> viewModel.completeTrip(bk, fare) }
                                )

                                MainNavTab.CONTACT -> ContactScreen()

                                MainNavTab.FLEET -> FleetDashboardScreen(
                                    summary = summary,
                                    vehicles = vehicles,
                                    bookings = bookings,
                                    expansionConfig = expansionConfig,
                                    onAssignBooking = { bk, veh -> viewModel.assignCab(bk, veh) },
                                    onStartTrip = { viewModel.startTrip(it) },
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
                                    onOpenTariffManager = { activeModal = DrawerModalType.TARIFF }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    when (activeModal) {
        DrawerModalType.PROFILES -> UserProfilesDialog(
            profiles = profiles,
            initialRole = activeRole,
            onSelectRole = { viewModel.setActiveProfileRole(it) },
            onSaveProfile = { role, name, phone, email, addr, badge, vehReg, photo, notes ->
                viewModel.saveProfile(role, name, phone, email, addr, badge, vehReg, photo, notes)
            },
            onDismiss = { activeModal = null }
        )

        DrawerModalType.TARIFF -> EditableTariffDialog(
            tariffs = tariffs,
            onUpdateTariff = { t, base, km, perKm, outKm, batta, wait, airport ->
                viewModel.updateTariff(t, base, km, perKm, outKm, batta, wait, airport)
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

        DrawerModalType.ABOUT -> AboutMaxTrackDialog(onDismiss = { activeModal = null })
        DrawerModalType.TERMS -> TermsAndConditionsDialog(onDismiss = { activeModal = null })
        null -> {}
    }
}
