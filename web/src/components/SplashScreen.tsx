import React, { useEffect } from 'react';

interface SplashScreenProps {
  onFinish: () => void;
  durationMs?: number;
}

export const SplashScreen: React.FC<SplashScreenProps> = ({ onFinish, durationMs = 1500 }) => {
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
      <div style={{ marginTop: 12 }}>
        <span className="mt-badge mt-badge-cyan">DINDIGUL • TAMIL NADU • 24x7</span>
      </div>

      <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 12 }}>
        <img
          src="/assets/max-track-logo.png"
          alt="MAX TRACK Brand Logo"
          style={{
            width: 118,
            height: 118,
            borderRadius: 28,
            border: '2px solid rgba(255, 193, 7, 0.85)',
            boxShadow: '0 0 38px rgba(0, 229, 255, 0.35)'
          }}
        />
        <div
          style={{
            fontFamily: "'Orbitron', sans-serif",
            fontSize: 32,
            fontWeight: 800,
            letterSpacing: 2.5
          }}
        >
          <span className="mt-gold-text">MAX</span> TRACK
        </div>
        <div
          style={{
            fontSize: 12,
            fontWeight: 800,
            letterSpacing: 2.6,
            color: 'var(--mt-cyan)'
          }}
        >
          NEXT GENERATION MOBILITY
        </div>
        <div style={{ fontSize: 13, fontWeight: 700, color: 'var(--mt-offwhite)' }}>
          DINDIGUL
        </div>
        <div className="mt-muted" style={{ fontSize: 11.5, marginTop: 6 }}>
          Tap anywhere to continue
        </div>
      </div>

      <div
        style={{
          borderTop: '1px solid rgba(0, 229, 255, 0.25)',
          paddingTop: 12,
          width: '100%',
          maxWidth: 320
        }}
      >
        <div style={{ fontSize: 10, letterSpacing: 2, color: 'var(--mt-silver)', fontWeight: 700 }}>
          DIGITAL PARTNER
        </div>
        <div style={{ fontSize: 13, fontWeight: 800, color: 'var(--mt-gold)', marginTop: 2 }}>
          JK LABS TN57
        </div>
        <div style={{ fontSize: 12, fontWeight: 700, color: 'var(--mt-offwhite)' }}>
          9600664552
        </div>
      </div>
    </div>
  );
};
