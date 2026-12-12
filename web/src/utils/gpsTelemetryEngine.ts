import { FleetVehicle } from '../types/maxtrack';
import { TaxiMasterTelemetry } from './tourAndTariffEngine';

export const MOVING_SPEED_THRESHOLD_KMH = 3.0;
export const DISCREPANCY_TOLERANCE_KM = 5.0;
const STORAGE_KEY = 'maxtrack_gps_telemetry_v1';

export type MotionState = 'MOVING' | 'IDLE_PARKED';
export type ShiftAuditStatus = 'PENDING' | 'VERIFIED' | 'DISCREPANCY_FLAGGED';
export type TelemetryLogType = 'STOPPAGE' | 'MOVEMENT' | 'SHIFT_START' | 'SHIFT_END';

export interface TelemetryLandmark {
  nameEn: string;
  nameTa: string;
  routeEn: string;
  latitude: number;
  longitude: number;
}

export const DINDIGUL_TELEMETRY_LANDMARKS: TelemetryLandmark[] = [
  { nameEn: 'Dindigul Bus Stand', nameTa: 'திண்டுக்கல் பஸ் ஸ்டாண்ட்', routeEn: 'NH-44 Town Center', latitude: 10.3673, longitude: 77.9803 },
  { nameEn: 'Dindigul Railway Junction', nameTa: 'திண்டுக்கல் ரயில் நிலையம்', routeEn: 'Station Road', latitude: 10.3541, longitude: 77.9718 },
  { nameEn: 'Malaikottai Rock Fort', nameTa: 'திண்டுக்கல் மலைக்கோட்டை', routeEn: 'Fort Main Road', latitude: 10.3624, longitude: 77.9695 },
  { nameEn: 'Oddanchatram', nameTa: 'ஒட்டன்சத்திரம்', routeEn: 'NH-83 Palani Highway', latitude: 10.4833, longitude: 77.7500 },
  { nameEn: 'Palani Temple Town', nameTa: 'பழனி முருகன் கோவில்', routeEn: 'NH-83 Palani Road', latitude: 10.4500, longitude: 77.5161 },
  { nameEn: 'Chinnalapatti Bypass', nameTa: 'சின்னாளபட்டி பைபாஸ்', routeEn: 'NH-44 Madurai Highway', latitude: 10.2738, longitude: 77.9265 },
  { nameEn: 'Kodai Road Toll Plaza', nameTa: 'கொடைரோடு டோல்கேட்', routeEn: 'NH-44 Madurai Highway', latitude: 10.2000, longitude: 77.9250 },
  { nameEn: 'Batlagundu', nameTa: 'வத்தலகுண்டு', routeEn: 'SH-36 Kodaikanal Ghat Road', latitude: 10.1636, longitude: 77.7590 },
  { nameEn: 'Kodaikanal Ghat', nameTa: 'கொடைக்கானல் மலைப்பாதை', routeEn: 'Kodaikanal Ghat Road', latitude: 10.2381, longitude: 77.4892 },
  { nameEn: 'Vedasandur', nameTa: 'வேடசந்தூர்', routeEn: 'NH-44 Karur Highway', latitude: 10.5310, longitude: 77.9490 },
  { nameEn: 'Natham Road', nameTa: 'நத்தம் சாலை', routeEn: 'SH-35 Natham Highway', latitude: 10.2280, longitude: 78.2330 },
  { nameEn: 'Sempatti Junction', nameTa: 'செம்பட்டி சந்திப்பு', routeEn: 'NH-83 / SH-36 Junction', latitude: 10.2890, longitude: 77.8780 },
  { nameEn: 'Nilakottai', nameTa: 'நிலக்கோட்டை', routeEn: 'SH-36 Madurai Link', latitude: 10.1650, longitude: 77.8520 },
  { nameEn: 'Madurai Airport (IXM)', nameTa: 'மதுரை விமான நிலையம்', routeEn: 'NH-44 Airport Corridor', latitude: 9.8345, longitude: 78.0934 },
  { nameEn: 'Trichy Bypass NH-38', nameTa: 'திருச்சி பைபாஸ் NH-38', routeEn: 'NH-38 Trichy Highway', latitude: 10.7905, longitude: 78.7047 }
];

export interface TelemetryLogEntry {
  id: string;
  type: TelemetryLogType;
  locationNameEn: string;
  locationNameTa: string;
  latitude: number;
  longitude: number;
  startTimestampMillis: number;
  endTimestampMillis: number;
  durationSeconds: number;
  distanceKm: number;
  avgSpeedKmh: number;
}

export interface VehicleShiftTelemetry {
  vehicleId: string;
  regNumber: string;
  driverName: string;
  shiftActive: boolean;
  shiftStartedAtMillis: number | null;
  shiftEndedAtMillis: number | null;
  morningOdometerKm: number;
  gpsDistanceKm: number;
  liveCurrentOdometerKm: number;
  manualClosingOdometerKm: number | null;
  currentSpeedKmh: number;
  motionState: MotionState;
  movingSeconds: number;
  stoppageSeconds: number;
  currentStoppageSeconds: number;
  currentStoppageStartMillis: number | null;
  currentLocationNameEn: string;
  currentLocationNameTa: string;
  lastLatitude: number;
  lastLongitude: number;
  bearingDegrees?: number;
  lastFixTimestampMillis: number | null;
  auditStatus: ShiftAuditStatus;
  discrepancyKm: number;
  discrepancyNote: string;
  verifiedAtMillis: number | null;
  logs: TelemetryLogEntry[];
}

export interface GpsFixSample {
  latitude: number;
  longitude: number;
  speedKmh: number;
  bearingDegrees?: number;
  timestampMillis: number;
  locationNameEn?: string;
  locationNameTa?: string;
}

export interface DemoRideWaypoint {
  latitude: number;
  longitude: number;
  speedKmh: number;
  locationNameEn: string;
  locationNameTa: string;
  routeName: string;
}

export const DINDIGUL_DEMO_RIDE_WAYPOINTS: DemoRideWaypoint[] = [
  {
    latitude: 10.3673,
    longitude: 77.9803,
    speedKmh: 28,
    locationNameEn: 'Dindigul Bus Stand',
    locationNameTa: 'திண்டுக்கல் பஸ் ஸ்டாண்ட்',
    routeName: 'NH-44 Town Center'
  },
  {
    latitude: 10.3649,
    longitude: 77.9752,
    speedKmh: 38,
    locationNameEn: 'Round Road Junction',
    locationNameTa: 'ரவுண்ட் ரோடு சந்திப்பு',
    routeName: 'Palani Main Road'
  },
  {
    latitude: 10.3624,
    longitude: 77.9695,
    speedKmh: 44,
    locationNameEn: 'Malaikottai Rock Fort',
    locationNameTa: 'திண்டுக்கல் மலைக்கோட்டை',
    routeName: 'Fort Main Road'
  },
  {
    latitude: 10.3768,
    longitude: 77.9460,
    speedKmh: 52,
    locationNameEn: 'Collectorate Bypass',
    locationNameTa: 'ஆட்சியர் அலுவலகம் பைபாஸ்',
    routeName: 'NH-83 Palani Highway'
  },
  {
    latitude: 10.3985,
    longitude: 77.9120,
    speedKmh: 58,
    locationNameEn: 'Reddiyarchatram',
    locationNameTa: 'ரெட்டியார்சத்திரம்',
    routeName: 'NH-83 Palani Highway'
  },
  {
    latitude: 10.4265,
    longitude: 77.8740,
    speedKmh: 62,
    locationNameEn: 'Kamatchipuram',
    locationNameTa: 'காமாட்சிபுரம்',
    routeName: 'NH-83 Palani Highway'
  },
  {
    latitude: 10.4590,
    longitude: 77.8120,
    speedKmh: 60,
    locationNameEn: 'Chatrappatti',
    locationNameTa: 'சத்திரப்பட்டி',
    routeName: 'NH-83 Palani Highway'
  },
  {
    latitude: 10.4833,
    longitude: 77.7500,
    speedKmh: 2,
    locationNameEn: 'Oddanchatram Toll Halt',
    locationNameTa: 'ஒட்டன்சத்திரம் நிறுத்தம்',
    routeName: 'NH-83 Palani Highway'
  },
  {
    latitude: 10.4782,
    longitude: 77.6940,
    speedKmh: 54,
    locationNameEn: 'Thoppampatti',
    locationNameTa: 'தொப்பம்பட்டி',
    routeName: 'NH-83 Palani Road'
  },
  {
    latitude: 10.4640,
    longitude: 77.6120,
    speedKmh: 58,
    locationNameEn: 'Neikarapatti',
    locationNameTa: 'நெய்க்காரப்பட்டி',
    routeName: 'NH-83 Palani Road'
  },
  {
    latitude: 10.4535,
    longitude: 77.5520,
    speedKmh: 46,
    locationNameEn: 'Palani Bypass',
    locationNameTa: 'பழனி பைபாஸ்',
    routeName: 'NH-83 Palani Road'
  },
  {
    latitude: 10.4500,
    longitude: 77.5161,
    speedKmh: 30,
    locationNameEn: 'Palani Murugan Temple',
    locationNameTa: 'பழனி முருகன் கோவில்',
    routeName: 'Palani Giri Veethi'
  }
];

export function round1(val: number): number {
  return Math.round(val * 10) / 10;
}

export function computeBearingDegrees(
  lat1: number,
  lng1: number,
  lat2: number,
  lng2: number,
  fallbackBearing = 0
): number {
  if (Math.abs(lat2 - lat1) < 1e-6 && Math.abs(lng2 - lng1) < 1e-6) {
    return fallbackBearing;
  }
  const toRad = (deg: number) => (deg * Math.PI) / 180;
  const toDeg = (rad: number) => (rad * 180) / Math.PI;
  const phi1 = toRad(lat1);
  const phi2 = toRad(lat2);
  const dLambda = toRad(lng2 - lng1);
  const y = Math.sin(dLambda) * Math.cos(phi2);
  const x =
    Math.cos(phi1) * Math.sin(phi2) -
    Math.sin(phi1) * Math.cos(phi2) * Math.cos(dLambda);
  const theta = Math.atan2(y, x);
  return round1(((toDeg(theta) % 360) + 360) % 360);
}

export function haversineDistanceKm(
  lat1: number,
  lng1: number,
  lat2: number,
  lng2: number
): number {
  const toRad = (deg: number) => (deg * Math.PI) / 180;
  const R = 6371.0;
  const dLat = toRad(lat2 - lat1);
  const dLng = toRad(lng2 - lng1);
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos(toRad(lat1)) *
      Math.cos(toRad(lat2)) *
      Math.sin(dLng / 2) *
      Math.sin(dLng / 2);
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
  return R * c;
}

export function resolveTelemetryLandmark(lat: number, lng: number): TelemetryLandmark {
  let best = DINDIGUL_TELEMETRY_LANDMARKS[0];
  let bestDist = Number.POSITIVE_INFINITY;
  for (const lm of DINDIGUL_TELEMETRY_LANDMARKS) {
    const d = haversineDistanceKm(lat, lng, lm.latitude, lm.longitude);
    if (d < bestDist) {
      bestDist = d;
      best = lm;
    }
  }
  return best;
}

export function formatDurationCompact(totalSeconds: number, isTamil = false): string {
  const secs = Math.max(0, Math.round(totalSeconds));
  const hrs = Math.floor(secs / 3600);
  const mins = Math.floor((secs % 3600) / 60);
  const remSecs = secs % 60;
  if (hrs > 0) {
    return isTamil ? `${hrs}மணி ${mins}நிமி` : `${hrs}h ${mins}m`;
  }
  if (mins > 0) {
    return isTamil ? `${mins} நிமி` : `${mins}m`;
  }
  return isTamil ? `${remSecs} விநாடி` : `${remSecs}s`;
}

export function formatStoppageMinutes(totalSeconds: number): number {
  if (totalSeconds <= 0) return 0;
  return Math.max(1, Math.round(totalSeconds / 60));
}

export function formatTimeHhMm(timestampMillis: number): string {
  const d = new Date(timestampMillis);
  const hh = String(d.getHours()).padStart(2, '0');
  const mm = String(d.getMinutes()).padStart(2, '0');
  return `${hh}:${mm}`;
}

export function formatStoppageDescription(
  entry: Pick<TelemetryLogEntry, 'durationSeconds' | 'locationNameEn' | 'locationNameTa'>,
  isTamil: boolean
): string {
  const mins = formatStoppageMinutes(entry.durationSeconds);
  if (isTamil) {
    return `${entry.locationNameTa} அருகே ${mins} நிமிடம் நின்றது`;
  }
  return `Parked ${mins} mins near ${entry.locationNameEn}`;
}

export function formatRadarBadgeText(telemetry: VehicleShiftTelemetry, isTamil: boolean): string {
  if (telemetry.motionState === 'MOVING' && telemetry.currentSpeedKmh > MOVING_SPEED_THRESHOLD_KMH) {
    const spd = Math.round(telemetry.currentSpeedKmh);
    return isTamil ? `ஓடுகிறது (${spd} km/h)` : `MOVING (${spd} km/h)`;
  }
  const idleMins = Math.max(1, Math.round((telemetry.currentStoppageSeconds || telemetry.stoppageSeconds) / 60));
  const loc = isTamil ? telemetry.currentLocationNameTa : telemetry.currentLocationNameEn;
  return isTamil ? `நிறுத்தம் (${idleMins}நிமி @ ${loc})` : `IDLE / PARKED (${idleMins}m @ ${loc})`;
}

export function computeDiscrepancy(
  morningOdometerKm: number,
  gpsDistanceKm: number,
  manualClosingOdometerKm: number | null
): { discrepancyKm: number; exceedsTolerance: boolean } {
  if (manualClosingOdometerKm == null || !Number.isFinite(manualClosingOdometerKm)) {
    return { discrepancyKm: 0, exceedsTolerance: false };
  }
  const manualDrivenKm = Math.max(0, manualClosingOdometerKm - morningOdometerKm);
  const diff = round1(manualDrivenKm - gpsDistanceKm);
  return {
    discrepancyKm: diff,
    exceedsTolerance: Math.abs(diff) > DISCREPANCY_TOLERANCE_KM
  };
}

export function buildInitialVehicleTelemetryMap(
  vehicles: FleetVehicle[],
  taxiTelemetry: Record<string, TaxiMasterTelemetry> = {},
  nowMillis: number = Date.now()
): Record<string, VehicleShiftTelemetry> {
  const result: Record<string, VehicleShiftTelemetry> = {};

  vehicles.forEach((v, idx) => {
    const baseOdo = taxiTelemetry[v.id]?.odometerKm ?? 42000 + idx * 1450;
    const isMoving =
      v.availabilityStatus === 'ON_TRIP' && v.speedKmh > MOVING_SPEED_THRESHOLD_KMH;
    const landmark = resolveTelemetryLandmark(v.latitude, v.longitude);
    const locEn = v.currentLocationName?.trim() || landmark.nameEn;
    const locTa = landmark.nameTa;

    // Derive honest baseline shift counters from vehicle status so all 20 cabs show meaningful radar & audit rows
    const gpsKmToday = isMoving
      ? round1(28.4 + (idx % 7) * 9.3)
      : v.onDuty
        ? round1(12.2 + (idx % 5) * 6.5)
        : 0;
    const movingSecs = isMoving ? 2700 + (idx % 5) * 720 : v.onDuty ? 1320 + (idx % 4) * 420 : 0;
    const idleMins = isMoving ? 8 + (idx % 6) : 12 + (idx % 14);
    const stoppageSecs = idleMins * 60;
    const currentStopSecs = isMoving ? 0 : idleMins * 60;

    const shiftStart = nowMillis - (movingSecs + stoppageSecs) * 1000;
    const stopStart = nowMillis - currentStopSecs * 1000;
    const logs: TelemetryLogEntry[] = [];

    if (gpsKmToday > 0 || v.onDuty) {
      logs.push({
        id: `log_${v.id}_start`,
        type: 'SHIFT_START',
        locationNameEn: 'Dindigul Bus Stand',
        locationNameTa: 'திண்டுக்கல் பஸ் ஸ்டாண்ட்',
        latitude: 10.3673,
        longitude: 77.9803,
        startTimestampMillis: shiftStart,
        endTimestampMillis: shiftStart,
        durationSeconds: 0,
        distanceKm: 0,
        avgSpeedKmh: 0
      });
    }

    if (movingSecs > 0) {
      logs.push({
        id: `log_${v.id}_move_1`,
        type: 'MOVEMENT',
        locationNameEn: locEn,
        locationNameTa: locTa,
        latitude: v.latitude,
        longitude: v.longitude,
        startTimestampMillis: shiftStart,
        endTimestampMillis: isMoving ? nowMillis : stopStart,
        durationSeconds: movingSecs,
        distanceKm: gpsKmToday,
        avgSpeedKmh: isMoving ? Math.max(24, v.speedKmh) : 38
      });
    }

    if (!isMoving && v.onDuty) {
      logs.push({
        id: `log_${v.id}_stop_1`,
        type: 'STOPPAGE',
        locationNameEn: locEn,
        locationNameTa: locTa,
        latitude: v.latitude,
        longitude: v.longitude,
        startTimestampMillis: stopStart,
        endTimestampMillis: nowMillis,
        durationSeconds: currentStopSecs,
        distanceKm: 0,
        avgSpeedKmh: 0
      });
    }

    result[v.id] = {
      vehicleId: v.id,
      regNumber: v.regNumber,
      driverName: v.driverName,
      shiftActive: v.gpsActive || isMoving,
      shiftStartedAtMillis: gpsKmToday > 0 || v.onDuty ? shiftStart : null,
      shiftEndedAtMillis: null,
      morningOdometerKm: baseOdo,
      gpsDistanceKm: gpsKmToday,
      liveCurrentOdometerKm: round1(baseOdo + gpsKmToday),
      manualClosingOdometerKm: null,
      currentSpeedKmh: isMoving ? v.speedKmh : 0,
      motionState: isMoving ? 'MOVING' : 'IDLE_PARKED',
      movingSeconds: movingSecs,
      stoppageSeconds: stoppageSecs,
      currentStoppageSeconds: currentStopSecs,
      currentStoppageStartMillis: isMoving ? null : stopStart,
      currentLocationNameEn: locEn,
      currentLocationNameTa: locTa,
      lastLatitude: v.latitude,
      lastLongitude: v.longitude,
      bearingDegrees: isMoving ? (idx * 37) % 360 : 0,
      lastFixTimestampMillis: v.gpsActive || isMoving ? nowMillis : null,
      auditStatus: 'PENDING',
      discrepancyKm: 0,
      discrepancyNote: '',
      verifiedAtMillis: null,
      logs
    };
  });

  return result;
}

export function loadPersistedTelemetryMap(): Record<string, VehicleShiftTelemetry> {
  if (typeof window === 'undefined') return {};
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return {};
    const parsed = JSON.parse(raw) as Record<string, VehicleShiftTelemetry>;
    return parsed && typeof parsed === 'object' ? parsed : {};
  } catch {
    return {};
  }
}

export function savePersistedTelemetryMap(map: Record<string, VehicleShiftTelemetry>): void {
  if (typeof window === 'undefined') return;
  try {
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(map));
  } catch {
    // Ignore quota errors in private mode
  }
}

export function startDriverShiftRecord(
  existing: VehicleShiftTelemetry | undefined,
  vehicle: FleetVehicle,
  morningOdometerKm: number,
  nowMillis: number = Date.now()
): VehicleShiftTelemetry {
  const safeOdo = Math.max(0, Math.round(morningOdometerKm));
  const lm = resolveTelemetryLandmark(vehicle.latitude, vehicle.longitude);
  const startLog: TelemetryLogEntry = {
    id: `shift_start_${vehicle.id}_${nowMillis}`,
    type: 'SHIFT_START',
    locationNameEn: lm.nameEn,
    locationNameTa: lm.nameTa,
    latitude: vehicle.latitude,
    longitude: vehicle.longitude,
    startTimestampMillis: nowMillis,
    endTimestampMillis: nowMillis,
    durationSeconds: 0,
    distanceKm: 0,
    avgSpeedKmh: 0
  };

  return {
    vehicleId: vehicle.id,
    regNumber: vehicle.regNumber,
    driverName: vehicle.driverName,
    shiftActive: true,
    shiftStartedAtMillis: nowMillis,
    shiftEndedAtMillis: null,
    morningOdometerKm: safeOdo,
    gpsDistanceKm: 0,
    liveCurrentOdometerKm: safeOdo,
    manualClosingOdometerKm: null,
    currentSpeedKmh: 0,
    motionState: 'IDLE_PARKED',
    movingSeconds: 0,
    stoppageSeconds: 0,
    currentStoppageSeconds: 0,
    currentStoppageStartMillis: nowMillis,
    currentLocationNameEn: lm.nameEn,
    currentLocationNameTa: lm.nameTa,
    lastLatitude: vehicle.latitude,
    lastLongitude: vehicle.longitude,
    bearingDegrees: existing?.bearingDegrees ?? 0,
    lastFixTimestampMillis: nowMillis,
    auditStatus: 'PENDING',
    discrepancyKm: 0,
    discrepancyNote: '',
    verifiedAtMillis: null,
    logs: [startLog, ...(existing?.logs ?? []).filter((l) => l.type === 'SHIFT_END').slice(0, 0)]
  };
}

export function applyGpsFixToTelemetry(
  record: VehicleShiftTelemetry,
  fix: GpsFixSample
): VehicleShiftTelemetry {
  const lm = resolveTelemetryLandmark(fix.latitude, fix.longitude);
  const locEn = fix.locationNameEn?.trim() || lm.nameEn;
  const locTa = fix.locationNameTa?.trim() || lm.nameTa;

  const prevTs = record.lastFixTimestampMillis;
  const deltaSeconds =
    prevTs != null && fix.timestampMillis > prevTs
      ? Math.min(3600, Math.round((fix.timestampMillis - prevTs) / 1000))
      : 0;

  const rawDeltaKm =
    prevTs != null
      ? haversineDistanceKm(record.lastLatitude, record.lastLongitude, fix.latitude, fix.longitude)
      : 0;

  // Derive speed from delta distance if GPS sensor didn't populate speed
  let effectiveSpeedKmh = Number.isFinite(fix.speedKmh) ? Math.max(0, fix.speedKmh) : 0;
  if (effectiveSpeedKmh <= 0.5 && deltaSeconds > 0 && rawDeltaKm >= 0.025) {
    const implied = rawDeltaKm / (deltaSeconds / 3600);
    if (implied <= 180) {
      effectiveSpeedKmh = round1(implied);
    }
  }

  const nextMotionState: MotionState =
    effectiveSpeedKmh > MOVING_SPEED_THRESHOLD_KMH ? 'MOVING' : 'IDLE_PARKED';

  // Filter stationary GPS jitter (< 15m while parked) & impossible teleport spikes (> 220 km/h)
  const impliedSpeed = deltaSeconds > 0 ? rawDeltaKm / (deltaSeconds / 3600) : 0;
  const isGlitchJump = deltaSeconds > 0 && deltaSeconds < 30 && impliedSpeed > 220;
  const addedDistanceKm =
    !isGlitchJump && (nextMotionState === 'MOVING' ? rawDeltaKm >= 0.005 : rawDeltaKm >= 0.03)
      ? rawDeltaKm
      : 0;

  const nextGpsDistanceKm = round1(record.gpsDistanceKm + addedDistanceKm);
  const nextLiveOdo = round1(record.morningOdometerKm + nextGpsDistanceKm);

  const nextMovingSeconds =
    nextMotionState === 'MOVING' ? record.movingSeconds + deltaSeconds : record.movingSeconds;
  const nextStoppageSeconds =
    nextMotionState === 'IDLE_PARKED' ? record.stoppageSeconds + deltaSeconds : record.stoppageSeconds;

  let nextCurrentStopStart = record.currentStoppageStartMillis;
  let nextCurrentStopSeconds = record.currentStoppageSeconds;
  const nextLogs = record.logs.map((l) => ({ ...l }));

  if (nextMotionState === 'IDLE_PARKED') {
    if (record.motionState !== 'IDLE_PARKED' || nextCurrentStopStart == null) {
      nextCurrentStopStart = prevTs ?? fix.timestampMillis;
      nextCurrentStopSeconds = deltaSeconds;
      nextLogs.push({
        id: `stop_${record.vehicleId}_${fix.timestampMillis}`,
        type: 'STOPPAGE',
        locationNameEn: locEn,
        locationNameTa: locTa,
        latitude: fix.latitude,
        longitude: fix.longitude,
        startTimestampMillis: nextCurrentStopStart,
        endTimestampMillis: fix.timestampMillis,
        durationSeconds: nextCurrentStopSeconds,
        distanceKm: 0,
        avgSpeedKmh: 0
      });
    } else {
      nextCurrentStopSeconds = Math.max(
        record.currentStoppageSeconds + deltaSeconds,
        Math.round((fix.timestampMillis - nextCurrentStopStart) / 1000)
      );
      const lastLog = nextLogs[nextLogs.length - 1];
      if (lastLog && lastLog.type === 'STOPPAGE') {
        lastLog.endTimestampMillis = fix.timestampMillis;
        lastLog.durationSeconds = nextCurrentStopSeconds;
        lastLog.locationNameEn = locEn;
        lastLog.locationNameTa = locTa;
      } else {
        nextLogs.push({
          id: `stop_${record.vehicleId}_${fix.timestampMillis}`,
          type: 'STOPPAGE',
          locationNameEn: locEn,
          locationNameTa: locTa,
          latitude: fix.latitude,
          longitude: fix.longitude,
          startTimestampMillis: nextCurrentStopStart,
          endTimestampMillis: fix.timestampMillis,
          durationSeconds: nextCurrentStopSeconds,
          distanceKm: 0,
          avgSpeedKmh: 0
        });
      }
    }
  } else {
    // MOVING
    nextCurrentStopStart = null;
    nextCurrentStopSeconds = 0;
    const lastLog = nextLogs[nextLogs.length - 1];
    if (lastLog && lastLog.type === 'MOVEMENT') {
      lastLog.endTimestampMillis = fix.timestampMillis;
      lastLog.durationSeconds += deltaSeconds;
      lastLog.distanceKm = round1(lastLog.distanceKm + addedDistanceKm);
      lastLog.avgSpeedKmh = Math.round((lastLog.avgSpeedKmh + effectiveSpeedKmh) / 2);
      lastLog.locationNameEn = locEn;
      lastLog.locationNameTa = locTa;
      lastLog.latitude = fix.latitude;
      lastLog.longitude = fix.longitude;
    } else {
      nextLogs.push({
        id: `move_${record.vehicleId}_${fix.timestampMillis}`,
        type: 'MOVEMENT',
        locationNameEn: locEn,
        locationNameTa: locTa,
        latitude: fix.latitude,
        longitude: fix.longitude,
        startTimestampMillis: prevTs ?? fix.timestampMillis,
        endTimestampMillis: fix.timestampMillis,
        durationSeconds: deltaSeconds,
        distanceKm: round1(addedDistanceKm),
        avgSpeedKmh: Math.round(effectiveSpeedKmh)
      });
    }
  }

  const disc = computeDiscrepancy(
    record.morningOdometerKm,
    nextGpsDistanceKm,
    record.manualClosingOdometerKm
  );

  const nextBearingDegrees =
    fix.bearingDegrees != null && Number.isFinite(fix.bearingDegrees)
      ? Math.round(((fix.bearingDegrees % 360) + 360) % 360)
      : prevTs != null && rawDeltaKm >= 0.005
        ? computeBearingDegrees(
            record.lastLatitude,
            record.lastLongitude,
            fix.latitude,
            fix.longitude,
            record.bearingDegrees ?? 0
          )
        : record.bearingDegrees ?? 0;

  return {
    ...record,
    shiftActive: true,
    gpsDistanceKm: nextGpsDistanceKm,
    liveCurrentOdometerKm: nextLiveOdo,
    currentSpeedKmh: round1(effectiveSpeedKmh),
    motionState: nextMotionState,
    movingSeconds: nextMovingSeconds,
    stoppageSeconds: nextStoppageSeconds,
    currentStoppageSeconds: nextCurrentStopSeconds,
    currentStoppageStartMillis: nextCurrentStopStart,
    currentLocationNameEn: locEn,
    currentLocationNameTa: locTa,
    lastLatitude: fix.latitude,
    lastLongitude: fix.longitude,
    bearingDegrees: nextBearingDegrees,
    lastFixTimestampMillis: fix.timestampMillis,
    discrepancyKm: disc.discrepancyKm,
    auditStatus: disc.exceedsTolerance ? 'DISCREPANCY_FLAGGED' : record.auditStatus,
    logs: nextLogs.slice(-30)
  };
}

export function endDriverShiftRecord(
  record: VehicleShiftTelemetry,
  manualClosingOdometerKm?: number | null,
  nowMillis: number = Date.now()
): VehicleShiftTelemetry {
  const closing =
    manualClosingOdometerKm != null && Number.isFinite(manualClosingOdometerKm)
      ? Math.round(manualClosingOdometerKm)
      : record.manualClosingOdometerKm;
  const disc = computeDiscrepancy(record.morningOdometerKm, record.gpsDistanceKm, closing);
  const endLog: TelemetryLogEntry = {
    id: `shift_end_${record.vehicleId}_${nowMillis}`,
    type: 'SHIFT_END',
    locationNameEn: record.currentLocationNameEn,
    locationNameTa: record.currentLocationNameTa,
    latitude: record.lastLatitude,
    longitude: record.lastLongitude,
    startTimestampMillis: nowMillis,
    endTimestampMillis: nowMillis,
    durationSeconds: 0,
    distanceKm: record.gpsDistanceKm,
    avgSpeedKmh: 0
  };

  return {
    ...record,
    shiftActive: false,
    shiftEndedAtMillis: nowMillis,
    currentSpeedKmh: 0,
    motionState: 'IDLE_PARKED',
    manualClosingOdometerKm: closing,
    discrepancyKm: disc.discrepancyKm,
    auditStatus: disc.exceedsTolerance ? 'DISCREPANCY_FLAGGED' : record.auditStatus,
    discrepancyNote: disc.exceedsTolerance
      ? `Manual vs GPS mismatch: ${disc.discrepancyKm > 0 ? '+' : ''}${disc.discrepancyKm} km`
      : record.discrepancyNote,
    logs: [...record.logs, endLog].slice(-30)
  };
}

export function updateManualClosingOdometerRecord(
  record: VehicleShiftTelemetry,
  manualClosingOdometerKm: number
): VehicleShiftTelemetry {
  const safeClosing = Math.max(0, Math.round(manualClosingOdometerKm));
  const disc = computeDiscrepancy(record.morningOdometerKm, record.gpsDistanceKm, safeClosing);
  return {
    ...record,
    manualClosingOdometerKm: safeClosing,
    discrepancyKm: disc.discrepancyKm,
    auditStatus: disc.exceedsTolerance ? 'DISCREPANCY_FLAGGED' : 'PENDING',
    discrepancyNote: disc.exceedsTolerance
      ? `Discrepancy of ${disc.discrepancyKm > 0 ? '+' : ''}${disc.discrepancyKm} km (Manual vs GPS)`
      : 'Within ±5 km GPS tolerance'
  };
}

export function verifyShiftAuditRecord(
  record: VehicleShiftTelemetry,
  nowMillis: number = Date.now()
): VehicleShiftTelemetry {
  return {
    ...record,
    auditStatus: 'VERIFIED',
    verifiedAtMillis: nowMillis,
    discrepancyNote: record.discrepancyNote || 'Verified by Owner/Admin'
  };
}

export function flagShiftDiscrepancyRecord(
  record: VehicleShiftTelemetry,
  note?: string
): VehicleShiftTelemetry {
  return {
    ...record,
    auditStatus: 'DISCREPANCY_FLAGGED',
    discrepancyNote:
      note?.trim() ||
      (record.discrepancyKm !== 0
        ? `Flagged mismatch: ${record.discrepancyKm > 0 ? '+' : ''}${record.discrepancyKm} km`
        : 'Flagged by Owner/Admin for odometer inspection')
  };
}

export function resetDailyShiftRecord(
  vehicle: FleetVehicle,
  fallbackOdometerKm: number,
  nowMillis: number = Date.now()
): VehicleShiftTelemetry {
  const lm = resolveTelemetryLandmark(vehicle.latitude, vehicle.longitude);
  return {
    vehicleId: vehicle.id,
    regNumber: vehicle.regNumber,
    driverName: vehicle.driverName,
    shiftActive: false,
    shiftStartedAtMillis: null,
    shiftEndedAtMillis: null,
    morningOdometerKm: Math.max(0, Math.round(fallbackOdometerKm)),
    gpsDistanceKm: 0,
    liveCurrentOdometerKm: Math.max(0, Math.round(fallbackOdometerKm)),
    manualClosingOdometerKm: null,
    currentSpeedKmh: 0,
    motionState: 'IDLE_PARKED',
    movingSeconds: 0,
    stoppageSeconds: 0,
    currentStoppageSeconds: 0,
    currentStoppageStartMillis: nowMillis,
    currentLocationNameEn: lm.nameEn,
    currentLocationNameTa: lm.nameTa,
    lastLatitude: vehicle.latitude,
    lastLongitude: vehicle.longitude,
    bearingDegrees: 0,
    lastFixTimestampMillis: null,
    auditStatus: 'PENDING',
    discrepancyKm: 0,
    discrepancyNote: '',
    verifiedAtMillis: null,
    logs: []
  };
}
