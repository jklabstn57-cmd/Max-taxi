import React, { useMemo, useState } from 'react';
import {
  ArrowRight,
  CarTaxiFront,
  Compass,
  Landmark,
  Mountain,
  PhoneCall,
  Plane,
  Search,
  Sparkles,
  TrainFront,
  X
} from 'lucide-react';
import {
  analyzeDirectoryDestinationToll,
  computeDirectoryDestinationFare,
  DESTINATION_DIRECTORY_100,
  DestinationCategory,
  DirectoryDestination
} from '../data/destinationDirectory';
import { AppStrings } from '../i18n/strings';
import {
  formatInr,
  SEAT_CATEGORY_META,
  TariffPlan,
  VehicleSeatCategory
} from '../types/maxtrack';
import {
  computeAdvanceBreakdown,
  getActiveOwnerPaymentConfig,
  OwnerPaymentMasterConfig
} from '../utils/ownerPaymentMaster';
import { getActiveTollgateConfig, TollgateRemoteConfig } from '../utils/tollgateAnalyzer';
import {
  extractHillChargeInr,
  TourPackageDefinition
} from '../utils/tourAndTariffEngine';

interface TourPackagesViewProps {
  packages: TourPackageDefinition[];
  tariffs: TariffPlan[];
  tollgateConfig?: TollgateRemoteConfig;
  paymentConfig?: OwnerPaymentMasterConfig;
  strings: AppStrings;
  onBookTour: (params: {
    pickup: string;
    drop: string;
    passengers: number;
    routeMode?: 'ONE_WAY' | 'ROUND_TRIP';
  }) => void;
}

const SEAT_OPTIONS: VehicleSeatCategory[] = ['SEATER_4', 'SEATER_7', 'SEATER_12_PLUS'];

const CATEGORY_TABS: Array<{
  id: DestinationCategory;
  labelTa: string;
  labelEn: string;
}> = [
  { id: 'ALL', labelTa: 'அனைத்தும்', labelEn: 'All' },
  { id: 'TEMPLES', labelTa: 'ஆன்மீகத் தலங்கள்', labelEn: 'Temples' },
  { id: 'TOURISM', labelTa: 'சுற்றுலா', labelEn: 'Tourism' },
  { id: 'AIRPORTS', labelTa: 'ஏர்போர்ட்', labelEn: 'Airports' },
  { id: 'RAILWAY', labelTa: 'ரயில்வே ஸ்டேஷன்', labelEn: 'Railway Stations' }
];

export const TourPackagesView: React.FC<TourPackagesViewProps> = ({
  packages,
  tariffs,
  tollgateConfig,
  paymentConfig,
  strings,
  onBookTour
}) => {
  const effectiveTollConfig = tollgateConfig ?? getActiveTollgateConfig();
  const effectivePaymentConfig = paymentConfig ?? getActiveOwnerPaymentConfig();
  const isTa = strings.language === 'ta';
  const [selectedCategory, setSelectedCategory] = useState<VehicleSeatCategory>('SEATER_4');
  const [activeDirCat, setActiveDirCat] = useState<DestinationCategory>('ALL');
  const [searchQuery, setSearchQuery] = useState('');

  const activeTariff = useMemo(
    () => tariffs.find((t) => t.category === selectedCategory),
    [tariffs, selectedCategory]
  );

  const liveRate = activeTariff?.outstationPerKmInr ?? 14;
  const liveBatta = activeTariff?.driverBattaInr ?? 400;
  const liveHill = extractHillChargeInr(activeTariff);

  // Order featured Dindigul flagship destinations first in ALL view, then all 100+ places cleanly
  const orderedDirectory = useMemo(() => {
    const featuredOrder = [
      'tour_kodaikanal',
      'tour_palani',
      'tour_madurai_airport',
      'dest_sabarimala',
      'dest_tirupati',
      'tour_munnar',
      'tour_rameshwaram'
    ];
    const featuredMap = new Map(featuredOrder.map((id, idx) => [id, idx]));
    return [...DESTINATION_DIRECTORY_100].sort((a, b) => {
      const ia = featuredMap.has(a.id) ? featuredMap.get(a.id)! : 999;
      const ib = featuredMap.has(b.id) ? featuredMap.get(b.id)! : 999;
      return ia - ib;
    });
  }, []);

  const categoryCounts = useMemo(() => {
    const counts: Record<DestinationCategory, number> = {
      ALL: orderedDirectory.length,
      TEMPLES: 0,
      TOURISM: 0,
      AIRPORTS: 0,
      RAILWAY: 0
    };
    orderedDirectory.forEach((d) => {
      counts[d.category] += 1;
    });
    return counts;
  }, [orderedDirectory]);

  const filteredDestinations = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return orderedDirectory.filter((d) => {
      if (activeDirCat !== 'ALL' && d.category !== activeDirCat) return false;
      if (!q) return true;
      return (
        d.nameTa.toLowerCase().includes(q) ||
        d.nameEn.toLowerCase().includes(q) ||
        d.dropLocation.toLowerCase().includes(q) ||
        d.regionTag.toLowerCase().includes(q)
      );
    });
  }, [orderedDirectory, activeDirCat, searchQuery]);

  const defaultPax =
    selectedCategory === 'SEATER_12_PLUS' ? 12 : selectedCategory === 'SEATER_7' ? 6 : 4;

  const handleSelectDestination = (dest: DirectoryDestination) => {
    onBookTour({
      pickup: 'Dindigul Bus Stand',
      drop: dest.dropLocation,
      passengers: defaultPax,
      routeMode: dest.routeMode
    });
  };

  return (
    <section data-testid="tour-packages-screen">
      {/* Header Hero + Live Tariff Sync + Search + Category Filters */}
      <div className="mt-card mt-card-gold" style={{ marginBottom: 12 }}>
        <div className="mt-row" style={{ marginBottom: 8 }}>
          <div>
            <div className="mt-section-label" style={{ marginBottom: 2 }}>
              <Compass size={12} style={{ verticalAlign: '-2px', marginRight: 5 }} />
              {isTa
                ? `திண்டுக்கல் ${orderedDirectory.length}+ பயண இடங்கள்`
                : `DINDIGUL ${orderedDirectory.length}+ DESTINATION DIRECTORY`}
            </div>
            <h1 className="mt-heading" style={{ fontSize: 17.5, margin: 0 }}>
              {isTa ? 'ஆன்மீகம், சுற்றுலா, ஏர்போர்ட் & ரயில்வே' : 'Temples, Tourism, Airports & Railway'}
            </h1>
          </div>
          <span className="mt-badge mt-badge-green" data-testid="tour-live-tariff-pill">
            ₹{liveRate}/km LIVE
          </span>
        </div>

        {/* Live Owner Tariff Strip */}
        <div
          className="mt-row"
          style={{
            padding: '7px 10px',
            borderRadius: 10,
            background: 'rgba(3,11,38,0.75)',
            border: '1px solid rgba(0,229,255,0.28)',
            fontSize: 11,
            marginBottom: 10
          }}
        >
          <span style={{ color: '#a7bce2' }} data-testid="tour-live-tariff-strip">
            {isTa
              ? `நேரடி கட்டணம்: ₹${liveRate}/கி.மீ • பட்டா ₹${liveBatta} • மலை ₹${liveHill} • டோல் ${effectiveTollConfig.autoIncludeToll ? `+${effectiveTollConfig.tollBufferPercent}%` : 'OFF'} • முன்பணம் ${effectivePaymentConfig.advancePercent}%`
              : `Owner Live Tariff: ₹${liveRate}/km • Batta ₹${liveBatta} • Hill ₹${liveHill} • Toll ${effectiveTollConfig.autoIncludeToll ? `+${effectiveTollConfig.tollBufferPercent}%` : 'OFF'} • Advance ${effectivePaymentConfig.advancePercent}%`}
          </span>
          <Sparkles size={13} color="#ffc107" />
        </div>

        {/* Vehicle Class Switcher */}
        <div
          className="mt-seg-row mt-seg-3"
          role="tablist"
          aria-label={isTa ? 'வாகன வகை தேர்வு' : 'Select Tour Cab Class'}
          style={{ marginBottom: 10 }}
        >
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

        {/* Quick Search Bar */}
        <div className="mt-dest-search-wrap">
          <Search size={16} className="mt-dest-search-icon" aria-hidden="true" />
          <input
            type="search"
            className="mt-dest-search-input"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder={
              isTa
                ? 'கோவில், மலை, ஏர்போர்ட், ரயில்வே தேடவும்... (எ.கா: பழனி, ஊட்டி, IXM)'
                : 'Search 100+ temples, hills, airports, railway stations...'
            }
            aria-label={isTa ? 'பயண இடங்களைத் தேடு' : 'Search destinations'}
            data-testid="tour-search-input"
          />
          {searchQuery && (
            <button
              type="button"
              onClick={() => setSearchQuery('')}
              aria-label={isTa ? 'தேடலை அழி' : 'Clear search'}
              style={{
                position: 'absolute',
                right: 10,
                background: 'none',
                border: 'none',
                color: '#a7bce2',
                cursor: 'pointer',
                padding: 4
              }}
            >
              <X size={15} />
            </button>
          )}
        </div>

        {/* 5 Category Filter Tabs */}
        <div className="mt-cat-tabs-scroll" role="tablist" aria-label="Destination Categories">
          {CATEGORY_TABS.map((tab) => {
            const active = activeDirCat === tab.id;
            const count = categoryCounts[tab.id];
            return (
              <button
                key={tab.id}
                type="button"
                role="tab"
                aria-selected={active}
                className={`mt-cat-tab-pill ${active ? 'active' : ''}`}
                onClick={() => setActiveDirCat(tab.id)}
                data-testid={`tour-cat-tab-${tab.id.toLowerCase()}`}
              >
                {tab.id === 'TEMPLES' && <Landmark size={13} />}
                {tab.id === 'TOURISM' && <Mountain size={13} />}
                {tab.id === 'AIRPORTS' && <Plane size={13} />}
                {tab.id === 'RAILWAY' && <TrainFront size={13} />}
                {tab.id === 'ALL' && <Compass size={13} />}
                <span>
                  {isTa ? tab.labelTa : tab.labelEn} ({tab.id === 'ALL' ? `${count}+` : count})
                </span>
              </button>
            );
          })}
        </div>
      </div>

      {/* Results Count Strip */}
      <div
        className="mt-row"
        style={{ marginBottom: 8, padding: '0 2px', fontSize: 11.5, color: '#9cb4e0' }}
      >
        <span data-testid="tour-directory-count">
          {isTa
            ? `${filteredDestinations.length} இடங்கள் காட்டப்படுகின்றன • தட்டினால் உடனே முன்பதிவு`
            : `Showing ${filteredDestinations.length} destinations • Tap any tile to auto-fill My Trip`}
        </span>
      </div>

      {/* 100+ Scrollable Destination Tiles Grid */}
      {filteredDestinations.length === 0 ? (
        <div className="mt-card" style={{ textAlign: 'center', padding: 24 }}>
          <div style={{ fontWeight: 800, color: '#ffffff', marginBottom: 4 }}>
            {isTa ? 'பொருத்தமான இடம் கிடைக்கவில்லை' : 'No matching destination found'}
          </div>
          <div className="mt-muted" style={{ fontSize: 12 }}>
            {isTa
              ? 'வேறு பெயரில் தேடவும் அல்லது Tab 1-இல் நேரடியாக செல்லும் இடத்தை டைப் செய்யவும்.'
              : 'Try another keyword or type any custom drop location directly in My Trip.'}
          </div>
        </div>
      ) : (
        <div className="mt-dest-dir-grid" data-testid="tour-directory-grid">
          {filteredDestinations.map((dest) => {
            const tollInfo = analyzeDirectoryDestinationToll(
              dest,
              selectedCategory,
              effectiveTollConfig
            );
            const liveFare = computeDirectoryDestinationFare(
              dest,
              selectedCategory,
              tariffs,
              packages,
              effectiveTollConfig
            );
            const advanceInfo = computeAdvanceBreakdown(liveFare, effectivePaymentConfig);
            const categoryBadgeTa =
              dest.category === 'TEMPLES'
                ? 'ஆன்மீகம்'
                : dest.category === 'TOURISM'
                  ? dest.isHill
                    ? 'மலை சுற்றுலா'
                    : 'சுற்றுலா'
                  : dest.category === 'AIRPORTS'
                    ? 'ஏர்போர்ட்'
                    : 'ரயில்வே';
            const categoryBadgeEn =
              dest.category === 'TEMPLES'
                ? 'Temple'
                : dest.category === 'TOURISM'
                  ? dest.isHill
                    ? 'Hill Tour'
                    : 'Tourism'
                  : dest.category === 'AIRPORTS'
                    ? 'Airport'
                    : 'Railway';

            return (
              <article
                key={dest.id}
                className="mt-dest-tile"
                data-testid={`tour-card-${dest.id}`}
                onClick={() => handleSelectDestination(dest)}
              >
                <div>
                  <div className="mt-row" style={{ gap: 4, marginBottom: 5 }}>
                    <span
                      className={`mt-badge ${
                        dest.category === 'AIRPORTS'
                          ? 'mt-badge-cyan'
                          : dest.category === 'TEMPLES'
                            ? 'mt-badge-amber'
                            : dest.category === 'TOURISM'
                              ? 'mt-badge-green'
                              : 'mt-badge-cyan'
                      }`}
                      style={{ fontSize: 9.5, padding: '2px 6px' }}
                    >
                      {dest.category === 'AIRPORTS' ? (
                        <Plane size={10} />
                      ) : dest.category === 'RAILWAY' ? (
                        <TrainFront size={10} />
                      ) : dest.category === 'TOURISM' ? (
                        <Mountain size={10} />
                      ) : (
                        <Landmark size={10} />
                      )}
                      <span>{isTa ? categoryBadgeTa : categoryBadgeEn}</span>
                    </span>
                    <span style={{ fontSize: 10, color: '#9cb4e0', fontWeight: 700 }}>
                      {dest.oneWayKm} {isTa ? 'கி.மீ' : 'km'}
                    </span>
                  </div>

                  <div
                    style={{
                      fontSize: 13,
                      fontWeight: 800,
                      color: '#ffffff',
                      lineHeight: 1.25,
                      marginBottom: 2
                    }}
                  >
                    {isTa ? dest.nameTa : dest.nameEn}
                  </div>
                  <div
                    style={{
                      fontSize: 10.5,
                      color: '#9cb4e0',
                      whiteSpace: 'nowrap',
                      overflow: 'hidden',
                      textOverflow: 'ellipsis'
                    }}
                  >
                    {isTa ? dest.nameEn : dest.nameTa}
                  </div>
                </div>

                <div>
                  <div
                    style={{
                      fontSize: 10.5,
                      color: '#bfefff',
                      marginBottom: tollInfo.plazaCount > 0 ? 4 : 6,
                      fontWeight: 600
                    }}
                  >
                    ⏱ {isTa ? dest.durationTa : dest.durationEn} •{' '}
                    {dest.routeMode === 'ONE_WAY'
                      ? isTa
                        ? 'ஒரு வழி'
                        : 'One-Way'
                      : isTa
                        ? 'சுற்றுப்பயணம்'
                        : 'Round-Trip'}
                  </div>

                  {tollInfo.plazaCount > 0 && (
                    <div
                      style={{
                        fontSize: 9.5,
                        color: effectiveTollConfig.autoIncludeToll ? '#ffe082' : '#9cb4e0',
                        marginBottom: 6,
                        fontWeight: 700
                      }}
                      data-testid={`tour-toll-${dest.id}`}
                    >
                      🚧{' '}
                      {effectiveTollConfig.autoIncludeToll
                        ? isTa
                          ? `டோல் (${tollInfo.plazaCount} Plazas, +${tollInfo.bufferPercent}%): ${formatInr(tollInfo.totalTollWithBufferInr)}`
                          : `Toll (${tollInfo.plazaCount} Plazas, +${tollInfo.bufferPercent}%): ${formatInr(tollInfo.totalTollWithBufferInr)}`
                        : isTa
                          ? `${tollInfo.plazaCount} டோல்கேட் (₹0 — நிறுத்தம்)`
                          : `${tollInfo.plazaCount} Plazas (Excluded)`}
                    </div>
                  )}

                  <div className="mt-row" style={{ gap: 6 }}>
                    <div>
                      <div style={{ fontSize: 9, color: '#9cb4e0', fontWeight: 700 }}>
                        {isTa ? 'தொடக்க கட்டணம்' : 'STARTS AT'}
                      </div>
                      <div
                        className="mt-dest-tile-fare"
                        data-testid={`tour-price-${dest.id}`}
                      >
                        {formatInr(liveFare)}
                      </div>
                      <div
                        style={{ fontSize: 9.5, color: '#00e5ff', fontWeight: 700, marginTop: 1 }}
                        data-testid={`tour-advance-${dest.id}`}
                      >
                        {isTa
                          ? `முன்பணம் (${advanceInfo.advancePercent}%): ${formatInr(advanceInfo.advanceAmountInr)}`
                          : `Advance (${advanceInfo.advancePercent}%): ${formatInr(advanceInfo.advanceAmountInr)}`}
                      </div>
                    </div>

                    <button
                      type="button"
                      className="mt-pill-btn mt-pill-gold"
                      style={{
                        minHeight: 34,
                        padding: '4px 9px',
                        fontSize: 10.5,
                        fontWeight: 900
                      }}
                      data-testid={`tour-book-btn-${dest.id}`}
                      onClick={(e) => {
                        e.stopPropagation();
                        handleSelectDestination(dest);
                      }}
                    >
                      <span>{isTa ? 'தேர்வு' : 'Book'}</span>
                      <ArrowRight size={12} />
                    </button>
                  </div>
                </div>
              </article>
            );
          })}
        </div>
      )}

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
    </section>
  );
};
