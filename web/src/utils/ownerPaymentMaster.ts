import { Booking, effectiveFareInr } from '../types/maxtrack';

export interface OwnerPaymentMasterConfig {
  advancePercent: number;
  requireAdvanceBeforeRide: boolean;
  upiId: string;
  merchantName: string;
  qrImageDataUrl: string | null;
  updatedAtIso: string;
}

export interface AdvanceFareBreakdown {
  totalFareInr: number;
  advancePercent: number;
  advanceAmountInr: number;
  balanceAfterRideInr: number;
}

export type BookingAdvanceStatus = 'PAID' | 'PENDING';

export interface ParsedAdvancePayment {
  status: BookingAdvanceStatus;
  advanceAmountInr: number;
  balanceAfterRideInr: number;
  utrRef: string;
  explicitlyTagged: boolean;
}

export interface BookingPaymentVerificationRecord {
  status: BookingAdvanceStatus;
  advanceAmountInr: number;
  utrRef?: string;
  verifiedAtIso: string;
}

const STORAGE_CONFIG_KEY = 'maxtrack_owner_payment_master_v1';
const STORAGE_VERIFY_KEY = 'maxtrack_booking_payment_verifications_v1';

export const DEFAULT_OWNER_PAYMENT_CONFIG: OwnerPaymentMasterConfig = {
  advancePercent: 25,
  requireAdvanceBeforeRide: true,
  upiId: 'jkrd999444@okicici',
  merchantName: 'MAX TRACK CALL TAXI',
  qrImageDataUrl: null,
  updatedAtIso: '2026-12-12T06:00:00.000Z'
};

let memoryActiveConfig: OwnerPaymentMasterConfig | null = null;
let memoryVerifications: Record<string, BookingPaymentVerificationRecord> | null = null;

function sanitizePaymentConfig(raw: Partial<OwnerPaymentMasterConfig>): OwnerPaymentMasterConfig {
  const pctNum = Number(raw.advancePercent);
  const advancePercent = Number.isFinite(pctNum)
    ? Math.max(0, Math.min(100, Math.round(pctNum)))
    : DEFAULT_OWNER_PAYMENT_CONFIG.advancePercent;
  const upiId =
    typeof raw.upiId === 'string' && raw.upiId.trim().length >= 3
      ? raw.upiId.trim().slice(0, 80)
      : DEFAULT_OWNER_PAYMENT_CONFIG.upiId;
  const merchantName =
    typeof raw.merchantName === 'string' && raw.merchantName.trim().length >= 2
      ? raw.merchantName.trim().slice(0, 60)
      : DEFAULT_OWNER_PAYMENT_CONFIG.merchantName;
  const qrImageDataUrl =
    typeof raw.qrImageDataUrl === 'string' && raw.qrImageDataUrl.startsWith('data:image/')
      ? raw.qrImageDataUrl
      : null;

  return {
    advancePercent,
    requireAdvanceBeforeRide:
      typeof raw.requireAdvanceBeforeRide === 'boolean'
        ? raw.requireAdvanceBeforeRide
        : DEFAULT_OWNER_PAYMENT_CONFIG.requireAdvanceBeforeRide,
    upiId,
    merchantName,
    qrImageDataUrl,
    updatedAtIso:
      typeof raw.updatedAtIso === 'string' && raw.updatedAtIso
        ? raw.updatedAtIso
        : new Date().toISOString()
  };
}

export function loadOwnerPaymentConfig(): OwnerPaymentMasterConfig {
  if (typeof window === 'undefined') {
    return memoryActiveConfig ?? { ...DEFAULT_OWNER_PAYMENT_CONFIG };
  }
  try {
    const raw = window.localStorage.getItem(STORAGE_CONFIG_KEY);
    if (!raw) {
      const def = { ...DEFAULT_OWNER_PAYMENT_CONFIG };
      memoryActiveConfig = def;
      return def;
    }
    const parsed = JSON.parse(raw) as Partial<OwnerPaymentMasterConfig>;
    const clean = sanitizePaymentConfig(parsed);
    memoryActiveConfig = clean;
    return clean;
  } catch {
    return memoryActiveConfig ?? { ...DEFAULT_OWNER_PAYMENT_CONFIG };
  }
}

export function saveOwnerPaymentConfig(
  cfg: Partial<OwnerPaymentMasterConfig>
): OwnerPaymentMasterConfig {
  const merged = sanitizePaymentConfig({
    ...loadOwnerPaymentConfig(),
    ...cfg,
    updatedAtIso: new Date().toISOString()
  });
  memoryActiveConfig = merged;
  if (typeof window !== 'undefined') {
    try {
      window.localStorage.setItem(STORAGE_CONFIG_KEY, JSON.stringify(merged));
    } catch {
      // Ignore quota errors while retaining in-memory active config
    }
  }
  return merged;
}

export function getActiveOwnerPaymentConfig(): OwnerPaymentMasterConfig {
  return memoryActiveConfig ?? loadOwnerPaymentConfig();
}

export function setActiveOwnerPaymentConfig(cfg: OwnerPaymentMasterConfig): void {
  memoryActiveConfig = sanitizePaymentConfig(cfg);
}

export function loadBookingPaymentVerifications(): Record<
  string,
  BookingPaymentVerificationRecord
> {
  if (memoryVerifications && typeof window === 'undefined') {
    return memoryVerifications;
  }
  if (typeof window !== 'undefined') {
    try {
      const raw = window.localStorage.getItem(STORAGE_VERIFY_KEY);
      if (raw) {
        const parsed = JSON.parse(raw) as Record<string, BookingPaymentVerificationRecord>;
        if (parsed && typeof parsed === 'object') {
          memoryVerifications = parsed;
          return parsed;
        }
      }
    } catch {
      // Ignore storage parse error
    }
  }
  return memoryVerifications ?? {};
}

export function saveBookingPaymentVerification(
  bookingRef: string,
  record: BookingPaymentVerificationRecord
): Record<string, BookingPaymentVerificationRecord> {
  const current = loadBookingPaymentVerifications();
  const next = {
    ...current,
    [bookingRef]: record
  };
  memoryVerifications = next;
  if (typeof window !== 'undefined') {
    try {
      window.localStorage.setItem(STORAGE_VERIFY_KEY, JSON.stringify(next));
    } catch {
      // Ignore quota issues
    }
  }
  return next;
}

export function resetPaymentMasterForTests(): void {
  memoryActiveConfig = { ...DEFAULT_OWNER_PAYMENT_CONFIG };
  memoryVerifications = {};
  if (typeof window !== 'undefined') {
    try {
      window.localStorage.removeItem(STORAGE_CONFIG_KEY);
      window.localStorage.removeItem(STORAGE_VERIFY_KEY);
    } catch {
      // Ignore storage errors in tests
    }
  }
}

export function computeAdvanceBreakdown(
  totalFareInr: number,
  config: OwnerPaymentMasterConfig = getActiveOwnerPaymentConfig()
): AdvanceFareBreakdown {
  const safeTotal = Math.max(0, Math.round(totalFareInr));
  const pct = Math.max(0, Math.min(100, Math.round(config.advancePercent)));
  const advanceAmountInr = Math.round((safeTotal * pct) / 100);
  const balanceAfterRideInr = Math.max(0, safeTotal - advanceAmountInr);
  return {
    totalFareInr: safeTotal,
    advancePercent: pct,
    advanceAmountInr,
    balanceAfterRideInr
  };
}

export function buildUpiPaymentUri(params: {
  upiId: string;
  merchantName: string;
  amountInr: number;
  bookingRef?: string;
  note?: string;
}): string {
  const pa = encodeURIComponent((params.upiId || DEFAULT_OWNER_PAYMENT_CONFIG.upiId).trim());
  const pn = encodeURIComponent((params.merchantName || DEFAULT_OWNER_PAYMENT_CONFIG.merchantName).trim());
  const am = Math.max(1, Math.round(params.amountInr)).toFixed(2);
  const tr = params.bookingRef ? `&tr=${encodeURIComponent(params.bookingRef)}` : '';
  const tn = encodeURIComponent(
    params.note || `MAX TRACK Cab Advance${params.bookingRef ? ` ${params.bookingRef}` : ''}`
  );
  return `upi://pay?pa=${pa}&pn=${pn}&am=${am}&cu=INR${tr}&tn=${tn}`;
}

export function buildAdvancePaymentTag(params: {
  paid: boolean;
  advanceAmountInr: number;
  utrRef?: string;
}): string {
  const adv = Math.max(0, Math.round(params.advanceAmountInr));
  const cleanUtr = (params.utrRef ?? '')
    .trim()
    .replace(/[^A-Za-z0-9_-]/g, '')
    .slice(0, 22);
  if (params.paid) {
    return cleanUtr ? `[PAY:PAID|ADV:${adv}|UTR:${cleanUtr}]` : `[PAY:PAID|ADV:${adv}]`;
  }
  return `[PAY:PEND|ADV:${adv}]`;
}

export function parseAdvancePaymentInfo(
  booking: Pick<Booking, 'bookingRef' | 'notes' | 'estimatedFareInr' | 'finalFareInr'>,
  config: OwnerPaymentMasterConfig = getActiveOwnerPaymentConfig(),
  verifications: Record<string, BookingPaymentVerificationRecord> = loadBookingPaymentVerifications()
): ParsedAdvancePayment {
  const totalFare = effectiveFareInr(booking as Booking);
  const override = verifications[booking.bookingRef];
  if (override) {
    const adv = Math.min(totalFare, Math.max(0, Math.round(override.advanceAmountInr)));
    return {
      status: override.status,
      advanceAmountInr: adv,
      balanceAfterRideInr: Math.max(0, totalFare - adv),
      utrRef: override.utrRef ?? '',
      explicitlyTagged: true
    };
  }

  const notes = booking.notes || '';
  const match = /\[PAY:(PAID|PEND)\|ADV:(\d+)(?:\|UTR:([A-Za-z0-9_-]+))?\]/i.exec(notes);
  if (match) {
    const status: BookingAdvanceStatus = match[1].toUpperCase() === 'PAID' ? 'PAID' : 'PENDING';
    const adv = Math.min(totalFare, Math.max(0, Number(match[2]) || 0));
    return {
      status,
      advanceAmountInr: adv,
      balanceAfterRideInr: Math.max(0, totalFare - adv),
      utrRef: match[3] ?? '',
      explicitlyTagged: true
    };
  }

  const fallbackBreakdown = computeAdvanceBreakdown(totalFare, config);
  return {
    status: 'PENDING',
    advanceAmountInr: fallbackBreakdown.advanceAmountInr,
    balanceAfterRideInr: fallbackBreakdown.balanceAfterRideInr,
    utrRef: '',
    explicitlyTagged: false
  };
}

/**
 * Generates a deterministic 21x21 QR-like finder & data matrix SVG pattern
 * seeded from the live UPI deep link when the Owner hasn't uploaded a custom QR image yet.
 */
export function buildDeterministicQrMatrix(seedText: string): boolean[][] {
  const size = 21;
  const grid: boolean[][] = Array.from({ length: size }, () => Array(size).fill(false));

  const placeFinder = (row0: number, col0: number) => {
    for (let r = 0; r < 7; r += 1) {
      for (let c = 0; c < 7; c += 1) {
        const isBorder = r === 0 || r === 6 || c === 0 || c === 6;
        const isCore = r >= 2 && r <= 4 && c >= 2 && c <= 4;
        grid[row0 + r][col0 + c] = isBorder || isCore;
      }
    }
  };

  placeFinder(0, 0);
  placeFinder(0, size - 7);
  placeFinder(size - 7, 0);

  // Timing patterns
  for (let i = 8; i < size - 8; i += 1) {
    grid[6][i] = i % 2 === 0;
    grid[i][6] = i % 2 === 0;
  }

  let hash = 2166136261;
  for (let i = 0; i < seedText.length; i += 1) {
    hash ^= seedText.charCodeAt(i);
    hash = Math.imul(hash, 16777619);
  }

  for (let r = 0; r < size; r += 1) {
    for (let c = 0; c < size; c += 1) {
      const inTopLeft = r < 8 && c < 8;
      const inTopRight = r < 8 && c >= size - 8;
      const inBottomLeft = r >= size - 8 && c < 8;
      const onTiming = r === 6 || c === 6;
      if (inTopLeft || inTopRight || inBottomLeft || onTiming) continue;
      hash ^= (r * 31 + c * 17) & 0xff;
      hash = Math.imul(hash, 16777619) >>> 0;
      grid[r][c] = (hash & 1) === 1;
    }
  }
  return grid;
}

export async function readQrImageFileAsDataUrl(file: File): Promise<string> {
  const rawDataUrl = await new Promise<string>((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        resolve(reader.result);
      } else {
        reject(new Error('Invalid QR image file.'));
      }
    };
    reader.onerror = () => reject(new Error('Could not read QR image file.'));
    reader.readAsDataURL(file);
  });

  if (
    typeof document === 'undefined' ||
    typeof Image === 'undefined' ||
    (typeof navigator !== 'undefined' && /jsdom/i.test(navigator.userAgent))
  ) {
    return rawDataUrl;
  }

  try {
    const compressed = await new Promise<string>((resolve) => {
      let settled = false;
      const done = (val: string) => {
        if (settled) return;
        settled = true;
        resolve(val);
      };
      const fallbackTimer = window.setTimeout(() => done(rawDataUrl), 400);
      const img = new Image();
      img.onload = () => {
        window.clearTimeout(fallbackTimer);
        try {
          const maxDim = 420;
          const scale = Math.min(1, maxDim / Math.max(img.width || maxDim, img.height || maxDim));
          const w = Math.max(1, Math.round((img.width || maxDim) * scale));
          const h = Math.max(1, Math.round((img.height || maxDim) * scale));
          const canvas = document.createElement('canvas');
          canvas.width = w;
          canvas.height = h;
          const ctx = canvas.getContext('2d');
          if (!ctx) {
            done(rawDataUrl);
            return;
          }
          ctx.fillStyle = '#ffffff';
          ctx.fillRect(0, 0, w, h);
          ctx.drawImage(img, 0, 0, w, h);
          done(canvas.toDataURL('image/png', 0.9));
        } catch {
          done(rawDataUrl);
        }
      };
      img.onerror = () => {
        window.clearTimeout(fallbackTimer);
        done(rawDataUrl);
      };
      img.src = rawDataUrl;
    });
    return compressed;
  } catch {
    return rawDataUrl;
  }
}
