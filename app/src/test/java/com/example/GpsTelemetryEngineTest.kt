package com.example

import com.example.data.model.GpsFixSample
import com.example.data.model.GpsTelemetryEngine
import com.example.data.model.GpsTelemetryStore
import com.example.data.model.MotionState
import com.example.data.model.ShiftAuditStatus
import com.example.data.model.TelemetryLogType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GpsTelemetryEngineTest {

    @Before
    fun setUp() {
        GpsTelemetryStore.resetAllForTests()
    }

    @After
    fun tearDown() {
        GpsTelemetryStore.resetAllForTests()
    }

    @Test
    fun morningOdometerAccumulatesGpsKmAndDetectsMovingVsOddanchatramStoppage() {
        val fake = FakeMaxTrackDataSource()
        val vehicles = fake.vehiclesFlow.value
        val cab = vehicles[1].copy(latitude = 10.3673, longitude = 77.9803) // Dindigul Bus Stand
        val t0 = 1_765_526_400_000L // 08:00 UTC

        // 1. Start Shift with Morning Odometer 45210 km
        var tel = GpsTelemetryEngine.startDriverShift(cab, 45210, t0)
        assertTrue(tel.shiftActive)
        assertEquals(45210, tel.morningOdometerKm)
        assertEquals(45210.0, tel.liveCurrentOdometerKm, 0.05)

        // 2. Move to Oddanchatram over 30 mins at 62 km/h (> 3 km/h => MOVING)
        val t1 = t0 + 30L * 60L * 1000L
        tel = GpsTelemetryEngine.applyGpsFix(
            tel,
            GpsFixSample(
                latitude = 10.4833,
                longitude = 77.7500,
                speedKmh = 62.0,
                timestampMillis = t1
            )
        )
        assertEquals(MotionState.MOVING, tel.motionState)
        assertEquals(1800L, tel.movingSeconds)
        assertTrue("Expected > 25 km GPS distance, got ${tel.gpsDistanceKm}", tel.gpsDistanceKm > 25.0)
        assertEquals(45210.0 + tel.gpsDistanceKm, tel.liveCurrentOdometerKm, 0.11)
        assertEquals("MOVING (62 km/h)", GpsTelemetryEngine.formatRadarBadgeText(tel, isTamil = false))
        assertEquals("ஓடுகிறது (62 km/h)", GpsTelemetryEngine.formatRadarBadgeText(tel, isTamil = true))

        // 3. Park near Oddanchatram (0 km/h <= 3 km/h) for 18 mins
        val t2 = t1 + 18L * 60L * 1000L
        tel = GpsTelemetryEngine.applyGpsFix(
            tel,
            GpsFixSample(
                latitude = 10.4833,
                longitude = 77.7500,
                speedKmh = 0.0,
                timestampMillis = t2
            )
        )
        assertEquals(MotionState.IDLE_PARKED, tel.motionState)
        assertEquals(1080L, tel.stoppageSeconds)
        val stopEntry = tel.logs.firstOrNull { it.type == TelemetryLogType.STOPPAGE }
        assertNotNull(stopEntry)
        assertEquals("Parked 18 mins near Oddanchatram", GpsTelemetryEngine.formatStoppageDescription(stopEntry!!, isTamil = false))
        assertEquals("ஒட்டன்சத்திரம் அருகே 18 நிமிடம் நின்றது", GpsTelemetryEngine.formatStoppageDescription(stopEntry, isTamil = true))
        assertTrue(GpsTelemetryEngine.formatRadarBadgeText(tel, isTamil = false).contains("IDLE / PARKED (18m @ Oddanchatram)"))
    }

    @Test
    fun ownerAuditDetectsDiscrepancyVerifiesAndResetsDailyShiftInSharedStore() {
        val fake = FakeMaxTrackDataSource()
        val vehicles = fake.vehiclesFlow.value
        GpsTelemetryStore.ensureInitialized(vehicles)
        assertEquals(vehicles.size, GpsTelemetryStore.telemetryMap.value.size)

        val cab = vehicles.first()
        GpsTelemetryStore.startDriverShift(cab, 45210, 1_765_526_400_000L)
        GpsTelemetryStore.recordGpsFix(
            cab.id,
            GpsFixSample(
                latitude = 10.2738,
                longitude = 77.9265,
                speedKmh = 48.0,
                timestampMillis = 1_765_526_400_000L + 15L * 60L * 1000L
            )
        )

        val afterDrive = GpsTelemetryStore.telemetryMap.value[cab.id]!!
        assertTrue(afterDrive.gpsDistanceKm > 5.0)
        assertEquals(MotionState.MOVING, afterDrive.motionState)

        // Enter manual closing odometer 30 km higher than GPS -> auto-flags discrepancy
        val inflatedClosing = afterDrive.liveCurrentOdometerKm.toInt() + 30
        GpsTelemetryStore.updateManualClosingOdometer(cab.id, inflatedClosing)
        val flagged = GpsTelemetryStore.telemetryMap.value[cab.id]!!
        assertEquals(ShiftAuditStatus.DISCREPANCY_FLAGGED, flagged.auditStatus)
        assertTrue(flagged.discrepancyKm > 25.0)

        // Verify shift audit
        GpsTelemetryStore.verifyShiftAudit(cab.id)
        assertEquals(ShiftAuditStatus.VERIFIED, GpsTelemetryStore.telemetryMap.value[cab.id]!!.auditStatus)

        // Reset daily shift
        GpsTelemetryStore.resetDailyShift(cab, 45210)
        val reset = GpsTelemetryStore.telemetryMap.value[cab.id]!!
        assertEquals(0.0, reset.gpsDistanceKm, 0.01)
        assertEquals(0L, reset.movingSeconds)
        assertEquals(0L, reset.stoppageSeconds)
        assertTrue(reset.logs.isEmpty())
    }
}
