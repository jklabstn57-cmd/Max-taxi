import React from 'react';
import { PhoneCall } from 'lucide-react';
import { AppLanguage, AppStrings } from '../i18n/strings';

interface GlobalHeaderProps {
  strings: AppStrings;
  language: AppLanguage;
  onSelectLanguage: (lang: AppLanguage) => void;
  onToggleLanguage: () => void;
}

export const GlobalHeader: React.FC<GlobalHeaderProps> = ({
  strings,
  language,
  onSelectLanguage,
  onToggleLanguage
}) => {
  const isTa = language === 'ta';

  return (
    <header className="mt-header mt-no-print" data-testid="global-header">
      <div className="mt-header-inner">
        {/* Brand Logo & Clean Wordmark */}
        <div className="mt-brand-group">
          <img
            src="/assets/max-track-logo.png"
            alt="MAX TRACK"
            className="mt-brand-logo"
          />
          <div className="mt-brand-title">
            <span className="mt-gold-text">MAX</span> TRACK
          </div>
        </div>

        {/* Minimalist Actions: Sleek [ தமிழ் | EN ] Toggle + Emergency Call */}
        <div className="mt-header-actions">
          <div
            className="mt-lang-segmented"
            role="group"
            aria-label={isTa ? 'மொழி மாற்றம்' : 'Switch language'}
            data-testid="header-language-toggle"
            onClick={(e) => {
              if (e.target === e.currentTarget) onToggleLanguage();
            }}
          >
            <button
              type="button"
              className={`mt-lang-seg-btn ${isTa ? 'active' : ''}`}
              aria-pressed={isTa}
              data-testid="lang-opt-ta"
              onClick={() => onSelectLanguage('ta')}
            >
              தமிழ்
            </button>
            <button
              type="button"
              className={`mt-lang-seg-btn ${!isTa ? 'active' : ''}`}
              aria-pressed={!isTa}
              data-testid="lang-opt-en"
              onClick={() => onSelectLanguage('en')}
            >
              EN
            </button>
          </div>

          <a
            href="tel:04512888777"
            className="mt-sos-icon-btn"
            data-testid="header-emergency-call"
            aria-label={
              isTa
                ? 'அவசர அழைப்பு 0451-2 888 777'
                : 'Emergency call 0451-2 888 777'
            }
            title="0451-2 888 777"
          >
            <PhoneCall size={16} />
            <span className="mt-sos-label">{strings.sosBadge}</span>
          </a>
        </div>
      </div>
    </header>
  );
};
