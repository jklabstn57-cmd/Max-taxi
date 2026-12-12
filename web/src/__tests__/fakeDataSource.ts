import {
  AddVehiclePayload,
  CreateBookingPayload,
  MaxTrackDataSource,
  SaveProfilePayload,
  UnsubscribeFn,
  UpdateVehicleCompliancePayload,
  UpdateVehicleDetailsPayload
} from '../data/dataSource';
import {
  defaultExpansionConfigObject,
  defaultProfileListObjects,
  defaultTariffListObjects,
  defaultVehicleListObjects,
  PHASE1_TRIAL_WORKSPACE_ID
} from '../data/seedData';
import {
  Booking,
  DINDIGUL_CENTER,
  FleetExpansionConfig,
  FleetVehicle,
  TariffPlan,
  UserProfileRecord,
  USER_ROLE_DOC_ID,
  validateStatusTransition,
  validateVehicleAssignment
} from '../types/maxtrack';
import { encodeHillChargeInSubtitle } from '../utils/tourAndTariffEngine';

export class FakeMaxTrackDataSource implements MaxTrackDataSource {
  bookings: Booking[] = [];
  vehicles: FleetVehicle[] = defaultVehicleListObjects(PHASE1_TRIAL_WORKSPACE_ID);
  tariffs: TariffPlan[] = defaultTariffListObjects(PHASE1_TRIAL_WORKSPACE_ID);
  profiles: UserProfileRecord[] = defaultProfileListObjects(PHASE1_TRIAL_WORKSPACE_ID);
  expansion: FleetExpansionConfig = defaultExpansionConfigObject(PHASE1_TRIAL_WORKSPACE_ID);

  private bookingListeners = new Set<(list: Booking[]) => void>();
  private vehicleListeners = new Set<(list: FleetVehicle[]) => void>();
  private tariffListeners = new Set<(list: TariffPlan[]) => void>();
  private profileListeners = new Set<(list: UserProfileRecord[]) => void>();
  private expansionListeners = new Set<(cfg: FleetExpansionConfig) => void>();
  private errorListeners = new Set<(err: Error) => void>();
  private seq = 1;

  emitSimulatedError(message: string) {
    this.errorListeners.forEach((fn) => fn(new Error(message)));
  }

  private notifyBookings() {
    const snap = [...this.bookings];
    this.bookingListeners.forEach((fn) => fn(snap));
  }

  private notifyVehicles() {
    const snap = [...this.vehicles];
    this.vehicleListeners.forEach((fn) => fn(snap));
  }

  private notifyTariffs() {
    const snap = [...this.tariffs];
    this.tariffListeners.forEach((fn) => fn(snap));
  }

  private notifyProfiles() {
    const snap = [...this.profiles];
    this.profileListeners.forEach((fn) => fn(snap));
  }

  private notifyExpansion() {
    const snap = { ...this.expansion };
    this.expansionListeners.forEach((fn) => fn(snap));
  }

  async ensureSeedDataInitialized(): Promise<void> {
    this.notifyBookings();
    this.notifyVehicles();
    this.notifyTariffs();
    this.notifyProfiles();
    this.notifyExpansion();
  }

  subscribeBookings(onData: (list: Booking[]) => void, onError: (err: Error) => void): UnsubscribeFn {
    this.bookingListeners.add(onData);
    this.errorListeners.add(onError);
    onData([...this.bookings]);
    return () => {
      this.bookingListeners.delete(onData);
      this.errorListeners.delete(onError);
    };
  }

  subscribeVehicles(onData: (list: FleetVehicle[]) => void, onError: (err: Error) => void): UnsubscribeFn {
    this.vehicleListeners.add(onData);
    this.errorListeners.add(onError);
    onData([...this.vehicles]);
    return () => {
      this.vehicleListeners.delete(onData);
      this.errorListeners.delete(onError);
    };
  }

  subscribeTariffs(onData: (list: TariffPlan[]) => void, onError: (err: Error) => void): UnsubscribeFn {
    this.tariffListeners.add(onData);
    this.errorListeners.add(onError);
    onData([...this.tariffs]);
    return () => {
      this.tariffListeners.delete(onData);
      this.errorListeners.delete(onError);
    };
  }

  subscribeProfiles(onData: (list: UserProfileRecord[]) => void, onError: (err: Error) => void): UnsubscribeFn {
    this.profileListeners.add(onData);
    this.errorListeners.add(onError);
    onData([...this.profiles]);
    return () => {
      this.profileListeners.delete(onData);
      this.errorListeners.delete(onError);
    };
  }

  subscribeExpansionConfig(onData: (cfg: FleetExpansionConfig) => void, onError: (err: Error) => void): UnsubscribeFn {
    this.expansionListeners.add(onData);
    this.errorListeners.add(onError);
    onData({ ...this.expansion });
    return () => {
      this.expansionListeners.delete(onData);
      this.errorListeners.delete(onError);
    };
  }

  async createBooking(payload: CreateBookingPayload): Promise<string> {
    const ref = `MT-DGL-${1000 + this.seq++}`;
    const next: Booking = {
      id: `bk_test_${this.seq}`,
      workspaceId: PHASE1_TRIAL_WORKSPACE_ID,
      bookingRef: ref,
      customerName: payload.customerName.trim(),
      customerMobile: payload.customerMobile.trim(),
      pickupLocation: payload.pickupLocation.trim(),
      dropLocation: payload.dropLocation.trim(),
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
      etaMinutes: 12,
      progressPercent: 0,
      notes: payload.notes
    };
    this.bookings = [next, ...this.bookings];
    this.notifyBookings();
    return ref;
  }

  async assignBookingToVehicle(
    booking: Booking,
    vehicle: FleetVehicle,
    expansionConfig: FleetExpansionConfig
  ): Promise<void> {
    const check = validateVehicleAssignment(booking, vehicle, expansionConfig);
    if (!check.valid) throw new Error(check.message);
    const prevVehId = booking.assignedVehicleId;
    this.bookings = this.bookings.map((b) =>
      b.id === booking.id || b.bookingRef === booking.bookingRef
        ? {
            ...b,
            status: 'ASSIGNED',
            assignedVehicleId: vehicle.id,
            assignedVehicleReg: vehicle.regNumber,
            assignedDriverName: vehicle.driverName,
            assignedDriverMobile: vehicle.driverMobile,
            etaMinutes: 10
          }
        : b
    );
    this.vehicles = this.vehicles.map((v) => {
      if (prevVehId && prevVehId !== vehicle.id && v.id === prevVehId) {
        return { ...v, availabilityStatus: v.onDuty ? 'AVAILABLE' : 'OFFLINE', currentTripRef: '' };
      }
      if (v.id === vehicle.id) {
        return { ...v, availabilityStatus: 'ON_TRIP', onDuty: true, currentTripRef: booking.bookingRef };
      }
      return v;
    });
    this.notifyBookings();
    this.notifyVehicles();
  }

  async startTrip(booking: Booking): Promise<void> {
    const check = validateStatusTransition(booking, 'ACTIVE');
    if (!check.valid) throw new Error(check.message);
    this.bookings = this.bookings.map((b) =>
      b.id === booking.id ? { ...b, status: 'ACTIVE', etaMinutes: 25, progressPercent: 15 } : b
    );
    this.notifyBookings();
  }

  async updateActiveTripProgress(booking: Booking, progressPercent: number, etaMinutes: number): Promise<void> {
    this.bookings = this.bookings.map((b) =>
      b.id === booking.id ? { ...b, progressPercent, etaMinutes } : b
    );
    this.notifyBookings();
  }

  async completeTrip(booking: Booking, vehicle: FleetVehicle | undefined, finalFareInr: number): Promise<void> {
    const check = validateStatusTransition(booking, 'COMPLETED');
    if (!check.valid) throw new Error(check.message);
    this.bookings = this.bookings.map((b) =>
      b.id === booking.id ? { ...b, status: 'COMPLETED', finalFareInr, etaMinutes: 0, progressPercent: 100 } : b
    );
    if (vehicle) {
      this.vehicles = this.vehicles.map((v) =>
        v.id === vehicle.id
          ? {
              ...v,
              availabilityStatus: 'AVAILABLE',
              currentTripRef: '',
              speedKmh: 0,
              totalTripsCount: v.totalTripsCount + 1,
              totalRevenueInr: v.totalRevenueInr + finalFareInr
            }
          : v
      );
    }
    this.notifyBookings();
    this.notifyVehicles();
  }

  async cancelBooking(booking: Booking, vehicle: FleetVehicle | undefined, reason: string): Promise<void> {
    const check = validateStatusTransition(booking, 'CANCELLED');
    if (!check.valid) throw new Error(check.message);
    this.bookings = this.bookings.map((b) =>
      b.id === booking.id ? { ...b, status: 'CANCELLED', etaMinutes: 0, notes: reason } : b
    );
    if (vehicle) {
      this.vehicles = this.vehicles.map((v) =>
        v.id === vehicle.id ? { ...v, availabilityStatus: 'AVAILABLE', currentTripRef: '' } : v
      );
    }
    this.notifyBookings();
    this.notifyVehicles();
  }

  async toggleVehicleDuty(vehicle: FleetVehicle, onDuty: boolean): Promise<void> {
    this.vehicles = this.vehicles.map((v) =>
      v.id === vehicle.id
        ? { ...v, onDuty, availabilityStatus: onDuty ? 'AVAILABLE' : 'OFFLINE', gpsActive: onDuty ? v.gpsActive : false }
        : v
    );
    this.notifyVehicles();
  }

  async addVehicle(payload: AddVehiclePayload): Promise<string> {
    const id = `veh_added_${this.seq++}`;
    this.vehicles = [
      ...this.vehicles,
      {
        id,
        workspaceId: PHASE1_TRIAL_WORKSPACE_ID,
        regNumber: payload.regNumber.toUpperCase(),
        modelName: payload.modelName,
        category: payload.category,
        fleetTier: payload.fleetTier,
        seatCapacity: payload.seatCapacity,
        driverName: payload.driverName,
        driverMobile: payload.driverMobile,
        driverLicense: payload.driverLicense,
        availabilityStatus: 'AVAILABLE',
        onDuty: true,
        currentTripRef: '',
        currentLocationName: 'Max Track Main Yard (Depot)',
        latitude: DINDIGUL_CENTER.lat,
        longitude: DINDIGUL_CENTER.lng,
        speedKmh: 0,
        routeName: 'Dindigul Central Hub',
        gpsActive: false,
        gpsLastUpdatedMillis: 0,
        insuranceExpiry: payload.insuranceExpiry,
        permitExpiry: payload.permitExpiry,
        fitnessExpiry: payload.fitnessExpiry,
        nextServiceDue: payload.nextServiceDue,
        serviceAlert: false,
        totalTripsCount: 0,
        totalRevenueInr: 0
      }
    ];
    this.notifyVehicles();
    return id;
  }

  async updateVehicleDetails(vehicle: FleetVehicle, payload: UpdateVehicleDetailsPayload): Promise<void> {
    this.vehicles = this.vehicles.map((v) => (v.id === vehicle.id ? { ...v, ...payload } : v));
    this.notifyVehicles();
  }

  async updateVehicleCompliance(vehicle: FleetVehicle, payload: UpdateVehicleCompliancePayload): Promise<void> {
    this.vehicles = this.vehicles.map((v) => (v.id === vehicle.id ? { ...v, ...payload } : v));
    this.notifyVehicles();
  }

  async updateVehicleGps(params: {
    vehicleId: string;
    latitude: number;
    longitude: number;
    speedKmh: number;
    locationName: string;
    routeName: string;
    gpsTimestampMillis: number;
  }): Promise<void> {
    this.vehicles = this.vehicles.map((v) =>
      v.id === params.vehicleId
        ? {
            ...v,
            latitude: params.latitude,
            longitude: params.longitude,
            speedKmh: params.speedKmh,
            currentLocationName: params.locationName,
            routeName: params.routeName,
            gpsActive: true,
            gpsLastUpdatedMillis: params.gpsTimestampMillis
          }
        : v
    );
    this.notifyVehicles();
  }

  async markVehicleGpsInactive(vehicleId: string): Promise<void> {
    this.vehicles = this.vehicles.map((v) =>
      v.id === vehicleId ? { ...v, gpsActive: false, speedKmh: 0 } : v
    );
    this.notifyVehicles();
  }

  async updateTariffPlan(
    tariff: TariffPlan,
    rates: {
      baseFareInr: number;
      baseKmIncluded: number;
      perKmRateInr: number;
      outstationPerKmInr: number;
      driverBattaInr: number;
      waitingChargePerHourInr: number;
      airportFlatFareInr: number;
      hillChargeInr?: number;
    }
  ): Promise<void> {
    this.tariffs = this.tariffs.map((t) =>
      t.id === tariff.id
        ? {
            ...t,
            baseFareInr: rates.baseFareInr,
            baseKmIncluded: rates.baseKmIncluded,
            perKmRateInr: rates.perKmRateInr,
            outstationPerKmInr: rates.outstationPerKmInr,
            driverBattaInr: rates.driverBattaInr,
            waitingChargePerHourInr: rates.waitingChargePerHourInr,
            airportFlatFareInr: rates.airportFlatFareInr,
            subtitle:
              typeof rates.hillChargeInr === 'number'
                ? encodeHillChargeInSubtitle(t.subtitle, rates.hillChargeInr)
                : t.subtitle
          }
        : t
    );
    this.notifyTariffs();
  }

  async saveUserProfile(payload: SaveProfilePayload): Promise<void> {
    const id = payload.docId?.trim() || USER_ROLE_DOC_ID[payload.role];
    const { docId: _ignored, ...rest } = payload;
    const exists = this.profiles.some((p) => p.id === id);
    if (exists) {
      this.profiles = this.profiles.map((p) => (p.id === id ? { ...p, ...rest } : p));
    } else {
      this.profiles = [...this.profiles, { id, workspaceId: PHASE1_TRIAL_WORKSPACE_ID, ...rest }];
    }
    this.notifyProfiles();
  }

  async updateFleetExpansionConfig(config: {
    ownFleetEnabled: boolean;
    partnerFleetEnabled: boolean;
    independentFleetEnabled: boolean;
    unlimitedBookingsEnabled: boolean;
  }): Promise<void> {
    this.expansion = { ...this.expansion, ...config };
    this.notifyExpansion();
  }
}
