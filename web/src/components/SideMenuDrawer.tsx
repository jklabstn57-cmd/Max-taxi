import React from 'react';
import {
  BadgeIndianRupee,
  FileText,
  Globe,
  Info,
  Lock,
  ReceiptText,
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
  onOpenAbout: () => void;
  onOpenBookings: () => void;
  onOpenTariffs: () => void;
  onOpenTerms: () => void;
  onOpenPrivacy: () => void;
  onOpenProfiles: () => void;
  onOpenDriverDuty: () => void;
  onToggleLanguage: () => void;
  onOpenPartnerProfile: () => void;
  onShareApp: () => void;
}

export const SideMenuDrawer: React.FC<SideMenuDrawerProps> = ({
  strings,
  activeRole,
  activeDriverVehicle,
  onToggleActiveDriverDuty,
  onClose,
  onOpenAbout,
  onOpenBookings,
  onOpenTariffs,
  onOpenTerms,
  onOpenPrivacy,
  onOpenProfiles,
  onOpenDriverDuty,
  onToggleLanguage,
  onOpenPartnerProfile,
  onShareApp
}) => {
  const isTa = strings.language === 'ta';

  const coreItems = [
    {
      icon: Info,
      label: isTa ? 'அடிப்படை விவரங்கள் / MAX TRACK பற்றி' : 'Basic Details / About MAX TRACK',
      subtitle: isTa
        ? 'திண்டுக்கல் 24x7 மையம் • 0451-2 888 777'
        : '24x7 Dindigul Hub • 0451-2 888 777',
      action: onOpenAbout,
      testId: 'drawer-about-btn'
    },
    {
      icon: ReceiptText,
      label: isTa ? 'என் முன்பதிவுகள் & டிஜிட்டல் ரசீதுகள்' : 'My Bookings & Digital Invoices',
      subtitle: isTa
        ? 'பயண விவரம், ரசீது & PDF பதிவிறக்கம்'
        : 'Trip history, GST-ready digital invoice & PDF',
      action: onOpenBookings,
      testId: 'drawer-bookings-btn'
    },
    {
      icon: BadgeIndianRupee,
      label: isTa ? 'கட்டணம் & ரத்து விதிகள்' : 'Tariff & Cancellation Rules',
      subtitle: isTa
        ? '4/7/12+ சீட்டர் கட்டணம் & ரத்து விதிமுறைகள்'
        : '4S/7S/12+ live rates, batta & cancellation policy',
      action: onOpenTariffs,
      testId: 'drawer-tariffs-btn'
    },
    {
      icon: FileText,
      label: isTa ? 'விதிமுறைகள் & நிபந்தனைகள்' : 'Terms & Conditions',
      subtitle: isTa
        ? 'கட்டண கணக்கு, டோல், காத்திருப்பு & பாதுகாப்பு'
        : 'Billing, highway toll, waiting & safety terms',
      action: onOpenTerms,
      testId: 'drawer-terms-btn'
    },
    {
      icon: Lock,
      label: isTa ? 'தனியுரிமைக் கொள்கை' : 'Privacy Policy',
      subtitle: isTa
        ? 'GPS இடம், தொலைபேசி & கட்டண பாதுகாப்பு'
        : 'GPS location, phone & UPI data protection',
      action: onOpenPrivacy,
      testId: 'drawer-privacy-btn'
    }
  ];

  const utilityItems = [
    {
      icon: UserCircle2,
      label: isTa ? 'சுயவிவரங்கள் (வாடிக்கையாளர் / ஓட்டுநர்)' : 'Profiles (Customer / Driver / Fleet)',
      action: onOpenProfiles,
      testId: 'drawer-profiles-btn'
    },
    {
      icon: ShieldCheck,
      label: strings.drawerDuty,
      action: onOpenDriverDuty,
      testId: 'drawer-duty-btn'
    },
    {
      icon: Globe,
      label: isTa ? 'மொழி: தமிழ் / English' : 'Language: English / தமிழ்',
      action: onToggleLanguage,
      testId: 'drawer-language-btn'
    },
    {
      icon: Share2,
      label: strings.drawerShare,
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
                {isTa ? 'திண்டுக்கல் 24x7 கால் டாக்ஸி' : `Dindigul • ${USER_ROLE_DISPLAY[activeRole]}`}
              </div>
            </div>
          </div>
          <button
            type="button"
            className="mt-icon-btn"
            aria-label={isTa ? 'பட்டி மூடு' : 'Close menu'}
            onClick={onClose}
            data-testid="drawer-close-btn"
          >
            <X size={18} />
          </button>
        </div>

        {activeDriverVehicle && (
          <div
            style={{
              borderRadius: 14,
              border: '1px solid rgba(0, 229, 255, 0.35)',
              background: 'rgba(10, 36, 114, 0.5)',
              padding: '9px 11px',
              marginBottom: 4
            }}
            data-testid="drawer-driver-duty-card"
          >
            <div className="mt-row">
              <div style={{ minWidth: 0 }}>
                <div style={{ fontSize: 9.5, fontWeight: 800, color: 'var(--mt-gold)', letterSpacing: 0.7 }}>
                  {isTa ? 'ஓட்டுநர் பணி நிலை' : 'DRIVER DUTY TOGGLE'}
                </div>
                <div
                  style={{
                    fontSize: 11.5,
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
          {coreItems.map(({ icon: Icon, label, subtitle, action, testId }) => (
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
                <div style={{ fontSize: 10, fontWeight: 500, color: 'var(--mt-silver)' }}>{subtitle}</div>
              </div>
            </button>
          ))}

          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(2, minmax(0, 1fr))',
              gap: 6,
              marginTop: 4
            }}
          >
            {utilityItems.map(({ icon: Icon, label, action, testId }) => (
              <button
                key={testId}
                type="button"
                className="mt-btn-outline"
                style={{
                  justifyContent: 'flex-start',
                  textAlign: 'left',
                  padding: '7px 9px',
                  minHeight: 42,
                  fontSize: 11
                }}
                data-testid={testId}
                onClick={() => {
                  onClose();
                  action();
                }}
              >
                <Icon size={14} color="#00E5FF" style={{ flexShrink: 0 }} />
                <span
                  style={{
                    color: '#e6f0ff',
                    fontWeight: 700,
                    lineHeight: 1.2,
                    overflow: 'hidden',
                    textOverflow: 'ellipsis'
                  }}
                >
                  {label}
                </span>
              </button>
            ))}
          </div>
        </div>

        <div style={{ marginTop: 8 }}>
          <DeveloperPartnerFooter
            compact
            variant="drawer"
            onClick={() => {
              onClose();
              onOpenPartnerProfile();
            }}
          />
        </div>
      </div>
    </div>
  );
};
