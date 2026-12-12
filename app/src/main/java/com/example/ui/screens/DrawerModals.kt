package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Booking
import com.example.data.model.BookingValidator
import com.example.data.model.FleetVehicle
import com.example.data.model.TariffPlan
import com.example.data.model.UserRole
import com.example.ui.components.DeveloperPartnerFooter
import com.example.ui.components.FareAdvisorDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.MaxTrackWordmark
import com.example.ui.components.dialPhoneNumber
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DeepRoyalBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MaxGoldBorder
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.TextOffWhite
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue

enum class DrawerModalType {
    MY_BOOKINGS,
    TARIFF,
    DRIVER_DUTY,
    PROFILES,
    APP_DOWNLOAD,
    ABOUT,
    TERMS,
    PRIVACY,
    PARTNER
}

@Composable
fun MaxTrackDrawerContent(
    activeRole: UserRole,
    activeDriverVehicle: FleetVehicle?,
    onOpenAbout: () -> Unit,
    onOpenBookings: () -> Unit,
    onOpenTariff: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenProfiles: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleDriverDuty: (FleetVehicle, Boolean) -> Unit,
    onOpenDriverDutyPicker: () -> Unit,
    onOpenPartnerProfile: () -> Unit,
    onShareApp: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isTa = strings.language == AppLanguage.TA

    ModalDrawerSheet(
        drawerContainerColor = MidnightNavy,
        drawerContentColor = TextOffWhite,
        modifier = Modifier
            .width(308.dp)
            .testTag("side_menu_drawer")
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
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.max_track_logo),
                        contentDescription = stringResource(R.string.cd_brand_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .border(1.2.dp, MaxGold, RoundedCornerShape(13.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        MaxTrackWordmark(fontSize = 17.sp)
                        Text(
                            text = strings.tagline,
                            style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan, fontSize = 8.5.sp)
                        )
                        Text(
                            text = if (isTa) "திண்டுக்கல் 24x7 கால் டாக்ஸி" else "Dindigul • ${activeRole.displayName}",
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
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isTa) "ஓட்டுநர் பணி நிலை" else "DRIVER DUTY TOGGLE",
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

                // 5 Core Requested Navigation Items
                DrawerMenuItem(
                    icon = Icons.Rounded.Info,
                    title = if (isTa) "அடிப்படை விவரங்கள் / MAX TRACK பற்றி" else "Basic Details / About MAX TRACK",
                    subtitle = if (isTa) "திண்டுக்கல் 24x7 மையம் • 0451-2 888 777" else "24x7 Dindigul Hub • 0451-2 888 777",
                    testTag = "drawer_item_about",
                    onClick = onOpenAbout
                )
                DrawerMenuItem(
                    icon = Icons.Rounded.ReceiptLong,
                    title = if (isTa) "என் முன்பதிவுகள் & டிஜிட்டல் ரசீதுகள்" else "My Bookings & Digital Invoices",
                    subtitle = if (isTa) "பயண விவரம், ரசீது & PDF" else "Trip history & instant digital invoices",
                    testTag = "drawer_item_bookings",
                    onClick = onOpenBookings
                )
                DrawerMenuItem(
                    icon = Icons.Rounded.CurrencyRupee,
                    title = if (isTa) "கட்டணம் & ரத்து விதிகள்" else "Tariff & Cancellation Rules",
                    subtitle = if (isTa) "4S/7S/12+ கட்டணம் & ரத்து விதிமுறைகள்" else "Live rates, batta & cancellation policy",
                    testTag = "drawer_item_tariff",
                    onClick = onOpenTariff
                )
                DrawerMenuItem(
                    icon = Icons.Rounded.Gavel,
                    title = if (isTa) "விதிமுறைகள் & நிபந்தனைகள்" else "Terms & Conditions",
                    subtitle = if (isTa) "கட்டணம், டோல், காத்திருப்பு & பாதுகாப்பு" else "Billing, waiting, toll & safety policy",
                    testTag = "drawer_item_terms",
                    onClick = onOpenTerms
                )
                DrawerMenuItem(
                    icon = Icons.Rounded.Lock,
                    title = if (isTa) "தனியுரிமைக் கொள்கை" else "Privacy Policy",
                    subtitle = if (isTa) "GPS இடம், தொலைபேசி & UPI பாதுகாப்பு" else "GPS location, phone & UPI data protection",
                    testTag = "drawer_item_privacy",
                    onClick = onOpenPrivacy
                )

                HorizontalDivider(color = ElectricCyan.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 2.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DrawerCompactChip(
                        icon = Icons.Rounded.AccountCircle,
                        label = if (isTa) "சுயவிவரம்" else "Profiles",
                        testTag = "drawer_item_profiles",
                        onClick = onOpenProfiles,
                        modifier = Modifier.weight(1f)
                    )
                    DrawerCompactChip(
                        icon = Icons.Rounded.ToggleOn,
                        label = if (isTa) "பணி" else "Duty",
                        testTag = "drawer_item_duty",
                        onClick = onOpenDriverDutyPicker,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DrawerCompactChip(
                        icon = Icons.Rounded.Language,
                        label = if (isTa) "தமிழ் / EN" else "EN / தமிழ்",
                        testTag = "drawer_item_language",
                        onClick = onToggleLanguage,
                        modifier = Modifier.weight(1f)
                    )
                    DrawerCompactChip(
                        icon = Icons.Rounded.Share,
                        label = if (isTa) "பகிர்" else "Share",
                        testTag = "drawer_item_share",
                        onClick = onShareApp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            DeveloperPartnerFooter(
                onCallPartner = onOpenPartnerProfile,
                compact = true,
                drawerVariant = true
            )
        }
    }
}

@Composable
private fun DrawerCompactChip(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = GlassSurfaceDark,
        border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.32f)),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .height(42.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = ElectricCyan, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                color = TextOffWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaxGold,
                modifier = Modifier.size(21.dp)
            )
            Spacer(Modifier.width(11.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = TextPureWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue, fontSize = 10.sp)
                )
            }
        }
    }
}

@Composable
fun MyBookingsInvoicesDialog(
    bookings: List<Booking>,
    activeCustomerPhone: String,
    onOpenLiveTrack: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isTa = strings.language == AppLanguage.TA
    val cleanActive = BookingValidator.normalizePhoneDigits(activeCustomerPhone)
    val sorted = remember(bookings, cleanActive) {
        if (cleanActive.length == 10) {
            bookings.sortedBy {
                if (BookingValidator.normalizePhoneDigits(it.customerMobile) == cleanActive) 0 else 1
            }
        } else {
            bookings
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        modifier = Modifier.testTag("my_bookings_dialog"),
        title = {
            Column {
                Text(
                    text = if (isTa) "என் முன்பதிவுகள் & ரசீதுகள்" else "MY BOOKINGS & DIGITAL INVOICES",
                    style = MaterialTheme.typography.titleMedium.copy(color = MaxGold, fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    text = if (isTa) "பயண நிலை மற்றும் ரசீது விவரம்" else "Trip status, fare & quick live tracking",
                    style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (sorted.isEmpty()) {
                    Text(
                        text = if (isTa) "முன்பதிவுகள் எதுவும் இல்லை." else "No bookings recorded yet.",
                        color = TextSilverBlue,
                        fontSize = 12.sp
                    )
                } else {
                    sorted.take(20).forEach { bk ->
                        val isMine = cleanActive.length == 10 &&
                            BookingValidator.normalizePhoneDigits(bk.customerMobile) == cleanActive
                        Surface(
                            color = GlassSurfaceDark,
                            border = BorderStroke(1.dp, if (isMine) MaxGold else ElectricCyan.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drawer_booking_row_${bk.bookingRef}")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(bk.bookingRef, color = MaxGold, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                    Text(bk.resolvedStatus().displayName, color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                                }
                                Text(
                                    text = "${bk.pickupLocation} → ${bk.dropLocation}",
                                    color = TextPureWhite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${bk.journeyDate} • ₹${bk.effectiveFareInr()}",
                                        color = TextSilverBlue,
                                        fontSize = 11.sp
                                    )
                                    TextButton(onClick = { onOpenLiveTrack(bk.id) }) {
                                        Text(
                                            text = if (isTa) "ரசீது & GPS" else "Invoice / Track",
                                            color = MaxGold,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isTa) "மூடு" else "CLOSE", color = MaxGold, fontWeight = FontWeight.Bold)
            }
        }
    )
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
    val isTa = strings.language == AppLanguage.TA
    var editingTariff by remember { mutableStateOf<TariffPlan?>(null) }
    var showFareAdvisor by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        title = {
            Column {
                Text(
                    text = if (isTa) "கட்டணம் & ரத்து விதிகள்" else "TARIFF & CANCELLATION RULES",
                    style = MaterialTheme.typography.titleMedium.copy(color = MaxGold, fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    text = if (isTa) "நேரடி கட்டணம் (மாற்ற விரும்பும் வகையைத் தட்டவும்)" else "Tap any category to edit live Dindigul rates",
                    style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan)
                )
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

                Surface(
                    color = GlassSurfaceDark,
                    border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tariff_cancellation_rules")
                ) {
                    Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isTa) "ரத்து & கட்டண விதிகள்" else "Cancellation & Tariff Rules",
                            color = MaxGold,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp
                        )
                        Text(
                            text = if (isTa) "• வண்டி புறப்படுவதற்கு முன்பு ரத்து செய்யக் கட்டணம் இல்லை." else "• Free cancellation prior to cab dispatch.",
                            color = TextOffWhite,
                            fontSize = 11.sp
                        )
                        Text(
                            text = if (isTa) "• வெளியூர் பயணங்களுக்கு தினசரி குறைந்தபட்ச கி.மீ, பேட்டா, டோல் & மலைக் கட்டணம் பொருந்தும்." else "• Outstation billing includes daily minimum km, batta, hill permits & tolls.",
                            color = TextOffWhite,
                            fontSize = 11.sp
                        )
                        Text(
                            text = if (isTa) "• ரத்து / நேர மாற்றத்திற்கு 0451-2 888 777 அழைக்கவும்." else "• For schedule edits or dispatch cancellation, call 0451-2 888 777.",
                            color = TextOffWhite,
                            fontSize = 11.sp
                        )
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
    val isTa = LocalAppStrings.current.language == AppLanguage.TA
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        modifier = Modifier.testTag("about_dialog"),
        title = {
            Column {
                MaxTrackWordmark(fontSize = 20.sp)
                Text(
                    text = if (isTa) "திண்டுக்கல் 24x7 அடுத்த தலைமுறை டாக்ஸி" else "NEXT GENERATION MOBILITY • DINDIGUL",
                    style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isTa) {
                        "MAX TRACK CALL TAXI & CAB SERVICE திண்டுக்கல் மாவட்டத்தின் நம்பகமான 24x7 உள்ளூர், வெளியூர் மற்றும் விமான நிலைய கால் டாக்ஸி சேவையாகும்."
                    } else {
                        "MAX TRACK CALL TAXI & CAB SERVICE is Dindigul's flagship 24x7 mobility platform serving local commutes, Palani & Kodaikanal hill tours, corporate rides, and Madurai & Trichy airport transfers."
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextOffWhite)
                )
                Text(
                    text = "24x7 Helpline: 0451-2 888 777 • 7094888777",
                    style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan, fontWeight = FontWeight.Bold)
                )
                HorizontalDivider(color = MaxGold.copy(alpha = 0.4f))
                Text(
                    "Digital Partner: JK RD INNOVATIONS\nDindigul, Tamil Nadu • www.jkrdinnovations.com",
                    style = MaterialTheme.typography.labelMedium.copy(color = MaxGold)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isTa) "மூடு" else "CLOSE", color = MaxGold) }
        }
    )
}

@Composable
fun TermsAndConditionsDialog(onDismiss: () -> Unit) {
    val isTa = LocalAppStrings.current.language == AppLanguage.TA
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        modifier = Modifier.testTag("terms_dialog"),
        title = {
            Text(
                text = if (isTa) "விதிமுறைகள் & நிபந்தனைகள்" else "TERMS & CONDITIONS",
                style = MaterialTheme.typography.titleLarge.copy(color = MaxGold, fontWeight = FontWeight.ExtraBold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    if (isTa) "1. கட்டணக் கணக்கு: உள்ளூர் பயணங்களுக்கு அடிப்படை கி.மீ + கூடுதல் கி.மீ கட்டணம். வெளியூர் பயணங்களுக்கு தினசரி குறைந்தபட்ச கி.மீ மற்றும் பேட்டா பொருந்தும்."
                    else "1. Fare Calculation: Local trips are billed from base km + extra km rate. Outstation trips include minimum daily billing and driver batta.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite)
                )
                Text(
                    if (isTa) "2. டோல்கேட் & அனுமதி: நெடுஞ்சாலை சுங்கச்சாவடிகள், மலை அனுமதி மற்றும் பார்க்கிங் கட்டணங்கள் வழித்தடப்படி சேர்க்கப்படும்."
                    else "2. Toll, Parking & Permit: Highway tolls, hill entry permits (Kodaikanal/inter-state), and airport parking fees apply as billed.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite)
                )
                Text(
                    if (isTa) "3. காத்திருப்பு நேரம்: முதல் 15 நிமிடங்கள் இலவசம்; கூடுதல் காத்திருப்புக்கு வாகன வகையின் படி மணி நேரக் கட்டணம்."
                    else "3. Waiting Charges: Complimentary 15 minutes at pickup; waiting beyond 15 minutes is billed per active tariff.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite)
                )
                Text(
                    if (isTa) "4. ரத்து விதிகள்: வண்டி புறப்படும் முன்பு இலவச ரத்து. மாற்றங்களுக்கு 0451-2 888 777 அழைக்கவும்."
                    else "4. Cancellations: Free cancellation before cab dispatch. Contact 0451-2 888 777 for schedule changes.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isTa) "புரிந்தது" else "UNDERSTOOD", color = MaxGold) }
        }
    )
}

@Composable
fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
    val isTa = LocalAppStrings.current.language == AppLanguage.TA
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        modifier = Modifier.testTag("privacy_dialog"),
        title = {
            Text(
                text = if (isTa) "தனியுரிமைக் கொள்கை" else "PRIVACY POLICY",
                style = MaterialTheme.typography.titleLarge.copy(color = MaxGold, fontWeight = FontWeight.ExtraBold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    if (isTa) "1. GPS இருப்பிடப் பயன்பாடு: பிக்-அப் இடத்தைக் கண்டறியவும், செயலில் உள்ள பயணத்தைக் கண்காணிக்கவும் மட்டுமே GPS பயன்படுத்தப்படும்."
                    else "1. GPS Location Usage: Location access is used strictly to set pickup locations and track active rides safely.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite)
                )
                Text(
                    if (isTa) "2. வாடிக்கையாளர் விவரம்: உங்கள் பெயர், தொலைபேசி எண் மற்றும் சேமித்த முகவரி விரைவு முன்பதிவு மற்றும் ரசீதுக்காக மட்டுமே பயன்படுத்தப்படும்."
                    else "2. Customer Profile & Mobile: Your name, phone number, and saved pickup address are stored strictly for booking dispatch and invoices—never sold to third parties.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite)
                )
                Text(
                    if (isTa) "3. UPI கட்டண பாதுகாப்பு: முன்பணம் UPI QR வழியாக நேரடியாக நிறுவனக் கணக்கிற்குச் செல்கிறது; கார்டு PIN விவரங்கள் சேமிக்கப்படாது."
                    else "3. Payment Privacy: UPI advance payments transfer directly to the official merchant account; no banking PIN or card data is stored.",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isTa) "மூடு" else "CLOSE", color = MaxGold) }
        }
    )
}

@Composable
fun JkRdPartnerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val isTa = LocalAppStrings.current.language == AppLanguage.TA
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        modifier = Modifier.testTag("jkrd_partner_dialog"),
        title = {
            Column {
                Text("JK RD INNOVATIONS", style = MaterialTheme.typography.titleLarge.copy(color = MaxGold, fontWeight = FontWeight.ExtraBold))
                Text(
                    text = if (isTa) "அதிகாரப்பூர்வ டிஜிட்டல் கூட்டாளர்" else "Official Digital Partner",
                    style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = GlassSurfaceDark,
                    border = BorderStroke(1.dp, MaxGoldBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Dindigul, Tamil Nadu, India", color = TextPureWhite, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        Text("www.jkrdinnovations.com", color = ElectricCyan, fontSize = 12.sp)
                        Text("Contact: 9600664552", color = MaxGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Text(
                    text = if (isTa) {
                        "MAX TRACK செயலி, நேரடி GPS ஓடோமீட்டர், AI பயண ஆலோசகர் மற்றும் தானியங்கி கட்டண அமைப்புகளை உருவாக்கிய தொழில்நுட்ப நிறுவனம்."
                    } else {
                        "Software, Cloud Fleet & AI Engineering partner powering MAX TRACK's live GPS odometer telemetry and bilingual booking automation."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite)
                )
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { dialPhoneNumber(context, "9600664552") }) {
                    Text(if (isTa) "அழை" else "CALL", color = ElectricCyan, fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.jkrdinnovations.com")))
                        }
                    }
                ) {
                    Text(if (isTa) "இணையதளம்" else "WEBSITE", color = ElectricCyan, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isTa) "மூடு" else "CLOSE", color = MaxGold, fontWeight = FontWeight.Bold) }
        }
    )
}

@Composable
fun AppDownloadDialog(
    onShareApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val isTa = LocalAppStrings.current.language == AppLanguage.TA
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightNavy,
        modifier = Modifier.testTag("app_download_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhoneAndroid,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = if (isTa) "MAX TRACK ஆப் பதிவிறக்கம்" else "Download MAX TRACK App",
                    color = MaxGold,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isTa) {
                        "உங்கள் குடும்பத்தினர் மற்றும் நண்பர்களுடன் MAX TRACK Android ஆப் & நேரடி புக்கிங் இணைப்பைப் பகிருங்கள்."
                    } else {
                        "Share the official MAX TRACK Android app & instant cab booking link with family and regular passengers."
                    },
                    color = TextOffWhite,
                    fontSize = 12.5.sp
                )
                Surface(
                    color = GlassSurfaceDark,
                    border = BorderStroke(1.dp, MaxGoldBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isTa) "24x7 திண்டுக்கல் & வெளியூர் டாக்ஸி சேவை" else "24x7 Dindigul & Outstation Cab Service",
                            color = TextPureWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = if (isTa) "நேரடி GPS • ஆன்லைன் கட்டணம் • தமிழ் & ஆங்கிலம்" else "Live GPS Tracking • Instant UPI QR • Tamil & English",
                            color = ElectricCyan,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isTa) "மூடு" else "CLOSE", color = TextSilverBlue, fontWeight = FontWeight.Bold)
            }
        },
        confirmButton = {
            OutlinedButton(
                onClick = onShareApp,
                border = BorderStroke(1.dp, MaxGold),
                modifier = Modifier.testTag("app_download_share_btn")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, tint = MaxGold, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isTa) "ஆப் பகிர்" else "Share App",
                    color = MaxGold,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    )
}
