import React, { useState } from 'react';
import { Printer, Share2, X } from 'lucide-react';
import { AppStrings } from '../i18n/strings';
import { Booking, effectiveFareInr, formatInr, SEAT_CATEGORY_META } from '../types/maxtrack';

interface InvoiceModalProps {
  booking: Booking;
  strings: AppStrings;
  onClose: () => void;
}

export function buildInvoiceText(booking: Booking): string {
  const fare = effectiveFareInr(booking);
  return [
    'MAX TRACK CALL TAXI & CAB SERVICE',
    'NEXT GENERATION MOBILITY • DINDIGUL, TAMIL NADU',
    '24x7 Helplines: 0451-2 888 777 / 7094888777 / 7603883344',
    '----------------------------------------',
    `Invoice / Ref : ${booking.bookingRef}`,
    `Trip Status   : ${booking.status}`,
    `Customer      : ${booking.customerName} (${booking.customerMobile})`,
    `Pickup        : ${booking.pickupLocation}`,
    `Drop          : ${booking.dropLocation}`,
    `Date & Time   : ${booking.journeyDate} at ${booking.pickupTime}`,
    `Category      : ${SEAT_CATEGORY_META[booking.vehicleCategory].displayName} (${booking.tripType})`,
    `Vehicle       : ${booking.assignedVehicleReg || 'Pending Assignment'}`,
    `Driver        : ${booking.assignedDriverName || 'Pending'} ${booking.assignedDriverMobile ? `(${booking.assignedDriverMobile})` : ''}`,
    `Est. Distance : ${booking.estimatedDistanceKm} km`,
    `Total Fare    : ${formatInr(fare)}`,
    '----------------------------------------',
    'Thank you for travelling with MAX TRACK, Dindigul.'
  ].join('\n');
}

export const InvoiceModal: React.FC<InvoiceModalProps> = ({ booking, strings, onClose }) => {
  const [shareNote, setShareNote] = useState<string | null>(null);
  const fare = effectiveFareInr(booking);

  const handleShare = async () => {
    const text = buildInvoiceText(booking);
    try {
      if (typeof navigator !== 'undefined' && navigator.share) {
        await navigator.share({
          title: `MAX TRACK Invoice ${booking.bookingRef}`,
          text
        });
        setShareNote('Invoice shared.');
        return;
      }
      if (typeof navigator !== 'undefined' && navigator.clipboard) {
        await navigator.clipboard.writeText(text);
        setShareNote('Invoice copied to clipboard.');
        return;
      }
      setShareNote('Sharing is not supported on this browser; use Print / PDF.');
    } catch {
      setShareNote('Share cancelled.');
    }
  };

  return (
    <div className="mt-overlay" role="dialog" aria-modal="true" data-testid="invoice-modal">
      <div className="mt-modal mt-printable-invoice">
        <div className="mt-row" style={{ marginBottom: 12 }}>
          <div>
            <div className="mt-section-label">TAX INVOICE / TRIP RECEIPT</div>
            <div style={{ fontFamily: "'Orbitron', sans-serif", fontWeight: 800, fontSize: 18 }}>
              <span className="mt-gold-text">MAX</span> TRACK
            </div>
            <div className="mt-muted" style={{ fontSize: 11 }}>
              NEXT GENERATION MOBILITY • DINDIGUL, TAMIL NADU
            </div>
          </div>
          <button
            type="button"
            className="mt-icon-btn mt-no-print"
            aria-label="Close invoice"
            onClick={onClose}
          >
            <X size={18} />
          </button>
        </div>

        <div
          style={{
            borderTop: '1px dashed rgba(255,193,7,0.5)',
            borderBottom: '1px dashed rgba(255,193,7,0.5)',
            padding: '12px 0',
            display: 'grid',
            gap: 6,
            fontSize: 13
          }}
        >
          <div className="mt-row">
            <span className="mt-muted">Booking Ref</span>
            <strong style={{ color: 'var(--mt-gold)' }}>{booking.bookingRef}</strong>
          </div>
          <div className="mt-row">
            <span className="mt-muted">Status</span>
            <strong>{booking.status}</strong>
          </div>
          <div className="mt-row">
            <span className="mt-muted">Customer</span>
            <strong>{booking.customerName}</strong>
          </div>
          <div className="mt-row">
            <span className="mt-muted">Mobile</span>
            <span>{booking.customerMobile}</span>
          </div>
          <div className="mt-row">
            <span className="mt-muted">Pickup</span>
            <span style={{ textAlign: 'right' }}>{booking.pickupLocation}</span>
          </div>
          <div className="mt-row">
            <span className="mt-muted">Drop</span>
            <span style={{ textAlign: 'right' }}>{booking.dropLocation}</span>
          </div>
          <div className="mt-row">
            <span className="mt-muted">Schedule</span>
            <span>
              {booking.journeyDate} • {booking.pickupTime}
            </span>
          </div>
          <div className="mt-row">
            <span className="mt-muted">Category</span>
            <span>
              {SEAT_CATEGORY_META[booking.vehicleCategory].displayName} ({booking.tripType})
            </span>
          </div>
          <div className="mt-row">
            <span className="mt-muted">Vehicle</span>
            <span>{booking.assignedVehicleReg || 'Pending Dispatch'}</span>
          </div>
          <div className="mt-row">
            <span className="mt-muted">Driver</span>
            <span>
              {booking.assignedDriverName
                ? `${booking.assignedDriverName} (${booking.assignedDriverMobile})`
                : 'Pending Assignment'}
            </span>
          </div>
          <div className="mt-row">
            <span className="mt-muted">Distance</span>
            <span>{booking.estimatedDistanceKm} km</span>
          </div>
        </div>

        <div className="mt-row" style={{ marginTop: 12, marginBottom: 14 }}>
          <span style={{ fontWeight: 700, fontSize: 14 }}>
            {booking.finalFareInr > 0 ? 'FINAL FARE' : 'ESTIMATED FARE'}
          </span>
          <span style={{ fontWeight: 800, fontSize: 22, color: 'var(--mt-gold)' }}>
            {formatInr(fare)}
          </span>
        </div>

        <div className="mt-muted" style={{ fontSize: 11, marginBottom: 12 }}>
          24x7 Support: 0451-2 888 777 • 7094888777 • 7603883344
        </div>

        {shareNote && (
          <div className="mt-banner mt-banner-cyan mt-no-print">{shareNote}</div>
        )}

        <div className="mt-grid-2 mt-no-print">
          <button
            type="button"
            className="mt-btn-outline"
            data-testid="invoice-share-button"
            onClick={handleShare}
          >
            <Share2 size={15} />
            <span>{strings.shareCta}</span>
          </button>
          <button
            type="button"
            className="mt-btn-gold"
            style={{ minHeight: 44 }}
            data-testid="invoice-print-button"
            onClick={() => window.print()}
          >
            <Printer size={15} />
            <span>{strings.printPdfCta}</span>
          </button>
        </div>
      </div>
    </div>
  );
};
