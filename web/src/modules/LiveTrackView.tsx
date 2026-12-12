import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  ExternalLink,
  FileText,
  Headphones,
  MessageCircle,
  Navigation,
  PhoneCall,
  Radio,
  Satellite,
  ShieldCheck
} from 'lucide-react';
import {
  DriverMorningOdometerCard,
  Fleet20CabTelemetryRadar
} from '../components/DriverTelemetryConsole';
import { InvoiceModal } from '../components/InvoiceModal';
import { OsmLiveMap } from '../components/OsmLiveMap';
import { WhatsAppDispatchModal } from '../components/WhatsAppDispatchModal';
import { useBrowserGeolocation } from '../hooks/useGeolocation';
import { AppStrings } from '../i18n/strings';
import {
  BOOKING_STATUS_DISPLAY,
  Booking,
  effectiveFareInr,
  FleetVehicle,
  formatInr,
  nearestLandmarkName,
  TariffPlan,
  VEHICLE_AVAILABILITY_DISPLAY
} from '../types/maxtrack';
import {
  GpsFixSample,
  VehicleShiftTelemetry
} from '../utils/gpsTelemetryEngine';
import { TollgateRemoteConfig } from '../utils/tollgateAnalyzer';

interface LiveTrackViewProps {
  vehicles: FleetVehicle[];
  bookings: Booking[];
  tariffs?: TariffPlan[];
  tollgateConfig?: TollgateRemoteConfig;
  telemetryMap?: Record<string, VehicleShiftTelemetry>;
  strings: AppStrings;
  focusedBookingId: string | null;
  selectedDriverVehicleId: string;
  initialMode?: 'MANAGER' | 'CUSTOMER';
  showFleetRadarList?: boolean;
  onSelectDriverVehicle: (vehicleId: string) => void;
  onStartDriverShift?: (vehicle: FleetVehicle, morningOdometerKm: number) => void;
  onEndDriverShift?: (vehicleId: string) => void;
  onRecordGpsFix?: (vehicleId: string, fix: GpsFixSample) => void;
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
  onStartTrip: (booking: Booking) => Promise<void>;
  onUpdateTripProgress: (booking: Booking, progress: number, eta: number) => Promise<void>;
  onCompleteTrip: (booking: Booking, finalFareInr: number) => Promise<void>;
}

type TrackRoleMode = 'MANAGER' | 'CUSTOMER';
type CabFilter = 'ALL' | 'AVAILABLE' | 'ON_TRIP';

function deriveBoardingOtp(booking: Booking): string {
  const digits = booking.bookingRef.replace(/\D/g, '');
  if (digits.length >= 4) return digits.slice(-4);
  const seed = (booking.id.charCodeAt(0) * 137 + booking.estimatedFareInr) % 9000;
  return String(1000 + Math.abs(seed));
}

export const LiveTrackView: React.FC<LiveTrackViewProps> = ({
  vehicles,
  bookings,
  tariffs = [],
  tollgateConfig,
  telemetryMap = {},
  strings,
  focusedBookingId,
  selectedDriverVehicleId,
  initialMode,
  showFleetRadarList = false,
  onSelectDriverVehicle,
  onStartDriverShift,
  onEndDriverShift,
  onRecordGpsFix,
  onUpdateVehicleGps,
  onMarkGpsInactive,
  onToggleVehicleDuty,
  onStartTrip,
  onUpdateTripProgress,
  onCompleteTrip
}) => {
  const [roleMode, setRoleMode] = useState<TrackRoleMode>(
    initialMode ?? (focusedBookingId ? 'CUSTOMER' : 'MANAGER')
  );
  const [cabFilter, setCabFilter] = useState<CabFilter>('ALL');
  const [selectedVehicleId, setSelectedVehicleId] = useState<string>('');
  const [gpsStatusMsg, setGpsStatusMsg] = useState<string | null>(null);
  const [invoiceBooking, setInvoiceBooking] = useState<Booking | null>(null);
  const [whatsAppBooking, setWhatsAppBooking] = useState<Booking | null>(null);

  const geo = useBrowserGeolocation();
  const isTamil = strings.language === 'ta';

  const availableCount = useMemo(
    () => vehicles.filter((v) => v.availabilityStatus === 'AVAILABLE' && v.onDuty).length,
    [vehicles]
  );

  const onTripCount = useMemo(
    () => vehicles.filter((v) => v.availabilityStatus === 'ON_TRIP').length,
    [vehicles]
  );

  const activeBookings = useMemo(
    () => bookings.filter((b) => b.status === 'ACTIVE' || b.status === 'ASSIGNED'),
    [bookings]
  );

  const customerTrip = useMemo(() => {
    if (focusedBookingId) {
      const match = bookings.find((b) => b.id === focusedBookingId);
      if (match) return match;
    }
    return activeBookings[0] ?? bookings.find((b) => b.status === 'COMPLETED') ?? bookings[0] ?? null;
  }, [focusedBookingId, bookings, activeBookings]);

  const filteredVehicles = useMemo(() => {
    const base = vehicles.filter((v) => {
      if (cabFilter === 'AVAILABLE') return v.availabilityStatus === 'AVAILABLE' && v.onDuty;
      if (cabFilter === 'ON_TRIP') return v.availabilityStatus === 'ON_TRIP';
      return v.onDuty || v.availabilityStatus === 'ON_TRIP';
    });
    return base.length > 0 ? base : vehicles;
  }, [vehicles, cabFilter]);

  const selectedVehicle = useMemo(() => {
    if (roleMode === 'CUSTOMER' && customerTrip?.assignedVehicleId) {
      return vehicles.find((v) => v.id === customerTrip.assignedVehicleId) ?? vehicles[0] ?? null;
    }
    return (
      filteredVehicles.find((v) => v.id === selectedVehicleId) ??
      filteredVehicles.find((v) => v.gpsActive) ??
      filteredVehicles.find((v) => v.availabilityStatus === 'ON_TRIP') ??
      filteredVehicles[0] ??
      vehicles[0] ??
      null
    );
  }, [roleMode, customerTrip, vehicles, filteredVehicles, selectedVehicleId]);

  const matchingBooking = useMemo(() => {
    if (roleMode === 'CUSTOMER' && customerTrip) return customerTrip;
    if (!selectedVehicle) return null;
    return (
      bookings.find(
        (b) =>
          (b.assignedVehicleId === selectedVehicle.id || b.bookingRef === selectedVehicle.currentTripRef) &&
          (b.status === 'ACTIVE' || b.status === 'ASSIGNED')
      ) ?? null
    );
  }, [roleMode, customerTrip, selectedVehicle, bookings]);

  const activeDriverVehicle = useMemo(
    () => vehicles.find((v) => v.id === selectedDriverVehicleId) ?? vehicles[0] ?? null,
    [vehicles, selectedDriverVehicleId]
  );

  const recentTripsForInvoice = useMemo(
    () => bookings.filter((b) => b.status !== 'CANCELLED').slice(0, 4),
    [bookings]
  );

  const handleStartBrowserGps = () => {
    if (!activeDriverVehicle) return;
    setGpsStatusMsg(null);
    geo.startTracking((fix) => {
      const landmark = nearestLandmarkName(fix.latitude, fix.longitude);
      onRecordGpsFix?.(activeDriverVehicle.id, {
        latitude: fix.latitude,
        longitude: fix.longitude,
        speedKmh: fix.speedKmh,
        timestampMillis: fix.timestampMillis
      });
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

  const activeDriverTelemetry = activeDriverVehicle ? telemetryMap[activeDriverVehicle.id] : undefined;

  const mapVehicles = roleMode === 'CUSTOMER' && selectedVehicle ? [selectedVehicle] : filteredVehicles;
  const liveUserGps = geo.fix
    ? { latitude: geo.fix.latitude, longitude: geo.fix.longitude, speedKmh: geo.fix.speedKmh }
    : null;

  const highlightedTrip = matchingBooking ?? customerTrip;

  return (
    <section data-testid="live-track-screen">
      {/* Header with Live Available & On Trip Badges */}
      <div className="mt-card mt-card-gold">
        <div className="mt-row" style={{ alignItems: 'flex-start', marginBottom: 10 }}>
          <div>
            <div className="mt-section-label">
              {isTamil ? 'பயண நிலை • நேரடி DINDIGUL GPS' : 'TRIP STATUS • LIVE DINDIGUL GPS'}
            </div>
            <h1 className="mt-heading" style={{ marginBottom: 0 }}>{strings.liveHeaderTitle}</h1>
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 4 }}>
            <span className="mt-badge mt-badge-green">{availableCount} Available</span>
            <span className="mt-badge mt-badge-red">{onTripCount} On Trip</span>
          </div>
        </div>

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

      {/* Merged Active Trip Status + OTP + Digital Invoice + 24x7 Support Card */}
      {highlightedTrip && (
        <div className="mt-card mt-card-gold" data-testid="live-trip-status-hub">
          <div className="mt-row" style={{ alignItems: 'flex-start', marginBottom: 8 }}>
            <div>
              <div className="mt-section-label" style={{ marginBottom: 2 }}>
                {isTamil ? 'பயண நிலை & டிஜிட்டல் ரசீது' : 'TRIP STATUS & DIGITAL INVOICE'}
              </div>
              <div style={{ fontWeight: 800, fontSize: 15, color: 'var(--mt-gold)' }}>
                {highlightedTrip.bookingRef} • {formatInr(effectiveFareInr(highlightedTrip))}
              </div>
              <div style={{ fontSize: 12.5, fontWeight: 700, marginTop: 2 }}>
                {highlightedTrip.pickupLocation} ➔ {highlightedTrip.dropLocation}
              </div>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 5 }}>
              <span
                className={`mt-badge ${
                  highlightedTrip.status === 'ACTIVE'
                    ? 'mt-badge-red'
                    : highlightedTrip.status === 'COMPLETED'
                      ? 'mt-badge-green'
                      : 'mt-badge-cyan'
                }`}
              >
                {BOOKING_STATUS_DISPLAY[highlightedTrip.status]}
              </span>
              {(highlightedTrip.status === 'ASSIGNED' || highlightedTrip.status === 'ACTIVE') && (
                <span className="mt-badge mt-badge-amber" data-testid="live-boarding-otp">
                  <ShieldCheck size={11} />
                  <span>OTP {deriveBoardingOtp(highlightedTrip)}</span>
                </span>
              )}
            </div>
          </div>

          <div className="mt-muted" style={{ fontSize: 11.5, marginBottom: 8 }}>
            {highlightedTrip.assignedVehicleReg
              ? `${highlightedTrip.assignedVehicleReg} • Driver: ${highlightedTrip.assignedDriverName}`
              : 'Dindigul 24x7 Command Desk Dispatch'}
            {' • '}
            {highlightedTrip.journeyDate} {highlightedTrip.pickupTime}
          </div>

          <div className="mt-chips-wrap">
            <button
              type="button"
              className="mt-btn-gold"
              style={{ width: 'auto', minHeight: 40, padding: '8px 14px', fontSize: 12 }}
              data-testid="live-digital-invoice-btn"
              onClick={() => setInvoiceBooking(highlightedTrip)}
            >
              <FileText size={14} />
              <span>{isTamil ? 'டிஜிட்டல் பில் PDF' : 'DIGITAL INVOICE'}</span>
            </button>
            <button
              type="button"
              className="mt-btn-outline mt-btn-whatsapp"
              data-testid="live-whatsapp-receipt-btn"
              onClick={() => setWhatsAppBooking(highlightedTrip)}
            >
              <MessageCircle size={14} />
              <span>{isTamil ? 'வாட்ஸ்அப்' : 'WHATSAPP'}</span>
            </button>
            <a
              href="tel:04512888777"
              className="mt-btn-outline mt-btn-green"
              data-testid="live-trip-support-call-btn"
            >
              <Headphones size={14} />
              <span>{isTamil ? '24x7 உதவி: 0451-2 888 777' : '24x7 SUPPORT'}</span>
            </a>
          </div>
        </div>
      )}

      {/* Real Zero-Cost Dark OpenStreetMap Live GPS Map */}
      <div className="mt-card">
        <OsmLiveMap
          vehicles={mapVehicles}
          selectedVehicleId={selectedVehicle?.id}
          activeBooking={matchingBooking}
          liveUserGps={liveUserGps}
          onSelectVehicle={(id) => setSelectedVehicleId(id)}
        />

        {/* Horizontal Clickable Vehicle Chips */}
        <div className="mt-hscroll" style={{ marginTop: 10 }} data-testid="radar-vehicle-chips">
          {mapVehicles.map((v) => {
            const isSel = selectedVehicle?.id === v.id;
            const dotColor = v.availabilityStatus === 'ON_TRIP' ? '#FF5252' : v.availabilityStatus === 'AVAILABLE' ? '#00E676' : '#FFCA28';
            return (
              <button
                key={v.id}
                type="button"
                className={`mt-chip ${isSel ? 'active' : ''}`}
                style={{ flexShrink: 0, display: 'inline-flex', alignItems: 'center', gap: 5 }}
                onClick={() => setSelectedVehicleId(v.id)}
              >
                <span style={{ width: 7, height: 7, borderRadius: '50%', background: dotColor, display: 'inline-block' }} />
                <span>{v.regNumber}</span>
              </button>
            );
          })}
        </div>

        {selectedVehicle && !selectedVehicle.gpsActive && (
          <div className="mt-banner mt-banner-amber" style={{ marginTop: 10, marginBottom: 0 }} data-testid="gps-no-fix-notice">
            <span>{strings.gpsNoFixNotice}</span>
          </div>
        )}
      </div>

      {/* All 20 Cabs Live Telemetry Radar (MOVING emerald / IDLE amber + Today GPS KM) */}
      {(showFleetRadarList || roleMode === 'MANAGER') && vehicles.length > 0 && (
        <Fleet20CabTelemetryRadar
          vehicles={vehicles}
          telemetryMap={telemetryMap}
          selectedVehicleId={selectedVehicle?.id}
          isTamil={isTamil}
          onSelectVehicle={(id) => setSelectedVehicleId(id)}
        />
      )}

      {/* Selected Vehicle Telemetry Card */}
      {selectedVehicle && (
        <div className="mt-card">
          <div className="mt-row" style={{ alignItems: 'flex-start', marginBottom: 10 }}>
            <div>
              <div style={{ fontWeight: 800, fontSize: 16, color: 'var(--mt-gold)' }}>
                {selectedVehicle.regNumber}
              </div>
              <div className="mt-muted" style={{ fontSize: 12 }}>
                {selectedVehicle.modelName} • Driver: {selectedVehicle.driverName}
              </div>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 4 }}>
              <span
                className={`mt-badge ${selectedVehicle.gpsActive ? 'mt-badge-green' : 'mt-badge-amber'}`}
                data-testid="selected-vehicle-gps-badge"
              >
                <Satellite size={11} />
                <span>{selectedVehicle.gpsActive ? strings.gpsLiveBadge : strings.gpsStandbyBadge}</span>
              </span>
              <span
                className={`mt-badge ${
                  selectedVehicle.availabilityStatus === 'ON_TRIP'
                    ? 'mt-badge-red'
                    : selectedVehicle.availabilityStatus === 'AVAILABLE'
                      ? 'mt-badge-green'
                      : 'mt-badge-amber'
                }`}
              >
                {VEHICLE_AVAILABILITY_DISPLAY[selectedVehicle.availabilityStatus]}
              </span>
            </div>
          </div>

          {/* 2 Telemetry Boxes: SPEED & ETA */}
          <div className="mt-grid-2" style={{ marginBottom: 10 }}>
            <div className="mt-kpi">
              <div className="mt-kpi-label" style={{ marginTop: 0, marginBottom: 3 }}>SPEED</div>
              <div className="mt-kpi-value mt-cyan-text" style={{ fontSize: 17 }}>
                {selectedVehicle.gpsActive ? `${selectedVehicle.speedKmh} km/h` : '0 km/h'}
              </div>
            </div>
            <div className="mt-kpi">
              <div className="mt-kpi-label" style={{ marginTop: 0, marginBottom: 3 }}>ETA</div>
              <div className="mt-kpi-value mt-gold-text" style={{ fontSize: 17 }}>
                {matchingBooking ? `${matchingBooking.etaMinutes} mins` : 'Standby'}
              </div>
            </div>
          </div>

          <div
            style={{
              padding: '9px 11px',
              borderRadius: 12,
              background: 'rgba(3,11,38,0.68)',
              border: '1px solid rgba(0,229,255,0.22)',
              display: 'grid',
              gap: 4,
              fontSize: 12,
              marginBottom: 10
            }}
          >
            <div>
              <span className="mt-muted">LOCATION: </span>
              <strong>{selectedVehicle.currentLocationName}</strong>
            </div>
            <div>
              <span className="mt-muted">ROAD / ROUTE: </span>
              <span>{selectedVehicle.routeName}</span>
            </div>
            <div>
              <span className="mt-muted">COORDS: </span>
              <strong data-testid="selected-vehicle-coords">
                {selectedVehicle.latitude.toFixed(4)}°N, {selectedVehicle.longitude.toFixed(4)}°E
              </strong>
            </div>
          </div>

          {/* Matching Booking Strip + Live Trip Actions (Start / +25% / Complete) */}
          {matchingBooking && (
            <div
              style={{
                marginBottom: 10,
                padding: 11,
                borderRadius: 12,
                background: 'rgba(3,11,38,0.78)',
                border: '1px solid rgba(255,193,7,0.45)'
              }}
              data-testid="live-matching-booking-strip"
            >
              <div style={{ fontWeight: 800, fontSize: 12.5, color: 'var(--mt-gold)', marginBottom: 4 }}>
                TRIP {matchingBooking.bookingRef}: {matchingBooking.pickupLocation} → {matchingBooking.dropLocation}
              </div>
              <div className="mt-row" style={{ fontSize: 11.5, marginBottom: 6 }}>
                <span className="mt-muted">Progress: {matchingBooking.progressPercent}%</span>
                <span className="mt-cyan-text">ETA {matchingBooking.etaMinutes} mins</span>
              </div>
              <div className="mt-progress-track" style={{ marginBottom: 10 }}>
                <div
                  className="mt-progress-fill"
                  style={{ width: `${Math.min(100, Math.max(0, matchingBooking.progressPercent))}%` }}
                />
              </div>

              <div className="mt-chips-wrap">
                {matchingBooking.status === 'ASSIGNED' && (
                  <button
                    type="button"
                    className="mt-btn-gold"
                    style={{ width: 'auto', minHeight: 40, padding: '8px 14px', fontSize: 12 }}
                    data-testid="live-start-trip-btn"
                    onClick={() => void onStartTrip(matchingBooking)}
                  >
                    {strings.startTripCta}
                  </button>
                )}
                {matchingBooking.status === 'ACTIVE' && (
                  <>
                    <button
                      type="button"
                      className="mt-btn-outline"
                      data-testid="live-progress-plus25-btn"
                      onClick={() => {
                        const nextPct = Math.min(95, matchingBooking.progressPercent + 25);
                        const nextEta = Math.max(2, Math.round((100 - nextPct) / 3));
                        void onUpdateTripProgress(matchingBooking, nextPct, nextEta);
                      }}
                    >
                      +25% PROGRESS
                    </button>
                    <button
                      type="button"
                      className="mt-btn-gold"
                      style={{ width: 'auto', minHeight: 40, padding: '8px 14px', fontSize: 12 }}
                      data-testid="live-complete-trip-btn"
                      onClick={() => void onCompleteTrip(matchingBooking, effectiveFareInr(matchingBooking))}
                    >
                      COMPLETE
                    </button>
                  </>
                )}
              </div>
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

      {/* Driver Morning Odometer & Live GPS Telemetry Console */}
      {activeDriverVehicle && activeDriverTelemetry && (
        <DriverMorningOdometerCard
          vehicle={activeDriverVehicle}
          telemetry={activeDriverTelemetry}
          isTamil={isTamil}
          isGpsStreaming={geo.watching}
          onStartShiftAndGps={(morningKm) => {
            onStartDriverShift?.(activeDriverVehicle, morningKm);
            if (!activeDriverVehicle.onDuty) {
              void onToggleVehicleDuty(activeDriverVehicle, true);
            }
            handleStartBrowserGps();
          }}
          onEndShiftAndGps={() => {
            onEndDriverShift?.(activeDriverVehicle.id);
            void handleStopBrowserGps();
          }}
        />
      )}

      {/* Driver Genuine Browser Geolocation & Duty Control Panel */}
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
            <div className="mt-hscroll" style={{ marginBottom: 10 }}>
              {vehicles.slice(0, 8).map((v) => (
                <button
                  key={v.id}
                  type="button"
                  className={`mt-chip ${v.id === activeDriverVehicle.id ? 'active' : ''}`}
                  style={{ flexShrink: 0 }}
                  onClick={() => onSelectDriverVehicle(v.id)}
                >
                  {v.regNumber}
                </button>
              ))}
            </div>

            <div className="mt-field">
              <label className="mt-label" htmlFor="driver-vehicle-select">Select Driver Vehicle</label>
              <select
                id="driver-vehicle-select"
                className="mt-select"
                value={activeDriverVehicle.id}
                onChange={(e) => onSelectDriverVehicle(e.target.value)}
              >
                {vehicles.map((v) => (
                  <option key={v.id} value={v.id}>
                    {v.regNumber} — {v.driverName} ({v.onDuty ? 'On Duty' : 'Off Duty'})
                  </option>
                ))}
              </select>
            </div>

            <div className="mt-row" style={{ marginBottom: 12 }}>
              <div>
                <div style={{ fontSize: 13, fontWeight: 700 }}>
                  {activeDriverVehicle.driverName} ({activeDriverVehicle.regNumber})
                </div>
                <div
                  style={{
                    fontSize: 11.5,
                    fontWeight: 700,
                    color: activeDriverVehicle.onDuty ? 'var(--mt-green)' : 'var(--mt-silver)'
                  }}
                >
                  {activeDriverVehicle.onDuty ? 'ON DUTY • Dispatchable' : 'OFF DUTY'}
                </div>
              </div>
              <label className="mt-switch">
                <input
                  type="checkbox"
                  data-testid="live-driver-duty-switch"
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

      {/* 24x7 Dindigul Support Desk & Recent Digital Invoices */}
      <div className="mt-card" data-testid="live-support-and-invoices">
        <div className="mt-section-label">
          {isTamil ? '24x7 திண்டுக்கல் ஆதரவு மையம் & ரசீதுகள்' : '24x7 DINDIGUL SUPPORT & DIGITAL INVOICES'}
        </div>
        <div className="mt-grid-3" style={{ marginBottom: 12 }}>
          <a
            href="tel:04512888777"
            className="mt-btn-outline mt-btn-green"
            style={{ fontSize: 11, padding: '8px 6px' }}
            data-testid="live-support-call-btn"
          >
            <PhoneCall size={13} />
            <span>0451-2 888 777</span>
          </a>
          <a href="tel:7094888777" className="mt-btn-outline" style={{ fontSize: 11, padding: '8px 6px' }}>
            <PhoneCall size={13} />
            <span>7094888777</span>
          </a>
          <a href="tel:7603883344" className="mt-btn-outline" style={{ fontSize: 11, padding: '8px 6px' }}>
            <PhoneCall size={13} />
            <span>7603883344</span>
          </a>
        </div>

        {recentTripsForInvoice.length > 0 && (
          <div style={{ display: 'grid', gap: 7 }}>
            {recentTripsForInvoice.map((b) => (
              <div
                key={b.id}
                className="mt-row"
                style={{
                  padding: '9px 11px',
                  borderRadius: 11,
                  background: 'rgba(3, 11, 38, 0.72)',
                  border: '1px solid rgba(0, 229, 255, 0.22)'
                }}
              >
                <div style={{ minWidth: 0 }}>
                  <div style={{ fontWeight: 800, fontSize: 12.5, color: 'var(--mt-gold)' }}>
                    {b.bookingRef} • {formatInr(effectiveFareInr(b))}
                  </div>
                  <div className="mt-muted" style={{ fontSize: 11 }}>
                    {b.pickupLocation} ➔ {b.dropLocation} ({BOOKING_STATUS_DISPLAY[b.status]})
                  </div>
                </div>
                <button
                  type="button"
                  className="mt-btn-outline"
                  style={{ minHeight: 34, padding: '5px 10px', fontSize: 11 }}
                  data-testid={`live-invoice-row-${b.bookingRef}`}
                  onClick={() => setInvoiceBooking(b)}
                >
                  <FileText size={12} />
                  <span>PDF</span>
                </button>
              </div>
            ))}
          </div>
        )}
      </div>

      {invoiceBooking && (
        <InvoiceModal
          booking={invoiceBooking}
          tariffs={tariffs}
          tollgateConfig={tollgateConfig}
          strings={strings}
          onClose={() => setInvoiceBooking(null)}
        />
      )}

      {whatsAppBooking && (
        <WhatsAppDispatchModal
          booking={whatsAppBooking}
          vehicles={vehicles}
          strings={strings}
          onClose={() => setWhatsAppBooking(null)}
        />
      )}
    </section>
  );
};
