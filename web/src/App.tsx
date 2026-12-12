import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { AlertTriangle, RefreshCw, WifiOff, X } from 'lucide-react';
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
  UserProfileRecord,
  UserRole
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
  splashDurationMs = 2200,
  swUpdateReady = false,
  onApplySwUpdate
}) => {
  const [showSplash, setShowSplash] = useState(startOnSplash);
  const [activeTab, setActiveTab] = useState<MainNavTab>(() => initialTabFromUrl());
  const [language, setLanguage] = useState<AppLanguage>('en');
  const [activeRole, setActiveRole] = useState<UserRole>('OWNER');
  const [selectedDriverVehicleId, setSelectedDriverVehicleId] = useState<string>('veh_tn57_02');

  const [bookings, setBookings] = useState<Booking[]>([]);
  const [vehicles, setVehicles] = useState<FleetVehicle[]>([]);
  const [tariffs, setTariffs] = useState<TariffPlan[]>([]);
  const [profiles, setProfiles] = useState<UserProfileRecord[]>([]);
  const [expansionConfig, setExpansionConfig] = useState<FleetExpansionConfig>(() =>
    defaultExpansionConfigObject()
  );

  const [focusedBookingId, setFocusedBookingId] = useState<string | null>(null);
  const [dbError, setDbError] = useState<string | null>(null);
  const [statusBanner, setStatusBanner] = useState<string | null>(null);
  const [firebaseMissingConfig, setFirebaseMissingConfig] = useState(false);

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

  const activeDriverVehicle = useMemo(
    () => vehicles.find((v) => v.id === selectedDriverVehicleId) ?? vehicles[0],
    [vehicles, selectedDriverVehicleId]
  );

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
          activeRole={activeRole}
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
                  const ref = await repository.createBooking(payload);
                  showToast(`Booking ${ref} saved to Cloud Firestore.`);
                  return ref;
                }}
                onNavigateTrips={() => setActiveTab('trips')}
                onNavigateFleet={() => setActiveTab('fleet')}
                onNotify={showToast}
              />
            )}

            {activeTab === 'trips' && (
              <MyTripsView
                bookings={bookings}
                vehicles={vehicles}
                strings={strings}
                onTrackBooking={(booking) => {
                  setFocusedBookingId(booking.id);
                  setActiveTab('track');
                }}
                onCancelBooking={async (booking) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  const veh = vehicles.find((v) => v.id === booking.assignedVehicleId);
                  await repository.cancelBooking(booking, veh, 'Cancelled from My Trips');
                  showToast(`Booking ${booking.bookingRef} cancelled.`);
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
                selectedDriverVehicleId={selectedDriverVehicleId}
                onSelectDriverVehicle={setSelectedDriverVehicleId}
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
                  showToast(`Assigned ${vehicle.regNumber} to ${booking.bookingRef}.`);
                }}
                onStartTrip={async (booking) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.startTrip(booking);
                  showToast(`Trip ${booking.bookingRef} started.`);
                }}
                onCompleteTrip={async (booking, finalFareInr) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  const veh = vehicles.find((v) => v.id === booking.assignedVehicleId);
                  await repository.completeTrip(booking, veh, finalFareInr);
                  showToast(`Trip ${booking.bookingRef} completed.`);
                }}
                onCancelBooking={async (booking) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  const veh = vehicles.find((v) => v.id === booking.assignedVehicleId);
                  await repository.cancelBooking(booking, veh, 'Cancelled by Fleet Dispatch');
                  showToast(`Booking ${booking.bookingRef} cancelled.`);
                }}
                onToggleVehicleDuty={async (vehicle, onDuty) => {
                  await handleToggleDriverDuty(vehicle, onDuty);
                }}
                onAddVehicle={async (payload) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.addVehicle(payload);
                  showToast(`Vehicle ${payload.regNumber} added to fleet.`);
                }}
                onUpdateVehicleDetails={async (vehicle, payload) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.updateVehicleDetails(vehicle, payload);
                  showToast(`Updated ${vehicle.regNumber}.`);
                }}
                onUpdateVehicleCompliance={async (vehicle, payload) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.updateVehicleCompliance(vehicle, payload);
                  showToast(`Updated compliance for ${vehicle.regNumber}.`);
                }}
                onUpdateExpansion={async (next) => {
                  if (!repository) throw new Error('Firestore backend is not configured.');
                  await repository.updateFleetExpansionConfig({
                    ...next,
                    unlimitedBookingsEnabled: true
                  });
                  showToast('Fleet Expansion modules updated.');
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
            onSaveTariff={async (tariff, rates) => {
              if (!repository) throw new Error('Firestore backend is not configured.');
              await repository.updateTariffPlan(tariff, rates);
              showToast(`Saved ${tariff.title} tariff rates.`);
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
