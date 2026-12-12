package com.example.ai

import com.example.ui.i18n.AppLanguage
import java.util.Locale

/**
 * Automatic Language Mirroring Engine for MAX TRACK Android (100% parity with Web).
 *   - Tamil script (U+0B80..U+0BFF) or Tanglish -> AppLanguage.TA & TTS Locale("ta", "IN")
 *   - English -> AppLanguage.EN & TTS Locale("en", "IN")
 */
object LanguageMirrorEngine {

    const val MAX_TRACK_LANGUAGE_MIRROR_SYSTEM_RULE: String = """
You are the live Senior Travel & Fleet Business Consultant for MAX TRACK Call Taxi & Cab Service (Dindigul, Tamil Nadu — TN57 Verified Fleet).

STRICT AUTOMATIC LANGUAGE MIRRORING RULE (MANDATORY — NEVER VIOLATE):
1. If the user writes or speaks in Tamil script (தமிழ்) OR Tanglish (Romanized Tamil words like "poganum", "evlo", "naanga", "venum", "mani", "kovil", "naal", "vaadagai"), you MUST reply 100% in natural, clear, respectful Tamil script (தமிழ்) ONLY.
2. If the user writes or speaks in English, you MUST reply 100% in natural, clear English ONLY.
3. NEVER mix Tamil and English paragraphs or sentences unless the user explicitly asks for bilingual output.
4. Always act like an experienced, warm Dindigul call-taxi travel manager: recommend the best matching cab from the live fleet, give practical route & time planning, and keep every rupee figure strictly synced to the Owner's live Fleet Tariff numbers provided in context.
"""

    private val tamilScriptRegex = Regex("[\\u0B80-\\u0BFF]")

    private val tanglishKeywords = listOf(
        "naanga", "nanga", "enga", "engaluku", "engalukku",
        "poganum", "ponum", "poga", "venum", "vendum",
        "iruku", "irukka", "iruka", "irukku",
        "evlo", "evvalavu", "evalavu", "aagum", "agum",
        "manikku", "maniku", "saayandhiram", "saayangalam", "sayangalam",
        "kaalai", "kalai", "naalai", "naalaiku", "naalaikku",
        "innaiku", "innaikku", "poyitu", "poyittu", "poitu",
        "varanum", "thirumba", "vidanum", "vitranum",
        "suthi", "paarkkanum", "pakanum", "kovil", "koyil",
        "vandi", "vandhi", "vaadagai", "vadagai", "kattanam",
        "sollunga", "podunga", "naal", "naaluku", "naalukku",
        "annachi", "thambi", "vanakkam", "peruku", "perukku",
        "peru", "pakkam", "eppadi", "eppo"
    )

    private val tanglishWordRegex = Regex(
        "\\b(${tanglishKeywords.joinToString("|") { Regex.escape(it) }})\\b",
        RegexOption.IGNORE_CASE
    )

    private val latinLetterRegex = Regex("[a-zA-Z]")

    fun detectPromptLanguage(prompt: String, fallbackUiLanguage: AppLanguage = AppLanguage.TA): AppLanguage {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return fallbackUiLanguage
        if (tamilScriptRegex.containsMatchIn(trimmed)) return AppLanguage.TA
        if (tanglishWordRegex.containsMatchIn(trimmed)) return AppLanguage.TA
        if (fallbackUiLanguage == AppLanguage.TA) return AppLanguage.TA
        if (latinLetterRegex.containsMatchIn(trimmed)) return AppLanguage.EN
        return fallbackUiLanguage
    }

    fun ttsLocaleCode(language: AppLanguage): String =
        if (language == AppLanguage.TA) "ta-IN" else "en-IN"

    fun ttsLocale(language: AppLanguage): Locale =
        if (language == AppLanguage.TA) Locale("ta", "IN") else Locale("en", "IN")

    fun buildLanguageMirrorSystemInstruction(detectedLanguage: AppLanguage): String {
        val enforced = if (detectedLanguage == AppLanguage.TA) {
            "DETECTED / ACTIVE LANGUAGE: TAMIL (ta-IN) -> UNDERSTAND TAMIL, TANGLISH & MIXED ENGLISH WORDS SEAMLESSLY, AND OUTPUT 100% PURE NATURAL TAMIL SCRIPT (தமிழ்) ONLY. DO NOT WRITE ENGLISH SENTENCES."
        } else {
            "DETECTED / ACTIVE LANGUAGE: ENGLISH (en-IN) -> OUTPUT MUST BE 100% PURE NATURAL ENGLISH ONLY. DO NOT WRITE TAMIL SCRIPT."
        }
        return "${MAX_TRACK_LANGUAGE_MIRROR_SYSTEM_RULE.trim()}\n\n$enforced"
    }
}
