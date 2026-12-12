import React, { useEffect } from 'react';
import { MapPin } from 'lucide-react';
import { AppStrings } from '../i18n/strings';
import { DeveloperPartnerFooter } from './DeveloperPartnerFooter';

interface SplashScreenProps {
  strings: AppStrings;
  onFinish: () => void;
  durationMs?: number;
}

export const SplashScreen: React.FC<SplashScreenProps> = ({
  strings,
  onFinish,
  durationMs = 2200
}) => {
  useEffect(() => {
    if (durationMs <= 0) return;
    const timer = window.setTimeout(onFinish, durationMs);
    return () => window.clearTimeout(timer);
  }, [durationMs, onFinish]);

  return (
    <div
      className="mt-splash"
      data-testid="splash-screen"
      role="button"
      tabIndex={0}
      aria-label="Enter MAX TRACK Call Taxi"
      onClick={onFinish}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ') onFinish();
      }}
    >
      <div />

      <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 10 }}>
        <div
          style={{
            padding: 3,
            borderRadius: 30,
            background: 'linear-gradient(135deg, #FFC107, #00E5FF, #FF9800)',
            boxShadow: '0 0 42px rgba(0, 229, 255, 0.38)'
          }}
        >
          <img
            src="/assets/max-track-logo.png"
            alt="MAX TRACK Brand Logo"
            style={{
              width: 136,
              height: 136,
              borderRadius: 28,
              display: 'block',
              objectFit: 'cover'
            }}
          />
        </div>

        <div
          style={{
            fontFamily: "'Orbitron', sans-serif",
            fontSize: 34,
            fontWeight: 800,
            letterSpacing: 2.2,
            marginTop: 10
          }}
        >
          <span className="mt-gold-text">MAX</span> TRACK
        </div>

        <div
          className="mt-splash-pulse"
          style={{
            fontSize: 12.5,
            fontWeight: 800,
            letterSpacing: 3,
            color: 'var(--mt-cyan)'
          }}
        >
          {strings.tagline}
        </div>

        <div
          style={{
            display: 'inline-flex',
            alignItems: 'center',
            gap: 6,
            padding: '5px 14px',
            borderRadius: 999,
            border: '1px solid rgba(255, 193, 7, 0.55)',
            background: 'rgba(6, 20, 64, 0.8)',
            color: 'var(--mt-gold)',
            fontSize: 12.5,
            fontWeight: 800,
            letterSpacing: 2
          }}
        >
          <MapPin size={14} color="#FFC107" />
          <span>{strings.locationShort}</span>
        </div>

        <div className="mt-splash-bar-track" style={{ marginTop: 12 }}>
          <div className="mt-splash-bar-fill" />
        </div>
      </div>

      <DeveloperPartnerFooter />
    </div>
  );
};
