import { Globe, Phone } from 'lucide-react';

interface DeveloperPartnerFooterProps {
  compact?: boolean;
  variant?: 'splash' | 'drawer';
  onClick?: () => void;
}

export function DeveloperPartnerFooter({
  compact = false,
  variant = 'splash',
  onClick
}: DeveloperPartnerFooterProps) {
  if (variant === 'drawer') {
    return (
      <div
        role={onClick ? 'button' : undefined}
        tabIndex={onClick ? 0 : undefined}
        onClick={onClick}
        onKeyDown={(e) => {
          if (onClick && (e.key === 'Enter' || e.key === ' ')) {
            e.preventDefault();
            onClick();
          }
        }}
        className="mt-partner-card compact"
        style={{
          cursor: onClick ? 'pointer' : 'default',
          borderColor: 'rgba(255, 193, 7, 0.45)',
          background: 'linear-gradient(145deg, rgba(10, 32, 92, 0.85), rgba(3, 11, 38, 0.96))'
        }}
        data-testid="drawer-partner-card"
      >
        <div
          style={{
            fontSize: 9.5,
            letterSpacing: '1.2px',
            fontWeight: 800,
            color: '#ffc107'
          }}
        >
          Digital Partner: JK RD INNOVATIONS
        </div>
        <div
          style={{
            fontSize: 10.5,
            fontWeight: 600,
            color: '#dbe8ff',
            display: 'flex',
            alignItems: 'center',
            gap: 4,
            justifyContent: 'center',
            flexWrap: 'wrap'
          }}
        >
          <Globe size={11} color="#00e5ff" />
          <span>Dindigul, Tamil Nadu • www.jkrdinnovations.com</span>
        </div>
        <a
          href="tel:9600664552"
          onClick={(e) => e.stopPropagation()}
          className="mt-partner-pill"
          style={{
            fontSize: 11,
            padding: '4px 12px',
            marginTop: 2
          }}
          data-testid="partner-call-compact"
        >
          <Phone size={11} />
          <span>9600664552</span>
        </a>
      </div>
    );
  }

  return (
    <div
      className={`mt-partner-card ${compact ? 'compact' : ''}`}
      data-testid={compact ? 'partner-footer-compact' : 'partner-footer'}
      onClick={onClick}
      style={{ cursor: onClick ? 'pointer' : 'default' }}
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
