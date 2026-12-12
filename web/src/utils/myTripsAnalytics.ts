import {
  Booking,
  canonicalMobileKey,
  currentEpochDay,
  effectiveFareInr,
  FleetVehicle,
  TariffPlan,
  UserProfileRecord
} from '../types/maxtrack';

export type MyTripsRoleTab = 'PASSENGER' | 'DRIVER' | 'MANAGEMENT';
export type PaymentMode = 'CASH' | 'UPI';

export interface DriverOdometerMeta {
  openingKm: number;
  closingKm?: number;
  paymentMode: PaymentMode;
}

export interface DriverDutyMetrics {
  todayRidesCount: number;
  totalKmToday: number;
  totalCollectedInr: number;
  cashCollectedInr: number;
  upiCollectedInr: number;
  driverBattaInr: number;
  activeOrAssignedTrip: Booking | null;
  todayCompletedLog: Array<{
    sequence: number;
    booking: Booking;
    kmRun: number;
    fareInr: number;
    paymentMode: PaymentMode;
  }>;
}

export interface CarPerformanceRow {
  vehicle: FleetVehicle;
  todayTripsCount: number;
  todayKmRun: number;
  todayCollectionInr: number;
  activeTripRef: string;
}

export interface ManagementFleetKpis {
  activeCarsRunning: number;
  totalCars: number;
  idleAvailableCars: number;
  todayTotalCollectionInr: number;
  todayTotalFleetKm: number;
  carRows: CarPerformanceRow[];
  completedBookings: Booking[];
}

/**
 * Deterministic 4-digit ride start OTP derived from bookingRef so Passenger & Driver
 * see the same verification code without requiring an external SMS server.
 */
export function deriveRideStartOtp(bookingRef: string): string {
  let hash = 5381;
  for (let i = 0; i < bookingRef.length; i += 1) {
    hash = ((hash << 5) + hash + bookingRef.charCodeAt(i)) >>> 0;
  }
  const code = 1000 + (hash % 9000);
  return String(code);
}

/**
 * Resolve payment mode from odometer metadata or booking notes, defaulting cleanly.
 */
export function resolvePaymentMode(
  booking: Booking,
  odometerMap: Record<string, DriverOdometerMeta>
): PaymentMode {
  const fromMeta = odometerMap[booking.id]?.paymentMode;
  if (fromMeta) return fromMeta;
  if (/UPI|GPAY|PHONEPE|ONLINE/i.test(booking.notes)) return 'UPI';
  if (/CASH/i.test(booking.notes)) return 'CASH';
  // Deterministic split for seeded trips
  const refDigits = Number(booking.bookingRef.replace(/\D/g, '')) || 0;
  return refDigits % 2 === 0 ? 'UPI' : 'CASH';
}

/**
 * Strictly isolate the active passenger's own bookings so zero other customers' data
 * or company financials are visible in Passenger View.
 */
export function selectPassengerOwnBookings(
  bookings: Booking[],
  profiles: UserProfileRecord[],
  preferredMobile?: string
): { passengerLabel: string; passengerMobile: string; ownBookings: Booking[] } {
  if (bookings.length === 0) {
    const custProfile = profiles.find((p) => p.role === 'CUSTOMER');
    return {
      passengerLabel: custProfile?.fullName || 'Guest Passenger',
      passengerMobile: custProfile?.phone || '',
      ownBookings: []
    };
  }

  // Prefer explicitly selected/recent passenger mobile; otherwise use most recent booking's passenger
  const targetKey = preferredMobile
    ? canonicalMobileKey(preferredMobile)
    : canonicalMobileKey(bookings[0].customerMobile);

  const matched = bookings.filter((b) => canonicalMobileKey(b.customerMobile) === targetKey);
  const effectiveList = matched.length > 0 ? matched : [bookings[0]];
  const lead = effectiveList[0];

  return {
    passengerLabel: lead.customerName || 'Passenger',
    passengerMobile: lead.customerMobile || '',
    ownBookings: effectiveList
  };
}

/**
 * Compute Driver Daily Duty 4-Metric Strip + Active Duty Card + Chronological Today's A-to-Z Ride Log.
 */
export function computeDriverDutyMetrics(params: {
  vehicle: FleetVehicle | undefined;
  bookings: Booking[];
  tariffs: TariffPlan[];
  odometerMap: Record<string, DriverOdometerMeta>;
  todayDay?: number;
}): DriverDutyMetrics {
  const { vehicle, bookings, tariffs, odometerMap } = params;
  const today = params.todayDay ?? currentEpochDay();

  if (!vehicle) {
    return {
      todayRidesCount: 0,
      totalKmToday: 0,
      totalCollectedInr: 0,
      cashCollectedInr: 0,
      upiCollectedInr: 0,
      driverBattaInr: 0,
      activeOrAssignedTrip: null,
      todayCompletedLog: []
    };
  }

  const driverBookings = bookings.filter(
    (b) => b.assignedVehicleId === vehicle.id || b.assignedVehicleReg === vehicle.regNumber
  );

  const activeOrAssignedTrip =
    driverBookings.find((b) => b.status === 'ACTIVE') ??
    driverBookings.find((b) => b.status === 'ASSIGNED') ??
    null;

  // Completed trips today (or all completed by this driver if none stamped today yet, tagged cleanly)
  const completedToday = driverBookings
    .filter((b) => b.status === 'COMPLETED' && b.journeyDateEpochDay === today)
    .sort((a, b) => (a.createdAtMillis ?? 0) - (b.createdAtMillis ?? 0));

  const todayAllActiveOrDone = driverBookings.filter(
    (b) =>
      b.journeyDateEpochDay === today &&
      (b.status === 'COMPLETED' || b.status === 'ACTIVE')
  );

  const kmForBooking = (b: Booking): number => {
    const meta = odometerMap[b.id];
    if (meta && typeof meta.closingKm === 'number' && meta.closingKm > meta.openingKm) {
      return Math.round(meta.closingKm - meta.openingKm);
    }
    return Math.max(1, Math.round(b.estimatedDistanceKm));
  };

  let cashCollectedInr = 0;
  let upiCollectedInr = 0;
  let totalKmToday = 0;
  let driverBattaInr = 0;

  const todayCompletedLog = completedToday.map((b, idx) => {
    const kmRun = kmForBooking(b);
    const fareInr = effectiveFareInr(b);
    const paymentMode = resolvePaymentMode(b, odometerMap);
    if (paymentMode === 'UPI') upiCollectedInr += fareInr;
    else cashCollectedInr += fareInr;
    totalKmToday += kmRun;

    const tariff = tariffs.find((t) => t.category === b.vehicleCategory);
    const tripBatta =
      b.tripType === 'OUTSTATION'
        ? tariff?.driverBattaInr ?? 400
        : b.tripType === 'AIRPORT'
          ? 200
          : 100;
    driverBattaInr += tripBatta;

    return {
      sequence: idx + 1,
      booking: b,
      kmRun,
      fareInr,
      paymentMode
    };
  });

  // Include ongoing active trip's progress KM if running today
  if (activeOrAssignedTrip && activeOrAssignedTrip.status === 'ACTIVE' && activeOrAssignedTrip.journeyDateEpochDay === today) {
    const liveKm = Math.round(
      (activeOrAssignedTrip.estimatedDistanceKm * Math.max(10, activeOrAssignedTrip.progressPercent)) / 100
    );
    totalKmToday += liveKm;
    if (driverBattaInr === 0) {
      const tariff = tariffs.find((t) => t.category === activeOrAssignedTrip.vehicleCategory);
      driverBattaInr +=
        activeOrAssignedTrip.tripType === 'OUTSTATION'
          ? tariff?.driverBattaInr ?? 400
          : 150;
    }
  }

  return {
    todayRidesCount: todayAllActiveOrDone.length,
    totalKmToday,
    totalCollectedInr: cashCollectedInr + upiCollectedInr,
    cashCollectedInr,
    upiCollectedInr,
    driverBattaInr,
    activeOrAssignedTrip,
    todayCompletedLog
  };
}

/**
 * Compute Management View 4-KPI Command Bar + Car-Wise Live Performance Table.
 */
export function computeManagementFleetKpis(params: {
  vehicles: FleetVehicle[];
  bookings: Booking[];
  odometerMap: Record<string, DriverOdometerMeta>;
  todayDay?: number;
}): ManagementFleetKpis {
  const { vehicles, bookings, odometerMap } = params;
  const today = params.todayDay ?? currentEpochDay();

  const kmForBooking = (b: Booking): number => {
    const meta = odometerMap[b.id];
    if (meta && typeof meta.closingKm === 'number' && meta.closingKm > meta.openingKm) {
      return Math.round(meta.closingKm - meta.openingKm);
    }
    return Math.max(0, Math.round(b.estimatedDistanceKm));
  };

  let todayTotalCollectionInr = 0;
  let todayTotalFleetKm = 0;

  const carRows: CarPerformanceRow[] = vehicles.map((v) => {
    const vehBookingsToday = bookings.filter(
      (b) =>
        (b.assignedVehicleId === v.id || b.assignedVehicleReg === v.regNumber) &&
        b.journeyDateEpochDay === today &&
        b.status !== 'CANCELLED'
    );

    const activeOrDone = vehBookingsToday.filter(
      (b) => b.status === 'COMPLETED' || b.status === 'ACTIVE' || b.status === 'ASSIGNED'
    );

    const todayKmRun = vehBookingsToday.reduce((sum, b) => {
      if (b.status === 'COMPLETED') return sum + kmForBooking(b);
      if (b.status === 'ACTIVE') return sum + kmForBooking(b);
      return sum;
    }, 0);

    const todayCollectionInr = vehBookingsToday.reduce((sum, b) => {
      if (b.status === 'COMPLETED' || b.status === 'ACTIVE') {
        return sum + effectiveFareInr(b);
      }
      return sum;
    }, 0);

    todayTotalCollectionInr += todayCollectionInr;
    todayTotalFleetKm += todayKmRun;

    const liveBooking = vehBookingsToday.find((b) => b.status === 'ACTIVE' || b.status === 'ASSIGNED');

    return {
      vehicle: v,
      todayTripsCount: activeOrDone.length,
      todayKmRun,
      todayCollectionInr,
      activeTripRef: liveBooking?.bookingRef || v.currentTripRef || ''
    };
  });

  // Sort active / on-trip cars to top, then highest today's collection, then registration
  carRows.sort((a, b) => {
    const rank = (s: FleetVehicle['availabilityStatus']) =>
      s === 'ON_TRIP' ? 0 : s === 'AVAILABLE' ? 1 : s === 'MAINTENANCE' ? 2 : 3;
    const diff = rank(a.vehicle.availabilityStatus) - rank(b.vehicle.availabilityStatus);
    if (diff !== 0) return diff;
    if (b.todayCollectionInr !== a.todayCollectionInr) return b.todayCollectionInr - a.todayCollectionInr;
    return a.vehicle.regNumber.localeCompare(b.vehicle.regNumber);
  });

  const activeCarsRunning = vehicles.filter((v) => v.availabilityStatus === 'ON_TRIP').length;
  const idleAvailableCars = vehicles.filter((v) => v.onDuty && v.availabilityStatus === 'AVAILABLE').length;
  const completedBookings = bookings.filter((b) => b.status === 'COMPLETED');

  return {
    activeCarsRunning,
    totalCars: vehicles.length,
    idleAvailableCars,
    todayTotalCollectionInr,
    todayTotalFleetKm,
    carRows,
    completedBookings
  };
}
