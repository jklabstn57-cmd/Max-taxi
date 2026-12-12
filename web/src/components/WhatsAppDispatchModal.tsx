import React, { useMemo, useState } from 'react';
import { Check, Copy, ExternalLink, MessageCircle, X } from 'lucide-react';
import { AppStrings } from '../i18n/strings';
import { Booking, FleetVehicle } from '../types/maxtrack';
import {
  buildWhatsAppShareUrl,
  buildWhatsAppTripCardMessage,
  WhatsAppCardLanguage
} from '../utils/whatsappCard';

interface WhatsAppDispatchModalProps {
  booking: Booking;
  vehicles: FleetVehicle[];
  strings: AppStrings;
  onClose: () => void;
}

export const WhatsAppDispatchModal: React.FC<WhatsAppDispatchModalProps> = ({
  booking,
  vehicles,
  strings,
  onClose
}) => {
  const [cardLang, setCardLang] = useState<WhatsAppCardLanguage>(
    strings.language === 'ta' ? 'BILINGUAL' : 'BILINGUAL'
  );
  const [recipient, setRecipient] = useState<'CUSTOMER' | 'DRIVER' | 'ANY'>('CUSTOMER');
  const [copied, setCopied] = useState(false);

  const message = useMemo(
    () => buildWhatsAppTripCardMessage(booking, vehicles, cardLang),
    [booking, vehicles, cardLang]
  );

  const targetPhone =
    recipient === 'CUSTOMER'
      ? booking.customerMobile
      : recipient === 'DRIVER'
        ? booking.assignedDriverMobile
        : undefined;

  const waUrl = useMemo(
    () => buildWhatsAppShareUrl(message, targetPhone),
    [message, targetPhone]
  );

  const handleCopy = async () => {
    try {
      if (navigator.clipboard) {
        await navigator.clipboard.writeText(message);
        setCopied(true);
        window.setTimeout(() => setCopied(false), 2000);
      }
    } catch {
      // Ignore clipboard failures
    }
  };

  return (
    <div className="mt-overlay" role="dialog" aria-modal="true" data-testid="whatsapp-dispatch-modal">
      <div className="mt-modal">
        <div className="mt-row" style={{ marginBottom: 10 }}>
          <div>
            <div className="mt-section-label" style={{ marginBottom: 2, color: '#25D366' }}>
              <MessageCircle size={13} style={{ verticalAlign: '-2px', marginRight: 5 }} />
              {strings.whatsappCardTitle}
            </div>
            <div className="mt-muted" style={{ fontSize: 11.5 }}>
              {booking.bookingRef} • {booking.pickupLocation} → {booking.dropLocation}
            </div>
          </div>
          <button
            type="button"
            className="mt-icon-btn"
            aria-label="Close WhatsApp Card"
            onClick={onClose}
          >
            <X size={18} />
          </button>
        </div>

        <div className="mt-label">Card Language</div>
        <div className="mt-chips-wrap" style={{ marginBottom: 10 }}>
          {(
            [
              { id: 'BILINGUAL', label: 'EN + தமிழ்' },
              { id: 'EN', label: 'English' },
              { id: 'TA', label: 'தமிழ்' }
            ] as Array<{ id: WhatsAppCardLanguage; label: string }>
          ).map((opt) => (
            <button
              key={opt.id}
              type="button"
              className={`mt-chip ${cardLang === opt.id ? 'active' : ''}`}
              data-testid={`wa-lang-${opt.id.toLowerCase()}`}
              onClick={() => setCardLang(opt.id)}
            >
              {opt.label}
            </button>
          ))}
        </div>

        <div className="mt-label">Send Directly To</div>
        <div className="mt-chips-wrap" style={{ marginBottom: 10 }}>
          <button
            type="button"
            className={`mt-chip ${recipient === 'CUSTOMER' ? 'active' : ''}`}
            onClick={() => setRecipient('CUSTOMER')}
          >
            Customer ({booking.customerMobile})
          </button>
          {booking.assignedDriverMobile && (
            <button
              type="button"
              className={`mt-chip ${recipient === 'DRIVER' ? 'active' : ''}`}
              onClick={() => setRecipient('DRIVER')}
            >
              Driver ({booking.assignedDriverMobile})
            </button>
          )}
          <button
            type="button"
            className={`mt-chip ${recipient === 'ANY' ? 'active' : ''}`}
            onClick={() => setRecipient('ANY')}
          >
            Choose Contact
          </button>
        </div>

        <pre
          data-testid="whatsapp-card-preview"
          style={{
            margin: '0 0 12px 0',
            padding: '11px 12px',
            borderRadius: 12,
            background: 'rgba(3, 11, 38, 0.85)',
            border: '1px solid rgba(37, 211, 102, 0.4)',
            color: '#edf2ff',
            fontSize: 12,
            lineHeight: 1.5,
            whiteSpace: 'pre-wrap',
            fontFamily: 'inherit',
            maxHeight: 240,
            overflowY: 'auto'
          }}
        >
          {message}
        </pre>

        <div className="mt-grid-2">
          <button
            type="button"
            className="mt-btn-outline"
            onClick={() => void handleCopy()}
          >
            {copied ? <Check size={15} color="#00E676" /> : <Copy size={15} />}
            <span>{copied ? 'COPIED' : 'COPY TEXT'}</span>
          </button>
          <a
            href={waUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="mt-btn-gold"
            style={{
              minHeight: 44,
              background: 'linear-gradient(90deg, #25D366, #128C7E)',
              color: '#030B26',
              textDecoration: 'none'
            }}
            data-testid="open-whatsapp-dispatch-link"
          >
            <ExternalLink size={15} />
            <span>{strings.openWhatsAppCta}</span>
          </a>
        </div>
      </div>
    </div>
  );
};
