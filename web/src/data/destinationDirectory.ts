import { TariffPlan, TripType, VehicleSeatCategory } from '../types/maxtrack';
import { TripRouteMode } from '../utils/slotAvailability';
import {
  analyzeRouteTollgates,
  getActiveTollgateConfig,
  RouteTollAnalysis,
  TollgateRemoteConfig
} from '../utils/tollgateAnalyzer';
import {
  computeDynamicTourPackage,
  extractHillChargeInr,
  TourPackageDefinition
} from '../utils/tourAndTariffEngine';

export type DestinationCategory = 'ALL' | 'TEMPLES' | 'TOURISM' | 'AIRPORTS' | 'RAILWAY';

export interface DirectoryDestination {
  id: string;
  nameTa: string;
  nameEn: string;
  dropLocation: string;
  category: Exclude<DestinationCategory, 'ALL'>;
  oneWayKm: number;
  roundTripKm: number;
  durationEn: string;
  durationTa: string;
  days: number;
  isHill: boolean;
  tripType: TripType;
  routeMode: TripRouteMode;
  regionTag: string;
  featuredPackageId?: string;
}

export interface QuickDestinationTile {
  id: string;
  titleTa: string;
  titleEn: string;
  dropLocation: string;
  oneWayKm: number;
  roundTripKm: number;
  durationEn: string;
  durationTa: string;
  category: Exclude<DestinationCategory, 'ALL'> | 'MORE';
  tripType: TripType;
  routeMode: TripRouteMode;
  isHill: boolean;
  days: number;
  isMoreTile?: boolean;
}

export const QUICK_DESTINATION_TILES: QuickDestinationTile[] = [
  {
    id: 'quick_madurai_meenakshi',
    titleTa: 'மீனாட்சி டெம்பிள்',
    titleEn: 'Meenakshi Temple',
    dropLocation: 'Madurai Meenakshi Amman Temple',
    oneWayKm: 70,
    roundTripKm: 140,
    durationEn: '1h 25m',
    durationTa: '1ம 25நி',
    category: 'TEMPLES',
    tripType: 'OUTSTATION',
    routeMode: 'ROUND_TRIP',
    isHill: false,
    days: 1
  },
  {
    id: 'quick_palani_temple',
    titleTa: 'பழனி டெம்பிள்',
    titleEn: 'Palani Temple',
    dropLocation: 'Palani Murugan Temple',
    oneWayKm: 58,
    roundTripKm: 116,
    durationEn: '1h 20m',
    durationTa: '1ம 20நி',
    category: 'TEMPLES',
    tripType: 'OUTSTATION',
    routeMode: 'ROUND_TRIP',
    isHill: false,
    days: 1
  },
  {
    id: 'quick_kodaikanal',
    titleTa: 'கொடைக்கானல்',
    titleEn: 'Kodaikanal',
    dropLocation: 'Kodaikanal Hill Station',
    oneWayKm: 96,
    roundTripKm: 192,
    durationEn: '2h 45m',
    durationTa: '2ம 45நி',
    category: 'TOURISM',
    tripType: 'OUTSTATION',
    routeMode: 'ROUND_TRIP',
    isHill: true,
    days: 1
  },
  {
    id: 'quick_sabarimala_temple',
    titleTa: 'சபரிமலை டெம்பிள்',
    titleEn: 'Sabarimala Temple',
    dropLocation: 'Sabarimala (Pamba / Nilakkal)',
    oneWayKm: 215,
    roundTripKm: 430,
    durationEn: '5h 45m',
    durationTa: '5ம 45நி',
    category: 'TEMPLES',
    tripType: 'OUTSTATION',
    routeMode: 'ROUND_TRIP',
    isHill: true,
    days: 2
  },
  {
    id: 'quick_tirupati_temple',
    titleTa: 'திருப்பதி டெம்பிள்',
    titleEn: 'Tirupati Temple',
    dropLocation: 'Tirupati Balaji Temple',
    oneWayKm: 425,
    roundTripKm: 850,
    durationEn: '7h 30m',
    durationTa: '7ம 30நி',
    category: 'TEMPLES',
    tripType: 'OUTSTATION',
    routeMode: 'ROUND_TRIP',
    isHill: false,
    days: 2
  },
  {
    id: 'quick_madurai_airport',
    titleTa: 'மதுரை ஏர்போர்ட்',
    titleEn: 'Madurai Airport',
    dropLocation: 'Madurai Airport (IXM)',
    oneWayKm: 76,
    roundTripKm: 76,
    durationEn: '1h 30m',
    durationTa: '1ம 30நி',
    category: 'AIRPORTS',
    tripType: 'AIRPORT',
    routeMode: 'ONE_WAY',
    isHill: false,
    days: 1
  }
];

function mkDest(
  id: string,
  nameTa: string,
  nameEn: string,
  category: Exclude<DestinationCategory, 'ALL'>,
  oneWayKm: number,
  durationEn: string,
  durationTa: string,
  opts?: {
    dropLocation?: string;
    roundTripKm?: number;
    days?: number;
    isHill?: boolean;
    regionTag?: string;
    featuredPackageId?: string;
  }
): DirectoryDestination {
  const isAirport = category === 'AIRPORTS';
  const isRailway = category === 'RAILWAY';
  const isOneWay = isAirport || isRailway;
  return {
    id,
    nameTa,
    nameEn,
    dropLocation: opts?.dropLocation ?? nameEn,
    category,
    oneWayKm,
    roundTripKm: opts?.roundTripKm ?? (isOneWay ? oneWayKm : oneWayKm * 2),
    durationEn,
    durationTa,
    days: opts?.days ?? (oneWayKm >= 210 && !isOneWay ? 2 : 1),
    isHill: opts?.isHill ?? false,
    tripType: isAirport ? 'AIRPORT' : oneWayKm <= 35 && isRailway ? 'LOCAL' : 'OUTSTATION',
    routeMode: isOneWay ? 'ONE_WAY' : 'ROUND_TRIP',
    regionTag: opts?.regionTag ?? 'Tamil Nadu',
    featuredPackageId: opts?.featuredPackageId
  };
}

/**
 * 104 Curated Destinations centered from Dindigul across Temples (42),
 * Tourism & Hills (30), Airports (10), and Railway Stations (22).
 */
export const DESTINATION_DIRECTORY_100: DirectoryDestination[] = [
  // ==================== TEMPLES (42) ====================
  mkDest('tour_palani', 'பழனி முருகன் கோவில்', 'Palani Murugan Temple', 'TEMPLES', 58, '1h 20m', '1ம 20நி', {
    roundTripKm: 116,
    regionTag: 'Dindigul',
    featuredPackageId: 'tour_palani'
  }),
  mkDest('dest_sabarimala', 'சபரிமலை ஐயப்பன் கோவில்', 'Sabarimala Temple', 'TEMPLES', 215, '5h 45m', '5ம 45நி', {
    dropLocation: 'Sabarimala (Pamba / Nilakkal)',
    isHill: true,
    days: 2,
    regionTag: 'Kerala'
  }),
  mkDest('dest_tirupati', 'திருப்பதி ஏழுமலையான்', 'Tirupati Balaji Temple', 'TEMPLES', 425, '7h 30m', '7ம 30நி', {
    days: 2,
    regionTag: 'Andhra Pradesh'
  }),
  mkDest('tour_rameshwaram', 'ராமேஸ்வரம் ராமநாதசுவாமி', 'Rameshwaram Temple', 'TEMPLES', 235, '4h 30m', '4ம 30நி', {
    roundTripKm: 470,
    days: 2,
    regionTag: 'Ramanathapuram',
    featuredPackageId: 'tour_rameshwaram'
  }),
  mkDest('dest_madurai_meenakshi', 'மதுரை மீனாட்சி அம்மன்', 'Madurai Meenakshi Amman Temple', 'TEMPLES', 64, '1h 25m', '1ம 25நி', {
    regionTag: 'Madurai'
  }),
  mkDest('dest_samayapuram', 'சமயபுரம் மாரியம்மன்', 'Samayapuram Mariamman Temple', 'TEMPLES', 112, '2h 10m', '2ம 10நி', {
    regionTag: 'Trichy'
  }),
  mkDest('dest_melmaruvathur', 'மேல்மருவத்தூர் ஆதிபராசக்தி', 'Melmaruvathur Adhiparasakthi', 'TEMPLES', 332, '5h 45m', '5ம 45நி', {
    days: 2,
    regionTag: 'Chengalpattu'
  }),
  mkDest('dest_tiruchendur', 'திருச்செந்தூர் முருகன் கோவில்', 'Tiruchendur Murugan Temple', 'TEMPLES', 228, '4h 20m', '4ம 20நி', {
    days: 2,
    regionTag: 'Thoothukudi'
  }),
  mkDest('dest_thanjavur_big', 'தஞ்சாவூர் பெரிய கோவில்', 'Thanjavur Big Temple', 'TEMPLES', 152, '3h 05m', '3ம 05நி', {
    regionTag: 'Thanjavur'
  }),
  mkDest('dest_tiruvannamalai', 'திருவண்ணாமலை அண்ணாமலையார்', 'Tiruvannamalai Arunachaleswarar', 'TEMPLES', 278, '5h 15m', '5ம 15நி', {
    days: 2,
    regionTag: 'Tiruvannamalai'
  }),
  mkDest('dest_chidambaram', 'சிதம்பரம் நடராஜர் கோவில்', 'Chidambaram Natarajar Temple', 'TEMPLES', 245, '4h 40m', '4ம 40நி', {
    days: 2,
    regionTag: 'Cuddalore'
  }),
  mkDest('dest_srirangam', 'ஸ்ரீரங்கம் ரங்கநாதர் கோவில்', 'Srirangam Ranganathaswamy', 'TEMPLES', 102, '2h 00m', '2ம 00நி', {
    regionTag: 'Trichy'
  }),
  mkDest('dest_velankanni', 'வேளாங்கண்ணி மாதா பேராலயம்', 'Velankanni Basilica Church', 'TEMPLES', 238, '4h 45m', '4ம 45நி', {
    days: 2,
    regionTag: 'Nagapattinam'
  }),
  mkDest('dest_nagore', 'நாகூர் தர்கா ஷெரீப்', 'Nagore Dargah Sharif', 'TEMPLES', 230, '4h 35m', '4ம 35நி', {
    days: 2,
    regionTag: 'Nagapattinam'
  }),
  mkDest('dest_guruvayur', 'குருவாயூர் கிருஷ்ணர் கோவில்', 'Guruvayur Krishna Temple', 'TEMPLES', 242, '5h 20m', '5ம 20நி', {
    days: 2,
    regionTag: 'Kerala'
  }),
  mkDest('dest_palamudhircholai', 'பழமுதிர்சோலை முருகன்', 'Palamudhircholai Murugan Temple', 'TEMPLES', 60, '1h 20m', '1ம 20நி', {
    regionTag: 'Madurai'
  }),
  mkDest('dest_thiruparankundram', 'திருப்பரங்குன்றம் முருகன்', 'Thiruparankundram Murugan', 'TEMPLES', 70, '1h 30m', '1ம 30நி', {
    regionTag: 'Madurai'
  }),
  mkDest('dest_alagar_kovil', 'அழகர் கோவில் கள்ளழகர்', 'Alagar Kovil (Madurai)', 'TEMPLES', 58, '1h 15m', '1ம 15நி', {
    regionTag: 'Madurai'
  }),
  mkDest('dest_marudhamalai', 'மருதமலை முருகன் கோவில்', 'Marudhamalai Murugan Temple', 'TEMPLES', 168, '3h 30m', '3ம 30நி', {
    regionTag: 'Coimbatore'
  }),
  mkDest('dest_isha_yoga', 'ஈஷா யோகா ஆதியோகி', 'Isha Yoga Center (Adiyogi)', 'TEMPLES', 182, '3h 50m', '3ம 50நி', {
    regionTag: 'Coimbatore'
  }),
  mkDest('dest_kanchipuram', 'காஞ்சிபுரம் காமாட்சி அம்மன்', 'Kanchipuram Kamakshi Temple', 'TEMPLES', 372, '6h 25m', '6ம 25நி', {
    days: 2,
    regionTag: 'Kanchipuram'
  }),
  mkDest('dest_swamimalai', 'சுவாமிமலை முருகன் கோவில்', 'Swamimalai Murugan Temple', 'TEMPLES', 182, '3h 40m', '3ம 40நி', {
    regionTag: 'Thanjavur'
  }),
  mkDest('dest_thirunallar', 'திருநள்ளாறு சனீஸ்வரர்', 'Thirunallar Saneeswaran (Navagraha)', 'TEMPLES', 222, '4h 25m', '4ம 25நி', {
    days: 2,
    regionTag: 'Karaikal'
  }),
  mkDest('dest_suryanar', 'சூரியனார் கோவில் (நவக்கிரகம்)', 'Suryanar Kovil (Navagraha)', 'TEMPLES', 204, '4h 05m', '4ம 05நி', {
    regionTag: 'Thanjavur'
  }),
  mkDest('dest_vaidheeswaran', 'வைத்தீஸ்வரன் கோவில் (நவக்கிரகம்)', 'Vaidheeswaran Kovil (Navagraha)', 'TEMPLES', 234, '4h 35m', '4ம 35நி', {
    days: 2,
    regionTag: 'Mayiladuthurai'
  }),
  mkDest('dest_kumbakonam', 'கும்பகோணம் நவக்கிரக கோவில்கள்', 'Kumbakonam Navagraha Circuit', 'TEMPLES', 190, '3h 50m', '3ம 50நி', {
    regionTag: 'Thanjavur'
  }),
  mkDest('dest_pillaiyarpatti', 'பிள்ளையார்பட்டி விநாயகர்', 'Pillaiyarpatti Karpaga Vinayagar', 'TEMPLES', 98, '2h 05m', '2ம 05நி', {
    regionTag: 'Sivaganga'
  }),
  mkDest('dest_srivilliputhur', 'ஸ்ரீவில்லிபுத்தூர் ஆண்டாள்', 'Srivilliputhur Andal Temple', 'TEMPLES', 126, '2h 35m', '2ம 35நி', {
    regionTag: 'Virudhunagar'
  }),
  mkDest('dest_sankarankovil', 'சங்கரன்கோவில் சங்கரநாராயணர்', 'Sankarankovil Temple', 'TEMPLES', 172, '3h 25m', '3ம 25நி', {
    regionTag: 'Tenkasi'
  }),
  mkDest('dest_kulasekarapattinam', 'குலசேகரபட்டினம் முத்தாரம்மன்', 'Kulasekarapattinam Mutharamman', 'TEMPLES', 240, '4h 35m', '4ம 35நி', {
    days: 2,
    regionTag: 'Thoothukudi'
  }),
  mkDest('dest_bannari_amman', 'பண்ணாரி அம்மன் கோவில்', 'Bannari Amman Temple', 'TEMPLES', 208, '4h 20m', '4ம 20நி', {
    regionTag: 'Erode'
  }),
  mkDest('dest_perur_pateeswarar', 'பேரூர் பட்டீஸ்வரர் கோவில்', 'Perur Pateeswarar Temple', 'TEMPLES', 162, '3h 20m', '3ம 20நி', {
    regionTag: 'Coimbatore'
  }),
  mkDest('dest_chennimalai', 'சென்னிமலை முருகன் கோவில்', 'Chennimalai Murugan Temple', 'TEMPLES', 128, '2h 40m', '2ம 40நி', {
    regionTag: 'Erode'
  }),
  mkDest('dest_tiruchengode', 'திருச்செங்கோடு அர்த்தநாரீஸ்வரர்', 'Tiruchengode Ardhanareeswarar', 'TEMPLES', 138, '2h 50m', '2ம 50நி', {
    regionTag: 'Namakkal'
  }),
  mkDest('dest_namakkal_anjaneyar', 'நாமக்கல் ஆஞ்சநேயர் கோவில்', 'Namakkal Anjaneyar Temple', 'TEMPLES', 118, '2h 15m', '2ம 15நி', {
    regionTag: 'Namakkal'
  }),
  mkDest('dest_rockfort_trichy', 'திருச்சி உச்சிப் பிள்ளையார்', 'Trichy Rockfort Ucchi Pillayar', 'TEMPLES', 98, '1h 55m', '1ம 55நி', {
    regionTag: 'Trichy'
  }),
  mkDest('dest_thiruvanaikaval', 'திருவானைக்காவல் ஜம்புகேஸ்வரர்', 'Thiruvanaikaval Jambukeswarar', 'TEMPLES', 101, '2h 00m', '2ம 00நி', {
    regionTag: 'Trichy'
  }),
  mkDest('dest_dindigul_abhirami', 'திண்டுக்கல் அபிராமி அம்மன்', 'Dindigul Abhirami Amman Temple', 'TEMPLES', 5, '15m', '15நி', {
    regionTag: 'Dindigul'
  }),
  mkDest('dest_thadikombu', 'தாடிக்கொம்பு பெருமாள் கோவில்', 'Thadikombu Soundararaja Perumal', 'TEMPLES', 11, '22m', '22நி', {
    regionTag: 'Dindigul'
  }),
  mkDest('dest_kurinji_andavar', 'குறிஞ்சி ஆண்டவர் கோவில்', 'Kurinji Andavar Temple (Kodaikanal)', 'TEMPLES', 98, '2h 50m', '2ம 50நி', {
    isHill: true,
    regionTag: 'Kodaikanal'
  }),
  mkDest('dest_chottanikkara', 'சோட்டாணிக்கரை பகவதி அம்மன்', 'Chottanikkara Bhagavathy Temple', 'TEMPLES', 232, '5h 15m', '5ம 15நி', {
    days: 2,
    regionTag: 'Kerala'
  }),
  mkDest('dest_vellore_golden', 'வேலூர் ஸ்ரீபுரம் தங்க கோவில்', 'Vellore Sripuram Golden Temple', 'TEMPLES', 355, '6h 10m', '6ம 10நி', {
    days: 2,
    regionTag: 'Vellore'
  }),

  // ==================== TOURISM & HILL STATIONS (30) ====================
  mkDest('tour_kodaikanal', 'கொடைக்கானல் மலை சுற்றுலா', 'Kodaikanal Hill Station', 'TOURISM', 96, '2h 45m', '2ம 45நி', {
    roundTripKm: 192,
    isHill: true,
    regionTag: 'Dindigul Hills',
    featuredPackageId: 'tour_kodaikanal'
  }),
  mkDest('tour_munnar', 'மூணாறு தேயிலை பள்ளத்தாக்கு', 'Munnar Hill Station', 'TOURISM', 155, '4h 15m', '4ம 15நி', {
    roundTripKm: 310,
    isHill: true,
    days: 2,
    regionTag: 'Kerala Hills',
    featuredPackageId: 'tour_munnar'
  }),
  mkDest('dest_valparai', 'வால்பாறை மலை சுற்றுலா', 'Valparai Hill Station', 'TOURISM', 162, '4h 10m', '4ம 10நி', {
    isHill: true,
    regionTag: 'Coimbatore Hills'
  }),
  mkDest('dest_ooty', 'ஊட்டி (உதகமண்டலம்)', 'Ooty (Udhagamandalam)', 'TOURISM', 238, '5h 30m', '5ம 30நி', {
    isHill: true,
    days: 2,
    regionTag: 'Nilgiris'
  }),
  mkDest('dest_coonoor', 'குன்னூர் சிம்ஸ் பார்க்', 'Coonoor Hill Station', 'TOURISM', 220, '5h 00m', '5ம 00நி', {
    isHill: true,
    days: 2,
    regionTag: 'Nilgiris'
  }),
  mkDest('dest_yercaud', 'ஏற்காடு மலை வாசஸ்தலம்', 'Yercaud Hill Station', 'TOURISM', 205, '4h 15m', '4ம 15நி', {
    isHill: true,
    regionTag: 'Salem'
  }),
  mkDest('dest_courtallam', 'குற்றாலம் நீர்வீழ்ச்சி', 'Courtallam Waterfalls', 'TOURISM', 208, '4h 05m', '4ம 05நி', {
    regionTag: 'Tenkasi'
  }),
  mkDest('dest_thekkady', 'தேக்கடி பெரியாறு ஏரி', 'Thekkady Periyar Wildlife', 'TOURISM', 142, '3h 35m', '3ம 35நி', {
    isHill: true,
    regionTag: 'Kerala'
  }),
  mkDest('dest_vagamon', 'வாகமன் பசுமை மலை', 'Vagamon Meadows', 'TOURISM', 198, '4h 50m', '4ம 50நி', {
    isHill: true,
    days: 2,
    regionTag: 'Kerala'
  }),
  mkDest('dest_kanyakumari', 'கன்னியாகுமரி கடற்கரை', 'Kanyakumari Vivekananda Rock', 'TOURISM', 305, '5h 15m', '5ம 15நி', {
    days: 2,
    regionTag: 'Kanyakumari'
  }),
  mkDest('dest_dhanushkodi', 'தனுஷ்கோடி கடற்கரை முனை', 'Dhanushkodi Beach & Point', 'TOURISM', 254, '5h 05m', '5ம 05நி', {
    days: 2,
    regionTag: 'Ramanathapuram'
  }),
  mkDest('dest_hogenakkal', 'ஒகேனக்கல் நீர்வீழ்ச்சி', 'Hogenakkal Falls', 'TOURISM', 256, '4h 55m', '4ம 55நி', {
    days: 2,
    regionTag: 'Dharmapuri'
  }),
  mkDest('dest_aliyar_dam', 'ஆழியாறு அணை & மங்கி அருவி', 'Aliyar Dam & Monkey Falls', 'TOURISM', 118, '2h 40m', '2ம 40நி', {
    regionTag: 'Pollachi'
  }),
  mkDest('dest_topslip', 'டாப்சிலிப் ஆனைமலை சரணாலயம்', 'Topslip Anamalai Tiger Reserve', 'TOURISM', 132, '3h 05m', '3ம 05நி', {
    isHill: true,
    regionTag: 'Pollachi'
  }),
  mkDest('dest_sirumalai', 'சிறுமலை பசுமை மலை', 'Sirumalai Hill Station', 'TOURISM', 26, '55m', '55நி', {
    isHill: true,
    regionTag: 'Dindigul'
  }),
  mkDest('dest_megamalai', 'மேகமலை (ஹைவேவிஸ்)', 'Megamalai Highwavys', 'TOURISM', 138, '3h 30m', '3ம 30நி', {
    isHill: true,
    regionTag: 'Theni'
  }),
  mkDest('dest_suruli_falls', 'சுருளி நீர்வீழ்ச்சி', 'Suruli Waterfalls (Theni)', 'TOURISM', 122, '2h 45m', '2ம 45நி', {
    regionTag: 'Theni'
  }),
  mkDest('dest_kumbakkarai', 'கும்பக்கரை நீர்வீழ்ச்சி', 'Kumbakkarai Falls', 'TOURISM', 62, '1h 25m', '1ம 25நி', {
    regionTag: 'Theni'
  }),
  mkDest('dest_vaigai_dam', 'வைகை அணை பூங்கா', 'Vaigai Dam & Park', 'TOURISM', 68, '1h 30m', '1ம 30நி', {
    regionTag: 'Theni'
  }),
  mkDest('dest_kolli_hills', 'கொல்லிமலை 70 வளைவு', 'Kolli Hills (Agaya Gangai)', 'TOURISM', 168, '3h 45m', '3ம 45நி', {
    isHill: true,
    regionTag: 'Namakkal'
  }),
  mkDest('dest_panchalankurichi', 'பாஞ்சாலங்குறிச்சி கோட்டை', 'Panchalankurichi Fort', 'TOURISM', 185, '3h 25m', '3ம 25நி', {
    regionTag: 'Thoothukudi'
  }),
  mkDest('dest_karaikudi', 'காரைக்குடி செட்டிநாடு', 'Karaikudi Chettinad Heritage', 'TOURISM', 112, '2h 20m', '2ம 20நி', {
    regionTag: 'Sivaganga'
  }),
  mkDest('dest_puducherry', 'புதுச்சேரி & ஆரோவில்', 'Puducherry Beach & Auroville', 'TOURISM', 302, '5h 20m', '5ம 20நி', {
    days: 2,
    regionTag: 'Puducherry'
  }),
  mkDest('dest_mahabalipuram', 'மாமல்லபுரம் கடற்கரை கோவில்', 'Mahabalipuram Shore Temple', 'TOURISM', 398, '6h 45m', '6ம 45நி', {
    days: 2,
    regionTag: 'Chengalpattu'
  }),
  mkDest('dest_alleppey', 'ஆலப்புழா படகு இல்லம்', 'Alleppey Backwaters', 'TOURISM', 265, '6h 10m', '6ம 10நி', {
    days: 2,
    regionTag: 'Kerala'
  }),
  mkDest('dest_athirappilly', 'அதிரப்பள்ளி நீர்வீழ்ச்சி', 'Athirappilly Waterfalls', 'TOURISM', 225, '5h 15m', '5ம 15நி', {
    isHill: true,
    days: 2,
    regionTag: 'Kerala'
  }),
  mkDest('dest_papanasam', 'பாபநாசம் அகஸ்தியர் அருவி', 'Papanasam Agasthiyar Falls', 'TOURISM', 234, '4h 35m', '4ம 35நி', {
    days: 2,
    regionTag: 'Tirunelveli'
  }),
  mkDest('dest_malaikottai', 'திண்டுக்கல் மலைக்கோட்டை', 'Dindigul Rock Fort (Malaikottai)', 'TOURISM', 4, '12m', '12நி', {
    regionTag: 'Dindigul'
  }),
  mkDest('dest_berijam', 'பேரிஜம் ஏரி (கொடைக்கானல்)', 'Berijam Lake Eco Forest', 'TOURISM', 116, '3h 20m', '3ம 20நி', {
    isHill: true,
    regionTag: 'Kodaikanal'
  }),
  mkDest('dest_poombarai', 'பூம்பாறை & மன்னவனூர்', 'Poombarai & Mannavanur Lake', 'TOURISM', 112, '3h 15m', '3ம 15நி', {
    isHill: true,
    regionTag: 'Kodaikanal'
  }),

  // ==================== AIRPORTS (10) ====================
  mkDest('tour_madurai_airport', 'மதுரை ஏர்போர்ட் (IXM)', 'Madurai Airport (IXM)', 'AIRPORTS', 76, '1h 30m', '1ம 30நி', {
    regionTag: 'NH 44 Express',
    featuredPackageId: 'tour_madurai_airport'
  }),
  mkDest('dest_trichy_airport', 'திருச்சி ஏர்போர்ட் (TRZ)', 'Trichy International Airport (TRZ)', 'AIRPORTS', 102, '1h 55m', '1ம 55நி', {
    regionTag: 'NH 38 Express'
  }),
  mkDest('dest_coimbatore_airport', 'கோயம்புத்தூர் ஏர்போர்ட் (CJB)', 'Coimbatore Airport (CJB)', 'AIRPORTS', 154, '3h 05m', '3ம 05நி', {
    regionTag: 'Coimbatore'
  }),
  mkDest('dest_chennai_airport', 'சென்னை ஏர்போர்ட் (MAA)', 'Chennai International Airport (MAA)', 'AIRPORTS', 418, '6h 45m', '6ம 45நி', {
    regionTag: 'Chennai'
  }),
  mkDest('dest_tuticorin_airport', 'தூத்துக்குடி ஏர்போர்ட் (TCR)', 'Tuticorin Airport (TCR)', 'AIRPORTS', 198, '3h 30m', '3ம 30நி', {
    regionTag: 'Thoothukudi'
  }),
  mkDest('dest_bengaluru_airport', 'பெங்களூரு ஏர்போர்ட் (BLR)', 'Bengaluru Airport (BLR)', 'AIRPORTS', 386, '6h 40m', '6ம 40நி', {
    regionTag: 'Karnataka'
  }),
  mkDest('dest_kochi_airport', 'கொச்சி ஏர்போர்ட் (COK)', 'Kochi International Airport (COK)', 'AIRPORTS', 245, '5h 25m', '5ம 25நி', {
    regionTag: 'Kerala'
  }),
  mkDest('dest_salem_airport', 'சேலம் ஏர்போர்ட் (SXV)', 'Salem Airport (SXV)', 'AIRPORTS', 176, '3h 15m', '3ம 15நி', {
    regionTag: 'Salem'
  }),
  mkDest('dest_trivandrum_airport', 'திருவனந்தபுரம் ஏர்போர்ட் (TRV)', 'Thiruvananthapuram Airport (TRV)', 'AIRPORTS', 332, '6h 25m', '6ம 25நி', {
    regionTag: 'Kerala'
  }),
  mkDest('dest_puducherry_airport', 'புதுச்சேரி ஏர்போர்ட் (PNY)', 'Puducherry Airport (PNY)', 'AIRPORTS', 304, '5h 25m', '5ம 25நி', {
    regionTag: 'Puducherry'
  }),

  // ==================== RAILWAY STATIONS (22) ====================
  mkDest('dest_dindigul_jn', 'திண்டுக்கல் ஜங்ஷன் (DG)', 'Dindigul Railway Junction (DG)', 'RAILWAY', 3, '10m', '10நி', {
    regionTag: 'Dindigul'
  }),
  mkDest('dest_kodaikanal_road_jn', 'கொடைக்கானல் ரோடு (KQN)', 'Kodaikanal Road Railway Station', 'RAILWAY', 23, '35m', '35நி', {
    regionTag: 'Dindigul'
  }),
  mkDest('dest_palani_rlwy', 'பழனி ரயில்வே ஸ்டேஷன் (PLNI)', 'Palani Railway Station (PLNI)', 'RAILWAY', 58, '1h 20m', '1ம 20நி', {
    regionTag: 'Dindigul'
  }),
  mkDest('dest_madurai_jn', 'மதுரை ஜங்ஷன் (MDU)', 'Madurai Railway Junction (MDU)', 'RAILWAY', 64, '1h 20m', '1ம 20நி', {
    regionTag: 'Madurai'
  }),
  mkDest('dest_trichy_jn', 'திருச்சி ஜங்ஷன் (TPJ)', 'Trichy Railway Junction (TPJ)', 'RAILWAY', 98, '1h 50m', '1ம 50நி', {
    regionTag: 'Trichy'
  }),
  mkDest('dest_coimbatore_jn', 'கோயம்புத்தூர் ஜங்ஷன் (CBE)', 'Coimbatore Railway Junction (CBE)', 'RAILWAY', 156, '3h 15m', '3ம 15நி', {
    regionTag: 'Coimbatore'
  }),
  mkDest('dest_salem_jn', 'சேலம் ஜங்ஷன் (SA)', 'Salem Railway Junction (SA)', 'RAILWAY', 164, '2h 55m', '2ம 55நி', {
    regionTag: 'Salem'
  }),
  mkDest('dest_erode_jn', 'ஈரோடு ஜங்ஷன் (ED)', 'Erode Railway Junction (ED)', 'RAILWAY', 136, '2h 40m', '2ம 40நி', {
    regionTag: 'Erode'
  }),
  mkDest('dest_karur_jn', 'கரூர் ஜங்ஷன் (KRR)', 'Karur Railway Junction (KRR)', 'RAILWAY', 74, '1h 25m', '1ம 25நி', {
    regionTag: 'Karur'
  }),
  mkDest('dest_virudhunagar_jn', 'விருதுநகர் ஜங்ஷன் (VPT)', 'Virudhunagar Junction (VPT)', 'RAILWAY', 114, '2h 05m', '2ம 05நி', {
    regionTag: 'Virudhunagar'
  }),
  mkDest('dest_tirunelveli_jn', 'திருநெல்வேலி ஜங்ஷன் (TEN)', 'Tirunelveli Junction (TEN)', 'RAILWAY', 220, '3h 45m', '3ம 45நி', {
    regionTag: 'Tirunelveli'
  }),
  mkDest('dest_chennai_central', 'சென்னை சென்ட்ரல் (MAS)', 'Chennai Central Station (MAS)', 'RAILWAY', 432, '7h 05m', '7ம 05நி', {
    regionTag: 'Chennai'
  }),
  mkDest('dest_chennai_egmore', 'சென்னை எழும்பூர் (MS)', 'Chennai Egmore Station (MS)', 'RAILWAY', 428, '7h 00m', '7ம 00நி', {
    regionTag: 'Chennai'
  }),
  mkDest('dest_oddanchatram_rlwy', 'ஒட்டன்சத்திரம் ஸ்டேஷன் (ODC)', 'Oddanchatram Railway Station', 'RAILWAY', 30, '42m', '42நி', {
    regionTag: 'Dindigul'
  }),
  mkDest('dest_pollachi_jn', 'பொள்ளாச்சி ஜங்ஷன் (POY)', 'Pollachi Railway Junction (POY)', 'RAILWAY', 122, '2h 35m', '2ம 35நி', {
    regionTag: 'Coimbatore'
  }),
  mkDest('dest_udumalpet_rlwy', 'உடுமலைப்பேட்டை (UDT)', 'Udumalpet Railway Station (UDT)', 'RAILWAY', 92, '2h 00m', '2ம 00நி', {
    regionTag: 'Tiruppur'
  }),
  mkDest('dest_thanjavur_jn', 'தஞ்சாவூர் ஜங்ஷன் (TJ)', 'Thanjavur Railway Junction (TJ)', 'RAILWAY', 152, '3h 05m', '3ம 05நி', {
    regionTag: 'Thanjavur'
  }),
  mkDest('dest_nagercoil_jn', 'நாகர்கோவில் ஜங்ஷன் (NCJ)', 'Nagercoil Railway Junction (NCJ)', 'RAILWAY', 292, '4h 55m', '4ம 55நி', {
    regionTag: 'Kanyakumari'
  }),
  mkDest('dest_rameshwaram_rlwy', 'ராமேஸ்வரம் ஸ்டேஷன் (RMM)', 'Rameshwaram Railway Station', 'RAILWAY', 235, '4h 30m', '4ம 30நி', {
    regionTag: 'Ramanathapuram'
  }),
  mkDest('dest_manapparai_rlwy', 'மணப்பாறை ஸ்டேஷன் (MPA)', 'Manapparai Railway Station (MPA)', 'RAILWAY', 62, '1h 10m', '1ம 10நி', {
    regionTag: 'Trichy'
  }),
  mkDest('dest_kovilpatti_rlwy', 'கோவில்பட்டி ஸ்டேஷன் (CVP)', 'Kovilpatti Railway Station (CVP)', 'RAILWAY', 162, '2h 50m', '2ம 50நி', {
    regionTag: 'Thoothukudi'
  }),
  mkDest('dest_tuticorin_rlwy', 'தூத்துக்குடி ஸ்டேஷன் (TN)', 'Tuticorin Railway Station (TN)', 'RAILWAY', 212, '3h 45m', '3ம 45நி', {
    regionTag: 'Thoothukudi'
  })
];

/**
 * Dynamically calculates live starting fare for ANY of the 104 directory destinations
 * directly from the Owner's live Fleet TariffPlan (zero hardcoded fares).
 */
export function analyzeDirectoryDestinationToll(
  dest: DirectoryDestination,
  category: VehicleSeatCategory,
  tollgateConfig?: TollgateRemoteConfig
): RouteTollAnalysis {
  return analyzeRouteTollgates({
    pickup: 'Dindigul Bus Stand',
    drop: dest.dropLocation,
    routeMode: dest.tripType === 'LOCAL' ? 'LOCAL' : dest.routeMode,
    vehicleCategory: category,
    estimatedOneWayKm: dest.oneWayKm,
    config: tollgateConfig ?? getActiveTollgateConfig()
  });
}

export function computeDirectoryDestinationFare(
  dest: DirectoryDestination,
  category: VehicleSeatCategory,
  tariffs: TariffPlan[],
  featuredPackages: TourPackageDefinition[] = [],
  tollgateConfig?: TollgateRemoteConfig
): number {
  const toll = analyzeDirectoryDestinationToll(dest, category, tollgateConfig);
  const tollAddon = toll.totalTollWithBufferInr;

  if (dest.featuredPackageId) {
    const matchedPkg = featuredPackages.find((p) => p.id === dest.featuredPackageId);
    if (matchedPkg) {
      return computeDynamicTourPackage(matchedPkg, category, tariffs).totalPackageFareInr + tollAddon;
    }
  }

  const tariff = tariffs.find((t) => t.category === category);
  const perKmRate =
    tariff?.outstationPerKmInr ?? (category === 'SEATER_12_PLUS' ? 25 : category === 'SEATER_7' ? 19 : 14);
  const localPerKmRate =
    tariff?.perKmRateInr ?? (category === 'SEATER_12_PLUS' ? 26 : category === 'SEATER_7' ? 20 : 15);
  const baseFare =
    tariff?.baseFareInr ?? (category === 'SEATER_12_PLUS' ? 850 : category === 'SEATER_7' ? 400 : 250);
  const baseKm = tariff?.baseKmIncluded ?? 4;
  const dailyBatta =
    tariff?.driverBattaInr ?? (category === 'SEATER_12_PLUS' ? 700 : category === 'SEATER_7' ? 500 : 400);
  const hillUnit = extractHillChargeInr(tariff);
  const airportFlat =
    tariff?.airportFlatFareInr ?? (category === 'SEATER_12_PLUS' ? 3800 : category === 'SEATER_7' ? 2350 : 1650);

  if (dest.category === 'AIRPORTS') {
    const raw = baseFare + dest.oneWayKm * perKmRate;
    return Math.max(airportFlat, Math.round(raw / 10) * 10) + tollAddon;
  }

  if (dest.category === 'RAILWAY') {
    if (dest.oneWayKm <= baseKm) {
      return Math.round(baseFare / 10) * 10;
    }
    const rate = dest.oneWayKm <= 35 ? localPerKmRate : perKmRate;
    const extraKm = Math.max(0, dest.oneWayKm - baseKm);
    return Math.round((baseFare + extraKm * rate) / 10) * 10 + tollAddon;
  }

  // TEMPLES & TOURISM (Round Trip from Dindigul)
  const kmCharge = dest.roundTripKm * perKmRate;
  const battaTotal = dailyBatta * Math.max(1, dest.days);
  const hillTotal = dest.isHill ? hillUnit * Math.max(1, dest.days) : 0;
  return Math.round((baseFare + kmCharge + battaTotal + hillTotal) / 10) * 10 + tollAddon;
}

export function computeQuickTileFare(
  tile: QuickDestinationTile,
  tariffs: TariffPlan[],
  tollgateConfig?: TollgateRemoteConfig
): number {
  if (tile.isMoreTile || tile.category === 'MORE') return 0;
  return computeDirectoryDestinationFare(
    {
      id: tile.id,
      nameTa: tile.titleTa,
      nameEn: tile.titleEn,
      dropLocation: tile.dropLocation,
      category: tile.category,
      oneWayKm: tile.oneWayKm,
      roundTripKm: tile.roundTripKm,
      durationEn: tile.durationEn,
      durationTa: tile.durationTa,
      days: tile.days,
      isHill: tile.isHill,
      tripType: tile.tripType,
      routeMode: tile.routeMode,
      regionTag: 'Dindigul'
    },
    'SEATER_4',
    tariffs,
    [],
    tollgateConfig
  );
}
