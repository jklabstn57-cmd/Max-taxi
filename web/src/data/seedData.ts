import { serverTimestamp } from 'firebase/firestore';
import {
  FleetCategory,
  FleetExpansionConfig,
  FleetVehicle,
  TariffPlan,
  UserProfileRecord,
  USER_ROLE_DOC_ID,
  VehicleAvailability
} from '../types/maxtrack';

export const PHASE1_TRIAL_WORKSPACE_ID =
  import.meta.env.VITE_MAXTRACK_WORKSPACE_ID || 'maxtrack_dgl_phase1_trial_9f29afcc';

export function buildDefaultExpansionPayload(workspaceId: string = PHASE1_TRIAL_WORKSPACE_ID) {
  return {
    workspaceId,
    ownFleetEnabled: true,
    partnerFleetEnabled: false,
    independentFleetEnabled: false,
    unlimitedBookingsEnabled: true,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  };
}

export function defaultExpansionConfigObject(workspaceId: string = PHASE1_TRIAL_WORKSPACE_ID): FleetExpansionConfig {
  return {
    id: 'fleet_expansion',
    workspaceId,
    ownFleetEnabled: true,
    partnerFleetEnabled: false,
    independentFleetEnabled: false,
    unlimitedBookingsEnabled: true
  };
}

export const INITIAL_TARIFFS: Omit<TariffPlan, 'workspaceId'>[] = [
  {
    id: 'tariff_seater_4',
    category: 'SEATER_4',
    title: '4 Seater • Prime Sedan',
    subtitle: 'Maruti Dzire, Toyota Etios, Hyundai Aura • AC Comfort',
    baseFareInr: 250,
    baseKmIncluded: 5,
    perKmRateInr: 16,
    outstationPerKmInr: 14,
    driverBattaInr: 400,
    waitingChargePerHourInr: 120,
    airportFlatFareInr: 1650
  },
  {
    id: 'tariff_seater_7',
    category: 'SEATER_7',
    title: '7 Seater • Executive SUV',
    subtitle: 'Toyota Innova Crysta, Maruti Ertiga, Kia Carens • AC',
    baseFareInr: 400,
    baseKmIncluded: 5,
    perKmRateInr: 21,
    outstationPerKmInr: 19,
    driverBattaInr: 500,
    waitingChargePerHourInr: 160,
    airportFlatFareInr: 2350
  },
  {
    id: 'tariff_seater_12_plus',
    category: 'SEATER_12_PLUS',
    title: '12+ Seater • Tempo Traveller',
    subtitle: 'Force Tempo Traveller 12/14/17 Seater • Pushback AC',
    baseFareInr: 850,
    baseKmIncluded: 10,
    perKmRateInr: 28,
    outstationPerKmInr: 25,
    driverBattaInr: 700,
    waitingChargePerHourInr: 250,
    airportFlatFareInr: 3800
  }
];

export const INITIAL_PROFILES: Omit<UserProfileRecord, 'workspaceId'>[] = [
  {
    id: USER_ROLE_DOC_ID.CUSTOMER,
    role: 'CUSTOMER',
    fullName: 'Dindigul Passenger',
    phone: '',
    email: '',
    addressOrBranch: 'Dindigul, Tamil Nadu',
    badgeOrLicense: 'Standard Rider',
    assignedVehicleReg: '',
    photoUri: '',
    notes: 'Phone number is collected during cab booking.'
  },
  {
    id: USER_ROLE_DOC_ID.DRIVER,
    role: 'DRIVER',
    fullName: 'Muruganandam R',
    phone: '9842145002',
    email: 'driver.tn57@maxtrackdindigul.in',
    addressOrBranch: 'Dindigul Bus Stand Bay',
    badgeOrLicense: 'TN57-20190048215 (Commercial Badge)',
    assignedVehicleReg: 'TN 57 AC 7824',
    photoUri: '',
    notes: 'Primary Trial Driver • Live GPS Ready'
  },
  {
    id: USER_ROLE_DOC_ID.MANAGER,
    role: 'MANAGER',
    fullName: 'Operations Manager',
    phone: '7094888777',
    email: 'dispatch@maxtrackdindigul.in',
    addressOrBranch: 'Palani Road Dispatch HQ, Dindigul',
    badgeOrLicense: 'MGR-DGL-01',
    assignedVehicleReg: '20 TN57 Vehicles',
    photoUri: '',
    notes: '24x7 Dispatch, Allocation & Live Monitoring'
  },
  {
    id: USER_ROLE_DOC_ID.OWNER,
    role: 'OWNER',
    fullName: 'Max Track Proprietor',
    phone: '0451-2 888 777',
    email: 'owner@maxtrackdindigul.in',
    addressOrBranch: 'MAX TRACK HQ, Palani Main Rd, Dindigul',
    badgeOrLicense: 'OWNER-MASTER-CONTROL',
    assignedVehicleReg: 'All Fleet Tiers',
    photoUri: '',
    notes: 'Master Remote Control • Tariffs, Accounts & Expansion'
  }
];

interface VehicleSeedRow {
  id: string;
  regNumber: string;
  modelName: string;
  category: FleetCategory;
  seatCapacity: number;
  driverName: string;
  driverMobile: string;
  driverLicense: string;
  availabilityStatus: VehicleAvailability;
  onDuty: boolean;
  currentLocationName: string;
  latitude: number;
  longitude: number;
  routeName: string;
  insuranceExpiry: string;
  permitExpiry: string;
  fitnessExpiry: string;
  nextServiceDue: string;
  serviceAlert: boolean;
  totalTripsCount: number;
  totalRevenueInr: number;
}

const VEHICLE_SEED_ROWS: VehicleSeedRow[] = [
  { id: 'veh_tn57_01', regNumber: 'TN 57 AB 4501', modelName: 'Maruti Dzire Tour S', category: 'SEDAN', seatCapacity: 4, driverName: 'Senthil Kumar', driverMobile: '9842145001', driverLicense: 'TN57-20180011201', availabilityStatus: 'AVAILABLE', onDuty: true, currentLocationName: 'Palani Road Corridor (Depot)', latitude: 10.3785, longitude: 77.941, routeName: 'SH 35 Palani Road', insuranceExpiry: '18 Oct 2027', permitExpiry: '22 Nov 2027', fitnessExpiry: '15 Sep 2027', nextServiceDue: '15 Jan 2027', serviceAlert: false, totalTripsCount: 148, totalRevenueInr: 214500 },
  { id: 'veh_tn57_02', regNumber: 'TN 57 AC 7824', modelName: 'Toyota Etios G', category: 'SEDAN', seatCapacity: 4, driverName: 'Muruganandam R', driverMobile: '9842145002', driverLicense: 'TN57-20190048215', availabilityStatus: 'AVAILABLE', onDuty: true, currentLocationName: 'Dindigul Bus Stand', latitude: 10.3624, longitude: 77.9752, routeName: 'Town Center Stand', insuranceExpiry: '05 Dec 2027', permitExpiry: '19 Jan 2028', fitnessExpiry: '10 Oct 2027', nextServiceDue: '28 Dec 2026', serviceAlert: true, totalTripsCount: 182, totalRevenueInr: 268400 },
  { id: 'veh_tn57_03', regNumber: 'TN 57 AD 3319', modelName: 'Hyundai Aura SX', category: 'SEDAN', seatCapacity: 4, driverName: 'Karthikeyan P', driverMobile: '9842145003', driverLicense: 'TN57-20200033410', availabilityStatus: 'AVAILABLE', onDuty: true, currentLocationName: 'Dindigul Railway Junction', latitude: 10.3549, longitude: 77.9835, routeName: 'Station Road Bay', insuranceExpiry: '14 Jul 2027', permitExpiry: '11 Aug 2027', fitnessExpiry: '30 Jun 2027', nextServiceDue: '20 Feb 2027', serviceAlert: false, totalTripsCount: 129, totalRevenueInr: 189200 },
  { id: 'veh_tn57_04', regNumber: 'TN 57 AE 6190', modelName: 'Maruti Dzire VXi', category: 'SEDAN', seatCapacity: 4, driverName: 'Vigneshwaran S', driverMobile: '9842145004', driverLicense: 'TN57-20210019288', availabilityStatus: 'AVAILABLE', onDuty: true, currentLocationName: 'Rockfort West Gate', latitude: 10.3608, longitude: 77.9616, routeName: 'Malaikottai Loop', insuranceExpiry: '02 Sep 2027', permitExpiry: '25 Oct 2027', fitnessExpiry: '09 Aug 2027', nextServiceDue: '18 Mar 2027', serviceAlert: false, totalTripsCount: 114, totalRevenueInr: 165800 },
  { id: 'veh_tn57_05', regNumber: 'TN 57 AF 2048', modelName: 'Honda Amaze VX', category: 'SEDAN', seatCapacity: 4, driverName: 'Prabakaran M', driverMobile: '9842145005', driverLicense: 'TN57-20170091844', availabilityStatus: 'AVAILABLE', onDuty: true, currentLocationName: 'Gandhigram Stand', latitude: 10.292, longitude: 77.942, routeName: 'NH 44 Madurai Express', insuranceExpiry: '21 Nov 2027', permitExpiry: '12 Dec 2027', fitnessExpiry: '14 Oct 2027', nextServiceDue: '04 Feb 2027', serviceAlert: false, totalTripsCount: 161, totalRevenueInr: 241000 },
  { id: 'veh_tn57_06', regNumber: 'TN 57 AG 9102', modelName: 'Tata Tigor XZ+', category: 'SEDAN', seatCapacity: 4, driverName: 'Aravindraj K', driverMobile: '9842145006', driverLicense: 'TN57-20220055102', availabilityStatus: 'AVAILABLE', onDuty: true, currentLocationName: 'Dindigul Collectorate', latitude: 10.3471, longitude: 77.9598, routeName: 'Velunatchiyar Road', insuranceExpiry: '16 Jan 2028', permitExpiry: '08 Feb 2028', fitnessExpiry: '28 Nov 2027', nextServiceDue: '22 Jan 2027', serviceAlert: false, totalTripsCount: 95, totalRevenueInr: 134900 },
  { id: 'veh_tn57_07', regNumber: 'TN 57 AH 5587', modelName: 'Maruti Dzire Tour S', category: 'SEDAN', seatCapacity: 4, driverName: 'Saravanan V', driverMobile: '9842145007', driverLicense: 'TN57-20160044912', availabilityStatus: 'MAINTENANCE', onDuty: false, currentLocationName: 'Siluvathur Service Bay', latitude: 10.388, longitude: 78.005, routeName: 'Trichy Road Service Hub', insuranceExpiry: '19 Dec 2026', permitExpiry: '04 Jan 2027', fitnessExpiry: '15 Dec 2026', nextServiceDue: 'OVERDUE • 40K Service', serviceAlert: true, totalTripsCount: 210, totalRevenueInr: 312000 },
  { id: 'veh_tn57_08', regNumber: 'TN 57 AJ 4412', modelName: 'Toyota Etios VD', category: 'SEDAN', seatCapacity: 4, driverName: 'Balamurugan T', driverMobile: '9842145008', driverLicense: 'TN57-20190081234', availabilityStatus: 'AVAILABLE', onDuty: true, currentLocationName: 'PSNA College Gate', latitude: 10.419, longitude: 77.905, routeName: 'Kothandaraman Nagar', insuranceExpiry: '27 Aug 2027', permitExpiry: '19 Sep 2027', fitnessExpiry: '12 Jul 2027', nextServiceDue: '14 Feb 2027', serviceAlert: false, totalTripsCount: 138, totalRevenueInr: 204600 },
  { id: 'veh_tn57_09', regNumber: 'TN 57 AK 8801', modelName: 'Toyota Innova Crysta', category: 'SUV_INNOVA', seatCapacity: 7, driverName: 'Selvakumar N', driverMobile: '9842145009', driverLicense: 'TN57-20150072911', availabilityStatus: 'AVAILABLE', onDuty: true, currentLocationName: 'Batlagundu Stand', latitude: 10.245, longitude: 77.845, routeName: 'Kodai Foothills Route', insuranceExpiry: '11 Nov 2027', permitExpiry: '30 Dec 2027', fitnessExpiry: '21 Oct 2027', nextServiceDue: '09 Mar 2027', serviceAlert: false, totalTripsCount: 194, totalRevenueInr: 486500 },
  { id: 'veh_tn57_10', regNumber: 'TN 57 AL 7742', modelName: 'Toyota Innova Hycross', category: 'SUV_INNOVA', seatCapacity: 7, driverName: 'Dinesh Kumar G', driverMobile: '9842145010', driverLicense: 'TN57-20200066120', availabilityStatus: 'AVAILABLE', onDuty: true, currentLocationName: 'Dindigul New Bus Stand', latitude: 10.3655, longitude: 77.9775, routeName: 'Palani Road Hub', insuranceExpiry: '04 Jan 2028', permitExpiry: '18 Feb 2028', fitnessExpiry: '12 Dec 2027', nextServiceDue: '25 Mar 2027', serviceAlert: false, totalTripsCount: 152, totalRevenueInr: 412800 },
  { id: 'veh_tn57_11', regNumber: 'TN 57 AM 6320', modelName: 'Maruti Ertiga ZXi+', category: 'SUV_INNOVA', seatCapacity: 7, driverName: 'Manikandan R', driverMobile: '9842145011', driverLicense: 'TN57-20180054829', availabilityStatus: 'AVAILABLE', onDuty: true, currentLocationName: 'Trichy Bypass Junction', latitude: 10.391, longitude: 78.021, routeName: 'NH 83 Trichy Corridor', insuranceExpiry: '29 Jul 2027', permitExpiry: '14 Sep 2027', fitnessExpiry: '05 Aug 2027', nextServiceDue: '19 Dec 2026', serviceAlert: true, totalTripsCount: 167, totalRevenueInr: 329400 },
  { id: 'veh_tn57_12', regNumber: 'TN 57 AN 1954', modelName: 'Toyota Innova Crysta', category: 'SUV_INNOVA', seatCapacity: 7, driverName: 'Ramesh Babu P', driverMobile: '9842145012', driverLicense: 'TN57-20170039011', availabilityStatus: 'AVAILABLE', onDuty: true, currentLocationName: 'Natham Road Circle', latitude: 10.3695, longitude: 78.012, routeName: 'SH 35 East Natham', insuranceExpiry: '15 Oct 2027', permitExpiry: '28 Nov 2027', fitnessExpiry: '09 Sep 2027', nextServiceDue: '03 Feb 2027', serviceAlert: false, totalTripsCount: 176, totalRevenueInr: 445000 },
  { id: 'veh_tn57_13', regNumber: 'TN 57 AP 5019', modelName: 'Kia Carens Prestige', category: 'SUV_INNOVA', seatCapacity: 7, driverName: 'Sathishkumar J', driverMobile: '9842145013', driverLicense: 'TN57-20210077210', availabilityStatus: 'AVAILABLE', onDuty: true, currentLocationName: 'Oddanchatram Bypass', latitude: 10.448, longitude: 77.81, routeName: 'Palani Express Way', insuranceExpiry: '23 Sep 2027', permitExpiry: '16 Nov 2027', fitnessExpiry: '04 Oct 2027', nextServiceDue: '28 Feb 2027', serviceAlert: false, totalTripsCount: 118, totalRevenueInr: 289000 },
  { id: 'veh_tn57_14', regNumber: 'TN 57 AQ 3678', modelName: 'Mahindra Marazzo M6', category: 'SUV_INNOVA', seatCapacity: 7, driverName: 'Rajeshwaran C', driverMobile: '9842145014', driverLicense: 'TN57-20180021908', availabilityStatus: 'OFFLINE', onDuty: false, currentLocationName: 'Begambur Depot', latitude: 10.3515, longitude: 77.968, routeName: 'Night Shift Rest', insuranceExpiry: '08 Jun 2027', permitExpiry: '20 Jul 2027', fitnessExpiry: '11 May 2027', nextServiceDue: '16 Jan 2027', serviceAlert: false, totalTripsCount: 142, totalRevenueInr: 318200 },
  { id: 'veh_tn57_15', regNumber: 'TN 57 AR 9245', modelName: 'Toyota Innova Crysta', category: 'SUV_INNOVA', seatCapacity: 7, driverName: 'Gopinath M', driverMobile: '9842145015', driverLicense: 'TN57-20160088142', availabilityStatus: 'AVAILABLE', onDuty: true, currentLocationName: 'Madurai Road Four-Way', latitude: 10.335, longitude: 77.969, routeName: 'NH 44 South Gate', insuranceExpiry: '30 Nov 2027', permitExpiry: '14 Jan 2028', fitnessExpiry: '18 Oct 2027', nextServiceDue: '12 Mar 2027', serviceAlert: false, totalTripsCount: 205, totalRevenueInr: 524000 },
  { id: 'veh_tn57_16', regNumber: 'TN 57 AS 1408', modelName: 'Force Tempo Traveller 14S', category: 'TEMPO_TRAVELLER', seatCapacity: 14, driverName: 'Muthukumar S', driverMobile: '9842145016', driverLicense: 'TN57-20150041299', availabilityStatus: 'AVAILABLE', onDuty: true, currentLocationName: 'Max Track Main Yard', latitude: 10.3712, longitude: 77.9715, routeName: 'Palani Road Yard', insuranceExpiry: '12 Dec 2027', permitExpiry: '24 Jan 2028', fitnessExpiry: '08 Nov 2027', nextServiceDue: '21 Jan 2027', serviceAlert: false, totalTripsCount: 89, totalRevenueInr: 396000 },
  { id: 'veh_tn57_17', regNumber: 'TN 57 AT 8032', modelName: 'Force Tempo Traveller 17S', category: 'TEMPO_TRAVELLER', seatCapacity: 17, driverName: 'Thirumurugan A', driverMobile: '9842145017', driverLicense: 'TN57-20140062811', availabilityStatus: 'AVAILABLE', onDuty: true, currentLocationName: 'Max Track Main Yard', latitude: 10.3705, longitude: 77.9722, routeName: 'Kodaikanal Tour Bay', insuranceExpiry: '19 Aug 2027', permitExpiry: '05 Oct 2027', fitnessExpiry: '27 Jul 2027', nextServiceDue: '07 Feb 2027', serviceAlert: false, totalTripsCount: 104, totalRevenueInr: 498500 },
  { id: 'veh_tn57_18', regNumber: 'TN 57 AU 2765', modelName: 'Force Urbania 13S', category: 'TEMPO_TRAVELLER', seatCapacity: 13, driverName: 'Palaniappan K', driverMobile: '9842145018', driverLicense: 'TN57-20220030918', availabilityStatus: 'AVAILABLE', onDuty: true, currentLocationName: 'Dindigul Bus Stand Annex', latitude: 10.3638, longitude: 77.979, routeName: 'Town Center Bay 2', insuranceExpiry: '09 Feb 2028', permitExpiry: '15 Mar 2028', fitnessExpiry: '22 Jan 2028', nextServiceDue: '18 Mar 2027', serviceAlert: false, totalTripsCount: 64, totalRevenueInr: 342000 },
  { id: 'veh_tn57_19', regNumber: 'TN 57 AV 6591', modelName: 'Force Tempo Traveller 12S', category: 'TEMPO_TRAVELLER', seatCapacity: 12, driverName: 'Anandhakumar R', driverMobile: '9842145019', driverLicense: 'TN57-20170055301', availabilityStatus: 'AVAILABLE', onDuty: true, currentLocationName: 'Karur Road Checkpost', latitude: 10.405, longitude: 77.973, routeName: 'NH 44 North Corridor', insuranceExpiry: '28 Dec 2026', permitExpiry: '12 Jan 2027', fitnessExpiry: '05 Jan 2027', nextServiceDue: 'Due in 400 km', serviceAlert: true, totalTripsCount: 121, totalRevenueInr: 462000 },
  { id: 'veh_tn57_20', regNumber: 'TN 57 AW 9920', modelName: 'Force Tempo Traveller 16S', category: 'TEMPO_TRAVELLER', seatCapacity: 16, driverName: 'Vijayakumar D', driverMobile: '9842145020', driverLicense: 'TN57-20160099012', availabilityStatus: 'OFFLINE', onDuty: false, currentLocationName: 'Max Track Main Yard', latitude: 10.3718, longitude: 77.9708, routeName: 'Standby Tour Fleet', insuranceExpiry: '17 Nov 2027', permitExpiry: '29 Dec 2027', fitnessExpiry: '14 Oct 2027', nextServiceDue: '26 Feb 2027', serviceAlert: false, totalTripsCount: 78, totalRevenueInr: 358000 }
];

export function buildDefaultVehiclePayloads(workspaceId: string = PHASE1_TRIAL_WORKSPACE_ID) {
  return VEHICLE_SEED_ROWS.map((v) => ({
    id: v.id,
    data: {
      workspaceId,
      regNumber: v.regNumber,
      modelName: v.modelName,
      category: v.category,
      fleetTier: 'OWN',
      seatCapacity: Math.round(v.seatCapacity),
      driverName: v.driverName,
      driverMobile: v.driverMobile,
      driverLicense: v.driverLicense,
      availabilityStatus: v.availabilityStatus,
      onDuty: v.onDuty,
      currentTripRef: '',
      currentLocationName: v.currentLocationName,
      latitude: v.latitude,
      longitude: v.longitude,
      speedKmh: 0,
      routeName: v.routeName,
      gpsActive: false,
      gpsLastUpdatedMillis: 0,
      insuranceExpiry: v.insuranceExpiry,
      permitExpiry: v.permitExpiry,
      fitnessExpiry: v.fitnessExpiry,
      nextServiceDue: v.nextServiceDue,
      serviceAlert: v.serviceAlert,
      totalTripsCount: Math.round(v.totalTripsCount),
      totalRevenueInr: Math.round(v.totalRevenueInr),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }
  }));
}

export function buildDefaultTariffPayloads(workspaceId: string = PHASE1_TRIAL_WORKSPACE_ID) {
  return INITIAL_TARIFFS.map((t) => ({
    id: t.id,
    data: {
      workspaceId,
      category: t.category,
      title: t.title,
      subtitle: t.subtitle,
      baseFareInr: Math.round(t.baseFareInr),
      baseKmIncluded: Math.round(t.baseKmIncluded),
      perKmRateInr: Math.round(t.perKmRateInr),
      outstationPerKmInr: Math.round(t.outstationPerKmInr),
      driverBattaInr: Math.round(t.driverBattaInr),
      waitingChargePerHourInr: Math.round(t.waitingChargePerHourInr),
      airportFlatFareInr: Math.round(t.airportFlatFareInr),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }
  }));
}

export function buildDefaultProfilePayloads(workspaceId: string = PHASE1_TRIAL_WORKSPACE_ID) {
  return INITIAL_PROFILES.map((p) => ({
    id: p.id,
    data: {
      workspaceId,
      role: p.role,
      fullName: p.fullName,
      phone: p.phone,
      email: p.email,
      addressOrBranch: p.addressOrBranch,
      badgeOrLicense: p.badgeOrLicense,
      assignedVehicleReg: p.assignedVehicleReg,
      photoUri: p.photoUri,
      notes: p.notes,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    }
  }));
}

export function defaultVehicleListObjects(workspaceId: string = PHASE1_TRIAL_WORKSPACE_ID): FleetVehicle[] {
  return VEHICLE_SEED_ROWS.map((v) => ({
    ...v,
    workspaceId,
    fleetTier: 'OWN',
    currentTripRef: '',
    speedKmh: 0,
    gpsActive: false,
    gpsLastUpdatedMillis: 0
  }));
}

export function defaultTariffListObjects(workspaceId: string = PHASE1_TRIAL_WORKSPACE_ID): TariffPlan[] {
  return INITIAL_TARIFFS.map((t) => ({ ...t, workspaceId }));
}

export function defaultProfileListObjects(workspaceId: string = PHASE1_TRIAL_WORKSPACE_ID): UserProfileRecord[] {
  return INITIAL_PROFILES.map((p) => ({ ...p, workspaceId }));
}
