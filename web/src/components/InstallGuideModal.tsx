import React from 'react';
import { CheckCircle2, Download, Smartphone, X } from 'lucide-react';
import { AppLanguage } from '../i18n/strings';

interface InstallGuideModalProps {
  language?: AppLanguage;
  canPromptInstall: boolean;
  isStandaloneInstalled: boolean;
  installOutcome: 'idle' | 'accepted' | 'dismissed' | 'installed';
  onTriggerPrompt: () => Promise<'accepted' | 'dismissed' | 'unavailable'>;
  onClose: () => void;
}

export const InstallGuideModal: React.FC<InstallGuideModalProps> = ({
  language = 'ta',
  canPromptInstall,
  isStandaloneInstalled,
  installOutcome,
  onTriggerPrompt,
  onClose
}) => {
  const isTa = language === 'ta';

  return (
    <div className="mt-overlay" role="dialog" aria-modal="true" data-testid="install-guide-modal">
      <div className="mt-modal">
        <div className="mt-row" style={{ marginBottom: 12 }}>
          <div className="mt-row-start">
            <Smartphone size={20} color="#FFC107" />
            <div>
              <div className="mt-section-label" style={{ marginBottom: 0 }}>
                {isTa ? 'ஆப் பதிவிறக்கம் & PWA' : 'APP DOWNLOAD & PWA INSTALL'}
              </div>
              <h2 className="mt-heading" style={{ margin: 0, fontSize: 18 }}>
                {isTa ? 'MAX TRACK செயலி நிறுவுக' : 'Install MAX TRACK App'}
              </h2>
            </div>
          </div>
          <button
            type="button"
            className="mt-icon-btn"
            aria-label={isTa ? 'மூடு' : 'Close install guide'}
            onClick={onClose}
          >
            <X size={18} />
          </button>
        </div>

        {isStandaloneInstalled ? (
          <div className="mt-banner mt-banner-cyan">
            <span className="mt-row-start">
              <CheckCircle2 size={16} color="#00E676" />
              <span>
                {isTa
                  ? 'MAX TRACK செயலி ஏற்கனவே உங்கள் சாதனத்தில் நிறுவப்பட்டுள்ளது.'
                  : 'MAX TRACK is running in installed standalone app mode.'}
              </span>
            </span>
          </div>
        ) : canPromptInstall ? (
          <div style={{ marginBottom: 14 }}>
            <p className="mt-muted" style={{ marginBottom: 12 }}>
              {isTa
                ? 'உங்கள் உலாவி நேரடி செயலி நிறுவலை ஆதரிக்கிறது. கீழே உள்ள பொத்தானைத் தட்டி MAX TRACK-ஐ உங்கள் முகப்புத் திரையில் சேர்க்கவும்.'
                : 'Your browser supports direct PWA installation. Tap the button below to add MAX TRACK to your home screen.'}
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
              <span>{isTa ? 'இப்போதே நிறுவுக' : 'INSTALL MAX TRACK NOW'}</span>
            </button>
          </div>
        ) : (
          <div className="mt-card" style={{ marginBottom: 12 }}>
            <div style={{ fontWeight: 800, color: 'var(--mt-gold)', marginBottom: 8 }}>
              {isTa
                ? 'Android & Chrome-இல் நிறுவுவது எப்படி'
                : 'How to Install in Google Chrome (Android)'}
            </div>
            <ol
              style={{
                margin: 0,
                paddingLeft: 18,
                display: 'grid',
                gap: 7,
                fontSize: 13,
                color: 'var(--mt-offwhite)'
              }}
            >
              <li>
                {isTa
                  ? 'இந்த இணையதளத்தை Google Chrome (Android) அல்லது Safari (iOS) வழியாக திறக்கவும்.'
                  : 'Open this live HTTPS URL in Google Chrome on your Android phone.'}
              </li>
              <li>
                {isTa
                  ? 'உலாவி மேலே உள்ள (⋮) மெனு அல்லது Share பொத்தானைத் தட்டவும்.'
                  : 'Tap the Chrome menu (⋮) in the top-right corner.'}
              </li>
              <li>
                {isTa
                  ? '"Install app" அல்லது "Add to Home screen" என்பதைத் தேர்ந்தெடுக்கவும்.'
                  : 'Select Install app (or Add to Home screen).'}
              </li>
              <li>
                {isTa
                  ? 'உறுதிப்படுத்தியவுடன் MAX TRACK தனி செயலியாக உங்கள் போனில் இயங்கும்.'
                  : 'Confirm Install and launch MAX TRACK directly from your home screen in fullscreen mode.'}
              </li>
            </ol>
          </div>
        )}

        {installOutcome === 'dismissed' && (
          <div className="mt-banner mt-banner-amber">
            {isTa
              ? 'நிறுவல் ரத்து செய்யப்பட்டது. எப்போது வேண்டுமானாலும் மேலே உள்ள 📥 பொத்தான் மூலம் நிறுவலாம்.'
              : 'Installation was dismissed. You can install anytime from the header download icon or Chrome menu.'}
          </div>
        )}

        <button type="button" className="mt-btn-outline" style={{ width: '100%' }} onClick={onClose}>
          {isTa ? 'மூடு' : 'CLOSE'}
        </button>
      </div>
    </div>
  );
};
