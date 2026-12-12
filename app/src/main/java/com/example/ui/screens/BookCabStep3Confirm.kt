package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AcVariant
import com.example.data.model.AdvanceFareBreakdown
import com.example.data.model.Booking
import com.example.data.model.BookingAdvanceStatus
import com.example.data.model.BookingPaymentVerification
import com.example.data.model.FleetVehicle
import com.example.data.model.OwnerPaymentMasterConfig
import com.example.data.model.OwnerPaymentMasterEngine
import com.example.data.model.OwnerPaymentMasterStore
import com.example.data.model.SlotVehicleOffer
import com.example.data.model.TripRouteMode
import com.example.ui.components.MerchantQrCardAndroid
import com.example.ui.components.dialPhoneNumber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassInputBackground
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
import com.example.ui.theme.TextOffWhite
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue

enum class DispatchAlertStatus {
    AWAITING_ACCEPT,
    ACCEPTED,
    NO_FALLBACK
}

data class ConfirmedDispatchUiState(
    val booking: Booking,
    val assignedVehicle: FleetVehicle,
    val acVariant: AcVariant,
    val routeMode: TripRouteMode,
    val fareInr: Long,
    val dispatchStatus: DispatchAlertStatus = DispatchAlertStatus.AWAITING_ACCEPT,
    val remainingSec: Int = 60,
    val fallbackHistory: List<String> = emptyList(),
    val declinedVehicleIds: Set<String> = emptySet()
)

@Composable
fun BookCabStep3ConfirmContent(
    isTa: Boolean,
    pickupLocation: String,
    dropLocation: String,
    journeyDateLabel: String,
    pickupTime: String,
    durationFormatted: String,
    billedDistanceKm: Int,
    routeMode: TripRouteMode,
    passengerCount: Int,
    selectedOffer: SlotVehicleOffer,
    selectedAcVariant: AcVariant,
    finalFareInr: Long,
    paymentConfig: OwnerPaymentMasterConfig = OwnerPaymentMasterStore.activeConfigFlow.value,
    advanceBreakdown: AdvanceFareBreakdown = OwnerPaymentMasterEngine.computeAdvanceBreakdown(
        finalFareInr.toInt(),
        paymentConfig
    ),
    advancePaidToggle: Boolean = false,
    onToggleAdvancePaid: () -> Unit = {},
    utrRefInput: String = "",
    onUtrRefChange: (String) -> Unit = {},
    customerName: String,
    onCustomerNameChange: (String) -> Unit,
    customerMobile: String,
    onCustomerMobileChange: (String) -> Unit,
    otpSent: Boolean,
    generatedOtp: String,
    enteredOtp: String,
    onEnteredOtpChange: (String) -> Unit,
    otpError: String?,
    isOtpVerified: Boolean,
    isSubmitting: Boolean,
    onGetOtp: () -> Unit,
    onBack: () -> Unit,
    onConfirmBooking: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("wizard_step_3"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
        // Booking Summary Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, MaxGoldBorder)
        ) {
            Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isTa) "முன்பதிவு சுருக்கம்" else "BOOKING SUMMARY",
                        color = MaxGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ElectricCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = if (routeMode == TripRouteMode.ROUND_TRIP) {
                                if (isTa) "போய் வர" else "ROUND-TRIP"
                            } else {
                                if (isTa) "ஒரு வழி" else "ONE-WAY"
                            },
                            color = ElectricCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = "$pickupLocation ➔ $dropLocation",
                    color = TextPureWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$journeyDateLabel • $pickupTime (~$durationFormatted) • $passengerCount ${if (isTa) "பேர்" else "Pax"}",
                    color = TextSilverBlue,
                    fontSize = 11.sp
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${selectedOffer.vehicle.modelName} (${selectedAcVariant.label})",
                            color = TextPureWhite,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${selectedOffer.vehicle.regNumber} • ${selectedOffer.vehicle.driverName}",
                            color = TextSilverBlue,
                            fontSize = 10.5.sp
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "₹$finalFareInr",
                            color = MaxGold,
                            fontFamily = OrbitronFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("summary_final_fare")
                        )
                        Text(
                            text = "$billedDistanceKm km est.",
                            color = ElectricCyan,
                            fontSize = 10.sp
                        )
                    }
                }

                val toll = selectedOffer.tollAnalysis
                if (toll.plazaCount > 0 || !toll.autoIncluded) {
                    val tollPlazas = if (isTa) toll.plazaNamesTa else toll.plazaNamesEn
                    Surface(
                        color = MidnightNavy.copy(alpha = 0.78f),
                        border = BorderStroke(0.8.dp, MaxGoldBorder.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .testTag("wizard_toll_line_item")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isTa) toll.lineItemLabelTa else toll.lineItemLabelEn,
                                    color = TextOffWhite,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (tollPlazas.isNotEmpty() && toll.autoIncluded) {
                                    Text(
                                        text = tollPlazas.joinToString(" • "),
                                        color = ElectricCyan,
                                        fontSize = 9.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (toll.autoIncluded) "₹${toll.totalTollWithBufferInr} (+${toll.bufferPercent}%)" else "₹0",
                                color = MaxGold,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        // Inline 10-Digit Mobile + GET OTP + 4-Digit OTP Verification Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = GlassSurfaceDark,
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (isTa) "மொபைல் & விரைவு OTP உறுதிப்படுத்தல்" else "MOBILE & QUICK OTP VERIFICATION",
                            color = ElectricCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    if (isOtpVerified) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = StatusGreenBg,
                            border = BorderStroke(1.dp, StatusGreen)
                        ) {
                            Text(
                                text = if (isTa) "✓ உறுதி" else "✓ VERIFIED",
                                color = StatusGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = customerName,
                    onValueChange = onCustomerNameChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wizard_name_input"),
                    singleLine = true,
                    placeholder = {
                        Text(
                            if (isTa) "பயணி பெயர் (விருப்பம்)" else "Passenger Name (Optional)",
                            fontSize = 12.sp,
                            color = TextSilverBlue
                        )
                    },
                    colors = wizardTextFieldColors(),
                    shape = RoundedCornerShape(10.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customerMobile,
                        onValueChange = onCustomerMobileChange,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wizard_mobile_input"),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        placeholder = {
                            Text(
                                if (isTa) "10 இலக்க மொபைல் எண்" else "10-Digit Mobile Number",
                                fontSize = 12.sp,
                                color = TextSilverBlue
                            )
                        },
                        colors = wizardTextFieldColors(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Button(
                        onClick = onGetOtp,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = MidnightNavy
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("get_otp_btn")
                    ) {
                        Text(
                            text = if (otpSent) (if (isTa) "மீண்டும்" else "RESEND") else (if (isTa) "OTP பெறு" else "GET OTP"),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp
                        )
                    }
                }

                if (otpSent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isTa) "4 இலக்க OTP உள்ளிடவும்:" else "Enter 4-Digit OTP:",
                            color = TextSilverBlue,
                            fontSize = 11.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaxGold.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, MaxGold)
                        ) {
                            Text(
                                text = "OTP: $generatedOtp",
                                color = MaxGold,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = enteredOtp,
                        onValueChange = { raw -> onEnteredOtpChange(raw.filter { it.isDigit() }.take(4)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("otp_code_input"),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = TextPureWhite,
                            fontFamily = OrbitronFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 8.sp,
                            textAlign = TextAlign.Center
                        ),
                        placeholder = {
                            Text(
                                text = "• • • •",
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                color = TextSilverBlue
                            )
                        },
                        colors = wizardTextFieldColors(),
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                if (!otpError.isNullOrBlank()) {
                    Text(
                        text = otpError,
                        color = StatusRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = if (isTa) {
                        "⚡ உறுதிசெய்தவுடன் உரிமையாளர் & ஓட்டுநருக்கு உடனடி எச்சரிக்கை. 60 வினாடிகளில் ஏற்காவிட்டால் அடுத்த தயார் கார் தானாக ஒதுக்கப்படும்."
                    } else {
                        "⚡ Auto-Dispatch alerts Owner & Driver instantly. If unanswered in 60s or marked unavailable, MAX TRACK auto-reassigns the next active cab."
                    },
                    color = TextSilverBlue,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp
                )
            }
        }

        // 99% Automated Advance Payment & Company QR Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("step3_advance_qr_card"),
            shape = RoundedCornerShape(14.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, MaxGoldBorder)
        ) {
            Column(
                modifier = Modifier.padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isTa) {
                            "பயண முன்பணம் & நிறுவன QR (${advanceBreakdown.advancePercent}%)"
                        } else {
                            "ADVANCE PAYMENT & COMPANY QR (${advanceBreakdown.advancePercent}%)"
                        },
                        color = MaxGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (advancePaidToggle) StatusGreenBg else MaxGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, if (advancePaidToggle) StatusGreen else MaxGold)
                    ) {
                        Text(
                            text = if (advancePaidToggle) "ADVANCE PAID ✔" else "PAYMENT PENDING",
                            color = if (advancePaidToggle) StatusGreen else MaxGold,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                .testTag("step3_advance_status_badge")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = MidnightNavy.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Column(modifier = Modifier.padding(7.dp)) {
                            Text(
                                text = if (isTa) "மொத்தம்" else "Total Fare",
                                color = TextSilverBlue,
                                fontSize = 9.sp
                            )
                            Text(
                                text = "₹${advanceBreakdown.totalFareInr}",
                                color = TextPureWhite,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = MaxGold.copy(alpha = 0.13f),
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(0.9.dp, MaxGold.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(7.dp)) {
                            Text(
                                text = if (isTa) "முன்பணம் (${advanceBreakdown.advancePercent}%)" else "Advance (${advanceBreakdown.advancePercent}%)",
                                color = MaxGold,
                                fontSize = 9.sp
                            )
                            Text(
                                text = "₹${advanceBreakdown.advanceAmountInr}",
                                color = MaxGold,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.testTag("step3_advance_amount")
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = ElectricCyan.copy(alpha = 0.09f),
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(7.dp)) {
                            Text(
                                text = if (isTa) "முடிவில் மீதி" else "Balance",
                                color = ElectricCyan,
                                fontSize = 9.sp
                            )
                            Text(
                                text = "₹${advanceBreakdown.balanceAfterRideInr}",
                                color = ElectricCyan,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.testTag("step3_balance_amount")
                            )
                        }
                    }
                }

                MerchantQrCardAndroid(
                    config = paymentConfig,
                    amountInr = advanceBreakdown.advanceAmountInr,
                    isTa = isTa
                )

                OutlinedTextField(
                    value = utrRefInput,
                    onValueChange = onUtrRefChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("utr_ref_input"),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = if (isTa) {
                                "UPI UTR / பரிவர்த்தனை எண் (விருப்பம்)"
                            } else {
                                "UPI UTR / Transaction Ref (Optional)"
                            },
                            fontSize = 11.5.sp,
                            color = TextSilverBlue
                        )
                    },
                    colors = wizardTextFieldColors(),
                    shape = RoundedCornerShape(10.dp)
                )

                OutlinedButton(
                    onClick = onToggleAdvancePaid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .testTag("mark_advance_paid_toggle"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (advancePaidToggle) StatusGreen else MaxGold)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (advancePaidToggle) StatusGreen else MaxGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (advancePaidToggle) {
                            if (isTa) "முன்பணம் செலுத்திவிட்டேன் ✔" else "Advance Paid ✔ (Confirmed)"
                        } else {
                            if (isTa) {
                                "முன்பணம் செலுத்திவிட்டேன் (₹${advanceBreakdown.advanceAmountInr})"
                            } else {
                                "Mark Advance Paid (₹${advanceBreakdown.advanceAmountInr})"
                            }
                        },
                        color = if (advancePaidToggle) StatusGreen else MaxGold,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.5.sp
                    )
                }

                if (paymentConfig.requireAdvanceBeforeRide && !advancePaidToggle) {
                    Text(
                        text = if (isTa) {
                            "⚠ பயணம் தொடங்கும் முன் முன்பணத்தை QR மூலம் செலுத்தவும் (இப்போது முன்பதிவு தொடரலாம்)."
                        } else {
                            "⚠ Advance due before ride start via QR (you can still confirm booking now)."
                        },
                        color = MaxGold.copy(alpha = 0.9f),
                        fontSize = 10.sp,
                        lineHeight = 13.sp
                    )
                }
            }
        }
        } // end scrollable Column

        // Pinned Page 3 Footer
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
                modifier = Modifier.testTag("wizard_step3_back")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPureWhite, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isTa) "பின்" else "Back", color = TextPureWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onConfirmBooking,
                enabled = isOtpVerified && !isSubmitting,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("confirm_booking_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaxGold,
                    contentColor = MidnightNavy,
                    disabledContainerColor = MaxGold.copy(alpha = 0.35f),
                    disabledContentColor = MidnightNavy.copy(alpha = 0.6f)
                )
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isSubmitting) {
                        if (isTa) "பதிவு செய்கிறது..." else "CONFIRMING..."
                    } else {
                        if (isTa) "முன்பதிவை உறுதி செய்" else "CONFIRM BOOKING"
                    },
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.5.sp
                )
            }
        }
    }
}

@Composable
fun BookCabConfirmedDispatchContent(
    isTa: Boolean,
    state: ConfirmedDispatchUiState,
    liveBooking: Booking = state.booking,
    paymentConfig: OwnerPaymentMasterConfig = OwnerPaymentMasterStore.activeConfigFlow.value,
    paymentVerifications: Map<String, BookingPaymentVerification> = emptyMap(),
    onVerifyAdvance: (bookingRef: String, advanceAmountInr: Int) -> Unit = { _, _ -> },
    onAcceptDispatch: () -> Unit,
    onMarkUnavailable: () -> Unit,
    onLiveTrack: () -> Unit,
    onOpenWhatsApp: () -> Unit,
    onViewTrips: () -> Unit,
    onNewBooking: () -> Unit,
    onOpenFleet: () -> Unit
) {
    val context = LocalContext.current
    val paymentInfo = OwnerPaymentMasterEngine.parseAdvancePaymentInfo(
        booking = liveBooking,
        config = paymentConfig,
        verifications = paymentVerifications
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("booking_confirmed_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Confirmed Header Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = GlassSurface,
            border = BorderStroke(1.2.dp, MaxGoldBorder)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(22.dp))
                        Column {
                            Text(
                                text = if (isTa) "முன்பதிவு உறுதி செய்யப்பட்டது!" else "BOOKING CONFIRMED!",
                                color = StatusGreen,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Ref: ${state.booking.bookingRef} • ₹${state.fareInr} (${state.acVariant.label})",
                                color = MaxGold,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MidnightNavy.copy(alpha = 0.72f))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "${state.booking.pickupLocation} ➔ ${state.booking.dropLocation}",
                            color = TextPureWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                        Text(
                            text = "${state.booking.journeyDate} • ${state.booking.pickupTime} • ${state.booking.passengerCount} Pax",
                            color = TextSilverBlue,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${state.assignedVehicle.modelName} • ${state.assignedVehicle.regNumber}",
                                    color = MaxGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.testTag("assigned_car_label")
                                )
                                Text(
                                    text = "Driver: ${state.assignedVehicle.driverName} (${state.assignedVehicle.driverMobile})",
                                    color = TextOffWhite,
                                    fontSize = 11.sp
                                )
                            }
                            OutlinedButton(
                                onClick = { dialPhoneNumber(context, state.assignedVehicle.driverMobile) },
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, ElectricCyan),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = "Call Driver", tint = ElectricCyan, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Call", color = ElectricCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Confirmed Advance Payment Status Banner
                val isPaid = paymentInfo.status == BookingAdvanceStatus.PAID
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isPaid) StatusGreenBg else MaxGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, if (isPaid) StatusGreen else MaxGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirmed_payment_status_box")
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
                                text = if (isPaid) {
                                    "ADVANCE PAID ✔ (₹${paymentInfo.advanceAmountInr})"
                                } else {
                                    if (isTa) {
                                        "PAYMENT PENDING (₹${paymentInfo.advanceAmountInr} நிலுவை)"
                                    } else {
                                        "PAYMENT PENDING (₹${paymentInfo.advanceAmountInr} Due)"
                                    }
                                },
                                color = if (isPaid) StatusGreen else MaxGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.testTag("confirmed_payment_badge")
                            )
                            Text(
                                text = "${if (isTa) "மீதி" else "Bal"}: ₹${paymentInfo.balanceAfterRideInr}",
                                color = TextPureWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (paymentInfo.utrRef.isNotBlank()) {
                            Text(
                                text = "UTR: ${paymentInfo.utrRef}",
                                color = ElectricCyan,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (!isPaid) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isTa) {
                                        "பயணம் தொடங்கும் முன் QR மூலம் செலுத்தவும்"
                                    } else {
                                        "Pay advance via QR before ride start"
                                    },
                                    color = TextOffWhite,
                                    fontSize = 10.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        onVerifyAdvance(
                                            state.booking.bookingRef,
                                            paymentInfo.advanceAmountInr
                                        )
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaxGold,
                                        contentColor = MidnightNavy
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("confirmed_verify_advance_btn")
                                ) {
                                    Text(
                                        text = if (isTa) "முன்பணம் உறுதி" else "Confirm Paid",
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

        // Owner & Driver Auto-Dispatch + 60s Auto-Fallback Alert Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dispatch_alert_panel"),
            shape = RoundedCornerShape(14.dp),
            color = GlassSurfaceDark,
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isTa) "உரிமையாளர் & ஓட்டுநர் Dispatch எச்சரிக்கை" else "OWNER & DRIVER DISPATCH ALERT",
                        color = ElectricCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    when (state.dispatchStatus) {
                        DispatchAlertStatus.AWAITING_ACCEPT -> Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaxGold.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, MaxGold)
                        ) {
                            Text(
                                text = "⏱ ${state.remainingSec}s",
                                color = MaxGold,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        DispatchAlertStatus.ACCEPTED -> Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = StatusGreenBg,
                            border = BorderStroke(1.dp, StatusGreen)
                        ) {
                            Text(
                                text = "✓ ACCEPTED",
                                color = StatusGreen,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        DispatchAlertStatus.NO_FALLBACK -> Text("DESK ESCALATED", color = StatusRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (state.dispatchStatus == DispatchAlertStatus.AWAITING_ACCEPT) {
                    Text(
                        text = if (isTa) {
                            "60 வினாடிகளில் ஏற்காவிட்டாலோ 'கிடைக்கவில்லை' என குறித்தாலோ அடுத்த தயார் கார் தானாக ஒதுக்கப்படும்."
                        } else {
                            "60s Auto-Fallback active: If unanswered or marked unavailable, MAX TRACK automatically reassigns the next active cab in this class."
                        },
                        color = TextSilverBlue,
                        fontSize = 11.sp
                    )
                    LinearProgressIndicator(
                        progress = { (state.remainingSec / 60f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MaxGold,
                        trackColor = Color.White.copy(alpha = 0.14f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onAcceptDispatch,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("driver_accept_btn"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaxGold, contentColor = MidnightNavy),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Text(if (isTa) "ஏற்றுக்கொள்" else "Accept Dispatch", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        OutlinedButton(
                            onClick = onMarkUnavailable,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("driver_unavailable_btn"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.7f)),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = StatusRed, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isTa) "கிடைக்கவில்லை" else "Unavailable", color = StatusRed, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else if (state.dispatchStatus == DispatchAlertStatus.ACCEPTED) {
                    Text(
                        text = "✓ ${state.assignedVehicle.driverName} (${state.assignedVehicle.regNumber}) confirmed & ready for pickup.",
                        color = StatusGreen,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (state.fallbackHistory.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaxGold.copy(alpha = 0.14f))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        state.fallbackHistory.forEach { msg ->
                            Text("⚡ $msg", color = MaxGold, fontSize = 10.5.sp, lineHeight = 14.sp)
                        }
                    }
                }
            }
        }

        // Action Shortcuts
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onLiveTrack,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("post_book_live_track_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaxGold, contentColor = MidnightNavy)
            ) {
                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(if (isTa) "நேரடி கண்காணிப்பு" else "LIVE TRACK", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = onOpenWhatsApp,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StatusGreen)
            ) {
                Icon(Icons.Rounded.Chat, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("WhatsApp", color = StatusGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onViewTrips,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f))
            ) {
                Text(if (isTa) "என் பயணங்கள்" else "My Trips", color = TextPureWhite, fontSize = 11.5.sp)
            }
            OutlinedButton(
                onClick = onNewBooking,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaxGoldBorder)
            ) {
                Text(if (isTa) "+ புதிய பதிவு" else "+ New Booking", color = MaxGold, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        OutlinedButton(
            onClick = onOpenFleet,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.3f))
        ) {
            Text(if (isTa) "Dispatch வரிசையைத் திற" else "Open Fleet Dispatch Queue", color = TextSilverBlue, fontSize = 11.sp)
        }
    }
}

@Composable
internal fun wizardTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPureWhite,
    unfocusedTextColor = TextPureWhite,
    focusedContainerColor = GlassInputBackground,
    unfocusedContainerColor = GlassInputBackground,
    focusedBorderColor = MaxGold,
    unfocusedBorderColor = ElectricCyan.copy(alpha = 0.36f),
    cursorColor = MaxGold
)
