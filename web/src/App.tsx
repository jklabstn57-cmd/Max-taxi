import React, { useEffect, useMemo, useState } from 'react';
import { AlertTriangle, RefreshCw, WifiOff, X } from 'lucide-react';
import { MainNavTab, MobileBottomNav, TabletSideRail } from './components/BottomNav';
import { GlobalHeader } from './components/GlobalHeader';
import { InstallGuideModal } from './components/InstallGuideModal';
import { ProfilesModal } from './components/ProfilesModal';
import { SideMenuDrawer } from './components/SideMenuDrawer';
import { SplashScreen } from './components/SplashScreen';
import { TariffManagerModal } from './components/TariffManagerModal';
import { MaxTrackDataSource } from './data/dataSource';
import { getSharedFirestore, isFirebaseConfigured } from './data/firebaseConfig';
import { FirestoreMaxTrackRepository } from './data/firestoreRepository';
import { defaultExpansionConfigObject } from './data/seedData';
import { useNetworkStatus } from './hooks/useNetworkStatus';
import { usePwaInstall } from './hooks/usePwaInstall';
import { AppLanguage, getStrings } from './i18n/strings';
import { BookCabView } from './modules/BookCabView';
import { ContactView } from './modules/ContactView';
import { FleetDashboardView } from './modules/FleetDashboardView';
import { LiveTrackView } from './modules/LiveTrackView';
import { MyTripsView } from './modules/MyTripsView';
import {
  Booking,
  computeFleetSummary,
  FleetExpansionConfig,
  FleetVehicle,
  TariffPlan,
  UserProfileRecord
} from './types/maxtrack';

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
  if (param === 'trips' || param === 'track' || param === 'contact' || param === 'fleet') {
    return param;
  }
  return 'book';
}

export const App: React.FC<MaxTrackAppProps> = ({
  dataSource: injectedDataSource,
  startOnSplash = true,
  splashDurationMs = 1400,
  swUpdateReady = false,
  onApplySwUpdate
}) => {
  const [showSplash, setShowSplash] = useState(startOnSplash);
  const [activeTab, setActiveTab] = useState<MainNavTab>(() => initialTabFromUrl());
  const [language, setLanguage] = useState<AppLanguage>('en');

  const [bookings, setBookings] = useState<Booking[]>([]);
  const [vehicles, setVehicles] = useState<FleetVehicle[]>([]);
  const [tariffs, setTariffs] = useState<TariffPlan[]>([]);
  const [profiles, setProfiles] = useState<UserProfileRecord[]>([]);
  const [expansionConfig, setExpansionConfig] = useState<FleetExpansionConfig>(() =>
    defaultExpansionConfigObject()
  );

  const [focusedBookingId, setFocusedBookingId] = useState<string | null>(null);
  const [dbError, setDbError] = useState<string | null>(null);
  const [firebaseMissingConfig, setFirebaseMissingConfig] = useState(false);

  const [showDrawer, setShowDrawer] = useState(false);
  const [showProfiles, setShowProfiles] = useState(false);
  const [showTariffs, setShowTariffs] = useState(false);
  const [showInstallGuide, setShowInstallGuide] = useState(false);
  const [infoModal, setInfoModal] = useState<'about' | 'terms' | null>(null);

  const isOnline = useNetworkStatus();
  const pwa = usePwaInstall();
  const strings = useMemo(() => getStrings(language), [language]);

  const repository = useMemo<MaxTrackDataSource | null>(() => {
    if (injectedDataSource) return injectedDataSource;
    if (!isFirebaseConfigured()) {
      return null;
    }
    const { db, workspaceId } = getSharedFirestore();
    return new FirestoreMaxTrackRepository(db, workspaceId);
  }, [injectedDataSource]);

  useEffect(() => {
    if (!repository) {
      setFirebaseMissingConfig(true);
      return;
    }
    setFirebaseMissingConfig(false);

    let active = true;
    const handleErr = (err: Error) => {
      if (active) setDbError(err.message);
    };

    void repository.ensureSeedDataInitialized().catch(handleErr);

    const unsubs = [
      repository.subscribeBookings((list) => active && setBookings(list), handleErr),
      repository.subscribeVehicles((list) => active && setVehicles(list), handleErr),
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

  const toggleLanguage = () => setLanguage((prev) => (prev === 'en' ? 'ta' : 'en'));

  const handleInstallClick = async () => {
    if (pwa.canPromptInstall) {
      await pwa.triggerInstallPrompt();
    } else {
      setShowInstallGuide(true);
    }
  };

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
      }
    } catch {
      // User dismissed share sheet
    }
  };

  if (showSplash) {
    return <SplashScreen onFinish={() => setShowSplash(false)} durationMs={splashDurationMs} />;
  }

  return (
    <div className="mt-app-bg">
      <div className="mt-shell">
        <GlobalHeader
          strings={strings}
          isStandaloneInstalled={pwa.isStandaloneInstalled}
          canPromptInstall={pwa.canPromptInstall}
          onOpenMenu={() => setShowDrawer(true)}
          onOpenProfiles={() => setShowProfiles(true)}
          onToggleLanguage={toggleLanguage}
          onInstallClick={() => void handleInstallClick()}
        />

        <div className="mt-main-layout">
          <TabletSideRail
            activeTab={activeTab}
            strings={strings}
            pendingDispatchCount={summary.pendingBookings}
            onSelect={setActiveTab}
          />

          <main className="mt-content">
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

            {firebaseMissingConfig && (
              <div className="mt-banner mt-banner-amber" role="alert" data-testid="firebase-config-banner">
                <span className="mt-row-start">
                  <AlertTriangle size={16} />
                  <span>
                    Firebase Web SDK keys are not configured in this environment. Set VITE_FIREBASE_API_KEY and VITE_FIREBASE_APP_ID in .env.local or Vercel Environment Variables to enable live Firestore sync.
                  </span>
                </span>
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

            {activeTab === 'book' && (
              <BookCabView
                strings={strings}
                tariffs={tariffs}
                existingBookings={bookings}
                availableCabsCount={summary.availableVehicles}
                onCreateBooking={async (payload) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  return repository.createBooking(payload);
                }}
                onNavigateTrips={() => setActiveTab('trips')}
                onNavigateFleet={() => setActiveTab('fleet')}
              />
            )}

            {activeTab === 'trips' && (
              <MyTripsView
                bookings={bookings}
                strings={strings}
                onTrackBooking={(booking) => {
                  setFocusedBookingId(booking.id);
                  setActiveTab('track');
                }}
                onCancelBooking={async (booking) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  const veh = vehicles.find((v) => v.id === booking.assignedVehicleId);
                  await repository.cancelBooking(booking, veh, 'Cancelled from My Trips');
                }}
                onBookNow={() => setActiveTab('book')}
              />
            )}

            {activeTab === 'track' && (
              <LiveTrackView
                vehicles={vehicles}
                bookings={bookings}
                strings={strings}
                focusedBookingId={focusedBookingId}
                onUpdateVehicleGps={async (params) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.updateVehicleGps(params);
                }}
                onMarkGpsInactive={async (vehicleId) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.markVehicleGpsInactive(vehicleId);
                }}
                onToggleVehicleDuty={async (vehicle, onDuty) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.toggleVehicleDuty(vehicle, onDuty);
                }}
                onUpdateTripProgress={async (booking, progress, eta) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.updateActiveTripProgress(booking, progress, eta);
                }}
              />
            )}

            {activeTab === 'contact' && <ContactView strings={strings} />}

            {activeTab === 'fleet' && (
              <FleetDashboardView
                summary={summary}
                vehicles={vehicles}
                bookings={bookings}
                expansionConfig={expansionConfig}
                strings={strings}
                onAssignBooking={async (booking, vehicle) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.assignBookingToVehicle(booking, vehicle, expansionConfig);
                }}
                onStartTrip={async (booking) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.startTrip(booking);
                }}
                onCompleteTrip={async (booking, finalFareInr) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  const veh = vehicles.find((v) => v.id === booking.assignedVehicleId);
                  await repository.completeTrip(booking, veh, finalFareInr);
                }}
                onCancelBooking={async (booking) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  const veh = vehicles.find((v) => v.id === booking.assignedVehicleId);
                  await repository.cancelBooking(booking, veh, 'Cancelled by Fleet Dispatch');
                }}
                onToggleVehicleDuty={async (vehicle, onDuty) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.toggleVehicleDuty(vehicle, onDuty);
                }}
                onAddVehicle={async (payload) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.addVehicle(payload);
                }}
                onUpdateVehicleDetails={async (vehicle, payload) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.updateVehicleDetails(vehicle, payload);
                }}
                onUpdateVehicleCompliance={async (vehicle, payload) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.updateVehicleCompliance(vehicle, payload);
                }}
                onUpdateExpansion={async (next) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.updateFleetExpansionConfig({
                    ...next,
                    unlimitedBookingsEnabled: true
                  });
                }}
                onOpenTariffs={() => setShowTariffs(true)}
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

        {showDrawer && (
          <SideMenuDrawer
            strings={strings}
            onClose={() => setShowDrawer(false)}
            onOpenTariffs={() => setShowTariffs(true)}
            onOpenProfiles={() => setShowProfiles(true)}
            onJumpToDuty={() => setActiveTab('track')}
            onToggleLanguage={toggleLanguage}
            onOpenInstallGuide={() => setShowInstallGuide(true)}
            onOpenAbout={() => setInfoModal('about')}
            onOpenTerms={() => setInfoModal('terms')}
            onShareApp={() => void handleShareWebApp()}
          />
        )}

        {showProfiles && (
          <ProfilesModal
            profiles={profiles}
            strings={strings}
            onSave={async (payload) => {
              if (!repository) throw new Error('Firestore backend is not configured.');
              await repository.saveUserProfile(payload);
            }}
            onClose={() => setShowProfiles(false)}
          />
        )}

        {showTariffs && (
          <TariffManagerModal
            tariffs={tariffs}
            onSaveTariff={async (tariff, rates) => {
              if (!repository) throw new Error('Firestore backend is not configured.');
              await repository.updateTariffPlan(tariff, rates);
            }}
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
          <div className="mt-overlay" role="dialog" aria-modal="true">
            <div className="mt-modal">
              <div className="mt-row" style={{ marginBottom: 10 }}>
                <h2 className="mt-heading" style={{ margin: 0, fontSize: 18 }}>
                  {infoModal === 'about' ? 'About MAX TRACK' : 'Terms & Conditions'}
                </h2>
                <button type="button" className="mt-icon-btn" onClick={() => setInfoModal(null)}>
                  <X size={18} />
                </button>
              </div>
              {infoModal === 'about' ? (
                <div className="mt-muted" style={{ display: 'grid', gap: 8 }}>
                  <p style={{ margin: 0 }}>
                    <strong style={{ color: '#FFC107' }}>MAX TRACK CALL TAXI &amp; CAB SERVICE</strong> — Next Generation Mobility serving Dindigul, Palani, Kodaikanal, Oddanchatram, Batlagundu, Madurai Airport (IXM), and Trichy Airport (TRZ) 24x7.
                  </p>
                  <p style={{ margin: 0 }}>
                    This mobile-first Progressive Web Application shares the same Cloud Firestore operational backend as the MAX TRACK Android Native App.
                  </p>
                  <p style={{ margin: 0, fontSize: 12 }}>
                    Digital Partner: <strong>JK LABS TN57</strong> • 9600664552
                  </p>
                </div>
              ) : (
                <div className="mt-muted" style={{ display: 'grid', gap: 8 }}>
                  <p style={{ margin: 0 }}>
                    1. Estimated fares are calculated from live MAX TRACK tariff plans; tolls, parking, hill-entry permits, and extra waiting charges apply as per actuals.
                  </p>
                  <p style={{ margin: 0 }}>
                    2. Customer mobile numbers are collected strictly at booking time for dispatch coordination and driver arrival calls.
                  </p>
                  <p style={{ margin: 0 }}>
                    3. Phase 1 Operational Trial runs in an isolated workspace with strict schema validation.
                  </p>
                </div>
              )}
              <button
                type="button"
                className="mt-btn-outline"
                style={{ width: '100%', marginTop: 14 }}
                onClick={() => setInfoModal(null)}
              >
                CLOSE
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export default App;
