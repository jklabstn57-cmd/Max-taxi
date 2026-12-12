package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.TextOffWhite
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File
import kotlin.math.abs

enum class MapLayerMode {
    STREET,
    SATELLITE
}

object MaxTrackMapTileSources {
    const val ESRI_WORLD_IMAGERY_BASE_URL =
        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"

    fun buildEsriSatelliteUrl(zoom: Int, x: Int, y: Int): String =
        "$ESRI_WORLD_IMAGERY_BASE_URL$zoom/$y/$x"

    val esriWorldImageryTileSource: OnlineTileSourceBase = object : OnlineTileSourceBase(
        "EsriWorldImagery",
        0,
        19,
        256,
        ".jpg",
        arrayOf(ESRI_WORLD_IMAGERY_BASE_URL)
    ) {
        override fun getTileURLString(pMapTileIndex: Long): String {
            val zoom = MapTileIndex.getZoom(pMapTileIndex)
            val x = MapTileIndex.getX(pMapTileIndex)
            val y = MapTileIndex.getY(pMapTileIndex)
            return buildEsriSatelliteUrl(zoom, x, y)
        }
    }
}

/**
 * Zero-cost OpenStreetMap & Esri Satellite live GPS map powered by osmdroid.
 * Street mode uses keyless OSM Standard tiles with a dark-navy CSS-equivalent color matrix;
 * Satellite mode uses keyless Esri World Imagery without dark inversion.
 */
@Composable
fun OsmLiveMapView(
    vehicles: List<FleetVehicle>,
    selectedVehicleId: String?,
    activeBooking: Booking?,
    liveDeviceGps: LiveGpsReading?,
    onSelectVehicle: (String) -> Unit,
    modifier: Modifier = Modifier,
    bearingByVehicleId: Map<String, Float> = emptyMap(),
    trailPoints: List<Pair<Double, Double>> = emptyList(),
    isTamil: Boolean = true
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var layerMode by remember { mutableStateOf(MapLayerMode.STREET) }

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
                val targetSource = if (layerMode == MapLayerMode.SATELLITE) {
                    MaxTrackMapTileSources.esriWorldImageryTileSource
                } else {
                    TileSourceFactory.MAPNIK
                }
                if (view.tileProvider.tileSource.name() != targetSource.name()) {
                    view.setTileSource(targetSource)
                }
                view.overlayManager.tilesOverlay.setColorFilter(
                    if (layerMode == MapLayerMode.STREET) darkTileFilter else null
                )

                view.overlays.clear()

                val selectedVeh = vehicles.firstOrNull { it.id == selectedVehicleId }

                // 1. Live GPS breadcrumb glowing cyan-gold route polyline
                if (trailPoints.size >= 2) {
                    addGlowingRoutePolyline(
                        view = view,
                        points = trailPoints.map { (lat, lng) -> GeoPoint(lat, lng) }
                    )
                }

                // 2. Active trip polyline (Pickup -> Live Vehicle -> Drop)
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
                    addGlowingRoutePolyline(view = view, points = routePoints)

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

                // 3. Live user/device GPS pulsing dot
                if (liveDeviceGps != null) {
                    val gpsMarker = Marker(view).apply {
                        position = GeoPoint(liveDeviceGps.latitude, liveDeviceGps.longitude)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        title = "Your Live GPS (${liveDeviceGps.speedKmh} km/h)"
                        icon = createLiveGpsDotDrawable(context)
                    }
                    view.overlays.add(gpsMarker)
                }

                // 4. Rapido-style rotating TN57 vehicle navigation markers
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
                    val bearing = bearingByVehicleId[vehicle.id] ?: 0f
                    val marker = Marker(view).apply {
                        position = GeoPoint(vehicle.latitude, vehicle.longitude)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        title = "${vehicle.regNumber} • ${vehicle.driverName}"
                        snippet = "${vehicle.currentLocationName} (${vehicle.speedKmh} km/h)"
                        icon = createVehicleMarkerDrawable(
                            context = context,
                            accentColor = markerColor,
                            regSuffix = shortTag,
                            isSelected = isSelected,
                            bearingDegrees = bearing
                        )
                        setOnMarkerClickListener { _, _ ->
                            onSelectVehicle(vehicle.id)
                            true
                        }
                    }
                    view.overlays.add(marker)
                }

                // Follow selected cab smoothly during live GPS streaming or demo simulation
                if (selectedVeh != null) {
                    val target = GeoPoint(selectedVeh.latitude, selectedVeh.longitude)
                    val cur = view.mapCenter
                    val dLat = abs(cur.latitude - target.latitude)
                    val dLng = abs(cur.longitude - target.longitude)
                    if (selectedVeh.gpsActive || trailPoints.isNotEmpty() || dLat > 0.35 || dLng > 0.35) {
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

        // Keyless Street vs Satellite Toggle Pill on Map Corner
        Surface(
            color = MidnightNavy.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, MaxGold.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
                .testTag("osm_layer_toggle")
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Layers,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(13.dp)
                )
                Spacer(Modifier.width(2.dp))
                LayerTogglePillButton(
                    label = if (isTamil) "ரோடு வியூ (Street)" else "Street View",
                    selected = layerMode == MapLayerMode.STREET,
                    testTag = "osm_layer_street_btn",
                    onClick = { layerMode = MapLayerMode.STREET }
                )
                LayerTogglePillButton(
                    label = if (isTamil) "சாட்டிலைட் (Satellite)" else "Satellite",
                    selected = layerMode == MapLayerMode.SATELLITE,
                    testTag = "osm_layer_satellite_btn",
                    onClick = { layerMode = MapLayerMode.SATELLITE }
                )
            }
        }
    }
}

@Composable
private fun LayerTogglePillButton(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) MaxGold else Color.Transparent,
        shape = RoundedCornerShape(7.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (selected) MidnightNavy else TextOffWhite,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
        )
    }
}

private fun addGlowingRoutePolyline(view: MapView, points: List<GeoPoint>) {
    if (points.size < 2) return
    val halo = Polyline(view).apply {
        setPoints(points)
        outlinePaint.color = AndroidColor.argb(105, 0, 229, 255)
        outlinePaint.strokeWidth = 14f
        outlinePaint.strokeCap = Paint.Cap.ROUND
        outlinePaint.strokeJoin = Paint.Join.ROUND
        outlinePaint.isAntiAlias = true
    }
    val core = Polyline(view).apply {
        setPoints(points)
        outlinePaint.color = AndroidColor.parseColor("#FFC107")
        outlinePaint.strokeWidth = 6f
        outlinePaint.strokeCap = Paint.Cap.ROUND
        outlinePaint.strokeJoin = Paint.Join.ROUND
        outlinePaint.isAntiAlias = true
    }
    view.overlays.add(halo)
    view.overlays.add(core)
}

private fun resolveLocationCoords(locationName: String): Pair<Double, Double> {
    val preset = DindigulLocations.presets.firstOrNull {
        locationName.contains(it.name, ignoreCase = true) ||
            it.name.contains(locationName.trim(), ignoreCase = true)
    }
    if (preset != null) return preset.latitude to preset.longitude
    val lower = locationName.lowercase()
    return when {
        "palani" in lower || "பழனி" in lower -> 10.4500 to 77.5161
        "kodai" in lower || "கொடைக்கானல்" in lower -> 10.2381 to 77.4892
        "madurai" in lower || "மதுரை" in lower -> 9.8345 to 78.0934
        "trichy" in lower || "திருச்சி" in lower -> 10.7654 to 78.7097
        "oddanchatram" in lower || "ஒட்டன்சத்திரம்" in lower -> 10.4833 to 77.7500
        "batlagundu" in lower || "வத்தலகுண்டு" in lower -> 10.1636 to 77.7595
        "gandhigram" in lower || "காந்திகிராமம்" in lower -> 10.2785 to 77.9345
        "psna" in lower -> 10.4220 to 77.9020
        "railway" in lower || "junction" in lower -> 10.3549 to 77.9835
        "rockfort" in lower || "மலைக்கோட்டை" in lower -> 10.3624 to 77.9695
        else -> DindigulLocations.CENTER_LAT to DindigulLocations.CENTER_LNG
    }
}

private fun buildMaxTrackDarkTileFilter(): ColorMatrixColorFilter {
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
    isSelected: Boolean,
    bearingDegrees: Float = 0f
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val widthPx = ((if (isSelected) 66f else 56f) * density).toInt()
    val heightPx = ((if (isSelected) 52f else 44f) * density).toInt()
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Top rotating directional navigation arrow (Rapido-style bearing indicator)
    val arrowCx = widthPx / 2f
    val arrowCy = 13f * density
    val arrowRadius = 10.5f * density
    val arrowCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#041030")
    }
    val arrowBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * density
    }
    canvas.drawCircle(arrowCx, arrowCy, arrowRadius, arrowCirclePaint)
    canvas.drawCircle(arrowCx, arrowCy, arrowRadius, arrowBorderPaint)

    canvas.save()
    canvas.rotate(bearingDegrees, arrowCx, arrowCy)
    val arrowFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        style = Paint.Style.FILL
    }
    val arrowPath = Path().apply {
        moveTo(arrowCx, arrowCy - 6.5f * density)
        lineTo(arrowCx - 4.8f * density, arrowCy + 4.5f * density)
        lineTo(arrowCx, arrowCy + 2.2f * density)
        lineTo(arrowCx + 4.8f * density, arrowCy + 4.5f * density)
        close()
    }
    canvas.drawPath(arrowPath, arrowFill)
    canvas.restore()

    // Bottom reg-number pill
    val pillTop = 25f * density
    val pillBottom = heightPx - 2f * density
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#041030")
    }
    canvas.drawRoundRect(
        4f * density,
        pillTop,
        widthPx - 4f * density,
        pillBottom,
        7f * density,
        7f * density,
        bgPaint
    )

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        style = Paint.Style.STROKE
        strokeWidth = (if (isSelected) 2f else 1.4f) * density
    }
    canvas.drawRoundRect(
        4f * density,
        pillTop,
        widthPx - 4f * density,
        pillBottom,
        7f * density,
        7f * density,
        strokePaint
    )

    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
    val pillMidY = (pillTop + pillBottom) / 2f
    canvas.drawCircle(11f * density, pillMidY, 3f * density, dotPaint)

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isSelected) AndroidColor.parseColor("#FFC107") else AndroidColor.WHITE
        textSize = (if (isSelected) 10f else 9f) * density
        typeface = Typeface.DEFAULT_BOLD
    }
    canvas.drawText(regSuffix, 17f * density, pillMidY + 3.5f * density, textPaint)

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
