package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DindigulLocations
import com.example.ui.components.DeveloperPartnerFooter
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.dialPhoneNumber
import com.example.ui.components.openLocationInMaps
import com.example.ui.components.openWhatsAppBooking
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.TextOffWhite
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue

@Composable
fun ContactScreen() {
    val context = LocalContext.current
    val strings = LocalAppStrings.current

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
            GlassCard(goldAccent = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.contactHeroSubtitle,
                            style = MaterialTheme.typography.labelSmall.copy(color = MaxGold)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.contactHeroTitle,
                            style = MaterialTheme.typography.headlineMedium.copy(color = TextPureWhite)
                        )
                    }
                    StatusBadge("LIVE 24x7", StatusGreen, StatusGreenBg)
                }

                Spacer(Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ContactCallRow(
                        label = "Primary Landline Dispatch",
                        displayNumber = stringResource(R.string.emergency_phone_display),
                        callLabel = strings.callNow,
                        accent = MaxGold,
                        testTag = "contact_call_landline",
                        onClick = { dialPhoneNumber(context, "04512888777") }
                    )
                    ContactCallRow(
                        label = "24x7 Booking Hotline 1",
                        displayNumber = stringResource(R.string.support_phone_2_display),
                        callLabel = strings.callNow,
                        accent = ElectricCyan,
                        testTag = "contact_call_mobile_1",
                        onClick = { dialPhoneNumber(context, "7094888777") }
                    )
                    ContactCallRow(
                        label = "24x7 Booking Hotline 2",
                        displayNumber = stringResource(R.string.support_phone_3_display),
                        callLabel = strings.callNow,
                        accent = StatusGreen,
                        testTag = "contact_call_mobile_2",
                        onClick = { dialPhoneNumber(context, "7603883344") }
                    )
                }

                Spacer(Modifier.height(14.dp))

                GoldGradientButton(
                    text = strings.whatsappBookingCta,
                    icon = Icons.Rounded.Chat,
                    testTag = "contact_whatsapp_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        openWhatsAppBooking(
                            context,
                            "Hello MAX TRACK Dindigul, I would like to book a cab. Pickup: ___ Drop: ___ Date/Time: ___"
                        )
                    }
                )
            }

            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaxGold, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.headOfficeTitle,
                        style = MaterialTheme.typography.labelLarge.copy(color = MaxGold)
                    )
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "MAX TRACK CALL TAXI & CAB SERVICE",
                    style = MaterialTheme.typography.titleMedium.copy(color = TextPureWhite, fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "No. 42, Near New Bus Stand, Palani Main Road,\nDindigul, Tamil Nadu - 624001, India",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSilverBlue)
                )

                Spacer(Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            openLocationInMaps(
                                context,
                                DindigulLocations.CENTER_LAT,
                                DindigulLocations.CENTER_LNG,
                                "Max Track Call Taxi Office, Dindigul"
                            )
                        }
                        .testTag("contact_office_map_card")
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(listOf(Color(0xFF06163E), Color(0xFF0C2A75))))
                    ) {
                        val w = size.width
                        val h = size.height
                        val step = 28.dp.toPx()
                        var x = 0f
                        while (x < w) {
                            drawLine(ElectricCyan.copy(alpha = 0.1f), Offset(x, 0f), Offset(x, h), 1f)
                            x += step
                        }
                        var y = 0f
                        while (y < h) {
                            drawLine(ElectricCyan.copy(alpha = 0.1f), Offset(0f, y), Offset(w, y), 1f)
                            y += step
                        }
                        drawLine(ElectricBlue.copy(alpha = 0.7f), Offset(0f, h * 0.56f), Offset(w, h * 0.44f), 5.dp.toPx())
                        drawLine(ElectricCyan.copy(alpha = 0.55f), Offset(w * 0.48f, 0f), Offset(w * 0.52f, h), 4.dp.toPx())

                        val pin = Offset(w * 0.5f, h * 0.5f)
                        drawCircle(MaxGold.copy(alpha = 0.25f), 28.dp.toPx(), pin)
                        drawCircle(MaxGold, 9.dp.toPx(), pin)
                        drawCircle(MidnightNavy, 4.dp.toPx(), pin)
                    }

                    Surface(
                        color = MidnightNavy.copy(alpha = 0.85f),
                        border = BorderStroke(0.8.dp, MaxGold.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Palani Main Rd • Dindigul 624001",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaxGold),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        openLocationInMaps(
                            context,
                            DindigulLocations.CENTER_LAT,
                            DindigulLocations.CENTER_LNG,
                            "Max Track Call Taxi Office, Dindigul"
                        )
                    },
                    border = BorderStroke(1.dp, ElectricCyan),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("contact_open_maps_button")
                ) {
                    Icon(Icons.Rounded.Directions, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.navigateOfficeCta, color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                }
            }

            GlassCard {
                Text(
                    text = strings.customerAssuranceTitle,
                    style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AssuranceItem(Icons.Rounded.AccessTime, "Round-the-Clock Dispatch", "Instant allocation for local Dindigul, Palani, Kodaikanal, Madurai & Trichy airport rides.")
                    AssuranceItem(Icons.Rounded.Verified, "Verified TN57 Fleet", "Commercial permit, fitness-certified vehicles with experienced uniformed drivers.")
                    AssuranceItem(Icons.Rounded.Security, "Transparent Billing", "Clear local and outstation tariffs with printable digital invoices on every trip.")
                    AssuranceItem(Icons.Rounded.SupportAgent, "Dedicated Support", "Immediate human operator response on 0451-2 888 777 & WhatsApp.")
                }
            }

            DeveloperPartnerFooter(
                onCallPartner = { dialPhoneNumber(context, "9600664552") },
                compact = true
            )

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ContactCallRow(
    label: String,
    displayNumber: String,
    callLabel: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = MidnightNavy.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Call, contentDescription = "Call $displayNumber", tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                )
                Text(
                    text = displayNumber,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = TextPureWhite,
                        fontSize = 18.sp
                    )
                )
            }
            Surface(
                color = accent,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = callLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MidnightNavy,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun AssuranceItem(icon: ImageVector, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(imageVector = icon, contentDescription = null, tint = MaxGold, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(color = TextOffWhite, fontWeight = FontWeight.Bold)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
            )
        }
    }
}
