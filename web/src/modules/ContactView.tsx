import React from 'react';
import { CheckCircle2, MapPin, MessageCircle, PhoneCall } from 'lucide-react';
import { AppStrings } from '../i18n/strings';

interface ContactViewProps {
  strings: AppStrings;
}

const HELPLINES = [
  { id: 'landline', label: '24x7 Dispatch Landline', display: '0451-2 888 777', tel: '04512888777', testId: 'contact-call-landline' },
  { id: 'mobile1', label: '24x7 Priority Mobile 1', display: '7094888777', tel: '7094888777', testId: 'contact-call-mobile-1' },
  { id: 'mobile2', label: '24x7 Priority Mobile 2', display: '7603883344', tel: '7603883344', testId: 'contact-call-mobile-2' }
];

export const ContactView: React.FC<ContactViewProps> = ({ strings }) => {
  const whatsappUrl =
    'https://wa.me/917094888777?text=' +
    encodeURIComponent('Hello MAX TRACK Call Taxi Dindigul, I would like to book a cab.');

  return (
    <section data-testid="contact-screen">
      <div className="mt-card mt-card-gold">
        <div className="mt-section-label">{strings.contactHeroSubtitle}</div>
        <h1 className="mt-heading" style={{ marginBottom: 4 }}>{strings.contactHeroTitle}</h1>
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

      <div className="mt-card">
        <div className="mt-row-start" style={{ marginBottom: 8 }}>
          <MapPin size={18} color="#FFC107" />
          <div className="mt-section-label" style={{ marginBottom: 0 }}>{strings.headOfficeTitle}</div>
        </div>
        <div style={{ fontWeight: 700, fontSize: 14, marginBottom: 4 }}>
          MAX TRACK CALL TAXI &amp; CAB SERVICE
        </div>
        <p className="mt-muted" style={{ marginBottom: 12 }}>
          Palani Main Road, Near New Bus Stand, Dindigul, Tamil Nadu 624001, India.
        </p>
        <a
          href="https://www.google.com/maps/search/?api=1&query=10.3673,77.9803"
          target="_blank"
          rel="noopener noreferrer"
          className="mt-btn-outline"
          style={{ width: '100%' }}
        >
          <MapPin size={15} />
          <span>{strings.navigateOfficeCta}</span>
        </a>
      </div>

      <div className="mt-card">
        <div className="mt-section-label">{strings.customerAssuranceTitle}</div>
        <div style={{ display: 'grid', gap: 7, fontSize: 13, color: 'var(--mt-offwhite)' }}>
          {[
            'Clean AC Sedans, Innova Crystas & Tempo Travellers (TN57 Fleet)',
            'Verified Commercial Badge Drivers with Dindigul & Hill-Road Experience',
            'Transparent Fare Estimates & Printable Digital Invoices',
            '24x7 Live Dispatch & Emergency Assistance'
          ].map((line) => (
            <div key={line} className="mt-row-start">
              <CheckCircle2 size={15} color="#00E676" style={{ flexShrink: 0 }} />
              <span>{line}</span>
            </div>
          ))}
        </div>
      </div>

      <div style={{ textAlign: 'center', padding: '6px 0 12px', fontSize: 11.5, color: 'var(--mt-silver)' }}>
        DIGITAL PARTNER: <strong style={{ color: 'var(--mt-gold)' }}>JK LABS TN57</strong> •{' '}
        <a href="tel:9600664552" style={{ color: 'var(--mt-cyan)', textDecoration: 'none' }}>9600664552</a>
      </div>
    </section>
  );
};
