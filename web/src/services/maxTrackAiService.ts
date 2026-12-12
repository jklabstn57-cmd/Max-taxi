import { GoogleGenAI, Type } from '@google/genai';
import { AppLanguage } from '../i18n/strings';
import {
  Booking,
  calculateEstimatedFare,
  DINDIGUL_PRESETS,
  estimateDistanceKm,
  FleetVehicle,
  formatInr,
  isoDateToEpochDay,
  TariffPlan,
  todayIsoDate,
  TripType,
  VehicleSeatCategory
} from '../types/maxtrack';
import {
  AcVariant,
  estimateTripDuration,
  evaluateFleetSlotAvailability,
  SlotVehicleOffer,
  TripRouteMode
} from '../utils/slotAvailability';
import {
  analyzeRouteTollgates,
  getActiveTollgateConfig,
  RouteTollAnalysis,
  TollgateRemoteConfig
} from '../utils/tollgateAnalyzer';
import { extractHillChargeInr, isHillDestination } from '../utils/tourAndTariffEngine';
import { ConsultantTtsLocale } from '../utils/voiceTts';
import {
  buildLanguageMirrorInstruction,
  detectPromptLanguage,
  getTtsLocaleForLanguage,
  MAX_TRACK_LANGUAGE_MIRROR_SYSTEM_RULE
} from './languageMirror';

export {
  detectPromptLanguage,
  getTtsLocaleForLanguage,
  MAX_TRACK_LANGUAGE_MIRROR_SYSTEM_RULE
};

export interface ParsedQuickBooking {
  pickup: string;
  drop: string;
  tripType: TripType;
  routeMode: TripRouteMode;
  hasSightseeingHalt: boolean;
  tripDays: number;
  acVariant: AcVariant;
  estimatedDurationLabel: string;
  isoDate: string;
  time: string;
  passengers: number;
  vehicleCategory: VehicleSeatCategory;
  notes: string;
  matchingCarsSummary: string;
  detectedLanguage: AppLanguage;
  ttsLocale: ConsultantTtsLocale;
  usedCloudAi: boolean;
  engineLabel: string;
  summaryText: string;
}

export interface ConsultantFareBreakdown {
  roundTripDistanceKm: number;
  billedKm: number;
  appliedPerKmRateInr: number;
  distanceFareInr: number;
  tripDays: number;
  driverBattaPerDayInr: number;
  driverBattaTotalInr: number;
  ownerHillChargeInr: number;
  permitAndTollEstimateInr: number;
  tollAnalysis?: RouteTollAnalysis;
  nonAcDiscountInr: number;
  totalEstimatedFareInr: number;
  acVariant: AcVariant;
  tariffRuleLabel: string;
}

export interface TravelConsultantReply {
  id: string;
  userQuery: string;
  detectedLanguage: AppLanguage;
  ttsLocale: ConsultantTtsLocale;
  conversationalGreeting: string;
  recommendedCabTitle: string;
  recommendedVehicleId: string;
  recommendedVehicleReg: string;
  recommendedDriverName: string;
  availableMatchingCount: number;
  timePlanSummary: string;
  consultantAdvice: string;
  spokenScript: string;
  fareBreakdown: ConsultantFareBreakdown;
  extractedBooking: ParsedQuickBooking;
  usedCloudAi: boolean;
  engineLabel: string;
}

export interface ConsultantHistoryTurn {
  role: 'user' | 'assistant';
  text: string;
}

export interface FleetContextForAi {
  vehicles: FleetVehicle[];
  existingBookings: Booking[];
  tariffs: TariffPlan[];
  tollgateConfig?: TollgateRemoteConfig;
}

export type AdvisorTripMode = 'ONE_WAY' | 'ROUND_TRIP' | 'LOCAL_PACKAGE' | 'AIRPORT';

export interface FareAdvisorRequest {
  pickup: string;
  drop: string;
  tripMode: AdvisorTripMode;
  vehicleCategory: VehicleSeatCategory;
}

export interface FareAdvisorResult {
  pickup: string;
  drop: string;
  tripMode: AdvisorTripMode;
  vehicleCategory: VehicleSeatCategory;
  distanceKm: number;
  billedKm: number;
  estimatedDuration: string;
  baseOrDistanceFareInr: number;
  driverBattaInr: number;
  estimatedTollPermitInr: number;
  totalEstimatedFareInr: number;
  tollPermitNotes: string[];
  routeHighlights: string[];
  tariffRuleApplied: string;
  aiAdvice: string;
  usedCloudAi: boolean;
  engineLabel: string;
}

export interface FleetAiInsights {
  generatedAt: string;
  usedCloudAi: boolean;
  engineLabel: string;
  executiveSummary: string;
  topEarners: Array<{ regNumber: string; driverName: string; revenueInr: number; trips: number }>;
  topRoutes: Array<{ route: string; count: number }>;
  serviceDueAlerts: Array<{ regNumber: string; modelName: string; reason: string }>;
  idlePriorityCabs: Array<{ regNumber: string; driverName: string; location: string; trips: number }>;
  actionRecommendations: string[];
}

function getWebGeminiApiKey(): string {
  const raw = (import.meta.env.VITE_GEMINI_API_KEY as string | undefined) ?? '';
  const trimmed = raw.trim();
  if (!trimmed || trimmed.startsWith('YOUR_') || trimmed.toLowerCase().includes('placeholder')) {
    return '';
  }
  return trimmed;
}

let cachedGenAiClient: { key: string; client: GoogleGenAI } | null = null;

function getWebGenAiClient(): GoogleGenAI | null {
  const apiKey = getWebGeminiApiKey();
  if (!apiKey) return null;
  if (!cachedGenAiClient || cachedGenAiClient.key !== apiKey) {
    cachedGenAiClient = { key: apiKey, client: new GoogleGenAI({ apiKey }) };
  }
  return cachedGenAiClient.client;
}

async function callGeminiWithSdk(params: {
  prompt: string;
  systemInstruction: string;
  expectJson?: boolean;
  responseSchema?: Record<string, unknown>;
  maxOutputTokens?: number;
}): Promise<string | null> {
  const client = getWebGenAiClient();
  if (!client) return null;

  let timeoutId: number | undefined;
  try {
    const requestPromise = client.models.generateContent({
      model: 'gemini-2.5-flash',
      contents: params.prompt,
      config: {
        systemInstruction: params.systemInstruction,
        temperature: 0.25,
        maxOutputTokens: params.maxOutputTokens ?? 1200,
        ...(params.expectJson ? { responseMimeType: 'application/json' } : {}),
        ...(params.responseSchema ? { responseSchema: params.responseSchema } : {})
      }
    });

    const timeoutPromise = new Promise<null>((resolve) => {
      timeoutId = window.setTimeout(() => resolve(null), 15000);
    });

    const result = await Promise.race([requestPromise, timeoutPromise]);
    if (!result) return null;
    const text = result.text?.trim();
    return text && text.length > 0 ? text : null;
  } catch {
    return null;
  } finally {
    if (timeoutId !== undefined) {
      window.clearTimeout(timeoutId);
    }
  }
}

function addDaysIso(daysOffset: number): string {
  const d = new Date();
  d.setDate(d.getDate() + daysOffset);
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

interface KnownPlace {
  canonical: string;
  canonicalTa: string;
  tripType: TripType;
  oneWayKmFromDgl: number;
  durationMinutes: number;
  tollPermitInr: number;
  permitNoteEn: string;
  permitNoteTa: string;
  routeHighwayEn: string;
  routeHighwayTa: string;
  keywords: string[];
}

const DINDIGUL_CORRIDOR_PLACES: KnownPlace[] = [
  {
    canonical: 'Dindigul Bus Stand',
    canonicalTa: 'திண்டுக்கல் பேருந்து நிலையம்',
    tripType: 'LOCAL',
    oneWayKmFromDgl: 2,
    durationMinutes: 10,
    tollPermitInr: 0,
    permitNoteEn: 'No highway toll within Dindigul town limits.',
    permitNoteTa: 'திண்டுக்கல் நகர எல்லைக்குள் சுங்கக் கட்டணம் இல்லை.',
    routeHighwayEn: 'Dindigul Town Center',
    routeHighwayTa: 'திண்டுக்கல் நகர மையம்',
    keywords: ['bus stand', 'பஸ் ஸ்டாண்ட்', 'பேருந்து நிலையம்', 'dindigul bus', 'town']
  },
  {
    canonical: 'Dindigul Railway Junction',
    canonicalTa: 'திண்டுக்கல் ரயில்வே ஜங்ஷன்',
    tripType: 'LOCAL',
    oneWayKmFromDgl: 3,
    durationMinutes: 12,
    tollPermitInr: 0,
    permitNoteEn: 'Station drop-off lane entry included (parking >10 min at actuals).',
    permitNoteTa: 'ரயில் நிலையம் இறக்கும் இடம் சேர்க்கப்பட்டுள்ளது (10 நிமிடத்திற்கு மேல் பார்க்கிங் கட்டணம்).',
    routeHighwayEn: 'Dindigul Station Road',
    routeHighwayTa: 'திண்டுக்கல் ரயில் நிலைய சாலை',
    keywords: ['railway', 'junction', 'station', 'ரயில்', 'ஜங்ஷன்', 'ரயில்வே']
  },
  {
    canonical: 'Dindigul Rockfort',
    canonicalTa: 'திண்டுக்கல் மலைக்கோட்டை',
    tripType: 'LOCAL',
    oneWayKmFromDgl: 3,
    durationMinutes: 12,
    tollPermitInr: 0,
    permitNoteEn: 'Local Dindigul town route — zero toll.',
    permitNoteTa: 'உள்ளூர் மலைக்கோட்டை வழி — சுங்கக் கட்டணம் இல்லை.',
    routeHighwayEn: 'Rockfort Main Road',
    routeHighwayTa: 'மலைக்கோட்டை பிரதான சாலை',
    keywords: ['rockfort', 'malaikottai', 'மலைக்கோட்டை', 'fort']
  },
  {
    canonical: 'Gandhigram University',
    canonicalTa: 'காந்திகிராமம் பல்கலைக்கழகம்',
    tripType: 'LOCAL',
    oneWayKmFromDgl: 12,
    durationMinutes: 22,
    tollPermitInr: 0,
    permitNoteEn: 'Via NH 44 South (no toll gate before Gandhigram).',
    permitNoteTa: 'NH 44 தெற்கு வழி — காந்திகிராமம் வரை சுங்கச்சாவடி இல்லை.',
    routeHighwayEn: 'NH 44 South',
    routeHighwayTa: 'NH 44 தெற்கு வழி',
    keywords: ['gandhigram', 'காந்திகிராமம்', 'gri']
  },
  {
    canonical: 'PSNA Engineering College',
    canonicalTa: 'PSNA பொறியியல் கல்லூரி',
    tripType: 'LOCAL',
    oneWayKmFromDgl: 12,
    durationMinutes: 22,
    tollPermitInr: 0,
    permitNoteEn: 'Via Palani Road (Kothandaraman Nagar) — zero toll.',
    permitNoteTa: 'பழனி சாலை வழி — சுங்கக் கட்டணம் இல்லை.',
    routeHighwayEn: 'Palani Main Road',
    routeHighwayTa: 'பழனி பிரதான சாலை',
    keywords: ['psna', 'college', 'கல்லூரி']
  },
  {
    canonical: 'Dindigul Collectorate',
    canonicalTa: 'திண்டுக்கல் ஆட்சியர் அலுவலகம்',
    tripType: 'LOCAL',
    oneWayKmFromDgl: 5,
    durationMinutes: 15,
    tollPermitInr: 0,
    permitNoteEn: 'Velunatchiyar Complex — local town tariff applies.',
    permitNoteTa: 'வேலுநாச்சியார் வளாகம் — உள்ளூர் கட்டணம்.',
    routeHighwayEn: 'Velunatchiyar Complex Road',
    routeHighwayTa: 'வேலுநாச்சியார் வளாக சாலை',
    keywords: ['collectorate', 'கலெக்டர்', 'ஆட்சியர்']
  },
  {
    canonical: 'Palani Murugan Temple',
    canonicalTa: 'பழனி முருகன் கோவில்',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 58,
    durationMinutes: 80,
    tollPermitInr: 60,
    permitNoteEn: 'SH 35 Palani Highway • Temple hill base parking approx. ₹60.',
    permitNoteTa: 'SH 35 பழனி நெடுஞ்சாலை • கோவில் அடிவாரம் பார்க்கிங் சுமார் ₹60.',
    routeHighwayEn: 'SH 35 via Oddanchatram',
    routeHighwayTa: 'ஒட்டன்சத்திரம் வழியாக பழனி நெடுஞ்சாலை',
    keywords: ['palani', 'pazhani', 'பழனி', 'murugan']
  },
  {
    canonical: 'Kodaikanal Hill Station',
    canonicalTa: 'கொடைக்கானல் மலைவாசஸ்தலம்',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 96,
    durationMinutes: 165,
    tollPermitInr: 250,
    permitNoteEn: 'Kodaikanal Ghat Road Checkpost & Green Tax / Hill Permit approx. ₹250 (AC off on steep hairpins).',
    permitNoteTa: 'கொடைக்கானல் மலைப்பாதை சோதனைச்சாவடி & பசுமை வரி சுமார் ₹250 (செங்குத்து வளைவுகளில் ஏசி நிறுத்தப்படும்).',
    routeHighwayEn: 'Batlagundu – Silver Cascade Ghat Road',
    routeHighwayTa: 'வத்தலகுண்டு – சில்வர் கேஸ்கேட் மலைப்பாதை',
    keywords: ['kodaikanal', 'kodai', 'கொடைக்கானல்', 'கொடை']
  },
  {
    canonical: 'Sabarimala (Pamba / Nilakkal)',
    canonicalTa: 'சபரிமலை (பம்பை / நிலக்கல்)',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 220,
    durationMinutes: 345,
    tollPermitInr: 1200,
    permitNoteEn: 'Via Theni – Kumily – Vandiperiyar – Erumeli • Kerala Inter-State Permit & Nilakkal/Pamba Forest Checkpost approx. ₹1,200.',
    permitNoteTa: 'தேனி – குமுளி – வண்டிப்பெரியாறு – எருமேலி வழி • கேரள மாநில எல்லை அனுமதி & நிலக்கல்/பம்பை சோதனைச்சாவடி சுமார் ₹1,200.',
    routeHighwayEn: 'Theni – Kumily – Erumeli – Nilakkal / Pamba',
    routeHighwayTa: 'தேனி – குமுளி – எருமேலி – நிலக்கல் / பம்பை',
    keywords: ['sabarimala', 'sabarimalai', 'pamba', 'nilakkal', 'ayyappan', 'சபரிமலை', 'பம்பை', 'நிலக்கல்', 'ஐயப்பன்']
  },
  {
    canonical: 'Oddanchatram Market',
    canonicalTa: 'ஒட்டன்சத்திரம் சந்தை',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 31,
    durationMinutes: 45,
    tollPermitInr: 0,
    permitNoteEn: 'Via Palani Highway — no toll plaza.',
    permitNoteTa: 'பழனி நெடுஞ்சாலை வழி — சுங்கச்சாவடி இல்லை.',
    routeHighwayEn: 'SH 35 Palani Road',
    routeHighwayTa: 'பழனி நெடுஞ்சாலை',
    keywords: ['oddanchatram', 'ஒட்டன்சத்திரம்']
  },
  {
    canonical: 'Batlagundu Town',
    canonicalTa: 'வத்தலகுண்டு நகரம்',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 38,
    durationMinutes: 55,
    tollPermitInr: 65,
    permitNoteEn: 'Via NH 44 / Kodai Road Junction • Approx. ₹65 highway toll.',
    permitNoteTa: 'NH 44 / கொடைரோடு வழி • சுமார் ₹65 சுங்கக் கட்டணம்.',
    routeHighwayEn: 'Kodai Road – Batlagundu Highway',
    routeHighwayTa: 'கொடைரோடு – வத்தலகுண்டு சாலை',
    keywords: ['batlagundu', 'வத்தலகுண்டு', 'vathalagundu']
  },
  {
    canonical: 'Madurai Airport (IXM)',
    canonicalTa: 'மதுரை விமான நிலையம்',
    tripType: 'AIRPORT',
    oneWayKmFromDgl: 76,
    durationMinutes: 95,
    tollPermitInr: 185,
    permitNoteEn: 'NH 44 Express (Kodai Road & Chittampatti Tolls + IXM Airport Parking approx. ₹185).',
    permitNoteTa: 'NH 44 விரைவுச்சாலை (சுங்கச்சாவடி + மதுரை விமான நிலைய பார்க்கிங் சுமார் ₹185).',
    routeHighwayEn: 'NH 44 Four-Lane Express',
    routeHighwayTa: 'NH 44 நான்கு வழி விரைவுச்சாலை',
    keywords: ['madurai airport', 'ixm', 'மதுரை விமான', 'மதுரை ஏர்போர்ட்', 'airport', 'ஏர்போர்ட்', 'விமான நிலையம்']
  },
  {
    canonical: 'Madurai City / Meenakshi Temple',
    canonicalTa: 'மதுரை மீனாட்சி அம்மன் கோவில்',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 66,
    durationMinutes: 85,
    tollPermitInr: 115,
    permitNoteEn: 'NH 44 Express • Approx. ₹115 toll + temple area parking.',
    permitNoteTa: 'NH 44 விரைவுச்சாலை • சுமார் ₹115 சுங்கக் கட்டணம்.',
    routeHighwayEn: 'NH 44 South Express',
    routeHighwayTa: 'NH 44 தெற்கு விரைவுச்சாலை',
    keywords: ['madurai', 'மதுரை', 'meenakshi']
  },
  {
    canonical: 'Trichy Airport (TRZ)',
    canonicalTa: 'திருச்சி விமான நிலையம்',
    tripType: 'AIRPORT',
    oneWayKmFromDgl: 104,
    durationMinutes: 125,
    tollPermitInr: 220,
    permitNoteEn: 'NH 83 Highway • Thuvarankurichi / Manapparai Tolls + TRZ Airport Parking approx. ₹220.',
    permitNoteTa: 'NH 83 நெடுஞ்சாலை • சுங்கச்சாவடி + திருச்சி விமான நிலைய பார்க்கிங் சுமார் ₹220.',
    routeHighwayEn: 'NH 83 via Manapparai',
    routeHighwayTa: 'மணப்பாறை வழியாக NH 83',
    keywords: ['trichy', 'tiruchirappalli', 'trz', 'திருச்சி']
  },
  {
    canonical: 'Munnar Hill Station',
    canonicalTa: 'மூணாறு மலைவாசஸ்தலம்',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 155,
    durationMinutes: 255,
    tollPermitInr: 550,
    permitNoteEn: 'Via Theni & Bodi Mettu • Kerala Inter-State Permit + Checkpost approx. ₹550.',
    permitNoteTa: 'தேனி & போடி மெட்டு வழி • கேரள மாநில எல்லை அனுமதி & சோதனைச்சாவடி சுமார் ₹550.',
    routeHighwayEn: 'Theni – Bodi Mettu – Pooppara – Munnar',
    routeHighwayTa: 'தேனி – போடி மெட்டு – மூணாறு',
    keywords: ['munnar', 'மூணாறு', 'மூணார்']
  },
  {
    canonical: 'Ooty (Udhagamandalam)',
    canonicalTa: 'ஊட்டி (உதகமண்டலம்)',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 225,
    durationMinutes: 330,
    tollPermitInr: 350,
    permitNoteEn: 'Via Pollachi / Coimbatore – Mettupalayam – Coonoor Ghat • Toll & Nilgiris E-Pass approx. ₹350.',
    permitNoteTa: 'கோவை – மேட்டுப்பாளையம் – குன்னூர் மலைப்பாதை • சுங்கம் & நீலகிரி அனுமதி சுமார் ₹350.',
    routeHighwayEn: 'Oddanchatram – Coimbatore – Mettupalayam – Ooty',
    routeHighwayTa: 'ஒட்டன்சத்திரம் – கோவை – மேட்டுப்பாளையம் – ஊட்டி',
    keywords: ['ooty', 'udhagamandalam', 'ஊட்டி', 'உதகை']
  },
  {
    canonical: 'Coimbatore City / Airport',
    canonicalTa: 'கோயம்புத்தூர் நகரம் / விமான நிலையம்',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 156,
    durationMinutes: 200,
    tollPermitInr: 210,
    permitNoteEn: 'Via Oddanchatram – Dharapuram – Palladam • Approx. ₹210 highway toll.',
    permitNoteTa: 'ஒட்டன்சத்திரம் – தாராபுரம் – பல்லடம் வழி • சுமார் ₹210 சுங்கக் கட்டணம்.',
    routeHighwayEn: 'Oddanchatram – Dharapuram – Palladam',
    routeHighwayTa: 'ஒட்டன்சத்திரம் – தாராபுரம் – பல்லடம்',
    keywords: ['coimbatore', 'kovai', 'கோவை', 'கோயம்புத்தூர்']
  },
  {
    canonical: 'Rameshwaram Temple',
    canonicalTa: 'ராமேஸ்வரம் ராமநாதசுவாமி கோவில்',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 235,
    durationMinutes: 290,
    tollPermitInr: 320,
    permitNoteEn: 'Via Madurai – Ramanathapuram – Pamban Bridge • Approx. ₹320 highway tolls.',
    permitNoteTa: 'மதுரை – ராமநாதபுரம் – பாம்பன் பாலம் வழி • சுமார் ₹320 சுங்கக் கட்டணம்.',
    routeHighwayEn: 'Madurai – Ramanathapuram – Pamban Bridge',
    routeHighwayTa: 'மதுரை – ராமநாதபுரம் – பாம்பன் பாலம்',
    keywords: ['rameshwaram', 'ராமேஸ்வரம்']
  },
  {
    canonical: 'Velankanni Basilica',
    canonicalTa: 'வேளாங்கண்ணி பேராலயம்',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 240,
    durationMinutes: 300,
    tollPermitInr: 280,
    permitNoteEn: 'Via Trichy – Thanjavur – Nagapattinam • Approx. ₹280 highway tolls.',
    permitNoteTa: 'திருச்சி – தஞ்சாவூர் – நாகப்பட்டினம் வழி • சுமார் ₹280 சுங்கக் கட்டணம்.',
    routeHighwayEn: 'Trichy – Thanjavur – Velankanni',
    routeHighwayTa: 'திருச்சி – தஞ்சாவூர் – வேளாங்கண்ணி',
    keywords: ['velankanni', 'வேளாங்கண்ணி']
  },
  {
    canonical: 'Chennai',
    canonicalTa: 'சென்னை',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 430,
    durationMinutes: 460,
    tollPermitInr: 680,
    permitNoteEn: 'NH 38 / NH 45 Express via Trichy – Ulundurpet • Approx. ₹680 FASTag tolls.',
    permitNoteTa: 'NH 38 / NH 45 திருச்சி – உளுந்தூர்பேட்டை வழி • சுமார் ₹680 FASTag சுங்கம்.',
    routeHighwayEn: 'NH 38 / NH 45 via Trichy – Ulundurpet',
    routeHighwayTa: 'திருச்சி – உளுந்தூர்பேட்டை விரைவுச்சாலை',
    keywords: ['chennai', 'சென்னை']
  }
];

function findKnownPlacesInText(input: string): Array<{ place: KnownPlace; index: number }> {
  const lower = input.toLowerCase();
  const candidates: Array<{ place: KnownPlace; start: number; end: number }> = [];
  const seen = new Set<string>();

  for (const place of DINDIGUL_CORRIDOR_PLACES) {
    let bestStart = -1;
    let bestLen = 0;
    for (const kw of place.keywords) {
      const k = kw.toLowerCase();
      const idx = lower.indexOf(k);
      if (
        idx !== -1 &&
        (bestStart === -1 || k.length > bestLen || (k.length === bestLen && idx < bestStart))
      ) {
        bestStart = idx;
        bestLen = k.length;
      }
    }
    if (bestStart !== -1 && !seen.has(place.canonical)) {
      seen.add(place.canonical);
      candidates.push({ place, start: bestStart, end: bestStart + bestLen });
    }
  }

  candidates.sort((a, b) => b.end - b.start - (a.end - a.start) || a.start - b.start);
  const accepted: Array<{ place: KnownPlace; start: number; end: number }> = [];
  for (const cand of candidates) {
    const overlaps = accepted.some((acc) => cand.start < acc.end && cand.end > acc.start);
    if (!overlaps) {
      accepted.push(cand);
    }
  }

  return accepted
    .sort((a, b) => a.start - b.start)
    .map((m) => ({ place: m.place, index: m.start }));
}

function parseTimeFromPrompt(input: string): string {
  const lower = input.toLowerCase();
  const explicitMatch = lower.match(/(\d{1,2})(?::(\d{2}))?\s*(am|pm)/i);
  if (explicitMatch) {
    const hr = Math.max(1, Math.min(12, parseInt(explicitMatch[1], 10)));
    const min = explicitMatch[2] ? Math.min(59, parseInt(explicitMatch[2], 10)) : 0;
    const ampm = explicitMatch[3].toUpperCase();
    return `${String(hr).padStart(2, '0')}:${String(min).padStart(2, '0')} ${ampm}`;
  }

  const tamilNum = lower.match(/(\d{1,2})(?::(\d{2}))?\s*(மணி|மணிக்கு|mani|manikku|o'?clock)/i);
  if (tamilNum) {
    const rawHr = Math.max(1, Math.min(12, parseInt(tamilNum[1], 10)));
    const min = tamilNum[2] ? Math.min(59, parseInt(tamilNum[2], 10)) : 0;
    const isPm =
      lower.includes('சாயந்திரம்') ||
      lower.includes('சாயங்காலம்') ||
      lower.includes('மாலை') ||
      lower.includes('இரவு') ||
      lower.includes('மதியம்') ||
      lower.includes('saayangalam') ||
      lower.includes('sayangalam') ||
      lower.includes('evening') ||
      lower.includes('night') ||
      lower.includes('afternoon');
    const isAm =
      lower.includes('காலை') ||
      lower.includes('அதிகாலை') ||
      lower.includes('kaalai') ||
      lower.includes('kalai') ||
      lower.includes('morning') ||
      lower.includes('early');
    const ampm = isPm ? 'PM' : isAm ? 'AM' : rawHr >= 5 && rawHr <= 11 ? 'AM' : 'PM';
    return `${String(rawHr).padStart(2, '0')}:${String(min).padStart(2, '0')} ${ampm}`;
  }

  if (lower.includes('early morning') || lower.includes('அதிகாலை')) return '05:00 AM';
  if (lower.includes('morning') || lower.includes('காலை') || lower.includes('kaalai')) return '06:30 AM';
  if (lower.includes('afternoon') || lower.includes('மதியம்')) return '02:00 PM';
  if (lower.includes('evening') || lower.includes('மாலை') || lower.includes('சாயந்திரம்') || lower.includes('சாயங்காலம்')) return '05:00 PM';
  if (lower.includes('night') || lower.includes('இரவு')) return '09:00 PM';
  return '06:00 AM';
}

function parseTripDaysFromPrompt(lower: string): number {
  const numDay = lower.match(/(\d{1,2})\s*(days?|nights?|நாள்|நாட்கள்|நாள்கள்|naal|naatkal|d\s*\/)/i);
  if (numDay) {
    const val = parseInt(numDay[1], 10);
    if (Number.isFinite(val) && val >= 1 && val <= 15) return val;
  }
  if (/ரெண்டு\s*நாள்|இரண்டு\s*நாள்|two\s*days|overnight|1\s*night/i.test(lower)) return 2;
  if (/மூணு\s*நாள்|மூன்று\s*நாள்|three\s*days/i.test(lower)) return 3;
  if (/நாலு\s*நாள்|நான்கு\s*நாள்|four\s*days/i.test(lower)) return 4;
  if (/அஞ்சு\s*நாள்|ஐந்து\s*நாள்|five\s*days/i.test(lower)) return 5;
  return 1;
}

function parseAcVariantFromPrompt(lower: string): AcVariant {
  if (/non[\s-]?ac|without\s*ac|no\s*ac|ஏசி\s*இல்லாம|நான்[\s-]?ஏசி/i.test(lower)) {
    return 'NON_AC';
  }
  return 'AC';
}

function parsePassengersFromPrompt(lower: string): number {
  const numericMatch = lower.match(
    /(\d{1,2})\s*(pax|people|persons|members|passengers|family\s*members|பேர்|பேருக்கு|நபர்|நபர்கள்|per|peru|peruku|seats)/i
  );
  if (numericMatch) {
    return Math.max(1, Math.min(17, parseInt(numericMatch[1], 10)));
  }
  const wordNumbers: Array<[RegExp, number]> = [
    [/\b(twelve|12)\b|பன்னிரண்டு|பன்னெண்டு/i, 12],
    [/\b(ten|10)\b|பத்து/i, 10],
    [/\b(nine|9)\b|ஒன்பது/i, 9],
    [/\b(eight|8)\b|எட்டு/i, 8],
    [/\b(seven|7)\b|ஏழு/i, 7],
    [/\b(six|6)\b|ஆறு/i, 6],
    [/\b(five|5)\b|அஞ்சு|ஐந்து/i, 5],
    [/\b(four|4)\b|நாலு|நான்கு/i, 4],
    [/\b(three|3)\b|மூணு|மூன்று/i, 3],
    [/\b(two|2)\b|ரெண்டு|இரண்டு/i, 2],
    [/\b(one|1)\b|ஒண்ணு|ஒருவர்/i, 1]
  ];
  // Avoid matching day count ("2 days") as passenger count
  const cleanedForPax = lower.replace(/\d{1,2}\s*(days?|nights?|நாள்|நாட்கள்|naal|am|pm|மணி|மணிக்கு|mani)/gi, '');
  for (const [regex, count] of wordNumbers) {
    if (regex.test(cleanedForPax)) return count;
  }
  if (/family|குடும்ப/i.test(lower)) return 6;
  return 2;
}

function buildMatchingCarsSummaryText(
  params: {
    pickup: string;
    drop: string;
    tripType: TripType;
    routeMode: TripRouteMode;
    isoDate: string;
    time: string;
    passengers: number;
    hasSightseeingHalt: boolean;
  },
  fleetContext: FleetContextForAi | undefined,
  language: AppLanguage
): { summary: string; durationLabel: string; topOffer?: SlotVehicleOffer; availableCount: number } {
  const dur = estimateTripDuration({
    pickup: params.pickup,
    drop: params.drop,
    tripType: params.tripType,
    routeMode: params.routeMode,
    hasSightseeingHalt: params.hasSightseeingHalt
  });
  const durationLabel =
    dur.haltMinutes > 0
      ? language === 'ta'
        ? `${dur.formattedDuration} (${Math.round(dur.haltMinutes / 60)} மணி தரிசனம்/நிறுத்தம்)`
        : `${dur.formattedDuration} (incl. ${Math.round(dur.haltMinutes / 60)}h halt)`
      : dur.formattedDuration;

  if (!fleetContext || fleetContext.vehicles.length === 0) {
    return { summary: '', durationLabel, availableCount: 0 };
  }

  const slot = evaluateFleetSlotAvailability({
    vehicles: fleetContext.vehicles,
    existingBookings: fleetContext.existingBookings,
    tariffs: fleetContext.tariffs,
    pickup: params.pickup,
    drop: params.drop,
    tripType: params.tripType,
    routeMode: params.routeMode,
    journeyDateEpochDay: isoDateToEpochDay(params.isoDate),
    pickupTime12h: params.time,
    passengerCount: params.passengers,
    hasSightseeingHalt: params.hasSightseeingHalt
  });

  if (slot.activeOffers.length === 0) {
    return {
      durationLabel,
      availableCount: 0,
      summary:
        language === 'ta'
          ? `இந்த நேரத்திற்கு ${params.passengers} பேருக்கான கார்கள் பிஸியாக உள்ளன — நேரத்தை சிறிது மாற்றி பார்க்கவும்.`
          : `No active ${params.passengers}+ seater cabs free in this exact slot — try shifting pickup time.`
    };
  }

  const topModels = slot.activeOffers
    .slice(0, 3)
    .map((o) =>
      language === 'ta'
        ? `${o.vehicle.modelName} (ஏசி ${formatInr(o.acFareInr)} / நான்-ஏசி ${formatInr(o.nonAcFareInr)})`
        : `${o.vehicle.modelName} (${formatInr(o.acFareInr)} AC / ${formatInr(o.nonAcFareInr)} Non-AC)`
    )
    .join(' • ');

  const summary =
    language === 'ta'
      ? `${slot.activeOffers.length} கார்கள் தயாராக உள்ளன (${slot.window.startLabel}–${slot.window.endLabel}, சுமார் ${durationLabel}): ${topModels}`
      : `${slot.activeOffers.length} active cabs available (${slot.window.startLabel}–${slot.window.endLabel}, ~${durationLabel}): ${topModels}`;

  return {
    summary,
    durationLabel,
    topOffer: slot.activeOffers[0],
    availableCount: slot.activeOffers.length
  };
}

export function localRuleBasedQuickBook(
  prompt: string,
  uiLanguage: AppLanguage,
  fleetContext?: FleetContextForAi
): ParsedQuickBooking {
  const detectedLanguage = detectPromptLanguage(prompt, uiLanguage);
  const ttsLocale = getTtsLocaleForLanguage(detectedLanguage);
  const lower = prompt.toLowerCase();
  const matchedPlaces = findKnownPlacesInText(prompt);

  let pickup = 'Dindigul Bus Stand';
  let drop = '';

  if (matchedPlaces.length >= 2) {
    pickup = matchedPlaces[0].place.canonical;
    drop = matchedPlaces[1].place.canonical;
  } else if (matchedPlaces.length === 1) {
    const single = matchedPlaces[0].place;
    const isFromSingle =
      lower.includes('from ' + single.canonical.toLowerCase()) ||
      (lower.includes('இருந்து') && matchedPlaces[0].index < lower.indexOf('இருந்து'));
    if (isFromSingle) {
      pickup = single.canonical;
      drop = 'Dindigul Bus Stand';
    } else if (single.canonical === 'Dindigul Bus Stand') {
      pickup = 'Dindigul Bus Stand';
      drop = 'Dindigul Railway Junction';
    } else {
      pickup = 'Dindigul Bus Stand';
      drop = single.canonical;
    }
  } else {
    const fromTo = prompt.match(/from\s+([^,]+?)\s+to\s+([^,.]+)/i);
    if (fromTo) {
      pickup = fromTo[1].trim();
      drop = fromTo[2].trim();
    } else {
      drop = 'Palani Murugan Temple';
    }
  }

  let dateOffset = 0;
  if (lower.includes('day after') || lower.includes('நாளை மறுநாள்')) {
    dateOffset = 2;
  } else if (lower.includes('tomorrow') || lower.includes('நாளை') || lower.includes('naalai')) {
    dateOffset = 1;
  }
  const isoDate = addDaysIso(dateOffset);
  const time = parseTimeFromPrompt(prompt);
  const tripDays = parseTripDaysFromPrompt(lower);
  const acVariant = parseAcVariantFromPrompt(lower);

  let passengers = parsePassengersFromPrompt(lower);

  let vehicleCategory: VehicleSeatCategory = 'SEATER_4';
  if (
    lower.includes('tempo') ||
    lower.includes('12 seater') ||
    lower.includes('14 seater') ||
    lower.includes('டெம்போ') ||
    lower.includes('traveller') ||
    passengers > 7
  ) {
    vehicleCategory = 'SEATER_12_PLUS';
    if (passengers <= 7) passengers = 10;
  } else if (
    lower.includes('innova') ||
    lower.includes('suv') ||
    lower.includes('tavera') ||
    lower.includes('marazzo') ||
    lower.includes('7 seater') ||
    lower.includes('7-seater') ||
    lower.includes('7 சீட்டர்') ||
    lower.includes('இன்னோவா') ||
    lower.includes('ertiga') ||
    lower.includes('எர்டிகா') ||
    passengers > 4
  ) {
    vehicleCategory = 'SEATER_7';
    if (passengers <= 4) passengers = 5;
  }

  const isRoundTrip =
    tripDays >= 2 ||
    lower.includes('round') ||
    lower.includes('return') ||
    lower.includes('back to') ||
    lower.includes('family trip') ||
    lower.includes('tour') ||
    lower.includes('package') ||
    lower.includes('குடும்ப') ||
    lower.includes('சுற்றுலா') ||
    lower.includes('போய் வர') ||
    lower.includes('திரும்ப') ||
    lower.includes('விட்ரனும்') ||
    lower.includes('சுத்தி பார்த்துட்டு') ||
    lower.includes('poyitu') ||
    lower.includes('thirumba');

  const hasSightseeingHalt =
    tripDays >= 2 ||
    lower.includes('கோயிலை') ||
    lower.includes('கோவில்') ||
    lower.includes('சுத்தி') ||
    lower.includes('darshan') ||
    lower.includes('sightseeing') ||
    lower.includes('temple') ||
    lower.includes('sabarimala') ||
    lower.includes('சபரிமலை') ||
    lower.includes('viewpoint');

  const routeMode: TripRouteMode = isRoundTrip ? 'ROUND_TRIP' : 'ONE_WAY';

  let tripType: TripType = 'LOCAL';
  const dropKnown = matchedPlaces.find((m) => m.place.canonical === drop)?.place;
  if (
    lower.includes('airport') ||
    lower.includes('flight') ||
    lower.includes('விமான') ||
    lower.includes('ஏர்போர்ட்') ||
    dropKnown?.tripType === 'AIRPORT'
  ) {
    tripType = 'AIRPORT';
  } else if (
    lower.includes('outstation') ||
    isRoundTrip ||
    tripDays >= 2 ||
    lower.includes('வெளியூர்') ||
    dropKnown?.tripType === 'OUTSTATION'
  ) {
    tripType = 'OUTSTATION';
  }

  const notes =
    detectedLanguage === 'ta'
      ? `${tripDays > 1 ? `${tripDays} நாள் ` : ''}${isRoundTrip ? 'போய் வர சுற்றுலா' : 'ஒரு வழி பயணம்'} • ${acVariant === 'AC' ? 'ஏசி' : 'நான்-ஏசி'}`
      : `${tripDays > 1 ? `${tripDays}-Day ` : ''}${isRoundTrip ? 'Round-Trip' : 'One-Way'} • ${acVariant === 'AC' ? 'AC' : 'Non-AC'}${hasSightseeingHalt ? ' with temple/sightseeing halt' : ''}`;

  const { summary: matchingCarsSummary, durationLabel } = buildMatchingCarsSummaryText(
    { pickup, drop, tripType, routeMode, isoDate, time, passengers, hasSightseeingHalt },
    fleetContext,
    detectedLanguage
  );

  const summaryText =
    detectedLanguage === 'ta'
      ? `${pickup} → ${drop} • ${tripDays > 1 ? `${tripDays} நாள் ` : ''}${isRoundTrip ? 'போய் வர' : 'ஒரு வழி'} • ${time} • ${passengers} பேர்`
      : `${pickup} → ${drop} • ${tripDays > 1 ? `${tripDays} Days ` : ''}${isRoundTrip ? 'Round-Trip' : 'One-Way'} • ${time} • ${passengers} Pax`;

  return {
    pickup,
    drop,
    tripType,
    routeMode,
    hasSightseeingHalt,
    tripDays,
    acVariant,
    estimatedDurationLabel: durationLabel,
    isoDate,
    time,
    passengers,
    vehicleCategory,
    notes,
    matchingCarsSummary,
    detectedLanguage,
    ttsLocale,
    usedCloudAi: false,
    engineLabel:
      detectedLanguage === 'ta'
        ? 'MAX TRACK ஆஃப்லைன் தமிழ் ஆலோசகர்'
        : 'MAX TRACK Offline Travel Consultant',
    summaryText
  };
}

export async function parseQuickBookPrompt(
  prompt: string,
  uiLanguage: AppLanguage,
  fleetContext?: FleetContextForAi
): Promise<ParsedQuickBooking> {
  const trimmed = prompt.trim();
  const fallback = localRuleBasedQuickBook(trimmed, uiLanguage, fleetContext);
  if (!trimmed) return fallback;

  const detectedLanguage = fallback.detectedLanguage;
  const today = todayIsoDate();
  const userPrompt = `Today's date is ${today}.
Extract structured taxi booking details from this customer request:
"${trimmed}"

Return ONLY valid JSON with exact keys:
{
  "pickup": "string (default Dindigul Bus Stand if omitted)",
  "drop": "string",
  "tripType": "LOCAL" | "OUTSTATION" | "AIRPORT",
  "routeMode": "ONE_WAY" | "ROUND_TRIP",
  "hasSightseeingHalt": boolean,
  "tripDays": number (1-15),
  "acVariant": "AC" | "NON_AC",
  "isoDate": "YYYY-MM-DD (today or future)",
  "time": "hh:mm AM/PM",
  "passengers": number (1-17),
  "vehicleCategory": "SEATER_4" | "SEATER_7" | "SEATER_12_PLUS",
  "notes": "short note in the user's detected language"
}`;

  const rawJson = await callGeminiWithSdk({
    prompt: userPrompt,
    systemInstruction: buildLanguageMirrorInstruction(detectedLanguage),
    expectJson: true
  });
  if (!rawJson) return fallback;

  try {
    const clean = rawJson.replace(/^```json\s*/i, '').replace(/```$/i, '').trim();
    const parsed = JSON.parse(clean) as Partial<{
      pickup: string;
      drop: string;
      tripType: string;
      routeMode: string;
      hasSightseeingHalt: boolean;
      tripDays: number;
      acVariant: string;
      isoDate: string;
      time: string;
      passengers: number;
      vehicleCategory: string;
      notes: string;
    }>;

    const tripType: TripType =
      parsed.tripType === 'AIRPORT' || parsed.tripType === 'OUTSTATION' || parsed.tripType === 'LOCAL'
        ? parsed.tripType
        : fallback.tripType;

    const routeMode: TripRouteMode =
      parsed.routeMode === 'ROUND_TRIP' || parsed.routeMode === 'ONE_WAY'
        ? parsed.routeMode
        : fallback.routeMode;

    const hasSightseeingHalt =
      typeof parsed.hasSightseeingHalt === 'boolean'
        ? parsed.hasSightseeingHalt
        : fallback.hasSightseeingHalt;

    const tripDays =
      typeof parsed.tripDays === 'number' && parsed.tripDays >= 1 && parsed.tripDays <= 15
        ? Math.round(parsed.tripDays)
        : fallback.tripDays;

    const acVariant: AcVariant =
      parsed.acVariant === 'NON_AC' || parsed.acVariant === 'AC'
        ? parsed.acVariant
        : fallback.acVariant;

    const vehicleCategory: VehicleSeatCategory =
      parsed.vehicleCategory === 'SEATER_7' ||
      parsed.vehicleCategory === 'SEATER_12_PLUS' ||
      parsed.vehicleCategory === 'SEATER_4'
        ? parsed.vehicleCategory
        : fallback.vehicleCategory;

    const passengers =
      typeof parsed.passengers === 'number' && parsed.passengers >= 1 && parsed.passengers <= 17
        ? Math.round(parsed.passengers)
        : fallback.passengers;

    const isoDate =
      typeof parsed.isoDate === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(parsed.isoDate) && parsed.isoDate >= today
        ? parsed.isoDate
        : fallback.isoDate;

    const pickup = parsed.pickup?.trim() || fallback.pickup;
    const drop = parsed.drop?.trim() || fallback.drop;
    const time = parsed.time?.trim() || fallback.time;
    const notes = parsed.notes?.trim() || fallback.notes;

    const { summary: matchingCarsSummary, durationLabel } = buildMatchingCarsSummaryText(
      { pickup, drop, tripType, routeMode, isoDate, time, passengers, hasSightseeingHalt },
      fleetContext,
      detectedLanguage
    );

    return {
      pickup,
      drop,
      tripType,
      routeMode,
      hasSightseeingHalt,
      tripDays,
      acVariant,
      estimatedDurationLabel: durationLabel,
      isoDate,
      time,
      passengers,
      vehicleCategory,
      notes,
      matchingCarsSummary,
      detectedLanguage,
      ttsLocale: getTtsLocaleForLanguage(detectedLanguage),
      usedCloudAi: true,
      engineLabel:
        detectedLanguage === 'ta'
          ? 'Gemini நேரடி தமிழ் பயண ஆலோசகர்'
          : 'Gemini Live Travel Consultant',
      summaryText:
        detectedLanguage === 'ta'
          ? `✨ ${pickup} → ${drop} • ${tripDays > 1 ? `${tripDays} நாள் ` : ''}${routeMode === 'ROUND_TRIP' ? 'போய் வர' : 'ஒரு வழி'} • ${time}`
          : `✨ ${pickup} → ${drop} • ${tripDays > 1 ? `${tripDays} Days ` : ''}${routeMode === 'ROUND_TRIP' ? 'Round-Trip' : 'One-Way'} • ${time}`
    };
  } catch {
    return fallback;
  }
}

function computeConsultantBreakdown(
  parsed: ParsedQuickBooking,
  fleetContext: FleetContextForAi | undefined
): {
  breakdown: ConsultantFareBreakdown;
  dropKnown?: KnownPlace;
  recommendedVehicle?: FleetVehicle;
  availableCount: number;
} {
  const tariffs = fleetContext?.tariffs ?? [];
  const tariff = tariffs.find((t) => t.category === parsed.vehicleCategory);
  const lang = parsed.detectedLanguage;

  const matched = findKnownPlacesInText(`${parsed.pickup} ${parsed.drop}`);
  const dropKnown =
    matched.find(
      (m) =>
        parsed.drop.toLowerCase().includes(m.place.keywords[0]) ||
        m.place.canonical.toLowerCase() === parsed.drop.toLowerCase()
    )?.place ?? matched[matched.length - 1]?.place;

  const oneWayKm =
    dropKnown && dropKnown.canonical.toLowerCase() !== parsed.pickup.toLowerCase()
      ? dropKnown.oneWayKmFromDgl
      : Math.max(12, Math.round(estimateDistanceKm(parsed.pickup, parsed.drop, parsed.tripType)));

  const isRound = parsed.routeMode === 'ROUND_TRIP' || parsed.tripDays >= 2;
  const roundTripDistanceKm = isRound ? oneWayKm * 2 : oneWayKm;
  const minKmForDays = parsed.tripDays >= 2 ? parsed.tripDays * 250 : isRound ? 120 : 60;
  const billedKm =
    parsed.tripType === 'LOCAL'
      ? Math.max(tariff?.baseKmIncluded ?? 5, roundTripDistanceKm)
      : parsed.tripType === 'AIRPORT'
        ? oneWayKm
        : Math.max(minKmForDays, roundTripDistanceKm);

  const basePerKm =
    parsed.tripType === 'LOCAL'
      ? tariff?.perKmRateInr ?? (parsed.vehicleCategory === 'SEATER_12_PLUS' ? 28 : parsed.vehicleCategory === 'SEATER_7' ? 20 : 16)
      : tariff?.outstationPerKmInr ?? (parsed.vehicleCategory === 'SEATER_12_PLUS' ? 25 : parsed.vehicleCategory === 'SEATER_7' ? 19 : 14);

  const nonAcPerKmDelta = parsed.acVariant === 'NON_AC' ? 2 : 0;
  const appliedPerKmRateInr = Math.max(10, basePerKm - nonAcPerKmDelta);

  const rawDistanceFareAc =
    parsed.tripType === 'AIRPORT'
      ? calculateEstimatedFare('AIRPORT', billedKm, tariff)
      : parsed.tripType === 'LOCAL'
        ? calculateEstimatedFare('LOCAL', billedKm, tariff)
        : Math.round(billedKm * basePerKm);

  const nonAcDiscountInr =
    parsed.acVariant === 'NON_AC'
      ? Math.max(0, Math.round(billedKm * nonAcPerKmDelta))
      : 0;

  const distanceFareInr = Math.max(0, rawDistanceFareAc - nonAcDiscountInr);

  const driverBattaPerDayInr =
    parsed.tripType === 'OUTSTATION' || parsed.tripDays >= 2
      ? tariff?.driverBattaInr ?? (parsed.vehicleCategory === 'SEATER_12_PLUS' ? 700 : parsed.vehicleCategory === 'SEATER_7' ? 500 : 400)
      : 0;
  const driverBattaTotalInr = driverBattaPerDayInr * parsed.tripDays;

  const isHill = isHillDestination(`${parsed.pickup} ${parsed.drop}`);
  const ownerHillChargeInr = isHill ? extractHillChargeInr(tariff) : 0;

  const tollAnalysis = analyzeRouteTollgates({
    pickup: parsed.pickup,
    drop: parsed.drop,
    routeMode: parsed.tripType === 'LOCAL' ? 'LOCAL' : isRound ? 'ROUND_TRIP' : 'ONE_WAY',
    vehicleCategory: parsed.vehicleCategory,
    estimatedOneWayKm: oneWayKm,
    config: fleetContext?.tollgateConfig ?? getActiveTollgateConfig()
  });

  const basePermitToll = dropKnown?.tollPermitInr ?? (parsed.tripType === 'LOCAL' ? 0 : 140);
  const statePermitAddon =
    parsed.tripType === 'LOCAL'
      ? 0
      : /sabarimala|munnar|kerala|tirupati|bengaluru|mysuru|ooty/i.test(parsed.drop)
        ? Math.max(0, basePermitToll - tollAnalysis.baseTollInr)
        : 0;
  const permitAndTollEstimateInr =
    parsed.tripType === 'LOCAL'
      ? 0
      : tollAnalysis.totalTollWithBufferInr > 0
        ? tollAnalysis.totalTollWithBufferInr + statePermitAddon
        : tollAnalysis.autoIncluded
          ? isRound && basePermitToll <= 350
            ? Math.round(basePermitToll * 1.4)
            : basePermitToll
          : statePermitAddon;

  const totalEstimatedFareInr =
    Math.round(
      (distanceFareInr + driverBattaTotalInr + ownerHillChargeInr + permitAndTollEstimateInr) / 10
    ) * 10;

  const tariffRuleLabel =
    lang === 'ta'
      ? `${billedKm} கி.மீ × ₹${appliedPerKmRateInr}/கி.மீ${driverBattaTotalInr > 0 ? ` + ஓட்டுநர் பேட்டா ₹${driverBattaTotalInr}` : ''}${ownerHillChargeInr > 0 ? ` + மலைக் கட்டணம் ₹${ownerHillChargeInr}` : ''}${tollAnalysis.totalTollWithBufferInr > 0 ? ` + டோல்கேட் ₹${tollAnalysis.totalTollWithBufferInr}` : ''}`
      : `${billedKm} km × ₹${appliedPerKmRateInr}/km${driverBattaTotalInr > 0 ? ` + Driver Batta ₹${driverBattaTotalInr}` : ''}${ownerHillChargeInr > 0 ? ` + Hill ₹${ownerHillChargeInr}` : ''}${tollAnalysis.totalTollWithBufferInr > 0 ? ` + Toll ₹${tollAnalysis.totalTollWithBufferInr}` : ''}`;

  // Evaluate live matching fleet vehicles for this exact passenger count and slot
  let recommendedVehicle: FleetVehicle | undefined;
  let availableCount = 0;
  if (fleetContext && fleetContext.vehicles.length > 0) {
    const slot = evaluateFleetSlotAvailability({
      vehicles: fleetContext.vehicles,
      existingBookings: fleetContext.existingBookings,
      tariffs: fleetContext.tariffs,
      pickup: parsed.pickup,
      drop: parsed.drop,
      tripType: parsed.tripType,
      routeMode: parsed.routeMode,
      journeyDateEpochDay: isoDateToEpochDay(parsed.isoDate),
      pickupTime12h: parsed.time,
      passengerCount: parsed.passengers,
      hasSightseeingHalt: parsed.hasSightseeingHalt,
      tollgateConfig: fleetContext.tollgateConfig
    });
    availableCount = slot.activeOffers.length;
    recommendedVehicle = slot.activeOffers[0]?.vehicle;
  }

  return {
    breakdown: {
      roundTripDistanceKm,
      billedKm,
      appliedPerKmRateInr,
      distanceFareInr,
      tripDays: parsed.tripDays,
      driverBattaPerDayInr,
      driverBattaTotalInr,
      ownerHillChargeInr,
      permitAndTollEstimateInr,
      tollAnalysis,
      nonAcDiscountInr,
      totalEstimatedFareInr,
      acVariant: parsed.acVariant,
      tariffRuleLabel
    },
    dropKnown,
    recommendedVehicle,
    availableCount
  };
}

function buildLocalConsultantReply(
  query: string,
  parsed: ParsedQuickBooking,
  fleetContext?: FleetContextForAi
): TravelConsultantReply {
  const lang = parsed.detectedLanguage;
  const ttsLocale = getTtsLocaleForLanguage(lang);
  const { breakdown, dropKnown, recommendedVehicle, availableCount } = computeConsultantBreakdown(
    parsed,
    fleetContext
  );

  const acLabelTa = breakdown.acVariant === 'AC' ? 'ஏசி' : 'நான்-ஏசி';
  const acLabelEn = breakdown.acVariant === 'AC' ? 'AC' : 'Non-AC';

  const cabCategoryEn =
    parsed.vehicleCategory === 'SEATER_12_PLUS'
      ? `12–16 Seater ${acLabelEn} Tempo Traveller / Urbania`
      : parsed.vehicleCategory === 'SEATER_7'
        ? `7-Seater ${acLabelEn} Toyota Innova Crysta / Maruti Ertiga`
        : `4-Seater ${acLabelEn} Swift Dzire / Toyota Etios`;

  const cabCategoryTa =
    parsed.vehicleCategory === 'SEATER_12_PLUS'
      ? `12–16 இருக்கை ${acLabelTa} டெம்போ டிராவலர் / அர்பானியா`
      : parsed.vehicleCategory === 'SEATER_7'
        ? `7-இருக்கை ${acLabelTa} இன்னோவா கிரிஸ்டா / எர்டிகா`
        : `4-இருக்கை ${acLabelTa} ஸ்விஃப்ட் டிசையர் / எட்டியோஸ்`;

  const recommendedCabTitle = recommendedVehicle
    ? lang === 'ta'
      ? `${cabCategoryTa} (${recommendedVehicle.modelName} • ${recommendedVehicle.regNumber})`
      : `${cabCategoryEn} (${recommendedVehicle.modelName} • ${recommendedVehicle.regNumber})`
    : lang === 'ta'
      ? cabCategoryTa
      : cabCategoryEn;

  const oneWayMins = dropKnown?.durationMinutes ?? Math.max(45, Math.round((breakdown.roundTripDistanceKm / 2 / 46) * 60));
  const oneWayHrs = (oneWayMins / 60).toFixed(1).replace(/\.0$/, '');
  const dropNameTa = dropKnown?.canonicalTa ?? parsed.drop;
  const routeHwEn = dropKnown?.routeHighwayEn ?? 'Dindigul Express Corridor';
  const routeHwTa = dropKnown?.routeHighwayTa ?? 'திண்டுக்கல் நெடுஞ்சாலை வழி';

  const timePlanSummary =
    lang === 'ta'
      ? breakdown.tripDays >= 2
        ? `நாள் 1: திண்டுக்கல்லில் இருந்து ${parsed.time} மணிக்கு புறப்பட்டு ${routeHwTa} வழியாக ~${oneWayHrs} மணி நேரத்தில் ${dropNameTa} சென்றடைவீர்கள் (தரிசனம் / சுற்றிப் பார்த்தல் & ஓய்வு). நாள் ${breakdown.tripDays}: காலை தரிசனம் முடித்து பாதுகாப்பாக திண்டுக்கல் திரும்புதல் (மொத்தம் சுமார் ${breakdown.roundTripDistanceKm} கி.மீ).`
        : `திண்டுக்கல்லில் இருந்து ${parsed.time} மணிக்கு புறப்பட்டு ${routeHwTa} வழியாக ~${oneWayHrs} மணி நேரத்தில் ${dropNameTa} சென்றடைவீர்கள். ${parsed.routeMode === 'ROUND_TRIP' ? `தரிசனம் மற்றும் சுற்றிப் பார்த்தல் முடித்து அதே நாளில் பாதுகாப்பாக திண்டுக்கல் திரும்பலாம் (மொத்தம் சுமார் ${breakdown.roundTripDistanceKm} கி.மீ).` : `மொத்த தூரம் சுமார் ${breakdown.roundTripDistanceKm} கி.மீ.`}`
      : breakdown.tripDays >= 2
        ? `Day 1: Depart Dindigul at ${parsed.time} via ${routeHwEn} (~${oneWayHrs} hrs one-way) to reach ${parsed.drop} for darshan/sightseeing & overnight halt. Day ${breakdown.tripDays}: Morning visit and relaxed return to Dindigul (~${breakdown.roundTripDistanceKm} km total round-trip).`
        : `Depart Dindigul at ${parsed.time} via ${routeHwEn} (~${oneWayHrs} hrs one-way) to reach ${parsed.drop}. ${parsed.routeMode === 'ROUND_TRIP' ? `Includes comfortable waiting time for darshan/sightseeing and same-day return (~${breakdown.roundTripDistanceKm} km round-trip).` : `Estimated distance is ~${breakdown.roundTripDistanceKm} km.`}`;

  const conversationalGreeting =
    lang === 'ta'
      ? `வணக்கம்! உங்கள் ${parsed.passengers} பேர் ${dropNameTa} ${breakdown.tripDays > 1 ? `${breakdown.tripDays} நாள் ` : ''}பயணத்திற்கான முழு திட்டம் மற்றும் நேரடி கட்டண விவரம் இதோ:`
      : `Hello! Here is your complete MAX TRACK trip plan and live transparent fare breakdown for ${parsed.passengers} passengers to ${parsed.drop}${breakdown.tripDays > 1 ? ` (${breakdown.tripDays} days)` : ''}:`;

  const permitText = dropKnown
    ? lang === 'ta'
      ? dropKnown.permitNoteTa
      : dropKnown.permitNoteEn
    : lang === 'ta'
      ? 'நெடுஞ்சாலை சுங்கம் மற்றும் பார்க்கிங் உண்மையான ரசீதுப்படி.'
      : 'Highway FASTag tolls and parking are billed transparently at actuals.';

  const consultantAdvice =
    lang === 'ta'
      ? `${parsed.passengers} பேர் சௌகரியமாக பயணிக்க ${cabCategoryTa} மிகச் சிறந்த தேர்வாகும். உரிமையாளரின் தற்போதைய நேரடி கட்டண அட்டவணைப்படி ${breakdown.billedKm} கி.மீ (₹${breakdown.appliedPerKmRateInr}/கி.மீ) + ${breakdown.tripDays} நாள் ஓட்டுநர் பேட்டா (₹${breakdown.driverBattaTotalInr})${breakdown.ownerHillChargeInr > 0 ? ` + மலைப்பாதை கட்டணம் (₹${breakdown.ownerHillChargeInr})` : ''}${breakdown.permitAndTollEstimateInr > 0 ? ` + சுங்கம்/அனுமதி உத்தேசம் (₹${breakdown.permitAndTollEstimateInr})` : ''} சேர்த்து மொத்த உத்தேச கட்டணம் ₹${breakdown.totalEstimatedFareInr.toLocaleString('en-IN')}. ${permitText}`
      : `For ${parsed.passengers} passengers, a ${cabCategoryEn} offers ideal legroom and luggage space. Based on our Owner's live fleet tariff, ${breakdown.billedKm} billed km at ₹${breakdown.appliedPerKmRateInr}/km${breakdown.driverBattaTotalInr > 0 ? ` + ${breakdown.tripDays}-day Driver Batta (₹${breakdown.driverBattaTotalInr})` : ''}${breakdown.ownerHillChargeInr > 0 ? ` + Hill Charge (₹${breakdown.ownerHillChargeInr})` : ''}${breakdown.permitAndTollEstimateInr > 0 ? ` + Est. Permit/Tolls (₹${breakdown.permitAndTollEstimateInr})` : ''} totals ₹${breakdown.totalEstimatedFareInr.toLocaleString('en-IN')}. ${permitText}`;

  const spokenScript =
    lang === 'ta'
      ? `வணக்கம். ${dropNameTa} ${breakdown.tripDays > 1 ? `${breakdown.tripDays} நாள் ` : ''}பயணத்திற்கு ${parsed.passengers} பேருக்கு ${cabCategoryTa} பரிந்துரைக்கிறோம். மொத்த தூரம் சுமார் ${breakdown.roundTripDistanceKm} கிலோமீட்டர். நேரடி கட்டணப்படி மொத்த உத்தேச செலவு ${breakdown.totalEstimatedFareInr} ரூபாய். கீழே உள்ள உறுதி பொத்தானை அழுத்தி உடனே முன்பதிவு செய்யலாம்.`
      : `Hello from MAX TRACK Dindigul. For ${parsed.passengers} passengers traveling to ${parsed.drop}${breakdown.tripDays > 1 ? ` for ${breakdown.tripDays} days` : ''}, we recommend our ${cabCategoryEn}. Estimated distance is ${breakdown.roundTripDistanceKm} kilometers, and the transparent total estimate based on our live tariff is ${breakdown.totalEstimatedFareInr} rupees. Tap Confirm and Auto-Fill Booking to lock your cab right away.`;

  return {
    id: `cons_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
    userQuery: query,
    detectedLanguage: lang,
    ttsLocale,
    conversationalGreeting,
    recommendedCabTitle,
    recommendedVehicleId: recommendedVehicle?.id ?? '',
    recommendedVehicleReg: recommendedVehicle?.regNumber ?? 'TN 57 MAX TRACK',
    recommendedDriverName: recommendedVehicle?.driverName ?? 'Verified TN57 Driver',
    availableMatchingCount: availableCount,
    timePlanSummary,
    consultantAdvice,
    spokenScript,
    fareBreakdown: breakdown,
    extractedBooking: parsed,
    usedCloudAi: false,
    engineLabel:
      lang === 'ta'
        ? 'MAX TRACK ஆஃப்லைன் தமிழ் ஆலோசகர்'
        : 'MAX TRACK Live Tariff Consultant'
  };
}

/**
 * Live Conversational Travel & Fleet Business Consultant (Web @google/genai + Offline Bilingual Engine).
 * Strictly enforces Automatic Language Mirroring:
 *   - Tamil / Tanglish input -> 100% pure Tamil response + ta-IN TTS
 *   - English input          -> 100% pure English response + en-IN TTS
 */
export async function consultTravelAndFleet(
  query: string,
  uiLanguage: AppLanguage,
  fleetContext?: FleetContextForAi,
  history: ConsultantHistoryTurn[] = []
): Promise<TravelConsultantReply> {
  const trimmed = query.trim();
  const parsed = await parseQuickBookPrompt(trimmed, uiLanguage, fleetContext);
  const localReply = buildLocalConsultantReply(trimmed, parsed, fleetContext);
  if (!trimmed) return localReply;

  const lang = localReply.detectedLanguage;
  const bd = localReply.fareBreakdown;
  const recentTurns = history
    .slice(-4)
    .map((h) => `${h.role === 'user' ? 'Customer' : 'Consultant'}: ${h.text}`)
    .join('\n');

  const prompt = `${recentTurns ? `Recent conversation:\n${recentTurns}\n\n` : ''}Customer's latest message: "${trimmed}"

Verified MAX TRACK Live Fleet & Owner Tariff Facts (USE THESE EXACT NUMBERS — DO NOT INVENT DIFFERENT RATES):
- Route: ${parsed.pickup} -> ${parsed.drop} (${parsed.routeMode}, ${bd.tripDays} day(s), ${parsed.passengers} passengers, ${bd.acVariant})
- Recommended Cab: ${localReply.recommendedCabTitle} (${localReply.availableMatchingCount} matching cabs currently live)
- Estimated Distance: ${bd.roundTripDistanceKm} km (Billed ${bd.billedKm} km)
- Distance Fare: ₹${bd.distanceFareInr} (${bd.billedKm} km × ₹${bd.appliedPerKmRateInr}/km)
- Driver Batta: ₹${bd.driverBattaTotalInr} (${bd.tripDays} day × ₹${bd.driverBattaPerDayInr}/day)
- Owner Hill Charge: ₹${bd.ownerHillChargeInr}
- Est. State Permit / Tolls / Parking: ₹${bd.permitAndTollEstimateInr}
- Transparent Total Estimate: ₹${bd.totalEstimatedFareInr}

Respond as a warm, live MAX TRACK Dindigul Travel Manager in STRICT JSON with these exact keys (all text strictly in ${lang === 'ta' ? 'pure natural Tamil script (தமிழ்) ONLY' : 'pure natural English ONLY'}):
{
  "conversationalGreeting": "1 warm sentence greeting confirming their trip request",
  "timePlanSummary": "2 concise sentences with practical departure time, highway/ghat route, and day-wise or halt time plan",
  "consultantAdvice": "2-3 concise conversational sentences explaining why the recommended cab fits, mentioning the transparent live tariff total ₹${bd.totalEstimatedFareInr}, permit/hill tip, and inviting them to confirm",
  "spokenScript": "2-3 short natural voice-readout sentences suitable for ${localReply.ttsLocale} Text-to-Speech without symbols or markdown"
}`;

  const schema = {
    type: Type.OBJECT,
    properties: {
      conversationalGreeting: { type: Type.STRING },
      timePlanSummary: { type: Type.STRING },
      consultantAdvice: { type: Type.STRING },
      spokenScript: { type: Type.STRING }
    },
    required: ['conversationalGreeting', 'timePlanSummary', 'consultantAdvice', 'spokenScript']
  };

  const rawJson = await callGeminiWithSdk({
    prompt,
    systemInstruction: buildLanguageMirrorInstruction(lang),
    expectJson: true,
    responseSchema: schema,
    maxOutputTokens: 1200
  });

  if (!rawJson) return localReply;

  try {
    const clean = rawJson.replace(/^```json\s*/i, '').replace(/```$/i, '').trim();
    const obj = JSON.parse(clean) as Partial<{
      conversationalGreeting: string;
      timePlanSummary: string;
      consultantAdvice: string;
      spokenScript: string;
    }>;

    return {
      ...localReply,
      conversationalGreeting: obj.conversationalGreeting?.trim() || localReply.conversationalGreeting,
      timePlanSummary: obj.timePlanSummary?.trim() || localReply.timePlanSummary,
      consultantAdvice: obj.consultantAdvice?.trim() || localReply.consultantAdvice,
      spokenScript: obj.spokenScript?.trim() || localReply.spokenScript,
      usedCloudAi: true,
      engineLabel:
        lang === 'ta'
          ? 'Gemini நேரடி பயண & பிசினஸ் ஆலோசகர்'
          : 'Gemini Live Travel & Fleet Consultant'
    };
  } catch {
    return localReply;
  }
}

export async function explainAvailableCars(params: {
  offers: SlotVehicleOffer[];
  pickup: string;
  drop: string;
  routeMode: TripRouteMode;
  passengers: number;
  durationLabel: string;
  language: AppLanguage;
}): Promise<{ title: string; advice: string; usedCloudAi: boolean }> {
  const { offers, pickup, drop, routeMode, passengers, durationLabel, language } = params;
  if (offers.length === 0) {
    return {
      title: language === 'ta' ? 'AI கார் ஆலோசகர்' : 'AI Car Concierge',
      advice:
        language === 'ta'
          ? 'இந்த நேரத்தில் கிடைக்கும் கார்கள் இல்லை. நேரத்தை 30–60 நிமிடம் மாற்றி முயற்சிக்கவும் அல்லது 0451-2 888 777 அழைக்கவும்.'
          : 'All matching vehicles have overlapping appointments in this window. Adjust pickup time by 30–60 mins or call 0451-2 888 777.',
      usedCloudAi: false
    };
  }

  const top = offers.slice(0, 4);
  const best = top[0];
  const premium = top.find((o) => /crysta|hycross|urbania/i.test(o.vehicle.modelName)) ?? top[top.length - 1];
  const localAdvice =
    language === 'ta'
      ? `${pickup} → ${drop} (${routeMode === 'ROUND_TRIP' ? 'போய் வர' : 'ஒரு வழி'}, ${passengers} பேர், சுமார் ${durationLabel}) பயணத்திற்கு ${offers.length} கார்கள் தயார்: (1) சிக்கன தேர்வு: ${best.vehicle.modelName} (${best.vehicle.seatCapacity} இருக்கை) — ஏசி ${formatInr(best.acFareInr)} (₹${best.perKmAcInr}/கி.மீ) / நான்-ஏசி ${formatInr(best.nonAcFareInr)} (₹${best.perKmNonAcInr}/கி.மீ). (2) சொகுசு தேர்வு: ${premium.vehicle.modelName} — ஏசி ${formatInr(premium.acFareInr)}.`
      : `For ${pickup} → ${drop} (${routeMode === 'ROUND_TRIP' ? 'Round-Trip' : 'One-Way'}, ${passengers} Pax, ~${durationLabel}), ${offers.length} active cabs match your slot: Best Value is ${best.vehicle.modelName} (${best.vehicle.seatCapacity} seats, ${best.luggageBags} bags) at ${formatInr(best.acFareInr)} AC (₹${best.perKmAcInr}/km) or ${formatInr(best.nonAcFareInr)} Non-AC (save ${formatInr(best.acFareInr - best.nonAcFareInr)}). For maximum comfort, choose ${premium.vehicle.modelName} (${premium.comfortNote}) at ${formatInr(premium.acFareInr)} AC.`;

  const prompt = `Trip: ${pickup} to ${drop}, ${routeMode}, ${passengers} passengers, est. duration ${durationLabel}.
Active available cars for this slot:
${top.map((o) => `- ${o.vehicle.modelName} (${o.vehicle.regNumber}, ${o.vehicle.seatCapacity} seats, ${o.luggageBags} bags): AC ₹${o.acFareInr} (₹${o.perKmAcInr}/km), Non-AC ₹${o.nonAcFareInr} (₹${o.perKmNonAcInr}/km) — ${o.comfortNote}`).join('\n')}

Write a crisp, helpful 3-sentence comparison covering comfort, AC vs Non-AC rate savings, and best pick for ${passengers} passengers. Plain text only.`;

  const aiText = await callGeminiWithSdk({
    prompt,
    systemInstruction: buildLanguageMirrorInstruction(language),
    expectJson: false
  });
  return {
    title: aiText
      ? language === 'ta'
        ? 'Gemini AI கார் ஆலோசகர்'
        : 'Gemini AI Car Advisor'
      : language === 'ta'
        ? 'MAX TRACK AI கார் ஆலோசகர்'
        : 'MAX TRACK AI Car Advisor',
    advice: aiText ? aiText.replace(/\*\*/g, '').trim() : localAdvice,
    usedCloudAi: Boolean(aiText)
  };
}

function formatDuration(totalMinutes: number, language: AppLanguage): string {
  const hrs = Math.floor(totalMinutes / 60);
  const mins = totalMinutes % 60;
  if (hrs === 0) return language === 'ta' ? `${mins} நிமிடம்` : `${mins} mins`;
  if (mins === 0) return language === 'ta' ? `${hrs} மணி நேரம்` : `${hrs} hr`;
  return language === 'ta' ? `${hrs} மணி ${mins} நிமிடம்` : `${hrs} hr ${mins} min`;
}

export function computeLocalFareAdvisor(
  req: FareAdvisorRequest,
  tariffs: TariffPlan[],
  language: AppLanguage
): FareAdvisorResult {
  const pickup = req.pickup.trim() || 'Dindigul Bus Stand';
  const drop = req.drop.trim() || 'Palani Murugan Temple';
  const tariff = tariffs.find((t) => t.category === req.vehicleCategory);

  const baseFare = tariff?.baseFareInr ?? 250;
  const baseKm = tariff?.baseKmIncluded ?? 5;
  const localPerKm = tariff?.perKmRateInr ?? 16;
  const outstationPerKm = tariff?.outstationPerKmInr ?? 14;
  const driverBatta = tariff?.driverBattaInr ?? 400;
  const airportFlat = tariff?.airportFlatFareInr ?? 1650;

  const matched = findKnownPlacesInText(`${pickup} ${drop}`);
  const dropKnown =
    matched.find((m) => drop.toLowerCase().includes(m.place.keywords[0]) || m.place.canonical.toLowerCase() === drop.toLowerCase())?.place ??
    matched[matched.length - 1]?.place;

  const baseTripType: TripType =
    req.tripMode === 'AIRPORT'
      ? 'AIRPORT'
      : req.tripMode === 'LOCAL_PACKAGE'
        ? 'LOCAL'
        : 'OUTSTATION';

  const presetDistance = estimateDistanceKm(pickup, drop, baseTripType);
  const oneWayKm =
    dropKnown && dropKnown.canonical !== pickup
      ? Math.max(dropKnown.oneWayKmFromDgl, req.tripMode === 'LOCAL_PACKAGE' ? 12 : dropKnown.oneWayKmFromDgl)
      : presetDistance;

  let distanceKm = Math.round(oneWayKm);
  let billedKm = distanceKm;
  let baseOrDistanceFareInr = 0;
  let appliedBatta = 0;
  let tariffRuleApplied = '';

  if (req.tripMode === 'AIRPORT') {
    distanceKm = drop.toLowerCase().includes('trichy') ? 104 : 76;
    billedKm = distanceKm;
    baseOrDistanceFareInr = calculateEstimatedFare('AIRPORT', distanceKm, tariff);
    appliedBatta = 0;
    tariffRuleApplied = `Airport Package Flat ${formatInr(airportFlat)} (76 km IXM) + ₹${outstationPerKm}/km extra`;
  } else if (req.tripMode === 'LOCAL_PACKAGE') {
    distanceKm = Math.max(8, Math.min(40, Math.round(oneWayKm)));
    billedKm = Math.max(baseKm, distanceKm);
    baseOrDistanceFareInr = calculateEstimatedFare('LOCAL', billedKm, tariff);
    appliedBatta = 0;
    tariffRuleApplied = `Local Base ${formatInr(baseFare)} (${baseKm} km) + ₹${localPerKm}/km extra`;
  } else if (req.tripMode === 'ROUND_TRIP') {
    distanceKm = Math.round(oneWayKm * 2);
    billedKm = Math.max(120, distanceKm);
    baseOrDistanceFareInr = Math.round(billedKm * outstationPerKm);
    appliedBatta = driverBatta;
    tariffRuleApplied = `Round Trip ${billedKm} km × ₹${outstationPerKm}/km + Driver Batta ${formatInr(driverBatta)}`;
  } else {
    distanceKm = Math.round(oneWayKm);
    billedKm = Math.max(60, distanceKm);
    baseOrDistanceFareInr = Math.round(billedKm * outstationPerKm);
    appliedBatta = driverBatta;
    tariffRuleApplied = `Outstation Min ${billedKm} km × ₹${outstationPerKm}/km + Driver Batta ${formatInr(driverBatta)}`;
  }

  const isHill = isHillDestination(`${pickup} ${drop}`);
  const ownerHillCharge = isHill ? extractHillChargeInr(tariff) : 0;
  const singleToll = dropKnown?.tollPermitInr ?? (req.tripMode === 'LOCAL_PACKAGE' ? 0 : 90);
  const estimatedTollPermitInr =
    (req.tripMode === 'ROUND_TRIP' ? Math.round(singleToll * 1.6) : singleToll) + ownerHillCharge;

  const oneWayMins = dropKnown?.durationMinutes ?? Math.max(20, Math.round((oneWayKm / 48) * 60));
  const totalMins = req.tripMode === 'ROUND_TRIP' ? oneWayMins * 2 : oneWayMins;

  const tollPermitNotes: string[] = [];
  if (ownerHillCharge > 0) {
    tollPermitNotes.push(
      language === 'ta'
        ? `உரிமையாளர் மலைப்பாதை கட்டணம்: ₹${ownerHillCharge} சேர்க்கப்பட்டுள்ளது.`
        : `Owner live Hill Station Charge applied: ₹${ownerHillCharge}.`
    );
  }
  if (dropKnown) {
    tollPermitNotes.push(language === 'ta' ? dropKnown.permitNoteTa : dropKnown.permitNoteEn);
  } else if (estimatedTollPermitInr > 0) {
    tollPermitNotes.push(
      language === 'ta'
        ? `நெடுஞ்சாலை சுங்கம் & பார்க்கிங் உத்தேசமாக ₹${estimatedTollPermitInr} (உண்மையான ரசீதுப்படி).`
        : `Highway FASTag tolls & parking estimated around ₹${estimatedTollPermitInr} (billed at actuals).`
    );
  } else {
    tollPermitNotes.push(
      language === 'ta'
        ? 'திண்டுக்கல் உள்ளூர் வழித்தடம் — சுங்கக் கட்டணம் இல்லை.'
        : 'Dindigul local zone — no highway toll charges.'
    );
  }

  const routeHighlights =
    language === 'ta'
      ? [
          `வழித்தடம்: ${pickup} → ${drop} (${distanceKm} கி.மீ)`,
          `பயண நேரம்: ${formatDuration(totalMins, 'ta')} • TN57 ஏசி வாகனம்`,
          `காத்திருப்பு கட்டணம்: ₹${tariff?.waitingChargePerHourInr ?? 120}/மணி (முதல் 15 நிமிடம் இலவசம்)`
        ]
      : [
          `Route: ${pickup} → ${drop} (${distanceKm} km)`,
          `Travel Time: ${formatDuration(totalMins, 'en')} • Verified TN57 AC Cab`,
          `Waiting Charge: ₹${tariff?.waitingChargePerHourInr ?? 120}/hr (15 mins complimentary)`
        ];

  const totalEstimatedFareInr = baseOrDistanceFareInr + appliedBatta + estimatedTollPermitInr;

  const aiAdvice =
    language === 'ta'
      ? `திண்டுக்கல்லில் இருந்து ${drop} செல்ல காலை நேரத்தில் புறப்பட்டால் போக்குவரத்து நெரிசல் இன்றி விரைவாக செல்லலாம். MAX TRACK நேரடி கட்டண அட்டவணைப்படி மொத்த உத்தேச செலவு ${formatInr(totalEstimatedFareInr)}.`
      : `Departing early from Dindigul toward ${drop} avoids peak highway traffic. Total estimate including live MAX TRACK tariff + approx. tolls/permits is ${formatInr(totalEstimatedFareInr)}.`;

  return {
    pickup,
    drop,
    tripMode: req.tripMode,
    vehicleCategory: req.vehicleCategory,
    distanceKm,
    billedKm,
    estimatedDuration: formatDuration(totalMins, language),
    baseOrDistanceFareInr,
    driverBattaInr: appliedBatta,
    estimatedTollPermitInr,
    totalEstimatedFareInr,
    tollPermitNotes,
    routeHighlights,
    tariffRuleApplied,
    aiAdvice,
    usedCloudAi: false,
    engineLabel: language === 'ta' ? 'MAX TRACK உள்ளூர் கட்டண கணிப்பான்' : 'MAX TRACK Live Tariff Engine'
  };
}

export async function adviseTripFare(
  req: FareAdvisorRequest,
  tariffs: TariffPlan[],
  language: AppLanguage
): Promise<FareAdvisorResult> {
  const effectiveLang = detectPromptLanguage(`${req.pickup} ${req.drop}`, language);
  const local = computeLocalFareAdvisor(req, tariffs, effectiveLang);

  const prompt = `Route: ${local.pickup} to ${local.drop} (${req.tripMode}), Vehicle: ${req.vehicleCategory}.
Exact MAX TRACK Tariff Breakdown (DO NOT alter these numbers):
- Distance: ${local.distanceKm} km (Billed ${local.billedKm} km)
- Base/Distance Fare: ₹${local.baseOrDistanceFareInr}
- Driver Batta: ₹${local.driverBattaInr}
- Approx Toll/Permit: ₹${local.estimatedTollPermitInr}
- Total Estimate: ₹${local.totalEstimatedFareInr}

Write a concise 2-sentence practical travel & route tip (highway/ghat road advice, best time to leave, toll/permit tip). Plain text only, no markdown.`;

  const aiText = await callGeminiWithSdk({
    prompt,
    systemInstruction: buildLanguageMirrorInstruction(effectiveLang),
    expectJson: false
  });
  if (!aiText) return local;

  return {
    ...local,
    aiAdvice: aiText.replace(/\*\*/g, '').trim(),
    usedCloudAi: true,
    engineLabel:
      effectiveLang === 'ta'
        ? 'Gemini நேரடி பயண கட்டண ஆலோசகர்'
        : 'Gemini AI + Live Tariff'
  };
}

export function computeLocalFleetInsights(
  vehicles: FleetVehicle[],
  bookings: Booking[],
  language: AppLanguage
): FleetAiInsights {
  const topEarners = [...vehicles]
    .sort((a, b) => b.totalRevenueInr - a.totalRevenueInr)
    .slice(0, 4)
    .map((v) => ({
      regNumber: v.regNumber,
      driverName: v.driverName,
      revenueInr: v.totalRevenueInr,
      trips: v.totalTripsCount
    }));

  const routeMap = new Map<string, number>();
  bookings.forEach((b) => {
    const key = `${b.pickupLocation} → ${b.dropLocation}`;
    routeMap.set(key, (routeMap.get(key) ?? 0) + 1);
  });
  const topRoutes = Array.from(routeMap.entries())
    .map(([route, count]) => ({ route, count }))
    .sort((a, b) => b.count - a.count)
    .slice(0, 4);

  const serviceDueAlerts = vehicles
    .filter((v) => v.serviceAlert || v.availabilityStatus === 'MAINTENANCE')
    .map((v) => ({
      regNumber: v.regNumber,
      modelName: v.modelName,
      reason:
        v.availabilityStatus === 'MAINTENANCE'
          ? `In Maintenance Bay • Service Due: ${v.nextServiceDue}`
          : `Service Alert Flagged • Next Service: ${v.nextServiceDue} | FC: ${v.fitnessExpiry}`
    }));

  const idlePriorityCabs = vehicles
    .filter((v) => v.onDuty && v.availabilityStatus === 'AVAILABLE')
    .sort((a, b) => a.totalTripsCount - b.totalTripsCount || a.totalRevenueInr - b.totalRevenueInr)
    .slice(0, 4)
    .map((v) => ({
      regNumber: v.regNumber,
      driverName: v.driverName,
      location: v.currentLocationName,
      trips: v.totalTripsCount
    }));

  const pendingCount = bookings.filter((b) => b.status === 'PENDING').length;
  const totalRevenue = vehicles.reduce((sum, v) => sum + v.totalRevenueInr, 0);
  const topEarnerText = topEarners[0]
    ? `${topEarners[0].regNumber} (${formatInr(topEarners[0].revenueInr)})`
    : 'N/A';

  const executiveSummary =
    language === 'ta'
      ? `மொத்தம் ${vehicles.length} TN57 வாகனங்கள் மற்றும் ${bookings.length} முன்பதிவுகள் ஆய்வு செய்யப்பட்டன. அதிக வருவாய்: ${topEarnerText}. ${idlePriorityCabs.length} தயார் வண்டிகளுக்கு முன்னுரிமை ஒதுக்கீடு செய்யலாம்; ${serviceDueAlerts.length} வாகனங்களுக்கு பராமரிப்பு கவனம் தேவை.`
      : `Analyzed ${vehicles.length} TN57 fleet cabs and ${bookings.length} live bookings (Fleet YTD ${formatInr(totalRevenue)}). Top earner is ${topEarnerText}, with ${idlePriorityCabs.length} idle on-duty cabs ready for priority dispatch and ${serviceDueAlerts.length} service alerts.`;

  const actionRecommendations =
    language === 'ta'
      ? [
          pendingCount > 0 && idlePriorityCabs[0]
            ? `நிலுவையில் உள்ள ${pendingCount} முன்பதிவுகளுக்கு ${idlePriorityCabs[0].regNumber} (${idlePriorityCabs[0].driverName}) வண்டியை முதலில் ஒதுக்கவும்.`
            : 'அனைத்து தற்போதைய முன்பதிவுகளும் ஒதுக்கப்பட்டுள்ளன — பழனி மற்றும் மதுரை விமான நிலைய வழித்தடங்களில் தயார் வண்டிகளை நிலைநிறுத்தவும்.',
          serviceDueAlerts.length > 0
            ? `${serviceDueAlerts.map((s) => s.regNumber).join(', ')} வாகனங்களின் பராமரிப்பு & ஆவணங்களை உடனே சரிபார்க்கவும்.`
            : 'அனைத்து TN57 வாகனங்களின் ஆவணங்களும் பராமரிப்பும் சரியாக உள்ளன.',
          topRoutes[0]
            ? `அதிகம் பதிவாகும் வழித்தடம்: ${topRoutes[0].route} (${topRoutes[0].count} பயணங்கள்) — இதற்காக கூடுதல் 7-சீட்டர் வண்டிகளை தயார் வைக்கவும்.`
            : 'பழனி, கொடைக்கானல் & மதுரை ஏர்போர்ட் தொகுப்புகளுக்கு வாட்ஸ்அப் விளம்பரம் அனுப்பவும்.'
        ]
      : [
          pendingCount > 0 && idlePriorityCabs[0]
            ? `Prioritize idle cab ${idlePriorityCabs[0].regNumber} (${idlePriorityCabs[0].driverName}) for the ${pendingCount} pending dispatch booking(s).`
            : `Dispatch queue is healthy — stage idle cabs (${idlePriorityCabs.slice(0, 2).map((c) => c.regNumber).join(', ') || 'TN57'}) near Bus Stand & NH 44.`,
          serviceDueAlerts.length > 0
            ? `Schedule immediate service & compliance review for ${serviceDueAlerts.map((s) => s.regNumber).join(', ')} to prevent peak-day downtime.`
            : 'All fleet vehicles are compliant with zero pending service alerts.',
          topRoutes[0]
            ? `Highest demand corridor is ${topRoutes[0].route} (${topRoutes[0].count} trips) — keep 7-Seater Innovas ready for repeat bookings.`
            : 'Promote Kodaikanal & Madurai Airport flat-rate packages via WhatsApp cards.'
        ];

  return {
    generatedAt: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
    usedCloudAi: false,
    engineLabel: language === 'ta' ? 'நேரடி தரவு பகுப்பாய்வு (ஆஃப்லைன்)' : 'Live Firestore Analytics Engine',
    executiveSummary,
    topEarners,
    topRoutes,
    serviceDueAlerts,
    idlePriorityCabs,
    actionRecommendations
  };
}

export async function generateFleetInsights(
  vehicles: FleetVehicle[],
  bookings: Booking[],
  language: AppLanguage
): Promise<FleetAiInsights> {
  const local = computeLocalFleetInsights(vehicles, bookings, language);

  const prompt = `Live Firestore Fleet Snapshot:
- Total Fleet: ${vehicles.length} TN57 vehicles, Total Bookings: ${bookings.length}
- Top Earners: ${local.topEarners.map((e) => `${e.regNumber} (${e.driverName}: ₹${e.revenueInr}, ${e.trips} trips)`).join('; ')}
- Top Routes: ${local.topRoutes.map((r) => `${r.route} (${r.count})`).join('; ') || 'Dindigul Local & Outstation'}
- Service Alerts: ${local.serviceDueAlerts.map((s) => `${s.regNumber} (${s.reason})`).join('; ') || 'None'}
- Idle On-Duty Priority Cabs: ${local.idlePriorityCabs.map((c) => `${c.regNumber} at ${c.location} (${c.trips} trips)`).join('; ') || 'None'}

Write a crisp 2-3 sentence executive owner briefing highlighting top earners, dispatch priority for idle cabs, and maintenance focus. Plain text only, no markdown bullets.`;

  const aiSummary = await callGeminiWithSdk({
    prompt,
    systemInstruction: buildLanguageMirrorInstruction(language),
    expectJson: false
  });
  if (!aiSummary) return local;

  return {
    ...local,
    executiveSummary: aiSummary.replace(/\*\*/g, '').trim(),
    usedCloudAi: true,
    engineLabel:
      language === 'ta'
        ? 'Gemini நேரடி பிசினஸ் ஆலோசகர்'
        : 'Gemini AI + Live Fleet Data'
  };
}

export function getDindigulPresetNames(): string[] {
  return DINDIGUL_PRESETS.map((p) => p.name);
}
