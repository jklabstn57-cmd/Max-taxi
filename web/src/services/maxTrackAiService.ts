import { AppLanguage } from '../i18n/strings';
import {
  Booking,
  calculateEstimatedFare,
  DINDIGUL_PRESETS,
  estimateDistanceKm,
  FleetVehicle,
  formatInr,
  TariffPlan,
  todayIsoDate,
  TripType,
  VehicleSeatCategory
} from '../types/maxtrack';

export interface ParsedQuickBooking {
  pickup: string;
  drop: string;
  tripType: TripType;
  isoDate: string;
  time: string;
  passengers: number;
  vehicleCategory: VehicleSeatCategory;
  notes: string;
  usedCloudAi: boolean;
  engineLabel: string;
  summaryText: string;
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

async function callGeminiFlashRest(
  prompt: string,
  expectJson: boolean
): Promise<string | null> {
  const apiKey = getWebGeminiApiKey();
  if (!apiKey) return null;

  const controller = new AbortController();
  const timeout = window.setTimeout(() => controller.abort(), 14000);
  try {
    const response = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${encodeURIComponent(apiKey)}`,
      {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        signal: controller.signal,
        body: JSON.stringify({
          contents: [{ role: 'user', parts: [{ text: prompt }] }],
          generationConfig: {
            temperature: 0.25,
            maxOutputTokens: 1024,
            ...(expectJson ? { responseMimeType: 'application/json' } : {})
          }
        })
      }
    );
    if (!response.ok) return null;
    const data = (await response.json()) as {
      candidates?: Array<{ content?: { parts?: Array<{ text?: string }> } }>;
    };
    const text = data.candidates?.[0]?.content?.parts?.[0]?.text?.trim();
    return text && text.length > 0 ? text : null;
  } catch {
    return null;
  } finally {
    window.clearTimeout(timeout);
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
  tripType: TripType;
  oneWayKmFromDgl: number;
  durationMinutes: number;
  tollPermitInr: number;
  permitNoteEn: string;
  permitNoteTa: string;
  keywords: string[];
}

const DINDIGUL_CORRIDOR_PLACES: KnownPlace[] = [
  {
    canonical: 'Dindigul Bus Stand',
    tripType: 'LOCAL',
    oneWayKmFromDgl: 2,
    durationMinutes: 10,
    tollPermitInr: 0,
    permitNoteEn: 'No highway toll within Dindigul town limits.',
    permitNoteTa: 'திண்டுக்கல் நகர எல்லைக்குள் சுங்கக் கட்டணம் இல்லை.',
    keywords: ['bus stand', 'பஸ் ஸ்டாண்ட்', 'பேருந்து நிலையம்', 'dindigul bus', 'town']
  },
  {
    canonical: 'Dindigul Railway Junction',
    tripType: 'LOCAL',
    oneWayKmFromDgl: 3,
    durationMinutes: 12,
    tollPermitInr: 0,
    permitNoteEn: 'Station drop-off lane entry included (parking >10 min at actuals).',
    permitNoteTa: 'ரயில் நிலையம் இறக்கும் இடம் சேர்க்கப்பட்டுள்ளது (10 நிமிடத்திற்கு மேல் பார்க்கிங் கட்டணம்).',
    keywords: ['railway', 'junction', 'station', 'ரயில்', 'ஜங்ஷன்', 'ரயில்வே']
  },
  {
    canonical: 'Dindigul Rockfort',
    tripType: 'LOCAL',
    oneWayKmFromDgl: 3,
    durationMinutes: 12,
    tollPermitInr: 0,
    permitNoteEn: 'Local Dindigul town route — zero toll.',
    permitNoteTa: 'உள்ளூர் மலைக்கோட்டை வழி — சுங்கக் கட்டணம் இல்லை.',
    keywords: ['rockfort', 'malaikottai', 'மலைக்கோட்டை', 'fort']
  },
  {
    canonical: 'Gandhigram University',
    tripType: 'LOCAL',
    oneWayKmFromDgl: 12,
    durationMinutes: 22,
    tollPermitInr: 0,
    permitNoteEn: 'Via NH 44 South (no toll gate before Gandhigram).',
    permitNoteTa: 'NH 44 தெற்கு வழி — காந்திகிராமம் வரை சுங்கச்சாவடி இல்லை.',
    keywords: ['gandhigram', 'காந்திகிராமம்', 'gri']
  },
  {
    canonical: 'PSNA Engineering College',
    tripType: 'LOCAL',
    oneWayKmFromDgl: 12,
    durationMinutes: 22,
    tollPermitInr: 0,
    permitNoteEn: 'Via Palani Road (Kothandaraman Nagar) — zero toll.',
    permitNoteTa: 'பழனி சாலை வழி — சுங்கக் கட்டணம் இல்லை.',
    keywords: ['psna', 'college', 'கல்லூரி']
  },
  {
    canonical: 'Dindigul Collectorate',
    tripType: 'LOCAL',
    oneWayKmFromDgl: 5,
    durationMinutes: 15,
    tollPermitInr: 0,
    permitNoteEn: 'Velunatchiyar Complex — local town tariff applies.',
    permitNoteTa: 'வேலுநாச்சியார் வளாகம் — உள்ளூர் கட்டணம்.',
    keywords: ['collectorate', 'கலெக்டர்', 'ஆட்சியர்']
  },
  {
    canonical: 'Palani Murugan Temple',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 58,
    durationMinutes: 80,
    tollPermitInr: 60,
    permitNoteEn: 'SH 35 Palani Highway • Temple hill base parking approx. ₹60.',
    permitNoteTa: 'SH 35 பழனி நெடுஞ்சாலை • கோவில் அடிவாரம் பார்க்கிங் சுமார் ₹60.',
    keywords: ['palani', 'pazhani', 'பழனி', 'murugan']
  },
  {
    canonical: 'Kodaikanal Hill Station',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 96,
    durationMinutes: 165,
    tollPermitInr: 250,
    permitNoteEn: 'Kodaikanal Ghat Road Checkpost & Green Tax / Hill Permit approx. ₹250 (AC off on steep hairpins).',
    permitNoteTa: 'கொடைக்கானல் மலைப்பாதை சோதனைச்சாவடி & பசுமை வரி சுமார் ₹250 (செங்குத்து வளைவுகளில் AC நிறுத்தப்படும்).',
    keywords: ['kodaikanal', 'kodai', 'கொடைக்கானல்', 'கொடை']
  },
  {
    canonical: 'Oddanchatram Market',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 31,
    durationMinutes: 45,
    tollPermitInr: 0,
    permitNoteEn: 'Via Palani Highway — no toll plaza.',
    permitNoteTa: 'பழனி நெடுஞ்சாலை வழி — சுங்கச்சாவடி இல்லை.',
    keywords: ['oddanchatram', 'ஒட்டன்சத்திரம்']
  },
  {
    canonical: 'Batlagundu Town',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 38,
    durationMinutes: 55,
    tollPermitInr: 65,
    permitNoteEn: 'Via NH 44 / Kodai Road Junction • Approx. ₹65 highway toll.',
    permitNoteTa: 'NH 44 / கொடைரோடு வழி • சுமார் ₹65 சுங்கக் கட்டணம்.',
    keywords: ['batlagundu', 'வத்தலகுண்டு', 'vathalagundu']
  },
  {
    canonical: 'Madurai Airport (IXM)',
    tripType: 'AIRPORT',
    oneWayKmFromDgl: 76,
    durationMinutes: 95,
    tollPermitInr: 185,
    permitNoteEn: 'NH 44 Express (Kodai Road & Chittampatti Tolls + IXM Airport Parking approx. ₹185).',
    permitNoteTa: 'NH 44 விரைவுச்சாலை (சுங்கச்சாவடி + மதுரை விமான நிலைய பார்க்கிங் சுமார் ₹185).',
    keywords: ['madurai airport', 'ixm', 'மதுரை விமான', 'மதுரை ஏர்போர்ட்', 'airport', 'ஏர்போர்ட்', 'விமான நிலையம்']
  },
  {
    canonical: 'Madurai City / Meenakshi Temple',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 66,
    durationMinutes: 85,
    tollPermitInr: 115,
    permitNoteEn: 'NH 44 Express • Approx. ₹115 toll + temple area parking.',
    permitNoteTa: 'NH 44 விரைவுச்சாலை • சுமார் ₹115 சுங்கக் கட்டணம்.',
    keywords: ['madurai', 'மதுரை', 'meenakshi']
  },
  {
    canonical: 'Trichy Airport (TRZ)',
    tripType: 'AIRPORT',
    oneWayKmFromDgl: 104,
    durationMinutes: 125,
    tollPermitInr: 220,
    permitNoteEn: 'NH 83 Highway • Thuvarankurichi / Manapparai Tolls + TRZ Airport Parking approx. ₹220.',
    permitNoteTa: 'NH 83 நெடுஞ்சாலை • சுங்கச்சாவடி + திருச்சி விமான நிலைய பார்க்கிங் சுமார் ₹220.',
    keywords: ['trichy', 'tiruchirappalli', 'trz', 'திருச்சி']
  },
  {
    canonical: 'Munnar Hill Station',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 155,
    durationMinutes: 255,
    tollPermitInr: 550,
    permitNoteEn: 'Via Theni & Bodi Mettu • Kerala Inter-State Permit + Checkpost approx. ₹550.',
    permitNoteTa: 'தேனி & போடி மெட்டு வழி • கேரள மாநில எல்லை அனுமதி & சோதனைச்சாவடி சுமார் ₹550.',
    keywords: ['munnar', 'மூணாறு', 'மூணார்']
  },
  {
    canonical: 'Coimbatore City / Airport',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 156,
    durationMinutes: 200,
    tollPermitInr: 210,
    permitNoteEn: 'Via Oddanchatram – Dharapuram – Palladam • Approx. ₹210 highway toll.',
    permitNoteTa: 'ஒட்டன்சத்திரம் – தாராபுரம் – பல்லடம் வழி • சுமார் ₹210 சுங்கக் கட்டணம்.',
    keywords: ['coimbatore', 'kovai', 'கோவை', 'கோயம்புத்தூர்']
  },
  {
    canonical: 'Rameshwaram Temple',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 235,
    durationMinutes: 290,
    tollPermitInr: 320,
    permitNoteEn: 'Via Madurai – Ramanathapuram – Pamban Bridge • Approx. ₹320 highway tolls.',
    permitNoteTa: 'மதுரை – ராமநாதபுரம் – பாம்பன் பாலம் வழி • சுமார் ₹320 சுங்கக் கட்டணம்.',
    keywords: ['rameshwaram', 'ராமேஸ்வரம்']
  },
  {
    canonical: 'Chennai',
    tripType: 'OUTSTATION',
    oneWayKmFromDgl: 430,
    durationMinutes: 460,
    tollPermitInr: 680,
    permitNoteEn: 'NH 38 / NH 45 Express via Trichy – Ulundurpet • Approx. ₹680 FASTag tolls.',
    permitNoteTa: 'NH 38 / NH 45 திருச்சி – உளுந்தூர்பேட்டை வழி • சுமார் ₹680 FASTag சுங்கம்.',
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

  // Prefer longer spans first when two places overlap the same text slice (e.g. "Madurai Airport" vs "Madurai")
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

  // Tamil time words: காலை 6 மணி / மாலை 5 மணி / இரவு 9 மணி / மதியம் 2 மணி
  const tamilNum = lower.match(/(\d{1,2})(?::(\d{2}))?\s*(மணி|mani|o'?clock)/i);
  if (tamilNum) {
    const rawHr = Math.max(1, Math.min(12, parseInt(tamilNum[1], 10)));
    const min = tamilNum[2] ? Math.min(59, parseInt(tamilNum[2], 10)) : 0;
    const isPm =
      lower.includes('மாலை') ||
      lower.includes('இரவு') ||
      lower.includes('மதியம்') ||
      lower.includes('evening') ||
      lower.includes('night') ||
      lower.includes('afternoon');
    const isAm = lower.includes('காலை') || lower.includes('morning') || lower.includes('early');
    const ampm = isPm ? 'PM' : isAm ? 'AM' : rawHr >= 5 && rawHr <= 11 ? 'AM' : 'PM';
    return `${String(rawHr).padStart(2, '0')}:${String(min).padStart(2, '0')} ${ampm}`;
  }

  if (lower.includes('early morning') || lower.includes('அதிகாலை')) return '05:30 AM';
  if (lower.includes('morning') || lower.includes('காலை')) return '07:00 AM';
  if (lower.includes('afternoon') || lower.includes('மதியம்')) return '02:00 PM';
  if (lower.includes('evening') || lower.includes('மாலை')) return '06:00 PM';
  if (lower.includes('night') || lower.includes('இரவு')) return '09:00 PM';
  return '08:00 AM';
}

export function localRuleBasedQuickBook(
  prompt: string,
  language: AppLanguage
): ParsedQuickBooking {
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
      lower.includes('இருந்து') && matchedPlaces[0].index < lower.indexOf('இருந்து');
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
    // Fallback regex for "from X to Y"
    const fromTo = prompt.match(/from\s+([^,]+?)\s+to\s+([^,.]+)/i);
    if (fromTo) {
      pickup = fromTo[1].trim();
      drop = fromTo[2].trim();
    } else {
      drop = 'Palani Murugan Temple';
    }
  }

  // Date detection
  let dateOffset = 0;
  if (lower.includes('day after') || lower.includes('நாளை மறுநாள்')) {
    dateOffset = 2;
  } else if (lower.includes('tomorrow') || lower.includes('நாளை') || lower.includes('naalai')) {
    dateOffset = 1;
  }
  const isoDate = addDaysIso(dateOffset);
  const time = parseTimeFromPrompt(prompt);

  // Passengers & vehicle category detection
  let passengers = 2;
  const paxMatch = lower.match(/(\d{1,2})\s*(pax|people|persons|members|passengers|பேர்|நபர்|seats)/i);
  if (paxMatch) {
    passengers = Math.max(1, Math.min(17, parseInt(paxMatch[1], 10)));
  }

  let vehicleCategory: VehicleSeatCategory = 'SEATER_4';
  if (
    lower.includes('tempo') ||
    lower.includes('12') ||
    lower.includes('14') ||
    lower.includes('டெம்போ') ||
    lower.includes('traveller') ||
    passengers > 7
  ) {
    vehicleCategory = 'SEATER_12_PLUS';
    if (passengers <= 7) passengers = 10;
  } else if (
    lower.includes('innova') ||
    lower.includes('suv') ||
    lower.includes('7 seater') ||
    lower.includes('7-seater') ||
    lower.includes('7 சீட்டர்') ||
    lower.includes('இன்னோவா') ||
    lower.includes('ertiga') ||
    passengers > 4
  ) {
    vehicleCategory = 'SEATER_7';
    if (passengers <= 4) passengers = 6;
  }

  // Trip type detection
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
    lower.includes('round trip') ||
    lower.includes('வெளியூர்') ||
    lower.includes('திரும்ப') ||
    dropKnown?.tripType === 'OUTSTATION'
  ) {
    tripType = 'OUTSTATION';
  }

  const isRoundTrip =
    lower.includes('round') || lower.includes('return') || lower.includes('போய் வர') || lower.includes('திரும்ப');
  const notes = isRoundTrip
    ? 'AI Quick Book: Round Trip requested'
    : 'AI Quick Book auto-filled';

  const summaryText =
    language === 'ta'
      ? `${pickup} → ${drop} • ${isoDate} ${time} • ${passengers} பேர் (${vehicleCategory === 'SEATER_7' ? '7 சீட்டர்' : vehicleCategory === 'SEATER_12_PLUS' ? '12+ சீட்டர்' : '4 சீட்டர்'})`
      : `${pickup} → ${drop} • ${isoDate} ${time} • ${passengers} Pax`;

  return {
    pickup,
    drop,
    tripType,
    isoDate,
    time,
    passengers,
    vehicleCategory,
    notes,
    usedCloudAi: false,
    engineLabel: language === 'ta' ? 'ஸ்மார்ட் உள்ளூர் AI (ஆஃப்லைன்)' : 'Smart Offline Parser',
    summaryText
  };
}

export async function parseQuickBookPrompt(
  prompt: string,
  language: AppLanguage
): Promise<ParsedQuickBooking> {
  const trimmed = prompt.trim();
  const fallback = localRuleBasedQuickBook(trimmed, language);
  if (!trimmed) return fallback;

  const today = todayIsoDate();
  const systemPrompt = `You are MAX TRACK Call Taxi Dindigul (Tamil Nadu) booking parser.
Today's date is ${today}.
Extract cab booking details from this Tamil, Tanglish, or English request:
"${trimmed}"

Return ONLY valid JSON with exact keys:
{
  "pickup": "string (default Dindigul Bus Stand if not specified)",
  "drop": "string",
  "tripType": "LOCAL" | "OUTSTATION" | "AIRPORT",
  "isoDate": "YYYY-MM-DD (today or future)",
  "time": "hh:mm AM/PM",
  "passengers": number (1-17),
  "vehicleCategory": "SEATER_4" | "SEATER_7" | "SEATER_12_PLUS",
  "notes": "short optional note such as Round Trip or temple/flight info"
}`;

  const rawJson = await callGeminiFlashRest(systemPrompt, true);
  if (!rawJson) return fallback;

  try {
    const clean = rawJson.replace(/^```json\s*/i, '').replace(/```$/i, '').trim();
    const parsed = JSON.parse(clean) as Partial<{
      pickup: string;
      drop: string;
      tripType: string;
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

    return {
      pickup,
      drop,
      tripType,
      isoDate,
      time,
      passengers,
      vehicleCategory,
      notes,
      usedCloudAi: true,
      engineLabel: 'Gemini 2.5 Flash AI',
      summaryText:
        language === 'ta'
          ? `✨ AI நிரப்பியது: ${pickup} → ${drop} • ${isoDate} ${time}`
          : `✨ Gemini AI filled: ${pickup} → ${drop} • ${isoDate} ${time}`
    };
  } catch {
    return fallback;
  }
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
    // ONE_WAY outstation
    distanceKm = Math.round(oneWayKm);
    billedKm = Math.max(60, distanceKm);
    baseOrDistanceFareInr = Math.round(billedKm * outstationPerKm);
    appliedBatta = driverBatta;
    tariffRuleApplied = `Outstation Min ${billedKm} km × ₹${outstationPerKm}/km + Driver Batta ${formatInr(driverBatta)}`;
  }

  const singleToll = dropKnown?.tollPermitInr ?? (req.tripMode === 'LOCAL_PACKAGE' ? 0 : 90);
  const estimatedTollPermitInr = req.tripMode === 'ROUND_TRIP' ? Math.round(singleToll * 1.6) : singleToll;

  const oneWayMins = dropKnown?.durationMinutes ?? Math.max(20, Math.round((oneWayKm / 48) * 60));
  const totalMins = req.tripMode === 'ROUND_TRIP' ? oneWayMins * 2 : oneWayMins;

  const tollPermitNotes: string[] = [];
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
          `பயண நேரம்: ${formatDuration(totalMins, 'ta')} • TN57 AC வாகனம்`,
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
  const local = computeLocalFareAdvisor(req, tariffs, language);

  const prompt = `You are MAX TRACK Call Taxi Dindigul's route and fare advisor.
Route: ${local.pickup} to ${local.drop} (${req.tripMode}), Vehicle: ${req.vehicleCategory}.
Exact MAX TRACK Tariff Breakdown (DO NOT alter these numbers):
- Distance: ${local.distanceKm} km (Billed ${local.billedKm} km)
- Base/Distance Fare: ₹${local.baseOrDistanceFareInr}
- Driver Batta: ₹${local.driverBattaInr}
- Approx Toll/Permit: ₹${local.estimatedTollPermitInr}
- Total Estimate: ₹${local.totalEstimatedFareInr}

Write a concise 2-sentence practical travel & route tip (highway/ghat road advice, best time to leave, toll/permit tip) in ${language === 'ta' ? 'Tamil (தமிழ்)' : 'English'}. Plain text only, no markdown.`;

  const aiText = await callGeminiFlashRest(prompt, false);
  if (!aiText) return local;

  return {
    ...local,
    aiAdvice: aiText.replace(/\*\*/g, '').trim(),
    usedCloudAi: true,
    engineLabel: 'Gemini 2.5 Flash AI + Live Tariff'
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

  const prompt = `You are the AI Operations Advisor for MAX TRACK Call Taxi Dindigul (Tamil Nadu).
Live Firestore snapshot:
- Total Fleet: ${vehicles.length} TN57 vehicles, Total Bookings: ${bookings.length}
- Top Earners: ${local.topEarners.map((e) => `${e.regNumber} (${e.driverName}: ₹${e.revenueInr}, ${e.trips} trips)`).join('; ')}
- Top Routes: ${local.topRoutes.map((r) => `${r.route} (${r.count})`).join('; ') || 'Dindigul Local & Outstation'}
- Service Alerts: ${local.serviceDueAlerts.map((s) => `${s.regNumber} (${s.reason})`).join('; ') || 'None'}
- Idle On-Duty Priority Cabs: ${local.idlePriorityCabs.map((c) => `${c.regNumber} at ${c.location} (${c.trips} trips)`).join('; ') || 'None'}

Write a crisp 2-3 sentence executive owner briefing in ${language === 'ta' ? 'Tamil (தமிழ்)' : 'English'} highlighting top earners, dispatch priority for idle cabs, and maintenance focus. Plain text only, no markdown bullets.`;

  const aiSummary = await callGeminiFlashRest(prompt, false);
  if (!aiSummary) return local;

  return {
    ...local,
    executiveSummary: aiSummary.replace(/\*\*/g, '').trim(),
    usedCloudAi: true,
    engineLabel: 'Gemini 2.5 Flash AI + Live Fleet Data'
  };
}

export function getDindigulPresetNames(): string[] {
  return DINDIGUL_PRESETS.map((p) => p.name);
}
