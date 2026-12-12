import React, { useEffect, useState } from 'react';
import {
  Activity,
  Clock,
  Gauge,
  MapPin,
  Navigation,
  PauseCircle,
  Play,
  Radio,
  Square
} from 'lucide-react';
import { FleetVehicle } from '../types/maxtrack';
import {
  formatDurationCompact,
  formatRadarBadgeText,
  formatStoppageDescription,
  formatTimeHhMm,
  MOVING_SPEED_THRESHOLD_KMH,
  VehicleShiftTelemetry
} from '../utils/gpsTelemetryEngine';

interface DriverMorningOdometerCardProps {
  vehicle: FleetVehicle;
  telemetry: VehicleShiftTelemetry;
  isTamil: boolean;
  isGpsStreaming: boolean;
  onStartShiftAndGps: (morningOdometerKm: number) => void;
  onEndShiftAndGps: () => void;
}

export const DriverMorningOdometerCard: React.FC<DriverMorningOdometerCardProps> = ({
  vehicle,
  telemetry,
  isTamil,
  isGpsStreaming,
  onStartShiftAndGps,
  onEndShiftAndGps
}) => {
  const [odoInput, setOdoInput] = useState<string>(String(telemetry.morningOdometerKm));
  const [validationMsg, setValidationMsg] = useState<string | null>(null);

  useEffect(() => {
    setOdoInput(String(telemetry.morningOdometerKm));
    setValidationMsg(null);
  }, [vehicle.id, telemetry.morningOdometerKm]);

  const isMoving =
    telemetry.motionState === 'MOVING' && telemetry.currentSpeedKmh > MOVING_SPEED_THRESHOLD_KMH;
  const stoppageLogs = telemetry.logs.filter((l) => l.type === 'STOPPAGE').slice(-4).reverse();

  const handleStart = (e: React.FormEvent) => {
    e.preventDefault();
    const parsed = Math.round(Number(odoInput));
    if (!Number.isFinite(parsed) || parsed <= 0) {
      setValidationMsg(
        isTamil
          ? 'சரியான காலை ஓடோமீட்டர் எண்ணை உள்ளிடவும் (எ.கா. 45210)'
          : 'Enter a valid morning dashboard odometer reading (e.g., 45210 km).'
      );
      return;
    }
    setValidationMsg(null);
    onStartShiftAndGps(parsed);
  };

  return (
    <div
      className="mt-card mt-card-gold"
      data-testid="driver-morning-odometer-card"
      style={{
        border: telemetry.shiftActive
          ? '1.5px solid rgba(0, 230, 118, 0.72)'
          : '1.5px solid rgba(255, 193, 7, 0.65)'
      }}
    >
      <div className="mt-row" style={{ alignItems: 'flex-start', marginBottom: 10 }}>
        <div>
          <div className="mt-section-label" style={{ marginBottom: 2 }}>
            {isTamil
              ? 'காலை ஓடோமீட்டர் & GPS தொடக்கம்'
              : 'MORNING ODOMETER & START SHIFT GPS'}
          </div>
          <div style={{ fontWeight: 800, fontSize: 14.5, color: '#ffffff' }}>
            {vehicle.regNumber} • {vehicle.driverName}
          </div>
          <div className="mt-muted" style={{ fontSize: 11 }}>
            {isTamil
              ? 'ஜீரோ-ஹார்டுவேர் GPS ஓடோமீட்டர், வேகம், ஓடிய & நின்ற நேரம்'
              : 'Zero-Hardware GPS Odometer, Speed, Moving & Stoppage Telemetry'}
          </div>
        </div>
        <span
          className={`mt-badge ${isMoving ? 'mt-badge-green' : 'mt-badge-amber'}`}
          data-testid="driver-motion-state-badge"
          style={{
            background: isMoving ? 'rgba(0, 230, 118, 0.18)' : 'rgba(255, 193, 7, 0.18)',
            color: isMoving ? '#00E676' : '#FFC107',
            borderColor: isMoving ? 'rgba(0, 230, 118, 0.6)' : 'rgba(255, 193, 7, 0.6)'
          }}
        >
          <Radio size={11} />
          <span>{formatRadarBadgeText(telemetry, isTamil)}</span>
        </span>
      </div>

      {/* Morning Dashboard Odometer Input + Start Shift & Live GPS CTA */}
      <form onSubmit={handleStart} style={{ display: 'grid', gap: 8, marginBottom: 12 }}>
        <div className="mt-field" style={{ marginBottom: 0 }}>
          <label className="mt-label" htmlFor="driver-morning-odo-input">
            {isTamil
              ? 'காலை டாஷ்போர்டு ஓடோமீட்டர் அளவு (Opening KM)'
              : 'Morning Dashboard Odometer Reading (Opening KM)'}
          </label>
          <input
            id="driver-morning-odo-input"
            type="number"
            min={1}
            className="mt-input"
            placeholder="45210"
            data-testid="morning-odometer-input"
            value={odoInput}
            onChange={(e) => {
              setOdoInput(e.target.value);
              setValidationMsg(null);
            }}
          />
        </div>

        {validationMsg && (
          <div className="mt-banner mt-banner-red" style={{ marginBottom: 0 }}>
            <span>{validationMsg}</span>
          </div>
        )}

        <div className="mt-grid-2" style={{ gap: 8 }}>
          <button
            type="submit"
            className="mt-btn-gold"
            style={{ minHeight: 46, fontSize: 12.5, fontWeight: 900 }}
            data-testid="start-shift-gps-btn"
          >
            <Play size={15} />
            <span>
              {isTamil
                ? 'ஷிப்ட் & நேரடி GPS தொடங்கு'
                : 'START SHIFT & LIVE GPS'}
            </span>
          </button>

          <button
            type="button"
            className="mt-btn-outline mt-btn-danger"
            style={{ minHeight: 46, fontSize: 12, fontWeight: 800 }}
            data-testid="end-shift-gps-btn"
            disabled={!telemetry.shiftActive && !isGpsStreaming}
            onClick={onEndShiftAndGps}
          >
            <Square size={14} />
            <span>{isTamil ? 'ஷிப்ட் முடி (END)' : 'END SHIFT'}</span>
          </button>
        </div>
      </form>

      {/* Live Current Odometer Equation: Opening KM + GPS KM = Live Current KM */}
      <div
        data-testid="live-odometer-equation"
        style={{
          padding: '10px 12px',
          borderRadius: 12,
          background: 'rgba(3, 11, 38, 0.85)',
          border: '1px solid rgba(255, 193, 7, 0.42)',
          marginBottom: 10
        }}
      >
        <div
          style={{
            fontSize: 10.5,
            fontWeight: 800,
            color: '#00E5FF',
            letterSpacing: 0.4,
            marginBottom: 4
          }}
        >
          {isTamil
            ? 'நேரடி ஓடோமீட்டர் கணக்கீடு (OPENING + GPS KM = LIVE KM)'
            : 'LIVE ODOMETER ACCUMULATOR (OPENING KM + GPS KM = LIVE CURRENT KM)'}
        </div>
        <div className="mt-row" style={{ flexWrap: 'wrap', gap: 6, alignItems: 'baseline' }}>
          <span style={{ fontSize: 12.5, color: '#cbd5e1', fontWeight: 700 }}>
            {telemetry.morningOdometerKm.toLocaleString('en-IN')} km
          </span>
          <span style={{ color: '#00E676', fontWeight: 900, fontSize: 13 }}>
            + {telemetry.gpsDistanceKm.toFixed(1)} GPS km
          </span>
          <span style={{ color: '#94a3b8', fontWeight: 700 }}>=</span>
          <span
            data-testid="driver-live-odometer-value"
            style={{ color: '#FFC107', fontWeight: 900, fontSize: 16.5 }}
          >
            {telemetry.liveCurrentOdometerKm.toLocaleString('en-IN', {
              minimumFractionDigits: 1,
              maximumFractionDigits: 1
            })}{' '}
            km
          </span>
        </div>
      </div>

      {/* 4-Metric Motion & Stoppage State Machine Strip */}
      <div className="mt-grid-2" style={{ gap: 8, marginBottom: 10 }}>
        <div className="mt-kpi" data-testid="driver-live-speed-tile">
          <div className="mt-kpi-label" style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 4 }}>
            <Gauge size={11} color="#00E5FF" />
            <span>{isTamil ? 'நேரடி வேகம்' : 'LIVE SPEED'}</span>
          </div>
          <div
            className="mt-kpi-value"
            style={{ fontSize: 16, color: isMoving ? '#00E676' : '#FFC107' }}
          >
            {Math.round(telemetry.currentSpeedKmh)} km/h
          </div>
          <div className="mt-muted" style={{ fontSize: 10 }}>
            {isMoving
              ? isTamil
                ? '> 3 km/h • இயக்கம்'
                : '> 3 km/h • Moving'
              : isTamil
                ? '≤ 3 km/h • நிறுத்தம்'
                : '≤ 3 km/h • Idle/Parked'}
          </div>
        </div>

        <div className="mt-kpi" data-testid="driver-gps-km-tile">
          <div className="mt-kpi-label" style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 4 }}>
            <Navigation size={11} color="#FFC107" />
            <span>{isTamil ? 'இன்றைய GPS கி.மீ' : 'TODAY GPS KM'}</span>
          </div>
          <div className="mt-kpi-value mt-gold-text" style={{ fontSize: 16 }}>
            +{telemetry.gpsDistanceKm.toFixed(1)} km
          </div>
          <div className="mt-muted" style={{ fontSize: 10 }}>
            {isTamil ? telemetry.currentLocationNameTa : telemetry.currentLocationNameEn}
          </div>
        </div>

        <div className="mt-kpi" data-testid="driver-moving-time">
          <div className="mt-kpi-label" style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 4 }}>
            <Activity size={11} color="#00E676" />
            <span>{isTamil ? 'ஓடிய நேரம் (Moving)' : 'MOVING TIME'}</span>
          </div>
          <div className="mt-kpi-value" style={{ fontSize: 15.5, color: '#00E676' }}>
            {formatDurationCompact(telemetry.movingSeconds, isTamil)}
          </div>
        </div>

        <div className="mt-kpi" data-testid="driver-stoppage-time">
          <div className="mt-kpi-label" style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 4 }}>
            <PauseCircle size={11} color="#FFC107" />
            <span>{isTamil ? 'நின்ற நேரம் (Stoppage)' : 'IDLE / STOPPAGE'}</span>
          </div>
          <div className="mt-kpi-value" style={{ fontSize: 15.5, color: '#FFC107' }}>
            {formatDurationCompact(telemetry.stoppageSeconds, isTamil)}
          </div>
        </div>
      </div>

      {/* Live Stoppage Detection Log */}
      <div
        data-testid="driver-stoppage-log"
        style={{
          padding: '9px 11px',
          borderRadius: 11,
          background: 'rgba(3, 11, 38, 0.72)',
          border: '1px solid rgba(0, 229, 255, 0.24)'
        }}
      >
        <div
          style={{
            fontSize: 10.5,
            fontWeight: 800,
            color: '#FFC107',
            marginBottom: 6,
            display: 'flex',
            alignItems: 'center',
            gap: 5
          }}
        >
          <Clock size={12} />
          <span>
            {isTamil
              ? 'நிறுத்தப் பதிவேடு (தானியங்கி ≤ 3 km/h கண்டறிதல்)'
              : 'AUTOMATIC STOPPAGE LOG (SPEED ≤ 3 KM/H)'}
          </span>
        </div>

        {stoppageLogs.length === 0 ? (
          <div className="mt-muted" style={{ fontSize: 11.5 }}>
            {isTamil
              ? 'வாகனம் ≤ 3 km/h வேகத்தில் நின்றால் இடத்தின் பெயர் மற்றும் நேரத்துடன் தானாக பதிவாகும்.'
              : 'No stoppages logged yet. Any idle period ≤ 3 km/h is logged automatically with location & duration.'}
          </div>
        ) : (
          <div style={{ display: 'grid', gap: 5 }}>
            {stoppageLogs.map((entry) => (
              <div
                key={entry.id}
                className="mt-row"
                style={{
                  fontSize: 11.5,
                  padding: '6px 8px',
                  borderRadius: 8,
                  background: 'rgba(255, 193, 7, 0.08)',
                  border: '1px solid rgba(255, 193, 7, 0.28)'
                }}
              >
                <span style={{ display: 'flex', alignItems: 'center', gap: 5, color: '#fff', fontWeight: 600 }}>
                  <MapPin size={12} color="#FFC107" />
                  <span>{formatStoppageDescription(entry, isTamil)}</span>
                </span>
                <span style={{ color: '#00E5FF', fontSize: 10.5, fontWeight: 700, flexShrink: 0 }}>
                  {formatTimeHhMm(entry.startTimestampMillis)}–{formatTimeHhMm(entry.endTimestampMillis)}
                </span>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

/* ============================================================================
 * 20-CAB LIVE TELEMETRY RADAR (TILE 2 FLEET RADAR + MANAGER VIEW)
 * ========================================================================== */
interface Fleet20CabTelemetryRadarProps {
  vehicles: FleetVehicle[];
  telemetryMap: Record<string, VehicleShiftTelemetry>;
  selectedVehicleId?: string;
  isTamil: boolean;
  onSelectVehicle: (vehicleId: string) => void;
}

export const Fleet20CabTelemetryRadar: React.FC<Fleet20CabTelemetryRadarProps> = ({
  vehicles,
  telemetryMap,
  selectedVehicleId,
  isTamil,
  onSelectVehicle
}) => {
  const movingCount = vehicles.filter((v) => {
    const t = telemetryMap[v.id];
    return t && t.motionState === 'MOVING' && t.currentSpeedKmh > MOVING_SPEED_THRESHOLD_KMH;
  }).length;
  const idleCount = vehicles.length - movingCount;

  return (
    <div className="mt-card mt-card-gold" data-testid="fleet-radar-20-cabs">
      <div className="mt-row" style={{ alignItems: 'flex-start', marginBottom: 10 }}>
        <div>
          <div className="mt-section-label" style={{ marginBottom: 2 }}>
            {isTamil
              ? '20 கார்கள் நேரடி GPS ரேடார் & டெலிமெட்ரி'
              : 'ALL 20 CABS LIVE TELEMETRY RADAR'}
          </div>
          <div className="mt-muted" style={{ fontSize: 11.5 }}>
            {isTamil
              ? 'பச்சை = ஓடுகிறது (>3 km/h) • தங்க மஞ்சள் = நிறுத்தம் / ஐடில் + இன்றைய GPS கி.மீ'
              : 'Emerald = MOVING (>3 km/h) • Amber Gold = IDLE / PARKED + Today GPS KM'}
          </div>
        </div>
        <div style={{ display: 'flex', gap: 5, flexWrap: 'wrap', justifyContent: 'flex-end' }}>
          <span
            className="mt-badge mt-badge-green"
            style={{ background: 'rgba(0,230,118,0.16)', color: '#00E676' }}
          >
            {movingCount} {isTamil ? 'ஓடுகிறது' : 'MOVING'}
          </span>
          <span
            className="mt-badge mt-badge-amber"
            style={{ background: 'rgba(255,193,7,0.16)', color: '#FFC107' }}
          >
            {idleCount} {isTamil ? 'நிறுத்தம்' : 'IDLE'}
          </span>
        </div>
      </div>

      <div
        style={{
          display: 'grid',
          gap: 7,
          maxHeight: 360,
          overflowY: 'auto',
          paddingRight: 2
        }}
      >
        {vehicles.map((v) => {
          const tel = telemetryMap[v.id];
          const isMoving =
            tel != null &&
            tel.motionState === 'MOVING' &&
            tel.currentSpeedKmh > MOVING_SPEED_THRESHOLD_KMH;
          const isSelected = selectedVehicleId === v.id;
          const badgeText = tel
            ? formatRadarBadgeText(tel, isTamil)
            : isTamil
              ? 'நிறுத்தம் (0நிமி)'
              : 'IDLE / PARKED';
          const gpsKm = tel ? tel.gpsDistanceKm : 0;
          const liveOdo = tel ? tel.liveCurrentOdometerKm : 0;

          return (
            <button
              key={v.id}
              type="button"
              data-testid={`radar-cab-row-${v.id}`}
              onClick={() => onSelectVehicle(v.id)}
              style={{
                width: '100%',
                textAlign: 'left',
                padding: '9px 11px',
                borderRadius: 12,
                background: isSelected ? 'rgba(255, 193, 7, 0.14)' : 'rgba(3, 11, 38, 0.76)',
                border: isSelected
                  ? '1.2px solid #FFC107'
                  : isMoving
                    ? '1px solid rgba(0, 230, 118, 0.42)'
                    : '1px solid rgba(255, 193, 7, 0.28)',
                color: '#ffffff',
                cursor: 'pointer',
                display: 'grid',
                gap: 5
              }}
            >
              <div className="mt-row" style={{ gap: 8 }}>
                <div style={{ minWidth: 0 }}>
                  <div style={{ fontWeight: 800, fontSize: 13, color: '#FFC107' }}>
                    {v.regNumber}{' '}
                    <span style={{ color: '#cbd5e1', fontWeight: 600, fontSize: 11.5 }}>
                      • {v.driverName}
                    </span>
                  </div>
                  <div className="mt-muted" style={{ fontSize: 10.5 }}>
                    {v.modelName} • Odo:{' '}
                    {liveOdo.toLocaleString('en-IN', { maximumFractionDigits: 1 })} km
                  </div>
                </div>
                <span
                  data-testid={`radar-gps-km-${v.id}`}
                  style={{
                    fontSize: 12,
                    fontWeight: 900,
                    color: '#00E5FF',
                    whiteSpace: 'nowrap'
                  }}
                >
                  {isTamil ? `GPS: ${gpsKm.toFixed(1)} கி.மீ` : `Today GPS: ${gpsKm.toFixed(1)} km`}
                </span>
              </div>

              <div className="mt-row" style={{ gap: 6 }}>
                <span
                  data-testid={`radar-badge-${v.id}`}
                  style={{
                    display: 'inline-flex',
                    alignItems: 'center',
                    gap: 5,
                    padding: '3px 9px',
                    borderRadius: 999,
                    fontSize: 10.5,
                    fontWeight: 900,
                    background: isMoving ? 'rgba(0, 230, 118, 0.18)' : 'rgba(255, 193, 7, 0.16)',
                    color: isMoving ? '#00E676' : '#FFC107',
                    border: `1px solid ${isMoving ? 'rgba(0, 230, 118, 0.55)' : 'rgba(255, 193, 7, 0.5)'}`
                  }}
                >
                  <span
                    style={{
                      width: 6,
                      height: 6,
                      borderRadius: '50%',
                      background: isMoving ? '#00E676' : '#FFC107',
                      display: 'inline-block'
                    }}
                  />
                  <span>{badgeText}</span>
                </span>
                {tel && (
                  <span className="mt-muted" style={{ fontSize: 10 }}>
                    {isTamil
                      ? `ஓடியது ${formatDurationCompact(tel.movingSeconds, true)} • நின்றது ${formatDurationCompact(tel.stoppageSeconds, true)}`
                      : `Run ${formatDurationCompact(tel.movingSeconds)} • Idle ${formatDurationCompact(tel.stoppageSeconds)}`}
                  </span>
                )}
              </div>
            </button>
          );
        })}
      </div>
    </div>
  );
};
