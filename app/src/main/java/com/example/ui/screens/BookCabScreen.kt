package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.Dp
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.ai.MaxTrackAiService
import com.example.ai.ParsedQuickBooking
import com.example.ai.TravelConsultantReply
import com.example.ai.rememberMaxTrackVoiceTts
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.foundation.verticalScroll
import com.example.data.model.AcVariant
import com.example.data.model.Booking
import com.example.data.model.BookingPaymentVerification
import com.example.data.model.BookingStatus
import com.example.data.model.BookingValidator
import com.example.data.model.DestinationCategory
import com.example.data.model.DestinationDirectory
import com.example.data.model.FleetVehicle
import com.example.data.model.OwnerPaymentMasterConfig
import com.example.data.model.OwnerPaymentMasterEngine
import com.example.data.model.OwnerPaymentMasterStore
import com.example.data.model.QuickDestinationTile
import com.example.data.model.RebookRoutePreset
import com.example.data.model.SlotAvailabilityEngine
import com.example.data.model.SlotVehicleOffer
import com.example.data.model.TariffPlan
import com.example.data.model.TollgateAnalyzer
import com.example.data.model.TollgateRemoteConfig
import com.example.data.model.TripRouteMode
import com.example.data.model.TripType
import com.example.data.model.ValidationResult
import com.example.data.model.VehicleSeatCategory
import com.example.data.model.currentEpochDay
import com.example.ui.components.TravelConsultantDialog
import com.example.ui.components.WhatsAppDispatchDialog
import com.example.ui.components.dialPhoneNumber
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MaxGoldBorder
import com.example.ui.theme.MaxGoldDeep
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.TextOffWhite
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.random.Random

private data class RouteSuggestionEntry(
    val id: String,
    val label: String,
    val subTa: String,
    val subEn: String,
    val routeMode: TripRouteMode? = null
)

private val LOCAL_DINDIGUL_HUBS = listOf(
    RouteSuggestionEntry("hub_dgl_bus", "Dindigul Bus Stand", "திண்டுக்கல் பேருந்து நிலையம்", "Dindigul Main Bus Stand"),
    RouteSuggestionEntry("hub_dgl_rly", "Dindigul Railway Junction", "திண்டுக்கல் ரயில் நிலையம்", "Dindigul Railway Station"),
    RouteSuggestionEntry("hub_dgl_coll", "Dindigul Collectorate", "மாவட்ட ஆட்சியர் அலுவலகம்", "Dindigul Collectorate"),
    RouteSuggestionEntry("hub_dgl_fort", "Dindigul Rockfort", "திண்டுக்கல் மலைக்கோட்டை", "Dindigul Rockfort"),
    RouteSuggestionEntry("hub_chinnalapatti", "Chinnalapatti", "சின்னாளபட்டி", "Chinnalapatti Handloom Town"),
    RouteSuggestionEntry("hub_oddanchatram", "Oddanchatram", "ஒட்டன்சத்திரம்", "Oddanchatram Hub"),
    RouteSuggestionEntry("hub_natham", "Natham", "நத்தம்", "Natham Town")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookCabScreen(
    tariffs: List<TariffPlan>,
    vehicles: List<FleetVehicle>,
    existingBookings: List<Booking>,
    availableCabsCount: Int,
    isSubmitting: Boolean,
    defaultCustomerName: String,
    onCreateBooking: (
        customerName: String,
        customerMobile: String,
        pickupLocation: String,
        dropLocation: String,
        tripType: TripType,
        journeyDate: String,
        journeyDateEpochDay: Long,
        pickupTime: String,
        passengerCount: Long,
        vehicleCategory: VehicleSeatCategory,
        notes: String,
        estimatedDistanceKm: Double,
        estimatedFareInr: Long,
        selectedVehicle: FleetVehicle,
        onCreated: (String) -> Unit
    ) -> Unit,
    onReassignFallback: (Booking, FleetVehicle, String) -> Unit,
    onNavigateToTrips: () -> Unit,
    onNavigateToTrack: (String?) -> Unit,
    onNavigateToTour: () -> Unit = {},
    onNavigateToFleet: () -> Unit,
    onNotify: (String) -> Unit,
    rebookPreset: RebookRoutePreset? = null,
    onConsumeRebookPreset: () -> Unit = {},
    tollgateConfig: TollgateRemoteConfig = TollgateAnalyzer.getActiveConfig(),
    paymentConfig: OwnerPaymentMasterConfig = OwnerPaymentMasterStore.activeConfigFlow.value,
    paymentVerifications: Map<String, BookingPaymentVerification> = emptyMap(),
    onVerifyBookingAdvance: (bookingRef: String, advanceAmountInr: Int, utrRef: String) -> Unit = { _, _, _ -> },
    defaultCustomerMobile: String = "",
    defaultSavedPickup: String = ""
) {
    val strings = LocalAppStrings.current
    val isTa = strings.language == AppLanguage.TA
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentStep by remember { mutableIntStateOf(1) }

    // Page 1: Trip Blueprint state
    var pickupLocation by remember {
        mutableStateOf(defaultSavedPickup.trim().ifBlank { "" })
    }
    var dropLocation by remember { mutableStateOf("") }
    var journeyDateEpochDay by remember { mutableLongStateOf(currentEpochDay()) }
    var journeyDateLabel by remember { mutableStateOf(formatEpochDayToDate(journeyDateEpochDay)) }
    var pickupTime by remember { mutableStateOf(currentTime12hString()) }
    var routeMode by remember { mutableStateOf(TripRouteMode.ONE_WAY) }
    var passengerCount by remember { mutableIntStateOf(4) }
    var hasSightseeingHalt by remember { mutableStateOf(false) }
    var locatingGps by remember { mutableStateOf(false) }
    var gpsStatusNote by remember { mutableStateOf<String?>(null) }
    var selectedQuickTile by remember { mutableStateOf<QuickDestinationTile?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDropPinDialog by remember { mutableStateOf(false) }

    // Bilingual AI Travel & Fleet Consultant + Voice TTS state
    val (ttsController, ttsSpeaking) = rememberMaxTrackVoiceTts()
    var aiParsedBanner by remember { mutableStateOf<ParsedQuickBooking?>(null) }
    var aiConsultantReply by remember { mutableStateOf<TravelConsultantReply?>(null) }
    var showConsultantDialog by remember { mutableStateOf(false) }
    var voiceModeEnabled by remember { mutableStateOf(false) }

    // Page 2: Car & AC/Non-AC state
    var selectedVehicleId by remember { mutableStateOf("") }
    var acVariantByVehicle by remember { mutableStateOf<Map<String, AcVariant>>(emptyMap()) }
    var aiCarAdvice by remember { mutableStateOf<Pair<String, String>?>(null) }
    var loadingCarAdvice by remember { mutableStateOf(false) }

    // Page 3: Inline OTP + Confirmation + 60s Auto-Fallback state
    var customerName by remember { mutableStateOf(defaultCustomerName) }
    var customerMobile by remember { mutableStateOf(defaultCustomerMobile) }
    var otpSent by remember { mutableStateOf(false) }
    var generatedOtp by remember { mutableStateOf("") }
    var enteredOtp by remember { mutableStateOf("") }
    var otpError by remember { mutableStateOf<String?>(null) }
    var stepError by remember { mutableStateOf<String?>(null) }
    var advancePaidToggle by remember { mutableStateOf(false) }
    var utrRefInput by remember { mutableStateOf("") }
    var confirmedState by remember { mutableStateOf<ConfirmedDispatchUiState?>(null) }
    var showWhatsAppDialog by remember { mutableStateOf(false) }

    LaunchedEffect(defaultCustomerName, defaultCustomerMobile, defaultSavedPickup) {
        if (defaultCustomerName.isNotBlank() && customerName.isBlank()) {
            customerName = defaultCustomerName
        }
        if (defaultCustomerMobile.isNotBlank() && customerMobile.isBlank()) {
            customerMobile = defaultCustomerMobile
        }
        if (defaultSavedPickup.isNotBlank() && pickupLocation == "Dindigul Bus Stand") {
            pickupLocation = defaultSavedPickup.trim()
        }
    }

    LaunchedEffect(rebookPreset?.token) {
        if (rebookPreset != null) {
            pickupLocation = rebookPreset.pickup
            dropLocation = rebookPreset.drop
            passengerCount = rebookPreset.passengers.coerceIn(1, 16)
            advancePaidToggle = false
            utrRefInput = ""
            confirmedState = null
            currentStep = 1
            onConsumeRebookPreset()
        }
    }

    val tripType = remember(pickupLocation, dropLocation) {
        SlotAvailabilityEngine.inferTripTypeFromRoute(pickupLocation, dropLocation)
    }

    val slotResult = remember(
        vehicles,
        existingBookings,
        tariffs,
        pickupLocation,
        dropLocation,
        tripType,
        routeMode,
        journeyDateEpochDay,
        pickupTime,
        passengerCount,
        hasSightseeingHalt,
        tollgateConfig
    ) {
        SlotAvailabilityEngine.evaluateFleetSlotAvailability(
            vehicles = vehicles,
            existingBookings = existingBookings,
            tariffs = tariffs,
            pickup = pickupLocation,
            drop = dropLocation,
            tripType = tripType,
            routeMode = routeMode,
            journeyDateEpochDay = journeyDateEpochDay,
            pickupTime12h = pickupTime,
            passengerCount = passengerCount,
            hasSightseeingHalt = hasSightseeingHalt,
            tollgateConfig = tollgateConfig
        )
    }

    LaunchedEffect(slotResult.activeOffers) {
        if (slotResult.activeOffers.isEmpty()) {
            selectedVehicleId = ""
        } else if (slotResult.activeOffers.none { it.vehicle.id == selectedVehicleId }) {
            selectedVehicleId = slotResult.activeOffers.first().vehicle.id
        }
    }

    val selectedOffer: SlotVehicleOffer? = remember(slotResult.activeOffers, selectedVehicleId) {
        slotResult.activeOffers.firstOrNull { it.vehicle.id == selectedVehicleId }
            ?: slotResult.activeOffers.firstOrNull()
    }
    val selectedAcVariant = selectedOffer?.let { acVariantByVehicle[it.vehicle.id] ?: AcVariant.AC } ?: AcVariant.AC
    val selectedFinalFare = selectedOffer?.let {
        if (selectedAcVariant == AcVariant.AC) it.acFareInr else it.nonAcFareInr
    } ?: 0L
    val isOtpVerified = otpSent && enteredOtp.length == 4 && enteredOtp == generatedOtp

    // --- 1-Tap GPS "Use My Current Location" (FusedLocationProvider + OSM Nominatim) ---
    @SuppressLint("MissingPermission")
    fun fetchGpsPickup() {
        locatingGps = true
        gpsStatusNote = null
        val fused = LocationServices.getFusedLocationProviderClient(context)
        fused.lastLocation
            .addOnSuccessListener { loc ->
                val lat = loc?.latitude ?: 10.3624
                val lng = loc?.longitude ?: 77.9752
                scope.launch {
                    val label = SlotAvailabilityEngine.reverseGeocodeNominatim(lat, lng)
                    pickupLocation = label
                    gpsStatusNote = if (loc != null) "Live GPS: $label" else "Dindigul Hub: $label"
                    locatingGps = false
                    onNotify(if (isTa) "GPS இடம் அமைக்கப்பட்டது: $label" else "Pickup set via GPS: $label")
                }
            }
            .addOnFailureListener {
                scope.launch {
                    val label = SlotAvailabilityEngine.reverseGeocodeNominatim(10.3624, 77.9752)
                    pickupLocation = label
                    gpsStatusNote = "Dindigul Hub: $label"
                    locatingGps = false
                }
            }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchGpsPickup()
        } else {
            scope.launch {
                val label = SlotAvailabilityEngine.reverseGeocodeNominatim(10.3624, 77.9752)
                pickupLocation = label
                gpsStatusNote = "Dindigul Center: $label"
                locatingGps = false
            }
        }
    }

    fun requestCurrentLocation() {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            fetchGpsPickup()
        } else {
            locatingGps = true
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    // --- Apply Conversational Consultant Reply into Tab 1 Wizard ---
    fun applyConsultantReply(reply: TravelConsultantReply, goToStep2: Boolean) {
        val parsed = reply.extractedBooking
        pickupLocation = parsed.pickup
        dropLocation = parsed.drop
        journeyDateEpochDay = parsed.journeyDateEpochDay
        journeyDateLabel = parsed.journeyDateLabel
        pickupTime = parsed.pickupTime
        routeMode = parsed.routeMode
        passengerCount = parsed.passengers.toInt().coerceIn(1, 16)
        hasSightseeingHalt = parsed.hasSightseeingHalt
        if (reply.recommendedVehicleId.isNotBlank()) {
            selectedVehicleId = reply.recommendedVehicleId
            acVariantByVehicle = acVariantByVehicle + (reply.recommendedVehicleId to reply.fareBreakdown.acVariant)
        }
        aiParsedBanner = parsed
        aiConsultantReply = reply
        if (goToStep2) {
            stepError = null
            currentStep = 2
        }
    }

    // --- Bilingual AI Travel & Fleet Consultant (Android Voice RecognizerIntent + TTS) ---
    fun runAiConcierge(overrideText: String, fromVoice: Boolean = false) {
        val query = overrideText.trim()
        if (query.isEmpty()) return
        scope.launch {
            stepError = null
            val reply = MaxTrackAiService.consultTravelAndFleet(
                query = query,
                uiLanguage = strings.language,
                vehicles = vehicles,
                existingBookings = existingBookings,
                tariffs = tariffs,
                tollgateConfig = tollgateConfig
            )
            applyConsultantReply(reply, goToStep2 = false)
            if (fromVoice || voiceModeEnabled) {
                ttsController.speak(reply.spokenScript, reply.detectedLanguage)
            }
            onNotify(reply.extractedBooking.summaryText)
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                runAiConcierge(spoken, fromVoice = true)
            }
        }
    }

    fun launchBilingualVoice() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isTa) "ta-IN" else "en-IN")
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (isTa) "உங்கள் பயண விவரத்தை தமிழில் சொல்லுங்கள்..." else "Speak your trip in Tamil or English..."
            )
        }
        if (intent.resolveActivity(context.packageManager) == null) {
            showConsultantDialog = true
            return
        }
        runCatching {
            voiceLauncher.launch(intent)
        }.onFailure {
            showConsultantDialog = true
        }
    }

    // --- 60-Second Auto-Fallback Engine ---
    fun triggerAutoFallback(reason: String) {
        val current = confirmedState ?: return
        if (current.dispatchStatus != DispatchAlertStatus.AWAITING_ACCEPT) return
        val nextDeclined = current.declinedVehicleIds + current.assignedVehicle.id

        val refreshed = SlotAvailabilityEngine.evaluateFleetSlotAvailability(
            vehicles = vehicles,
            existingBookings = existingBookings.filter { it.bookingRef != current.booking.bookingRef },
            tariffs = tariffs,
            pickup = current.booking.pickupLocation,
            drop = current.booking.dropLocation,
            tripType = current.booking.resolvedTripType(),
            routeMode = current.routeMode,
            journeyDateEpochDay = current.booking.journeyDateEpochDay,
            pickupTime12h = current.booking.pickupTime,
            passengerCount = current.booking.passengerCount.toInt(),
            hasSightseeingHalt = hasSightseeingHalt,
            excludedVehicleIds = nextDeclined
        )

        val nextOffer = refreshed.activeOffers.firstOrNull {
            it.seatCategory.name == current.booking.vehicleCategory
        } ?: refreshed.activeOffers.firstOrNull()

        if (nextOffer == null) {
            val msg = "${current.assignedVehicle.modelName} (${current.assignedVehicle.regNumber}) $reason — escalated to 24x7 Dindigul Desk."
            confirmedState = current.copy(
                dispatchStatus = DispatchAlertStatus.NO_FALLBACK,
                declinedVehicleIds = nextDeclined,
                fallbackHistory = current.fallbackHistory + msg
            )
            onNotify(msg)
            return
        }

        val nextVeh = nextOffer.vehicle
        val liveBooking = existingBookings.firstOrNull { it.bookingRef == current.booking.bookingRef } ?: current.booking
        val nextFare = if (current.acVariant == AcVariant.AC) nextOffer.acFareInr else nextOffer.nonAcFareInr
        val note = "$reason: ${current.assignedVehicle.modelName} (${current.assignedVehicle.regNumber}) released → reassigned to ${nextVeh.modelName} (${nextVeh.regNumber}, ${nextVeh.driverName})."

        onReassignFallback(liveBooking, nextVeh, note)

        confirmedState = current.copy(
            booking = liveBooking.copy(
                status = BookingStatus.ASSIGNED.name,
                assignedVehicleId = nextVeh.id,
                assignedVehicleReg = nextVeh.regNumber,
                assignedDriverName = nextVeh.driverName,
                assignedDriverMobile = nextVeh.driverMobile
            ),
            assignedVehicle = nextVeh,
            fareInr = nextFare,
            dispatchStatus = DispatchAlertStatus.AWAITING_ACCEPT,
            remainingSec = 60,
            declinedVehicleIds = nextDeclined,
            fallbackHistory = current.fallbackHistory + note
        )
    }

    LaunchedEffect(confirmedState?.dispatchStatus, confirmedState?.remainingSec) {
        val current = confirmedState ?: return@LaunchedEffect
        if (current.dispatchStatus != DispatchAlertStatus.AWAITING_ACCEPT) return@LaunchedEffect
        if (current.remainingSec <= 0) {
            triggerAutoFallback("60s auto-fallback")
        } else {
            delay(1000L)
            confirmedState = confirmedState?.let { st ->
                if (st.dispatchStatus == DispatchAlertStatus.AWAITING_ACCEPT) {
                    st.copy(remainingSec = (st.remainingSec - 1).coerceAtLeast(0))
                } else st
            }
        }
    }

    // --- Main Zero-Scroll 3-Step Viewport Container ---
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .testTag("book_cab_wizard"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Inline Error Banner
            if (!stepError.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = StatusRedBg,
                    border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stepError.orEmpty(), color = TextPureWhite, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { stepError = null }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = TextPureWhite, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            // Animated 3-Page Stage (fits viewport without scrolling Page 1 or Page 3)
            Box(modifier = Modifier.weight(1f)) {
                val activeConfirmed = confirmedState
                if (activeConfirmed != null) {
                    val liveConfirmedBooking = existingBookings.firstOrNull {
                        it.bookingRef == activeConfirmed.booking.bookingRef
                    } ?: activeConfirmed.booking
                    BookCabConfirmedDispatchContent(
                        isTa = isTa,
                        state = activeConfirmed,
                        liveBooking = liveConfirmedBooking,
                        paymentConfig = paymentConfig,
                        paymentVerifications = paymentVerifications,
                        onVerifyAdvance = { ref, advAmt ->
                            onVerifyBookingAdvance(ref, advAmt, "")
                        },
                        onAcceptDispatch = {
                            confirmedState = activeConfirmed.copy(dispatchStatus = DispatchAlertStatus.ACCEPTED)
                            onNotify("Driver ${activeConfirmed.assignedVehicle.driverName} (${activeConfirmed.assignedVehicle.regNumber}) accepted dispatch!")
                        },
                        onMarkUnavailable = { triggerAutoFallback("Driver unavailable") },
                        onLiveTrack = { onNavigateToTrack(activeConfirmed.booking.id) },
                        onOpenWhatsApp = { showWhatsAppDialog = true },
                        onViewTrips = onNavigateToTrips,
                        onNewBooking = {
                            confirmedState = null
                            otpSent = false
                            generatedOtp = ""
                            enteredOtp = ""
                            otpError = null
                            stepError = null
                            aiCarAdvice = null
                            advancePaidToggle = false
                            utrRefInput = ""
                            currentStep = 1
                        },
                        onOpenFleet = onNavigateToFleet
                    )
                } else {
                    AnimatedContent(targetState = currentStep, label = "wizard_step") { step ->
                        when (step) {
                            1 -> Step1TripBlueprint(
                                isTa = isTa,
                                aiParsedBanner = aiParsedBanner,
                                aiConsultantReply = aiConsultantReply,
                                ttsSpeaking = ttsSpeaking,
                                onOpenConsultant = { showConsultantDialog = true },
                                onSpeakConsultantReply = {
                                    val reply = aiConsultantReply
                                    if (reply != null) {
                                        if (ttsSpeaking) {
                                            ttsController.stop()
                                        } else {
                                            ttsController.speak(reply.spokenScript, reply.detectedLanguage)
                                        }
                                    }
                                },
                                onDismissAiBanner = {
                                    aiParsedBanner = null
                                    aiConsultantReply = null
                                    ttsController.stop()
                                },
                                onLaunchVoice = { launchBilingualVoice() },
                                onOpenDropPinSelector = { showDropPinDialog = true },
                                pickupLocation = pickupLocation,
                                onPickupChange = { pickupLocation = it },
                                dropLocation = dropLocation,
                                onDropChange = { dropLocation = it },
                                locatingGps = locatingGps,
                                gpsStatusNote = gpsStatusNote,
                                onUseMyLocation = { requestCurrentLocation() },
                                onSwapLocations = {
                                    val tmp = pickupLocation
                                    pickupLocation = dropLocation
                                    dropLocation = tmp
                                },
                                journeyDateLabel = journeyDateLabel,
                                onOpenDatePicker = { showDatePicker = true },
                                pickupTime = pickupTime,
                                onOpenTimePicker = { showTimePicker = true },
                                routeMode = routeMode,
                                onRouteModeChange = { routeMode = it },
                                passengerCount = passengerCount,
                                onPassengerCountChange = { passengerCount = it },
                                onProceedToStep2 = {
                                    stepError = null
                                    if (pickupLocation.trim().length < 2) {
                                        stepError = strings.errPickupRequired
                                    } else if (dropLocation.trim().length < 2) {
                                        stepError = strings.errDropRequired
                                    } else if (pickupLocation.trim().equals(dropLocation.trim(), ignoreCase = true)) {
                                        stepError = strings.errSamePickupDrop
                                    } else if (journeyDateEpochDay < currentEpochDay()) {
                                        stepError = strings.errPastDate
                                    } else {
                                        aiCarAdvice = null
                                        currentStep = 2
                                    }
                                },
                                tariffs = tariffs,
                                tollgateConfig = tollgateConfig,
                                selectedQuickTile = selectedQuickTile,
                                onSelectQuickTile = { tile ->
                                    if (tile.isMoreTile) {
                                        onNavigateToTour()
                                    } else {
                                        val currentPickup = pickupLocation.trim().ifBlank { "Dindigul Bus Stand" }
                                        pickupLocation = currentPickup
                                        dropLocation = tile.dropLocation
                                        routeMode = tile.routeMode
                                        selectedQuickTile = tile
                                        stepError = null
                                    }
                                }
                            )

                            2 -> Step2LiveCarsDeck(
                                isTa = isTa,
                                pickupLocation = pickupLocation,
                                dropLocation = dropLocation,
                                journeyDateLabel = journeyDateLabel,
                                routeMode = routeMode,
                                passengerCount = passengerCount,
                                slotResult = slotResult,
                                selectedOffer = selectedOffer,
                                acVariantByVehicle = acVariantByVehicle,
                                aiCarAdvice = aiCarAdvice,
                                loadingCarAdvice = loadingCarAdvice,
                                onSelectVehicle = { selectedVehicleId = it },
                                onToggleAcVariant = { vehId, variant ->
                                    selectedVehicleId = vehId
                                    acVariantByVehicle = acVariantByVehicle + (vehId to variant)
                                },
                                onAskAiAboutCars = {
                                    scope.launch {
                                        loadingCarAdvice = true
                                        aiCarAdvice = MaxTrackAiService.explainAvailableCars(
                                            offers = slotResult.activeOffers,
                                            pickup = pickupLocation,
                                            drop = dropLocation,
                                            routeMode = routeMode,
                                            passengers = passengerCount,
                                            durationLabel = slotResult.duration.formattedDuration,
                                            language = strings.language
                                        )
                                        loadingCarAdvice = false
                                    }
                                },
                                onDismissAiAdvice = { aiCarAdvice = null },
                                onShiftOneHour = {
                                    val mins = SlotAvailabilityEngine.parseTime12hToMinutes(pickupTime)
                                    pickupTime = SlotAvailabilityEngine.formatMinutesTo12h(mins + 60)
                                },
                                onBack = { currentStep = 1 },
                                onProceedToStep3 = {
                                    if (selectedOffer == null) {
                                        stepError = if (isTa) "ஒரு தயார் காரை தேர்ந்தெடுக்கவும்." else "Please select an available vehicle."
                                    } else {
                                        stepError = null
                                        currentStep = 3
                                    }
                                }
                            )

                            else -> if (selectedOffer != null) {
                                val step3AdvanceBreakdown = remember(selectedFinalFare, paymentConfig) {
                                    OwnerPaymentMasterEngine.computeAdvanceBreakdown(
                                        selectedFinalFare.toInt(),
                                        paymentConfig
                                    )
                                }
                                BookCabStep3ConfirmContent(
                                    isTa = isTa,
                                    pickupLocation = pickupLocation,
                                    dropLocation = dropLocation,
                                    journeyDateLabel = journeyDateLabel,
                                    pickupTime = pickupTime,
                                    durationFormatted = slotResult.duration.formattedDuration,
                                    billedDistanceKm = slotResult.duration.billedDistanceKm,
                                    routeMode = routeMode,
                                    passengerCount = passengerCount,
                                    selectedOffer = selectedOffer,
                                    selectedAcVariant = selectedAcVariant,
                                    finalFareInr = selectedFinalFare,
                                    paymentConfig = paymentConfig,
                                    advanceBreakdown = step3AdvanceBreakdown,
                                    advancePaidToggle = advancePaidToggle,
                                    onToggleAdvancePaid = { advancePaidToggle = !advancePaidToggle },
                                    utrRefInput = utrRefInput,
                                    onUtrRefChange = { utrRefInput = it },
                                    customerName = customerName,
                                    onCustomerNameChange = { customerName = it },
                                    customerMobile = customerMobile,
                                    onCustomerMobileChange = {
                                        customerMobile = it
                                        otpError = null
                                        if (otpSent) {
                                            otpSent = false
                                            enteredOtp = ""
                                        }
                                    },
                                    otpSent = otpSent,
                                    generatedOtp = generatedOtp,
                                    enteredOtp = enteredOtp,
                                    onEnteredOtpChange = {
                                        enteredOtp = it
                                        otpError = null
                                    },
                                    otpError = otpError,
                                    isOtpVerified = isOtpVerified,
                                    isSubmitting = isSubmitting,
                                    onGetOtp = {
                                        otpError = null
                                        if (!BookingValidator.isValidMobile(customerMobile)) {
                                            otpError = strings.errInvalidMobile
                                        } else {
                                            val code = Random.nextInt(1000, 10000).toString()
                                            generatedOtp = code
                                            enteredOtp = ""
                                            otpSent = true
                                            onNotify(if (isTa) "OTP $code அனுப்பப்பட்டது." else "4-digit OTP $code sent to $customerMobile.")
                                        }
                                    },
                                    onBack = { currentStep = 2 },
                                    onConfirmBooking = {
                                        val cleanMobile = customerMobile.filter { it.isDigit() }
                                        if (cleanMobile.length < 10) {
                                            stepError = if (isTa) "சரியான 10 இலக்க மொபைல் எண்ணை உள்ளிடவும்." else "Enter a valid 10-digit mobile number."
                                            return@BookCabStep3ConfirmContent
                                        }
                                        val finalName = customerName.trim().ifBlank { "MAX TRACK Guest" }
                                        val validation = BookingValidator.validateBookingInput(
                                            customerName = finalName,
                                            customerMobile = cleanMobile,
                                            pickupLocation = pickupLocation,
                                            dropLocation = dropLocation,
                                            journeyDateEpochDay = journeyDateEpochDay,
                                            todayEpochDay = currentEpochDay(),
                                            pickupTime = pickupTime,
                                            passengerCount = passengerCount.toLong(),
                                            existingBookings = existingBookings
                                        )
                                        if (validation is ValidationResult.Invalid) {
                                            stepError = validation.message
                                            return@BookCabStep3ConfirmContent
                                        }
                                        val paymentTag = OwnerPaymentMasterEngine.buildAdvancePaymentTag(
                                            paid = true,
                                            advanceAmountInr = selectedFinalFare.toInt(),
                                            utrRef = ""
                                        )
                                        val notes = SlotAvailabilityEngine.buildWizardNotes(
                                            routeMode = routeMode,
                                            acVariant = selectedAcVariant,
                                            durationMinutes = slotResult.duration.totalMinutes,
                                            selectedModel = selectedOffer.vehicle.modelName,
                                            otpVerified = true,
                                            extraNotes = if (hasSightseeingHalt) "Sightseeing/Temple halt" else "",
                                            paymentTag = paymentTag
                                        )
                                        onCreateBooking(
                                            finalName,
                                            cleanMobile,
                                            pickupLocation.trim(),
                                            dropLocation.trim(),
                                            tripType,
                                            journeyDateLabel,
                                            journeyDateEpochDay,
                                            pickupTime,
                                            passengerCount.toLong(),
                                            selectedOffer.seatCategory,
                                            notes,
                                            slotResult.duration.billedDistanceKm.toDouble(),
                                            selectedFinalFare,
                                            selectedOffer.vehicle
                                        ) { refCode ->
                                            onVerifyBookingAdvance(
                                                refCode,
                                                selectedFinalFare.toInt(),
                                                ""
                                            )
                                            val confirmedBooking = Booking(
                                                id = "bkg_${refCode.lowercase()}",
                                                workspaceId = selectedOffer.vehicle.workspaceId,
                                                bookingRef = refCode,
                                                customerName = finalName,
                                                customerMobile = BookingValidator.normalizePhoneDigits(customerMobile),
                                                pickupLocation = pickupLocation.trim(),
                                                dropLocation = dropLocation.trim(),
                                                tripType = tripType.name,
                                                journeyDate = journeyDateLabel,
                                                journeyDateEpochDay = journeyDateEpochDay,
                                                pickupTime = pickupTime,
                                                passengerCount = passengerCount.toLong(),
                                                vehicleCategory = selectedOffer.seatCategory.name,
                                                status = BookingStatus.ASSIGNED.name,
                                                assignedVehicleId = selectedOffer.vehicle.id,
                                                assignedVehicleReg = selectedOffer.vehicle.regNumber,
                                                assignedDriverName = selectedOffer.vehicle.driverName,
                                                assignedDriverMobile = selectedOffer.vehicle.driverMobile,
                                                estimatedDistanceKm = slotResult.duration.billedDistanceKm.toDouble(),
                                                estimatedFareInr = selectedFinalFare,
                                                notes = notes
                                            )
                                            confirmedState = ConfirmedDispatchUiState(
                                                booking = confirmedBooking,
                                                assignedVehicle = selectedOffer.vehicle,
                                                acVariant = selectedAcVariant,
                                                routeMode = routeMode,
                                                fareInr = selectedFinalFare
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Native M3 Date Picker Dialog
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = journeyDateEpochDay * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val day = millis / 86_400_000L
                        journeyDateEpochDay = day
                        journeyDateLabel = formatEpochDayToDate(day)
                    }
                    showDatePicker = false
                }) { Text("OK", color = MaxGold, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel", color = TextSilverBlue) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Native M3 Time Picker Dialog
    if (showTimePicker) {
        val mins = SlotAvailabilityEngine.parseTime12hToMinutes(pickupTime)
        val timeState = rememberTimePickerState(initialHour = mins / 60, initialMinute = mins % 60, is24Hour = false)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = GlassSurface,
            title = { Text(if (isTa) "பயண நேரம்" else "Select Pickup Time", color = MaxGold, fontWeight = FontWeight.Bold) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    pickupTime = SlotAvailabilityEngine.formatMinutesTo12h(timeState.hour * 60 + timeState.minute)
                    showTimePicker = false
                }) { Text("OK", color = MaxGold, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel", color = TextSilverBlue) }
            }
        )
    }

    if (showWhatsAppDialog && confirmedState != null) {
        val liveBooking = existingBookings.firstOrNull { it.bookingRef == confirmedState!!.booking.bookingRef }
            ?: confirmedState!!.booking
        WhatsAppDispatchDialog(
            booking = liveBooking,
            vehicles = vehicles,
            onDismiss = { showWhatsAppDialog = false }
        )
    }

    if (showConsultantDialog) {
        TravelConsultantDialog(
            vehicles = vehicles,
            existingBookings = existingBookings,
            tariffs = tariffs,
            initialReply = aiConsultantReply,
            voiceModeEnabled = voiceModeEnabled,
            ttsController = ttsController,
            ttsSpeaking = ttsSpeaking,
            tollgateConfig = tollgateConfig,
            onToggleVoiceMode = { enabled ->
                voiceModeEnabled = enabled
                if (!enabled) ttsController.stop()
            },
            onAutoFillWizard = { reply, goToStep2 ->
                applyConsultantReply(reply, goToStep2 = goToStep2)
                if (goToStep2) {
                    showConsultantDialog = false
                }
            },
            onConfirmAndDispatch = { reply, name, mobile, onDispatched ->
                applyConsultantReply(reply, goToStep2 = false)
                customerName = name
                customerMobile = mobile
                val parsed = reply.extractedBooking
                val targetVehicle = vehicles.firstOrNull { it.id == reply.recommendedVehicleId }
                    ?: selectedOffer?.vehicle
                    ?: vehicles.firstOrNull()
                if (targetVehicle == null) {
                    onNotify(
                        if (reply.detectedLanguage == AppLanguage.TA) {
                            "பயண விவரங்கள் தானாக நிரப்பப்பட்டது — படி 2-இல் காரைத் தேர்ந்தெடுக்கவும்."
                        } else {
                            "Trip details auto-filled — please select a vehicle on Step 2."
                        }
                    )
                    showConsultantDialog = false
                    currentStep = 2
                    return@TravelConsultantDialog
                }
                val notes = SlotAvailabilityEngine.buildWizardNotes(
                    routeMode = parsed.routeMode,
                    acVariant = reply.fareBreakdown.acVariant,
                    durationMinutes = reply.fareBreakdown.tripDays * 480,
                    selectedModel = targetVehicle.modelName,
                    otpVerified = false,
                    extraNotes = "AI Consultant (${reply.fareBreakdown.tripDays}d • ${reply.ttsLocaleCode}) • ${reply.fareBreakdown.tariffRuleLabel}"
                )
                onCreateBooking(
                    name,
                    mobile,
                    parsed.pickup,
                    parsed.drop,
                    parsed.tripType,
                    parsed.journeyDateLabel,
                    parsed.journeyDateEpochDay,
                    parsed.pickupTime,
                    parsed.passengers,
                    parsed.vehicleCategory,
                    notes,
                    reply.fareBreakdown.billedKm.toDouble(),
                    reply.fareBreakdown.totalEstimatedFareInr,
                    targetVehicle
                ) { refCode ->
                    val confirmedBooking = Booking(
                        id = "bkg_${refCode.lowercase()}",
                        workspaceId = targetVehicle.workspaceId,
                        bookingRef = refCode,
                        customerName = name,
                        customerMobile = BookingValidator.normalizePhoneDigits(mobile),
                        pickupLocation = parsed.pickup,
                        dropLocation = parsed.drop,
                        tripType = parsed.tripType.name,
                        journeyDate = parsed.journeyDateLabel,
                        journeyDateEpochDay = parsed.journeyDateEpochDay,
                        pickupTime = parsed.pickupTime,
                        passengerCount = parsed.passengers,
                        vehicleCategory = parsed.vehicleCategory.name,
                        status = BookingStatus.ASSIGNED.name,
                        assignedVehicleId = targetVehicle.id,
                        assignedVehicleReg = targetVehicle.regNumber,
                        assignedDriverName = targetVehicle.driverName,
                        assignedDriverMobile = targetVehicle.driverMobile,
                        estimatedDistanceKm = reply.fareBreakdown.billedKm.toDouble(),
                        estimatedFareInr = reply.fareBreakdown.totalEstimatedFareInr,
                        notes = notes
                    )
                    confirmedState = ConfirmedDispatchUiState(
                        booking = confirmedBooking,
                        assignedVehicle = targetVehicle,
                        acVariant = reply.fareBreakdown.acVariant,
                        routeMode = parsed.routeMode,
                        fareInr = reply.fareBreakdown.totalEstimatedFareInr
                    )
                    onDispatched(refCode)
                    onNotify(
                        if (reply.detectedLanguage == AppLanguage.TA) {
                            "AI பயண முன்பதிவு $refCode Fleet-இல் சேர்க்கப்பட்டது!"
                        } else {
                            "AI Consultant booking $refCode dispatched to Fleet!"
                        }
                    )
                }
            },
            onDismiss = { showConsultantDialog = false }
        )
    }

    if (showDropPinDialog) {
        DropPinSelectorDialog(
            isTa = isTa,
            onSelectDestination = { label, mode ->
                dropLocation = label
                if (mode != null) routeMode = mode
                showDropPinDialog = false
                onNotify(if (isTa) "செல்லும் இடம் அமைக்கப்பட்டது: $label" else "Drop selected: $label")
            },
            onBrowseFullDirectory = {
                showDropPinDialog = false
                onNavigateToTour()
            },
            onDismiss = { showDropPinDialog = false }
        )
    }
}

@Composable
private fun Step1TripBlueprint(
    isTa: Boolean,
    aiParsedBanner: ParsedQuickBooking?,
    aiConsultantReply: TravelConsultantReply?,
    ttsSpeaking: Boolean,
    onOpenConsultant: () -> Unit,
    onSpeakConsultantReply: () -> Unit,
    onDismissAiBanner: () -> Unit,
    onLaunchVoice: () -> Unit,
    onOpenDropPinSelector: () -> Unit,
    pickupLocation: String,
    onPickupChange: (String) -> Unit,
    dropLocation: String,
    onDropChange: (String) -> Unit,
    locatingGps: Boolean,
    gpsStatusNote: String?,
    onUseMyLocation: () -> Unit,
    onSwapLocations: () -> Unit,
    journeyDateLabel: String,
    onOpenDatePicker: () -> Unit,
    pickupTime: String,
    onOpenTimePicker: () -> Unit,
    routeMode: TripRouteMode,
    onRouteModeChange: (TripRouteMode) -> Unit,
    passengerCount: Int,
    onPassengerCountChange: (Int) -> Unit,
    onProceedToStep2: () -> Unit,
    tariffs: List<TariffPlan>,
    tollgateConfig: TollgateRemoteConfig = TollgateAnalyzer.getActiveConfig(),
    selectedQuickTile: QuickDestinationTile?,
    onSelectQuickTile: (QuickDestinationTile) -> Unit
) {
    val allSuggestions = remember {
        val quick = DestinationDirectory.quickTiles.filter { !it.isMoreTile }.map {
            RouteSuggestionEntry(
                id = it.id,
                label = it.dropLocation,
                subTa = "${it.titleTa} • ${it.oneWayKm} கி.மீ",
                subEn = "${it.titleEn} • ${it.oneWayKm} km",
                routeMode = it.routeMode
            )
        }
        val dir = DestinationDirectory.allDestinations.map {
            RouteSuggestionEntry(
                id = it.id,
                label = it.dropLocation,
                subTa = "${it.nameTa} • ${it.oneWayKm} கி.மீ",
                subEn = "${it.nameEn} • ${it.oneWayKm} km",
                routeMode = it.routeMode
            )
        }
        (quick + LOCAL_DINDIGUL_HUBS + dir).distinctBy { it.label.lowercase() }
    }
    var activeSuggestionField by remember { mutableStateOf<String?>(null) }
    val pickupSuggestions = remember(activeSuggestionField, pickupLocation) {
        if (activeSuggestionField != "pickup") emptyList()
        else {
            val q = pickupLocation.trim().lowercase()
            allSuggestions.filter {
                q.isEmpty() || it.label.lowercase().contains(q) || it.subTa.lowercase().contains(q) || it.subEn.lowercase().contains(q)
            }.take(5)
        }
    }
    val dropSuggestions = remember(activeSuggestionField, dropLocation) {
        if (activeSuggestionField != "drop") emptyList()
        else {
            val q = dropLocation.trim().lowercase()
            allSuggestions.filter {
                q.isEmpty() || it.label.lowercase().contains(q) || it.subTa.lowercase().contains(q) || it.subEn.lowercase().contains(q)
            }.take(5)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("wizard_step_1"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Card 1: 3x2 Quick Destination Tile Grid with Rotating Warm Metallic Brown Comet Border Beam
        CometBorderCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tab1_card2_beam"),
            backgroundColor = Color(0xD9102347)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFD98A36),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isTa) "விரைவுத் தேர்வு" else "Quick Access",
                        color = Color(0xFFD98A36),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0x1FD98A36),
                    border = BorderStroke(1.dp, Color(0x59D98A36))
                ) {
                    Text(
                        text = if (isTa) "1-தட்டு தேர்வு" else "1-Tap Select",
                        color = Color(0xFFD98A36),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            // 1. Neat 3x2 Quick Destination Tile Grid (Directly ABOVE Pickup & Drop Card)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_dest_grid_6"),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                DestinationDirectory.quickTiles.chunked(3).forEach { rowTiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        rowTiles.forEach { tile ->
                            val isSelected = !tile.isMoreTile && selectedQuickTile?.id == tile.id
                            Surface(
                                onClick = { onSelectQuickTile(tile) },
                                shape = RoundedCornerShape(13.dp),
                                color = when {
                                    tile.isMoreTile -> ElectricCyan.copy(alpha = 0.14f)
                                    isSelected -> MaxGold.copy(alpha = 0.22f)
                                    else -> GlassSurfaceDark
                                },
                                border = BorderStroke(
                                    width = if (isSelected || tile.isMoreTile) 1.2.dp else 1.dp,
                                    color = when {
                                        tile.isMoreTile -> ElectricCyan.copy(alpha = 0.65f)
                                        isSelected -> MaxGold
                                        else -> MaxGoldBorder.copy(alpha = 0.55f)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp)
                                    .testTag("quick_tile_${tile.id}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = when {
                                            tile.isMoreTile -> Icons.Rounded.GridView
                                            tile.category == DestinationCategory.AIRPORTS -> Icons.Rounded.FlightTakeoff
                                            tile.category == DestinationCategory.TOURISM -> Icons.Rounded.Terrain
                                            else -> Icons.Rounded.AccountBalance
                                        },
                                        contentDescription = null,
                                        tint = if (tile.isMoreTile) ElectricCyan else MaxGold,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = if (isTa) tile.titleTa else tile.titleEn,
                                        color = TextPureWhite,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 2,
                                        lineHeight = 12.sp,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Concise 1-line distance/time badge when Tiles 1-5 are tapped
            if (selectedQuickTile != null && !selectedQuickTile.isMoreTile) {
                val estFare = remember(selectedQuickTile, tariffs, tollgateConfig) {
                    DestinationDirectory.computeQuickTileFare(selectedQuickTile, tariffs, tollgateConfig)
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("quick_dest_badge"),
                    shape = RoundedCornerShape(10.dp),
                    color = ElectricCyan.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, MaxGoldBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "📍 ${if (isTa) selectedQuickTile.titleTa else selectedQuickTile.titleEn} • ${selectedQuickTile.oneWayKm} ${if (isTa) "கி.மீ" else "km"} • ${if (isTa) selectedQuickTile.durationTa else selectedQuickTile.durationEn}",
                            color = TextPureWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "₹$estFare+",
                            color = MaxGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Card 2: Symmetrical 3-Zone Route Card with Rotating Warm Metallic Brown Comet Border Beam
        CometBorderCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("clean_location_card"),
            backgroundColor = Color(0xFF0F2142)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = Color(0xFFD98A36),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isTa) "பயண வழித்தடம்" else "Trip Route",
                        color = Color(0xFFD98A36),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(StatusGreen)
                    )
                    Text(
                        text = if (isTa) "நேரடி GPS" else "Live GPS",
                        color = StatusGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Pickup 3-Zone Box: [ 🎤 | Inline Placeholder / Typing | 📍 ]
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            RouteThreeZoneField(
                                value = pickupLocation,
                                onValueChange = {
                                    onPickupChange(it)
                                    activeSuggestionField = "pickup"
                                },
                                onFocusChange = { focused ->
                                    if (focused) activeSuggestionField = "pickup"
                                },
                                placeholder = if (isTa) "பிக்-அப் இடம்" else "Pickup Location",
                                inputTestTag = "pickup_input",
                                voiceTestTag = "pickup_voice_btn",
                                voiceDescription = if (isTa) "தமிழில் பேசவும்" else "Speak pickup or trip",
                                onVoiceClick = {
                                    activeSuggestionField = null
                                    onLaunchVoice()
                                },
                                pinTestTag = "use_my_location_btn",
                                pinDescription = if (isTa) "தற்போதைய GPS இடம்" else "Current GPS location",
                                pinEnabled = !locatingGps,
                                onPinClick = {
                                    activeSuggestionField = null
                                    onUseMyLocation()
                                }
                            )
                            if (pickupSuggestions.isNotEmpty()) {
                                RouteAutocompleteDropdown(
                                    isTa = isTa,
                                    items = pickupSuggestions,
                                    testTag = "pickup_autocomplete_list",
                                    onSelect = { item ->
                                        onPickupChange(item.label)
                                        activeSuggestionField = null
                                    }
                                )
                            }
                        }

                        // Drop 3-Zone Box: [ 🎤 | Inline Placeholder / Typing | 📍 ]
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            RouteThreeZoneField(
                                value = dropLocation,
                                onValueChange = {
                                    onDropChange(it)
                                    activeSuggestionField = "drop"
                                },
                                onFocusChange = { focused ->
                                    if (focused) activeSuggestionField = "drop"
                                },
                                placeholder = if (isTa) "செல்லும் இடம்" else "Drop Location",
                                inputTestTag = "drop_input",
                                voiceTestTag = "ai_voice_btn",
                                voiceDescription = if (isTa) "தமிழில் பேசவும்" else "Speak trip details",
                                onVoiceClick = {
                                    activeSuggestionField = null
                                    onLaunchVoice()
                                },
                                pinTestTag = "drop_pin_selector_btn",
                                pinDescription = if (isTa) "இடப் பட்டியல் / மேப் பின்" else "Select drop pin",
                                pinEnabled = true,
                                onPinClick = {
                                    activeSuggestionField = null
                                    onOpenDropPinSelector()
                                }
                            )
                            if (dropSuggestions.isNotEmpty()) {
                                RouteAutocompleteDropdown(
                                    isTa = isTa,
                                    items = dropSuggestions,
                                    testTag = "drop_autocomplete_list",
                                    onSelect = { item ->
                                        onDropChange(item.label)
                                        activeSuggestionField = null
                                    }
                                )
                            }
                        }
                    }

                    // Compact Vertical Side Swap Button
                    Surface(
                        onClick = {
                            activeSuggestionField = null
                            onSwapLocations()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = GlassSurface,
                        border = BorderStroke(1.dp, Color(0xFFD98A36).copy(alpha = 0.55f)),
                        modifier = Modifier
                            .width(42.dp)
                            .height(84.dp)
                            .testTag("swap_locations_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.SwapVert,
                                contentDescription = if (isTa) "இடங்களை மாற்று" else "Swap locations",
                                tint = Color(0xFFD98A36),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Inline AI Reply Strip (shown ONLY when a query has been processed)
                if (aiParsedBanner != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ElectricCyan.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                        modifier = Modifier.testTag("ai_parsed_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = aiParsedBanner.summaryText,
                                    color = MaxGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = if (isTa) "மூடு" else "Dismiss AI summary",
                                    tint = TextSilverBlue,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable { onDismissAiBanner() }
                                )
                            }

                            if (aiConsultantReply != null) {
                                Text(
                                    text = "${aiConsultantReply.recommendedCabTitle} • ₹${aiConsultantReply.fareBreakdown.totalEstimatedFareInr} (${aiConsultantReply.fareBreakdown.roundTripDistanceKm} km)",
                                    color = TextOffWhite,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        onClick = onOpenConsultant,
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaxGold,
                                        modifier = Modifier.testTag("open_travel_consultant_btn")
                                    ) {
                                        Text(
                                            text = if (aiConsultantReply.detectedLanguage == AppLanguage.TA) {
                                                "முழு திட்டம் & உறுதி"
                                            } else {
                                                "Full Plan & Confirm"
                                            },
                                            color = MidnightNavy,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(
                                        onClick = onSpeakConsultantReply,
                                        shape = RoundedCornerShape(8.dp),
                                        color = MidnightNavy.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                                        modifier = Modifier.testTag("ai_banner_speak_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (ttsSpeaking) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = "Speak consultant reply",
                                                tint = ElectricCyan,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = if (ttsSpeaking) {
                                                    if (aiConsultantReply.detectedLanguage == AppLanguage.TA) "நிறுத்து" else "Stop"
                                                } else {
                                                    if (aiConsultantReply.detectedLanguage == AppLanguage.TA) "குரல் பதில்" else "Speak"
                                                },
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

                if (!gpsStatusNote.isNullOrBlank()) {
                    Text(
                        "📍 $gpsStatusNote",
                        color = StatusGreen,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
        }

        // Card 3: Spacious Date/Time + Trip Type Card in Dark Indigo Navy (#0B1933) with Deep Vibrant Pink Border
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tab1_card4_details"),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF0B1933),
            border = BorderStroke(1.5.dp, Color(0xFFEC4899)),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isTa) "பயண விவரங்கள்" else "Trip Details",
                            color = Color(0xFF38BDF8),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = if (routeMode == TripRouteMode.ONE_WAY) (if (isTa) "ஒரு வழி" else "One-Way") else (if (isTa) "சுற்றுப்பயணம்" else "Round-Trip"),
                        color = MaxGold,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                // Date + Time Row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        onClick = onOpenDatePicker,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(11.dp),
                        color = MidnightNavy.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.38f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                            Text(journeyDateLabel, color = TextPureWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    Surface(
                        onClick = onOpenTimePicker,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(11.dp),
                        color = MidnightNavy.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, MaxGoldBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaxGold, modifier = Modifier.size(16.dp))
                            Text(pickupTime, color = TextPureWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }

                // Trip Type: ஒரு வழி / சுற்றுப்பயணம்
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(TripRouteMode.ONE_WAY, TripRouteMode.ROUND_TRIP).forEach { mode ->
                        val active = routeMode == mode
                        Surface(
                            onClick = { onRouteModeChange(mode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag(if (mode == TripRouteMode.ONE_WAY) "mode_one_way" else "mode_round_trip"),
                            shape = RoundedCornerShape(11.dp),
                            color = if (active) MaxGold.copy(alpha = 0.22f) else MidnightNavy.copy(alpha = 0.74f),
                            border = BorderStroke(1.dp, if (active) MaxGold else ElectricCyan.copy(alpha = 0.35f))
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isTa) mode.displayTa else mode.displayEn,
                                    color = if (active) MaxGold else TextOffWhite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card 4: Dedicated Passengers / Seats Card with Deep Vibrant Pink Border
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF0B1933),
            border = BorderStroke(1.5.dp, Color(0xFFEC4899)),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = MaxGold, modifier = Modifier.size(15.dp))
                        Text(
                            text = if (isTa) "பயணிகள் எண்ணிக்கை" else "Passengers / Seats",
                            color = MaxGold,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    if (passengerCount >= 6) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = " − ",
                                color = TextPureWhite,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(GlassSurface)
                                    .clickable { onPassengerCountChange((passengerCount - 1).coerceAtLeast(1)) }
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                            Text("$passengerCount ${if (isTa) "பேர்" else "Pax"}", color = MaxGold, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                            Text(
                                text = " + ",
                                color = TextPureWhite,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(GlassSurface)
                                    .clickable { onPassengerCountChange((passengerCount + 1).coerceAtMost(16)) }
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 2, 3, 4, 5, 6).forEach { n ->
                        val isSixPlus = n == 6
                        val active = if (isSixPlus) passengerCount >= 6 else passengerCount == n
                        Surface(
                            onClick = { onPassengerCountChange(if (isSixPlus) maxOf(6, passengerCount) else n) },
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .testTag(if (isSixPlus) "pax_pill_6plus" else "pax_pill_$n"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaxGold else MidnightNavy.copy(alpha = 0.82f),
                            border = BorderStroke(1.dp, if (active) MaxGold else ElectricCyan.copy(alpha = 0.35f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isSixPlus) (if (passengerCount > 6) "$passengerCount" else "6+") else "$n",
                                    color = if (active) MidnightNavy else TextPureWhite,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Gold Primary CTA Button (Zero overlap above CTA button)
        Spacer(modifier = Modifier.height(4.dp))
        Button(
            onClick = onProceedToStep2,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("wizard_step1_next"),
            shape = RoundedCornerShape(13.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaxGold, contentColor = MidnightNavy)
        ) {
            Text(
                text = if (isTa) "கார்களைப் பார்க்கவும்" else "View Available Cabs",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun RouteThreeZoneField(
    value: String,
    onValueChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    placeholder: String,
    inputTestTag: String,
    voiceTestTag: String,
    voiceDescription: String,
    onVoiceClick: () -> Unit,
    pinTestTag: String,
    pinDescription: String,
    pinEnabled: Boolean,
    onPinClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MidnightNavy.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Left Zone: Voice Microphone Icon
            Surface(
                onClick = onVoiceClick,
                shape = RoundedCornerShape(9.dp),
                color = MaxGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, MaxGold.copy(alpha = 0.6f)),
                modifier = Modifier
                    .size(40.dp)
                    .testTag(voiceTestTag)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = voiceDescription,
                        tint = MaxGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Center Zone: Clean Manual Type Input
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = TextPureWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    cursorBrush = SolidColor(MaxGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { onFocusChange(it.isFocused) }
                        .testTag(inputTestTag)
                )
            }

            // Right Zone: Location Pin Icon
            Surface(
                onClick = onPinClick,
                enabled = pinEnabled,
                shape = RoundedCornerShape(9.dp),
                color = ElectricCyan.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .size(40.dp)
                    .testTag(pinTestTag)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = pinDescription,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RouteAutocompleteDropdown(
    isTa: Boolean,
    items: List<RouteSuggestionEntry>,
    testTag: String,
    onSelect: (RouteSuggestionEntry) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = Color(0xFF061440),
        border = BorderStroke(1.dp, MaxGoldBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            items.forEachIndexed { idx, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(item) }
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.label,
                        color = TextPureWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isTa) item.subTa else item.subEn,
                        color = MaxGold,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                if (idx < items.lastIndex) {
                    HorizontalDivider(color = ElectricCyan.copy(alpha = 0.14f))
                }
            }
        }
    }
}

@Composable
private fun DropPinSelectorDialog(
    isTa: Boolean,
    onSelectDestination: (String, TripRouteMode?) -> Unit,
    onBrowseFullDirectory: () -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val allEntries = remember {
        val quick = DestinationDirectory.quickTiles.filter { !it.isMoreTile }.map {
            RouteSuggestionEntry(
                id = it.id,
                label = it.dropLocation,
                subTa = "${it.titleTa} • ${it.oneWayKm} கி.மீ",
                subEn = "${it.titleEn} • ${it.oneWayKm} km",
                routeMode = it.routeMode
            )
        }
        val dir = DestinationDirectory.allDestinations.map {
            RouteSuggestionEntry(
                id = it.id,
                label = it.dropLocation,
                subTa = "${it.nameTa} • ${it.oneWayKm} கி.மீ",
                subEn = "${it.nameEn} • ${it.oneWayKm} km",
                routeMode = it.routeMode
            )
        }
        (quick + LOCAL_DINDIGUL_HUBS + dir).distinctBy { it.label.lowercase() }
    }
    val filtered = remember(search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) allEntries.take(14)
        else allEntries.filter {
            it.label.lowercase().contains(q) || it.subTa.lowercase().contains(q) || it.subEn.lowercase().contains(q)
        }.take(20)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("drop_pin_selector_dialog"),
            shape = RoundedCornerShape(18.dp),
            color = MidnightNavy,
            border = BorderStroke(1.2.dp, MaxGoldBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isTa) "செல்லும் இடத்தைத் தேர்ந்தெடுக்கவும்" else "Select Drop Destination",
                        color = MaxGold,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaxGold) },
                    placeholder = {
                        Text(
                            if (isTa) "ஊர், கோவில், ஏர்போர்ட் தேடு..." else "Search city, temple, airport...",
                            fontSize = 12.sp,
                            color = TextSilverBlue
                        )
                    },
                    colors = wizardTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drop_pin_search_input")
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    filtered.forEach { item ->
                        Surface(
                            onClick = { onSelectDestination(item.label, item.routeMode) },
                            shape = RoundedCornerShape(10.dp),
                            color = GlassSurfaceDark,
                            border = BorderStroke(1.dp, MaxGoldBorder.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drop_pin_item_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.label, color = TextPureWhite, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    Text(if (isTa) item.subTa else item.subEn, color = TextSilverBlue, fontSize = 10.5.sp)
                                }
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaxGold, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onBrowseFullDirectory) {
                        Text(if (isTa) "100+ இடங்கள்" else "100+ Places", color = ElectricCyan, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = onDismiss) {
                        Text(if (isTa) "மூடு" else "CLOSE", color = MaxGold, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun Step2LiveCarsDeck(
    isTa: Boolean,
    pickupLocation: String,
    dropLocation: String,
    journeyDateLabel: String,
    routeMode: TripRouteMode,
    passengerCount: Int,
    slotResult: com.example.data.model.SlotAvailabilityResult,
    selectedOffer: SlotVehicleOffer?,
    acVariantByVehicle: Map<String, AcVariant>,
    aiCarAdvice: Pair<String, String>?,
    loadingCarAdvice: Boolean,
    onSelectVehicle: (String) -> Unit,
    onToggleAcVariant: (String, AcVariant) -> Unit,
    onAskAiAboutCars: () -> Unit,
    onDismissAiAdvice: () -> Unit,
    onShiftOneHour: () -> Unit,
    onBack: () -> Unit,
    onProceedToStep3: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("wizard_step_2"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Compact Route & Live Slot Summary + Ask AI Chip
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(13.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.42f))
        ) {
            Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$pickupLocation ➔ $dropLocation",
                            color = TextPureWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$journeyDateLabel • ${slotResult.window.startLabel}–${slotResult.window.endLabel} (~${slotResult.duration.formattedDuration}) • $passengerCount ${if (isTa) "பேர்" else "Pax"}",
                            color = TextSilverBlue,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = StatusGreenBg,
                        border = BorderStroke(1.dp, StatusGreen)
                    ) {
                        Text(
                            text = "${slotResult.activeOffers.size} ${if (isTa) "தயார்" else "ACTIVE"}",
                            color = StatusGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${slotResult.inactiveVehicles.size} ${if (isTa) "வண்டிகள் மறைக்கப்பட்டது" else "hidden (busy / seat / off-duty)"}",
                        color = TextSilverBlue,
                        fontSize = 10.sp
                    )
                    Surface(
                        onClick = onAskAiAboutCars,
                        enabled = !loadingCarAdvice,
                        shape = RoundedCornerShape(999.dp),
                        color = MaxGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, MaxGold),
                        modifier = Modifier.testTag("ask_ai_cars_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaxGold, modifier = Modifier.size(12.dp))
                            Text(
                                text = if (loadingCarAdvice) "..." else if (isTa) "AI கார் ஆலோசனை" else "Ask AI About Cars",
                                color = MaxGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                if (aiCarAdvice != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ElectricCyan.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, MaxGoldBorder)
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(aiCarAdvice.first, color = MaxGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Close advice",
                                    tint = TextSilverBlue,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable { onDismissAiAdvice() }
                                )
                            }
                            Text(aiCarAdvice.second, color = TextOffWhite, fontSize = 10.5.sp, lineHeight = 14.sp)
                        }
                    }
                }
            }
        }

        // Scrollable Deck of Live Active Cars (ONLY slot-available cars shown)
        if (slotResult.activeOffers.isEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(13.dp),
                color = GlassSurfaceDark,
                border = BorderStroke(1.dp, MaxGoldBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isTa) "$passengerCount பேருக்கு இந்த நேரத்தில் கார்கள் பிஸியாக உள்ளன" else "No $passengerCount+ seater cabs free in this exact slot",
                        color = MaxGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isTa) "நேரத்தை 1 மணி நேரம் மாற்றிப் பார்க்கவும்." else "Shift pickup time by 1 hour or call 0451-2 888 777.",
                        color = TextSilverBlue,
                        fontSize = 11.5.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onShiftOneHour,
                            colors = ButtonDefaults.buttonColors(containerColor = MaxGold, contentColor = MidnightNavy)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isTa) "+1 மணி மாற்று" else "Shift +1 Hr", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }
                        OutlinedButton(
                            onClick = { dialPhoneNumber(context, "04512888777") },
                            border = BorderStroke(1.dp, ElectricCyan)
                        ) {
                            Icon(Icons.Rounded.Phone, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Call Desk", color = ElectricCyan, fontSize = 11.5.sp)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("available_cars_list"),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(slotResult.activeOffers, key = { it.vehicle.id }) { offer ->
                    val isSelected = selectedOffer?.vehicle?.id == offer.vehicle.id
                    val variant = acVariantByVehicle[offer.vehicle.id] ?: AcVariant.AC
                    val fare = if (variant == AcVariant.AC) offer.acFareInr else offer.nonAcFareInr
                    val rate = if (variant == AcVariant.AC) offer.perKmAcInr else offer.perKmNonAcInr

                    Surface(
                        onClick = { onSelectVehicle(offer.vehicle.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("car_offer_${offer.vehicle.id}"),
                        shape = RoundedCornerShape(13.dp),
                        color = if (isSelected) GlassSurface else GlassSurfaceDark,
                        border = BorderStroke(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            color = if (isSelected) MaxGold else ElectricCyan.copy(alpha = 0.35f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Icon(
                                            Icons.Rounded.DirectionsCar,
                                            contentDescription = null,
                                            tint = if (isSelected) MaxGold else ElectricCyan,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = offer.vehicle.modelName,
                                            color = TextPureWhite,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${offer.vehicle.regNumber} • ${offer.vehicle.driverName} • ${offer.highlightTag}",
                                        color = TextSilverBlue,
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "₹$fare",
                                        color = MaxGold,
                                        fontFamily = OrbitronFontFamily,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "₹$rate/km • ${variant.label}",
                                        color = TextSilverBlue,
                                        fontSize = 10.sp
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(13.dp))
                                        Text("${offer.vehicle.seatCapacity} ${if (isTa) "இருக்கை" else "Seats"}", color = TextOffWhite, fontSize = 11.sp)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Icon(Icons.Rounded.Luggage, contentDescription = null, tint = MaxGold, modifier = Modifier.size(13.dp))
                                        Text("${offer.luggageBags} ${if (isTa) "பைகள்" else "Bags"}", color = TextOffWhite, fontSize = 11.sp)
                                    }
                                }

                                // Instant AC / Non-AC Toggle Switch inside each Car Card
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(MidnightNavy.copy(alpha = 0.92f))
                                        .padding(2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    listOf(AcVariant.AC, AcVariant.NON_AC).forEach { opt ->
                                        val optActive = variant == opt
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(
                                                    when {
                                                        optActive && opt == AcVariant.AC -> Brush.horizontalGradient(listOf(ElectricCyan, Color(0xFF2979FF)))
                                                        optActive && opt == AcVariant.NON_AC -> Brush.horizontalGradient(listOf(MaxGold, MaxGoldDeep))
                                                        else -> Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                                    }
                                                )
                                                .clickable { onToggleAcVariant(offer.vehicle.id, opt) }
                                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                                .testTag("${if (opt == AcVariant.AC) "ac" else "nonac"}_toggle_${offer.vehicle.id}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                if (opt == AcVariant.AC) {
                                                    Icon(
                                                        Icons.Rounded.AcUnit,
                                                        contentDescription = null,
                                                        tint = if (optActive) MidnightNavy else TextSilverBlue,
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                }
                                                Text(
                                                    text = opt.label,
                                                    color = if (optActive) MidnightNavy else TextSilverBlue,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pinned Page 2 Footer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                modifier = Modifier.testTag("wizard_step2_back")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPureWhite, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isTa) "பின்" else "Back", color = TextPureWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onProceedToStep3,
                enabled = selectedOffer != null,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("wizard_step2_next"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaxGold, contentColor = MidnightNavy)
            ) {
                Text(
                    text = if (isTa) "உறுதிப்படுத்த தொடரவும்" else "PROCEED TO CONFIRMATION",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.5.sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun formatEpochDayToDate(epochDay: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return sdf.format(Date(epochDay * 86_400_000L))
}

private fun currentTime12hString(): String {
    val cal = Calendar.getInstance()
    return SlotAvailabilityEngine.formatMinutesTo12h(
        cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    )
}

/**
 * Uniform Solid Metallic Brown Border Card (Zero Shadow, Zero Animation).
 */
@Composable
fun CometBorderCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp),
    backgroundColor: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(1.5.dp, Color(0xFFEC4899)),
        shadowElevation = 0.dp,
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(11.dp),
                content = content
            )
        }
    )
}
