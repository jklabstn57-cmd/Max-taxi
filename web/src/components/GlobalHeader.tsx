import React from 'react';
import { Download, Menu, PhoneCall, User } from 'lucide-react';
import { AppLanguage, AppStrings } from '../i18n/strings';

interface GlobalHeaderProps {
  strings: AppStrings;
  language: AppLanguage;
  onToggleLanguage: () => void;
  onInstallClick: () => void;
  onOpenMenu: () => void;
  onOpenProfile: () => void;
  isStandaloneInstalled?: boolean;
}

export const GlobalHeader: React.FC<GlobalHeaderProps> = ({
  language,
  onToggleLanguage,
  onInstallClick,
  onOpenMenu,
  onOpenProfile,
  isStandaloneInstalled = false
}) => {
  const isTa = language === 'ta';
  const nextLangLabel = isTa ? 'EN' : 'தமிழ்';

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

        {/* Right (Exact Order): [ 📥 ] -> [ EN / தமிழ் ] -> [ 📞 ] -> [ 👤 ] */}
        <div className="mt-header-actions">
          <button
            type="button"
            className="mt-header-circle-btn mt-header-install-circle"
            onClick={onInstallClick}
            data-testid="header-install-button"
            aria-label={
              isStandaloneInstalled
                ? isTa
                  ? 'ஆப் நிறுவப்பட்டது'
                  : 'App installed'
                : isTa
                  ? 'ஆப் பதிவிறக்கம் / நிறுவுக'
                  : 'Download or Install App'
            }
            title={isTa ? 'ஆப் பதிவிறக்கம் / நிறுவுக' : 'Download / Install App'}
          >
            <Download size={16} />
          </button>

          <button
            type="button"
            className="mt-header-circle-btn mt-header-lang-circle"
            onClick={onToggleLanguage}
            data-testid="header-language-toggle"
            aria-label={isTa ? 'Switch to English' : 'தமிழுக்கு மாற்றுக'}
            title={isTa ? 'Switch to English' : 'தமிழுக்கு மாற்றுக'}
            style={{ fontSize: isTa ? 11.5 : 9 }}
          >
            {nextLangLabel}
          </button>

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
