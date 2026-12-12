import React, { useState } from 'react';
import { Pencil, Save, Sparkles, X } from 'lucide-react';
import { AppStrings, ENGLISH_STRINGS } from '../i18n/strings';
import { TariffPlan, formatInr } from '../types/maxtrack';
import { extractHillChargeInr } from '../utils/tourAndTariffEngine';
import { FareAdvisorModal } from './FareAdvisorModal';

interface TariffManagerModalProps {
  tariffs: TariffPlan[];
  strings?: AppStrings;
  onSaveTariff: (
    tariff: TariffPlan,
    rates: {
      baseFareInr: number;
      baseKmIncluded: number;
      perKmRateInr: number;
      outstationPerKmInr: number;
      driverBattaInr: number;
      waitingChargePerHourInr: number;
      airportFlatFareInr: number;
      hillChargeInr?: number;
    }
  ) => Promise<void>;
  onClose: () => void;
}

export const TariffManagerModal: React.FC<TariffManagerModalProps> = ({
  tariffs,
  strings = ENGLISH_STRINGS,
  onSaveTariff,
  onClose
}) => {
  const [showFareAdvisor, setShowFareAdvisor] = useState(false);
  const [editing, setEditing] = useState<TariffPlan | null>(null);
  const [baseFare, setBaseFare] = useState('250');
  const [baseKm, setBaseKm] = useState('5');
  const [perKm, setPerKm] = useState('16');
  const [outstationKm, setOutstationKm] = useState('14');
  const [batta, setBatta] = useState('400');
  const [hillCharge, setHillCharge] = useState('350');
  const [waiting, setWaiting] = useState('120');
  const [airportFlat, setAirportFlat] = useState('1650');
  const [statusMsg, setStatusMsg] = useState<string | null>(null);

  const openEditor = (t: TariffPlan) => {
    setEditing(t);
    setBaseFare(String(t.baseFareInr));
    setBaseKm(String(t.baseKmIncluded));
    setPerKm(String(t.perKmRateInr));
    setOutstationKm(String(t.outstationPerKmInr));
    setBatta(String(t.driverBattaInr));
    setHillCharge(String(extractHillChargeInr(t)));
    setWaiting(String(t.waitingChargePerHourInr));
    setAirportFlat(String(t.airportFlatFareInr));
    setStatusMsg(null);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editing) return;
    try {
      await onSaveTariff(editing, {
        baseFareInr: Number(baseFare) || 0,
        baseKmIncluded: Number(baseKm) || 0,
        perKmRateInr: Number(perKm) || 0,
        outstationPerKmInr: Number(outstationKm) || 0,
        driverBattaInr: Number(batta) || 0,
        waitingChargePerHourInr: Number(waiting) || 0,
        airportFlatFareInr: Number(airportFlat) || 0,
        hillChargeInr: Number(hillCharge) || 0
      });
      setStatusMsg(`Saved & synced ${editing.title} rates across Booking, Tours, AI & Invoices.`);
      setEditing(null);
    } catch (err) {
      setStatusMsg(err instanceof Error ? err.message : 'Unable to save tariff.');
    }
  };

  return (
    <div className="mt-overlay" role="dialog" aria-modal="true" data-testid="tariff-manager-modal">
      <div className="mt-modal">
        <div className="mt-row" style={{ marginBottom: 12 }}>
          <div>
            <div className="mt-section-label" style={{ marginBottom: 2 }}>
              {editing ? `EDIT ${editing.title.toUpperCase()}` : 'MAX TRACK TARIFF CARD'}
            </div>
            <div className="mt-muted" style={{ fontSize: 12 }}>
              {editing ? editing.subtitle : 'Tap any category to edit live Dindigul rates'}
            </div>
          </div>
          <button type="button" className="mt-icon-btn" aria-label="Close tariff manager" onClick={onClose}>
            <X size={18} />
          </button>
        </div>

        {statusMsg && <div className="mt-banner mt-banner-cyan">{statusMsg}</div>}

        {editing ? (
          <form onSubmit={handleSave}>
            <div className="mt-grid-2">
              <div className="mt-field">
                <label className="mt-label">Local Base Fare (₹)</label>
                <input className="mt-input" type="number" value={baseFare} onChange={(e) => setBaseFare(e.target.value)} />
              </div>
              <div className="mt-field">
                <label className="mt-label">Included Base KM</label>
                <input className="mt-input" type="number" value={baseKm} onChange={(e) => setBaseKm(e.target.value)} />
              </div>
              <div className="mt-field">
                <label className="mt-label">Extra Local ₹ / km</label>
                <input className="mt-input" type="number" value={perKm} onChange={(e) => setPerKm(e.target.value)} />
              </div>
              <div className="mt-field">
                <label className="mt-label">Outstation ₹ / km</label>
                <input className="mt-input" type="number" value={outstationKm} onChange={(e) => setOutstationKm(e.target.value)} />
              </div>
              <div className="mt-field">
                <label className="mt-label">Driver Batta (₹/day)</label>
                <input className="mt-input" type="number" value={batta} onChange={(e) => setBatta(e.target.value)} />
              </div>
              <div className="mt-field">
                <label className="mt-label">Hill Charge (₹/day)</label>
                <input className="mt-input" type="number" value={hillCharge} onChange={(e) => setHillCharge(e.target.value)} />
              </div>
              <div className="mt-field">
                <label className="mt-label">Waiting Charge (₹/hr)</label>
                <input className="mt-input" type="number" value={waiting} onChange={(e) => setWaiting(e.target.value)} />
              </div>
              <div className="mt-field">
                <label className="mt-label">Madurai Airport Flat (₹)</label>
                <input className="mt-input" type="number" value={airportFlat} onChange={(e) => setAirportFlat(e.target.value)} />
              </div>
            </div>
            <div className="mt-grid-2">
              <button type="button" className="mt-btn-outline" onClick={() => setEditing(null)}>
                CANCEL
              </button>
              <button type="submit" className="mt-btn-gold" style={{ minHeight: 44 }} data-testid="tariff-save-button">
                <Save size={15} />
                <span>SAVE &amp; SYNC</span>
              </button>
            </div>
          </form>
        ) : (
          <>
            <div style={{ display: 'grid', gap: 10 }}>
              {tariffs.map((t) => (
                <div
                  key={t.id}
                  className="mt-card"
                  style={{ marginBottom: 0, cursor: 'pointer' }}
                  onClick={() => openEditor(t)}
                  data-testid={`tariff-card-${t.category.toLowerCase()}`}
                >
                  <div className="mt-row" style={{ marginBottom: 8 }}>
                    <div>
                      <div style={{ fontWeight: 800, color: 'var(--mt-gold)', fontSize: 14 }}>{t.title}</div>
                      <div className="mt-muted" style={{ fontSize: 11.5 }}>{t.subtitle}</div>
                    </div>
                    <button
                      type="button"
                      className="mt-pill-btn mt-pill-gold"
                      onClick={(e) => {
                        e.stopPropagation();
                        openEditor(t);
                      }}
                    >
                      <Pencil size={12} />
                      <span>Edit</span>
                    </button>
                  </div>
                  <div style={{ display: 'grid', gap: 4, fontSize: 12.5, color: 'var(--mt-offwhite)' }}>
                    <div className="mt-row">
                      <span className="mt-muted">Local Base ({t.baseKmIncluded} km)</span>
                      <strong>{formatInr(t.baseFareInr)}</strong>
                    </div>
                    <div className="mt-row">
                      <span className="mt-muted">Extra Local / km</span>
                      <strong>{formatInr(t.perKmRateInr)}/km</strong>
                    </div>
                    <div className="mt-row">
                      <span className="mt-muted">Outstation / km</span>
                      <strong>{formatInr(t.outstationPerKmInr)}/km</strong>
                    </div>
                    <div className="mt-row">
                      <span className="mt-muted">Driver Batta / day</span>
                      <strong>{formatInr(t.driverBattaInr)}</strong>
                    </div>
                    <div className="mt-row">
                      <span className="mt-muted">Waiting / hour</span>
                      <strong>{formatInr(t.waitingChargePerHourInr)}</strong>
                    </div>
                    <div className="mt-row">
                      <span className="mt-muted">Madurai Airport Flat</span>
                      <strong style={{ color: 'var(--mt-gold)' }}>{formatInr(t.airportFlatFareInr)}</strong>
                    </div>
                  </div>
                </div>
              ))}
            </div>

            <div
              style={{
                marginTop: 12,
                padding: '10px 12px',
                borderRadius: 12,
                border: '1px solid rgba(0, 229, 255, 0.28)',
                background: 'rgba(3, 11, 38, 0.72)',
                fontSize: 11.5,
                display: 'grid',
                gap: 5
              }}
              data-testid="tariff-cancellation-rules"
            >
              <div style={{ fontWeight: 800, color: '#ffc107' }}>
                {strings.language === 'ta'
                  ? 'கட்டணம் & ரத்து விதிகள் (Cancellation Rules)'
                  : 'Tariff & Cancellation Rules'}
              </div>
              <div style={{ color: '#dbe8ff' }}>
                {strings.language === 'ta'
                  ? '• வண்டி புறப்படுவதற்கு முன்பு ரத்து செய்யக் கட்டணம் இல்லை (Free Cancellation).'
                  : '• Free cancellation prior to cab dispatch.'}
              </div>
              <div style={{ color: '#dbe8ff' }}>
                {strings.language === 'ta'
                  ? '• வெளியூர் பயணங்களுக்கு குறைந்தபட்ச கி.மீ, ஓட்டுநர் பேட்டா & மலை/டோல் கட்டணம் பொருந்தும்.'
                  : '• Outstation trips include daily minimum km, driver batta, hill permits & highway tolls.'}
              </div>
              <div style={{ color: '#dbe8ff' }}>
                {strings.language === 'ta'
                  ? '• நேர மாற்றம் அல்லது ரத்து செய்ய 24x7 உதவி: 0451-2 888 777.'
                  : '• For schedule edits or dispatch cancellations, call 0451-2 888 777.'}
              </div>
            </div>

            <button
              type="button"
              className="mt-btn-ai"
              style={{ marginTop: 12 }}
              onClick={() => setShowFareAdvisor(true)}
              data-testid="tariff-open-fare-advisor-button"
            >
              <Sparkles size={16} />
              <span>{strings.aiFareAdvisorCta}</span>
            </button>

            <button
              type="button"
              className="mt-btn-gold"
              style={{ marginTop: 10 }}
              onClick={onClose}
              data-testid="tariff-done-button"
            >
              DONE
            </button>
          </>
        )}
      </div>

      {showFareAdvisor && (
        <FareAdvisorModal
          strings={strings}
          tariffs={tariffs}
          onClose={() => setShowFareAdvisor(false)}
        />
      )}
    </div>
  );
};
