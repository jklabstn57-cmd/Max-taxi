import React, { useMemo, useState } from 'react';
import { FileText, Navigation, PhoneCall, XCircle } from 'lucide-react';
import { InvoiceModal } from '../components/InvoiceModal';
import { AppStrings } from '../i18n/strings';
import { Booking, effectiveFareInr, formatInr, SEAT_CATEGORY_META } from '../types/maxtrack';

type TripFilter = 'ALL' | 'UPCOMING' | 'ACTIVE' | 'COMPLETED' | 'CANCELLED';

interface MyTripsViewProps {
  bookings: Booking[];
  strings: AppStrings;
  onTrackBooking: (booking: Booking) => void;
  onCancelBooking: (booking: Booking) => Promise<void>;
  onBookNow: () => void;
}

export const MyTripsView: React.FC<MyTripsViewProps> = ({
  bookings,
  strings,
  onTrackBooking,
  onCancelBooking,
  onBookNow
}) => {
  const [filter, setFilter] = useState<TripFilter>('ALL');
  const [invoiceBooking, setInvoiceBooking] = useState<Booking | null>(null);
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
        <div className="mt-row">
          <div>
            <div className="mt-section-label">{strings.tripsHeaderSubtitle}</div>
            <h1 className="mt-heading" style={{ marginBottom: 0 }}>{strings.tripsHeaderTitle}</h1>
          </div>
          <span className="mt-badge mt-badge-cyan">{bookings.length}</span>
        </div>

        <div className="mt-chips-wrap" style={{ marginTop: 12 }}>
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
              <div className="mt-row" style={{ marginBottom: 8 }}>
                <div>
                  <div style={{ fontWeight: 800, color: 'var(--mt-gold)', fontSize: 15 }}>
                    {booking.bookingRef}
                  </div>
                  <div className="mt-muted" style={{ fontSize: 11.5 }}>
                    {booking.journeyDate} • {booking.pickupTime} • {booking.tripType}
                  </div>
                </div>
                <span className={`mt-badge ${st.cls}`}>{st.label}</span>
              </div>

              <div style={{ display: 'grid', gap: 4, fontSize: 13, marginBottom: 10 }}>
                <div>
                  <span style={{ color: '#00E676', fontWeight: 800 }}>FROM: </span>
                  <span>{booking.pickupLocation}</span>
                </div>
                <div>
                  <span style={{ color: '#FFC107', fontWeight: 800 }}>TO: </span>
                  <span>{booking.dropLocation}</span>
                </div>
              </div>

              <div
                style={{
                  padding: '9px 11px',
                  borderRadius: 12,
                  background: 'rgba(3,11,38,0.68)',
                  border: '1px solid rgba(0,229,255,0.2)',
                  marginBottom: 10,
                  fontSize: 12.5
                }}
              >
                <div className="mt-row">
                  <span>
                    {booking.customerName} ({booking.customerMobile})
                  </span>
                  <strong style={{ color: 'var(--mt-gold)', fontSize: 15 }}>
                    {formatInr(effectiveFareInr(booking))}
                  </strong>
                </div>
                <div className="mt-muted" style={{ fontSize: 11.5, marginTop: 4 }}>
                  {SEAT_CATEGORY_META[booking.vehicleCategory].displayName} •{' '}
                  {booking.assignedVehicleReg
                    ? `${booking.assignedVehicleReg} • Driver: ${booking.assignedDriverName}`
                    : 'Awaiting Fleet Dispatch assignment'}
                </div>
              </div>

              <div className="mt-chips-wrap">
                {booking.assignedDriverMobile && (
                  <a href={`tel:${booking.assignedDriverMobile}`} className="mt-btn-outline mt-btn-green">
                    <PhoneCall size={14} />
                    <span>{strings.callDriverCta}</span>
                  </a>
                )}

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
    </section>
  );
};
