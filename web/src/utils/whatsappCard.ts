import { resolveDindigulCoords } from '../components/OsmLiveMap';
import { Booking, effectiveFareInr, FleetVehicle, formatInr } from '../types/maxtrack';

export type WhatsAppCardLanguage = 'EN' | 'TA' | 'BILINGUAL';

export function buildOpenStreetMapLink(lat: number, lng: number): string {
  const latStr = lat.toFixed(5);
  const lngStr = lng.toFixed(5);
  return `https://www.openstreetmap.org/?mlat=${latStr}&mlon=${lngStr}#map=15/${latStr}/${lngStr}`;
}

export function resolveTripMapCoords(
  booking: Booking,
  vehicles: FleetVehicle[]
): { lat: number; lng: number; label: string } {
  const assignedVeh = vehicles.find(
    (v) =>
      (booking.assignedVehicleId && v.id === booking.assignedVehicleId) ||
      (booking.assignedVehicleReg && v.regNumber === booking.assignedVehicleReg)
  );
  if (assignedVeh) {
    return {
      lat: assignedVeh.latitude,
      lng: assignedVeh.longitude,
      label: assignedVeh.currentLocationName || booking.pickupLocation
    };
  }
  const [lat, lng] = resolveDindigulCoords(booking.pickupLocation);
  return { lat, lng, label: booking.pickupLocation };
}

export function buildWhatsAppTripCardMessage(
  booking: Booking,
  vehicles: FleetVehicle[],
  lang: WhatsAppCardLanguage
): string {
  const coords = resolveTripMapCoords(booking, vehicles);
  const osmUrl = buildOpenStreetMapLink(coords.lat, coords.lng);
  const fare = formatInr(effectiveFareInr(booking));
  const cabInfo = booking.assignedVehicleReg
    ? `${booking.assignedVehicleReg} | ${booking.assignedDriverName} (${booking.assignedDriverMobile})`
    : 'Assigning nearest TN57 Cab';
  const cabInfoTa = booking.assignedVehicleReg
    ? `${booking.assignedVehicleReg} | ${booking.assignedDriverName} (${booking.assignedDriverMobile})`
    : 'அருகிலுள்ள TN57 வாகனம் ஒதுக்கப்படுகிறது';

  if (lang === 'EN') {
    return [
      '🚖 *MAX TRACK CALL TAXI & CAB SERVICE — DINDIGUL*',
      '_NEXT GENERATION MOBILITY_',
      '━━━━━━━━━━━━━━━━━━',
      `🆔 *Booking ID:* ${booking.bookingRef}`,
      `👤 *Customer:* ${booking.customerName} (${booking.customerMobile})`,
      `📍 *Pickup:* ${booking.pickupLocation}`,
      `🏁 *Drop:* ${booking.dropLocation}`,
      `🗓️ *Date & Time:* ${booking.journeyDate} • ${booking.pickupTime}`,
      `🚕 *TN57 Cab & Driver:* ${cabInfo}`,
      `💰 *Estimated Fare:* ${fare}`,
      `🗺️ *Live Map (${coords.label}):* ${osmUrl}`,
      '━━━━━━━━━━━━━━━━━━',
      '📞 24x7 Dispatch: 0451-2 888 777 | 7094888777'
    ].join('\n');
  }

  if (lang === 'TA') {
    return [
      '🚖 *MAX TRACK கால் டாக்ஸி — திண்டுக்கல்*',
      '_அடுத்த தலைமுறை பயண சேவை_',
      '━━━━━━━━━━━━━━━━━━',
      `🆔 *முன்பதிவு எண்:* ${booking.bookingRef}`,
      `👤 *வாடிக்கையாளர்:* ${booking.customerName} (${booking.customerMobile})`,
      `📍 *ஏறும் இடம்:* ${booking.pickupLocation}`,
      `🏁 *இறங்கும் இடம்:* ${booking.dropLocation}`,
      `🗓️ *தேதி & நேரம்:* ${booking.journeyDate} • ${booking.pickupTime}`,
      `🚕 *TN57 வாகனம் & ஓட்டுநர்:* ${cabInfoTa}`,
      `💰 *உத்தேச கட்டணம்:* ${fare}`,
      `🗺️ *நேரடி மேப்:* ${osmUrl}`,
      '━━━━━━━━━━━━━━━━━━',
      '📞 24x7 உதவி எண்: 0451-2 888 777 | 7094888777'
    ].join('\n');
  }

  // BILINGUAL (EN + TA)
  return [
    '🚖 *MAX TRACK CALL TAXI — DINDIGUL / திண்டுக்கல்*',
    '━━━━━━━━━━━━━━━━━━',
    `🆔 *Booking ID / முன்பதிவு:* ${booking.bookingRef}`,
    `👤 *Customer / பயணி:* ${booking.customerName} (${booking.customerMobile})`,
    `📍 *Route / வழி:* ${booking.pickupLocation} ➡️ ${booking.dropLocation}`,
    `🗓️ *Schedule / நேரம்:* ${booking.journeyDate} • ${booking.pickupTime}`,
    `🚕 *Cab & Driver / வாகனம்:* ${cabInfo}`,
    `💰 *Fare / கட்டணம்:* ${fare}`,
    `🗺️ *Live OpenStreetMap:* ${osmUrl}`,
    '━━━━━━━━━━━━━━━━━━',
    '📞 24x7 Desk: 0451-2 888 777 | 7094888777'
  ].join('\n');
}

export function buildWhatsAppShareUrl(message: string, rawPhone?: string): string {
  const encoded = encodeURIComponent(message);
  if (!rawPhone) {
    return `https://wa.me/?text=${encoded}`;
  }
  const digits = rawPhone.replace(/\D/g, '');
  if (!digits) return `https://wa.me/?text=${encoded}`;
  const intl = digits.length === 10 ? `91${digits}` : digits;
  return `https://wa.me/${intl}?text=${encoded}`;
}
