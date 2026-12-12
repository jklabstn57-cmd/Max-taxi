import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { App } from '../App';
import {
  adviseTripFare,
  generateFleetInsights,
  parseQuickBookPrompt
} from '../services/maxTrackAiService';
import { evaluateFleetSlotAvailability } from '../utils/slotAvailability';
import { buildWhatsAppShareUrl, buildWhatsAppTripCardMessage } from '../utils/whatsappCard';
import { currentEpochDay } from '../types/maxtrack';
import { FakeMaxTrackDataSource } from './fakeDataSource';

describe('MAX TRACK Smart AI Concierge, Real-Time Slot Engine, AC/Non-AC & OpenStreetMap Features', () => {
  it('parses conversational Tamil 5-pax Palani round-trip query, filters out 4-seaters, and dynamically toggles AC / Non-AC fare', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // Extra "AI-யிடம் / கேள்" strip and floating chips must NOT exist inside the Route Card
    expect(screen.queryByTestId('ai-sample-tamil-btn')).not.toBeInTheDocument();
    expect(screen.queryByTestId('route-ai-strip')).not.toBeInTheDocument();
    expect(screen.queryByTestId('ai-concierge-input')).not.toBeInTheDocument();

    // Speak conversational Tamil 5-pax Palani round-trip query via integrated Drop Mic button (🎤)
    class MockSpeechRecognition {
      lang = 'ta-IN';
      interimResults = false;
      maxAlternatives = 1;
      onresult: ((ev: { results: Array<Array<{ transcript: string }>> }) => void) | null = null;
      onerror: (() => void) | null = null;
      onend: (() => void) | null = null;
      start() {
        this.onresult?.({
          results: [[{ transcript: 'நாங்க அஞ்சு பேர் பஸ் ஸ்டாண்ட்ல இருக்கோம், சாயந்திரம் 5 மணிக்கு பழனிக்கு போகணும், கோயிலை சுத்தி பார்த்துட்டு திரும்ப திண்டுக்கல் பஸ் ஸ்டாண்ட்லயே விட்ரனும்' }]]
        });
        this.onend?.();
      }
      stop() {}
    }
    Object.defineProperty(window, 'webkitSpeechRecognition', {
      configurable: true,
      writable: true,
      value: MockSpeechRecognition
    });

    await user.click(screen.getByTestId('ai-voice-btn'));

    await waitFor(() => {
      expect(screen.getByTestId('ai-parsed-banner')).toBeInTheDocument();
    });

    const dropInput = screen.getByTestId('drop-input') as HTMLInputElement;
    expect(dropInput.value).toBe('Palani Murugan Temple');

    // Direct service check for Tamil colloquial 5-pax round trip
    const parsedTa = await parseQuickBookPrompt(
      'நாங்க அஞ்சு பேர் பஸ் ஸ்டாண்ட்ல இருக்கோம், சாயந்திரம் 5 மணிக்கு பழனிக்கு போகணும், கோயிலை சுத்தி பார்த்துட்டு திரும்ப திண்டுக்கல் பஸ் ஸ்டாண்ட்லயே விட்ரனும், என்னென்ன கார் இருக்கு?',
      'ta',
      { vehicles: fake.vehicles, existingBookings: fake.bookings, tariffs: fake.tariffs }
    );
    expect(parsedTa.passengers).toBe(5);
    expect(parsedTa.routeMode).toBe('ROUND_TRIP');
    expect(parsedTa.hasSightseeingHalt).toBe(true);
    expect(parsedTa.time).toBe('05:00 PM');
    expect(parsedTa.drop).toBe('Palani Murugan Temple');
    expect(parsedTa.matchingCarsSummary).toContain('கார்கள் தயாராக');

    // Proceed to Page 2: Live Available Cars
    await user.click(screen.getByTestId('wizard-step1-next'));
    expect(screen.getByTestId('wizard-step-2')).toBeInTheDocument();

    // Since 5 passengers were parsed, 4-seater sedans (e.g., veh_tn57_01) MUST be hidden
    expect(screen.queryByTestId('car-offer-veh_tn57_01')).not.toBeInTheDocument();

    // Verify 7-seater SUV is available and inline AC / Non-AC toggle updates fare dynamically
    const firstActiveOffer = evaluateFleetSlotAvailability({
      vehicles: fake.vehicles,
      existingBookings: fake.bookings,
      tariffs: fake.tariffs,
      pickup: 'Dindigul Bus Stand',
      drop: 'Palani Murugan Temple',
      tripType: 'OUTSTATION',
      routeMode: 'ROUND_TRIP',
      journeyDateEpochDay: currentEpochDay(),
      pickupTime12h: '05:00 PM',
      passengerCount: 5,
      hasSightseeingHalt: true
    }).activeOffers[0];

    expect(firstActiveOffer.vehicle.seatCapacity).toBeGreaterThanOrEqual(5);
    const fareEl = screen.getByTestId(`car-fare-${firstActiveOffer.vehicle.id}`);
    const acFareText = fareEl.textContent ?? '';
    await user.click(screen.getByTestId(`nonac-toggle-${firstActiveOffer.vehicle.id}`));
    const nonAcFareText = fareEl.textContent ?? '';
    expect(nonAcFareText).not.toBe(acFareText);

    // Ask AI About Available Cars chip on Page 2
    await user.click(screen.getByTestId('ask-ai-cars-btn'));
    expect(await screen.findByTestId('ai-car-advice-card')).toBeInTheDocument();
  });

  it('excludes vehicles that have overlapping booking time slots in real-time slot engine', () => {
    const fake = new FakeMaxTrackDataSource();
    const today = currentEpochDay();
    const targetVeh = fake.vehicles.find((v) => v.onDuty && v.availabilityStatus === 'AVAILABLE' && v.seatCapacity >= 7)!;

    const overlappingBooking = {
      ...fake.bookings[0],
      id: 'bkg_overlap_test',
      bookingRef: 'MT-DGL-9991',
      status: 'ASSIGNED' as const,
      assignedVehicleId: targetVeh.id,
      assignedVehicleReg: targetVeh.regNumber,
      journeyDateEpochDay: today + 1,
      pickupTime: '05:00 PM',
      notes: '[ROUND_TRIP|AC|DUR:240m|OTP:OK|Toyota Innova Crysta]'
    };

    const result = evaluateFleetSlotAvailability({
      vehicles: fake.vehicles,
      existingBookings: [...fake.bookings, overlappingBooking],
      tariffs: fake.tariffs,
      pickup: 'Dindigul Bus Stand',
      drop: 'Palani Murugan Temple',
      tripType: 'OUTSTATION',
      routeMode: 'ROUND_TRIP',
      journeyDateEpochDay: today + 1,
      pickupTime12h: '06:00 PM',
      passengerCount: 5
    });

    expect(result.activeOffers.some((o) => o.vehicle.id === targetVeh.id)).toBe(false);
    expect(result.inactiveVehicles.some((i) => i.vehicle.id === targetVeh.id && i.reason.includes('MT-DGL-9991'))).toBe(true);
  });

  it('computes AI Trip & Fare Advisor breakdown using live Firestore tariff plans', async () => {
    const fake = new FakeMaxTrackDataSource();
    const kodaikanal = await adviseTripFare(
      {
        pickup: 'Dindigul Bus Stand',
        drop: 'Kodaikanal Hill Station',
        tripMode: 'ROUND_TRIP',
        vehicleCategory: 'SEATER_7'
      },
      fake.tariffs,
      'en'
    );
    expect(kodaikanal.distanceKm).toBe(192);
    expect(kodaikanal.driverBattaInr).toBeGreaterThan(0);
    expect(kodaikanal.estimatedTollPermitInr).toBeGreaterThan(0);
    expect(kodaikanal.totalEstimatedFareInr).toBe(
      kodaikanal.baseOrDistanceFareInr + kodaikanal.driverBattaInr + kodaikanal.estimatedTollPermitInr
    );
  });

  it('generates Owner Fleet & Revenue AI Business Insights in Fleet -> Tile 1 Reports', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    const insights = await generateFleetInsights(fake.vehicles, fake.bookings, 'en');
    expect(insights.topEarners.length).toBeGreaterThan(0);
    expect(insights.idlePriorityCabs.length).toBeGreaterThan(0);

    render(<App dataSource={fake} startOnSplash={false} />);
    await user.click(screen.getByTestId('nav-tab-fleet'));
    await user.click(screen.getByTestId('fleet-tile-mytrip'));
    await user.click(screen.getByTestId('fleet-section-reports'));
    expect(screen.getByTestId('fleet-ai-insights-card')).toBeInTheDocument();

    await user.click(screen.getByTestId('generate-ai-insights-btn'));
    expect(await screen.findByTestId('fleet-ai-insights-result')).toHaveTextContent(/Top Earning Cabs|அதிக வருமானம்/i);
  });

  it('generates bilingual WhatsApp Dispatch Card with OpenStreetMap live link from Live Track Hub', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    render(<App dataSource={fake} startOnSplash={false} />);

    // Complete 3-step booking
    await user.click(screen.getByTestId('wizard-step1-next'));
    await user.click(screen.getByTestId('wizard-step2-next'));
    await user.type(screen.getByTestId('wizard-name-input'), 'Karthikeyan R');
    await user.type(screen.getByTestId('wizard-mobile-input'), '9842155443');
    await user.click(screen.getByTestId('get-otp-btn'));
    const otpDigits = (screen.getByTestId('trial-otp-hint').textContent ?? '').replace(/\D/g, '').slice(-4);
    await user.type(screen.getByTestId('otp-code-input'), otpDigits);
    await user.click(screen.getByTestId('confirm-booking-btn'));

    const refCode = (await screen.findByTestId('confirmed-booking-ref')).textContent || '';
    await user.click(screen.getByRole('button', { name: /VIEW MY TRIPS|என் பயணங்கள்/i }));
    await user.click(screen.getByTestId('live-whatsapp-receipt-btn'));
    expect(screen.getByTestId('whatsapp-dispatch-modal')).toBeInTheDocument();
    expect(screen.getByTestId('whatsapp-card-preview')).toHaveTextContent('https://www.openstreetmap.org/?mlat=');

    const createdBooking = fake.bookings.find((b) => b.bookingRef === refCode)!;
    const tamilMsg = buildWhatsAppTripCardMessage(createdBooking, fake.vehicles, 'TA');
    expect(tamilMsg).toContain('முன்பதிவு எண்');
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
