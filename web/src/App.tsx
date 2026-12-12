import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { RefreshCw, WifiOff, X } from 'lucide-react';
import { MainNavTab, MobileBottomNav, TabletSideRail } from './components/BottomNav';
import { DriverDutyModal } from './components/DriverDutyModal';
import { GlobalHeader } from './components/GlobalHeader';
import { InstallGuideModal } from './components/InstallGuideModal';
import { ProfilesModal } from './components/ProfilesModal';
import { SideMenuDrawer } from './components/SideMenuDrawer';
import { SplashScreen } from './components/SplashScreen';
import { TariffManagerModal } from './components/TariffManagerModal';
import { MaxTrackDataSource } from './data/dataSource';
import { getSharedFirestore, isFirebaseConfigured } from './data/firebaseConfig';
import { FirestoreMaxTrackRepository } from './data/firestoreRepository';
import { LocalFallbackMaxTrackRepository } from './data/localFallbackRepository';
import { defaultExpansionConfigObject } from './data/seedData';
import { useNetworkStatus } from './hooks/useNetworkStatus';
import { usePwaInstall } from './hooks/usePwaInstall';
import { AppLanguage, getStrings } from './i18n/strings';
import { BookCabView } from './modules/BookCabView';
import { FleetCommandCenterView } from './modules/FleetCommandCenterView';
import { LiveTrackView } from './modules/LiveTrackView';
import { TourPackagesView } from './modules/TourPackagesView';
import {
  Booking,
  computeFleetSummary,
  FleetExpansionConfig,
  FleetVehicle,
  TariffPlan,
  UserProfileRecord,
  UserRole
} from './types/maxtrack';
import {
  applyGpsFixToTelemetry,
  buildInitialVehicleTelemetryMap,
  endDriverShiftRecord,
  flagShiftDiscrepancyRecord,
  GpsFixSample,
  loadPersistedTelemetryMap,
  resetDailyShiftRecord,
  savePersistedTelemetryMap,
  startDriverShiftRecord,
  updateManualClosingOdometerRecord,
  VehicleShiftTelemetry,
  verifyShiftAuditRecord
} from './utils/gpsTelemetryEngine';
import {
  loadTollgateConfig,
  saveTollgateConfig,
  TollgateRemoteConfig
} from './utils/tollgateAnalyzer';
import {
  BookingPaymentVerificationRecord,
  loadBookingPaymentVerifications,
  loadOwnerPaymentConfig,
  OwnerPaymentMasterConfig,
  saveBookingPaymentVerification,
  saveOwnerPaymentConfig
} from './utils/ownerPaymentMaster';
import {
  buildDefaultTaxiTelemetry,
  CorporateAccountRecord,
  DEFAULT_TOUR_PACKAGES,
  FleetExpenseEntry,
  INITIAL_CORPORATE_ACCOUNTS,
  INITIAL_FLEET_EXPENSES,
  TaxiMasterTelemetry,
  TourPackageDefinition
} from './utils/tourAndTariffEngine';

export interface MaxTrackAppProps {
  dataSource?: MaxTrackDataSource;
  startOnSplash?: boolean;
  splashDurationMs?: number;
  swUpdateReady?: boolean;
  onApplySwUpdate?: () => void;
}

function initialTabFromUrl(): MainNavTab {
  if (typeof window === 'undefined') return 'book';
  const param = new URLSearchParams(window.location.search).get('tab');
  if (param === 'track' || param === 'tour' || param === 'fleet') {
    return param;
  }
  if (param === 'trips') return 'track';
  return 'book';
}

export const App: React.FC<MaxTrackAppProps> = ({
  dataSource: injectedDataSource,
  startOnSplash = true,
  splashDurationMs = 2200,
  swUpdateReady = false,
  onApplySwUpdate
}) => {
  const [showSplash, setShowSplash] = useState(startOnSplash);
  const [activeTab, setActiveTab] = useState<MainNavTab>(() => initialTabFromUrl());
  const [language, setLanguage] = useState<AppLanguage>('ta');
  const [activeRole, setActiveRole] = useState<UserRole>('OWNER');
  const [selectedDriverVehicleId, setSelectedDriverVehicleId] = useState<string>('veh_tn57_02');

  const [bookings, setBookings] = useState<Booking[]>([]);
  const [vehicles, setVehicles] = useState<FleetVehicle[]>([]);
  const [tariffs, setTariffs] = useState<TariffPlan[]>([]);
  const [profiles, setProfiles] = useState<UserProfileRecord[]>([]);
  const [expansionConfig, setExpansionConfig] = useState<FleetExpansionConfig>(() =>
    defaultExpansionConfigObject()
  );

  // Command Center dynamic operational state (Tours, Diesel/Spares, Corporate Credit, Taxi Master)
  const [tourPackages, setTourPackages] = useState<TourPackageDefinition[]>(() =>
    DEFAULT_TOUR_PACKAGES.map((p) => ({ ...p }))
  );
  const [expenses, setExpenses] = useState<FleetExpenseEntry[]>(() => [...INITIAL_FLEET_EXPENSES]);
  const [corporateAccounts, setCorporateAccounts] = useState<CorporateAccountRecord[]>(() =>
    INITIAL_CORPORATE_ACCOUNTS.map((c) => ({ ...c }))
  );
  const [taxiTelemetry, setTaxiTelemetry] = useState<Record<string, TaxiMasterTelemetry>>({});
  const [vehicleTelemetryMap, setVehicleTelemetryMap] = useState<
    Record<string, VehicleShiftTelemetry>
  >(() => loadPersistedTelemetryMap());
  const [tollgateConfig, setTollgateConfig] = useState<TollgateRemoteConfig>(() =>
    loadTollgateConfig()
  );
  const [paymentMasterConfig, setPaymentMasterConfig] = useState<OwnerPaymentMasterConfig>(() =>
    loadOwnerPaymentConfig()
  );
  const [paymentVerifications, setPaymentVerifications] = useState<
    Record<string, BookingPaymentVerificationRecord>
  >(() => loadBookingPaymentVerifications());

  const [focusedBookingId, setFocusedBookingId] = useState<string | null>(null);
  const [rebookPreset, setRebookPreset] = useState<{
    pickup: string;
    drop: string;
    passengers: number;
    routeMode?: 'ONE_WAY' | 'ROUND_TRIP';
  } | null>(null);
  const [dbError, setDbError] = useState<string | null>(null);
  const [statusBanner, setStatusBanner] = useState<string | null>(null);

  const [showDrawer, setShowDrawer] = useState(false);
  const [showProfiles, setShowProfiles] = useState(false);
  const [showTariffs, setShowTariffs] = useState(false);
  const [showDriverDuty, setShowDriverDuty] = useState(false);
  const [showInstallGuide, setShowInstallGuide] = useState(false);
  const [infoModal, setInfoModal] = useState<'about' | 'terms' | null>(null);

  const isOnline = useNetworkStatus();
  const pwa = usePwaInstall();
  const strings = useMemo(() => getStrings(language), [language]);

  const showToast = useCallback((msg: string) => {
    setStatusBanner(msg);
  }, []);

  useEffect(() => {
    if (!statusBanner) return;
    const timer = window.setTimeout(() => setStatusBanner(null), 3500);
    return () => window.clearTimeout(timer);
  }, [statusBanner]);

  const repository = useMemo<MaxTrackDataSource>(() => {
    if (injectedDataSource) return injectedDataSource;
    if (!isFirebaseConfigured()) {
      return new LocalFallbackMaxTrackRepository();
    }
    const { db, workspaceId } = getSharedFirestore();
    return new FirestoreMaxTrackRepository(db, workspaceId);
  }, [injectedDataSource]);

  useEffect(() => {
    let active = true;
    const handleErr = (err: Error) => {
      if (active) setDbError(err.message);
    };

    void repository.ensureSeedDataInitialized().catch(handleErr);

    const unsubs = [
      repository.subscribeBookings((list) => active && setBookings(list), handleErr),
      repository.subscribeVehicles((list) => {
        if (!active) return;
        setVehicles(list);
        const defaultTaxi = buildDefaultTaxiTelemetry(list);
        setTaxiTelemetry((prev) => {
          const merged: Record<string, TaxiMasterTelemetry> = {};
          list.forEach((v) => {
            merged[v.id] = prev[v.id] ?? defaultTaxi[v.id];
          });
          return merged;
        });
        setVehicleTelemetryMap((prev) => {
          const defaults = buildInitialVehicleTelemetryMap(list, defaultTaxi);
          const merged: Record<string, VehicleShiftTelemetry> = {};
          list.forEach((v) => {
            const existing = prev[v.id];
            merged[v.id] = existing
              ? { ...existing, regNumber: v.regNumber, driverName: v.driverName }
              : defaults[v.id];
          });
          return merged;
        });
      }, handleErr),
      repository.subscribeTariffs((list) => active && setTariffs(list), handleErr),
      repository.subscribeProfiles((list) => active && setProfiles(list), handleErr),
      repository.subscribeExpansionConfig((cfg) => active && setExpansionConfig(cfg), handleErr)
    ];

    return () => {
      active = false;
      unsubs.forEach((fn) => fn());
    };
  }, [repository]);

  const summary = useMemo(() => computeFleetSummary(vehicles, bookings), [vehicles, bookings]);

  const activeDriverVehicle = useMemo(
    () => vehicles.find((v) => v.id === selectedDriverVehicleId) ?? vehicles[0],
    [vehicles, selectedDriverVehicleId]
  );

  const toggleLanguage = () => setLanguage((prev) => (prev === 'en' ? 'ta' : 'en'));

  const handleShareWebApp = async () => {
    const shareText =
      'Book 24x7 Dindigul Cabs with MAX TRACK CALL TAXI — Next Generation Mobility. 0451-2 888 777 / 7094888777';
    try {
      if (navigator.share) {
        await navigator.share({
          title: 'MAX TRACK CALL TAXI & CAB SERVICE',
          text: shareText,
          url: window.location.origin
        });
      } else if (navigator.clipboard) {
        await navigator.clipboard.writeText(`${shareText} ${window.location.origin}`);
        showToast('Share link copied to clipboard.');
      }
    } catch {
      // User dismissed share sheet
    }
  };

  const handleToggleDriverDuty = async (vehicle: FleetVehicle, nextDuty?: boolean) => {
    if (!repository) throw new Error('Firestore backend is not configured.');
    const targetDuty = typeof nextDuty === 'boolean' ? nextDuty : !vehicle.onDuty;
    await repository.toggleVehicleDuty(vehicle, targetDuty);
    showToast(`${vehicle.regNumber} (${vehicle.driverName}) is now ${targetDuty ? 'ON DUTY' : 'OFF DUTY'}.`);
  };

  const handleUpdateTariff = async (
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
  ) => {
    if (!repository) throw new Error('Firestore backend is not configured.');
    await repository.updateTariffPlan(tariff, rates);
    showToast(`Saved & synced ${tariff.title} live rates across Booking, Tours, AI & Invoices.`);
  };

  const handleSaveTollgateConfig = (nextConfig: TollgateRemoteConfig) => {
    const saved = saveTollgateConfig(nextConfig);
    setTollgateConfig(saved);
    showToast(
      language === 'ta'
        ? `டோல்கேட் ரிமோட் கண்ட்ரோல் சேமிக்கப்பட்டது (+${saved.tollBufferPercent}% பஃபர்) — அனைத்து பக்கங்களிலும் புதுப்பிக்கப்பட்டது!`
        : `Tollgate Remote Control synced (+${saved.tollBufferPercent}% buffer) across My Trip, Tour, AI & Invoices.`
    );
  };

  const handleSavePaymentMasterConfig = (nextConfig: Partial<OwnerPaymentMasterConfig>) => {
    const saved = saveOwnerPaymentConfig(nextConfig);
    setPaymentMasterConfig(saved);
    showToast(
      language === 'ta'
        ? `முன்பணம் (${saved.advancePercent}%) & நிறுவன UPI QR அனைத்து பக்கங்களிலும் புதுப்பிக்கப்பட்டது!`
        : `Advance rule (${saved.advancePercent}%) & Company QR synced across Booking, Tours, Live Track & Invoices!`
    );
  };

  const handleVerifyBookingAdvance = (
    bookingRef: string,
    advanceAmountInr: number,
    utrRef?: string
  ) => {
    const next = saveBookingPaymentVerification(bookingRef, {
      status: 'PAID',
      advanceAmountInr,
      utrRef: utrRef?.trim() || '',
      verifiedAtIso: new Date().toISOString()
    });
    setPaymentVerifications(next);
    showToast(
      language === 'ta'
        ? `${bookingRef} முன்பணம் (₹${advanceAmountInr}) பெறப்பட்டது உறுதி செய்யப்பட்டது!`
        : `Advance payment ₹${advanceAmountInr} marked PAID for ${bookingRef}.`
    );
  };

  const commitTelemetryUpdate = useCallback(
    (updater: (prev: Record<string, VehicleShiftTelemetry>) => Record<string, VehicleShiftTelemetry>) => {
      setVehicleTelemetryMap((prev) => {
        const next = updater(prev);
        savePersistedTelemetryMap(next);
        return next;
      });
    },
    []
  );

  const handleStartDriverShift = useCallback(
    (vehicle: FleetVehicle, morningOdometerKm: number) => {
      commitTelemetryUpdate((prev) => ({
        ...prev,
        [vehicle.id]: startDriverShiftRecord(prev[vehicle.id], vehicle, morningOdometerKm)
      }));
      showToast(
        language === 'ta'
          ? `${vehicle.regNumber} காலை ஓடோமீட்டர் ${morningOdometerKm.toLocaleString('en-IN')} km — ஷிப்ட் & GPS தொடங்கியது!`
          : `Shift started for ${vehicle.regNumber} at ${morningOdometerKm.toLocaleString('en-IN')} km with live GPS.`
      );
    },
    [commitTelemetryUpdate, language, showToast]
  );

  const handleRecordGpsFix = useCallback(
    (vehicleId: string, fix: GpsFixSample) => {
      commitTelemetryUpdate((prev) => {
        const existing = prev[vehicleId];
        if (!existing) return prev;
        return {
          ...prev,
          [vehicleId]: applyGpsFixToTelemetry(existing, fix)
        };
      });
    },
    [commitTelemetryUpdate]
  );

  const handleEndDriverShift = useCallback(
    (vehicleId: string) => {
      commitTelemetryUpdate((prev) => {
        const existing = prev[vehicleId];
        if (!existing) return prev;
        return {
          ...prev,
          [vehicleId]: endDriverShiftRecord(existing)
        };
      });
      showToast(language === 'ta' ? 'ஓட்டுநர் ஷிப்ட் முடிந்தது.' : 'Driver shift ended & logged.');
    },
    [commitTelemetryUpdate, language, showToast]
  );

  const handleUpdateManualClosingOdometer = useCallback(
    (vehicleId: string, manualClosingOdometerKm: number) => {
      commitTelemetryUpdate((prev) => {
        const existing = prev[vehicleId];
        if (!existing) return prev;
        return {
          ...prev,
          [vehicleId]: updateManualClosingOdometerRecord(existing, manualClosingOdometerKm)
        };
      });
    },
    [commitTelemetryUpdate]
  );

  const handleVerifyShiftAudit = useCallback(
    (vehicleId: string) => {
      commitTelemetryUpdate((prev) => {
        const existing = prev[vehicleId];
        if (!existing) return prev;
        return {
          ...prev,
          [vehicleId]: verifyShiftAuditRecord(existing)
        };
      });
      showToast(
        language === 'ta' ? 'ஓடோமீட்டர் ஷிப்ட் பதிவு சரிபார்க்கப்பட்டது.' : 'Vehicle shift odometer audit verified.'
      );
    },
    [commitTelemetryUpdate, language, showToast]
  );

  const handleFlagShiftDiscrepancy = useCallback(
    (vehicleId: string, note?: string) => {
      commitTelemetryUpdate((prev) => {
        const existing = prev[vehicleId];
        if (!existing) return prev;
        return {
          ...prev,
          [vehicleId]: flagShiftDiscrepancyRecord(existing, note)
        };
      });
      showToast(
        language === 'ta'
          ? 'ஓடோமீட்டர் முரண்பாடு கொடியிடப்பட்டது!'
          : 'Odometer vs GPS discrepancy flagged for owner inspection.'
      );
    },
    [commitTelemetryUpdate, language, showToast]
  );

  const handleResetDailyShift = useCallback(
    (vehicle: FleetVehicle) => {
      const baseOdo = taxiTelemetry[vehicle.id]?.odometerKm ?? 42000;
      commitTelemetryUpdate((prev) => ({
        ...prev,
        [vehicle.id]: resetDailyShiftRecord(vehicle, prev[vehicle.id]?.morningOdometerKm ?? baseOdo)
      }));
      showToast(
        language === 'ta'
          ? `${vehicle.regNumber} தினசரி ஷிப்ட் & நிறுத்தப் பதிவு மீட்டமைக்கப்பட்டது.`
          : `Daily shift & stoppage log reset for ${vehicle.regNumber}.`
      );
    },
    [commitTelemetryUpdate, language, showToast, taxiTelemetry]
  );

  if (showSplash) {
    return (
      <SplashScreen
        strings={strings}
        onFinish={() => setShowSplash(false)}
        durationMs={splashDurationMs}
      />
    );
  }

  return (
    <div className="mt-app-bg">
      <div className="mt-shell">
        <GlobalHeader
          strings={strings}
          language={language}
          onSelectLanguage={setLanguage}
          onToggleLanguage={toggleLanguage}
        />

        <div className="mt-main-layout">
          <TabletSideRail
            activeTab={activeTab}
            strings={strings}
            pendingDispatchCount={summary.pendingBookings}
            onSelect={setActiveTab}
          />

          <main className={`mt-content ${activeTab === 'book' ? 'mt-content-wizard' : ''}`}>
            {!isOnline && (
              <div className="mt-banner mt-banner-amber" role="status" data-testid="offline-banner">
                <span className="mt-row-start">
                  <WifiOff size={15} />
                  <span>{strings.offlineBanner}</span>
                </span>
              </div>
            )}

            {swUpdateReady && onApplySwUpdate && (
              <div className="mt-banner mt-banner-cyan" data-testid="sw-update-banner">
                <span>{strings.updateAvailableBanner}</span>
                <button type="button" className="mt-pill-btn mt-pill-gold" onClick={onApplySwUpdate}>
                  <RefreshCw size={13} />
                  <span>{strings.updateNowCta}</span>
                </button>
              </div>
            )}

            {dbError && (
              <div className="mt-banner mt-banner-red" role="alert" data-testid="firestore-error-banner">
                <span>Firestore Sync Notice: {dbError}</span>
                <button
                  type="button"
                  className="mt-icon-btn"
                  style={{ minWidth: 32, minHeight: 32 }}
                  aria-label="Dismiss error"
                  onClick={() => setDbError(null)}
                >
                  <X size={14} />
                </button>
              </div>
            )}

            {/* TAB 1: MY TRIP (PUBLIC HOME & 3-STEP CAB BOOKING) */}
            {activeTab === 'book' && (
              <BookCabView
                strings={strings}
                tariffs={tariffs}
                vehicles={vehicles}
                existingBookings={bookings}
                tollgateConfig={tollgateConfig}
                paymentConfig={paymentMasterConfig}
                paymentVerifications={paymentVerifications}
                availableCabsCount={summary.availableVehicles}
                rebookPreset={rebookPreset}
                onConsumeRebookPreset={() => setRebookPreset(null)}
                onCreateBooking={async (payload) => {
                  const ref = await repository.createBooking(payload);
                  showToast(`Booking ${ref} confirmed & dispatched.`);
                  return ref;
                }}
                onAssignBookingVehicle={async (booking, vehicle) => {
                  await repository.assignBookingToVehicle(booking, vehicle, expansionConfig);
                }}
                onVerifyBookingAdvance={handleVerifyBookingAdvance}
                onNavigateTrips={() => setActiveTab('track')}
                onNavigateTrack={(bookingId) => {
                  if (bookingId) setFocusedBookingId(bookingId);
                  setActiveTab('track');
                }}
                onNavigateTour={() => setActiveTab('tour')}
                onNavigateFleet={() => setActiveTab('fleet')}
                onNotify={showToast}
              />
            )}

            {/* TAB 2: LIVE TRACK (MERGED TRIP STATUS + DARK OSM GPS + DRIVER DUTY + SUPPORT + INVOICE) */}
            {activeTab === 'track' && (
              <LiveTrackView
                vehicles={vehicles}
                bookings={bookings}
                tariffs={tariffs}
                tollgateConfig={tollgateConfig}
                paymentConfig={paymentMasterConfig}
                paymentVerifications={paymentVerifications}
                onVerifyBookingAdvance={handleVerifyBookingAdvance}
                telemetryMap={vehicleTelemetryMap}
                strings={strings}
                focusedBookingId={focusedBookingId}
                selectedDriverVehicleId={selectedDriverVehicleId}
                onSelectDriverVehicle={setSelectedDriverVehicleId}
                onStartDriverShift={handleStartDriverShift}
                onEndDriverShift={handleEndDriverShift}
                onRecordGpsFix={handleRecordGpsFix}
                onUpdateVehicleGps={async (params) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.updateVehicleGps(params);
                }}
                onMarkGpsInactive={async (vehicleId) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.markVehicleGpsInactive(vehicleId);
                }}
                onToggleVehicleDuty={async (vehicle, onDuty) => {
                  await handleToggleDriverDuty(vehicle, onDuty);
                }}
                onStartTrip={async (booking) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.startTrip(booking);
                  showToast(`Trip ${booking.bookingRef} started.`);
                }}
                onUpdateTripProgress={async (booking, progress, eta) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.updateActiveTripProgress(booking, progress, eta);
                  showToast(`Trip ${booking.bookingRef} progress updated to ${progress}%.`);
                }}
                onCompleteTrip={async (booking, finalFareInr) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  const veh = vehicles.find((v) => v.id === booking.assignedVehicleId);
                  await repository.completeTrip(booking, veh, finalFareInr);
                  showToast(`Trip ${booking.bookingRef} completed & vehicle released.`);
                }}
              />
            )}

            {/* TAB 3: TOUR (100+ DINDIGUL DESTINATION DIRECTORY WITH LIVE OWNER TARIFF) */}
            {activeTab === 'tour' && (
              <TourPackagesView
                packages={tourPackages}
                tariffs={tariffs}
                tollgateConfig={tollgateConfig}
                paymentConfig={paymentMasterConfig}
                strings={strings}
                onBookTour={({ pickup, drop, passengers, routeMode }) => {
                  setRebookPreset({ pickup, drop, passengers, routeMode });
                  setActiveTab('book');
                  showToast(
                    language === 'ta'
                      ? `பயண இடம் நிரப்பப்பட்டது: ${drop}`
                      : `Destination loaded: ${pickup} ➔ ${drop}`
                  );
                }}
              />
            )}

            {/* TAB 4: FLEET (OWNER & MANAGER 9-TILE COMMAND CENTER) */}
            {activeTab === 'fleet' && (
              <FleetCommandCenterView
                summary={summary}
                vehicles={vehicles}
                bookings={bookings}
                tariffs={tariffs}
                profiles={profiles}
                expansionConfig={expansionConfig}
                tourPackages={tourPackages}
                expenses={expenses}
                corporateAccounts={corporateAccounts}
                taxiTelemetry={taxiTelemetry}
                vehicleTelemetryMap={vehicleTelemetryMap}
                tollgateConfig={tollgateConfig}
                paymentConfig={paymentMasterConfig}
                paymentVerifications={paymentVerifications}
                selectedDriverVehicleId={selectedDriverVehicleId}
                strings={strings}
                onSaveTollgateConfig={handleSaveTollgateConfig}
                onSavePaymentConfig={handleSavePaymentMasterConfig}
                onVerifyBookingAdvance={handleVerifyBookingAdvance}
                onStartDriverShift={handleStartDriverShift}
                onEndDriverShift={handleEndDriverShift}
                onRecordGpsFix={handleRecordGpsFix}
                onUpdateManualClosingOdometer={handleUpdateManualClosingOdometer}
                onVerifyShiftAudit={handleVerifyShiftAudit}
                onFlagShiftDiscrepancy={handleFlagShiftDiscrepancy}
                onResetDailyShift={handleResetDailyShift}
                onSelectDriverVehicle={setSelectedDriverVehicleId}
                onAssignBooking={async (booking, vehicle) => {
                  await repository.assignBookingToVehicle(booking, vehicle, expansionConfig);
                  showToast(`Assigned ${vehicle.regNumber} to ${booking.bookingRef}.`);
                }}
                onStartTrip={async (booking) => {
                  await repository.startTrip(booking);
                  showToast(`Trip ${booking.bookingRef} started.`);
                }}
                onUpdateTripProgress={async (booking, progress, eta) => {
                  await repository.updateActiveTripProgress(booking, progress, eta);
                  showToast(`Trip ${booking.bookingRef} progress updated to ${progress}%.`);
                }}
                onCompleteTrip={async (booking, finalFareInr) => {
                  const veh = vehicles.find((v) => v.id === booking.assignedVehicleId);
                  await repository.completeTrip(booking, veh, finalFareInr);
                  showToast(`Trip ${booking.bookingRef} completed & billed ₹${finalFareInr}.`);
                }}
                onCancelBooking={async (booking) => {
                  const veh = vehicles.find((v) => v.id === booking.assignedVehicleId);
                  await repository.cancelBooking(booking, veh, 'Cancelled by Owner Command Desk');
                  showToast(`Booking ${booking.bookingRef} cancelled.`);
                }}
                onToggleVehicleDuty={async (vehicle, onDuty) => {
                  await handleToggleDriverDuty(vehicle, onDuty);
                }}
                onUpdateVehicleGps={async (params) => {
                  await repository.updateVehicleGps(params);
                }}
                onMarkGpsInactive={async (vehicleId) => {
                  await repository.markVehicleGpsInactive(vehicleId);
                }}
                onAddVehicle={async (payload) => {
                  await repository.addVehicle(payload);
                  showToast(`Vehicle ${payload.regNumber} added to fleet.`);
                }}
                onUpdateVehicleDetails={async (vehicle, payload) => {
                  await repository.updateVehicleDetails(vehicle, payload);
                  showToast(`Updated ${vehicle.regNumber}.`);
                }}
                onUpdateVehicleCompliance={async (vehicle, payload) => {
                  await repository.updateVehicleCompliance(vehicle, payload);
                  showToast(`Updated compliance for ${vehicle.regNumber}.`);
                }}
                onUpdateExpansion={async (next) => {
                  await repository.updateFleetExpansionConfig({
                    ...next,
                    unlimitedBookingsEnabled: true
                  });
                  showToast('Fleet Expansion modules updated.');
                }}
                onUpdateTariff={handleUpdateTariff}
                onUpdateTourPackage={(pkgId, patch) => {
                  setTourPackages((prev) =>
                    prev.map((p) => (p.id === pkgId ? { ...p, ...patch } : p))
                  );
                }}
                onAddExpense={(entry) => {
                  setExpenses((prev) => [{ ...entry, id: `exp_${Date.now()}` }, ...prev]);
                  showToast(`Expense ₹${entry.amountInr} recorded in Accounts Ledger.`);
                }}
                onLogSparePart={(vehicleId, entry) => {
                  setTaxiTelemetry((prev) => {
                    const existing = prev[vehicleId] ?? {
                      odometerKm: entry.odometerKm,
                      fuelEfficiencyKmpl: entry.fuelKmpl,
                      lastOilChangeKm: entry.odometerKm,
                      spareLogs: []
                    };
                    return {
                      ...prev,
                      [vehicleId]: {
                        ...existing,
                        odometerKm: entry.odometerKm,
                        fuelEfficiencyKmpl: entry.fuelKmpl,
                        spareLogs: [
                          {
                            id: `sp_${Date.now()}`,
                            dateLabel: '12 Dec 2026',
                            odometerKm: entry.odometerKm,
                            partOrService: entry.partOrService,
                            costInr: entry.costInr
                          },
                          ...existing.spareLogs
                        ]
                      }
                    };
                  });
                  showToast(`Logged ${entry.partOrService} to Taxi Master.`);
                }}
                onAddCorporateAccount={(acc) => {
                  setCorporateAccounts((prev) => [{ ...acc, id: `corp_${Date.now()}` }, ...prev]);
                  showToast(`Corporate account ${acc.companyName} added.`);
                }}
                onRecordCorporatePayment={(accountId, amountInr) => {
                  setCorporateAccounts((prev) =>
                    prev.map((c) =>
                      c.id === accountId
                        ? { ...c, outstandingCreditInr: Math.max(0, c.outstandingCreditInr - amountInr) }
                        : c
                    )
                  );
                  showToast(`Recorded ₹${amountInr} credit settlement.`);
                }}
                onOpenTariffsModal={() => setShowTariffs(true)}
                onBookNow={() => setActiveTab('book')}
                onRebookRoute={(pickup, drop, passengers) => {
                  setRebookPreset({ pickup, drop, passengers });
                  setActiveTab('book');
                }}
              />
            )}
          </main>
        </div>

        <MobileBottomNav
          activeTab={activeTab}
          strings={strings}
          pendingDispatchCount={summary.pendingBookings}
          onSelect={setActiveTab}
        />

        {statusBanner && (
          <div className="mt-snackbar" role="status" data-testid="status-snackbar">
            <span>{statusBanner}</span>
            <button
              type="button"
              className="mt-icon-btn"
              style={{ minWidth: 28, minHeight: 28 }}
              aria-label="Dismiss notification"
              onClick={() => setStatusBanner(null)}
            >
              <X size={13} />
            </button>
          </div>
        )}

        {showDrawer && (
          <SideMenuDrawer
            strings={strings}
            activeRole={activeRole}
            activeDriverVehicle={activeDriverVehicle}
            onToggleActiveDriverDuty={(veh) => handleToggleDriverDuty(veh)}
            onClose={() => setShowDrawer(false)}
            onOpenTariffs={() => setShowTariffs(true)}
            onOpenProfiles={() => setShowProfiles(true)}
            onOpenDriverDuty={() => setShowDriverDuty(true)}
            onToggleLanguage={toggleLanguage}
            onOpenInstallGuide={() => setShowInstallGuide(true)}
            onOpenAbout={() => setInfoModal('about')}
            onOpenTerms={() => setInfoModal('terms')}
            onShareApp={() => void handleShareWebApp()}
          />
        )}

        <DriverDutyModal
          open={showDriverDuty}
          vehicles={vehicles}
          selectedVehicleId={selectedDriverVehicleId}
          onSelectVehicle={setSelectedDriverVehicleId}
          onToggleDuty={(veh) => handleToggleDriverDuty(veh)}
          onClose={() => setShowDriverDuty(false)}
        />

        {showProfiles && (
          <ProfilesModal
            profiles={profiles}
            initialRole={activeRole}
            strings={strings}
            onSelectRole={setActiveRole}
            onSave={async (payload) => {
              if (!repository) throw new Error('Firestore backend is not configured.');
              await repository.saveUserProfile(payload);
              showToast(`${payload.role} profile saved.`);
            }}
            onClose={() => setShowProfiles(false)}
          />
        )}

        {showTariffs && (
          <TariffManagerModal
            tariffs={tariffs}
            strings={strings}
            onSaveTariff={handleUpdateTariff}
            onClose={() => setShowTariffs(false)}
          />
        )}

        {showInstallGuide && (
          <InstallGuideModal
            canPromptInstall={pwa.canPromptInstall}
            isStandaloneInstalled={pwa.isStandaloneInstalled}
            installOutcome={pwa.installOutcome}
            onTriggerPrompt={pwa.triggerInstallPrompt}
            onClose={() => setShowInstallGuide(false)}
          />
        )}

        {infoModal && (
          <div
            className="mt-overlay"
            role="dialog"
            aria-modal="true"
            data-testid={infoModal === 'about' ? 'about-modal' : 'terms-modal'}
          >
            <div className="mt-modal">
              <div className="mt-row" style={{ marginBottom: 10 }}>
                <div>
                  {infoModal === 'about' ? (
                    <>
                      <div style={{ fontFamily: "'Orbitron', sans-serif", fontWeight: 800, fontSize: 18 }}>
                        <span className="mt-gold-text">MAX</span> TRACK
                      </div>
                      <div className="mt-cyan-text" style={{ fontSize: 10.5, fontWeight: 800, letterSpacing: 1 }}>
                        NEXT GENERATION MOBILITY • DINDIGUL
                      </div>
                    </>
                  ) : (
                    <h2 className="mt-heading" style={{ margin: 0, fontSize: 18 }}>
                      Terms &amp; Conditions
                    </h2>
                  )}
                </div>
                <button type="button" className="mt-icon-btn" onClick={() => setInfoModal(null)}>
                  <X size={18} />
                </button>
              </div>
              {infoModal === 'about' ? (
                <div className="mt-muted" style={{ display: 'grid', gap: 10, fontSize: 13 }}>
                  <p style={{ margin: 0 }}>
                    MAX TRACK CALL TAXI &amp; CAB SERVICE is Dindigul&apos;s flagship 24x7 call taxi, outstation, airport transfer, and managed TN57 fleet operator.
                  </p>
                  <p style={{ margin: 0 }}>
                    Built for rapid local dispatch across Dindigul Bus Stand, Railway Junction, Palani, Kodaikanal, Oddanchatram, Batlagundu, Madurai Airport (IXM), and Trichy Airport (TRZ).
                  </p>
                  <div
                    style={{
                      padding: '10px 12px',
                      borderRadius: 12,
                      background: 'rgba(3, 11, 38, 0.72)',
                      border: '1px solid rgba(0, 229, 255, 0.25)',
                      fontSize: 12
                    }}
                  >
                    <div><strong className="mt-gold-text">DIGITAL PARTNER:</strong> JK LABS TN57</div>
                    <div>Contact: <a href="tel:9600664552" style={{ color: 'var(--mt-cyan)', textDecoration: 'none' }}>9600664552</a></div>
                  </div>
                </div>
              ) : (
                <div className="mt-muted" style={{ display: 'grid', gap: 9, fontSize: 12.5 }}>
                  <p style={{ margin: 0 }}>
                    <strong style={{ color: '#ffffff' }}>1. Fare Calculation:</strong> Local trips follow base fare + per-km slabs. Outstation trips include minimum billing km and daily driver batta.
                  </p>
                  <p style={{ margin: 0 }}>
                    <strong style={{ color: '#ffffff' }}>2. Toll, Parking &amp; Permit:</strong> Highway tolls, airport parking, and hill-station entry permits (e.g., Kodaikanal) are billed at actuals.
                  </p>
                  <p style={{ margin: 0 }}>
                    <strong style={{ color: '#ffffff' }}>3. Waiting Charges:</strong> Complimentary 15-minute pickup window; additional waiting is billed per active category tariff.
                  </p>
                  <p style={{ margin: 0 }}>
                    <strong style={{ color: '#ffffff' }}>4. Cancellations:</strong> Free cancellation before driver dispatch; once en route, call 0451-2 888 777 to reschedule or cancel.
                  </p>
                  <p style={{ margin: 0 }}>
                    <strong style={{ color: '#ffffff' }}>5. Safety &amp; GPS:</strong> All TN57 cabs are monitored from the Dindigul 24x7 Command Desk.
                  </p>
                </div>
              )}
              <button
                type="button"
                className="mt-btn-gold"
                style={{ marginTop: 14, minHeight: 44 }}
                onClick={() => setInfoModal(null)}
              >
                {infoModal === 'about' ? 'CLOSE' : 'UNDERSTOOD'}
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export default App;
