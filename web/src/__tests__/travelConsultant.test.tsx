import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { App } from '../App';
import {
  MAX_TRACK_LANGUAGE_MIRROR_SYSTEM_RULE,
  detectPromptLanguage,
  getTtsLocaleForLanguage
} from '../services/languageMirror';
import { consultTravelAndFleet } from '../services/maxTrackAiService';
import { FakeMaxTrackDataSource } from './fakeDataSource';

describe('MAX TRACK Live Conversational AI Travel Consultant & Language Mirroring', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('strictly mirrors Tamil script, Tanglish, and English inputs to the matching language and TTS locale', () => {
    expect(MAX_TRACK_LANGUAGE_MIRROR_SYSTEM_RULE).toContain('Tamil');
    expect(MAX_TRACK_LANGUAGE_MIRROR_SYSTEM_RULE).toContain('English');

    // Tamil script -> ta / ta-IN
    expect(detectPromptLanguage('சபரிமலை 2 நாள் 7 பேருக்கு ஏசி கார் எவ்வளவு ஆகும்?', 'en')).toBe('ta');
    expect(getTtsLocaleForLanguage('ta')).toBe('ta-IN');

    // Tanglish (Romanized Tamil) -> ta / ta-IN even when UI is English
    expect(detectPromptLanguage('naanga 7 peru sabarimala 2 naal ac car evlo aagum?', 'en')).toBe('ta');
    expect(detectPromptLanguage('vanakkam palani kovil poyittu thirumba dindigul varanum', 'en')).toBe('ta');

    // Tamil-first default mode: mixed English/Tanglish normalizes cleanly to Tamil
    expect(detectPromptLanguage('Sabarimala 2 days for 7 people in AC', 'ta')).toBe('ta');
    expect(detectPromptLanguage('Kodaikanal family trip for 6 people in Innova AC', 'ta')).toBe('ta');

    // When switched to EN mode, English queries strictly mirror English -> en / en-IN
    expect(detectPromptLanguage('Sabarimala 2 days for 7 people in AC', 'en')).toBe('en');
    expect(detectPromptLanguage('Kodaikanal family trip for 6 people in Innova AC', 'en')).toBe('en');
    expect(getTtsLocaleForLanguage('en')).toBe('en-IN');
  });

  it('generates structured Sabarimala 2-day 7-pax AC consultant response synced live to Owner Tariffs in both English and Tamil', async () => {
    const fake = new FakeMaxTrackDataSource();

    // English query in EN mode -> pure English response + en-IN
    const enReply = await consultTravelAndFleet(
      'Sabarimala 2 days for 7 people in AC',
      'en',
      {
        vehicles: fake.vehicles,
        existingBookings: fake.bookings,
        tariffs: fake.tariffs
      }
    );

    expect(enReply.detectedLanguage).toBe('en');
    expect(enReply.ttsLocale).toBe('en-IN');
    expect(/[\u0B80-\u0BFF]/.test(enReply.conversationalGreeting)).toBe(false);
    expect(/[\u0B80-\u0BFF]/.test(enReply.consultantAdvice)).toBe(false);
    expect(enReply.extractedBooking.drop).toBe('Sabarimala (Pamba / Nilakkal)');
    expect(enReply.extractedBooking.passengers).toBe(7);
    expect(enReply.extractedBooking.tripDays).toBe(2);
    expect(enReply.fareBreakdown.tripDays).toBe(2);
    expect(enReply.fareBreakdown.acVariant).toBe('AC');
    expect(enReply.fareBreakdown.roundTripDistanceKm).toBeGreaterThanOrEqual(400);
    expect(enReply.fareBreakdown.ownerHillChargeInr).toBeGreaterThan(0);
    expect(enReply.fareBreakdown.permitAndTollEstimateInr).toBeGreaterThan(0);
    expect(enReply.fareBreakdown.driverBattaTotalInr).toBe(enReply.fareBreakdown.driverBattaPerDayInr * 2);

    // Owner increases 7-Seater Outstation per-KM tariff -> Consultant fare MUST recalculate dynamically
    const higherTariffs = fake.tariffs.map((t) =>
      t.category === 'SEATER_7' ? { ...t, outstationPerKmInr: t.outstationPerKmInr + 5 } : t
    );
    const updatedEnReply = await consultTravelAndFleet(
      'Sabarimala 2 days for 7 people in AC',
      'en',
      {
        vehicles: fake.vehicles,
        existingBookings: fake.bookings,
        tariffs: higherTariffs
      }
    );
    expect(updatedEnReply.fareBreakdown.totalEstimatedFareInr).toBeGreaterThan(
      enReply.fareBreakdown.totalEstimatedFareInr
    );

    // Tamil query -> MUST mirror 100% Tamil script + ta-IN TTS locale
    const taReply = await consultTravelAndFleet(
      'சபரிமலை 2 நாள் 7 பேருக்கு ஏசி கார் எவ்வளவு ஆகும்?',
      'en', // UI in English, prompt in Tamil -> MUST mirror Tamil
      {
        vehicles: fake.vehicles,
        existingBookings: fake.bookings,
        tariffs: fake.tariffs
      }
    );
    expect(taReply.detectedLanguage).toBe('ta');
    expect(taReply.ttsLocale).toBe('ta-IN');
    expect(/[\u0B80-\u0BFF]/.test(taReply.conversationalGreeting)).toBe(true);
    expect(/[\u0B80-\u0BFF]/.test(taReply.timePlanSummary)).toBe(true);
    expect(/[\u0B80-\u0BFF]/.test(taReply.spokenScript)).toBe(true);

    // Tanglish query -> MUST mirror Tamil script + ta-IN TTS locale
    const tanglishReply = await consultTravelAndFleet(
      'naanga 7 peru sabarimala 2 naal ac car evlo aagum?',
      'en',
      {
        vehicles: fake.vehicles,
        existingBookings: fake.bookings,
        tariffs: fake.tariffs
      }
    );
    expect(tanglishReply.detectedLanguage).toBe('ta');
    expect(tanglishReply.ttsLocale).toBe('ta-IN');
    expect(/[\u0B80-\u0BFF]/.test(tanglishReply.conversationalGreeting)).toBe(true);
  });

  it('opens Consultant modal, speaks in en-IN / ta-IN when voice mode is active, and confirms & dispatches to Owner Fleet queue', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    const initialBookingsCount = fake.bookings.length;

    // Mock Web SpeechSynthesis to verify automatic language-mirrored TTS readout
    const spokenUtterances: Array<{ text: string; lang: string }> = [];
    class MockUtterance {
      text: string;
      lang = '';
      rate = 1;
      pitch = 1;
      voice: SpeechSynthesisVoice | null = null;
      onend: (() => void) | null = null;
      onerror: (() => void) | null = null;
      constructor(text: string) {
        this.text = text;
      }
    }
    Object.defineProperty(window, 'SpeechSynthesisUtterance', {
      configurable: true,
      writable: true,
      value: MockUtterance
    });
    Object.defineProperty(window, 'speechSynthesis', {
      configurable: true,
      writable: true,
      value: {
        cancel: vi.fn(),
        getVoices: () => [
          { lang: 'ta-IN', name: 'Tamil India' },
          { lang: 'en-IN', name: 'English India' }
        ],
        speak: vi.fn((u: MockUtterance) => {
          spokenUtterances.push({ text: u.text, lang: u.lang });
        })
      }
    });

    render(<App dataSource={fake} startOnSplash={false} />);

    // Switch to EN mode so English Sabarimala sample mirrors en-IN, while Tamil sample still mirrors ta-IN
    await user.click(screen.getByTestId('lang-opt-en'));

    // Open Live Travel Consultant modal from clean Tab 1 AI bar sparkle button (when input is empty)
    await user.click(screen.getByTestId('ai-concierge-parse-btn'));
    expect(screen.getByTestId('travel-consultant-modal')).toBeInTheDocument();

    // Enable TTS voice mode
    await user.click(screen.getByTestId('consultant-voice-mode-toggle'));

    // Ask Sabarimala English query
    await user.click(screen.getByTestId('consultant-sample-sabarimala-en'));
    await waitFor(() => {
      expect(screen.getAllByTestId('consultant-fare-breakdown').length).toBeGreaterThanOrEqual(1);
    });
    expect(spokenUtterances.some((u) => u.lang === 'en-IN')).toBe(true);

    // Ask Sabarimala Tamil query in same live conversation
    await user.click(screen.getByTestId('consultant-sample-sabarimala-ta'));
    await waitFor(() => {
      expect(screen.getAllByTestId('consultant-fare-breakdown').length).toBeGreaterThanOrEqual(2);
    });
    expect(spokenUtterances.some((u) => u.lang === 'ta-IN')).toBe(true);

    // One-tap "Confirm & Auto-Fill Booking" transfers fields to Tab 1 AND dispatches to Owner's Fleet queue
    const confirmButtons = screen.getAllByTestId('consultant-confirm-autofill-btn');
    await user.click(confirmButtons[confirmButtons.length - 1]);

    await waitFor(() => {
      expect(fake.bookings.length).toBe(initialBookingsCount + 1);
    });
    const dispatched = fake.bookings[0];
    expect(dispatched.dropLocation).toBe('Sabarimala (Pamba / Nilakkal)');
    expect(dispatched.passengerCount).toBe(7);
    expect(dispatched.estimatedFareInr).toBeGreaterThan(0);
    expect(screen.getByTestId('consultant-dispatched-badge')).toBeInTheDocument();
  });
});
