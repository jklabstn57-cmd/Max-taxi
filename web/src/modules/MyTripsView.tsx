import React, { useMemo, useState } from 'react';
import { CarTaxiFront, FileText, MessageCircle, Navigation, PhoneCall, XCircle } from 'lucide-react';
import { InvoiceModal } from '../components/InvoiceModal';
import { WhatsAppDispatchModal } from '../components/WhatsAppDispatchModal';
import { AppStrings } from '../i18n/strings';
import {
  Booking,
  effectiveFareInr,
  FleetVehicle,
  formatInr,
  SEAT_CATEGORY_META,
  TRIP_TYPE_META
} from '../types/maxtrack';

type TripFilter = 'ALL' | 'UPCOMING' | 'ACTIVE' | 'COMPLETED' | 'CANCELLED';

interface MyTripsViewProps {
  bookings: Booking[];
  vehicles?: FleetVehicle[];
  strings: AppStrings;
  onTrackBooking: (booking: Booking) => void;
  onCancelBooking: (booking: Booking) => Promise<void>;
  onBookNow: () => void;
}

export const MyTripsView: React.FC<MyTripsViewProps> = ({
  bookings,
  vehicles = [],
  strings,
  onTrackBooking,
  onCancelBooking,
  onBookNow
}) => {
  const [filter, setFilter] = useState<TripFilter>('ALL');
  const [invoiceBooking, setInvoiceBooking] = useState<Booking | null>(null);
  const [whatsAppBooking, setWhatsAppBooking] = useState<Booking | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  const filtered = useMemo(() => {
    return bookings.filter((b) => {
      switch (filter) {
        case 'ALL': return true;
        case 'UPCOMING': return b.status === 'PENDING' || b.status === 'ASSIGNED';
        case 'ACTIVE': return b.status === 'ACTIVE';
        case 'COMPLETED': return b.status === 'COMPLETED';
        case 'CANCELLED': return b.status === 'CANCELLED';
      }
    });
  }, [bookings, filter]);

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
      <div className="mt-card mt-card-gold">
        <div className="mt-section-label">{strings.tripsHeaderSubtitle}</div>
        <h1 className="mt-heading" style={{ marginBottom: 10 }}>
          {strings.tripsHeaderTitle} ({bookings.length})
        </h1>

        <div className="mt-hscroll">
          {(
            [
              { id: 'ALL', label: strings.filterAll },
              { id: 'UPCOMING', label: strings.filterUpcoming },
              { id: 'ACTIVE', label: strings.filterActive },
              { id: 'COMPLETED', label: strings.filterCompleted },
              { id: 'CANCELLED', label: strings.filterCancelled }
            ] as { id: TripFilter; label: string }[]
          ).map((f) => (
            <button
              key={f.id}
              type="button"
              className={`mt-chip ${filter === f.id ? 'active' : ''}`}
              style={{ flexShrink: 0 }}
              data-testid={`trips-filter-${f.id.toLowerCase()}`}
              onClick={() => setFilter(f.id)}
            >
              {f.label}
            </button>
          ))}
        </div>
      </div>

      {actionError && <div className="mt-banner mt-banner-red">{actionError}</div>}

      {filtered.length === 0 ? (
        <div className="mt-card" style={{ textAlign: 'center', padding: '28px 16px' }}>
          <h2 className="mt-heading" style={{ fontSize: 17 }}>{strings.noTripsTitle}</h2>
          <p className="mt-muted" style={{ marginBottom: 14 }}>{strings.noTripsSubtitle}</p>
          <button type="button" className="mt-btn-gold" onClick={onBookNow}>
            {strings.bookACabCta}
          </button>
        </div>
      ) : (
        filtered.map((booking) => {
          const st = statusMeta(booking.status);
          const canCancel = booking.status === 'PENDING' || booking.status === 'ASSIGNED';
          return (
            <article key={booking.id} className="mt-card" data-testid={`trip-card-${booking.bookingRef}`}>
              <div className="mt-row" style={{ marginBottom: 10 }}>
                <div>
                  <div style={{ fontWeight: 800, color: 'var(--mt-gold)', fontSize: 15 }}>
                    {booking.bookingRef}
                  </div>
                  <div className="mt-muted" style={{ fontSize: 11.5 }}>
                    {TRIP_TYPE_META[booking.tripType].displayName} • {SEAT_CATEGORY_META[booking.vehicleCategory].displayName}
                  </div>
                </div>
                <span className={`mt-badge ${st.cls}`}>{st.label}</span>
              </div>

              {/* Vertical Green -> Cyan -> Gold route connector + Fare */}
              <div className="mt-row" style={{ alignItems: 'flex-start', marginBottom: 10 }}>
                <div style={{ display: 'flex', gap: 10, flex: 1, minWidth: 0 }}>
                  <div
                    style={{
                      display: 'flex',
                      flexDirection: 'column',
                      alignItems: 'center',
                      paddingTop: 5
                    }}
                  >
                    <span
                      style={{
                        width: 9,
                        height: 9,
                        borderRadius: '50%',
                        background: '#00E676',
                        display: 'block'
                      }}
                    />
                    <span
                      style={{
                        width: 2,
                        height: 20,
                        background: 'rgba(0, 229, 255, 0.5)',
                        display: 'block'
                      }}
                    />
                    <span
                      style={{
                        width: 9,
                        height: 9,
                        borderRadius: '50%',
                        background: '#FFC107',
                        display: 'block'
                      }}
                    />
                  </div>
                  <div style={{ display: 'grid', gap: 6, fontSize: 13.5, minWidth: 0 }}>
                    <div style={{ fontWeight: 700, color: '#ffffff' }}>{booking.pickupLocation}</div>
                    <div style={{ fontWeight: 700, color: 'var(--mt-offwhite)' }}>{booking.dropLocation}</div>
                  </div>
                </div>

                <div style={{ textAlign: 'right', flexShrink: 0 }}>
                  <div style={{ fontWeight: 800, fontSize: 17, color: 'var(--mt-gold)' }}>
                    {formatInr(effectiveFareInr(booking))}
                  </div>
                  <div className="mt-muted" style={{ fontSize: 11 }}>
                    {Math.floor(booking.estimatedDistanceKm)} km
                  </div>
                </div>
              </div>

              <div className="mt-row" style={{ fontSize: 12, color: 'var(--mt-silver)', marginBottom: 10 }}>
                <span>{booking.journeyDate} • {booking.pickupTime}</span>
                <span>{booking.customerName} ({booking.passengerCount} Pax)</span>
              </div>

              {/* Active Trip Progress Bar */}
              {booking.status === 'ACTIVE' && (
                <div style={{ marginBottom: 10 }} data-testid={`trip-progress-${booking.bookingRef}`}>
                  <div className="mt-row" style={{ fontSize: 11.5, marginBottom: 5 }}>
                    <strong className="mt-gold-text">Trip Progress: {booking.progressPercent}%</strong>
                    <span className="mt-cyan-text">ETA {booking.etaMinutes} mins</span>
                  </div>
                  <div className="mt-progress-track">
                    <div
                      className="mt-progress-fill"
                      style={{ width: `${Math.min(100, Math.max(0, booking.progressPercent))}%` }}
                    />
                  </div>
                </div>
              )}

              {/* Assigned Vehicle Card */}
              {booking.assignedVehicleReg && (
                <div
                  className="mt-row"
                  style={{
                    padding: '9px 11px',
                    borderRadius: 12,
                    background: 'rgba(3,11,38,0.72)',
                    border: '1px solid rgba(0,229,255,0.28)',
                    marginBottom: 10
                  }}
                >
                  <div className="mt-row-start" style={{ gap: 10, minWidth: 0 }}>
                    <CarTaxiFront size={20} color="#00E5FF" style={{ flexShrink: 0 }} />
                    <div style={{ minWidth: 0 }}>
                      <div style={{ fontWeight: 800, fontSize: 13.5, color: '#ffffff' }}>
                        {booking.assignedVehicleReg}
                      </div>
                      <div className="mt-muted" style={{ fontSize: 11.5 }}>
                        {booking.assignedDriverName} • {booking.assignedDriverMobile}
                      </div>
                    </div>
                  </div>
                  {booking.assignedDriverMobile && (
                    <a
                      href={`tel:${booking.assignedDriverMobile}`}
                      aria-label={`Call driver ${booking.assignedDriverName}`}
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
              )}

              <div className="mt-chips-wrap">
                {(booking.status === 'ASSIGNED' || booking.status === 'ACTIVE') && (
                  <button
                    type="button"
                    className="mt-btn-outline"
                    onClick={() => onTrackBooking(booking)}
                  >
                    <Navigation size={14} />
                    <span>{strings.liveTrackCta}</span>
                  </button>
                )}

                <button
                  type="button"
                  className="mt-btn-outline"
                  data-testid={`trip-invoice-${booking.bookingRef}`}
                  onClick={() => setInvoiceBooking(booking)}
                >
                  <FileText size={14} />
                  <span>{strings.invoiceCta}</span>
                </button>

                {booking.status !== 'CANCELLED' && (
                  <button
                    type="button"
                    className="mt-btn-outline mt-btn-whatsapp"
                    data-testid={`trip-whatsapp-${booking.bookingRef}`}
                    onClick={() => setWhatsAppBooking(booking)}
                  >
                    <MessageCircle size={14} />
                    <span>{strings.whatsappCardCta}</span>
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

      {invoiceBooking && (
        <InvoiceModal
          booking={invoiceBooking}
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
