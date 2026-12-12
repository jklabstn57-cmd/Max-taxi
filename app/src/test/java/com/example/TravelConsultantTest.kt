package com.example

import com.example.ai.LanguageMirrorEngine
import com.example.ai.MaxTrackAiService
import com.example.data.model.AcVariant
import com.example.data.model.VehicleSeatCategory
import com.example.ui.i18n.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TravelConsultantTest {

    private val tamilRegex = Regex("[\\u0B80-\\u0BFF]")

    @Test
    fun `positive - LanguageMirrorEngine detects Tamil script, Tanglish, and English with exact TTS locales`() {
        assertTrue(LanguageMirrorEngine.MAX_TRACK_LANGUAGE_MIRROR_SYSTEM_RULE.contains("Tamil"))
        assertTrue(LanguageMirrorEngine.MAX_TRACK_LANGUAGE_MIRROR_SYSTEM_RULE.contains("English"))

        // Tamil script -> TA / ta-IN
        assertEquals(
            AppLanguage.TA,
            LanguageMirrorEngine.detectPromptLanguage("சபரிமலை 2 நாள் 7 பேருக்கு ஏசி கார் எவ்வளவு ஆகும்?", AppLanguage.EN)
        )
        assertEquals("ta-IN", LanguageMirrorEngine.ttsLocaleCode(AppLanguage.TA))

        // Tanglish -> TA / ta-IN
        assertEquals(
            AppLanguage.TA,
            LanguageMirrorEngine.detectPromptLanguage("naanga 7 peru sabarimala 2 naal ac car evlo aagum?", AppLanguage.EN)
        )

        // Tamil-first default mode: mixed English/Tanglish normalizes to clean Tamil
        assertEquals(
            AppLanguage.TA,
            LanguageMirrorEngine.detectPromptLanguage("Sabarimala 2 days for 7 people in AC", AppLanguage.TA)
        )

        // When switched to EN mode, English queries strictly mirror English / en-IN
        assertEquals(
            AppLanguage.EN,
            LanguageMirrorEngine.detectPromptLanguage("Sabarimala 2 days for 7 people in AC", AppLanguage.EN)
        )
        assertEquals("en-IN", LanguageMirrorEngine.ttsLocaleCode(AppLanguage.EN))
    }

    @Test
    fun `positive - Sabarimala 2-day 7-pax AC consultant reply mirrors language and syncs live to Owner Tariffs`() {
        val fake = FakeMaxTrackDataSource()
        val vehicles = fake.vehiclesFlow.value
        val bookings = fake.bookingsFlow.value
        val tariffs = fake.tariffsFlow.value

        // English Sabarimala query in EN mode -> pure English response + en-IN
        val enQuery = "Sabarimala 2 days for 7 people in AC"
        val enParsed = MaxTrackAiService.parseLocalQuickBook(enQuery, AppLanguage.EN, vehicles, bookings, tariffs)
        val enReply = MaxTrackAiService.buildLocalConsultantReply(
            query = enQuery,
            parsed = enParsed,
            vehicles = vehicles,
            existingBookings = bookings,
            tariffs = tariffs
        )
        assertEquals(AppLanguage.EN, enReply.detectedLanguage)
        assertEquals("en-IN", enReply.ttsLocaleCode)
        assertFalse(tamilRegex.containsMatchIn(enReply.conversationalGreeting))
        assertFalse(tamilRegex.containsMatchIn(enReply.consultantAdvice))
        assertEquals("Sabarimala (Pamba / Nilakkal)", enReply.extractedBooking.drop)
        assertEquals(7L, enReply.extractedBooking.passengers)
        assertEquals(2, enReply.fareBreakdown.tripDays)
        assertEquals(AcVariant.AC, enReply.fareBreakdown.acVariant)
        assertTrue(enReply.fareBreakdown.roundTripDistanceKm >= 400)
        assertTrue(enReply.fareBreakdown.ownerHillChargeInr > 0L)
        assertTrue(enReply.fareBreakdown.permitAndTollEstimateInr > 0L)
        assertEquals(enReply.fareBreakdown.driverBattaPerDayInr * 2L, enReply.fareBreakdown.driverBattaTotalInr)

        // Owner updates 7-Seater Outstation ₹/km -> Consultant total recalculates dynamically
        val higherTariffs = tariffs.map { plan ->
            if (plan.category == VehicleSeatCategory.SEATER_7.name) {
                plan.copy(outstationPerKmInr = plan.outstationPerKmInr + 5L)
            } else {
                plan
            }
        }
        val updatedParsed = MaxTrackAiService.parseLocalQuickBook(enQuery, AppLanguage.EN, vehicles, bookings, higherTariffs)
        val updatedEnReply = MaxTrackAiService.buildLocalConsultantReply(
            query = enQuery,
            parsed = updatedParsed,
            vehicles = vehicles,
            existingBookings = bookings,
            tariffs = higherTariffs
        )
        assertTrue(updatedEnReply.fareBreakdown.totalEstimatedFareInr > enReply.fareBreakdown.totalEstimatedFareInr)

        // Tamil Sabarimala query -> pure Tamil script + ta-IN (even when UI is English)
        val taQuery = "சபரிமலை 2 நாள் 7 பேருக்கு ஏசி கார் எவ்வளவு ஆகும்?"
        val taParsed = MaxTrackAiService.parseLocalQuickBook(taQuery, AppLanguage.EN, vehicles, bookings, tariffs)
        val taReply = MaxTrackAiService.buildLocalConsultantReply(
            query = taQuery,
            parsed = taParsed,
            vehicles = vehicles,
            existingBookings = bookings,
            tariffs = tariffs
        )
        assertEquals(AppLanguage.TA, taReply.detectedLanguage)
        assertEquals("ta-IN", taReply.ttsLocaleCode)
        assertTrue(tamilRegex.containsMatchIn(taReply.conversationalGreeting))
        assertTrue(tamilRegex.containsMatchIn(taReply.timePlanSummary))
        assertTrue(tamilRegex.containsMatchIn(taReply.spokenScript))

        // Tanglish query -> Tamil script + ta-IN
        val tanglishQuery = "naanga 7 peru sabarimala 2 naal ac car evlo aagum?"
        val tanglishParsed = MaxTrackAiService.parseLocalQuickBook(tanglishQuery, AppLanguage.EN, vehicles, bookings, tariffs)
        val tanglishReply = MaxTrackAiService.buildLocalConsultantReply(
            query = tanglishQuery,
            parsed = tanglishParsed,
            vehicles = vehicles,
            existingBookings = bookings,
            tariffs = tariffs
        )
        assertEquals(AppLanguage.TA, tanglishReply.detectedLanguage)
        assertEquals("ta-IN", tanglishReply.ttsLocaleCode)
        assertTrue(tamilRegex.containsMatchIn(tanglishReply.conversationalGreeting))
    }
}
