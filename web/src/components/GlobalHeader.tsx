import React from 'react';
import { Menu, PhoneCall, User } from 'lucide-react';
import { AppLanguage, AppStrings } from '../i18n/strings';

interface GlobalHeaderProps {
  strings: AppStrings;
  language: AppLanguage;
  onSelectLanguage: (lang: AppLanguage) => void;
  onToggleLanguage: () => void;
  onOpenMenu: () => void;
  onOpenProfile: () => void;
}

export const GlobalHeader: React.FC<GlobalHeaderProps> = ({
  language,
  onSelectLanguage,
  onToggleLanguage,
  onOpenMenu,
  onOpenProfile
}) => {
  const isTa = language === 'ta';

  return (
    <header className="mt-header mt-no-print" data-testid="global-header">
      <div className="mt-header-inner">
        {/* Left: Hamburger Menu + Brand Logo + Clean Wordmark */}
        <div className="mt-brand-group">
          <button
            type="button"
            className="mt-header-circle-btn"
            style={{ borderRadius: 11 }}
            onClick={onOpenMenu}
            data-testid="header-menu-button"
            aria-label={isTa ? 'பட்டி திற' : 'Open menu'}
          >
            <Menu size={18} />
          </button>
          <img
            src="/assets/max-track-logo.png"
            alt="MAX TRACK"
            className="mt-brand-logo"
          />
          <div className="mt-brand-title">
            <span className="mt-gold-text">MAX</span> TRACK
          </div>
        </div>

        {/* Right (Exact Order): [ தமிழ் | EN ] -> Phone Icon ONLY -> Customer Profile Icon */}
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
                : 'Helpline call 0451-2 888 777'
            }
            title="0451-2 888 777"
          >
            <PhoneCall size={16} />
          </a>

          <button
            type="button"
            className="mt-header-circle-btn"
            onClick={onOpenProfile}
            data-testid="header-profile-button"
            aria-label={isTa ? 'வாடிக்கையாளர் சுயவிவரம்' : 'Customer Profile'}
            title={isTa ? 'சுயவிவரம்' : 'Profile'}
          >
            <User size={16} />
          </button>
        </div>
      </div>
    </header>
  );
};
