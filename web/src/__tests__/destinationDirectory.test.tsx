import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { App } from '../App';
import {
  DESTINATION_DIRECTORY_100,
  QUICK_DESTINATION_TILES
} from '../data/destinationDirectory';
import { FakeMaxTrackDataSource } from './fakeDataSource';

describe('MAX TRACK 6-Tile Quick Destination Bar & 100+ Destination Directory (Tab 3)', () => {
  it('contains 6 quick tiles and 100+ unique destinations across Temples, Tourism, Airports, and Railway Stations', () => {
    expect(QUICK_DESTINATION_TILES).toHaveLength(6);
    expect(DESTINATION_DIRECTORY_100.length).toBeGreaterThanOrEqual(100);

    const uniqueIds = new Set(DESTINATION_DIRECTORY_100.map((d) => d.id));
    expect(uniqueIds.size).toBe(DESTINATION_DIRECTORY_100.length);

    expect(DESTINATION_DIRECTORY_100.filter((d) => d.category === 'TEMPLES').length).toBeGreaterThanOrEqual(40);
    expect(DESTINATION_DIRECTORY_100.filter((d) => d.category === 'TOURISM').length).toBeGreaterThanOrEqual(25);
    expect(DESTINATION_DIRECTORY_100.filter((d) => d.category === 'AIRPORTS').length).toBeGreaterThanOrEqual(7);
    expect(DESTINATION_DIRECTORY_100.filter((d) => d.category === 'RAILWAY').length).toBeGreaterThanOrEqual(15);
  });

  it('auto-fills Pickup/Drop with 1-line distance/time badge on Tiles 1-5 and navigates to Tab 3 on More + tile', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // 3x2 Quick Destination Grid renders on Tab 1 in Tamil default
    expect(screen.getByTestId('quick-dest-grid-6')).toBeInTheDocument();
    expect(screen.getByTestId('quick-tile-quick_madurai_airport')).toHaveTextContent('மதுரை ஏர்போர்ட்');
    expect(screen.getByTestId('quick-tile-quick_palani_temple')).toHaveTextContent('பழனி டெம்பிள்');
    expect(screen.getByTestId('quick-tile-quick_kodaikanal')).toHaveTextContent('கொடைக்கானல்');
    expect(screen.getByTestId('quick-tile-quick_sabarimala_temple')).toHaveTextContent('சபரிமலை டெம்பிள்');
    expect(screen.getByTestId('quick-tile-quick_tirupati_temple')).toHaveTextContent('திருப்பதி டெம்பிள்');
    expect(screen.getByTestId('quick-tile-quick_more')).toHaveTextContent('மேலும்');

    // Click Tile 5 (Tirupati Temple) -> auto-fills Drop & shows 1-line distance/time badge
    await user.click(screen.getByTestId('quick-tile-quick_tirupati_temple'));
    expect(screen.getByTestId('drop-input')).toHaveValue('Tirupati Balaji Temple');
    expect(screen.getByTestId('quick-dest-badge')).toHaveTextContent('425 கி.மீ');

    // Click Tile 6 (மேலும் / More +) -> directly navigates to Tab 3 ("Tour") 100+ Directory
    await user.click(screen.getByTestId('quick-tile-quick_more'));
    expect(screen.getByTestId('tour-packages-screen')).toBeInTheDocument();
    expect(screen.getByTestId('tour-directory-grid')).toBeInTheDocument();
    expect(screen.getByTestId('tour-directory-count')).toHaveTextContent(`${DESTINATION_DIRECTORY_100.length}`);

    // Filter by Railway Stations tab
    await user.click(screen.getByTestId('tour-cat-tab-railway'));
    expect(screen.getByTestId('tour-card-dest_madurai_jn')).toBeInTheDocument();
    expect(screen.queryByTestId('tour-card-tour_kodaikanal')).not.toBeInTheDocument();

    // Search across All destinations for "Ooty" and tap tile -> transfers directly into Tab 1 ("My Trip")
    await user.click(screen.getByTestId('tour-cat-tab-all'));
    await user.type(screen.getByTestId('tour-search-input'), 'Ooty');
    expect(screen.getByTestId('tour-card-dest_ooty')).toBeInTheDocument();

    await user.click(screen.getByTestId('tour-card-dest_ooty'));
    expect(screen.getByTestId('wizard-step-1')).toBeInTheDocument();
    expect(screen.getByTestId('pickup-input')).toHaveValue('Dindigul Bus Stand');
    expect(screen.getByTestId('drop-input')).toHaveValue('Ooty (Udhagamandalam)');
  });
});
