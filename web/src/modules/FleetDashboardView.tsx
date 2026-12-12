import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  BadgeIndianRupee,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  Edit3,
  FileText,
  MessageCircle,
  PhoneCall,
  Plus,
  Search,
  Share2,
  ShieldAlert,
  Sliders,
  Sparkles,
  TrendingUp,
  X
} from 'lucide-react';
import { InvoiceModal } from '../components/InvoiceModal';
import { WhatsAppDispatchModal } from '../components/WhatsAppDispatchModal';
import {
  AddVehiclePayload,
  UpdateVehicleCompliancePayload,
  UpdateVehicleDetailsPayload
} from '../data/dataSource';
import { AppStrings } from '../i18n/strings';
import { FleetAiInsights, generateFleetInsights } from '../services/maxTrackAiService';
import {
  BOOKING_STATUS_DISPLAY,
  Booking,
  effectiveFareInr,
  FLEET_CATEGORY_META,
  FLEET_TIER_DISPLAY,
  FleetCategory,
  FleetExpansionConfig,
  FleetSummaryMetrics,
  FleetTier,
  FleetVehicle,
  formatInr,
  SEAT_CATEGORY_META,
  TRIP_TYPE_META,
  VEHICLE_AVAILABILITY_DISPLAY,
  VehicleAvailability
} from '../types/maxtrack';
import {
  BookingPaymentVerificationRecord,
  getActiveOwnerPaymentConfig,
  loadBookingPaymentVerifications,
  OwnerPaymentMasterConfig,
  parseAdvancePaymentInfo
} from '../utils/ownerPaymentMaster';

interface FleetDashboardViewProps {
  summary: FleetSummaryMetrics;
  vehicles: FleetVehicle[];
  bookings: Booking[];
  expansionConfig: FleetExpansionConfig;
  paymentConfig?: OwnerPaymentMasterConfig;
  paymentVerifications?: Record<string, BookingPaymentVerificationRecord>;
  strings: AppStrings;
  onAssignBooking: (booking: Booking, vehicle: FleetVehicle) => Promise<void>;
  onStartTrip: (booking: Booking) => Promise<void>;
  onCompleteTrip: (booking: Booking, finalFareInr: number) => Promise<void>;
  onCancelBooking: (booking: Booking) => Promise<void>;
  onToggleVehicleDuty: (vehicle: FleetVehicle, onDuty: boolean) => Promise<void>;
  onAddVehicle: (payload: AddVehiclePayload) => Promise<void>;
  onUpdateVehicleDetails: (vehicle: FleetVehicle, payload: UpdateVehicleDetailsPayload) => Promise<void>;
  onUpdateVehicleCompliance: (vehicle: FleetVehicle, payload: UpdateVehicleCompliancePayload) => Promise<void>;
  onUpdateExpansion: (next: {
    ownFleetEnabled: boolean;
    partnerFleetEnabled: boolean;
    independentFleetEnabled: boolean;
  }) => Promise<void>;
  onOpenTariffs: () => void;
  onVerifyBookingAdvance?: (bookingRef: string, advanceAmountInr: number, utrRef?: string) => void;
}

type FleetTab = 'DISPATCH' | 'VEHICLES' | 'CONTROL' | 'REPORTS';
type VehicleFilter = 'ALL' | 'SEDAN' | 'SUV_INNOVA' | 'TEMPO_TRAVELLER' | 'ALERTS';

export const FleetDashboardView: React.FC<FleetDashboardViewProps> = ({
  summary,
  vehicles,
  bookings,
  expansionConfig,
  paymentConfig,
  paymentVerifications,
  strings,
  onAssignBooking,
  onStartTrip,
  onCompleteTrip,
  onCancelBooking,
  onToggleVehicleDuty,
  onAddVehicle,
  onUpdateVehicleDetails,
  onUpdateVehicleCompliance,
  onUpdateExpansion,
  onOpenTariffs,
  onVerifyBookingAdvance
}) => {
  const isTa = strings.language === 'ta';
  const resolvedPaymentConfig = paymentConfig ?? getActiveOwnerPaymentConfig();
  const resolvedVerifications = paymentVerifications ?? loadBookingPaymentVerifications();
  const [section, setSection] = useState<FleetTab>('DISPATCH');
  const [search, setSearch] = useState('');
  const [vehFilter, setVehFilter] = useState<VehicleFilter>('ALL');
  const [expandedVehicleIds, setExpandedVehicleIds] = useState<Record<string, boolean>>({});
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  const [assignModalBooking, setAssignModalBooking] = useState<Booking | null>(null);
  const [completeModalBooking, setCompleteModalBooking] = useState<Booking | null>(null);
  const [finalFareInput, setFinalFareInput] = useState('');
  const [showAddModal, setShowAddModal] = useState(false);
  const [editVehicle, setEditVehicle] = useState<FleetVehicle | null>(null);
  const [complianceVehicle, setComplianceVehicle] = useState<FleetVehicle | null>(null);
  const [reportInvoiceBooking, setReportInvoiceBooking] = useState<Booking | null>(null);
  const [whatsAppBooking, setWhatsAppBooking] = useState<Booking | null>(null);
  const [aiInsights, setAiInsights] = useState<FleetAiInsights | null>(null);
  const [aiInsightsLoading, setAiInsightsLoading] = useState(false);

  const handleGenerateInsights = async () => {
    setAiInsightsLoading(true);
    try {
      const result = await generateFleetInsights(vehicles, bookings, strings.language);
      setAiInsights(result);
    } finally {
      setAiInsightsLoading(false);
    }
  };

  // Add vehicle form state (matches Android AddVehicleDialog prefills & fields)
  const [newReg, setNewReg] = useState('TN 57 AX ');
  const [newModel, setNewModel] = useState('Toyota Innova Crysta');
  const [newCat, setNewCat] = useState<FleetCategory>('SUV_INNOVA');
  const [newTier, setNewTier] = useState<FleetTier>('OWN');
  const [newSeats, setNewSeats] = useState('7');
  const [newDriver, setNewDriver] = useState('');
  const [newMobile, setNewMobile] = useState('');
  const [newLicense, setNewLicense] = useState('');
  const [newIns, setNewIns] = useState('31 Dec 2027');
  const [newPermit, setNewPermit] = useState('31 Dec 2027');
  const [newFc, setNewFc] = useState('31 Dec 2027');
  const [newService, setNewService] = useState('15 Jun 2027');

  // Edit vehicle state
  const [editModel, setEditModel] = useState('');
  const [editCat, setEditCat] = useState<FleetCategory>('SEDAN');
  const [editTier, setEditTier] = useState<FleetTier>('OWN');
  const [editSeats, setEditSeats] = useState('4');
  const [editDriver, setEditDriver] = useState('');
  const [editMobile, setEditMobile] = useState('');
  const [editLicense, setEditLicense] = useState('');
  const [editAvail, setEditAvail] = useState<VehicleAvailability>('AVAILABLE');

  // Compliance form state
  const [compIns, setCompIns] = useState('');
  const [compPermit, setCompPermit] = useState('');
  const [compFc, setCompFc] = useState('');
  const [compService, setCompService] = useState('');
  const [compAlert, setCompAlert] = useState(false);
  const [compMaintenanceBay, setCompMaintenanceBay] = useState(false);

  const dispatchQueue = useMemo(
    () => bookings.filter((b) => b.status === 'PENDING' || b.status === 'ASSIGNED' || b.status === 'ACTIVE'),
    [bookings]
  );

  const filteredVehicles = useMemo(() => {
    const q = search.trim().toLowerCase();
    return vehicles.filter((v) => {
      const catOk =
        vehFilter === 'ALL'
          ? true
          : vehFilter === 'ALERTS'
            ? v.serviceAlert || v.availabilityStatus === 'MAINTENANCE'
            : v.category === vehFilter;
      const queryOk =
        !q ||
        v.regNumber.toLowerCase().includes(q) ||
        v.driverName.toLowerCase().includes(q) ||
        v.modelName.toLowerCase().includes(q);
      return catOk && queryOk;
    });
  }, [vehicles, search, vehFilter]);

  const sortedEligibleVehicles = useMemo(() => {
    const eligible = vehicles.filter((v) => {
      const tierOn =
        v.fleetTier === 'OWN'
          ? expansionConfig.ownFleetEnabled
          : v.fleetTier === 'PARTNER'
            ? expansionConfig.partnerFleetEnabled
            : expansionConfig.independentFleetEnabled;
      return tierOn && v.onDuty && v.availabilityStatus === 'AVAILABLE';
    });
    if (!assignModalBooking) return eligible;
    const preferredCat = SEAT_CATEGORY_META[assignModalBooking.vehicleCategory].fleetCategory;
    return [...eligible].sort((a, b) => {
      const aMatch = a.category === preferredCat ? 0 : 1;
      const bMatch = b.category === preferredCat ? 0 : 1;
      return aMatch - bMatch;
    });
  }, [vehicles, expansionConfig, assignModalBooking]);

  const activeBookingsValue = useMemo(
    () =>
      bookings
        .filter((b) => b.status === 'ACTIVE' || b.status === 'ASSIGNED')
        .reduce((acc, b) => acc + effectiveFareInr(b), 0),
    [bookings]
  );

  const runAction = async (fn: () => Promise<void>, successText: string) => {
    setFeedback(null);
    try {
      await fn();
      setFeedback({ type: 'ok', text: successText });
    } catch (err) {
      setFeedback({ type: 'err', text: err instanceof Error ? err.message : 'Operation failed.' });
    }
  };

  const openEditVehicle = (v: FleetVehicle) => {
    setEditVehicle(v);
    setEditModel(v.modelName);
    setEditCat(v.category);
    setEditTier(v.fleetTier);
    setEditSeats(String(v.seatCapacity));
    setEditDriver(v.driverName);
    setEditMobile(v.driverMobile);
    setEditLicense(v.driverLicense);
    setEditAvail(v.availabilityStatus);
  };

  const openCompliance = (v: FleetVehicle) => {
    setComplianceVehicle(v);
    setCompIns(v.insuranceExpiry);
    setCompPermit(v.permitExpiry);
    setCompFc(v.fitnessExpiry);
    setCompService(v.nextServiceDue);
    setCompAlert(v.serviceAlert);
    setCompMaintenanceBay(v.availabilityStatus === 'MAINTENANCE');
  };

  const handleShareReport = async () => {
    const alertRegs = vehicles
      .filter((v) => v.serviceAlert || v.availabilityStatus === 'MAINTENANCE')
      .map((v) => v.regNumber);
    const localCount = bookings.filter((b) => b.tripType === 'LOCAL').length;
    const outstationCount = bookings.filter((b) => b.tripType === 'OUTSTATION').length;
    const airportCount = bookings.filter((b) => b.tripType === 'AIRPORT').length;

    const report = [
      'MAX TRACK CALL TAXI & CAB SERVICE — DINDIGUL',
      'ACCOUNTS & OPERATIONAL REPORT',
      '----------------------------------------',
      `Total Vehicles       : ${summary.totalVehicles}`,
      `Available On-Duty    : ${summary.availableVehicles}`,
      `Vehicles On Trip     : ${summary.vehiclesOnTrip}`,
      `Drivers On Duty      : ${summary.driversOnDuty}`,
      `Pending Bookings     : ${summary.pendingBookings}`,
      `Active / Assigned    : ${summary.activeTrips}`,
      `Completed Trips      : ${summary.completedTrips}`,
      `Local / Outstation / Airport : ${localCount} / ${outstationCount} / ${airportCount}`,
      `Billed Trips Revenue : ${formatInr(summary.todayTripsRevenueInr)}`,
      `Active Pipeline Value: ${formatInr(activeBookingsValue)}`,
      `Fleet YTD Revenue    : ${formatInr(summary.totalFleetRevenueInr)}`,
      `Service Alerts (${summary.serviceAlerts}) : ${alertRegs.length > 0 ? alertRegs.join(', ') : 'None'}`,
      `Expansion Tiers      : Own=${expansionConfig.ownFleetEnabled ? 'ON' : 'OFF'}, Partner=${expansionConfig.partnerFleetEnabled ? 'ON' : 'OFF'}, Independent=${expansionConfig.independentFleetEnabled ? 'ON' : 'OFF'}`,
      '----------------------------------------',
      'Digital Partner: JK LABS TN57 (9600664552)'
    ].join('\n');

    try {
      if (navigator.share) {
        await navigator.share({ title: 'MAX TRACK Operational Report', text: report });
        setFeedback({ type: 'ok', text: 'Operational report shared.' });
        return;
      }
      if (navigator.clipboard) {
        await navigator.clipboard.writeText(report);
        setFeedback({ type: 'ok', text: 'Operational report copied to clipboard.' });
      }
    } catch {
      setFeedback({ type: 'err', text: 'Report share cancelled.' });
    }
  };

  return (
    <section data-testid="fleet-dashboard-screen">
      <div className="mt-card mt-card-gold">
        <div className="mt-row" style={{ marginBottom: 10 }}>
          <div>
            <div className="mt-section-label">{strings.fleetHeaderSubtitle}</div>
            <h1 className="mt-heading" style={{ marginBottom: 0 }}>{strings.fleetHeaderTitle}</h1>
          </div>
          {summary.serviceAlerts > 0 && (
            <span className="mt-badge mt-badge-amber">{summary.serviceAlerts} Alerts</span>
          )}
        </div>

        <div className="mt-kpi-grid">
          <div className="mt-kpi">
            <div className="mt-kpi-value mt-cyan-text">{summary.totalVehicles}</div>
            <div className="mt-kpi-label">{strings.kpiTotalCabs}</div>
          </div>
          <div className="mt-kpi">
            <div className="mt-kpi-value" style={{ color: 'var(--mt-green)' }}>{summary.availableVehicles}</div>
            <div className="mt-kpi-label">{strings.kpiAvailable}</div>
          </div>
          <div className="mt-kpi">
            <div className="mt-kpi-value" style={{ color: 'var(--mt-red)' }}>{summary.vehiclesOnTrip}</div>
            <div className="mt-kpi-label">{strings.kpiOnTrip}</div>
          </div>
          <div className="mt-kpi">
            <div className="mt-kpi-value" style={{ color: 'var(--mt-green)' }}>{summary.driversOnDuty}</div>
            <div className="mt-kpi-label">{strings.kpiOnDuty}</div>
          </div>
          <div className="mt-kpi">
            <div className="mt-kpi-value" style={{ color: 'var(--mt-amber)' }}>{summary.pendingBookings}</div>
            <div className="mt-kpi-label">{strings.kpiPending}</div>
          </div>
          <div className="mt-kpi">
            <div className="mt-kpi-value mt-gold-text">{summary.activeTrips}</div>
            <div className="mt-kpi-label">{strings.kpiActiveTrips}</div>
          </div>
        </div>

        <div className="mt-seg-row mt-seg-4">
          {(
            [
              { id: 'DISPATCH', label: strings.fleetTabDispatch },
              { id: 'VEHICLES', label: `${strings.fleetTabVehicles} (${vehicles.length})` },
              { id: 'CONTROL', label: strings.fleetTabControl },
              { id: 'REPORTS', label: strings.fleetTabReports }
            ] as { id: FleetTab; label: string }[]
          ).map((t) => (
            <button
              key={t.id}
              type="button"
              className={`mt-seg-btn ${section === t.id ? 'active' : ''}`}
              data-testid={`fleet-section-${t.id.toLowerCase()}`}
              onClick={() => setSection(t.id)}
            >
              {t.label}
            </button>
          ))}
        </div>
      </div>

      {feedback && (
        <div className={`mt-banner ${feedback.type === 'ok' ? 'mt-banner-cyan' : 'mt-banner-red'}`}>
          <span className="mt-row-start">
            {feedback.type === 'ok' ? <CheckCircle2 size={15} color="#00E676" /> : <AlertTriangle size={15} />}
            <span>{feedback.text}</span>
          </span>
        </div>
      )}

      {/* 1. DISPATCH QUEUE */}
      {section === 'DISPATCH' && (
        <div>
          {dispatchQueue.length === 0 ? (
            <div className="mt-card" style={{ textAlign: 'center', padding: '24px 16px' }}>
              <CheckCircle2 size={36} color="#00E676" style={{ marginBottom: 8 }} />
              <div style={{ fontWeight: 800, fontSize: 16 }}>Dispatch Queue Clear</div>
              <p className="mt-muted" style={{ marginTop: 4 }}>
                New customer bookings appear here in real time from Firestore.
              </p>
            </div>
          ) : (
            dispatchQueue.map((booking) => {
              const payInfo = parseAdvancePaymentInfo(
                booking,
                resolvedPaymentConfig,
                resolvedVerifications
              );
              const balanceDue =
                payInfo.status === 'PAID'
                  ? payInfo.balanceAfterRideInr
                  : effectiveFareInr(booking);
              return (
              <div key={booking.id} className="mt-card" data-testid={`dispatch-card-${booking.bookingRef}`}>
                <div className="mt-row" style={{ marginBottom: 6 }}>
                  <div>
                    <strong className="mt-gold-text" style={{ fontSize: 14.5 }}>
                      {booking.bookingRef} • {formatInr(effectiveFareInr(booking))}
                    </strong>
                    <div className="mt-muted" style={{ fontSize: 12 }}>
                      {booking.customerName} ({booking.customerMobile})
                    </div>
                  </div>
                  <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 4 }}>
                    <span
                      className={`mt-badge ${
                        booking.status === 'PENDING'
                          ? 'mt-badge-amber'
                          : booking.status === 'ASSIGNED'
                            ? 'mt-badge-cyan'
                            : 'mt-badge-red'
                      }`}
                    >
                      {BOOKING_STATUS_DISPLAY[booking.status]}
                    </span>
                    <span
                      className={`mt-badge ${payInfo.status === 'PAID' ? 'mt-badge-green' : 'mt-badge-amber'}`}
                      data-testid={`dispatch-payment-badge-${booking.bookingRef}`}
                    >
                      {payInfo.status === 'PAID'
                        ? `ADVANCE PAID ✔ (${formatInr(payInfo.advanceAmountInr)})`
                        : `PAYMENT PENDING (${formatInr(payInfo.advanceAmountInr)} நிலுவை)`}
                    </span>
                  </div>
                </div>

                <div style={{ fontSize: 13.5, fontWeight: 600, marginBottom: 8 }}>
                  {booking.pickupLocation} → {booking.dropLocation}
                  <div className="mt-muted" style={{ fontSize: 11.5, fontWeight: 500, marginTop: 2 }}>
                    {TRIP_TYPE_META[booking.tripType].shortLabel} • {SEAT_CATEGORY_META[booking.vehicleCategory].displayName} • {booking.journeyDate} {booking.pickupTime}
                  </div>
                  <div style={{ fontSize: 11.5, color: '#a7bce2', marginTop: 3 }}>
                    {isTa ? 'பயண முடிவில் மீதி:' : 'Balance Due:'}{' '}
                    <strong className="mt-cyan-text">{formatInr(balanceDue)}</strong>
                    {payInfo.utrRef ? ` • UTR ${payInfo.utrRef}` : ''}
                  </div>
                  {booking.assignedVehicleReg && (
                    <div style={{ color: 'var(--mt-cyan)', fontSize: 12, marginTop: 4, fontWeight: 700 }}>
                      Assigned: {booking.assignedVehicleReg} ({booking.assignedDriverName})
                    </div>
                  )}
                </div>

                <div className="mt-chips-wrap">
                  {payInfo.status === 'PENDING' && (
                    <button
                      type="button"
                      className="mt-btn-outline mt-btn-green"
                      data-testid={`dispatch-verify-advance-${booking.bookingRef}`}
                      onClick={() =>
                        onVerifyBookingAdvance?.(
                          booking.bookingRef,
                          payInfo.advanceAmountInr,
                          payInfo.utrRef
                        )
                      }
                    >
                      <span>{isTa ? 'முன்பணம் உறுதி (Verify)' : 'Verify Advance'}</span>
                    </button>
                  )}

                  {booking.status === 'PENDING' && (
                    <button
                      type="button"
                      className="mt-btn-gold"
                      style={{ width: 'auto', minHeight: 42, padding: '8px 14px', fontSize: 12 }}
                      data-testid={`dispatch-assign-${booking.bookingRef}`}
                      onClick={() => setAssignModalBooking(booking)}
                    >
                      {strings.assignCabCta}
                    </button>
                  )}

                  {booking.status === 'ASSIGNED' && (
                    <>
                      <button
                        type="button"
                        className="mt-btn-gold"
                        style={{ width: 'auto', minHeight: 42, padding: '8px 14px', fontSize: 12 }}
                        data-testid={`dispatch-start-${booking.bookingRef}`}
                        onClick={() => void runAction(() => onStartTrip(booking), `Trip ${booking.bookingRef} started.`)}
                      >
                        {strings.startTripCta}
                      </button>
                      <button
                        type="button"
                        className="mt-btn-outline"
                        data-testid={`dispatch-assign-${booking.bookingRef}`}
                        onClick={() => setAssignModalBooking(booking)}
                      >
                        REASSIGN
                      </button>
                    </>
                  )}

                  {booking.status === 'ACTIVE' && (
                    <button
                      type="button"
                      className="mt-btn-gold"
                      style={{ width: 'auto', minHeight: 42, padding: '8px 14px', fontSize: 12 }}
                      data-testid={`dispatch-complete-${booking.bookingRef}`}
                      onClick={() => {
                        setCompleteModalBooking(booking);
                        setFinalFareInput(String(effectiveFareInr(booking)));
                      }}
                    >
                      {strings.completeBillCta}
                    </button>
                  )}

                  <button
                    type="button"
                    className="mt-btn-outline mt-btn-whatsapp"
                    data-testid={`dispatch-whatsapp-${booking.bookingRef}`}
                    onClick={() => setWhatsAppBooking(booking)}
                  >
                    <MessageCircle size={14} />
                    <span>{strings.whatsappCardCta}</span>
                  </button>

                  {booking.status !== 'ACTIVE' && (
                    <button
                      type="button"
                      className="mt-btn-outline mt-btn-danger"
                      onClick={() => void runAction(() => onCancelBooking(booking), `Booking ${booking.bookingRef} cancelled.`)}
                    >
                      {strings.cancelCta}
                    </button>
                  )}
                </div>
              </div>
              );
            })
          )}
        </div>
      )}

      {/* 2. FLEET VEHICLES (20 TN57 + ADD + EDIT + COMPLIANCE) */}
      {section === 'VEHICLES' && (
        <div>
          <div className="mt-card">
            <button
              type="button"
              className="mt-btn-gold"
              style={{ marginBottom: 10 }}
              data-testid="fleet-add-vehicle-button"
              onClick={() => setShowAddModal(true)}
            >
              <Plus size={17} />
              <span>+ {strings.addVehicleCta}</span>
            </button>

            <div style={{ position: 'relative', marginBottom: 10 }}>
              <Search size={15} style={{ position: 'absolute', left: 12, top: 15, color: '#FFC107' }} />
              <input
                className="mt-input"
                style={{ paddingLeft: 36 }}
                data-testid="fleet-vehicle-search"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search TN57 reg, driver, or model..."
              />
            </div>

            <div className="mt-chips-wrap">
              {(
                [
                  { id: 'ALL', label: 'All' },
                  { id: 'SEDAN', label: 'Sedan' },
                  { id: 'SUV_INNOVA', label: 'SUV / Innova' },
                  { id: 'TEMPO_TRAVELLER', label: 'Tempo' },
                  { id: 'ALERTS', label: 'Alerts' }
                ] as { id: VehicleFilter; label: string }[]
              ).map((f) => (
                <button
                  key={f.id}
                  type="button"
                  className={`mt-chip ${vehFilter === f.id ? 'active' : ''}`}
                  onClick={() => setVehFilter(f.id)}
                >
                  {f.label}
                </button>
              ))}
            </div>
          </div>

          {filteredVehicles.map((v) => {
            const expanded = !!expandedVehicleIds[v.id];
            return (
              <div key={v.id} className="mt-card" data-testid={`vehicle-card-${v.regNumber}`}>
                <div className="mt-row" style={{ alignItems: 'flex-start', marginBottom: 6 }}>
                  <div style={{ minWidth: 0 }}>
                    <div className="mt-row-start" style={{ flexWrap: 'wrap', gap: 6 }}>
                      <span style={{ fontWeight: 800, color: 'var(--mt-gold)', fontSize: 15 }}>
                        {v.regNumber}
                      </span>
                      <span className="mt-badge mt-badge-cyan" style={{ fontSize: 10, padding: '2px 7px' }}>
                        [{v.fleetTier}]
                      </span>
                      {(v.serviceAlert || v.availabilityStatus === 'MAINTENANCE') && (
                        <AlertTriangle size={15} color="#FFCA28" aria-label="Service alert active" />
                      )}
                    </div>
                    <div style={{ fontSize: 13, fontWeight: 600, marginTop: 2 }}>
                      {v.modelName} • {FLEET_CATEGORY_META[v.category].displayName} ({v.seatCapacity}S)
                    </div>
                    <div className="mt-muted" style={{ fontSize: 12 }}>
                      Driver: {v.driverName}
                    </div>
                    <div className="mt-muted" style={{ fontSize: 11.5 }}>
                      {v.driverMobile} • {v.currentLocationName}
                    </div>
                    {v.currentTripRef && (
                      <div style={{ fontSize: 11.5, color: 'var(--mt-cyan)', fontWeight: 700, marginTop: 2 }}>
                        Active Trip: {v.currentTripRef}
                      </div>
                    )}
                  </div>

                  <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 6 }}>
                    <span
                      className={`mt-badge ${
                        v.availabilityStatus === 'AVAILABLE'
                          ? 'mt-badge-green'
                          : v.availabilityStatus === 'ON_TRIP'
                            ? 'mt-badge-red'
                            : 'mt-badge-amber'
                      }`}
                    >
                      {VEHICLE_AVAILABILITY_DISPLAY[v.availabilityStatus]}
                    </span>
                    <div className="mt-row-start" style={{ gap: 6 }}>
                      <span
                        style={{
                          fontSize: 10.5,
                          fontWeight: 800,
                          color: v.onDuty ? 'var(--mt-green)' : 'var(--mt-silver)'
                        }}
                      >
                        {v.onDuty ? 'DUTY ON' : 'OFF'}
                      </span>
                      <label className="mt-switch">
                        <input
                          type="checkbox"
                          checked={v.onDuty}
                          onChange={(e) =>
                            void runAction(
                              () => onToggleVehicleDuty(v, e.target.checked),
                              `${v.regNumber} duty updated.`
                            )
                          }
                        />
                        <span className="mt-switch-slider" />
                      </label>
                    </div>
                  </div>
                </div>

                {/* Expandable Documents, Driver Edit & Service Row */}
                <div
                  className="mt-row"
                  style={{
                    borderTop: '1px solid rgba(0, 229, 255, 0.2)',
                    paddingTop: 8,
                    marginTop: 6
                  }}
                >
                  <button
                    type="button"
                    onClick={() =>
                      setExpandedVehicleIds((prev) => ({ ...prev, [v.id]: !prev[v.id] }))
                    }
                    style={{
                      background: 'none',
                      border: 'none',
                      color: 'var(--mt-cyan)',
                      fontSize: 11.5,
                      fontWeight: 700,
                      display: 'inline-flex',
                      alignItems: 'center',
                      gap: 4,
                      cursor: 'pointer',
                      padding: 0
                    }}
                    data-testid={`expand-vehicle-${v.id}`}
                  >
                    <span>{expanded ? 'Hide Documents & Edit' : 'Documents, Driver Edit & Service'}</span>
                    {expanded ? <ChevronUp size={14} /> : <ChevronDown size={14} />}
                  </button>
                  <span className="mt-muted" style={{ fontSize: 11.5, fontWeight: 700 }}>
                    {v.totalTripsCount} Trips • ₹{Math.floor(v.totalRevenueInr / 1000)}K
                  </span>
                </div>

                {expanded && (
                  <div
                    style={{
                      marginTop: 8,
                      padding: 10,
                      borderRadius: 12,
                      background: 'rgba(3, 11, 38, 0.72)',
                      border: '1px solid rgba(0, 229, 255, 0.22)'
                    }}
                  >
                    <div className="mt-grid-2" style={{ fontSize: 11.5, marginBottom: 8 }}>
                      <div><span className="mt-muted">Insurance: </span><strong>{v.insuranceExpiry}</strong></div>
                      <div><span className="mt-muted">Permit: </span><strong>{v.permitExpiry}</strong></div>
                      <div><span className="mt-muted">Fitness (FC): </span><strong>{v.fitnessExpiry}</strong></div>
                      <div><span className="mt-muted">Next Service: </span><strong>{v.nextServiceDue}</strong></div>
                      <div><span className="mt-muted">License: </span><strong>{v.driverLicense || '—'}</strong></div>
                      <div><span className="mt-muted">Tier: </span><strong>{FLEET_TIER_DISPLAY[v.fleetTier]}</strong></div>
                    </div>

                    <div className="mt-chips-wrap">
                      <a href={`tel:${v.driverMobile}`} className="mt-btn-outline mt-btn-green">
                        <PhoneCall size={13} />
                        <span>Call</span>
                      </a>
                      <button
                        type="button"
                        className="mt-btn-outline"
                        data-testid={`edit-vehicle-${v.id}`}
                        onClick={() => openEditVehicle(v)}
                      >
                        <Edit3 size={13} />
                        <span>EDIT CAB/DRIVER</span>
                      </button>
                      <button
                        type="button"
                        className="mt-btn-outline"
                        data-testid={`compliance-vehicle-${v.id}`}
                        onClick={() => openCompliance(v)}
                      >
                        <ShieldAlert size={13} />
                        <span>DOCS / SERVICE</span>
                      </button>
                    </div>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}

      {/* 3. MASTER CONTROL: FLEET EXPANSION & TARIFF OPERATIONS */}
      {section === 'CONTROL' && (
        <div>
          <div className="mt-card mt-card-gold">
            <div className="mt-row-start" style={{ marginBottom: 6 }}>
              <Sliders size={18} color="#FFC107" />
              <div className="mt-section-label" style={{ marginBottom: 0 }}>{strings.expansionTitle}</div>
            </div>
            <p className="mt-muted" style={{ marginBottom: 12 }}>
              Control active fleet tiers live without rebuilding. Own TN57 fleet is enabled; Partner and Independent fleets start disabled and can be enabled anytime.
            </p>

            {[
              {
                key: 'own',
                label: strings.ownFleetLabel,
                sub: `Company-owned TN57 fleet (${vehicles.filter((v) => v.fleetTier === 'OWN').length} cabs)`,
                checked: expansionConfig.ownFleetEnabled,
                testId: 'expansion-toggle-own',
                onToggle: (val: boolean) =>
                  onUpdateExpansion({
                    ownFleetEnabled: val,
                    partnerFleetEnabled: expansionConfig.partnerFleetEnabled,
                    independentFleetEnabled: expansionConfig.independentFleetEnabled
                  })
              },
              {
                key: 'partner',
                label: strings.partnerFleetLabel,
                sub: `Partner travel agency cabs (${vehicles.filter((v) => v.fleetTier === 'PARTNER').length} cabs)`,
                checked: expansionConfig.partnerFleetEnabled,
                testId: 'expansion-toggle-partner',
                onToggle: (val: boolean) =>
                  onUpdateExpansion({
                    ownFleetEnabled: expansionConfig.ownFleetEnabled,
                    partnerFleetEnabled: val,
                    independentFleetEnabled: expansionConfig.independentFleetEnabled
                  })
              },
              {
                key: 'independent',
                label: strings.independentFleetLabel,
                sub: `Verified independent owner-drivers (${vehicles.filter((v) => v.fleetTier === 'INDEPENDENT').length} cabs)`,
                checked: expansionConfig.independentFleetEnabled,
                testId: 'expansion-toggle-independent',
                onToggle: (val: boolean) =>
                  onUpdateExpansion({
                    ownFleetEnabled: expansionConfig.ownFleetEnabled,
                    partnerFleetEnabled: expansionConfig.partnerFleetEnabled,
                    independentFleetEnabled: val
                  })
              }
            ].map((row) => (
              <div
                key={row.key}
                className="mt-row"
                style={{
                  padding: '11px 12px',
                  borderRadius: 12,
                  background: 'rgba(3,11,38,0.75)',
                  border: row.checked ? '1px solid rgba(0,230,118,0.55)' : '1px solid rgba(0,229,255,0.3)',
                  marginBottom: 8
                }}
              >
                <div>
                  <div style={{ fontWeight: 800, fontSize: 13.5 }}>{row.label}</div>
                  <div className="mt-muted" style={{ fontSize: 11.5 }}>{row.sub}</div>
                </div>
                <label className="mt-switch">
                  <input
                    type="checkbox"
                    data-testid={row.testId}
                    checked={row.checked}
                    onChange={(e) =>
                      void runAction(() => row.onToggle(e.target.checked), `${row.label} updated.`)
                    }
                  />
                  <span className="mt-switch-slider" />
                </label>
              </div>
            ))}

            <div className="mt-banner mt-banner-cyan" style={{ marginTop: 10, marginBottom: 0 }}>
              <span>
                Unlimited Bookings &amp; Expandable Fleet Capacity: ENABLED (Current: {vehicles.length} vehicles, {bookings.length} bookings)
              </span>
            </div>
          </div>

          <div className="mt-card">
            <div className="mt-section-label">TARIFF &amp; FLEET OPERATIONS</div>
            <p className="mt-muted" style={{ marginBottom: 12 }}>
              Manage live Dindigul fare cards or expand the TN57 fleet roster in real time.
            </p>
            <div className="mt-grid-2">
              <button
                type="button"
                className="mt-btn-gold"
                style={{ minHeight: 46 }}
                data-testid="control-tariffs-button"
                onClick={onOpenTariffs}
              >
                <BadgeIndianRupee size={16} />
                <span>TARIFFS</span>
              </button>
              <button
                type="button"
                className="mt-btn-outline"
                style={{ minHeight: 46 }}
                data-testid="control-add-vehicle-button"
                onClick={() => setShowAddModal(true)}
              >
                <Plus size={16} />
                <span>ADD VEHICLE</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* 4. REPORTS & CLICKABLE BOOKINGS LEDGER */}
      {section === 'REPORTS' && (
        <div>
          <div className="mt-card mt-card-gold">
            <div className="mt-section-label">ACCOUNTS &amp; OPERATIONAL REPORT</div>
            <div className="mt-kpi-grid" style={{ marginBottom: 12 }}>
              <div className="mt-kpi">
                <div className="mt-kpi-value mt-cyan-text" style={{ fontSize: 16 }}>
                  ₹{Math.floor(summary.totalFleetRevenueInr / 1000)}K
                </div>
                <div className="mt-kpi-label">Fleet YTD</div>
              </div>
              <div className="mt-kpi">
                <div className="mt-kpi-value mt-gold-text" style={{ fontSize: 16 }}>
                  {formatInr(summary.todayTripsRevenueInr)}
                </div>
                <div className="mt-kpi-label">Billed Trips</div>
              </div>
              <div className="mt-kpi">
                <div className="mt-kpi-value" style={{ color: 'var(--mt-green)', fontSize: 16 }}>
                  {formatInr(activeBookingsValue)}
                </div>
                <div className="mt-kpi-label">Active Value</div>
              </div>
            </div>

            <div
              style={{
                display: 'grid',
                gap: 6,
                fontSize: 13,
                padding: '10px 12px',
                borderRadius: 12,
                background: 'rgba(3, 11, 38, 0.72)',
                border: '1px solid rgba(0, 229, 255, 0.22)',
                marginBottom: 12
              }}
            >
              <div className="mt-row">
                <span className="mt-muted">Local Bookings</span>
                <strong>{bookings.filter((b) => b.tripType === 'LOCAL').length}</strong>
              </div>
              <div className="mt-row">
                <span className="mt-muted">Outstation Bookings</span>
                <strong>{bookings.filter((b) => b.tripType === 'OUTSTATION').length}</strong>
              </div>
              <div className="mt-row">
                <span className="mt-muted">Airport Transfers</span>
                <strong>{bookings.filter((b) => b.tripType === 'AIRPORT').length}</strong>
              </div>
              <div className="mt-row">
                <span className="mt-muted">Service / Compliance Alerts</span>
                <strong style={{ color: summary.serviceAlerts > 0 ? 'var(--mt-amber)' : 'var(--mt-green)' }}>
                  {summary.serviceAlerts}
                </strong>
              </div>
            </div>

            <button
              type="button"
              className="mt-btn-gold"
              data-testid="share-operational-report-btn"
              onClick={() => void handleShareReport()}
            >
              <Share2 size={16} />
              <span>{strings.shareReportCta}</span>
            </button>
          </div>

          {/* Owner Fleet & Revenue AI Business Insights Card */}
          <div className="mt-card mt-ai-card" data-testid="fleet-ai-insights-card">
            <div className="mt-row" style={{ marginBottom: 8 }}>
              <div>
                <div className="mt-section-label" style={{ marginBottom: 2 }}>
                  <Sparkles size={13} style={{ verticalAlign: '-2px', marginRight: 5 }} />
                  {strings.aiBusinessInsightsTitle}
                </div>
                <div className="mt-muted" style={{ fontSize: 11.5 }}>
                  {strings.aiBusinessInsightsSubtitle}
                </div>
              </div>
              {aiInsights && (
                <span className="mt-badge mt-badge-cyan" style={{ fontSize: 10 }}>
                  {aiInsights.generatedAt}
                </span>
              )}
            </div>

            <button
              type="button"
              className="mt-btn-ai"
              disabled={aiInsightsLoading}
              data-testid="generate-ai-insights-btn"
              onClick={() => void handleGenerateInsights()}
            >
              <TrendingUp size={16} />
              <span>{aiInsightsLoading ? strings.aiThinkingLabel : strings.aiGenerateInsightsCta}</span>
            </button>

            {aiInsights && (
              <div style={{ marginTop: 12, display: 'grid', gap: 10 }} data-testid="fleet-ai-insights-result">
                <div
                  style={{
                    padding: '10px 12px',
                    borderRadius: 12,
                    background: 'rgba(3, 11, 38, 0.82)',
                    border: '1px solid rgba(255, 193, 7, 0.45)',
                    fontSize: 12.5,
                    lineHeight: 1.5
                  }}
                >
                  <div style={{ marginBottom: 5 }}>
                    <span className="mt-badge mt-badge-cyan" style={{ fontSize: 10 }}>{aiInsights.engineLabel}</span>
                  </div>
                  <div>{aiInsights.executiveSummary}</div>
                </div>

                <div className="mt-grid-2">
                  <div
                    style={{
                      padding: 10,
                      borderRadius: 12,
                      background: 'rgba(3, 11, 38, 0.72)',
                      border: '1px solid rgba(0, 229, 255, 0.25)'
                    }}
                  >
                    <div className="mt-label" style={{ color: 'var(--mt-gold)' }}>Top Earning Cabs</div>
                    {aiInsights.topEarners.map((e) => (
                      <div key={e.regNumber} className="mt-row" style={{ fontSize: 11.5, marginTop: 4 }}>
                        <span>{e.regNumber}</span>
                        <strong className="mt-gold-text">{formatInr(e.revenueInr)}</strong>
                      </div>
                    ))}
                  </div>

                  <div
                    style={{
                      padding: 10,
                      borderRadius: 12,
                      background: 'rgba(3, 11, 38, 0.72)',
                      border: '1px solid rgba(0, 229, 255, 0.25)'
                    }}
                  >
                    <div className="mt-label" style={{ color: 'var(--mt-cyan)' }}>Idle Priority Cabs</div>
                    {aiInsights.idlePriorityCabs.length === 0 ? (
                      <div className="mt-muted" style={{ fontSize: 11.5 }}>All on-duty cabs are busy.</div>
                    ) : (
                      aiInsights.idlePriorityCabs.map((c) => (
                        <div key={c.regNumber} className="mt-row" style={{ fontSize: 11.5, marginTop: 4 }}>
                          <span>{c.regNumber}</span>
                          <span className="mt-muted">{c.trips} trips</span>
                        </div>
                      ))
                    )}
                  </div>
                </div>

                {aiInsights.topRoutes.length > 0 && (
                  <div
                    style={{
                      padding: 10,
                      borderRadius: 12,
                      background: 'rgba(3, 11, 38, 0.72)',
                      border: '1px solid rgba(0, 229, 255, 0.25)'
                    }}
                  >
                    <div className="mt-label">Most Booked Dindigul Routes</div>
                    {aiInsights.topRoutes.map((r) => (
                      <div key={r.route} className="mt-row" style={{ fontSize: 11.5, marginTop: 4 }}>
                        <span>{r.route}</span>
                        <strong className="mt-cyan-text">{r.count}x</strong>
                      </div>
                    ))}
                  </div>
                )}

                {aiInsights.serviceDueAlerts.length > 0 && (
                  <div
                    style={{
                      padding: 10,
                      borderRadius: 12,
                      background: 'rgba(255, 193, 7, 0.1)',
                      border: '1px solid rgba(255, 193, 7, 0.4)'
                    }}
                  >
                    <div className="mt-label" style={{ color: 'var(--mt-amber)' }}>Service &amp; Compliance Alerts</div>
                    {aiInsights.serviceDueAlerts.map((a) => (
                      <div key={a.regNumber} style={{ fontSize: 11.5, marginTop: 4 }}>
                        <strong className="mt-gold-text">{a.regNumber}</strong> ({a.modelName}) — {a.reason}
                      </div>
                    ))}
                  </div>
                )}

                <div
                  style={{
                    padding: 10,
                    borderRadius: 12,
                    background: 'rgba(0, 230, 118, 0.08)',
                    border: '1px solid rgba(0, 230, 118, 0.35)'
                  }}
                >
                  <div className="mt-label" style={{ color: 'var(--mt-green)' }}>Recommended Owner Actions</div>
                  <ul style={{ margin: '4px 0 0 16px', padding: 0, display: 'grid', gap: 4, fontSize: 12 }}>
                    {aiInsights.actionRecommendations.map((rec, idx) => (
                      <li key={idx}>{rec}</li>
                    ))}
                  </ul>
                </div>
              </div>
            )}
          </div>

          <div className="mt-card" data-testid="reports-bookings-ledger">
            <div className="mt-section-label">BOOKINGS LEDGER ({bookings.length})</div>
            {bookings.length === 0 ? (
              <div className="mt-muted" style={{ fontSize: 12.5 }}>
                No bookings recorded yet. Completed and active trips appear here with instant invoice view.
              </div>
            ) : (
              <div style={{ display: 'grid', gap: 8 }}>
                {bookings.map((b) => (
                  <button
                    key={b.id}
                    type="button"
                    onClick={() => setReportInvoiceBooking(b)}
                    style={{
                      width: '100%',
                      textAlign: 'left',
                      padding: '10px 12px',
                      borderRadius: 12,
                      border: '1px solid rgba(0, 229, 255, 0.28)',
                      background: 'rgba(3, 11, 38, 0.7)',
                      color: '#ffffff',
                      cursor: 'pointer'
                    }}
                    data-testid={`ledger-booking-${b.bookingRef}`}
                  >
                    <div className="mt-row">
                      <div>
                        <div style={{ fontWeight: 800, color: 'var(--mt-gold)', fontSize: 13 }}>
                          {b.bookingRef} • {b.customerName}
                        </div>
                        <div className="mt-muted" style={{ fontSize: 11.5 }}>
                          {b.pickupLocation} → {b.dropLocation}
                        </div>
                        <div className="mt-muted" style={{ fontSize: 11 }}>
                          {BOOKING_STATUS_DISPLAY[b.status]} • {b.journeyDate}
                        </div>
                      </div>
                      <div style={{ textAlign: 'right' }}>
                        <div style={{ fontWeight: 800, color: 'var(--mt-gold)' }}>
                          {formatInr(effectiveFareInr(b))}
                        </div>
                        <div className="mt-cyan-text" style={{ fontSize: 10.5, fontWeight: 700, display: 'inline-flex', alignItems: 'center', gap: 3 }}>
                          <FileText size={11} />
                          <span>Invoice</span>
                        </div>
                      </div>
                    </div>
                  </button>
                ))}
              </div>
            )}
          </div>
        </div>
      )}

      {/* ASSIGN VEHICLE MODAL */}
      {assignModalBooking && (
        <div className="mt-overlay" role="dialog" aria-modal="true" data-testid="assign-cab-modal">
          <div className="mt-modal">
            <div className="mt-row" style={{ marginBottom: 10 }}>
              <h2 className="mt-heading" style={{ margin: 0, fontSize: 17 }}>
                Assign Cab to {assignModalBooking.bookingRef}
              </h2>
              <button type="button" className="mt-icon-btn" onClick={() => setAssignModalBooking(null)}>
                <X size={18} />
              </button>
            </div>
            <div className="mt-muted" style={{ marginBottom: 10 }}>
              Showing available, on-duty cabs from enabled fleet tiers ({sortedEligibleVehicles.length} eligible):
            </div>
            {sortedEligibleVehicles.length === 0 ? (
              <div className="mt-banner mt-banner-amber">
                <span>No on-duty vehicles are currently available in enabled fleet tiers.</span>
              </div>
            ) : (
              <div style={{ display: 'grid', gap: 8 }}>
                {sortedEligibleVehicles.map((v) => {
                  const isMatch =
                    v.category === SEAT_CATEGORY_META[assignModalBooking.vehicleCategory].fleetCategory;
                  return (
                    <button
                      key={v.id}
                      type="button"
                      className="mt-btn-outline"
                      style={{
                        justifyContent: 'space-between',
                        width: '100%',
                        textAlign: 'left',
                        padding: '10px 12px',
                        borderColor: isMatch ? 'rgba(0, 230, 118, 0.55)' : undefined
                      }}
                      onClick={() => {
                        const target = assignModalBooking;
                        setAssignModalBooking(null);
                        void runAction(
                          () => onAssignBooking(target, v),
                          `Assigned ${v.regNumber} (${v.driverName}) to ${target.bookingRef}.`
                        );
                      }}
                    >
                      <div>
                        <div className="mt-row-start" style={{ gap: 6 }}>
                          <strong>{v.regNumber}</strong>
                          {isMatch && (
                            <span className="mt-badge mt-badge-green" style={{ fontSize: 9.5, padding: '1px 6px' }}>
                              MATCH
                            </span>
                          )}
                        </div>
                        <div className="mt-muted" style={{ fontSize: 11.5 }}>
                          {v.modelName} ({v.driverName})
                        </div>
                        <div className="mt-muted" style={{ fontSize: 11 }}>
                          {FLEET_TIER_DISPLAY[v.fleetTier]} • {v.currentLocationName}
                        </div>
                      </div>
                      <span className="mt-gold-text" style={{ fontWeight: 800 }}>
                        {v.seatCapacity}S
                      </span>
                    </button>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      )}

      {/* COMPLETE TRIP MODAL */}
      {completeModalBooking && (
        <div className="mt-overlay" role="dialog" aria-modal="true">
          <div className="mt-modal">
            <div className="mt-row" style={{ marginBottom: 10 }}>
              <h2 className="mt-heading" style={{ margin: 0, fontSize: 17 }}>
                Complete Trip {completeModalBooking.bookingRef}
              </h2>
              <button type="button" className="mt-icon-btn" onClick={() => setCompleteModalBooking(null)}>
                <X size={18} />
              </button>
            </div>
            <div className="mt-field">
              <label className="mt-label">Final Billed Fare (₹)</label>
              <input
                className="mt-input"
                type="number"
                value={finalFareInput}
                onChange={(e) => setFinalFareInput(e.target.value)}
              />
            </div>
            <button
              type="button"
              className="mt-btn-gold"
              onClick={() => {
                const target = completeModalBooking;
                const fare = Number(finalFareInput) || effectiveFareInr(target);
                setCompleteModalBooking(null);
                void runAction(
                  () => onCompleteTrip(target, fare),
                  `Trip ${target.bookingRef} completed at ${formatInr(fare)}.`
                );
              }}
            >
              CONFIRM COMPLETION &amp; RELEASE CAB
            </button>
          </div>
        </div>
      )}

      {/* ADD VEHICLE MODAL */}
      {showAddModal && (
        <div className="mt-overlay" role="dialog" aria-modal="true" data-testid="add-vehicle-modal">
          <div className="mt-modal">
            <div className="mt-row" style={{ marginBottom: 10 }}>
              <h2 className="mt-heading" style={{ margin: 0, fontSize: 17 }}>Add New Fleet Vehicle</h2>
              <button type="button" className="mt-icon-btn" onClick={() => setShowAddModal(false)}>
                <X size={18} />
              </button>
            </div>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                void runAction(async () => {
                  await onAddVehicle({
                    regNumber: newReg,
                    modelName: newModel,
                    category: newCat,
                    fleetTier: newTier,
                    seatCapacity: Number(newSeats) || FLEET_CATEGORY_META[newCat].defaultSeats,
                    driverName: newDriver,
                    driverMobile: newMobile,
                    driverLicense: newLicense,
                    insuranceExpiry: newIns,
                    permitExpiry: newPermit,
                    fitnessExpiry: newFc,
                    nextServiceDue: newService
                  });
                  setShowAddModal(false);
                  setNewReg('TN 57 AX ');
                  setNewModel('Toyota Innova Crysta');
                  setNewDriver('');
                  setNewMobile('');
                  setNewLicense('');
                }, 'Vehicle added to Firestore fleet.');
              }}
            >
              <div className="mt-grid-2">
                <div className="mt-field">
                  <label className="mt-label">Registration No.</label>
                  <input className="mt-input" value={newReg} onChange={(e) => setNewReg(e.target.value)} placeholder="TN 57 AX 1024" required />
                </div>
                <div className="mt-field">
                  <label className="mt-label">Model Name</label>
                  <input className="mt-input" value={newModel} onChange={(e) => setNewModel(e.target.value)} placeholder="Toyota Innova Crysta" required />
                </div>
              </div>
              <div className="mt-grid-2">
                <div className="mt-field">
                  <label className="mt-label">Category</label>
                  <select
                    className="mt-select"
                    value={newCat}
                    onChange={(e) => {
                      const nextCat = e.target.value as FleetCategory;
                      setNewCat(nextCat);
                      setNewSeats(String(FLEET_CATEGORY_META[nextCat].defaultSeats));
                    }}
                  >
                    <option value="SEDAN">Sedan</option>
                    <option value="SUV_INNOVA">SUV / Innova</option>
                    <option value="TEMPO_TRAVELLER">Tempo Traveller</option>
                  </select>
                </div>
                <div className="mt-field">
                  <label className="mt-label">Fleet Tier</label>
                  <select className="mt-select" value={newTier} onChange={(e) => setNewTier(e.target.value as FleetTier)}>
                    <option value="OWN">Own Fleet</option>
                    <option value="PARTNER">Partner Fleet</option>
                    <option value="INDEPENDENT">Independent Fleet</option>
                  </select>
                </div>
              </div>
              <div className="mt-grid-2">
                <div className="mt-field">
                  <label className="mt-label">Seat Capacity</label>
                  <input className="mt-input" type="number" value={newSeats} onChange={(e) => setNewSeats(e.target.value)} />
                </div>
                <div className="mt-field">
                  <label className="mt-label">Driver License</label>
                  <input className="mt-input" value={newLicense} onChange={(e) => setNewLicense(e.target.value)} placeholder="TN57-2024001234" />
                </div>
              </div>
              <div className="mt-grid-2">
                <div className="mt-field">
                  <label className="mt-label">Driver Name</label>
                  <input className="mt-input" value={newDriver} onChange={(e) => setNewDriver(e.target.value)} required />
                </div>
                <div className="mt-field">
                  <label className="mt-label">Driver Mobile</label>
                  <input className="mt-input" type="tel" value={newMobile} onChange={(e) => setNewMobile(e.target.value)} required />
                </div>
              </div>
              <div className="mt-grid-2">
                <div className="mt-field">
                  <label className="mt-label">Insurance Expiry</label>
                  <input className="mt-input" value={newIns} onChange={(e) => setNewIns(e.target.value)} />
                </div>
                <div className="mt-field">
                  <label className="mt-label">Permit Expiry</label>
                  <input className="mt-input" value={newPermit} onChange={(e) => setNewPermit(e.target.value)} />
                </div>
                <div className="mt-field">
                  <label className="mt-label">FC Expiry</label>
                  <input className="mt-input" value={newFc} onChange={(e) => setNewFc(e.target.value)} />
                </div>
                <div className="mt-field">
                  <label className="mt-label">Next Service Due</label>
                  <input className="mt-input" value={newService} onChange={(e) => setNewService(e.target.value)} />
                </div>
              </div>
              <button type="submit" className="mt-btn-gold">ADD TO FLEET</button>
            </form>
          </div>
        </div>
      )}

      {/* EDIT VEHICLE MODAL */}
      {editVehicle && (
        <div className="mt-overlay" role="dialog" aria-modal="true" data-testid="edit-vehicle-modal">
          <div className="mt-modal">
            <div className="mt-row" style={{ marginBottom: 10 }}>
              <h2 className="mt-heading" style={{ margin: 0, fontSize: 17 }}>
                Edit {editVehicle.regNumber}
              </h2>
              <button type="button" className="mt-icon-btn" onClick={() => setEditVehicle(null)}>
                <X size={18} />
              </button>
            </div>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                const target = editVehicle;
                void runAction(async () => {
                  await onUpdateVehicleDetails(target, {
                    modelName: editModel,
                    category: editCat,
                    fleetTier: editTier,
                    seatCapacity: Number(editSeats) || 4,
                    driverName: editDriver,
                    driverMobile: editMobile,
                    driverLicense: editLicense,
                    availabilityStatus: editAvail
                  });
                  setEditVehicle(null);
                }, `Updated ${target.regNumber} details.`);
              }}
            >
              <div className="mt-field">
                <label className="mt-label">Model Name</label>
                <input className="mt-input" value={editModel} onChange={(e) => setEditModel(e.target.value)} required />
              </div>
              <div className="mt-grid-2">
                <div className="mt-field">
                  <label className="mt-label">Category</label>
                  <select className="mt-select" value={editCat} onChange={(e) => setEditCat(e.target.value as FleetCategory)}>
                    <option value="SEDAN">Sedan</option>
                    <option value="SUV_INNOVA">SUV / Innova</option>
                    <option value="TEMPO_TRAVELLER">Tempo Traveller</option>
                  </select>
                </div>
                <div className="mt-field">
                  <label className="mt-label">Fleet Tier</label>
                  <select className="mt-select" value={editTier} onChange={(e) => setEditTier(e.target.value as FleetTier)}>
                    <option value="OWN">Own Fleet</option>
                    <option value="PARTNER">Partner Fleet</option>
                    <option value="INDEPENDENT">Independent Fleet</option>
                  </select>
                </div>
              </div>
              <div className="mt-grid-2">
                <div className="mt-field">
                  <label className="mt-label">Driver Name</label>
                  <input className="mt-input" value={editDriver} onChange={(e) => setEditDriver(e.target.value)} required />
                </div>
                <div className="mt-field">
                  <label className="mt-label">Driver Mobile</label>
                  <input className="mt-input" type="tel" value={editMobile} onChange={(e) => setEditMobile(e.target.value)} required />
                </div>
              </div>
              <div className="mt-field">
                <label className="mt-label">Driver License</label>
                <input
                  className="mt-input"
                  data-testid="edit-vehicle-license-input"
                  value={editLicense}
                  onChange={(e) => setEditLicense(e.target.value)}
                  placeholder="TN57-2024001234"
                />
              </div>
              <div className="mt-grid-2">
                <div className="mt-field">
                  <label className="mt-label">Availability</label>
                  <select className="mt-select" value={editAvail} onChange={(e) => setEditAvail(e.target.value as VehicleAvailability)}>
                    <option value="AVAILABLE">Available</option>
                    <option value="ON_TRIP">On Trip</option>
                    <option value="MAINTENANCE">Service</option>
                    <option value="OFFLINE">Off Duty</option>
                  </select>
                </div>
                <div className="mt-field">
                  <label className="mt-label">Seats</label>
                  <input className="mt-input" type="number" value={editSeats} onChange={(e) => setEditSeats(e.target.value)} />
                </div>
              </div>
              <button type="submit" className="mt-btn-gold">SAVE CHANGES</button>
            </form>
          </div>
        </div>
      )}

      {/* COMPLIANCE & MAINTENANCE MODAL */}
      {complianceVehicle && (
        <div className="mt-overlay" role="dialog" aria-modal="true" data-testid="compliance-modal">
          <div className="mt-modal">
            <div className="mt-row" style={{ marginBottom: 10 }}>
              <h2 className="mt-heading" style={{ margin: 0, fontSize: 17 }}>
                Compliance • {complianceVehicle.regNumber}
              </h2>
              <button type="button" className="mt-icon-btn" onClick={() => setComplianceVehicle(null)}>
                <X size={18} />
              </button>
            </div>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                const target = complianceVehicle;
                const nextStatus: VehicleAvailability = compMaintenanceBay
                  ? 'MAINTENANCE'
                  : target.availabilityStatus === 'MAINTENANCE'
                    ? 'AVAILABLE'
                    : target.availabilityStatus;
                void runAction(async () => {
                  await onUpdateVehicleCompliance(target, {
                    insuranceExpiry: compIns,
                    permitExpiry: compPermit,
                    fitnessExpiry: compFc,
                    nextServiceDue: compService,
                    serviceAlert: compAlert,
                    availabilityStatus: nextStatus
                  });
                  setComplianceVehicle(null);
                }, `Compliance updated for ${target.regNumber}.`);
              }}
            >
              <div className="mt-grid-2">
                <div className="mt-field">
                  <label className="mt-label">Insurance Expiry</label>
                  <input className="mt-input" value={compIns} onChange={(e) => setCompIns(e.target.value)} />
                </div>
                <div className="mt-field">
                  <label className="mt-label">Permit Expiry</label>
                  <input className="mt-input" value={compPermit} onChange={(e) => setCompPermit(e.target.value)} />
                </div>
                <div className="mt-field">
                  <label className="mt-label">Fitness (FC) Expiry</label>
                  <input className="mt-input" value={compFc} onChange={(e) => setCompFc(e.target.value)} />
                </div>
                <div className="mt-field">
                  <label className="mt-label">Next Service Due</label>
                  <input className="mt-input" value={compService} onChange={(e) => setCompService(e.target.value)} />
                </div>
              </div>
              <div className="mt-row" style={{ marginBottom: 10 }}>
                <span style={{ fontSize: 13, fontWeight: 700 }}>Flag Service Alert</span>
                <label className="mt-switch">
                  <input type="checkbox" checked={compAlert} onChange={(e) => setCompAlert(e.target.checked)} />
                  <span className="mt-switch-slider" />
                </label>
              </div>
              <div className="mt-row" style={{ marginBottom: 12 }}>
                <span style={{ fontSize: 13, fontWeight: 700 }}>Under Maintenance Bay</span>
                <label className="mt-switch">
                  <input
                    type="checkbox"
                    data-testid="compliance-maintenance-toggle"
                    checked={compMaintenanceBay}
                    onChange={(e) => setCompMaintenanceBay(e.target.checked)}
                  />
                  <span className="mt-switch-slider" />
                </label>
              </div>
              <button type="submit" className="mt-btn-gold">SAVE RECORD</button>
            </form>
          </div>
        </div>
      )}

      {reportInvoiceBooking && (
        <InvoiceModal
          booking={reportInvoiceBooking}
          paymentConfig={resolvedPaymentConfig}
          paymentVerifications={resolvedVerifications}
          strings={strings}
          onClose={() => setReportInvoiceBooking(null)}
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
