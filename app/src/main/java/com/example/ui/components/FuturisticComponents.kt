package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.LocalTaxi
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.LocalTaxi
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.UserRole
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DeepRoyalBlue
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBorder
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceDark
import com.example.ui.theme.GridLineBlue
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MaxGoldBorder
import com.example.ui.theme.MaxGoldDeep
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.RoyalBlueEnd
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.TextOffWhite
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue
import kotlin.math.cos
import kotlin.math.sin

enum class MainNavTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    BOOK(Icons.Rounded.LocalTaxi, Icons.Outlined.LocalTaxi, "nav_tab_book"),
    MY_TRIPS(Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_tab_trips"),
    LIVE_TRACK(Icons.Rounded.MyLocation, Icons.Outlined.MyLocation, "nav_tab_track"),
    CONTACT(Icons.Rounded.SupportAgent, Icons.Outlined.SupportAgent, "nav_tab_contact"),
    FLEET(Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_tab_fleet");

    fun label(strings: AppStrings): String = when (this) {
        BOOK -> strings.tabBook
        MY_TRIPS -> strings.tabTrips
        LIVE_TRACK -> strings.tabLiveTrack
        CONTACT -> strings.tabContact
        FLEET -> strings.tabFleet
    }
}

fun dialPhoneNumber(context: Context, phoneNumber: String) {
    val sanitized = phoneNumber.replace("[^0-9+]".toRegex(), "")
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized"))
    context.startActivity(intent)
}

fun openWhatsAppBooking(context: Context, message: String) {
    val encoded = Uri.encode(message)
    val uri = Uri.parse("https://wa.me/917094888777?text=$encoded")
    val intent = Intent(Intent.ACTION_VIEW, uri)
    context.startActivity(intent)
}

fun openLocationInMaps(context: Context, lat: Double, lng: Double, label: String) {
    val encodedLabel = Uri.encode(label)
    val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($encodedLabel)")
    val intent = Intent(Intent.ACTION_VIEW, uri)
    context.startActivity(intent)
}

fun shareMaxTrackApp(context: Context) {
    val shareText = buildString {
        appendLine("MAX TRACK CALL TAXI & CAB SERVICE — Dindigul")
        appendLine("NEXT GENERATION MOBILITY")
        appendLine("24x7 Instant Cab Booking • Local, Outstation & Airport Transfers")
        appendLine("Helpline: 0451-2 888 777 | 7094888777 | 760 388 3344")
        append("Digital Partner: JK LABS TN57")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Max Track Call Taxi — Dindigul")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    context.startActivity(Intent.createChooser(intent, "Share Max Track"))
}

@Composable
fun MaxTrackFuturisticBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MidnightNavy, DeepRoyalBlue, RoyalBlueEnd, MidnightNavy)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val hexRadius = 38.dp.toPx()
            val hexHeight = (kotlin.math.sqrt(3.0) * hexRadius).toFloat()
            val xStep = hexRadius * 1.5f
            var col = 0
            var x = -hexRadius
            while (x < w + hexRadius) {
                var y = if (col % 2 == 0) 0f else hexHeight / 2f
                while (y < h + hexHeight) {
                    val hexPath = Path()
                    for (i in 0 until 6) {
                        val angle = Math.toRadians((60 * i).toDouble())
                        val px = x + hexRadius * cos(angle).toFloat()
                        val py = y + hexRadius * sin(angle).toFloat()
                        if (i == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
                    }
                    hexPath.close()
                    drawPath(
                        path = hexPath,
                        color = GridLineBlue,
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                    y += hexHeight
                }
                x += xStep
                col++
            }

            val streak1 = Path().apply {
                moveTo(-w * 0.1f, h * 0.16f)
                cubicTo(w * 0.25f, h * 0.03f, w * 0.65f, h * 0.22f, w * 1.1f, h * 0.08f)
            }
            drawPath(
                path = streak1,
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, ElectricCyan.copy(alpha = 0.35f), ElectricBlue.copy(alpha = 0.5f), Color.Transparent)
                ),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )

            val streak2 = Path().apply {
                moveTo(-w * 0.05f, h * 0.84f)
                cubicTo(w * 0.35f, h * 0.76f, w * 0.72f, h * 0.94f, w * 1.08f, h * 0.79f)
            }
            drawPath(
                path = streak2,
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, ElectricBlue.copy(alpha = 0.38f), MaxGold.copy(alpha = 0.24f), Color.Transparent)
                ),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricCyan.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.12f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.88f, h * 0.12f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(MaxGold.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(w * 0.12f, h * 0.88f),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.12f, h * 0.88f)
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    goldAccent: Boolean = false,
    cornerRadius: Dp = 18.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val borderBrush = if (goldAccent) {
        Brush.linearGradient(listOf(MaxGold.copy(alpha = 0.85f), ElectricCyan.copy(alpha = 0.55f), MaxGoldDeep.copy(alpha = 0.7f)))
    } else {
        Brush.linearGradient(listOf(ElectricCyan.copy(alpha = 0.45f), ElectricBlueBorder, MaxGoldBorder.copy(alpha = 0.35f)))
    }
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier.border(1.dp, borderBrush, shape),
        shape = shape,
        color = GlassSurface,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun GoldGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    testTag: String = "gold_action_button"
) {
    val shape = RoundedCornerShape(14.dp)
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier
            .height(54.dp)
            .testTag(testTag),
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = MidnightNavy
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = if (enabled) {
                        Brush.horizontalGradient(listOf(MaxGold, MaxGoldDeep))
                    } else {
                        Brush.horizontalGradient(listOf(MaxGold.copy(alpha = 0.4f), MaxGoldDeep.copy(alpha = 0.4f)))
                    },
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = MidnightNavy,
                    strokeWidth = 2.5.dp
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MidnightNavy,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = MidnightNavy,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun MaxTrackWordmark(
    fontSize: TextUnit = 18.sp,
    modifier: Modifier = Modifier
) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = MaxGold, fontWeight = FontWeight.ExtraBold)) {
                append(stringResource(R.string.brand_max))
            }
            append(" ")
            withStyle(SpanStyle(color = TextPureWhite, fontWeight = FontWeight.ExtraBold)) {
                append(stringResource(R.string.brand_track))
            }
        },
        fontFamily = OrbitronFontFamily,
        fontSize = fontSize,
        letterSpacing = 1.2.sp,
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
fun StatusBadge(
    label: String,
    color: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(backgroundColor)
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                color = color,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

@Composable
fun NetworkStatusBanner(
    isOnline: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    if (!isOnline) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("offline_network_banner"),
            color = StatusAmberBg,
            border = BorderStroke(0.8.dp, StatusAmber.copy(alpha = 0.7f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = "Offline",
                    tint = StatusAmber,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.offlineBanner,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextPureWhite, fontSize = 11.sp),
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
fun MaxTrackTopHeader(
    activeRole: UserRole,
    onMenuClick: () -> Unit,
    onProfileClick: () -> Unit,
    onToggleLanguage: () -> Unit,
    onEmergencyCallClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = GlassSurfaceDark,
        border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("header_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = stringResource(R.string.cd_open_drawer),
                        tint = MaxGold
                    )
                }

                Image(
                    painter = painterResource(id = R.drawable.max_track_logo),
                    contentDescription = stringResource(R.string.cd_brand_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .border(1.dp, MaxGold.copy(alpha = 0.85f), RoundedCornerShape(9.dp))
                )

                Spacer(Modifier.width(6.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MaxTrackWordmark(fontSize = 13.5.sp)
                        Spacer(Modifier.width(4.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(ElectricBlue.copy(alpha = 0.25f))
                                .border(0.6.dp, ElectricCyan.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(9.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = strings.locationShort,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 7.5.sp,
                                    color = ElectricCyan
                                ),
                                maxLines = 1
                            )
                        }
                    }
                    Text(
                        text = strings.tagline,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            color = TextSilverBlue,
                            letterSpacing = 0.7.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Instant EN / தமிழ் Language Switcher Pill
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onToggleLanguage)
                        .testTag("header_language_toggle"),
                    color = ElectricBlue.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.language.toggleLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = TextPureWhite,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            ),
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.width(4.dp))

                // User Profile Avatar Icon on Home Screen Global Title Card
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onProfileClick)
                        .testTag("header_profile_button"),
                    color = MaxGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, MaxGold.copy(alpha = 0.85f)),
                    shape = CircleShape
                ) {
                    Box(
                        modifier = Modifier.size(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = "User Profiles (${activeRole.displayName})",
                            tint = MaxGold,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(Modifier.width(4.dp))

                // Compact 24x7 SOS Call Button
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onEmergencyCallClick)
                        .testTag("header_emergency_call_button"),
                    color = StatusRedBg,
                    border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = stringResource(R.string.cd_emergency_call),
                            tint = MaxGold,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "SOS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                color = TextPureWhite,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MaxTrackBottomBar(
    selectedTab: MainNavTab,
    pendingDispatchCount: Int,
    onSelectTab: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = GlassSurfaceDark,
        border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainNavTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val label = tab.label(strings)
                val pillColor = if (isSelected) MaxGold.copy(alpha = 0.18f) else Color.Transparent
                val iconTint = if (isSelected) MaxGold else TextSilverBlue
                val labelColor = if (isSelected) MaxGold else TextSilverBlue

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(pillColor)
                        .border(
                            width = if (isSelected) 1.dp else 0.dp,
                            color = if (isSelected) MaxGold.copy(alpha = 0.65f) else Color.Transparent,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                        .testTag(tab.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = label,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        if (tab == MainNavTab.FLEET && pendingDispatchCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(StatusRed)
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            color = labelColor,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            letterSpacing = 0.2.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun MaxTrackNavigationRail(
    selectedTab: MainNavTab,
    onSelectTab: (MainNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    NavigationRail(
        modifier = modifier,
        containerColor = GlassSurfaceDark,
        contentColor = TextOffWhite,
        windowInsets = WindowInsets(0, 0, 0, 0)
    ) {
        Spacer(Modifier.height(12.dp))
        MainNavTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            val label = tab.label(strings)
            NavigationRailItem(
                selected = isSelected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                    Icon(
                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = label
                    )
                },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        maxLines = 1
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MidnightNavy,
                    selectedTextColor = MaxGold,
                    indicatorColor = MaxGold,
                    unselectedIconColor = TextSilverBlue,
                    unselectedTextColor = TextSilverBlue
                )
            )
        }
    }
}

@Composable
fun DeveloperPartnerFooter(
    onCallPartner: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GlassSurfaceDark.copy(alpha = 0.72f))
            .border(0.8.dp, MaxGoldBorder.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onCallPartner)
            .padding(horizontal = 16.dp, vertical = if (compact) 10.dp else 14.dp)
            .testTag("developer_partner_footer"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.digital_partner_label),
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaxGold,
                letterSpacing = 2.sp
            )
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.digital_partner_name),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = if (compact) 15.sp else 18.sp,
                color = TextPureWhite,
                letterSpacing = 1.6.sp
            )
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(MaxGold, MaxGoldDeep)))
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Call,
                contentDescription = null,
                tint = MidnightNavy,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.digital_partner_phone),
                style = MaterialTheme.typography.labelLarge.copy(
                    color = MidnightNavy,
                    fontSize = if (compact) 12.sp else 14.sp
                )
            )
        }
    }
}
