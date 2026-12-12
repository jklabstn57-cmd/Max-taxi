import React, { useEffect, useState } from 'react';
import { Calculator, Clock, MapPin, ShieldCheck, Sparkles, X } from 'lucide-react';
import { AppStrings } from '../i18n/strings';
import {
  adviseTripFare,
  AdvisorTripMode,
  FareAdvisorResult
} from '../services/maxTrackAiService';
import {
  formatInr,
  SEAT_CATEGORY_META,
  TariffPlan,
  TripType,
  VehicleSeatCategory
} from '../types/maxtrack';

interface FareAdvisorModalProps {
  strings: AppStrings;
  tariffs: TariffPlan[];
  initialPickup?: string;
  initialDrop?: string;
  initialTripType?: TripType;
  initialCategory?: VehicleSeatCategory;
  onApplyRoute?: (pickup: string, drop: string, tripType: TripType, category: VehicleSeatCategory) => void;
  onClose: () => void;
}

const MODES: Array<{ id: AdvisorTripMode; labelEn: string; labelTa: string }> = [
  { id: 'ONE_WAY', labelEn: 'One Way', labelTa: 'ஒரு வழி' },
  { id: 'ROUND_TRIP', labelEn: 'Round Trip', labelTa: 'போய் வர' },
  { id: 'LOCAL_PACKAGE', labelEn: 'Local Package', labelTa: 'உள்ளூர்' },
  { id: 'AIRPORT', labelEn: 'Airport', labelTa: 'விமான நிலையம்' }
];

const CATEGORIES: VehicleSeatCategory[] = ['SEATER_4', 'SEATER_7', 'SEATER_12_PLUS'];

export const FareAdvisorModal: React.FC<FareAdvisorModalProps> = ({
  strings,
  tariffs,
  initialPickup = 'Dindigul Bus Stand',
  initialDrop = 'Kodaikanal Hill Station',
  initialTripType = 'OUTSTATION',
  initialCategory = 'SEATER_4',
  onApplyRoute,
  onClose
}) => {
  const [pickup, setPickup] = useState(initialPickup || 'Dindigul Bus Stand');
  const [drop, setDrop] = useState(initialDrop || 'Kodaikanal Hill Station');
  const [tripMode, setTripMode] = useState<AdvisorTripMode>(() => {
    if (initialTripType === 'AIRPORT') return 'AIRPORT';
    if (initialTripType === 'LOCAL') return 'LOCAL_PACKAGE';
    return 'ONE_WAY';
  });
  const [category, setCategory] = useState<VehicleSeatCategory>(initialCategory);
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState<FareAdvisorResult | null>(null);

  const runAdvisor = async (
    p = pickup,
    d = drop,
    m = tripMode,
    c = category
  ) => {
    setLoading(true);
    try {
      const res = await adviseTripFare(
        { pickup: p, drop: d, tripMode: m, vehicleCategory: c },
        tariffs,
        strings.language
      );
      setResult(res);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void runAdvisor();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const mappedTripType: TripType =
    tripMode === 'AIRPORT' ? 'AIRPORT' : tripMode === 'LOCAL_PACKAGE' ? 'LOCAL' : 'OUTSTATION';

  return (
    <div className="mt-overlay" role="dialog" aria-modal="true" data-testid="fare-advisor-modal">
      <div className="mt-modal">
        <div className="mt-row" style={{ marginBottom: 10 }}>
          <div>
            <div className="mt-section-label" style={{ marginBottom: 2 }}>
              <Sparkles size={12} style={{ verticalAlign: '-2px', marginRight: 5 }} />
              {strings.aiFareAdvisorTitle}
            </div>
            <div className="mt-muted" style={{ fontSize: 11.5 }}>
              {strings.aiFareAdvisorSubtitle}
            </div>
          </div>
          <button
            type="button"
            className="mt-icon-btn"
            aria-label="Close Fare Advisor"
            onClick={onClose}
          >
            <X size={18} />
          </button>
        </div>

        <div className="mt-grid-2" style={{ marginBottom: 8 }}>
          <div className="mt-field" style={{ marginBottom: 0 }}>
            <label className="mt-label" htmlFor="advisor-pickup">{strings.pickupLabel}</label>
            <input
              id="advisor-pickup"
              className="mt-input"
              data-testid="advisor-pickup-input"
              value={pickup}
              onChange={(e) => setPickup(e.target.value)}
            />
          </div>
          <div className="mt-field" style={{ marginBottom: 0 }}>
            <label className="mt-label" htmlFor="advisor-drop">{strings.dropLabel}</label>
            <input
              id="advisor-drop"
              className="mt-input"
              data-testid="advisor-drop-input"
              value={drop}
              onChange={(e) => setDrop(e.target.value)}
              placeholder="Palani, Kodaikanal, Munnar, Madurai Airport..."
            />
          </div>
        </div>

        <div className="mt-chips-wrap" style={{ marginBottom: 8 }}>
          {MODES.map((m) => (
            <button
              key={m.id}
              type="button"
              className={`mt-chip ${tripMode === m.id ? 'active' : ''}`}
              data-testid={`advisor-mode-${m.id.toLowerCase()}`}
              onClick={() => setTripMode(m.id)}
            >
              {strings.language === 'ta' ? m.labelTa : m.labelEn}
            </button>
          ))}
        </div>

        <div className="mt-chips-wrap" style={{ marginBottom: 10 }}>
          {CATEGORIES.map((cat) => (
            <button
              key={cat}
              type="button"
              className={`mt-chip ${category === cat ? 'active' : ''}`}
              onClick={() => setCategory(cat)}
            >
              {SEAT_CATEGORY_META[cat].displayName}
            </button>
          ))}
        </div>

        <button
          type="button"
          className="mt-btn-gold"
          style={{ minHeight: 44, marginBottom: 12 }}
          disabled={loading}
          data-testid="advisor-calculate-btn"
          onClick={() => void runAdvisor()}
        >
          <Calculator size={16} />
          <span>{loading ? strings.aiThinkingLabel : strings.aiCalculateRouteCta}</span>
        </button>

        {result && (
          <div
            className="mt-card mt-ai-card"
            style={{ marginBottom: 12 }}
            data-testid="fare-advisor-result"
          >
            <div className="mt-row" style={{ marginBottom: 8 }}>
              <span className="mt-badge mt-badge-cyan">{result.engineLabel}</span>
              <span style={{ fontSize: 12, color: 'var(--mt-gold)', fontWeight: 800 }}>
                <Clock size={12} style={{ verticalAlign: '-2px', marginRight: 4 }} />
                {result.distanceKm} km • {result.estimatedDuration}
              </span>
            </div>

            <div
              style={{
                display: 'grid',
                gap: 5,
                fontSize: 12.5,
                padding: '9px 11px',
                borderRadius: 12,
                background: 'rgba(3, 11, 38, 0.78)',
                border: '1px solid rgba(0, 229, 255, 0.25)',
                marginBottom: 9
              }}
            >
              <div className="mt-row">
                <span className="mt-muted">Tariff Fare ({result.billedKm} km)</span>
                <strong>{formatInr(result.baseOrDistanceFareInr)}</strong>
              </div>
              {result.driverBattaInr > 0 && (
                <div className="mt-row">
                  <span className="mt-muted">Driver Batta</span>
                  <strong>{formatInr(result.driverBattaInr)}</strong>
                </div>
              )}
              <div className="mt-row">
                <span className="mt-muted">Est. Tolls / Hill Permits</span>
                <strong>{formatInr(result.estimatedTollPermitInr)}</strong>
              </div>
              <div
                className="mt-row"
                style={{
                  borderTop: '1px solid rgba(255, 193, 7, 0.35)',
                  paddingTop: 6,
                  marginTop: 3
                }}
              >
                <strong className="mt-gold-text">TOTAL ESTIMATE</strong>
                <strong className="mt-gold-text" style={{ fontSize: 17 }}>
                  {formatInr(result.totalEstimatedFareInr)}
                </strong>
              </div>
            </div>

            <div className="mt-muted" style={{ fontSize: 11, marginBottom: 8 }}>
              <strong style={{ color: 'var(--mt-cyan)' }}>Live Tariff Rule:</strong> {result.tariffRuleApplied}
            </div>

            <div style={{ display: 'grid', gap: 5, fontSize: 12, marginBottom: 8 }}>
              {result.tollPermitNotes.map((note, idx) => (
                <div key={idx} style={{ display: 'flex', gap: 6, alignItems: 'flex-start' }}>
                  <ShieldCheck size={14} color="#FFC107" style={{ flexShrink: 0, marginTop: 2 }} />
                  <span>{note}</span>
                </div>
              ))}
              {result.routeHighlights.map((hl, idx) => (
                <div key={idx} style={{ display: 'flex', gap: 6, alignItems: 'flex-start', color: 'var(--mt-silver)' }}>
                  <MapPin size={13} color="#00E5FF" style={{ flexShrink: 0, marginTop: 2 }} />
                  <span>{hl}</span>
                </div>
              ))}
            </div>

            <div
              style={{
                padding: '9px 11px',
                borderRadius: 10,
                background: 'rgba(0, 229, 255, 0.09)',
                border: '1px solid rgba(0, 229, 255, 0.3)',
                fontSize: 12,
                color: '#edf2ff'
              }}
            >
              <strong className="mt-gold-text">✨ AI Tip: </strong>
              {result.aiAdvice}
            </div>
          </div>
        )}

        <div className={onApplyRoute ? 'mt-grid-2' : undefined}>
          {onApplyRoute && (
            <button
              type="button"
              className="mt-btn-gold"
              style={{ minHeight: 44 }}
              data-testid="advisor-apply-route-btn"
              onClick={() => {
                onApplyRoute(pickup, drop, mappedTripType, category);
                onClose();
              }}
            >
              {strings.aiApplyToBookingCta}
            </button>
          )}
          <button
            type="button"
            className="mt-btn-outline"
            style={{ width: '100%' }}
            onClick={onClose}
          >
            {strings.closeCta}
          </button>
        </div>
      </div>
    </div>
  );
};
