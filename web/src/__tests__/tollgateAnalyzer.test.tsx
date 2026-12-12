import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { App } from '../App';
import { FakeMaxTrackDataSource } from './fakeDataSource';
import {
  analyzeRouteTollgates,
  DEFAULT_TOLLGATE_REMOTE_CONFIG,
  setActiveTollgateConfig
} from '../utils/tollgateAnalyzer';

describe('MAX TRACK Route Tollgate Analyzer (+10% Owner Buffer) & Owner Admin Remote Control', () => {
  beforeEach(() => {
    window.localStorage.clear();
    setActiveTollgateConfig(DEFAULT_TOLLGATE_REMOTE_CONFIG);
  });

  afterEach(() => {
    window.localStorage.clear();
    setActiveTollgateConfig(DEFAULT_TOLLGATE_REMOTE_CONFIG);
  });

  it('accurately detects NHAI corridors, plazas, Sedan vs SUV class rates, One-Way vs Round-Trip, and +10% buffer', () => {
    // Madurai Airport One-Way (1 plaza: Kodai Road NH-44, base ₹85 + 10% = ₹94)
    const maduraiSedanOw = analyzeRouteTollgates({
      pickup: 'Dindigul Bus Stand',
      drop: 'Madurai Airport (IXM)',
      routeMode: 'ONE_WAY',
      vehicleCategory: 'SEATER_4'
    });
    expect(maduraiSedanOw.autoIncluded).toBe(true);
    expect(maduraiSedanOw.plazaCount).toBe(1);
    expect(maduraiSedanOw.plazaNamesEn.some((n: string) => n.toLowerCase().includes('kodai'))).toBe(true);
    expect(maduraiSedanOw.baseTollInr).toBe(85);
    expect(maduraiSedanOw.bufferPercent).toBe(10);
    expect(maduraiSedanOw.bufferAmountInr).toBe(9); // Math.round(85 * 0.10) = 9
    expect(maduraiSedanOw.totalTollWithBufferInr).toBe(94);
    expect(maduraiSedanOw.lineItemLabelTa).toContain('டோல்கேட் கட்டணம்');
    expect(maduraiSedanOw.lineItemLabelTa).toContain('1 டோல் பிளாசா');
    expect(maduraiSedanOw.lineItemLabelTa).not.toContain('%');
    expect(maduraiSedanOw.lineItemLabelEn).not.toMatch(/buffer/i);

    // Madurai Airport Round-Trip -> 2 plazas & SUV 7S higher rate
    const maduraiSuvRt = analyzeRouteTollgates({
      pickup: 'Dindigul Bus Stand',
      drop: 'Madurai Airport (IXM)',
      routeMode: 'ROUND_TRIP',
      vehicleCategory: 'SEATER_7'
    });
    expect(maduraiSuvRt.plazaCount).toBe(2);
    expect(maduraiSuvRt.baseTollInr).toBeGreaterThan(maduraiSedanOw.baseTollInr);
    expect(maduraiSuvRt.totalTollWithBufferInr).toBe(
      maduraiSuvRt.baseTollInr + Math.round((maduraiSuvRt.baseTollInr * 10) / 100)
    );

    // Chennai NH-38/NH-45 (7 plazas OW / 14 plazas RT)
    const chennaiRt = analyzeRouteTollgates({
      pickup: 'Dindigul Bus Stand',
      drop: 'Chennai Central Station',
      routeMode: 'ROUND_TRIP',
      vehicleCategory: 'SEATER_4'
    });
    expect(chennaiRt.plazaCount).toBe(14);
    expect(chennaiRt.totalTollWithBufferInr).toBeGreaterThan(800);

    // Kodaikanal Ghat Road -> 0 NHAI toll plazas
    const kodai = analyzeRouteTollgates({
      pickup: 'Dindigul Bus Stand',
      drop: 'Kodaikanal Hill Station',
      routeMode: 'ROUND_TRIP',
      vehicleCategory: 'SEATER_4'
    });
    expect(kodai.plazaCount).toBe(0);
    expect(kodai.totalTollWithBufferInr).toBe(0);

    // Custom +20% owner buffer on ₹85 -> buffer ₹17 -> total ₹102
    const custom20 = analyzeRouteTollgates({
      pickup: 'Dindigul Bus Stand',
      drop: 'Madurai Airport (IXM)',
      routeMode: 'ONE_WAY',
      vehicleCategory: 'SEATER_4',
      config: { ...DEFAULT_TOLLGATE_REMOTE_CONFIG, tollBufferPercent: 20 }
    });
    expect(custom20.bufferPercent).toBe(20);
    expect(custom20.bufferAmountInr).toBe(17);
    expect(custom20.totalTollWithBufferInr).toBe(102);

    // Auto-include disabled -> ₹0
    const disabled = analyzeRouteTollgates({
      pickup: 'Dindigul Bus Stand',
      drop: 'Madurai Airport (IXM)',
      routeMode: 'ONE_WAY',
      vehicleCategory: 'SEATER_4',
      config: { ...DEFAULT_TOLLGATE_REMOTE_CONFIG, autoIncludeToll: false }
    });
    expect(disabled.autoIncluded).toBe(false);
    expect(disabled.totalTollWithBufferInr).toBe(0);
  });

  it('syncs Owner Admin Remote Control (Fleet Tile 4) buffer & corridor rate edits live across My Trip, Tour, AI Consultant & Invoices', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    await fake.createBooking({
      customerName: 'Karthik',
      customerMobile: '9876543210',
      pickupLocation: 'Dindigul Bus Stand',
      dropLocation: 'Madurai Airport (IXM)',
      tripType: 'AIRPORT',
      journeyDate: '2026-12-12',
      journeyDateEpochDay: 20799,
      pickupTime: '10:00 AM',
      passengerCount: 4,
      vehicleCategory: 'SEATER_4',
      estimatedDistanceKm: 70,
      estimatedFareInr: 1850,
      notes: 'Toll sync test trip'
    });
    render(<App dataSource={fake} startOnSplash={false} />);

    // 1. Check initial Madurai Airport toll in Tab 3 (Tour) -> 1 plaza, base ₹85 + 10% = ₹94
    await user.click(screen.getByTestId('nav-tab-tour'));
    const initialMaduraiToll = screen.getByTestId('tour-toll-tour_madurai_airport');
    expect(initialMaduraiToll).toHaveTextContent('₹94');

    // 2. Open Tab 4 (Fleet) -> Tile 4 (Fleet Tariff & Tollgate Remote Control)
    await user.click(screen.getByTestId('nav-tab-fleet'));
    await user.click(screen.getByTestId('fleet-tile-fleet'));

    expect(screen.getByTestId('tollgate-remote-control-card')).toBeInTheDocument();
    expect(screen.getByTestId('toll-corridor-rate-table')).toBeInTheDocument();

    // Update Toll Buffer Margin from 10% -> 20% and Madurai Airport Sedan OW toll from ₹85 -> ₹150
    const bufferInput = screen.getByTestId('tollgate-buffer-percent-input');
    const maduraiSedanInput = screen.getByTestId('toll-sedan-ow-input-corridor_madurai');

    await user.clear(bufferInput);
    await user.type(bufferInput, '20');
    await user.clear(maduraiSedanInput);
    await user.type(maduraiSedanInput, '150');

    // Click Save & Sync
    await user.click(screen.getByTestId('tollgate-save-sync-btn'));
    expect(await screen.findByTestId('tollgate-sync-banner')).toBeInTheDocument();

    // 3. Verify Tab 3 (Tour) immediately reflects ₹150 + 20% = ₹180 silently (no +20% / buffer text shown to customer)
    await user.click(screen.getByTestId('nav-tab-tour'));
    expect(screen.getByTestId('tour-toll-tour_madurai_airport')).toHaveTextContent('₹180');
    expect(screen.getByTestId('tour-toll-tour_madurai_airport')).not.toHaveTextContent('+20%');

    // 4. Verify Tab 1 (My Trip) hides Tollgate on Step 1 & Step 2, showing it ONLY on Step 3 Final Billing Summary
    await user.click(screen.getByTestId('nav-tab-book'));
    await user.click(screen.getByTestId('quick-tile-quick_madurai_airport'));
    expect(screen.queryByTestId('step1-toll-summary')).not.toBeInTheDocument();

    await user.click(screen.getByTestId('wizard-step1-next'));
    expect(screen.queryByTestId('car-toll-veh_tn57_01')).not.toBeInTheDocument();
    await user.click(screen.getByTestId('wizard-step2-next'));
    const step3Toll = screen.getByTestId('wizard-toll-line-item');
    expect(step3Toll).toHaveTextContent('டோல்கேட் கட்டணம்');
    expect(step3Toll).toHaveTextContent('₹180');
    expect(step3Toll).not.toHaveTextContent('+20%');

    // 5. Verify Invoice Modal inside Tab 2 (Live Track) displays the live-synced Tollgate Charge line item silently
    await user.click(screen.getByTestId('nav-tab-track'));
    await user.click(await screen.findByTestId('live-digital-invoice-btn'));
    const invoiceToll = await screen.findByTestId('invoice-toll-line');
    expect(invoiceToll).toBeInTheDocument();
    expect(invoiceToll).toHaveTextContent('டோல்கேட் கட்டணம்');
    expect(invoiceToll).toHaveTextContent('₹180');
    expect(invoiceToll).not.toHaveTextContent('+20%');
  });
});
