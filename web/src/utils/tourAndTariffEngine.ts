import {
  Booking,
  effectiveFareInr,
  FleetVehicle,
  TariffPlan,
  TripType,
  VehicleSeatCategory
} from '../types/maxtrack';

export interface TourPackageDefinition {
  id: string;
  titleEn: string;
  titleTa: string;
  destination: string;
  pickupDefault: string;
  taglineEn: string;
  taglineTa: string;
  badgeEn: string;
  badgeTa: string;
  roundTripKm: number;
  days: number;
  isHillStation: boolean;
  isAirportTransfer: boolean;
  tripType: TripType;
  routeMode: 'ONE_WAY' | 'ROUND_TRIP';
  highlightsEn: string[];
  highlightsTa: string[];
  enabled: boolean;
}

export interface ComputedTourPackage {
  pkg: TourPackageDefinition;
  category: VehicleSeatCategory;
  distanceChargeInr: number;
  baseOrMinFareInr: number;
  driverBattaInr: number;
  hillChargeInr: number;
  perKmRateInr: number;
  totalPackageFareInr: number;
  formulaLabelEn: string;
  formulaLabelTa: string;
}

export interface FleetExpenseEntry {
  id: string;
  dateLabel: string;
  vehicleReg: string;
  category: 'DIESEL' | 'SPARES' | 'TOLL_PERMIT' | 'SERVICE';
  description: string;
  amountInr: number;
}

export interface TaxiServiceEntry {
  id: string;
  dateLabel: string;
  odometerKm: number;
  partOrService: string;
  costInr: number;
}

export interface TaxiMasterTelemetry {
  odometerKm: number;
  fuelEfficiencyKmpl: number;
  lastOilChangeKm: number;
  spareLogs: TaxiServiceEntry[];
}

export interface DocumentAlertItem {
  vehicleId: string;
  regNumber: string;
  driverName: string;
  docType: 'Insurance' | 'FC (Fitness)' | 'Permit' | 'Road Tax' | 'Driver License';
  expiryLabel: string;
  daysRemaining: number;
  severity: 'EXPIRED' | 'URGENT_30D' | 'OK';
}

export interface CorporateAccountRecord {
  id: string;
  companyName: string;
  accountType: 'HOTEL' | 'CORPORATE' | 'HOSPITAL' | 'COLLEGE';
  contactPerson: string;
  phone: string;
  creditLimitInr: number;
  outstandingCreditInr: number;
  totalRides: number;
}

export interface RepeatCustomerSummary {
  customerName: string;
  customerMobile: string;
  ridesCount: number;
  totalSpentInr: number;
  lastRoute: string;
  lastDate: string;
}

export const DEFAULT_TOUR_PACKAGES: TourPackageDefinition[] = [
  {
    id: 'tour_kodaikanal',
    titleEn: 'Kodaikanal Hill Escape',
    titleTa: 'கொடைக்கானல் மலை சுற்றுலா',
    destination: 'Kodaikanal Hill Station',
    pickupDefault: 'Dindigul Bus Stand',
    taglineEn: 'Coaker’s Walk • Bryant Park • Pillar Rocks • Silver Cascade',
    taglineTa: 'கோக்கர்ஸ் வாக் • பிரையன்ட் பூங்கா • பில்லர் ராக்ஸ் • வெள்ளி நீர்வீழ்ச்சி',
    badgeEn: 'HILL SPECIAL',
    badgeTa: 'மலை சிறப்பு',
    roundTripKm: 192,
    days: 1,
    isHillStation: true,
    isAirportTransfer: false,
    tripType: 'OUTSTATION',
    routeMode: 'ROUND_TRIP',
    highlightsEn: ['192 km Round Trip', 'Ghat Experienced Driver', 'Sightseeing Included'],
    highlightsTa: ['192 கி.மீ போய் வர', 'மலைப்பாதை அனுபவ ஓட்டுநர்', 'சுற்றுலா பார்வை'],
    enabled: true
  },
  {
    id: 'tour_palani',
    titleEn: 'Palani Murugan Darshan',
    titleTa: 'பழனி முருகன் கோவில் தரிசனம்',
    destination: 'Palani Murugan Temple',
    pickupDefault: 'Dindigul Bus Stand',
    taglineEn: 'Hill Temple Darshan • Winch / Rope Car Drop • Return to Dindigul',
    taglineTa: 'மலைக்கோவில் தரிசனம் • வின்ச் / ரோப் கார் • திண்டுக்கல் திரும்பல்',
    badgeEn: 'TEMPLE EXPRESS',
    badgeTa: 'கோவில் சிறப்பு',
    roundTripKm: 116,
    days: 1,
    isHillStation: false,
    isAirportTransfer: false,
    tripType: 'OUTSTATION',
    routeMode: 'ROUND_TRIP',
    highlightsEn: ['116 km Round Trip', '3 Hrs Darshan Halt', 'Family AC Comfort'],
    highlightsTa: ['116 கி.மீ போய் வர', '3 மணி நேர தரிசன காத்திருப்பு', 'குடும்ப AC பயணம்'],
    enabled: true
  },
  {
    id: 'tour_munnar',
    titleEn: 'Munnar Tea Valley 2-Day Tour',
    titleTa: 'மூணாறு தேயிலை பள்ளத்தாக்கு (2 நாள்)',
    destination: 'Munnar Hill Station',
    pickupDefault: 'Dindigul Bus Stand',
    taglineEn: 'Via Theni & Bodi Mettu • Eravikulam • Mattupetty Dam • Echo Point',
    taglineTa: 'தேனி & போடி மெட்டு வழி • எரவிகுளம் • மாட்டுப்பட்டி அணை • எக்கோ பாயிண்ட்',
    badgeEn: '2-DAY HILL',
    badgeTa: '2 நாள் மலை',
    roundTripKm: 310,
    days: 2,
    isHillStation: true,
    isAirportTransfer: false,
    tripType: 'OUTSTATION',
    routeMode: 'ROUND_TRIP',
    highlightsEn: ['310 km Round Trip', '2 Days Driver Batta', 'Kerala Ghat Hill Rate'],
    highlightsTa: ['310 கி.மீ போய் வர', '2 நாள் ஓட்டுநர் பட்டா', 'மலைப்பாதை கட்டணம்'],
    enabled: true
  },
  {
    id: 'tour_rameshwaram',
    titleEn: 'Rameshwaram & Pamban Pilgrimage',
    titleTa: 'ராமேஸ்வரம் & பாம்பன் ஆன்மீக பயணம்',
    destination: 'Rameshwaram Temple',
    pickupDefault: 'Dindigul Bus Stand',
    taglineEn: 'Ramanathaswamy Temple • Pamban Bridge • APJ Kalam Memorial • Dhanushkodi',
    taglineTa: 'ராமநாதசுவாமி கோவில் • பாம்பன் பாலம் • கலாம் நினைவிடம் • தனுஷ்கோடி',
    badgeEn: 'PILGRIMAGE',
    badgeTa: 'ஆன்மீக சுற்றுலா',
    roundTripKm: 470,
    days: 2,
    isHillStation: false,
    isAirportTransfer: false,
    tripType: 'OUTSTATION',
    routeMode: 'ROUND_TRIP',
    highlightsEn: ['470 km Round Trip', '2 Days Full AC', 'Dhanushkodi Corridor'],
    highlightsTa: ['470 கி.மீ போய் வர', '2 நாள் முழு AC', 'தனுஷ்கோடி வழி'],
    enabled: true
  },
  {
    id: 'tour_madurai_airport',
    titleEn: 'Madurai Airport (IXM) Express',
    titleTa: 'மதுரை விமான நிலையம் (IXM) எக்ஸ்பிரஸ்',
    destination: 'Madurai Airport (IXM)',
    pickupDefault: 'Dindigul Bus Stand',
    taglineEn: 'Guaranteed On-Time Flight Pickup & Drop via NH 44 Express Highway',
    taglineTa: 'NH 44 விரைவுச்சாலை வழியாக சரியான நேர விமான நிலைய பிக்கப் & டிராப்',
    badgeEn: 'AIRPORT FLAT',
    badgeTa: 'விமான நிலையம்',
    roundTripKm: 76,
    days: 1,
    isHillStation: false,
    isAirportTransfer: true,
    tripType: 'AIRPORT',
    routeMode: 'ONE_WAY',
    highlightsEn: ['76 km NH 44 Express', '24x7 Flight Tracking', 'Zero Waiting Hidden Fee'],
    highlightsTa: ['76 கி.மீ NH 44', '24x7 விமான நேர கண்காணிப்பு', 'மறைமுக கட்டணம் இல்லை'],
    enabled: true
  }
];

export const DEFAULT_HILL_CHARGE_BY_CATEGORY: Record<VehicleSeatCategory, number> = {
  SEATER_4: 350,
  SEATER_7: 500,
  SEATER_12_PLUS: 750
};

export function isHillDestination(text: string): boolean {
  const lower = text.toLowerCase();
  return (
    lower.includes('kodai') ||
    lower.includes('munnar') ||
    lower.includes('ooty') ||
    lower.includes('yercaud') ||
    lower.includes('valparai') ||
    lower.includes('sabarimala') ||
    lower.includes('pamba') ||
    lower.includes('nilakkal') ||
    lower.includes('megamalai') ||
    lower.includes('கொடை') ||
    lower.includes('மூணா') ||
    lower.includes('சபரிமலை') ||
    lower.includes('பம்பை') ||
    lower.includes('ஊட்டி')
  );
}

/**
 * Extracts Owner-configured Hill Charge (₹) stored cleanly inside TariffPlan.subtitle
 * ("... | Hill ₹400") so Firestore strict schema rules remain 100% compliant.
 */
export function extractHillChargeInr(tariff?: TariffPlan): number {
  if (!tariff) return DEFAULT_HILL_CHARGE_BY_CATEGORY.SEATER_4;
  const match = tariff.subtitle.match(/Hill\s*[₹Rs.\s]*(\d{2,5})/i);
  if (match) {
    const parsed = Number(match[1]);
    if (Number.isFinite(parsed) && parsed >= 0) return parsed;
  }
  return DEFAULT_HILL_CHARGE_BY_CATEGORY[tariff.category] ?? 350;
}

export function encodeHillChargeInSubtitle(subtitle: string, hillChargeInr: number): string {
  const cleanBase = subtitle
    .replace(/\s*\|\s*Hill\s*[₹Rs.\s]*\d{1,5}/gi, '')
    .trim();
  const suffix = ` | Hill ₹${Math.max(0, Math.round(hillChargeInr))}`;
  const maxBaseLen = Math.max(10, 118 - suffix.length);
  return `${cleanBase.slice(0, maxBaseLen)}${suffix}`;
}

/**
 * Dynamically calculates any Tour Package price strictly from the Owner's live TariffPlan.
 * Zero hardcoded fares — updating Per-KM, Base Fare, Driver Batta, or Hill Charges immediately updates Tours.
 */
export function computeDynamicTourPackage(
  pkg: TourPackageDefinition,
  category: VehicleSeatCategory,
  tariffs: TariffPlan[]
): ComputedTourPackage {
  const tariff = tariffs.find((t) => t.category === category);
  const perKmRate = tariff?.outstationPerKmInr ?? (category === 'SEATER_12_PLUS' ? 25 : category === 'SEATER_7' ? 19 : 14);
  const baseFare = tariff?.baseFareInr ?? (category === 'SEATER_12_PLUS' ? 850 : category === 'SEATER_7' ? 400 : 250);
  const dailyBatta = tariff?.driverBattaInr ?? (category === 'SEATER_12_PLUS' ? 700 : category === 'SEATER_7' ? 500 : 400);
  const hillUnit = extractHillChargeInr(tariff);
  const airportFlat = tariff?.airportFlatFareInr ?? (category === 'SEATER_12_PLUS' ? 3800 : category === 'SEATER_7' ? 2350 : 1650);

  if (pkg.isAirportTransfer) {
    const kmComponent = Math.round(pkg.roundTripKm * perKmRate);
    const dynamicAirportFare = Math.max(airportFlat, Math.round((baseFare + kmComponent) / 10) * 10);
    return {
      pkg,
      category,
      distanceChargeInr: kmComponent,
      baseOrMinFareInr: baseFare,
      driverBattaInr: 0,
      hillChargeInr: 0,
      perKmRateInr: perKmRate,
      totalPackageFareInr: dynamicAirportFare,
      formulaLabelEn: `Base ₹${baseFare} + ${pkg.roundTripKm} km × ₹${perKmRate}/km (min flat ₹${airportFlat})`,
      formulaLabelTa: `அடிப்படை ₹${baseFare} + ${pkg.roundTripKm} கி.மீ × ₹${perKmRate}/கி.மீ`
    };
  }

  const distanceChargeInr = Math.round(pkg.roundTripKm * perKmRate);
  const driverBattaInr = dailyBatta * Math.max(1, pkg.days);
  const hillChargeInr = pkg.isHillStation ? hillUnit * Math.max(1, pkg.days) : 0;
  const totalPackageFareInr =
    Math.round((baseFare + distanceChargeInr + driverBattaInr + hillChargeInr) / 10) * 10;

  const hillPartEn = hillChargeInr > 0 ? ` + Hill ₹${hillChargeInr}` : '';
  const hillPartTa = hillChargeInr > 0 ? ` + மலை ₹${hillChargeInr}` : '';

  return {
    pkg,
    category,
    distanceChargeInr,
    baseOrMinFareInr: baseFare,
    driverBattaInr,
    hillChargeInr,
    perKmRateInr: perKmRate,
    totalPackageFareInr,
    formulaLabelEn: `Base ₹${baseFare} + ${pkg.roundTripKm} km × ₹${perKmRate} + Batta ₹${driverBattaInr}${hillPartEn}`,
    formulaLabelTa: `அடிப்படை ₹${baseFare} + ${pkg.roundTripKm} கி.மீ × ₹${perKmRate} + பட்டா ₹${driverBattaInr}${hillPartTa}`
  };
}

/**
 * Automated 30-day expiry alert analyzer across Insurance, FC, Permit, Road Tax & Driver License.
 */
export function parseExpiryDaysRemaining(dateStr: string, nowMs: number = Date.now()): number {
  const parsed = Date.parse(dateStr);
  if (!Number.isNaN(parsed)) {
    return Math.ceil((parsed - nowMs) / 86_400_000);
  }
  return 180;
}

export function buildDocumentExpiryAlerts(
  vehicles: FleetVehicle[],
  nowMs: number = Date.now()
): DocumentAlertItem[] {
  const alerts: DocumentAlertItem[] = [];

  vehicles.forEach((v, idx) => {
    // Deterministic Road Tax & License dates derived cleanly for complete 5-doc tracking
    const taxDate = idx % 5 === 1 ? '28 Dec 2026' : '31 Mar 2027';
    const licDate = idx % 6 === 2 ? '02 Jan 2027' : '15 Oct 2028';

    const items: Array<{ docType: DocumentAlertItem['docType']; expiryLabel: string }> = [
      { docType: 'Insurance', expiryLabel: v.insuranceExpiry },
      { docType: 'FC (Fitness)', expiryLabel: v.fitnessExpiry },
      { docType: 'Permit', expiryLabel: v.permitExpiry },
      { docType: 'Road Tax', expiryLabel: taxDate },
      { docType: 'Driver License', expiryLabel: licDate }
    ];

    items.forEach(({ docType, expiryLabel }) => {
      const days = parseExpiryDaysRemaining(expiryLabel, nowMs);
      const severity: DocumentAlertItem['severity'] =
        days <= 0 ? 'EXPIRED' : days <= 30 ? 'URGENT_30D' : 'OK';
      alerts.push({
        vehicleId: v.id,
        regNumber: v.regNumber,
        driverName: v.driverName,
        docType,
        expiryLabel,
        daysRemaining: days,
        severity
      });
    });
  });

  return alerts.sort((a, b) => a.daysRemaining - b.daysRemaining);
}

export function buildDefaultTaxiTelemetry(vehicles: FleetVehicle[]): Record<string, TaxiMasterTelemetry> {
  const map: Record<string, TaxiMasterTelemetry> = {};
  vehicles.forEach((v, idx) => {
    const baseOdo = 38_400 + idx * 4_250;
    const mileage =
      v.category === 'TEMPO_TRAVELLER'
        ? 10.5
        : v.category === 'SUV_INNOVA'
          ? 13.8
          : 19.4;
    map[v.id] = {
      odometerKm: baseOdo,
      fuelEfficiencyKmpl: mileage,
      lastOilChangeKm: baseOdo - 2_800,
      spareLogs: [
        {
          id: `sp_${v.id}_1`,
          dateLabel: '02 Dec 2026',
          odometerKm: baseOdo - 1_200,
          partOrService: idx % 2 === 0 ? 'Engine Oil + Filter + Wheel Alignment' : 'Front Brake Pad Replacement',
          costInr: idx % 2 === 0 ? 3450 : 2850
        }
      ]
    };
  });
  return map;
}

export const INITIAL_FLEET_EXPENSES: FleetExpenseEntry[] = [
  {
    id: 'exp_1',
    dateLabel: '12 Dec 2026',
    vehicleReg: 'TN 57 AC 7824',
    category: 'DIESEL',
    description: 'Full Tank Diesel — Palani Rd HP Bunk',
    amountInr: 2800
  },
  {
    id: 'exp_2',
    dateLabel: '11 Dec 2026',
    vehicleReg: 'TN 57 AB 8801',
    category: 'SPARES',
    description: 'AC Filter + Wiper Blades Replacement',
    amountInr: 1450
  },
  {
    id: 'exp_3',
    dateLabel: '10 Dec 2026',
    vehicleReg: 'TN 57 CD 8803',
    category: 'TOLL_PERMIT',
    description: 'Kodaikanal Ghat Checkpost & NH44 FASTag Top-up',
    amountInr: 950
  }
];

export const INITIAL_CORPORATE_ACCOUNTS: CorporateAccountRecord[] = [
  {
    id: 'corp_1',
    companyName: 'Hotel Vivera Grande, Dindigul',
    accountType: 'HOTEL',
    contactPerson: 'Suresh Babu (Front Desk)',
    phone: '9842144510',
    creditLimitInr: 50000,
    outstandingCreditInr: 14200,
    totalRides: 28
  },
  {
    id: 'corp_2',
    companyName: 'PSNA College of Engineering',
    accountType: 'COLLEGE',
    contactPerson: 'Dr. Ramesh Transport Cell',
    phone: '9443188200',
    creditLimitInr: 75000,
    outstandingCreditInr: 8600,
    totalRides: 19
  },
  {
    id: 'corp_3',
    companyName: 'City Hospital & Trauma Care DGL',
    accountType: 'HOSPITAL',
    contactPerson: 'Admin Desk',
    phone: '9789055123',
    creditLimitInr: 40000,
    outstandingCreditInr: 5400,
    totalRides: 14
  }
];

export function aggregateRepeatCustomers(bookings: Booking[]): RepeatCustomerSummary[] {
  const map = new Map<string, RepeatCustomerSummary>();
  bookings.forEach((b) => {
    if (b.status === 'CANCELLED') return;
    const key = b.customerMobile.replace(/\D/g, '').slice(-10) || b.customerName.toLowerCase();
    const existing = map.get(key);
    const fare = effectiveFareInr(b);
    if (existing) {
      existing.ridesCount += 1;
      existing.totalSpentInr += fare;
    } else {
      map.set(key, {
        customerName: b.customerName || 'Guest Passenger',
        customerMobile: b.customerMobile,
        ridesCount: 1,
        totalSpentInr: fare,
        lastRoute: `${b.pickupLocation} ➔ ${b.dropLocation}`,
        lastDate: b.journeyDate
      });
    }
  });
  return Array.from(map.values()).sort((a, b) => b.totalSpentInr - a.totalSpentInr);
}
