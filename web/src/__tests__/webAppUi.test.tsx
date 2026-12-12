import { act, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import { App } from '../App';
import { FakeMaxTrackDataSource } from './fakeDataSource';

describe('MAX TRACK Web App End-to-End UI Tests', () => {
  it('opens directly from Splash to Home with zero login screen and navigates all 5 modules', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={true} splashDurationMs={0} />);

    // Branded Splash with MAX TRACK & secondary JK LABS TN57
    expect(screen.getByTestId('splash-screen')).toBeInTheDocument();
    expect(screen.getByText('JK LABS TN57')).toBeInTheDocument();

    // Tap splash -> enters Home directly without login / OTP / Google Sign-In
    await user.click(screen.getByTestId('splash-screen'));
    expect(screen.getByTestId('global-header')).toBeInTheDocument();
    expect(screen.queryByText(/sign in with google/i)).not.toBeInTheDocument();
    expect(screen.queryByText(/enter otp/i)).not.toBeInTheDocument();

    // All 5 primary navigation tabs render and switch without full reload
    await user.click(screen.getByTestId('nav-tab-trips'));
    expect(screen.getByTestId('my-trips-screen')).toBeInTheDocument();

    await user.click(screen.getByTestId('nav-tab-track'));
    expect(screen.getByTestId('live-track-screen')).toBeInTheDocument();
    expect(screen.getByTestId('gps-no-fix-notice')).toBeInTheDocument();

    await user.click(screen.getByTestId('nav-tab-contact'));
    expect(screen.getByTestId('contact-screen')).toBeInTheDocument();
    expect(screen.getByTestId('contact-call-landline')).toHaveAttribute('href', 'tel:04512888777');
    expect(screen.getByTestId('contact-call-mobile-1')).toHaveAttribute('href', 'tel:7094888777');
    expect(screen.getByTestId('contact-call-mobile-2')).toHaveAttribute('href', 'tel:7603883344');

    await user.click(screen.getByTestId('nav-tab-fleet'));
    expect(screen.getByTestId('fleet-dashboard-screen')).toBeInTheDocument();
  });

  it('switches Tamil and English live across modules and opens 4-role Profiles modal', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    expect(screen.getByTestId('header-location')).toHaveTextContent('DINDIGUL');
    await user.click(screen.getByTestId('header-language-toggle'));
    expect(screen.getByTestId('header-location')).toHaveTextContent('திண்டுக்கல்');
    expect(screen.getByTestId('nav-tab-book')).toHaveTextContent('முன்பதிவு');

    await user.click(screen.getByTestId('header-language-toggle'));
    expect(screen.getByTestId('header-location')).toHaveTextContent('DINDIGUL');

    // Open 4-role Profiles from Home header avatar
    await user.click(screen.getByTestId('header-profile-button'));
    expect(screen.getByTestId('user-profiles-dialog')).toBeInTheDocument();
    expect(screen.getByTestId('profile-role-tab-customer')).toBeInTheDocument();
    expect(screen.getByTestId('profile-role-tab-driver')).toBeInTheDocument();
    expect(screen.getByTestId('profile-role-tab-manager')).toBeInTheDocument();
    expect(screen.getByTestId('profile-role-tab-owner')).toBeInTheDocument();

    await user.click(screen.getByTestId('profile-role-tab-owner'));
    const nameInput = screen.getByTestId('profile-name-input');
    await user.clear(nameInput);
    await user.type(nameInput, 'Dindigul Managing Director');
    await user.click(screen.getByTestId('profile-save-button'));
    expect(await screen.findByText(/profile saved to firestore/i)).toBeInTheDocument();
  });

  it('validates invalid booking then creates real booking synced into My Trips, Invoice, and Fleet Dispatch', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // Negative: submit with empty drop/name/mobile
    await user.click(screen.getByTestId('book-cab-now-button'));
    expect(screen.getByTestId('booking-validation-error')).toBeInTheDocument();

    // Positive: enter valid booking details
    await user.type(screen.getByTestId('drop-location-input'), 'Madurai Airport (IXM)');
    await user.type(screen.getByTestId('customer-name-input'), 'Selvamani K');
    await user.type(screen.getByTestId('customer-mobile-input'), '9842188999');
    await user.click(screen.getByTestId('book-cab-now-button'));

    const refNode = await screen.findByTestId('confirmed-booking-ref');
    const createdRef = refNode.textContent || '';
    expect(createdRef).toMatch(/^MT-DGL-\d{4}$/);

    // Navigate to My Trips -> real synced booking appears with Invoice modal
    await user.click(screen.getByText('VIEW MY TRIPS'));
    expect(screen.getByTestId(`trip-card-${createdRef}`)).toBeInTheDocument();
    await user.click(screen.getByTestId(`trip-invoice-${createdRef}`));
    expect(screen.getByTestId('invoice-modal')).toBeInTheDocument();
    expect(screen.getByTestId('invoice-print-button')).toBeInTheDocument();
    await user.click(screen.getByLabelText('Close invoice'));

    // Navigate to Fleet Dispatch -> same booking is queued live
    await user.click(screen.getByTestId('nav-tab-fleet'));
    expect(screen.getByTestId(`dispatch-card-${createdRef}`)).toBeInTheDocument();
  });

  it('verifies 20 initial TN57 vehicles and Fleet Expansion default toggles (Own ON, Partner OFF, Independent OFF)', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    await user.click(screen.getByTestId('nav-tab-fleet'));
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

    // Simulate Chrome beforeinstallprompt event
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

    // Network interruption: offline -> banner appears; online -> clears
    act(() => {
      window.dispatchEvent(new Event('offline'));
    });
    expect(screen.getByTestId('offline-banner')).toBeInTheDocument();
    act(() => {
      window.dispatchEvent(new Event('online'));
    });
    expect(screen.queryByTestId('offline-banner')).not.toBeInTheDocument();

    // Error handling: Firestore sync error surfaces dismissible alert banner
    act(() => {
      fake.emitSimulatedError('Temporary network timeout');
    });
    expect(screen.getByTestId('firestore-error-banner')).toHaveTextContent('Temporary network timeout');

    // Genuine browser geolocation fix updates vehicle coordinates to GPS LIVE
    await user.click(screen.getByTestId('nav-tab-track'));
    await user.click(screen.getByTestId('start-browser-gps-button'));
    expect(watchMock).toHaveBeenCalled();
    expect(await screen.findByTestId('browser-gps-live-fix')).toHaveTextContent('10.37150');
    expect(screen.getByTestId('selected-vehicle-gps-badge')).toHaveTextContent('GPS LIVE');

    // Stop GPS stream clears watch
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
    expect(screen.queryByText(/installed standalone app mode/i)).not.toBeInTheDocument();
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

  it('verifies Android parity features: swap route, Driver Duty modal, Invoice breakdown, Reports ledger, Contact office map, and 5-clause Terms', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // Swap pickup & drop locations
    const pickupInput = screen.getByTestId('pickup-location-input') as HTMLInputElement;
    const dropInput = screen.getByTestId('drop-location-input') as HTMLInputElement;
    await user.type(dropInput, 'Palani Murugan Temple');
    expect(pickupInput.value).toBe('Dindigul Bus Stand');
    await user.click(screen.getByTestId('swap-locations-button'));
    expect(pickupInput.value).toBe('Palani Murugan Temple');
    expect(dropInput.value).toBe('Dindigul Bus Stand');

    // Create a booking and verify Invoice breakdown + Fleet Reports Ledger
    await user.type(screen.getByTestId('customer-name-input'), 'Muthuvel P');
    await user.type(screen.getByTestId('customer-mobile-input'), '9842177665');
    await user.click(screen.getByTestId('book-cab-now-button'));
    const refText = (await screen.findByTestId('confirmed-booking-ref')).textContent || '';
    await user.click(screen.getByText('DISPATCH QUEUE'));

    // Reports tab -> clickable Bookings Ledger opens Invoice with fare breakdown
    await user.click(screen.getByTestId('fleet-section-reports'));
    await user.click(screen.getByTestId(`ledger-booking-${refText}`));
    expect(screen.getByTestId('invoice-fare-breakdown')).toHaveTextContent('Base & Distance Charge');
    expect(screen.getByTestId('invoice-fare-breakdown')).toHaveTextContent('TOTAL PAYABLE');
    await user.click(screen.getByTestId('invoice-close-button'));

    // Side Drawer -> inline duty card + Driver Duty Manager Modal + 5-clause Terms
    await user.click(screen.getByTestId('header-menu-button'));
    expect(screen.getByTestId('drawer-driver-duty-card')).toBeInTheDocument();
    await user.click(screen.getByTestId('drawer-duty-btn'));
    expect(screen.getByTestId('driver-duty-modal')).toBeInTheDocument();
    await user.click(screen.getByTestId('driver-duty-close-button'));

    await user.click(screen.getByTestId('header-menu-button'));
    await user.click(screen.getByTestId('drawer-terms-btn'));
    expect(screen.getByTestId('terms-modal')).toHaveTextContent('5. Safety & GPS');
    await user.click(screen.getByText('UNDERSTOOD'));

    // Contact -> LIVE 24x7 badge & stylized Office Map Card
    await user.click(screen.getByTestId('nav-tab-contact'));
    expect(screen.getByTestId('contact-office-map-card')).toBeInTheDocument();
    expect(screen.getByText('LIVE 24x7')).toBeInTheDocument();
  });
});
