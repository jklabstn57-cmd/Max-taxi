import React, { useMemo, useState } from 'react';
import {
  ArrowRight,
  Calculator,
  CarTaxiFront,
  Compass,
  Mountain,
  PhoneCall,
  Plane,
  Sparkles
} from 'lucide-react';
import { FareAdvisorModal } from '../components/FareAdvisorModal';
import { AppStrings } from '../i18n/strings';
import {
  formatInr,
  SEAT_CATEGORY_META,
  TariffPlan,
  VehicleSeatCategory
} from '../types/maxtrack';
import {
  computeDynamicTourPackage,
  extractHillChargeInr,
  TourPackageDefinition
} from '../utils/tourAndTariffEngine';

interface TourPackagesViewProps {
  packages: TourPackageDefinition[];
  tariffs: TariffPlan[];
  strings: AppStrings;
  onBookTour: (params: {
    pickup: string;
    drop: string;
    passengers: number;
  }) => void;
}

const SEAT_OPTIONS: VehicleSeatCategory[] = ['SEATER_4', 'SEATER_7', 'SEATER_12_PLUS'];

export const TourPackagesView: React.FC<TourPackagesViewProps> = ({
  packages,
  tariffs,
  strings,
  onBookTour
}) => {
  const isTa = strings.language === 'ta';
  const [selectedCategory, setSelectedCategory] = useState<VehicleSeatCategory>('SEATER_4');
  const [advisorPkg, setAdvisorPkg] = useState<TourPackageDefinition | null>(null);

  const activeTariff = useMemo(
    () => tariffs.find((t) => t.category === selectedCategory),
    [tariffs, selectedCategory]
  );

  const computedTours = useMemo(
    () =>
      packages
        .filter((p) => p.enabled)
        .map((pkg) => computeDynamicTourPackage(pkg, selectedCategory, tariffs)),
    [packages, selectedCategory, tariffs]
  );

  const liveRate = activeTariff?.outstationPerKmInr ?? 14;
  const liveBatta = activeTariff?.driverBattaInr ?? 400;
  const liveHill = extractHillChargeInr(activeTariff);

  return (
    <section data-testid="tour-packages-screen">
      {/* Header Hero */}
      <div className="mt-card mt-card-gold" style={{ marginBottom: 12 }}>
        <div className="mt-row" style={{ marginBottom: 8 }}>
          <div>
            <div className="mt-section-label" style={{ marginBottom: 2 }}>
              <Compass size={12} style={{ verticalAlign: '-2px', marginRight: 5 }} />
              {isTa ? 'திண்டுக்கல் சுற்றுலா தொகுப்புகள்' : 'DINDIGUL-CENTERED TOUR PACKAGES'}
            </div>
            <h1 className="mt-heading" style={{ fontSize: 18, margin: 0 }}>
              {isTa ? 'நேரடி கட்டண சுற்றுலா பேக்கேஜ்கள்' : 'Live-Priced Tamil Nadu Tours'}
            </h1>
          </div>
          <span className="mt-badge mt-badge-green" data-testid="tour-live-tariff-pill">
            ₹{liveRate}/km LIVE
          </span>
        </div>

        <div
          className="mt-row"
          style={{
            padding: '8px 10px',
            borderRadius: 10,
            background: 'rgba(3,11,38,0.75)',
            border: '1px solid rgba(0,229,255,0.28)',
            fontSize: 11.5,
            marginBottom: 10
          }}
        >
          <span style={{ color: '#a7bce2' }}>
            {isTa
              ? `உரிமையாளர் நேரடி கட்டணம்: ₹${liveRate}/கி.மீ • பட்டா ₹${liveBatta} • மலை ₹${liveHill}`
              : `Owner Live Tariff Synced: ₹${liveRate}/km • Batta ₹${liveBatta} • Hill ₹${liveHill}`}
          </span>
          <Sparkles size={14} color="#ffc107" />
        </div>

        {/* Vehicle Class Switcher */}
        <div className="mt-seg-row mt-seg-3" role="tablist" aria-label="Select Tour Cab Class">
          {SEAT_OPTIONS.map((cat) => {
            const active = selectedCategory === cat;
            return (
              <button
                key={cat}
                type="button"
                role="tab"
                aria-selected={active}
                className={`mt-seg-btn ${active ? 'active' : ''}`}
                onClick={() => setSelectedCategory(cat)}
                data-testid={`tour-cat-${cat.toLowerCase()}`}
              >
                <CarTaxiFront size={13} />
                <span>{SEAT_CATEGORY_META[cat].displayName}</span>
              </button>
            );
          })}
        </div>
      </div>

      {/* 5 Dynamic Dindigul Tour Package Cards */}
      <div style={{ display: 'grid', gap: 12 }}>
        {computedTours.map((item) => {
          const { pkg } = item;
          return (
            <article
              key={pkg.id}
              className="mt-card mt-tour-card"
              data-testid={`tour-card-${pkg.id}`}
            >
              <div className="mt-row" style={{ marginBottom: 6 }}>
                <div style={{ minWidth: 0 }}>
                  <div className="mt-row-start" style={{ gap: 6, marginBottom: 3 }}>
                    <span className={`mt-badge ${pkg.isHillStation ? 'mt-badge-amber' : pkg.isAirportTransfer ? 'mt-badge-cyan' : 'mt-badge-green'}`}>
                      {pkg.isHillStation ? <Mountain size={11} /> : pkg.isAirportTransfer ? <Plane size={11} /> : <Compass size={11} />}
                      <span>{isTa ? pkg.badgeTa : pkg.badgeEn}</span>
                    </span>
                    <span className="mt-muted" style={{ fontSize: 11 }}>
                      {pkg.roundTripKm} km • {pkg.days} {pkg.days > 1 ? (isTa ? 'நாட்கள்' : 'Days') : isTa ? 'நாள்' : 'Day'}
                    </span>
                  </div>
                  <h2 style={{ margin: 0, fontSize: 15.5, fontWeight: 800, color: '#ffffff' }}>
                    {isTa ? pkg.titleTa : pkg.titleEn}
                  </h2>
                </div>

                <div style={{ textAlign: 'right', flexShrink: 0 }}>
                  <div className="mt-muted" style={{ fontSize: 10 }}>
                    {isTa ? 'நேரடி கட்டணம்' : 'LIVE ESTIMATE'}
                  </div>
                  <div
                    style={{
                      fontFamily: "'Orbitron', sans-serif",
                      fontSize: 20,
                      fontWeight: 900,
                      color: 'var(--mt-gold)'
                    }}
                    data-testid={`tour-price-${pkg.id}`}
                  >
                    {formatInr(item.totalPackageFareInr)}
                  </div>
                </div>
              </div>

              <div className="mt-muted" style={{ fontSize: 12, marginBottom: 8 }}>
                {isTa ? pkg.taglineTa : pkg.taglineEn}
              </div>

              {/* Dynamic Formula Transparency Box */}
              <div
                style={{
                  padding: '7px 10px',
                  borderRadius: 10,
                  background: 'rgba(3,11,38,0.72)',
                  border: '1px solid rgba(255,193,7,0.28)',
                  fontSize: 11,
                  color: '#d9e6ff',
                  marginBottom: 9
                }}
              >
                <strong style={{ color: '#ffc107' }}>{isTa ? 'கணக்கீடு:' : 'Formula:'}</strong>{' '}
                {isTa ? item.formulaLabelTa : item.formulaLabelEn}
              </div>

              {/* Highlight Chips */}
              <div className="mt-chips-wrap" style={{ marginBottom: 10 }}>
                {(isTa ? pkg.highlightsTa : pkg.highlightsEn).map((h) => (
                  <span
                    key={h}
                    style={{
                      fontSize: 10.5,
                      padding: '3px 8px',
                      borderRadius: 999,
                      background: 'rgba(0,229,255,0.1)',
                      border: '1px solid rgba(0,229,255,0.3)',
                      color: '#bfefff',
                      fontWeight: 600
                    }}
                  >
                    {h}
                  </span>
                ))}
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: '1fr auto', gap: 8 }}>
                <button
                  type="button"
                  className="mt-btn-gold"
                  style={{ minHeight: 42, fontSize: 12.5 }}
                  data-testid={`tour-book-btn-${pkg.id}`}
                  onClick={() =>
                    onBookTour({
                      pickup: pkg.pickupDefault,
                      drop: pkg.destination,
                      passengers: selectedCategory === 'SEATER_12_PLUS' ? 12 : selectedCategory === 'SEATER_7' ? 6 : 4
                    })
                  }
                >
                  <span>{isTa ? 'இந்த சுற்றுலா முன்பதிவு செய்' : 'BOOK THIS TOUR'}</span>
                  <ArrowRight size={15} />
                </button>

                <button
                  type="button"
                  className="mt-btn-outline"
                  style={{ minHeight: 42, padding: '0 12px', fontSize: 11.5 }}
                  onClick={() => setAdvisorPkg(pkg)}
                  data-testid={`tour-ai-advisor-${pkg.id}`}
                >
                  <Calculator size={14} />
                  <span>{isTa ? 'AI ஆலோசனை' : 'AI Quote'}</span>
                </button>
              </div>
            </article>
          );
        })}
      </div>

      {/* 24x7 Custom Tour Support Desk Strip */}
      <div className="mt-card" style={{ marginTop: 12 }}>
        <div className="mt-row">
          <div>
            <div style={{ fontWeight: 800, fontSize: 13.5, color: '#ffffff' }}>
              {isTa ? 'தனிப்பயன் சுற்றுலா உதவி (24x7)' : 'Custom Multi-Day Tamil Nadu & Kerala Tours'}
            </div>
            <div className="mt-muted" style={{ fontSize: 11.5 }}>
              Dindigul 24x7 Desk: 0451-2 888 777 • 7094888777
            </div>
          </div>
          <a
            href="tel:04512888777"
            className="mt-pill-btn mt-pill-gold"
            style={{ textDecoration: 'none' }}
          >
            <PhoneCall size={14} />
            <span>{strings.callNow}</span>
          </a>
        </div>
      </div>

      {advisorPkg && (
        <FareAdvisorModal
          strings={strings}
          tariffs={tariffs}
          initialPickup={advisorPkg.pickupDefault}
          initialDrop={advisorPkg.destination}
          initialTripType={advisorPkg.tripType}
          initialCategory={selectedCategory}
          onApplyRoute={(pickup, drop) => {
            setAdvisorPkg(null);
            onBookTour({
              pickup,
              drop,
              passengers: selectedCategory === 'SEATER_12_PLUS' ? 12 : selectedCategory === 'SEATER_7' ? 6 : 4
            });
          }}
          onClose={() => setAdvisorPkg(null)}
        />
      )}
    </section>
  );
};
