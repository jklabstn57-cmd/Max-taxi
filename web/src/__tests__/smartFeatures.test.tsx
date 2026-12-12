import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { App } from '../App';
import {
  adviseTripFare,
  generateFleetInsights,
  parseQuickBookPrompt
} from '../services/maxTrackAiService';
import { buildWhatsAppShareUrl, buildWhatsAppTripCardMessage } from '../utils/whatsappCard';
import { FakeMaxTrackDataSource } from './fakeDataSource';

describe('MAX TRACK 5 Smart AI, OpenStreetMap & WhatsApp Features', () => {
  it('parses Tamil & English AI Quick Book requests offline without API key and auto-fills BookCabView', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // Open collapsible AI Quick Book card
    await user.click(screen.getByTestId('ai-quick-book-toggle'));
    const aiInput = screen.getByTestId('ai-quick-book-input');
    await user.type(aiInput, 'நாளை காலை 6 மணிக்கு பழனிக்கு 7 சீட்டர் வேணும்');
    await user.click(screen.getByTestId('ai-quick-book-fill-btn'));

    await waitFor(() => {
      expect(screen.getByTestId('ai-quick-book-feedback')).toBeInTheDocument();
    });

    const dropInput = screen.getByTestId('drop-location-input') as HTMLInputElement;
    expect(dropInput.value).toBe('Palani Murugan Temple');

    // Direct service check for English airport prompt
    const parsedEn = await parseQuickBookPrompt('Madurai Airport tomorrow 5:30 AM 4 seater', 'en');
    expect(parsedEn.drop).toBe('Madurai Airport (IXM)');
    expect(parsedEn.tripType).toBe('AIRPORT');
    expect(parsedEn.time).toBe('05:30 AM');
    expect(parsedEn.vehicleCategory).toBe('SEATER_4');
  });

  it('computes AI Trip & Fare Advisor breakdown using live Firestore tariff plans and opens from Book & Tariff modal', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    const tariffs = fake.tariffs;

    const kodaikanal = await adviseTripFare(
      {
        pickup: 'Dindigul Bus Stand',
        drop: 'Kodaikanal Hill Station',
        tripMode: 'ROUND_TRIP',
        vehicleCategory: 'SEATER_7'
      },
      tariffs,
      'en'
    );
    expect(kodaikanal.distanceKm).toBe(192);
    expect(kodaikanal.driverBattaInr).toBeGreaterThan(0);
    expect(kodaikanal.estimatedTollPermitInr).toBeGreaterThan(0);
    expect(kodaikanal.totalEstimatedFareInr).toBe(
      kodaikanal.baseOrDistanceFareInr + kodaikanal.driverBattaInr + kodaikanal.estimatedTollPermitInr
    );

    render(<App dataSource={fake} startOnSplash={false} />);
    await user.click(screen.getByTestId('open-fare-advisor-button'));
    expect(await screen.findByTestId('fare-advisor-modal')).toBeInTheDocument();
    expect(await screen.findByTestId('fare-advisor-result')).toHaveTextContent('TOTAL ESTIMATE');
  });

  it('generates Owner Fleet & Revenue AI Business Insights in Fleet -> Reports', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    const vehicles = fake.vehicles;

    const insights = await generateFleetInsights(vehicles, fake.bookings, 'en');
    expect(insights.topEarners.length).toBeGreaterThan(0);
    expect(insights.idlePriorityCabs.length).toBeGreaterThan(0);
    expect(insights.actionRecommendations.length).toBeGreaterThan(0);

    render(<App dataSource={fake} startOnSplash={false} />);
    await user.click(screen.getByTestId('nav-tab-fleet'));
    await user.click(screen.getByTestId('fleet-section-reports'));
    expect(screen.getByTestId('fleet-ai-insights-card')).toBeInTheDocument();

    await user.click(screen.getByTestId('generate-ai-insights-btn'));
    expect(await screen.findByTestId('fleet-ai-insights-result')).toHaveTextContent('Top Earning Cabs');
  });

  it('generates bilingual WhatsApp Dispatch Card with OpenStreetMap live link from My Trips & Fleet Dispatch', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // Create a booking first
    await user.type(screen.getByTestId('drop-location-input'), 'Palani Murugan Temple');
    await user.type(screen.getByTestId('customer-name-input'), 'Karthikeyan R');
    await user.type(screen.getByTestId('customer-mobile-input'), '9842155443');
    await user.click(screen.getByTestId('book-cab-now-button'));
    const refCode = (await screen.findByTestId('confirmed-booking-ref')).textContent || '';

    // Open WhatsApp Card from My Trips
    await user.click(screen.getByText('VIEW MY TRIPS'));
    await user.click(screen.getByTestId(`trip-whatsapp-${refCode}`));
    expect(screen.getByTestId('whatsapp-dispatch-modal')).toBeInTheDocument();
    expect(screen.getByTestId('whatsapp-card-preview')).toHaveTextContent('https://www.openstreetmap.org/?mlat=');
    expect(screen.getByTestId('open-whatsapp-dispatch-link')).toHaveAttribute(
      'href',
      expect.stringContaining('https://wa.me/919842155443')
    );

    // Direct helper check for Tamil mode
    const createdBooking = fake.bookings.find((b) => b.bookingRef === refCode)!;
    const tamilMsg = buildWhatsAppTripCardMessage(createdBooking, fake.vehicles, 'TA');
    expect(tamilMsg).toContain('முன்பதிவு எண்');
    expect(tamilMsg).toContain('https://www.openstreetmap.org/?mlat=');
    expect(buildWhatsAppShareUrl(tamilMsg, '9842155443')).toContain('https://wa.me/919842155443');
  });

  it('renders OpenStreetMap Live GPS map container and recenter control in Live Track tab', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    await user.click(screen.getByTestId('nav-tab-track'));
    expect(screen.getByTestId('live-track-screen')).toBeInTheDocument();
    expect(screen.getByTestId('osm-live-map')).toBeInTheDocument();
    expect(screen.getByTestId('osm-recenter-button')).toBeInTheDocument();
  });
});
