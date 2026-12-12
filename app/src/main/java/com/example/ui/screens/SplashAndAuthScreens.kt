package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.DeveloperPartnerFooter
import com.example.ui.components.MaxTrackWordmark
import com.example.ui.components.dialPhoneNumber
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.TextPureWhite
import kotlinx.coroutines.delay

@Composable
fun MaxTrackSplashScreen(
    onSplashFinished: () -> Unit,
    autoAdvanceMillis: Long = 2200L
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val pulseTransition = rememberInfiniteTransition(label = "splash_pulse")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    LaunchedEffect(autoAdvanceMillis) {
        if (autoAdvanceMillis > 0L) {
            delay(autoAdvanceMillis)
            onSplashFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .clickable(onClick = onSplashFinished)
            .testTag("splash_screen")
    ) {
        Image(
            painter = painterResource(id = R.drawable.max_track_splash_art),
            contentDescription = stringResource(R.string.brand_full_title),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.45f)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MidnightNavy.copy(alpha = 0.82f),
                            MidnightNavy.copy(alpha = 0.35f),
                            MidnightNavy.copy(alpha = 0.55f),
                            MidnightNavy.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(12.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 420.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(136.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(listOf(MaxGold, ElectricCyan, MaxGold)),
                            shape = RoundedCornerShape(30.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.max_track_logo),
                        contentDescription = stringResource(R.string.cd_brand_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(Modifier.height(22.dp))
                MaxTrackWordmark(fontSize = 32.sp)
                Spacer(Modifier.height(8.dp))

                Text(
                    text = strings.tagline,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = ElectricCyan.copy(alpha = glowAlpha),
                        letterSpacing = 2.4.sp,
                        fontSize = 12.sp
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ElectricBlue.copy(alpha = 0.3f))
                        .border(1.dp, MaxGold.copy(alpha = 0.7f), RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaxGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.locationShort,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = TextPureWhite,
                            letterSpacing = 2.sp,
                            fontSize = 12.sp
                        )
                    )
                }

                Spacer(Modifier.height(28.dp))

                LinearProgressIndicator(
                    modifier = Modifier
                        .width(180.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MaxGold,
                    trackColor = ElectricCyan.copy(alpha = 0.25f)
                )
            }

            DeveloperPartnerFooter(
                onCallPartner = { dialPhoneNumber(context, "9600664552") },
                modifier = Modifier.widthIn(max = 380.dp)
            )
        }
    }
}
