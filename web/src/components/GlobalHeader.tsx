import React from 'react';
import { Download, Globe, MapPin, Menu, PhoneCall, User } from 'lucide-react';
import { AppStrings } from '../i18n/strings';
import { USER_ROLE_DISPLAY, UserRole } from '../types/maxtrack';

interface GlobalHeaderProps {
  strings: AppStrings;
  activeRole: UserRole;
  isStandaloneInstalled: boolean;
  canPromptInstall: boolean;
  onOpenMenu: () => void;
  onOpenProfiles: () => void;
  onToggleLanguage: () => void;
  onInstallClick: () => void;
}

export const GlobalHeader: React.FC<GlobalHeaderProps> = ({
  strings,
  activeRole,
  isStandaloneInstalled,
  canPromptInstall,
  onOpenMenu,
  onOpenProfiles,
  onToggleLanguage,
  onInstallClick
}) => {
  return (
    <header className="mt-header mt-no-print" data-testid="global-header">
      <div className="mt-header-inner">
        <div className="mt-brand-group">
          <button
            type="button"
            className="mt-icon-btn"
            aria-label="Open navigation menu"
            data-testid="header-menu-button"
            onClick={onOpenMenu}
          >
            <Menu size={20} />
          </button>

          <img
            src="/assets/max-track-logo.png"
            alt="MAX TRACK"
            className="mt-brand-logo"
          />

          <div className="mt-brand-text">
            <div className="mt-brand-title">
              <span className="mt-gold-text">MAX</span> TRACK
            </div>
            <div className="mt-brand-sub">{strings.tagline}</div>
          </div>
        </div>

        <div className="mt-header-actions">
          <button
            type="button"
            className="mt-pill-btn"
            data-testid="header-language-toggle"
            aria-label="Switch language"
            onClick={onToggleLanguage}
          >
            <Globe size={14} />
            <span>{strings.toggleLabel}</span>
          </button>

          <button
            type="button"
            className="mt-icon-btn"
            style={{ borderColor: 'var(--mt-border-gold)', color: 'var(--mt-gold)' }}
            aria-label={`User Profiles (${USER_ROLE_DISPLAY[activeRole]})`}
            title={`User Profiles (${USER_ROLE_DISPLAY[activeRole]})`}
            data-testid="header-profile-button"
            onClick={onOpenProfiles}
          >
            <User size={19} />
          </button>
        </div>
      </div>

      <div className="mt-subbar">
        <span className="mt-location-chip" data-testid="header-location">
          <MapPin size={13} color="#FFC107" />
          <span>{strings.locationShort}</span>
        </span>

        <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
          {!isStandaloneInstalled ? (
            <button
              type="button"
              className="mt-pill-btn mt-pill-gold"
              data-testid="header-install-button"
              onClick={onInstallClick}
            >
              <Download size={13} />
              <span>{canPromptInstall ? strings.installAppCta : strings.installAppCta}</span>
            </button>
          ) : (
            <span className="mt-badge mt-badge-green" data-testid="header-pwa-installed">
              {strings.installedBadge}
            </span>
          )}

          <a
            href="tel:04512888777"
            className="mt-pill-btn mt-pill-sos"
            data-testid="header-emergency-call"
            aria-label="Emergency call 0451-2 888 777"
          >
            <PhoneCall size={13} />
            <span>0451-2 888 777</span>
          </a>
        </div>
      </div>
    </header>
  );
};
