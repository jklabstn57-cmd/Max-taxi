export type AppLanguage = 'en' | 'ta';

export interface AppStrings {
  language: AppLanguage;
  languageFullName: string;
  toggleLabel: string;
  tagline: string;
  locationShort: string;
  sosBadge: string;
  installAppCta: string;
  installedBadge: string;
  offlineBanner: string;
  syncingBanner: string;
  updateAvailableBanner: string;
  updateNowCta: string;
  tabBook: string;
  tabTrips: string;
  tabLiveTrack: string;
  tabTour: string;
  tabContact: string;
  tabFleet: string;
  bookHeroSubtitle: string;
  bookHeroTitle: string;
  cabsReadySuffix: string;
  tripLocal: string;
  tripOutstation: string;
  tripAirport: string;
  routeSectionTitle: string;
  pickupLabel: string;
  dropLabel: string;
  quickPresetsLabel: string;
  setPickup: string;
  setDrop: string;
  scheduleSectionTitle: string;
  journeyDateLabel: string;
  pickupTimeLabel: string;
  passengersLabel: string;
  passengersHint: string;
  customerNameLabel: string;
  customerMobileLabel: string;
  notesLabel: string;
  selectCategoryTitle: string;
  estimatedFarePrefix: string;
  bookCabNowCta: string;
  bookingConfirmedTitle: string;
  bookingConfirmedBody: string;
  bookingRefLabel: string;
  viewMyTrips: string;
  openDispatchQueue: string;
  errNameRequired: string;
  errInvalidMobile: string;
  errPickupRequired: string;
  errDropRequired: string;
  errSamePickupDrop: string;
  errPastDate: string;
  errDuplicateBooking: string;
  tripsHeaderSubtitle: string;
  tripsHeaderTitle: string;
  filterAll: string;
  filterUpcoming: string;
  filterActive: string;
  filterCompleted: string;
  filterCancelled: string;
  noTripsTitle: string;
  noTripsSubtitle: string;
  bookACabCta: string;
  liveTrackCta: string;
  invoiceCta: string;
  shareCta: string;
  printPdfCta: string;
  closeCta: string;
  statusPending: string;
  statusAssigned: string;
  statusActive: string;
  statusCompleted: string;
  statusCancelled: string;
  statusAvailable: string;
  statusOnTrip: string;
  statusMaintenance: string;
  statusOffline: string;
  liveHeaderSubtitle: string;
  liveHeaderTitle: string;
  modeOwnerManager: string;
  modeCustomerTrip: string;
  filterAllCabs: string;
  filterAvailCabs: string;
  filterOnTripCabs: string;
  gpsLiveBadge: string;
  gpsStandbyBadge: string;
  gpsNoFixNotice: string;
  browserGpsLimitation: string;
  driverGpsPanelTitle: string;
  driverGpsPanelSubtitle: string;
  startBrowserGps: string;
  stopBrowserGps: string;
  callDriverCta: string;
  openMapsCta: string;
  contactHeroSubtitle: string;
  contactHeroTitle: string;
  callNow: string;
  whatsappBookingCta: string;
  headOfficeTitle: string;
  navigateOfficeCta: string;
  customerAssuranceTitle: string;
  fleetHeaderSubtitle: string;
  fleetHeaderTitle: string;
  kpiTotalCabs: string;
  kpiAvailable: string;
  kpiOnTrip: string;
  kpiOnDuty: string;
  kpiPending: string;
  kpiActiveTrips: string;
  fleetTabDispatch: string;
  fleetTabVehicles: string;
  fleetTabControl: string;
  fleetTabReports: string;
  addVehicleCta: string;
  assignCabCta: string;
  startTripCta: string;
  completeBillCta: string;
  cancelCta: string;
  expansionTitle: string;
  ownFleetLabel: string;
  partnerFleetLabel: string;
  independentFleetLabel: string;
  shareReportCta: string;
  profilesTitle: string;
  roleCustomer: string;
  roleDriver: string;
  roleManager: string;
  roleOwner: string;
  saveProfileCta: string;
  selectPhotoCta: string;
  drawerTariff: string;
  drawerDuty: string;
  drawerProfiles: string;
  drawerLanguage: string;
  drawerInstall: string;
  drawerAbout: string;
  drawerTerms: string;
  drawerShare: string;
  // Smart AI & WhatsApp Dispatch Strings
  aiQuickBookTitle: string;
  aiQuickBookPlaceholder: string;
  aiQuickBookFillCta: string;
  aiVoiceListenCta: string;
  aiVoiceListening: string;
  aiThinkingLabel: string;
  aiFareAdvisorCta: string;
  aiFareAdvisorTitle: string;
  aiFareAdvisorSubtitle: string;
  aiCalculateRouteCta: string;
  aiApplyToBookingCta: string;
  aiBusinessInsightsTitle: string;
  aiBusinessInsightsSubtitle: string;
  aiGenerateInsightsCta: string;
  whatsappCardCta: string;
  whatsappCardTitle: string;
  openWhatsAppCta: string;
}

export const ENGLISH_STRINGS: AppStrings = {
  language: 'en',
  languageFullName: 'English',
  toggleLabel: 'தமிழ்',
  tagline: 'NEXT GENERATION MOBILITY',
  locationShort: 'DINDIGUL',
  sosBadge: '24x7 SOS',
  installAppCta: 'Install App',
  installedBadge: 'PWA Active',
  offlineBanner: 'Offline Mode • Changes will sync automatically when network reconnects',
  syncingBanner: 'Syncing MAX TRACK Dindigul Cloud Fleet...',
  updateAvailableBanner: 'A new version of MAX TRACK is ready.',
  updateNowCta: 'UPDATE NOW',
  tabBook: 'MY TRIP',
  tabTrips: 'MY TRIPS',
  tabLiveTrack: 'LIVE TRACK',
  tabTour: 'TOUR',
  tabContact: 'CONTACT',
  tabFleet: 'FLEET',
  bookHeroSubtitle: 'INSTANT DINDIGUL CAB BOOKING',
  bookHeroTitle: 'Book Your Next-Gen Ride',
  cabsReadySuffix: 'Cabs Ready',
  tripLocal: 'Local',
  tripOutstation: 'Outstation',
  tripAirport: 'Airport',
  routeSectionTitle: 'ROUTE & DINDIGUL PRESETS',
  pickupLabel: 'Pickup Location',
  dropLabel: 'Drop Location',
  quickPresetsLabel: 'Quick Tap Dindigul Locations:',
  setPickup: 'Set Pickup',
  setDrop: 'Set Drop',
  scheduleSectionTitle: 'SCHEDULE & CUSTOMER DETAILS',
  journeyDateLabel: 'Journey Date',
  pickupTimeLabel: 'Pickup Time',
  passengersLabel: 'Passengers',
  passengersHint: 'Auto-suggests suitable cab size',
  customerNameLabel: 'Customer Name',
  customerMobileLabel: 'Mobile Number (10 digits)',
  notesLabel: 'Landmark / Luggage Notes (Optional)',
  selectCategoryTitle: 'SELECT VEHICLE CATEGORY',
  estimatedFarePrefix: 'ESTIMATED FARE',
  bookCabNowCta: 'BOOK CAB NOW',
  bookingConfirmedTitle: 'CAB BOOKING CONFIRMED',
  bookingConfirmedBody: 'Your booking is saved to Cloud Firestore and queued in Dindigul Dispatch.',
  bookingRefLabel: 'BOOKING REFERENCE',
  viewMyTrips: 'VIEW MY TRIPS',
  openDispatchQueue: 'DISPATCH QUEUE',
  errNameRequired: 'Please enter customer name (at least 2 characters).',
  errInvalidMobile: 'Please enter a valid 10-digit Indian mobile number.',
  errPickupRequired: 'Please enter a valid pickup location.',
  errDropRequired: 'Please enter a valid drop location.',
  errSamePickupDrop: 'Pickup and drop locations cannot be identical.',
  errPastDate: 'Journey date cannot be in the past. Please choose today or a future date.',
  errDuplicateBooking: 'A matching active booking already exists for this customer, route, and time.',
  tripsHeaderSubtitle: 'CUSTOMER TRIP MANAGEMENT',
  tripsHeaderTitle: 'My Trips',
  filterAll: 'All',
  filterUpcoming: 'Upcoming',
  filterActive: 'Active',
  filterCompleted: 'Completed',
  filterCancelled: 'Cancelled',
  noTripsTitle: 'No trips found',
  noTripsSubtitle: 'Book a Dindigul local, outstation, or airport cab to view trips and invoices here.',
  bookACabCta: 'BOOK A CAB',
  liveTrackCta: 'LIVE TRACK',
  invoiceCta: 'INVOICE',
  shareCta: 'SHARE',
  printPdfCta: 'PRINT PDF',
  closeCta: 'CLOSE',
  statusPending: 'Pending Dispatch',
  statusAssigned: 'Cab Assigned',
  statusActive: 'On Trip',
  statusCompleted: 'Completed',
  statusCancelled: 'Cancelled',
  statusAvailable: 'Available',
  statusOnTrip: 'On Trip',
  statusMaintenance: 'Service',
  statusOffline: 'Off Duty',
  liveHeaderSubtitle: 'DINDIGUL REAL-TIME GPS RADAR',
  liveHeaderTitle: 'Live Cab Tracking',
  modeOwnerManager: 'Owner / Manager',
  modeCustomerTrip: 'Customer Trip',
  filterAllCabs: 'All Cabs',
  filterAvailCabs: 'Available',
  filterOnTripCabs: 'On Trip',
  gpsLiveBadge: 'GPS LIVE',
  gpsStandbyBadge: 'NO GPS FIX',
  gpsNoFixNotice: 'No live GPS fix yet. Depot / last known coordinate shown until genuine GPS updates arrive.',
  browserGpsLimitation: 'Browser geolocation updates while this tab is active in foreground. For continuous background driver tracking when screen is locked, use the MAX TRACK Android Native App.',
  driverGpsPanelTitle: 'BROWSER DRIVER GPS & DUTY CONTROL',
  driverGpsPanelSubtitle: 'Genuine Web Geolocation API (Foreground)',
  startBrowserGps: 'SHARE LIVE BROWSER GPS',
  stopBrowserGps: 'STOP GPS STREAM',
  callDriverCta: 'CALL DRIVER',
  openMapsCta: 'OPEN MAPS',
  contactHeroSubtitle: '24x7 CUSTOMER SUPPORT DESK',
  contactHeroTitle: 'Direct Dispatch Helplines',
  callNow: 'CALL',
  whatsappBookingCta: 'WHATSAPP INSTANT BOOKING',
  headOfficeTitle: 'DINDIGUL HEAD OFFICE',
  navigateOfficeCta: 'NAVIGATE TO OFFICE IN GOOGLE MAPS',
  customerAssuranceTitle: 'CUSTOMER ASSURANCE',
  fleetHeaderSubtitle: 'MASTER REMOTE CONTROL',
  fleetHeaderTitle: 'Fleet Management',
  kpiTotalCabs: 'Total Cabs',
  kpiAvailable: 'Available',
  kpiOnTrip: 'On Trip',
  kpiOnDuty: 'On Duty',
  kpiPending: 'Pending',
  kpiActiveTrips: 'Active Trips',
  fleetTabDispatch: 'Dispatch',
  fleetTabVehicles: 'Fleet',
  fleetTabControl: 'Control',
  fleetTabReports: 'Reports',
  addVehicleCta: 'ADD VEHICLE',
  assignCabCta: 'ASSIGN CAB & DRIVER',
  startTripCta: 'START TRIP',
  completeBillCta: 'COMPLETE & BILL',
  cancelCta: 'CANCEL',
  expansionTitle: 'FLEET EXPANSION MODULES',
  ownFleetLabel: 'Own Fleet (TN57)',
  partnerFleetLabel: 'Partner Fleet',
  independentFleetLabel: 'Independent Fleet',
  shareReportCta: 'SHARE OPERATIONAL REPORT',
  profilesTitle: 'MAX TRACK PROFILES',
  roleCustomer: 'Customer',
  roleDriver: 'Driver',
  roleManager: 'Manager',
  roleOwner: 'Owner',
  saveProfileCta: 'SAVE PROFILE',
  selectPhotoCta: 'CHANGE PHOTO',
  drawerTariff: 'Tariff Details (Editable)',
  drawerDuty: 'Driver Duty Manager',
  drawerProfiles: 'User Profiles (3 Roles)',
  drawerLanguage: 'Language: English / தமிழ்',
  drawerInstall: 'Install Web App (PWA)',
  drawerAbout: 'About MAX TRACK',
  drawerTerms: 'Terms and Conditions',
  drawerShare: 'Share App',
  aiQuickBookTitle: '✨ AI Quick Book (தமிழ் / English)',
  aiQuickBookPlaceholder: 'Type or speak: e.g., நாளை காலை 6 மணிக்கு பழனிக்கு 7 சீட்டர் வேணும் / Madurai Airport 5:30 AM',
  aiQuickBookFillCta: 'AUTO-FILL BOOKING',
  aiVoiceListenCta: 'SPEAK (தமிழ் / EN)',
  aiVoiceListening: 'Listening...',
  aiThinkingLabel: 'ANALYZING...',
  aiFareAdvisorCta: '✨ Ask AI Fare & Route Advisor',
  aiFareAdvisorTitle: 'AI TRIP & FARE ADVISOR',
  aiFareAdvisorSubtitle: 'Dindigul live tariff math + toll & hill-permit estimator',
  aiCalculateRouteCta: 'CALCULATE ROUTE & FARE',
  aiApplyToBookingCta: 'APPLY TO BOOKING',
  aiBusinessInsightsTitle: '✨ AI Business Insights',
  aiBusinessInsightsSubtitle: 'Live TN57 revenue, route demand, service & idle cab analysis',
  aiGenerateInsightsCta: 'GENERATE AI INSIGHTS',
  whatsappCardCta: 'WHATSAPP CARD',
  whatsappCardTitle: 'WHATSAPP DISPATCH / TRIP CARD',
  openWhatsAppCta: 'OPEN WHATSAPP'
};

export const TAMIL_STRINGS: AppStrings = {
  language: 'ta',
  languageFullName: 'தமிழ்',
  toggleLabel: 'EN',
  tagline: 'அடுத்த தலைமுறை பயண சேவை',
  locationShort: 'திண்டுக்கல்',
  sosBadge: '24x7 உதவி',
  installAppCta: 'நிறுவுக',
  installedBadge: 'PWA செயல்பாட்டில்',
  offlineBanner: 'இணையம் இல்லை • இணைப்பு வந்தவுடன் தகவல்கள் தானாக சேமிக்கப்படும்',
  syncingBanner: 'MAX TRACK திண்டுக்கல் கிளவுட் இணைப்பு...',
  updateAvailableBanner: 'MAX TRACK புதிய பதிப்பு தயாராக உள்ளது.',
  updateNowCta: 'புதுப்பி',
  tabBook: 'என் பயணம்',
  tabTrips: 'பயணங்கள்',
  tabLiveTrack: 'நேரடி GPS',
  tabTour: 'சுற்றுலா',
  tabContact: 'தொடர்பு',
  tabFleet: 'வாகனங்கள்',
  bookHeroSubtitle: 'திண்டுக்கல் உடனடி டாக்ஸி முன்பதிவு',
  bookHeroTitle: 'உங்கள் பயணத்தை பதிவு செய்க',
  cabsReadySuffix: 'வண்டிகள் தயார்',
  tripLocal: 'உள்ளூர்',
  tripOutstation: 'வெளியூர்',
  tripAirport: 'விமான நிலையம்',
  routeSectionTitle: 'பயண வழித்தடம் & திண்டுக்கல் இடங்கள்',
  pickupLabel: 'ஏறும் இடம் (Pickup)',
  dropLabel: 'இறங்கும் இடம் (Drop)',
  quickPresetsLabel: 'விரைவு திண்டுக்கல் இடங்கள்:',
  setPickup: 'ஏறும் இடம்',
  setDrop: 'இறங்கும் இடம்',
  scheduleSectionTitle: 'பயண நேரம் & வாடிக்கையாளர் விவரம்',
  journeyDateLabel: 'பயண தேதி',
  pickupTimeLabel: 'நேரம்',
  passengersLabel: 'பயணிகள் எண்ணிக்கை',
  passengersHint: 'பொருத்தமான வாகனம் தானாக தேர்வாகும்',
  customerNameLabel: 'வாடிக்கையாளர் பெயர்',
  customerMobileLabel: 'மொபைல் எண் (10 இலக்கம்)',
  notesLabel: 'அடையாளம் / குறிப்பு (விருப்பம்)',
  selectCategoryTitle: 'வாகன வகையை தேர்வு செய்க',
  estimatedFarePrefix: 'உத்தேச கட்டணம்',
  bookCabNowCta: 'இப்போது முன்பதிவு செய்க',
  bookingConfirmedTitle: 'முன்பதிவு உறுதி செய்யப்பட்டது',
  bookingConfirmedBody: 'உங்கள் முன்பதிவு Cloud Firestore-இல் சேமிக்கப்பட்டு திண்டுக்கல் டிஸ்பேட்ச் வரிசையில் இணைக்கப்பட்டது.',
  bookingRefLabel: 'முன்பதிவு எண்',
  viewMyTrips: 'என் பயணங்கள்',
  openDispatchQueue: 'வாகன ஒதுக்கீடு',
  errNameRequired: 'வாடிக்கையாளர் பெயரை உள்ளிடவும் (குறைந்தது 2 எழுத்துகள்).',
  errInvalidMobile: 'சரியான 10 இலக்க இந்திய மொபைல் எண்ணை உள்ளிடவும்.',
  errPickupRequired: 'ஏறும் இடத்தை உள்ளிடவும்.',
  errDropRequired: 'இறங்கும் இடத்தை உள்ளிடவும்.',
  errSamePickupDrop: 'ஏறும் இடமும் இறங்கும் இடமும் ஒன்றாக இருக்கக் கூடாது.',
  errPastDate: 'கடந்த தேதியை தேர்வு செய்ய முடியாது. இன்றைய அல்லது வருங்கால தேதியை தேர்ந்தெடுக்கவும்.',
  errDuplicateBooking: 'இதே வாடிக்கையாளர், வழித்தடம் மற்றும் நேரத்தில் ஏற்கனவே முன்பதிவு உள்ளது.',
  tripsHeaderSubtitle: 'வாடிக்கையாளர் பயண மேலாண்மை',
  tripsHeaderTitle: 'என் பயணங்கள்',
  filterAll: 'அனைத்தும்',
  filterUpcoming: 'வரவிருக்கும்',
  filterActive: 'நடப்பில்',
  filterCompleted: 'முடிந்தவை',
  filterCancelled: 'ரத்து',
  noTripsTitle: 'பயணங்கள் எதுவும் இல்லை',
  noTripsSubtitle: 'திண்டுக்கல் உள்ளூர், வெளியூர் அல்லது விமான நிலைய டாக்ஸி முன்பதிவு செய்து இங்கே பார்க்கலாம்.',
  bookACabCta: 'டாக்ஸி முன்பதிவு',
  liveTrackCta: 'நேரடி GPS',
  invoiceCta: 'ரசீது',
  shareCta: 'பகிர்',
  printPdfCta: 'அச்சிடு (PDF)',
  closeCta: 'மூடு',
  statusPending: 'ஒதுக்கீடு காத்திருப்பு',
  statusAssigned: 'வாகனம் ஒதுக்கப்பட்டது',
  statusActive: 'பயணத்தில்',
  statusCompleted: 'நிறைவடைந்தது',
  statusCancelled: 'ரத்து செய்யப்பட்டது',
  statusAvailable: 'தயார்',
  statusOnTrip: 'பயணத்தில்',
  statusMaintenance: 'பராமரிப்பு',
  statusOffline: 'பணியில் இல்லை',
  liveHeaderSubtitle: 'திண்டுக்கல் நேரடி GPS கண்காணிப்பு',
  liveHeaderTitle: 'நேரடி வாகன கண்காணிப்பு',
  modeOwnerManager: 'உரிமையாளர் / மேலாளர்',
  modeCustomerTrip: 'வாடிக்கையாளர் பயணம்',
  filterAllCabs: 'அனைத்து வண்டிகள்',
  filterAvailCabs: 'தயார்',
  filterOnTripCabs: 'பயணத்தில்',
  gpsLiveBadge: 'GPS நேரலை',
  gpsStandbyBadge: 'GPS இணைக்கப்படவில்லை',
  gpsNoFixNotice: 'நேரடி GPS சிக்னல் இன்னும் இல்லை. உண்மையான GPS புதுப்பிப்பு வரும்வரை கடைசி / டிப்போ இடம் காட்டப்படுகிறது.',
  browserGpsLimitation: 'உலாவி GPS இந்த பக்கம் திறந்திருக்கும்போது மட்டுமே இயங்கும். தொடர் பின்னணி ஓட்டுநர் கண்காணிப்பிற்கு MAX TRACK Android செயலியை பயன்படுத்தவும்.',
  driverGpsPanelTitle: 'ஓட்டுநர் உலாவி GPS & பணி கட்டுப்பாடு',
  driverGpsPanelSubtitle: 'உண்மையான Browser Geolocation (Foreground)',
  startBrowserGps: 'நேரடி உலாவி GPS தொடங்கு',
  stopBrowserGps: 'GPS நிறுத்து',
  callDriverCta: 'ஓட்டுநரை அழை',
  openMapsCta: 'மேப் திற',
  contactHeroSubtitle: '24x7 வாடிக்கையாளர் உதவி மையம்',
  contactHeroTitle: 'நேரடி அழைப்பு எண்கள்',
  callNow: 'அழை',
  whatsappBookingCta: 'வாட்ஸ்அப் உடனடி முன்பதிவு',
  headOfficeTitle: 'திண்டுக்கல் தலைமை அலுவலகம்',
  navigateOfficeCta: 'கூகுள் மேப்பில் அலுவலகம் பார்க்க',
  customerAssuranceTitle: 'சேவை உத்தரவாதம்',
  fleetHeaderSubtitle: 'முதன்மை கட்டுப்பாட்டு மையம்',
  fleetHeaderTitle: 'வாகன மேலாண்மை',
  kpiTotalCabs: 'மொத்த வண்டிகள்',
  kpiAvailable: 'தயார்',
  kpiOnTrip: 'பயணத்தில்',
  kpiOnDuty: 'பணியில்',
  kpiPending: 'நிலுவை',
  kpiActiveTrips: 'நடப்பு பயணம்',
  fleetTabDispatch: 'ஒதுக்கீடு',
  fleetTabVehicles: 'வாகனங்கள்',
  fleetTabControl: 'கட்டுப்பாடு',
  fleetTabReports: 'அறிக்கை',
  addVehicleCta: 'புதிய வாகனம்',
  assignCabCta: 'வாகனம் & ஓட்டுநர் ஒதுக்கு',
  startTripCta: 'பயணம் தொடங்கு',
  completeBillCta: 'முடிவு & பில்',
  cancelCta: 'ரத்து',
  expansionTitle: 'வாகன விரிவாக்க தொகுதிகள்',
  ownFleetLabel: 'சொந்த வாகனங்கள் (TN57)',
  partnerFleetLabel: 'கூட்டாளர் வாகனங்கள்',
  independentFleetLabel: 'தனிநபர் வாகனங்கள்',
  shareReportCta: 'செயல்பாட்டு அறிக்கையை பகிர்',
  profilesTitle: 'MAX TRACK சுயவிவரங்கள்',
  roleCustomer: 'வாடிக்கையாளர்',
  roleDriver: 'ஓட்டுநர்',
  roleManager: 'மேலாளர்',
  roleOwner: 'உரிமையாளர்',
  saveProfileCta: 'சுயவிவரத்தை சேமி',
  selectPhotoCta: 'படம் மாற்று',
  drawerTariff: 'கட்டண விவரம் (திருத்தலாம்)',
  drawerDuty: 'ஓட்டுநர் பணி கட்டுப்பாடு',
  drawerProfiles: 'பயனர் சுயவிவரங்கள் (3)',
  drawerLanguage: 'மொழி: தமிழ் / English',
  drawerInstall: 'வலை செயலியை நிறுவுக (PWA)',
  drawerAbout: 'MAX TRACK பற்றி',
  drawerTerms: 'விதிமுறைகள் & நிபந்தனைகள்',
  drawerShare: 'செயலியை பகிர்',
  aiQuickBookTitle: '✨ AI விரைவு முன்பதிவு (தமிழ் / English)',
  aiQuickBookPlaceholder: 'உள்ளிடவும் / பேசவும்: எ.கா. நாளை காலை 6 மணிக்கு பழனிக்கு 7 சீட்டர் வேணும்',
  aiQuickBookFillCta: 'தானாக நிரப்பு',
  aiVoiceListenCta: 'பேசுக (தமிழ் / EN)',
  aiVoiceListening: 'கேட்கிறது...',
  aiThinkingLabel: 'பகுப்பாய்வு செய்கிறது...',
  aiFareAdvisorCta: '✨ AI கட்டணம் & வழி ஆலோசகர்',
  aiFareAdvisorTitle: 'AI பயண கட்டண ஆலோசகர்',
  aiFareAdvisorSubtitle: 'திண்டுக்கல் நேரடி கட்டணம் + சுங்கம் & மலைப்பாதை அனுமதி மதிப்பீடு',
  aiCalculateRouteCta: 'கட்டணம் கணக்கிடு',
  aiApplyToBookingCta: 'முன்பதிவில் சேர்',
  aiBusinessInsightsTitle: '✨ AI வணிக நுண்ணறிவு',
  aiBusinessInsightsSubtitle: 'நேரடி TN57 வருவாய், முக்கிய வழித்தடங்கள் & பராமரிப்பு ஆய்வு',
  aiGenerateInsightsCta: 'AI ஆய்வு உருவாக்கு',
  whatsappCardCta: 'வாட்ஸ்அப் கார்டு',
  whatsappCardTitle: 'வாட்ஸ்அப் பயண / டிஸ்பேட்ச் கார்டு',
  openWhatsAppCta: 'வாட்ஸ்அப்பில் அனுப்பு'
};

export function getStrings(lang: AppLanguage): AppStrings {
  return lang === 'ta' ? TAMIL_STRINGS : ENGLISH_STRINGS;
}
