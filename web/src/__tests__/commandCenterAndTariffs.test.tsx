import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { App } from '../App';
import { FakeMaxTrackDataSource } from './fakeDataSource';

describe('MAX TRACK 4-Tab Nav, 9-Tile Owner Command Center & Live Dynamic Tariff Sync', () => {
  it('renders 4-Tab Bottom Nav (My Trip, Live Track, Tour, Fleet) and opens all 9 Fleet Command Center tiles cleanly', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // Verify 4-Tab Bottom Navigation defaults to Tamil
    expect(screen.getByTestId('nav-tab-book')).toHaveTextContent('என் பயணம்');
    expect(screen.getByTestId('nav-tab-track')).toHaveTextContent('நேரடி GPS');
    expect(screen.getByTestId('nav-tab-tour')).toHaveTextContent('சுற்றுலா');
    expect(screen.getByTestId('nav-tab-fleet')).toHaveTextContent('வாகனங்கள்');
    expect(screen.queryByTestId('nav-tab-contact')).not.toBeInTheDocument();
    expect(screen.queryByTestId('nav-tab-trips')).not.toBeInTheDocument();

    // Switch to English via circular header toggle and verify English 4-Tab labels
    await user.click(screen.getByTestId('header-language-toggle'));
    expect(screen.getByTestId('nav-tab-book')).toHaveTextContent(/MY TRIP/i);
    expect(screen.getByTestId('nav-tab-track')).toHaveTextContent(/LIVE TRACK/i);
    expect(screen.getByTestId('nav-tab-tour')).toHaveTextContent(/TOUR/i);
    expect(screen.getByTestId('nav-tab-fleet')).toHaveTextContent(/FLEET/i);

    // Open Tab 4 Fleet -> 9-Tile 3x3 Grid
    await user.click(screen.getByTestId('nav-tab-fleet'));
    expect(screen.getByTestId('fleet-command-grid-9')).toBeInTheDocument();

    const tileChecks: Array<{ tileTestId: string; panelTestId: string }> = [
      { tileTestId: 'fleet-tile-mytrip', panelTestId: 'tile-panel-mytrip' },
      { tileTestId: 'fleet-tile-livetrack', panelTestId: 'tile-panel-livetrack' },
      { tileTestId: 'fleet-tile-tour', panelTestId: 'tile-panel-tour' },
      { tileTestId: 'fleet-tile-fleet', panelTestId: 'tile-panel-fleet' },
      { tileTestId: 'fleet-tile-taxi', panelTestId: 'tile-panel-taxi' },
      { tileTestId: 'fleet-tile-driver', panelTestId: 'tile-panel-driver' },
      { tileTestId: 'fleet-tile-accounts', panelTestId: 'tile-panel-accounts' },
      { tileTestId: 'fleet-tile-documents', panelTestId: 'tile-panel-documents' },
      { tileTestId: 'fleet-tile-customers', panelTestId: 'tile-panel-customers' }
    ];

    for (const check of tileChecks) {
      await user.click(screen.getByTestId(check.tileTestId));
      expect(screen.getByTestId(check.panelTestId)).toBeInTheDocument();
      await user.click(screen.getByTestId('fleet-command-back-btn'));
      expect(screen.getByTestId('fleet-command-grid-9')).toBeInTheDocument();
    }
  });

  it('propagates Owner Tariff Master Save & Sync live to Tab 3 Tour Packages, Tab 1 Booking Estimator, and Trip Invoices', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // 1. Check initial Kodaikanal Sedan Tour Package price in Tab 3 (Tour)
    await user.click(screen.getByTestId('nav-tab-tour'));
    const initialKodaiPrice = screen.getByTestId('tour-price-tour_kodaikanal').textContent ?? '';
    // Default Sedan: Base 250 + 192*14 (2688) + Batta 400 + Hill 350 = 3688 -> rounded to 10 => ₹3,690
    expect(initialKodaiPrice).toContain('3,690');

    // 2. Open Tab 4 Fleet -> Tile 4 (Fleet: 20-Car Slots & Dynamic Owner Tariff Master)
    await user.click(screen.getByTestId('nav-tab-fleet'));
    await user.click(screen.getByTestId('fleet-tile-fleet'));

    // Verify Slot 01 through Slot 20 are rendered
    expect(screen.getByTestId('fleet-slot-01')).toBeInTheDocument();
    expect(screen.getByTestId('fleet-slot-20')).toBeInTheDocument();

    // Update Sedan Base Fare, Outstation Per-KM, Driver Batta & Hill Charge
    const baseInput = screen.getByTestId('tariff-master-base-fare');
    const outKmInput = screen.getByTestId('tariff-master-outstation-km');
    const battaInput = screen.getByTestId('tariff-master-batta');
    const hillInput = screen.getByTestId('tariff-master-hill');

    await user.clear(baseInput);
    await user.type(baseInput, '500');
    await user.clear(outKmInput);
    await user.type(outKmInput, '24');
    await user.clear(battaInput);
    await user.type(battaInput, '700');
    await user.clear(hillInput);
    await user.type(hillInput, '900');

    await user.click(screen.getByTestId('tariff-master-save-sync-btn'));
    expect(await screen.findByTestId('tariff-master-sync-banner')).toBeInTheDocument();

    // 3. Return to Tab 3 (Tour) -> Kodaikanal Sedan package MUST immediately reflect new live formula:
    // Base 500 + 192*24 (4608) + Batta 700 + Hill 900 = 6708 -> rounded to 10 => ₹6,710
    await user.click(screen.getByTestId('nav-tab-tour'));
    await waitFor(() => {
      expect(screen.getByTestId('tour-price-tour_kodaikanal')).toHaveTextContent('6,710');
    });

    // Click "BOOK THIS TOUR" -> loads Tab 1 ("My Trip") pre-filled with Kodaikanal Hill Station
    await user.click(screen.getByTestId('tour-book-btn-tour_kodaikanal'));
    expect(screen.getByTestId('wizard-step-1')).toBeInTheDocument();
    expect(screen.getByTestId('drop-input')).toHaveValue('Kodaikanal Hill Station');

    // Create a Sedan Outstation booking and verify Tab 2 Live Track Digital Invoice shows live per-km rate (₹24/km)
    await fake.createBooking({
      customerName: 'Arun Kumar',
      customerMobile: '9842111222',
      pickupLocation: 'Dindigul Bus Stand',
      dropLocation: 'Kodaikanal Hill Station',
      tripType: 'OUTSTATION',
      journeyDate: '2026-12-15',
      journeyDateEpochDay: 20802,
      pickupTime: '06:00 AM',
      passengerCount: 4,
      vehicleCategory: 'SEATER_4',
      estimatedDistanceKm: 192,
      estimatedFareInr: 6710,
      notes: 'Kodaikanal family tour'
    });
    await user.click(screen.getByTestId('nav-tab-track'));
    await user.click(await screen.findByTestId('live-digital-invoice-btn'));
    expect(screen.getByTestId('invoice-fare-breakdown')).toHaveTextContent('₹24/km');
  });

  it('tracks live Net Profit in Tile 7 Accounts when logging Diesel expenses and settles Corporate credit in Tile 9 Customers', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // Tile 7: Accounts
    await user.click(screen.getByTestId('nav-tab-fleet'));
    await user.click(screen.getByTestId('fleet-tile-accounts'));
    const beforeExp = screen.getByTestId('accounts-expenses-value').textContent ?? '';
    await user.click(screen.getByTestId('accounts-add-expense-toggle'));
    await user.type(screen.getByTestId('accounts-expense-desc'), 'Dindigul Bypass Diesel');
    await user.type(screen.getByTestId('accounts-expense-amount'), '2000');
    await user.click(screen.getByTestId('accounts-expense-submit'));
    expect(screen.getByTestId('accounts-expenses-value').textContent).not.toBe(beforeExp);

    // Tile 9: Corporate Credit Settlement
    await user.click(screen.getByTestId('fleet-command-back-btn'));
    await user.click(screen.getByTestId('fleet-tile-customers'));
    const corpCard = screen.getByTestId('corporate-card-corp_1');
    expect(corpCard).toHaveTextContent('14,200');
    await user.click(screen.getByTestId('corporate-pay-corp_1'));
    expect(corpCard).toHaveTextContent('12,200');
  });
});
