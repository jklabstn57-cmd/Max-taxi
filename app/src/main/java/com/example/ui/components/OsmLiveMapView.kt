package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.Booking
import com.example.data.model.DindigulLocations
import com.example.data.model.FleetVehicle
import com.example.data.model.VehicleAvailability
import com.example.location.LiveGpsReading
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MaxGold
import com.example.ui.theme.MidnightNavy
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File

/**
 * Zero-cost OpenStreetMap live GPS map powered by osmdroid with a custom dark-navy/cyan
 * matrix filter centered on Dindigul (10.3673° N, 77.9803° E).
 * Uses app-private cacheDir for tile caching (zero storage permissions required).
 */
@Composable
fun OsmLiveMapView(
    vehicles: List<FleetVehicle>,
    selectedVehicleId: String?,
    activeBooking: Booking?,
    liveDeviceGps: LiveGpsReading?,
    onSelectVehicle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Configure osmdroid tile cache strictly inside app-private cacheDir (Play Policy safe)
    remember(context) {
        val cfg = Configuration.getInstance()
        val baseDir = File(context.cacheDir, "osmdroid").apply { mkdirs() }
        val tileDir = File(baseDir, "tiles").apply { mkdirs() }
        cfg.osmdroidBasePath = baseDir
        cfg.osmdroidTileCache = tileDir
        cfg.userAgentValue = context.packageName
        true
    }

    val darkTileFilter = remember { buildMaxTrackDarkTileFilter() }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 8.0
            maxZoomLevel = 18.5
            controller.setZoom(12.2)
            controller.setCenter(GeoPoint(DindigulLocations.CENTER_LAT, DindigulLocations.CENTER_LNG))
            overlayManager.tilesOverlay.setColorFilter(darkTileFilter)
            overlayManager.tilesOverlay.loadingBackgroundColor = AndroidColor.parseColor("#041030")
            overlayManager.tilesOverlay.loadingLineColor = AndroidColor.parseColor("#0A2472")
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    Box(modifier = modifier.testTag("osm_live_map_view")) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { view ->
                view.overlays.clear()

                // 1. Active trip polyline (Pickup -> Live Vehicle -> Drop)
                val selectedVeh = vehicles.firstOrNull { it.id == selectedVehicleId }
                if (activeBooking != null) {
                    val pickupCoords = resolveLocationCoords(activeBooking.pickupLocation)
                    val dropCoords = resolveLocationCoords(activeBooking.dropLocation)
                    val routePoints = buildList {
                        add(GeoPoint(pickupCoords.first, pickupCoords.second))
                        if (selectedVeh != null) {
                            add(GeoPoint(selectedVeh.latitude, selectedVeh.longitude))
                        }
                        add(GeoPoint(dropCoords.first, dropCoords.second))
                    }
                    val polyline = Polyline(view).apply {
                        setPoints(routePoints)
                        outlinePaint.color = AndroidColor.parseColor("#FFC107")
                        outlinePaint.strokeWidth = 7f
                        outlinePaint.isAntiAlias = true
                    }
                    view.overlays.add(polyline)

                    // Pickup & Drop endpoint dots
                    view.overlays.add(
                        Marker(view).apply {
                            position = GeoPoint(pickupCoords.first, pickupCoords.second)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            title = "Pickup: ${activeBooking.pickupLocation}"
                            icon = createEndpointDotDrawable(context, AndroidColor.parseColor("#00E676"), "P")
                        }
                    )
                    view.overlays.add(
                        Marker(view).apply {
                            position = GeoPoint(dropCoords.first, dropCoords.second)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            title = "Drop: ${activeBooking.dropLocation}"
                            icon = createEndpointDotDrawable(context, AndroidColor.parseColor("#FFC107"), "D")
                        }
                    )
                }

                // 2. Live user/device GPS pulsing dot
                if (liveDeviceGps != null) {
                    val gpsMarker = Marker(view).apply {
                        position = GeoPoint(liveDeviceGps.latitude, liveDeviceGps.longitude)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        title = "Your Live GPS (${liveDeviceGps.speedKmh} km/h)"
                        icon = createLiveGpsDotDrawable(context)
                    }
                    view.overlays.add(gpsMarker)
                }

                // 3. TN57 Vehicle glowing car markers
                vehicles.forEach { vehicle ->
                    val isSelected = vehicle.id == selectedVehicleId
                    val isOnTrip = vehicle.resolvedAvailability() == VehicleAvailability.ON_TRIP
                    val markerColor = when {
                        isSelected -> AndroidColor.parseColor("#FFC107")
                        vehicle.gpsActive -> AndroidColor.parseColor("#00E5FF")
                        isOnTrip -> AndroidColor.parseColor("#FF5252")
                        else -> AndroidColor.parseColor("#00E676")
                    }
                    val shortTag = vehicle.regNumber.takeLast(4).trim()
                    val marker = Marker(view).apply {
                        position = GeoPoint(vehicle.latitude, vehicle.longitude)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        title = "${vehicle.regNumber} • ${vehicle.driverName}"
                        snippet = "${vehicle.currentLocationName} (${vehicle.speedKmh} km/h)"
                        icon = createVehicleMarkerDrawable(context, markerColor, shortTag, isSelected)
                        setOnMarkerClickListener { _, _ ->
                            onSelectVehicle(vehicle.id)
                            true
                        }
                    }
                    view.overlays.add(marker)
                }

                // Gently center when a vehicle is newly focused
                if (selectedVeh != null) {
                    val target = GeoPoint(selectedVeh.latitude, selectedVeh.longitude)
                    val cur = view.mapCenter
                    val dLat = kotlin.math.abs(cur.latitude - target.latitude)
                    val dLng = kotlin.math.abs(cur.longitude - target.longitude)
                    if (dLat > 0.35 || dLng > 0.35) {
                        view.controller.animateTo(target)
                    }
                }

                view.invalidate()
            }
        )

        // Recenter on Dindigul button
        Surface(
            color = MidnightNavy.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, MaxGold.copy(alpha = 0.7f)),
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(40.dp)
        ) {
            IconButton(
                onClick = {
                    val target = vehicles.firstOrNull { it.id == selectedVehicleId }?.let {
                        GeoPoint(it.latitude, it.longitude)
                    } ?: GeoPoint(DindigulLocations.CENTER_LAT, DindigulLocations.CENTER_LNG)
                    mapView.controller.animateTo(target, 12.8, 500L)
                },
                modifier = Modifier.testTag("osm_recenter_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = "Center map on Dindigul",
                    tint = ElectricCyan,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun resolveLocationCoords(locationName: String): Pair<Double, Double> {
    val preset = DindigulLocations.presets.firstOrNull {
        locationName.contains(it.name, ignoreCase = true) ||
            it.name.contains(locationName.trim(), ignoreCase = true)
    }
    if (preset != null) return preset.latitude to preset.longitude
    val lower = locationName.lowercase()
    return when {
        "palani" in lower || "பழனி" in lower -> 10.4494 to 77.5209
        "kodai" in lower || "கொடைக்கானல்" in lower -> 10.2381 to 77.4892
        "madurai" in lower || "மதுரை" in lower -> 9.8345 to 78.0934
        "trichy" in lower || "திருச்சி" in lower -> 10.7654 to 78.7097
        "oddanchatram" in lower || "ஒட்டன்சத்திரம்" in lower -> 10.4839 to 77.7524
        "batlagundu" in lower || "வத்தலகுண்டு" in lower -> 10.1636 to 77.7595
        "gandhigram" in lower || "காந்திகிராமம்" in lower -> 10.2785 to 77.9345
        "psna" in lower -> 10.4220 to 77.9020
        "railway" in lower || "junction" in lower -> 10.3549 to 77.9835
        "rockfort" in lower || "மலைக்கோட்டை" in lower -> 10.3608 to 77.9616
        else -> DindigulLocations.CENTER_LAT to DindigulLocations.CENTER_LNG
    }
}

private fun buildMaxTrackDarkTileFilter(): ColorMatrixColorFilter {
    // Invert light OSM tiles and tint toward MAX TRACK Midnight Navy + Electric Cyan
    val inverseMatrix = ColorMatrix(
        floatArrayOf(
            -0.82f, 0f, 0f, 0f, 222f,
            0f, -0.78f, 0f, 0f, 232f,
            0f, 0f, -0.62f, 0f, 245f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    return ColorMatrixColorFilter(inverseMatrix)
}

private fun createVehicleMarkerDrawable(
    context: Context,
    accentColor: Int,
    regSuffix: String,
    isSelected: Boolean
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val widthPx = ((if (isSelected) 66f else 54f) * density).toInt()
    val heightPx = ((if (isSelected) 42f else 34f) * density).toInt()
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        alpha = if (isSelected) 95 else 60
    }
    canvas.drawRoundRect(
        2f,
        2f,
        widthPx - 2f,
        heightPx - 2f,
        14f * density,
        14f * density,
        glowPaint
    )

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#041030")
    }
    canvas.drawRoundRect(
        4f * density,
        4f * density,
        widthPx - 4f * density,
        heightPx - 4f * density,
        10f * density,
        10f * density,
        bgPaint
    )

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        style = Paint.Style.STROKE
        strokeWidth = (if (isSelected) 2.2f else 1.5f) * density
    }
    canvas.drawRoundRect(
        4f * density,
        4f * density,
        widthPx - 4f * density,
        heightPx - 4f * density,
        10f * density,
        10f * density,
        strokePaint
    )

    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
    canvas.drawCircle(12f * density, heightPx / 2f, 3.6f * density, dotPaint)

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isSelected) AndroidColor.parseColor("#FFC107") else AndroidColor.WHITE
        textSize = (if (isSelected) 11f else 9.5f) * density
        typeface = Typeface.DEFAULT_BOLD
    }
    canvas.drawText(regSuffix, 19f * density, heightPx / 2f + 4f * density, textPaint)

    return BitmapDrawable(context.resources, bitmap)
}

private fun createLiveGpsDotDrawable(context: Context): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (28f * density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val c = sizePx / 2f
    val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#00E5FF")
        alpha = 80
    }
    val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
    }
    val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#00E5FF")
    }
    canvas.drawCircle(c, c, 12f * density, halo)
    canvas.drawCircle(c, c, 6.5f * density, ring)
    canvas.drawCircle(c, c, 4.5f * density, core)
    return BitmapDrawable(context.resources, bitmap)
}

private fun createEndpointDotDrawable(context: Context, color: Int, letter: String): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (24f * density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val c = sizePx / 2f
    val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = AndroidColor.parseColor("#030B26")
        textSize = 11f * density
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    canvas.drawCircle(c, c, 10f * density, bg)
    canvas.drawText(letter, c, c + 4f * density, txt)
    return BitmapDrawable(context.resources, bitmap)
}
