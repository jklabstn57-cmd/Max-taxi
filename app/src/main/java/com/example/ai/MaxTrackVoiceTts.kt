package com.example.ai

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.ui.i18n.AppLanguage
import java.util.UUID

/**
 * Lifecycle-aware Android TextToSpeech controller for MAX TRACK Live Travel Consultant.
 * Speaks Tamil replies in ta-IN and English replies in en-IN.
 */
class MaxTrackVoiceTts(
    context: Context,
    private val onSpeakingChange: (Boolean) -> Unit
) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pendingSpeak: Pair<String, AppLanguage>? = null

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ready = true
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            onSpeakingChange(true)
                        }

                        override fun onDone(utteranceId: String?) {
                            onSpeakingChange(false)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            onSpeakingChange(false)
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            onSpeakingChange(false)
                        }
                    })
                    pendingSpeak?.let { (text, lang) ->
                        pendingSpeak = null
                        speak(text, lang)
                    }
                }
            }
        }
    }

    fun speak(text: String, language: AppLanguage) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (!ready) {
            pendingSpeak = clean to language
            return
        }
        runCatching {
            val engine = tts ?: return
            val targetLocale = LanguageMirrorEngine.ttsLocale(language)
            val res = engine.setLanguage(targetLocale)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.language = if (language == AppLanguage.TA) java.util.Locale("ta") else java.util.Locale.ENGLISH
            }
            engine.setSpeechRate(if (language == AppLanguage.TA) 0.94f else 0.98f)
            engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "mt_${UUID.randomUUID()}")
            onSpeakingChange(true)
        }.onFailure {
            onSpeakingChange(false)
        }
    }

    fun stop() {
        pendingSpeak = null
        runCatching { tts?.stop() }
        onSpeakingChange(false)
    }

    fun shutdown() {
        pendingSpeak = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ready = false
        onSpeakingChange(false)
    }
}

@Composable
fun rememberMaxTrackVoiceTts(): Pair<MaxTrackVoiceTts, Boolean> {
    val context = LocalContext.current
    var isSpeaking by remember { mutableStateOf(false) }
    val controller = remember(context) {
        MaxTrackVoiceTts(context = context, onSpeakingChange = { isSpeaking = it })
    }
    DisposableEffect(controller) {
        onDispose { controller.shutdown() }
    }
    return controller to isSpeaking
}
