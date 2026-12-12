import React from 'react';
import {
  Building2,
  ExternalLink,
  FileText,
  Globe,
  Info,
  Lock,
  Navigation,
  Phone,
  ReceiptText,
  ShieldCheck,
  X
} from 'lucide-react';
import { AppLanguage } from '../i18n/strings';
import {
  BOOKING_STATUS_DISPLAY,
  Booking,
  effectiveFareInr,
  formatInr
} from '../types/maxtrack';

interface MyBookingsModalProps {
  language: AppLanguage;
  bookings: Booking[];
  activeCustomerPhone?: string;
  onOpenInvoice: (booking: Booking) => void;
  onTrackBooking: (booking: Booking) => void;
  onClose: () => void;
}

export const MyBookingsModal: React.FC<MyBookingsModalProps> = ({
  language,
  bookings,
  activeCustomerPhone,
  onOpenInvoice,
  onTrackBooking,
  onClose
}) => {
  const isTa = language === 'ta';
  const cleanActive = (activeCustomerPhone ?? '').replace(/\D/g, '').slice(-10);
  const sortedBookings = [...bookings].sort((a, b) => {
    if (cleanActive.length === 10) {
      const aMatch = a.customerMobile.replace(/\D/g, '').slice(-10) === cleanActive ? 0 : 1;
      const bMatch = b.customerMobile.replace(/\D/g, '').slice(-10) === cleanActive ? 0 : 1;
      if (aMatch !== bMatch) return aMatch - bMatch;
    }
    return 0;
  });

  return (
    <div className="mt-overlay" role="dialog" aria-modal="true" data-testid="my-bookings-modal">
      <div className="mt-modal">
        <div className="mt-row" style={{ marginBottom: 12 }}>
          <div>
            <div className="mt-section-label" style={{ marginBottom: 2 }}>
              {isTa ? 'என் முன்பதிவுகள் & டிஜிட்டல் ரசீதுகள்' : 'MY BOOKINGS & DIGITAL INVOICES'}
            </div>
            <div className="mt-muted" style={{ fontSize: 11.5 }}>
              {isTa
                ? 'உங்கள் அனைத்து பயணங்கள் மற்றும் உடனடி ரசீதுகள்'
                : 'View booked rides, live dispatch status & download invoices'}
            </div>
          </div>
          <button
            type="button"
            className="mt-icon-btn"
            aria-label={isTa ? 'மூடு' : 'Close bookings'}
            onClick={onClose}
          >
            <X size={18} />
          </button>
        </div>

        {sortedBookings.length === 0 ? (
          <div className="mt-card" style={{ textAlign: 'center', marginBottom: 0 }}>
            <ReceiptText size={26} color="#ffc107" style={{ marginBottom: 6 }} />
            <div style={{ fontWeight: 700, fontSize: 13 }}>
              {isTa ? 'முன்பதிவுகள் எதுவும் இல்லை' : 'No bookings recorded yet'}
            </div>
            <div className="mt-muted" style={{ fontSize: 11.5, marginTop: 4 }}>
              {isTa
                ? 'என் பயணம் பக்கத்தில் புதிய டாக்ஸியை முன்பதிவு செய்யுங்கள்.'
                : 'Book a ride from My Trip to view live tracking and digital invoices here.'}
            </div>
          </div>
        ) : (
          <div style={{ display: 'grid', gap: 9, maxHeight: '60vh', overflowY: 'auto' }}>
            {sortedBookings.slice(0, 20).map((b) => {
              const fare = effectiveFareInr(b);
              const isCustomerMatch =
                cleanActive.length === 10 &&
                b.customerMobile.replace(/\D/g, '').slice(-10) === cleanActive;
              return (
                <div
                  key={b.id}
                  style={{
                    padding: '10px 12px',
                    borderRadius: 12,
                    background: 'rgba(3, 11, 38, 0.85)',
                    border: `1px solid ${isCustomerMatch ? 'rgba(255, 193, 7, 0.7)' : 'rgba(0, 229, 255, 0.28)'}`,
                    display: 'grid',
                    gap: 6
                  }}
                  data-testid={`drawer-booking-row-${b.bookingRef}`}
                >
                  <div className="mt-row">
                    <span className="mt-gold-text" style={{ fontWeight: 800, fontSize: 12.5 }}>
                      {b.bookingRef}
                    </span>
                    <span className="mt-badge mt-badge-cyan">
                      {BOOKING_STATUS_DISPLAY[b.status]}
                    </span>
                  </div>
                  <div style={{ fontSize: 12, fontWeight: 700, color: '#ffffff' }}>
                    {b.pickupLocation} → {b.dropLocation}
                  </div>
                  <div className="mt-row" style={{ fontSize: 11, color: '#a7bce2' }}>
                    <span>
                      {b.journeyDate} • {b.pickupTime}
                    </span>
                    <strong style={{ color: '#ffc107', fontSize: 13 }}>{formatInr(fare)}</strong>
                  </div>
                  <div className="mt-grid-2" style={{ gap: 6, marginTop: 2 }}>
                    <button
                      type="button"
                      className="mt-btn-outline"
                      style={{ minHeight: 36, fontSize: 11 }}
                      onClick={() => onOpenInvoice(b)}
                      data-testid={`drawer-invoice-btn-${b.bookingRef}`}
                    >
                      <ReceiptText size={13} color="#ffc107" />
                      <span>{isTa ? 'ரசீது பார்' : 'Digital Invoice'}</span>
                    </button>
                    <button
                      type="button"
                      className="mt-btn-outline"
                      style={{ minHeight: 36, fontSize: 11 }}
                      onClick={() => onTrackBooking(b)}
                      data-testid={`drawer-track-btn-${b.bookingRef}`}
                    >
                      <Navigation size={13} color="#00e5ff" />
                      <span>{isTa ? 'நேரடி GPS' : 'Live Track'}</span>
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        )}

        <button
          type="button"
          className="mt-btn-gold"
          style={{ marginTop: 12, minHeight: 44 }}
          onClick={onClose}
        >
          {isTa ? 'மூடு' : 'CLOSE'}
        </button>
      </div>
    </div>
  );
};

export type DrawerInfoModalKind = 'about' | 'terms' | 'privacy' | 'partner';

interface PolicyInfoModalProps {
  kind: DrawerInfoModalKind;
  language: AppLanguage;
  onClose: () => void;
}

export const PolicyInfoModal: React.FC<PolicyInfoModalProps> = ({
  kind,
  language,
  onClose
}) => {
  const isTa = language === 'ta';

  const testIdMap: Record<DrawerInfoModalKind, string> = {
    about: 'about-modal',
    terms: 'terms-modal',
    privacy: 'privacy-modal',
    partner: 'jkrd-partner-modal'
  };

  return (
    <div className="mt-overlay" role="dialog" aria-modal="true" data-testid={testIdMap[kind]}>
      <div className="mt-modal">
        <div className="mt-row" style={{ marginBottom: 10 }}>
          <div className="mt-row-start" style={{ gap: 8 }}>
            {kind === 'about' && <Info size={20} color="#ffc107" />}
            {kind === 'terms' && <FileText size={20} color="#ffc107" />}
            {kind === 'privacy' && <Lock size={20} color="#00e5ff" />}
            {kind === 'partner' && <Building2 size={20} color="#ffc107" />}
            <div>
              {kind === 'about' && (
                <>
                  <div style={{ fontFamily: "'Orbitron', sans-serif", fontWeight: 800, fontSize: 17 }}>
                    <span className="mt-gold-text">MAX</span> TRACK
                  </div>
                  <div className="mt-cyan-text" style={{ fontSize: 10, fontWeight: 800, letterSpacing: 1 }}>
                    {isTa ? 'திண்டுக்கல் 24x7 அடுத்த தலைமுறை டாக்ஸி' : 'NEXT GENERATION MOBILITY • DINDIGUL'}
                  </div>
                </>
              )}
              {kind === 'terms' && (
                <h2 className="mt-heading" style={{ margin: 0, fontSize: 17 }}>
                  {isTa ? 'விதிமுறைகள் & நிபந்தனைகள்' : 'Terms & Conditions'}
                </h2>
              )}
              {kind === 'privacy' && (
                <h2 className="mt-heading" style={{ margin: 0, fontSize: 17 }}>
                  {isTa ? 'தனியுரிமைக் கொள்கை' : 'Privacy Policy'}
                </h2>
              )}
              {kind === 'partner' && (
                <>
                  <h2 className="mt-heading" style={{ margin: 0, fontSize: 16 }}>
                    JK RD INNOVATIONS
                  </h2>
                  <div className="mt-cyan-text" style={{ fontSize: 10.5, fontWeight: 700 }}>
                    {isTa ? 'அதிகாரப்பூர்வ டிஜிட்டல் கூட்டாளர்' : 'Official Digital & Technology Partner'}
                  </div>
                </>
              )}
            </div>
          </div>
          <button
            type="button"
            className="mt-icon-btn"
            aria-label={isTa ? 'மூடு' : 'Close dialog'}
            onClick={onClose}
          >
            <X size={18} />
          </button>
        </div>

        {kind === 'about' && (
          <div className="mt-muted" style={{ display: 'grid', gap: 10, fontSize: 12.5, lineHeight: 1.5 }}>
            <p style={{ margin: 0 }}>
              {isTa
                ? 'MAX TRACK CALL TAXI & CAB SERVICE திண்டுக்கல் மாவட்டத்தின் நம்பகமான 24x7 உள்ளூர், வெளியூர் மற்றும் விமான நிலைய கால் டாக்ஸி சேவையாகும்.'
                : 'MAX TRACK CALL TAXI & CAB SERVICE is Dindigul’s premier 24x7 call taxi, outstation, airport transfer, and managed TN57 fleet operator.'}
            </p>
            <p style={{ margin: 0 }}>
              {isTa
                ? 'பழனி, கொடைக்கானல், மதுரை விமான நிலையம் (IXM), திருச்சி, கோயம்புத்தூர் மற்றும் 100+ சுற்றுலா வழித்தடங்களுக்கு வெளிப்படையான கட்டணத்துடன் உடனடி வண்டிகள் கிடைக்கும்.'
                : 'Serving Dindigul Bus Stand, Railway Junction, Palani, Kodaikanal, Oddanchatram, Madurai Airport (IXM), Trichy Airport (TRZ), and 100+ routes.'}
            </p>
            <div
              style={{
                padding: '10px 12px',
                borderRadius: 12,
                background: 'rgba(3, 11, 38, 0.78)',
                border: '1px solid rgba(255, 193, 7, 0.35)',
                fontSize: 12,
                display: 'grid',
                gap: 4
              }}
            >
              <div>
                <strong className="mt-gold-text">24x7 Helpline:</strong>{' '}
                <a href="tel:04512888777" style={{ color: '#00e5ff', textDecoration: 'none' }}>
                  0451-2 888 777
                </a>{' '}
                •{' '}
                <a href="tel:7094888777" style={{ color: '#00e5ff', textDecoration: 'none' }}>
                  7094888777
                </a>
              </div>
              <div>
                <strong className="mt-gold-text">Digital Partner:</strong> JK RD INNOVATIONS (Dindigul)
              </div>
            </div>
          </div>
        )}

        {kind === 'terms' && (
          <div className="mt-muted" style={{ display: 'grid', gap: 9, fontSize: 12.5, lineHeight: 1.5 }}>
            <p style={{ margin: 0 }}>
              <strong style={{ color: '#ffffff' }}>
                {isTa ? '1. கட்டணக் கணக்கு:' : '1. Fare Calculation:'}
              </strong>{' '}
              {isTa
                ? 'உள்ளூர் பயணங்களுக்கு அடிப்படை கி.மீ + கூடுதல் கி.மீ கட்டணம். வெளியூர் பயணங்களுக்கு குறைந்தபட்ச தினசரி கி.மீ மற்றும் ஓட்டுநர் பேட்டா பொருந்தும்.'
                : 'Local trips follow base fare + per-km slabs. Outstation trips include minimum billing km and daily driver batta.'}
            </p>
            <p style={{ margin: 0 }}>
              <strong style={{ color: '#ffffff' }}>
                {isTa ? '2. டோல்கேட் & அனுமதி:' : '2. Highway Toll & Permits:'}
              </strong>{' '}
              {isTa
                ? 'தேசிய நெடுஞ்சாலை சுங்கச்சாவடிகள், மலைப்பாதை அனுமதி (கொடைக்கானல்) மற்றும் பார்க்கிங் கட்டணங்கள் வழித்தடத்திற்கு ஏற்ப சேர்க்கப்படும்.'
                : 'Highway tollgates, hill-station permits (Kodaikanal / inter-state), and airport parking fees apply as billed.'}
            </p>
            <p style={{ margin: 0 }}>
              <strong style={{ color: '#ffffff' }}>
                {isTa ? '3. காத்திருப்பு நேரம்:' : '3. Waiting Allowance:'}
              </strong>{' '}
              {isTa
                ? 'பிக்-அப் இடத்தில் முதல் 15 நிமிடங்கள் இலவசம்; கூடுதல் காத்திருப்புக்கு வாகன வகையின் படி மணி நேரக் கட்டணம் பொருந்தும்.'
                : 'Complimentary 15-minute pickup window; extra waiting is billed per active category tariff.'}
            </p>
            <p style={{ margin: 0 }}>
              <strong style={{ color: '#ffffff' }}>
                {isTa ? '4. ரத்து விதிகள்:' : '4. Cancellation Policy:'}
              </strong>{' '}
              {isTa
                ? 'வண்டி புறப்படும் முன்பு இலவச ரத்து. நேர மாற்றங்களுக்கு 0451-2 888 777 என்ற எண்ணில் அழைக்கவும்.'
                : 'Free cancellation prior to driver dispatch; call 0451-2 888 777 for schedule modifications.'}
            </p>
          </div>
        )}

        {kind === 'privacy' && (
          <div className="mt-muted" style={{ display: 'grid', gap: 9, fontSize: 12.5, lineHeight: 1.5 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 6, color: '#00e676', fontWeight: 700 }}>
              <ShieldCheck size={16} />
              <span>
                {isTa ? 'உங்கள் தரவு 100% பாதுகாக்கப்படுகிறது' : 'Your trip & personal data are strictly protected'}
              </span>
            </div>
            <p style={{ margin: 0 }}>
              <strong style={{ color: '#ffffff' }}>
                {isTa ? '1. GPS இருப்பிடப் பயன்பாடு:' : '1. GPS Location Usage:'}
              </strong>{' '}
              {isTa
                ? 'பிக்-அப் இடத்தைக் கண்டறியவும், நேரடி பயணக் கண்காணிப்பிற்கும் மட்டுமே GPS அனுமதி பயன்படுத்தப்படும். பின்னணியில் தேவையற்ற கண்காணிப்பு இல்லை.'
                : 'Location access is used exclusively to auto-fill pickup points and track active booked trips safely.'}
            </p>
            <p style={{ margin: 0 }}>
              <strong style={{ color: '#ffffff' }}>
                {isTa ? '2. வாடிக்கையாளர் சுயவிவரம் & எண்:' : '2. Customer Profile & Phone Number:'}
              </strong>{' '}
              {isTa
                ? 'உங்கள் பெயர், தொலைபேசி எண் மற்றும் முகவரி விரைவு முன்பதிவு மற்றும் டிஜிட்டல் ரசீதுக்காக மட்டுமே சேமிக்கப்படுகிறது; மூன்றாம் தரப்பினருடன் பகிரப்படாது.'
                : 'Your name, mobile number, and saved pickup address are stored only for faster rebooking, dispatch alerts, and invoices—never sold or shared.'}
            </p>
            <p style={{ margin: 0 }}>
              <strong style={{ color: '#ffffff' }}>
                {isTa ? '3. UPI முன்பணம் பாதுகாப்பு:' : '3. UPI & Payment Privacy:'}
              </strong>{' '}
              {isTa
                ? 'UPI QR கட்டணங்கள் நேரடியாக MAX TRACK நிறுவன வங்கிக் கணக்கிற்குச் செல்கின்றன; கார்டு அல்லது வங்கி PIN விவரங்கள் எதுவும் சேமிக்கப்படாது.'
                : 'Advance UPI payments go directly to MAX TRACK merchant UPI. No card numbers or banking credentials are stored.'}
            </p>
          </div>
        )}

        {kind === 'partner' && (
          <div className="mt-muted" style={{ display: 'grid', gap: 10, fontSize: 12.5, lineHeight: 1.5 }}>
            <div
              style={{
                padding: '12px 14px',
                borderRadius: 14,
                border: '1px solid rgba(255, 193, 7, 0.45)',
                background: 'linear-gradient(145deg, rgba(10, 32, 92, 0.8), rgba(3, 11, 38, 0.94))'
              }}
            >
              <div style={{ fontWeight: 800, color: '#ffc107', fontSize: 14 }}>
                JK RD INNOVATIONS
              </div>
              <div style={{ color: '#e6f0ff', fontSize: 12, marginTop: 3 }}>
                Dindigul, Tamil Nadu, India
              </div>
              <div
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  gap: 6,
                  color: '#00e5ff',
                  fontSize: 12,
                  marginTop: 5
                }}
              >
                <Globe size={14} />
                <span>www.jkrdinnovations.com</span>
              </div>
            </div>
            <p style={{ margin: 0 }}>
              {isTa
                ? 'MAX TRACK செயலி, நேரடி GPS ஓடோமீட்டர், AI பயண ஆலோசகர் மற்றும் தானியங்கி பில்லிங் அமைப்புகளை வடிவமைத்த அதிகாரப்பூர்வ தொழில்நுட்ப கூட்டாளர்.'
                : 'Official software & AI engineering partner behind MAX TRACK’s live GPS odometer telemetry, automated toll/tariff engine, and bilingual dispatch platform.'}
            </p>
            <div className="mt-grid-2" style={{ gap: 8 }}>
              <a
                href="tel:9600664552"
                className="mt-btn-outline"
                style={{ minHeight: 42, textDecoration: 'none', justifyContent: 'center' }}
              >
                <Phone size={14} color="#ffc107" />
                <span>9600664552</span>
              </a>
              <a
                href="https://www.jkrdinnovations.com"
                target="_blank"
                rel="noopener noreferrer"
                className="mt-btn-outline"
                style={{ minHeight: 42, textDecoration: 'none', justifyContent: 'center' }}
              >
                <ExternalLink size={14} color="#00e5ff" />
                <span>{isTa ? 'இணையதளம்' : 'Website'}</span>
              </a>
            </div>
          </div>
        )}

        <button
          type="button"
          className="mt-btn-gold"
          style={{ marginTop: 14, minHeight: 44 }}
          onClick={onClose}
        >
          {kind === 'terms'
            ? isTa
              ? 'புரிந்தது'
              : 'UNDERSTOOD'
            : isTa
              ? 'மூடு'
              : 'CLOSE'}
        </button>
      </div>
    </div>
  );
};
