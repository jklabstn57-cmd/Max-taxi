import React, { useState } from 'react';
import {
  ArrowLeft,
  BadgeIndianRupee,
  CarFront,
  ClipboardList,
  Compass,
  FileCheck2,
  LayoutGrid,
  Navigation,
  ShieldCheck,
  UserCheck,
  Users
} from 'lucide-react';
import {
  AddVehiclePayload,
  UpdateTariffPayload,
  UpdateVehicleCompliancePayload,
  UpdateVehicleDetailsPayload
} from '../data/dataSource';
import { AppStrings } from '../i18n/strings';
import {
  Booking,
  FleetExpansionConfig,
  FleetSummaryMetrics,
  FleetVehicle,
  TariffPlan,
  UserProfileRecord
} from '../types/maxtrack';
import {
  GpsFixSample,
  VehicleShiftTelemetry
} from '../utils/gpsTelemetryEngine';
import {
  getActiveTollgateConfig,
  saveTollgateConfig,
  TollgateRemoteConfig
} from '../utils/tollgateAnalyzer';
import {
  BookingPaymentVerificationRecord,
  getActiveOwnerPaymentConfig,
  OwnerPaymentMasterConfig,
  saveOwnerPaymentConfig
} from '../utils/ownerPaymentMaster';
import {
  buildDocumentExpiryAlerts,
  CorporateAccountRecord,
  FleetExpenseEntry,
  TaxiMasterTelemetry,
  TourPackageDefinition
} from '../utils/tourAndTariffEngine';
import {
  AccountsLedgerTilePanel,
  CustomersDirectoryTilePanel,
  DocumentsAlertsTilePanel,
  DriverManagerTilePanel,
  FleetSlotsAndTariffPanel,
  TaxiMasterTilePanel,
  TourManagerTilePanel
} from './FleetCommandModules';
import { FleetDashboardView } from './FleetDashboardView';
import { LiveTrackView } from './LiveTrackView';
import { MyTripsView } from './MyTripsView';

export type FleetCommandTileId =
  | 'MY_TRIP'
  | 'LIVE_TRACK'
  | 'TOUR'
  | 'FLEET'
  | 'TAXI'
  | 'DRIVER'
  | 'ACCOUNTS'
  | 'DOCUMENTS'
  | 'CUSTOMERS';

interface FleetCommandCenterViewProps {
  summary: FleetSummaryMetrics;
  vehicles: FleetVehicle[];
  bookings: Booking[];
  tariffs: TariffPlan[];
  profiles: UserProfileRecord[];
  expansionConfig: FleetExpansionConfig;
  tourPackages: TourPackageDefinition[];
  expenses: FleetExpenseEntry[];
  corporateAccounts: CorporateAccountRecord[];
  taxiTelemetry: Record<string, TaxiMasterTelemetry>;
  vehicleTelemetryMap?: Record<string, VehicleShiftTelemetry>;
  tollgateConfig?: TollgateRemoteConfig;
  paymentConfig?: OwnerPaymentMasterConfig;
  paymentVerifications?: Record<string, BookingPaymentVerificationRecord>;
  selectedDriverVehicleId: string;
  strings: AppStrings;
  onSaveTollgateConfig?: (config: TollgateRemoteConfig) => void;
  onSavePaymentConfig?: (config: Partial<OwnerPaymentMasterConfig>) => void;
  onVerifyBookingAdvance?: (bookingRef: string, advanceAmountInr: number, utrRef?: string) => void;
  onStartDriverShift?: (vehicle: FleetVehicle, morningOdometerKm: number) => void;
  onEndDriverShift?: (vehicleId: string) => void;
  onRecordGpsFix?: (vehicleId: string, fix: GpsFixSample) => void;
  onUpdateManualClosingOdometer?: (vehicleId: string, manualClosingOdometerKm: number) => void;
  onVerifyShiftAudit?: (vehicleId: string) => void;
  onFlagShiftDiscrepancy?: (vehicleId: string, note?: string) => void;
  onResetDailyShift?: (vehicle: FleetVehicle) => void;
  onSelectDriverVehicle: (vehicleId: string) => void;
  onAssignBooking: (booking: Booking, vehicle: FleetVehicle) => Promise<void>;
  onStartTrip: (booking: Booking) => Promise<void>;
  onUpdateTripProgress: (booking: Booking, progress: number, eta: number) => Promise<void>;
  onCompleteTrip: (booking: Booking, finalFareInr: number) => Promise<void>;
  onCancelBooking: (booking: Booking) => Promise<void>;
  onToggleVehicleDuty: (vehicle: FleetVehicle, onDuty: boolean) => Promise<void>;
  onUpdateVehicleGps: (params: {
    vehicleId: string;
    latitude: number;
    longitude: number;
    speedKmh: number;
    locationName: string;
    routeName: string;
    gpsTimestampMillis: number;
  }) => Promise<void>;
  onMarkGpsInactive: (vehicleId: string) => Promise<void>;
  onAddVehicle: (payload: AddVehiclePayload) => Promise<void>;
  onUpdateVehicleDetails: (vehicle: FleetVehicle, payload: UpdateVehicleDetailsPayload) => Promise<void>;
  onUpdateVehicleCompliance: (vehicle: FleetVehicle, payload: UpdateVehicleCompliancePayload) => Promise<void>;
  onUpdateExpansion: (next: {
    ownFleetEnabled: boolean;
    partnerFleetEnabled: boolean;
    independentFleetEnabled: boolean;
  }) => Promise<void>;
  onUpdateTariff: (tariff: TariffPlan, rates: UpdateTariffPayload) => Promise<void>;
  onUpdateTourPackage: (pkgId: string, patch: Partial<TourPackageDefinition>) => void;
  onAddExpense: (entry: Omit<FleetExpenseEntry, 'id'>) => void;
  onLogSparePart: (
    vehicleId: string,
    entry: { odometerKm: number; fuelKmpl: number; partOrService: string; costInr: number }
  ) => void;
  onAddCorporateAccount: (acc: Omit<CorporateAccountRecord, 'id'>) => void;
  onRecordCorporatePayment: (accountId: string, amountInr: number) => void;
  onOpenTariffsModal: () => void;
  onBookNow: () => void;
  onRebookRoute: (pickup: string, drop: string, passengers: number) => void;
}

export const FleetCommandCenterView: React.FC<FleetCommandCenterViewProps> = ({
  summary,
  vehicles,
  bookings,
  tariffs,
  profiles,
  expansionConfig,
  tourPackages,
  expenses,
  corporateAccounts,
  taxiTelemetry,
  vehicleTelemetryMap = {},
  tollgateConfig,
  paymentConfig,
  paymentVerifications = {},
  selectedDriverVehicleId,
  strings,
  onSaveTollgateConfig,
  onSavePaymentConfig,
  onVerifyBookingAdvance,
  onStartDriverShift,
  onEndDriverShift,
  onRecordGpsFix,
  onUpdateManualClosingOdometer,
  onVerifyShiftAudit,
  onFlagShiftDiscrepancy,
  onResetDailyShift,
  onSelectDriverVehicle,
  onAssignBooking,
  onStartTrip,
  onUpdateTripProgress,
  onCompleteTrip,
  onCancelBooking,
  onToggleVehicleDuty,
  onUpdateVehicleGps,
  onMarkGpsInactive,
  onAddVehicle,
  onUpdateVehicleDetails,
  onUpdateVehicleCompliance,
  onUpdateExpansion,
  onUpdateTariff,
  onUpdateTourPackage,
  onAddExpense,
  onLogSparePart,
  onAddCorporateAccount,
  onRecordCorporatePayment,
  onOpenTariffsModal,
  onBookNow,
  onRebookRoute
}) => {
  const [activeTile, setActiveTile] = useState<FleetCommandTileId | null>(null);
  const [tile1Mode, setTile1Mode] = useState<'DISPATCH' | 'ROLE_TRIPS'>('DISPATCH');
  const isTamil = strings.language === 'ta';

  const urgentDocsCount = buildDocumentExpiryAlerts(vehicles).filter((a) => a.severity !== 'OK').length;

  const tiles: Array<{
    id: FleetCommandTileId;
    testId: string;
    labelEn: string;
    labelTa: string;
    sub: string;
    badge?: string;
    icon: React.ReactNode;
  }> = [
    {
      id: 'MY_TRIP',
      testId: 'fleet-tile-mytrip',
      labelEn: 'My Trip',
      labelTa: 'என் பயணம்',
      sub: 'Dispatch & Queue',
      badge: summary.pendingBookings > 0 ? `${summary.pendingBookings} New` : undefined,
      icon: <ClipboardList size={22} color="#FFC107" />
    },
    {
      id: 'LIVE_TRACK',
      testId: 'fleet-tile-livetrack',
      labelEn: 'Live Track',
      labelTa: 'நேரடி GPS',
      sub: '20 Cabs Radar',
      badge: `${summary.vehiclesOnTrip} Live`,
      icon: <Navigation size={22} color="#00E5FF" />
    },
    {
      id: 'TOUR',
      testId: 'fleet-tile-tour',
      labelEn: 'Tour',
      labelTa: 'சுற்றுலா',
      sub: '5 Live Packages',
      icon: <Compass size={22} color="#FFC107" />
    },
    {
      id: 'FLEET',
      testId: 'fleet-tile-fleet',
      labelEn: 'Fleet',
      labelTa: 'ஸ்லாட் & கட்டணம்',
      sub: '20 Slots & Tariff',
      badge: 'SYNC',
      icon: <LayoutGrid size={22} color="#FFC107" />
    },
    {
      id: 'TAXI',
      testId: 'fleet-tile-taxi',
      labelEn: 'Taxi',
      labelTa: 'டாக்ஸி',
      sub: 'TN57 A–Z Master',
      badge: `${vehicles.length}`,
      icon: <CarFront size={22} color="#00E5FF" />
    },
    {
      id: 'DRIVER',
      testId: 'fleet-tile-driver',
      labelEn: 'Driver',
      labelTa: 'ஓட்டுநர்',
      sub: 'Duty & Batta',
      badge: `${summary.driversOnDuty} On`,
      icon: <UserCheck size={22} color="#00E676" />
    },
    {
      id: 'ACCOUNTS',
      testId: 'fleet-tile-accounts',
      labelEn: 'Accounts',
      labelTa: 'கணக்குகள்',
      sub: 'Profit & Spares',
      icon: <BadgeIndianRupee size={22} color="#FFC107" />
    },
    {
      id: 'DOCUMENTS',
      testId: 'fleet-tile-documents',
      labelEn: 'Documents',
      labelTa: 'ஆவணங்கள்',
      sub: '30-Day Alerts',
      badge: urgentDocsCount > 0 ? `${urgentDocsCount}!` : 'OK',
      icon: <FileCheck2 size={22} color={urgentDocsCount > 0 ? '#FFCA28' : '#00E676'} />
    },
    {
      id: 'CUSTOMERS',
      testId: 'fleet-tile-customers',
      labelEn: 'Customers',
      labelTa: 'வாடிக்கையாளர்',
      sub: 'Corporate Credit',
      badge: `${corporateAccounts.length}`,
      icon: <Users size={22} color="#00E5FF" />
    }
  ];

  const activeTileMeta = tiles.find((t) => t.id === activeTile) ?? null;

  if (activeTile && activeTileMeta) {
    return (
      <section data-testid="fleet-command-subscreen">
        <div
          className="mt-card mt-card-gold"
          style={{ padding: '10px 12px', marginBottom: 12 }}
        >
          <div className="mt-row">
            <button
              type="button"
              className="mt-btn-outline"
              style={{ minHeight: 38, padding: '6px 12px', fontSize: 12 }}
              data-testid="fleet-command-back-btn"
              onClick={() => setActiveTile(null)}
            >
              <ArrowLeft size={14} />
              <span>{isTamil ? '9-டைல் முகப்பு' : '9-Tile Command'}</span>
            </button>
            <div style={{ textAlign: 'right' }}>
              <div style={{ fontWeight: 800, fontSize: 14, color: 'var(--mt-gold)' }}>
                {isTamil ? activeTileMeta.labelTa : activeTileMeta.labelEn}
              </div>
              <div className="mt-muted" style={{ fontSize: 11 }}>{activeTileMeta.sub}</div>
            </div>
          </div>
        </div>

        {activeTile === 'MY_TRIP' && (
          <div data-testid="tile-panel-mytrip">
            <div className="mt-seg-row mt-seg-2" style={{ marginBottom: 10 }}>
              <button
                type="button"
                className={`mt-seg-btn ${tile1Mode === 'DISPATCH' ? 'active' : ''}`}
                data-testid="tile1-mode-dispatch"
                onClick={() => setTile1Mode('DISPATCH')}
              >
                Dispatch Queue ({summary.pendingBookings + summary.activeTrips})
              </button>
              <button
                type="button"
                className={`mt-seg-btn ${tile1Mode === 'ROLE_TRIPS' ? 'active' : ''}`}
                data-testid="tile1-mode-roles"
                onClick={() => setTile1Mode('ROLE_TRIPS')}
              >
                Role Trip Logs
              </button>
            </div>

            {tile1Mode === 'DISPATCH' ? (
              <FleetDashboardView
                summary={summary}
                vehicles={vehicles}
                bookings={bookings}
                expansionConfig={expansionConfig}
                paymentConfig={paymentConfig}
                paymentVerifications={paymentVerifications}
                onVerifyBookingAdvance={onVerifyBookingAdvance}
                strings={strings}
                onAssignBooking={onAssignBooking}
                onStartTrip={onStartTrip}
                onCompleteTrip={onCompleteTrip}
                onCancelBooking={onCancelBooking}
                onToggleVehicleDuty={onToggleVehicleDuty}
                onAddVehicle={onAddVehicle}
                onUpdateVehicleDetails={onUpdateVehicleDetails}
                onUpdateVehicleCompliance={onUpdateVehicleCompliance}
                onUpdateExpansion={onUpdateExpansion}
                onOpenTariffs={onOpenTariffsModal}
              />
            ) : (
              <MyTripsView
                bookings={bookings}
                vehicles={vehicles}
                tariffs={tariffs}
                profiles={profiles}
                paymentConfig={paymentConfig}
                paymentVerifications={paymentVerifications}
                onVerifyBookingAdvance={onVerifyBookingAdvance}
                selectedDriverVehicleId={selectedDriverVehicleId}
                onSelectDriverVehicle={onSelectDriverVehicle}
                strings={strings}
                onTrackBooking={() => setActiveTile('LIVE_TRACK')}
                onCancelBooking={onCancelBooking}
                onStartTrip={onStartTrip}
                onCompleteTrip={onCompleteTrip}
                onBookNow={onBookNow}
                onRebookRoute={onRebookRoute}
              />
            )}
          </div>
        )}

        {activeTile === 'LIVE_TRACK' && (
          <div data-testid="tile-panel-livetrack">
            <LiveTrackView
              vehicles={vehicles}
              bookings={bookings}
              tariffs={tariffs}
              tollgateConfig={tollgateConfig ?? getActiveTollgateConfig()}
              paymentConfig={paymentConfig}
              paymentVerifications={paymentVerifications}
              onVerifyBookingAdvance={onVerifyBookingAdvance}
              telemetryMap={vehicleTelemetryMap}
              strings={strings}
              focusedBookingId={null}
              initialMode="MANAGER"
              showFleetRadarList={true}
              selectedDriverVehicleId={selectedDriverVehicleId}
              onSelectDriverVehicle={onSelectDriverVehicle}
              onStartDriverShift={onStartDriverShift}
              onEndDriverShift={onEndDriverShift}
              onRecordGpsFix={onRecordGpsFix}
              onUpdateVehicleGps={onUpdateVehicleGps}
              onMarkGpsInactive={onMarkGpsInactive}
              onToggleVehicleDuty={onToggleVehicleDuty}
              onStartTrip={onStartTrip}
              onUpdateTripProgress={onUpdateTripProgress}
              onCompleteTrip={onCompleteTrip}
            />
          </div>
        )}

        {activeTile === 'TOUR' && (
          <TourManagerTilePanel
            tourPackages={tourPackages}
            tariffs={tariffs}
            strings={strings}
            onUpdateTourPackage={onUpdateTourPackage}
          />
        )}

        {activeTile === 'FLEET' && (
          <FleetSlotsAndTariffPanel
            vehicles={vehicles}
            tariffs={tariffs}
            expansionConfig={expansionConfig}
            tollgateConfig={tollgateConfig ?? getActiveTollgateConfig()}
            paymentConfig={paymentConfig ?? getActiveOwnerPaymentConfig()}
            strings={strings}
            onUpdateTariff={onUpdateTariff}
            onSaveTollgateConfig={(cfg) => {
              if (onSaveTollgateConfig) {
                onSaveTollgateConfig(cfg);
              } else {
                saveTollgateConfig(cfg);
              }
            }}
            onSavePaymentConfig={(cfg) => {
              if (onSavePaymentConfig) {
                onSavePaymentConfig(cfg);
              } else {
                saveOwnerPaymentConfig(cfg);
              }
            }}
            onToggleVehicleDuty={onToggleVehicleDuty}
            onUpdateExpansion={onUpdateExpansion}
          />
        )}

        {activeTile === 'TAXI' && (
          <TaxiMasterTilePanel
            vehicles={vehicles}
            taxiTelemetry={taxiTelemetry}
            vehicleTelemetryMap={vehicleTelemetryMap}
            strings={strings}
            onLogSparePart={onLogSparePart}
            onAddVehicle={onAddVehicle}
            onUpdateManualClosingOdometer={onUpdateManualClosingOdometer}
            onVerifyShiftAudit={onVerifyShiftAudit}
            onFlagShiftDiscrepancy={onFlagShiftDiscrepancy}
            onResetDailyShift={onResetDailyShift}
          />
        )}

        {activeTile === 'DRIVER' && (
          <DriverManagerTilePanel
            vehicles={vehicles}
            bookings={bookings}
            tariffs={tariffs}
            strings={strings}
            onToggleVehicleDuty={onToggleVehicleDuty}
          />
        )}

        {activeTile === 'ACCOUNTS' && (
          <AccountsLedgerTilePanel
            summary={summary}
            vehicles={vehicles}
            bookings={bookings}
            tariffs={tariffs}
            expenses={expenses}
            strings={strings}
            onAddExpense={onAddExpense}
          />
        )}

        {activeTile === 'DOCUMENTS' && (
          <DocumentsAlertsTilePanel
            vehicles={vehicles}
            strings={strings}
            onUpdateVehicleCompliance={onUpdateVehicleCompliance}
          />
        )}

        {activeTile === 'CUSTOMERS' && (
          <CustomersDirectoryTilePanel
            bookings={bookings}
            corporateAccounts={corporateAccounts}
            strings={strings}
            onAddCorporateAccount={onAddCorporateAccount}
            onRecordCorporatePayment={onRecordCorporatePayment}
          />
        )}
      </section>
    );
  }

  return (
    <section data-testid="fleet-dashboard-screen">
      {/* Owner & Manager Remote Control Hero */}
      <div className="mt-card mt-card-gold">
        <div className="mt-row" style={{ alignItems: 'flex-start', marginBottom: 10 }}>
          <div>
            <div className="mt-section-label">
              {isTamil ? 'உரிமையாளர் & மேலாளர் கட்டுப்பாட்டு மையம்' : 'OWNER & MANAGER COMMAND CENTER'}
            </div>
            <h1 className="mt-heading" style={{ marginBottom: 0 }}>
              {isTamil ? 'MAX TRACK 9-டைல் கட்டளை மையம்' : 'MAX TRACK Fleet Remote'}
            </h1>
          </div>
          <span className="mt-badge mt-badge-gold">
            <ShieldCheck size={11} />
            <span>9 Modules</span>
          </span>
        </div>

        <div className="mt-kpi-grid" style={{ marginBottom: 0 }}>
          <div className="mt-kpi">
            <div className="mt-kpi-value mt-cyan-text">{summary.totalVehicles}</div>
            <div className="mt-kpi-label">{strings.kpiTotalCabs}</div>
          </div>
          <div className="mt-kpi">
            <div className="mt-kpi-value" style={{ color: 'var(--mt-green)' }}>{summary.availableVehicles}</div>
            <div className="mt-kpi-label">{strings.kpiAvailable}</div>
          </div>
          <div className="mt-kpi">
            <div className="mt-kpi-value" style={{ color: 'var(--mt-red)' }}>{summary.vehiclesOnTrip}</div>
            <div className="mt-kpi-label">{strings.kpiOnTrip}</div>
          </div>
        </div>
      </div>

      {/* 3x3 Gold-Bordered Dark Glassmorphic 9-Tile Grid */}
      <div className="mt-command-grid-9" data-testid="fleet-command-grid-9">
        {tiles.map((tile) => (
          <button
            key={tile.id}
            type="button"
            className="mt-command-tile"
            data-testid={tile.testId}
            onClick={() => setActiveTile(tile.id)}
          >
            {tile.badge && <span className="mt-command-tile-badge">{tile.badge}</span>}
            <div className="mt-command-tile-icon">{tile.icon}</div>
            <div className="mt-command-tile-title">
              {isTamil ? tile.labelTa : tile.labelEn}
            </div>
            <div className="mt-command-tile-sub">{tile.sub}</div>
          </button>
        ))}
      </div>
    </section>
  );
};
