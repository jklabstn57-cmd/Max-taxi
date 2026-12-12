import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  BadgeIndianRupee,
  CheckCircle2,
  Edit3,
  PhoneCall,
  Plus,
  Search,
  Share2,
  ShieldAlert,
  Sliders,
  X
} from 'lucide-react';
import {
  AddVehiclePayload,
  UpdateVehicleCompliancePayload,
  UpdateVehicleDetailsPayload
} from '../data/dataSource';
import { AppStrings } from '../i18n/strings';
import {
  Booking,
  effectiveFareInr,
  FleetCategory,
  FleetExpansionConfig,
  FleetSummaryMetrics,
  FleetTier,
  FleetVehicle,
  formatInr,
  VehicleAvailability
} from '../types/maxtrack';

interface FleetDashboardViewProps {
  summary: FleetSummaryMetrics;
  vehicles: FleetVehicle[];
  bookings: Booking[];
  expansionConfig: FleetExpansionConfig;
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
}

type FleetTab = 'DISPATCH' | 'VEHICLES' | 'CONTROL' | 'REPORTS';
type VehicleFilter = 'ALL' | 'SEDAN' | 'SUV_INNOVA' | 'TEMPO_TRAVELLER' | 'ALERTS';

export const FleetDashboardView: React.FC<FleetDashboardViewProps> = ({
  summary,
  vehicles,
  bookings,
  expansionConfig,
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
  onOpenTariffs
}) => {
  const [section, setSection] = useState<FleetTab>('DISPATCH');
  const [search, setSearch] = useState('');
  const [vehFilter, setVehFilter] = useState<VehicleFilter>('ALL');
  const [feedback, setFeedback] = useState<{ type: 'ok' | 'err'; text: string } | null>(null);

  const [assignModalBooking, setAssignModalBooking] = useState<Booking | null>(null);
  const [completeModalBooking, setCompleteModalBooking] = useState<Booking | null>(null);
  const [finalFareInput, setFinalFareInput] = useState('');
  const [showAddModal, setShowAddModal] = useState(false);
  const [editVehicle, setEditVehicle] = useState<FleetVehicle | null>(null);
  const [complianceVehicle, setComplianceVehicle] = useState<FleetVehicle | null>(null);

  // Add vehicle form state
  const [newReg, setNewReg] = useState('');
  const [newModel, setNewModel] = useState('');
  const [newCat, setNewCat] = useState<FleetCategory>('SEDAN');
  const [newTier, setNewTier] = useState<FleetTier>('OWN');
  const [newSeats, setNewSeats] = useState('4');
  const [newDriver, setNewDriver] = useState('');
  const [newMobile, setNewMobile] = useState('');
  const [newLicense, setNewLicense] = useState('');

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
  const [compAvail, setCompAvail] = useState<VehicleAvailability>('AVAILABLE');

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

  const eligibleDispatchVehicles = useMemo(() => {
    return vehicles.filter((v) => {
      const tierOn =
        v.fleetTier === 'OWN'
          ? expansionConfig.ownFleetEnabled
          : v.fleetTier === 'PARTNER'
            ? expansionConfig.partnerFleetEnabled
            : expansionConfig.independentFleetEnabled;
      return tierOn && v.onDuty && v.availabilityStatus === 'AVAILABLE';
    });
  }, [vehicles, expansionConfig]);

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
    setCompAvail(v.availabilityStatus);
  };

  const handleShareReport = async () => {
    const report = [
      'MAX TRACK CALL TAXI — OPERATIONAL FLEET REPORT (DINDIGUL)',
      `Total Vehicles   : ${summary.totalVehicles}`,
      `Available Cabs   : ${summary.availableVehicles}`,
      `On-Trip Cabs     : ${summary.vehiclesOnTrip}`,
      `Drivers On Duty  : ${summary.driversOnDuty}`,
      `Pending Bookings : ${summary.pendingBookings}`,
      `Active Trips     : ${summary.activeTrips}`,
      `Completed Trips  : ${summary.completedTrips}`,
      `Service Alerts   : ${summary.serviceAlerts}`,
      `Trip Revenue     : ${formatInr(summary.todayTripsRevenueInr)}`,
      `Fleet Ledger Rev : ${formatInr(summary.totalFleetRevenueInr)}`,
      `Expansion Tiers  : Own=${expansionConfig.ownFleetEnabled ? 'ON' : 'OFF'}, Partner=${expansionConfig.partnerFleetEnabled ? 'ON' : 'OFF'}, Independent=${expansionConfig.independentFleetEnabled ? 'ON' : 'OFF'}`
    ].join('\n');

    try {
      if (navigator.share) {
        await navigator.share({ title: 'MAX TRACK Fleet Report', text: report });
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

      {/* DISPATCH QUEUE */}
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
            dispatchQueue.map((booking) => (
              <div key={booking.id} className="mt-card" data-testid={`dispatch-card-${booking.bookingRef}`}>
                <div className="mt-row" style={{ marginBottom: 6 }}>
                  <div>
                    <strong className="mt-gold-text">{booking.bookingRef}</strong>
                    <div className="mt-muted" style={{ fontSize: 11.5 }}>
                      {booking.customerName} • {booking.customerMobile}
                    </div>
                  </div>
                  <span className={`mt-badge ${booking.status === 'PENDING' ? 'mt-badge-amber' : booking.status === 'ASSIGNED' ? 'mt-badge-cyan' : 'mt-badge-red'}`}>
                    {booking.status}
                  </span>
                </div>

                <div style={{ fontSize: 13, marginBottom: 8 }}>
                  {booking.pickupLocation} → {booking.dropLocation}
                  <div className="mt-muted" style={{ fontSize: 11.5 }}>
                    {booking.journeyDate} • {booking.pickupTime} • {booking.vehicleCategory} • Est. {formatInr(booking.estimatedFareInr)}
                  </div>
                  {booking.assignedVehicleReg && (
                    <div style={{ color: 'var(--mt-cyan)', fontSize: 12, marginTop: 3, fontWeight: 700 }}>
                      Assigned: {booking.assignedVehicleReg} ({booking.assignedDriverName})
                    </div>
                  )}
                </div>

                <div className="mt-chips-wrap">
                  {(booking.status === 'PENDING' || booking.status === 'ASSIGNED') && (
                    <button
                      type="button"
                      className="mt-btn-outline"
                      data-testid={`dispatch-assign-${booking.bookingRef}`}
                      onClick={() => setAssignModalBooking(booking)}
                    >
                      {strings.assignCabCta}
                    </button>
                  )}

                  {booking.status === 'ASSIGNED' && (
                    <button
                      type="button"
                      className="mt-btn-outline mt-btn-green"
                      data-testid={`dispatch-start-${booking.bookingRef}`}
                      onClick={() => void runAction(() => onStartTrip(booking), `Trip ${booking.bookingRef} started.`)}
                    >
                      {strings.startTripCta}
                    </button>
                  )}

                  {booking.status === 'ACTIVE' && (
                    <button
                      type="button"
                      className="mt-btn-gold"
                      style={{ width: 'auto', minHeight: 42, padding: '8px 14px' }}
                      data-testid={`dispatch-complete-${booking.bookingRef}`}
                      onClick={() => {
                        setCompleteModalBooking(booking);
                        setFinalFareInput(String(booking.estimatedFareInr));
                      }}
                    >
                      {strings.completeBillCta}
                    </button>
                  )}

                  <button
                    type="button"
                    className="mt-btn-outline mt-btn-danger"
                    onClick={() => void runAction(() => onCancelBooking(booking), `Booking ${booking.bookingRef} cancelled.`)}
                  >
                    {strings.cancelCta}
                  </button>
                </div>
              </div>
            ))
          )}
        </div>
      )}

      {/* FLEET VEHICLES (20 TN57 + ADD + EDIT + COMPLIANCE) */}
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
              <span>{strings.addVehicleCta}</span>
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

          {filteredVehicles.map((v) => (
            <div key={v.id} className="mt-card" data-testid={`vehicle-card-${v.regNumber}`}>
              <div className="mt-row" style={{ marginBottom: 6 }}>
                <div>
                  <div style={{ fontWeight: 800, color: 'var(--mt-gold)', fontSize: 15 }}>
                    {v.regNumber} • {v.modelName}
                  </div>
                  <div className="mt-muted" style={{ fontSize: 12 }}>
                    {v.driverName} • {v.driverMobile} • {v.seatCapacity} Seats • {v.fleetTier}
                  </div>
                </div>
                <span
                  className={`mt-badge ${
                    v.availabilityStatus === 'AVAILABLE'
                      ? 'mt-badge-green'
                      : v.availabilityStatus === 'ON_TRIP'
                        ? 'mt-badge-red'
                        : 'mt-badge-amber'
                  }`}
                >
                  {v.availabilityStatus}
                </span>
              </div>

              <div className="mt-muted" style={{ fontSize: 11.5, marginBottom: 8 }}>
                Ins: {v.insuranceExpiry} • Permit: {v.permitExpiry} • FC: {v.fitnessExpiry} • Service: {v.nextServiceDue}
              </div>

              {v.serviceAlert && (
                <div className="mt-banner mt-banner-amber" style={{ padding: '6px 10px' }}>
                  <span>Service / Compliance Alert Active</span>
                </div>
              )}

              <div className="mt-row" style={{ marginBottom: 8 }}>
                <span style={{ fontSize: 12.5, fontWeight: 700 }}>Driver On Duty</span>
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
                  <span>Edit Vehicle</span>
                </button>
                <button
                  type="button"
                  className="mt-btn-outline"
                  onClick={() => openCompliance(v)}
                >
                  <ShieldAlert size={13} />
                  <span>Compliance</span>
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* MASTER CONTROL: FLEET EXPANSION & TARIFF MANAGER */}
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

            <div className="mt-banner mt-banner-cyan" style={{ marginTop: 10, marginBottom: 12 }}>
              <span>Unlimited Bookings Mode: ACTIVE (No artificial booking cap)</span>
            </div>

            <button type="button" className="mt-btn-gold" onClick={onOpenTariffs}>
              <BadgeIndianRupee size={17} />
              <span>OPEN TARIFF MANAGER</span>
            </button>
          </div>
        </div>
      )}

      {/* REPORTS */}
      {section === 'REPORTS' && (
        <div>
          <div className="mt-card mt-card-gold">
            <div className="mt-section-label">ACCOUNTS &amp; OPERATIONAL SUMMARY</div>
            <div className="mt-grid-2" style={{ marginBottom: 12 }}>
              <div className="mt-kpi">
                <div className="mt-kpi-value mt-gold-text">{formatInr(summary.todayTripsRevenueInr)}</div>
                <div className="mt-kpi-label">Completed Bookings Revenue</div>
              </div>
              <div className="mt-kpi">
                <div className="mt-kpi-value mt-cyan-text">{formatInr(summary.totalFleetRevenueInr)}</div>
                <div className="mt-kpi-label">Cumulative Fleet Ledger</div>
              </div>
            </div>
            <div className="mt-muted" style={{ fontSize: 12.5, marginBottom: 12 }}>
              Completed Trips: <strong>{summary.completedTrips}</strong> • Active Trips: <strong>{summary.activeTrips}</strong> • Pending Queue: <strong>{summary.pendingBookings}</strong>
            </div>
            <button type="button" className="mt-btn-gold" onClick={() => void handleShareReport()}>
              <Share2 size={16} />
              <span>{strings.shareReportCta}</span>
            </button>
          </div>
        </div>
      )}

      {/* ASSIGN VEHICLE MODAL */}
      {assignModalBooking && (
        <div className="mt-overlay" role="dialog" aria-modal="true">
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
              Showing available, on-duty cabs from enabled fleet tiers ({eligibleDispatchVehicles.length} eligible):
            </div>
            <div style={{ display: 'grid', gap: 8 }}>
              {eligibleDispatchVehicles.map((v) => (
                <button
                  key={v.id}
                  type="button"
                  className="mt-btn-outline"
                  style={{ justifyContent: 'space-between', width: '100%' }}
                  onClick={() => {
                    const target = assignModalBooking;
                    setAssignModalBooking(null);
                    void runAction(
                      () => onAssignBooking(target, v),
                      `Assigned ${v.regNumber} (${v.driverName}) to ${target.bookingRef}.`
                    );
                  }}
                >
                  <span>
                    <strong>{v.regNumber}</strong> • {v.modelName} ({v.driverName})
                  </span>
                  <span className="mt-gold-text">{v.seatCapacity}S</span>
                </button>
              ))}
            </div>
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
                    seatCapacity: Number(newSeats) || 4,
                    driverName: newDriver,
                    driverMobile: newMobile,
                    driverLicense: newLicense,
                    insuranceExpiry: '31 Dec 2027',
                    permitExpiry: '31 Dec 2027',
                    fitnessExpiry: '31 Dec 2027',
                    nextServiceDue: '15 Jun 2027'
                  });
                  setShowAddModal(false);
                  setNewReg('');
                  setNewModel('');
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
                  <select className="mt-select" value={newCat} onChange={(e) => setNewCat(e.target.value as FleetCategory)}>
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
              <button type="submit" className="mt-btn-gold">ADD VEHICLE TO FLEET</button>
            </form>
          </div>
        </div>
      )}

      {/* EDIT VEHICLE MODAL */}
      {editVehicle && (
        <div className="mt-overlay" role="dialog" aria-modal="true">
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
              <div className="mt-grid-2">
                <div className="mt-field">
                  <label className="mt-label">Availability</label>
                  <select className="mt-select" value={editAvail} onChange={(e) => setEditAvail(e.target.value as VehicleAvailability)}>
                    <option value="AVAILABLE">Available</option>
                    <option value="ON_TRIP">On Trip</option>
                    <option value="MAINTENANCE">Maintenance</option>
                    <option value="OFFLINE">Offline</option>
                  </select>
                </div>
                <div className="mt-field">
                  <label className="mt-label">Seats</label>
                  <input className="mt-input" type="number" value={editSeats} onChange={(e) => setEditSeats(e.target.value)} />
                </div>
              </div>
              <button type="submit" className="mt-btn-gold">SAVE VEHICLE CHANGES</button>
            </form>
          </div>
        </div>
      )}

      {/* COMPLIANCE MODAL */}
      {complianceVehicle && (
        <div className="mt-overlay" role="dialog" aria-modal="true">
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
                void runAction(async () => {
                  await onUpdateVehicleCompliance(target, {
                    insuranceExpiry: compIns,
                    permitExpiry: compPermit,
                    fitnessExpiry: compFc,
                    nextServiceDue: compService,
                    serviceAlert: compAlert,
                    availabilityStatus: compAvail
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
              <div className="mt-row" style={{ marginBottom: 12 }}>
                <span style={{ fontSize: 13, fontWeight: 700 }}>Flag Service Alert</span>
                <label className="mt-switch">
                  <input type="checkbox" checked={compAlert} onChange={(e) => setCompAlert(e.target.checked)} />
                  <span className="mt-switch-slider" />
                </label>
              </div>
              <button type="submit" className="mt-btn-gold">SAVE COMPLIANCE</button>
            </form>
          </div>
        </div>
      )}
    </section>
  );
};
