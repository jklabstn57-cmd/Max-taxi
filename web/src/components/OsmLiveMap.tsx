import React, { useEffect, useRef } from 'react';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { Crosshair } from 'lucide-react';
import { Booking, DINDIGUL_CENTER, DINDIGUL_PRESETS, FleetVehicle } from '../types/maxtrack';

export interface OsmLiveMapProps {
  vehicles: FleetVehicle[];
  selectedVehicleId?: string | null;
  activeBooking?: Booking | null;
  liveUserGps?: { latitude: number; longitude: number; speedKmh: number } | null;
  onSelectVehicle: (vehicleId: string) => void;
}

export function resolveDindigulCoords(locationName: string): [number, number] {
  const lower = locationName.toLowerCase();
  const preset = DINDIGUL_PRESETS.find(
    (p) => lower.includes(p.name.toLowerCase()) || p.name.toLowerCase().includes(lower.trim())
  );
  if (preset) return [preset.latitude, preset.longitude];
  if (lower.includes('palani') || lower.includes('பழனி')) return [10.4494, 77.5209];
  if (lower.includes('kodai') || lower.includes('கொடைக்கானல்')) return [10.2381, 77.4892];
  if (lower.includes('madurai') || lower.includes('மதுரை')) return [9.8345, 78.0934];
  if (lower.includes('trichy') || lower.includes('திருச்சி')) return [10.7654, 78.7097];
  if (lower.includes('oddanchatram') || lower.includes('ஒட்டன்சத்திரம்')) return [10.4839, 77.7524];
  if (lower.includes('batlagundu') || lower.includes('வத்தலகுண்டு')) return [10.1636, 77.7595];
  if (lower.includes('gandhigram') || lower.includes('காந்திகிராமம்')) return [10.2785, 77.9345];
  if (lower.includes('psna')) return [10.422, 77.902];
  if (lower.includes('railway') || lower.includes('junction')) return [10.3549, 77.9835];
  if (lower.includes('rockfort') || lower.includes('மலைக்கோட்டை')) return [10.3608, 77.9616];
  return [DINDIGUL_CENTER.lat, DINDIGUL_CENTER.lng];
}

export const OsmLiveMap: React.FC<OsmLiveMapProps> = ({
  vehicles,
  selectedVehicleId,
  activeBooking,
  liveUserGps,
  onSelectVehicle
}) => {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const mapRef = useRef<L.Map | null>(null);
  const layerGroupRef = useRef<L.LayerGroup | null>(null);
  const onSelectRef = useRef(onSelectVehicle);
  onSelectRef.current = onSelectVehicle;

  // Initialize Leaflet dark CartoDB OpenStreetMap layer centered on Dindigul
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

      L.tileLayer('https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png', {
        attribution: '&copy; OpenStreetMap &copy; CARTO',
        subdomains: 'abcd',
        maxZoom: 19
      }).addTo(map);

      const group = L.layerGroup().addTo(map);
      mapRef.current = map;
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
      if (mapRef.current) {
        try {
          mapRef.current.remove();
        } catch {
          // Ignore cleanup errors in headless test runners
        }
        mapRef.current = null;
        layerGroupRef.current = null;
      }
    };
  }, []);

  // Update markers, active trip polyline, and live user GPS dot whenever Firestore data updates
  useEffect(() => {
    const map = mapRef.current;
    const group = layerGroupRef.current;
    if (!map || !group) return;

    try {
      group.clearLayers();

      const selectedVehicle = vehicles.find((v) => v.id === selectedVehicleId);

      // 1. Active trip polyline (Pickup -> Vehicle -> Drop)
      if (activeBooking) {
        const pickupLatLng = resolveDindigulCoords(activeBooking.pickupLocation);
        const dropLatLng = resolveDindigulCoords(activeBooking.dropLocation);
        const routeLatLngs: L.LatLngExpression[] = [pickupLatLng];
        if (selectedVehicle) {
          routeLatLngs.push([selectedVehicle.latitude, selectedVehicle.longitude]);
        }
        routeLatLngs.push(dropLatLng);

        L.polyline(routeLatLngs, {
          color: '#FFC107',
          weight: 4,
          opacity: 0.9,
          dashArray: '8 6'
        }).addTo(group);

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

      // 2. Live User / Driver Browser GPS Dot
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

      // 3. Glowing TN57 Vehicle Markers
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

        const cabIcon = L.divIcon({
          className: 'mt-osm-pin-wrap',
          html: `<div class="mt-osm-cab-marker ${isSel ? 'selected' : ''}" style="--cab-accent:${accent}">
            <span class="mt-osm-cab-dot" style="background:${accent}"></span>
            <span class="mt-osm-cab-reg">${suffix}</span>
          </div>`,
          iconSize: [isSel ? 64 : 54, isSel ? 28 : 24],
          iconAnchor: [isSel ? 32 : 27, isSel ? 14 : 12]
        });

        const marker = L.marker([v.latitude, v.longitude], { icon: cabIcon });
        marker.on('click', () => onSelectRef.current(v.id));
        marker.bindTooltip(`${v.regNumber} • ${v.driverName} (${v.currentLocationName})`, {
          direction: 'top',
          offset: [0, -10]
        });
        marker.addTo(group);
      });
    } catch {
      // Safe fallback in headless jsdom tests
    }
  }, [vehicles, selectedVehicleId, activeBooking, liveUserGps]);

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
    <div style={{ position: 'relative' }} data-testid="osm-live-map">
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
        DINDIGUL OSM • 10.3673°N 77.9803°E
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
