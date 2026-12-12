import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  ArrowRight,
  ArrowUpDown,
  Briefcase,
  Calendar,
  Car,
  CheckCircle2,
  Clock,
  Crosshair,
  MessageCircle,
  Mic,
  MicOff,
  Navigation,
  Phone,
  RefreshCw,
  ShieldCheck,
  Sparkles,
  Users,
  Volume2,
  VolumeX,
  Wind,
  X,
  AlertTriangle
} from 'lucide-react';
import { TravelConsultantModal } from '../components/TravelConsultantModal';
import { WhatsAppDispatchModal } from '../components/WhatsAppDispatchModal';
import { CreateBookingPayload } from '../data/dataSource';
import { AppStrings } from '../i18n/strings';
import {
  consultTravelAndFleet,
  explainAvailableCars,
  ParsedQuickBooking,
  TravelConsultantReply
} from '../services/maxTrackAiService';
import { speakConsultantText, stopConsultantSpeech } from '../utils/voiceTts';
import {
  Booking,
  currentEpochDay,
  currentPickupTime12h,
  FleetVehicle,
  format12hTo24h,
  format24hTo12h,
  formatInr,
  formatIsoDateDisplay,
  isoDateToEpochDay,
  isValidIndianMobile,
  normalizePhoneDigits,
  TariffPlan,
  todayIsoDate,
  validateBookingInput
} from '../types/maxtrack';
import {
  AcVariant,
  buildBookingWizardNotes,
  evaluateFleetSlotAvailability,
  inferTripTypeFromRoute,
  reverseGeocodeNominatim,
  SlotVehicleOffer,
  TripRouteMode
} from '../utils/slotAvailability';

interface BookCabViewProps {
  strings: AppStrings;
  tariffs: TariffPlan[];
  vehicles: FleetVehicle[];
  existingBookings: Booking[];
  availableCabsCount: number;
  rebookPreset?: { pickup: string; drop: string; passengers: number } | null;
  onConsumeRebookPreset?: () => void;
  onCreateBooking: (payload: CreateBookingPayload) => Promise<string>;
  onAssignBookingVehicle: (booking: Booking, vehicle: FleetVehicle) => Promise<void>;
  onNavigateTrips: () => void;
  onNavigateTrack: (bookingId?: string) => void;
  onNavigateFleet: () => void;
  onNotify?: (msg: string) => void;
}

interface SpeechRecognitionAlternativeLike {
  transcript: string;
}

interface SpeechRecognitionResultLike {
  0: SpeechRecognitionAlternativeLike;
}

interface SpeechRecognitionEventLike {
  results: ArrayLike<SpeechRecognitionResultLike>;
}

interface SpeechRecognitionLike {
  lang: string;
  interimResults: boolean;
  maxAlternatives: number;
  onresult: ((ev: SpeechRecognitionEventLike) => void) | null;
  onerror: (() => void) | null;
  onend: (() => void) | null;
  start(): void;
  stop(): void;
}

interface SpeechWindow extends Window {
  SpeechRecognition?: new () => SpeechRecognitionLike;
  webkitSpeechRecognition?: new () => SpeechRecognitionLike;
}

const WIZARD_QUICK_PRESETS: Array<{ labelEn: string; labelTa: string; fullName: string }> = [
  { labelEn: 'Bus Stand', labelTa: 'பஸ் ஸ்டாண்ட்', fullName: 'Dindigul Bus Stand' },
  { labelEn: 'Railway Jn', labelTa: 'ரயில்வே ஜங்ஷன்', fullName: 'Dindigul Railway Junction' },
  { labelEn: 'Malaikottai', labelTa: 'மலைக்கோட்டை', fullName: 'Dindigul Rockfort' },
  { labelEn: 'Palani', labelTa: 'பழனி', fullName: 'Palani Murugan Temple' },
  { labelEn: 'Kodaikanal', labelTa: 'கொடைக்கானல்', fullName: 'Kodaikanal Hill Station' },
  { labelEn: 'Madurai Airport', labelTa: 'மதுரை ஏர்போர்ட்', fullName: 'Madurai Airport (IXM)' }
];

const SAMPLE_TAMIL_QUERY =
  'நாங்க அஞ்சு பேர் பஸ் ஸ்டாண்ட்ல இருக்கோம், சாயந்திரம் 5 மணிக்கு பழனிக்கு போகணும், கோயிலை சுத்தி பார்த்துட்டு திரும்ப திண்டுக்கல் பஸ் ஸ்டாண்ட்லயே விட்ரனும், என்னென்ன கார் இருக்கு?';

interface ConfirmedDispatchState {
  booking: Booking;
  assignedVehicle: FleetVehicle;
  acVariant: AcVariant;
  routeMode: TripRouteMode;
  fareInr: number;
  dispatchStatus: 'AWAITING_ACCEPT' | 'ACCEPTED' | 'REASSIGNING' | 'NO_FALLBACK';
  remainingSec: number;
  fallbackHistory: string[];
  declinedVehicleIds: string[];
}

export const BookCabView: React.FC<BookCabViewProps> = ({
  strings,
  tariffs,
  vehicles,
  existingBookings,
  availableCabsCount,
  rebookPreset,
  onConsumeRebookPreset,
  onCreateBooking,
  onAssignBookingVehicle,
  onNavigateTrips,
  onNavigateTrack,
  onNavigateFleet,
  onNotify
}) => {
  const isTa = strings.language === 'ta';
  const [step, setStep] = useState<1 | 2 | 3>(1);

  // Page 1: Trip Blueprint state
  const [pickupLocation, setPickupLocation] = useState('Dindigul Bus Stand');
  const [dropLocation, setDropLocation] = useState('Palani Murugan Temple');
  const [activeLocTarget, setActiveLocTarget] = useState<'pickup' | 'drop'>('drop');
  const [isoDate, setIsoDate] = useState(todayIsoDate);
  const [pickupTime, setPickupTime] = useState(() => currentPickupTime12h());
  const [routeMode, setRouteMode] = useState<TripRouteMode>('ONE_WAY');
  const [passengerCount, setPassengerCount] = useState(4);
  const [hasSightseeingHalt, setHasSightseeingHalt] = useState(false);
  const [locatingGps, setLocatingGps] = useState(false);
  const [gpsStatusNote, setGpsStatusNote] = useState<string | null>(null);

  // Bilingual AI Trip & Fleet Business Consultant state (Page 1)
  const [aiPrompt, setAiPrompt] = useState('');
  const [aiParsing, setAiParsing] = useState(false);
  const [aiParsedBanner, setAiParsedBanner] = useState<ParsedQuickBooking | null>(null);
  const [aiConsultantReply, setAiConsultantReply] = useState<TravelConsultantReply | null>(null);
  const [showConsultantModal, setShowConsultantModal] = useState(false);
  const [voiceModeEnabled, setVoiceModeEnabled] = useState(false);
  const [ttsSpeaking, setTtsSpeaking] = useState(false);
  const [voiceListening, setVoiceListening] = useState(false);
  const [voiceLang, setVoiceLang] = useState<'ta-IN' | 'en-IN'>(() =>
    isTa ? 'ta-IN' : 'en-IN'
  );
  const recognitionRef = useRef<SpeechRecognitionLike | null>(null);

  // Page 2: Car & AC/Non-AC Variant selection state
  const [selectedVehicleId, setSelectedVehicleId] = useState<string>('');
  const [acVariantByVehicle, setAcVariantByVehicle] = useState<Record<string, AcVariant>>({});
  const [aiCarAdvice, setAiCarAdvice] = useState<{
    title: string;
    advice: string;
    usedCloudAi: boolean;
  } | null>(null);
  const [loadingCarAdvice, setLoadingCarAdvice] = useState(false);

  // Page 3: Confirmation, OTP & Auto-Dispatch state
  const [customerName, setCustomerName] = useState('');
  const [customerMobile, setCustomerMobile] = useState('');
  const [otpSent, setOtpSent] = useState(false);
  const [generatedOtp, setGeneratedOtp] = useState('');
  const [enteredOtp, setEnteredOtp] = useState('');
  const [otpError, setOtpError] = useState<string | null>(null);
  const [stepError, setStepError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [confirmedState, setConfirmedState] = useState<ConfirmedDispatchState | null>(null);
  const [showWhatsAppModal, setShowWhatsAppModal] = useState(false);

  useEffect(() => {
    setVoiceLang(isTa ? 'ta-IN' : 'en-IN');
  }, [isTa]);

  useEffect(() => {
    if (!rebookPreset) return;
    setPickupLocation(rebookPreset.pickup);
    setDropLocation(rebookPreset.drop);
    setPassengerCount(Math.min(16, Math.max(1, rebookPreset.passengers)));
    setConfirmedState(null);
    setStep(1);
    onConsumeRebookPreset?.();
  }, [rebookPreset, onConsumeRebookPreset]);

  useEffect(() => {
    return () => {
      stopConsultantSpeech();
      try {
        recognitionRef.current?.stop();
      } catch {
        // ignore cleanup error
      }
    };
  }, []);

  const tripType = useMemo(
    () => inferTripTypeFromRoute(pickupLocation, dropLocation),
    [pickupLocation, dropLocation]
  );

  const journeyDateEpochDay = useMemo(() => isoDateToEpochDay(isoDate), [isoDate]);

  // Real-Time Slot Availability Engine (filters all 20 TN57 cabs by time overlap + seat capacity + duty/status)
  const slotResult = useMemo(
    () =>
      evaluateFleetSlotAvailability({
        vehicles,
        existingBookings,
        tariffs,
        pickup: pickupLocation,
        drop: dropLocation,
        tripType,
        routeMode,
        journeyDateEpochDay,
        pickupTime12h: pickupTime,
        passengerCount,
        hasSightseeingHalt
      }),
    [
      vehicles,
      existingBookings,
      tariffs,
      pickupLocation,
      dropLocation,
      tripType,
      routeMode,
      journeyDateEpochDay,
      pickupTime,
      passengerCount,
      hasSightseeingHalt
    ]
  );

  // Keep selectedVehicleId synced with activeOffers
  useEffect(() => {
    if (slotResult.activeOffers.length === 0) {
      setSelectedVehicleId('');
      return;
    }
    if (!slotResult.activeOffers.some((o) => o.vehicle.id === selectedVehicleId)) {
      setSelectedVehicleId(slotResult.activeOffers[0].vehicle.id);
    }
  }, [slotResult.activeOffers, selectedVehicleId]);

  const selectedOffer: SlotVehicleOffer | undefined = useMemo(
    () =>
      slotResult.activeOffers.find((o) => o.vehicle.id === selectedVehicleId) ??
      slotResult.activeOffers[0],
    [slotResult.activeOffers, selectedVehicleId]
  );

  const getAcVariant = useCallback(
    (vehicleId: string): AcVariant => acVariantByVehicle[vehicleId] ?? 'AC',
    [acVariantByVehicle]
  );

  const setAcVariantForVehicle = (vehicleId: string, variant: AcVariant) => {
    setAcVariantByVehicle((prev) => ({ ...prev, [vehicleId]: variant }));
  };

  const selectedAcVariant: AcVariant = selectedOffer
    ? getAcVariant(selectedOffer.vehicle.id)
    : 'AC';

  const selectedFinalFareInr = selectedOffer
    ? selectedAcVariant === 'AC'
      ? selectedOffer.acFareInr
      : selectedOffer.nonAcFareInr
    : 0;

  const isOtpVerified = otpSent && enteredOtp.trim().length === 4 && enteredOtp.trim() === generatedOtp;

  // --- 1-Tap GPS "Use My Current Location" (OpenStreetMap Nominatim) ---
  const handleUseCurrentLocation = () => {
    setStepError(null);
    setLocatingGps(true);
    setGpsStatusNote(null);

    const applyCoords = async (lat: number, lng: number, notePrefix: string) => {
      try {
        const readable = await reverseGeocodeNominatim(lat, lng);
        setPickupLocation(readable);
        setGpsStatusNote(`${notePrefix}: ${readable}`);
        onNotify?.(isTa ? `GPS இடம் அமைக்கப்பட்டது: ${readable}` : `Pickup set via GPS: ${readable}`);
      } finally {
        setLocatingGps(false);
      }
    };

    if (typeof navigator === 'undefined' || !navigator.geolocation) {
      void applyCoords(10.3624, 77.9752, isTa ? 'திண்டுக்கல் GPS' : 'Dindigul Hub');
      return;
    }

    navigator.geolocation.getCurrentPosition(
      (pos) => {
        void applyCoords(
          pos.coords.latitude,
          pos.coords.longitude,
          isTa ? 'நேரடி GPS' : 'Live GPS'
        );
      },
      () => {
        // Graceful fallback to Dindigul Town Center if permission denied or desktop without GPS
        void applyCoords(10.3624, 77.9752, isTa ? 'திண்டுக்கல் மையம்' : 'Dindigul Center');
      },
      { enableHighAccuracy: true, timeout: 6000, maximumAge: 15000 }
    );
  };

  const applyConsultantReplyToWizard = useCallback(
    (reply: TravelConsultantReply, goToStep2 = false) => {
      const parsed = reply.extractedBooking;
      setPickupLocation(parsed.pickup);
      setDropLocation(parsed.drop);
      setIsoDate(parsed.isoDate);
      setPickupTime(parsed.time);
      setRouteMode(parsed.routeMode);
      setPassengerCount(Math.min(16, Math.max(1, parsed.passengers)));
      setHasSightseeingHalt(parsed.hasSightseeingHalt);
      if (reply.recommendedVehicleId) {
        setSelectedVehicleId(reply.recommendedVehicleId);
        setAcVariantByVehicle((prev) => ({
          ...prev,
          [reply.recommendedVehicleId]: parsed.acVariant
        }));
      }
      setAiParsedBanner(parsed);
      setAiConsultantReply(reply);
      if (goToStep2) {
        setStepError(null);
        setStep(2);
      }
    },
    []
  );

  const handleConfirmConsultantDispatch = useCallback(
    async (
      reply: TravelConsultantReply,
      contact: { customerName: string; customerMobile: string }
    ): Promise<string | null> => {
      const parsed = reply.extractedBooking;
      const bd = reply.fareBreakdown;
      const mobile = normalizePhoneDigits(contact.customerMobile) || '9842100000';
      const name = contact.customerName.trim() || 'AI Consultant Customer';

      const notes = buildBookingWizardNotes({
        routeMode: parsed.routeMode,
        acVariant: bd.acVariant,
        durationMinutes: Math.max(120, bd.tripDays * 360),
        selectedModel: reply.recommendedCabTitle,
        otpVerified: false,
        extraNotes: `${parsed.notes} | AI Consultant (${bd.billedKm} km @ ₹${bd.appliedPerKmRateInr}/km)`
      });

      const payload: CreateBookingPayload = {
        customerName: name,
        customerMobile: mobile,
        pickupLocation: parsed.pickup,
        dropLocation: parsed.drop,
        tripType: parsed.tripType,
        journeyDate: formatIsoDateDisplay(parsed.isoDate),
        journeyDateEpochDay: isoDateToEpochDay(parsed.isoDate),
        pickupTime: parsed.time,
        passengerCount: parsed.passengers,
        vehicleCategory: parsed.vehicleCategory,
        estimatedDistanceKm: bd.billedKm,
        estimatedFareInr: bd.totalEstimatedFareInr,
        notes
      };

      const bookingRef = await onCreateBooking(payload);
      const matchedVehicle = vehicles.find((v) => v.id === reply.recommendedVehicleId);
      if (matchedVehicle) {
        const createdObj: Booking = {
          id: bookingRef,
          workspaceId: '',
          bookingRef,
          customerName: payload.customerName,
          customerMobile: payload.customerMobile,
          pickupLocation: payload.pickupLocation,
          dropLocation: payload.dropLocation,
          tripType: payload.tripType,
          journeyDate: payload.journeyDate,
          journeyDateEpochDay: payload.journeyDateEpochDay,
          pickupTime: payload.pickupTime,
          passengerCount: payload.passengerCount,
          vehicleCategory: payload.vehicleCategory,
          status: 'PENDING',
          assignedVehicleId: '',
          assignedVehicleReg: '',
          assignedDriverName: '',
          assignedDriverMobile: '',
          estimatedDistanceKm: payload.estimatedDistanceKm,
          estimatedFareInr: payload.estimatedFareInr,
          finalFareInr: 0,
          etaMinutes: 10,
          progressPercent: 0,
          notes: payload.notes
        };
        try {
          await onAssignBookingVehicle(createdObj, matchedVehicle);
        } catch {
          // Booking stays in Owner's Fleet dispatch queue cleanly
        }
      }
      onNotify?.(
        reply.detectedLanguage === 'ta'
          ? `முன்பதிவு ${bookingRef} உருவாக்கப்பட்டு ஃப்ளீட் வரிசைக்கு அனுப்பப்பட்டது!`
          : `Booking ${bookingRef} auto-filled & dispatched to Owner's Fleet queue!`
      );
      return bookingRef;
    },
    [onAssignBookingVehicle, onCreateBooking, onNotify, vehicles]
  );

  // --- Bilingual AI Trip & Fleet Business Consultant (Text + Voice + Strict Language Mirroring) ---
  const handleRunAiConcierge = async (overrideText?: string, fromVoice = false) => {
    const query = (overrideText ?? aiPrompt).trim();
    if (!query) return;
    setAiParsing(true);
    setStepError(null);
    try {
      const reply = await consultTravelAndFleet(query, strings.language, {
        vehicles,
        existingBookings,
        tariffs
      });
      applyConsultantReplyToWizard(reply, false);
      onNotify?.(reply.extractedBooking.summaryText);
      if (fromVoice || voiceModeEnabled) {
        setTtsSpeaking(true);
        speakConsultantText(reply.spokenScript, reply.ttsLocale, {
          onStart: () => setTtsSpeaking(true),
          onEnd: () => setTtsSpeaking(false)
        });
      }
    } finally {
      setAiParsing(false);
    }
  };

  const handleToggleVoice = () => {
    if (voiceListening) {
      recognitionRef.current?.stop();
      setVoiceListening(false);
      return;
    }
    const w = window as SpeechWindow;
    const SpeechCtor = w.SpeechRecognition ?? w.webkitSpeechRecognition;
    if (!SpeechCtor) {
      setAiPrompt(SAMPLE_TAMIL_QUERY);
      void handleRunAiConcierge(SAMPLE_TAMIL_QUERY, true);
      onNotify?.(
        isTa
          ? 'உலாவியில் குரல் ஆதரவு இல்லை — பழனி 5 பேர் மாதிரி கோரிக்கை நிரப்பப்பட்டது.'
          : 'Browser speech API unavailable — loaded Tamil Palani sample request.'
      );
      return;
    }

    try {
      const rec = new SpeechCtor();
      rec.lang = voiceLang;
      rec.interimResults = false;
      rec.maxAlternatives = 1;
      rec.onresult = (ev) => {
        const transcript = ev.results[0]?.[0]?.transcript?.trim() ?? '';
        if (transcript) {
          setAiPrompt(transcript);
          void handleRunAiConcierge(transcript, true);
        }
      };
      rec.onerror = () => setVoiceListening(false);
      rec.onend = () => setVoiceListening(false);
      recognitionRef.current = rec;
      setVoiceListening(true);
      rec.start();
    } catch {
      setVoiceListening(false);
    }
  };

  // --- Step transitions ---
  const handleGoStep2 = () => {
    setStepError(null);
    const p = pickupLocation.trim();
    const d = dropLocation.trim();
    if (p.length < 2) {
      setStepError(strings.errPickupRequired);
      return;
    }
    if (d.length < 2) {
      setStepError(strings.errDropRequired);
      return;
    }
    if (p.toLowerCase() === d.toLowerCase()) {
      setStepError(strings.errSamePickupDrop);
      return;
    }
    if (journeyDateEpochDay < currentEpochDay()) {
      setStepError(strings.errPastDate);
      return;
    }
    setAiCarAdvice(null);
    setStep(2);
  };

  const handleGoStep3 = () => {
    setStepError(null);
    if (!selectedOffer) {
      setStepError(
        isTa
          ? 'தயவுசெய்து ஒரு தயார் காரை தேர்ந்தெடுக்கவும்.'
          : 'Please select an available vehicle to proceed.'
      );
      return;
    }
    setStep(3);
  };

  const handleAskAiAboutCars = async () => {
    setLoadingCarAdvice(true);
    try {
      const res = await explainAvailableCars({
        offers: slotResult.activeOffers,
        pickup: pickupLocation,
        drop: dropLocation,
        routeMode,
        passengers: passengerCount,
        durationLabel: slotResult.duration.formattedDuration,
        language: strings.language
      });
      setAiCarAdvice(res);
    } finally {
      setLoadingCarAdvice(false);
    }
  };

  const handleShiftOneHour = () => {
    const t24 = format12hTo24h(pickupTime);
    const [hStr, mStr] = t24.split(':');
    const nextH = (Number(hStr) + 1) % 24;
    setPickupTime(format24hTo12h(`${String(nextH).padStart(2, '0')}:${mStr}`));
  };

  // --- Inline OTP flow on Page 3 ---
  const handleSendOtp = () => {
    setOtpError(null);
    setStepError(null);
    if (!isValidIndianMobile(normalizePhoneDigits(customerMobile))) {
      setOtpError(strings.errInvalidMobile);
      return;
    }
    // Deterministic-length 4-digit OTP (1000..9999)
    const code = String(Math.floor(1000 + Math.random() * 9000));
    setGeneratedOtp(code);
    setEnteredOtp('');
    setOtpSent(true);
    onNotify?.(
      isTa
        ? `OTP ${code} உங்கள் எண் ${customerMobile} க்கு அனுப்பப்பட்டது.`
        : `4-digit OTP ${code} sent to ${customerMobile}.`
    );
  };

  // --- Auto-Fallback Reassignment Engine (60-second timeout OR Owner/Driver marks Unavailable) ---
  const triggerAutoFallback = useCallback(
    async (reason: 'TIMEOUT' | 'UNAVAILABLE') => {
      if (!confirmedState || confirmedState.dispatchStatus !== 'AWAITING_ACCEPT') return;

      const currentVeh = confirmedState.assignedVehicle;
      const nextDeclined = Array.from(
        new Set([...confirmedState.declinedVehicleIds, currentVeh.id])
      );
      const excludedSet = new Set(nextDeclined);

      setConfirmedState((prev) =>
        prev ? { ...prev, dispatchStatus: 'REASSIGNING' } : prev
      );

      // Re-evaluate slot availability excluding declined/timed-out cars
      const refreshedSlots = evaluateFleetSlotAvailability({
        vehicles,
        existingBookings: existingBookings.filter(
          (b) => b.bookingRef !== confirmedState.booking.bookingRef
        ),
        tariffs,
        pickup: confirmedState.booking.pickupLocation,
        drop: confirmedState.booking.dropLocation,
        tripType: confirmedState.booking.tripType,
        routeMode: confirmedState.routeMode,
        journeyDateEpochDay: confirmedState.booking.journeyDateEpochDay,
        pickupTime12h: confirmedState.booking.pickupTime,
        passengerCount: confirmedState.booking.passengerCount,
        hasSightseeingHalt,
        excludedVehicleIds: excludedSet
      });

      // Prefer same seat category first, otherwise closest active matching car
      const sameCategoryNext =
        refreshedSlots.activeOffers.find(
          (o) => o.seatCategory === confirmedState.booking.vehicleCategory
        ) ?? refreshedSlots.activeOffers[0];

      if (!sameCategoryNext) {
        setConfirmedState((prev) =>
          prev
            ? {
                ...prev,
                dispatchStatus: 'NO_FALLBACK',
                declinedVehicleIds: nextDeclined,
                fallbackHistory: [
                  ...prev.fallbackHistory,
                  `${currentVeh.modelName} (${currentVeh.regNumber}) ${
                    reason === 'TIMEOUT' ? 'did not respond in 60s' : 'marked unavailable'
                  } — escalated to 24x7 Dindigul Desk.`
                ]
              }
            : prev
        );
        onNotify?.('Escalated to Dindigul 24x7 Dispatch Desk (0451-2 888 777).');
        return;
      }

      const nextVeh = sameCategoryNext.vehicle;
      const liveBooking =
        existingBookings.find((b) => b.bookingRef === confirmedState.booking.bookingRef) ??
        confirmedState.booking;

      const updatedBookingObj: Booking = {
        ...liveBooking,
        status: 'ASSIGNED',
        assignedVehicleId: nextVeh.id,
        assignedVehicleReg: nextVeh.regNumber,
        assignedDriverName: nextVeh.driverName,
        assignedDriverMobile: nextVeh.driverMobile
      };

      try {
        await onAssignBookingVehicle(liveBooking, nextVeh);
      } catch {
        // Fallback smoothly even if offline queue delays batch
      }

      const nextFare =
        confirmedState.acVariant === 'AC'
          ? sameCategoryNext.acFareInr
          : sameCategoryNext.nonAcFareInr;

      const eventNote =
        reason === 'TIMEOUT'
          ? `60s auto-fallback: ${currentVeh.modelName} (${currentVeh.regNumber}) released → reassigned to ${nextVeh.modelName} (${nextVeh.regNumber}, ${nextVeh.driverName}).`
          : `Driver unavailable: ${currentVeh.modelName} (${currentVeh.regNumber}) released → reassigned to ${nextVeh.modelName} (${nextVeh.regNumber}, ${nextVeh.driverName}).`;

      setConfirmedState((prev) =>
        prev
          ? {
              ...prev,
              booking: updatedBookingObj,
              assignedVehicle: nextVeh,
              fareInr: nextFare,
              dispatchStatus: 'AWAITING_ACCEPT',
              remainingSec: 60,
              declinedVehicleIds: nextDeclined,
              fallbackHistory: [...prev.fallbackHistory, eventNote]
            }
          : prev
      );
      onNotify?.(eventNote);
    },
    [
      confirmedState,
      vehicles,
      existingBookings,
      tariffs,
      hasSightseeingHalt,
      onAssignBookingVehicle,
      onNotify
    ]
  );

  // Live 60-second Auto-Fallback countdown timer
  useEffect(() => {
    if (!confirmedState || confirmedState.dispatchStatus !== 'AWAITING_ACCEPT') return;
    if (confirmedState.remainingSec <= 0) {
      void triggerAutoFallback('TIMEOUT');
      return;
    }
    const id = window.setInterval(() => {
      setConfirmedState((prev) => {
        if (!prev || prev.dispatchStatus !== 'AWAITING_ACCEPT') return prev;
        return { ...prev, remainingSec: Math.max(0, prev.remainingSec - 1) };
      });
    }, 1000);
    return () => window.clearInterval(id);
  }, [confirmedState?.dispatchStatus, confirmedState?.remainingSec, triggerAutoFallback]);

  // --- Final Booking Confirmation + Immediate Auto-Dispatch ---
  const handleConfirmBooking = async () => {
    setStepError(null);
    if (!selectedOffer) {
      setStepError('No active cab selected.');
      return;
    }
    if (!isOtpVerified) {
      setOtpError(
        isTa
          ? 'சரியான 4 இலக்க OTP எண்ணை உள்ளிடவும்.'
          : 'Please verify the 4-digit OTP to unlock booking confirmation.'
      );
      return;
    }

    const finalCustomerName = customerName.trim() || 'MAX TRACK Guest';
    const validation = validateBookingInput({
      customerName: finalCustomerName,
      customerMobile,
      pickupLocation,
      dropLocation,
      journeyDateEpochDay,
      todayEpochDay: currentEpochDay(),
      pickupTime,
      passengerCount,
      existingBookings
    });
    if (!validation.valid) {
      setStepError(validation.message);
      return;
    }

    setSubmitting(true);
    try {
      const notes = buildBookingWizardNotes({
        routeMode,
        acVariant: selectedAcVariant,
        durationMinutes: slotResult.duration.totalMinutes,
        selectedModel: selectedOffer.vehicle.modelName,
        otpVerified: true,
        extraNotes: hasSightseeingHalt ? 'Sightseeing/Temple halt' : undefined
      });

      const payload: CreateBookingPayload = {
        customerName: finalCustomerName,
        customerMobile: normalizePhoneDigits(customerMobile),
        pickupLocation: pickupLocation.trim(),
        dropLocation: dropLocation.trim(),
        tripType,
        journeyDate: formatIsoDateDisplay(isoDate),
        journeyDateEpochDay,
        pickupTime,
        passengerCount,
        vehicleCategory: selectedOffer.seatCategory,
        estimatedDistanceKm: slotResult.duration.billedDistanceKm,
        estimatedFareInr: selectedFinalFareInr,
        notes
      };

      const ref = await onCreateBooking(payload);

      // Build immediate booking object matching Firestore doc id (`bkg_${ref.toLowerCase()}`)
      const createdBooking: Booking = {
        id: `bkg_${ref.toLowerCase()}`,
        workspaceId: selectedOffer.vehicle.workspaceId,
        bookingRef: ref,
        customerName: payload.customerName,
        customerMobile: payload.customerMobile,
        pickupLocation: payload.pickupLocation,
        dropLocation: payload.dropLocation,
        tripType: payload.tripType,
        journeyDate: payload.journeyDate,
        journeyDateEpochDay: payload.journeyDateEpochDay,
        pickupTime: payload.pickupTime,
        passengerCount: payload.passengerCount,
        vehicleCategory: payload.vehicleCategory,
        status: 'PENDING',
        assignedVehicleId: '',
        assignedVehicleReg: '',
        assignedDriverName: '',
        assignedDriverMobile: '',
        estimatedDistanceKm: payload.estimatedDistanceKm,
        estimatedFareInr: payload.estimatedFareInr,
        finalFareInr: 0,
        etaMinutes: 10,
        progressPercent: 0,
        notes: payload.notes
      };

      // Auto-dispatch to the chosen active vehicle right away
      try {
        await onAssignBookingVehicle(createdBooking, selectedOffer.vehicle);
      } catch {
        // Proceed with confirmation even if dispatch update retries asynchronously
      }

      const assignedBooking: Booking = {
        ...createdBooking,
        status: 'ASSIGNED',
        assignedVehicleId: selectedOffer.vehicle.id,
        assignedVehicleReg: selectedOffer.vehicle.regNumber,
        assignedDriverName: selectedOffer.vehicle.driverName,
        assignedDriverMobile: selectedOffer.vehicle.driverMobile
      };

      setConfirmedState({
        booking: assignedBooking,
        assignedVehicle: selectedOffer.vehicle,
        acVariant: selectedAcVariant,
        routeMode,
        fareInr: selectedFinalFareInr,
        dispatchStatus: 'AWAITING_ACCEPT',
        remainingSec: 60,
        fallbackHistory: [],
        declinedVehicleIds: []
      });
    } catch (err) {
      setStepError(err instanceof Error ? err.message : 'Unable to confirm booking.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleResetWizard = () => {
    setConfirmedState(null);
    setOtpSent(false);
    setGeneratedOtp('');
    setEnteredOtp('');
    setOtpError(null);
    setStepError(null);
    setAiCarAdvice(null);
    setStep(1);
  };

  const liveConfirmedBooking = useMemo(() => {
    if (!confirmedState) return null;
    return (
      existingBookings.find((b) => b.bookingRef === confirmedState.booking.bookingRef) ??
      confirmedState.booking
    );
  }, [confirmedState, existingBookings]);

  return (
    <div className="mt-wizard-shell" data-testid="book-cab-wizard">
      {/* Compact 3-Step Interactive Progress Header */}
      <div className="mt-wizard-stepper" role="tablist" aria-label="Booking Steps">
        {[
          { num: 1 as const, en: '1. Trip', ta: '1. பயணம்' },
          { num: 2 as const, en: '2. Cars', ta: '2. கார்கள்' },
          { num: 3 as const, en: '3. Confirm', ta: '3. உறுதி' }
        ].map((item) => {
          const isCurrent = step === item.num;
          const isDone = step > item.num || Boolean(confirmedState);
          const canJump =
            !confirmedState &&
            (item.num === 1 ||
              (item.num === 2 && pickupLocation.trim().length >= 2 && dropLocation.trim().length >= 2) ||
              (item.num === 3 && Boolean(selectedOffer)));
          return (
            <button
              key={item.num}
              type="button"
              role="tab"
              aria-selected={isCurrent}
              disabled={!canJump}
              className={`mt-wizard-step-pill ${isCurrent ? 'active' : isDone ? 'done' : ''}`}
              onClick={() => {
                if (!canJump) return;
                setStepError(null);
                setStep(item.num);
              }}
              data-testid={`wizard-tab-${item.num}`}
            >
              <span className="mt-wizard-step-num">{isDone && !isCurrent ? '✓' : item.num}</span>
              <span>{isTa ? item.ta : item.en}</span>
            </button>
          );
        })}
      </div>

      {/* Inline Validation Error Pill */}
      {stepError && (
        <div
          className="mt-banner mt-banner-red"
          style={{ padding: '7px 10px', fontSize: 11.5, flexShrink: 0 }}
          role="alert"
          data-testid="wizard-error"
        >
          <span>{stepError}</span>
          <button
            type="button"
            className="mt-icon-btn"
            style={{ minWidth: 26, minHeight: 26 }}
            onClick={() => setStepError(null)}
            aria-label="Close error"
          >
            <X size={13} />
          </button>
        </div>
      )}

      {/* ==================================================================== */}
      {/* PAGE 1: TRIP BLUEPRINT (Zero-Scroll Layout)                          */}
      {/* ==================================================================== */}
      {step === 1 && (
        <div className="mt-wizard-stage" data-testid="wizard-step-1">
          {/* Bilingual Live Gemini Travel & Fleet Business Consultant Bar */}
          <div className="mt-wizard-card mt-wizard-card-gold" style={{ flexShrink: 0 }}>
            <div className="mt-row" style={{ marginBottom: 6 }}>
              <span className="mt-row-start" style={{ gap: 5 }}>
                <Sparkles size={13} color="#ffc107" />
                <span style={{ fontSize: 11, fontWeight: 800, color: '#ffc107', letterSpacing: 0.4 }}>
                  {isTa ? 'AI பயண & பிசினஸ் ஆலோசகர் (தமிழ் ⇄ EN)' : 'LIVE AI TRAVEL CONSULTANT (TA ⇄ EN)'}
                </span>
              </span>
              <div className="mt-row-start" style={{ gap: 5 }}>
                <button
                  type="button"
                  className="mt-chip"
                  style={{ fontSize: 9.5, padding: '2px 7px', borderColor: voiceModeEnabled ? '#ffc107' : undefined }}
                  onClick={() => {
                    const next = !voiceModeEnabled;
                    if (!next) {
                      stopConsultantSpeech();
                      setTtsSpeaking(false);
                    }
                    setVoiceModeEnabled(next);
                  }}
                  data-testid="ai-tts-mode-toggle"
                  aria-label="Toggle voice readout mode"
                >
                  {voiceModeEnabled ? <Volume2 size={11} color="#ffc107" /> : <VolumeX size={11} />}
                  <span>{voiceModeEnabled ? 'TTS' : 'MUTE'}</span>
                </button>
                <button
                  type="button"
                  className="mt-chip active"
                  style={{ fontSize: 9.5, padding: '2px 8px' }}
                  onClick={() => setShowConsultantModal(true)}
                  data-testid="open-travel-consultant-btn"
                >
                  <Sparkles size={10} />
                  <span>{isTa ? `ஆலோசனை • ${availableCabsCount}` : `CONSULTANT • ${availableCabsCount}`}</span>
                </button>
              </div>
            </div>

            <div style={{ display: 'flex', gap: 5, alignItems: 'center' }}>
              <input
                type="text"
                className="mt-wizard-input-sm"
                style={{ flex: 1, fontSize: 12 }}
                value={aiPrompt}
                onChange={(e) => setAiPrompt(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') {
                    e.preventDefault();
                    void handleRunAiConcierge();
                  }
                }}
                placeholder={
                  isTa
                    ? 'எ.கா: சபரிமலை 2 நாள் 7 பேருக்கு ஏசி கார்...'
                    : 'Ask: "Sabarimala 2 days for 7 people in AC" or Tamil...'
                }
                data-testid="ai-concierge-input"
              />
              <button
                type="button"
                className="mt-icon-btn"
                style={{
                  minWidth: 38,
                  minHeight: 38,
                  borderRadius: 10,
                  borderColor: voiceListening ? '#ff5252' : 'rgba(0,229,255,0.45)',
                  background: voiceListening ? 'rgba(255,82,82,0.2)' : undefined
                }}
                onClick={handleToggleVoice}
                aria-label="Voice input Tamil or English"
                data-testid="ai-voice-btn"
              >
                {voiceListening ? <MicOff size={15} color="#ff5252" /> : <Mic size={15} color="#00e5ff" />}
              </button>
              <button
                type="button"
                className="mt-pill-btn mt-pill-gold"
                style={{ minHeight: 38, padding: '0 11px', fontSize: 11.5 }}
                disabled={aiParsing || !aiPrompt.trim()}
                onClick={() => void handleRunAiConcierge()}
                data-testid="ai-concierge-parse-btn"
              >
                <Sparkles size={13} />
                <span>{aiParsing ? '...' : isTa ? 'கேள்' : 'ASK'}</span>
              </button>
            </div>

            {/* One-tap Tamil & English Consultant sample chips OR Live Consultant Summary Card */}
            {!aiParsedBanner ? (
              <div className="mt-row-start" style={{ marginTop: 5, gap: 6, flexWrap: 'nowrap', overflowX: 'auto' }}>
                <button
                  type="button"
                  className="mt-chip"
                  style={{ fontSize: 10.5, padding: '3px 8px', whiteSpace: 'nowrap' }}
                  onClick={() => {
                    setAiPrompt(SAMPLE_TAMIL_QUERY);
                    void handleRunAiConcierge(SAMPLE_TAMIL_QUERY);
                  }}
                  data-testid="ai-sample-tamil-btn"
                >
                  ✨ &quot;5 பேர் பழனி கோயில் போய் வர 5 PM&quot;
                </button>
                <button
                  type="button"
                  className="mt-chip"
                  style={{ fontSize: 10.5, padding: '3px 8px', whiteSpace: 'nowrap' }}
                  onClick={() => {
                    const q = 'Sabarimala 2 days for 7 people in AC';
                    setAiPrompt(q);
                    void handleRunAiConcierge(q);
                  }}
                  data-testid="ai-sample-sabarimala-btn"
                >
                  ✨ &quot;Sabarimala 2d • 7 Pax AC&quot;
                </button>
              </div>
            ) : (
              <div
                style={{
                  marginTop: 6,
                  padding: '7px 9px',
                  borderRadius: 10,
                  background: 'rgba(0, 229, 255, 0.1)',
                  border: '1px solid rgba(0, 229, 255, 0.38)',
                  fontSize: 11,
                  lineHeight: 1.35
                }}
                data-testid="ai-parsed-banner"
              >
                <div className="mt-row" style={{ gap: 4 }}>
                  <strong className="mt-gold-text">{aiParsedBanner.summaryText}</strong>
                  <div className="mt-row-start" style={{ gap: 4 }}>
                    <span className="mt-badge mt-badge-cyan" style={{ fontSize: 9, padding: '1px 5px' }}>
                      {aiParsedBanner.detectedLanguage === 'ta' ? 'தமிழ் • ta-IN' : 'EN • en-IN'}
                    </span>
                    <button
                      type="button"
                      onClick={() => {
                        stopConsultantSpeech();
                        setTtsSpeaking(false);
                        setAiParsedBanner(null);
                        setAiConsultantReply(null);
                      }}
                      style={{
                        background: 'none',
                        border: 'none',
                        color: '#a7bce2',
                        cursor: 'pointer',
                        padding: 2
                      }}
                      aria-label="Clear AI summary"
                    >
                      <X size={12} />
                    </button>
                  </div>
                </div>
                {aiConsultantReply ? (
                  <div style={{ marginTop: 4 }}>
                    <div style={{ color: '#e6f0ff', fontSize: 10.5 }}>
                      {aiConsultantReply.recommendedCabTitle} •{' '}
                      <strong className="mt-gold-text">
                        {formatInr(aiConsultantReply.fareBreakdown.totalEstimatedFareInr)}
                      </strong>{' '}
                      ({aiConsultantReply.fareBreakdown.roundTripDistanceKm} km)
                    </div>
                    <div className="mt-row-start" style={{ marginTop: 5, gap: 5, flexWrap: 'wrap' }}>
                      <button
                        type="button"
                        className="mt-chip active"
                        style={{ fontSize: 10, padding: '3px 8px' }}
                        onClick={() => setShowConsultantModal(true)}
                        data-testid="ai-banner-open-plan-btn"
                      >
                        <Sparkles size={10} />
                        <span>
                          {aiConsultantReply.detectedLanguage === 'ta'
                            ? 'முழு கட்டண விவரம் & உறுதி'
                            : 'Full Plan & Confirm'}
                        </span>
                      </button>
                      <button
                        type="button"
                        className="mt-chip"
                        style={{ fontSize: 10, padding: '3px 8px' }}
                        onClick={() => {
                          if (ttsSpeaking) {
                            stopConsultantSpeech();
                            setTtsSpeaking(false);
                          } else {
                            setTtsSpeaking(true);
                            speakConsultantText(aiConsultantReply.spokenScript, aiConsultantReply.ttsLocale, {
                              onStart: () => setTtsSpeaking(true),
                              onEnd: () => setTtsSpeaking(false)
                            });
                          }
                        }}
                        data-testid="ai-banner-speak-btn"
                      >
                        {ttsSpeaking ? <VolumeX size={10} color="#ff5252" /> : <Volume2 size={10} color="#00e5ff" />}
                        <span>
                          {ttsSpeaking
                            ? aiConsultantReply.detectedLanguage === 'ta'
                              ? 'நிறுத்து'
                              : 'Stop'
                            : aiConsultantReply.detectedLanguage === 'ta'
                              ? 'குரல் பதில்'
                              : 'Speak'}
                        </span>
                      </button>
                    </div>
                  </div>
                ) : (
                  aiParsedBanner.matchingCarsSummary && (
                    <div style={{ color: '#e6f0ff', marginTop: 2, fontSize: 10.5 }}>
                      {aiParsedBanner.matchingCarsSummary}
                    </div>
                  )
                )}
              </div>
            )}
          </div>

          {/* 3-Way Location Card (GPS + Manual + Quick Dindigul Presets) */}
          <div className="mt-wizard-card" style={{ flexShrink: 0 }}>
            <div className="mt-row" style={{ marginBottom: 6 }}>
              <span style={{ fontSize: 11, fontWeight: 800, color: '#00e5ff' }}>
                {isTa ? 'பயண வழித்தடம்' : 'ROUTE & PICKUP'}
              </span>
              <button
                type="button"
                className="mt-chip active"
                style={{ fontSize: 10.5, padding: '4px 9px', gap: 4 }}
                onClick={handleUseCurrentLocation}
                disabled={locatingGps}
                data-testid="use-my-location-btn"
              >
                <Crosshair size={12} />
                <span>
                  {locatingGps
                    ? isTa
                      ? 'கண்டறிகிறது...'
                      : 'Locating...'
                    : isTa
                      ? 'என் இருப்பிடம் (GPS)'
                      : 'Use My Current Location'}
                </span>
              </button>
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: '1fr auto', gap: 6, alignItems: 'center' }}>
              <div style={{ display: 'grid', gap: 6 }}>
                <input
                  type="text"
                  className="mt-wizard-input-sm"
                  value={pickupLocation}
                  onFocus={() => setActiveLocTarget('pickup')}
                  onChange={(e) => setPickupLocation(e.target.value)}
                  placeholder={strings.pickupLabel}
                  aria-label="Pickup Location"
                  data-testid="pickup-input"
                />
                <input
                  type="text"
                  className="mt-wizard-input-sm"
                  value={dropLocation}
                  onFocus={() => setActiveLocTarget('drop')}
                  onChange={(e) => setDropLocation(e.target.value)}
                  placeholder={strings.dropLabel}
                  aria-label="Drop Location"
                  data-testid="drop-input"
                />
              </div>
              <button
                type="button"
                className="mt-icon-btn"
                style={{ minWidth: 38, minHeight: 74, borderRadius: 10 }}
                onClick={() => {
                  setPickupLocation(dropLocation);
                  setDropLocation(pickupLocation);
                }}
                aria-label="Swap pickup and drop"
                data-testid="swap-locations-btn"
              >
                <ArrowUpDown size={15} />
              </button>
            </div>

            {gpsStatusNote && (
              <div style={{ fontSize: 10.5, color: '#00e676', marginTop: 4 }} data-testid="gps-status-note">
                📍 {gpsStatusNote}
              </div>
            )}

            {/* Quick-Tap Dindigul Presets */}
            <div className="mt-scroll-row" style={{ marginTop: 7, paddingBottom: 0 }}>
              {WIZARD_QUICK_PRESETS.map((preset) => {
                const isSelected =
                  (activeLocTarget === 'pickup' ? pickupLocation : dropLocation) === preset.fullName;
                return (
                  <button
                    key={preset.fullName}
                    type="button"
                    className={`mt-chip ${isSelected ? 'active' : ''}`}
                    style={{ fontSize: 10.5, padding: '4px 8px' }}
                    onClick={() => {
                      if (activeLocTarget === 'pickup') setPickupLocation(preset.fullName);
                      else setDropLocation(preset.fullName);
                    }}
                  >
                    {isTa ? preset.labelTa : preset.labelEn}
                  </button>
                );
              })}
            </div>
          </div>

          {/* Compact Date/Time + Trip Mode + Passengers Card */}
          <div className="mt-wizard-card" style={{ flex: 1, minHeight: 0, display: 'flex', flexDirection: 'column', justifyContent: 'space-between', gap: 7 }}>
            {/* Date & Time 2-Column Row */}
            <div className="mt-grid-2" style={{ gap: 7 }}>
              <div>
                <label
                  htmlFor="wizard-date"
                  style={{ fontSize: 10, color: '#a7bce2', fontWeight: 700, display: 'flex', alignItems: 'center', gap: 4, marginBottom: 3 }}
                >
                  <Calendar size={11} color="#00e5ff" />
                  {isTa ? 'தேதி' : 'DATE'}
                </label>
                <input
                  id="wizard-date"
                  type="date"
                  className="mt-wizard-input-sm"
                  value={isoDate}
                  min={todayIsoDate()}
                  onChange={(e) => setIsoDate(e.target.value)}
                  data-testid="date-input"
                />
              </div>
              <div>
                <label
                  htmlFor="wizard-time"
                  style={{ fontSize: 10, color: '#a7bce2', fontWeight: 700, display: 'flex', alignItems: 'center', gap: 4, marginBottom: 3 }}
                >
                  <Clock size={11} color="#ffc107" />
                  {isTa ? 'நேரம்' : 'TIME'}
                </label>
                <input
                  id="wizard-time"
                  type="time"
                  className="mt-wizard-input-sm"
                  value={format12hTo24h(pickupTime)}
                  onChange={(e) => setPickupTime(format24hTo12h(e.target.value))}
                  data-testid="time-input"
                />
              </div>
            </div>

            {/* One-Way vs Round-Trip Toggle */}
            <div className="mt-grid-2" style={{ gap: 6 }}>
              <button
                type="button"
                className={`mt-chip ${routeMode === 'ONE_WAY' ? 'active' : ''}`}
                style={{ justifyContent: 'center', minHeight: 36, fontSize: 11.5 }}
                onClick={() => setRouteMode('ONE_WAY')}
                data-testid="mode-one-way"
              >
                {isTa ? 'ஒரு வழி (One-Way)' : 'One-Way (Single Trip)'}
              </button>
              <button
                type="button"
                className={`mt-chip ${routeMode === 'ROUND_TRIP' ? 'active' : ''}`}
                style={{ justifyContent: 'center', minHeight: 36, fontSize: 11.5 }}
                onClick={() => setRouteMode('ROUND_TRIP')}
                data-testid="mode-round-trip"
              >
                {isTa ? 'போய் வர (Round-Trip)' : 'Round-Trip (Return)'}
              </button>
            </div>

            {/* Passenger Quick-Tap Pills (1, 2, 3, 4, 5, 6+) */}
            <div>
              <div className="mt-row" style={{ marginBottom: 4 }}>
                <span style={{ fontSize: 10.5, fontWeight: 700, color: '#a7bce2', display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                  <Users size={11} color="#ffc107" />
                  {isTa ? 'பயணிகள் எண்ணிக்கை' : 'PASSENGERS'}
                </span>
                {passengerCount >= 6 && (
                  <span className="mt-row-start" style={{ gap: 5 }}>
                    <button
                      type="button"
                      className="mt-chip"
                      style={{ padding: '2px 8px', fontSize: 11 }}
                      onClick={() => setPassengerCount((p) => Math.max(1, p - 1))}
                      aria-label="Decrease passengers"
                    >
                      −
                    </button>
                    <strong className="mt-gold-text" style={{ fontSize: 11.5 }}>
                      {passengerCount} {isTa ? 'பேர்' : 'Pax'}
                    </strong>
                    <button
                      type="button"
                      className="mt-chip"
                      style={{ padding: '2px 8px', fontSize: 11 }}
                      onClick={() => setPassengerCount((p) => Math.min(16, p + 1))}
                      aria-label="Increase passengers"
                    >
                      +
                    </button>
                  </span>
                )}
              </div>
              <div className="mt-pax-row">
                {[1, 2, 3, 4, 5, 6].map((n) => {
                  const isSixPlus = n === 6;
                  const active = isSixPlus ? passengerCount >= 6 : passengerCount === n;
                  return (
                    <button
                      key={n}
                      type="button"
                      className={`mt-pax-pill ${active ? 'active' : ''}`}
                      onClick={() => setPassengerCount(isSixPlus ? Math.max(6, passengerCount) : n)}
                      data-testid={`pax-pill-${isSixPlus ? '6plus' : n}`}
                    >
                      {isSixPlus ? (passengerCount > 6 ? `${passengerCount}` : '6+') : n}
                    </button>
                  );
                })}
              </div>
            </div>
          </div>

          {/* Pinned Page 1 CTA */}
          <div className="mt-wizard-footer">
            <button
              type="button"
              className="mt-btn-gold"
              style={{ minHeight: 46, fontSize: 13 }}
              onClick={handleGoStep2}
              data-testid="wizard-step1-next"
            >
              <span>
                {isTa ? 'வழித்தடம் உறுதி & கார்கள் பார்க்க' : 'CONFIRM ROUTE & CHECK CABS'}
              </span>
              <ArrowRight size={16} />
            </button>
          </div>
        </div>
      )}

      {/* ==================================================================== */}
      {/* PAGE 2: LIVE AVAILABLE CARS & AC/NON-AC VARIANT SELECTION            */}
      {/* ==================================================================== */}
      {step === 2 && (
        <div className="mt-wizard-stage" data-testid="wizard-step-2">
          {/* Compact Route & Slot Window Header */}
          <div className="mt-wizard-card" style={{ flexShrink: 0, padding: '8px 10px' }}>
            <div className="mt-row" style={{ gap: 6 }}>
              <div style={{ minWidth: 0 }}>
                <div
                  style={{
                    fontSize: 12,
                    fontWeight: 800,
                    color: '#ffffff',
                    whiteSpace: 'nowrap',
                    overflow: 'hidden',
                    textOverflow: 'ellipsis'
                  }}
                >
                  {pickupLocation} ➔ {dropLocation}
                </div>
                <div style={{ fontSize: 10.5, color: '#a7bce2', marginTop: 2 }}>
                  {formatIsoDateDisplay(isoDate)} • {slotResult.window.startLabel}–{slotResult.window.endLabel} (~{slotResult.duration.formattedDuration}) •{' '}
                  <span className="mt-gold-text">
                    {routeMode === 'ROUND_TRIP' ? (isTa ? 'போய் வர' : 'Round-Trip') : isTa ? 'ஒரு வழி' : 'One-Way'}
                  </span>{' '}
                  • {passengerCount} {isTa ? 'பேர்' : 'Pax'}
                </div>
              </div>
              <span className="mt-badge mt-badge-green" style={{ flexShrink: 0, fontSize: 10 }} data-testid="active-slot-count">
                {slotResult.activeOffers.length} {isTa ? 'தயார்' : 'ACTIVE'}
              </span>
            </div>

            <div className="mt-row" style={{ marginTop: 6, gap: 6 }}>
              <span style={{ fontSize: 10, color: '#a7bce2' }}>
                {slotResult.inactiveVehicles.length}{' '}
                {isTa ? 'வண்டிகள் மறைக்கப்பட்டது (பிஸி/இருக்கை)' : 'hidden (busy / seat / off-duty)'}
              </span>
              <button
                type="button"
                className="mt-chip active"
                style={{ fontSize: 10.5, padding: '4px 9px', gap: 4 }}
                onClick={() => void handleAskAiAboutCars()}
                disabled={loadingCarAdvice}
                data-testid="ask-ai-cars-btn"
              >
                <Sparkles size={11} />
                <span>
                  {loadingCarAdvice
                    ? '...'
                    : isTa
                      ? 'AI கார் ஆலோசனை'
                      : 'Ask AI About Available Cars'}
                </span>
              </button>
            </div>

            {aiCarAdvice && (
              <div
                style={{
                  marginTop: 6,
                  padding: '7px 9px',
                  borderRadius: 10,
                  background: 'rgba(0, 229, 255, 0.1)',
                  border: '1px solid rgba(255, 193, 7, 0.45)',
                  fontSize: 11,
                  lineHeight: 1.4
                }}
                data-testid="ai-car-advice-card"
              >
                <div className="mt-row" style={{ marginBottom: 3 }}>
                  <strong className="mt-gold-text">{aiCarAdvice.title}</strong>
                  <button
                    type="button"
                    onClick={() => setAiCarAdvice(null)}
                    style={{ background: 'none', border: 'none', color: '#a7bce2', cursor: 'pointer' }}
                    aria-label="Close AI car advice"
                  >
                    <X size={12} />
                  </button>
                </div>
                <div style={{ color: '#e6f0ff' }}>{aiCarAdvice.advice}</div>
              </div>
            )}
          </div>

          {/* Internal Scrollable Deck of Live Slot-Filtered Vehicles */}
          <div className="mt-wizard-car-deck" data-testid="available-cars-list">
            {slotResult.activeOffers.length === 0 ? (
              <div
                className="mt-wizard-card"
                style={{ textAlign: 'center', padding: '18px 14px', display: 'grid', gap: 8 }}
                data-testid="no-slot-cars-empty"
              >
                <AlertTriangle size={26} color="#ffc107" style={{ margin: '0 auto' }} />
                <div style={{ fontWeight: 800, fontSize: 13 }}>
                  {isTa
                    ? `${passengerCount} பேருக்கு இந்த நேரத்தில் கார்கள் பிஸியாக உள்ளன`
                    : `No ${passengerCount}+ seater cabs free in this exact slot`}
                </div>
                <div style={{ fontSize: 11.5, color: '#a7bce2' }}>
                  {isTa
                    ? 'நேரத்தை 1 மணி நேரம் மாற்றிப் பார்க்கவும் அல்லது 24x7 மையத்தை அழைக்கவும்.'
                    : 'Shift pickup time by 1 hour or contact our 24x7 Dindigul Dispatch Desk.'}
                </div>
                <div className="mt-row-start" style={{ justifyContent: 'center', gap: 8 }}>
                  <button type="button" className="mt-pill-btn mt-pill-gold" onClick={handleShiftOneHour}>
                    <RefreshCw size={12} />
                    <span>{isTa ? '+1 மணி நேரம் மாற்று' : 'Shift +1 Hour'}</span>
                  </button>
                  <a href="tel:04512888777" className="mt-pill-btn mt-pill-cyan" style={{ textDecoration: 'none' }}>
                    <Phone size={12} />
                    <span>0451-2 888 777</span>
                  </a>
                </div>
              </div>
            ) : (
              slotResult.activeOffers.map((offer) => {
                const isSelected = selectedOffer?.vehicle.id === offer.vehicle.id;
                const variant = getAcVariant(offer.vehicle.id);
                const activeFare = variant === 'AC' ? offer.acFareInr : offer.nonAcFareInr;
                const activeRate = variant === 'AC' ? offer.perKmAcInr : offer.perKmNonAcInr;
                return (
                  <div
                    key={offer.vehicle.id}
                    role="button"
                    tabIndex={0}
                    className={`mt-car-offer-card ${isSelected ? 'selected' : ''}`}
                    onClick={() => setSelectedVehicleId(offer.vehicle.id)}
                    onKeyDown={(e) => {
                      if (e.key === 'Enter' || e.key === ' ') {
                        e.preventDefault();
                        setSelectedVehicleId(offer.vehicle.id);
                      }
                    }}
                    data-testid={`car-offer-${offer.vehicle.id}`}
                  >
                    <div className="mt-row" style={{ alignItems: 'flex-start', gap: 8 }}>
                      <div style={{ minWidth: 0 }}>
                        <div className="mt-row-start" style={{ gap: 6, flexWrap: 'wrap' }}>
                          <Car size={14} color={isSelected ? '#ffc107' : '#00e5ff'} />
                          <strong style={{ fontSize: 13.5, color: '#ffffff' }}>
                            {offer.vehicle.modelName}
                          </strong>
                          <span className="mt-badge mt-badge-cyan" style={{ fontSize: 9.5, padding: '1px 6px' }}>
                            {offer.highlightTag}
                          </span>
                        </div>
                        <div style={{ fontSize: 10.5, color: '#a7bce2', marginTop: 3 }}>
                          {offer.vehicle.regNumber} • {offer.vehicle.driverName} •{' '}
                          <span style={{ color: '#00e676', fontWeight: 700 }}>Active Slot</span>
                        </div>
                      </div>

                      <div style={{ textAlign: 'right', flexShrink: 0 }}>
                        <div
                          style={{
                            fontFamily: "'Orbitron', sans-serif",
                            fontSize: 15.5,
                            fontWeight: 800,
                            color: '#ffc107'
                          }}
                          data-testid={`car-fare-${offer.vehicle.id}`}
                        >
                          {formatInr(activeFare)}
                        </div>
                        <div style={{ fontSize: 10, color: '#a7bce2' }}>
                          ₹{activeRate}/km • {variant === 'AC' ? 'AC' : 'Non-AC'}
                        </div>
                      </div>
                    </div>

                    <div className="mt-row" style={{ marginTop: 7, gap: 6 }}>
                      <div className="mt-row-start" style={{ gap: 10, fontSize: 11, color: '#d8e6ff' }}>
                        <span className="mt-row-start" style={{ gap: 3 }}>
                          <Users size={11} color="#00e5ff" />
                          {offer.vehicle.seatCapacity} {isTa ? 'இருக்கை' : 'Seats'}
                        </span>
                        <span className="mt-row-start" style={{ gap: 3 }}>
                          <Briefcase size={11} color="#ffc107" />
                          {offer.luggageBags} {isTa ? 'பைகள்' : 'Bags'}
                        </span>
                      </div>

                      {/* Instant AC / Non-AC Toggle Switch inside every Car Card */}
                      <div
                        className="mt-ac-switch"
                        onClick={(e) => e.stopPropagation()}
                        role="group"
                        aria-label={`AC variant for ${offer.vehicle.modelName}`}
                      >
                        <button
                          type="button"
                          className={`mt-ac-opt ${variant === 'AC' ? 'active-ac' : ''}`}
                          onClick={() => {
                            setSelectedVehicleId(offer.vehicle.id);
                            setAcVariantForVehicle(offer.vehicle.id, 'AC');
                          }}
                          data-testid={`ac-toggle-${offer.vehicle.id}`}
                        >
                          <Wind size={10} style={{ marginRight: 2, verticalAlign: 'middle' }} />
                          AC
                        </button>
                        <button
                          type="button"
                          className={`mt-ac-opt ${variant === 'NON_AC' ? 'active-nonac' : ''}`}
                          onClick={() => {
                            setSelectedVehicleId(offer.vehicle.id);
                            setAcVariantForVehicle(offer.vehicle.id, 'NON_AC');
                          }}
                          data-testid={`nonac-toggle-${offer.vehicle.id}`}
                        >
                          Non-AC
                        </button>
                      </div>
                    </div>
                  </div>
                );
              })
            )}
          </div>

          {/* Pinned Page 2 Footer */}
          <div className="mt-wizard-footer">
            <button
              type="button"
              className="mt-btn-outline"
              style={{ minHeight: 46, padding: '0 14px', flexShrink: 0 }}
              onClick={() => setStep(1)}
              data-testid="wizard-step2-back"
            >
              <ArrowLeft size={15} />
              <span>{isTa ? 'பின்' : 'Back'}</span>
            </button>
            <button
              type="button"
              className="mt-btn-gold"
              style={{ minHeight: 46, fontSize: 12.5, flex: 1 }}
              disabled={!selectedOffer}
              onClick={handleGoStep3}
              data-testid="wizard-step2-next"
            >
              <span>
                {isTa ? 'உறுதிப்படுத்த தொடரவும்' : 'PROCEED TO CONFIRMATION'}
              </span>
              <ArrowRight size={16} />
            </button>
          </div>
        </div>
      )}

      {/* ==================================================================== */}
      {/* PAGE 3: CLEAN CONFIRMATION, INLINE OTP & 60s AUTO-FALLBACK DISPATCH  */}
      {/* ==================================================================== */}
      {step === 3 && !confirmedState && selectedOffer && (
        <div className="mt-wizard-stage" data-testid="wizard-step-3">
          {/* Booking Summary Card */}
          <div className="mt-wizard-card mt-wizard-card-gold" style={{ flexShrink: 0 }}>
            <div className="mt-row" style={{ marginBottom: 6 }}>
              <span style={{ fontSize: 11, fontWeight: 800, color: '#ffc107', letterSpacing: 0.5 }}>
                {isTa ? 'முன்பதிவு சுருக்கம்' : 'BOOKING SUMMARY'}
              </span>
              <span className="mt-badge mt-badge-cyan" style={{ fontSize: 10 }}>
                {routeMode === 'ROUND_TRIP' ? (isTa ? 'போய் வர' : 'ROUND-TRIP') : isTa ? 'ஒரு வழி' : 'ONE-WAY'}
              </span>
            </div>

            <div style={{ fontSize: 13, fontWeight: 800, color: '#ffffff' }}>
              {pickupLocation} ➔ {dropLocation}
            </div>
            <div style={{ fontSize: 11, color: '#a7bce2', marginTop: 3 }}>
              {formatIsoDateDisplay(isoDate)} • {pickupTime} (~{slotResult.duration.formattedDuration}) • {passengerCount} {isTa ? 'பயணிகள்' : 'Pax'}
            </div>

            <div
              className="mt-row"
              style={{
                marginTop: 8,
                paddingTop: 8,
                borderTop: '1px solid rgba(0,229,255,0.22)'
              }}
            >
              <div>
                <div style={{ fontSize: 12.5, fontWeight: 800, color: '#ffffff' }}>
                  {selectedOffer.vehicle.modelName}{' '}
                  <span className="mt-badge mt-badge-gold" style={{ fontSize: 9.5, marginLeft: 4 }}>
                    {selectedAcVariant === 'AC' ? 'AC' : 'Non-AC'}
                  </span>
                </div>
                <div style={{ fontSize: 10.5, color: '#a7bce2' }}>
                  {selectedOffer.vehicle.regNumber} • {selectedOffer.vehicle.driverName}
                </div>
              </div>
              <div style={{ textAlign: 'right' }}>
                <div
                  style={{
                    fontFamily: "'Orbitron', sans-serif",
                    fontSize: 18,
                    fontWeight: 900,
                    color: '#ffc107'
                  }}
                  data-testid="summary-final-fare"
                >
                  {formatInr(selectedFinalFareInr)}
                </div>
                <div style={{ fontSize: 10, color: '#00e5ff' }}>
                  {slotResult.duration.billedDistanceKm} km est.
                </div>
              </div>
            </div>
          </div>

          {/* Inline 10-Digit Mobile + GET OTP + 4-Digit OTP Verification */}
          <div className="mt-wizard-card" style={{ flex: 1, minHeight: 0, display: 'flex', flexDirection: 'column', gap: 9 }}>
            <div className="mt-row">
              <span className="mt-row-start" style={{ gap: 5 }}>
                <ShieldCheck size={14} color="#00e5ff" />
                <span style={{ fontSize: 11.5, fontWeight: 800, color: '#00e5ff' }}>
                  {isTa ? 'மொபைல் எண் & விரைவு OTP உறுதிப்படுத்தல்' : 'MOBILE & QUICK OTP VERIFICATION'}
                </span>
              </span>
              {isOtpVerified && (
                <span className="mt-badge mt-badge-green" data-testid="otp-verified-badge">
                  ✓ {isTa ? 'உறுதி' : 'VERIFIED'}
                </span>
              )}
            </div>

            <input
              type="text"
              className="mt-wizard-input-sm"
              value={customerName}
              onChange={(e) => setCustomerName(e.target.value)}
              placeholder={isTa ? 'பயணி பெயர் (விருப்பம்)' : 'Passenger Name (Optional)'}
              aria-label="Passenger Name"
              data-testid="wizard-name-input"
            />

            <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
              <input
                type="tel"
                inputMode="numeric"
                maxLength={13}
                className="mt-wizard-input-sm"
                style={{ flex: 1 }}
                value={customerMobile}
                onChange={(e) => {
                  setCustomerMobile(e.target.value);
                  setOtpError(null);
                  if (otpSent) {
                    setOtpSent(false);
                    setEnteredOtp('');
                  }
                }}
                placeholder={isTa ? '10 இலக்க மொபைல் எண் (எ.கா: 9876543210)' : '10-Digit Mobile Number (e.g. 9876543210)'}
                aria-label="10-Digit Mobile Number"
                data-testid="wizard-mobile-input"
              />
              <button
                type="button"
                className="mt-pill-btn mt-pill-cyan"
                style={{ minHeight: 38, padding: '0 13px', fontSize: 11.5, whiteSpace: 'nowrap' }}
                onClick={handleSendOtp}
                data-testid="get-otp-btn"
              >
                {otpSent ? (isTa ? 'மீண்டும் OTP' : 'RESEND') : isTa ? 'OTP பெறு' : 'GET OTP'}
              </button>
            </div>

            {otpSent && (
              <div style={{ display: 'grid', gap: 6 }} data-testid="otp-verification-box">
                <div className="mt-row" style={{ fontSize: 11, color: '#a7bce2' }}>
                  <span>
                    {isTa ? '4 இலக்க OTP எண்ணை உள்ளிடவும்:' : 'Enter 4-Digit OTP sent to mobile:'}
                  </span>
                  <span
                    className="mt-badge mt-badge-gold"
                    style={{ fontSize: 10.5 }}
                    data-testid="trial-otp-hint"
                  >
                    OTP: {generatedOtp}
                  </span>
                </div>
                <input
                  type="text"
                  inputMode="numeric"
                  maxLength={4}
                  className="mt-wizard-input-sm mt-otp-box"
                  value={enteredOtp}
                  onChange={(e) => {
                    const digits = e.target.value.replace(/\D/g, '').slice(0, 4);
                    setEnteredOtp(digits);
                    setOtpError(null);
                  }}
                  placeholder="• • • •"
                  aria-label="Enter 4-digit OTP"
                  data-testid="otp-code-input"
                />
              </div>
            )}

            {otpError && (
              <div style={{ fontSize: 11, color: '#ff6e6e', fontWeight: 700 }} role="alert">
                {otpError}
              </div>
            )}

            <div style={{ fontSize: 10.5, color: '#a7bce2', marginTop: 'auto', lineHeight: 1.4 }}>
              ⚡ {isTa
                ? 'உறுதிசெய்தவுடன் உரிமையாளர் & ஓட்டுநருக்கு உடனடி எச்சரிக்கை அனுப்பப்படும். 60 வினாடிகளில் ஏற்காவிட்டால் அடுத்த தயார் கார் தானாக ஒதுக்கப்படும்.'
                : 'Auto-Dispatch alerts Owner & Driver instantly. If unavailable or unanswered within 60 seconds, MAX TRACK auto-assigns the next active cab in your class.'}
            </div>
          </div>

          {/* Pinned Page 3 Footer */}
          <div className="mt-wizard-footer">
            <button
              type="button"
              className="mt-btn-outline"
              style={{ minHeight: 46, padding: '0 14px', flexShrink: 0 }}
              onClick={() => setStep(2)}
              data-testid="wizard-step3-back"
            >
              <ArrowLeft size={15} />
              <span>{isTa ? 'பின்' : 'Back'}</span>
            </button>
            <button
              type="button"
              className="mt-btn-gold"
              style={{ minHeight: 46, fontSize: 13, flex: 1 }}
              disabled={!isOtpVerified || submitting}
              onClick={() => void handleConfirmBooking()}
              data-testid="confirm-booking-btn"
            >
              <CheckCircle2 size={16} />
              <span>
                {submitting
                  ? isTa
                    ? 'பதிவு செய்கிறது...'
                    : 'CONFIRMING...'
                  : isTa
                    ? 'முன்பதிவை உறுதி செய்'
                    : 'CONFIRM BOOKING'}
              </span>
            </button>
          </div>
        </div>
      )}

      {/* ==================================================================== */}
      {/* POST-BOOKING CONFIRMATION + OWNER/DRIVER 60s AUTO-FALLBACK TRACKER   */}
      {/* ==================================================================== */}
      {confirmedState && (
        <div className="mt-wizard-stage" style={{ overflowY: 'auto' }} data-testid="booking-confirmed-panel">
          <div className="mt-wizard-card mt-wizard-card-gold">
            <div className="mt-row">
              <div className="mt-row-start" style={{ gap: 7 }}>
                <CheckCircle2 size={20} color="#00e676" />
                <div>
                  <div style={{ fontSize: 13.5, fontWeight: 900, color: '#00e676' }}>
                    {isTa ? 'முன்பதிவு உறுதி செய்யப்பட்டது!' : 'BOOKING CONFIRMED!'}
                  </div>
                  <div style={{ fontSize: 11, color: '#a7bce2' }}>
                    Ref: <strong className="mt-gold-text" data-testid="confirmed-booking-ref">{confirmedState.booking.bookingRef}</strong> •{' '}
                    {formatInr(confirmedState.fareInr)} ({confirmedState.acVariant === 'AC' ? 'AC' : 'Non-AC'})
                  </div>
                </div>
              </div>
              <span className="mt-badge mt-badge-cyan" style={{ fontSize: 10 }}>
                {confirmedState.routeMode === 'ROUND_TRIP' ? 'ROUND-TRIP' : 'ONE-WAY'}
              </span>
            </div>

            <div
              style={{
                marginTop: 8,
                padding: '8px 10px',
                borderRadius: 10,
                background: 'rgba(3, 11, 38, 0.72)',
                border: '1px solid rgba(0, 229, 255, 0.25)',
                fontSize: 11.5
              }}
            >
              <div style={{ fontWeight: 800, color: '#ffffff' }}>
                {confirmedState.booking.pickupLocation} ➔ {confirmedState.booking.dropLocation}
              </div>
              <div style={{ color: '#a7bce2', fontSize: 11, marginTop: 2 }}>
                {confirmedState.booking.journeyDate} • {confirmedState.booking.pickupTime} • {confirmedState.booking.passengerCount} Pax
              </div>
              <div className="mt-row" style={{ marginTop: 7, paddingTop: 6, borderTop: '1px solid rgba(255,255,255,0.1)' }}>
                <div>
                  <div style={{ fontWeight: 800, color: '#ffc107' }} data-testid="assigned-car-label">
                    {confirmedState.assignedVehicle.modelName} • {confirmedState.assignedVehicle.regNumber}
                  </div>
                  <div style={{ fontSize: 10.5, color: '#e6f0ff' }}>
                    Driver: {confirmedState.assignedVehicle.driverName} ({confirmedState.assignedVehicle.driverMobile})
                  </div>
                </div>
                <a
                  href={`tel:${confirmedState.assignedVehicle.driverMobile}`}
                  className="mt-pill-btn mt-pill-cyan"
                  style={{ textDecoration: 'none', minHeight: 32, fontSize: 11 }}
                >
                  <Phone size={12} />
                  <span>Call</span>
                </a>
              </div>
            </div>
          </div>

          {/* Live Owner & Driver Dispatch Alert + 60-Second Auto-Fallback Rule */}
          <div className="mt-wizard-card" data-testid="dispatch-alert-panel">
            <div className="mt-row">
              <span style={{ fontSize: 11, fontWeight: 800, color: '#00e5ff' }}>
                {isTa ? 'உரிமையாளர் & ஓட்டுநர் Dispatch எச்சரிக்கை' : 'OWNER & DRIVER DISPATCH ALERT'}
              </span>
              {confirmedState.dispatchStatus === 'AWAITING_ACCEPT' && (
                <span className="mt-badge mt-badge-gold" data-testid="dispatch-countdown">
                  ⏱ {confirmedState.remainingSec}s
                </span>
              )}
              {confirmedState.dispatchStatus === 'ACCEPTED' && (
                <span className="mt-badge mt-badge-green" data-testid="dispatch-accepted-badge">
                  ✓ ACCEPTED
                </span>
              )}
            </div>

            {confirmedState.dispatchStatus === 'AWAITING_ACCEPT' && (
              <>
                <div style={{ fontSize: 11, color: '#a7bce2', marginTop: 5 }}>
                  {isTa
                    ? '60 வினாடிகளுக்குள் ஏற்காவிட்டாலோ அல்லது "Unavailable" என குறித்தாலோ அடுத்த தயார் கார் தானாக ஒதுக்கப்படும்.'
                    : 'Auto-Fallback active: If unanswered in 60s or marked Unavailable, MAX TRACK auto-reassigns the next active cab in this class.'}
                </div>
                <div className="mt-dispatch-timer-bar">
                  <div
                    className="mt-dispatch-timer-fill"
                    style={{ width: `${Math.round((confirmedState.remainingSec / 60) * 100)}%` }}
                  />
                </div>
                <div className="mt-grid-2" style={{ gap: 7, marginTop: 8 }}>
                  <button
                    type="button"
                    className="mt-pill-btn mt-pill-gold"
                    style={{ justifyContent: 'center', minHeight: 38, fontSize: 11.5 }}
                    onClick={() => {
                      setConfirmedState((prev) =>
                        prev ? { ...prev, dispatchStatus: 'ACCEPTED' } : prev
                      );
                      onNotify?.(
                        `Driver ${confirmedState.assignedVehicle.driverName} (${confirmedState.assignedVehicle.regNumber}) accepted dispatch!`
                      );
                    }}
                    data-testid="driver-accept-btn"
                  >
                    <CheckCircle2 size={13} />
                    <span>{isTa ? 'ஓட்டுநர் ஏற்றுக்கொள்' : 'Accept Dispatch'}</span>
                  </button>
                  <button
                    type="button"
                    className="mt-btn-outline"
                    style={{
                      minHeight: 38,
                      fontSize: 11.5,
                      borderColor: 'rgba(255, 82, 82, 0.55)',
                      color: '#ff8a80'
                    }}
                    onClick={() => void triggerAutoFallback('UNAVAILABLE')}
                    data-testid="driver-unavailable-btn"
                  >
                    <RefreshCw size={13} />
                    <span>{isTa ? 'கிடைக்கவில்லை (மாற்று)' : 'Mark Unavailable'}</span>
                  </button>
                </div>
              </>
            )}

            {confirmedState.dispatchStatus === 'ACCEPTED' && (
              <div style={{ fontSize: 11.5, color: '#00e676', marginTop: 6, fontWeight: 700 }}>
                ✓ {confirmedState.assignedVehicle.driverName} ({confirmedState.assignedVehicle.regNumber}) is confirmed and ready for pickup.
              </div>
            )}

            {confirmedState.fallbackHistory.length > 0 && (
              <div
                style={{
                  marginTop: 7,
                  padding: '6px 8px',
                  borderRadius: 9,
                  background: 'rgba(255, 193, 7, 0.12)',
                  border: '1px solid rgba(255, 193, 7, 0.4)',
                  fontSize: 10.5,
                  color: '#ffe082',
                  display: 'grid',
                  gap: 3
                }}
                data-testid="fallback-history-banner"
              >
                {confirmedState.fallbackHistory.map((item, idx) => (
                  <div key={idx}>⚡ {item}</div>
                ))}
              </div>
            )}
          </div>

          {/* Quick Post-Booking Navigation Actions */}
          <div className="mt-grid-2" style={{ gap: 7, flexShrink: 0 }}>
            <button
              type="button"
              className="mt-btn-gold"
              style={{ minHeight: 42, fontSize: 12 }}
              onClick={() => onNavigateTrack(confirmedState.booking.id)}
              data-testid="post-book-live-track-btn"
            >
              <Navigation size={14} />
              <span>{isTa ? 'நேரடி கண்காணிப்பு' : 'LIVE TRACK'}</span>
            </button>
            <button
              type="button"
              className="mt-btn-outline mt-btn-whatsapp"
              style={{ minHeight: 42, fontSize: 12 }}
              onClick={() => setShowWhatsAppModal(true)}
            >
              <MessageCircle size={14} />
              <span>WhatsApp Card</span>
            </button>
          </div>

          <div className="mt-grid-2" style={{ gap: 7, flexShrink: 0 }}>
            <button
              type="button"
              className="mt-btn-outline"
              style={{ minHeight: 40, fontSize: 11.5 }}
              onClick={onNavigateTrips}
            >
              {strings.viewMyTrips}
            </button>
            <button
              type="button"
              className="mt-btn-outline"
              style={{ minHeight: 40, fontSize: 11.5 }}
              onClick={handleResetWizard}
              data-testid="book-another-cab-btn"
            >
              {isTa ? '+ புதிய முன்பதிவு' : '+ New Booking'}
            </button>
          </div>
          <button
            type="button"
            className="mt-chip"
            style={{ justifyContent: 'center', fontSize: 10.5 }}
            onClick={onNavigateFleet}
          >
            {strings.openDispatchQueue}
          </button>
        </div>
      )}

      {showWhatsAppModal && liveConfirmedBooking && (
        <WhatsAppDispatchModal
          booking={liveConfirmedBooking}
          vehicles={vehicles}
          strings={strings}
          onClose={() => setShowWhatsAppModal(false)}
        />
      )}

      {showConsultantModal && (
        <TravelConsultantModal
          strings={strings}
          fleetContext={{ vehicles, existingBookings, tariffs }}
          initialReply={aiConsultantReply}
          voiceModeEnabled={voiceModeEnabled}
          onToggleVoiceMode={setVoiceModeEnabled}
          onAutoFillWizard={applyConsultantReplyToWizard}
          onConfirmAndDispatch={handleConfirmConsultantDispatch}
          onClose={() => setShowConsultantModal(false)}
        />
      )}
    </div>
  );
};
