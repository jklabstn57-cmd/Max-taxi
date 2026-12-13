import { act, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { App } from '../App';
import { FakeMaxTrackDataSource } from './fakeDataSource';

async function completeWizardBooking(
  user: ReturnType<typeof userEvent.setup>,
  options: { pickup?: string; drop?: string; name?: string; mobile?: string } = {}
): Promise<string> {
  const pickupToUse = options.pickup ?? 'Dindigul Bus Stand';
  const dropToUse = options.drop ?? 'Palani Murugan Temple';

  const pickupInput = screen.getByTestId('pickup-input');
  await user.clear(pickupInput);
  await user.type(pickupInput, pickupToUse);

  const dropInput = screen.getByTestId('drop-input');
  await user.clear(dropInput);
  await user.type(dropInput, dropToUse);

  await user.click(screen.getByTestId('wizard-step1-next'));
  expect(screen.getByTestId('wizard-step-2')).toBeInTheDocument();

  await user.click(screen.getByTestId('wizard-step2-next'));
  expect(screen.getByTestId('wizard-step-3')).toBeInTheDocument();

  if (options.name) {
    const nameInput = screen.getByTestId('wizard-name-input');
    await user.clear(nameInput);
    await user.type(nameInput, options.name);
  }
  const mobileInput = screen.getByTestId('wizard-mobile-input');
  await user.clear(mobileInput);
  await user.type(mobileInput, options.mobile ?? '9842188999');

  // Confirm button enabled as soon as 10-digit mobile number is entered
  expect(screen.getByTestId('confirm-booking-btn')).not.toBeDisabled();

  await user.click(screen.getByTestId('confirm-booking-btn'));
  const refNode = await screen.findByTestId('confirmed-booking-ref');
  return refNode.textContent ?? '';
}

describe('MAX TRACK Web App End-to-End UI Tests', () => {
  beforeEach(() => {
    window.localStorage.clear();
  });

  it('opens directly from Splash to Home with zero login screen, zero yellow Firebase banner, and navigates all 4 tabs', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={true} splashDurationMs={0} />);

    expect(screen.getByTestId('splash-screen')).toBeInTheDocument();
    expect(screen.getByText('JK LABS TN57')).toBeInTheDocument();

    await user.click(screen.getByTestId('splash-screen'));
    expect(screen.getByTestId('global-header')).toBeInTheDocument();
    expect(screen.queryByTestId('firebase-config-banner')).not.toBeInTheDocument();
    expect(screen.queryByText(/sign in with google/i)).not.toBeInTheDocument();
    expect(screen.getByTestId('wizard-step-1')).toBeInTheDocument();

    // Tab 2: Live Track (merged Trip Status + GPS + Support + Digital Invoice)
    await user.click(screen.getByTestId('nav-tab-track'));
    expect(screen.getByTestId('live-track-screen')).toBeInTheDocument();
    expect(screen.getByTestId('gps-no-fix-notice')).toBeInTheDocument();
    expect(screen.getByTestId('live-support-call-btn')).toHaveAttribute('href', 'tel:04512888777');

    // Tab 3: Tour (5 Dindigul dynamically priced packages)
    await user.click(screen.getByTestId('nav-tab-tour'));
    expect(screen.getByTestId('tour-packages-screen')).toBeInTheDocument();
    expect(screen.getByTestId('tour-card-tour_kodaikanal')).toBeInTheDocument();
    expect(screen.getByTestId('tour-card-tour_madurai_airport')).toBeInTheDocument();

    // Tab 4: Fleet (9-Tile Owner Command Center)
    await user.click(screen.getByTestId('nav-tab-fleet'));
    expect(screen.getByTestId('fleet-dashboard-screen')).toBeInTheDocument();
    expect(screen.getByTestId('fleet-command-grid-9')).toBeInTheDocument();
  });

  it('defaults to Tamil core language, toggles via single circular [EN / தமிழ்] header button, exposes install button, and renders symmetrical 3-zone route inputs', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // Default language is Tamil; single circular toggle shows next language ("EN")
    expect(screen.getByTestId('header-language-toggle')).toHaveTextContent('EN');
    expect(screen.getByTestId('header-install-button')).toBeInTheDocument();
    expect(screen.getByTestId('nav-tab-book')).toHaveTextContent('என் பயணம்');
    expect(screen.getByTestId('nav-tab-tour')).toHaveTextContent('சுற்றுலா');
    expect(screen.getByTestId('wizard-step1-next')).toHaveTextContent('கார்களைப் பார்க்கவும்');
    expect(screen.getByTestId('use-my-location-btn')).toBeInTheDocument();
    expect(screen.getByTestId('header-emergency-call')).toHaveAttribute('href', 'tel:04512888777');

    // Clean header: Hamburger menu, Install button, Circular EN/தமிழ், Phone icon ONLY (no 24x7 SOS label), Profile button
    expect(screen.queryByTestId('header-location')).not.toBeInTheDocument();
    expect(screen.queryByTestId('lang-opt-ta')).not.toBeInTheDocument();
    expect(screen.queryByTestId('lang-opt-en')).not.toBeInTheDocument();
    expect(screen.getByTestId('header-menu-button')).toBeInTheDocument();
    expect(screen.getByTestId('header-profile-button')).toBeInTheDocument();
    expect(screen.getByTestId('header-emergency-call')).not.toHaveTextContent(/24x7\s*SOS/i);
    expect(screen.queryByText(/PWA Active/i)).not.toBeInTheDocument();
    expect(screen.queryByText(/CONSULTANT •/i)).not.toBeInTheDocument();

    // Extra "AI-யிடம் / கேள்" row must NOT exist; both Pickup & Drop share symmetrical 3-zone [ 🎤 | Input | 📍 ] layout
    expect(screen.queryByTestId('route-ai-strip')).not.toBeInTheDocument();
    expect(screen.queryByTestId('ai-concierge-input')).not.toBeInTheDocument();
    expect(screen.queryByTestId('ai-concierge-parse-btn')).not.toBeInTheDocument();
    expect(screen.queryByTestId('step1-toll-summary')).not.toBeInTheDocument();
    const routeCard = screen.getByTestId('clean-location-card');
    expect(routeCard).toContainElement(screen.getByTestId('pickup-voice-btn'));
    expect(routeCard).toContainElement(screen.getByTestId('use-my-location-btn'));
    expect(routeCard).toContainElement(screen.getByTestId('ai-voice-btn'));
    expect(routeCard).toContainElement(screen.getByTestId('drop-pin-selector-btn'));

    // Autocomplete appears when typing into Drop Location and selecting updates Drop input
    const dropInput = screen.getByTestId('drop-input') as HTMLInputElement;
    await user.clear(dropInput);
    await user.type(dropInput, 'Kodaikanal');
    const autoList = screen.getByTestId('drop-autocomplete-list');
    expect(autoList).toBeInTheDocument();
    await user.click(within(autoList).getByText('Kodaikanal Hill Station'));
    expect(dropInput.value).toBe('Kodaikanal Hill Station');

    // Drop 📍 pin opens Popular Drop Selector Modal
    await user.click(screen.getByTestId('drop-pin-selector-btn'));
    expect(screen.getByTestId('drop-pin-selector-modal')).toBeInTheDocument();
    await user.click(screen.getByTestId('drop-pin-item-quick_madurai_airport'));
    expect(screen.queryByTestId('drop-pin-selector-modal')).not.toBeInTheDocument();
    expect(dropInput.value).toBe('Madurai Airport (IXM)');

    // Install button opens App Download / Install Guide Modal
    await user.click(screen.getByTestId('header-install-button'));
    const installModal = screen.getByTestId('install-guide-modal');
    expect(installModal).toBeInTheDocument();
    await user.click(within(installModal).getByText('மூடு'));
    expect(screen.queryByTestId('install-guide-modal')).not.toBeInTheDocument();

    // Switch to English via single circular toggle -> button label flips to தமிழ்
    await user.click(screen.getByTestId('header-language-toggle'));
    expect(screen.getByTestId('header-language-toggle')).toHaveTextContent('தமிழ்');
    expect(screen.getByTestId('nav-tab-book')).toHaveTextContent(/My Trip/i);
    expect(screen.getByTestId('nav-tab-tour')).toHaveTextContent(/Tour/i);
    expect(screen.getByTestId('wizard-step1-next')).toHaveTextContent('View Available Cabs');

    // Switch back to Tamil via single circular toggle -> button label flips back to EN
    await user.click(screen.getByTestId('header-language-toggle'));
    expect(screen.getByTestId('header-language-toggle')).toHaveTextContent('EN');
    expect(screen.getByTestId('wizard-step1-next')).toHaveTextContent('கார்களைப் பார்க்கவும்');
  });

  it('runs the 3-step zero-scroll wizard with OTP unlock, auto-dispatch, 60s unavailable auto-fallback, and syncs to Live Track & Fleet', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // Negative check on Step 1: empty drop location triggers inline error
    await user.clear(screen.getByTestId('drop-input'));
    await user.click(screen.getByTestId('wizard-step1-next'));
    expect(screen.getByTestId('wizard-error')).toBeInTheDocument();

    // Positive 3-step booking flow
    const createdRef = await completeWizardBooking(user, {
      drop: 'Madurai Airport (IXM)',
      name: 'Selvamani K',
      mobile: '9842188999'
    });
    expect(createdRef).toMatch(/^MT-DGL-\d{4}$/);

    // Verify Owner & Driver dispatch alert and test Auto-Fallback when marked Unavailable
    const initialCarLabel = screen.getByTestId('assigned-car-label').textContent ?? '';
    await user.click(screen.getByTestId('driver-unavailable-btn'));
    await waitFor(() => {
      expect(screen.getByTestId('fallback-history-banner')).toBeInTheDocument();
    });
    const fallbackCarLabel = screen.getByTestId('assigned-car-label').textContent ?? '';
    expect(fallbackCarLabel).not.toBe(initialCarLabel);

    // Navigate to merged Live Track hub -> real synced booking appears with Digital Invoice modal
    await user.click(screen.getByRole('button', { name: /VIEW MY TRIPS|என் பயணங்கள்/i }));
    expect(screen.getByTestId('live-track-screen')).toBeInTheDocument();
    await user.click(screen.getByTestId(`live-invoice-row-${createdRef}`));
    expect(screen.getByTestId('invoice-modal')).toBeInTheDocument();
    expect(screen.getByTestId('invoice-print-button')).toBeInTheDocument();
    await user.click(screen.getByLabelText('Close invoice'));

    // Navigate to Fleet -> Tile 1 (My Trip Dispatch) -> same booking is live
    await user.click(screen.getByTestId('nav-tab-fleet'));
    await user.click(screen.getByTestId('fleet-tile-mytrip'));
    expect(screen.getByTestId(`dispatch-card-${createdRef}`)).toBeInTheDocument();
  });

  it('verifies 20 initial TN57 vehicles and Fleet Expansion default toggles (Own ON, Partner OFF, Independent OFF)', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    await user.click(screen.getByTestId('nav-tab-fleet'));
    await user.click(screen.getByTestId('fleet-tile-mytrip'));
    expect(screen.getByTestId('fleet-section-vehicles')).toHaveTextContent('(20)');

    await user.click(screen.getByTestId('fleet-section-control'));
    const ownToggle = screen.getByTestId('expansion-toggle-own') as HTMLInputElement;
    const partnerToggle = screen.getByTestId('expansion-toggle-partner') as HTMLInputElement;
    const independentToggle = screen.getByTestId('expansion-toggle-independent') as HTMLInputElement;

    expect(ownToggle.checked).toBe(true);
    expect(partnerToggle.checked).toBe(false);
    expect(independentToggle.checked).toBe(false);

    await user.click(partnerToggle);
    await waitFor(() => expect(fake.expansion.partnerFleetEnabled).toBe(true));
  });

  it('handles genuine Browser Geolocation fix, offline banner, and Firestore error gracefully', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();

    const watchMock = vi.fn((success: PositionCallback) => {
      success({
        coords: {
          latitude: 10.3715,
          longitude: 77.9682,
          accuracy: 12,
          altitude: null,
          altitudeAccuracy: null,
          heading: null,
          speed: 11.11,
          toJSON: () => ({})
        },
        timestamp: Date.now(),
        toJSON: () => ({})
      } as GeolocationPosition);
      return 42;
    });
    const clearMock = vi.fn();

    Object.defineProperty(navigator, 'geolocation', {
      configurable: true,
      value: { watchPosition: watchMock, clearWatch: clearMock }
    });

    render(<App dataSource={fake} startOnSplash={false} />);

    act(() => {
      window.dispatchEvent(new Event('offline'));
    });
    expect(screen.getByTestId('offline-banner')).toBeInTheDocument();
    act(() => {
      window.dispatchEvent(new Event('online'));
    });
    expect(screen.queryByTestId('offline-banner')).not.toBeInTheDocument();

    act(() => {
      fake.emitSimulatedError('Temporary network timeout');
    });
    expect(screen.getByTestId('firestore-error-banner')).toHaveTextContent('Temporary network timeout');

    await user.click(screen.getByTestId('nav-tab-track'));
    await user.click(screen.getByTestId('start-browser-gps-button'));
    expect(watchMock).toHaveBeenCalled();
    expect(await screen.findByTestId('browser-gps-live-fix')).toHaveTextContent('10.37150');
    expect(screen.getByTestId('selected-vehicle-gps-badge')).toHaveTextContent(/GPS LIVE|GPS நேரலை/);

    await user.click(screen.getByTestId('stop-browser-gps-button'));
    expect(clearMock).toHaveBeenCalledWith(42);
  });

  it('shows GPS error gracefully when browser location permission is denied', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    Object.defineProperty(navigator, 'geolocation', {
      configurable: true,
      value: {
        watchPosition: (_ok: PositionCallback, err: PositionErrorCallback) => {
          err({ code: 1, message: 'Denied', PERMISSION_DENIED: 1, POSITION_UNAVAILABLE: 2, TIMEOUT: 3 });
          return 7;
        },
        clearWatch: vi.fn()
      }
    });

    render(<App dataSource={fake} startOnSplash={false} />);
    await user.click(screen.getByTestId('nav-tab-track'));
    await user.click(screen.getByTestId('start-browser-gps-button'));
    expect(await screen.findByTestId('browser-gps-error')).toHaveTextContent(/permission denied/i);
  });

  it('verifies Android parity features: swap route, Reports ledger, and Invoice fare breakdown', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // Swap pickup & drop locations on Page 1
    const pickupInput = screen.getByTestId('pickup-input') as HTMLInputElement;
    const dropInput = screen.getByTestId('drop-input') as HTMLInputElement;
    await user.type(pickupInput, 'Dindigul Bus Stand');
    await user.type(dropInput, 'Palani Murugan Temple');
    expect(pickupInput.value).toBe('Dindigul Bus Stand');
    expect(dropInput.value).toBe('Palani Murugan Temple');
    await user.click(screen.getByTestId('swap-locations-btn'));
    expect(pickupInput.value).toBe('Palani Murugan Temple');
    expect(dropInput.value).toBe('Dindigul Bus Stand');

    // Complete wizard booking and check Fleet Tile 1 Reports Ledger + Invoice breakdown
    const refText = await completeWizardBooking(user, {
      name: 'Muthuvel P',
      mobile: '9842177665'
    });
    await user.click(screen.getByRole('button', { name: /DISPATCH QUEUE|வாகன ஒதுக்கீடு/i }));
    await user.click(screen.getByTestId('fleet-tile-mytrip'));

    await user.click(screen.getByTestId('fleet-section-reports'));
    await user.click(screen.getByTestId(`ledger-booking-${refText}`));
    expect(screen.getByTestId('invoice-fare-breakdown')).toHaveTextContent('Base & Distance');
    expect(screen.getByTestId('invoice-fare-breakdown')).toHaveTextContent('TOTAL PAYABLE');
    await user.click(screen.getByTestId('invoice-close-button'));
  });

  it('opens Side Menu Drawer with 5 items + JK RD Partner card and auto-creates editable Customer Profile on first booking', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // 1. Open Left Side Menu Drawer and verify 5 core items + JK RD INNOVATIONS partner card
    await user.click(screen.getByTestId('header-menu-button'));
    expect(screen.getByTestId('side-menu-drawer')).toBeInTheDocument();
    expect(screen.getByTestId('drawer-about-btn')).toBeInTheDocument();
    expect(screen.getByTestId('drawer-bookings-btn')).toBeInTheDocument();
    expect(screen.getByTestId('drawer-tariffs-btn')).toBeInTheDocument();
    expect(screen.getByTestId('drawer-terms-btn')).toBeInTheDocument();
    expect(screen.getByTestId('drawer-privacy-btn')).toBeInTheDocument();

    const partnerCard = screen.getByTestId('drawer-partner-card');
    expect(partnerCard).toHaveTextContent('Digital Partner: JK RD INNOVATIONS');
    expect(partnerCard).toHaveTextContent('www.jkrdinnovations.com');

    await user.click(partnerCard);
    const partnerModal = screen.getByTestId('jkrd-partner-modal');
    expect(partnerModal).toBeInTheDocument();
    await user.click(within(partnerModal).getByText('மூடு'));

    // 2. Complete a first booking -> automatically creates & saves Customer Profile linked to phone number
    await completeWizardBooking(user, {
      drop: 'Madurai Airport (IXM)',
      name: 'Aravindh Raj',
      mobile: '9842100112'
    });

    // 3. Tap header Profile icon (👤) -> opens full-screen Profile page (no floating modal/X close, top-left Back arrow + 3 segments)
    await user.click(screen.getByTestId('header-profile-button'));
    const profilePage = screen.getByTestId('user-profiles-dialog');
    expect(profilePage).toBeInTheDocument();
    expect(profilePage.getAttribute('role')).not.toBe('dialog');
    expect(screen.queryByRole('button', { name: 'Close profiles' })).not.toBeInTheDocument();
    expect(screen.getByTestId('profile-back-button')).toBeInTheDocument();
    expect(screen.getByTestId('profile-role-tab-customer')).toHaveTextContent('வாடிக்கையாளர்');
    expect(screen.getByTestId('profile-role-tab-driver')).toHaveTextContent('ஓட்டுநர்');
    expect(screen.getByTestId('profile-role-tab-fleet')).toHaveTextContent('ஃப்ளீட்');
    expect(screen.queryByTestId('profile-role-tab-manager')).not.toBeInTheDocument();
    expect(screen.queryByTestId('profile-role-tab-owner')).not.toBeInTheDocument();

    expect(screen.getByTestId('customer-member-pass-card')).toBeInTheDocument();
    expect((screen.getByTestId('profile-name-input') as HTMLInputElement).value).toBe('Aravindh Raj');
    expect((screen.getByTestId('profile-phone-input') as HTMLInputElement).value).toBe('9842100112');
    expect(screen.getByTestId('profile-past-bookings')).toHaveTextContent('Madurai Airport (IXM)');

    // 4. Edit Emergency Contact without any login/OTP gate on Customer Profile
    await user.type(screen.getByTestId('profile-emergency-input'), '9443322110');
    await user.click(screen.getByTestId('profile-save-button'));

    await waitFor(() => {
      const saved = fake.profiles.find((p) => p.role === 'CUSTOMER' && p.phone === '9842100112');
      expect(saved?.badgeOrLicense).toBe('9443322110');
    });

    // 5. Switch to Driver profile: verify Smart ID Card, Live GPS toggle, and 5 clean fields
    await user.click(screen.getByTestId('profile-role-tab-driver'));
    expect(screen.getByTestId('driver-smart-id-card')).toBeInTheDocument();
    expect(screen.getByTestId('driver-live-gps-toggle')).toBeInTheDocument();
    expect(screen.getByTestId('profile-license-input')).toBeInTheDocument();
    expect(screen.getByTestId('profile-address-input')).toBeInTheDocument();
    expect(screen.getByTestId('profile-odometer-input')).toBeInTheDocument();

    // 6. Switch to Fleet segment and verify Back arrow returns to Home cleanly
    await user.click(screen.getByTestId('profile-role-tab-fleet'));
    expect(profilePage).toHaveTextContent('ஃப்ளீட் உரிமையாளர் & மேலாளர்');
    await user.click(screen.getByTestId('profile-back-button'));
    expect(screen.getByTestId('global-header')).toBeInTheDocument();
  });
});
