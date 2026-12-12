import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { App } from '../App';
import { defaultVehicleListObjects, PHASE1_TRIAL_WORKSPACE_ID } from '../data/seedData';
import { FakeMaxTrackDataSource } from './fakeDataSource';
import {
  applyGpsFixToTelemetry,
  formatRadarBadgeText,
  formatStoppageDescription,
  resetDailyShiftRecord,
  startDriverShiftRecord,
  updateManualClosingOdometerRecord,
  verifyShiftAuditRecord
} from '../utils/gpsTelemetryEngine';

describe('Zero-Hardware-Cost GPS Odometer, Speed, Moving Time & Stoppage Telemetry Engine', () => {
  beforeEach(() => {
    window.localStorage.clear();
  });

  afterEach(() => {
    window.localStorage.clear();
  });

  it('accumulates GPS distance over Morning Odometer, tracks >3 km/h moving time, logs <=3 km/h Oddanchatram stoppage, and detects discrepancy', () => {
    const vehicles = defaultVehicleListObjects(PHASE1_TRIAL_WORKSPACE_ID);
    const cab = { ...vehicles[1], latitude: 10.3673, longitude: 77.9803 }; // Dindigul Bus Stand
    const t0 = new Date('2026-12-12T08:00:00Z').getTime();

    // 1. Driver enters Morning Odometer 45210 km and starts shift
    let tel = startDriverShiftRecord(undefined, cab, 45210, t0);
    expect(tel.shiftActive).toBe(true);
    expect(tel.morningOdometerKm).toBe(45210);
    expect(tel.liveCurrentOdometerKm).toBe(45210);

    // 2. Vehicle drives 30 mins to Oddanchatram at 62 km/h (> 3 km/h => MOVING)
    const t1 = t0 + 30 * 60 * 1000;
    tel = applyGpsFixToTelemetry(tel, {
      latitude: 10.4833,
      longitude: 77.7500,
      speedKmh: 62,
      timestampMillis: t1
    });
    expect(tel.motionState).toBe('MOVING');
    expect(tel.currentSpeedKmh).toBe(62);
    expect(tel.movingSeconds).toBe(1800);
    expect(tel.gpsDistanceKm).toBeGreaterThan(25);
    expect(tel.liveCurrentOdometerKm).toBeCloseTo(45210 + tel.gpsDistanceKm, 1);
    expect(formatRadarBadgeText(tel, false)).toBe('MOVING (62 km/h)');
    expect(formatRadarBadgeText(tel, true)).toBe('ஓடுகிறது (62 km/h)');

    // 3. Vehicle parks near Oddanchatram (speed 0 km/h <= 3 km/h) for 18 mins
    const t2 = t1 + 18 * 60 * 1000;
    tel = applyGpsFixToTelemetry(tel, {
      latitude: 10.4833,
      longitude: 77.7500,
      speedKmh: 0,
      timestampMillis: t2
    });
    expect(tel.motionState).toBe('IDLE_PARKED');
    expect(tel.stoppageSeconds).toBe(1080);
    const stopLog = tel.logs.find((l) => l.type === 'STOPPAGE');
    expect(stopLog).toBeDefined();
    expect(formatStoppageDescription(stopLog!, false)).toBe('Parked 18 mins near Oddanchatram');
    expect(formatStoppageDescription(stopLog!, true)).toBe('ஒட்டன்சத்திரம் அருகே 18 நிமிடம் நின்றது');
    expect(formatRadarBadgeText(tel, false)).toContain('IDLE / PARKED (18m @ Oddanchatram)');

    // 4. Owner audits manual closing odometer with a +22 km discrepancy (> 5 km tolerance)
    const inflatedClosing = Math.round(tel.liveCurrentOdometerKm) + 22;
    tel = updateManualClosingOdometerRecord(tel, inflatedClosing);
    expect(tel.auditStatus).toBe('DISCREPANCY_FLAGGED');
    expect(Math.abs(tel.discrepancyKm)).toBeGreaterThan(20);

    // 5. Owner verifies shift audit & resets daily shift
    tel = verifyShiftAuditRecord(tel, t2 + 60000);
    expect(tel.auditStatus).toBe('VERIFIED');
    const reset = resetDailyShiftRecord(cab, tel.morningOdometerKm, t2 + 120000);
    expect(reset.gpsDistanceKm).toBe(0);
    expect(reset.movingSeconds).toBe(0);
    expect(reset.stoppageSeconds).toBe(0);
    expect(reset.logs.length).toBe(0);
  });

  it('renders Morning Odometer Console in Tab 2, 20-Cab Live Telemetry Radar in Fleet Tile 2, and Odometer Audit Controls in Fleet Tile 5', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // 1. Open Tab 2 (Live Track) and start shift with Morning Odometer = 45210 km
    await user.click(screen.getByTestId('nav-tab-track'));
    expect(screen.getByTestId('driver-morning-odometer-card')).toBeInTheDocument();

    const odoInput = screen.getByTestId('morning-odometer-input');
    await user.clear(odoInput);
    await user.type(odoInput, '45210');
    await user.click(screen.getByTestId('start-shift-gps-btn'));

    expect(screen.getByTestId('live-odometer-equation')).toHaveTextContent('45,210');
    expect(screen.getByTestId('driver-live-odometer-value')).toHaveTextContent('45,210.0');

    // 2. Open Tab 4 (Fleet) -> Tile 2 (Live Track 20-Cab Fleet Radar)
    await user.click(screen.getByTestId('nav-tab-fleet'));
    await user.click(screen.getByTestId('fleet-tile-livetrack'));
    expect(screen.getByTestId('fleet-radar-20-cabs')).toBeInTheDocument();
    expect(screen.getByTestId('radar-cab-row-veh_tn57_02')).toBeInTheDocument();
    expect(screen.getByTestId('radar-badge-veh_tn57_02')).toBeInTheDocument();
    expect(screen.getByTestId('radar-gps-km-veh_tn57_02')).toBeInTheDocument();

    // 3. Return to 9-Tile Grid -> Open Tile 5 (Taxi A-to-Z Vehicle Master & Odometer Audit)
    await user.click(screen.getByTestId('fleet-command-back-btn'));
    await user.click(screen.getByTestId('fleet-tile-taxi'));

    expect(screen.getByTestId('taxi-audit-section-veh_tn57_02')).toBeInTheDocument();
    expect(screen.getByTestId('audit-morning-odo-veh_tn57_02')).toHaveTextContent('45,210 km');
    expect(screen.getByTestId('taxi-stoppage-log-veh_tn57_02')).toBeInTheDocument();

    // Test Discrepancy Detection: enter closing odometer 45290 when GPS KM is 0 -> flags discrepancy
    const closingInput = screen.getByTestId('audit-closing-odo-input-veh_tn57_02');
    await user.clear(closingInput);
    await user.type(closingInput, '45290');
    await user.click(screen.getByTestId('audit-check-discrepancy-btn-veh_tn57_02'));
    expect(screen.getByTestId('audit-status-badge-veh_tn57_02')).toHaveTextContent(/FLAGGED|முரண்பாடு/i);
    expect(screen.getByTestId('audit-discrepancy-banner-veh_tn57_02')).toBeInTheDocument();

    // Test Owner Verify
    await user.click(screen.getByTestId('audit-verify-btn-veh_tn57_02'));
    expect(screen.getByTestId('audit-status-badge-veh_tn57_02')).toHaveTextContent(/VERIFIED|சரிபார்க்கப்பட்டது/i);

    // Test Owner Reset Daily Shift
    await user.click(screen.getByTestId('audit-reset-btn-veh_tn57_02'));
    expect(screen.getByTestId('audit-gps-km-veh_tn57_02')).toHaveTextContent('+0.0 km');
  });
});
