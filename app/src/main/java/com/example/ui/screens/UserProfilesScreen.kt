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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.TextOffWhite
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue

@Composable
fun UserProfilesDialog(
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
    onDismiss: () -> Unit,
    activeCustomerPhone: String = "",
    bookings: List<Booking> = emptyList(),
    onOpenLiveTrack: (String) -> Unit = {},
    onRebook: (Booking) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isTa = strings.language == AppLanguage.TA
    var selectedRole by remember(initialRole) { mutableStateOf(initialRole) }

    val currentRecord = remember(profiles, selectedRole, activeCustomerPhone) {
        if (selectedRole == UserRole.CUSTOMER) {
            CustomerProfileStore.resolveActiveCustomer(profiles, activeCustomerPhone)
                ?: UserProfileRecord(
                    role = UserRole.CUSTOMER.name,
                    fullName = "",
                    phone = CustomerProfileStore.normalizePhone10(activeCustomerPhone)
                )
        } else {
            profiles.firstOrNull { it.resolvedRole() == selectedRole }
                ?: UserProfileRecord(
                    role = selectedRole.name,
                    fullName = when (selectedRole) {
                        UserRole.CUSTOMER -> "Dindigul Passenger"
                        UserRole.DRIVER -> "Muruganandam R"
                        UserRole.MANAGER -> "Operations Manager"
                        UserRole.OWNER -> "Max Track Proprietor"
                    }
                )
        }
    }

    var fullName by remember(selectedRole, currentRecord.id, currentRecord.fullName) { mutableStateOf(currentRecord.fullName) }
    var phone by remember(selectedRole, currentRecord.id, currentRecord.phone) { mutableStateOf(currentRecord.phone) }
    var email by remember(selectedRole, currentRecord.id, currentRecord.email) { mutableStateOf(currentRecord.email) }
    var addressOrBranch by remember(selectedRole, currentRecord.id, currentRecord.addressOrBranch) { mutableStateOf(currentRecord.addressOrBranch) }
    var badgeOrLicense by remember(selectedRole, currentRecord.id, currentRecord.badgeOrLicense) { mutableStateOf(currentRecord.badgeOrLicense) }
    var assignedVehicleReg by remember(selectedRole, currentRecord.id, currentRecord.assignedVehicleReg) { mutableStateOf(currentRecord.assignedVehicleReg) }
    var photoUri by remember(selectedRole, currentRecord.id, currentRecord.photoUri) { mutableStateOf(currentRecord.photoUri) }
    var notes by remember(selectedRole, currentRecord.id, currentRecord.notes) { mutableStateOf(currentRecord.notes) }

    val matchedCustomerBookings = remember(selectedRole, bookings, phone, activeCustomerPhone) {
        if (selectedRole != UserRole.CUSTOMER) {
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 20.dp)
                .testTag("user_profiles_dialog"),
            color = MidnightNavy,
            border = BorderStroke(1.2.dp, MaxGold.copy(alpha = 0.75f)),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = strings.profilesTitle,
                            style = MaterialTheme.typography.headlineMedium.copy(color = MaxGold)
                        )
                        Text(
                            text = if (isTa) "வாடிக்கையாளர் • ஓட்டுநர் • மேலாளர் • உரிமையாளர்" else "Customer • Driver • Manager • Owner",
                            style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_profiles_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeCta, tint = TextSilverBlue)
                    }
                }

                // 4 Distinct Role Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UserRole.entries.forEach { role ->
                        val isSel = selectedRole == role
                        val roleLabel = when (role) {
                            UserRole.CUSTOMER -> strings.roleCustomer
                            UserRole.DRIVER -> strings.roleDriver
                            UserRole.MANAGER -> strings.roleManager
                            UserRole.OWNER -> strings.roleOwner
                        }
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedRole = role
                                    onSelectRole(role)
                                }
                                .testTag("profile_role_tab_${role.name.lowercase()}"),
                            color = if (isSel) MaxGold else ElectricBlue.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, if (isSel) MaxGold else ElectricCyan.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = roleLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (isSel) MidnightNavy else TextPureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }

                // Profile Photo Card + Android Photo Picker
                GlassCard(goldAccent = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(MidnightNavy)
                                .border(2.dp, MaxGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarBitmap != null) {
                                Image(
                                    bitmap = avatarBitmap!!,
                                    contentDescription = "Profile Photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = "Default Avatar",
                                    tint = MaxGold,
                                    modifier = Modifier.size(56.dp)
                                )
                            }
                        }

                        Spacer(Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            StatusBadge(
                                label = selectedRole.displayName,
                                color = StatusGreen,
                                backgroundColor = StatusGreenBg
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = fullName.ifBlank { selectedRole.displayName },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = TextPureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            if (selectedRole == UserRole.CUSTOMER) {
                                Text(
                                    text = if (isTa) "OTP இன்றி முதல் முன்பதிவில் தானாக உருவாகும்" else "Auto-created on first booking • No OTP required",
                                    style = MaterialTheme.typography.labelSmall.copy(color = TextSilverBlue)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                border = BorderStroke(1.dp, ElectricCyan),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("profile_pick_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddAPhoto,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.selectPhotoCta,
                                    color = ElectricCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Role-specific editable fields
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { if (it.length <= 80) fullName = it },
                    label = { Text(if (isTa) "பெயர் (Name)" else "Name") },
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
                    label = {
                        Text(
                            if (selectedRole == UserRole.CUSTOMER) {
                                if (isTa) "தொலைபேசி எண் (Phone Number)" else "Phone Number"
                            } else {
                                "Contact Mobile"
                            }
                        )
                    },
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
                    label = {
                        Text(
                            when (selectedRole) {
                                UserRole.CUSTOMER -> if (isTa) "சேமிக்கப்பட்ட பிக்-அப் முகவரி (வீடு/அலுவலகம்)" else "Saved Pickup Address (Home/Work)"
                                UserRole.DRIVER -> "Primary Stand / Bay"
                                UserRole.MANAGER -> "Dispatch Branch"
                                UserRole.OWNER -> "Head Office Address"
                            }
                        )
                    },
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
                    label = {
                        Text(
                            when (selectedRole) {
                                UserRole.CUSTOMER -> if (isTa) "அவசர தொடர்பு எண் (Emergency Contact)" else "Emergency Contact"
                                UserRole.DRIVER -> "TN57 Driving License / Badge No."
                                UserRole.MANAGER -> "Manager Employee ID"
                                UserRole.OWNER -> "Proprietor / GST / Reg ID"
                            }
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, tint = ElectricCyan) },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_emergency_input")
                )

                if (selectedRole != UserRole.CUSTOMER) {
                    OutlinedTextField(
                        value = assignedVehicleReg,
                        onValueChange = { if (it.length <= 32) assignedVehicleReg = it },
                        label = {
                            Text(
                                if (selectedRole == UserRole.DRIVER) "Assigned Vehicle Reg (TN57)"
                                else "Managed Fleet Scope"
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = MaxGold) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 300) notes = it },
                    label = { Text(if (isTa) "கூடுதல் குறிப்புகள்" else "Preferences / Notes") },
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                GoldGradientButton(
                    text = strings.saveProfileCta,
                    icon = Icons.Rounded.Save,
                    testTag = "save_profile_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onSaveProfile(
                            selectedRole,
                            fullName,
                            phone,
                            email,
                            addressOrBranch,
                            badgeOrLicense,
                            assignedVehicleReg,
                            photoUri,
                            notes
                        )
                    }
                )

                if (selectedRole == UserRole.CUSTOMER) {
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
