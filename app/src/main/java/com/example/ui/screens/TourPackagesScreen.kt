package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TariffPlan
import com.example.data.model.TourAndTariffEngine
import com.example.data.model.TourPackageDefinition
import com.example.data.model.VehicleSeatCategory
import com.example.ui.components.FareAdvisorDialog
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldGradientButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.dialPhoneNumber
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.TextOffWhite
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TourPackagesScreen(
    packages: List<TourPackageDefinition>,
    tariffs: List<TariffPlan>,
    onBookTour: (pickup: String, drop: String, passengers: Int) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isTa = strings.language == AppLanguage.TA
    var selectedCategory by remember { mutableStateOf(VehicleSeatCategory.SEATER_4) }
    var showFareAdvisor by remember { mutableStateOf(false) }

    val activeTariff = remember(tariffs, selectedCategory) {
        tariffs.firstOrNull { it.resolvedCategory() == selectedCategory }
    }
    val hillCharge = remember(activeTariff) {
        TourAndTariffEngine.extractHillChargeInr(activeTariff)
    }
    val enabledPackages = remember(packages) { packages.filter { it.enabled } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tour_packages_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Header + Live Owner Tariff Sync Strip
            GlassCard(goldAccent = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isTa) "திண்டுக்கல் சிறப்பு சுற்றுலா தொகுப்புகள்" else "DINDIGUL TOUR PACKAGES",
                            style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                        )
                        Text(
                            text = if (isTa) "நேரடி கட்டண சுற்றுலா" else "Live Tariff Tour Packages",
                            style = MaterialTheme.typography.headlineMedium.copy(color = TextPureWhite)
                        )
                    }
                    StatusBadge(
                        label = "${enabledPackages.size} TOURS",
                        color = MaxGold,
                        backgroundColor = MaxGold.copy(alpha = 0.16f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Vehicle Class Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VehicleSeatCategory.entries.forEach { cat ->
                        val selected = selectedCategory == cat
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedCategory = cat }
                                .testTag("tour_cat_${cat.name.lowercase()}"),
                            color = if (selected) MaxGold else MidnightNavy.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, if (selected) MaxGold else ElectricCyan.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat.displayName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (selected) MidnightNavy else TextPureWhite,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Live Owner Tariff Sync Banner
                Surface(
                    color = MidnightNavy.copy(alpha = 0.76f),
                    border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tour_live_tariff_strip")
                ) {
                    Text(
                        text = if (isTa) {
                            "நேரடி கட்டணம்: ₹${activeTariff?.outstationPerKmInr ?: 14}/கி.மீ • அடிப்படை ₹${activeTariff?.baseFareInr ?: 250} • பட்டா ₹${activeTariff?.driverBattaInr ?: 400} • மலை ₹$hillCharge"
                        } else {
                            "Live Owner Rate: ₹${activeTariff?.outstationPerKmInr ?: 14}/km • Base ₹${activeTariff?.baseFareInr ?: 250} • Batta ₹${activeTariff?.driverBattaInr ?: 400} • Hill ₹$hillCharge"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan, fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showFareAdvisor = true },
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("tour_open_ai_advisor")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaxGold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.aiFareAdvisorCta, color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            // 5 Dynamically Priced Dindigul Tour Package Cards
            enabledPackages.forEach { pkg ->
                val computed = remember(pkg, selectedCategory, tariffs) {
                    TourAndTariffEngine.computeDynamicTourPackage(pkg, selectedCategory, tariffs)
                }
                val defaultPax = when (selectedCategory) {
                    VehicleSeatCategory.SEATER_12_PLUS -> 10
                    VehicleSeatCategory.SEATER_7 -> 6
                    VehicleSeatCategory.SEATER_4 -> 4
                }

                GlassCard(
                    goldAccent = pkg.isHillStation || pkg.isAirportTransfer,
                    modifier = Modifier.testTag("tour_card_${pkg.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        pkg.isAirportTransfer -> Icons.Rounded.FlightTakeoff
                                        pkg.isHillStation -> Icons.Rounded.Terrain
                                        else -> Icons.Rounded.Explore
                                    },
                                    contentDescription = null,
                                    tint = MaxGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                StatusBadge(
                                    label = if (isTa) pkg.badgeTa else pkg.badgeEn,
                                    color = if (pkg.isHillStation) StatusGreen else ElectricCyan,
                                    backgroundColor = if (pkg.isHillStation) StatusGreenBg else ElectricCyan.copy(alpha = 0.14f)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (isTa) pkg.titleTa else pkg.titleEn,
                                style = MaterialTheme.typography.titleMedium.copy(color = TextPureWhite, fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = if (isTa) pkg.taglineTa else pkg.taglineEn,
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSilverBlue)
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "₹${computed.totalPackageFareInr}",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    color = MaxGold,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                modifier = Modifier.testTag("tour_price_${pkg.id}")
                            )
                            Text(
                                text = "${pkg.roundTripKm} km • ${pkg.days}D",
                                style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Surface(
                        color = MidnightNavy.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isTa) computed.formulaLabelTa else computed.formulaLabelEn,
                            style = MaterialTheme.typography.bodySmall.copy(color = TextOffWhite, fontSize = 11.sp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (if (isTa) pkg.highlightsTa else pkg.highlightsEn).forEach { hl ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MidnightNavy.copy(alpha = 0.65f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = hl,
                                    style = MaterialTheme.typography.labelSmall.copy(color = TextSilverBlue, fontSize = 10.sp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { dialPhoneNumber(context, "04512888777") },
                            border = BorderStroke(1.dp, StatusGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(0.42f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isTa) "அழை" else "CALL", color = StatusGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        GoldGradientButton(
                            text = if (isTa) "முன்பதிவு செய்" else "BOOK TOUR",
                            icon = Icons.AutoMirrored.Rounded.ArrowForward,
                            testTag = "tour_book_btn_${pkg.id}",
                            modifier = Modifier
                                .weight(0.58f)
                                .height(46.dp),
                            onClick = {
                                onBookTour(pkg.pickupDefault, pkg.destination, defaultPax)
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    if (showFareAdvisor) {
        FareAdvisorDialog(
            tariffs = tariffs,
            onDismiss = { showFareAdvisor = false }
        )
    }
}
