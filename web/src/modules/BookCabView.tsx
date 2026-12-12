import React, { useMemo, useRef, useState } from 'react';
import {
  AlertTriangle,
  ArrowUpDown,
  Calendar,
  CarTaxiFront,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  Clock,
  MapPin,
  Mic,
  MicOff,
  Minus,
  PlaneTakeoff,
  Plus,
  Route,
  Sparkles,
  Users
} from 'lucide-react';
import { FareAdvisorModal } from '../components/FareAdvisorModal';
import { CreateBookingPayload } from '../data/dataSource';
import { AppStrings } from '../i18n/strings';
import { parseQuickBookPrompt } from '../services/maxTrackAiService';
import {
  Booking,
  calculateEstimatedFare,
  currentEpochDay,
  currentPickupTime12h,
  DINDIGUL_PRESETS,
  estimateDistanceKm,
  format12hTo24h,
  format24hTo12h,
  formatInr,
  formatIsoDateDisplay,
  isoDateToEpochDay,
  SEAT_CATEGORY_META,
  TariffPlan,
  todayIsoDate,
  TRIP_TYPE_META,
  TripType,
  validateBookingInput,
  VehicleSeatCategory
} from '../types/maxtrack';

interface BookCabViewProps {
  strings: AppStrings;
  tariffs: TariffPlan[];
  existingBookings: Booking[];
  availableCabsCount: number;
  onCreateBooking: (payload: CreateBookingPayload) => Promise<string>;
  onNavigateTrips: () => void;
  onNavigateFleet: () => void;
  onNotify?: (message: string) => void;
}

interface SpeechRecognitionAlternativeLike {
  transcript?: string;
}

interface SpeechRecognitionResultLike {
  [index: number]: SpeechRecognitionAlternativeLike | undefined;
}

interface SpeechRecognitionEventLike {
  results?: {
    [index: number]: SpeechRecognitionResultLike | undefined;
  };
}

interface SpeechRecognitionInstanceLike {
  lang: string;
  interimResults: boolean;
  maxAlternatives: number;
  onresult: ((ev: SpeechRecognitionEventLike) => void) | null;
  onerror: (() => void) | null;
  onend: (() => void) | null;
  start: () => void;
  stop: () => void;
}

interface SpeechWindow extends Window {
  SpeechRecognition?: new () => SpeechRecognitionInstanceLike;
  webkitSpeechRecognition?: new () => SpeechRecognitionInstanceLike;
}

const SEAT_CATEGORIES: VehicleSeatCategory[] = ['SEATER_4', 'SEATER_7', 'SEATER_12_PLUS'];

const AI_QUICK_SAMPLES: Array<{ label: string; prompt: string }> = [
  { label: 'பழனி 7S நாளை 6AM', prompt: 'நாளை காலை 6 மணிக்கு பழனிக்கு 7 சீட்டர் வேணும்' },
  { label: 'Madurai Airport 5:30 AM', prompt: 'Madurai Airport tomorrow 5:30 AM 4 seater' },
  { label: 'Kodaikanal Round Trip', prompt: 'Kodaikanal round trip tomorrow 7 AM 6 pax Innova' }
];

export const BookCabView: React.FC<BookCabViewProps> = ({
  strings,
  tariffs,
  existingBookings,
  availableCabsCount,
  onCreateBooking,
  onNavigateTrips,
  onNavigateFleet,
  onNotify
}) => {
  const [tripType, setTripType] = useState<TripType>('LOCAL');
  const [pickupLocation, setPickupLocation] = useState('Dindigul Bus Stand');
  const [dropLocation, setDropLocation] = useState('');
  const [presetTarget, setPresetTarget] = useState<'pickup' | 'drop'>('drop');
  const [journeyIsoDate, setJourneyIsoDate] = useState<string>(() => todayIsoDate());
  const [pickupTime, setPickupTime] = useState<string>(() => currentPickupTime12h());
  const [passengerCount, setPassengerCount] = useState(2);
  const [vehicleCategory, setVehicleCategory] = useState<VehicleSeatCategory>('SEATER_4');
  const [customerName, setCustomerName] = useState('');
  const [customerMobile, setCustomerMobile] = useState('');
  const [notes, setNotes] = useState('');

  const [submitting, setSubmitting] = useState(false);
  const [validationError, setValidationError] = useState<string | null>(null);
  const [confirmedRef, setConfirmedRef] = useState<string | null>(null);

  // AI Quick Book & Fare Advisor state
  const [aiOpen, setAiOpen] = useState(false);
  const [aiPrompt, setAiPrompt] = useState('');
  const [aiVoiceLang, setAiVoiceLang] = useState<'ta-IN' | 'en-IN'>(() =>
    strings.language === 'ta' ? 'ta-IN' : 'en-IN'
  );
  const [aiParsing, setAiParsing] = useState(false);
  const [aiListening, setAiListening] = useState(false);
  const [aiFeedback, setAiFeedback] = useState<{ engine: string; summary: string } | null>(null);
  const [aiVoiceNotice, setAiVoiceNotice] = useState<string | null>(null);
  const [fareAdvisorOpen, setFareAdvisorOpen] = useState(false);
  const recognitionRef = useRef<SpeechRecognitionInstanceLike | null>(null);

  const handleAiQuickFill = async (overridePrompt?: string) => {
    const query = (overridePrompt ?? aiPrompt).trim();
    if (!query) return;
    setAiParsing(true);
    setAiVoiceNotice(null);
    try {
      const parsed = await parseQuickBookPrompt(query, strings.language);
      setPickupLocation(parsed.pickup);
      setDropLocation(parsed.drop);
      setTripType(parsed.tripType);
      setJourneyIsoDate(parsed.isoDate);
      setPickupTime(parsed.time);
      setPassengerCount(parsed.passengers);
      setVehicleCategory(parsed.vehicleCategory);
      setNotes(parsed.notes);
      setValidationError(null);
      setAiFeedback({ engine: parsed.engineLabel, summary: parsed.summaryText });
      onNotify?.(parsed.summaryText);
    } finally {
      setAiParsing(false);
    }
  };

  const handleVoiceToggle = () => {
    if (aiListening) {
      try {
        recognitionRef.current?.stop();
      } catch {
        // ignore stop failure
      }
      setAiListening(false);
      return;
    }

    const speechWin = typeof window !== 'undefined' ? (window as SpeechWindow) : undefined;
    const SpeechCtor = speechWin?.SpeechRecognition ?? speechWin?.webkitSpeechRecognition;
    if (!SpeechCtor) {
      setAiVoiceNotice(
        strings.language === 'ta'
          ? 'இந்த உலாவியில் குரல் உள்ளீடு இல்லை — கீழே நேரடியாக தமிழ்/English-இல் தட்டச்சு செய்யவும்.'
          : 'Browser voice dictation is unavailable here — type directly in Tamil or English below.'
      );
      return;
    }

    try {
      const rec = new SpeechCtor();
      rec.lang = aiVoiceLang;
      rec.interimResults = false;
      rec.maxAlternatives = 1;
      rec.onresult = (event) => {
        const transcript = event.results?.[0]?.[0]?.transcript?.trim() ?? '';
        if (transcript) {
          setAiPrompt(transcript);
          void handleAiQuickFill(transcript);
        }
      };
      rec.onerror = () => {
        setAiListening(false);
        setAiVoiceNotice(
          strings.language === 'ta'
            ? 'குரலை கேட்க முடியவில்லை — மைக்ரோஃபோன் அனுமதியை சரிபார்க்கவும்.'
            : 'Could not capture voice — check microphone permission or type below.'
        );
      };
      rec.onend = () => {
        setAiListening(false);
      };
      recognitionRef.current = rec;
      setAiVoiceNotice(null);
      setAiListening(true);
      rec.start();
    } catch {
      setAiListening(false);
      setAiVoiceNotice('Voice dictation unavailable on this browser.');
    }
  };

  const selectedTariff = useMemo(
    () => tariffs.find((t) => t.category === vehicleCategory),
    [tariffs, vehicleCategory]
  );

  const estimatedDistanceKm = useMemo(
    () => estimateDistanceKm(pickupLocation, dropLocation, tripType),
    [pickupLocation, dropLocation, tripType]
  );

  const estimatedFareInr = useMemo(
    () => calculateEstimatedFare(tripType, estimatedDistanceKm, selectedTariff),
    [tripType, estimatedDistanceKm, selectedTariff]
  );

  // Matches Android BookCabScreen: range 1..17; increment auto-upgrades category, decrement does not downgrade
  const adjustPassengers = (delta: number) => {
    if (delta > 0 && passengerCount < 17) {
      const next = passengerCount + 1;
      setPassengerCount(next);
      if (next > 7) setVehicleCategory('SEATER_12_PLUS');
      else if (next > 4 && vehicleCategory === 'SEATER_4') setVehicleCategory('SEATER_7');
    } else if (delta < 0 && passengerCount > 1) {
      setPassengerCount(passengerCount - 1);
    }
  };

  const swapLocations = () => {
    const prevPickup = pickupLocation;
    setPickupLocation(dropLocation);
    setDropLocation(prevPickup);
  };

  const localizedValidationError = (code: string, fallback: string): string => {
    switch (code) {
      case 'NAME_REQUIRED': return strings.errNameRequired;
      case 'INVALID_MOBILE': return strings.errInvalidMobile;
      case 'PICKUP_REQUIRED': return strings.errPickupRequired;
      case 'DROP_REQUIRED': return strings.errDropRequired;
      case 'SAME_PICKUP_DROP': return strings.errSamePickupDrop;
      case 'PAST_DATE': return strings.errPastDate;
      case 'DUPLICATE_BOOKING': return strings.errDuplicateBooking;
      default: return fallback;
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const epochDay = isoDateToEpochDay(journeyIsoDate);
    const check = validateBookingInput({
      customerName,
      customerMobile,
      pickupLocation,
      dropLocation,
      journeyDateEpochDay: epochDay,
      todayEpochDay: currentEpochDay(),
      pickupTime,
      passengerCount,
      existingBookings
    });

    if (!check.valid) {
      setValidationError(localizedValidationError(check.code, check.message));
      return;
    }

    setValidationError(null);
    setSubmitting(true);
    try {
      const refCode = await onCreateBooking({
        customerName,
        customerMobile,
        pickupLocation,
        dropLocation,
        tripType,
        journeyDate: formatIsoDateDisplay(journeyIsoDate),
        journeyDateEpochDay: epochDay,
        pickupTime,
        passengerCount,
        vehicleCategory,
        estimatedDistanceKm,
        estimatedFareInr,
        notes
      });
      setConfirmedRef(refCode);
      setDropLocation('');
      setNotes('');
    } catch (err) {
      setValidationError(err instanceof Error ? err.message : 'Unable to save booking to Firestore.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <section data-testid="book-cab-screen">
      {/* 0. Collapsible AI Quick Book (Tamil / English + Voice) */}
      <div className="mt-card mt-ai-card" data-testid="ai-quick-book-card">
        <button
          type="button"
          className="mt-row"
          style={{
            width: '100%',
            background: 'transparent',
            border: 'none',
            padding: 0,
            color: 'var(--mt-white)',
            cursor: 'pointer',
            textAlign: 'left',
            minHeight: 40
          }}
          data-testid="ai-quick-book-toggle"
          onClick={() => setAiOpen((prev) => !prev)}
        >
          <div className="mt-row-start" style={{ gap: 9 }}>
            <div
              style={{
                width: 34,
                height: 34,
                borderRadius: 10,
                background: 'linear-gradient(135deg, rgba(255,193,7,0.28), rgba(0,229,255,0.22))',
                border: '1px solid rgba(255,193,7,0.55)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                flexShrink: 0
              }}
            >
              <Sparkles size={17} color="#FFC107" />
            </div>
            <div>
              <div style={{ fontWeight: 800, fontSize: 13.5, color: 'var(--mt-gold)' }}>
                {strings.aiQuickBookTitle}
              </div>
              <div className="mt-muted" style={{ fontSize: 11 }}>
                {strings.language === 'ta'
                  ? 'தமிழ் / English தட்டச்சு அல்லது குரலில் சொல்லி படிவத்தை தானாக நிரப்பவும்'
                  : 'Type or speak in Tamil / Tanglish / English to auto-fill booking'}
              </div>
            </div>
          </div>
          {aiOpen ? <ChevronUp size={18} color="#00E5FF" /> : <ChevronDown size={18} color="#FFC107" />}
        </button>

        {aiOpen && (
          <div style={{ marginTop: 10, display: 'grid', gap: 8 }} data-testid="ai-quick-book-body">
            <div className="mt-hscroll">
              {AI_QUICK_SAMPLES.map((sample) => (
                <button
                  key={sample.label}
                  type="button"
                  className="mt-chip"
                  style={{ flexShrink: 0, fontSize: 11 }}
                  onClick={() => {
                    setAiPrompt(sample.prompt);
                    void handleAiQuickFill(sample.prompt);
                  }}
                >
                  ✨ {sample.label}
                </button>
              ))}
            </div>

            <textarea
              rows={2}
              className="mt-input"
              style={{ minHeight: 58, resize: 'vertical' }}
              data-testid="ai-quick-book-input"
              value={aiPrompt}
              onChange={(e) => setAiPrompt(e.target.value)}
              placeholder={strings.aiQuickBookPlaceholder}
            />

            <div className="mt-row" style={{ gap: 6, flexWrap: 'wrap' }}>
              <div style={{ display: 'flex', gap: 5 }}>
                <button
                  type="button"
                  className={`mt-chip ${aiVoiceLang === 'ta-IN' ? 'active' : ''}`}
                  onClick={() => setAiVoiceLang('ta-IN')}
                >
                  தமிழ் Voice
                </button>
                <button
                  type="button"
                  className={`mt-chip ${aiVoiceLang === 'en-IN' ? 'active' : ''}`}
                  onClick={() => setAiVoiceLang('en-IN')}
                >
                  EN Voice
                </button>
              </div>
              <button
                type="button"
                className="mt-pill-btn mt-pill-cyan"
                data-testid="ai-voice-button"
                onClick={handleVoiceToggle}
              >
                {aiListening ? <MicOff size={14} /> : <Mic size={14} />}
                <span>{aiListening ? strings.aiVoiceListening : strings.aiVoiceListenCta}</span>
              </button>
            </div>

            <button
              type="button"
              className="mt-btn-gold"
              style={{ minHeight: 44 }}
              disabled={aiParsing || !aiPrompt.trim()}
              data-testid="ai-quick-book-fill-btn"
              onClick={() => void handleAiQuickFill()}
            >
              <Sparkles size={16} />
              <span>{aiParsing ? strings.aiThinkingLabel : strings.aiQuickBookFillCta}</span>
            </button>

            {aiVoiceNotice && (
              <div className="mt-muted" style={{ fontSize: 11.5, color: '#FFD54F' }}>
                {aiVoiceNotice}
              </div>
            )}

            {aiFeedback && (
              <div
                className="mt-banner mt-banner-cyan"
                style={{ marginBottom: 0, fontSize: 12 }}
                data-testid="ai-quick-book-feedback"
              >
                <div>
                  <strong style={{ color: 'var(--mt-gold)' }}>{aiFeedback.engine}:</strong>{' '}
                  {aiFeedback.summary}
                </div>
              </div>
            )}
          </div>
        )}
      </div>

      {/* 1. Hero & Trip Type Selector */}
      <div className="mt-card mt-card-gold">
        <div className="mt-row">
          <div>
            <div className="mt-section-label">{strings.bookHeroSubtitle}</div>
            <h1 className="mt-heading" style={{ marginBottom: 4 }}>{strings.bookHeroTitle}</h1>
          </div>
          <span className="mt-badge mt-badge-green">
            {availableCabsCount} {strings.cabsReadySuffix}
          </span>
        </div>

        <div className="mt-seg-row mt-seg-3" style={{ marginTop: 10 }}>
          {(
            [
              { id: 'LOCAL', label: strings.tripLocal, Icon: CarTaxiFront },
              { id: 'OUTSTATION', label: strings.tripOutstation, Icon: Route },
              { id: 'AIRPORT', label: strings.tripAirport, Icon: PlaneTakeoff }
            ] as { id: TripType; label: string; Icon: typeof CarTaxiFront }[]
          ).map(({ id, label, Icon }) => (
            <button
              key={id}
              type="button"
              className={`mt-seg-btn ${tripType === id ? 'active' : ''}`}
              data-testid={`trip-type-${id.toLowerCase()}`}
              onClick={() => setTripType(id)}
            >
              <Icon size={14} />
              <span>{label}</span>
            </button>
          ))}
        </div>
      </div>

      <form onSubmit={handleSubmit} noValidate>
        {/* 2. Route & Dindigul Presets */}
        <div className="mt-card">
          <div className="mt-row" style={{ marginBottom: 8 }}>
            <div className="mt-section-label" style={{ marginBottom: 0 }}>
              {strings.routeSectionTitle}
            </div>
            <button
              type="button"
              className="mt-icon-btn"
              style={{ minWidth: 36, minHeight: 36, borderColor: 'var(--mt-border-gold)', color: 'var(--mt-gold)' }}
              aria-label="Swap pickup and drop"
              title="Swap pickup and drop"
              data-testid="swap-locations-button"
              onClick={swapLocations}
            >
              <ArrowUpDown size={16} />
            </button>
          </div>

          <div className="mt-field">
            <label className="mt-label" htmlFor="pickup-input">
              <MapPin size={13} style={{ verticalAlign: '-2px', marginRight: 4, color: '#00E676' }} />
              {strings.pickupLabel}
            </label>
            <input
              id="pickup-input"
              className="mt-input"
              data-testid="pickup-location-input"
              value={pickupLocation}
              onChange={(e) => setPickupLocation(e.target.value)}
              placeholder="e.g., Dindigul Bus Stand, Palani Road"
            />
          </div>

          <div className="mt-field">
            <label className="mt-label" htmlFor="drop-input">
              <MapPin size={13} style={{ verticalAlign: '-2px', marginRight: 4, color: '#FFC107' }} />
              {strings.dropLabel}
            </label>
            <input
              id="drop-input"
              className="mt-input"
              data-testid="drop-location-input"
              value={dropLocation}
              onChange={(e) => setDropLocation(e.target.value)}
              placeholder="e.g., Madurai Airport, Palani, Kodaikanal"
            />
          </div>

          <div className="mt-row" style={{ marginBottom: 8 }}>
            <span className="mt-muted" style={{ fontSize: 11.5 }}>{strings.quickPresetsLabel}</span>
            <div style={{ display: 'flex', gap: 6 }}>
              <button
                type="button"
                className={`mt-chip ${presetTarget === 'pickup' ? 'active' : ''}`}
                onClick={() => setPresetTarget('pickup')}
              >
                {strings.setPickup}
              </button>
              <button
                type="button"
                className={`mt-chip ${presetTarget === 'drop' ? 'active' : ''}`}
                onClick={() => setPresetTarget('drop')}
              >
                {strings.setDrop}
              </button>
            </div>
          </div>

          <div className="mt-hscroll">
            {DINDIGUL_PRESETS.map((preset) => (
              <button
                key={preset.name}
                type="button"
                onClick={() => {
                  if (presetTarget === 'pickup') {
                    setPickupLocation(preset.name);
                  } else {
                    setDropLocation(preset.name);
                    if (preset.defaultTripType !== 'LOCAL') {
                      setTripType(preset.defaultTripType);
                    }
                  }
                }}
                style={{
                  flexShrink: 0,
                  textAlign: 'left',
                  padding: '7px 11px',
                  borderRadius: 12,
                  border: '1px solid rgba(0, 229, 255, 0.35)',
                  background: 'rgba(6, 20, 64, 0.8)',
                  color: '#ffffff',
                  cursor: 'pointer'
                }}
              >
                <div style={{ fontSize: 12, fontWeight: 700, whiteSpace: 'nowrap' }}>{preset.name}</div>
                <div style={{ fontSize: 10, color: 'var(--mt-cyan)', fontWeight: 600 }}>{preset.areaTag}</div>
              </button>
            ))}
          </div>
        </div>

        {/* 3. Schedule, Passengers & Customer Details */}
        <div className="mt-card">
          <div className="mt-section-label">{strings.scheduleSectionTitle}</div>

          <div className="mt-grid-2">
            <div className="mt-field">
              <label className="mt-label" htmlFor="journey-date-input">
                <Calendar size={12} style={{ verticalAlign: '-1px', marginRight: 4 }} />
                {strings.journeyDateLabel}
              </label>
              <input
                id="journey-date-input"
                type="date"
                className="mt-input"
                data-testid="journey-date-input"
                value={journeyIsoDate}
                onChange={(e) => setJourneyIsoDate(e.target.value)}
              />
            </div>

            <div className="mt-field">
              <label className="mt-label" htmlFor="pickup-time-select">
                <Clock size={12} style={{ verticalAlign: '-1px', marginRight: 4 }} />
                {strings.pickupTimeLabel} ({pickupTime})
              </label>
              <input
                id="pickup-time-select"
                type="time"
                className="mt-input"
                data-testid="pickup-time-select"
                value={format12hTo24h(pickupTime)}
                onChange={(e) => {
                  if (e.target.value) setPickupTime(format24hTo12h(e.target.value));
                }}
              />
            </div>
          </div>

          <div
            className="mt-row"
            style={{
              marginBottom: 12,
              padding: '8px 10px',
              borderRadius: 12,
              background: 'rgba(3,11,38,0.6)',
              border: '1px solid rgba(0,229,255,0.22)'
            }}
          >
            <div>
              <div style={{ fontWeight: 700, fontSize: 13 }}>
                <Users size={14} style={{ verticalAlign: '-2px', marginRight: 6, color: '#00E5FF' }} />
                {strings.passengersLabel}: <span className="mt-gold-text">{passengerCount}</span>
              </div>
              <div className="mt-muted" style={{ fontSize: 11 }}>{strings.passengersHint}</div>
            </div>
            <div style={{ display: 'flex', gap: 6 }}>
              <button
                type="button"
                className="mt-icon-btn"
                aria-label="Decrease passengers"
                data-testid="passengers-minus"
                onClick={() => adjustPassengers(-1)}
              >
                <Minus size={16} />
              </button>
              <button
                type="button"
                className="mt-icon-btn"
                aria-label="Increase passengers"
                data-testid="passengers-plus"
                onClick={() => adjustPassengers(1)}
              >
                <Plus size={16} />
              </button>
            </div>
          </div>

          <div className="mt-field">
            <label className="mt-label" htmlFor="customer-name-input">{strings.customerNameLabel}</label>
            <input
              id="customer-name-input"
              className="mt-input"
              data-testid="customer-name-input"
              value={customerName}
              onChange={(e) => setCustomerName(e.target.value)}
              placeholder="Enter passenger full name"
            />
          </div>

          <div className="mt-field">
            <label className="mt-label" htmlFor="customer-mobile-input">{strings.customerMobileLabel}</label>
            <input
              id="customer-mobile-input"
              className="mt-input"
              type="tel"
              inputMode="numeric"
              data-testid="customer-mobile-input"
              value={customerMobile}
              onChange={(e) => setCustomerMobile(e.target.value)}
              placeholder="e.g., 9842188999"
            />
          </div>

          <div className="mt-field" style={{ marginBottom: 0 }}>
            <label className="mt-label" htmlFor="booking-notes-input">{strings.notesLabel}</label>
            <input
              id="booking-notes-input"
              className="mt-input"
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="Flight number, temple gate, luggage..."
            />
          </div>
        </div>

        {/* 4. Select Vehicle Category */}
        <div className="mt-card">
          <div className="mt-section-label">{strings.selectCategoryTitle}</div>
          <div style={{ display: 'grid', gap: 8 }}>
            {SEAT_CATEGORIES.map((cat) => {
              const meta = SEAT_CATEGORY_META[cat];
              const tariff = tariffs.find((t) => t.category === cat);
              const catFare = calculateEstimatedFare(tripType, estimatedDistanceKm, tariff);
              const selected = vehicleCategory === cat;
              return (
                <button
                  key={cat}
                  type="button"
                  data-testid={`vehicle-cat-${cat.toLowerCase()}`}
                  onClick={() => setVehicleCategory(cat)}
                  style={{
                    width: '100%',
                    textAlign: 'left',
                    padding: '12px 14px',
                    borderRadius: 14,
                    border: selected ? '1.5px solid var(--mt-gold)' : '1px solid var(--mt-border-cyan)',
                    background: selected ? 'rgba(255, 193, 7, 0.14)' : 'rgba(3, 11, 38, 0.65)',
                    color: 'var(--mt-white)',
                    cursor: 'pointer'
                  }}
                >
                  <div className="mt-row">
                    <div className="mt-row-start" style={{ gap: 11 }}>
                      <div
                        style={{
                          width: 44,
                          height: 44,
                          borderRadius: 12,
                          background: selected
                            ? 'linear-gradient(135deg, #FFC107, #FF9800)'
                            : 'rgba(0, 229, 255, 0.14)',
                          color: selected ? '#030B26' : '#00E5FF',
                          display: 'flex',
                          alignItems: 'center',
                          justifyContent: 'center',
                          flexShrink: 0
                        }}
                      >
                        <CarTaxiFront size={22} />
                      </div>
                      <div>
                        <div
                          style={{
                            fontWeight: 800,
                            fontSize: 14.5,
                            color: selected ? 'var(--mt-gold)' : 'var(--mt-white)'
                          }}
                        >
                          {meta.displayName}
                        </div>
                        <div className="mt-muted" style={{ fontSize: 11.5 }}>
                          {tariff?.subtitle ?? meta.fleetLabel}
                        </div>
                      </div>
                    </div>
                    <div style={{ textAlign: 'right' }}>
                      <div style={{ fontWeight: 800, fontSize: 16, color: 'var(--mt-gold)' }}>
                        {formatInr(catFare)}
                      </div>
                      <div className="mt-muted" style={{ fontSize: 10.5 }}>
                        Est. {Math.floor(estimatedDistanceKm)} km
                      </div>
                    </div>
                  </div>
                </button>
              );
            })}
          </div>
        </div>

        {validationError && (
          <div className="mt-banner mt-banner-red" role="alert" data-testid="booking-validation-error">
            <span className="mt-row-start">
              <AlertTriangle size={16} />
              <span>{validationError}</span>
            </span>
          </div>
        )}

        {/* 5. Fare Summary + Book Cab Now */}
        <div className="mt-card mt-card-gold">
          <div className="mt-row" style={{ marginBottom: 10 }}>
            <div>
              <div className="mt-muted" style={{ fontSize: 11, fontWeight: 700 }}>
                {strings.estimatedFarePrefix} ({TRIP_TYPE_META[tripType].shortLabel.toUpperCase()})
              </div>
              <div style={{ fontSize: 25, fontWeight: 800, color: 'var(--mt-gold)' }}>
                {formatInr(estimatedFareInr)}
              </div>
            </div>
            <div style={{ textAlign: 'right' }}>
              <div style={{ fontWeight: 700, fontSize: 13 }}>
                {SEAT_CATEGORY_META[vehicleCategory].displayName}
              </div>
              <div className="mt-muted" style={{ fontSize: 11.5 }}>
                Approx. {Math.floor(estimatedDistanceKm)} km • {passengerCount} Pax
              </div>
            </div>
          </div>

          <button
            type="button"
            className="mt-btn-ai"
            style={{ marginBottom: 10 }}
            data-testid="open-fare-advisor-button"
            onClick={() => setFareAdvisorOpen(true)}
          >
            <Sparkles size={16} />
            <span>{strings.aiFareAdvisorCta}</span>
          </button>

          <button
            type="submit"
            className="mt-btn-gold"
            disabled={submitting}
            data-testid="book-cab-now-button"
          >
            <CarTaxiFront size={19} />
            <span>{submitting ? 'CONFIRMING...' : strings.bookCabNowCta}</span>
          </button>
        </div>
      </form>

      {fareAdvisorOpen && (
        <FareAdvisorModal
          strings={strings}
          tariffs={tariffs}
          initialPickup={pickupLocation}
          initialDrop={dropLocation || 'Kodaikanal Hill Station'}
          initialTripType={tripType}
          initialCategory={vehicleCategory}
          onApplyRoute={(p, d, tType, cat) => {
            setPickupLocation(p);
            setDropLocation(d);
            setTripType(tType);
            setVehicleCategory(cat);
            setValidationError(null);
          }}
          onClose={() => setFareAdvisorOpen(false)}
        />
      )}

      {confirmedRef && (
        <div className="mt-overlay" role="dialog" aria-modal="true" data-testid="booking-confirmed-modal">
          <div className="mt-modal" style={{ textAlign: 'center' }}>
            <CheckCircle2 size={46} color="#00E676" style={{ marginBottom: 8 }} />
            <div className="mt-section-label">{strings.bookingConfirmedTitle}</div>
            <div className="mt-muted" style={{ marginBottom: 14 }}>{strings.bookingConfirmedBody}</div>
            <div
              style={{
                padding: '12px 16px',
                borderRadius: 14,
                background: 'rgba(255,193,7,0.14)',
                border: '1px solid var(--mt-gold)',
                marginBottom: 16
              }}
            >
              <div style={{ fontSize: 10.5, letterSpacing: 1.2, color: 'var(--mt-silver)', fontWeight: 700 }}>
                {strings.bookingRefLabel}
              </div>
              <div
                data-testid="confirmed-booking-ref"
                style={{ fontSize: 24, fontWeight: 800, color: 'var(--mt-gold)', fontFamily: "'Orbitron', sans-serif" }}
              >
                {confirmedRef}
              </div>
            </div>
            <div className="mt-grid-2">
              <button
                type="button"
                className="mt-btn-gold"
                style={{ minHeight: 44 }}
                onClick={() => {
                  setConfirmedRef(null);
                  onNavigateTrips();
                }}
              >
                {strings.viewMyTrips}
              </button>
              <button
                type="button"
                className="mt-btn-outline"
                onClick={() => {
                  setConfirmedRef(null);
                  onNavigateFleet();
                }}
              >
                {strings.openDispatchQueue}
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
};
