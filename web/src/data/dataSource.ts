import {
  Booking,
  FleetCategory,
  FleetExpansionConfig,
  FleetTier,
  FleetVehicle,
  TariffPlan,
  TripType,
  UserProfileRecord,
  UserRole,
  VehicleAvailability,
  VehicleSeatCategory
} from '../types/maxtrack';

export type UnsubscribeFn = () => void;

export interface CreateBookingPayload {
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
  estimatedDistanceKm: number;
  estimatedFareInr: number;
  notes: string;
}

export interface AddVehiclePayload {
  regNumber: string;
  modelName: string;
  category: FleetCategory;
  fleetTier: FleetTier;
  seatCapacity: number;
  driverName: string;
  driverMobile: string;
  driverLicense: string;
  insuranceExpiry: string;
  permitExpiry: string;
  fitnessExpiry: string;
  nextServiceDue: string;
}

export interface UpdateVehicleDetailsPayload {
  modelName: string;
  category: FleetCategory;
  fleetTier: FleetTier;
  seatCapacity: number;
  driverName: string;
  driverMobile: string;
  driverLicense: string;
  availabilityStatus: VehicleAvailability;
}

export interface UpdateVehicleCompliancePayload {
  insuranceExpiry: string;
  permitExpiry: string;
  fitnessExpiry: string;
  nextServiceDue: string;
  serviceAlert: boolean;
  availabilityStatus: VehicleAvailability;
}

export interface SaveProfilePayload {
  docId?: string;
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

export interface UpdateTariffPayload {
  baseFareInr: number;
  baseKmIncluded: number;
  perKmRateInr: number;
  outstationPerKmInr: number;
  driverBattaInr: number;
  waitingChargePerHourInr: number;
  airportFlatFareInr: number;
  hillChargeInr?: number;
}

export interface MaxTrackDataSource {
  ensureSeedDataInitialized(): Promise<void>;
  subscribeBookings(onData: (list: Booking[]) => void, onError: (err: Error) => void): UnsubscribeFn;
  subscribeVehicles(onData: (list: FleetVehicle[]) => void, onError: (err: Error) => void): UnsubscribeFn;
  subscribeTariffs(onData: (list: TariffPlan[]) => void, onError: (err: Error) => void): UnsubscribeFn;
  subscribeProfiles(onData: (list: UserProfileRecord[]) => void, onError: (err: Error) => void): UnsubscribeFn;
  subscribeExpansionConfig(
    onData: (config: FleetExpansionConfig) => void,
    onError: (err: Error) => void
  ): UnsubscribeFn;

  createBooking(payload: CreateBookingPayload): Promise<string>;
  assignBookingToVehicle(
    booking: Booking,
    vehicle: FleetVehicle,
    expansionConfig: FleetExpansionConfig
  ): Promise<void>;
  startTrip(booking: Booking): Promise<void>;
  updateActiveTripProgress(booking: Booking, progressPercent: number, etaMinutes: number): Promise<void>;
  completeTrip(booking: Booking, vehicle: FleetVehicle | undefined, finalFareInr: number): Promise<void>;
  cancelBooking(booking: Booking, vehicle: FleetVehicle | undefined, reason: string): Promise<void>;

  toggleVehicleDuty(vehicle: FleetVehicle, onDuty: boolean): Promise<void>;
  addVehicle(payload: AddVehiclePayload): Promise<string>;
  updateVehicleDetails(vehicle: FleetVehicle, payload: UpdateVehicleDetailsPayload): Promise<void>;
  updateVehicleCompliance(vehicle: FleetVehicle, payload: UpdateVehicleCompliancePayload): Promise<void>;
  updateVehicleGps(params: {
    vehicleId: string;
    latitude: number;
    longitude: number;
    speedKmh: number;
    locationName: string;
    routeName: string;
    gpsTimestampMillis: number;
  }): Promise<void>;
  markVehicleGpsInactive(vehicleId: string): Promise<void>;

  updateTariffPlan(tariff: TariffPlan, rates: UpdateTariffPayload): Promise<void>;

  saveUserProfile(payload: SaveProfilePayload): Promise<void>;
  updateFleetExpansionConfig(config: {
    ownFleetEnabled: boolean;
    partnerFleetEnabled: boolean;
    independentFleetEnabled: boolean;
    unlimitedBookingsEnabled: boolean;
  }): Promise<void>;
}
