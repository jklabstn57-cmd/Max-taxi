import React from 'react';
import { CheckCircle2, Download, Smartphone, X } from 'lucide-react';

interface InstallGuideModalProps {
  canPromptInstall: boolean;
  isStandaloneInstalled: boolean;
  installOutcome: 'idle' | 'accepted' | 'dismissed' | 'installed';
  onTriggerPrompt: () => Promise<'accepted' | 'dismissed' | 'unavailable'>;
  onClose: () => void;
}

export const InstallGuideModal: React.FC<InstallGuideModalProps> = ({
  canPromptInstall,
  isStandaloneInstalled,
  installOutcome,
  onTriggerPrompt,
  onClose
}) => {
  return (
    <div className="mt-overlay" role="dialog" aria-modal="true" data-testid="install-guide-modal">
      <div className="mt-modal">
        <div className="mt-row" style={{ marginBottom: 12 }}>
          <div className="mt-row-start">
            <Smartphone size={20} color="#FFC107" />
            <div>
              <div className="mt-section-label" style={{ marginBottom: 0 }}>PROGRESSIVE WEB APP</div>
              <h2 className="mt-heading" style={{ margin: 0, fontSize: 18 }}>
                Install MAX TRACK App
              </h2>
            </div>
          </div>
          <button type="button" className="mt-icon-btn" aria-label="Close install guide" onClick={onClose}>
            <X size={18} />
          </button>
        </div>

        {isStandaloneInstalled ? (
          <div className="mt-banner mt-banner-cyan">
            <span className="mt-row-start">
              <CheckCircle2 size={16} color="#00E676" />
              <span>MAX TRACK is running in installed standalone app mode.</span>
            </span>
          </div>
        ) : canPromptInstall ? (
          <div style={{ marginBottom: 14 }}>
            <p className="mt-muted" style={{ marginBottom: 12 }}>
              Your browser supports direct PWA installation. Tap the button below to launch the Chrome
              install dialog and add MAX TRACK to your Android home screen.
            </p>
            <button
              type="button"
              className="mt-btn-gold"
              data-testid="pwa-direct-install-button"
              onClick={() => {
                void onTriggerPrompt();
              }}
            >
              <Download size={17} />
              <span>INSTALL MAX TRACK NOW</span>
            </button>
          </div>
        ) : (
          <div className="mt-card" style={{ marginBottom: 12 }}>
            <div style={{ fontWeight: 800, color: 'var(--mt-gold)', marginBottom: 8 }}>
              How to Install in Google Chrome (Android)
            </div>
            <ol style={{ margin: 0, paddingLeft: 18, display: 'grid', gap: 7, fontSize: 13, color: 'var(--mt-offwhite)' }}>
              <li>Open this live HTTPS URL in <strong>Google Chrome</strong> on your Android phone.</li>
              <li>Tap the <strong>Chrome menu (⋮)</strong> in the top-right corner.</li>
              <li>Select <strong>Install app</strong> (or <strong>Add to Home screen</strong>).</li>
              <li>Confirm <strong>Install</strong> and launch <strong>MAX TRACK</strong> directly from your home screen in fullscreen standalone mode.</li>
            </ol>
          </div>
        )}

        {installOutcome === 'dismissed' && (
          <div className="mt-banner mt-banner-amber">
            Installation was dismissed. You can install anytime from this menu or Chrome menu (⋮) → Install app.
          </div>
        )}

        <button type="button" className="mt-btn-outline" style={{ width: '100%' }} onClick={onClose}>
          CLOSE
        </button>
      </div>
    </div>
  );
};
