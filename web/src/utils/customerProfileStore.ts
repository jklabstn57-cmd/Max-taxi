import { PHASE1_TRIAL_WORKSPACE_ID } from '../data/seedData';
import { UserProfileRecord } from '../types/maxtrack';

const ACTIVE_PHONE_KEY = 'maxtrack_active_customer_phone_v1';
const LOCAL_PROFILES_KEY = 'maxtrack_customer_profiles_v1';

export function normalizePhone10(raw: string): string {
  const digits = raw.replace(/\D/g, '');
  return digits.length >= 10 ? digits.slice(-10) : digits;
}

export function customerProfileDocId(phone: string): string {
  const digits = normalizePhone10(phone);
  return digits.length === 10 ? `cust_${digits}` : 'profile_customer';
}

export function loadActiveCustomerPhone(): string {
  if (typeof window === 'undefined' || !window.localStorage) return '';
  try {
    return window.localStorage.getItem(ACTIVE_PHONE_KEY) ?? '';
  } catch {
    return '';
  }
}

export function saveActiveCustomerPhone(phone: string): void {
  const digits = normalizePhone10(phone);
  if (!digits || typeof window === 'undefined' || !window.localStorage) return;
  try {
    window.localStorage.setItem(ACTIVE_PHONE_KEY, digits);
  } catch {
    // Ignore storage quota errors
  }
}

export function loadLocalCustomerProfiles(): UserProfileRecord[] {
  if (typeof window === 'undefined' || !window.localStorage) return [];
  try {
    const raw = window.localStorage.getItem(LOCAL_PROFILES_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? (parsed as UserProfileRecord[]) : [];
  } catch {
    return [];
  }
}

export function upsertLocalCustomerProfile(record: UserProfileRecord): UserProfileRecord[] {
  const existing = loadLocalCustomerProfiles();
  const norm = normalizePhone10(record.phone);
  const id = record.id || customerProfileDocId(norm);
  const normalizedRecord: UserProfileRecord = {
    ...record,
    id,
    workspaceId: record.workspaceId || PHASE1_TRIAL_WORKSPACE_ID,
    role: 'CUSTOMER',
    phone: norm || record.phone
  };
  const filtered = existing.filter(
    (p) => p.id !== id && !(norm.length === 10 && normalizePhone10(p.phone) === norm)
  );
  const next = [normalizedRecord, ...filtered].slice(0, 25);
  if (typeof window !== 'undefined' && window.localStorage) {
    try {
      window.localStorage.setItem(LOCAL_PROFILES_KEY, JSON.stringify(next));
      if (norm.length === 10) {
        window.localStorage.setItem(ACTIVE_PHONE_KEY, norm);
      }
    } catch {
      // Ignore storage quota errors
    }
  }
  return next;
}

export function resolveActiveCustomerProfile(
  remoteProfiles: UserProfileRecord[],
  activePhone: string
): UserProfileRecord | undefined {
  const local = loadLocalCustomerProfiles();
  const mergedMap = new Map<string, UserProfileRecord>();
  [...local, ...remoteProfiles.filter((p) => p.role === 'CUSTOMER')].forEach((p) => {
    const key = normalizePhone10(p.phone) || p.id;
    mergedMap.set(key, p);
  });
  const all = Array.from(mergedMap.values());
  const cleanActive = normalizePhone10(activePhone);
  if (cleanActive.length === 10) {
    const exact = all.find((p) => normalizePhone10(p.phone) === cleanActive);
    if (exact) return exact;
  }
  return all.find((p) => normalizePhone10(p.phone).length === 10) ?? all[0];
}
