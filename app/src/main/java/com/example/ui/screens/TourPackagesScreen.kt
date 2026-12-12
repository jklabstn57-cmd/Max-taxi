package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Train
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdvanceFareBreakdown
import com.example.data.model.DestinationCategory
import com.example.data.model.DestinationDirectory
import com.example.data.model.DirectoryDestination
import com.example.data.model.OwnerPaymentMasterConfig
import com.example.data.model.OwnerPaymentMasterEngine
import com.example.data.model.OwnerPaymentMasterStore
import com.example.data.model.RouteTollAnalysis
import com.example.data.model.TariffPlan
import com.example.data.model.TollgateAnalyzer
import com.example.data.model.TollgateRemoteConfig
import com.example.data.model.TourAndTariffEngine
import com.example.data.model.TourPackageDefinition
import com.example.data.model.TripRouteMode
import com.example.data.model.VehicleSeatCategory
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.dialPhoneNumber
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MaxGoldBorder
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue

@Composable
fun TourPackagesScreen(
    packages: List<TourPackageDefinition>,
    tariffs: List<TariffPlan>,
    onBookTour: (pickup: String, drop: String, passengers: Int) -> Unit,
    tollgateConfig: TollgateRemoteConfig = TollgateAnalyzer.getActiveConfig(),
    paymentConfig: OwnerPaymentMasterConfig = OwnerPaymentMasterStore.activeConfigFlow.value
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isTa = strings.language == AppLanguage.TA
    var selectedSeatCategory by remember { mutableStateOf(VehicleSeatCategory.SEATER_4) }
    var activeDirCategory by remember { mutableStateOf(DestinationCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val activeTariff = remember(tariffs, selectedSeatCategory) {
        tariffs.firstOrNull { it.resolvedCategory() == selectedSeatCategory }
    }
    val hillCharge = remember(activeTariff) {
        TourAndTariffEngine.extractHillChargeInr(activeTariff)
    }

    val orderedDirectory = remember {
        val featuredOrder = listOf(
            "tour_kodaikanal",
            "tour_palani",
            "tour_madurai_airport",
            "dest_sabarimala",
            "dest_tirupati",
            "tour_munnar",
            "tour_rameshwaram"
        )
        val rankMap = featuredOrder.withIndex().associate { (i, id) -> id to i }
        DestinationDirectory.allDestinations.sortedBy { rankMap[it.id] ?: 999 }
    }

    val categoryCounts = remember(orderedDirectory) {
        mapOf(
            DestinationCategory.ALL to orderedDirectory.size,
            DestinationCategory.TEMPLES to orderedDirectory.count { it.category == DestinationCategory.TEMPLES },
            DestinationCategory.TOURISM to orderedDirectory.count { it.category == DestinationCategory.TOURISM },
            DestinationCategory.AIRPORTS to orderedDirectory.count { it.category == DestinationCategory.AIRPORTS },
            DestinationCategory.RAILWAY to orderedDirectory.count { it.category == DestinationCategory.RAILWAY }
        )
    }

    val filteredDestinations = remember(orderedDirectory, activeDirCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        orderedDirectory.filter { dest ->
            val matchesCat = activeDirCategory == DestinationCategory.ALL || dest.category == activeDirCategory
            if (!matchesCat) return@filter false
            if (q.isEmpty()) return@filter true
            dest.nameTa.lowercase().contains(q) ||
                dest.nameEn.lowercase().contains(q) ||
                dest.dropLocation.lowercase().contains(q) ||
                dest.regionTag.lowercase().contains(q)
        }
    }

    val defaultPax = when (selectedSeatCategory) {
        VehicleSeatCategory.SEATER_12_PLUS -> 12
        VehicleSeatCategory.SEATER_7 -> 6
        VehicleSeatCategory.SEATER_4 -> 4
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tour_packages_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("tour_directory_grid"),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            // Hero Header + Vehicle Selector + Search + Category Filter Tabs
            item(span = { GridItemSpan(maxLineSpan) }) {
                GlassCard(goldAccent = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTa) {
                                    "திண்டுக்கல் ${orderedDirectory.size}+ பயண இடங்கள்"
                                } else {
                                    "DINDIGUL ${orderedDirectory.size}+ DESTINATIONS"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                            )
                            Text(
                                text = if (isTa) {
                                    "ஆன்மீகம் • சுற்றுலா • ஏர்போர்ட் • ரயில்வே"
                                } else {
                                    "Temples • Tourism • Airports • Railway"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = TextPureWhite,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        StatusBadge(
                            label = "₹${activeTariff?.outstationPerKmInr ?: 14}/km",
                            color = StatusGreen,
                            backgroundColor = StatusGreenBg
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // Live Owner Tariff Sync Strip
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
                                "நேரடி கட்டணம்: ₹${activeTariff?.outstationPerKmInr ?: 14}/கி.மீ • பட்டா ₹${activeTariff?.driverBattaInr ?: 400} • மலை ₹$hillCharge • டோல் பஃபர்: ${if (tollgateConfig.autoIncludeToll) "+${tollgateConfig.tollBufferPercent}%" else "OFF"} • முன்பணம் ${paymentConfig.advancePercent}%"
                            } else {
                                "Live Owner Rate: ₹${activeTariff?.outstationPerKmInr ?: 14}/km • Batta ₹${activeTariff?.driverBattaInr ?: 400} • Hill ₹$hillCharge • Toll Buffer: ${if (tollgateConfig.autoIncludeToll) "+${tollgateConfig.tollBufferPercent}%" else "OFF"} • Advance ${paymentConfig.advancePercent}%"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = ElectricCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // Vehicle Class Switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VehicleSeatCategory.entries.forEach { cat ->
                            val selected = selectedSeatCategory == cat
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedSeatCategory = cat }
                                    .testTag("tour_cat_${cat.name.lowercase()}"),
                                color = if (selected) MaxGold else MidnightNavy.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, if (selected) MaxGold else ElectricCyan.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cat.displayName,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (selected) MidnightNavy else TextPureWhite,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(9.dp))

                    // Quick Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tour_search_input"),
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = if (isTa) "தேடு" else "Search",
                                tint = MaxGold,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = if (isTa) "அழி" else "Clear",
                                        tint = TextSilverBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        placeholder = {
                            Text(
                                text = if (isTa) {
                                    "கோவில், மலை, ஏர்போர்ட், ரயில்வே தேடவும்..."
                                } else {
                                    "Search 100+ temples, hills, airports, railway..."
                                },
                                fontSize = 12.sp,
                                color = TextSilverBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = MaxGoldBorder,
                            focusedTextColor = TextPureWhite,
                            unfocusedTextColor = TextPureWhite,
                            focusedContainerColor = MidnightNavy.copy(alpha = 0.85f),
                            unfocusedContainerColor = MidnightNavy.copy(alpha = 0.85f),
                            cursorColor = MaxGold
                        )
                    )

                    Spacer(Modifier.height(9.dp))

                    // 5 Category Filter Tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        DestinationCategory.entries.forEach { cat ->
                            val active = activeDirCategory == cat
                            val count = categoryCounts[cat] ?: 0
                            Surface(
                                onClick = { activeDirCategory = cat },
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) MaxGold else MidnightNavy.copy(alpha = 0.85f),
                                border = BorderStroke(
                                    1.dp,
                                    if (active) MaxGold else ElectricCyan.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.testTag("tour_cat_tab_${cat.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = when (cat) {
                                            DestinationCategory.TEMPLES -> Icons.Rounded.AccountBalance
                                            DestinationCategory.TOURISM -> Icons.Rounded.Terrain
                                            DestinationCategory.AIRPORTS -> Icons.Rounded.FlightTakeoff
                                            DestinationCategory.RAILWAY -> Icons.Rounded.Train
                                            DestinationCategory.ALL -> Icons.Rounded.Explore
                                        },
                                        contentDescription = null,
                                        tint = if (active) MidnightNavy else MaxGold,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    val baseLabel = if (isTa) {
                                        if (cat == DestinationCategory.ALL) "அனைத்தும்" else cat.labelTa
                                    } else {
                                        if (cat == DestinationCategory.ALL) "All" else cat.labelEn
                                    }
                                    Text(
                                        text = "$baseLabel (${if (cat == DestinationCategory.ALL) "$count+" else "$count"})",
                                        color = if (active) MidnightNavy else TextPureWhite,
                                        fontSize = 11.sp,
                                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Results Count Strip
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = if (isTa) {
                        "${filteredDestinations.size} இடங்கள் • தட்டினால் உடனே முன்பதிவு"
                    } else {
                        "Showing ${filteredDestinations.size} destinations • Tap any tile to book"
                    },
                    color = TextSilverBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .testTag("tour_directory_count")
                )
            }

            // 100+ Destination Tiles
            items(filteredDestinations, key = { it.id }) { dest ->
                val tollAnalysis = remember(dest.id, selectedSeatCategory, tollgateConfig) {
                    DestinationDirectory.analyzeDestinationToll(
                        dest = dest,
                        category = selectedSeatCategory,
                        tollgateConfig = tollgateConfig
                    )
                }
                val liveFare = remember(dest.id, selectedSeatCategory, tariffs, packages, tollgateConfig) {
                    DestinationDirectory.computeDestinationFare(
                        dest = dest,
                        category = selectedSeatCategory,
                        tariffs = tariffs,
                        featuredPackages = packages,
                        tollgateConfig = tollgateConfig
                    )
                }
                val advanceBreakdown = remember(liveFare, paymentConfig) {
                    OwnerPaymentMasterEngine.computeAdvanceBreakdown(liveFare.toInt(), paymentConfig)
                }

                DestinationDirectoryTileCard(
                    dest = dest,
                    isTa = isTa,
                    liveFareInr = liveFare,
                    advanceBreakdown = advanceBreakdown,
                    tollAnalysis = tollAnalysis,
                    onClick = {
                        onBookTour("Dindigul Bus Stand", dest.dropLocation, defaultPax)
                    }
                )
            }

            // 24x7 Custom Tour Support Footer
            item(span = { GridItemSpan(maxLineSpan) }) {
                GlassCard(goldAccent = false) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTa) "தனிப்பயன் சுற்றுலா உதவி (24x7)" else "Custom Multi-Day Tours (24x7)",
                                color = TextPureWhite,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "0451-2 888 777 • 7094888777",
                                color = TextSilverBlue,
                                fontSize = 11.sp
                            )
                        }
                        OutlinedButton(
                            onClick = { dialPhoneNumber(context, "04512888777") },
                            border = BorderStroke(1.dp, MaxGold),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, tint = MaxGold, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(strings.callNow, color = MaxGold, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationDirectoryTileCard(
    dest: DirectoryDestination,
    isTa: Boolean,
    liveFareInr: Long,
    advanceBreakdown: AdvanceFareBreakdown,
    tollAnalysis: RouteTollAnalysis,
    onClick: () -> Unit
) {
    val badgeText = when (dest.category) {
        DestinationCategory.TEMPLES -> if (isTa) "ஆன்மீகம்" else "Temple"
        DestinationCategory.TOURISM -> if (dest.isHill) {
            if (isTa) "மலை" else "Hill Tour"
        } else {
            if (isTa) "சுற்றுலா" else "Tourism"
        }
        DestinationCategory.AIRPORTS -> if (isTa) "ஏர்போர்ட்" else "Airport"
        DestinationCategory.RAILWAY -> if (isTa) "ரயில்வே" else "Railway"
        DestinationCategory.ALL -> ""
    }
    val badgeColor = when (dest.category) {
        DestinationCategory.TEMPLES -> MaxGold
        DestinationCategory.TOURISM -> StatusGreen
        DestinationCategory.AIRPORTS, DestinationCategory.RAILWAY, DestinationCategory.ALL -> ElectricCyan
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = GlassSurfaceDark,
        border = BorderStroke(1.dp, MaxGoldBorder.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tour_card_${dest.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeColor.copy(alpha = 0.14f),
                    border = BorderStroke(0.7.dp, badgeColor.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = when (dest.category) {
                                DestinationCategory.AIRPORTS -> Icons.Rounded.FlightTakeoff
                                DestinationCategory.RAILWAY -> Icons.Rounded.Train
                                DestinationCategory.TOURISM -> Icons.Rounded.Terrain
                                else -> Icons.Rounded.AccountBalance
                            },
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = badgeText,
                            color = badgeColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = "${dest.oneWayKm} ${if (isTa) "கி.மீ" else "km"}",
                    color = TextSilverBlue,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isTa) dest.nameTa else dest.nameEn,
                    color = TextPureWhite,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    lineHeight = 15.sp,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isTa) dest.nameEn else dest.nameTa,
                    color = TextSilverBlue,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "⏱ ${if (isTa) dest.durationTa else dest.durationEn} • ${
                    if (dest.routeMode == TripRouteMode.ONE_WAY) {
                        if (isTa) "ஒரு வழி" else "One-Way"
                    } else {
                        if (isTa) "சுற்றுப்பயணம்" else "Round-Trip"
                    }
                }",
                color = ElectricCyan,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (tollAnalysis.plazaCount > 0 && tollAnalysis.autoIncluded) {
                Text(
                    text = if (isTa) {
                        "🛣️ டோல் (${tollAnalysis.plazaCount}): ₹${tollAnalysis.totalTollWithBufferInr} (+${tollAnalysis.bufferPercent}%)"
                    } else {
                        "🛣️ Toll (${tollAnalysis.plazaCount}): ₹${tollAnalysis.totalTollWithBufferInr} (+${tollAnalysis.bufferPercent}%)"
                    },
                    color = MaxGold.copy(alpha = 0.9f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("tour_toll_${dest.id}")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = if (isTa) "தொடக்கம்" else "STARTS",
                        color = TextSilverBlue,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "₹$liveFareInr",
                        color = MaxGold,
                        fontFamily = OrbitronFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.testTag("tour_price_${dest.id}")
                    )
                    Text(
                        text = if (isTa) {
                            "முன்பணம் (${advanceBreakdown.advancePercent}%): ₹${advanceBreakdown.advanceAmountInr}"
                        } else {
                            "Adv (${advanceBreakdown.advancePercent}%): ₹${advanceBreakdown.advanceAmountInr}"
                        },
                        color = ElectricCyan,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("tour_advance_${dest.id}")
                    )
                }

                Surface(
                    onClick = onClick,
                    shape = RoundedCornerShape(8.dp),
                    color = MaxGold,
                    modifier = Modifier.testTag("tour_book_btn_${dest.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (isTa) "தேர்வு" else "Book",
                            color = MidnightNavy,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MidnightNavy,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }
    }
}
