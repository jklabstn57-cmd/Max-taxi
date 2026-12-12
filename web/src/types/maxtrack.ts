export type TripType = 'LOCAL' | 'OUTSTATION' | 'AIRPORT';
export type VehicleSeatCategory = 'SEATER_4' | 'SEATER_7' | 'SEATER_12_PLUS';
export type BookingStatus = 'PENDING' | 'ASSIGNED' | 'ACTIVE' | 'COMPLETED' | 'CANCELLED';
export type FleetCategory = 'SEDAN' | 'SUV_INNOVA' | 'TEMPO_TRAVELLER';
export type FleetTier = 'OWN' | 'PARTNER' | 'INDEPENDENT';
export type VehicleAvailability = 'AVAILABLE' | 'ON_TRIP' | 'MAINTENANCE' | 'OFFLINE';
export type UserRole = 'CUSTOMER' | 'DRIVER' | 'MANAGER' | 'OWNER';

export const USER_ROLE_DOC_ID: Record<UserRole, string> = {
  CUSTOMER: 'profile_customer',
  DRIVER: 'profile_driver',
  MANAGER: 'profile_manager',
  OWNER: 'profile_owner'
};

export const SEAT_CATEGORY_META: Record<
  VehicleSeatCategory,
  { displayName: string; fleetLabel: string; maxSeats: number; fleetCategory: FleetCategory }
> = {
  SEATER_4: {
    displayName: '4 Seater',
    fleetLabel: 'Sedan (Dzire / Etios)',
    maxSeats: 4,
    fleetCategory: 'SEDAN'
  },
  SEATER_7: {
    displayName: '7 Seater',
    fleetLabel: 'SUV / Innova Crysta',
    maxSeats: 7,
    fleetCategory: 'SUV_INNOVA'
  },
  SEATER_12_PLUS: {
    displayName: '12+ Seater',
    fleetLabel: 'Tempo Traveller',
    maxSeats: 16,
    fleetCategory: 'TEMPO_TRAVELLER'
  }
};

export interface Booking {
  id: string;
  workspaceId: string;
  bookingRef: string;
  customerName: string;
  customerMobile: string;
  pickupLocation: string;
  dropLocation: string;
  tripType: TripType;
  journeyDate: string;
  journeyDateEpochDay: number;
  pickupTime: string;
  passengerCount: number;
  vehicleCategory: VehicleSeatCategory;
  status: BookingStatus;
  assignedVehicleId: string;
  assignedVehicleReg: string;
  assignedDriverName: string;
  assignedDriverMobile: string;
  estimatedDistanceKm: number;
  estimatedFareInr: number;
  finalFareInr: number;
  etaMinutes: number;
  progressPercent: number;
  notes: string;
  createdAtMillis?: number;
  updatedAtMillis?: number;
}

export interface FleetVehicle {
  id: string;
  workspaceId: string;
  regNumber: string;
  modelName: string;
  category: FleetCategory;
  fleetTier: FleetTier;
  seatCapacity: number;
  driverName: string;
  driverMobile: string;
  driverLicense: string;
  availabilityStatus: VehicleAvailability;
  onDuty: boolean;
  currentTripRef: string;
  currentLocationName: string;
  latitude: number;
  longitude: number;
  speedKmh: number;
  routeName: string;
  gpsActive: boolean;
  gpsLastUpdatedMillis: number;
  insuranceExpiry: string;
  permitExpiry: string;
  fitnessExpiry: string;
  nextServiceDue: string;
  serviceAlert: boolean;
  totalTripsCount: number;
  totalRevenueInr: number;
}

export interface TariffPlan {
  id: string;
  workspaceId: string;
  category: VehicleSeatCategory;
  title: string;
  subtitle: string;
  baseFareInr: number;
  baseKmIncluded: number;
  perKmRateInr: number;
  outstationPerKmInr: number;
  driverBattaInr: number;
  waitingChargePerHourInr: number;
  airportFlatFareInr: number;
}

export interface UserProfileRecord {
  id: string;
  workspaceId: string;
  role: UserRole;
  fullName: string;
  phone: string;
  email: string;
  addressOrBranch: string;
  badgeOrLicense: string;
  assignedVehicleReg: string;
  photoUri: string;
  notes: string;
}

export interface FleetExpansionConfig {
  id: string;
  workspaceId: string;
  ownFleetEnabled: boolean;
  partnerFleetEnabled: boolean;
  independentFleetEnabled: boolean;
  unlimitedBookingsEnabled: boolean;
}

export interface FleetSummaryMetrics {
  totalVehicles: number;
  availableVehicles: number;
  vehiclesOnTrip: number;
  driversOnDuty: number;
  pendingBookings: number;
  activeTrips: number;
  completedTrips: number;
  serviceAlerts: number;
  totalFleetRevenueInr: number;
  todayTripsRevenueInr: number;
}

export type ValidationResult =
  | { valid: true }
  | { valid: false; code: string; message: string };

export function currentEpochDay(nowMillis: number = Date.now()): number {
  const local = new Date(nowMillis);
  const utcMidnight = Date.UTC(local.getFullYear(), local.getMonth(), local.getDate());
  return Math.floor(utcMidnight / 86_400_000);
}

export function isoDateToEpochDay(isoDate: string): number {
  const parts = isoDate.split('-').map(Number);
  if (parts.length !== 3 || parts.some((n) => Number.isNaN(n))) {
    return currentEpochDay();
  }
  return Math.floor(Date.UTC(parts[0], parts[1] - 1, parts[2]) / 86_400_000);
}

export function formatIsoDateDisplay(isoDate: string): string {
  const parts = isoDate.split('-').map(Number);
  if (parts.length !== 3 || parts.some((n) => Number.isNaN(n))) return isoDate;
  const date = new Date(Date.UTC(parts[0], parts[1] - 1, parts[2]));
  return date.toLocaleDateString('en-GB', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    timeZone: 'UTC'
  });
}

export function todayIsoDate(): string {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, '0');
  const d = String(now.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function effectiveFareInr(booking: Booking): number {
  return booking.finalFareInr > 0 ? booking.finalFareInr : booking.estimatedFareInr;
}

export function formatInr(amount: number): string {
  return `₹${Math.round(amount).toLocaleString('en-IN')}`;
}

const INDIAN_PHONE_REGEX = /^(\+91|91|0)?[6-9][0-9]{9}$/;

export function normalizePhoneDigits(raw: string): string {
  return raw.replace(/[\s\-()]/g, '');
}

export function canonicalMobileKey(raw: string): string {
  const digits = raw.replace(/\D/g, '');
  return digits.length > 10 ? digits.slice(-10) : digits;
}

export function isValidIndianMobile(raw: string): boolean {
  return INDIAN_PHONE_REGEX.test(normalizePhoneDigits(raw));
}

export function validateBookingInput(params: {
  customerName: string;
  customerMobile: string;
  pickupLocation: string;
  dropLocation: string;
  journeyDateEpochDay: number;
  todayEpochDay: number;
  pickupTime: string;
  passengerCount: number;
  existingBookings: Booking[];
}): ValidationResult {
  const name = params.customerName.trim();
  const pickup = params.pickupLocation.trim();
  const drop = params.dropLocation.trim();
  const normalizedMobile = normalizePhoneDigits(params.customerMobile);
  const canonicalMobile = canonicalMobileKey(params.customerMobile);

  if (name.length < 2) {
    return {
      valid: false,
      code: 'NAME_REQUIRED',
      message: 'Please enter customer name (at least 2 characters).'
    };
  }
  if (!isValidIndianMobile(normalizedMobile)) {
    return {
      valid: false,
      code: 'INVALID_MOBILE',
      message: 'Please enter a valid 10-digit Indian mobile number.'
    };
  }
  if (pickup.length < 2) {
    return {
      valid: false,
      code: 'PICKUP_REQUIRED',
      message: 'Please enter a valid pickup location.'
    };
  }
  if (drop.length < 2) {
    return {
      valid: false,
      code: 'DROP_REQUIRED',
      message: 'Please enter a valid drop location.'
    };
  }
  if (pickup.toLowerCase() === drop.toLowerCase()) {
    return {
      valid: false,
      code: 'SAME_PICKUP_DROP',
      message: 'Pickup and drop locations cannot be identical.'
    };
  }
  if (params.journeyDateEpochDay < params.todayEpochDay) {
    return {
      valid: false,
      code: 'PAST_DATE',
      message: 'Journey date cannot be in the past.'
    };
  }
  if (params.passengerCount < 1 || params.passengerCount > 24) {
    return {
      valid: false,
      code: 'INVALID_PAX',
      message: 'Passenger count must be between 1 and 24.'
    };
  }

  const duplicate = params.existingBookings.some((b) => {
    const active = b.status === 'PENDING' || b.status === 'ASSIGNED' || b.status === 'ACTIVE';
    return (
      active &&
      canonicalMobileKey(b.customerMobile) === canonicalMobile &&
      b.pickupLocation.trim().toLowerCase() === pickup.toLowerCase() &&
      b.dropLocation.trim().toLowerCase() === drop.toLowerCase() &&
      b.journeyDateEpochDay === params.journeyDateEpochDay &&
      b.pickupTime.trim().toLowerCase() === params.pickupTime.trim().toLowerCase()
    );
  });

  if (duplicate) {
    return {
      valid: false,
      code: 'DUPLICATE_BOOKING',
      message: 'Duplicate booking detected for the same route, customer, and time.'
    };
  }

  return { valid: true };
}

export function validateVehicleAssignment(
  booking: Booking,
  vehicle: FleetVehicle,
  expansionConfig: FleetExpansionConfig
): ValidationResult {
  if (booking.status !== 'PENDING' && booking.status !== 'ASSIGNED') {
    return {
      valid: false,
      code: 'INVALID_BOOKING_STATE',
      message: `Cannot assign vehicle to a ${booking.status} booking.`
    };
  }
  const tierEnabled =
    vehicle.fleetTier === 'OWN'
      ? expansionConfig.ownFleetEnabled
      : vehicle.fleetTier === 'PARTNER'
        ? expansionConfig.partnerFleetEnabled
        : expansionConfig.independentFleetEnabled;

  if (!tierEnabled) {
    return {
      valid: false,
      code: 'FLEET_TIER_DISABLED',
      message: `${vehicle.fleetTier} fleet tier is currently disabled in Fleet Expansion.`
    };
  }
  if (!vehicle.onDuty) {
    return {
      valid: false,
      code: 'DRIVER_OFF_DUTY',
      message: `Driver ${vehicle.driverName} is currently OFF DUTY.`
    };
  }
  if (vehicle.availabilityStatus !== 'AVAILABLE') {
    return {
      valid: false,
      code: 'VEHICLE_UNAVAILABLE',
      message: `Vehicle ${vehicle.regNumber} is currently ${vehicle.availabilityStatus}.`
    };
  }
  return { valid: true };
}

export function validateStatusTransition(
  booking: Booking,
  targetStatus: BookingStatus
): ValidationResult {
  if (booking.status === 'COMPLETED' || booking.status === 'CANCELLED') {
    return {
      valid: false,
      code: 'TERMINAL_STATE',
      message: `Trip is already ${booking.status} and cannot be modified.`
    };
  }
  switch (targetStatus) {
    case 'ASSIGNED':
      return booking.status === 'PENDING' || booking.status === 'ASSIGNED'
        ? { valid: true }
        : { valid: false, code: 'INVALID_TRANSITION', message: `Cannot assign vehicle from ${booking.status}.` };
    case 'ACTIVE':
      return (booking.status === 'ASSIGNED' || booking.status === 'ACTIVE') && booking.assignedVehicleId.trim().length > 0
        ? { valid: true }
        : { valid: false, code: 'UNASSIGNED_TRIP', message: 'Assign a cab and driver before starting the trip.' };
    case 'COMPLETED':
      return booking.status === 'ACTIVE'
        ? { valid: true }
        : { valid: false, code: 'NOT_ACTIVE', message: 'Only an active on-trip booking can be completed.' };
    case 'CANCELLED':
      return { valid: true };
    case 'PENDING':
      return { valid: false, code: 'INVALID_TRANSITION', message: 'Cannot revert trip back to Pending.' };
  }
}

export interface DindigulLocationPreset {
  name: string;
  areaTag: string;
  distanceFromCenterKm: number;
  defaultTripType: TripType;
  latitude: number;
  longitude: number;
}

export const DINDIGUL_CENTER = { lat: 10.3673, lng: 77.9803 };

export const DINDIGUL_PRESETS: DindigulLocationPreset[] = [
  { name: 'Dindigul Bus Stand', areaTag: 'Town Center', distanceFromCenterKm: 1.0, defaultTripType: 'LOCAL', latitude: 10.3624, longitude: 77.9752 },
  { name: 'Dindigul Railway Junction', areaTag: 'Station Road', distanceFromCenterKm: 2.5, defaultTripType: 'LOCAL', latitude: 10.3549, longitude: 77.9835 },
  { name: 'Dindigul Rockfort', areaTag: 'Malaikottai', distanceFromCenterKm: 2.0, defaultTripType: 'LOCAL', latitude: 10.3608, longitude: 77.9616 },
  { name: 'Gandhigram University', areaTag: 'NH 44 South', distanceFromCenterKm: 11.5, defaultTripType: 'LOCAL', latitude: 10.2785, longitude: 77.9345 },
  { name: 'PSNA Engineering College', areaTag: 'Kothandaraman Nagar', distanceFromCenterKm: 12.0, defaultTripType: 'LOCAL', latitude: 10.422, longitude: 77.902 },
  { name: 'Dindigul Collectorate', areaTag: 'Velunatchiyar Complex', distanceFromCenterKm: 4.8, defaultTripType: 'LOCAL', latitude: 10.3471, longitude: 77.9598 },
  { name: 'Palani Murugan Temple', areaTag: 'SH 35 West', distanceFromCenterKm: 58.0, defaultTripType: 'OUTSTATION', latitude: 10.4494, longitude: 77.5209 },
  { name: 'Kodaikanal Hill Station', areaTag: 'Ghat Road', distanceFromCenterKm: 96.0, defaultTripType: 'OUTSTATION', latitude: 10.2381, longitude: 77.4892 },
  { name: 'Oddanchatram Market', areaTag: 'Palani Highway', distanceFromCenterKm: 31.0, defaultTripType: 'OUTSTATION', latitude: 10.4839, longitude: 77.7524 },
  { name: 'Batlagundu Town', areaTag: 'Kodai Junction', distanceFromCenterKm: 38.0, defaultTripType: 'OUTSTATION', latitude: 10.1636, longitude: 77.7595 },
  { name: 'Madurai Airport (IXM)', areaTag: 'NH 44 Express', distanceFromCenterKm: 76.0, defaultTripType: 'AIRPORT', latitude: 9.8345, longitude: 78.0934 },
  { name: 'Trichy Airport (TRZ)', areaTag: 'NH 83 Highway', distanceFromCenterKm: 104.0, defaultTripType: 'AIRPORT', latitude: 10.7654, longitude: 78.7097 }
];

export function estimateDistanceKm(pickup: string, drop: string, tripType: TripType): number {
  const p = DINDIGUL_PRESETS.find((it) => pickup.toLowerCase().includes(it.name.toLowerCase()));
  const d = DINDIGUL_PRESETS.find((it) => drop.toLowerCase().includes(it.name.toLowerCase()));
  if (tripType === 'AIRPORT') {
    return drop.toLowerCase().includes('trichy') || pickup.toLowerCase().includes('trichy') ? 104 : 76;
  }
  if (p && d) {
    const raw = Math.abs(p.distanceFromCenterKm - d.distanceFromCenterKm);
    return raw < 4 ? 6.5 : raw + 3.5;
  }
  if (d) return Math.max(6, d.distanceFromCenterKm);
  if (p && tripType === 'OUTSTATION') return 65;
  if (tripType === 'OUTSTATION') return 80;
  return 9;
}

export function calculateEstimatedFare(
  tripType: TripType,
  distanceKm: number,
  tariff?: TariffPlan
): number {
  const baseFare = tariff?.baseFareInr ?? 250;
  const baseKm = tariff?.baseKmIncluded ?? 5;
  const localRate = tariff?.perKmRateInr ?? 16;
  const outstationRate = tariff?.outstationPerKmInr ?? 14;
  const batta = tariff?.driverBattaInr ?? 400;
  const airportFlat = tariff?.airportFlatFareInr ?? 1650;

  if (tripType === 'AIRPORT') {
    return distanceKm > 90
      ? Math.round(airportFlat + (distanceKm - 76) * outstationRate)
      : airportFlat;
  }
  if (tripType === 'OUTSTATION') {
    const billedKm = Math.max(60, distanceKm);
    return Math.round(billedKm * outstationRate) + batta;
  }
  const extraKm = Math.max(0, distanceKm - baseKm);
  return baseFare + Math.round(extraKm * localRate);
}

export function nearestLandmarkName(lat: number, lng: number): { locationName: string; routeName: string } {
  let best = DINDIGUL_PRESETS[0];
  let bestDist = Number.POSITIVE_INFINITY;
  for (const preset of DINDIGUL_PRESETS) {
    const dLat = preset.latitude - lat;
    const dLng = preset.longitude - lng;
    const d = dLat * dLat + dLng * dLng;
    if (d < bestDist) {
      bestDist = d;
      best = preset;
    }
  }
  return { locationName: best.name, routeName: best.areaTag };
}

export function computeFleetSummary(
  vehicles: FleetVehicle[],
  bookings: Booking[]
): FleetSummaryMetrics {
  return {
    totalVehicles: vehicles.length,
    availableVehicles: vehicles.filter((v) => v.availabilityStatus === 'AVAILABLE').length,
    vehiclesOnTrip: vehicles.filter((v) => v.availabilityStatus === 'ON_TRIP').length,
    driversOnDuty: vehicles.filter((v) => v.onDuty).length,
    pendingBookings: bookings.filter((b) => b.status === 'PENDING').length,
    activeTrips: bookings.filter((b) => b.status === 'ACTIVE').length,
    completedTrips: bookings.filter((b) => b.status === 'COMPLETED').length,
    serviceAlerts: vehicles.filter((v) => v.serviceAlert || v.availabilityStatus === 'MAINTENANCE').length,
    totalFleetRevenueInr: vehicles.reduce((acc, v) => acc + (v.totalRevenueInr || 0), 0),
    todayTripsRevenueInr: bookings
      .filter((b) => b.status === 'COMPLETED')
      .reduce((acc, b) => acc + effectiveFareInr(b), 0)
  };
}
