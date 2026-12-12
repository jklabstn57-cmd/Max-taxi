import React, { useEffect, useRef, useState } from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { Crosshair, Layers } from 'lucide-react';
import { Booking, DINDIGUL_CENTER, DINDIGUL_PRESETS, FleetVehicle } from '../types/maxtrack';

export type OsmMapLayerMode = 'STREET' | 'SATELLITE';

export const OSM_STREET_TILE_URL = 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png';
export const ESRI_SATELLITE_TILE_URL =
  'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}';

export interface OsmLiveMapProps {
  vehicles: FleetVehicle[];
  selectedVehicleId?: string | null;
  activeBooking?: Booking | null;
  liveUserGps?: { latitude: number; longitude: number; speedKmh: number } | null;
  bearingByVehicleId?: Record<string, number>;
  trailPoints?: [number, number][];
  isTamil?: boolean;
  onSelectVehicle: (vehicleId: string) => void;
}

export function resolveDindigulCoords(locationName: string): [number, number] {
  const lower = locationName.toLowerCase();
  const preset = DINDIGUL_PRESETS.find(
    (p) => lower.includes(p.name.toLowerCase()) || p.name.toLowerCase().includes(lower.trim())
  );
  if (preset) return [preset.latitude, preset.longitude];
  if (lower.includes('palani') || lower.includes('பழனி')) return [10.45, 77.5161];
  if (lower.includes('kodai') || lower.includes('கொடைக்கானல்')) return [10.2381, 77.4892];
  if (lower.includes('madurai') || lower.includes('மதுரை')) return [9.8345, 78.0934];
  if (lower.includes('trichy') || lower.includes('திருச்சி')) return [10.7654, 78.7097];
  if (lower.includes('oddanchatram') || lower.includes('ஒட்டன்சத்திரம்')) return [10.4833, 77.75];
  if (lower.includes('batlagundu') || lower.includes('வத்தலகுண்டு')) return [10.1636, 77.7595];
  if (lower.includes('gandhigram') || lower.includes('காந்திகிராமம்')) return [10.2785, 77.9345];
  if (lower.includes('psna')) return [10.422, 77.902];
  if (lower.includes('railway') || lower.includes('junction')) return [10.3549, 77.9835];
  if (lower.includes('rockfort') || lower.includes('மலைக்கோட்டை')) return [10.3624, 77.9695];
  return [DINDIGUL_CENTER.lat, DINDIGUL_CENTER.lng];
}

function buildBaseTileLayer(mode: OsmMapLayerMode): L.TileLayer {
  if (mode === 'SATELLITE') {
    return L.tileLayer(ESRI_SATELLITE_TILE_URL, {
      attribution: 'Tiles &copy; Esri World Imagery',
      maxZoom: 19
    });
  }
  return L.tileLayer(OSM_STREET_TILE_URL, {
    attribution: '&copy; OpenStreetMap contributors',
    maxZoom: 19,
    className: 'mt-osm-street-tiles'
  });
}

function drawGlowingRoutePolyline(group: L.LayerGroup, points: L.LatLngExpression[]): void {
  if (points.length < 2) return;
  // Outer electric cyan glow halo
  L.polyline(points, {
    color: '#00E5FF',
    weight: 9,
    opacity: 0.36,
    lineCap: 'round',
    lineJoin: 'round'
  }).addTo(group);

  // Inner bright MAX gold route line
  L.polyline(points, {
    color: '#FFC107',
    weight: 4,
    opacity: 0.96,
    dashArray: '10 6',
    lineCap: 'round',
    lineJoin: 'round'
  }).addTo(group);
}

export const OsmLiveMap: React.FC<OsmLiveMapProps> = ({
  vehicles,
  selectedVehicleId,
  activeBooking,
  liveUserGps,
  bearingByVehicleId = {},
  trailPoints = [],
  isTamil = true,
  onSelectVehicle
}) => {
  const [layerMode, setLayerMode] = useState<OsmMapLayerMode>('STREET');
  const containerRef = useRef<HTMLDivElement | null>(null);
  const mapRef = useRef<L.Map | null>(null);
  const tileLayerRef = useRef<L.TileLayer | null>(null);
  const layerGroupRef = useRef<L.LayerGroup | null>(null);
  const vehicleMarkersRef = useRef<Map<string, L.Marker>>(new Map());
  const onSelectRef = useRef(onSelectVehicle);
  onSelectRef.current = onSelectVehicle;

  // Initialize Leaflet keyless OpenStreetMap layer centered on Dindigul
  useEffect(() => {
    const el = containerRef.current;
    if (!el || mapRef.current) return;

    try {
      const map = L.map(el, {
        center: [DINDIGUL_CENTER.lat, DINDIGUL_CENTER.lng],
        zoom: 12,
        zoomControl: false,
        attributionControl: true
      });

      const baseTile = buildBaseTileLayer('STREET').addTo(map);
      const group = L.layerGroup().addTo(map);
      mapRef.current = map;
      tileLayerRef.current = baseTile;
      layerGroupRef.current = group;

      window.setTimeout(() => {
        try {
          map.invalidateSize();
        } catch {
          // Safe in headless environments
        }
      }, 150);
    } catch {
      // Safe fallback in test jsdom environment without layout geometry
    }

    return () => {
      vehicleMarkersRef.current.clear();
      if (mapRef.current) {
        try {
          mapRef.current.remove();
        } catch {
          // Ignore cleanup errors in headless test runners
        }
        mapRef.current = null;
        tileLayerRef.current = null;
        layerGroupRef.current = null;
      }
    };
  }, []);

  // Swap keyless Street <-> Esri World Imagery Satellite tiles cleanly on toggle
  useEffect(() => {
    const map = mapRef.current;
    if (!map) return;
    try {
      if (tileLayerRef.current) {
        map.removeLayer(tileLayerRef.current);
      }
      tileLayerRef.current = buildBaseTileLayer(layerMode).addTo(map);
      tileLayerRef.current.bringToBack();
    } catch {
      // Safe fallback in headless environments
    }
  }, [layerMode]);

  // Update markers, glowing cyan-gold route polyline, rotating cab navigation arrow, and live GPS dot
  useEffect(() => {
    const map = mapRef.current;
    const group = layerGroupRef.current;
    if (!map || !group) return;

    try {
      group.clearLayers();

      const selectedVehicle = vehicles.find((v) => v.id === selectedVehicleId);

      // 1. Live GPS breadcrumb trail (when driving / simulating)
      if (trailPoints.length >= 2) {
        drawGlowingRoutePolyline(group, trailPoints);
      }

      // 2. Active trip polyline (Pickup -> Live Vehicle -> Drop)
      if (activeBooking) {
        const pickupLatLng = resolveDindigulCoords(activeBooking.pickupLocation);
        const dropLatLng = resolveDindigulCoords(activeBooking.dropLocation);
        const routeLatLngs: L.LatLngExpression[] = [pickupLatLng];
        if (selectedVehicle) {
          routeLatLngs.push([selectedVehicle.latitude, selectedVehicle.longitude]);
        }
        routeLatLngs.push(dropLatLng);

        drawGlowingRoutePolyline(group, routeLatLngs);

        const makePin = (letter: string, bg: string) =>
          L.divIcon({
            className: 'mt-osm-pin-wrap',
            html: `<div class="mt-osm-endpoint" style="background:${bg}">${letter}</div>`,
            iconSize: [22, 22],
            iconAnchor: [11, 11]
          });

        L.marker(pickupLatLng, { icon: makePin('P', '#00E676') })
          .bindTooltip(`Pickup: ${activeBooking.pickupLocation}`)
          .addTo(group);

        L.marker(dropLatLng, { icon: makePin('D', '#FFC107') })
          .bindTooltip(`Drop: ${activeBooking.dropLocation}`)
          .addTo(group);
      }

      // 3. Live User / Driver Browser GPS Dot
      if (liveUserGps) {
        const gpsIcon = L.divIcon({
          className: 'mt-osm-pin-wrap',
          html: '<div class="mt-osm-user-gps"><span class="mt-osm-user-gps-pulse"></span><span class="mt-osm-user-gps-core"></span></div>',
          iconSize: [24, 24],
          iconAnchor: [12, 12]
        });
        L.marker([liveUserGps.latitude, liveUserGps.longitude], { icon: gpsIcon })
          .bindTooltip(`Your Live GPS (${liveUserGps.speedKmh} km/h)`)
          .addTo(group);
      }

      // 4. Rapido-style rotating directional TN57 cab navigation markers (update in-place for smooth CSS glide)
      const activeIds = new Set(vehicles.map((v) => v.id));
      vehicleMarkersRef.current.forEach((marker, id) => {
        if (!activeIds.has(id)) {
          map.removeLayer(marker);
          vehicleMarkersRef.current.delete(id);
        }
      });

      vehicles.forEach((v) => {
        const isSel = v.id === selectedVehicleId;
        const isTrip = v.availabilityStatus === 'ON_TRIP';
        const accent = isSel
          ? '#FFC107'
          : v.gpsActive
            ? '#00E5FF'
            : isTrip
              ? '#FF5252'
              : '#00E676';
        const suffix = v.regNumber.slice(-4).trim();
        const bearing = Math.round(bearingByVehicleId[v.id] ?? 0);

        const cabIcon = L.divIcon({
          className: 'mt-osm-pin-wrap',
          html: `<div class="mt-osm-cab-nav" style="--cab-accent:${accent}" data-bearing="${bearing}">
            <div class="mt-osm-cab-arrow" style="transform: rotate(${bearing}deg)">
              <svg width="13" height="13" viewBox="0 0 24 24" fill="${accent}" aria-hidden="true">
                <path d="M12 2L4.5 20.29l.71.71L12 18l6.79 3 .71-.71z"/>
              </svg>
            </div>
            <div class="mt-osm-cab-marker ${isSel ? 'selected' : ''}">
              <span class="mt-osm-cab-dot" style="background:${accent}"></span>
              <span class="mt-osm-cab-reg">${suffix}</span>
            </div>
          </div>`,
          iconSize: [isSel ? 64 : 56, 44],
          iconAnchor: [isSel ? 32 : 28, 16]
        });

        const existingMarker = vehicleMarkersRef.current.get(v.id);
        const tooltipText = `${v.regNumber} • ${v.driverName} (${v.currentLocationName} • ${v.speedKmh} km/h)`;
        if (existingMarker) {
          existingMarker.setLatLng([v.latitude, v.longitude]);
          existingMarker.setIcon(cabIcon);
          existingMarker.setTooltipContent(tooltipText);
          existingMarker.setZIndexOffset(isSel ? 1000 : v.gpsActive ? 500 : 100);
        } else {
          const marker = L.marker([v.latitude, v.longitude], {
            icon: cabIcon,
            zIndexOffset: isSel ? 1000 : v.gpsActive ? 500 : 100
          });
          marker.on('click', () => onSelectRef.current(v.id));
          marker.bindTooltip(tooltipText, {
            direction: 'top',
            offset: [0, -14]
          });
          marker.addTo(map);
          vehicleMarkersRef.current.set(v.id, marker);
        }
      });

      // Gently pan map along with selected vehicle when GPS streaming / demo ride is active
      if (selectedVehicle && (selectedVehicle.gpsActive || trailPoints.length > 0)) {
        map.panTo([selectedVehicle.latitude, selectedVehicle.longitude], { animate: true });
      }
    } catch {
      // Safe fallback in headless jsdom tests
    }
  }, [vehicles, selectedVehicleId, activeBooking, liveUserGps, bearingByVehicleId, trailPoints]);

  const handleRecenter = () => {
    const map = mapRef.current;
    if (!map) return;
    const target = vehicles.find((v) => v.id === selectedVehicleId);
    try {
      if (target) {
        map.setView([target.latitude, target.longitude], 13, { animate: true });
      } else {
        map.setView([DINDIGUL_CENTER.lat, DINDIGUL_CENTER.lng], 12, { animate: true });
      }
    } catch {
      // Safe no-op
    }
  };

  return (
    <div style={{ position: 'relative' }} data-testid="osm-live-map" data-map-layer={layerMode}>
      <div
        style={{
          position: 'absolute',
          top: 8,
          left: 8,
          zIndex: 500,
          padding: '4px 9px',
          borderRadius: 8,
          background: 'rgba(3, 11, 38, 0.88)',
          border: '1px solid rgba(0, 229, 255, 0.45)',
          fontSize: 9.5,
          fontWeight: 800,
          color: 'var(--mt-cyan)',
          letterSpacing: 0.6,
          pointerEvents: 'none'
        }}
      >
        DINDIGUL {layerMode === 'SATELLITE' ? 'SATELLITE' : 'OSM STREET'} • 10.3673°N 77.9803°E
      </div>

      <button
        type="button"
        onClick={handleRecenter}
        aria-label="Center map on Dindigul"
        data-testid="osm-recenter-button"
        style={{
          position: 'absolute',
          top: 8,
          right: 8,
          zIndex: 500,
          width: 36,
          height: 36,
          borderRadius: '50%',
          border: '1px solid rgba(255, 193, 7, 0.7)',
          background: 'rgba(3, 11, 38, 0.9)',
          color: '#00E5FF',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          cursor: 'pointer'
        }}
      >
        <Crosshair size={16} />
      </button>

      <div
        ref={containerRef}
        aria-label="Dindigul Fleet Live OpenStreetMap"
        className="mt-osm-container"
      />

      {/* Keyless Street vs Satellite Toggle Pill */}
      <div
        className="mt-osm-layer-toggle"
        role="group"
        aria-label={isTamil ? 'வரைபட வகை தேர்வு' : 'Map Layer Toggle'}
        data-testid="osm-layer-toggle"
      >
        <Layers size={12} color="#00E5FF" style={{ marginLeft: 4, marginRight: 2 }} />
        <button
          type="button"
          className={`mt-osm-layer-btn ${layerMode === 'STREET' ? 'active' : ''}`}
          data-testid="osm-layer-street-btn"
          onClick={() => setLayerMode('STREET')}
        >
          {isTamil ? 'ரோடு வியூ (Street)' : 'Street View'}
        </button>
        <button
          type="button"
          className={`mt-osm-layer-btn ${layerMode === 'SATELLITE' ? 'active' : ''}`}
          data-testid="osm-layer-satellite-btn"
          onClick={() => setLayerMode('SATELLITE')}
        >
          {isTamil ? 'சாட்டிலைட் (Satellite)' : 'Satellite'}
        </button>
      </div>

      <div
        style={{
          position: 'absolute',
          bottom: 24,
          right: 8,
          zIndex: 500,
          padding: '3px 8px',
          borderRadius: 8,
          background: 'rgba(3, 11, 38, 0.88)',
          border: '1px solid rgba(255, 193, 7, 0.38)',
          fontSize: 9.5,
          fontWeight: 700,
          color: 'var(--mt-offwhite)',
          display: 'flex',
          alignItems: 'center',
          gap: 8,
          pointerEvents: 'none'
        }}
      >
        <span><span style={{ color: '#00E676' }}>●</span> Avail</span>
        <span><span style={{ color: '#FF5252' }}>●</span> On Trip</span>
        <span><span style={{ color: '#00E5FF' }}>●</span> Live GPS</span>
      </div>
    </div>
  );
};
