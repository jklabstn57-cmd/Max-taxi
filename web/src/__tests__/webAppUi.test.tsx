import { act, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { App } from '../App';
import { FakeMaxTrackDataSource } from './fakeDataSource';

async function completeWizardBooking(
  user: ReturnType<typeof userEvent.setup>,
  options: { drop?: string; name?: string; mobile?: string } = {}
): Promise<string> {
  if (options.drop) {
    const dropInput = screen.getByTestId('drop-input');
    await user.clear(dropInput);
    await user.type(dropInput, options.drop);
  }
  await user.click(screen.getByTestId('wizard-step1-next'));
  expect(screen.getByTestId('wizard-step-2')).toBeInTheDocument();

  await user.click(screen.getByTestId('wizard-step2-next'));
  expect(screen.getByTestId('wizard-step-3')).toBeInTheDocument();

  if (options.name) {
    await user.type(screen.getByTestId('wizard-name-input'), options.name);
  }
  await user.type(screen.getByTestId('wizard-mobile-input'), options.mobile ?? '9842188999');

  // Confirm button stays disabled until OTP is verified
  expect(screen.getByTestId('confirm-booking-btn')).toBeDisabled();

  await user.click(screen.getByTestId('get-otp-btn'));
  const hintText = screen.getByTestId('trial-otp-hint').textContent ?? '';
  const otpDigits = hintText.replace(/\D/g, '').slice(-4);
  expect(otpDigits).toHaveLength(4);

  await user.type(screen.getByTestId('otp-code-input'), otpDigits);
  expect(screen.getByTestId('otp-verified-badge')).toBeInTheDocument();
  expect(screen.getByTestId('confirm-booking-btn')).not.toBeDisabled();

  await user.click(screen.getByTestId('confirm-booking-btn'));
  const refNode = await screen.findByTestId('confirmed-booking-ref');
  return refNode.textContent ?? '';
}

describe('MAX TRACK Web App End-to-End UI Tests', () => {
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

  it('switches Tamil and English live across modules and opens 4-role Profiles modal', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    expect(screen.getByTestId('header-location')).toHaveTextContent('DINDIGUL');
    await user.click(screen.getByTestId('header-language-toggle'));
    expect(screen.getByTestId('header-location')).toHaveTextContent('திண்டுக்கல்');
    expect(screen.getByTestId('nav-tab-book')).toHaveTextContent('என் பயணம்');
    expect(screen.getByTestId('nav-tab-tour')).toHaveTextContent('சுற்றுலா');

    await user.click(screen.getByTestId('header-language-toggle'));
    expect(screen.getByTestId('header-location')).toHaveTextContent('DINDIGUL');

    await user.click(screen.getByTestId('header-profile-button'));
    expect(screen.getByTestId('user-profiles-dialog')).toBeInTheDocument();
    await user.click(screen.getByTestId('profile-role-tab-owner'));
    const nameInput = screen.getByTestId('profile-name-input');
    await user.clear(nameInput);
    await user.type(nameInput, 'Dindigul Managing Director');
    await user.click(screen.getByTestId('profile-save-button'));
    expect(await screen.findByText(/profile saved to firestore/i)).toBeInTheDocument();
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
    await user.click(screen.getByText('VIEW MY TRIPS'));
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

  it('handles genuine Browser Geolocation fix, GPS permission denied error, offline banner, Firestore error, and PWA beforeinstallprompt', async () => {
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

    const promptSpy = vi.fn().mockResolvedValue(undefined);
    const installEvt = Object.assign(new Event('beforeinstallprompt'), {
      platforms: ['web'],
      prompt: promptSpy,
      userChoice: Promise.resolve({ outcome: 'accepted', platform: 'web' })
    });
    act(() => {
      window.dispatchEvent(installEvt);
    });

    await user.click(screen.getByTestId('header-install-button'));
    expect(promptSpy).toHaveBeenCalledTimes(1);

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
    expect(screen.getByTestId('selected-vehicle-gps-badge')).toHaveTextContent('GPS LIVE');

    await user.click(screen.getByTestId('stop-browser-gps-button'));
    expect(clearMock).toHaveBeenCalledWith(42);
  });

  it('shows manual Chrome install instructions when beforeinstallprompt is unavailable', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    await user.click(screen.getByTestId('header-install-button'));
    expect(screen.getByTestId('install-guide-modal')).toBeInTheDocument();
    expect(screen.getByText(/Chrome menu/i)).toBeInTheDocument();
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

  it('verifies Android parity features: swap route, Driver Duty modal, Invoice breakdown, Reports ledger, and 5-clause Terms', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // Swap pickup & drop locations on Page 1
    const pickupInput = screen.getByTestId('pickup-input') as HTMLInputElement;
    const dropInput = screen.getByTestId('drop-input') as HTMLInputElement;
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
    await user.click(screen.getByText('DISPATCH QUEUE'));
    await user.click(screen.getByTestId('fleet-tile-mytrip'));

    await user.click(screen.getByTestId('fleet-section-reports'));
    await user.click(screen.getByTestId(`ledger-booking-${refText}`));
    expect(screen.getByTestId('invoice-fare-breakdown')).toHaveTextContent('Base & Distance');
    expect(screen.getByTestId('invoice-fare-breakdown')).toHaveTextContent('TOTAL PAYABLE');
    await user.click(screen.getByTestId('invoice-close-button'));

    await user.click(screen.getByTestId('header-menu-button'));
    expect(screen.getByTestId('drawer-driver-duty-card')).toBeInTheDocument();
    await user.click(screen.getByTestId('drawer-duty-btn'));
    expect(screen.getByTestId('driver-duty-modal')).toBeInTheDocument();
    await user.click(screen.getByTestId('driver-duty-close-button'));

    await user.click(screen.getByTestId('header-menu-button'));
    await user.click(screen.getByTestId('drawer-terms-btn'));
    expect(screen.getByTestId('terms-modal')).toHaveTextContent('5. Safety & GPS');
    await user.click(screen.getByText('UNDERSTOOD'));
  });
});
