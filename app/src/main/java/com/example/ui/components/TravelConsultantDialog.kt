package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.ConsultantHistoryTurn
import com.example.ai.MaxTrackAiService
import com.example.ai.MaxTrackVoiceTts
import com.example.ai.TravelConsultantReply
import com.example.data.model.Booking
import com.example.data.model.BookingValidator
import com.example.data.model.FleetVehicle
import com.example.data.model.TariffPlan
import com.example.data.model.TollgateAnalyzer
import com.example.data.model.TollgateRemoteConfig
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MaxGoldBorder
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.TextOffWhite
import com.example.ui.theme.TextPureWhite
import com.example.ui.theme.TextSilverBlue
import kotlinx.coroutines.launch

private data class ConsultantSamplePrompt(
    val label: String,
    val query: String,
    val tag: String
)

private val SAMPLE_PROMPTS = listOf(
    ConsultantSamplePrompt(
        label = "Sabarimala 2d • 7 Pax AC",
        query = "Sabarimala 2 days for 7 people in AC",
        tag = "consultant_sample_sabarimala_en"
    ),
    ConsultantSamplePrompt(
        label = "சபரிமலை 2 நாள் • 7 பேர் ஏசி",
        query = "சபரிமலை 2 நாள் 7 பேருக்கு ஏசி கார் எவ்வளவு ஆகும்?",
        tag = "consultant_sample_sabarimala_ta"
    ),
    ConsultantSamplePrompt(
        label = "Kodaikanal Family 2d",
        query = "Kodaikanal family trip for 6 people 2 days in AC",
        tag = "consultant_sample_kodai_en"
    ),
    ConsultantSamplePrompt(
        label = "பழனி 5 பேர் போய் வர",
        query = "நாங்க 5 பேர் மாலை 5 மணிக்கு பழனி கோயிலுக்கு போய் வரணும், என்ன கார் இருக்கு?",
        tag = "consultant_sample_palani_ta"
    )
)

@Composable
fun TravelConsultantDialog(
    vehicles: List<FleetVehicle>,
    existingBookings: List<Booking>,
    tariffs: List<TariffPlan>,
    initialReply: TravelConsultantReply?,
    voiceModeEnabled: Boolean,
    ttsController: MaxTrackVoiceTts,
    ttsSpeaking: Boolean,
    onToggleVoiceMode: (Boolean) -> Unit,
    onAutoFillWizard: (TravelConsultantReply, Boolean) -> Unit,
    onConfirmAndDispatch: (TravelConsultantReply, String, String, (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    tollgateConfig: TollgateRemoteConfig = TollgateAnalyzer.getActiveConfig()
) {
    val strings = LocalAppStrings.current
    val isTaUi = strings.language == AppLanguage.TA
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var replies by remember(initialReply?.id) {
        mutableStateOf(if (initialReply != null) listOf(initialReply) else emptyList())
    }
    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var quickName by remember { mutableStateOf("") }
    var quickMobile by remember { mutableStateOf("") }
    var dispatchError by remember { mutableStateOf<String?>(null) }
    var dispatchedRefByReply by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var activeSpeakingId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(replies.size) {
        if (replies.isNotEmpty()) {
            listState.animateScrollToItem(replies.lastIndex)
        }
    }

    fun sendQuery(overrideText: String? = null, fromVoice: Boolean = false) {
        val query = (overrideText ?: input).trim()
        if (query.isEmpty() || loading) return
        if (overrideText == null) input = ""
        dispatchError = null
        scope.launch {
            loading = true
            val history = replies.flatMap { r ->
                listOf(
                    ConsultantHistoryTurn(isUser = true, text = r.userQuery),
                    ConsultantHistoryTurn(isUser = false, text = "${r.conversationalGreeting} ${r.consultantAdvice}")
                )
            }
            val reply = MaxTrackAiService.consultTravelAndFleet(
                query = query,
                uiLanguage = strings.language,
                vehicles = vehicles,
                existingBookings = existingBookings,
                tariffs = tariffs,
                history = history,
                tollgateConfig = tollgateConfig
            )
            replies = replies + reply
            onAutoFillWizard(reply, false)
            if (voiceModeEnabled || fromVoice) {
                activeSpeakingId = reply.id
                ttsController.speak(reply.spokenScript, reply.detectedLanguage)
            }
            loading = false
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                input = spoken
                sendQuery(spoken, fromVoice = true)
            }
        }
    }

    fun launchConsultantVoice() {
        runCatching {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isTaUi) "ta-IN" else "en-IN")
                putExtra(
                    RecognizerIntent.EXTRA_PROMPT,
                    if (isTaUi) "தமிழ் அல்லது ஆங்கிலத்தில் பயண விவரம் சொல்லுங்கள்..." else "Ask your trip plan in Tamil or English..."
                )
            }
            voiceLauncher.launch(intent)
        }.onFailure {
            val fallbackQuery = if (isTaUi) {
                "சபரிமலை 2 நாள் 7 பேருக்கு ஏசி கார் எவ்வளவு ஆகும்?"
            } else {
                "Sabarimala 2 days for 7 people in AC"
            }
            input = fallbackQuery
            sendQuery(fallbackQuery, fromVoice = true)
        }
    }

    Dialog(
        onDismissRequest = {
            ttsController.stop()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 680.dp)
                .testTag("travel_consultant_dialog"),
            shape = RoundedCornerShape(18.dp),
            color = MidnightNavy,
            border = BorderStroke(1.2.dp, MaxGoldBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaxGold, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isTaUi) "MAX TRACK நேரடி பயண ஆலோசகர்" else "LIVE TRAVEL CONSULTANT",
                                color = MaxGold,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                        Text(
                            text = if (isTaUi) "தமிழ் ⇄ ta-IN • English ⇄ en-IN • நேரடி கட்டணம்" else "Auto Language Mirror (TA ⇄ ta-IN | EN ⇄ en-IN)",
                            color = TextSilverBlue,
                            fontSize = 10.5.sp
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val next = !voiceModeEnabled
                                    if (!next) {
                                        ttsController.stop()
                                        activeSpeakingId = null
                                    }
                                    onToggleVoiceMode(next)
                                }
                                .testTag("consultant_voice_mode_toggle"),
                            color = if (voiceModeEnabled) MaxGold else GlassSurface,
                            border = BorderStroke(1.dp, if (voiceModeEnabled) MaxGold else ElectricCyan.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (voiceModeEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                    contentDescription = "Toggle voice readout",
                                    tint = if (voiceModeEnabled) MidnightNavy else ElectricCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (voiceModeEnabled) "TTS" else "MUTE",
                                    color = if (voiceModeEnabled) MidnightNavy else TextPureWhite,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                ttsController.stop()
                                onDismiss()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("consultant_close_btn")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close Consultant", tint = TextPureWhite)
                        }
                    }
                }

                // Sample Prompts Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SAMPLE_PROMPTS.forEach { sample ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !loading) { sendQuery(sample.query) }
                                .testTag(sample.tag),
                            color = GlassSurface,
                            border = BorderStroke(0.9.dp, ElectricCyan.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "✨ ${sample.label}",
                                color = TextPureWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Optional Quick Contact Row for One-Tap Dispatch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = quickName,
                        onValueChange = { quickName = it },
                        placeholder = { Text(if (isTaUi) "பெயர் (விருப்பம்)" else "Name (optional)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("consultant_customer_name"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaxGold,
                            unfocusedBorderColor = ElectricCyan.copy(alpha = 0.35f),
                            focusedTextColor = TextPureWhite,
                            unfocusedTextColor = TextPureWhite
                        )
                    )
                    OutlinedTextField(
                        value = quickMobile,
                        onValueChange = { quickMobile = it },
                        placeholder = { Text(if (isTaUi) "மொபைல் (விருப்பம்)" else "Mobile (optional)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("consultant_customer_mobile"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaxGold,
                            unfocusedBorderColor = ElectricCyan.copy(alpha = 0.35f),
                            focusedTextColor = TextPureWhite,
                            unfocusedTextColor = TextPureWhite
                        )
                    )
                }

                if (!dispatchError.isNullOrBlank()) {
                    Surface(
                        color = StatusRedBg,
                        border = BorderStroke(1.dp, StatusRed),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = dispatchError.orEmpty(),
                            color = TextPureWhite,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                // Conversational Replies List
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("consultant_messages_list"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (replies.isEmpty() && !loading) {
                        item {
                            Surface(
                                color = GlassSurface,
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaxGold, modifier = Modifier.size(24.dp))
                                    Text(
                                        text = if (isTaUi) "தமிழ் அல்லது ஆங்கிலத்தில் பயண திட்டம் கேளுங்கள்!" else "Ask Like Talking to a Live Travel Manager",
                                        color = MaxGold,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (isTaUi) {
                                            "எ.கா: \"சபரிமலை 2 நாள் 7 பேருக்கு ஏசி கார் எவ்வளவு ஆகும்?\" — உங்கள் மொழியிலேயே நேரடி கட்டணப் பிரிவுடன் பதில் கிடைக்கும்."
                                        } else {
                                            "Try: \"Sabarimala 2 days for 7 people in AC\" or ask in Tamil/Tanglish — replies mirror your exact language with live tariff breakdown."
                                        },
                                        color = TextOffWhite,
                                        fontSize = 11.5.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    items(replies, key = { it.id }) { reply ->
                        val isReplyTa = reply.detectedLanguage == AppLanguage.TA
                        val bd = reply.fareBreakdown
                        val dispatchedRef = dispatchedRefByReply[reply.id]
                        val isSpeakingThis = ttsSpeaking && activeSpeakingId == reply.id

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            // Customer message bubble
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                Surface(
                                    color = MaxGold.copy(alpha = 0.2f),
                                    border = BorderStroke(0.9.dp, MaxGoldBorder),
                                    shape = RoundedCornerShape(14.dp, 14.dp, 4.dp, 14.dp)
                                ) {
                                    Text(
                                        text = reply.userQuery,
                                        color = TextPureWhite,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }

                            // Consultant Reply Card
                            Surface(
                                color = GlassSurfaceElevated,
                                border = BorderStroke(1.1.dp, MaxGoldBorder),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("consultant_reply_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    // Language Mirror Badge + Speak Button
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                            StatusBadge(
                                                label = if (isReplyTa) "தமிழ் • ta-IN" else "English • en-IN",
                                                color = ElectricCyan,
                                                backgroundColor = ElectricCyan.copy(alpha = 0.14f)
                                            )
                                            Text(
                                                text = reply.engineLabel,
                                                color = MaxGold,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    if (isSpeakingThis) {
                                                        ttsController.stop()
                                                        activeSpeakingId = null
                                                    } else {
                                                        activeSpeakingId = reply.id
                                                        ttsController.speak(reply.spokenScript, reply.detectedLanguage)
                                                    }
                                                }
                                                .testTag("consultant_speak_btn"),
                                            color = MidnightNavy,
                                            border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.45f)),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isSpeakingThis) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                                    contentDescription = "Speak reply",
                                                    tint = if (isSpeakingThis) StatusRed else ElectricCyan,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = if (isSpeakingThis) (if (isReplyTa) "நிறுத்து" else "Stop")
                                                    else (if (isReplyTa) "கேள்" else "Speak"),
                                                    color = TextPureWhite,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = reply.conversationalGreeting,
                                        color = MaxGold,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = reply.consultantAdvice,
                                        color = TextPureWhite,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp
                                    )

                                    // Recommended Cab + Time Plan Box
                                    Surface(
                                        color = MidnightNavy.copy(alpha = 0.78f),
                                        border = BorderStroke(0.8.dp, ElectricCyan.copy(alpha = 0.3f)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(9.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                                                Icon(Icons.Rounded.DirectionsCar, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                                                Column {
                                                    Text(
                                                        text = if (isReplyTa) "பரிந்துரைக்கப்படும் கார்" else "RECOMMENDED CAB TYPE",
                                                        color = TextSilverBlue,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = reply.recommendedCabTitle,
                                                        color = TextPureWhite,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                }
                                            }

                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                                                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaxGold, modifier = Modifier.size(15.dp))
                                                Column {
                                                    Text(
                                                        text = if (isReplyTa) {
                                                            "தூரம் & நேரத் திட்டம் (${bd.roundTripDistanceKm} கி.மீ • ${bd.tripDays} நாள்)"
                                                        } else {
                                                            "DISTANCE & TIME PLAN (${bd.roundTripDistanceKm} km • ${bd.tripDays} Day${if (bd.tripDays > 1) "s" else ""})"
                                                        },
                                                        color = TextSilverBlue,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = reply.timePlanSummary,
                                                        color = TextOffWhite,
                                                        fontSize = 11.sp,
                                                        lineHeight = 15.sp
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Transparent Live Tariff Breakdown Box
                                    Surface(
                                        color = Color(0xFF06143E),
                                        border = BorderStroke(0.9.dp, MaxGoldBorder),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("consultant_fare_breakdown")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(9.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = if (isReplyTa) "வெளிப்படையான நேரடி கட்டணப் பிரிவு" else "TRANSPARENT LIVE TARIFF BREAKDOWN",
                                                color = MaxGold,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            FareBreakdownLine(
                                                label = if (isReplyTa) "தூரக் கட்டணம் (${bd.billedKm} கி.மீ × ₹${bd.appliedPerKmRateInr})" else "Distance (${bd.billedKm} km × ₹${bd.appliedPerKmRateInr}/km)",
                                                amount = "₹${bd.distanceFareInr}"
                                            )
                                            if (bd.driverBattaTotalInr > 0L) {
                                                FareBreakdownLine(
                                                    label = if (isReplyTa) "ஓட்டுநர் பேட்டா (${bd.tripDays} நாள் × ₹${bd.driverBattaPerDayInr})" else "Driver Batta (${bd.tripDays}d × ₹${bd.driverBattaPerDayInr})",
                                                    amount = "₹${bd.driverBattaTotalInr}"
                                                )
                                            }
                                            if (bd.ownerHillChargeInr > 0L) {
                                                FareBreakdownLine(
                                                    label = if (isReplyTa) "மலைப்பாதை கட்டணம் (Hill)" else "Owner Hill Charge",
                                                    amount = "₹${bd.ownerHillChargeInr}"
                                                )
                                            }
                                            val tollInfo = bd.tollAnalysis
                                            if (tollInfo != null && (tollInfo.plazaCount > 0 || !tollInfo.autoIncluded)) {
                                                val tollLabel = if (isReplyTa) tollInfo.lineItemLabelTa else tollInfo.lineItemLabelEn
                                                val tollPlazas = if (isReplyTa) tollInfo.plazaNamesTa else tollInfo.plazaNamesEn
                                                val tollAmt = if (tollInfo.autoIncluded) {
                                                    "₹${tollInfo.totalTollWithBufferInr} (+${tollInfo.bufferPercent}%)"
                                                } else {
                                                    "₹0"
                                                }
                                                Column(modifier = Modifier.testTag("consultant_toll_line")) {
                                                    FareBreakdownLine(label = tollLabel, amount = tollAmt)
                                                    if (tollPlazas.isNotEmpty() && tollInfo.autoIncluded) {
                                                        Text(
                                                            text = tollPlazas.joinToString(" • "),
                                                            color = ElectricCyan,
                                                            fontSize = 9.5.sp
                                                        )
                                                    }
                                                }
                                            }
                                            val remainingPermit = (bd.permitAndTollEstimateInr - (tollInfo?.totalTollWithBufferInr?.toLong() ?: 0L)).coerceAtLeast(0L)
                                            if (remainingPermit > 0L) {
                                                FareBreakdownLine(
                                                    label = if (isReplyTa) "மாநில அனுமதி / பார்க்கிங் உத்தேசம்" else "Est. State Permit / Parking",
                                                    amount = "₹$remainingPermit"
                                                )
                                            }
                                            HorizontalDivider(color = MaxGoldBorder.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 2.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = if (isReplyTa) "மொத்த உத்தேச கட்டணம்" else "Total Transparent Estimate",
                                                    color = MaxGold,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 12.5.sp
                                                )
                                                Text(
                                                    text = "₹${bd.totalEstimatedFareInr}",
                                                    color = StatusGreen,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 14.sp,
                                                    modifier = Modifier.testTag("consultant_total_fare")
                                                )
                                            }
                                        }
                                    }

                                    // One-Tap Confirm & Auto-Fill Booking + Fleet Dispatch
                                    if (dispatchedRef != null) {
                                        Surface(
                                            color = StatusGreenBg,
                                            border = BorderStroke(1.dp, StatusGreen),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("consultant_dispatched_badge")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(16.dp))
                                                Text(
                                                    text = if (isReplyTa) {
                                                        "முன்பதிவு $dispatchedRef உரிமையாளர் ஃப்ளீட் வரிசைக்கு அனுப்பப்பட்டது!"
                                                    } else {
                                                        "Booking $dispatchedRef auto-filled in My Trip & dispatched to Owner's Fleet!"
                                                    },
                                                    color = TextPureWhite,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                dispatchError = null
                                                val cleanedMob = BookingValidator.normalizePhoneDigits(quickMobile)
                                                if (quickMobile.isNotBlank() && !BookingValidator.isValidMobile(cleanedMob)) {
                                                    dispatchError = if (isReplyTa) {
                                                        "சரியான 10 இலக்க மொபைல் எண்ணை உள்ளிடவும்."
                                                    } else {
                                                        "Enter a valid 10-digit Indian mobile number (or leave blank for instant desk dispatch)."
                                                    }
                                                } else {
                                                    val finalName = quickName.trim().ifBlank {
                                                        if (isReplyTa) "AI ஆலோசனை வாடிக்கையாளர்" else "AI Consultant Customer"
                                                    }
                                                    val finalMobile = if (BookingValidator.isValidMobile(cleanedMob)) cleanedMob else "9842100000"
                                                    onAutoFillWizard(reply, false)
                                                    onConfirmAndDispatch(reply, finalName, finalMobile) { ref ->
                                                        dispatchedRefByReply = dispatchedRefByReply + (reply.id to ref)
                                                    }
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .testTag("consultant_confirm_autofill_btn"),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaxGold,
                                                contentColor = MidnightNavy
                                            ),
                                            shape = RoundedCornerShape(11.dp)
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (isReplyTa) "உறுதி செய்து முன்பதிவை தானாக நிரப்புக" else "CONFIRM & AUTO-FILL BOOKING",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 11.5.sp
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                onAutoFillWizard(reply, true)
                                                ttsController.stop()
                                                onDismiss()
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("consultant_open_cars_btn"),
                                            border = BorderStroke(0.9.dp, ElectricCyan.copy(alpha = 0.45f)),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Rounded.Explore, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                text = if (isReplyTa) "கார் பட்டியலில் AC / Non-AC ஒப்பிடவும்" else "Compare Live AC / Non-AC Cars",
                                                color = TextPureWhite,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (loading) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(GlassSurface, RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(color = MaxGold, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (isTaUi) "நேரடி பயண ஆலோசகர் கணக்கிடுகிறது..." else "Live Travel Consultant calculating plan...",
                                    color = ElectricCyan,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                }

                // Bottom Chat Input + Mic + Send
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = {
                            Text(
                                text = if (isTaUi) "தமிழ் அல்லது ஆங்கிலத்தில் கேளுங்கள்..." else "Ask in Tamil, Tanglish, or English...",
                                fontSize = 11.5.sp
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("consultant_chat_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaxGold,
                            unfocusedBorderColor = ElectricCyan.copy(alpha = 0.4f),
                            focusedTextColor = TextPureWhite,
                            unfocusedTextColor = TextPureWhite
                        )
                    )

                    IconButton(
                        onClick = { launchConsultantVoice() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(GlassSurface)
                            .testTag("consultant_mic_btn")
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Voice input", tint = ElectricCyan)
                    }

                    IconButton(
                        onClick = { sendQuery() },
                        enabled = !loading && input.isNotBlank(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaxGold)
                            .testTag("consultant_send_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = MidnightNavy)
                    }
                }
            }
        }
    }
}

@Composable
private fun FareBreakdownLine(label: String, amount: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = TextOffWhite, fontSize = 11.sp)
        Text(text = amount, color = TextPureWhite, fontWeight = FontWeight.Bold, fontSize = 11.sp)
    }
}
