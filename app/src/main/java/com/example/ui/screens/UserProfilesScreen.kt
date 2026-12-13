package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Booking
import com.example.data.model.CustomerProfileStore
import com.example.data.model.UserProfileRecord
import com.example.data.model.UserRole
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassInputBackground
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.TextOffWhite
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue

private enum class ProfileSegment(val canonicalRole: UserRole) {
    CUSTOMER(UserRole.CUSTOMER),
    DRIVER(UserRole.DRIVER),
    FLEET(UserRole.OWNER);

    companion object {
        fun fromUserRole(role: UserRole): ProfileSegment = when (role) {
            UserRole.CUSTOMER -> CUSTOMER
            UserRole.DRIVER -> DRIVER
            UserRole.MANAGER, UserRole.OWNER -> FLEET
        }
    }
}

@Composable
fun UserProfilesScreen(
    profiles: List<UserProfileRecord>,
    initialRole: UserRole,
    onSelectRole: (UserRole) -> Unit,
    onSaveProfile: (
        role: UserRole,
        fullName: String,
        phone: String,
        email: String,
        addressOrBranch: String,
        badgeOrLicense: String,
        assignedVehicleReg: String,
        photoUri: String,
        notes: String
    ) -> Unit,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    activeCustomerPhone: String = "",
    bookings: List<Booking> = emptyList(),
    onOpenLiveTrack: (String) -> Unit = {},
    onRebook: (Booking) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isTa = strings.language == AppLanguage.TA
    var selectedSegment by remember(initialRole) {
        mutableStateOf(ProfileSegment.fromUserRole(initialRole))
    }
    var savedBannerText by remember { mutableStateOf<String?>(null) }

    val canonicalRole = selectedSegment.canonicalRole

    val currentRecord = remember(profiles, selectedSegment, activeCustomerPhone) {
        when (selectedSegment) {
            ProfileSegment.CUSTOMER -> {
                CustomerProfileStore.resolveActiveCustomer(profiles, activeCustomerPhone)
                    ?: UserProfileRecord(
                        role = UserRole.CUSTOMER.name,
                        fullName = "",
                        phone = CustomerProfileStore.normalizePhone10(activeCustomerPhone)
                    )
            }

            ProfileSegment.DRIVER -> {
                profiles.firstOrNull { it.resolvedRole() == UserRole.DRIVER }
                    ?: UserProfileRecord(
                        role = UserRole.DRIVER.name,
                        fullName = "Muruganandam R",
                        phone = "9842188999",
                        badgeOrLicense = "TN57-2022-DL00482",
                        assignedVehicleReg = "TN 57 AC 7824",
                        addressOrBranch = "Dindigul Central Stand"
                    )
            }

            ProfileSegment.FLEET -> {
                profiles.firstOrNull { it.resolvedRole() == UserRole.OWNER }
                    ?: profiles.firstOrNull { it.resolvedRole() == UserRole.MANAGER }
                    ?: UserProfileRecord(
                        role = UserRole.OWNER.name,
                        fullName = "Max Track Fleet Command",
                        phone = "9842199000",
                        addressOrBranch = "Head Office, Dindigul",
                        assignedVehicleReg = "20 Cabs (TN57 Fleet)"
                    )
            }
        }
    }

    var fullName by remember(selectedSegment, currentRecord.id, currentRecord.fullName) {
        mutableStateOf(currentRecord.fullName.ifBlank { if (selectedSegment == ProfileSegment.DRIVER) "Muruganandam R" else "" })
    }
    var phone by remember(selectedSegment, currentRecord.id, currentRecord.phone) {
        mutableStateOf(currentRecord.phone.ifBlank { if (selectedSegment == ProfileSegment.DRIVER) "9842188999" else "" })
    }
    var email by remember(selectedSegment, currentRecord.id, currentRecord.email) { mutableStateOf(currentRecord.email) }
    var addressOrBranch by remember(selectedSegment, currentRecord.id, currentRecord.addressOrBranch) {
        mutableStateOf(currentRecord.addressOrBranch.ifBlank { if (selectedSegment == ProfileSegment.DRIVER) "Dindigul Central Stand" else "" })
    }
    var badgeOrLicense by remember(selectedSegment, currentRecord.id, currentRecord.badgeOrLicense) {
        mutableStateOf(currentRecord.badgeOrLicense.ifBlank { if (selectedSegment == ProfileSegment.DRIVER) "TN57-2022-DL00482" else "" })
    }
    var assignedVehicleReg by remember(selectedSegment, currentRecord.id, currentRecord.assignedVehicleReg) {
        mutableStateOf(currentRecord.assignedVehicleReg.ifBlank { if (selectedSegment == ProfileSegment.DRIVER) "TN 57 AC 7824" else "" })
    }
    var photoUri by remember(selectedSegment, currentRecord.id, currentRecord.photoUri) { mutableStateOf(currentRecord.photoUri) }
    var notes by remember(selectedSegment, currentRecord.id, currentRecord.notes) { mutableStateOf(currentRecord.notes) }

    // Driver Odometer & Live GPS State
    var morningOdometer by remember { mutableStateOf("45210") }
    var liveGpsEnabled by remember { mutableStateOf(true) }

    val todayDateFormatted = remember {
        java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(java.util.Date())
    }

    val matchedCustomerBookings = remember(selectedSegment, bookings, phone, activeCustomerPhone) {
        if (selectedSegment != ProfileSegment.CUSTOMER) {
            emptyList()
        } else {
            val clean = CustomerProfileStore.normalizePhone10(phone.ifBlank { activeCustomerPhone })
            if (clean.length == 10) {
                bookings.filter { CustomerProfileStore.normalizePhone10(it.customerMobile) == clean }
            } else {
                bookings.take(3)
            }
        }
    }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            photoUri = uri.toString()
            savedBannerText = if (isTa) "புகைப்படம் மாற்றப்பட்டது!" else "Photo selected."
        }
    }

    var avatarBitmap by remember(photoUri) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(photoUri) {
        avatarBitmap = if (photoUri.isNotBlank()) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(photoUri))?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
        } else {
            null
        }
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

    val segmentTitle = when (selectedSegment) {
        ProfileSegment.CUSTOMER -> if (isTa) "வாடிக்கையாளர்" else "Customer"
        ProfileSegment.DRIVER -> if (isTa) "ஓட்டுநர்" else "Driver"
        ProfileSegment.FLEET -> if (isTa) "ஃப்ளீட்" else "Fleet"
    }

    // Auto-switch GPS ON when driver types morning odometer
    fun onMorningOdometerChanged(newVal: String) {
        val digits = newVal.filter { it.isDigit() }.take(7)
        morningOdometer = digits
        if (digits.length >= 2) {
            liveGpsEnabled = true
            savedBannerText = if (isTa) {
                "காலை ஓடோமீட்டர் $digits km பதிவானது — Live GPS இயக்கத்தில் உள்ளது!"
            } else {
                "Morning Odometer $digits km logged — Live GPS Active!"
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        modifier = Modifier
            .fillMaxSize()
            .testTag("user_profiles_dialog"),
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
            Surface(
                color = MidnightNavy.copy(alpha = 0.96f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = onBack,
                            shape = RoundedCornerShape(12.dp),
                            color = GlassSurface,
                            border = BorderStroke(1.dp, MaxGold.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("profile_back_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = if (isTa) "பின்செல்" else "Back",
                                    tint = MaxGold,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.profilesTitle,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = MaxGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp
                                )
                            )
                            Text(
                                text = if (isTa) {
                                    "வாடிக்கையாளர் • ஓட்டுநர் • ஃப்ளீட்"
                                } else {
                                    "Customer • Driver • Fleet"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                    HorizontalDivider(color = MaxGold.copy(alpha = 0.4f))
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 3 Spacious Equal-Width Segments: வாடிக்கையாளர் | ஓட்டுநர் | ஃப்ளீட்
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileSegment.entries.forEach { segment ->
                        val isSel = selectedSegment == segment
                        val segLabel = when (segment) {
                            ProfileSegment.CUSTOMER -> if (isTa) "வாடிக்கையாளர்" else "Customer"
                            ProfileSegment.DRIVER -> if (isTa) "ஓட்டுநர்" else "Driver"
                            ProfileSegment.FLEET -> if (isTa) "ஃப்ளீட்" else "Fleet"
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedSegment = segment
                                    savedBannerText = null
                                    onSelectRole(segment.canonicalRole)
                                }
                                .testTag("profile_role_tab_${segment.name.lowercase()}"),
                            color = if (isSel) MaxGold else ElectricBlue.copy(alpha = 0.25f),
                            border = BorderStroke(
                                1.dp,
                                if (isSel) MaxGold else ElectricCyan.copy(alpha = 0.45f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = segLabel,
                                    color = if (isSel) MidnightNavy else TextPureWhite,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // ====================================================================
                // 1. DRIVER PROFILE: SMART ID CARD + 5 CORE FIELDS + AUTO-GPS ODOMETER
                // ====================================================================
                if (selectedSegment == ProfileSegment.DRIVER) {
                    // Header Row with Section Label & Live GPS Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Badge, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isTa) "ஓட்டுநர் ஸ்மார்ட் ஐடி அட்டை" else "DRIVER SMART DIGITAL ID",
                                color = ElectricCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        // Live GPS Toggle Button (Right Side of Driver Section Header)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (liveGpsEnabled) StatusGreenBg else StatusRed.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, if (liveGpsEnabled) StatusGreen else StatusRed.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .clickable { liveGpsEnabled = !liveGpsEnabled }
                                .testTag("driver_live_gps_toggle")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = if (liveGpsEnabled) Icons.Rounded.Navigation else Icons.Rounded.Radio,
                                    contentDescription = null,
                                    tint = if (liveGpsEnabled) StatusGreen else StatusRed,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (liveGpsEnabled) (if (isTa) "GPS ON ✔" else "GPS ON ✔") else (if (isTa) "GPS OFF ✖" else "GPS OFF ✖"),
                                    color = if (liveGpsEnabled) StatusGreen else StatusRed,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    // Stylish MAX TRACK Digital Driver ID Card
                    Surface(
                        color = GlassSurfaceDark,
                        border = BorderStroke(1.5.dp, MaxGold),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("driver_smart_id_card")
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            // Subtle geometric MT watermark
                            Text(
                                text = "MT",
                                fontFamily = OrbitronFontFamily,
                                fontSize = 78.sp,
                                fontWeight = FontWeight.Black,
                                color = MaxGold.copy(alpha = 0.06f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 10.dp, bottom = 4.dp)
                            )

                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                // ID Card Top Header
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "MAX TRACK",
                                            fontFamily = OrbitronFontFamily,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black,
                                            color = MaxGold,
                                            letterSpacing = 1.sp
                                        )
                                        Text(
                                            text = "JK LABS TN57 • COMMERCIAL PILOT",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ElectricCyan
                                        )
                                    }
                                    StatusBadge(
                                        label = if (isTa) "✓ சான்றிதழ் ஓட்டுநர்" else "✓ CERTIFIED PILOT",
                                        color = MaxGold,
                                        backgroundColor = MaxGold.copy(alpha = 0.18f)
                                    )
                                }

                                HorizontalDivider(color = MaxGold.copy(alpha = 0.25f))

                                // ID Card Body Row with Photo Box
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // One-tap photo upload avatar box
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MidnightNavy)
                                            .border(2.dp, MaxGold, RoundedCornerShape(12.dp))
                                            .clickable {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                            .testTag("profile_pick_photo_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (avatarBitmap != null) {
                                            Image(
                                                bitmap = avatarBitmap!!,
                                                contentDescription = "Driver Photo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.AccountCircle,
                                                contentDescription = "Driver Avatar",
                                                tint = MaxGold,
                                                modifier = Modifier.size(54.dp)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.35f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AddAPhoto,
                                                contentDescription = "Upload Photo",
                                                tint = TextPureWhite,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = fullName.ifBlank { "Muruganandam R" },
                                            color = TextPureWhite,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "📞 ${phone.ifBlank { "9842188999" }}",
                                            color = MaxGold,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "🪪 DL: ${badgeOrLicense.ifBlank { "TN57-2022-DL00482" }}",
                                            color = TextOffWhite,
                                            fontSize = 10.5.sp
                                        )
                                        Text(
                                            text = "🚕 கார்: ${assignedVehicleReg.ifBlank { "TN 57 AC 7824" }}",
                                            color = ElectricCyan,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                // Security bottom strip
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "ID: MT-DRV-${phone.takeLast(4).ifBlank { "7824" }}",
                                        fontSize = 9.5.sp,
                                        color = TextSilverBlue
                                    )
                                    Text(
                                        text = "● ${if (liveGpsEnabled) (if (isTa) "GPS இயங்குகிறது" else "LIVE GPS ACTIVE") else (if (isTa) "GPS முடக்கப்பட்டுள்ளது" else "GPS STANDBY")}",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (liveGpsEnabled) StatusGreen else StatusRed
                                    )
                                }
                            }
                        }
                    }

                    // STRICTLY 5 CLEAN INPUT FIELDS FOR DRIVER
                    // 1. Driver Name
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { if (it.length <= 80) fullName = it },
                        label = { Text(if (isTa) "1. ஓட்டுநர் பெயர் (Driver Name)" else "1. Driver Name") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = MaxGold) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )

                    // 2. Phone Number
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { if (it.length <= 20) phone = it },
                        label = { Text(if (isTa) "2. தொலைபேசி எண் (Phone Number)" else "2. Phone Number") },
                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, tint = ElectricCyan) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_phone_input")
                    )

                    // 3. Driving License Number
                    OutlinedTextField(
                        value = badgeOrLicense,
                        onValueChange = { if (it.length <= 60) badgeOrLicense = it },
                        label = { Text(if (isTa) "3. டிரைவிங் லைசன்ஸ் எண் (Driving License Number)" else "3. Driving License Number") },
                        leadingIcon = { Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = MaxGold) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_license_input")
                    )

                    // 4. ID Proof / Address
                    OutlinedTextField(
                        value = addressOrBranch,
                        onValueChange = { if (it.length <= 160) addressOrBranch = it },
                        label = { Text(if (isTa) "4. அடையாள எண் & முகவரி (ID Proof / Address)" else "4. ID Proof / Address") },
                        leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = ElectricCyan) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_address_input")
                    )

                    // 5. Today's Date + Morning Odometer KM (Auto-switches Live GPS ON)
                    Surface(
                        color = GlassSurfaceDark,
                        border = BorderStroke(1.2.dp, MaxGold.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaxGold, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = if (isTa) "5. இன்றைய தேதி & காலை ஓடோமீட்டர்" else "5. Today's Date + Morning Odometer",
                                        color = MaxGold,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Surface(
                                    color = ElectricBlue.copy(alpha = 0.3f),
                                    border = BorderStroke(0.8.dp, ElectricCyan),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "📅 $todayDateFormatted",
                                        color = ElectricCyan,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = morningOdometer,
                                onValueChange = ::onMorningOdometerChanged,
                                label = { Text(if (isTa) "காலை ஓடோமீட்டர் கி.மீ (Morning KM)" else "Morning Odometer KM") },
                                leadingIcon = { Icon(Icons.Rounded.DateRange, contentDescription = null, tint = ElectricCyan) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    fontFamily = OrbitronFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaxGold
                                ),
                                colors = fieldColors,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_odometer_input")
                            )

                            Text(
                                text = if (isTa) {
                                    "⚡ காலை ஓடோமீட்டர் உள்ளிட்டவுடன் Live GPS தானாக இயங்கி ஷிப்ட் தொடக்கம் பதிவாகும்."
                                } else {
                                    "⚡ Typing morning odometer reading automatically turns Live GPS ON and syncs shift start."
                                },
                                color = TextSilverBlue,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }

                // ====================================================================
                // 2. CUSTOMER PROFILE: DIGITAL MEMBER PASS + MINIMAL 3 FIELDS
                // ====================================================================
                if (selectedSegment == ProfileSegment.CUSTOMER) {
                    // Sleek MAX TRACK Digital Member Pass Card
                    Surface(
                        color = GlassSurfaceDark,
                        border = BorderStroke(1.5.dp, MaxGold),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customer_member_pass_card")
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "VIP",
                                fontFamily = OrbitronFontFamily,
                                fontSize = 78.sp,
                                fontWeight = FontWeight.Black,
                                color = MaxGold.copy(alpha = 0.06f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 10.dp, bottom = 4.dp)
                            )

                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.Star, contentDescription = null, tint = MaxGold, modifier = Modifier.size(16.dp))
                                        Column {
                                            Text(
                                                text = "MAX TRACK VIP PASS",
                                                fontFamily = OrbitronFontFamily,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Black,
                                                color = MaxGold,
                                                letterSpacing = 0.8.sp
                                            )
                                            Text(
                                                text = if (isTa) "டிஜிட்டல் உறுப்பினர் அட்டை" else "Digital Member Pass",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = ElectricCyan
                                            )
                                        }
                                    }
                                    StatusBadge(
                                        label = if (isTa) "★ விஐபி உறுப்பினர்" else "★ PRIVILEGE",
                                        color = StatusGreen,
                                        backgroundColor = StatusGreenBg
                                    )
                                }

                                HorizontalDivider(color = MaxGold.copy(alpha = 0.25f))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MidnightNavy)
                                            .border(2.dp, MaxGold, RoundedCornerShape(12.dp))
                                            .clickable {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                            .testTag("profile_pick_photo_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (avatarBitmap != null) {
                                            Image(
                                                bitmap = avatarBitmap!!,
                                                contentDescription = "Customer Photo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.AccountCircle,
                                                contentDescription = "Avatar",
                                                tint = ElectricCyan,
                                                modifier = Modifier.size(54.dp)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.35f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AddAPhoto,
                                                contentDescription = "Upload Photo",
                                                tint = TextPureWhite,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = fullName.ifBlank { if (isTa) "வாடிக்கையாளர்" else "MAX TRACK Guest" },
                                            color = TextPureWhite,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "📱 ${phone.ifBlank { activeCustomerPhone.ifBlank { "98XXXXXXXX" } }}",
                                            color = MaxGold,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (badgeOrLicense.isNotBlank()) {
                                            Text(
                                                text = "🆘 ${if (isTa) "அவசர எண்:" else "Emergency:"} $badgeOrLicense",
                                                color = TextOffWhite,
                                                fontSize = 10.5.sp
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = if (isTa) {
                                        "⚡ OTP / லாகின் இன்றி முதல் முன்பதிவில் உங்கள் எண் மூலம் தானாகவே உருவான அட்டை."
                                    } else {
                                        "⚡ Auto-created with your phone number on first booking — zero login/OTP barrier."
                                    },
                                    color = TextSilverBlue,
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp
                                )
                            }
                        }
                    }

                    // STRICTLY 3 CLEAN INPUT FIELDS FOR CUSTOMER
                    // 1. Customer Name
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { if (it.length <= 80) fullName = it },
                        label = { Text(if (isTa) "1. பெயர் (Customer Name)" else "1. Customer Name") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = MaxGold) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )

                    // 2. Phone Number
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { if (it.length <= 20) phone = it },
                        label = { Text(if (isTa) "2. தொலைபேசி எண் (Phone Number)" else "2. Phone Number") },
                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, tint = ElectricCyan) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_phone_input")
                    )

                    // 3. Emergency Contact Number
                    OutlinedTextField(
                        value = badgeOrLicense,
                        onValueChange = { if (it.length <= 60) badgeOrLicense = it },
                        label = { Text(if (isTa) "3. அவசரத் தொடர்பு எண் (Emergency Contact Number)" else "3. Emergency Contact Number") },
                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, tint = MaxGold) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_emergency_input")
                    )
                }

                // ====================================================================
                // 3. FLEET PROFILE: FULL OWNER & DISPATCH CONTROL CARD
                // ====================================================================
                if (selectedSegment == ProfileSegment.FLEET) {
                    GlassCard(goldAccent = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MidnightNavy)
                                    .border(2.dp, MaxGold, RoundedCornerShape(12.dp))
                                    .clickable {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("profile_pick_photo_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (avatarBitmap != null) {
                                    Image(
                                        bitmap = avatarBitmap!!,
                                        contentDescription = "Fleet Avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = "Avatar",
                                        tint = MaxGold,
                                        modifier = Modifier.size(52.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                StatusBadge(
                                    label = if (isTa) "ஃப்ளீட் உரிமையாளர் & மேலாளர்" else "Fleet Owner & Manager",
                                    color = StatusGreen,
                                    backgroundColor = StatusGreenBg
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = fullName.ifBlank { "Max Track Fleet Command" },
                                    color = TextPureWhite,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isTa) "20+ காப் மேலாண்மை & நேரடி ரேடார்" else "20+ Cabs Live Radar & Central Accounts",
                                    color = TextSilverBlue,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { if (it.length <= 80) fullName = it },
                        label = { Text(if (isTa) "உரிமையாளர் / மேலாளர் பெயர்" else "Owner / Manager Name") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = MaxGold) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { if (it.length <= 20) phone = it },
                        label = { Text(if (isTa) "தொடர்பு எண் (Contact Mobile)" else "Contact Mobile") },
                        leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null, tint = ElectricCyan) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_phone_input")
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { if (it.length <= 100) email = it },
                        label = { Text(if (isTa) "மின்னஞ்சல் (Email)" else "Email") },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, tint = ElectricCyan) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_email_input")
                    )

                    OutlinedTextField(
                        value = addressOrBranch,
                        onValueChange = { if (it.length <= 160) addressOrBranch = it },
                        label = { Text(if (isTa) "தலைமையகம் / டிஸ்பேட்ச் கிளை" else "Head Office / Dispatch Branch") },
                        leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaxGold) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_address_input")
                    )

                    OutlinedTextField(
                        value = badgeOrLicense,
                        onValueChange = { if (it.length <= 60) badgeOrLicense = it },
                        label = { Text(if (isTa) "உரிமையாளர் / மேலாளர் ஐடி & GST" else "Owner / Manager ID & GST") },
                        leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, tint = ElectricCyan) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_emergency_input")
                    )

                    OutlinedTextField(
                        value = assignedVehicleReg,
                        onValueChange = { if (it.length <= 32) assignedVehicleReg = it },
                        label = { Text(if (isTa) "நிர்வாக ஃப்ளீட் வரம்பு (Managed Fleet)" else "Managed Fleet Scope") },
                        leadingIcon = { Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = MaxGold) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (it.length <= 300) notes = it },
                        label = { Text(if (isTa) "கூடுதல் குறிப்புகள்" else "Preferences / Notes") },
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!savedBannerText.isNullOrBlank()) {
                    Surface(
                        color = StatusGreenBg,
                        border = BorderStroke(1.dp, StatusGreen.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = StatusGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = savedBannerText!!,
                                color = TextPureWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Single "சுயவிவரத்தை சேமி" Button
                GoldGradientButton(
                    text = strings.saveProfileCta,
                    icon = Icons.Rounded.Save,
                    testTag = "save_profile_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onSaveProfile(
                            canonicalRole,
                            fullName,
                            phone,
                            if (selectedSegment == ProfileSegment.FLEET) email else "",
                            if (selectedSegment == ProfileSegment.CUSTOMER) "" else addressOrBranch,
                            badgeOrLicense,
                            if (selectedSegment == ProfileSegment.CUSTOMER) "" else assignedVehicleReg,
                            photoUri,
                            if (selectedSegment == ProfileSegment.FLEET) notes else ""
                        )
                        savedBannerText = if (isTa) {
                            "$segmentTitle சுயவிவரம் சேமிக்கப்பட்டது!"
                        } else {
                            "$segmentTitle profile saved."
                        }
                    }
                )

                // Past Bookings Section for Customer
                if (selectedSegment == ProfileSegment.CUSTOMER) {
                    HorizontalDivider(color = ElectricCyan.copy(alpha = 0.25f))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_past_bookings"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isTa) "கடந்த பயணங்கள் (Past Bookings)" else "PAST BOOKINGS",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = MaxGold,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                            Text(
                                text = "${matchedCustomerBookings.size}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        if (matchedCustomerBookings.isEmpty()) {
                            Text(
                                text = if (isTa) "இந்த எண்ணில் இன்னும் பயணங்கள் இல்லை." else "No past bookings linked to this phone number yet.",
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                            )
                        } else {
                            matchedCustomerBookings.take(5).forEach { bk ->
                                Surface(
                                    color = GlassSurfaceDark,
                                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(bk.bookingRef, color = MaxGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            Text(bk.resolvedStatus().displayName, color = ElectricCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Text("${bk.pickupLocation} → ${bk.dropLocation}", color = TextPureWhite, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("${bk.journeyDate} • ₹${bk.effectiveFareInr()}", color = TextSilverBlue, fontSize = 11.sp)
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                OutlinedButton(
                                                    onClick = { onOpenLiveTrack(bk.id) },
                                                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Navigation, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(13.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(if (isTa) "GPS" else "Track", color = ElectricCyan, fontSize = 10.sp)
                                                }
                                                OutlinedButton(
                                                    onClick = { onRebook(bk) },
                                                    border = BorderStroke(1.dp, MaxGold.copy(alpha = 0.8f)),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = MaxGold, modifier = Modifier.size(13.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(if (isTa) "மீண்டும்" else "Rebook", color = MaxGold, fontSize = 10.sp)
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
        }
    }
}
