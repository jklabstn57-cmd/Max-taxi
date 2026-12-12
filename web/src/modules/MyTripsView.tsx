import React, { useMemo, useState } from 'react';
import {
  Briefcase,
  CarTaxiFront,
  FileText,
  KeyRound,
  MessageCircle,
  Navigation,
  PhoneCall,
  RotateCcw,
  Shield,
  User,
  XCircle
} from 'lucide-react';
import { InvoiceModal } from '../components/InvoiceModal';
import { OsmLiveMap } from '../components/OsmLiveMap';
import { WhatsAppDispatchModal } from '../components/WhatsAppDispatchModal';
import { AppStrings } from '../i18n/strings';
import {
  Booking,
  effectiveFareInr,
  FleetVehicle,
  formatInr,
  SEAT_CATEGORY_META,
  TariffPlan,
  TRIP_TYPE_META,
  UserProfileRecord
} from '../types/maxtrack';
import {
  deriveRideStartOtp,
  DriverOdometerMeta,
  MyTripsRoleTab,
  selectPassengerOwnBookings
} from '../utils/myTripsAnalytics';
import {
  BookingPaymentVerificationRecord,
  getActiveOwnerPaymentConfig,
  loadBookingPaymentVerifications,
  OwnerPaymentMasterConfig,
  parseAdvancePaymentInfo
} from '../utils/ownerPaymentMaster';
import { DriverTripsPanel, ManagementTripsPanel } from './MyTripsRolePanels';

interface MyTripsViewProps {
  bookings: Booking[];
  vehicles?: FleetVehicle[];
  tariffs?: TariffPlan[];
  profiles?: UserProfileRecord[];
  paymentConfig?: OwnerPaymentMasterConfig;
  paymentVerifications?: Record<string, BookingPaymentVerificationRecord>;
  selectedDriverVehicleId?: string;
  onSelectDriverVehicle?: (vehicleId: string) => void;
  strings: AppStrings;
  onTrackBooking: (booking: Booking) => void;
  onCancelBooking: (booking: Booking) => Promise<void>;
  onStartTrip?: (booking: Booking) => Promise<void>;
  onCompleteTrip?: (booking: Booking, finalFareInr: number) => Promise<void>;
  onVerifyBookingAdvance?: (bookingRef: string, advanceAmountInr: number, utrRef?: string) => void;
  onBookNow: () => void;
  onRebookRoute?: (pickup: string, drop: string, passengers: number) => void;
}

export const MyTripsView: React.FC<MyTripsViewProps> = ({
  bookings,
  vehicles = [],
  tariffs = [],
  profiles = [],
  paymentConfig,
  paymentVerifications,
  selectedDriverVehicleId = 'veh_tn57_01',
  onSelectDriverVehicle,
  strings,
  onTrackBooking,
  onCancelBooking,
  onStartTrip,
  onCompleteTrip,
  onVerifyBookingAdvance,
  onBookNow,
  onRebookRoute
}) => {
  const isTa = strings.language === 'ta';
  const resolvedPaymentConfig = paymentConfig ?? getActiveOwnerPaymentConfig();
  const resolvedVerifications = paymentVerifications ?? loadBookingPaymentVerifications();
  const [roleTab, setRoleTab] = useState<MyTripsRoleTab>('PASSENGER');
  const [localDriverVehId, setLocalDriverVehId] = useState(selectedDriverVehicleId);
  const [odometerMap, setOdometerMap] = useState<Record<string, DriverOdometerMeta>>({});
  const [invoiceBooking, setInvoiceBooking] = useState<Booking | null>(null);
  const [whatsAppBooking, setWhatsAppBooking] = useState<Booking | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  const effectiveDriverVehId = onSelectDriverVehicle ? selectedDriverVehicleId : localDriverVehId;
  const handleSelectDriverVeh = (id: string) => {
    setLocalDriverVehId(id);
    onSelectDriverVehicle?.(id);
  };

  // Concept 1: Strictly Passenger's Own Bookings (zero fleet/company/other-driver financials)
  const passengerScope = useMemo(
    () => selectPassengerOwnBookings(bookings, profiles),
    [bookings, profiles]
  );

  const activePassengerRide = useMemo(
    () =>
      passengerScope.ownBookings.find((b) => b.status === 'ACTIVE') ??
      passengerScope.ownBookings.find((b) => b.status === 'ASSIGNED') ??
      null,
    [passengerScope.ownBookings]
  );

  const lastCompletedPassengerTrip = useMemo(
    () =>
      passengerScope.ownBookings.find((b) => b.status === 'COMPLETED') ??
      bookings.find((b) => b.status === 'COMPLETED') ??
      null,
    [passengerScope.ownBookings, bookings]
  );

  const activeRideVehicle = useMemo(() => {
    if (!activePassengerRide) return null;
    return (
      vehicles.find(
        (v) =>
          v.id === activePassengerRide.assignedVehicleId ||
          v.regNumber === activePassengerRide.assignedVehicleReg
      ) ?? null
    );
  }, [activePassengerRide, vehicles]);

  const statusMeta = (status: Booking['status']): { label: string; cls: string } => {
    switch (status) {
      case 'PENDING': return { label: strings.statusPending, cls: 'mt-badge-amber' };
      case 'ASSIGNED': return { label: strings.statusAssigned, cls: 'mt-badge-cyan' };
      case 'ACTIVE': return { label: strings.statusActive, cls: 'mt-badge-red' };
      case 'COMPLETED': return { label: strings.statusCompleted, cls: 'mt-badge-green' };
      case 'CANCELLED': return { label: strings.statusCancelled, cls: 'mt-badge-red' };
    }
  };

  return (
    <section data-testid="my-trips-screen">
      {/* Sleek Top Role Switcher Bar: [ Passenger ] | [ Driver ] | [ Management ] */}
      <div
        className="mt-role-switcher"
        role="tablist"
        aria-label="My Trips Role View Switcher"
        data-testid="my-trips-role-switcher"
      >
        <button
          type="button"
          role="tab"
          aria-selected={roleTab === 'PASSENGER'}
          className={`mt-role-tab ${roleTab === 'PASSENGER' ? 'active' : ''}`}
          onClick={() => setRoleTab('PASSENGER')}
          data-testid="role-switch-passenger"
        >
          <User size={14} />
          <span>{isTa ? 'பயணி' : 'Passenger'}</span>
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={roleTab === 'DRIVER'}
          className={`mt-role-tab ${roleTab === 'DRIVER' ? 'active' : ''}`}
          onClick={() => setRoleTab('DRIVER')}
          data-testid="role-switch-driver"
        >
          <CarTaxiFront size={14} />
          <span>{isTa ? 'ஓட்டுநர்' : 'Driver'}</span>
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={roleTab === 'MANAGEMENT'}
          className={`mt-role-tab ${roleTab === 'MANAGEMENT' ? 'active' : ''}`}
          onClick={() => setRoleTab('MANAGEMENT')}
          data-testid="role-switch-management"
        >
          <Shield size={14} />
          <span>{isTa ? 'நிர்வாகம்' : 'Management'}</span>
        </button>
      </div>

      {actionError && <div className="mt-banner mt-banner-red">{actionError}</div>}

      {/* ================================================================== */}
      {/* CONCEPT 1 — PASSENGER VIEW (Strictly Passenger Data Only)          */}
      {/* ================================================================== */}
      {roleTab === 'PASSENGER' && (
        <div data-testid="passenger-trips-view">
          {/* Top Hero Card: Active Ride (Live Mini Map + Cab/Driver + 4-Digit OTP) OR Last Completed Trip + Re-Book */}
          {activePassengerRide ? (() => {
            const activePay = parseAdvancePaymentInfo(
              activePassengerRide,
              resolvedPaymentConfig,
              resolvedVerifications
            );
            const activeBalance =
              activePay.status === 'PAID'
                ? activePay.balanceAfterRideInr
                : effectiveFareInr(activePassengerRide);
            return (
            <div className="mt-card mt-card-gold" data-testid="passenger-active-ride-card">
              <div className="mt-row" style={{ marginBottom: 8 }}>
                <div>
                  <div className="mt-section-label" style={{ marginBottom: 2 }}>
                    {isTa ? 'உங்கள் நேரடி பயணம்' : 'YOUR ACTIVE RIDE'}
                  </div>
                  <div style={{ fontWeight: 800, fontSize: 14, color: '#ffffff' }}>
                    {activePassengerRide.pickupLocation} ➔ {activePassengerRide.dropLocation}
                  </div>
                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6, marginTop: 4, alignItems: 'center' }}>
                    <span
                      className={`mt-badge ${activePay.status === 'PAID' ? 'mt-badge-green' : 'mt-badge-amber'}`}
                      data-testid="passenger-active-payment-badge"
                    >
                      {activePay.status === 'PAID'
                        ? `ADVANCE PAID ✔ (${formatInr(activePay.advanceAmountInr)})`
                        : `PAYMENT PENDING (${formatInr(activePay.advanceAmountInr)})`}
                    </span>
                    <span style={{ fontSize: 11, color: '#00e5ff', fontWeight: 700 }}>
                      {isTa ? 'மீதி:' : 'Balance:'} {formatInr(activeBalance)}
                    </span>
                  </div>
                </div>
                <div className="mt-ride-otp-pill" data-testid="passenger-ride-otp">
                  <KeyRound size={13} />
                  <span>OTP {deriveRideStartOtp(activePassengerRide.bookingRef)}</span>
                </div>
              </div>

              {/* Compact Live Mini Map */}
              <div className="mt-mini-map-wrap" style={{ marginBottom: 10 }} data-testid="passenger-mini-map">
                <OsmLiveMap
                  vehicles={activeRideVehicle ? [activeRideVehicle] : vehicles.slice(0, 1)}
                  selectedVehicleId={activeRideVehicle?.id ?? null}
                  activeBooking={activePassengerRide}
                  isTamil={isTa}
                  onSelectVehicle={() => {}}
                />
              </div>

              {/* Driver & Cab Strip */}
              <div
                className="mt-row"
                style={{
                  padding: '9px 11px',
                  borderRadius: 12,
                  background: 'rgba(3,11,38,0.8)',
                  border: '1px solid rgba(0,229,255,0.3)',
                  marginBottom: 10
                }}
              >
                <div className="mt-row-start" style={{ gap: 9, minWidth: 0 }}>
                  <CarTaxiFront size={20} color="#ffc107" />
                  <div style={{ minWidth: 0 }}>
                    <div style={{ fontWeight: 800, fontSize: 13.5, color: '#ffffff' }}>
                      {activeRideVehicle?.modelName ?? SEAT_CATEGORY_META[activePassengerRide.vehicleCategory].fleetLabel} •{' '}
                      <span className="mt-gold-text">{activePassengerRide.assignedVehicleReg || 'TN 57'}</span>
                    </div>
                    <div className="mt-muted" style={{ fontSize: 11.5 }}>
                      {activePassengerRide.assignedDriverName} • {activePassengerRide.assignedDriverMobile} • ETA {activePassengerRide.etaMinutes} min
                    </div>
                  </div>
                </div>
                {activePassengerRide.assignedDriverMobile && (
                  <a
                    href={`tel:${activePassengerRide.assignedDriverMobile}`}
                    aria-label={`Call driver ${activePassengerRide.assignedDriverName}`}
                    style={{
                      width: 38,
                      height: 38,
                      borderRadius: '50%',
                      background: 'var(--mt-green)',
                      color: '#030B26',
                      display: 'inline-flex',
                      alignItems: 'center',
                      justifyContent: 'center',
                      flexShrink: 0
                    }}
                  >
                    <PhoneCall size={17} />
                  </a>
                )}
              </div>

              <div className="mt-grid-2" style={{ gap: 8 }}>
                <button
                  type="button"
                  className="mt-btn-gold"
                  style={{ minHeight: 42, fontSize: 12 }}
                  onClick={() => onTrackBooking(activePassengerRide)}
                >
                  <Navigation size={14} />
                  <span>{strings.liveTrackCta}</span>
                </button>
                <button
                  type="button"
                  className="mt-btn-outline mt-btn-whatsapp"
                  style={{ minHeight: 42, fontSize: 12 }}
                  onClick={() => setWhatsAppBooking(activePassengerRide)}
                >
                  <MessageCircle size={14} />
                  <span>{isTa ? 'ரசீது பகிர்' : 'Share Ride'}</span>
                </button>
              </div>
            </div>
            );
          })() : (
            <div className="mt-card mt-card-gold" data-testid="passenger-last-completed-card">
              <div className="mt-row" style={{ marginBottom: 6 }}>
                <span className="mt-section-label" style={{ marginBottom: 0 }}>
                  {isTa ? 'கடைசியாக முடிந்த பயணம்' : 'LAST COMPLETED TRIP'}
                </span>
                <span className="mt-badge mt-badge-green">
                  {lastCompletedPassengerTrip ? (isTa ? 'முடிந்தது' : 'COMPLETED') : isTa ? 'தயார்' : 'READY'}
                </span>
              </div>

              {lastCompletedPassengerTrip ? (
                <>
                  <div style={{ fontWeight: 800, fontSize: 14.5, color: '#ffffff', marginBottom: 3 }}>
                    {lastCompletedPassengerTrip.pickupLocation} ➔ {lastCompletedPassengerTrip.dropLocation}
                  </div>
                  <div className="mt-row" style={{ fontSize: 11.5, color: '#a7bce2', marginBottom: 12 }}>
                    <span>
                      {lastCompletedPassengerTrip.journeyDate} • {lastCompletedPassengerTrip.assignedVehicleReg || 'MAX TRACK Cab'}
                    </span>
                    <strong className="mt-gold-text" style={{ fontSize: 14 }}>
                      {formatInr(effectiveFareInr(lastCompletedPassengerTrip))}
                    </strong>
                  </div>
                  <button
                    type="button"
                    className="mt-btn-gold"
                    onClick={() => {
                      if (onRebookRoute) {
                        onRebookRoute(
                          lastCompletedPassengerTrip.pickupLocation,
                          lastCompletedPassengerTrip.dropLocation,
                          lastCompletedPassengerTrip.passengerCount
                        );
                      } else {
                        onBookNow();
                      }
                    }}
                    data-testid="passenger-rebook-btn"
                  >
                    <RotateCcw size={15} />
                    <span>{isTa ? 'மீண்டும் முன்பதிவு செய் (Re-Book)' : 'BOOK AGAIN / RE-BOOK'}</span>
                  </button>
                </>
              ) : (
                <>
                  <div style={{ fontWeight: 800, fontSize: 14.5, color: '#ffffff', marginBottom: 4 }}>
                    {isTa ? 'திண்டுக்கல்லில் உங்கள் அடுத்த பயணத்திற்கு தயார்' : 'Ready for your next Dindigul ride'}
                  </div>
                  <div className="mt-muted" style={{ fontSize: 12, marginBottom: 12 }}>
                    {isTa
                      ? '24x7 உடனடி கால் டாக்ஸி • பழனி, கொடைக்கானல் & மதுரை விமான நிலையம்'
                      : '24x7 instant call taxi for Dindigul, Palani, Kodaikanal & Madurai Airport.'}
                  </div>
                  <button
                    type="button"
                    className="mt-btn-gold"
                    onClick={onBookNow}
                    data-testid="passenger-rebook-btn"
                  >
                    <RotateCcw size={15} />
                    <span>{isTa ? 'மீண்டும் முன்பதிவு செய் (Re-Book)' : 'BOOK AGAIN / RE-BOOK'}</span>
                  </button>
                </>
              )}
            </div>
          )}

          {/* Bottom Section: Clean "My Trip History" (Strictly Passenger's Own Bookings) */}
          <div className="mt-row" style={{ margin: '12px 2px 8px' }}>
            <div className="mt-row-start" style={{ gap: 6 }}>
              <Briefcase size={14} color="#ffc107" />
              <h2 className="mt-heading" style={{ fontSize: 15, margin: 0 }}>
                {isTa ? 'என் பயண வரலாறு' : 'My Trip History'} ({passengerScope.ownBookings.length})
              </h2>
            </div>
            <span style={{ fontSize: 11, color: '#a7bce2' }}>{passengerScope.passengerLabel}</span>
          </div>

          {passengerScope.ownBookings.length === 0 ? (
            <div className="mt-card" style={{ textAlign: 'center', padding: '20px 14px' }}>
              <div className="mt-muted" style={{ fontSize: 12.5, marginBottom: 10 }}>
                {strings.noTripsSubtitle}
              </div>
              <button type="button" className="mt-btn-gold" onClick={onBookNow}>
                {strings.bookACabCta}
              </button>
            </div>
          ) : (
            passengerScope.ownBookings.map((booking) => {
              const st = statusMeta(booking.status);
              const canCancel = booking.status === 'PENDING' || booking.status === 'ASSIGNED';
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
                <article
                  key={booking.id}
                  className="mt-card"
                  data-testid={`trip-card-${booking.bookingRef}`}
                >
                  <div className="mt-row" style={{ marginBottom: 8 }}>
                    <div>
                      <div style={{ fontWeight: 800, color: 'var(--mt-gold)', fontSize: 14 }}>
                        {booking.bookingRef}
                      </div>
                      <div className="mt-muted" style={{ fontSize: 11 }}>
                        {booking.journeyDate} • {booking.pickupTime} • {TRIP_TYPE_META[booking.tripType].shortLabel}
                      </div>
                    </div>
                    <div style={{ textAlign: 'right' }}>
                      <span className={`mt-badge ${st.cls}`}>{st.label}</span>
                      <div style={{ fontWeight: 800, fontSize: 15.5, color: 'var(--mt-gold)', marginTop: 3 }}>
                        {formatInr(effectiveFareInr(booking))}
                      </div>
                    </div>
                  </div>

                  <div style={{ fontSize: 13, fontWeight: 700, color: '#ffffff', marginBottom: 6 }}>
                    {booking.pickupLocation} ➔ {booking.dropLocation}
                  </div>

                  <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, alignItems: 'center', marginBottom: 10 }}>
                    <span
                      className={`mt-badge ${payInfo.status === 'PAID' ? 'mt-badge-green' : 'mt-badge-amber'}`}
                      data-testid={`trip-payment-badge-${booking.bookingRef}`}
                    >
                      {payInfo.status === 'PAID'
                        ? `ADVANCE PAID ✔ (${formatInr(payInfo.advanceAmountInr)})`
                        : `PAYMENT PENDING (${formatInr(payInfo.advanceAmountInr)})`}
                    </span>
                    <span style={{ fontSize: 11.5, color: '#a7bce2' }}>
                      {isTa ? 'மீதி:' : 'Balance:'} <strong className="mt-cyan-text">{formatInr(balanceDue)}</strong>
                    </span>
                  </div>

                  <div className="mt-chips-wrap">
                    <button
                      type="button"
                      className="mt-btn-outline"
                      data-testid={`trip-invoice-${booking.bookingRef}`}
                      onClick={() => setInvoiceBooking(booking)}
                    >
                      <FileText size={14} />
                      <span>{isTa ? 'ரசீது PDF' : 'Invoice PDF'}</span>
                    </button>

                    {booking.status !== 'CANCELLED' && (
                      <button
                        type="button"
                        className="mt-btn-outline mt-btn-whatsapp"
                        data-testid={`trip-whatsapp-${booking.bookingRef}`}
                        onClick={() => setWhatsAppBooking(booking)}
                      >
                        <MessageCircle size={14} />
                        <span>{isTa ? 'WhatsApp ரசீது' : 'WhatsApp Receipt'}</span>
                      </button>
                    )}

                    {canCancel && (
                      <button
                        type="button"
                        className="mt-btn-outline mt-btn-danger"
                        onClick={async () => {
                          setActionError(null);
                          try {
                            await onCancelBooking(booking);
                          } catch (err) {
                            setActionError(err instanceof Error ? err.message : 'Unable to cancel booking.');
                          }
                        }}
                      >
                        <XCircle size={14} />
                        <span>{strings.cancelCta}</span>
                      </button>
                    )}
                  </div>
                </article>
              );
            })
          )}
        </div>
      )}

      {/* ================================================================== */}
      {/* CONCEPT 2 — DRIVER VIEW (Daily Duty & A-to-Z Trip Log)             */}
      {/* ================================================================== */}
      {roleTab === 'DRIVER' && (
        <DriverTripsPanel
          strings={strings}
          vehicles={vehicles}
          bookings={bookings}
          tariffs={tariffs}
          paymentConfig={resolvedPaymentConfig}
          paymentVerifications={resolvedVerifications}
          selectedDriverVehicleId={effectiveDriverVehId}
          onSelectDriverVehicle={handleSelectDriverVeh}
          odometerMap={odometerMap}
          onUpdateOdometer={(bookingId, meta) =>
            setOdometerMap((prev) => ({ ...prev, [bookingId]: meta }))
          }
          onStartTrip={onStartTrip}
          onCompleteTrip={onCompleteTrip}
          onVerifyBookingAdvance={onVerifyBookingAdvance}
          onOpenInvoice={setInvoiceBooking}
        />
      )}

      {/* ================================================================== */}
      {/* CONCEPT 3 — MANAGEMENT VIEW (Owner & Manager Full Fleet Ops)       */}
      {/* ================================================================== */}
      {roleTab === 'MANAGEMENT' && (
        <ManagementTripsPanel
          strings={strings}
          vehicles={vehicles}
          bookings={bookings}
          odometerMap={odometerMap}
          onOpenInvoice={setInvoiceBooking}
          onOpenWhatsApp={setWhatsAppBooking}
        />
      )}

      {invoiceBooking && (
        <InvoiceModal
          booking={invoiceBooking}
          tariffs={tariffs}
          paymentConfig={resolvedPaymentConfig}
          paymentVerifications={resolvedVerifications}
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
