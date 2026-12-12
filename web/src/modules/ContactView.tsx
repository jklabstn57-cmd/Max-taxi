import React from 'react';
import { Clock, Headphones, MapPin, MessageCircle, PhoneCall, Receipt, ShieldCheck } from 'lucide-react';
import { DeveloperPartnerFooter } from '../components/DeveloperPartnerFooter';
import { AppStrings } from '../i18n/strings';

interface ContactViewProps {
  strings: AppStrings;
}

const HELPLINES = [
  { id: 'landline', label: 'Primary Landline Dispatch', display: '0451-2 888 777', tel: '04512888777', testId: 'contact-call-landline' },
  { id: 'mobile1', label: '24x7 Booking Hotline 1', display: '7094888777', tel: '7094888777', testId: 'contact-call-mobile-1' },
  { id: 'mobile2', label: '24x7 Booking Hotline 2', display: '760 388 3344', tel: '7603883344', testId: 'contact-call-mobile-2' }
];

const ASSURANCES = [
  {
    Icon: Clock,
    title: 'Round-the-Clock Dispatch',
    subtitle: '24x7 call taxi & airport transfers in Dindigul'
  },
  {
    Icon: ShieldCheck,
    title: 'Verified TN57 Fleet',
    subtitle: 'Background-checked drivers & regularly serviced cabs'
  },
  {
    Icon: Receipt,
    title: 'Transparent Billing',
    subtitle: 'Upfront fare estimates & printable trip invoices'
  },
  {
    Icon: Headphones,
    title: 'Dedicated Support',
    subtitle: 'Instant landline, mobile & WhatsApp assistance'
  }
];

export const ContactView: React.FC<ContactViewProps> = ({ strings }) => {
  const whatsappUrl =
    'https://wa.me/917094888777?text=' +
    encodeURIComponent(
      'Hello MAX TRACK Dindigul, I would like to book a cab. Pickup: ___ Drop: ___ Date/Time: ___'
    );

  const officeMapsUrl = 'https://www.google.com/maps/search/?api=1&query=10.3673,77.9803';

  return (
    <section data-testid="contact-screen">
      <div className="mt-card mt-card-gold">
        <div className="mt-row" style={{ alignItems: 'flex-start', marginBottom: 6 }}>
          <div>
            <div className="mt-section-label">{strings.contactHeroSubtitle}</div>
            <h1 className="mt-heading" style={{ marginBottom: 0 }}>{strings.contactHeroTitle}</h1>
          </div>
          <span className="mt-badge mt-badge-green">LIVE 24x7</span>
        </div>
        <p className="mt-muted" style={{ margin: 0 }}>
          Instant Dindigul local, Palani, Kodaikanal, Madurai &amp; Trichy Airport dispatch desk — open 24 hours a day.
        </p>
      </div>

      <div className="mt-card">
        <div style={{ display: 'grid', gap: 10 }}>
          {HELPLINES.map((line) => (
            <div
              key={line.id}
              className="mt-row"
              style={{
                padding: '12px 14px',
                borderRadius: 14,
                background: 'rgba(3,11,38,0.72)',
                border: '1px solid rgba(0,229,255,0.32)'
              }}
            >
              <div>
                <div className="mt-muted" style={{ fontSize: 11.5 }}>{line.label}</div>
                <div style={{ fontWeight: 800, fontSize: 17, color: 'var(--mt-gold)' }}>{line.display}</div>
              </div>
              <a
                href={`tel:${line.tel}`}
                className="mt-btn-outline mt-btn-green"
                data-testid={line.testId}
              >
                <PhoneCall size={15} />
                <span>{strings.callNow}</span>
              </a>
            </div>
          ))}
        </div>

        <a
          href={whatsappUrl}
          target="_blank"
          rel="noopener noreferrer"
          className="mt-btn-gold"
          style={{ marginTop: 12, textDecoration: 'none' }}
          data-testid="contact-whatsapp-button"
        >
          <MessageCircle size={18} />
          <span>{strings.whatsappBookingCta}</span>
        </a>
      </div>

      {/* Head Office Card with Interactive Stylized Office Map */}
      <div className="mt-card">
        <div className="mt-row-start" style={{ marginBottom: 8 }}>
          <MapPin size={18} color="#FFC107" />
          <div className="mt-section-label" style={{ marginBottom: 0 }}>{strings.headOfficeTitle}</div>
        </div>
        <div style={{ fontWeight: 700, fontSize: 14, marginBottom: 4 }}>
          MAX TRACK CALL TAXI &amp; CAB SERVICE
        </div>
        <p className="mt-muted" style={{ marginBottom: 12 }}>
          No. 42, Near New Bus Stand, Palani Main Road, Dindigul, Tamil Nadu - 624001, India
        </p>

        <a
          href={officeMapsUrl}
          target="_blank"
          rel="noopener noreferrer"
          style={{ display: 'block', position: 'relative', marginBottom: 12, textDecoration: 'none' }}
          data-testid="contact-office-map-card"
        >
          <svg
            viewBox="0 0 320 120"
            role="img"
            aria-label="MAX TRACK Dindigul Head Office Map"
            style={{
              width: '100%',
              height: 120,
              borderRadius: 14,
              background: 'linear-gradient(135deg, #061440 0%, #0a2472 100%)',
              border: '1px solid rgba(255, 193, 7, 0.45)',
              display: 'block'
            }}
          >
            <line x1="0" y1="35" x2="320" y2="35" stroke="rgba(0,229,255,0.16)" strokeWidth="1" />
            <line x1="0" y1="85" x2="320" y2="85" stroke="rgba(0,229,255,0.16)" strokeWidth="1" />
            <line x1="80" y1="0" x2="80" y2="120" stroke="rgba(0,229,255,0.16)" strokeWidth="1" />
            <line x1="240" y1="0" x2="240" y2="120" stroke="rgba(0,229,255,0.16)" strokeWidth="1" />
            <path d="M 10 95 Q 150 55 310 35" fill="none" stroke="#00E5FF" strokeWidth="3" strokeOpacity="0.65" />
            <path d="M 160 5 L 160 115" fill="none" stroke="#FFC107" strokeWidth="2.5" strokeDasharray="6 4" strokeOpacity="0.7" />
            <circle cx="160" cy="58" r="18" fill="rgba(255,193,7,0.22)" />
            <circle cx="160" cy="58" r="7" fill="#FFC107" stroke="#030B26" strokeWidth="2" />
            <text x="174" y="55" fill="#FFFFFF" fontSize="9.5" fontWeight="800">MAX TRACK HQ</text>
            <text x="174" y="67" fill="#00E5FF" fontSize="8" fontWeight="700">Near New Bus Stand</text>
          </svg>
          <span
            style={{
              position: 'absolute',
              bottom: 8,
              left: 10,
              padding: '3px 9px',
              borderRadius: 999,
              background: 'rgba(3, 11, 38, 0.88)',
              border: '1px solid rgba(255, 193, 7, 0.5)',
              color: 'var(--mt-gold)',
              fontSize: 10,
              fontWeight: 800
            }}
          >
            Palani Main Rd • Dindigul 624001
          </span>
        </a>

        <a
          href={officeMapsUrl}
          target="_blank"
          rel="noopener noreferrer"
          className="mt-btn-outline"
          style={{ width: '100%' }}
        >
          <MapPin size={15} />
          <span>{strings.navigateOfficeCta}</span>
        </a>
      </div>

      {/* Customer Assurance */}
      <div className="mt-card">
        <div className="mt-section-label">{strings.customerAssuranceTitle}</div>
        <div style={{ display: 'grid', gap: 10 }}>
          {ASSURANCES.map(({ Icon, title, subtitle }) => (
            <div key={title} className="mt-row-start" style={{ alignItems: 'flex-start', gap: 10 }}>
              <div
                style={{
                  width: 34,
                  height: 34,
                  borderRadius: 10,
                  background: 'rgba(0, 229, 255, 0.14)',
                  color: 'var(--mt-cyan)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  flexShrink: 0
                }}
              >
                <Icon size={17} />
              </div>
              <div>
                <div style={{ fontWeight: 700, fontSize: 13.5, color: '#ffffff' }}>{title}</div>
                <div className="mt-muted" style={{ fontSize: 12 }}>{subtitle}</div>
              </div>
            </div>
          ))}
        </div>
      </div>

      <div style={{ marginTop: 4, marginBottom: 8 }}>
        <DeveloperPartnerFooter compact />
      </div>
    </section>
  );
};
