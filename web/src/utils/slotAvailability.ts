import {
  Booking,
  calculateEstimatedFare,
  estimateDistanceKm,
  FleetCategory,
  FleetVehicle,
  nearestLandmarkName,
  TariffPlan,
  TripType,
  VehicleSeatCategory
} from '../types/maxtrack';
import {
  analyzeRouteTollgates,
  getActiveTollgateConfig,
  RouteTollAnalysis,
  TollgateRemoteConfig
} from './tollgateAnalyzer';
import { extractHillChargeInr, isHillDestination } from './tourAndTariffEngine';

export type TripRouteMode = 'ONE_WAY' | 'ROUND_TRIP';
export type AcVariant = 'AC' | 'NON_AC';

export interface TripDurationEstimate {
  oneWayKm: number;
  billedDistanceKm: number;
  drivingMinutes: number;
  haltMinutes: number;
  totalMinutes: number;
  formattedDuration: string;
}

export interface SlotWindow {
  startEpochMin: number;
  endEpochMin: number;
  startLabel: string;
  endLabel: string;
}

export interface SlotVehicleOffer {
  vehicle: FleetVehicle;
  seatCategory: VehicleSeatCategory;
  luggageBags: number;
  acFareInr: number;
  nonAcFareInr: number;
  perKmAcInr: number;
  perKmNonAcInr: number;
  highlightTag: string;
  comfortNote: string;
  tollAnalysis: RouteTollAnalysis;
}

export interface SlotAvailabilityResult {
  activeOffers: SlotVehicleOffer[];
  inactiveVehicles: Array<{ vehicle: FleetVehicle; reason: string }>;
  duration: TripDurationEstimate;
  window: SlotWindow;
}

export function fleetCategoryToSeatCategory(cat: FleetCategory): VehicleSeatCategory {
  if (cat === 'SUV_INNOVA') return 'SEATER_7';
  if (cat === 'TEMPO_TRAVELLER') return 'SEATER_12_PLUS';
  return 'SEATER_4';
}

export function parseTime12hToMinutes(time12h: string): number {
  const m = time12h.trim().match(/^(\d{1,2}):(\d{2})\s*(AM|PM)$/i);
  if (!m) return 9 * 60;
  let hr = Number(m[1]) % 12;
  const min = Math.min(59, Math.max(0, Number(m[2])));
  if (m[3].toUpperCase() === 'PM') hr += 12;
  return hr * 60 + min;
}

export function formatMinutesTo12h(totalMinsFromMidnight: number): string {
  const wrapped = ((Math.round(totalMinsFromMidnight) % 1440) + 1440) % 1440;
  const hr24 = Math.floor(wrapped / 60);
  const min = wrapped % 60;
  const ampm = hr24 >= 12 ? 'PM' : 'AM';
  const hr12 = hr24 % 12 === 0 ? 12 : hr24 % 12;
  return `${String(hr12).padStart(2, '0')}:${String(min).padStart(2, '0')} ${ampm}`;
}

export function formatDurationShort(totalMinutes: number): string {
  const h = Math.floor(totalMinutes / 60);
  const m = Math.round(totalMinutes % 60);
  if (h <= 0) return `${m}m`;
  if (m <= 0) return `${h}h`;
  return `${h}h ${m}m`;
}

export function inferTripTypeFromRoute(pickup: string, drop: string): TripType {
  const combined = `${pickup} ${drop}`.toLowerCase();
  if (
    combined.includes('airport') ||
    combined.includes('ixm') ||
    combined.includes('trz') ||
    combined.includes('விமான') ||
    combined.includes('ஏர்போர்ட்')
  ) {
    return 'AIRPORT';
  }
  const dist = estimateDistanceKm(pickup, drop, 'LOCAL');
  if (
    dist >= 25 ||
    combined.includes('palani') ||
    combined.includes('பழனி') ||
    combined.includes('kodai') ||
    combined.includes('கொடை') ||
    combined.includes('madurai') ||
    combined.includes('மதுரை') ||
    combined.includes('trichy') ||
    combined.includes('திருச்சி') ||
    combined.includes('oddanchatram') ||
    combined.includes('batlagundu') ||
    combined.includes('munnar') ||
    combined.includes('coimbatore') ||
    combined.includes('rameshwaram')
  ) {
    return 'OUTSTATION';
  }
  return 'LOCAL';
}

export function estimateTripDuration(params: {
  pickup: string;
  drop: string;
  tripType: TripType;
  routeMode: TripRouteMode;
  hasSightseeingHalt?: boolean;
}): TripDurationEstimate {
  const oneWayKm = Math.max(4, Math.round(estimateDistanceKm(params.pickup, params.drop, params.tripType)));
  const lowerDrop = params.drop.toLowerCase();
  const isHill = lowerDrop.includes('kodai') || lowerDrop.includes('munnar') || lowerDrop.includes('கொடை');
  const isTemple =
    lowerDrop.includes('palani') ||
    lowerDrop.includes('பழனி') ||
    lowerDrop.includes('temple') ||
    lowerDrop.includes('meenakshi') ||
    lowerDrop.includes('rameshwaram');

  // Realistic average speed for Dindigul highways & ghat roads
  const avgSpeedKmh = isHill ? 34 : params.tripType === 'LOCAL' ? 28 : 48;
  const oneWayDriveMins = Math.max(20, Math.round((oneWayKm / avgSpeedKmh) * 60));

  const isRound = params.routeMode === 'ROUND_TRIP';
  const drivingMinutes = isRound ? oneWayDriveMins * 2 : oneWayDriveMins;

  let haltMinutes = 0;
  if (isRound) {
    if (params.hasSightseeingHalt || isTemple) {
      haltMinutes = 120; // 2 hrs temple darshan / sightseeing halt
    } else if (isHill) {
      haltMinutes = 180; // 3 hrs hill sightseeing halt
    } else if (params.tripType === 'LOCAL') {
      haltMinutes = 45;
    } else {
      haltMinutes = 90;
    }
  } else if (params.hasSightseeingHalt) {
    haltMinutes = 60;
  }

  const totalMinutes = drivingMinutes + haltMinutes;
  const billedDistanceKm = isRound ? oneWayKm * 2 : oneWayKm;

  return {
    oneWayKm,
    billedDistanceKm,
    drivingMinutes,
    haltMinutes,
    totalMinutes,
    formattedDuration: formatDurationShort(totalMinutes)
  };
}

export function computeSlotWindow(
  journeyDateEpochDay: number,
  pickupTime12h: string,
  durationMinutes: number
): SlotWindow {
  const startMinOfDay = parseTime12hToMinutes(pickupTime12h);
  const startEpochMin = journeyDateEpochDay * 1440 + startMinOfDay;
  // Add 30 min buffer for vehicle turnaround between bookings
  const endEpochMin = startEpochMin + Math.max(45, durationMinutes) + 30;
  const endMinOfDay = startMinOfDay + Math.max(45, durationMinutes);
  return {
    startEpochMin,
    endEpochMin,
    startLabel: formatMinutesTo12h(startMinOfDay),
    endLabel: formatMinutesTo12h(endMinOfDay)
  };
}

export function extractBookingDurationMinutes(booking: Booking): number {
  const match = booking.notes.match(/DUR:(\d+)m/i);
  if (match) {
    const parsed = Number(match[1]);
    if (Number.isFinite(parsed) && parsed >= 30 && parsed <= 1440) return parsed;
  }
  const isRound = /ROUND_TRIP|ROUND TRIP|RETURN/i.test(booking.notes);
  const est = estimateTripDuration({
    pickup: booking.pickupLocation,
    drop: booking.dropLocation,
    tripType: booking.tripType,
    routeMode: isRound ? 'ROUND_TRIP' : 'ONE_WAY'
  });
  return est.totalMinutes;
}

export function calculateVariantFare(params: {
  tripType: TripType;
  routeMode: TripRouteMode;
  oneWayKm: number;
  haltMinutes: number;
  tariff?: TariffPlan;
  acVariant: AcVariant;
  modelName?: string;
  isHillRoute?: boolean;
}): { fareInr: number; perKmRateInr: number } {
  const isRound = params.routeMode === 'ROUND_TRIP';
  const distanceKm = isRound ? params.oneWayKm * 2 : params.oneWayKm;

  const baseAcFare = calculateEstimatedFare(params.tripType, distanceKm, params.tariff);
  // Subtle model tier differentiation so Innova Crysta / Hycross / Urbania feel authentic
  const lowerModel = (params.modelName ?? '').toLowerCase();
  const modelPremium =
    lowerModel.includes('hycross') || lowerModel.includes('urbania')
      ? 180
      : lowerModel.includes('crysta')
        ? 120
        : lowerModel.includes('etios') || lowerModel.includes('carens')
          ? 40
          : 0;

  const waitingHours = Math.max(0, Math.floor((params.haltMinutes - 60) / 60));
  const waitingCharge = waitingHours * (params.tariff?.waitingChargePerHourInr ?? 120);
  const hillCharge = params.isHillRoute ? extractHillChargeInr(params.tariff) : 0;

  const acFare = Math.round((baseAcFare + modelPremium + waitingCharge + hillCharge) / 10) * 10;
  const basePerKmAc =
    params.tripType === 'LOCAL'
      ? (params.tariff?.perKmRateInr ?? 16)
      : (params.tariff?.outstationPerKmInr ?? 14);

  if (params.acVariant === 'AC') {
    return { fareInr: acFare, perKmRateInr: basePerKmAc };
  }

  // Non-AC saves ₹2/km (or ~12% on short/flat fares)
  const nonAcPerKm = Math.max(10, basePerKmAc - 2);
  const kmDiscount = Math.max(Math.round(acFare * 0.12), Math.round(distanceKm * 2));
  const nonAcFare = Math.max(180, Math.round((acFare - kmDiscount) / 10) * 10);
  return { fareInr: nonAcFare, perKmRateInr: nonAcPerKm };
}

function luggageForVehicle(v: FleetVehicle): number {
  if (v.category === 'TEMPO_TRAVELLER') return 12;
  if (v.category === 'SUV_INNOVA') return 4;
  return 2;
}

function highlightForVehicle(v: FleetVehicle, pax: number): { tag: string; note: string } {
  const m = v.modelName.toLowerCase();
  if (m.includes('crysta') || m.includes('hycross')) {
    return { tag: 'Executive Comfort', note: 'Captain seats • Ghat-ready suspension • Dual AC' };
  }
  if (m.includes('urbania')) {
    return { tag: 'Luxury Group Van', note: 'Reclining pushback seats • USB ports • Extra boot' };
  }
  if (m.includes('tempo')) {
    return { tag: 'Group Special', note: 'Spacious family & temple tour carrier • Roof carrier' };
  }
  if (m.includes('ertiga') || m.includes('carens') || m.includes('marazzo')) {
    return { tag: 'Family Value SUV', note: 'Smooth 7-seater • Ideal for 5–6 passengers + bags' };
  }
  if (m.includes('etios')) {
    return { tag: 'Wide Cabin Sedan', note: 'Extra legroom & large 595L boot • Highway favourite' };
  }
  return {
    tag: pax <= 4 ? 'Best Value' : 'Quick Dispatch',
    note: 'Fuel-efficient city & outstation sedan • Clean cabin'
  };
}

export function evaluateFleetSlotAvailability(params: {
  vehicles: FleetVehicle[];
  existingBookings: Booking[];
  tariffs: TariffPlan[];
  pickup: string;
  drop: string;
  tripType: TripType;
  routeMode: TripRouteMode;
  journeyDateEpochDay: number;
  pickupTime12h: string;
  passengerCount: number;
  hasSightseeingHalt?: boolean;
  excludedVehicleIds?: Set<string>;
  tollgateConfig?: TollgateRemoteConfig;
}): SlotAvailabilityResult {
  const duration = estimateTripDuration({
    pickup: params.pickup,
    drop: params.drop,
    tripType: params.tripType,
    routeMode: params.routeMode,
    hasSightseeingHalt: params.hasSightseeingHalt
  });
  const window = computeSlotWindow(
    params.journeyDateEpochDay,
    params.pickupTime12h,
    duration.totalMinutes
  );

  const activeBookings = params.existingBookings.filter(
    (b) => b.status === 'PENDING' || b.status === 'ASSIGNED' || b.status === 'ACTIVE'
  );

  const activeOffers: SlotVehicleOffer[] = [];
  const inactiveVehicles: Array<{ vehicle: FleetVehicle; reason: string }> = [];

  for (const v of params.vehicles) {
    if (params.excludedVehicleIds?.has(v.id)) {
      inactiveVehicles.push({ vehicle: v, reason: 'Driver marked unavailable' });
      continue;
    }
    if (v.seatCapacity < params.passengerCount) {
      inactiveVehicles.push({
        vehicle: v,
        reason: `Max ${v.seatCapacity} seats (need ${params.passengerCount})`
      });
      continue;
    }
    if (!v.onDuty || v.availabilityStatus === 'OFFLINE') {
      inactiveVehicles.push({ vehicle: v, reason: 'Off duty' });
      continue;
    }
    if (v.availabilityStatus === 'MAINTENANCE') {
      inactiveVehicles.push({ vehicle: v, reason: 'In service maintenance' });
      continue;
    }

    // Check overlapping appointments for this vehicle across existing active bookings
    const conflict = activeBookings.find((b) => {
      if (b.assignedVehicleId !== v.id && b.assignedVehicleReg !== v.regNumber) return false;
      const bDur = extractBookingDurationMinutes(b);
      const bWin = computeSlotWindow(b.journeyDateEpochDay, b.pickupTime, bDur);
      return window.startEpochMin < bWin.endEpochMin && bWin.startEpochMin < window.endEpochMin;
    });

    if (conflict) {
      inactiveVehicles.push({
        vehicle: v,
        reason: `Booked (${conflict.bookingRef} • ${conflict.pickupTime})`
      });
      continue;
    }

    // If vehicle is currently ON_TRIP right now and requested slot is within next 90 mins today
    const nowEpochDay = Math.floor(
      Date.UTC(new Date().getFullYear(), new Date().getMonth(), new Date().getDate()) / 86_400_000
    );
    const nowMin = new Date().getHours() * 60 + new Date().getMinutes();
    const nowEpochMin = nowEpochDay * 1440 + nowMin;
    if (
      v.availabilityStatus === 'ON_TRIP' &&
      window.startEpochMin <= nowEpochMin + 90
    ) {
      inactiveVehicles.push({ vehicle: v, reason: 'Currently on live trip' });
      continue;
    }

    const seatCategory = fleetCategoryToSeatCategory(v.category);
    const tariff = params.tariffs.find((t) => t.category === seatCategory);
    const hillRoute = isHillDestination(`${params.pickup} ${params.drop}`);
    const tollAnalysis = analyzeRouteTollgates({
      pickup: params.pickup,
      drop: params.drop,
      routeMode: params.tripType === 'LOCAL' ? 'LOCAL' : params.routeMode,
      vehicleCategory: seatCategory,
      estimatedOneWayKm: duration.oneWayKm,
      config: params.tollgateConfig ?? getActiveTollgateConfig()
    });
    const acCalc = calculateVariantFare({
      tripType: params.tripType,
      routeMode: params.routeMode,
      oneWayKm: duration.oneWayKm,
      haltMinutes: duration.haltMinutes,
      tariff,
      acVariant: 'AC',
      modelName: v.modelName,
      isHillRoute: hillRoute
    });
    const nonAcCalc = calculateVariantFare({
      tripType: params.tripType,
      routeMode: params.routeMode,
      oneWayKm: duration.oneWayKm,
      haltMinutes: duration.haltMinutes,
      tariff,
      acVariant: 'NON_AC',
      modelName: v.modelName,
      isHillRoute: hillRoute
    });
    const hl = highlightForVehicle(v, params.passengerCount);
    const tollAddon = tollAnalysis.totalTollWithBufferInr;

    activeOffers.push({
      vehicle: v,
      seatCategory,
      luggageBags: luggageForVehicle(v),
      acFareInr: acCalc.fareInr + tollAddon,
      nonAcFareInr: nonAcCalc.fareInr + tollAddon,
      perKmAcInr: acCalc.perKmRateInr,
      perKmNonAcInr: nonAcCalc.perKmRateInr,
      highlightTag: hl.tag,
      comfortNote: hl.note,
      tollAnalysis
    });
  }

  // Sort active cars: closest matching seat tier first, then lowest fare
  activeOffers.sort((a, b) => {
    const aSeatDiff = a.vehicle.seatCapacity - params.passengerCount;
    const bSeatDiff = b.vehicle.seatCapacity - params.passengerCount;
    if (aSeatDiff !== bSeatDiff) return aSeatDiff - bSeatDiff;
    return a.acFareInr - b.acFareInr;
  });

  return {
    activeOffers,
    inactiveVehicles,
    duration,
    window
  };
}

export async function reverseGeocodeNominatim(
  latitude: number,
  longitude: number
): Promise<string> {
  const fallback = nearestLandmarkName(latitude, longitude);
  if (typeof fetch === 'undefined') {
    return `${fallback.locationName}, Dindigul`;
  }
  const controller = new AbortController();
  const timer = window.setTimeout(() => controller.abort(), 5500);
  try {
    const url = `https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${encodeURIComponent(
      latitude.toFixed(6)
    )}&lon=${encodeURIComponent(longitude.toFixed(6))}&zoom=16&addressdetails=1`;
    const res = await fetch(url, {
      signal: controller.signal,
      headers: { Accept: 'application/json' }
    });
    if (!res.ok) return `${fallback.locationName}, Dindigul`;
    const data = (await res.json()) as {
      name?: string;
      display_name?: string;
      address?: {
        road?: string;
        suburb?: string;
        neighbourhood?: string;
        town?: string;
        city?: string;
        county?: string;
      };
    };
    const addr = data.address;
    const parts = [
      data.name || addr?.road || addr?.neighbourhood,
      addr?.suburb || addr?.town || addr?.city || addr?.county
    ].filter((s): s is string => Boolean(s && s.trim().length > 0));
    if (parts.length > 0) {
      return parts.slice(0, 2).join(', ');
    }
    if (data.display_name) {
      return data.display_name.split(',').slice(0, 2).join(',').trim();
    }
    return `${fallback.locationName}, Dindigul`;
  } catch {
    return `${fallback.locationName}, Dindigul`;
  } finally {
    window.clearTimeout(timer);
  }
}

export function buildBookingWizardNotes(params: {
  routeMode: TripRouteMode;
  acVariant: AcVariant;
  durationMinutes: number;
  selectedModel: string;
  otpVerified: boolean;
  paymentTag?: string;
  extraNotes?: string;
}): string {
  const tag = `[${params.routeMode}|${params.acVariant}|DUR:${Math.round(
    params.durationMinutes
  )}m|OTP:${params.otpVerified ? 'OK' : 'PEND'}|${params.selectedModel.slice(0, 26)}]`;
  const pay = params.paymentTag?.trim() ? ` ${params.paymentTag.trim()}` : '';
  const extra = params.extraNotes?.trim() ? ` ${params.extraNotes.trim()}` : '';
  return `${tag}${pay}${extra}`.slice(0, 295);
}
