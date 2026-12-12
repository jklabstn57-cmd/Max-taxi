import React, { useState } from 'react';
import { Save, X } from 'lucide-react';
import { TariffPlan, formatInr } from '../types/maxtrack';

interface TariffManagerModalProps {
  tariffs: TariffPlan[];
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
    }
  ) => Promise<void>;
  onClose: () => void;
}

export const TariffManagerModal: React.FC<TariffManagerModalProps> = ({
  tariffs,
  onSaveTariff,
  onClose
}) => {
  const [editing, setEditing] = useState<TariffPlan | null>(null);
  const [baseFare, setBaseFare] = useState('250');
  const [baseKm, setBaseKm] = useState('5');
  const [perKm, setPerKm] = useState('16');
  const [outstationKm, setOutstationKm] = useState('14');
  const [batta, setBatta] = useState('400');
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
        airportFlatFareInr: Number(airportFlat) || 0
      });
      setStatusMsg(`Saved ${editing.title} rates to Firestore.`);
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
            <div className="mt-section-label">MASTER REMOTE CONTROL</div>
            <h2 className="mt-heading" style={{ margin: 0, fontSize: 18 }}>
              Tariff Manager (Live Sync)
            </h2>
          </div>
          <button type="button" className="mt-icon-btn" aria-label="Close tariff manager" onClick={onClose}>
            <X size={18} />
          </button>
        </div>

        {statusMsg && <div className="mt-banner mt-banner-cyan">{statusMsg}</div>}

        {editing ? (
          <form onSubmit={handleSave}>
            <div style={{ fontWeight: 800, color: 'var(--mt-gold)', marginBottom: 10 }}>
              Editing: {editing.title}
            </div>
            <div className="mt-grid-2">
              <div className="mt-field">
                <label className="mt-label">Base Fare (₹)</label>
                <input className="mt-input" type="number" value={baseFare} onChange={(e) => setBaseFare(e.target.value)} />
              </div>
              <div className="mt-field">
                <label className="mt-label">Base Km Included</label>
                <input className="mt-input" type="number" value={baseKm} onChange={(e) => setBaseKm(e.target.value)} />
              </div>
              <div className="mt-field">
                <label className="mt-label">Local ₹/km</label>
                <input className="mt-input" type="number" value={perKm} onChange={(e) => setPerKm(e.target.value)} />
              </div>
              <div className="mt-field">
                <label className="mt-label">Outstation ₹/km</label>
                <input className="mt-input" type="number" value={outstationKm} onChange={(e) => setOutstationKm(e.target.value)} />
              </div>
              <div className="mt-field">
                <label className="mt-label">Driver Batta (₹)</label>
                <input className="mt-input" type="number" value={batta} onChange={(e) => setBatta(e.target.value)} />
              </div>
              <div className="mt-field">
                <label className="mt-label">Waiting ₹/hr</label>
                <input className="mt-input" type="number" value={waiting} onChange={(e) => setWaiting(e.target.value)} />
              </div>
            </div>
            <div className="mt-field">
              <label className="mt-label">Madurai Airport Flat Fare (₹)</label>
              <input className="mt-input" type="number" value={airportFlat} onChange={(e) => setAirportFlat(e.target.value)} />
            </div>
            <div className="mt-grid-2">
              <button type="button" className="mt-btn-outline" onClick={() => setEditing(null)}>
                CANCEL
              </button>
              <button type="submit" className="mt-btn-gold" style={{ minHeight: 44 }}>
                <Save size={15} />
                <span>SAVE TARIFF</span>
              </button>
            </div>
          </form>
        ) : (
          <div style={{ display: 'grid', gap: 10 }}>
            {tariffs.map((t) => (
              <div key={t.id} className="mt-card" style={{ marginBottom: 0 }}>
                <div className="mt-row" style={{ marginBottom: 6 }}>
                  <div>
                    <div style={{ fontWeight: 800, color: 'var(--mt-gold)' }}>{t.title}</div>
                    <div className="mt-muted" style={{ fontSize: 11.5 }}>{t.subtitle}</div>
                  </div>
                  <button type="button" className="mt-pill-btn mt-pill-gold" onClick={() => openEditor(t)}>
                    Edit
                  </button>
                </div>
                <div className="mt-grid-2" style={{ fontSize: 12, color: 'var(--mt-offwhite)' }}>
                  <span>Base: {formatInr(t.baseFareInr)} ({t.baseKmIncluded} km)</span>
                  <span>Local: {formatInr(t.perKmRateInr)}/km</span>
                  <span>Outstation: {formatInr(t.outstationPerKmInr)}/km</span>
                  <span>Batta: {formatInr(t.driverBattaInr)}</span>
                  <span>Waiting: {formatInr(t.waitingChargePerHourInr)}/hr</span>
                  <span>Airport: {formatInr(t.airportFlatFareInr)}</span>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};
