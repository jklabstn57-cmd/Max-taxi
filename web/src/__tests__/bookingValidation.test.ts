import { describe, expect, it } from 'vitest';
import { ENGLISH_STRINGS, TAMIL_STRINGS } from '../i18n/strings';
import {
  Booking,
  calculateEstimatedFare,
  currentEpochDay,
  estimateDistanceKm,
  validateBookingInput,
  validateStatusTransition,
  validateVehicleAssignment
} from '../types/maxtrack';
import { defaultExpansionConfigObject, defaultTariffListObjects, defaultVehicleListObjects } from '../data/seedData';

describe('MAX TRACK Web Business Logic & Validation', () => {
  const today = currentEpochDay();

  it('positive: accepts valid booking input across Local, Outstation, and Airport', () => {
    const res = validateBookingInput({
      customerName: 'Karthik Raja',
      customerMobile: '9842188999',
      pickupLocation: 'Dindigul Bus Stand',
      dropLocation: 'Madurai Airport (IXM)',
      journeyDateEpochDay: today,
      todayEpochDay: today,
      pickupTime: '09:30 AM',
      passengerCount: 4,
      existingBookings: []
    });
    expect(res.valid).toBe(true);
  });

  it('negative: rejects empty fields, bad mobile, identical route, past date, and duplicates', () => {
    const badName = validateBookingInput({
      customerName: 'A',
      customerMobile: '9842188999',
      pickupLocation: 'Dindigul Bus Stand',
      dropLocation: 'Palani Murugan Temple',
      journeyDateEpochDay: today,
      todayEpochDay: today,
      pickupTime: '09:30 AM',
      passengerCount: 2,
      existingBookings: []
    });
    expect(badName.valid).toBe(false);
    if (!badName.valid) expect(badName.code).toBe('NAME_REQUIRED');

    const badMobile = validateBookingInput({
      customerName: 'Karthik Raja',
      customerMobile: '12345',
      pickupLocation: 'Dindigul Bus Stand',
      dropLocation: 'Palani Murugan Temple',
      journeyDateEpochDay: today,
      todayEpochDay: today,
      pickupTime: '09:30 AM',
      passengerCount: 2,
      existingBookings: []
    });
    expect(badMobile.valid).toBe(false);
    if (!badMobile.valid) expect(badMobile.code).toBe('INVALID_MOBILE');

    const sameRoute = validateBookingInput({
      customerName: 'Karthik Raja',
      customerMobile: '9842188999',
      pickupLocation: 'Dindigul Bus Stand',
      dropLocation: 'dindigul bus stand',
      journeyDateEpochDay: today,
      todayEpochDay: today,
      pickupTime: '09:30 AM',
      passengerCount: 2,
      existingBookings: []
    });
    expect(sameRoute.valid).toBe(false);
    if (!sameRoute.valid) expect(sameRoute.code).toBe('SAME_PICKUP_DROP');

    const pastDate = validateBookingInput({
      customerName: 'Karthik Raja',
      customerMobile: '9842188999',
      pickupLocation: 'Dindigul Bus Stand',
      dropLocation: 'Kodaikanal Hill Station',
      journeyDateEpochDay: today - 1,
      todayEpochDay: today,
      pickupTime: '09:30 AM',
      passengerCount: 2,
      existingBookings: []
    });
    expect(pastDate.valid).toBe(false);
    if (!pastDate.valid) expect(pastDate.code).toBe('PAST_DATE');

    const existing: Booking = {
      id: 'bk_1',
      workspaceId: 'w',
      bookingRef: 'MT-DGL-1001',
      customerName: 'Karthik Raja',
      customerMobile: '9842188999',
      pickupLocation: 'Dindigul Bus Stand',
      dropLocation: 'Kodaikanal Hill Station',
      tripType: 'OUTSTATION',
      journeyDate: '12 Dec 2026',
      journeyDateEpochDay: today,
      pickupTime: '09:30 AM',
      passengerCount: 3,
      vehicleCategory: 'SEATER_4',
      status: 'PENDING',
      assignedVehicleId: '',
      assignedVehicleReg: '',
      assignedDriverName: '',
      assignedDriverMobile: '',
      estimatedDistanceKm: 96,
      estimatedFareInr: 1744,
      finalFareInr: 0,
      etaMinutes: 12,
      progressPercent: 0,
      notes: ''
    };
    const dup = validateBookingInput({
      customerName: 'Karthik Raja',
      customerMobile: '+91 98421 88999',
      pickupLocation: 'Dindigul Bus Stand',
      dropLocation: 'Kodaikanal Hill Station',
      journeyDateEpochDay: today,
      todayEpochDay: today,
      pickupTime: '09:30 AM',
      passengerCount: 3,
      existingBookings: [existing]
    });
    expect(dup.valid).toBe(false);
    if (!dup.valid) expect(dup.code).toBe('DUPLICATE_BOOKING');
  });

  it('dispatch validator blocks disabled Partner/Independent fleet tiers and invalid transitions', () => {
    const vehicles = defaultVehicleListObjects();
    expect(vehicles).toHaveLength(20);
    expect(vehicles.every((v) => v.gpsActive === false && v.speedKmh === 0)).toBe(true);

    const expansion = defaultExpansionConfigObject();
    expect(expansion.ownFleetEnabled).toBe(true);
    expect(expansion.partnerFleetEnabled).toBe(false);
    expect(expansion.independentFleetEnabled).toBe(false);

    const partnerVehicle = { ...vehicles[0], fleetTier: 'PARTNER' as const };
    const booking: Booking = {
      id: 'bk_1',
      workspaceId: 'w',
      bookingRef: 'MT-DGL-1002',
      customerName: 'Test Rider',
      customerMobile: '9842188999',
      pickupLocation: 'Dindigul Bus Stand',
      dropLocation: 'Palani Murugan Temple',
      tripType: 'OUTSTATION',
      journeyDate: '12 Dec 2026',
      journeyDateEpochDay: today,
      pickupTime: '09:30 AM',
      passengerCount: 2,
      vehicleCategory: 'SEATER_4',
      status: 'PENDING',
      assignedVehicleId: '',
      assignedVehicleReg: '',
      assignedDriverName: '',
      assignedDriverMobile: '',
      estimatedDistanceKm: 58,
      estimatedFareInr: 1240,
      finalFareInr: 0,
      etaMinutes: 12,
      progressPercent: 0,
      notes: ''
    };

    const blocked = validateVehicleAssignment(booking, partnerVehicle, expansion);
    expect(blocked.valid).toBe(false);
    if (!blocked.valid) expect(blocked.code).toBe('FLEET_TIER_DISABLED');

    const cannotStart = validateStatusTransition(booking, 'ACTIVE');
    expect(cannotStart.valid).toBe(false);
  });

  it('calculates Dindigul local, outstation, and airport fares accurately', () => {
    const tariffs = defaultTariffListObjects();
    const sedan = tariffs.find((t) => t.category === 'SEATER_4');
    expect(estimateDistanceKm('Dindigul Bus Stand', 'Madurai Airport (IXM)', 'AIRPORT')).toBe(76);
    expect(calculateEstimatedFare('AIRPORT', 76, sedan)).toBe(1650);
    expect(calculateEstimatedFare('LOCAL', 10, sedan)).toBe(330);
    expect(calculateEstimatedFare('OUTSTATION', 96, sedan)).toBe(96 * 14 + 400);
  });

  it('ensures complete English and Tamil translation key parity with non-empty values', () => {
    const enKeys = Object.keys(ENGLISH_STRINGS).sort();
    const taKeys = Object.keys(TAMIL_STRINGS).sort();
    expect(taKeys).toEqual(enKeys);
    for (const k of enKeys as (keyof typeof ENGLISH_STRINGS)[]) {
      expect(String(ENGLISH_STRINGS[k]).trim().length).toBeGreaterThan(0);
      expect(String(TAMIL_STRINGS[k]).trim().length).toBeGreaterThan(0);
    }
  });
});
