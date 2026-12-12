import React, { useState } from 'react';
import { Printer, Share2, X } from 'lucide-react';
import { AppStrings } from '../i18n/strings';
import {
  BOOKING_STATUS_DISPLAY,
  Booking,
  SEAT_CATEGORY_META,
  TariffPlan,
  TRIP_TYPE_META,
  effectiveFareInr,
  formatInr
} from '../types/maxtrack';
import {
  analyzeRouteTollgates,
  getActiveTollgateConfig,
  TollgateRemoteConfig
} from '../utils/tollgateAnalyzer';
import { extractHillChargeInr, isHillDestination } from '../utils/tourAndTariffEngine';
import {
  BookingPaymentVerificationRecord,
  getActiveOwnerPaymentConfig,
  loadBookingPaymentVerifications,
  OwnerPaymentMasterConfig,
  parseAdvancePaymentInfo
} from '../utils/ownerPaymentMaster';

interface InvoiceModalProps {
  booking: Booking;
  tariffs?: TariffPlan[];
  tollgateConfig?: TollgateRemoteConfig;
  paymentConfig?: OwnerPaymentMasterConfig;
  paymentVerifications?: Record<string, BookingPaymentVerificationRecord>;
  strings: AppStrings;
  onClose: () => void;
}

export function buildInvoiceText(
  booking: Booking,
  tollgateConfig?: TollgateRemoteConfig,
  paymentConfig?: OwnerPaymentMasterConfig,
  paymentVerifications?: Record<string, BookingPaymentVerificationRecord>
): string {
  const totalFare = effectiveFareInr(booking);
  const isRound = /ROUND_TRIP|ROUND TRIP|RETURN/i.test(booking.notes);
  const tollAnalysis = analyzeRouteTollgates({
    pickup: booking.pickupLocation,
    drop: booking.dropLocation,
    routeMode: booking.tripType === 'LOCAL' ? 'LOCAL' : isRound ? 'ROUND_TRIP' : 'ONE_WAY',
    vehicleCategory: booking.vehicleCategory,
    estimatedOneWayKm: Math.round(isRound ? booking.estimatedDistanceKm / 2 : booking.estimatedDistanceKm),
    config: tollgateConfig ?? getActiveTollgateConfig()
  });
  const tollPortion = Math.min(totalFare, tollAnalysis.totalTollWithBufferInr);
  const remaining = Math.max(0, totalFare - tollPortion);
  const basePortion = Math.floor(remaining * 0.85);
  const allowancePortion = remaining - basePortion;
  const payInfo = parseAdvancePaymentInfo(
    booking,
    paymentConfig ?? getActiveOwnerPaymentConfig(),
    paymentVerifications ?? loadBookingPaymentVerifications()
  );
  const advStatusLabel =
    payInfo.status === 'PAID'
      ? `ADVANCE PAID ✔ (${formatInr(payInfo.advanceAmountInr)}${payInfo.utrRef ? ` • UTR ${payInfo.utrRef}` : ''})`
      : `PAYMENT PENDING (${formatInr(payInfo.advanceAmountInr)} Advance)`;
  return [
    'MAX TRACK CALL TAXI & CAB SERVICE',
    'NEXT GENERATION MOBILITY • DINDIGUL',
    '----------------------------------------',
    `Invoice / Ref : ${booking.bookingRef}`,
    `Status        : ${BOOKING_STATUS_DISPLAY[booking.status]}`,
    `Customer      : ${booking.customerName} (${booking.customerMobile})`,
    `Route         : ${booking.pickupLocation} -> ${booking.dropLocation}`,
    `Trip Type     : ${TRIP_TYPE_META[booking.tripType].displayName}`,
    `Schedule      : ${booking.journeyDate} • ${booking.pickupTime}`,
    `Vehicle       : ${booking.assignedVehicleReg || 'Pending Dispatch'} (${SEAT_CATEGORY_META[booking.vehicleCategory].displayName})`,
    `Driver        : ${booking.assignedDriverName || 'To be assigned'} ${booking.assignedDriverMobile ? `(${booking.assignedDriverMobile})` : ''}`,
    `Distance      : ${Math.floor(booking.estimatedDistanceKm)} km`,
    '----------------------------------------',
    `Base & Distance Charge : ${formatInr(basePortion)}`,
    `Driver Allowance       : ${formatInr(allowancePortion)}`,
    `${tollAnalysis.lineItemLabelTa}: ${formatInr(tollPortion)}`,
    `TOTAL PAYABLE          : ${formatInr(totalFare)}`,
    `Advance Payment        : ${advStatusLabel}`,
    `Balance Due            : ${formatInr(payInfo.status === 'PAID' ? payInfo.balanceAfterRideInr : totalFare)}`,
    '----------------------------------------',
    'MAX TRACK CALL TAXI & CAB SERVICE • Dindigul 624001',
    '24x7 Desk: 0451-2 888 777 | 7094888777',
    'Digital Partner: JK LABS TN57 (9600664552)'
  ].join('\n');
}

export const InvoiceModal: React.FC<InvoiceModalProps> = ({
  booking,
  tariffs = [],
  tollgateConfig,
  paymentConfig,
  paymentVerifications,
  strings,
  onClose
}) => {
  const [shareNote, setShareNote] = useState<string | null>(null);
  const isTa = strings.language === 'ta';
  const totalFare = effectiveFareInr(booking);
  const payInfo = parseAdvancePaymentInfo(
    booking,
    paymentConfig ?? getActiveOwnerPaymentConfig(),
    paymentVerifications ?? loadBookingPaymentVerifications()
  );
  const balanceDue = payInfo.status === 'PAID' ? payInfo.balanceAfterRideInr : totalFare;
  const matchedTariff = tariffs.find((t) => t.category === booking.vehicleCategory);
  const appliedPerKm =
    booking.tripType === 'LOCAL'
      ? (matchedTariff?.perKmRateInr ?? 16)
      : (matchedTariff?.outstationPerKmInr ?? 14);
  const isHill = isHillDestination(`${booking.pickupLocation} ${booking.dropLocation}`);
  const hillPart = isHill ? extractHillChargeInr(matchedTariff) : 0;
  const battaPart = booking.tripType === 'OUTSTATION' ? (matchedTariff?.driverBattaInr ?? 400) : 0;
  const isRound = /ROUND_TRIP|ROUND TRIP|RETURN/i.test(booking.notes);
  const tollAnalysis = analyzeRouteTollgates({
    pickup: booking.pickupLocation,
    drop: booking.dropLocation,
    routeMode: booking.tripType === 'LOCAL' ? 'LOCAL' : isRound ? 'ROUND_TRIP' : 'ONE_WAY',
    vehicleCategory: booking.vehicleCategory,
    estimatedOneWayKm: Math.round(isRound ? booking.estimatedDistanceKm / 2 : booking.estimatedDistanceKm),
    config: tollgateConfig ?? getActiveTollgateConfig()
  });
  const tollPart = Math.min(totalFare, tollAnalysis.totalTollWithBufferInr);
  const afterToll = Math.max(0, totalFare - tollPart);
  const allowancePortion = Math.min(
    afterToll,
    battaPart + hillPart || (afterToll - Math.floor(afterToll * 0.85))
  );
  const basePortion = Math.max(0, afterToll - allowancePortion);

  const handleShare = async () => {
    const text = buildInvoiceText(booking, tollgateConfig, paymentConfig, paymentVerifications);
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
      setShareNote('Sharing is not supported on this browser; use Print PDF.');
    } catch {
      setShareNote('Share cancelled.');
    }
  };

  return (
    <div className="mt-overlay" role="dialog" aria-modal="true" data-testid="invoice-modal">
      <div className="mt-modal mt-printable-invoice">
        <div className="mt-row" style={{ marginBottom: 12 }}>
          <div>
            <div style={{ fontFamily: "'Orbitron', sans-serif", fontWeight: 800, fontSize: 18 }}>
              <span className="mt-gold-text">MAX</span> TRACK
            </div>
            <div className="mt-cyan-text" style={{ fontSize: 10.5, fontWeight: 800, letterSpacing: 1.2 }}>
              TRIP TAX INVOICE • DINDIGUL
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
            <span className="mt-muted">Invoice / Ref</span>
            <strong style={{ color: 'var(--mt-gold)' }}>{booking.bookingRef}</strong>
          </div>
          <div className="mt-row">
            <span className="mt-muted">Status</span>
            <strong>{BOOKING_STATUS_DISPLAY[booking.status]}</strong>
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
            <span className="mt-muted">Trip Type</span>
            <span>{TRIP_TYPE_META[booking.tripType].displayName}</span>
          </div>
          <div className="mt-row">
            <span className="mt-muted">Schedule</span>
            <span>
              {booking.journeyDate} • {booking.pickupTime}
            </span>
          </div>
          <div className="mt-row">
            <span className="mt-muted">Vehicle</span>
            <span>
              {booking.assignedVehicleReg || 'Pending Dispatch'} ({SEAT_CATEGORY_META[booking.vehicleCategory].displayName})
            </span>
          </div>
          <div className="mt-row">
            <span className="mt-muted">Driver</span>
            <span>
              {booking.assignedDriverName
                ? `${booking.assignedDriverName} (${booking.assignedDriverMobile})`
                : 'To be assigned'}
            </span>
          </div>
          <div className="mt-row">
            <span className="mt-muted">Distance</span>
            <span>{Math.floor(booking.estimatedDistanceKm)} km</span>
          </div>
        </div>

        <div
          style={{
            borderBottom: '1px dashed rgba(0,229,255,0.4)',
            padding: '10px 0',
            display: 'grid',
            gap: 6,
            fontSize: 13
          }}
          data-testid="invoice-fare-breakdown"
        >
          <div className="mt-row">
            <span className="mt-muted">Base &amp; Distance ({appliedPerKm > 0 ? `₹${appliedPerKm}/km` : 'Tariff'})</span>
            <strong>{formatInr(basePortion)}</strong>
          </div>
          <div className="mt-row">
            <span className="mt-muted">
              {isHill ? `Driver Batta + Hill Charge (₹${hillPart})` : isTa ? 'ஓட்டுநர் பேட்டா (Driver Batta)' : 'Driver Allowance'}
            </span>
            <strong>{formatInr(allowancePortion)}</strong>
          </div>
          <div className="mt-row" data-testid="invoice-toll-line">
            <span className="mt-muted" style={{ maxWidth: '72%' }}>
              {isTa ? tollAnalysis.lineItemLabelTa : tollAnalysis.lineItemLabelEn}
            </span>
            <strong style={{ color: tollPart > 0 ? 'var(--mt-gold)' : '#9cb4e0' }}>
              {formatInr(tollPart)}
            </strong>
          </div>
          <div className="mt-row" style={{ marginTop: 4 }}>
            <span style={{ fontWeight: 800, fontSize: 14 }}>TOTAL PAYABLE</span>
            <span style={{ fontWeight: 800, fontSize: 22, color: 'var(--mt-gold)' }}>
              {formatInr(totalFare)}
            </span>
          </div>
          <div className="mt-row" data-testid="invoice-advance-line">
            <span className="mt-muted">
              {payInfo.status === 'PAID'
                ? isTa
                  ? `முன்பணம் (ADVANCE PAID ✔${payInfo.utrRef ? ` • UTR ${payInfo.utrRef}` : ''})`
                  : `Advance (ADVANCE PAID ✔${payInfo.utrRef ? ` • UTR ${payInfo.utrRef}` : ''})`
                : isTa
                  ? 'முன்பணம் (PAYMENT PENDING)'
                  : 'Advance (PAYMENT PENDING)'}
            </span>
            <strong style={{ color: payInfo.status === 'PAID' ? 'var(--mt-green)' : 'var(--mt-amber)' }}>
              {payInfo.status === 'PAID' ? `-${formatInr(payInfo.advanceAmountInr)}` : formatInr(payInfo.advanceAmountInr)}
            </strong>
          </div>
          <div className="mt-row" data-testid="invoice-balance-line">
            <span style={{ fontWeight: 700 }}>
              {isTa ? 'பயண முடிவில் மீதித் தொகை (Balance Due)' : 'Balance Due After Ride'}
            </span>
            <strong style={{ color: 'var(--mt-cyan)', fontSize: 15 }}>
              {formatInr(balanceDue)}
            </strong>
          </div>
        </div>

        <div className="mt-muted" style={{ fontSize: 11, marginTop: 10, marginBottom: 12, lineHeight: 1.5 }}>
          <div>MAX TRACK CALL TAXI &amp; CAB SERVICE • Dindigul 624001</div>
          <div>24x7 Desk: 0451-2 888 777 | 7094888777</div>
          <div>Digital Partner: JK LABS TN57 (9600664552)</div>
        </div>

        {shareNote && (
          <div className="mt-banner mt-banner-cyan mt-no-print">{shareNote}</div>
        )}

        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1.2fr', gap: 8 }} className="mt-no-print">
          <button
            type="button"
            className="mt-btn-outline"
            onClick={onClose}
            data-testid="invoice-close-button"
          >
            {strings.closeCta}
          </button>
          <button
            type="button"
            className="mt-btn-outline"
            data-testid="invoice-share-button"
            onClick={handleShare}
          >
            <Share2 size={14} />
            <span>{strings.shareCta}</span>
          </button>
          <button
            type="button"
            className="mt-btn-gold"
            style={{ minHeight: 44, padding: '8px 10px', fontSize: 12 }}
            data-testid="invoice-print-button"
            onClick={() => window.print()}
          >
            <Printer size={14} />
            <span>{strings.printPdfCta}</span>
          </button>
        </div>
      </div>
    </div>
  );
};
