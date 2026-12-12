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

interface SideMenuDrawerProps {
  strings: AppStrings;
  onClose: () => void;
  onOpenTariffs: () => void;
  onOpenProfiles: () => void;
  onJumpToDuty: () => void;
  onToggleLanguage: () => void;
  onOpenInstallGuide: () => void;
  onOpenAbout: () => void;
  onOpenTerms: () => void;
  onShareApp: () => void;
}

export const SideMenuDrawer: React.FC<SideMenuDrawerProps> = ({
  strings,
  onClose,
  onOpenTariffs,
  onOpenProfiles,
  onJumpToDuty,
  onToggleLanguage,
  onOpenInstallGuide,
  onOpenAbout,
  onOpenTerms,
  onShareApp
}) => {
  const items = [
    { icon: BadgeIndianRupee, label: strings.drawerTariff, action: onOpenTariffs },
    { icon: ShieldCheck, label: strings.drawerDuty, action: onJumpToDuty },
    { icon: UserCircle2, label: strings.drawerProfiles, action: onOpenProfiles },
    { icon: Globe, label: strings.drawerLanguage, action: onToggleLanguage },
    { icon: Download, label: strings.drawerInstall, action: onOpenInstallGuide },
    { icon: Info, label: strings.drawerAbout, action: onOpenAbout },
    { icon: FileText, label: strings.drawerTerms, action: onOpenTerms },
    { icon: Share2, label: strings.drawerShare, action: onShareApp }
  ];

  return (
    <div
      className="mt-overlay"
      style={{ alignItems: 'stretch', justifyContent: 'flex-start', padding: 0 }}
      onClick={onClose}
      data-testid="side-menu-drawer"
    >
      <div className="mt-drawer" onClick={(e) => e.stopPropagation()}>
        <div className="mt-row" style={{ marginBottom: 10 }}>
          <div className="mt-row-start">
            <img src="/assets/max-track-logo.png" alt="MAX TRACK" className="mt-brand-logo" />
            <div>
              <div className="mt-brand-title">
                <span className="mt-gold-text">MAX</span> TRACK
              </div>
              <div className="mt-brand-sub">{strings.locationShort} • TN57</div>
            </div>
          </div>
          <button type="button" className="mt-icon-btn" aria-label="Close menu" onClick={onClose}>
            <X size={18} />
          </button>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: 6, flex: 1 }}>
          {items.map(({ icon: Icon, label, action }) => (
            <button
              key={label}
              type="button"
              className="mt-btn-outline"
              style={{ justifyContent: 'flex-start', width: '100%' }}
              onClick={() => {
                onClose();
                action();
              }}
            >
              <Icon size={17} color="#FFC107" />
              <span>{label}</span>
            </button>
          ))}
        </div>

        <div
          style={{
            borderTop: '1px solid rgba(0,229,255,0.22)',
            paddingTop: 12,
            fontSize: 11,
            color: 'var(--mt-silver)',
            textAlign: 'center'
          }}
        >
          <div style={{ letterSpacing: 1.5, fontWeight: 700 }}>DIGITAL PARTNER</div>
          <div style={{ color: 'var(--mt-gold)', fontWeight: 800, marginTop: 2 }}>
            JK LABS TN57 • 9600664552
          </div>
        </div>
      </div>
    </div>
  );
};
