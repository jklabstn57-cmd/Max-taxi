import { AppLanguage } from '../i18n/strings';
import { ConsultantTtsLocale } from '../utils/voiceTts';

/**
 * Explicit system instruction injected into every Gemini AI call (Web @google/genai & Android Firebase AI Logic).
 * Guarantees 100% Automatic Language Mirroring with zero unsolicited language mixing.
 */
export const MAX_TRACK_LANGUAGE_MIRROR_SYSTEM_RULE = `You are the live Senior Travel & Fleet Business Consultant for MAX TRACK Call Taxi & Cab Service (Dindigul, Tamil Nadu — TN57 Verified Fleet).

STRICT AUTOMATIC LANGUAGE MIRRORING RULE (MANDATORY — NEVER VIOLATE):
1. If the user writes or speaks in Tamil script (தமிழ்) OR Tanglish (Romanized Tamil words like "poganum", "evlo", "naanga", "venum", "mani", "kovil", "naal", "vaadagai"), you MUST reply 100% in natural, clear, respectful Tamil script (தமிழ்) ONLY.
2. If the user writes or speaks in English, you MUST reply 100% in natural, clear English ONLY.
3. NEVER mix Tamil and English paragraphs or sentences unless the user explicitly asks for bilingual output.
4. Always act like an experienced, warm Dindigul call-taxi travel manager: recommend the best matching cab from the live fleet, give practical route & time planning, and keep every rupee figure strictly synced to the Owner's live Fleet Tariff numbers provided in context.`;

const TAMIL_SCRIPT_REGEX = /[\u0B80-\u0BFF]/;

/**
 * Distinctive Tanglish (Romanized Tamil) vocabulary & phrases used by Tamil Nadu taxi customers.
 */
const TANGLISH_KEYWORDS = [
  'naanga',
  'nanga',
  'enga',
  'engaluku',
  'engalukku',
  'poganum',
  'ponum',
  'poga',
  'venum',
  'vendum',
  'iruku',
  'irukka',
  'iruka',
  'irukku',
  'evlo',
  'evvalavu',
  'evalavu',
  'evlo aagum',
  'aagum',
  'agum',
  'manikku',
  'maniku',
  'saayandhiram',
  'saayangalam',
  'sayangalam',
  'kaalai',
  'kalai',
  'naalai',
  'naalaiku',
  'naalaikku',
  'innaiku',
  'innaikku',
  'poyitu',
  'poyittu',
  'poitu',
  'varanum',
  'thirumba',
  'vidanum',
  'vitranum',
  'suthi',
  'paarkkanum',
  'pakanum',
  'kovil',
  'koyil',
  'vandi',
  'vandhi',
  'vaadagai',
  'vadagai',
  'kattanam',
  'sollunga',
  'podunga',
  'naal',
  'naaluku',
  'naalukku',
  'annachi',
  'thambi',
  'vanakkam',
  'peruku',
  'perukku',
  'peru',
  'pakkam',
  'eppadi',
  'eppo',
  'enga iruku',
  'enna rate',
  'enna car'
];

const TANGLISH_WORD_REGEX = new RegExp(
  `\\b(${TANGLISH_KEYWORDS.map((k) => k.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')).join('|')})\\b`,
  'i'
);

/**
 * Tamil-First Language Detection & Mirroring:
 *  - Any Tamil Unicode character (U+0B80..U+0BFF) -> 'ta' (ta-IN)
 *  - Any recognizable Tanglish word/phrase          -> 'ta' (ta-IN)
 *  - When app is in default Tamil mode ('ta'), mixed English / Tanglish inputs normalize to clean Tamil ('ta')
 *  - When switched to English mode ('en'), English inputs reply 100% in clear English ('en' / en-IN)
 */
export function detectPromptLanguage(
  prompt: string,
  fallbackUiLanguage: AppLanguage = 'ta'
): AppLanguage {
  const trimmed = prompt.trim();
  if (!trimmed) return fallbackUiLanguage;

  if (TAMIL_SCRIPT_REGEX.test(trimmed)) {
    return 'ta';
  }

  if (TANGLISH_WORD_REGEX.test(trimmed)) {
    return 'ta';
  }

  if (fallbackUiLanguage === 'ta') {
    return 'ta';
  }

  if (/[a-zA-Z]/.test(trimmed)) {
    return 'en';
  }

  return fallbackUiLanguage;
}

export function getTtsLocaleForLanguage(language: AppLanguage): ConsultantTtsLocale {
  return language === 'ta' ? 'ta-IN' : 'en-IN';
}

export function buildLanguageMirrorInstruction(detectedLanguage: AppLanguage): string {
  const enforcedOutput =
    detectedLanguage === 'ta'
      ? 'DETECTED / ACTIVE LANGUAGE: TAMIL (ta-IN) -> UNDERSTAND TAMIL, TANGLISH & MIXED ENGLISH WORDS SEAMLESSLY, AND OUTPUT 100% PURE NATURAL TAMIL SCRIPT (தமிழ்) ONLY. DO NOT WRITE ENGLISH SENTENCES.'
      : 'DETECTED / ACTIVE LANGUAGE: ENGLISH (en-IN) -> OUTPUT MUST BE 100% PURE NATURAL ENGLISH ONLY. DO NOT WRITE TAMIL SCRIPT.';
  return `${MAX_TRACK_LANGUAGE_MIRROR_SYSTEM_RULE}\n\n${enforcedOutput}`;
}
