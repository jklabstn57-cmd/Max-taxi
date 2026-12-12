package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.MaxTrackAiService
import com.example.data.model.Booking
import com.example.data.model.BookingValidator
import com.example.data.model.DindigulLocations
import com.example.data.model.TariffPlan
import com.example.data.model.TripType
import com.example.data.model.ValidationResult
import com.example.data.model.VehicleSeatCategory
import com.example.data.model.currentEpochDay
import com.example.data.model.utcMillisToEpochDay
import com.example.ui.components.FareAdvisorDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassInputBackground
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MaxGoldDeep
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.StatusCyanBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.TextOffWhite
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookCabScreen(
    tariffs: List<TariffPlan>,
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
        onCreated: (String) -> Unit
    ) -> Unit,
    onNavigateToTrips: () -> Unit,
    onNavigateToFleet: () -> Unit,
    onNotify: (String) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val dateFormatter = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }
    val todayEpoch = remember { currentEpochDay() }
    val todayLabel = remember(todayEpoch) { dateFormatter.format(Date(todayEpoch * 86_400_000L)) }
    val nowCal = remember { Calendar.getInstance() }
    val initialTimeLabel = remember {
        SimpleDateFormat("hh:mm a", Locale.getDefault()).format(nowCal.time)
    }

    var customerName by remember { mutableStateOf(defaultCustomerName) }
    var customerMobile by remember { mutableStateOf("") }
    var pickupLocation by remember { mutableStateOf("Dindigul Bus Stand") }
    var dropLocation by remember { mutableStateOf("") }
    var tripType by remember { mutableStateOf(TripType.LOCAL) }
    var journeyDate by remember { mutableStateOf(todayLabel) }
    var journeyDateEpochDay by remember { mutableLongStateOf(todayEpoch) }
    var pickupTime by remember { mutableStateOf(initialTimeLabel) }
    var passengerCount by remember { mutableLongStateOf(2L) }
    var selectedCategory by remember { mutableStateOf(VehicleSeatCategory.SEATER_4) }
    var notes by remember { mutableStateOf("") }
    var activePresetTarget by remember { mutableStateOf("DROP") }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var confirmedRef by remember { mutableStateOf<String?>(null) }

    // AI Quick Book & Fare Advisor state
    var aiExpanded by remember { mutableStateOf(false) }
    var aiPrompt by remember { mutableStateOf("") }
    var aiVoiceLang by remember { mutableStateOf(if (strings.language == AppLanguage.TA) "ta-IN" else "en-IN") }
    var aiParsing by remember { mutableStateOf(false) }
    var aiFeedback by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showFareAdvisor by remember { mutableStateOf(false) }

    fun applyQuickBook(promptOverride: String? = null) {
        val query = (promptOverride ?: aiPrompt).trim()
        if (query.isEmpty()) return
        scope.launch {
            aiParsing = true
            val parsed = MaxTrackAiService.parseQuickBook(query, strings.language)
            pickupLocation = parsed.pickup
            dropLocation = parsed.drop
            tripType = parsed.tripType
            journeyDate = parsed.journeyDateLabel
            journeyDateEpochDay = parsed.journeyDateEpochDay
            pickupTime = parsed.pickupTime
            passengerCount = parsed.passengers
            selectedCategory = parsed.vehicleCategory
            notes = parsed.notes
            validationError = null
            aiFeedback = parsed.engineLabel to parsed.summaryText
            onNotify(parsed.summaryText)
            aiParsing = false
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                aiPrompt = spoken
                applyQuickBook(spoken)
            }
        }
    }

    val matchedTariff = remember(tariffs, selectedCategory) {
        tariffs.firstOrNull { it.resolvedCategory() == selectedCategory }
    }
    val estimatedDistance = remember(pickupLocation, dropLocation, tripType) {
        DindigulLocations.estimateDistanceKm(pickupLocation, dropLocation, tripType)
    }
    val estimatedFare = remember(tripType, estimatedDistance, matchedTariff) {
        DindigulLocations.calculateEstimatedFare(tripType, estimatedDistance, matchedTariff)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaxGold,
        unfocusedBorderColor = ElectricCyan.copy(alpha = 0.38f),
        focusedContainerColor = GlassInputBackground,
        unfocusedContainerColor = GlassInputBackground,
        focusedTextColor = TextPureWhite,
        unfocusedTextColor = TextOffWhite,
        focusedLabelColor = MaxGold,
        unfocusedLabelColor = TextSilverBlue,
        cursorColor = MaxGold
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 0. Collapsible AI Quick Book (Tamil / English + Voice)
            GlassCard(goldAccent = true, contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { aiExpanded = !aiExpanded }
                        .testTag("ai_quick_book_toggle"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaxGold.copy(alpha = 0.2f))
                                .border(1.dp, MaxGold.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = strings.aiQuickBookTitle,
                                tint = MaxGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.aiQuickBookTitle,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = MaxGold,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = if (strings.language == AppLanguage.TA) {
                                    "தமிழ் / English தட்டச்சு அல்லது குரலில் சொல்லி நிரப்பவும்"
                                } else {
                                    "Type or speak in Tamil / Tanglish / English to auto-fill"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 11.sp)
                            )
                        }
                    }
                    Icon(
                        imageVector = if (aiExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (aiExpanded) "Collapse AI Quick Book" else "Expand AI Quick Book",
                        tint = if (aiExpanded) ElectricCyan else MaxGold
                    )
                }

                AnimatedVisibility(visible = aiExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val samples = remember {
                            listOf(
                                "பழனி 7S நாளை 6AM" to "நாளை காலை 6 மணிக்கு பழனிக்கு 7 சீட்டர் வேணும்",
                                "Madurai Airport 5:30 AM" to "Madurai Airport tomorrow 5:30 AM 4 seater",
                                "Kodaikanal Round Trip" to "Kodaikanal round trip tomorrow 7 AM 6 pax Innova"
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            samples.forEach { (chipLabel, samplePrompt) ->
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            aiPrompt = samplePrompt
                                            applyQuickBook(samplePrompt)
                                        },
                                    color = MidnightNavy.copy(alpha = 0.78f),
                                    border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.45f)),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "✨ $chipLabel",
                                        style = MaterialTheme.typography.labelSmall.copy(color = TextPureWhite, fontSize = 10.5.sp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = aiPrompt,
                            onValueChange = { aiPrompt = it },
                            placeholder = {
                                Text(
                                    text = strings.aiQuickBookPlaceholder,
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                                )
                            },
                            minLines = 2,
                            maxLines = 3,
                            colors = fieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_quick_book_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TargetTogglePill(
                                    label = "தமிழ் Voice",
                                    selected = aiVoiceLang == "ta-IN",
                                    onClick = { aiVoiceLang = "ta-IN" }
                                )
                                TargetTogglePill(
                                    label = "EN Voice",
                                    selected = aiVoiceLang == "en-IN",
                                    onClick = { aiVoiceLang = "en-IN" }
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(
                                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                        )
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, aiVoiceLang)
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, strings.aiQuickBookTitle)
                                    }
                                    runCatching { speechLauncher.launch(intent) }
                                        .onFailure {
                                            onNotify("Voice recognizer unavailable on this device — type your request above.")
                                        }
                                },
                                border = BorderStroke(1.dp, ElectricCyan),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("ai_voice_button")
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = strings.aiVoiceListenCta, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(strings.aiVoiceListenCta, color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        GoldGradientButton(
                            text = if (aiParsing) strings.aiThinkingLabel else strings.aiQuickBookFillCta,
                            icon = Icons.Rounded.AutoAwesome,
                            loading = aiParsing,
                            testTag = "ai_quick_book_fill_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { applyQuickBook() }
                        )

                        aiFeedback?.let { (engine, summary) ->
                            Surface(
                                color = StatusCyanBg,
                                border = BorderStroke(0.9.dp, ElectricCyan.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_quick_book_feedback")
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(engine, style = MaterialTheme.typography.labelSmall.copy(color = MaxGold, fontWeight = FontWeight.Bold))
                                    Text(summary, style = MaterialTheme.typography.bodySmall.copy(color = TextPureWhite))
                                }
                            }
                        }
                    }
                }
            }

            // Hero Live Availability Banner
            GlassCard(goldAccent = true, contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.bookHeroSubtitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaxGold,
                                letterSpacing = 1.2.sp
                            )
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.bookHeroTitle,
                            style = MaterialTheme.typography.headlineMedium.copy(color = TextPureWhite)
                        )
                    }
                    StatusBadge(
                        label = "$availableCabsCount ${strings.cabsReadySuffix}",
                        color = StatusGreen,
                        backgroundColor = StatusGreenBg
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Trip Type Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TripType.entries.forEach { type ->
                        val selected = tripType == type
                        val icon = when (type) {
                            TripType.LOCAL -> Icons.Rounded.LocalTaxi
                            TripType.OUTSTATION -> Icons.Rounded.Route
                            TripType.AIRPORT -> Icons.Rounded.FlightTakeoff
                        }
                        val typeLabel = when (type) {
                            TripType.LOCAL -> strings.tripLocal
                            TripType.OUTSTATION -> strings.tripOutstation
                            TripType.AIRPORT -> strings.tripAirport
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { tripType = type }
                                .testTag("trip_type_${type.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaxGold else MidnightNavy.copy(alpha = 0.65f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaxGold else ElectricCyan.copy(alpha = 0.35f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = typeLabel,
                                    tint = if (selected) MidnightNavy else ElectricCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = typeLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) MidnightNavy else TextPureWhite,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Route & Dindigul Presets Card
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.routeSectionTitle,
                        style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                    )
                    IconButton(
                        onClick = {
                            val temp = pickupLocation
                            pickupLocation = dropLocation
                            dropLocation = temp
                            validationError = null
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ElectricBlue.copy(alpha = 0.25f))
                            .testTag("swap_locations_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = stringResource(R.string.cd_swap_locations),
                            tint = MaxGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = pickupLocation,
                    onValueChange = { pickupLocation = it; validationError = null },
                    label = { Text(strings.pickupLabel) },
                    placeholder = { Text("e.g., Dindigul Bus Stand, Palani Road") },
                    leadingIcon = {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = StatusGreen)
                    },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pickup_location_input")
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = dropLocation,
                    onValueChange = { dropLocation = it; validationError = null },
                    label = { Text(strings.dropLabel) },
                    placeholder = { Text("e.g., Madurai Airport, Palani, Kodaikanal") },
                    leadingIcon = {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaxGold)
                    },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drop_location_input")
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.quickPresetsLabel,
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TargetTogglePill(
                            label = strings.setPickup,
                            selected = activePresetTarget == "PICKUP",
                            onClick = { activePresetTarget = "PICKUP" }
                        )
                        TargetTogglePill(
                            label = strings.setDrop,
                            selected = activePresetTarget == "DROP",
                            onClick = { activePresetTarget = "DROP" }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DindigulLocations.presets.forEach { preset ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (activePresetTarget == "PICKUP") {
                                        pickupLocation = preset.name
                                    } else {
                                        dropLocation = preset.name
                                        if (preset.defaultTripType != TripType.LOCAL) {
                                            tripType = preset.defaultTripType
                                        }
                                    }
                                    validationError = null
                                },
                            color = MidnightNavy.copy(alpha = 0.7f),
                            border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.labelMedium.copy(color = TextPureWhite),
                                    maxLines = 1
                                )
                                Text(
                                    text = preset.areaTag,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 9.5.sp,
                                        color = ElectricCyan
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Schedule, Passengers & Customer Details
            GlassCard {
                Text(
                    text = strings.scheduleSectionTitle,
                    style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PickerTile(
                        label = strings.journeyDateLabel,
                        value = journeyDate,
                        icon = Icons.Rounded.CalendarMonth,
                        onClick = { showDatePicker = true },
                        testTag = "journey_date_button",
                        modifier = Modifier.weight(1f)
                    )
                    PickerTile(
                        label = strings.pickupTimeLabel,
                        value = pickupTime,
                        icon = Icons.Rounded.Schedule,
                        onClick = { showTimePicker = true },
                        testTag = "pickup_time_button",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlassInputBackground)
                        .border(1.dp, ElectricCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaxGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.passengersLabel,
                                style = MaterialTheme.typography.titleSmall.copy(color = TextPureWhite)
                            )
                            Text(
                                text = strings.passengersHint,
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (passengerCount > 1L) passengerCount-- },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MidnightNavy)
                                .border(1.dp, MaxGold.copy(alpha = 0.5f), CircleShape)
                                .testTag("passenger_decrement_button")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease passengers", tint = MaxGold)
                        }
                        Text(
                            text = passengerCount.toString(),
                            style = MaterialTheme.typography.headlineMedium.copy(color = TextPureWhite),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                        IconButton(
                            onClick = {
                                if (passengerCount < 17L) {
                                    passengerCount++
                                    selectedCategory = when {
                                        passengerCount > 7L -> VehicleSeatCategory.SEATER_12_PLUS
                                        passengerCount > 4L -> VehicleSeatCategory.SEATER_7
                                        else -> selectedCategory
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MidnightNavy)
                                .border(1.dp, MaxGold.copy(alpha = 0.5f), CircleShape)
                                .testTag("passenger_increment_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase passengers", tint = MaxGold)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it; validationError = null },
                    label = { Text(strings.customerNameLabel) },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = ElectricCyan) },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_name_input")
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = customerMobile,
                    onValueChange = { input ->
                        if (input.length <= 15) customerMobile = input
                        validationError = null
                    },
                    label = { Text(strings.customerMobileLabel) },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, tint = MaxGold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_mobile_input")
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 280) notes = it },
                    label = { Text(strings.notesLabel) },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booking_notes_input")
                )
            }

            // Vehicle Category Selection
            GlassCard {
                Text(
                    text = strings.selectCategoryTitle,
                    style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                )
                Spacer(Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    VehicleSeatCategory.entries.forEach { category ->
                        val selected = selectedCategory == category
                        val catTariff = tariffs.firstOrNull { it.resolvedCategory() == category }
                        val catFare = DindigulLocations.calculateEstimatedFare(tripType, estimatedDistance, catTariff)

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedCategory = category }
                                .testTag("vehicle_cat_${category.name.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) GlassSurfaceElevated else MidnightNavy.copy(alpha = 0.6f),
                            border = BorderStroke(
                                width = if (selected) 1.6.dp else 0.8.dp,
                                color = if (selected) MaxGold else ElectricCyan.copy(alpha = 0.35f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) Brush.linearGradient(listOf(MaxGold, MaxGoldDeep))
                                            else Brush.linearGradient(listOf(ElectricBlue.copy(alpha = 0.3f), MidnightNavy))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsCar,
                                        contentDescription = category.displayName,
                                        tint = if (selected) MidnightNavy else ElectricCyan,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = category.displayName,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = if (selected) MaxGold else TextPureWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Text(
                                        text = catTariff?.subtitle?.ifBlank { category.fleetLabel } ?: category.fleetLabel,
                                        style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "₹$catFare",
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            color = MaxGold,
                                            fontSize = 17.sp
                                        )
                                    )
                                    Text(
                                        text = "Est. ${estimatedDistance.toInt()} km",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = ElectricCyan,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (validationError != null) {
                Surface(
                    color = StatusRed.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, StatusRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booking_validation_error")
                ) {
                    Text(
                        text = validationError ?: "",
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextPureWhite),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Prominent Fare Summary & BOOK CAB NOW CTA
            GlassCard(goldAccent = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${strings.estimatedFarePrefix} (${tripType.shortLabel.uppercase()})",
                            style = MaterialTheme.typography.labelSmall.copy(color = TextSilverBlue)
                        )
                        Text(
                            text = "₹$estimatedFare",
                            style = MaterialTheme.typography.displayMedium.copy(color = MaxGold)
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = selectedCategory.displayName,
                            style = MaterialTheme.typography.titleSmall.copy(color = TextPureWhite)
                        )
                        Text(
                            text = "Approx. ${estimatedDistance.toInt()} km • $passengerCount Pax",
                            style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                OutlinedButton(
                    onClick = { showFareAdvisor = true },
                    border = BorderStroke(1.2.dp, ElectricCyan.copy(alpha = 0.75f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("open_fare_advisor_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = strings.aiFareAdvisorCta,
                        tint = MaxGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.aiFareAdvisorCta,
                        color = ElectricCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Spacer(Modifier.height(10.dp))

                GoldGradientButton(
                    text = strings.bookCabNowCta,
                    icon = Icons.Rounded.LocalTaxi,
                    loading = isSubmitting,
                    testTag = "book_cab_now_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val result = BookingValidator.validateBookingInput(
                            customerName = customerName,
                            customerMobile = customerMobile,
                            pickupLocation = pickupLocation,
                            dropLocation = dropLocation,
                            journeyDateEpochDay = journeyDateEpochDay,
                            todayEpochDay = currentEpochDay(),
                            pickupTime = pickupTime,
                            passengerCount = passengerCount,
                            existingBookings = existingBookings
                        )
                        when (result) {
                            is ValidationResult.Invalid -> {
                                validationError = when (result.code) {
                                    "NAME_REQUIRED" -> strings.errNameRequired
                                    "INVALID_MOBILE" -> strings.errInvalidMobile
                                    "PICKUP_REQUIRED" -> strings.errPickupRequired
                                    "DROP_REQUIRED" -> strings.errDropRequired
                                    "SAME_PICKUP_DROP" -> strings.errSamePickupDrop
                                    "PAST_DATE" -> strings.errPastDate
                                    "DUPLICATE_BOOKING" -> strings.errDuplicateBooking
                                    else -> result.message
                                }
                            }
                            ValidationResult.Valid -> {
                                validationError = null
                                onCreateBooking(
                                    customerName,
                                    customerMobile,
                                    pickupLocation,
                                    dropLocation,
                                    tripType,
                                    journeyDate,
                                    journeyDateEpochDay,
                                    pickupTime,
                                    passengerCount,
                                    selectedCategory,
                                    notes
                                ) { ref ->
                                    confirmedRef = ref
                                    dropLocation = ""
                                    notes = ""
                                }
                            }
                        }
                    }
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = journeyDateEpochDay * 86_400_000L
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val pickedEpochDay = utcMillisToEpochDay(millis)
                        if (pickedEpochDay < currentEpochDay()) {
                            validationError = strings.errPastDate
                        } else {
                            journeyDateEpochDay = pickedEpochDay
                            journeyDate = dateFormatter.format(Date(millis))
                            validationError = null
                        }
                    }
                    showDatePicker = false
                }) {
                    Text("CONFIRM", color = MaxGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancelCta, color = TextSilverBlue)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = nowCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = nowCal.get(Calendar.MINUTE),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = MidnightNavy,
            title = { Text(strings.pickupTimeLabel, color = MaxGold) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    val cal = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, timeState.hour)
                        set(Calendar.MINUTE, timeState.minute)
                    }
                    pickupTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(cal.time)
                    showTimePicker = false
                }) {
                    Text("SET TIME", color = MaxGold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(strings.cancelCta, color = TextSilverBlue)
                }
            }
        )
    }

    if (confirmedRef != null) {
        AlertDialog(
            onDismissRequest = { confirmedRef = null },
            containerColor = MidnightNavy,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = StatusGreen,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = {
                Text(
                    text = strings.bookingConfirmedTitle,
                    style = MaterialTheme.typography.headlineMedium.copy(color = MaxGold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.bookingConfirmedBody,
                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSilverBlue)
                    )
                    Surface(
                        color = GlassSurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaxGold.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = strings.bookingRefLabel,
                                style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = confirmedRef ?: "",
                                style = MaterialTheme.typography.headlineLarge.copy(color = MaxGold),
                                modifier = Modifier.testTag("confirmed_booking_ref_text")
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmedRef = null
                    onNavigateToTrips()
                }) {
                    Text(strings.viewMyTrips, color = MaxGold, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    confirmedRef = null
                    onNavigateToFleet()
                }) {
                    Text(strings.openDispatchQueue, color = ElectricCyan)
                }
            }
        )
    }

    if (showFareAdvisor) {
        FareAdvisorDialog(
            tariffs = tariffs,
            initialPickup = pickupLocation,
            initialDrop = dropLocation.ifBlank { "Kodaikanal Hill Station" },
            initialTripType = tripType,
            initialCategory = selectedCategory,
            onApplyRoute = { p, d, tType, cat ->
                pickupLocation = p
                dropLocation = d
                tripType = tType
                selectedCategory = cat
                validationError = null
            },
            onDismiss = { showFareAdvisor = false }
        )
    }
}

@Composable
private fun TargetTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        color = if (selected) MaxGold else MidnightNavy.copy(alpha = 0.6f),
        border = BorderStroke(0.8.dp, if (selected) MaxGold else ElectricCyan.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (selected) MidnightNavy else TextSilverBlue,
                fontSize = 9.sp
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun PickerTile(
    label: String,
    value: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = GlassInputBackground,
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.38f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaxGold,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 10.sp)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.copy(color = TextPureWhite),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
