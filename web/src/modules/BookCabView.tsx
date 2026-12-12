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
  Landmark,
  LayoutGrid,
  MapPin,
  MessageCircle,
  Mic,
  MicOff,
  Mountain,
  Navigation,
  Phone,
  Plane,
  RefreshCw,
  Search,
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
import {
  computeQuickTileFare,
  DESTINATION_DIRECTORY_100,
  QUICK_DESTINATION_TILES,
  QuickDestinationTile
} from '../data/destinationDirectory';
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
import { MerchantQrCard } from '../components/MerchantQrCard';
import {
  BookingPaymentVerificationRecord,
  buildAdvancePaymentTag,
  computeAdvanceBreakdown,
  getActiveOwnerPaymentConfig,
  OwnerPaymentMasterConfig,
  parseAdvancePaymentInfo
} from '../utils/ownerPaymentMaster';
import {
  getActiveTollgateConfig,
  TollgateRemoteConfig
} from '../utils/tollgateAnalyzer';

interface BookCabViewProps {
  strings: AppStrings;
  tariffs: TariffPlan[];
  vehicles: FleetVehicle[];
  existingBookings: Booking[];
  tollgateConfig?: TollgateRemoteConfig;
  paymentConfig?: OwnerPaymentMasterConfig;
  paymentVerifications?: Record<string, BookingPaymentVerificationRecord>;
  availableCabsCount: number;
  defaultCustomerName?: string;
  defaultCustomerMobile?: string;
  defaultCustomerPickup?: string;
  rebookPreset?: {
    pickup: string;
    drop: string;
    passengers: number;
    routeMode?: 'ONE_WAY' | 'ROUND_TRIP';
  } | null;
  onConsumeRebookPreset?: () => void;
  onCreateBooking: (payload: CreateBookingPayload) => Promise<string>;
  onAssignBookingVehicle: (booking: Booking, vehicle: FleetVehicle) => Promise<void>;
  onVerifyBookingAdvance?: (bookingRef: string, advanceAmountInr: number, utrRef?: string) => void;
  onNavigateTrips: () => void;
  onNavigateTrack: (bookingId?: string) => void;
  onNavigateTour?: () => void;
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

interface RouteSuggestionItem {
  id: string;
  label: string;
  subTa: string;
  subEn: string;
  routeMode?: TripRouteMode;
}

const LOCAL_HUB_SUGGESTIONS: RouteSuggestionItem[] = [
  { id: 'hub_dgl_bus', label: 'Dindigul Bus Stand', subTa: 'திண்டுக்கல் பேருந்து நிலையம்', subEn: 'Dindigul Main Bus Stand' },
  { id: 'hub_dgl_rly', label: 'Dindigul Railway Junction', subTa: 'திண்டுக்கல் ரயில் நிலையம்', subEn: 'Dindigul Railway Station' },
  { id: 'hub_dgl_coll', label: 'Dindigul Collectorate', subTa: 'மாவட்ட ஆட்சியர் அலுவலகம்', subEn: 'Dindigul Collectorate' },
  { id: 'hub_dgl_fort', label: 'Dindigul Rockfort', subTa: 'திண்டுக்கல் மலைக்கோட்டை', subEn: 'Dindigul Rockfort' },
  { id: 'hub_chinnalapatti', label: 'Chinnalapatti', subTa: 'சின்னாளபட்டி', subEn: 'Chinnalapatti Handloom Town' },
  { id: 'hub_oddanchatram', label: 'Oddanchatram', subTa: 'ஒட்டன்சத்திரம்', subEn: 'Oddanchatram Hub' },
  { id: 'hub_natham', label: 'Natham', subTa: 'நத்தம்', subEn: 'Natham Town' }
];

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
  tollgateConfig,
  paymentConfig,
  paymentVerifications,
  availableCabsCount: _availableCabsCount,
  defaultCustomerName = '',
  defaultCustomerMobile = '',
  defaultCustomerPickup = '',
  rebookPreset,
  onConsumeRebookPreset,
  onCreateBooking,
  onAssignBookingVehicle,
  onVerifyBookingAdvance,
  onNavigateTrips,
  onNavigateTrack,
  onNavigateTour,
  onNavigateFleet,
  onNotify
}) => {
  const effectiveTollConfig = tollgateConfig ?? getActiveTollgateConfig();
  const effectivePaymentConfig = paymentConfig ?? getActiveOwnerPaymentConfig();
  const isTa = strings.language === 'ta';
  const [step, setStep] = useState<1 | 2 | 3>(1);

  // Page 1: Trip Blueprint state
  const [pickupLocation, setPickupLocation] = useState(
    () => defaultCustomerPickup.trim() || 'Dindigul Bus Stand'
  );
  const [dropLocation, setDropLocation] = useState('Palani Murugan Temple');
  const [isoDate, setIsoDate] = useState(todayIsoDate);
  const [pickupTime, setPickupTime] = useState(() => currentPickupTime12h());
  const [routeMode, setRouteMode] = useState<TripRouteMode>('ONE_WAY');
  const [passengerCount, setPassengerCount] = useState(4);
  const [hasSightseeingHalt, setHasSightseeingHalt] = useState(false);
  const [locatingGps, setLocatingGps] = useState(false);
  const [gpsStatusNote, setGpsStatusNote] = useState<string | null>(null);
  const [selectedQuickTile, setSelectedQuickTile] = useState<QuickDestinationTile | null>(null);
  const [activeSuggestionField, setActiveSuggestionField] = useState<'pickup' | 'drop' | null>(null);
  const [showDropPinModal, setShowDropPinModal] = useState(false);
  const [dropPinQuery, setDropPinQuery] = useState('');

  // Bilingual AI Trip & Fleet Business Consultant state (Page 1)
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
  const [customerName, setCustomerName] = useState(defaultCustomerName);
  const [customerMobile, setCustomerMobile] = useState(defaultCustomerMobile);
  const [otpSent, setOtpSent] = useState(false);
  const [generatedOtp, setGeneratedOtp] = useState('');
  const [enteredOtp, setEnteredOtp] = useState('');
  const [otpError, setOtpError] = useState<string | null>(null);
  const [stepError, setStepError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [advancePaidToggle, setAdvancePaidToggle] = useState(false);
  const [utrRefInput, setUtrRefInput] = useState('');
  const [confirmedState, setConfirmedState] = useState<ConfirmedDispatchState | null>(null);
  const [showWhatsAppModal, setShowWhatsAppModal] = useState(false);

  useEffect(() => {
    setVoiceLang(isTa ? 'ta-IN' : 'en-IN');
  }, [isTa]);

  useEffect(() => {
    if (defaultCustomerName && !customerName) {
      setCustomerName(defaultCustomerName);
    }
  }, [defaultCustomerName, customerName]);

  useEffect(() => {
    if (defaultCustomerMobile && !customerMobile) {
      setCustomerMobile(defaultCustomerMobile);
    }
  }, [defaultCustomerMobile, customerMobile]);

  useEffect(() => {
    if (defaultCustomerPickup && pickupLocation === 'Dindigul Bus Stand') {
      setPickupLocation(defaultCustomerPickup);
    }
  }, [defaultCustomerPickup, pickupLocation]);

  useEffect(() => {
    if (!rebookPreset) return;
    setPickupLocation(rebookPreset.pickup);
    setDropLocation(rebookPreset.drop);
    setPassengerCount(Math.min(16, Math.max(1, rebookPreset.passengers)));
    if (rebookPreset.routeMode) {
      setRouteMode(rebookPreset.routeMode);
    }
    setSelectedQuickTile(null);
    setAdvancePaidToggle(false);
    setUtrRefInput('');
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
        hasSightseeingHalt,
        tollgateConfig: effectiveTollConfig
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
      hasSightseeingHalt,
      effectiveTollConfig
    ]
  );

  const allRouteSuggestions = useMemo<RouteSuggestionItem[]>(() => {
    const quickItems: RouteSuggestionItem[] = QUICK_DESTINATION_TILES.filter((t) => !t.isMoreTile).map(
      (t) => ({
        id: t.id,
        label: t.dropLocation,
        subTa: `${t.titleTa} • ${t.oneWayKm} கி.மீ`,
        subEn: `${t.titleEn} • ${t.oneWayKm} km`,
        routeMode: t.routeMode
      })
    );
    const dirItems: RouteSuggestionItem[] = DESTINATION_DIRECTORY_100.map((d) => ({
      id: d.id,
      label: d.dropLocation,
      subTa: `${d.nameTa} • ${d.oneWayKm} கி.மீ`,
      subEn: `${d.nameEn} • ${d.oneWayKm} km`,
      routeMode: d.routeMode
    }));
    const seen = new Set<string>();
    return [...quickItems, ...LOCAL_HUB_SUGGESTIONS, ...dirItems].filter((item) => {
      const key = item.label.toLowerCase();
      if (seen.has(key)) return false;
      seen.add(key);
      return true;
    });
  }, []);

  const filterRouteSuggestions = useCallback(
    (query: string): RouteSuggestionItem[] => {
      const q = query.trim().toLowerCase();
      if (!q) return allRouteSuggestions.slice(0, 6);
      return allRouteSuggestions
        .filter(
          (item) =>
            item.label.toLowerCase().includes(q) ||
            item.subTa.toLowerCase().includes(q) ||
            item.subEn.toLowerCase().includes(q)
        )
        .slice(0, 6);
    },
    [allRouteSuggestions]
  );

  const pickupSuggestions = useMemo(
    () => (activeSuggestionField === 'pickup' ? filterRouteSuggestions(pickupLocation) : []),
    [activeSuggestionField, filterRouteSuggestions, pickupLocation]
  );

  const dropSuggestions = useMemo(
    () => (activeSuggestionField === 'drop' ? filterRouteSuggestions(dropLocation) : []),
    [activeSuggestionField, filterRouteSuggestions, dropLocation]
  );

  const dropPinMatches = useMemo(() => {
    const q = dropPinQuery.trim().toLowerCase();
    if (!q) return allRouteSuggestions.slice(0, 14);
    return allRouteSuggestions
      .filter(
        (item) =>
          item.label.toLowerCase().includes(q) ||
          item.subTa.toLowerCase().includes(q) ||
          item.subEn.toLowerCase().includes(q)
      )
      .slice(0, 20);
  }, [allRouteSuggestions, dropPinQuery]);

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

  const advanceBreakdown = useMemo(
    () => computeAdvanceBreakdown(selectedFinalFareInr, effectivePaymentConfig),
    [selectedFinalFareInr, effectivePaymentConfig]
  );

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

  // --- Bilingual AI Trip & Fleet Business Consultant (Voice + Strict Language Mirroring) ---
  const handleRunAiConcierge = async (overrideText: string, fromVoice = false) => {
    const query = overrideText.trim();
    if (!query) return;
    setAiParsing(true);
    setStepError(null);
    try {
      const reply = await consultTravelAndFleet(query, strings.language, {
        vehicles,
        existingBookings,
        tariffs,
        tollgateConfig: effectiveTollConfig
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
      setShowConsultantModal(true);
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
        excludedVehicleIds: excludedSet,
        tollgateConfig: effectiveTollConfig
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
      const paymentTag = buildAdvancePaymentTag({
        paid: advancePaidToggle,
        advanceAmountInr: advanceBreakdown.advanceAmountInr,
        utrRef: utrRefInput
      });
      const notes = buildBookingWizardNotes({
        routeMode,
        acVariant: selectedAcVariant,
        durationMinutes: slotResult.duration.totalMinutes,
        selectedModel: selectedOffer.vehicle.modelName,
        otpVerified: true,
        paymentTag,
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
      if (advancePaidToggle) {
        onVerifyBookingAdvance?.(ref, advanceBreakdown.advanceAmountInr, utrRefInput);
      }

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
    setAdvancePaidToggle(false);
    setUtrRefInput('');
    setStep(1);
  };

  const liveConfirmedBooking = useMemo(() => {
    if (!confirmedState) return null;
    return (
      existingBookings.find((b) => b.bookingRef === confirmedState.booking.bookingRef) ??
      confirmedState.booking
    );
  }, [confirmedState, existingBookings]);

  const confirmedPaymentInfo = useMemo(() => {
    if (!liveConfirmedBooking) return null;
    return parseAdvancePaymentInfo(
      liveConfirmedBooking,
      effectivePaymentConfig,
      paymentVerifications
    );
  }, [liveConfirmedBooking, effectivePaymentConfig, paymentVerifications]);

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
      {/* PAGE 1: MINIMALIST SINGLE-SCREEN TRIP BLUEPRINT (TAMIL-FIRST)        */}
      {/* ==================================================================== */}
      {step === 1 && (
        <div
          className="mt-wizard-stage"
          style={{ gap: 10, overflowY: 'auto', paddingBottom: 112 }}
          data-testid="wizard-step-1"
        >
          {/* 1. Neat 3x2 Quick Destination Tile Grid (Directly ABOVE Pickup & Drop Card) */}
          <div className="mt-quick-dest-grid" data-testid="quick-dest-grid-6">
            {QUICK_DESTINATION_TILES.map((tile) => {
              const isSelected = !tile.isMoreTile && selectedQuickTile?.id === tile.id;
              return (
                <button
                  key={tile.id}
                  type="button"
                  className={`mt-quick-dest-tile ${isSelected ? 'active' : ''} ${tile.isMoreTile ? 'more-tile' : ''}`}
                  data-testid={`quick-tile-${tile.id}`}
                  onClick={() => {
                    if (tile.isMoreTile) {
                      onNavigateTour?.();
                      return;
                    }
                    const currentPickup = pickupLocation.trim() || 'Dindigul Bus Stand';
                    setPickupLocation(currentPickup);
                    setDropLocation(tile.dropLocation);
                    setRouteMode(tile.routeMode);
                    setSelectedQuickTile(tile);
                    setStepError(null);
                  }}
                >
                  <span className="mt-quick-dest-icon" aria-hidden="true">
                    {tile.isMoreTile ? (
                      <LayoutGrid size={15} />
                    ) : tile.category === 'AIRPORTS' ? (
                      <Plane size={15} />
                    ) : tile.category === 'TOURISM' ? (
                      <Mountain size={15} />
                    ) : (
                      <Landmark size={15} />
                    )}
                  </span>
                  <span className="mt-quick-dest-title">
                    {isTa ? tile.titleTa : tile.titleEn}
                  </span>
                </button>
              );
            })}
          </div>

          {/* Concise 1-line distance/time badge when Tiles 1-5 are tapped */}
          {selectedQuickTile && !selectedQuickTile.isMoreTile && (
            <div className="mt-quick-route-badge" data-testid="quick-dest-badge">
              <span style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                📍 {isTa ? selectedQuickTile.titleTa : selectedQuickTile.titleEn} •{' '}
                {selectedQuickTile.oneWayKm} {isTa ? 'கி.மீ' : 'km'} •{' '}
                {isTa ? selectedQuickTile.durationTa : selectedQuickTile.durationEn}
              </span>
              <span style={{ color: '#ffc107', fontWeight: 900, whiteSpace: 'nowrap' }}>
                {formatInr(computeQuickTileFare(selectedQuickTile, tariffs, effectiveTollConfig))}+
              </span>
            </div>
          )}

          {/* 2. Symmetrical 3-Zone Route Card ([ 🎤 | Manual Type + Autocomplete | 📍 ] + Side Swap ⇅) */}
          <div
            className="mt-wizard-card"
            style={{ flexShrink: 0, padding: '12px 13px', display: 'grid', gap: 9 }}
            data-testid="clean-location-card"
          >
            <div className="mt-route-card-row">
              <div className="mt-route-fields-stack">
                {/* Pickup Location 3-Zone Box */}
                <div className="mt-route-field-wrap">
                  <label
                    htmlFor="wizard-pickup"
                    style={{
                      display: 'block',
                      fontSize: 11,
                      fontWeight: 700,
                      color: '#a7bce2',
                      marginBottom: 4
                    }}
                  >
                    {isTa ? 'பிக்-அப் இடம்' : 'Pickup Location'}
                  </label>
                  <div className="mt-route-zone-box">
                    <button
                      type="button"
                      className={`mt-route-zone-icon mic ${voiceListening ? 'listening' : ''}`}
                      onClick={handleToggleVoice}
                      disabled={aiParsing}
                      aria-label={isTa ? 'குரல் மூலம் பிக்-அப் / பயணம் சொல்லவும்' : 'Voice input for pickup or trip'}
                      title={isTa ? 'தமிழில் / ஆங்கிலத்தில் பேசவும்' : 'Speak in Tamil or English'}
                      data-testid="pickup-voice-btn"
                    >
                      {voiceListening ? <MicOff size={16} /> : <Mic size={16} />}
                    </button>
                    <input
                      id="wizard-pickup"
                      type="text"
                      className="mt-route-zone-input"
                      value={pickupLocation}
                      onFocus={() => setActiveSuggestionField('pickup')}
                      onBlur={() =>
                        setTimeout(
                          () => setActiveSuggestionField((cur) => (cur === 'pickup' ? null : cur)),
                          140
                        )
                      }
                      onChange={(e) => {
                        setPickupLocation(e.target.value);
                        setActiveSuggestionField('pickup');
                      }}
                      placeholder={isTa ? 'பிக்-அப் இடம் தட்டச்சு செய்யவும்' : 'Type pickup location'}
                      aria-label={isTa ? 'பிக்-அப் இடம்' : 'Pickup Location'}
                      data-testid="pickup-input"
                    />
                    <button
                      type="button"
                      className="mt-route-zone-icon pin"
                      onClick={handleUseCurrentLocation}
                      disabled={locatingGps}
                      aria-label={isTa ? 'தற்போதைய GPS இடம்' : 'Use current GPS location'}
                      title={isTa ? 'தற்போதைய GPS இடம்' : 'Current GPS Location'}
                      data-testid="use-my-location-btn"
                    >
                      <MapPin size={16} />
                    </button>
                  </div>

                  {pickupSuggestions.length > 0 && (
                    <div className="mt-route-autocomplete" data-testid="pickup-autocomplete-list">
                      {pickupSuggestions.map((item) => (
                        <button
                          key={`pk_${item.id}`}
                          type="button"
                          className="mt-route-autocomplete-item"
                          onMouseDown={(e) => {
                            e.preventDefault();
                            setPickupLocation(item.label);
                            setActiveSuggestionField(null);
                          }}
                          onClick={() => {
                            setPickupLocation(item.label);
                            setActiveSuggestionField(null);
                          }}
                        >
                          <span>{item.label}</span>
                          <span style={{ fontSize: 10.5, color: '#ffc107', fontWeight: 700 }}>
                            {isTa ? item.subTa : item.subEn}
                          </span>
                        </button>
                      ))}
                    </div>
                  )}
                </div>

                {/* Drop Location 3-Zone Box */}
                <div className="mt-route-field-wrap">
                  <label
                    htmlFor="wizard-drop"
                    style={{
                      display: 'block',
                      fontSize: 11,
                      fontWeight: 700,
                      color: '#a7bce2',
                      marginBottom: 4
                    }}
                  >
                    {isTa ? 'செல்லும் இடம்' : 'Drop Location'}
                  </label>
                  <div className="mt-route-zone-box">
                    <button
                      type="button"
                      className={`mt-route-zone-icon mic ${voiceListening ? 'listening' : ''}`}
                      onClick={handleToggleVoice}
                      disabled={aiParsing}
                      aria-label={isTa ? 'தமிழில் பேசவும் (ta-IN)' : 'Speak trip details'}
                      title={isTa ? 'தமிழில் / ஆங்கிலத்தில் பேசவும்' : 'Speak trip details'}
                      data-testid="ai-voice-btn"
                    >
                      {voiceListening ? <MicOff size={16} /> : <Mic size={16} />}
                    </button>
                    <input
                      id="wizard-drop"
                      type="text"
                      className="mt-route-zone-input"
                      value={dropLocation}
                      onFocus={() => setActiveSuggestionField('drop')}
                      onBlur={() =>
                        setTimeout(
                          () => setActiveSuggestionField((cur) => (cur === 'drop' ? null : cur)),
                          140
                        )
                      }
                      onChange={(e) => {
                        setDropLocation(e.target.value);
                        setActiveSuggestionField('drop');
                      }}
                      placeholder={isTa ? 'செல்லும் இடம் தட்டச்சு செய்யவும்' : 'Type drop location'}
                      aria-label={isTa ? 'செல்லும் இடம்' : 'Drop Location'}
                      data-testid="drop-input"
                    />
                    <button
                      type="button"
                      className="mt-route-zone-icon pin"
                      onClick={() => {
                        setDropPinQuery('');
                        setShowDropPinModal(true);
                      }}
                      aria-label={isTa ? 'பிரபல இடத்தைத் தேர்ந்தெடுக்கவும்' : 'Choose drop location pin'}
                      title={isTa ? 'இடப் பட்டியல் / மேப் பின்' : 'Select Drop Pin'}
                      data-testid="drop-pin-selector-btn"
                    >
                      <MapPin size={16} />
                    </button>
                  </div>

                  {dropSuggestions.length > 0 && (
                    <div className="mt-route-autocomplete" data-testid="drop-autocomplete-list">
                      {dropSuggestions.map((item) => (
                        <button
                          key={`dp_${item.id}`}
                          type="button"
                          className="mt-route-autocomplete-item"
                          onMouseDown={(e) => {
                            e.preventDefault();
                            setDropLocation(item.label);
                            setActiveSuggestionField(null);
                          }}
                          onClick={() => {
                            setDropLocation(item.label);
                            setActiveSuggestionField(null);
                          }}
                        >
                          <span>{item.label}</span>
                          <span style={{ fontSize: 10.5, color: '#ffc107', fontWeight: 700 }}>
                            {isTa ? item.subTa : item.subEn}
                          </span>
                        </button>
                      ))}
                    </div>
                  )}
                </div>
              </div>

              <button
                type="button"
                className="mt-route-swap-vert"
                onClick={() => {
                  setPickupLocation(dropLocation);
                  setDropLocation(pickupLocation);
                  setActiveSuggestionField(null);
                }}
                aria-label={isTa ? 'இடங்களை மாற்று' : 'Swap pickup and drop'}
                title={isTa ? 'பிக்-அப் & டிராப் மாற்று' : 'Swap Pickup & Drop'}
                data-testid="swap-locations-btn"
              >
                <ArrowUpDown size={17} />
              </button>
            </div>

            {aiParsedBanner && (
              <div
                style={{
                  padding: '9px 11px',
                  borderRadius: 11,
                  background: 'rgba(0, 229, 255, 0.09)',
                  border: '1px solid rgba(0, 229, 255, 0.34)',
                  fontSize: 11.5,
                  lineHeight: 1.4
                }}
                data-testid="ai-parsed-banner"
              >
                <div className="mt-row" style={{ gap: 6 }}>
                  <strong className="mt-gold-text">{aiParsedBanner.summaryText}</strong>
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
                    aria-label={isTa ? 'மூடு' : 'Dismiss AI summary'}
                  >
                    <X size={13} />
                  </button>
                </div>

                {aiConsultantReply && (
                  <div style={{ marginTop: 6 }}>
                    <div style={{ color: '#e6f0ff', fontSize: 11.5 }}>
                      {aiConsultantReply.recommendedCabTitle} •{' '}
                      <strong className="mt-gold-text">
                        {formatInr(aiConsultantReply.fareBreakdown.totalEstimatedFareInr)}
                      </strong>{' '}
                      ({aiConsultantReply.fareBreakdown.roundTripDistanceKm} km)
                    </div>
                    <div className="mt-row-start" style={{ marginTop: 7, gap: 6, flexWrap: 'wrap' }}>
                      <button
                        type="button"
                        className="mt-chip active"
                        style={{ fontSize: 10.5, padding: '4px 10px' }}
                        onClick={() => setShowConsultantModal(true)}
                        data-testid="open-travel-consultant-btn"
                      >
                        <Sparkles size={11} />
                        <span>
                          {aiConsultantReply.detectedLanguage === 'ta'
                            ? 'முழு திட்டம் & உறுதி'
                            : 'Full Plan & Confirm'}
                        </span>
                      </button>
                      <button
                        type="button"
                        className="mt-chip"
                        style={{ fontSize: 10.5, padding: '4px 10px' }}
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
                        {ttsSpeaking ? <VolumeX size={11} color="#ff5252" /> : <Volume2 size={11} color="#00e5ff" />}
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
                )}
              </div>
            )}

            {gpsStatusNote && (
              <div style={{ fontSize: 11, color: '#00e676' }} data-testid="gps-status-note">
                📍 {gpsStatusNote}
              </div>
            )}
          </div>

          {/* 3. Clean Spacious Date/Time + Trip Type + Passengers Card */}
          <div
            className="mt-wizard-card"
            style={{
              flexShrink: 0,
              padding: '14px 14px',
              display: 'flex',
              flexDirection: 'column',
              gap: 12
            }}
          >
            {/* Date & Time 2-Column Row */}
            <div className="mt-grid-2" style={{ gap: 10 }}>
              <div>
                <label
                  htmlFor="wizard-date"
                  style={{
                    fontSize: 11,
                    color: '#a7bce2',
                    fontWeight: 700,
                    display: 'flex',
                    alignItems: 'center',
                    gap: 5,
                    marginBottom: 5
                  }}
                >
                  <Calendar size={12} color="#00e5ff" />
                  {isTa ? 'தேதி' : 'Date'}
                </label>
                <input
                  id="wizard-date"
                  type="date"
                  className="mt-wizard-input-sm"
                  style={{ minHeight: 42 }}
                  value={isoDate}
                  min={todayIsoDate()}
                  onChange={(e) => setIsoDate(e.target.value)}
                  data-testid="date-input"
                />
              </div>
              <div>
                <label
                  htmlFor="wizard-time"
                  style={{
                    fontSize: 11,
                    color: '#a7bce2',
                    fontWeight: 700,
                    display: 'flex',
                    alignItems: 'center',
                    gap: 5,
                    marginBottom: 5
                  }}
                >
                  <Clock size={12} color="#ffc107" />
                  {isTa ? 'நேரம்' : 'Time'}
                </label>
                <input
                  id="wizard-time"
                  type="time"
                  className="mt-wizard-input-sm"
                  style={{ minHeight: 42 }}
                  value={format12hTo24h(pickupTime)}
                  onChange={(e) => setPickupTime(format24hTo12h(e.target.value))}
                  data-testid="time-input"
                />
              </div>
            </div>

            {/* Clean Trip Type Toggle: ஒரு வழி / சுற்றுப்பயணம் */}
            <div className="mt-grid-2" style={{ gap: 8 }}>
              <button
                type="button"
                className={`mt-chip ${routeMode === 'ONE_WAY' ? 'active' : ''}`}
                style={{ justifyContent: 'center', minHeight: 40, fontSize: 12.5, fontWeight: 800 }}
                onClick={() => setRouteMode('ONE_WAY')}
                data-testid="mode-one-way"
              >
                {isTa ? 'ஒரு வழி' : 'One-Way'}
              </button>
              <button
                type="button"
                className={`mt-chip ${routeMode === 'ROUND_TRIP' ? 'active' : ''}`}
                style={{ justifyContent: 'center', minHeight: 40, fontSize: 12.5, fontWeight: 800 }}
                onClick={() => setRouteMode('ROUND_TRIP')}
                data-testid="mode-round-trip"
              >
                {isTa ? 'சுற்றுப்பயணம்' : 'Round-Trip'}
              </button>
            </div>

            {/* Passenger Quick-Tap Pills (1, 2, 3, 4, 5, 6+) */}
            <div>
              <div className="mt-row" style={{ marginBottom: 6 }}>
                <span
                  style={{
                    fontSize: 11,
                    fontWeight: 700,
                    color: '#a7bce2',
                    display: 'inline-flex',
                    alignItems: 'center',
                    gap: 5
                  }}
                >
                  <Users size={12} color="#ffc107" />
                  {isTa ? 'பயணிகள்' : 'Passengers'}
                </span>
                {passengerCount >= 6 && (
                  <span className="mt-row-start" style={{ gap: 6 }}>
                    <button
                      type="button"
                      className="mt-chip"
                      style={{ padding: '2px 9px', fontSize: 12 }}
                      onClick={() => setPassengerCount((p) => Math.max(1, p - 1))}
                      aria-label={isTa ? 'பயணிகள் குறை' : 'Decrease passengers'}
                    >
                      −
                    </button>
                    <strong className="mt-gold-text" style={{ fontSize: 12 }}>
                      {passengerCount} {isTa ? 'பேர்' : 'Pax'}
                    </strong>
                    <button
                      type="button"
                      className="mt-chip"
                      style={{ padding: '2px 9px', fontSize: 12 }}
                      onClick={() => setPassengerCount((p) => Math.min(16, p + 1))}
                      aria-label={isTa ? 'பயணிகள் கூட்டு' : 'Increase passengers'}
                    >
                      +
                    </button>
                  </span>
                )}
              </div>
              <div className="mt-pax-row" style={{ gap: 7 }}>
                {[1, 2, 3, 4, 5, 6].map((n) => {
                  const isSixPlus = n === 6;
                  const active = isSixPlus ? passengerCount >= 6 : passengerCount === n;
                  return (
                    <button
                      key={n}
                      type="button"
                      className={`mt-pax-pill ${active ? 'active' : ''}`}
                      style={{ minHeight: 38 }}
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

          {/* 4. Gold Primary CTA Button */}
          <div className="mt-wizard-footer" style={{ marginTop: 4, flexShrink: 0 }}>
            <button
              type="button"
              className="mt-btn-gold"
              style={{ minHeight: 50, fontSize: 14, fontWeight: 900, letterSpacing: 0.3 }}
              onClick={handleGoStep2}
              data-testid="wizard-step1-next"
            >
              <span>{isTa ? 'கார்களைப் பார்க்கவும்' : 'View Available Cabs'}</span>
              <ArrowRight size={17} />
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
                      <div className="mt-row-start" style={{ gap: 10, fontSize: 11, color: '#d8e6ff', flexWrap: 'wrap' }}>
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
        <div
          className="mt-wizard-stage"
          style={{ overflowY: 'auto' }}
          data-testid="wizard-step-3"
        >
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

            {/* Automated Route Tollgate & +Buffer Breakdown Line Item */}
            <div
              className="mt-row"
              style={{
                marginTop: 7,
                paddingTop: 7,
                borderTop: '1px dashed rgba(255,193,7,0.35)',
                fontSize: 11
              }}
              data-testid="wizard-toll-line-item"
            >
              <span style={{ color: '#ffe082', maxWidth: '74%' }}>
                🚧{' '}
                {isTa
                  ? selectedOffer.tollAnalysis.lineItemLabelTa
                  : selectedOffer.tollAnalysis.lineItemLabelEn}
              </span>
              <strong style={{ color: '#ffc107', whiteSpace: 'nowrap' }}>
                {formatInr(selectedOffer.tollAnalysis.totalTollWithBufferInr)}
              </strong>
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

          {/* 99% Automated Advance Payment & Company QR Card */}
          <div
            className="mt-wizard-card mt-wizard-card-gold"
            style={{ flexShrink: 0, display: 'grid', gap: 9 }}
            data-testid="step3-advance-qr-card"
          >
            <div className="mt-row">
              <span style={{ fontSize: 11.5, fontWeight: 900, color: '#ffc107', letterSpacing: 0.4 }}>
                {isTa
                  ? `பயண முன்பணம் & நிறுவன QR (${advanceBreakdown.advancePercent}%)`
                  : `ADVANCE PAYMENT & COMPANY QR (${advanceBreakdown.advancePercent}%)`}
              </span>
              <span
                className={`mt-badge ${advancePaidToggle ? 'mt-badge-green' : 'mt-badge-amber'}`}
                data-testid="step3-advance-status-badge"
              >
                {advancePaidToggle
                  ? isTa
                    ? 'ADVANCE PAID ✔'
                    : 'ADVANCE PAID ✔'
                  : isTa
                    ? 'PAYMENT PENDING'
                    : 'PAYMENT PENDING'}
              </span>
            </div>

            <div className="mt-grid-3" style={{ gap: 6 }}>
              <div
                style={{
                  padding: '6px 8px',
                  borderRadius: 9,
                  background: 'rgba(3,11,38,0.75)',
                  border: '1px solid rgba(255,255,255,0.1)'
                }}
              >
                <div style={{ fontSize: 9.5, color: '#a7bce2' }}>
                  {isTa ? 'மொத்த கட்டணம்' : 'Total Fare'}
                </div>
                <div style={{ fontSize: 13, fontWeight: 800, color: '#ffffff' }}>
                  {formatInr(advanceBreakdown.totalFareInr)}
                </div>
              </div>
              <div
                style={{
                  padding: '6px 8px',
                  borderRadius: 9,
                  background: 'rgba(255,193,7,0.12)',
                  border: '1px solid rgba(255,193,7,0.5)'
                }}
              >
                <div style={{ fontSize: 9.5, color: '#ffe082' }}>
                  {isTa ? `முன்பணம் (${advanceBreakdown.advancePercent}%)` : `Advance (${advanceBreakdown.advancePercent}%)`}
                </div>
                <div
                  style={{ fontSize: 13.5, fontWeight: 900, color: '#ffc107' }}
                  data-testid="step3-advance-amount"
                >
                  {formatInr(advanceBreakdown.advanceAmountInr)}
                </div>
              </div>
              <div
                style={{
                  padding: '6px 8px',
                  borderRadius: 9,
                  background: 'rgba(0,229,255,0.08)',
                  border: '1px solid rgba(0,229,255,0.35)'
                }}
              >
                <div style={{ fontSize: 9.5, color: '#9deeff' }}>
                  {isTa ? 'முடிவில் மீதி' : 'Balance Due'}
                </div>
                <div
                  style={{ fontSize: 13, fontWeight: 800, color: '#00e5ff' }}
                  data-testid="step3-balance-amount"
                >
                  {formatInr(advanceBreakdown.balanceAfterRideInr)}
                </div>
              </div>
            </div>

            <MerchantQrCard
              config={effectivePaymentConfig}
              amountInr={advanceBreakdown.advanceAmountInr}
              isTa={isTa}
              compact
            />

            <div style={{ display: 'grid', gap: 6 }}>
              <input
                type="text"
                className="mt-wizard-input-sm"
                value={utrRefInput}
                onChange={(e) => setUtrRefInput(e.target.value)}
                placeholder={
                  isTa
                    ? 'UPI UTR / பரிவர்த்தனை எண் (விருப்பம் — எ.கா: 412890123456)'
                    : 'UPI UTR / Transaction Ref (Optional — e.g. 412890123456)'
                }
                aria-label={isTa ? 'UPI UTR எண்' : 'UPI UTR Reference'}
                data-testid="utr-ref-input"
              />
              <button
                type="button"
                className={advancePaidToggle ? 'mt-pill-btn mt-pill-gold' : 'mt-btn-outline'}
                style={{
                  width: '100%',
                  minHeight: 42,
                  justifyContent: 'center',
                  borderColor: advancePaidToggle ? '#00e676' : 'rgba(255, 193, 7, 0.55)',
                  background: advancePaidToggle ? 'rgba(0, 230, 118, 0.16)' : undefined,
                  color: advancePaidToggle ? '#00e676' : '#ffe082',
                  fontWeight: 800,
                  fontSize: 12
                }}
                onClick={() => setAdvancePaidToggle((prev) => !prev)}
                data-testid="mark-advance-paid-toggle"
              >
                <CheckCircle2 size={15} />
                <span>
                  {advancePaidToggle
                    ? isTa
                      ? 'முன்பணம் செலுத்திவிட்டேன் ✔ (உறுதி)'
                      : 'Advance Paid ✔ (Confirmed)'
                    : isTa
                      ? `முன்பணம் செலுத்திவிட்டேன் (${formatInr(advanceBreakdown.advanceAmountInr)})`
                      : `Mark Advance Paid (${formatInr(advanceBreakdown.advanceAmountInr)})`}
                </span>
              </button>
              {effectivePaymentConfig.requireAdvanceBeforeRide && !advancePaidToggle && (
                <div style={{ fontSize: 10.5, color: '#ffca28', lineHeight: 1.35 }}>
                  ⚠{' '}
                  {isTa
                    ? 'பயணம் தொடங்கும் முன் முன்பணத்தை QR மூலம் செலுத்தி ஓட்டுநரிடம் உறுதிப்படுத்தவும் (இப்போது முன்பதிவு தொடரலாம்).'
                    : 'Advance is due before ride start via QR (you can confirm booking now and pay/verify before pickup).'}
                </div>
              )}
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

            {confirmedPaymentInfo && (
              <div
                style={{
                  marginTop: 8,
                  padding: '8px 10px',
                  borderRadius: 10,
                  background:
                    confirmedPaymentInfo.status === 'PAID'
                      ? 'rgba(0, 230, 118, 0.12)'
                      : 'rgba(255, 202, 40, 0.12)',
                  border:
                    confirmedPaymentInfo.status === 'PAID'
                      ? '1px solid rgba(0, 230, 118, 0.5)'
                      : '1px solid rgba(255, 202, 40, 0.5)',
                  display: 'grid',
                  gap: 6
                }}
                data-testid="confirmed-payment-status-box"
              >
                <div className="mt-row">
                  <span
                    className={`mt-badge ${
                      confirmedPaymentInfo.status === 'PAID' ? 'mt-badge-green' : 'mt-badge-amber'
                    }`}
                    data-testid="confirmed-payment-badge"
                  >
                    {confirmedPaymentInfo.status === 'PAID'
                      ? isTa
                        ? `ADVANCE PAID ✔ (${formatInr(confirmedPaymentInfo.advanceAmountInr)})`
                        : `ADVANCE PAID ✔ (${formatInr(confirmedPaymentInfo.advanceAmountInr)})`
                      : isTa
                        ? `PAYMENT PENDING (${formatInr(confirmedPaymentInfo.advanceAmountInr)} நிலுவை)`
                        : `PAYMENT PENDING (${formatInr(confirmedPaymentInfo.advanceAmountInr)} Due)`}
                  </span>
                  <span style={{ fontSize: 11, color: '#cfe0ff', fontWeight: 700 }}>
                    {isTa ? 'மீதி: ' : 'Balance: '}
                    {formatInr(confirmedPaymentInfo.balanceAfterRideInr)}
                  </span>
                </div>
                {confirmedPaymentInfo.utrRef && (
                  <div style={{ fontSize: 10.5, color: '#9deeff' }}>
                    UTR / Ref: <strong>{confirmedPaymentInfo.utrRef}</strong>
                  </div>
                )}
                {confirmedPaymentInfo.status === 'PENDING' && (
                  <div className="mt-row" style={{ gap: 6 }}>
                    <span style={{ fontSize: 10.5, color: '#ffe082', flex: 1 }}>
                      {isTa
                        ? 'பயணம் தொடங்கும் முன் நிறுவன QR மூலம் முன்பணம் செலுத்தவும்'
                        : 'Pay advance via Company QR before ride starts'}
                    </span>
                    {onVerifyBookingAdvance && (
                      <button
                        type="button"
                        className="mt-pill-btn mt-pill-gold"
                        style={{ minHeight: 32, fontSize: 10.5, padding: '4px 10px' }}
                        onClick={() =>
                          onVerifyBookingAdvance(
                            confirmedState.booking.bookingRef,
                            confirmedPaymentInfo.advanceAmountInr
                          )
                        }
                        data-testid="confirmed-verify-advance-btn"
                      >
                        <CheckCircle2 size={12} />
                        <span>{isTa ? 'முன்பணம் உறுதி' : 'Confirm Paid'}</span>
                      </button>
                    )}
                  </div>
                )}
              </div>
            )}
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
          fleetContext={{ vehicles, existingBookings, tariffs, tollgateConfig: effectiveTollConfig }}
          initialReply={aiConsultantReply}
          voiceModeEnabled={voiceModeEnabled}
          onToggleVoiceMode={setVoiceModeEnabled}
          onAutoFillWizard={applyConsultantReplyToWizard}
          onConfirmAndDispatch={handleConfirmConsultantDispatch}
          onClose={() => setShowConsultantModal(false)}
        />
      )}

      {showDropPinModal && (
        <div
          className="mt-overlay"
          role="dialog"
          aria-modal="true"
          data-testid="drop-pin-selector-modal"
          onClick={() => setShowDropPinModal(false)}
        >
          <div className="mt-modal" onClick={(e) => e.stopPropagation()}>
            <div className="mt-row" style={{ marginBottom: 10 }}>
              <div className="mt-row-start" style={{ gap: 8 }}>
                <MapPin size={18} color="#00e5ff" />
                <div>
                  <div className="mt-section-label" style={{ marginBottom: 0 }}>
                    {isTa ? 'செல்லும் இடப் பட்டியல்' : 'MAP PIN & POPULAR DROPS'}
                  </div>
                  <h3 className="mt-heading" style={{ margin: 0, fontSize: 16 }}>
                    {isTa ? 'செல்லும் இடத்தைத் தேர்ந்தெடுக்கவும்' : 'Select Drop Destination'}
                  </h3>
                </div>
              </div>
              <button
                type="button"
                className="mt-icon-btn"
                aria-label={isTa ? 'மூடு' : 'Close drop selector'}
                onClick={() => setShowDropPinModal(false)}
              >
                <X size={16} />
              </button>
            </div>

            <div className="mt-dest-search-wrap" style={{ marginBottom: 10 }}>
              <Search size={15} className="mt-dest-search-icon" />
              <input
                type="text"
                className="mt-dest-search-input"
                value={dropPinQuery}
                onChange={(e) => setDropPinQuery(e.target.value)}
                placeholder={isTa ? 'ஊர், கோவில், ஏர்போர்ட் தேடு...' : 'Search city, temple, airport...'}
                aria-label={isTa ? 'இடம் தேடு' : 'Search destination'}
                data-testid="drop-pin-search-input"
              />
            </div>

            <div style={{ display: 'grid', gap: 7, maxHeight: 300, overflowY: 'auto' }}>
              {dropPinMatches.map((item) => (
                <button
                  key={`pin_${item.id}`}
                  type="button"
                  className="mt-card"
                  style={{
                    textAlign: 'left',
                    padding: '9px 11px',
                    cursor: 'pointer',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    gap: 8
                  }}
                  data-testid={`drop-pin-item-${item.id}`}
                  onClick={() => {
                    setDropLocation(item.label);
                    if (item.routeMode) {
                      setRouteMode(item.routeMode);
                    }
                    setShowDropPinModal(false);
                    onNotify?.(
                      isTa
                        ? `செல்லும் இடம் அமைக்கப்பட்டது: ${item.label}`
                        : `Drop selected: ${item.label}`
                    );
                  }}
                >
                  <div>
                    <div style={{ fontSize: 13, fontWeight: 800, color: '#ffffff' }}>{item.label}</div>
                    <div style={{ fontSize: 11, color: '#a7bce2' }}>
                      {isTa ? item.subTa : item.subEn}
                    </div>
                  </div>
                  <MapPin size={15} color="#ffc107" />
                </button>
              ))}
            </div>

            {onNavigateTour && (
              <button
                type="button"
                className="mt-btn-outline"
                style={{ width: '100%', marginTop: 10, minHeight: 40, fontSize: 12 }}
                onClick={() => {
                  setShowDropPinModal(false);
                  onNavigateTour();
                }}
              >
                <LayoutGrid size={14} />
                <span>{isTa ? '100+ சுற்றுலா & கோவில் இடங்கள் பார்க்க' : 'Browse 100+ Destinations in Tour'}</span>
              </button>
            )}
          </div>
        </div>
      )}
    </div>
  );
};
