import { Phone } from 'lucide-react';

interface DeveloperPartnerFooterProps {
  compact?: boolean;
}

export function DeveloperPartnerFooter({ compact = false }: DeveloperPartnerFooterProps) {
  return (
    <div
      className={`mt-partner-card ${compact ? 'compact' : ''}`}
      data-testid={compact ? 'partner-footer-compact' : 'partner-footer'}
    >
      <div
        style={{
          fontSize: compact ? 9 : 10,
          letterSpacing: '2px',
          fontWeight: 700,
          color: 'var(--mt-silver)'
        }}
      >
        DIGITAL PARTNER
      </div>
      <div
        style={{
          fontSize: compact ? 13 : 16,
          letterSpacing: '1.2px',
          fontWeight: 800,
          color: '#ffffff'
        }}
      >
        JK LABS TN57
      </div>
      <a
        href="tel:9600664552"
        onClick={(e) => e.stopPropagation()}
        className="mt-partner-pill"
        style={{
          fontSize: compact ? 11.5 : 13.5,
          padding: compact ? '4px 12px' : '5px 15px'
        }}
        data-testid={compact ? 'partner-call-compact' : 'partner-call-pill'}
      >
        <Phone size={compact ? 12 : 14} />
        <span>9600664552</span>
      </a>
    </div>
  );
}
