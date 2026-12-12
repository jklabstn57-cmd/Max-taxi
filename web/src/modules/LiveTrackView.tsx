import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  ExternalLink,
  Navigation,
  PhoneCall,
  Radio,
  Satellite
} from 'lucide-react';
import { useBrowserGeolocation } from '../hooks/useGeolocation';
import { AppStrings } from '../i18n/strings';
import {
  Booking,
  DINDIGUL_CENTER,
  FleetVehicle,
  nearestLandmarkName
} from '../types/maxtrack';

interface LiveTrackViewProps {
  vehicles: FleetVehicle[];
  bookings: Booking[];
  strings: AppStrings;
  focusedBookingId: string | null;
  onUpdateVehicleGps: (params: {
    vehicleId: string;
    latitude: number;
    longitude: number;
    speedKmh: number;
    locationName: string;
    routeName: string;
    gpsTimestampMillis: number;
  }) => Promise<void>;
  onMarkGpsInactive: (vehicleId: string) => Promise<void>;
  onToggleVehicleDuty: (vehicle: FleetVehicle, onDuty: boolean) => Promise<void>;
  onUpdateTripProgress: (booking: Booking, progress: number, eta: number) => Promise<void>;
}

type TrackRoleMode = 'MANAGER' | 'CUSTOMER';
type CabFilter = 'ALL' | 'AVAILABLE' | 'ON_TRIP';

function projectToRadar(lat: number, lng: number): { x: number; y: number } {
  // Project Dindigul region (~10.10..10.55 N, 77.45..78.15 E) cleanly inside 320x200 SVG
  const dx = (lng - DINDIGUL_CENTER.lng) * 280;
  const dy = (DINDIGUL_CENTER.lat - lat) * 320;
  const x = Math.max(18, Math.min(302, 160 + dx));
  const y = Math.max(18, Math.min(182, 100 + dy));
  return { x, y };
}

export const LiveTrackView: React.FC<LiveTrackViewProps> = ({
  vehicles,
  bookings,
  strings,
  focusedBookingId,
  onUpdateVehicleGps,
  onMarkGpsInactive,
  onToggleVehicleDuty,
  onUpdateTripProgress
}) => {
  const [roleMode, setRoleMode] = useState<TrackRoleMode>(focusedBookingId ? 'CUSTOMER' : 'MANAGER');
  const [cabFilter, setCabFilter] = useState<CabFilter>('ALL');
  const [selectedVehicleId, setSelectedVehicleId] = useState<string>('');
  const [driverVehicleId, setDriverVehicleId] = useState<string>('');
  const [gpsStatusMsg, setGpsStatusMsg] = useState<string | null>(null);

  const geo = useBrowserGeolocation();

  const activeBookings = useMemo(
    () => bookings.filter((b) => b.status === 'ACTIVE' || b.status === 'ASSIGNED'),
    [bookings]
  );

  const customerTrip = useMemo(() => {
    if (focusedBookingId) {
      const match = bookings.find((b) => b.id === focusedBookingId);
      if (match) return match;
    }
    return activeBookings[0] ?? null;
  }, [focusedBookingId, bookings, activeBookings]);

  const filteredVehicles = useMemo(() => {
    return vehicles.filter((v) => {
      if (cabFilter === 'AVAILABLE') return v.availabilityStatus === 'AVAILABLE';
      if (cabFilter === 'ON_TRIP') return v.availabilityStatus === 'ON_TRIP';
      return true;
    });
  }, [vehicles, cabFilter]);

  const selectedVehicle = useMemo(() => {
    if (roleMode === 'CUSTOMER' && customerTrip?.assignedVehicleId) {
      return vehicles.find((v) => v.id === customerTrip.assignedVehicleId) ?? vehicles[0] ?? null;
    }
    return (
      filteredVehicles.find((v) => v.id === selectedVehicleId) ??
      filteredVehicles[0] ??
      vehicles[0] ??
      null
    );
  }, [roleMode, customerTrip, vehicles, filteredVehicles, selectedVehicleId]);

  const activeDriverVehicle = useMemo(
    () => vehicles.find((v) => v.id === driverVehicleId) ?? vehicles[0] ?? null,
    [vehicles, driverVehicleId]
  );

  const handleStartBrowserGps = () => {
    if (!activeDriverVehicle) return;
    setGpsStatusMsg(null);
    geo.startTracking((fix) => {
      const landmark = nearestLandmarkName(fix.latitude, fix.longitude);
      void onUpdateVehicleGps({
        vehicleId: activeDriverVehicle.id,
        latitude: fix.latitude,
        longitude: fix.longitude,
        speedKmh: fix.speedKmh,
        locationName: `${landmark.locationName} (Browser GPS)`,
        routeName: landmark.routeName,
        gpsTimestampMillis: fix.timestampMillis
      }).catch((err) => {
        setGpsStatusMsg(err instanceof Error ? err.message : 'Unable to push GPS update.');
      });
    });
  };

  const handleStopBrowserGps = async () => {
    geo.stopTracking();
    if (activeDriverVehicle) {
      try {
        await onMarkGpsInactive(activeDriverVehicle.id);
      } catch (err) {
        setGpsStatusMsg(err instanceof Error ? err.message : 'Failed to stop GPS status.');
      }
    }
  };

  return (
    <section data-testid="live-track-screen">
      <div className="mt-card mt-card-gold">
        <div className="mt-section-label">{strings.liveHeaderSubtitle}</div>
        <h1 className="mt-heading" style={{ marginBottom: 10 }}>{strings.liveHeaderTitle}</h1>

        <div className="mt-seg-row mt-seg-2" style={{ marginBottom: 8 }}>
          <button
            type="button"
            className={`mt-seg-btn ${roleMode === 'MANAGER' ? 'active' : ''}`}
            data-testid="track-mode-manager"
            onClick={() => setRoleMode('MANAGER')}
          >
            {strings.modeOwnerManager}
          </button>
          <button
            type="button"
            className={`mt-seg-btn ${roleMode === 'CUSTOMER' ? 'active' : ''}`}
            data-testid="track-mode-customer"
            onClick={() => setRoleMode('CUSTOMER')}
          >
            {strings.modeCustomerTrip}
          </button>
        </div>

        {roleMode === 'MANAGER' && (
          <div className="mt-chips-wrap">
            {(
              [
                { id: 'ALL', label: strings.filterAllCabs },
                { id: 'AVAILABLE', label: strings.filterAvailCabs },
                { id: 'ON_TRIP', label: strings.filterOnTripCabs }
              ] as { id: CabFilter; label: string }[]
            ).map((f) => (
              <button
                key={f.id}
                type="button"
                className={`mt-chip ${cabFilter === f.id ? 'active' : ''}`}
                onClick={() => setCabFilter(f.id)}
              >
                {f.label}
              </button>
            ))}
          </div>
        )}
      </div>

      {/* Tactical Dindigul Coordinate Radar (Plots real Firestore coordinates; never simulates movement) */}
      <div className="mt-card">
        <div className="mt-row" style={{ marginBottom: 8 }}>
          <span className="mt-section-label" style={{ marginBottom: 0 }}>
            DINDIGUL CORRIDOR RADAR (NH 44 • SH 35 • NH 83)
          </span>
          <span
            className={`mt-badge ${selectedVehicle?.gpsActive ? 'mt-badge-green' : 'mt-badge-amber'}`}
            data-testid="selected-vehicle-gps-badge"
          >
            <Satellite size={12} />
            <span>{selectedVehicle?.gpsActive ? strings.gpsLiveBadge : strings.gpsStandbyBadge}</span>
          </span>
        </div>

        <svg
          viewBox="0 0 320 200"
          role="img"
          aria-label="Dindigul Fleet GPS Map"
          style={{
            width: '100%',
            height: 205,
            borderRadius: 14,
            background: 'radial-gradient(circle at center, #0a2472 0%, #030b26 100%)',
            border: '1px solid rgba(0,229,255,0.35)'
          }}
        >
          {/* Grid rings */}
          <circle cx="160" cy="100" r="35" fill="none" stroke="rgba(0,229,255,0.16)" strokeWidth="1" />
          <circle cx="160" cy="100" r="70" fill="none" stroke="rgba(0,229,255,0.14)" strokeWidth="1" />
          <circle cx="160" cy="100" r="105" fill="none" stroke="rgba(0,229,255,0.1)" strokeWidth="1" />
          {/* Highways */}
          <line x1="15" y1="95" x2="305" y2="105" stroke="rgba(0,229,255,0.28)" strokeDasharray="5 4" strokeWidth="1.5" />
          <line x1="160" y1="12" x2="160" y2="188" stroke="rgba(255,193,7,0.28)" strokeDasharray="5 4" strokeWidth="1.5" />
          <text x="165" y="24" fill="#FFC107" fontSize="8" fontWeight="700">NH 44 Karur</text>
          <text x="165" y="190" fill="#FFC107" fontSize="8" fontWeight="700">NH 44 Madurai</text>
          <text x="14" y="89" fill="#00E5FF" fontSize="8" fontWeight="700">Palani / Kodai</text>
          <text x="242" y="99" fill="#00E5FF" fontSize="8" fontWeight="700">NH 83 Trichy</text>

          {(roleMode === 'CUSTOMER' && selectedVehicle ? [selectedVehicle] : filteredVehicles).map((v) => {
            const pt = projectToRadar(v.latitude, v.longitude);
            const isSel = selectedVehicle?.id === v.id;
            const fill = v.availabilityStatus === 'ON_TRIP' ? '#FF5252' : v.availabilityStatus === 'AVAILABLE' ? '#00E676' : '#FFCA28';
            return (
              <g
                key={v.id}
                style={{ cursor: 'pointer' }}
                onClick={() => setSelectedVehicleId(v.id)}
              >
                {isSel && (
                  <circle cx={pt.x} cy={pt.y} r="11" fill="rgba(255,193,7,0.22)" stroke="#FFC107" strokeWidth="1.5" />
                )}
                <circle cx={pt.x} cy={pt.y} r={isSel ? 5.5 : 4} fill={fill} stroke="#030B26" strokeWidth="1.2" />
              </g>
            );
          })}
        </svg>

        {selectedVehicle && !selectedVehicle.gpsActive && (
          <div className="mt-banner mt-banner-amber" style={{ marginTop: 10, marginBottom: 0 }} data-testid="gps-no-fix-notice">
            <span>{strings.gpsNoFixNotice}</span>
          </div>
        )}
      </div>

      {/* Selected Vehicle / Customer Trip Telemetry */}
      {selectedVehicle && (
        <div className="mt-card">
          <div className="mt-row" style={{ marginBottom: 6 }}>
            <div>
              <div style={{ fontWeight: 800, fontSize: 16, color: 'var(--mt-gold)' }}>
                {selectedVehicle.regNumber} • {selectedVehicle.modelName}
              </div>
              <div className="mt-muted" style={{ fontSize: 12 }}>
                Driver: {selectedVehicle.driverName} • {selectedVehicle.currentLocationName}
              </div>
            </div>
            <span className={`mt-badge ${selectedVehicle.availabilityStatus === 'ON_TRIP' ? 'mt-badge-red' : 'mt-badge-green'}`}>
              {selectedVehicle.availabilityStatus}
            </span>
          </div>

          <div className="mt-grid-2" style={{ fontSize: 12.5, marginBottom: 10 }}>
            <div>
              <span className="mt-muted">Coordinates: </span>
              <strong data-testid="selected-vehicle-coords">
                {selectedVehicle.latitude.toFixed(4)}, {selectedVehicle.longitude.toFixed(4)}
              </strong>
            </div>
            <div>
              <span className="mt-muted">Speed: </span>
              <strong>{selectedVehicle.gpsActive ? `${selectedVehicle.speedKmh} km/h` : '0 km/h (No Fix)'}</strong>
            </div>
            <div>
              <span className="mt-muted">Route: </span>
              <span>{selectedVehicle.routeName}</span>
            </div>
            <div>
              <span className="mt-muted">Active Ref: </span>
              <span>{selectedVehicle.currentTripRef || 'Standby'}</span>
            </div>
          </div>

          {customerTrip && roleMode === 'CUSTOMER' && (
            <div style={{ marginBottom: 10, padding: 10, borderRadius: 12, background: 'rgba(3,11,38,0.7)', border: '1px solid rgba(255,193,7,0.35)' }}>
              <div className="mt-row" style={{ fontSize: 12.5, marginBottom: 6 }}>
                <strong>Trip {customerTrip.bookingRef}</strong>
                <span className="mt-gold-text">
                  ETA: {customerTrip.etaMinutes} min • {customerTrip.progressPercent}%
                </span>
              </div>
              <div className="mt-muted" style={{ fontSize: 12 }}>
                {customerTrip.pickupLocation} → {customerTrip.dropLocation}
              </div>
              {customerTrip.status === 'ACTIVE' && (
                <div className="mt-chips-wrap" style={{ marginTop: 8 }}>
                  {[25, 50, 75, 95].map((pct) => (
                    <button
                      key={pct}
                      type="button"
                      className="mt-chip"
                      onClick={() => void onUpdateTripProgress(customerTrip, pct, Math.max(3, Math.round((100 - pct) / 3)))}
                    >
                      Set {pct}%
                    </button>
                  ))}
                </div>
              )}
            </div>
          )}

          <div className="mt-grid-2">
            <a href={`tel:${selectedVehicle.driverMobile}`} className="mt-btn-outline mt-btn-green">
              <PhoneCall size={14} />
              <span>{strings.callDriverCta}</span>
            </a>
            <a
              href={`https://www.google.com/maps/search/?api=1&query=${selectedVehicle.latitude},${selectedVehicle.longitude}`}
              target="_blank"
              rel="noopener noreferrer"
              className="mt-btn-outline"
              data-testid="open-google-maps-link"
            >
              <ExternalLink size={14} />
              <span>{strings.openMapsCta}</span>
            </a>
          </div>
        </div>
      )}

      {/* Driver Genuine Browser Geolocation Panel */}
      <div className="mt-card mt-card-gold">
        <div className="mt-row-start" style={{ marginBottom: 6 }}>
          <Radio size={18} color="#FFC107" />
          <div>
            <div className="mt-section-label" style={{ marginBottom: 0 }}>{strings.driverGpsPanelTitle}</div>
            <div className="mt-muted" style={{ fontSize: 11.5 }}>{strings.driverGpsPanelSubtitle}</div>
          </div>
        </div>

        <div className="mt-banner mt-banner-cyan" style={{ marginTop: 8 }}>
          <span>{strings.browserGpsLimitation}</span>
        </div>

        {activeDriverVehicle && (
          <>
            <div className="mt-field">
              <label className="mt-label" htmlFor="driver-vehicle-select">Select Driver Vehicle</label>
              <select
                id="driver-vehicle-select"
                className="mt-select"
                value={activeDriverVehicle.id}
                onChange={(e) => setDriverVehicleId(e.target.value)}
              >
                {vehicles.map((v) => (
                  <option key={v.id} value={v.id}>
                    {v.regNumber} — {v.driverName} ({v.onDuty ? 'On Duty' : 'Off Duty'})
                  </option>
                ))}
              </select>
            </div>

            <div className="mt-row" style={{ marginBottom: 12 }}>
              <span style={{ fontSize: 13, fontWeight: 700 }}>Driver Duty Status</span>
              <label className="mt-switch">
                <input
                  type="checkbox"
                  checked={activeDriverVehicle.onDuty}
                  onChange={(e) => void onToggleVehicleDuty(activeDriverVehicle, e.target.checked)}
                />
                <span className="mt-switch-slider" />
              </label>
            </div>

            {geo.error && (
              <div className="mt-banner mt-banner-red" data-testid="browser-gps-error">
                <span className="mt-row-start">
                  <AlertTriangle size={15} />
                  <span>{geo.error}</span>
                </span>
              </div>
            )}

            {gpsStatusMsg && <div className="mt-banner mt-banner-amber">{gpsStatusMsg}</div>}

            {geo.fix && (
              <div className="mt-banner mt-banner-cyan" data-testid="browser-gps-live-fix">
                <span>
                  Live Fix: {geo.fix.latitude.toFixed(5)}, {geo.fix.longitude.toFixed(5)} (±{geo.fix.accuracyMeters}m • {geo.fix.speedKmh} km/h)
                </span>
              </div>
            )}

            {!geo.watching ? (
              <button
                type="button"
                className="mt-btn-gold"
                data-testid="start-browser-gps-button"
                onClick={handleStartBrowserGps}
              >
                <Navigation size={16} />
                <span>{strings.startBrowserGps}</span>
              </button>
            ) : (
              <button
                type="button"
                className="mt-btn-outline mt-btn-danger"
                style={{ width: '100%' }}
                data-testid="stop-browser-gps-button"
                onClick={() => void handleStopBrowserGps()}
              >
                <span>{strings.stopBrowserGps}</span>
              </button>
            )}
          </>
        )}
      </div>
    </section>
  );
};
