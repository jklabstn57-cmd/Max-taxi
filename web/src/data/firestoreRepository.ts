import {
  collection,
  doc,
  Firestore,
  getDoc,
  getDocs,
  limit,
  onSnapshot,
  orderBy,
  query,
  serverTimestamp,
  setDoc,
  Timestamp,
  updateDoc,
  writeBatch
} from 'firebase/firestore';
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
import {
  AddVehiclePayload,
  CreateBookingPayload,
  MaxTrackDataSource,
  SaveProfilePayload,
  UnsubscribeFn,
  UpdateVehicleCompliancePayload,
  UpdateVehicleDetailsPayload
} from './dataSource';
import {
  buildDefaultExpansionPayload,
  buildDefaultProfilePayloads,
  buildDefaultTariffPayloads,
  buildDefaultVehiclePayloads,
  defaultExpansionConfigObject,
  PHASE1_TRIAL_WORKSPACE_ID
} from './seedData';
import { encodeHillChargeInSubtitle } from '../utils/tourAndTariffEngine';

function toMillis(ts: unknown): number | undefined {
  if (ts instanceof Timestamp) return ts.toMillis();
  return undefined;
}

function clampInt(val: number, min: number, max: number): number {
  const rounded = Math.round(Number.isFinite(val) ? val : min);
  return Math.max(min, Math.min(max, rounded));
}

function clampFloat(val: number, min: number, max: number): number {
  const safe = Number.isFinite(val) ? val : min;
  return Math.max(min, Math.min(max, safe));
}

export class FirestoreMaxTrackRepository implements MaxTrackDataSource {
  private readonly db: Firestore;
  private readonly workspaceId: string;

  constructor(db: Firestore, workspaceId: string = PHASE1_TRIAL_WORKSPACE_ID) {
    this.db = db;
    this.workspaceId = workspaceId;
  }

  private bookingsCol() {
    return collection(this.db, 'trial_workspaces', this.workspaceId, 'bookings');
  }

  private vehiclesCol() {
    return collection(this.db, 'trial_workspaces', this.workspaceId, 'vehicles');
  }

  private tariffsCol() {
    return collection(this.db, 'trial_workspaces', this.workspaceId, 'tariffs');
  }

  private profilesCol() {
    return collection(this.db, 'trial_workspaces', this.workspaceId, 'profiles');
  }

  private expansionDoc() {
    return doc(this.db, 'trial_workspaces', this.workspaceId, 'config', 'fleet_expansion');
  }

  async ensureSeedDataInitialized(): Promise<void> {
    // Operational reference data only (20 TN57 vehicles, 3 tariffs, 4 profiles, expansion config).
    // Never seeds fake demonstration bookings.
    const [vehiclesSnap, tariffsSnap, profilesSnap, configSnap] = await Promise.all([
      getDocs(query(this.vehiclesCol(), limit(1))),
      getDocs(query(this.tariffsCol(), limit(1))),
      getDocs(query(this.profilesCol(), limit(1))),
      getDoc(this.expansionDoc())
    ]);

    const batch = writeBatch(this.db);
    let hasWrites = false;

    if (tariffsSnap.empty) {
      for (const item of buildDefaultTariffPayloads(this.workspaceId)) {
        batch.set(doc(this.tariffsCol(), item.id), item.data);
        hasWrites = true;
      }
    }
    if (vehiclesSnap.empty) {
      for (const item of buildDefaultVehiclePayloads(this.workspaceId)) {
        batch.set(doc(this.vehiclesCol(), item.id), item.data);
        hasWrites = true;
      }
    }
    if (profilesSnap.empty) {
      for (const item of buildDefaultProfilePayloads(this.workspaceId)) {
        batch.set(doc(this.profilesCol(), item.id), item.data);
        hasWrites = true;
      }
    }
    if (!configSnap.exists()) {
      batch.set(this.expansionDoc(), buildDefaultExpansionPayload(this.workspaceId));
      hasWrites = true;
    }

    if (hasWrites) {
      await batch.commit();
    }
  }

  subscribeBookings(
    onData: (list: Booking[]) => void,
    onError: (err: Error) => void
  ): UnsubscribeFn {
    const q = query(this.bookingsCol(), orderBy('createdAt', 'desc'));
    return onSnapshot(
      q,
      (snap) => {
        const list: Booking[] = snap.docs.map((d) => {
          const data = d.data();
          return {
            id: d.id,
            workspaceId: String(data.workspaceId ?? this.workspaceId),
            bookingRef: String(data.bookingRef ?? ''),
            customerName: String(data.customerName ?? ''),
            customerMobile: String(data.customerMobile ?? ''),
            pickupLocation: String(data.pickupLocation ?? ''),
            dropLocation: String(data.dropLocation ?? ''),
            tripType: data.tripType ?? 'LOCAL',
            journeyDate: String(data.journeyDate ?? ''),
            journeyDateEpochDay: Number(data.journeyDateEpochDay ?? 0),
            pickupTime: String(data.pickupTime ?? ''),
            passengerCount: Number(data.passengerCount ?? 1),
            vehicleCategory: data.vehicleCategory ?? 'SEATER_4',
            status: data.status ?? 'PENDING',
            assignedVehicleId: String(data.assignedVehicleId ?? ''),
            assignedVehicleReg: String(data.assignedVehicleReg ?? ''),
            assignedDriverName: String(data.assignedDriverName ?? ''),
            assignedDriverMobile: String(data.assignedDriverMobile ?? ''),
            estimatedDistanceKm: Number(data.estimatedDistanceKm ?? 0),
            estimatedFareInr: Number(data.estimatedFareInr ?? 0),
            finalFareInr: Number(data.finalFareInr ?? 0),
            etaMinutes: Number(data.etaMinutes ?? 0),
            progressPercent: Number(data.progressPercent ?? 0),
            notes: String(data.notes ?? ''),
            createdAtMillis: toMillis(data.createdAt),
            updatedAtMillis: toMillis(data.updatedAt)
          };
        });
        onData(list);
      },
      (err) => onError(err)
    );
  }

  subscribeVehicles(
    onData: (list: FleetVehicle[]) => void,
    onError: (err: Error) => void
  ): UnsubscribeFn {
    const q = query(this.vehiclesCol(), orderBy('regNumber', 'asc'));
    return onSnapshot(
      q,
      (snap) => {
        const list: FleetVehicle[] = snap.docs.map((d) => {
          const data = d.data();
          return {
            id: d.id,
            workspaceId: String(data.workspaceId ?? this.workspaceId),
            regNumber: String(data.regNumber ?? ''),
            modelName: String(data.modelName ?? ''),
            category: data.category ?? 'SEDAN',
            fleetTier: data.fleetTier ?? 'OWN',
            seatCapacity: Number(data.seatCapacity ?? 4),
            driverName: String(data.driverName ?? ''),
            driverMobile: String(data.driverMobile ?? ''),
            driverLicense: String(data.driverLicense ?? ''),
            availabilityStatus: data.availabilityStatus ?? 'AVAILABLE',
            onDuty: Boolean(data.onDuty),
            currentTripRef: String(data.currentTripRef ?? ''),
            currentLocationName: String(data.currentLocationName ?? 'Dindigul'),
            latitude: Number(data.latitude ?? DINDIGUL_CENTER.lat),
            longitude: Number(data.longitude ?? DINDIGUL_CENTER.lng),
            speedKmh: Number(data.speedKmh ?? 0),
            routeName: String(data.routeName ?? ''),
            gpsActive: Boolean(data.gpsActive),
            gpsLastUpdatedMillis: Number(data.gpsLastUpdatedMillis ?? 0),
            insuranceExpiry: String(data.insuranceExpiry ?? ''),
            permitExpiry: String(data.permitExpiry ?? ''),
            fitnessExpiry: String(data.fitnessExpiry ?? ''),
            nextServiceDue: String(data.nextServiceDue ?? ''),
            serviceAlert: Boolean(data.serviceAlert),
            totalTripsCount: Number(data.totalTripsCount ?? 0),
            totalRevenueInr: Number(data.totalRevenueInr ?? 0)
          };
        });
        onData(list);
      },
      (err) => onError(err)
    );
  }

  subscribeTariffs(
    onData: (list: TariffPlan[]) => void,
    onError: (err: Error) => void
  ): UnsubscribeFn {
    const order: Record<string, number> = { SEATER_4: 0, SEATER_7: 1, SEATER_12_PLUS: 2 };
    return onSnapshot(
      this.tariffsCol(),
      (snap) => {
        const list: TariffPlan[] = snap.docs
          .map((d) => {
            const data = d.data();
            return {
              id: d.id,
              workspaceId: String(data.workspaceId ?? this.workspaceId),
              category: data.category ?? 'SEATER_4',
              title: String(data.title ?? ''),
              subtitle: String(data.subtitle ?? ''),
              baseFareInr: Number(data.baseFareInr ?? 0),
              baseKmIncluded: Number(data.baseKmIncluded ?? 0),
              perKmRateInr: Number(data.perKmRateInr ?? 0),
              outstationPerKmInr: Number(data.outstationPerKmInr ?? 0),
              driverBattaInr: Number(data.driverBattaInr ?? 0),
              waitingChargePerHourInr: Number(data.waitingChargePerHourInr ?? 0),
              airportFlatFareInr: Number(data.airportFlatFareInr ?? 0)
            };
          })
          .sort((a, b) => (order[a.category] ?? 9) - (order[b.category] ?? 9));
        onData(list);
      },
      (err) => onError(err)
    );
  }

  subscribeProfiles(
    onData: (list: UserProfileRecord[]) => void,
    onError: (err: Error) => void
  ): UnsubscribeFn {
    const order: Record<string, number> = { CUSTOMER: 0, DRIVER: 1, MANAGER: 2, OWNER: 3 };
    return onSnapshot(
      this.profilesCol(),
      (snap) => {
        const list: UserProfileRecord[] = snap.docs
          .map((d) => {
            const data = d.data();
            return {
              id: d.id,
              workspaceId: String(data.workspaceId ?? this.workspaceId),
              role: data.role ?? 'CUSTOMER',
              fullName: String(data.fullName ?? ''),
              phone: String(data.phone ?? ''),
              email: String(data.email ?? ''),
              addressOrBranch: String(data.addressOrBranch ?? ''),
              badgeOrLicense: String(data.badgeOrLicense ?? ''),
              assignedVehicleReg: String(data.assignedVehicleReg ?? ''),
              photoUri: String(data.photoUri ?? ''),
              notes: String(data.notes ?? '')
            };
          })
          .sort((a, b) => (order[a.role] ?? 9) - (order[b.role] ?? 9));
        onData(list);
      },
      (err) => onError(err)
    );
  }

  subscribeExpansionConfig(
    onData: (config: FleetExpansionConfig) => void,
    onError: (err: Error) => void
  ): UnsubscribeFn {
    return onSnapshot(
      this.expansionDoc(),
      (snap) => {
        if (!snap.exists()) {
          onData(defaultExpansionConfigObject(this.workspaceId));
          return;
        }
        const data = snap.data();
        onData({
          id: snap.id,
          workspaceId: String(data.workspaceId ?? this.workspaceId),
          ownFleetEnabled: Boolean(data.ownFleetEnabled ?? true),
          partnerFleetEnabled: Boolean(data.partnerFleetEnabled ?? false),
          independentFleetEnabled: Boolean(data.independentFleetEnabled ?? false),
          unlimitedBookingsEnabled: Boolean(data.unlimitedBookingsEnabled ?? true)
        });
      },
      (err) => onError(err)
    );
  }

  async createBooking(payload: CreateBookingPayload): Promise<string> {
    const suffix = Math.floor(1000 + Math.random() * 9000);
    const refCode = `MT-DGL-${suffix}`;
    const docId = `bk_${Date.now()}_${Math.floor(100 + Math.random() * 899)}`;
    await setDoc(doc(this.bookingsCol(), docId), {
      workspaceId: this.workspaceId,
      bookingRef: refCode,
      customerName: payload.customerName.trim().slice(0, 80),
      customerMobile: payload.customerMobile.trim().slice(0, 20),
      pickupLocation: payload.pickupLocation.trim().slice(0, 140),
      dropLocation: payload.dropLocation.trim().slice(0, 140),
      tripType: payload.tripType,
      journeyDate: payload.journeyDate.trim().slice(0, 32),
      journeyDateEpochDay: clampInt(payload.journeyDateEpochDay, 19000, 40000),
      pickupTime: payload.pickupTime.trim().slice(0, 24),
      passengerCount: clampInt(payload.passengerCount, 1, 24),
      vehicleCategory: payload.vehicleCategory,
      status: 'PENDING',
      assignedVehicleId: '',
      assignedVehicleReg: '',
      assignedDriverName: '',
      assignedDriverMobile: '',
      estimatedDistanceKm: clampFloat(payload.estimatedDistanceKm, 0, 5000),
      estimatedFareInr: clampInt(payload.estimatedFareInr, 0, 500000),
      finalFareInr: 0,
      etaMinutes: 12,
      progressPercent: 0,
      notes: payload.notes.trim().slice(0, 300),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    return refCode;
  }

  async assignBookingToVehicle(
    booking: Booking,
    vehicle: FleetVehicle,
    expansionConfig: FleetExpansionConfig
  ): Promise<void> {
    const check = validateVehicleAssignment(booking, vehicle, expansionConfig);
    if (!check.valid) throw new Error(check.message);

    const batch = writeBatch(this.db);
    if (booking.assignedVehicleId && booking.assignedVehicleId !== vehicle.id) {
      batch.update(doc(this.vehiclesCol(), booking.assignedVehicleId), {
        availabilityStatus: 'AVAILABLE',
        currentTripRef: '',
        speedKmh: 0,
        updatedAt: serverTimestamp()
      });
    }
    batch.update(doc(this.bookingsCol(), booking.id), {
      status: 'ASSIGNED',
      assignedVehicleId: vehicle.id,
      assignedVehicleReg: vehicle.regNumber,
      assignedDriverName: vehicle.driverName,
      assignedDriverMobile: vehicle.driverMobile,
      etaMinutes: 10,
      updatedAt: serverTimestamp()
    });
    batch.update(doc(this.vehiclesCol(), vehicle.id), {
      availabilityStatus: 'ON_TRIP',
      onDuty: true,
      currentTripRef: booking.bookingRef,
      updatedAt: serverTimestamp()
    });
    await batch.commit();
  }

  async startTrip(booking: Booking): Promise<void> {
    const check = validateStatusTransition(booking, 'ACTIVE');
    if (!check.valid) throw new Error(check.message);
    await updateDoc(doc(this.bookingsCol(), booking.id), {
      status: 'ACTIVE',
      etaMinutes: 25,
      progressPercent: 15,
      updatedAt: serverTimestamp()
    });
  }

  async updateActiveTripProgress(
    booking: Booking,
    progressPercent: number,
    etaMinutes: number
  ): Promise<void> {
    const check = validateStatusTransition(booking, 'ACTIVE');
    if (!check.valid) throw new Error(check.message);
    await updateDoc(doc(this.bookingsCol(), booking.id), {
      status: 'ACTIVE',
      progressPercent: clampInt(progressPercent, 0, 100),
      etaMinutes: clampInt(etaMinutes, 0, 1440),
      updatedAt: serverTimestamp()
    });
  }

  async completeTrip(
    booking: Booking,
    vehicle: FleetVehicle | undefined,
    finalFareInr: number
  ): Promise<void> {
    const check = validateStatusTransition(booking, 'COMPLETED');
    if (!check.valid) throw new Error(check.message);
    const safeFare = clampInt(finalFareInr, 0, 500000);

    const batch = writeBatch(this.db);
    batch.update(doc(this.bookingsCol(), booking.id), {
      status: 'COMPLETED',
      finalFareInr: safeFare,
      etaMinutes: 0,
      progressPercent: 100,
      updatedAt: serverTimestamp()
    });
    if (vehicle && vehicle.id) {
      batch.update(doc(this.vehiclesCol(), vehicle.id), {
        availabilityStatus: 'AVAILABLE',
        currentTripRef: '',
        speedKmh: 0,
        totalTripsCount: clampInt(vehicle.totalTripsCount + 1, 0, 100000),
        totalRevenueInr: clampInt(vehicle.totalRevenueInr + safeFare, 0, 100000000),
        updatedAt: serverTimestamp()
      });
    }
    await batch.commit();
  }

  async cancelBooking(
    booking: Booking,
    vehicle: FleetVehicle | undefined,
    reason: string
  ): Promise<void> {
    const check = validateStatusTransition(booking, 'CANCELLED');
    if (!check.valid) throw new Error(check.message);

    const batch = writeBatch(this.db);
    batch.update(doc(this.bookingsCol(), booking.id), {
      status: 'CANCELLED',
      etaMinutes: 0,
      notes: reason.trim().slice(0, 300),
      updatedAt: serverTimestamp()
    });
    if (vehicle && vehicle.id) {
      batch.update(doc(this.vehiclesCol(), vehicle.id), {
        availabilityStatus: vehicle.onDuty ? 'AVAILABLE' : 'OFFLINE',
        currentTripRef: '',
        speedKmh: 0,
        updatedAt: serverTimestamp()
      });
    }
    await batch.commit();
  }

  async toggleVehicleDuty(vehicle: FleetVehicle, onDuty: boolean): Promise<void> {
    const nextAvailability = !onDuty
      ? 'OFFLINE'
      : vehicle.currentTripRef
        ? 'ON_TRIP'
        : 'AVAILABLE';
    await updateDoc(doc(this.vehiclesCol(), vehicle.id), {
      onDuty,
      availabilityStatus: nextAvailability,
      speedKmh: onDuty ? clampInt(vehicle.speedKmh, 0, 220) : 0,
      gpsActive: onDuty ? vehicle.gpsActive : false,
      updatedAt: serverTimestamp()
    });
  }

  async addVehicle(payload: AddVehiclePayload): Promise<string> {
    const cleanReg = payload.regNumber.trim().toUpperCase().slice(0, 24);
    const cleanModel = payload.modelName.trim().slice(0, 60);
    const cleanDriver = payload.driverName.trim().slice(0, 80);
    const cleanMobile = payload.driverMobile.replace(/[\s\-()]/g, '').slice(0, 20);
    if (cleanReg.length < 4) throw new Error('Enter a valid registration number (e.g., TN 57 AX 1234).');
    if (cleanModel.length < 2) throw new Error('Enter a valid vehicle model name.');
    if (cleanDriver.length < 2) throw new Error('Enter driver name (at least 2 characters).');
    if (cleanMobile.length < 10) throw new Error('Enter a valid 10-digit driver mobile number.');

    const docId = `veh_${Date.now()}_${Math.floor(100 + Math.random() * 899)}`;
    await setDoc(doc(this.vehiclesCol(), docId), {
      workspaceId: this.workspaceId,
      regNumber: cleanReg,
      modelName: cleanModel,
      category: payload.category,
      fleetTier: payload.fleetTier,
      seatCapacity: clampInt(payload.seatCapacity, 4, 24),
      driverName: cleanDriver,
      driverMobile: cleanMobile,
      driverLicense: payload.driverLicense.trim().slice(0, 40),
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
      insuranceExpiry: (payload.insuranceExpiry.trim() || '31 Dec 2027').slice(0, 24),
      permitExpiry: (payload.permitExpiry.trim() || '31 Dec 2027').slice(0, 24),
      fitnessExpiry: (payload.fitnessExpiry.trim() || '31 Dec 2027').slice(0, 24),
      nextServiceDue: (payload.nextServiceDue.trim() || '15 Jun 2027').slice(0, 40),
      serviceAlert: false,
      totalTripsCount: 0,
      totalRevenueInr: 0,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    return docId;
  }

  async updateVehicleDetails(
    vehicle: FleetVehicle,
    payload: UpdateVehicleDetailsPayload
  ): Promise<void> {
    const cleanModel = payload.modelName.trim().slice(0, 60);
    const cleanDriver = payload.driverName.trim().slice(0, 80);
    const cleanMobile = payload.driverMobile.replace(/[\s\-()]/g, '').slice(0, 20);
    if (cleanModel.length < 2 || cleanDriver.length < 2 || cleanMobile.length < 10) {
      throw new Error('Provide valid model, driver name, and 10-digit mobile.');
    }
    await updateDoc(doc(this.vehiclesCol(), vehicle.id), {
      modelName: cleanModel,
      category: payload.category,
      fleetTier: payload.fleetTier,
      seatCapacity: clampInt(payload.seatCapacity, 4, 24),
      driverName: cleanDriver,
      driverMobile: cleanMobile,
      driverLicense: payload.driverLicense.trim().slice(0, 40),
      availabilityStatus: payload.availabilityStatus,
      updatedAt: serverTimestamp()
    });
  }

  async updateVehicleCompliance(
    vehicle: FleetVehicle,
    payload: UpdateVehicleCompliancePayload
  ): Promise<void> {
    await updateDoc(doc(this.vehiclesCol(), vehicle.id), {
      insuranceExpiry: (payload.insuranceExpiry.trim() || '31 Dec 2027').slice(0, 24),
      permitExpiry: (payload.permitExpiry.trim() || '31 Dec 2027').slice(0, 24),
      fitnessExpiry: (payload.fitnessExpiry.trim() || '31 Dec 2027').slice(0, 24),
      nextServiceDue: (payload.nextServiceDue.trim() || '15 Jun 2027').slice(0, 40),
      serviceAlert: Boolean(payload.serviceAlert),
      availabilityStatus: payload.availabilityStatus,
      updatedAt: serverTimestamp()
    });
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
    await updateDoc(doc(this.vehiclesCol(), params.vehicleId), {
      latitude: clampFloat(params.latitude, -90, 90),
      longitude: clampFloat(params.longitude, -180, 180),
      speedKmh: clampInt(params.speedKmh, 0, 220),
      currentLocationName: params.locationName.trim().slice(0, 120),
      routeName: params.routeName.trim().slice(0, 120),
      onDuty: true,
      gpsActive: true,
      gpsLastUpdatedMillis: Math.max(0, Math.round(params.gpsTimestampMillis)),
      updatedAt: serverTimestamp()
    });
  }

  async markVehicleGpsInactive(vehicleId: string): Promise<void> {
    await updateDoc(doc(this.vehiclesCol(), vehicleId), {
      gpsActive: false,
      speedKmh: 0,
      updatedAt: serverTimestamp()
    });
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
    const nextSubtitle =
      typeof rates.hillChargeInr === 'number'
        ? encodeHillChargeInSubtitle(tariff.subtitle, rates.hillChargeInr)
        : tariff.subtitle;
    await updateDoc(doc(this.tariffsCol(), tariff.id), {
      subtitle: nextSubtitle.slice(0, 120),
      baseFareInr: clampInt(rates.baseFareInr, 0, 100000),
      baseKmIncluded: clampInt(rates.baseKmIncluded, 0, 500),
      perKmRateInr: clampInt(rates.perKmRateInr, 0, 500),
      outstationPerKmInr: clampInt(rates.outstationPerKmInr, 0, 500),
      driverBattaInr: clampInt(rates.driverBattaInr, 0, 10000),
      waitingChargePerHourInr: clampInt(rates.waitingChargePerHourInr, 0, 5000),
      airportFlatFareInr: clampInt(rates.airportFlatFareInr, 0, 50000),
      updatedAt: serverTimestamp()
    });
  }

  async saveUserProfile(payload: SaveProfilePayload): Promise<void> {
    const cleanName = payload.fullName.trim().slice(0, 80);
    if (cleanName.length < 2) {
      throw new Error('Profile name must be at least 2 characters.');
    }
    const targetDocId = payload.docId?.trim() || USER_ROLE_DOC_ID[payload.role];
    const ref = doc(this.profilesCol(), targetDocId);
    const snap = await getDoc(ref);
    if (snap.exists()) {
      await updateDoc(ref, {
        fullName: cleanName,
        phone: payload.phone.trim().slice(0, 20),
        email: payload.email.trim().slice(0, 100),
        addressOrBranch: payload.addressOrBranch.trim().slice(0, 160),
        badgeOrLicense: payload.badgeOrLicense.trim().slice(0, 60),
        assignedVehicleReg: payload.assignedVehicleReg.trim().slice(0, 32),
        photoUri: payload.photoUri.trim().slice(0, 500),
        notes: payload.notes.trim().slice(0, 300),
        updatedAt: serverTimestamp()
      });
    } else {
      await setDoc(ref, {
        workspaceId: this.workspaceId,
        role: payload.role,
        fullName: cleanName,
        phone: payload.phone.trim().slice(0, 20),
        email: payload.email.trim().slice(0, 100),
        addressOrBranch: payload.addressOrBranch.trim().slice(0, 160),
        badgeOrLicense: payload.badgeOrLicense.trim().slice(0, 60),
        assignedVehicleReg: payload.assignedVehicleReg.trim().slice(0, 32),
        photoUri: payload.photoUri.trim().slice(0, 500),
        notes: payload.notes.trim().slice(0, 300),
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
    }
  }

  async updateFleetExpansionConfig(config: {
    ownFleetEnabled: boolean;
    partnerFleetEnabled: boolean;
    independentFleetEnabled: boolean;
    unlimitedBookingsEnabled: boolean;
  }): Promise<void> {
    const ref = this.expansionDoc();
    const snap = await getDoc(ref);
    if (snap.exists()) {
      await updateDoc(ref, {
        ownFleetEnabled: Boolean(config.ownFleetEnabled),
        partnerFleetEnabled: Boolean(config.partnerFleetEnabled),
        independentFleetEnabled: Boolean(config.independentFleetEnabled),
        unlimitedBookingsEnabled: Boolean(config.unlimitedBookingsEnabled),
        updatedAt: serverTimestamp()
      });
    } else {
      await setDoc(ref, {
        workspaceId: this.workspaceId,
        ownFleetEnabled: Boolean(config.ownFleetEnabled),
        partnerFleetEnabled: Boolean(config.partnerFleetEnabled),
        independentFleetEnabled: Boolean(config.independentFleetEnabled),
        unlimitedBookingsEnabled: Boolean(config.unlimitedBookingsEnabled),
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
    }
  }
}
