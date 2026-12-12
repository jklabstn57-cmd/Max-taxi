import React, { useEffect, useMemo, useState } from 'react';
import {
  BadgeIndianRupee,
  Building2,
  CheckCircle2,
  Compass,
  FileCheck2,
  FileText,
  Fuel,
  PhoneCall,
  Plus,
  RefreshCw,
  Save,
  Search,
  ShieldAlert,
  Sparkles,
  TrendingUp,
  UserCheck,
  Users,
  Wrench
} from 'lucide-react';
import { InvoiceModal } from '../components/InvoiceModal';
import { MerchantQrCard } from '../components/MerchantQrCard';
import { TaxiOdometerAuditSection } from '../components/TaxiOdometerAuditPanel';
import {
  DEFAULT_OWNER_PAYMENT_CONFIG,
  OwnerPaymentMasterConfig,
  readQrImageFileAsDataUrl
} from '../utils/ownerPaymentMaster';
import {
  resetDailyShiftRecord,
  VehicleShiftTelemetry
} from '../utils/gpsTelemetryEngine';
import {
  AddVehiclePayload,
  UpdateTariffPayload,
  UpdateVehicleCompliancePayload
} from '../data/dataSource';
import {
  DEFAULT_TOLLGATE_REMOTE_CONFIG,
  TollCorridorConfig,
  TollgateRemoteConfig
} from '../utils/tollgateAnalyzer';
import { AppStrings } from '../i18n/strings';
import { FleetAiInsights, generateFleetInsights } from '../services/maxTrackAiService';
import {
  BOOKING_STATUS_DISPLAY,
  Booking,
  effectiveFareInr,
  FLEET_CATEGORY_META,
  FleetCategory,
  FleetExpansionConfig,
  FleetSummaryMetrics,
  FleetTier,
  FleetVehicle,
  formatInr,
  SEAT_CATEGORY_META,
  TariffPlan,
  VehicleSeatCategory
} from '../types/maxtrack';
import {
  aggregateRepeatCustomers,
  buildDocumentExpiryAlerts,
  computeDynamicTourPackage,
  CorporateAccountRecord,
  extractHillChargeInr,
  FleetExpenseEntry,
  TaxiMasterTelemetry,
  TourPackageDefinition
} from '../utils/tourAndTariffEngine';

/* ============================================================================
 * TILE 3: TOUR PACKAGES MANAGER (DYNAMIC RATE PREVIEW + ENABLE/EDIT)
 * ========================================================================== */
interface TourManagerTilePanelProps {
  tourPackages: TourPackageDefinition[];
  tariffs: TariffPlan[];
  strings: AppStrings;
  onUpdateTourPackage: (pkgId: string, patch: Partial<TourPackageDefinition>) => void;
}

export const TourManagerTilePanel: React.FC<TourManagerTilePanelProps> = ({
  tourPackages,
  tariffs,
  strings,
  onUpdateTourPackage
}) => {
  const isTamil = strings.language === 'ta';
  return (
    <div data-testid="tile-panel-tour">
      <div className="mt-card mt-card-gold">
        <div className="mt-row-start" style={{ marginBottom: 4 }}>
          <Compass size={17} color="#FFC107" />
          <div className="mt-section-label" style={{ marginBottom: 0 }}>
            {isTamil ? 'சுற்றுலா தொகுப்பு கட்டுப்பாடு (நேரடி கட்டணம்)' : 'TOUR PACKAGES MANAGER (AUTO-PRICED)'}
          </div>
        </div>
        <div className="mt-muted" style={{ fontSize: 12 }}>
          {isTamil
            ? 'கி.மீ மற்றும் நாட்களை மாற்றவும்; கட்டணங்கள் உரிமையாளரின் நேரடி Tariff-இலிருந்து தானாக கணக்கிடப்படும்.'
            : 'Toggle availability or tune KM & days. Package fares auto-sync from Owner Tariff rates.'}
        </div>
      </div>

      {tourPackages.map((pkg) => {
        const sedan = computeDynamicTourPackage(pkg, 'SEATER_4', tariffs);
        const suv = computeDynamicTourPackage(pkg, 'SEATER_7', tariffs);
        const tempo = computeDynamicTourPackage(pkg, 'SEATER_12_PLUS', tariffs);
        return (
          <div key={pkg.id} className="mt-card" data-testid={`tour-mgr-card-${pkg.id}`}>
            <div className="mt-row" style={{ marginBottom: 8 }}>
              <div>
                <div style={{ fontWeight: 800, fontSize: 14.5, color: 'var(--mt-gold)' }}>
                  {isTamil ? pkg.titleTa : pkg.titleEn}
                </div>
                <div className="mt-muted" style={{ fontSize: 11.5 }}>{pkg.destination}</div>
              </div>
              <label className="mt-switch" aria-label={`Enable ${pkg.titleEn}`}>
                <input
                  type="checkbox"
                  checked={pkg.enabled}
                  data-testid={`tour-mgr-toggle-${pkg.id}`}
                  onChange={(e) => onUpdateTourPackage(pkg.id, { enabled: e.target.checked })}
                />
                <span className="mt-switch-slider" />
              </label>
            </div>

            <div className="mt-grid-2" style={{ marginBottom: 8 }}>
              <div className="mt-field" style={{ marginBottom: 0 }}>
                <label className="mt-label">Round Trip KM</label>
                <input
                  type="number"
                  className="mt-input"
                  value={pkg.roundTripKm}
                  data-testid={`tour-mgr-km-${pkg.id}`}
                  onChange={(e) =>
                    onUpdateTourPackage(pkg.id, {
                      roundTripKm: Math.max(20, Number(e.target.value) || pkg.roundTripKm)
                    })
                  }
                />
              </div>
              <div className="mt-field" style={{ marginBottom: 0 }}>
                <label className="mt-label">Package Days</label>
                <input
                  type="number"
                  className="mt-input"
                  value={pkg.days}
                  min={1}
                  max={7}
                  onChange={(e) =>
                    onUpdateTourPackage(pkg.id, {
                      days: Math.max(1, Math.min(7, Number(e.target.value) || 1))
                    })
                  }
                />
              </div>
            </div>

            <div className="mt-grid-3">
              <div className="mt-kpi">
                <div className="mt-kpi-label" style={{ marginTop: 0 }}>4S SEDAN</div>
                <div className="mt-kpi-value mt-gold-text" style={{ fontSize: 14 }}>
                  {formatInr(sedan.totalPackageFareInr)}
                </div>
              </div>
              <div className="mt-kpi">
                <div className="mt-kpi-label" style={{ marginTop: 0 }}>7S INNOVA</div>
                <div className="mt-kpi-value mt-cyan-text" style={{ fontSize: 14 }}>
                  {formatInr(suv.totalPackageFareInr)}
                </div>
              </div>
              <div className="mt-kpi">
                <div className="mt-kpi-label" style={{ marginTop: 0 }}>12S+ TEMPO</div>
                <div className="mt-kpi-value" style={{ fontSize: 14, color: 'var(--mt-green)' }}>
                  {formatInr(tempo.totalPackageFareInr)}
                </div>
              </div>
            </div>
          </div>
        );
      })}
    </div>
  );
};

/* ============================================================================
 * TILE 4: FLEET 20-CAR SLOTS (SLOT 01..20) & DYNAMIC OWNER TARIFF MASTER
 * ========================================================================== */
interface FleetSlotsAndTariffPanelProps {
  vehicles: FleetVehicle[];
  tariffs: TariffPlan[];
  expansionConfig: FleetExpansionConfig;
  tollgateConfig?: TollgateRemoteConfig;
  paymentConfig?: OwnerPaymentMasterConfig;
  strings: AppStrings;
  onUpdateTariff: (tariff: TariffPlan, rates: UpdateTariffPayload) => Promise<void>;
  onSaveTollgateConfig?: (config: TollgateRemoteConfig) => void;
  onSavePaymentConfig?: (config: Partial<OwnerPaymentMasterConfig>) => void;
  onToggleVehicleDuty: (vehicle: FleetVehicle, onDuty: boolean) => Promise<void>;
  onUpdateExpansion: (next: {
    ownFleetEnabled: boolean;
    partnerFleetEnabled: boolean;
    independentFleetEnabled: boolean;
  }) => Promise<void>;
}

export const FleetSlotsAndTariffPanel: React.FC<FleetSlotsAndTariffPanelProps> = ({
  vehicles,
  tariffs,
  expansionConfig,
  tollgateConfig = DEFAULT_TOLLGATE_REMOTE_CONFIG,
  paymentConfig = DEFAULT_OWNER_PAYMENT_CONFIG,
  strings,
  onUpdateTariff,
  onSaveTollgateConfig,
  onSavePaymentConfig,
  onToggleVehicleDuty,
  onUpdateExpansion
}) => {
  const isTamil = strings.language === 'ta';
  const [selectedCat, setSelectedCat] = useState<VehicleSeatCategory>('SEATER_4');

  // Owner Advance Payment & Company Merchant QR Master state
  const [advPercentInput, setAdvPercentInput] = useState<string>(String(paymentConfig.advancePercent));
  const [requireAdvanceBeforeRide, setRequireAdvanceBeforeRide] = useState<boolean>(
    paymentConfig.requireAdvanceBeforeRide
  );
  const [upiIdInput, setUpiIdInput] = useState<string>(paymentConfig.upiId);
  const [merchantNameInput, setMerchantNameInput] = useState<string>(paymentConfig.merchantName);
  const [qrImageDataUrl, setQrImageDataUrl] = useState<string | null>(paymentConfig.qrImageDataUrl);
  const [paymentSyncNotice, setPaymentSyncNotice] = useState<string | null>(null);

  useEffect(() => {
    setAdvPercentInput(String(paymentConfig.advancePercent));
    setRequireAdvanceBeforeRide(paymentConfig.requireAdvanceBeforeRide);
    setUpiIdInput(paymentConfig.upiId);
    setMerchantNameInput(paymentConfig.merchantName);
    setQrImageDataUrl(paymentConfig.qrImageDataUrl);
  }, [paymentConfig]);

  const handleQrFileSelected = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const dataUrl = await readQrImageFileAsDataUrl(file);
      setQrImageDataUrl(dataUrl);
      setPaymentSyncNotice(null);
    } catch {
      setPaymentSyncNotice(
        isTamil ? 'QR படத்தை படிக்க முடியவில்லை.' : 'Unable to read selected QR image.'
      );
    }
  };

  const handleSavePaymentMaster = (e: React.FormEvent) => {
    e.preventDefault();
    const numericPct = Math.max(0, Math.min(100, Math.round(Number(advPercentInput) || 0)));
    const nextCfg: Partial<OwnerPaymentMasterConfig> = {
      advancePercent: numericPct,
      requireAdvanceBeforeRide,
      upiId: upiIdInput.trim() || DEFAULT_OWNER_PAYMENT_CONFIG.upiId,
      merchantName: merchantNameInput.trim() || DEFAULT_OWNER_PAYMENT_CONFIG.merchantName,
      qrImageDataUrl
    };
    onSavePaymentConfig?.(nextCfg);
    setPaymentSyncNotice(
      isTamil
        ? `முன்பண விதி (${numericPct}%) & நிறுவன QR குறியீடு Booking, Tour, Live Track & ரசீதில் உடனே புதுப்பிக்கப்பட்டது!`
        : `Advance Rule (${numericPct}%) & Company QR synced across Booking, Tours, Live Track & Invoices!`
    );
  };

  // Owner Tollgate & Buffer Remote Control draft state
  const [autoIncludeToll, setAutoIncludeToll] = useState<boolean>(tollgateConfig.autoIncludeToll);
  const [tollBufferPercent, setTollBufferPercent] = useState<string>(
    String(tollgateConfig.tollBufferPercent)
  );
  const [corridorDrafts, setCorridorDrafts] = useState<TollCorridorConfig[]>(() =>
    tollgateConfig.corridors.map((c) => ({ ...c }))
  );
  const [tollSyncNotice, setTollSyncNotice] = useState<string | null>(null);

  useEffect(() => {
    setAutoIncludeToll(tollgateConfig.autoIncludeToll);
    setTollBufferPercent(String(tollgateConfig.tollBufferPercent));
    setCorridorDrafts(tollgateConfig.corridors.map((c) => ({ ...c })));
  }, [tollgateConfig]);

  const updateCorridorField = (
    corridorId: string,
    field:
      | 'oneWayPlazaCount'
      | 'sedanOneWayInr'
      | 'sedanRoundTripInr'
      | 'suvOneWayInr'
      | 'suvRoundTripInr',
    rawValue: string
  ) => {
    const parsed = Math.max(0, Number(rawValue) || 0);
    setCorridorDrafts((prev) =>
      prev.map((c) => (c.id === corridorId ? { ...c, [field]: parsed } : c))
    );
  };

  const handleSaveTollgateRemote = (e: React.FormEvent) => {
    e.preventDefault();
    const numericBuffer = Math.max(0, Math.min(50, Math.round(Number(tollBufferPercent) || 0)));
    const nextCfg: TollgateRemoteConfig = {
      autoIncludeToll,
      tollBufferPercent: numericBuffer,
      corridors: corridorDrafts,
      updatedAtIso: new Date().toISOString()
    };
    onSaveTollgateConfig?.(nextCfg);
    setTollSyncNotice(
      isTamil
        ? `டோல்கேட் ரிமோட் கண்ட்ரோல் சேமிக்கப்பட்டது (${autoIncludeToll ? `+${numericBuffer}% பஃபர் இயக்கம்` : 'டோல் சேர்ப்பு நிறுத்தம்'}) — என் பயணம், சுற்றுலா, AI & ரசீதில் உடனே புதுப்பிக்கப்பட்டது!`
        : `Tollgate Remote Control synced (${autoIncludeToll ? `+${numericBuffer}% buffer active` : 'auto-toll disabled'}) across My Trip, Tour, AI Consultant & Invoices!`
    );
  };
  const activeTariff = useMemo(
    () => tariffs.find((t) => t.category === selectedCat) ?? tariffs[0] ?? null,
    [tariffs, selectedCat]
  );

  const [baseFare, setBaseFare] = useState('250');
  const [baseKm, setBaseKm] = useState('5');
  const [perKm, setPerKm] = useState('16');
  const [outstationKm, setOutstationKm] = useState('14');
  const [driverBatta, setDriverBatta] = useState('400');
  const [hillCharge, setHillCharge] = useState('350');
  const [waitingHr, setWaitingHr] = useState('120');
  const [airportFlat, setAirportFlat] = useState('1650');
  const [saving, setSaving] = useState(false);
  const [syncNotice, setSyncNotice] = useState<string | null>(null);

  useEffect(() => {
    if (!activeTariff) return;
    setBaseFare(String(activeTariff.baseFareInr));
    setBaseKm(String(activeTariff.baseKmIncluded));
    setPerKm(String(activeTariff.perKmRateInr));
    setOutstationKm(String(activeTariff.outstationPerKmInr));
    setDriverBatta(String(activeTariff.driverBattaInr));
    setHillCharge(String(extractHillChargeInr(activeTariff)));
    setWaitingHr(String(activeTariff.waitingChargePerHourInr));
    setAirportFlat(String(activeTariff.airportFlatFareInr));
  }, [activeTariff]);

  const handleSaveAndSync = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeTariff) return;
    setSaving(true);
    setSyncNotice(null);
    try {
      await onUpdateTariff(activeTariff, {
        baseFareInr: Math.max(0, Number(baseFare) || 0),
        baseKmIncluded: Math.max(1, Number(baseKm) || 5),
        perKmRateInr: Math.max(1, Number(perKm) || 1),
        outstationPerKmInr: Math.max(1, Number(outstationKm) || 1),
        driverBattaInr: Math.max(0, Number(driverBatta) || 0),
        waitingChargePerHourInr: Math.max(0, Number(waitingHr) || 0),
        airportFlatFareInr: Math.max(0, Number(airportFlat) || 0),
        hillChargeInr: Math.max(0, Number(hillCharge) || 0)
      });
      setSyncNotice(
        isTamil
          ? `${activeTariff.title} புதிய கட்டணங்கள் சேமிக்கப்பட்டு Booking, Tour, AI & Invoice-இல் உடனே புதுப்பிக்கப்பட்டன!`
          : `Saved & Synced ${activeTariff.title} live rates across My Trip Booking, Tour Packages, AI Fare Advisor & Invoices!`
      );
    } catch (err) {
      setSyncNotice(err instanceof Error ? err.message : 'Unable to save tariff.');
    } finally {
      setSaving(false);
    }
  };

  const slots20 = useMemo(
    () =>
      Array.from({ length: 20 }, (_, idx) => ({
        slotNumber: idx + 1,
        slotLabel: `Slot ${String(idx + 1).padStart(2, '0')}`,
        vehicle: vehicles[idx] ?? null
      })),
    [vehicles]
  );

  return (
    <div data-testid="tile-panel-fleet">
      {/* Dynamic Owner Tariff Master Card */}
      <div className="mt-card mt-card-gold" data-testid="dynamic-tariff-master-card">
        <div className="mt-row-start" style={{ marginBottom: 6 }}>
          <BadgeIndianRupee size={18} color="#FFC107" />
          <div>
            <div className="mt-section-label" style={{ marginBottom: 0 }}>
              {isTamil ? 'உரிமையாளர் நேரடி கட்டண கட்டுப்பாடு' : 'DYNAMIC OWNER TARIFF MASTER'}
            </div>
            <div className="mt-muted" style={{ fontSize: 11.5 }}>
              {isTamil
                ? 'இங்கு மாற்றும் கட்டணங்கள் Booking, Tour, AI & Invoice அனைத்திலும் உடனே மாறும்'
                : 'Live sync across Booking Estimator, Tour Packages, AI Fare Advisor & Invoices'}
            </div>
          </div>
        </div>

        <div className="mt-seg-row mt-seg-3" style={{ marginTop: 10, marginBottom: 12 }}>
          {(['SEATER_4', 'SEATER_7', 'SEATER_12_PLUS'] as VehicleSeatCategory[]).map((cat) => (
            <button
              key={cat}
              type="button"
              className={`mt-seg-btn ${selectedCat === cat ? 'active' : ''}`}
              data-testid={`tariff-master-cat-${cat.toLowerCase()}`}
              onClick={() => {
                setSelectedCat(cat);
                setSyncNotice(null);
              }}
            >
              {SEAT_CATEGORY_META[cat].displayName}
            </button>
          ))}
        </div>

        {syncNotice && (
          <div className="mt-banner mt-banner-cyan" data-testid="tariff-master-sync-banner">
            <span className="mt-row-start">
              <CheckCircle2 size={15} color="#00E676" />
              <span>{syncNotice}</span>
            </span>
          </div>
        )}

        <form onSubmit={handleSaveAndSync}>
          <div className="mt-grid-2">
            <div className="mt-field">
              <label className="mt-label" htmlFor="tm-base-fare">Base Fare (₹)</label>
              <input
                id="tm-base-fare"
                type="number"
                className="mt-input"
                data-testid="tariff-master-base-fare"
                value={baseFare}
                onChange={(e) => setBaseFare(e.target.value)}
              />
            </div>
            <div className="mt-field">
              <label className="mt-label" htmlFor="tm-per-km">Local Per-KM Rate (₹/km)</label>
              <input
                id="tm-per-km"
                type="number"
                className="mt-input"
                data-testid="tariff-master-per-km"
                value={perKm}
                onChange={(e) => setPerKm(e.target.value)}
              />
            </div>
            <div className="mt-field">
              <label className="mt-label" htmlFor="tm-outstation-km">Outstation / Tour (₹/km)</label>
              <input
                id="tm-outstation-km"
                type="number"
                className="mt-input"
                data-testid="tariff-master-outstation-km"
                value={outstationKm}
                onChange={(e) => setOutstationKm(e.target.value)}
              />
            </div>
            <div className="mt-field">
              <label className="mt-label" htmlFor="tm-batta">Driver Batta (₹/day)</label>
              <input
                id="tm-batta"
                type="number"
                className="mt-input"
                data-testid="tariff-master-batta"
                value={driverBatta}
                onChange={(e) => setDriverBatta(e.target.value)}
              />
            </div>
            <div className="mt-field">
              <label className="mt-label" htmlFor="tm-hill">Hill Charges (₹/day)</label>
              <input
                id="tm-hill"
                type="number"
                className="mt-input"
                data-testid="tariff-master-hill"
                value={hillCharge}
                onChange={(e) => setHillCharge(e.target.value)}
              />
            </div>
            <div className="mt-field">
              <label className="mt-label" htmlFor="tm-airport">Madurai Airport Flat (₹)</label>
              <input
                id="tm-airport"
                type="number"
                className="mt-input"
                data-testid="tariff-master-airport"
                value={airportFlat}
                onChange={(e) => setAirportFlat(e.target.value)}
              />
            </div>
            <div className="mt-field">
              <label className="mt-label" htmlFor="tm-base-km">Base KM Included</label>
              <input
                id="tm-base-km"
                type="number"
                className="mt-input"
                value={baseKm}
                onChange={(e) => setBaseKm(e.target.value)}
              />
            </div>
            <div className="mt-field">
              <label className="mt-label" htmlFor="tm-waiting">Waiting (₹/hr)</label>
              <input
                id="tm-waiting"
                type="number"
                className="mt-input"
                value={waitingHr}
                onChange={(e) => setWaitingHr(e.target.value)}
              />
            </div>
          </div>

          <button
            type="submit"
            disabled={saving}
            className="mt-btn-gold"
            data-testid="tariff-master-save-sync-btn"
          >
            <Save size={16} />
            <span>{saving ? 'SYNCING...' : isTamil ? 'சேமி & அனைத்திலும் புதுப்பி' : 'SAVE & SYNC'}</span>
          </button>
        </form>
      </div>

      {/* Owner Admin Remote Control: டோல்கேட் ரிமோட் கண்ட்ரோல் (Tollgate & Buffer Remote Control) */}
      <div className="mt-card mt-card-gold" data-testid="tollgate-remote-control-card">
        <div className="mt-row" style={{ alignItems: 'flex-start', marginBottom: 8 }}>
          <div>
            <div className="mt-section-label" style={{ marginBottom: 2 }}>
              {isTamil
                ? 'டோல்கேட் ரிமோட் கண்ட்ரோல் (TOLLGATE & BUFFER REMOTE)'
                : 'TOLLGATE & BUFFER REMOTE CONTROL'}
            </div>
            <div style={{ fontWeight: 800, fontSize: 14, color: '#ffffff' }}>
              {isTamil
                ? 'டோல்கேட் ரிமோட் கண்ட்ரோல்'
                : 'NHAI Highway Toll Analyzer & Owner Buffer'}
            </div>
            <div className="mt-muted" style={{ fontSize: 11.5 }}>
              {isTamil
                ? 'நெடுஞ்சாலை சுங்கம் + உரிமையாளர் பஃபர் (%) — Booking, Tour, AI & ரசீதில் உடனே மாறும்'
                : 'Auto-detects plazas & applies Owner Buffer (%) across My Trip, Tour, AI & Invoices'}
            </div>
          </div>
          <span
            className={`mt-badge ${autoIncludeToll ? 'mt-badge-green' : 'mt-badge-amber'}`}
            data-testid="tollgate-status-badge"
          >
            {autoIncludeToll
              ? isTamil
                ? `இயக்கம் (+${tollBufferPercent}%)`
                : `ON (+${tollBufferPercent}%)`
              : isTamil
                ? 'நிறுத்தம்'
                : 'OFF'}
          </span>
        </div>

        {tollSyncNotice && (
          <div className="mt-banner mt-banner-cyan" data-testid="tollgate-sync-banner">
            <span className="mt-row-start">
              <CheckCircle2 size={15} color="#00E676" />
              <span>{tollSyncNotice}</span>
            </span>
          </div>
        )}

        <form onSubmit={handleSaveTollgateRemote} style={{ display: 'grid', gap: 10 }}>
          {/* Auto-Include Toggle + Toll Buffer Margin (%) */}
          <div className="mt-grid-2" style={{ gap: 10, alignItems: 'end' }}>
            <div
              style={{
                padding: '9px 11px',
                borderRadius: 11,
                background: 'rgba(3, 11, 38, 0.72)',
                border: '1px solid rgba(0, 229, 255, 0.28)',
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                gap: 8,
                minHeight: 46
              }}
            >
              <div>
                <div style={{ fontSize: 11.5, fontWeight: 800, color: '#ffffff' }}>
                  {isTamil ? 'தானியங்கி டோல் சேர்ப்பு' : 'Auto-Include Toll'}
                </div>
                <div className="mt-muted" style={{ fontSize: 10 }}>
                  {isTamil ? 'பயணக் கட்டணத்தில் சேர்' : 'Include per trip fare'}
                </div>
              </div>
              <button
                type="button"
                role="switch"
                aria-checked={autoIncludeToll}
                className={`mt-pill-btn ${autoIncludeToll ? 'mt-pill-gold' : ''}`}
                style={{ minHeight: 34, padding: '4px 12px', fontSize: 11, fontWeight: 900 }}
                data-testid="tollgate-auto-include-toggle"
                onClick={() => {
                  setAutoIncludeToll((prev) => !prev);
                  setTollSyncNotice(null);
                }}
              >
                {autoIncludeToll
                  ? isTamil
                    ? 'இயக்கம் (ON)'
                    : 'ENABLED'
                  : isTamil
                    ? 'நிறுத்தம் (OFF)'
                    : 'DISABLED'}
              </button>
            </div>

            <div className="mt-field" style={{ marginBottom: 0 }}>
              <label className="mt-label" htmlFor="tollgate-buffer-input">
                {isTamil ? 'டோல் பஃபர் மார்ஜின் (Toll Buffer Margin %)' : 'Toll Buffer Margin (%)'}
              </label>
              <input
                id="tollgate-buffer-input"
                type="number"
                min={0}
                max={50}
                className="mt-input"
                data-testid="tollgate-buffer-percent-input"
                value={tollBufferPercent}
                onChange={(e) => {
                  setTollBufferPercent(e.target.value);
                  setTollSyncNotice(null);
                }}
              />
            </div>
          </div>

          {/* Editable Toll Corridor Rate Table */}
          <div>
            <div
              style={{
                fontSize: 11,
                fontWeight: 800,
                color: '#ffc107',
                marginBottom: 6,
                letterSpacing: 0.4
              }}
            >
              {isTamil
                ? 'முக்கிய வழித்தடங்கள் & NHAI Fastag கட்டண அட்டவணை (திருத்தலாம்)'
                : 'EDITABLE TOLL CORRIDOR RATE TABLE (NHAI FASTAG RATES)'}
            </div>
            <div
              style={{
                display: 'grid',
                gap: 7,
                maxHeight: 280,
                overflowY: 'auto',
                paddingRight: 2
              }}
              data-testid="toll-corridor-rate-table"
            >
              {corridorDrafts
                .filter((c) => !c.isGhatNoNhToll)
                .map((corridor) => (
                  <div
                    key={corridor.id}
                    data-testid={`toll-corridor-row-${corridor.id}`}
                    style={{
                      padding: '8px 10px',
                      borderRadius: 11,
                      background: 'rgba(3, 11, 38, 0.72)',
                      border: '1px solid rgba(255, 193, 7, 0.26)',
                      display: 'grid',
                      gap: 6
                    }}
                  >
                    <div className="mt-row" style={{ gap: 6 }}>
                      <div>
                        <div style={{ fontSize: 12, fontWeight: 800, color: '#ffffff' }}>
                          {isTamil ? corridor.corridorNameTa : corridor.corridorNameEn}
                        </div>
                        <div style={{ fontSize: 10, color: '#9cb4e0' }}>
                          {corridor.highwayCode} •{' '}
                          {(isTamil ? corridor.plazaNamesTa : corridor.plazaNamesEn).slice(0, 2).join(', ')}
                          {corridor.plazaNamesEn.length > 2 ? ` +${corridor.plazaNamesEn.length - 2}` : ''}
                        </div>
                      </div>
                      <span className="mt-badge mt-badge-cyan" style={{ fontSize: 9.5 }}>
                        {corridor.oneWayPlazaCount} {isTamil ? 'சுங்கம் (OW)' : 'Plaza OW'}
                      </span>
                    </div>

                    <div
                      style={{
                        display: 'grid',
                        gridTemplateColumns: 'repeat(3, minmax(0, 1fr))',
                        gap: 6
                      }}
                    >
                      <label style={{ fontSize: 10, color: '#a7bce2', display: 'grid', gap: 3 }}>
                        <span>{isTamil ? 'சுங்கங்கள் (OW)' : 'Plazas (OW)'}</span>
                        <input
                          type="number"
                          min={0}
                          max={20}
                          className="mt-input"
                          style={{ padding: '5px 7px', minHeight: 34, fontSize: 12 }}
                          data-testid={`toll-plaza-input-${corridor.id}`}
                          value={corridor.oneWayPlazaCount}
                          onChange={(e) =>
                            updateCorridorField(corridor.id, 'oneWayPlazaCount', e.target.value)
                          }
                        />
                      </label>
                      <label style={{ fontSize: 10, color: '#a7bce2', display: 'grid', gap: 3 }}>
                        <span>{isTamil ? '4S செடான் (OW/RT ₹)' : '4S Sedan OW ₹'}</span>
                        <input
                          type="number"
                          min={0}
                          className="mt-input"
                          style={{ padding: '5px 7px', minHeight: 34, fontSize: 12 }}
                          data-testid={`toll-sedan-ow-input-${corridor.id}`}
                          value={corridor.sedanOneWayInr}
                          onChange={(e) => {
                            const val = Math.max(0, Number(e.target.value) || 0);
                            setCorridorDrafts((prev) =>
                              prev.map((c) =>
                                c.id === corridor.id
                                  ? {
                                      ...c,
                                      sedanOneWayInr: val,
                                      sedanRoundTripInr: Math.round(val * 1.55)
                                    }
                                  : c
                              )
                            );
                          }}
                        />
                      </label>
                      <label style={{ fontSize: 10, color: '#a7bce2', display: 'grid', gap: 3 }}>
                        <span>{isTamil ? '7S SUV (OW ₹)' : '7S SUV OW ₹'}</span>
                        <input
                          type="number"
                          min={0}
                          className="mt-input"
                          style={{ padding: '5px 7px', minHeight: 34, fontSize: 12 }}
                          data-testid={`toll-suv-ow-input-${corridor.id}`}
                          value={corridor.suvOneWayInr}
                          onChange={(e) => {
                            const val = Math.max(0, Number(e.target.value) || 0);
                            setCorridorDrafts((prev) =>
                              prev.map((c) =>
                                c.id === corridor.id
                                  ? {
                                      ...c,
                                      suvOneWayInr: val,
                                      suvRoundTripInr: Math.round(val * 1.55)
                                    }
                                  : c
                              )
                            );
                          }}
                        />
                      </label>
                    </div>
                  </div>
                ))}
            </div>
          </div>

          <button
            type="submit"
            className="mt-btn-gold"
            data-testid="tollgate-save-sync-btn"
          >
            <Save size={16} />
            <span>
              {isTamil
                ? 'டோல்கேட் விதிகளை சேமி & புதுப்பி (SAVE & SYNC)'
                : 'SAVE & SYNC TOLLGATE REMOTE'}
            </span>
          </button>
        </form>
      </div>

      {/* Owner Advance Payment Rule & Company Merchant QR Code Setup */}
      <div className="mt-card mt-card-gold" data-testid="owner-payment-qr-master-card">
        <div className="mt-row" style={{ alignItems: 'flex-start', marginBottom: 8 }}>
          <div>
            <div className="mt-section-label" style={{ marginBottom: 2 }}>
              {isTamil
                ? 'முன்பண விதி & நிறுவன QR கட்டமைப்பு'
                : 'ADVANCE PAYMENT RULE & COMPANY QR SETUP'}
            </div>
            <div style={{ fontWeight: 800, fontSize: 14, color: '#ffffff' }}>
              {isTamil
                ? 'நிறுவன UPI QR குறியீடு & முன்பணம் (%)'
                : 'Official Merchant QR & Pre-Ride Advance %'}
            </div>
            <div className="mt-muted" style={{ fontSize: 11.5 }}>
              {isTamil
                ? 'பயணம் தொடங்கும் முன் வாடிக்கையாளர்கள் செலுத்த வேண்டிய முன்பணம் (%) மற்றும் நிறுவன QR-ஐ அமைக்கவும்.'
                : 'Configure advance % collected before ride start and upload official Company Merchant QR code.'}
            </div>
          </div>
          <span className="mt-badge mt-badge-gold" data-testid="owner-advance-badge">
            {Math.max(0, Math.min(100, Math.round(Number(advPercentInput) || 0)))}% ADV
          </span>
        </div>

        {paymentSyncNotice && (
          <div className="mt-banner mt-banner-cyan" data-testid="owner-payment-sync-banner">
            <span className="mt-row-start">
              <CheckCircle2 size={15} color="#00E676" />
              <span>{paymentSyncNotice}</span>
            </span>
          </div>
        )}

        <form onSubmit={handleSavePaymentMaster} style={{ display: 'grid', gap: 10 }}>
          {/* Quick Advance % Pills */}
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', alignItems: 'center' }}>
            <span className="mt-muted" style={{ fontSize: 11, fontWeight: 700 }}>
              {isTamil ? 'முன்பணம் %:' : 'Quick %:'}
            </span>
            {[20, 25, 30, 50].map((pct) => {
              const active = Number(advPercentInput) === pct;
              return (
                <button
                  key={pct}
                  type="button"
                  className={`mt-chip ${active ? 'active' : ''}`}
                  data-testid={`owner-adv-pill-${pct}`}
                  onClick={() => {
                    setAdvPercentInput(String(pct));
                    setPaymentSyncNotice(null);
                  }}
                >
                  {pct}%
                </button>
              );
            })}
          </div>

          <div className="mt-grid-2" style={{ gap: 10, alignItems: 'end' }}>
            <div className="mt-field" style={{ marginBottom: 0 }}>
              <label className="mt-label" htmlFor="owner-advance-pct">
                {isTamil ? 'முன்பண சதவீதம் (Advance %)' : 'Advance Payment Rule (%)'}
              </label>
              <input
                id="owner-advance-pct"
                type="number"
                min={0}
                max={100}
                className="mt-input"
                data-testid="owner-advance-percent-input"
                value={advPercentInput}
                onChange={(e) => {
                  setAdvPercentInput(e.target.value);
                  setPaymentSyncNotice(null);
                }}
              />
            </div>

            <div
              style={{
                padding: '9px 11px',
                borderRadius: 11,
                background: 'rgba(3, 11, 38, 0.72)',
                border: '1px solid rgba(0, 229, 255, 0.28)',
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                gap: 8,
                minHeight: 46
              }}
            >
              <div>
                <div style={{ fontSize: 11.5, fontWeight: 800, color: '#ffffff' }}>
                  {isTamil ? 'பயண முன் முன்பணம்' : 'Pre-Ride Advance'}
                </div>
                <div className="mt-muted" style={{ fontSize: 10 }}>
                  {requireAdvanceBeforeRide
                    ? isTamil
                      ? 'பயணம் முன் அவசியம்'
                      : 'Required before start'
                    : isTamil
                      ? 'விருப்பத் தேர்வு'
                      : 'Optional'}
                </div>
              </div>
              <button
                type="button"
                role="switch"
                aria-checked={requireAdvanceBeforeRide}
                className={`mt-pill-btn ${requireAdvanceBeforeRide ? 'mt-pill-gold' : ''}`}
                style={{ minHeight: 34, padding: '4px 10px', fontSize: 11, fontWeight: 900 }}
                data-testid="owner-require-advance-toggle"
                onClick={() => {
                  setRequireAdvanceBeforeRide((prev) => !prev);
                  setPaymentSyncNotice(null);
                }}
              >
                {requireAdvanceBeforeRide ? 'ON' : 'OFF'}
              </button>
            </div>
          </div>

          <div className="mt-grid-2">
            <div className="mt-field" style={{ marginBottom: 0 }}>
              <label className="mt-label" htmlFor="owner-upi-id">
                {isTamil ? 'அதிகாரப்பூர்வ UPI ID' : 'Official Company UPI ID'}
              </label>
              <input
                id="owner-upi-id"
                type="text"
                className="mt-input"
                data-testid="owner-upi-id-input"
                value={upiIdInput}
                onChange={(e) => {
                  setUpiIdInput(e.target.value);
                  setPaymentSyncNotice(null);
                }}
              />
            </div>

            <div className="mt-field" style={{ marginBottom: 0 }}>
              <label className="mt-label" htmlFor="owner-merchant-name">
                {isTamil ? 'நிறுவன பெயர் (Merchant)' : 'Merchant Display Name'}
              </label>
              <input
                id="owner-merchant-name"
                type="text"
                className="mt-input"
                data-testid="owner-merchant-name-input"
                value={merchantNameInput}
                onChange={(e) => {
                  setMerchantNameInput(e.target.value);
                  setPaymentSyncNotice(null);
                }}
              />
            </div>
          </div>

          {/* Company QR Code Upload + Live Preview */}
          <div
            style={{
              padding: 10,
              borderRadius: 12,
              background: 'rgba(3, 11, 38, 0.72)',
              border: '1px dashed rgba(255, 193, 7, 0.45)',
              display: 'grid',
              gap: 8
            }}
          >
            <div className="mt-row" style={{ flexWrap: 'wrap', gap: 8 }}>
              <label
                className="mt-btn-outline"
                style={{ cursor: 'pointer', minHeight: 38, padding: '6px 12px', fontSize: 12 }}
              >
                <span>
                  {isTamil ? '📷 நிறுவன QR படம் பதிவேற்று (Upload QR)' : '📷 Upload Company QR Image'}
                </span>
                <input
                  type="file"
                  accept="image/*"
                  style={{ display: 'none' }}
                  data-testid="owner-qr-upload-input"
                  onChange={(e) => void handleQrFileSelected(e)}
                />
              </label>

              {qrImageDataUrl && (
                <button
                  type="button"
                  className="mt-btn-outline mt-btn-danger"
                  style={{ minHeight: 38, padding: '6px 12px', fontSize: 11.5 }}
                  data-testid="owner-qr-clear-btn"
                  onClick={() => {
                    setQrImageDataUrl(null);
                    setPaymentSyncNotice(null);
                  }}
                >
                  {isTamil ? 'QR படத்தை நீக்கு' : 'Use Auto UPI QR'}
                </button>
              )}
            </div>

            <MerchantQrCard
              config={{
                advancePercent: Math.max(0, Math.min(100, Math.round(Number(advPercentInput) || 0))),
                requireAdvanceBeforeRide,
                upiId: upiIdInput.trim() || DEFAULT_OWNER_PAYMENT_CONFIG.upiId,
                merchantName: merchantNameInput.trim() || DEFAULT_OWNER_PAYMENT_CONFIG.merchantName,
                qrImageDataUrl,
                updatedAtIso: paymentConfig.updatedAtIso
              }}
              amountInr={Math.round(
                2000 * (Math.max(0, Math.min(100, Math.round(Number(advPercentInput) || 0))) / 100)
              )}
              isTa={isTamil}
              compact
              showPayButton={false}
            />
          </div>

          <button
            type="submit"
            className="mt-btn-gold"
            data-testid="owner-payment-save-sync-btn"
          >
            <Save size={16} />
            <span>
              {isTamil
                ? 'முன்பணம் & QR சேமி & புதுப்பி (SAVE & SYNC)'
                : 'SAVE & SYNC ADVANCE RULE & QR'}
            </span>
          </button>
        </form>
      </div>

      {/* 20-Car Slot Allocation Grid (Slot 01 to Slot 20) */}
      <div className="mt-card" data-testid="fleet-20-slot-grid">
        <div className="mt-row" style={{ marginBottom: 8 }}>
          <div>
            <div className="mt-section-label" style={{ marginBottom: 0 }}>
              {isTamil ? '20 கார் ஸ்லாட் ஒதுக்கீடு (SLOT 01 – 20)' : '20-CAR SLOT ALLOCATION (SLOT 01 – 20)'}
            </div>
            <div className="mt-muted" style={{ fontSize: 11 }}>
              Tap any slot to toggle On-Duty / Standby dispatch availability
            </div>
          </div>
          <span className="mt-badge mt-badge-cyan">{vehicles.length}/20 Active</span>
        </div>

        <div className="mt-slot-grid">
          {slots20.map(({ slotNumber, slotLabel, vehicle }) => {
            const dotColor = !vehicle
              ? 'rgba(205,214,244,0.35)'
              : vehicle.availabilityStatus === 'ON_TRIP'
                ? '#FF5252'
                : vehicle.onDuty && vehicle.availabilityStatus === 'AVAILABLE'
                  ? '#00E676'
                  : '#FFCA28';
            return (
              <button
                key={slotLabel}
                type="button"
                className={`mt-slot-card ${vehicle?.onDuty ? 'active' : ''}`}
                data-testid={`fleet-slot-${String(slotNumber).padStart(2, '0')}`}
                onClick={() => {
                  if (vehicle) void onToggleVehicleDuty(vehicle, !vehicle.onDuty);
                }}
                style={{ textAlign: 'left', cursor: vehicle ? 'pointer' : 'default' }}
              >
                <div className="mt-row" style={{ marginBottom: 3 }}>
                  <span style={{ fontSize: 10, fontWeight: 800, color: 'var(--mt-cyan)' }}>{slotLabel}</span>
                  <span style={{ width: 8, height: 8, borderRadius: '50%', background: dotColor }} />
                </div>
                <div style={{ fontWeight: 800, fontSize: 11.5, color: vehicle ? 'var(--mt-gold)' : 'var(--mt-silver)' }}>
                  {vehicle ? vehicle.regNumber : 'Open Slot'}
                </div>
                <div className="mt-muted" style={{ fontSize: 10.5, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                  {vehicle ? `${vehicle.driverName} • ${vehicle.onDuty ? 'ON' : 'OFF'}` : 'Ready to assign'}
                </div>
              </button>
            );
          })}
        </div>
      </div>

      {/* Fleet Expansion Controls */}
      <div className="mt-card">
        <div className="mt-section-label">FLEET EXPANSION TIERS</div>
        {[
          {
            label: 'Own TN57 Fleet',
            checked: expansionConfig.ownFleetEnabled,
            onChange: (val: boolean) =>
              onUpdateExpansion({
                ownFleetEnabled: val,
                partnerFleetEnabled: expansionConfig.partnerFleetEnabled,
                independentFleetEnabled: expansionConfig.independentFleetEnabled
              })
          },
          {
            label: 'Partner Agency Fleet',
            checked: expansionConfig.partnerFleetEnabled,
            onChange: (val: boolean) =>
              onUpdateExpansion({
                ownFleetEnabled: expansionConfig.ownFleetEnabled,
                partnerFleetEnabled: val,
                independentFleetEnabled: expansionConfig.independentFleetEnabled
              })
          },
          {
            label: 'Independent Owner-Drivers',
            checked: expansionConfig.independentFleetEnabled,
            onChange: (val: boolean) =>
              onUpdateExpansion({
                ownFleetEnabled: expansionConfig.ownFleetEnabled,
                partnerFleetEnabled: expansionConfig.partnerFleetEnabled,
                independentFleetEnabled: val
              })
          }
        ].map((tier) => (
          <div key={tier.label} className="mt-row" style={{ padding: '7px 0', borderBottom: '1px solid rgba(0,229,255,0.14)' }}>
            <span style={{ fontSize: 13, fontWeight: 700 }}>{tier.label}</span>
            <label className="mt-switch">
              <input
                type="checkbox"
                checked={tier.checked}
                onChange={(e) => void tier.onChange(e.target.checked)}
              />
              <span className="mt-switch-slider" />
            </label>
          </div>
        ))}
      </div>
    </div>
  );
};

/* ============================================================================
 * TILE 5: TAXI A-TO-Z VEHICLE MASTER (ODOMETER, FUEL KM/L, SPARE PARTS)
 * ========================================================================== */
interface TaxiMasterTilePanelProps {
  vehicles: FleetVehicle[];
  taxiTelemetry: Record<string, TaxiMasterTelemetry>;
  vehicleTelemetryMap?: Record<string, VehicleShiftTelemetry>;
  strings: AppStrings;
  onLogSparePart: (vehicleId: string, entry: { odometerKm: number; fuelKmpl: number; partOrService: string; costInr: number }) => void;
  onAddVehicle: (payload: AddVehiclePayload) => Promise<void>;
  onUpdateManualClosingOdometer?: (vehicleId: string, manualClosingOdometerKm: number) => void;
  onVerifyShiftAudit?: (vehicleId: string) => void;
  onFlagShiftDiscrepancy?: (vehicleId: string, note?: string) => void;
  onResetDailyShift?: (vehicle: FleetVehicle) => void;
}

export const TaxiMasterTilePanel: React.FC<TaxiMasterTilePanelProps> = ({
  vehicles,
  taxiTelemetry,
  vehicleTelemetryMap = {},
  strings,
  onLogSparePart,
  onAddVehicle,
  onUpdateManualClosingOdometer,
  onVerifyShiftAudit,
  onFlagShiftDiscrepancy,
  onResetDailyShift
}) => {
  const isTamil = strings.language === 'ta';
  const [search, setSearch] = useState('');
  const [activeLogVehicleId, setActiveLogVehicleId] = useState<string | null>(null);
  const [odoInput, setOdoInput] = useState('');
  const [fuelInput, setFuelInput] = useState('');
  const [partInput, setPartInput] = useState('');
  const [costInput, setCostInput] = useState('');
  const [showAddForm, setShowAddForm] = useState(false);

  const [newReg, setNewReg] = useState('TN 57 AX 9021');
  const [newModel, setNewModel] = useState('Toyota Innova Crysta');
  const [newCat, setNewCat] = useState<FleetCategory>('SUV_INNOVA');
  const [newTier, setNewTier] = useState<FleetTier>('OWN');
  const [newDriver, setNewDriver] = useState('');
  const [newMobile, setNewMobile] = useState('');

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return vehicles.filter(
      (v) =>
        !q ||
        v.regNumber.toLowerCase().includes(q) ||
        v.modelName.toLowerCase().includes(q) ||
        v.driverName.toLowerCase().includes(q)
    );
  }, [vehicles, search]);

  const handleSaveSpare = (vehicleId: string) => {
    const current = taxiTelemetry[vehicleId];
    onLogSparePart(vehicleId, {
      odometerKm: Math.max(current?.odometerKm ?? 0, Number(odoInput) || current?.odometerKm || 40000),
      fuelKmpl: Number(fuelInput) || current?.fuelEfficiencyKmpl || 18.0,
      partOrService: partInput.trim() || 'Routine 10,000 km Service',
      costInr: Math.max(0, Number(costInput) || 0)
    });
    setActiveLogVehicleId(null);
    setPartInput('');
    setCostInput('');
  };

  const handleAddCab = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newReg.trim() || !newDriver.trim()) return;
    await onAddVehicle({
      regNumber: newReg.trim(),
      modelName: newModel.trim(),
      category: newCat,
      fleetTier: newTier,
      seatCapacity: newCat === 'TEMPO_TRAVELLER' ? 14 : newCat === 'SUV_INNOVA' ? 7 : 4,
      driverName: newDriver.trim(),
      driverMobile: newMobile.trim() || '9842100000',
      driverLicense: 'TN57-2026-NEW',
      insuranceExpiry: '31 Dec 2027',
      permitExpiry: '31 Dec 2027',
      fitnessExpiry: '31 Dec 2027',
      nextServiceDue: '15 Jun 2027'
    });
    setShowAddForm(false);
    setNewDriver('');
    setNewMobile('');
  };

  return (
    <div data-testid="tile-panel-taxi">
      <div className="mt-card mt-card-gold">
        <div className="mt-row" style={{ marginBottom: 8 }}>
          <div>
            <div className="mt-section-label" style={{ marginBottom: 0 }}>
              {isTamil ? 'டாக்ஸி A-to-Z வாகனப் பதிவேடு' : 'TAXI A-TO-Z VEHICLE MASTER'}
            </div>
            <div className="mt-muted" style={{ fontSize: 11.5 }}>
              TN 57 Reg • Odometer • Fuel km/L • Spare Parts &amp; Service History
            </div>
          </div>
          <button
            type="button"
            className="mt-pill-btn mt-pill-gold"
            data-testid="taxi-toggle-add-form-btn"
            onClick={() => setShowAddForm((p) => !p)}
          >
            <Plus size={13} />
            <span>{showAddForm ? 'Close' : 'Add Cab'}</span>
          </button>
        </div>

        <div style={{ position: 'relative' }}>
          <Search size={14} style={{ position: 'absolute', left: 11, top: 14, color: '#FFC107' }} />
          <input
            className="mt-input"
            style={{ paddingLeft: 34 }}
            placeholder="Search TN 57 reg, model, or driver..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
      </div>

      {showAddForm && (
        <form className="mt-card" onSubmit={handleAddCab} data-testid="taxi-add-vehicle-form">
          <div className="mt-section-label">REGISTER NEW TN57 TAXI</div>
          <div className="mt-grid-2">
            <div className="mt-field">
              <label className="mt-label">TN 57 Reg Number</label>
              <input className="mt-input" value={newReg} onChange={(e) => setNewReg(e.target.value)} required />
            </div>
            <div className="mt-field">
              <label className="mt-label">Model</label>
              <input className="mt-input" value={newModel} onChange={(e) => setNewModel(e.target.value)} required />
            </div>
            <div className="mt-field">
              <label className="mt-label">Driver Name</label>
              <input className="mt-input" value={newDriver} onChange={(e) => setNewDriver(e.target.value)} required />
            </div>
            <div className="mt-field">
              <label className="mt-label">Driver Mobile</label>
              <input className="mt-input" value={newMobile} onChange={(e) => setNewMobile(e.target.value)} />
            </div>
            <div className="mt-field">
              <label className="mt-label">Category</label>
              <select className="mt-select" value={newCat} onChange={(e) => setNewCat(e.target.value as FleetCategory)}>
                <option value="SEDAN">Sedan (4S)</option>
                <option value="SUV_INNOVA">SUV / Innova (7S)</option>
                <option value="TEMPO_TRAVELLER">Tempo Traveller (12S+)</option>
              </select>
            </div>
            <div className="mt-field">
              <label className="mt-label">Tier</label>
              <select className="mt-select" value={newTier} onChange={(e) => setNewTier(e.target.value as FleetTier)}>
                <option value="OWN">Own Fleet</option>
                <option value="PARTNER">Partner Fleet</option>
                <option value="INDEPENDENT">Independent</option>
              </select>
            </div>
          </div>
          <button type="submit" className="mt-btn-gold">SAVE TAXI TO FLEET</button>
        </form>
      )}

      {filtered.map((v) => {
        const tel = taxiTelemetry[v.id] ?? {
          odometerKm: 42500,
          fuelEfficiencyKmpl: 18.2,
          lastOilChangeKm: 39800,
          spareLogs: []
        };
        const isLogging = activeLogVehicleId === v.id;
        return (
          <div key={v.id} className="mt-card" data-testid={`taxi-master-card-${v.id}`}>
            <div className="mt-row" style={{ marginBottom: 8 }}>
              <div>
                <div style={{ fontWeight: 800, fontSize: 15, color: 'var(--mt-gold)' }}>{v.regNumber}</div>
                <div className="mt-muted" style={{ fontSize: 12 }}>
                  {v.modelName} • {FLEET_CATEGORY_META[v.category].displayName} ({v.seatCapacity}S)
                </div>
              </div>
              <span className="mt-badge mt-badge-cyan">{v.fleetTier}</span>
            </div>

            <div className="mt-grid-3" style={{ marginBottom: 8 }}>
              <div className="mt-kpi">
                <div className="mt-kpi-label" style={{ marginTop: 0 }}>ODOMETER</div>
                <div className="mt-kpi-value mt-gold-text" style={{ fontSize: 13.5 }}>
                  {tel.odometerKm.toLocaleString('en-IN')} km
                </div>
              </div>
              <div className="mt-kpi">
                <div className="mt-kpi-label" style={{ marginTop: 0 }}>
                  <Fuel size={10} style={{ verticalAlign: '-1px', marginRight: 2 }} />
                  MILEAGE
                </div>
                <div className="mt-kpi-value mt-cyan-text" style={{ fontSize: 13.5 }}>
                  {tel.fuelEfficiencyKmpl.toFixed(1)} km/L
                </div>
              </div>
              <div className="mt-kpi">
                <div className="mt-kpi-label" style={{ marginTop: 0 }}>NEXT SERVICE</div>
                <div className="mt-kpi-value" style={{ fontSize: 12, color: 'var(--mt-green)' }}>
                  {v.nextServiceDue}
                </div>
              </div>
            </div>

            <TaxiOdometerAuditSection
              vehicle={v}
              telemetry={vehicleTelemetryMap[v.id] ?? resetDailyShiftRecord(v, tel.odometerKm)}
              isTamil={isTamil}
              onUpdateManualClosingOdometer={(vid, closingKm) =>
                onUpdateManualClosingOdometer?.(vid, closingKm)
              }
              onVerifyShiftAudit={(vid) => onVerifyShiftAudit?.(vid)}
              onFlagShiftDiscrepancy={(vid, note) => onFlagShiftDiscrepancy?.(vid, note)}
              onResetDailyShift={(veh) => onResetDailyShift?.(veh)}
            />

            {tel.spareLogs.slice(0, 2).map((log) => (
              <div
                key={log.id}
                className="mt-row"
                style={{
                  fontSize: 11.5,
                  padding: '6px 9px',
                  borderRadius: 9,
                  background: 'rgba(3, 11, 38, 0.7)',
                  marginBottom: 5
                }}
              >
                <span>
                  <Wrench size={11} color="#00E5FF" style={{ marginRight: 4, verticalAlign: '-1px' }} />
                  {log.partOrService} ({log.odometerKm.toLocaleString('en-IN')} km)
                </span>
                <strong className="mt-gold-text">{formatInr(log.costInr)}</strong>
              </div>
            ))}

            {isLogging ? (
              <div style={{ marginTop: 8, padding: 10, borderRadius: 12, background: 'rgba(3,11,38,0.82)', border: '1px solid rgba(255,193,7,0.4)' }}>
                <div className="mt-grid-2">
                  <div className="mt-field">
                    <label className="mt-label">Odometer (km)</label>
                    <input className="mt-input" type="number" value={odoInput} onChange={(e) => setOdoInput(e.target.value)} />
                  </div>
                  <div className="mt-field">
                    <label className="mt-label">Fuel km/L</label>
                    <input className="mt-input" type="number" step="0.1" value={fuelInput} onChange={(e) => setFuelInput(e.target.value)} />
                  </div>
                  <div className="mt-field">
                    <label className="mt-label">Spare Part / Service</label>
                    <input className="mt-input" value={partInput} placeholder="Brake pad / Oil service" onChange={(e) => setPartInput(e.target.value)} />
                  </div>
                  <div className="mt-field">
                    <label className="mt-label">Cost (₹)</label>
                    <input className="mt-input" type="number" value={costInput} onChange={(e) => setCostInput(e.target.value)} />
                  </div>
                </div>
                <div className="mt-grid-2">
                  <button type="button" className="mt-btn-outline" onClick={() => setActiveLogVehicleId(null)}>CANCEL</button>
                  <button
                    type="button"
                    className="mt-btn-gold"
                    style={{ minHeight: 40 }}
                    data-testid={`taxi-save-spare-${v.id}`}
                    onClick={() => handleSaveSpare(v.id)}
                  >
                    SAVE LOG
                  </button>
                </div>
              </div>
            ) : (
              <button
                type="button"
                className="mt-btn-outline"
                style={{ width: '100%', marginTop: 4 }}
                data-testid={`taxi-open-spare-${v.id}`}
                onClick={() => {
                  setActiveLogVehicleId(v.id);
                  setOdoInput(String(tel.odometerKm + 250));
                  setFuelInput(String(tel.fuelEfficiencyKmpl));
                }}
              >
                <Wrench size={13} />
                <span>+ LOG SPARE PART / ODOMETER</span>
              </button>
            )}
          </div>
        );
      })}
    </div>
  );
};

/* ============================================================================
 * TILE 6: DRIVER MANAGEMENT (DUTY LINE, ATTENDANCE & BATTA TRACKER)
 * ========================================================================== */
interface DriverManagerTilePanelProps {
  vehicles: FleetVehicle[];
  bookings: Booking[];
  tariffs: TariffPlan[];
  strings: AppStrings;
  onToggleVehicleDuty: (vehicle: FleetVehicle, onDuty: boolean) => Promise<void>;
}

export const DriverManagerTilePanel: React.FC<DriverManagerTilePanelProps> = ({
  vehicles,
  bookings,
  tariffs,
  strings,
  onToggleVehicleDuty
}) => {
  const isTamil = strings.language === 'ta';
  const [dutyFilter, setDutyFilter] = useState<'ALL' | 'ON_DUTY' | 'OFF_DUTY'>('ALL');
  const defaultBatta = tariffs.find((t) => t.category === 'SEATER_4')?.driverBattaInr ?? 400;

  const filtered = useMemo(
    () =>
      vehicles.filter((v) =>
        dutyFilter === 'ALL' ? true : dutyFilter === 'ON_DUTY' ? v.onDuty : !v.onDuty
      ),
    [vehicles, dutyFilter]
  );

  const onDutyCount = vehicles.filter((v) => v.onDuty).length;
  const onTripCount = vehicles.filter((v) => v.availabilityStatus === 'ON_TRIP').length;

  return (
    <div data-testid="tile-panel-driver">
      <div className="mt-card mt-card-gold">
        <div className="mt-row-start" style={{ marginBottom: 8 }}>
          <UserCheck size={18} color="#FFC107" />
          <div>
            <div className="mt-section-label" style={{ marginBottom: 0 }}>
              {isTamil ? 'ஓட்டுநர் ட்யூட்டி, வருகை & பட்டா' : 'DRIVER DUTY LINE, ATTENDANCE & BATTA'}
            </div>
            <div className="mt-muted" style={{ fontSize: 11.5 }}>
              Real-time driver shift control synced with dispatch queue
            </div>
          </div>
        </div>

        <div className="mt-grid-3" style={{ marginBottom: 10 }}>
          <div className="mt-kpi">
            <div className="mt-kpi-value mt-gold-text">{vehicles.length}</div>
            <div className="mt-kpi-label">Drivers</div>
          </div>
          <div className="mt-kpi">
            <div className="mt-kpi-value" style={{ color: 'var(--mt-green)' }}>{onDutyCount}</div>
            <div className="mt-kpi-label">Present / On</div>
          </div>
          <div className="mt-kpi">
            <div className="mt-kpi-value mt-cyan-text">{onTripCount}</div>
            <div className="mt-kpi-label">On Trip</div>
          </div>
        </div>

        <div className="mt-seg-row mt-seg-3">
          {(['ALL', 'ON_DUTY', 'OFF_DUTY'] as const).map((f) => (
            <button
              key={f}
              type="button"
              className={`mt-seg-btn ${dutyFilter === f ? 'active' : ''}`}
              onClick={() => setDutyFilter(f)}
            >
              {f === 'ALL' ? 'All' : f === 'ON_DUTY' ? 'On Duty' : 'Off Duty'}
            </button>
          ))}
        </div>
      </div>

      {filtered.map((v) => {
        const driverTrips = bookings.filter(
          (b) => b.assignedVehicleId === v.id && b.status !== 'CANCELLED'
        );
        const battaEarned = Math.max(driverTrips.length, v.onDuty ? 1 : 0) * defaultBatta;
        const attendanceLabel =
          v.availabilityStatus === 'ON_TRIP'
            ? 'ON TRIP'
            : v.onDuty
              ? 'PRESENT • LINE READY'
              : 'OFF SHIFT';
        return (
          <div key={v.id} className="mt-card" data-testid={`driver-roster-card-${v.id}`}>
            <div className="mt-row" style={{ alignItems: 'flex-start', marginBottom: 6 }}>
              <div>
                <div style={{ fontWeight: 800, fontSize: 14.5, color: '#ffffff' }}>{v.driverName}</div>
                <div className="mt-gold-text" style={{ fontSize: 12, fontWeight: 700 }}>
                  {v.regNumber} • {v.modelName}
                </div>
                <div className="mt-muted" style={{ fontSize: 11.5 }}>
                  Lic: {v.driverLicense || 'TN57-VERIFIED'} • {v.driverMobile}
                </div>
              </div>
              <label className="mt-switch">
                <input
                  type="checkbox"
                  checked={v.onDuty}
                  data-testid={`driver-duty-toggle-${v.id}`}
                  onChange={(e) => void onToggleVehicleDuty(v, e.target.checked)}
                />
                <span className="mt-switch-slider" />
              </label>
            </div>

            <div className="mt-row" style={{ fontSize: 12 }}>
              <span
                className={`mt-badge ${
                  v.availabilityStatus === 'ON_TRIP'
                    ? 'mt-badge-red'
                    : v.onDuty
                      ? 'mt-badge-green'
                      : 'mt-badge-amber'
                }`}
              >
                {attendanceLabel}
              </span>
              <span className="mt-muted">
                Batta: <strong className="mt-gold-text">{formatInr(battaEarned)}</strong>
              </span>
              <a href={`tel:${v.driverMobile}`} className="mt-pill-btn mt-pill-cyan">
                <PhoneCall size={12} />
                <span>Call</span>
              </a>
            </div>
          </div>
        );
      })}
    </div>
  );
};

/* ============================================================================
 * TILE 7: ACCOUNTS & NET PROFIT LEDGER (COLLECTION, DIESEL, SPARES, INVOICES)
 * ========================================================================== */
interface AccountsLedgerTilePanelProps {
  summary: FleetSummaryMetrics;
  vehicles: FleetVehicle[];
  bookings: Booking[];
  tariffs: TariffPlan[];
  expenses: FleetExpenseEntry[];
  strings: AppStrings;
  onAddExpense: (entry: Omit<FleetExpenseEntry, 'id'>) => void;
}

export const AccountsLedgerTilePanel: React.FC<AccountsLedgerTilePanelProps> = ({
  summary,
  vehicles,
  bookings,
  tariffs,
  expenses,
  strings,
  onAddExpense
}) => {
  const isTamil = strings.language === 'ta';
  const [showExpenseForm, setShowExpenseForm] = useState(false);
  const [expReg, setExpReg] = useState(vehicles[0]?.regNumber ?? 'TN 57 AC 7824');
  const [expCat, setExpCat] = useState<FleetExpenseEntry['category']>('DIESEL');
  const [expDesc, setExpDesc] = useState('');
  const [expAmount, setExpAmount] = useState('');
  const [invoiceBooking, setInvoiceBooking] = useState<Booking | null>(null);
  const [aiInsights, setAiInsights] = useState<FleetAiInsights | null>(null);
  const [aiLoading, setAiLoading] = useState(false);

  const grossCollection = useMemo(
    () =>
      bookings
        .filter((b) => b.status !== 'CANCELLED')
        .reduce((acc, b) => acc + effectiveFareInr(b), 0),
    [bookings]
  );

  const totalExpenses = useMemo(
    () => expenses.reduce((acc, e) => acc + e.amountInr, 0),
    [expenses]
  );

  const battaUnit = tariffs.find((t) => t.category === 'SEATER_4')?.driverBattaInr ?? 400;
  const totalBattaOutflow = useMemo(
    () => bookings.filter((b) => b.status === 'COMPLETED' || b.status === 'ACTIVE').length * battaUnit,
    [bookings, battaUnit]
  );

  const netProfit = grossCollection - totalExpenses - totalBattaOutflow;

  const handleCreateExpense = (e: React.FormEvent) => {
    e.preventDefault();
    const amt = Number(expAmount);
    if (!amt || amt <= 0) return;
    onAddExpense({
      dateLabel: '12 Dec 2026',
      vehicleReg: expReg,
      category: expCat,
      description: expDesc.trim() || `${expCat} Entry`,
      amountInr: amt
    });
    setExpDesc('');
    setExpAmount('');
    setShowExpenseForm(false);
  };

  const handleGenerateInsights = async () => {
    setAiLoading(true);
    try {
      const res = await generateFleetInsights(vehicles, bookings, strings.language);
      setAiInsights(res);
    } finally {
      setAiLoading(false);
    }
  };

  return (
    <div data-testid="tile-panel-accounts">
      <div className="mt-card mt-card-gold">
        <div className="mt-row" style={{ marginBottom: 10 }}>
          <div>
            <div className="mt-section-label" style={{ marginBottom: 0 }}>
              {isTamil ? 'கணக்குகள், டீசல் & நிகர லாபம்' : 'ACCOUNTS, EXPENSES & NET PROFIT LEDGER'}
            </div>
            <div className="mt-muted" style={{ fontSize: 11.5 }}>
              Fleet YTD: ₹{Math.floor(summary.totalFleetRevenueInr / 1000)}K • Live Cashflow
            </div>
          </div>
          <button
            type="button"
            className="mt-pill-btn mt-pill-gold"
            data-testid="accounts-add-expense-toggle"
            onClick={() => setShowExpenseForm((p) => !p)}
          >
            <Plus size={13} />
            <span>Expense</span>
          </button>
        </div>

        <div className="mt-grid-2" style={{ marginBottom: 8 }}>
          <div className="mt-kpi">
            <div className="mt-kpi-label" style={{ marginTop: 0 }}>GROSS COLLECTION</div>
            <div className="mt-kpi-value mt-gold-text" style={{ fontSize: 17 }} data-testid="accounts-gross-value">
              {formatInr(grossCollection)}
            </div>
          </div>
          <div className="mt-kpi">
            <div className="mt-kpi-label" style={{ marginTop: 0 }}>DIESEL &amp; SPARES</div>
            <div className="mt-kpi-value" style={{ fontSize: 17, color: 'var(--mt-red)' }} data-testid="accounts-expenses-value">
              {formatInr(totalExpenses)}
            </div>
          </div>
          <div className="mt-kpi">
            <div className="mt-kpi-label" style={{ marginTop: 0 }}>DRIVER BATTA</div>
            <div className="mt-kpi-value mt-cyan-text" style={{ fontSize: 17 }}>
              {formatInr(totalBattaOutflow)}
            </div>
          </div>
          <div className="mt-kpi">
            <div className="mt-kpi-label" style={{ marginTop: 0 }}>NET PROFIT</div>
            <div
              className="mt-kpi-value"
              style={{ fontSize: 17, color: netProfit >= 0 ? 'var(--mt-green)' : 'var(--mt-red)' }}
              data-testid="accounts-net-profit-value"
            >
              {formatInr(netProfit)}
            </div>
          </div>
        </div>

        <button
          type="button"
          className="mt-btn-ai"
          disabled={aiLoading}
          data-testid="accounts-ai-insights-btn"
          onClick={() => void handleGenerateInsights()}
        >
          <Sparkles size={15} />
          <span>{aiLoading ? strings.aiThinkingLabel : strings.aiGenerateInsightsCta}</span>
        </button>

        {aiInsights && (
          <div
            style={{
              marginTop: 10,
              padding: 10,
              borderRadius: 12,
              background: 'rgba(3,11,38,0.82)',
              border: '1px solid rgba(0,229,255,0.35)',
              fontSize: 12
            }}
            data-testid="accounts-ai-insights-result"
          >
            <div style={{ fontWeight: 700, color: 'var(--mt-cyan)', marginBottom: 4 }}>
              <TrendingUp size={13} style={{ verticalAlign: '-2px', marginRight: 4 }} />
              {aiInsights.engineLabel}
            </div>
            <div>{aiInsights.executiveSummary}</div>
          </div>
        )}
      </div>

      {showExpenseForm && (
        <form className="mt-card" onSubmit={handleCreateExpense} data-testid="accounts-expense-form">
          <div className="mt-section-label">LOG DIESEL / SPARE EXPENSE</div>
          <div className="mt-grid-2">
            <div className="mt-field">
              <label className="mt-label">Vehicle</label>
              <select className="mt-select" value={expReg} onChange={(e) => setExpReg(e.target.value)}>
                {vehicles.map((v) => (
                  <option key={v.id} value={v.regNumber}>{v.regNumber}</option>
                ))}
              </select>
            </div>
            <div className="mt-field">
              <label className="mt-label">Category</label>
              <select
                className="mt-select"
                value={expCat}
                onChange={(e) => setExpCat(e.target.value as FleetExpenseEntry['category'])}
              >
                <option value="DIESEL">Diesel / Fuel</option>
                <option value="SPARES">Spare Parts</option>
                <option value="TOLL_PERMIT">Toll / Ghat Permit</option>
                <option value="SERVICE">Workshop Service</option>
              </select>
            </div>
            <div className="mt-field">
              <label className="mt-label">Description</label>
              <input
                className="mt-input"
                placeholder="HP Diesel Bunk / Oil Filter"
                value={expDesc}
                data-testid="accounts-expense-desc"
                onChange={(e) => setExpDesc(e.target.value)}
              />
            </div>
            <div className="mt-field">
              <label className="mt-label">Amount (₹)</label>
              <input
                type="number"
                className="mt-input"
                placeholder="1500"
                value={expAmount}
                data-testid="accounts-expense-amount"
                onChange={(e) => setExpAmount(e.target.value)}
                required
              />
            </div>
          </div>
          <button type="submit" className="mt-btn-gold" data-testid="accounts-expense-submit">
            ADD TO EXPENSE LEDGER
          </button>
        </form>
      )}

      {/* Expenses List */}
      <div className="mt-card">
        <div className="mt-section-label">DIESEL &amp; SPARE EXPENSES ({expenses.length})</div>
        <div style={{ display: 'grid', gap: 7 }}>
          {expenses.map((exp) => (
            <div
              key={exp.id}
              className="mt-row"
              style={{
                padding: '9px 11px',
                borderRadius: 11,
                background: 'rgba(3,11,38,0.72)',
                border: '1px solid rgba(255,82,82,0.28)'
              }}
            >
              <div>
                <div style={{ fontWeight: 700, fontSize: 12.5 }}>{exp.description}</div>
                <div className="mt-muted" style={{ fontSize: 11 }}>
                  {exp.vehicleReg} • {exp.category} • {exp.dateLabel}
                </div>
              </div>
              <strong style={{ color: 'var(--mt-red)' }}>−{formatInr(exp.amountInr)}</strong>
            </div>
          ))}
        </div>
      </div>

      {/* Clickable Trip Invoices Ledger */}
      <div className="mt-card">
        <div className="mt-section-label">TRIP INVOICES LEDGER ({bookings.length})</div>
        <div style={{ display: 'grid', gap: 7 }}>
          {bookings.slice(0, 8).map((b) => (
            <button
              key={b.id}
              type="button"
              onClick={() => setInvoiceBooking(b)}
              style={{
                width: '100%',
                textAlign: 'left',
                padding: '9px 11px',
                borderRadius: 11,
                border: '1px solid rgba(0,229,255,0.26)',
                background: 'rgba(3,11,38,0.72)',
                color: '#fff',
                cursor: 'pointer'
              }}
              data-testid={`accounts-invoice-${b.bookingRef}`}
            >
              <div className="mt-row">
                <div>
                  <div style={{ fontWeight: 800, color: 'var(--mt-gold)', fontSize: 12.5 }}>
                    {b.bookingRef} • {b.customerName}
                  </div>
                  <div className="mt-muted" style={{ fontSize: 11 }}>
                    {b.pickupLocation} ➔ {b.dropLocation} ({BOOKING_STATUS_DISPLAY[b.status]})
                  </div>
                </div>
                <div style={{ textAlign: 'right' }}>
                  <div style={{ fontWeight: 800, color: 'var(--mt-gold)' }}>{formatInr(effectiveFareInr(b))}</div>
                  <div className="mt-cyan-text" style={{ fontSize: 10.5 }}>
                    <FileText size={10} style={{ verticalAlign: '-1px', marginRight: 2 }} />
                    PDF
                  </div>
                </div>
              </div>
            </button>
          ))}
        </div>
      </div>

      {invoiceBooking && (
        <InvoiceModal
          booking={invoiceBooking}
          tariffs={tariffs}
          strings={strings}
          onClose={() => setInvoiceBooking(null)}
        />
      )}
    </div>
  );
};

/* ============================================================================
 * TILE 8: DOCUMENTS 30-DAY EXPIRY ALERTS (INSURANCE, FC, PERMIT, TAX, LICENSE)
 * ========================================================================== */
interface DocumentsAlertsTilePanelProps {
  vehicles: FleetVehicle[];
  strings: AppStrings;
  onUpdateVehicleCompliance: (vehicle: FleetVehicle, payload: UpdateVehicleCompliancePayload) => Promise<void>;
}

export const DocumentsAlertsTilePanel: React.FC<DocumentsAlertsTilePanelProps> = ({
  vehicles,
  strings,
  onUpdateVehicleCompliance
}) => {
  const isTamil = strings.language === 'ta';
  const [filter, setFilter] = useState<'URGENT' | 'ALL'>('ALL');
  const [renewingKey, setRenewingKey] = useState<string | null>(null);
  const [statusMsg, setStatusMsg] = useState<string | null>(null);

  const alerts = useMemo(() => buildDocumentExpiryAlerts(vehicles), [vehicles]);
  const urgentCount = alerts.filter((a) => a.severity !== 'OK').length;
  const visible = useMemo(
    () => (filter === 'URGENT' ? alerts.filter((a) => a.severity !== 'OK') : alerts.slice(0, 30)),
    [alerts, filter]
  );

  const handleQuickRenew = async (vehicleId: string, docType: string) => {
    const vehicle = vehicles.find((v) => v.id === vehicleId);
    if (!vehicle) return;
    setRenewingKey(`${vehicleId}_${docType}`);
    try {
      const nextDate = '31 Dec 2028';
      await onUpdateVehicleCompliance(vehicle, {
        insuranceExpiry: docType === 'Insurance' ? nextDate : vehicle.insuranceExpiry,
        fitnessExpiry: docType === 'FC (Fitness)' ? nextDate : vehicle.fitnessExpiry,
        permitExpiry: docType === 'Permit' ? nextDate : vehicle.permitExpiry,
        nextServiceDue: vehicle.nextServiceDue,
        serviceAlert: false,
        availabilityStatus: vehicle.availabilityStatus === 'MAINTENANCE' ? 'AVAILABLE' : vehicle.availabilityStatus
      });
      setStatusMsg(`Renewed ${docType} for ${vehicle.regNumber} until ${nextDate}.`);
    } finally {
      setRenewingKey(null);
    }
  };

  return (
    <div data-testid="tile-panel-documents">
      <div className="mt-card mt-card-gold">
        <div className="mt-row" style={{ marginBottom: 8 }}>
          <div className="mt-row-start">
            <FileCheck2 size={18} color="#FFC107" />
            <div>
              <div className="mt-section-label" style={{ marginBottom: 0 }}>
                {isTamil ? '30-நாள் ஆவண காலாவதி எச்சரிக்கைகள்' : '30-DAY DOCUMENT EXPIRY ALERTS'}
              </div>
              <div className="mt-muted" style={{ fontSize: 11.5 }}>
                Insurance • FC (Fitness) • Permit • Road Tax • Driver License
              </div>
            </div>
          </div>
          <span className={`mt-badge ${urgentCount > 0 ? 'mt-badge-amber' : 'mt-badge-green'}`}>
            {urgentCount} Urgent
          </span>
        </div>

        <div className="mt-seg-row mt-seg-2">
          <button
            type="button"
            className={`mt-seg-btn ${filter === 'ALL' ? 'active' : ''}`}
            onClick={() => setFilter('ALL')}
          >
            All Documents ({alerts.length})
          </button>
          <button
            type="button"
            className={`mt-seg-btn ${filter === 'URGENT' ? 'active' : ''}`}
            data-testid="docs-filter-urgent"
            onClick={() => setFilter('URGENT')}
          >
            ≤30 Days / Expired ({urgentCount})
          </button>
        </div>
      </div>

      {statusMsg && <div className="mt-banner mt-banner-cyan">{statusMsg}</div>}

      {visible.length === 0 ? (
        <div className="mt-card" style={{ textAlign: 'center', padding: 20 }}>
          <CheckCircle2 size={30} color="#00E676" />
          <div style={{ fontWeight: 800, marginTop: 6 }}>All Fleet Documents Valid!</div>
        </div>
      ) : (
        visible.map((item) => {
          const key = `${item.vehicleId}_${item.docType}`;
          const badgeClass =
            item.severity === 'EXPIRED'
              ? 'mt-badge-red'
              : item.severity === 'URGENT_30D'
                ? 'mt-badge-amber'
                : 'mt-badge-green';
          return (
            <div key={key} className="mt-card" style={{ padding: 12 }} data-testid={`doc-alert-${item.vehicleId}-${item.docType.toLowerCase().replace(/[^a-z]/g, '')}`}>
              <div className="mt-row">
                <div>
                  <div style={{ fontWeight: 800, fontSize: 13.5, color: 'var(--mt-gold)' }}>
                    {item.regNumber} • {item.docType}
                  </div>
                  <div className="mt-muted" style={{ fontSize: 11.5 }}>
                    Driver: {item.driverName} • Expiry: <strong>{item.expiryLabel}</strong>
                  </div>
                </div>
                <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 5 }}>
                  <span className={`mt-badge ${badgeClass}`}>
                    {item.severity === 'EXPIRED'
                      ? 'EXPIRED'
                      : item.severity === 'URGENT_30D'
                        ? `${item.daysRemaining}d LEFT`
                        : `${item.daysRemaining}d OK`}
                  </span>
                  {(item.docType === 'Insurance' || item.docType === 'FC (Fitness)' || item.docType === 'Permit') && (
                    <button
                      type="button"
                      className="mt-pill-btn mt-pill-cyan"
                      disabled={renewingKey === key}
                      data-testid={`doc-renew-${item.vehicleId}-${item.docType.toLowerCase().replace(/[^a-z]/g, '')}`}
                      onClick={() => void handleQuickRenew(item.vehicleId, item.docType)}
                    >
                      <RefreshCw size={11} />
                      <span>{renewingKey === key ? '...' : 'Renew 2028'}</span>
                    </button>
                  )}
                </div>
              </div>
            </div>
          );
        })
      )}
    </div>
  );
};

/* ============================================================================
 * TILE 9: CUSTOMERS DIRECTORY (REPEAT PASSENGERS + CORPORATE/HOTEL CREDIT)
 * ========================================================================== */
interface CustomersDirectoryTilePanelProps {
  bookings: Booking[];
  corporateAccounts: CorporateAccountRecord[];
  strings: AppStrings;
  onAddCorporateAccount: (acc: Omit<CorporateAccountRecord, 'id'>) => void;
  onRecordCorporatePayment: (accountId: string, amountInr: number) => void;
}

export const CustomersDirectoryTilePanel: React.FC<CustomersDirectoryTilePanelProps> = ({
  bookings,
  corporateAccounts,
  strings,
  onAddCorporateAccount,
  onRecordCorporatePayment
}) => {
  const isTamil = strings.language === 'ta';
  const [view, setView] = useState<'CORPORATE' | 'REPEAT'>('CORPORATE');
  const [showAddCorp, setShowAddCorp] = useState(false);
  const [compName, setCompName] = useState('');
  const [compType, setCompType] = useState<CorporateAccountRecord['accountType']>('HOTEL');
  const [contactPerson, setContactPerson] = useState('');
  const [phone, setPhone] = useState('');
  const [creditLimit, setCreditLimit] = useState('50000');

  const repeatCustomers = useMemo(() => aggregateRepeatCustomers(bookings), [bookings]);
  const totalOutstanding = useMemo(
    () => corporateAccounts.reduce((acc, c) => acc + c.outstandingCreditInr, 0),
    [corporateAccounts]
  );

  const handleAddCorporate = (e: React.FormEvent) => {
    e.preventDefault();
    if (!compName.trim()) return;
    onAddCorporateAccount({
      companyName: compName.trim(),
      accountType: compType,
      contactPerson: contactPerson.trim() || 'Admin Desk',
      phone: phone.trim() || '9842100000',
      creditLimitInr: Math.max(5000, Number(creditLimit) || 50000),
      outstandingCreditInr: 0,
      totalRides: 0
    });
    setCompName('');
    setContactPerson('');
    setPhone('');
    setShowAddCorp(false);
  };

  return (
    <div data-testid="tile-panel-customers">
      <div className="mt-card mt-card-gold">
        <div className="mt-row" style={{ marginBottom: 8 }}>
          <div className="mt-row-start">
            <Users size={18} color="#FFC107" />
            <div>
              <div className="mt-section-label" style={{ marginBottom: 0 }}>
                {isTamil ? 'வாடிக்கையாளர் & கார்ப்பரேட் கிரெடிட்' : 'CUSTOMERS & CORPORATE CREDIT'}
              </div>
              <div className="mt-muted" style={{ fontSize: 11.5 }}>
                Repeat Directory • Hotel &amp; Corporate Tie-Ups • Credit Balance
              </div>
            </div>
          </div>
          <span className="mt-badge mt-badge-amber">
            Due {formatInr(totalOutstanding)}
          </span>
        </div>

        <div className="mt-seg-row mt-seg-2">
          <button
            type="button"
            className={`mt-seg-btn ${view === 'CORPORATE' ? 'active' : ''}`}
            data-testid="customers-tab-corporate"
            onClick={() => setView('CORPORATE')}
          >
            Corporate / Hotels ({corporateAccounts.length})
          </button>
          <button
            type="button"
            className={`mt-seg-btn ${view === 'REPEAT' ? 'active' : ''}`}
            data-testid="customers-tab-repeat"
            onClick={() => setView('REPEAT')}
          >
            Repeat Customers ({repeatCustomers.length})
          </button>
        </div>
      </div>

      {view === 'CORPORATE' ? (
        <>
          <button
            type="button"
            className="mt-btn-gold"
            style={{ marginBottom: 12, minHeight: 44 }}
            data-testid="customers-add-corporate-btn"
            onClick={() => setShowAddCorp((p) => !p)}
          >
            <Building2 size={15} />
            <span>{showAddCorp ? 'CLOSE FORM' : '+ ADD CORPORATE / HOTEL TIE-UP'}</span>
          </button>

          {showAddCorp && (
            <form className="mt-card" onSubmit={handleAddCorporate}>
              <div className="mt-grid-2">
                <div className="mt-field">
                  <label className="mt-label">Hotel / Company Name</label>
                  <input className="mt-input" value={compName} onChange={(e) => setCompName(e.target.value)} required />
                </div>
                <div className="mt-field">
                  <label className="mt-label">Type</label>
                  <select
                    className="mt-select"
                    value={compType}
                    onChange={(e) => setCompType(e.target.value as CorporateAccountRecord['accountType'])}
                  >
                    <option value="HOTEL">Hotel</option>
                    <option value="CORPORATE">Corporate</option>
                    <option value="HOSPITAL">Hospital</option>
                    <option value="COLLEGE">College</option>
                  </select>
                </div>
                <div className="mt-field">
                  <label className="mt-label">Contact Person</label>
                  <input className="mt-input" value={contactPerson} onChange={(e) => setContactPerson(e.target.value)} />
                </div>
                <div className="mt-field">
                  <label className="mt-label">Credit Limit (₹)</label>
                  <input type="number" className="mt-input" value={creditLimit} onChange={(e) => setCreditLimit(e.target.value)} />
                </div>
              </div>
              <button type="submit" className="mt-btn-gold">SAVE TIE-UP ACCOUNT</button>
            </form>
          )}

          {corporateAccounts.map((acc) => (
            <div key={acc.id} className="mt-card" data-testid={`corporate-card-${acc.id}`}>
              <div className="mt-row" style={{ alignItems: 'flex-start', marginBottom: 6 }}>
                <div>
                  <div style={{ fontWeight: 800, fontSize: 14.5, color: 'var(--mt-gold)' }}>{acc.companyName}</div>
                  <div className="mt-muted" style={{ fontSize: 11.5 }}>
                    {acc.contactPerson} • {acc.phone} • {acc.totalRides} Rides
                  </div>
                </div>
                <span className="mt-badge mt-badge-cyan">{acc.accountType}</span>
              </div>

              <div className="mt-grid-2" style={{ marginBottom: 8 }}>
                <div className="mt-kpi">
                  <div className="mt-kpi-label" style={{ marginTop: 0 }}>CREDIT BALANCE DUE</div>
                  <div className="mt-kpi-value" style={{ fontSize: 15, color: acc.outstandingCreditInr > 0 ? 'var(--mt-amber)' : 'var(--mt-green)' }}>
                    {formatInr(acc.outstandingCreditInr)}
                  </div>
                </div>
                <div className="mt-kpi">
                  <div className="mt-kpi-label" style={{ marginTop: 0 }}>CREDIT LIMIT</div>
                  <div className="mt-kpi-value mt-cyan-text" style={{ fontSize: 15 }}>
                    {formatInr(acc.creditLimitInr)}
                  </div>
                </div>
              </div>

              <div className="mt-chips-wrap">
                <a href={`tel:${acc.phone}`} className="mt-btn-outline mt-btn-green">
                  <PhoneCall size={13} />
                  <span>Call Desk</span>
                </a>
                {acc.outstandingCreditInr > 0 && (
                  <button
                    type="button"
                    className="mt-btn-gold"
                    style={{ width: 'auto', minHeight: 38, padding: '6px 12px', fontSize: 11.5 }}
                    data-testid={`corporate-pay-${acc.id}`}
                    onClick={() => onRecordCorporatePayment(acc.id, Math.min(2000, acc.outstandingCreditInr))}
                  >
                    <ShieldAlert size={13} />
                    <span>SETTLE ₹{Math.min(2000, acc.outstandingCreditInr)}</span>
                  </button>
                )}
              </div>
            </div>
          ))}
        </>
      ) : (
        repeatCustomers.map((c) => (
          <div key={c.customerMobile || c.customerName} className="mt-card">
            <div className="mt-row">
              <div>
                <div style={{ fontWeight: 800, fontSize: 14, color: 'var(--mt-gold)' }}>{c.customerName}</div>
                <div className="mt-muted" style={{ fontSize: 11.5 }}>{c.customerMobile} • {c.lastRoute}</div>
              </div>
              <div style={{ textAlign: 'right' }}>
                <div style={{ fontWeight: 800, color: 'var(--mt-cyan)' }}>{c.ridesCount} Rides</div>
                <div className="mt-gold-text" style={{ fontSize: 12, fontWeight: 700 }}>{formatInr(c.totalSpentInr)}</div>
              </div>
            </div>
          </div>
        ))
      )}
    </div>
  );
};
