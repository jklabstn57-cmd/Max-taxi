import React from 'react';
import {
  BadgeIndianRupee,
  Download,
  FileText,
  Globe,
  Info,
  Share2,
  ShieldCheck,
  UserCircle2,
  X
} from 'lucide-react';
import { AppStrings } from '../i18n/strings';
import { FleetVehicle, USER_ROLE_DISPLAY, UserRole } from '../types/maxtrack';
import { DeveloperPartnerFooter } from './DeveloperPartnerFooter';

interface SideMenuDrawerProps {
  strings: AppStrings;
  activeRole: UserRole;
  activeDriverVehicle?: FleetVehicle;
  onToggleActiveDriverDuty: (vehicle: FleetVehicle) => Promise<void>;
  onClose: () => void;
  onOpenTariffs: () => void;
  onOpenProfiles: () => void;
  onOpenDriverDuty: () => void;
  onToggleLanguage: () => void;
  onOpenInstallGuide: () => void;
  onOpenAbout: () => void;
  onOpenTerms: () => void;
  onShareApp: () => void;
}

export const SideMenuDrawer: React.FC<SideMenuDrawerProps> = ({
  strings,
  activeRole,
  activeDriverVehicle,
  onToggleActiveDriverDuty,
  onClose,
  onOpenTariffs,
  onOpenProfiles,
  onOpenDriverDuty,
  onToggleLanguage,
  onOpenInstallGuide,
  onOpenAbout,
  onOpenTerms,
  onShareApp
}) => {
  const items = [
    {
      icon: UserCircle2,
      label: strings.drawerProfiles,
      subtitle: 'Customer, Driver, Manager & Owner profiles',
      action: onOpenProfiles,
      testId: 'drawer-profiles-btn'
    },
    {
      icon: Globe,
      label: strings.drawerLanguage,
      subtitle: `Active: ${strings.languageFullName}`,
      action: onToggleLanguage,
      testId: 'drawer-language-btn'
    },
    {
      icon: BadgeIndianRupee,
      label: strings.drawerTariff,
      subtitle: '4 Seater, 7 Seater, 12+ Seater live rates',
      action: onOpenTariffs,
      testId: 'drawer-tariffs-btn'
    },
    {
      icon: ShieldCheck,
      label: strings.drawerDuty,
      subtitle: 'Switch any TN57 driver ON / OFF duty',
      action: onOpenDriverDuty,
      testId: 'drawer-duty-btn'
    },
    {
      icon: Download,
      label: strings.drawerInstall,
      subtitle: 'Install on Android / Chrome home screen',
      action: onOpenInstallGuide,
      testId: 'drawer-install-btn'
    },
    {
      icon: Info,
      label: strings.drawerAbout,
      subtitle: 'Dindigul fleet & mobility mission',
      action: onOpenAbout,
      testId: 'drawer-about-btn'
    },
    {
      icon: FileText,
      label: strings.drawerTerms,
      subtitle: 'Billing, toll, waiting & safety terms',
      action: onOpenTerms,
      testId: 'drawer-terms-btn'
    },
    {
      icon: Share2,
      label: strings.drawerShare,
      subtitle: 'Invite riders & partners',
      action: onShareApp,
      testId: 'drawer-share-btn'
    }
  ];

  return (
    <div
      className="mt-overlay"
      style={{ alignItems: 'stretch', justifyContent: 'flex-start', padding: 0 }}
      onClick={onClose}
      data-testid="side-menu-drawer"
    >
      <div className="mt-drawer" onClick={(e) => e.stopPropagation()}>
        <div className="mt-row" style={{ marginBottom: 4 }}>
          <div className="mt-row-start">
            <img src="/assets/max-track-logo.png" alt="MAX TRACK" className="mt-brand-logo" />
            <div style={{ minWidth: 0 }}>
              <div className="mt-brand-title">
                <span className="mt-gold-text">MAX</span> TRACK
              </div>
              <div className="mt-brand-sub">{strings.tagline}</div>
              <div style={{ fontSize: 10.5, color: 'var(--mt-silver)', marginTop: 1 }}>
                Phase 1 Operational Trial • {USER_ROLE_DISPLAY[activeRole]}
              </div>
            </div>
          </div>
          <button type="button" className="mt-icon-btn" aria-label="Close menu" onClick={onClose}>
            <X size={18} />
          </button>
        </div>

        {activeDriverVehicle && (
          <div
            style={{
              borderRadius: 14,
              border: '1px solid rgba(0, 229, 255, 0.35)',
              background: 'rgba(10, 36, 114, 0.5)',
              padding: '10px 12px',
              marginBottom: 4
            }}
            data-testid="drawer-driver-duty-card"
          >
            <div className="mt-row">
              <div style={{ minWidth: 0 }}>
                <div style={{ fontSize: 10, fontWeight: 800, color: 'var(--mt-gold)', letterSpacing: 0.7 }}>
                  DRIVER DUTY TOGGLE
                </div>
                <div
                  style={{
                    fontSize: 12,
                    fontWeight: 700,
                    color: '#ffffff',
                    whiteSpace: 'nowrap',
                    overflow: 'hidden',
                    textOverflow: 'ellipsis'
                  }}
                >
                  {activeDriverVehicle.regNumber} • {activeDriverVehicle.driverName}
                </div>
              </div>
              <label className="mt-switch" aria-label="Toggle active driver duty">
                <input
                  type="checkbox"
                  checked={activeDriverVehicle.onDuty}
                  onChange={() => onToggleActiveDriverDuty(activeDriverVehicle)}
                  data-testid="drawer-active-duty-switch"
                />
                <span className="mt-switch-slider" />
              </label>
            </div>
          </div>
        )}

        <div style={{ display: 'flex', flexDirection: 'column', gap: 6, flex: 1 }}>
          {items.map(({ icon: Icon, label, subtitle, action, testId }) => (
            <button
              key={testId}
              type="button"
              className="mt-btn-outline"
              style={{
                justifyContent: 'flex-start',
                width: '100%',
                textAlign: 'left',
                padding: '9px 11px',
                minHeight: 48
              }}
              data-testid={testId}
              onClick={() => {
                onClose();
                action();
              }}
            >
              <Icon size={17} color="#FFC107" style={{ flexShrink: 0 }} />
              <div style={{ minWidth: 0 }}>
                <div style={{ fontSize: 12.5, fontWeight: 700, color: '#ffffff' }}>{label}</div>
                <div style={{ fontSize: 10.5, fontWeight: 500, color: 'var(--mt-silver)' }}>{subtitle}</div>
              </div>
            </button>
          ))}
        </div>

        <div style={{ marginTop: 8 }}>
          <DeveloperPartnerFooter compact />
        </div>
      </div>
    </div>
  );
};
