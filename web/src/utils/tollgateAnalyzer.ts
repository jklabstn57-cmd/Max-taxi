import type { VehicleSeatCategory } from '../types/maxtrack';

export interface TollCorridorConfig {
  id: string;
  corridorNameEn: string;
  corridorNameTa: string;
  highwayCode: string;
  matchKeywords: string[];
  oneWayPlazaCount: number;
  plazaNamesEn: string[];
  plazaNamesTa: string[];
  sedanOneWayInr: number;
  sedanRoundTripInr: number;
  suvOneWayInr: number;
  suvRoundTripInr: number;
  tempoOneWayInr: number;
  tempoRoundTripInr: number;
  isGhatNoNhToll?: boolean;
}

export interface TollgateRemoteConfig {
  autoIncludeToll: boolean;
  tollBufferPercent: number;
  corridors: TollCorridorConfig[];
  updatedAtIso?: string;
}

export interface RouteTollAnalysis {
  corridorId: string;
  corridorNameEn: string;
  corridorNameTa: string;
  highwayCode: string;
  plazaCount: number;
  plazaNamesEn: string[];
  plazaNamesTa: string[];
  vehicleClassLabelEn: string;
  vehicleClassLabelTa: string;
  isRoundTrip: boolean;
  autoIncluded: boolean;
  baseTollInr: number;
  bufferPercent: number;
  bufferAmountInr: number;
  totalTollWithBufferInr: number;
  lineItemLabelTa: string;
  lineItemLabelEn: string;
}

export const TOLLGATE_STORAGE_KEY = 'maxtrack_tollgate_remote_config_v1';

export const DEFAULT_TOLL_CORRIDORS: TollCorridorConfig[] = [
  {
    id: 'corridor_madurai',
    corridorNameEn: 'Madurai & Madurai Airport',
    corridorNameTa: 'மதுரை & மதுரை ஏர்போர்ட்',
    highwayCode: 'NH-44',
    matchKeywords: ['madurai', 'ixm', 'meenakshi', 'thiruparankundram', 'alagar', 'மதுரை', 'மீனாட்சி'],
    oneWayPlazaCount: 1,
    plazaNamesEn: ['Kodai Road (Ammayanaickanur) Toll Plaza'],
    plazaNamesTa: ['கொடைரோடு (அம்மையநாயக்கனூர்) டோல்கேட்'],
    sedanOneWayInr: 85,
    sedanRoundTripInr: 130,
    suvOneWayInr: 135,
    suvRoundTripInr: 205,
    tempoOneWayInr: 280,
    tempoRoundTripInr: 420,
  },
  {
    id: 'corridor_palani',
    corridorNameEn: 'Palani Temple & Oddanchatram',
    corridorNameTa: 'பழனி கோயில் & ஒட்டன்சத்திரம்',
    highwayCode: 'NH-83 / SH-37',
    matchKeywords: ['palani', 'oddanchatram', 'பழனி', 'ஒட்டன்சத்திரம்'],
    oneWayPlazaCount: 1,
    plazaNamesEn: ['Oddanchatram Highway Toll Plaza'],
    plazaNamesTa: ['ஒட்டன்சத்திரம் நெடுஞ்சாலை டோல்கேட்'],
    sedanOneWayInr: 55,
    sedanRoundTripInr: 85,
    suvOneWayInr: 85,
    suvRoundTripInr: 130,
    tempoOneWayInr: 175,
    tempoRoundTripInr: 265,
  },
  {
    id: 'corridor_trichy',
    corridorNameEn: 'Trichy, Srirangam & Trichy Airport',
    corridorNameTa: 'திருச்சி, ஸ்ரீரங்கம் & திருச்சி ஏர்போர்ட்',
    highwayCode: 'NH-38',
    matchKeywords: [
      'trichy',
      'tiruchirappalli',
      'trz',
      'srirangam',
      'samayapuram',
      'thanjavur',
      'velankanni',
      'kumbakonam',
      'திருச்சி',
      'ஸ்ரீரங்கம்',
      'சமயபுரம்',
      'தஞ்சாவூர்',
      'வேளாங்கண்ணி',
    ],
    oneWayPlazaCount: 1,
    plazaNamesEn: ['Ponnambalapatti (Thuvarankurichi) Toll Plaza'],
    plazaNamesTa: ['பொன்னம்பலப்பட்டி (துவரங்குறிச்சி) டோல்கேட்'],
    sedanOneWayInr: 95,
    sedanRoundTripInr: 145,
    suvOneWayInr: 150,
    suvRoundTripInr: 225,
    tempoOneWayInr: 310,
    tempoRoundTripInr: 465,
  },
  {
    id: 'corridor_coimbatore',
    corridorNameEn: 'Coimbatore, Pollachi, Isha & Ooty',
    corridorNameTa: 'கோயம்புத்தூர், பொள்ளாச்சி, ஈஷா & ஊட்டி',
    highwayCode: 'NH-83',
    matchKeywords: [
      'coimbatore',
      'cjb',
      'pollachi',
      'marudhamalai',
      'isha',
      'adiyogi',
      'ooty',
      'coonoor',
      'valparai',
      'mettu',
      'கோயம்புத்தூர்',
      'கோவை',
      'பொள்ளாச்சி',
      'ஊட்டி',
      'ஈஷா',
    ],
    oneWayPlazaCount: 2,
    plazaNamesEn: ['Oddanchatram Toll Plaza', 'Pollachi / Neelambur Toll Plaza'],
    plazaNamesTa: ['ஒட்டன்சத்திரம் டோல்கேட்', 'பொள்ளாச்சி / நீலாம்பூர் டோல்கேட்'],
    sedanOneWayInr: 140,
    sedanRoundTripInr: 215,
    suvOneWayInr: 220,
    suvRoundTripInr: 335,
    tempoOneWayInr: 450,
    tempoRoundTripInr: 680,
  },
  {
    id: 'corridor_salem',
    corridorNameEn: 'Salem, Karur, Erode & Yercaud',
    corridorNameTa: 'சேலம், கரூர், ஈரோடு & ஏற்காடு',
    highwayCode: 'NH-44',
    matchKeywords: [
      'salem',
      'karur',
      'erode',
      'namakkal',
      'yercaud',
      'hogenakkal',
      'சேலம்',
      'கரூர்',
      'ஈரோடு',
      'ஏற்காடு',
    ],
    oneWayPlazaCount: 3,
    plazaNamesEn: ['Velanchettiyur Toll Plaza', 'Karur Bypass Toll Plaza', 'Rasipuram (Omalur) Toll Plaza'],
    plazaNamesTa: ['வேலஞ்செட்டியூர் டோல்கேட்', 'கரூர் பைபாஸ் டோல்கேட்', 'ராசிபுரம் (ஓமலூர்) டோல்கேட்'],
    sedanOneWayInr: 245,
    sedanRoundTripInr: 370,
    suvOneWayInr: 390,
    suvRoundTripInr: 585,
    tempoOneWayInr: 810,
    tempoRoundTripInr: 1215,
  },
  {
    id: 'corridor_chennai',
    corridorNameEn: 'Chennai, Airport, Kanchipuram & Pondicherry',
    corridorNameTa: 'சென்னை, ஏர்போர்ட், காஞ்சிபுரம் & புதுச்சேரி',
    highwayCode: 'NH-38 / NH-45',
    matchKeywords: [
      'chennai',
      'maa',
      'mahabalipuram',
      'kanchipuram',
      'melmaruvathur',
      'pondicherry',
      'puducherry',
      'villupuram',
      'tiruvannamalai',
      'vellore',
      'சென்னை',
      'காஞ்சிபுரம்',
      'புதுச்சேரி',
      'திருவண்ணாமலை',
    ],
    oneWayPlazaCount: 7,
    plazaNamesEn: [
      'Ponnambalapatti Toll',
      'Samayapuram Toll',
      'Thirumandurai Toll',
      'Sengurichi Toll',
      'Vikravandi Toll',
      'Athur Toll',
      'Paranur Toll Plaza',
    ],
    plazaNamesTa: [
      'பொன்னம்பலப்பட்டி',
      'சமயபுரம்',
      'திருமாந்துறை',
      'செங்குறிச்சி',
      'விக்கிரவாண்டி',
      'ஆத்தூர்',
      'பரனூர் டோல்கேட்',
    ],
    sedanOneWayInr: 620,
    sedanRoundTripInr: 930,
    suvOneWayInr: 980,
    suvRoundTripInr: 1470,
    tempoOneWayInr: 1980,
    tempoRoundTripInr: 2970,
  },
  {
    id: 'corridor_sabarimala',
    corridorNameEn: 'Sabarimala (Pamba / Nilakkal) & Thekkady',
    corridorNameTa: 'சபரிமலை (பம்பை / நிலக்கல்) & தேக்கடி',
    highwayCode: 'NH-183 / Kerala Border',
    matchKeywords: [
      'sabarimala',
      'pamba',
      'nilakkal',
      'kumily',
      'thekkady',
      'theni',
      'சபரிமலை',
      'பம்பை',
      'தேக்கடி',
      'தேனி',
    ],
    oneWayPlazaCount: 1,
    plazaNamesEn: ['Andipatti / Kumily Kerala Border Checkpost & Toll'],
    plazaNamesTa: ['ஆண்டிப்பட்டி / குமுளி கேரள எல்லை டோல்கேட்'],
    sedanOneWayInr: 120,
    sedanRoundTripInr: 200,
    suvOneWayInr: 185,
    suvRoundTripInr: 310,
    tempoOneWayInr: 360,
    tempoRoundTripInr: 600,
  },
  {
    id: 'corridor_tirupati',
    corridorNameEn: 'Tirupati Balaji Temple & Tirumala',
    corridorNameTa: 'திருப்பதி ஏழுமலையான் கோயில் & திருமலை',
    highwayCode: 'NH-44 / NH-40',
    matchKeywords: ['tirupati', 'tirumala', 'balaji', 'chittoor', 'திருப்பதி', 'திருமலை', 'ஏழுமலையான்'],
    oneWayPlazaCount: 6,
    plazaNamesEn: [
      'Velanchettiyur Toll',
      'Rasipuram Toll',
      'Thoppur Toll',
      'Krishnagiri Toll',
      'Pallikonda Toll',
      'Gadanki (Tirupati) Toll Plaza',
    ],
    plazaNamesTa: [
      'வேலஞ்செட்டியூர்',
      'ராசிபுரம்',
      'தோப்பூர்',
      'கிருஷ்ணகிரி',
      'பள்ளிகொண்டா',
      'கடங்கி (திருப்பதி) டோல்கேட்',
    ],
    sedanOneWayInr: 540,
    sedanRoundTripInr: 810,
    suvOneWayInr: 860,
    suvRoundTripInr: 1290,
    tempoOneWayInr: 1760,
    tempoRoundTripInr: 2640,
  },
  {
    id: 'corridor_rameshwaram',
    corridorNameEn: 'Rameshwaram & Dhanushkodi',
    corridorNameTa: 'ராமேஸ்வரம் & தனுஷ்கோடி',
    highwayCode: 'NH-44 / NH-87',
    matchKeywords: ['rameshwaram', 'rameswaram', 'dhanushkodi', 'pamban', 'ராமேஸ்வரம்', 'தனுஷ்கோடி'],
    oneWayPlazaCount: 2,
    plazaNamesEn: ['Kodai Road Toll Plaza', 'Bogalur (Paramakudi) Toll Plaza'],
    plazaNamesTa: ['கொடைரோடு டோல்கேட்', 'போகலூர் (பரமக்குடி) டோல்கேட்'],
    sedanOneWayInr: 170,
    sedanRoundTripInr: 255,
    suvOneWayInr: 265,
    suvRoundTripInr: 400,
    tempoOneWayInr: 540,
    tempoRoundTripInr: 810,
  },
  {
    id: 'corridor_south_tn',
    corridorNameEn: 'Tirunelveli, Tiruchendur & Kanyakumari',
    corridorNameTa: 'திருநெல்வேலி, திருச்செந்தூர் & கன்னியாகுமரி',
    highwayCode: 'NH-44 South',
    matchKeywords: [
      'tirunelveli',
      'tiruchendur',
      'kanyakumari',
      'kanniyakumari',
      'tuticorin',
      'thoothukudi',
      'courtallam',
      'tenkasi',
      'nagercoil',
      'திருநெல்வேலி',
      'திருச்செந்தூர்',
      'கன்னியாகுமரி',
      'குற்றாலம்',
      'தூத்துக்குடி',
    ],
    oneWayPlazaCount: 4,
    plazaNamesEn: ['Kodai Road Toll', 'Kappalur Toll', 'Etturvattam Toll', 'Salaipudur Toll Plaza'],
    plazaNamesTa: ['கொடைரோடு', 'கப்பலூர்', 'எட்டுர்வட்டம்', 'சாலைப்புதூர் டோல்கேட்'],
    sedanOneWayInr: 340,
    sedanRoundTripInr: 510,
    suvOneWayInr: 540,
    suvRoundTripInr: 810,
    tempoOneWayInr: 1120,
    tempoRoundTripInr: 1680,
  },
  {
    id: 'corridor_bengaluru',
    corridorNameEn: 'Bengaluru, Airport & Mysuru',
    corridorNameTa: 'பெங்களூரு, ஏர்போர்ட் & மைசூரு',
    highwayCode: 'NH-44 North',
    matchKeywords: ['bengaluru', 'bangalore', 'blr', 'hosur', 'mysuru', 'mysore', 'coorg', 'பெங்களூரு', 'மைசூரு'],
    oneWayPlazaCount: 5,
    plazaNamesEn: ['Velanchettiyur Toll', 'Rasipuram Toll', 'Thoppur Toll', 'Krishnagiri Toll', 'Attibele Toll Plaza'],
    plazaNamesTa: ['வேலஞ்செட்டியூர்', 'ராசிபுரம்', 'தோப்பூர்', 'கிருஷ்ணகிரி', 'அத்திப்பள்ளி டோல்கேட்'],
    sedanOneWayInr: 460,
    sedanRoundTripInr: 690,
    suvOneWayInr: 730,
    suvRoundTripInr: 1095,
    tempoOneWayInr: 1480,
    tempoRoundTripInr: 2220,
  },
  {
    id: 'corridor_kerala_kochi',
    corridorNameEn: 'Kochi, Munnar, Guruvayur & Alleppey',
    corridorNameTa: 'கொச்சி, மூணாறு, குருவாயூர் & ஆலப்புழா',
    highwayCode: 'NH-85 / NH-544',
    matchKeywords: [
      'kochi',
      'cochin',
      'cok',
      'munnar',
      'guruvayur',
      'alleppey',
      'alappuzha',
      'trivandrum',
      'thiruvananthapuram',
      'vagamon',
      'wayanad',
      'கொச்சி',
      'மூணாறு',
      'குருவாயூர்',
      'ஆலப்புழா',
    ],
    oneWayPlazaCount: 2,
    plazaNamesEn: ['Walayar / Bodimettu Border Toll', 'Paliyekkara Highway Toll Plaza'],
    plazaNamesTa: ['வாளையாறு / போடிமெட்டு எல்லை டோல்கேட்', 'பாலியக்கரை நெடுஞ்சாலை டோல்கேட்'],
    sedanOneWayInr: 180,
    sedanRoundTripInr: 270,
    suvOneWayInr: 285,
    suvRoundTripInr: 430,
    tempoOneWayInr: 580,
    tempoRoundTripInr: 870,
  },
  {
    id: 'corridor_kodaikanal',
    corridorNameEn: 'Kodaikanal & Sirumalai Ghat Road',
    corridorNameTa: 'கொடைக்கானல் & சிறுமலை மலைப்பாதை',
    highwayCode: 'SH-156 Ghat (No NH Toll)',
    matchKeywords: ['kodaikanal', 'kodai lake', 'sirumalai', 'batlagundu', 'கொடைக்கானல்', 'சிறுமலை'],
    oneWayPlazaCount: 0,
    plazaNamesEn: [],
    plazaNamesTa: [],
    sedanOneWayInr: 0,
    sedanRoundTripInr: 0,
    suvOneWayInr: 0,
    suvRoundTripInr: 0,
    tempoOneWayInr: 0,
    tempoRoundTripInr: 0,
    isGhatNoNhToll: true,
  },
];

export const DEFAULT_TOLLGATE_REMOTE_CONFIG: TollgateRemoteConfig = {
  autoIncludeToll: true,
  tollBufferPercent: 10,
  corridors: DEFAULT_TOLL_CORRIDORS,
};

let activeTollgateConfig: TollgateRemoteConfig = DEFAULT_TOLLGATE_REMOTE_CONFIG;

export function getActiveTollgateConfig(): TollgateRemoteConfig {
  return activeTollgateConfig;
}

export function setActiveTollgateConfig(config: TollgateRemoteConfig): void {
  activeTollgateConfig = {
    ...config,
    tollBufferPercent: Math.max(0, Math.min(50, Math.round(config.tollBufferPercent))),
    corridors: config.corridors.map((c) => ({ ...c })),
    updatedAtIso: config.updatedAtIso ?? new Date().toISOString(),
  };
}

export function loadTollgateConfig(): TollgateRemoteConfig {
  try {
    if (typeof window === 'undefined' || !window.localStorage) {
      return DEFAULT_TOLLGATE_REMOTE_CONFIG;
    }
    const raw = window.localStorage.getItem(TOLLGATE_STORAGE_KEY);
    if (!raw) return DEFAULT_TOLLGATE_REMOTE_CONFIG;
    const parsed = JSON.parse(raw) as Partial<TollgateRemoteConfig>;
    const savedCorridors = Array.isArray(parsed.corridors) ? parsed.corridors : [];
    const mergedCorridors = DEFAULT_TOLL_CORRIDORS.map((def) => {
      const override = savedCorridors.find((c) => c.id === def.id);
      return override
        ? {
            ...def,
            oneWayPlazaCount: Math.max(0, Number(override.oneWayPlazaCount ?? def.oneWayPlazaCount)),
            sedanOneWayInr: Math.max(0, Number(override.sedanOneWayInr ?? def.sedanOneWayInr)),
            sedanRoundTripInr: Math.max(0, Number(override.sedanRoundTripInr ?? def.sedanRoundTripInr)),
            suvOneWayInr: Math.max(0, Number(override.suvOneWayInr ?? def.suvOneWayInr)),
            suvRoundTripInr: Math.max(0, Number(override.suvRoundTripInr ?? def.suvRoundTripInr)),
            tempoOneWayInr: Math.max(0, Number(override.tempoOneWayInr ?? def.tempoOneWayInr)),
            tempoRoundTripInr: Math.max(0, Number(override.tempoRoundTripInr ?? def.tempoRoundTripInr)),
          }
        : def;
    });
    const resolved: TollgateRemoteConfig = {
      autoIncludeToll: typeof parsed.autoIncludeToll === 'boolean' ? parsed.autoIncludeToll : true,
      tollBufferPercent:
        typeof parsed.tollBufferPercent === 'number' && !Number.isNaN(parsed.tollBufferPercent)
          ? Math.max(0, Math.min(50, Math.round(parsed.tollBufferPercent)))
          : 10,
      corridors: mergedCorridors,
      updatedAtIso: parsed.updatedAtIso,
    };
    setActiveTollgateConfig(resolved);
    return resolved;
  } catch {
    return DEFAULT_TOLLGATE_REMOTE_CONFIG;
  }
}

export function saveTollgateConfig(config: TollgateRemoteConfig): TollgateRemoteConfig {
  const normalized: TollgateRemoteConfig = {
    autoIncludeToll: config.autoIncludeToll,
    tollBufferPercent: Math.max(0, Math.min(50, Math.round(config.tollBufferPercent))),
    corridors: config.corridors.map((c) => ({
      ...c,
      oneWayPlazaCount: Math.max(0, Math.round(c.oneWayPlazaCount)),
      sedanOneWayInr: Math.max(0, Math.round(c.sedanOneWayInr)),
      sedanRoundTripInr: Math.max(0, Math.round(c.sedanRoundTripInr)),
      suvOneWayInr: Math.max(0, Math.round(c.suvOneWayInr)),
      suvRoundTripInr: Math.max(0, Math.round(c.suvRoundTripInr)),
      tempoOneWayInr: Math.max(0, Math.round(c.tempoOneWayInr)),
      tempoRoundTripInr: Math.max(0, Math.round(c.tempoRoundTripInr)),
    })),
    updatedAtIso: new Date().toISOString(),
  };
  setActiveTollgateConfig(normalized);
  try {
    if (typeof window !== 'undefined' && window.localStorage) {
      window.localStorage.setItem(TOLLGATE_STORAGE_KEY, JSON.stringify(normalized));
    }
  } catch {
    // Safe fallback when storage is unavailable
  }
  return normalized;
}

export function getVehicleTollClass(
  vehicleCategory: VehicleSeatCategory | 'SEDAN' | 'SUV' | 'TEMPO' | string
): 'SEDAN' | 'SUV' | 'TEMPO' {
  const upper = String(vehicleCategory).toUpperCase();
  if (upper.includes('TEMPO') || upper.includes('TRAVELLER') || upper.includes('VAN') || upper.includes('12')) {
    return 'TEMPO';
  }
  if (
    upper.includes('SUV') ||
    upper.includes('INNOVA') ||
    upper.includes('ERTIGA') ||
    upper.includes('XYLO') ||
    upper.includes('7')
  ) {
    return 'SUV';
  }
  return 'SEDAN';
}

export function analyzeRouteTollgates(params: {
  pickup?: string;
  drop: string;
  routeMode?: 'ONE_WAY' | 'ROUND_TRIP' | 'LOCAL' | string;
  vehicleCategory?: VehicleSeatCategory | string;
  estimatedOneWayKm?: number;
  config?: TollgateRemoteConfig;
}): RouteTollAnalysis {
  const config = params.config ?? activeTollgateConfig;
  const routeText = `${params.pickup ?? ''} ${params.drop ?? ''}`.toLowerCase();
  const dropLower = (params.drop ?? '').toLowerCase().trim();
  const isRoundTrip =
    String(params.routeMode ?? 'ONE_WAY').toUpperCase() === 'ROUND_TRIP' ||
    String(params.routeMode ?? '').toLowerCase().includes('round');
  const isLocal = String(params.routeMode ?? '').toUpperCase() === 'LOCAL';
  const vehicleClass = getVehicleTollClass(params.vehicleCategory ?? 'SEDAN_4');
  const bufferPercent = Math.max(0, Math.min(50, Math.round(config.tollBufferPercent)));

  const vehicleClassLabelEn =
    vehicleClass === 'TEMPO' ? '12+ Tempo Traveller' : vehicleClass === 'SUV' ? '7-Seater SUV' : '4-Seater Sedan';
  const vehicleClassLabelTa =
    vehicleClass === 'TEMPO' ? '12+ டெம்போ டிராவலர்' : vehicleClass === 'SUV' ? '7-சீட்டர் SUV' : '4-சீட்டர் செடான்';

  const makeAnalysis = (
    corridorId: string,
    corridorNameEn: string,
    corridorNameTa: string,
    highwayCode: string,
    oneWayPlazas: number,
    plazaNamesEn: string[],
    plazaNamesTa: string[],
    rawBaseTollInr: number
  ): RouteTollAnalysis => {
    const plazaCount = oneWayPlazas > 0 ? (isRoundTrip ? oneWayPlazas * 2 : oneWayPlazas) : 0;
    const baseTollInr = config.autoIncludeToll && plazaCount > 0 ? Math.round(rawBaseTollInr) : 0;
    const bufferAmountInr =
      config.autoIncludeToll && baseTollInr > 0 ? Math.round((baseTollInr * bufferPercent) / 100) : 0;
    const totalTollWithBufferInr = baseTollInr + bufferAmountInr;

    const lineItemLabelTa =
      plazaCount > 0
        ? `டோல்கேட் & நெடுஞ்சாலைக் கட்டணம் (Toll & Highway Charges — ${plazaCount} Plazas)`
        : 'டோல்கேட் & நெடுஞ்சாலைக் கட்டணம் (No Highway Toll)';
    const lineItemLabelEn =
      plazaCount > 0
        ? `Toll & Highway Charges (${plazaCount} Plazas, +${bufferPercent}% buffer)`
        : 'Toll & Highway Charges (No Highway Toll)';

    return {
      corridorId,
      corridorNameEn,
      corridorNameTa,
      highwayCode,
      plazaCount,
      plazaNamesEn,
      plazaNamesTa,
      vehicleClassLabelEn,
      vehicleClassLabelTa,
      isRoundTrip,
      autoIncluded: config.autoIncludeToll,
      baseTollInr,
      bufferPercent,
      bufferAmountInr,
      totalTollWithBufferInr,
      lineItemLabelTa,
      lineItemLabelEn,
    };
  };

  // Explicit local city check inside Dindigul (no NHAI toll plazas)
  const localOnlyHints = [
    'dindigul bus stand',
    'dindigul railway',
    'dindigul junction',
    'malaikottai',
    'rock fort',
    'dindigul local',
    'அபிராமி',
    'மலைக்கோட்டை',
  ];
  if (
    isLocal ||
    !dropLower ||
    (localOnlyHints.some((k) => dropLower.includes(k)) && (params.estimatedOneWayKm ?? 15) <= 25)
  ) {
    return makeAnalysis(
      'corridor_dindigul_local',
      'Dindigul City Local',
      'திண்டுக்கல் நகர உள்ளூர் வழி',
      'City Road',
      0,
      [],
      [],
      0
    );
  }

  // Match against configured Dindigul highway corridors (prioritize drop match first, then combined routeText)
  const matchedCorridor =
    config.corridors.find((c) => c.matchKeywords.some((kw) => dropLower.includes(kw.toLowerCase()))) ??
    config.corridors.find((c) => c.matchKeywords.some((kw) => routeText.includes(kw.toLowerCase())));

  if (matchedCorridor) {
    const rawBase =
      vehicleClass === 'TEMPO'
        ? isRoundTrip
          ? matchedCorridor.tempoRoundTripInr
          : matchedCorridor.tempoOneWayInr
        : vehicleClass === 'SUV'
          ? isRoundTrip
            ? matchedCorridor.suvRoundTripInr
            : matchedCorridor.suvOneWayInr
          : isRoundTrip
            ? matchedCorridor.sedanRoundTripInr
            : matchedCorridor.sedanOneWayInr;

    return makeAnalysis(
      matchedCorridor.id,
      matchedCorridor.corridorNameEn,
      matchedCorridor.corridorNameTa,
      matchedCorridor.highwayCode,
      matchedCorridor.oneWayPlazaCount,
      matchedCorridor.plazaNamesEn,
      matchedCorridor.plazaNamesTa,
      rawBase
    );
  }

  // Distance-based highway fallback for any other outstation corridor
  const oneWayKm = Math.max(0, params.estimatedOneWayKm ?? 65);
  if (oneWayKm <= 30) {
    return makeAnalysis(
      'corridor_short_local',
      'Short District Route',
      'அருகிலுள்ள மாவட்ட வழி',
      'SH / Local',
      0,
      [],
      [],
      0
    );
  }

  const estimatedOneWayPlazas = Math.max(1, Math.min(8, Math.round(oneWayKm / 65)));
  const perPlazaOw = vehicleClass === 'TEMPO' ? 240 : vehicleClass === 'SUV' ? 125 : 80;
  const rawBase = isRoundTrip
    ? Math.round(estimatedOneWayPlazas * perPlazaOw * 1.55)
    : estimatedOneWayPlazas * perPlazaOw;

  return makeAnalysis(
    'corridor_nh_auto',
    'NH Highway Corridor (Auto-Detected)',
    'தேசிய நெடுஞ்சாலை வழி (தானியங்கி கணிப்பு)',
    'NH Highway',
    estimatedOneWayPlazas,
    [`NH Fastag Plaza (${estimatedOneWayPlazas} per side)`],
    [`தேசிய நெடுஞ்சாலை டோல்கேட் (ஒரு வழிக்கு ${estimatedOneWayPlazas})`],
    rawBase
  );
}
