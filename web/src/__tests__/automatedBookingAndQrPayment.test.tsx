import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it } from 'vitest';
import { App } from '../App';
import {
  DEFAULT_OWNER_PAYMENT_CONFIG,
  resetPaymentMasterForTests,
  saveOwnerPaymentConfig
} from '../utils/ownerPaymentMaster';
import { FakeMaxTrackDataSource } from './fakeDataSource';

describe('MAX TRACK 99% Automated Digital Cab Booking & Owner QR Advance Payment', () => {
  beforeEach(() => {
    window.localStorage.clear();
    resetPaymentMasterForTests();
    saveOwnerPaymentConfig({ ...DEFAULT_OWNER_PAYMENT_CONFIG });
  });

  it('allows Owner to configure Advance % and upload Company QR in Fleet Tile 4 and syncs live to Tab 3 Tours', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // Open Tab 4 Fleet -> Tile 4 (Owner Master Control & Company QR Setup)
    await user.click(screen.getByTestId('nav-tab-fleet'));
    await user.click(screen.getByTestId('fleet-tile-fleet'));

    expect(screen.getByTestId('owner-payment-qr-master-card')).toBeInTheDocument();

    // Update Advance % to 30% via quick pill and update UPI ID
    await user.click(screen.getByTestId('owner-adv-pill-30'));
    const upiInput = screen.getByTestId('owner-upi-id-input');
    await user.clear(upiInput);
    await user.type(upiInput, 'maxtrack.dindigul@okicici');

    // Upload a sample Company QR PNG file
    const qrFile = new File(['mock-qr-png-bytes'], 'company-qr.png', { type: 'image/png' });
    const fileInput = screen.getByTestId('owner-qr-upload-input') as HTMLInputElement;
    await user.upload(fileInput, qrFile);

    await waitFor(() => {
      expect(screen.getByTestId('company-uploaded-qr-image')).toBeInTheDocument();
    });

    await user.click(screen.getByTestId('owner-payment-save-sync-btn'));
    expect(await screen.findByTestId('owner-payment-sync-banner')).toBeInTheDocument();

    // Switch to Tab 3 Tours -> verifies 30% Advance rule & Palani Advance label reflect live config
    await user.click(screen.getByTestId('nav-tab-tour'));
    expect(screen.getByTestId('tour-live-tariff-strip')).toHaveTextContent('30%');
    expect(screen.getByTestId('tour-advance-tour_palani')).toHaveTextContent('30%');
  });

  it('shows Company QR & 25% Advance breakdown in Tab 1 Step 3, accepts UTR + Paid toggle, and confirms booking with PAY:PAID tag', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // Step 1 -> Pick quick destination tile (Palani) and proceed
    await user.click(screen.getByTestId('quick-tile-quick_palani_temple'));
    await user.click(screen.getByTestId('wizard-step1-next'));
    expect(screen.getByTestId('wizard-step-2')).toBeInTheDocument();

    // Step 2 -> Proceed with selected active vehicle
    await user.click(screen.getByTestId('wizard-step2-next'));
    expect(screen.getByTestId('wizard-step-3')).toBeInTheDocument();

    // Step 3 -> Verify Advance & QR card
    expect(screen.getByTestId('step3-advance-qr-card')).toBeInTheDocument();
    expect(screen.getByTestId('merchant-qr-card')).toBeInTheDocument();
    expect(screen.getByTestId('step3-advance-status-badge')).toHaveTextContent('PAYMENT PENDING');

    const totalText = screen.getByTestId('summary-final-fare').textContent ?? '';
    const advText = screen.getByTestId('step3-advance-amount').textContent ?? '';
    const balText = screen.getByTestId('step3-balance-amount').textContent ?? '';
    expect(totalText.length).toBeGreaterThan(0);
    expect(advText.length).toBeGreaterThan(0);
    expect(balText.length).toBeGreaterThan(0);

    // Enter UTR and mark Advance Paid
    await user.type(screen.getByTestId('utr-ref-input'), '412890123456');
    await user.click(screen.getByTestId('mark-advance-paid-toggle'));
    expect(screen.getByTestId('step3-advance-status-badge')).toHaveTextContent('ADVANCE PAID ✔');

    // Complete 10-digit mobile & OTP verification
    await user.type(screen.getByTestId('wizard-name-input'), 'Karthik');
    await user.type(screen.getByTestId('wizard-mobile-input'), '9876543210');
    await user.click(screen.getByTestId('get-otp-btn'));

    const otpHint = screen.getByTestId('trial-otp-hint').textContent ?? '';
    const otpDigits = otpHint.replace(/\D/g, '').slice(-4);
    await user.type(screen.getByTestId('otp-code-input'), otpDigits);

    const confirmBtn = screen.getByTestId('confirm-booking-btn');
    expect(confirmBtn).toBeEnabled();
    await user.click(confirmBtn);

    expect(await screen.findByTestId('booking-confirmed-panel')).toBeInTheDocument();
    expect(screen.getByTestId('confirmed-payment-badge')).toHaveTextContent('ADVANCE PAID ✔');

    const latestBooking = fake.bookings[0];
    expect(latestBooking.notes).toContain('[PAY:PAID|ADV:');
    expect(latestBooking.notes).toContain('|UTR:412890123456]');
    expect(latestBooking.notes.length).toBeLessThan(300);
  });

  it('syncs PAYMENT PENDING status across Live Track, Fleet Dispatch & Invoice and flips to ADVANCE PAID ✔ when verified', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();

    const firstRef = await fake.createBooking({
      customerName: 'Sundar',
      customerMobile: '9842100999',
      pickupLocation: 'Dindigul Bus Stand',
      dropLocation: 'Madurai Airport (IXM)',
      tripType: 'AIRPORT',
      journeyDate: '2026-12-16',
      journeyDateEpochDay: 20803,
      pickupTime: '08:00 AM',
      passengerCount: 3,
      vehicleCategory: 'SEATER_4',
      estimatedDistanceKm: 136,
      estimatedFareInr: 3600,
      notes: 'Airport transfer [PAY:PEND|ADV:900]'
    });

    render(<App dataSource={fake} startOnSplash={false} />);

    // 1. Tab 2 Live Track -> displays PAYMENT PENDING & allows Quick Verify Advance
    await user.click(screen.getByTestId('nav-tab-track'));
    const hubBadge = await screen.findByTestId('live-hub-payment-badge');
    expect(hubBadge).toHaveTextContent('PAYMENT PENDING');

    // Open Digital Invoice while pending -> shows Advance & Balance lines
    await user.click(screen.getByTestId('live-digital-invoice-btn'));
    expect(screen.getByTestId('invoice-advance-line')).toHaveTextContent('PAYMENT PENDING');
    expect(screen.getByTestId('invoice-balance-line')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /close/i }));

    // Verify advance directly from Live Track hub
    await user.click(screen.getByTestId('live-hub-verify-advance-btn'));
    expect(screen.getByTestId('live-hub-payment-badge')).toHaveTextContent('ADVANCE PAID ✔');

    // Re-open Invoice -> shows ADVANCE PAID ✔
    await user.click(screen.getByTestId('live-digital-invoice-btn'));
    expect(screen.getByTestId('invoice-advance-line')).toHaveTextContent('ADVANCE PAID ✔');

    // 2. Verify Fleet Tile 1 Dispatch Queue shows payment badge for a second unpaid booking
    const secondRef = await fake.createBooking({
      customerName: 'Meena',
      customerMobile: '9789011223',
      pickupLocation: 'Dindigul Railway Jn',
      dropLocation: 'Palani Murugan Temple',
      tripType: 'OUTSTATION',
      journeyDate: '2026-12-17',
      journeyDateEpochDay: 20804,
      pickupTime: '09:30 AM',
      passengerCount: 4,
      vehicleCategory: 'SEATER_4',
      estimatedDistanceKm: 116,
      estimatedFareInr: 2800,
      notes: 'Temple trip [PAY:PEND|ADV:700]'
    });
    expect(secondRef).not.toBe(firstRef);

    await user.click(screen.getByTestId('nav-tab-fleet'));
    await user.click(screen.getByTestId('fleet-tile-mytrip'));
    const dispatchBadge = await screen.findByTestId(`dispatch-payment-badge-${secondRef}`);
    expect(dispatchBadge).toHaveTextContent('PAYMENT PENDING');

    await user.click(screen.getByTestId(`dispatch-verify-advance-${secondRef}`));
    expect(screen.getByTestId(`dispatch-payment-badge-${secondRef}`)).toHaveTextContent(
      'ADVANCE PAID ✔'
    );
  });
});
