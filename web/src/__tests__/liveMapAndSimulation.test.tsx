import { act, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { App } from '../App';
import {
  ESRI_SATELLITE_TILE_URL,
  OSM_STREET_TILE_URL
} from '../components/OsmLiveMap';
import {
  computeBearingDegrees,
  DINDIGUL_DEMO_RIDE_WAYPOINTS
} from '../utils/gpsTelemetryEngine';
import { FakeMaxTrackDataSource } from './fakeDataSource';

describe('Keyless OSM Street/Satellite Map, Rotating Cab & Demo Live Ride Simulation', () => {
  beforeEach(() => {
    window.localStorage.clear();
  });

  afterEach(() => {
    vi.useRealTimers();
    window.localStorage.clear();
  });

  it('uses keyless OSM Street & Esri Satellite tiles without any Carto API-key tile URLs', () => {
    expect(OSM_STREET_TILE_URL).toBe('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png');
    expect(ESRI_SATELLITE_TILE_URL).toBe(
      'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}'
    );
    expect(OSM_STREET_TILE_URL).not.toContain('cartocdn');
    expect(ESRI_SATELLITE_TILE_URL).not.toContain('cartocdn');
  });

  it('computes accurate compass bearings along Dindigul -> Palani waypoints', () => {
    // Dindigul Bus Stand (10.3673, 77.9803) to Malaikottai/Palani Rd (west-northwest ~275-305 deg)
    const wp0 = DINDIGUL_DEMO_RIDE_WAYPOINTS[0];
    const wp3 = DINDIGUL_DEMO_RIDE_WAYPOINTS[3];
    const bearing = computeBearingDegrees(wp0.latitude, wp0.longitude, wp3.latitude, wp3.longitude);
    expect(bearing).toBeGreaterThan(270);
    expect(bearing).toBeLessThan(330);

    // Northbound bearing check (~0 deg)
    expect(computeBearingDegrees(10.0, 77.9, 10.1, 77.9)).toBeCloseTo(0, 0);
    // Eastbound bearing check (~90 deg)
    expect(computeBearingDegrees(10.0, 77.9, 10.0, 78.0)).toBeCloseTo(90, 0);
  });

  it('toggles Street/Satellite layers and runs Demo Live Ride Simulation to move cab & increment GPS KM', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // Open Tab 2 (Live Track)
    await user.click(screen.getByTestId('nav-tab-track'));
    const mapRoot = screen.getByTestId('osm-live-map');
    expect(mapRoot).toHaveAttribute('data-map-layer', 'STREET');

    // Toggle Street <-> Satellite
    await user.click(screen.getByTestId('osm-layer-satellite-btn'));
    expect(mapRoot).toHaveAttribute('data-map-layer', 'SATELLITE');
    await user.click(screen.getByTestId('osm-layer-street-btn'));
    expect(mapRoot).toHaveAttribute('data-map-layer', 'STREET');

    // Start Demo Live Ride Simulation
    vi.useFakeTimers({ shouldAdvanceTime: true });
    await user.click(screen.getByTestId('demo-live-ride-toggle'));
    expect(screen.getByTestId('demo-live-ride-status')).toHaveTextContent('திண்டுக்கல் பஸ் ஸ்டாண்ட்');

    // Advance 3 simulation steps (4.5 seconds) -> moves cab toward Collectorate Bypass / Reddiyarchatram
    await act(async () => {
      await vi.advanceTimersByTimeAsync(4600);
    });

    expect(screen.getByTestId('demo-live-ride-status')).toHaveTextContent(/ஆட்சியர் அலுவலகம்|மலைக்கோட்டை|ரவுண்ட் ரோடு/);
    // Verify GPS odometer accumulated > 0 km from simulation fixes
    expect(screen.getByTestId('driver-gps-km-tile')).not.toHaveTextContent('+0.0 km');

    // Stop simulation cleanly
    await user.click(screen.getByTestId('demo-live-ride-toggle'));
    expect(screen.getByTestId('demo-live-ride-toggle')).toHaveTextContent('Demo Live Ride Simulation');
  });
});
