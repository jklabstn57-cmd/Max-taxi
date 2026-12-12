import React, { useEffect, useState } from 'react';
import {
  AlertTriangle,
  CheckCircle2,
  Clock,
  Flag,
  MapPin,
  Navigation,
  RotateCcw
} from 'lucide-react';
import { FleetVehicle } from '../types/maxtrack';
import {
  DISCREPANCY_TOLERANCE_KM,
  formatDurationCompact,
  formatRadarBadgeText,
  formatStoppageDescription,
  formatTimeHhMm,
  MOVING_SPEED_THRESHOLD_KMH,
  VehicleShiftTelemetry
} from '../utils/gpsTelemetryEngine';

interface TaxiOdometerAuditSectionProps {
  vehicle: FleetVehicle;
  telemetry: VehicleShiftTelemetry;
  isTamil: boolean;
  onUpdateManualClosingOdometer: (vehicleId: string, manualClosingOdometerKm: number) => void;
  onVerifyShiftAudit: (vehicleId: string) => void;
  onFlagShiftDiscrepancy: (vehicleId: string, note?: string) => void;
  onResetDailyShift: (vehicle: FleetVehicle) => void;
}

export const TaxiOdometerAuditSection: React.FC<TaxiOdometerAuditSectionProps> = ({
  vehicle,
  telemetry,
  isTamil,
  onUpdateManualClosingOdometer,
  onVerifyShiftAudit,
  onFlagShiftDiscrepancy,
  onResetDailyShift
}) => {
  const [closingInput, setClosingInput] = useState<string>(
    telemetry.manualClosingOdometerKm != null
      ? String(telemetry.manualClosingOdometerKm)
      : String(Math.round(telemetry.liveCurrentOdometerKm))
  );
  const [expandedLogs, setExpandedLogs] = useState(false);

  useEffect(() => {
    setClosingInput(
      telemetry.manualClosingOdometerKm != null
        ? String(telemetry.manualClosingOdometerKm)
        : String(Math.round(telemetry.liveCurrentOdometerKm))
    );
  }, [telemetry.manualClosingOdometerKm, telemetry.liveCurrentOdometerKm]);

  const isMoving =
    telemetry.motionState === 'MOVING' &&
    telemetry.currentSpeedKmh > MOVING_SPEED_THRESHOLD_KMH;
  const auditBadgeClass =
    telemetry.auditStatus === 'VERIFIED'
      ? 'mt-badge-green'
      : telemetry.auditStatus === 'DISCREPANCY_FLAGGED'
        ? 'mt-badge-red'
        : 'mt-badge-cyan';
  const auditLabel =
    telemetry.auditStatus === 'VERIFIED'
      ? isTamil
        ? 'சரிபார்க்கப்பட்டது (VERIFIED)'
        : 'VERIFIED'
      : telemetry.auditStatus === 'DISCREPANCY_FLAGGED'
        ? isTamil
          ? 'முரண்பாடு கொடியிடப்பட்டது (FLAGGED)'
          : 'DISCREPANCY FLAGGED'
        : isTamil
          ? 'தணிக்கை நிலுவை (PENDING)'
          : 'PENDING AUDIT';

  const visibleLogs = expandedLogs ? telemetry.logs.slice().reverse() : telemetry.logs.slice(-3).reverse();

  return (
    <div
      data-testid={`taxi-audit-section-${vehicle.id}`}
      style={{
        marginTop: 8,
        marginBottom: 8,
        padding: 10,
        borderRadius: 12,
        background: 'rgba(3, 11, 38, 0.82)',
        border:
          telemetry.auditStatus === 'DISCREPANCY_FLAGGED'
            ? '1.2px solid rgba(255, 82, 82, 0.72)'
            : telemetry.auditStatus === 'VERIFIED'
              ? '1.2px solid rgba(0, 230, 118, 0.6)'
              : '1px solid rgba(255, 193, 7, 0.34)',
        display: 'grid',
        gap: 8
      }}
    >
      <div className="mt-row" style={{ gap: 6, flexWrap: 'wrap' }}>
        <span
          style={{
            fontSize: 10.5,
            fontWeight: 900,
            color: '#FFC107',
            letterSpacing: 0.4
          }}
        >
          {isTamil
            ? 'GPS ஓடோமீட்டர் தணிக்கை & நிறுத்தப் பதிவேடு'
            : 'GPS ODOMETER AUDIT & STOPPAGE LOG'}
        </span>
        <div style={{ display: 'flex', gap: 5, alignItems: 'center', flexWrap: 'wrap' }}>
          <span
            style={{
              fontSize: 10,
              fontWeight: 800,
              padding: '2px 7px',
              borderRadius: 999,
              background: isMoving ? 'rgba(0,230,118,0.16)' : 'rgba(255,193,7,0.15)',
              color: isMoving ? '#00E676' : '#FFC107'
            }}
          >
            {formatRadarBadgeText(telemetry, isTamil)}
          </span>
          <span
            className={`mt-badge ${auditBadgeClass}`}
            data-testid={`audit-status-badge-${vehicle.id}`}
            style={{ fontSize: 10 }}
          >
            {auditLabel}
          </span>
        </div>
      </div>

      {/* 3-Column Odometer Audit Row */}
      <div className="mt-grid-3" style={{ gap: 6 }} data-testid={`taxi-audit-metrics-${vehicle.id}`}>
        <div className="mt-kpi" style={{ padding: '7px 8px' }}>
          <div className="mt-kpi-label" style={{ marginTop: 0, fontSize: 9 }}>
            {isTamil ? 'காலை ஓடோமீட்டர்' : 'MORNING ODO'}
          </div>
          <div
            className="mt-kpi-value"
            style={{ fontSize: 12.5, color: '#ffffff' }}
            data-testid={`audit-morning-odo-${vehicle.id}`}
          >
            {telemetry.morningOdometerKm.toLocaleString('en-IN')} km
          </div>
        </div>

        <div className="mt-kpi" style={{ padding: '7px 8px' }}>
          <div className="mt-kpi-label" style={{ marginTop: 0, fontSize: 9 }}>
            {isTamil ? '+GPS தூரம்' : '+GPS TODAY'}
          </div>
          <div
            className="mt-kpi-value mt-cyan-text"
            style={{ fontSize: 12.5 }}
            data-testid={`audit-gps-km-${vehicle.id}`}
          >
            +{telemetry.gpsDistanceKm.toFixed(1)} km
          </div>
        </div>

        <div className="mt-kpi" style={{ padding: '7px 8px' }}>
          <div className="mt-kpi-label" style={{ marginTop: 0, fontSize: 9 }}>
            {isTamil ? 'கணிக்கப்பட்ட இறுதி' : 'EST. CLOSING'}
          </div>
          <div
            className="mt-kpi-value mt-gold-text"
            style={{ fontSize: 12.5 }}
            data-testid={`audit-closing-odo-${vehicle.id}`}
          >
            {telemetry.liveCurrentOdometerKm.toLocaleString('en-IN', {
              minimumFractionDigits: 1,
              maximumFractionDigits: 1
            })}{' '}
            km
          </div>
        </div>
      </div>

      {/* 2-Column Moving & Stoppage Time Row */}
      <div className="mt-grid-2" style={{ gap: 6 }}>
        <div className="mt-kpi" style={{ padding: '6px 8px' }}>
          <div className="mt-kpi-label" style={{ marginTop: 0, fontSize: 9 }}>
            {isTamil ? 'மொத்த ஓடிய நேரம்' : 'TOTAL MOVING TIME'}
          </div>
          <div
            className="mt-kpi-value"
            style={{ fontSize: 12.5, color: '#00E676' }}
            data-testid={`audit-moving-time-${vehicle.id}`}
          >
            {formatDurationCompact(telemetry.movingSeconds, isTamil)}
          </div>
        </div>

        <div className="mt-kpi" style={{ padding: '6px 8px' }}>
          <div className="mt-kpi-label" style={{ marginTop: 0, fontSize: 9 }}>
            {isTamil ? 'மொத்த நின்ற நேரம்' : 'TOTAL STOPPAGE TIME'}
          </div>
          <div
            className="mt-kpi-value"
            style={{ fontSize: 12.5, color: '#FFC107' }}
            data-testid={`audit-stoppage-time-${vehicle.id}`}
          >
            {formatDurationCompact(telemetry.stoppageSeconds, isTamil)}
          </div>
        </div>
      </div>

      {/* Manual Closing Odometer Discrepancy Checker */}
      <div
        style={{
          display: 'grid',
          gridTemplateColumns: '1fr auto',
          gap: 6,
          alignItems: 'end'
        }}
      >
        <div className="mt-field" style={{ marginBottom: 0 }}>
          <label className="mt-label" style={{ fontSize: 10 }} htmlFor={`closing-odo-${vehicle.id}`}>
            {isTamil
              ? 'கையால் உள்ளிட்ட இறுதி ஓடோமீட்டர் (தவறு சோதனை)'
              : 'Manual Closing Odometer (Check Discrepancy vs GPS)'}
          </label>
          <input
            id={`closing-odo-${vehicle.id}`}
            type="number"
            className="mt-input"
            style={{ minHeight: 36, fontSize: 12 }}
            data-testid={`audit-closing-odo-input-${vehicle.id}`}
            value={closingInput}
            onChange={(e) => setClosingInput(e.target.value)}
          />
        </div>
        <button
          type="button"
          className="mt-btn-outline"
          style={{ minHeight: 36, padding: '6px 10px', fontSize: 11 }}
          data-testid={`audit-check-discrepancy-btn-${vehicle.id}`}
          onClick={() => {
            const parsed = Number(closingInput);
            if (Number.isFinite(parsed) && parsed > 0) {
              onUpdateManualClosingOdometer(vehicle.id, parsed);
            }
          }}
        >
          {isTamil ? 'ஒப்பிடு' : 'CHECK'}
        </button>
      </div>

      {(telemetry.auditStatus === 'DISCREPANCY_FLAGGED' ||
        Math.abs(telemetry.discrepancyKm) > DISCREPANCY_TOLERANCE_KM ||
        telemetry.discrepancyNote) && (
        <div
          data-testid={`audit-discrepancy-banner-${vehicle.id}`}
          className={`mt-banner ${
            telemetry.auditStatus === 'DISCREPANCY_FLAGGED'
              ? 'mt-banner-red'
              : telemetry.auditStatus === 'VERIFIED'
                ? 'mt-banner-cyan'
                : 'mt-banner-amber'
          }`}
          style={{ marginBottom: 0, padding: '6px 9px', fontSize: 11 }}
        >
          <span className="mt-row-start" style={{ gap: 6 }}>
            {telemetry.auditStatus === 'DISCREPANCY_FLAGGED' ? (
              <AlertTriangle size={14} color="#FF5252" />
            ) : (
              <CheckCircle2 size={14} color="#00E676" />
            )}
            <span>
              {telemetry.discrepancyNote ||
                (isTamil
                  ? `ஓடோமீட்டர் வேறுபாடு: ${telemetry.discrepancyKm > 0 ? '+' : ''}${telemetry.discrepancyKm} கி.மீ`
                  : `Manual vs GPS variance: ${telemetry.discrepancyKm > 0 ? '+' : ''}${telemetry.discrepancyKm} km`)}
            </span>
          </span>
        </div>
      )}

      {/* Chronological Stoppage & Movement Log */}
      <div
        data-testid={`taxi-stoppage-log-${vehicle.id}`}
        style={{
          padding: '7px 9px',
          borderRadius: 10,
          background: 'rgba(6, 17, 56, 0.72)',
          border: '1px solid rgba(0, 229, 255, 0.2)',
          display: 'grid',
          gap: 5
        }}
      >
        <div className="mt-row">
          <span
            style={{
              fontSize: 10,
              fontWeight: 800,
              color: '#00E5FF',
              display: 'inline-flex',
              alignItems: 'center',
              gap: 4
            }}
          >
            <Clock size={11} />
            <span>
              {isTamil
                ? `நிறுத்தம் & இயக்கப் பதிவேடு (${telemetry.logs.length})`
                : `STOPPAGE & MOVEMENT LOG (${telemetry.logs.length})`}
            </span>
          </span>
          {telemetry.logs.length > 3 && (
            <button
              type="button"
              onClick={() => setExpandedLogs((p) => !p)}
              style={{
                background: 'none',
                border: 'none',
                color: '#FFC107',
                fontSize: 10,
                fontWeight: 800,
                cursor: 'pointer'
              }}
            >
              {expandedLogs
                ? isTamil
                  ? 'சுருக்கு'
                  : 'Show Less'
                : isTamil
                  ? 'அனைத்தும்'
                  : 'View All'}
            </button>
          )}
        </div>

        {visibleLogs.length === 0 ? (
          <div className="mt-muted" style={{ fontSize: 11 }}>
            {isTamil
              ? 'இன்று எந்த ஷிப்ட் / நிறுத்தப் பதிவும் இல்லை.'
              : 'No shift or stoppage entries recorded today.'}
          </div>
        ) : (
          visibleLogs.map((entry) => {
            const isStop = entry.type === 'STOPPAGE';
            const isMove = entry.type === 'MOVEMENT';
            return (
              <div
                key={entry.id}
                className="mt-row"
                style={{
                  fontSize: 11,
                  padding: '5px 7px',
                  borderRadius: 8,
                  background: isStop
                    ? 'rgba(255, 193, 7, 0.09)'
                    : isMove
                      ? 'rgba(0, 230, 118, 0.08)'
                      : 'rgba(0, 229, 255, 0.08)',
                  gap: 6
                }}
              >
                <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5, color: '#fff' }}>
                  {isStop ? (
                    <MapPin size={11} color="#FFC107" />
                  ) : (
                    <Navigation size={11} color="#00E676" />
                  )}
                  <span>
                    {isStop
                      ? formatStoppageDescription(entry, isTamil)
                      : isMove
                        ? isTamil
                          ? `${entry.locationNameTa} — ${entry.distanceKm.toFixed(1)} கி.மீ (${entry.avgSpeedKmh} km/h)`
                          : `Moved ${entry.distanceKm.toFixed(1)} km near ${entry.locationNameEn} (${entry.avgSpeedKmh} km/h)`
                        : entry.type === 'SHIFT_START'
                          ? isTamil
                            ? `ஷிப்ட் தொடக்கம் @ ${entry.locationNameTa}`
                            : `Shift Started @ ${entry.locationNameEn}`
                          : isTamil
                            ? `ஷிப்ட் முடிவு @ ${entry.locationNameTa}`
                            : `Shift Ended @ ${entry.locationNameEn}`}
                  </span>
                </span>
                <span style={{ color: '#00E5FF', fontSize: 10, fontWeight: 700, flexShrink: 0 }}>
                  {formatTimeHhMm(entry.startTimestampMillis)}
                  {entry.endTimestampMillis > entry.startTimestampMillis
                    ? `–${formatTimeHhMm(entry.endTimestampMillis)}`
                    : ''}
                </span>
              </div>
            );
          })
        )}
      </div>

      {/* Owner/Admin Remote Audit Actions: Verify / Flag Discrepancy / Reset Daily Shift */}
      <div className="mt-grid-3" style={{ gap: 6 }}>
        <button
          type="button"
          className="mt-btn-outline mt-btn-green"
          style={{ minHeight: 36, fontSize: 10.5, padding: '5px 6px' }}
          data-testid={`audit-verify-btn-${vehicle.id}`}
          onClick={() => onVerifyShiftAudit(vehicle.id)}
        >
          <CheckCircle2 size={12} />
          <span>{isTamil ? 'சரிபார்' : 'VERIFY'}</span>
        </button>

        <button
          type="button"
          className="mt-btn-outline mt-btn-danger"
          style={{ minHeight: 36, fontSize: 10.5, padding: '5px 6px' }}
          data-testid={`audit-flag-btn-${vehicle.id}`}
          onClick={() => onFlagShiftDiscrepancy(vehicle.id)}
        >
          <Flag size={12} />
          <span>{isTamil ? 'தவறு கொடி' : 'FLAG'}</span>
        </button>

        <button
          type="button"
          className="mt-btn-outline"
          style={{ minHeight: 36, fontSize: 10.5, padding: '5px 6px' }}
          data-testid={`audit-reset-btn-${vehicle.id}`}
          onClick={() => onResetDailyShift(vehicle)}
        >
          <RotateCcw size={12} />
          <span>{isTamil ? 'மீட்டமை' : 'RESET'}</span>
        </button>
      </div>
    </div>
  );
};
