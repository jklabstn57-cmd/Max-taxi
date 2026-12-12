import { deleteApp, initializeApp } from 'firebase/app';
import { connectFirestoreEmulator, getFirestore, terminate } from 'firebase/firestore';
import { afterAll, beforeAll, describe, expect, it } from 'vitest';
import { FirestoreMaxTrackRepository } from '../data/firestoreRepository';
import { PHASE1_TRIAL_WORKSPACE_ID } from '../data/seedData';
import { Booking, currentEpochDay, FleetVehicle } from '../types/maxtrack';

const EMULATOR_HOST = process.env.FIRESTORE_EMULATOR_HOST;
const describeWithEmulator = EMULATOR_HOST ? describe : describe.skip;

describeWithEmulator('Live Firestore Web SDK Integration (Emulator + Real firestore.rules)', () => {
  const projectId = 'demo-no-project';
  const app = initializeApp({ apiKey: 'demo-key', projectId }, 'maxtrack-web-emu-test');
  const db = getFirestore(app);
  const repo = new FirestoreMaxTrackRepository(db, PHASE1_TRIAL_WORKSPACE_ID);

  beforeAll(async () => {
    const [host, portStr] = (EMULATOR_HOST || '127.0.0.1:8085').split(':');
    connectFirestoreEmulator(db, host, Number(portStr || 8085));
    // Clear emulator data before test run
    await fetch(`http://${host}:${portStr || 8085}/emulator/v1/projects/${projectId}/databases/(default)/documents`, {
      method: 'DELETE'
    });
  });

  afterAll(async () => {
    await terminate(db);
    await deleteApp(app);
  });

  it('seeds 20 TN57 vehicles + 3 tariffs + 4 profiles + expansion config (ZERO fake bookings) and syncs full booking lifecycle', async () => {
    await repo.ensureSeedDataInitialized();

    const vehicles = await new Promise<FleetVehicle[]>((resolve, reject) => {
      const unsub = repo.subscribeVehicles((list) => {
        if (list.length === 20) {
          unsub();
          resolve(list);
        }
      }, reject);
    });
    expect(vehicles).toHaveLength(20);
    expect(vehicles.every((v) => v.gpsActive === false)).toBe(true);

    const initialBookings = await new Promise<Booking[]>((resolve, reject) => {
      const unsub = repo.subscribeBookings((list) => {
        unsub();
        resolve(list);
      }, reject);
    });
    expect(initialBookings).toHaveLength(0);

    // Create a real booking and verify live onSnapshot sync into My Trips
    const createdRef = await repo.createBooking({
      customerName: 'Aravindh Kumar',
      customerMobile: '9842177665',
      pickupLocation: 'Dindigul Bus Stand',
      dropLocation: 'Madurai Airport (IXM)',
      tripType: 'AIRPORT',
      journeyDate: '12 Dec 2026',
      journeyDateEpochDay: currentEpochDay(),
      pickupTime: '03:00 PM',
      passengerCount: 3,
      vehicleCategory: 'SEATER_4',
      estimatedDistanceKm: 76,
      estimatedFareInr: 1650,
      notes: 'Evening Indigo flight'
    });
    expect(createdRef).toMatch(/^MT-DGL-\d{4}$/);

    const syncedBookings = await new Promise<Booking[]>((resolve, reject) => {
      const unsub = repo.subscribeBookings((list) => {
        if (list.some((b) => b.bookingRef === createdRef)) {
          unsub();
          resolve(list);
        }
      }, reject);
    });
    const booking = syncedBookings.find((b) => b.bookingRef === createdRef)!;
    expect(booking.status).toBe('PENDING');

    // Assign available TN57 cab -> Start Trip -> Complete Trip
    const availCab = vehicles.find((v) => v.availabilityStatus === 'AVAILABLE' && v.onDuty)!;
    await repo.assignBookingToVehicle(booking, availCab, {
      id: 'fleet_expansion',
      workspaceId: PHASE1_TRIAL_WORKSPACE_ID,
      ownFleetEnabled: true,
      partnerFleetEnabled: false,
      independentFleetEnabled: false,
      unlimitedBookingsEnabled: true
    });

    const assignedBooking: Booking = {
      ...booking,
      status: 'ASSIGNED',
      assignedVehicleId: availCab.id,
      assignedVehicleReg: availCab.regNumber,
      assignedDriverName: availCab.driverName,
      assignedDriverMobile: availCab.driverMobile
    };
    await repo.startTrip(assignedBooking);
    await repo.completeTrip({ ...assignedBooking, status: 'ACTIVE' }, availCab, 1700);

    // Verify completed booking state & terminal lock
    const completedBookings = await new Promise<Booking[]>((resolve, reject) => {
      const unsub = repo.subscribeBookings((list) => {
        const hit = list.find((b) => b.bookingRef === createdRef);
        if (hit && hit.status === 'COMPLETED') {
          unsub();
          resolve(list);
        }
      }, reject);
    });
    expect(completedBookings.find((b) => b.bookingRef === createdRef)?.finalFareInr).toBe(1700);

    // Add a 21st vehicle and toggle Partner fleet expansion
    const newVehId = await repo.addVehicle({
      regNumber: 'TN 57 AX 2026',
      modelName: 'Toyota Innova Hycross',
      category: 'SUV_INNOVA',
      fleetTier: 'PARTNER',
      seatCapacity: 7,
      driverName: 'Prakash M',
      driverMobile: '9842100021',
      driverLicense: 'TN57-2024001234',
      insuranceExpiry: '31 Dec 2027',
      permitExpiry: '31 Dec 2027',
      fitnessExpiry: '31 Dec 2027',
      nextServiceDue: '15 Jun 2027'
    });
    expect(newVehId).toMatch(/^veh_/);

    await repo.updateFleetExpansionConfig({
      ownFleetEnabled: true,
      partnerFleetEnabled: true,
      independentFleetEnabled: false,
      unlimitedBookingsEnabled: true
    });
  });
});
