package com.example

import com.example.data.model.GpsFixSample
import com.example.data.model.GpsTelemetryEngine
import com.example.data.model.GpsTelemetryStore
import com.example.data.model.MotionState
import com.example.ui.components.MaxTrackMapTileSources
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LiveMapAndSimulationTest {

    @Before
    fun setUp() {
        GpsTelemetryStore.resetAllForTests()
    }

    @After
    fun tearDown() {
        GpsTelemetryStore.resetAllForTests()
    }

    @Test
    fun esriSatelliteTileUrlUsesKeylessZyxOrderAndNoCartoApiWatermark() {
        val url = MaxTrackMapTileSources.buildEsriSatelliteUrl(zoom = 14, x = 11739, y = 7725)
        assertEquals(
            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/14/7725/11739",
            url
        )
        assertFalse(url.contains("cartocdn"))
        assertFalse(url.contains("apikey", ignoreCase = true))
    }

    @Test
    fun demoRideWaypointsDriveCabAlongDindigulPalaniCorridorWithBearingAndOdometer() {
        val fake = FakeMaxTrackDataSource()
        val vehicles = fake.vehiclesFlow.value
        val cab = vehicles[1]
        val t0 = 1_765_526_400_000L

        GpsTelemetryStore.ensureInitialized(vehicles)
        GpsTelemetryStore.startDriverShift(cab, 45210, t0)

        var prevLat = cab.latitude
        var prevLng = cab.longitude
        var ts = t0 + 180_000L

        GpsTelemetryEngine.dindigulDemoRideWaypoints.take(5).forEach { wp ->
            val bearing = GpsTelemetryEngine.computeBearingDegrees(prevLat, prevLng, wp.latitude, wp.longitude)
            GpsTelemetryStore.recordGpsFix(
                cab.id,
                GpsFixSample(
                    latitude = wp.latitude,
                    longitude = wp.longitude,
                    speedKmh = wp.speedKmh.toDouble(),
                    timestampMillis = ts,
                    bearingDegrees = bearing,
                    locationNameEn = wp.locationNameEn,
                    locationNameTa = wp.locationNameTa
                )
            )
            prevLat = wp.latitude
            prevLng = wp.longitude
            ts += 180_000L
        }

        val updated = GpsTelemetryStore.telemetryMap.value[cab.id]!!
        assertTrue("Expected GPS distance > 5 km along NH-83", updated.gpsDistanceKm > 5.0)
        assertEquals(MotionState.MOVING, updated.motionState)
        assertTrue("Expected northwest bearing (~270-330°), got ${updated.bearingDegrees}", updated.bearingDegrees in 250f..340f)
        assertEquals(45210.0 + updated.gpsDistanceKm, updated.liveCurrentOdometerKm, 0.15)
    }
}
