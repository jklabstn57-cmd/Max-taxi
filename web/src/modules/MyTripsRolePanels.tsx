import React, { useEffect, useMemo, useState } from 'react';
import {
  Building2,
  CarTaxiFront,
  CheckCircle2,
  FileText,
  Gauge,
  MessageCircle,
  Play,
  Square,
  Wallet
} from 'lucide-react';
import { AppStrings } from '../i18n/strings';
import {
  Booking,
  effectiveFareInr,
  FleetVehicle,
  formatInr,
  TariffPlan,
  VEHICLE_AVAILABILITY_DISPLAY
} from '../types/maxtrack';
import {
  computeDriverDutyMetrics,
  computeManagementFleetKpis,
  DriverOdometerMeta,
  PaymentMode
} from '../utils/myTripsAnalytics';
import {
  BookingPaymentVerificationRecord,
  getActiveOwnerPaymentConfig,
  loadBookingPaymentVerifications,
  OwnerPaymentMasterConfig,
  parseAdvancePaymentInfo
} from '../utils/ownerPaymentMaster';

interface DriverTripsPanelProps {
  strings: AppStrings;
  vehicles: FleetVehicle[];
  bookings: Booking[];
  tariffs: TariffPlan[];
  paymentConfig?: OwnerPaymentMasterConfig;
  paymentVerifications?: Record<string, BookingPaymentVerificationRecord>;
  selectedDriverVehicleId: string;
  onSelectDriverVehicle: (vehicleId: string) => void;
  odometerMap: Record<string, DriverOdometerMeta>;
  onUpdateOdometer: (bookingId: string, meta: DriverOdometerMeta) => void;
  onStartTrip?: (booking: Booking) => Promise<void>;
  onCompleteTrip?: (booking: Booking, finalFareInr: number) => Promise<void>;
  onVerifyBookingAdvance?: (bookingRef: string, advanceAmountInr: number, utrRef?: string) => void;
  onOpenInvoice: (booking: Booking) => void;
}

export const DriverTripsPanel: React.FC<DriverTripsPanelProps> = ({
  strings,
  vehicles,
  bookings,
  tariffs,
  paymentConfig,
  paymentVerifications,
  selectedDriverVehicleId,
  onSelectDriverVehicle,
  odometerMap,
  onUpdateOdometer,
  onStartTrip,
  onCompleteTrip,
  onVerifyBookingAdvance,
  onOpenInvoice
}) => {
  const isTa = strings.language === 'ta';
  const resolvedPaymentConfig = paymentConfig ?? getActiveOwnerPaymentConfig();
  const resolvedVerifications = paymentVerifications ?? loadBookingPaymentVerifications();

  // Auto-select a driver with an active/assigned trip if current selection is missing
  const activeDriverVehicle = useMemo(() => {
    const chosen = vehicles.find((v) => v.id === selectedDriverVehicleId);
    if (chosen) return chosen;
    const withTrip = vehicles.find((v) =>
      bookings.some(
        (b) =>
          (b.status === 'ACTIVE' || b.status === 'ASSIGNED') &&
          (b.assignedVehicleId === v.id || b.assignedVehicleReg === v.regNumber)
      )
    );
    return withTrip ?? vehicles[0];
  }, [vehicles, bookings, selectedDriverVehicleId]);

  const metrics = useMemo(
    () =>
      computeDriverDutyMetrics({
        vehicle: activeDriverVehicle,
        bookings,
        tariffs,
        odometerMap
      }),
    [activeDriverVehicle, bookings, tariffs, odometerMap]
  );

  const activeTrip = metrics.activeOrAssignedTrip;
  const [openingKmInput, setOpeningKmInput] = useState('42150');
  const [closingKmInput, setClosingKmInput] = useState('');
  const [paymentMode, setPaymentMode] = useState<PaymentMode>('UPI');
  const [dutyBusy, setDutyBusy] = useState(false);
  const [dutyError, setDutyError] = useState<string | null>(null);

  useEffect(() => {
    if (!activeTrip) return;
    const saved = odometerMap[activeTrip.id];
    const baseOpen = saved?.openingKm ?? 42150;
    setOpeningKmInput(String(baseOpen));
    setClosingKmInput(
      saved?.closingKm
        ? String(saved.closingKm)
        : String(Math.round(baseOpen + Math.max(8, activeTrip.estimatedDistanceKm)))
    );
    setPaymentMode(saved?.paymentMode ?? 'UPI');
    setDutyError(null);
  }, [activeTrip?.id, odometerMap]);

  const parsedOpen = Number(openingKmInput);
  const parsedClose = Number(closingKmInput);
  const computedRunKm =
    Number.isFinite(parsedOpen) && Number.isFinite(parsedClose) && parsedClose > parsedOpen
      ? Math.round(parsedClose - parsedOpen)
      : activeTrip
        ? Math.round(activeTrip.estimatedDistanceKm)
        : 0;

  const computedCollectFare = useMemo(() => {
    if (!activeTrip) return 0;
    const baseEst = effectiveFareInr(activeTrip);
    if (!Number.isFinite(parsedOpen) || !Number.isFinite(parsedClose) || parsedClose <= parsedOpen) {
      return baseEst;
    }
    const extraKm = Math.max(0, computedRunKm - Math.round(activeTrip.estimatedDistanceKm));
    const tariff = tariffs.find((t) => t.category === activeTrip.vehicleCategory);
    const rate = activeTrip.tripType === 'LOCAL' ? tariff?.perKmRateInr ?? 16 : tariff?.outstationPerKmInr ?? 14;
    return Math.round(baseEst + extraKm * rate);
  }, [activeTrip, parsedOpen, parsedClose, computedRunKm, tariffs]);

  const handleStartDutyTrip = async () => {
    if (!activeTrip || !onStartTrip) return;
    if (!Number.isFinite(parsedOpen) || parsedOpen <= 0) {
      setDutyError(isTa ? 'சரியான தொடக்க கி.மீ எண்ணை உள்ளிடவும்.' : 'Enter a valid Opening KM odometer reading.');
      return;
    }
    setDutyBusy(true);
    setDutyError(null);
    try {
      onUpdateOdometer(activeTrip.id, {
        openingKm: Math.round(parsedOpen),
        paymentMode
      });
      await onStartTrip(activeTrip);
    } catch (err) {
      setDutyError(err instanceof Error ? err.message : 'Unable to start trip.');
    } finally {
      setDutyBusy(false);
    }
  };

  const handleEndDutyTrip = async () => {
    if (!activeTrip || !onCompleteTrip) return;
    if (!Number.isFinite(parsedOpen) || !Number.isFinite(parsedClose) || parsedClose <= parsedOpen) {
      setDutyError(
        isTa
          ? 'முடிவு கி.மீ (Closing KM) தொடக்க கி.மீ-ஐ விட அதிகமாக இருக்க வேண்டும்.'
          : 'Closing KM must be greater than Opening KM.'
      );
      return;
    }
    setDutyBusy(true);
    setDutyError(null);
    try {
      onUpdateOdometer(activeTrip.id, {
        openingKm: Math.round(parsedOpen),
        closingKm: Math.round(parsedClose),
        paymentMode
      });
      await onCompleteTrip(activeTrip, computedCollectFare);
    } catch (err) {
      setDutyError(err instanceof Error ? err.message : 'Unable to complete trip.');
    } finally {
      setDutyBusy(false);
    }
  };

  return (
    <div data-testid="driver-trips-view">
      {/* Driver Vehicle Selector Strip */}
      <div className="mt-card" style={{ padding: '10px 12px', marginBottom: 10 }}>
        <div className="mt-row" style={{ gap: 8 }}>
          <div style={{ minWidth: 0 }}>
            <div className="mt-section-label" style={{ marginBottom: 2 }}>
              {isTa ? 'ஓட்டுநர் பணி சுயவிவரம்' : 'DRIVER DAILY DUTY LOG'}
            </div>
            <div style={{ fontSize: 13.5, fontWeight: 800, color: '#ffffff' }}>
              {activeDriverVehicle
                ? `${activeDriverVehicle.driverName} • ${activeDriverVehicle.regNumber}`
                : 'Select Driver Vehicle'}
            </div>
          </div>
          {vehicles.length > 0 && (
            <select
              aria-label="Select Driver Cab"
              className="mt-wizard-input-sm"
              style={{ width: 'auto', maxWidth: 185, fontSize: 11.5 }}
              value={activeDriverVehicle?.id ?? ''}
              onChange={(e) => onSelectDriverVehicle(e.target.value)}
              data-testid="driver-vehicle-selector"
            >
              {vehicles.map((v) => (
                <option key={v.id} value={v.id}>
                  {v.regNumber} ({v.driverName})
                </option>
              ))}
            </select>
          )}
        </div>
      </div>

      {/* Top 4-Metric Duty Strip */}
      <div className="mt-kpi-strip-4" data-testid="driver-duty-metrics">
        <div className="mt-kpi-tile gold">
          <span className="mt-kpi-label">{isTa ? 'இன்றைய பயணங்கள்' : "Today's Rides"}</span>
          <span className="mt-kpi-val gold" data-testid="driver-kpi-rides">
            {metrics.todayRidesCount}
          </span>
        </div>
        <div className="mt-kpi-tile">
          <span className="mt-kpi-label">{isTa ? 'இன்று ஓடிய கி.மீ' : 'Total KM Today'}</span>
          <span className="mt-kpi-val cyan" data-testid="driver-kpi-km">
            {metrics.totalKmToday} km
          </span>
        </div>
        <div className="mt-kpi-tile gold">
          <span className="mt-kpi-label">{isTa ? 'வசூல் (Cash/UPI)' : 'Cash/UPI Collected'}</span>
          <span className="mt-kpi-val gold" data-testid="driver-kpi-collected">
            {formatInr(metrics.totalCollectedInr)}
          </span>
        </div>
        <div className="mt-kpi-tile">
          <span className="mt-kpi-label">{isTa ? 'ஓட்டுநர் பட்டா' : 'Driver Batta'}</span>
          <span className="mt-kpi-val green" data-testid="driver-kpi-batta">
            {formatInr(metrics.driverBattaInr)}
          </span>
        </div>
      </div>

      {/* Active Duty Card with Opening/Closing KM & Start/End Trip */}
      <div className="mt-card mt-card-gold" data-testid="driver-active-duty-card">
        <div className="mt-row" style={{ marginBottom: 8 }}>
          <span className="mt-row-start" style={{ gap: 6 }}>
            <Gauge size={16} color="#ffc107" />
            <strong style={{ fontSize: 13, color: '#ffc107', letterSpacing: 0.4 }}>
              {isTa ? 'தற்போதைய பணி அட்டை' : 'ACTIVE DUTY CARD'}
            </strong>
          </span>
          {activeTrip ? (
            <span className={`mt-badge ${activeTrip.status === 'ACTIVE' ? 'mt-badge-red' : 'mt-badge-cyan'}`}>
              {activeTrip.status === 'ACTIVE' ? 'ON TRIP' : 'ASSIGNED'}
            </span>
          ) : (
            <span className="mt-badge mt-badge-green">READY FOR DISPATCH</span>
          )}
        </div>

        {activeTrip ? (() => {
          const activePay = parseAdvancePaymentInfo(
            activeTrip,
            resolvedPaymentConfig,
            resolvedVerifications
          );
          const activeBalance =
            activePay.status === 'PAID'
              ? activePay.balanceAfterRideInr
              : effectiveFareInr(activeTrip);
          return (
          <div style={{ display: 'grid', gap: 10 }}>
            <div>
              <div style={{ fontWeight: 800, fontSize: 14, color: '#ffffff' }}>
                {activeTrip.pickupLocation} ➔ {activeTrip.dropLocation}
              </div>
              <div className="mt-muted" style={{ fontSize: 11.5, marginTop: 2 }}>
                {activeTrip.bookingRef} • {activeTrip.customerName} ({activeTrip.customerMobile}) • {activeTrip.pickupTime}
              </div>
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6, alignItems: 'center', marginTop: 6 }}>
                <span
                  className={`mt-badge ${activePay.status === 'PAID' ? 'mt-badge-green' : 'mt-badge-amber'}`}
                  data-testid="driver-duty-payment-badge"
                >
                  {activePay.status === 'PAID'
                    ? `ADVANCE PAID ✔ (${formatInr(activePay.advanceAmountInr)})`
                    : `PAYMENT PENDING (${formatInr(activePay.advanceAmountInr)})`}
                </span>
                <span style={{ fontSize: 11.5, color: '#00e5ff', fontWeight: 700 }}>
                  {isTa ? 'மீதி:' : 'Balance:'} {formatInr(activeBalance)}
                </span>
                {activePay.status === 'PENDING' && (
                  <button
                    type="button"
                    className="mt-chip"
                    style={{ fontSize: 10.5, padding: '3px 8px', borderColor: 'rgba(0,230,118,0.6)', color: '#00e676' }}
                    data-testid="driver-verify-advance-btn"
                    onClick={() =>
                      onVerifyBookingAdvance?.(
                        activeTrip.bookingRef,
                        activePay.advanceAmountInr,
                        activePay.utrRef
                      )
                    }
                  >
                    {isTa ? 'முன்பணம் உறுதி' : 'Verify Advance'}
                  </button>
                )}
              </div>
              {resolvedPaymentConfig.requireAdvanceBeforeRide &&
                activePay.status === 'PENDING' &&
                activeTrip.status === 'ASSIGNED' && (
                  <div className="mt-banner mt-banner-amber" style={{ marginTop: 6, marginBottom: 0, fontSize: 11, padding: '6px 9px' }}>
                    <span>
                      {isTa
                        ? `பயணம் தொடங்கும் முன் ${formatInr(activePay.advanceAmountInr)} முன்பணம் நிலுவையில் உள்ளது.`
                        : `Pre-ride advance of ${formatInr(activePay.advanceAmountInr)} pending verification.`}
                    </span>
                  </div>
                )}
            </div>

            <div className="mt-grid-2" style={{ gap: 8 }}>
              <div>
                <label className="mt-kpi-label" htmlFor="driver-opening-km" style={{ display: 'block', marginBottom: 3 }}>
                  {isTa ? 'தொடக்க கி.மீ (Opening KM)' : 'Opening KM'}
                </label>
                <input
                  id="driver-opening-km"
                  type="number"
                  className="mt-wizard-input-sm"
                  value={openingKmInput}
                  onChange={(e) => setOpeningKmInput(e.target.value)}
                  data-testid="driver-opening-km-input"
                />
              </div>
              <div>
                <label className="mt-kpi-label" htmlFor="driver-closing-km" style={{ display: 'block', marginBottom: 3 }}>
                  {isTa ? 'முடிவு கி.மீ (Closing KM)' : 'Closing KM'}
                </label>
                <input
                  id="driver-closing-km"
                  type="number"
                  className="mt-wizard-input-sm"
                  value={closingKmInput}
                  onChange={(e) => setClosingKmInput(e.target.value)}
                  disabled={activeTrip.status === 'ASSIGNED'}
                  data-testid="driver-closing-km-input"
                />
              </div>
            </div>

            <div className="mt-row" style={{ gap: 8 }}>
              <div className="mt-row-start" style={{ gap: 6 }}>
                <span className="mt-kpi-label">{isTa ? 'கட்டணம்:' : 'PAYMENT:'}</span>
                {(['UPI', 'CASH'] as PaymentMode[]).map((m) => (
                  <button
                    key={m}
                    type="button"
                    className={`mt-chip ${paymentMode === m ? 'active' : ''}`}
                    style={{ fontSize: 11, padding: '4px 10px' }}
                    onClick={() => setPaymentMode(m)}
                    data-testid={`driver-pay-${m.toLowerCase()}`}
                  >
                    {m}
                  </button>
                ))}
              </div>
              <div style={{ textAlign: 'right', fontSize: 11.5 }}>
                <span className="mt-cyan-text" style={{ fontWeight: 700 }}>{computedRunKm} km</span> •{' '}
                <strong className="mt-gold-text">{formatInr(computedCollectFare)}</strong>
              </div>
            </div>

            {dutyError && (
              <div style={{ color: '#ff6e6e', fontSize: 11.5, fontWeight: 700 }} role="alert">
                {dutyError}
              </div>
            )}

            {activeTrip.status === 'ASSIGNED' ? (
              <button
                type="button"
                className="mt-btn-gold"
                disabled={dutyBusy}
                onClick={() => void handleStartDutyTrip()}
                data-testid="driver-start-trip-btn"
              >
                <Play size={15} />
                <span>{isTa ? 'பயணத்தை தொடங்கு (Start Trip)' : 'START TRIP'}</span>
              </button>
            ) : (
              <button
                type="button"
                className="mt-btn-gold"
                disabled={dutyBusy}
                onClick={() => void handleEndDutyTrip()}
                data-testid="driver-end-trip-btn"
              >
                <Square size={15} />
                <span>
                  {isTa
                    ? `பயணத்தை முடி & வசூலி (${formatInr(computedCollectFare)})`
                    : `END TRIP & COLLECT ${formatInr(computedCollectFare)}`}
                </span>
              </button>
            )}
          </div>
          );
        })() : (
          <div style={{ padding: '10px 4px', color: '#a7bce2', fontSize: 12.5 }}>
            <CheckCircle2 size={18} color="#00e676" style={{ verticalAlign: 'middle', marginRight: 6 }} />
            {isTa
              ? `${activeDriverVehicle?.driverName ?? 'Driver'} தற்போது தயாராக உள்ளார் — புதிய பயணம் ஒதுக்கப்பட்டவுடன் இங்கே தோன்றும்.`
              : `${activeDriverVehicle?.driverName ?? 'Driver'} has no ongoing ride right now. Select another cab above or await next dispatch.`}
          </div>
        )}
      </div>

      {/* Bottom Section: Today's A-to-Z Ride Log (Chronological) */}
      <div className="mt-card" data-testid="driver-atoz-ride-log">
        <div className="mt-row" style={{ marginBottom: 10 }}>
          <div className="mt-row-start" style={{ gap: 6 }}>
            <Wallet size={15} color="#00e5ff" />
            <h2 className="mt-heading" style={{ fontSize: 15, margin: 0 }}>
              {isTa ? 'இன்றைய A-to-Z பயணப் பதிவேடு' : "Today's A-to-Z Ride Log"}
            </h2>
          </div>
          <span className="mt-badge mt-badge-cyan">
            {metrics.todayCompletedLog.length} {isTa ? 'முடிந்தது' : 'DONE'}
          </span>
        </div>

        {metrics.todayCompletedLog.length === 0 ? (
          <div className="mt-muted" style={{ fontSize: 12, textAlign: 'center', padding: '14px 8px' }}>
            {isTa
              ? 'இன்று முடிந்த பயணங்கள் எதுவும் இல்லை. மேலே உள்ள பயணத்தை முடித்தவுடன் காலவரிசையில் இங்கே பதிவாகும்.'
              : 'No trips completed yet today for this cab. Ending an active trip logs KM, fare & payment mode here chronologically.'}
          </div>
        ) : (
          <div style={{ display: 'grid', gap: 8 }}>
            {metrics.todayCompletedLog.map((entry) => (
              <div
                key={entry.booking.id}
                className="mt-ride-log-row"
                data-testid={`driver-log-row-${entry.booking.bookingRef}`}
              >
                <div
                  style={{
                    width: 28,
                    height: 28,
                    borderRadius: '50%',
                    background: 'rgba(255, 193, 7, 0.18)',
                    border: '1px solid #ffc107',
                    color: '#ffc107',
                    fontWeight: 900,
                    fontSize: 11.5,
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center'
                  }}
                >
                  #{entry.sequence}
                </div>
                <div style={{ minWidth: 0 }}>
                  <div style={{ fontWeight: 800, fontSize: 12.5, color: '#ffffff' }}>
                    {entry.booking.pickupLocation} ➔ {entry.booking.dropLocation}
                  </div>
                  <div className="mt-muted" style={{ fontSize: 11 }}>
                    {entry.booking.pickupTime} • {entry.kmRun} km • {entry.booking.bookingRef}
                  </div>
                </div>
                <div style={{ textAlign: 'right' }}>
                  <div style={{ fontWeight: 800, color: '#ffc107', fontSize: 13.5 }}>
                    {formatInr(entry.fareInr)}
                  </div>
                  <div style={{ display: 'flex', gap: 4, justifyContent: 'flex-end', marginTop: 3 }}>
                    <span className={`mt-badge ${entry.paymentMode === 'UPI' ? 'mt-badge-cyan' : 'mt-badge-green'}`} style={{ fontSize: 9.5 }}>
                      {entry.paymentMode}
                    </span>
                    <button
                      type="button"
                      className="mt-chip"
                      style={{ fontSize: 9.5, padding: '2px 6px' }}
                      onClick={() => onOpenInvoice(entry.booking)}
                    >
                      PDF
                    </button>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

interface ManagementTripsPanelProps {
  strings: AppStrings;
  vehicles: FleetVehicle[];
  bookings: Booking[];
  odometerMap: Record<string, DriverOdometerMeta>;
  onOpenInvoice: (booking: Booking) => void;
  onOpenWhatsApp: (booking: Booking) => void;
}

export const ManagementTripsPanel: React.FC<ManagementTripsPanelProps> = ({
  strings,
  vehicles,
  bookings,
  odometerMap,
  onOpenInvoice,
  onOpenWhatsApp
}) => {
  const isTa = strings.language === 'ta';
  const kpis = useMemo(
    () => computeManagementFleetKpis({ vehicles, bookings, odometerMap }),
    [vehicles, bookings, odometerMap]
  );

  const badgeCls = (status: FleetVehicle['availabilityStatus']) => {
    switch (status) {
      case 'ON_TRIP': return 'mt-badge-red';
      case 'AVAILABLE': return 'mt-badge-green';
      case 'MAINTENANCE': return 'mt-badge-amber';
      case 'OFFLINE': return 'mt-badge-cyan';
    }
  };

  return (
    <div data-testid="management-trips-view">
      {/* Top 4-KPI Command Bar */}
      <div className="mt-kpi-strip-4" data-testid="management-kpi-bar">
        <div className="mt-kpi-tile gold">
          <span className="mt-kpi-label">{isTa ? 'இயங்கும் கார்கள்' : 'Active Cars Running'}</span>
          <span className="mt-kpi-val gold" data-testid="mgmt-kpi-running">
            {kpis.activeCarsRunning}/{kpis.totalCars}
          </span>
        </div>
        <div className="mt-kpi-tile">
          <span className="mt-kpi-label">{isTa ? 'தயார் கார்கள்' : 'Idle / Available'}</span>
          <span className="mt-kpi-val green" data-testid="mgmt-kpi-idle">
            {kpis.idleAvailableCars}
          </span>
        </div>
        <div className="mt-kpi-tile gold">
          <span className="mt-kpi-label">{isTa ? 'இன்றைய மொத்த வசூல்' : "Today's Collection"}</span>
          <span className="mt-kpi-val gold" data-testid="mgmt-kpi-collection">
            {formatInr(kpis.todayTotalCollectionInr)}
          </span>
        </div>
        <div className="mt-kpi-tile">
          <span className="mt-kpi-label">{isTa ? 'இன்றைய மொத்த கி.மீ' : "Today's Fleet KM"}</span>
          <span className="mt-kpi-val cyan" data-testid="mgmt-kpi-km">
            {kpis.todayTotalFleetKm} km
          </span>
        </div>
      </div>

      {/* Car-Wise Live Performance Table */}
      <div className="mt-card" data-testid="management-car-performance-card">
        <div className="mt-row" style={{ marginBottom: 10 }}>
          <div className="mt-row-start" style={{ gap: 6 }}>
            <Building2 size={15} color="#ffc107" />
            <h2 className="mt-heading" style={{ fontSize: 15, margin: 0 }}>
              {isTa ? 'கார் வாரியான நேரடி செயல்பாடு' : 'Car-Wise Live Performance'}
            </h2>
          </div>
          <span className="mt-badge mt-badge-gold">{kpis.carRows.length} TN57 CABS</span>
        </div>

        <div className="mt-car-perf-table-wrap">
          <table className="mt-car-perf-table" data-testid="management-car-table">
            <thead>
              <tr>
                <th>{isTa ? 'வாகனம்' : 'Cab'}</th>
                <th>{isTa ? 'ஓட்டுநர்' : 'Driver'}</th>
                <th>{isTa ? 'நிலை' : 'Status'}</th>
                <th>{isTa ? 'பயணம்' : 'Trips'}</th>
                <th>{isTa ? 'கி.மீ' : 'KM'}</th>
                <th>{isTa ? 'வசூல்' : 'Collection'}</th>
              </tr>
            </thead>
            <tbody>
              {kpis.carRows.map((row) => (
                <tr key={row.vehicle.id} data-testid={`mgmt-car-row-${row.vehicle.id}`}>
                  <td>
                    <div style={{ fontWeight: 800, color: '#ffc107', whiteSpace: 'nowrap' }}>
                      {row.vehicle.regNumber}
                    </div>
                    <div style={{ fontSize: 10, color: '#a7bce2' }}>{row.vehicle.modelName}</div>
                  </td>
                  <td style={{ whiteSpace: 'nowrap' }}>{row.vehicle.driverName}</td>
                  <td>
                    <span className={`mt-badge ${badgeCls(row.vehicle.availabilityStatus)}`} style={{ fontSize: 9.5 }}>
                      {row.vehicle.availabilityStatus === 'ON_TRIP'
                        ? 'ON TRIP'
                        : VEHICLE_AVAILABILITY_DISPLAY[row.vehicle.availabilityStatus].toUpperCase()}
                    </span>
                  </td>
                  <td style={{ fontWeight: 700 }}>{row.todayTripsCount}</td>
                  <td style={{ color: '#00e5ff', fontWeight: 700 }}>{row.todayKmRun} km</td>
                  <td style={{ color: '#ffc107', fontWeight: 800 }}>
                    {formatInr(row.todayCollectionInr)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* All Completed Trip Invoices Quick Access */}
      <div className="mt-card" data-testid="management-completed-invoices">
        <div className="mt-row" style={{ marginBottom: 10 }}>
          <div className="mt-row-start" style={{ gap: 6 }}>
            <CarTaxiFront size={15} color="#00e5ff" />
            <h2 className="mt-heading" style={{ fontSize: 15, margin: 0 }}>
              {isTa ? 'முடிந்த பயண ரசீதுகள் (Invoices)' : 'Completed Trip Invoices'}
            </h2>
          </div>
          <span className="mt-badge mt-badge-green">{kpis.completedBookings.length}</span>
        </div>

        {kpis.completedBookings.length === 0 ? (
          <div className="mt-muted" style={{ fontSize: 12, textAlign: 'center', padding: '12px 6px' }}>
            {isTa ? 'முடிந்த பயண ரசீதுகள் எதுவும் இல்லை.' : 'No completed trip invoices recorded yet.'}
          </div>
        ) : (
          <div style={{ display: 'grid', gap: 8 }}>
            {kpis.completedBookings.map((bk) => (
              <div
                key={bk.id}
                className="mt-ride-log-row"
                data-testid={`mgmt-invoice-row-${bk.bookingRef}`}
              >
                <div>
                  <span className="mt-badge mt-badge-gold" style={{ fontSize: 10 }}>{bk.bookingRef}</span>
                </div>
                <div style={{ minWidth: 0 }}>
                  <div style={{ fontWeight: 800, fontSize: 12.5, color: '#ffffff' }}>
                    {bk.pickupLocation} ➔ {bk.dropLocation}
                  </div>
                  <div className="mt-muted" style={{ fontSize: 11 }}>
                    {bk.journeyDate} • {bk.assignedVehicleReg || 'TN57'} ({bk.assignedDriverName || bk.customerName})
                  </div>
                </div>
                <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 4 }}>
                  <strong className="mt-gold-text" style={{ fontSize: 13 }}>{formatInr(effectiveFareInr(bk))}</strong>
                  <div style={{ display: 'flex', gap: 5 }}>
                    <button
                      type="button"
                      className="mt-chip active"
                      style={{ fontSize: 10, padding: '3px 8px', gap: 3 }}
                      onClick={() => onOpenInvoice(bk)}
                      data-testid={`mgmt-invoice-pdf-${bk.bookingRef}`}
                    >
                      <FileText size={11} />
                      <span>PDF</span>
                    </button>
                    <button
                      type="button"
                      className="mt-chip"
                      style={{ fontSize: 10, padding: '3px 8px', gap: 3, borderColor: 'rgba(37,211,102,0.55)', color: '#25d366' }}
                      onClick={() => onOpenWhatsApp(bk)}
                    >
                      <MessageCircle size={11} />
                      <span>WA</span>
                    </button>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};
