import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  Calendar,
  CarTaxiFront,
  CheckCircle2,
  Clock,
  MapPin,
  Minus,
  Plus,
  Users
} from 'lucide-react';
import { CreateBookingPayload } from '../data/dataSource';
import { AppStrings } from '../i18n/strings';
import {
  Booking,
  calculateEstimatedFare,
  currentEpochDay,
  DINDIGUL_PRESETS,
  estimateDistanceKm,
  formatInr,
  formatIsoDateDisplay,
  isoDateToEpochDay,
  SEAT_CATEGORY_META,
  TariffPlan,
  todayIsoDate,
  TripType,
  validateBookingInput,
  VehicleSeatCategory
} from '../types/maxtrack';

interface BookCabViewProps {
  strings: AppStrings;
  tariffs: TariffPlan[];
  existingBookings: Booking[];
  availableCabsCount: number;
  onCreateBooking: (payload: CreateBookingPayload) => Promise<string>;
  onNavigateTrips: () => void;
  onNavigateFleet: () => void;
}

const TIME_SLOTS = ['Now (10 mins)', '07:00 AM', '09:30 AM', '12:00 PM', '03:00 PM', '06:30 PM', '09:00 PM'];
const SEAT_CATEGORIES: VehicleSeatCategory[] = ['SEATER_4', 'SEATER_7', 'SEATER_12_PLUS'];

export const BookCabView: React.FC<BookCabViewProps> = ({
  strings,
  tariffs,
  existingBookings,
  availableCabsCount,
  onCreateBooking,
  onNavigateTrips,
  onNavigateFleet
}) => {
  const [tripType, setTripType] = useState<TripType>('LOCAL');
  const [pickupLocation, setPickupLocation] = useState('Dindigul Bus Stand');
  const [dropLocation, setDropLocation] = useState('');
  const [presetTarget, setPresetTarget] = useState<'pickup' | 'drop'>('drop');
  const [journeyIsoDate, setJourneyIsoDate] = useState<string>(() => todayIsoDate());
  const [pickupTime, setPickupTime] = useState('Now (10 mins)');
  const [passengerCount, setPassengerCount] = useState(2);
  const [vehicleCategory, setVehicleCategory] = useState<VehicleSeatCategory>('SEATER_4');
  const [customerName, setCustomerName] = useState('');
  const [customerMobile, setCustomerMobile] = useState('');
  const [notes, setNotes] = useState('');

  const [submitting, setSubmitting] = useState(false);
  const [validationError, setValidationError] = useState<string | null>(null);
  const [confirmedRef, setConfirmedRef] = useState<string | null>(null);

  const selectedTariff = useMemo(
    () => tariffs.find((t) => t.category === vehicleCategory),
    [tariffs, vehicleCategory]
  );

  const estimatedDistanceKm = useMemo(
    () => estimateDistanceKm(pickupLocation, dropLocation, tripType),
    [pickupLocation, dropLocation, tripType]
  );

  const estimatedFareInr = useMemo(
    () => calculateEstimatedFare(tripType, estimatedDistanceKm, selectedTariff),
    [tripType, estimatedDistanceKm, selectedTariff]
  );

  const adjustPassengers = (delta: number) => {
    const next = Math.max(1, Math.min(20, passengerCount + delta));
    setPassengerCount(next);
    if (next <= 4) setVehicleCategory('SEATER_4');
    else if (next <= 7) setVehicleCategory('SEATER_7');
    else setVehicleCategory('SEATER_12_PLUS');
  };

  const localizedValidationError = (code: string, fallback: string): string => {
    switch (code) {
      case 'NAME_REQUIRED': return strings.errNameRequired;
      case 'INVALID_MOBILE': return strings.errInvalidMobile;
      case 'PICKUP_REQUIRED': return strings.errPickupRequired;
      case 'DROP_REQUIRED': return strings.errDropRequired;
      case 'SAME_PICKUP_DROP': return strings.errSamePickupDrop;
      case 'PAST_DATE': return strings.errPastDate;
      case 'DUPLICATE_BOOKING': return strings.errDuplicateBooking;
      default: return fallback;
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const epochDay = isoDateToEpochDay(journeyIsoDate);
    const check = validateBookingInput({
      customerName,
      customerMobile,
      pickupLocation,
      dropLocation,
      journeyDateEpochDay: epochDay,
      todayEpochDay: currentEpochDay(),
      pickupTime,
      passengerCount,
      existingBookings
    });

    if (!check.valid) {
      setValidationError(localizedValidationError(check.code, check.message));
      return;
    }

    setValidationError(null);
    setSubmitting(true);
    try {
      const refCode = await onCreateBooking({
        customerName,
        customerMobile,
        pickupLocation,
        dropLocation,
        tripType,
        journeyDate: formatIsoDateDisplay(journeyIsoDate),
        journeyDateEpochDay: epochDay,
        pickupTime,
        passengerCount,
        vehicleCategory,
        estimatedDistanceKm,
        estimatedFareInr,
        notes
      });
      setConfirmedRef(refCode);
      setDropLocation('');
      setNotes('');
    } catch (err) {
      setValidationError(err instanceof Error ? err.message : 'Unable to save booking to Firestore.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <section data-testid="book-cab-screen">
      <div className="mt-card mt-card-gold">
        <div className="mt-row">
          <div>
            <div className="mt-section-label">{strings.bookHeroSubtitle}</div>
            <h1 className="mt-heading" style={{ marginBottom: 4 }}>{strings.bookHeroTitle}</h1>
          </div>
          <span className="mt-badge mt-badge-green">
            {availableCabsCount} {strings.cabsReadySuffix}
          </span>
        </div>

        <div className="mt-seg-row mt-seg-3" style={{ marginTop: 10 }}>
          {(
            [
              { id: 'LOCAL', label: strings.tripLocal },
              { id: 'OUTSTATION', label: strings.tripOutstation },
              { id: 'AIRPORT', label: strings.tripAirport }
            ] as { id: TripType; label: string }[]
          ).map((item) => (
            <button
              key={item.id}
              type="button"
              className={`mt-seg-btn ${tripType === item.id ? 'active' : ''}`}
              data-testid={`trip-type-${item.id.toLowerCase()}`}
              onClick={() => setTripType(item.id)}
            >
              {item.label}
            </button>
          ))}
        </div>
      </div>

      <form onSubmit={handleSubmit} noValidate>
        <div className="mt-card">
          <div className="mt-section-label">{strings.routeSectionTitle}</div>

          <div className="mt-field">
            <label className="mt-label" htmlFor="pickup-input">
              <MapPin size={13} style={{ verticalAlign: '-2px', marginRight: 4, color: '#00E676' }} />
              {strings.pickupLabel}
            </label>
            <input
              id="pickup-input"
              className="mt-input"
              data-testid="pickup-location-input"
              value={pickupLocation}
              onChange={(e) => setPickupLocation(e.target.value)}
              placeholder="e.g., Dindigul Bus Stand"
            />
          </div>

          <div className="mt-field">
            <label className="mt-label" htmlFor="drop-input">
              <MapPin size={13} style={{ verticalAlign: '-2px', marginRight: 4, color: '#FFC107' }} />
              {strings.dropLabel}
            </label>
            <input
              id="drop-input"
              className="mt-input"
              data-testid="drop-location-input"
              value={dropLocation}
              onChange={(e) => setDropLocation(e.target.value)}
              placeholder="e.g., Palani Temple, Kodaikanal, Madurai Airport"
            />
          </div>

          <div className="mt-row" style={{ marginBottom: 8 }}>
            <span className="mt-muted" style={{ fontSize: 11.5 }}>{strings.quickPresetsLabel}</span>
            <div style={{ display: 'flex', gap: 6 }}>
              <button
                type="button"
                className={`mt-chip ${presetTarget === 'pickup' ? 'active' : ''}`}
                onClick={() => setPresetTarget('pickup')}
              >
                {strings.setPickup}
              </button>
              <button
                type="button"
                className={`mt-chip ${presetTarget === 'drop' ? 'active' : ''}`}
                onClick={() => setPresetTarget('drop')}
              >
                {strings.setDrop}
              </button>
            </div>
          </div>

          <div className="mt-chips-wrap">
            {DINDIGUL_PRESETS.map((preset) => (
              <button
                key={preset.name}
                type="button"
                className="mt-chip"
                onClick={() => {
                  if (presetTarget === 'pickup') {
                    setPickupLocation(preset.name);
                  } else {
                    setDropLocation(preset.name);
                    setTripType(preset.defaultTripType);
                  }
                }}
              >
                {preset.name}
              </button>
            ))}
          </div>
        </div>

        <div className="mt-card">
          <div className="mt-section-label">{strings.selectCategoryTitle}</div>
          <div style={{ display: 'grid', gap: 8 }}>
            {SEAT_CATEGORIES.map((cat) => {
              const meta = SEAT_CATEGORY_META[cat];
              const tariff = tariffs.find((t) => t.category === cat);
              const catFare = calculateEstimatedFare(tripType, estimatedDistanceKm, tariff);
              const selected = vehicleCategory === cat;
              return (
                <button
                  key={cat}
                  type="button"
                  data-testid={`vehicle-cat-${cat.toLowerCase()}`}
                  onClick={() => setVehicleCategory(cat)}
                  style={{
                    width: '100%',
                    textAlign: 'left',
                    padding: '12px 14px',
                    borderRadius: 14,
                    border: selected ? '1.5px solid var(--mt-gold)' : '1px solid var(--mt-border-cyan)',
                    background: selected ? 'rgba(255, 193, 7, 0.14)' : 'rgba(3, 11, 38, 0.65)',
                    color: 'var(--mt-white)',
                    cursor: 'pointer'
                  }}
                >
                  <div className="mt-row">
                    <div>
                      <div style={{ fontWeight: 800, fontSize: 14, color: selected ? 'var(--mt-gold)' : 'var(--mt-white)' }}>
                        {meta.displayName} • {meta.fleetLabel}
                      </div>
                      <div className="mt-muted" style={{ fontSize: 11.5 }}>
                        Max {meta.maxSeats} Pax • {tariff ? `₹${tariff.perKmRateInr}/km local` : 'AC Comfort'}
                      </div>
                    </div>
                    <div style={{ textAlign: 'right' }}>
                      <div style={{ fontWeight: 800, fontSize: 16, color: 'var(--mt-gold)' }}>
                        {formatInr(catFare)}
                      </div>
                      <div className="mt-muted" style={{ fontSize: 10.5 }}>
                        ~{estimatedDistanceKm.toFixed(1)} km
                      </div>
                    </div>
                  </div>
                </button>
              );
            })}
          </div>
        </div>

        <div className="mt-card">
          <div className="mt-section-label">{strings.scheduleSectionTitle}</div>

          <div className="mt-grid-2">
            <div className="mt-field">
              <label className="mt-label" htmlFor="journey-date-input">
                <Calendar size={12} style={{ verticalAlign: '-1px', marginRight: 4 }} />
                {strings.journeyDateLabel}
              </label>
              <input
                id="journey-date-input"
                type="date"
                className="mt-input"
                data-testid="journey-date-input"
                value={journeyIsoDate}
                onChange={(e) => setJourneyIsoDate(e.target.value)}
              />
            </div>

            <div className="mt-field">
              <label className="mt-label" htmlFor="pickup-time-select">
                <Clock size={12} style={{ verticalAlign: '-1px', marginRight: 4 }} />
                {strings.pickupTimeLabel}
              </label>
              <select
                id="pickup-time-select"
                className="mt-select"
                data-testid="pickup-time-select"
                value={pickupTime}
                onChange={(e) => setPickupTime(e.target.value)}
              >
                {TIME_SLOTS.map((slot) => (
                  <option key={slot} value={slot}>
                    {slot}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="mt-row" style={{ marginBottom: 12, padding: '8px 10px', borderRadius: 12, background: 'rgba(3,11,38,0.6)', border: '1px solid rgba(0,229,255,0.22)' }}>
            <div>
              <div style={{ fontWeight: 700, fontSize: 13 }}>
                <Users size={14} style={{ verticalAlign: '-2px', marginRight: 6, color: '#00E5FF' }} />
                {strings.passengersLabel}: <span className="mt-gold-text">{passengerCount}</span>
              </div>
              <div className="mt-muted" style={{ fontSize: 11 }}>{strings.passengersHint}</div>
            </div>
            <div style={{ display: 'flex', gap: 6 }}>
              <button
                type="button"
                className="mt-icon-btn"
                aria-label="Decrease passengers"
                onClick={() => adjustPassengers(-1)}
              >
                <Minus size={16} />
              </button>
              <button
                type="button"
                className="mt-icon-btn"
                aria-label="Increase passengers"
                onClick={() => adjustPassengers(1)}
              >
                <Plus size={16} />
              </button>
            </div>
          </div>

          <div className="mt-field">
            <label className="mt-label" htmlFor="customer-name-input">{strings.customerNameLabel}</label>
            <input
              id="customer-name-input"
              className="mt-input"
              data-testid="customer-name-input"
              value={customerName}
              onChange={(e) => setCustomerName(e.target.value)}
              placeholder="Enter passenger full name"
            />
          </div>

          <div className="mt-field">
            <label className="mt-label" htmlFor="customer-mobile-input">{strings.customerMobileLabel}</label>
            <input
              id="customer-mobile-input"
              className="mt-input"
              type="tel"
              inputMode="numeric"
              data-testid="customer-mobile-input"
              value={customerMobile}
              onChange={(e) => setCustomerMobile(e.target.value)}
              placeholder="e.g., 9842188999"
            />
          </div>

          <div className="mt-field" style={{ marginBottom: 0 }}>
            <label className="mt-label" htmlFor="booking-notes-input">{strings.notesLabel}</label>
            <input
              id="booking-notes-input"
              className="mt-input"
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="Flight number, temple gate, luggage..."
            />
          </div>
        </div>

        {validationError && (
          <div className="mt-banner mt-banner-red" role="alert" data-testid="booking-validation-error">
            <span className="mt-row-start">
              <AlertTriangle size={16} />
              <span>{validationError}</span>
            </span>
          </div>
        )}

        <div className="mt-card mt-card-gold">
          <div className="mt-row" style={{ marginBottom: 10 }}>
            <div>
              <div className="mt-muted" style={{ fontSize: 11, fontWeight: 700 }}>{strings.estimatedFarePrefix}</div>
              <div style={{ fontSize: 24, fontWeight: 800, color: 'var(--mt-gold)' }}>
                {formatInr(estimatedFareInr)}
              </div>
            </div>
            <div style={{ textAlign: 'right' }}>
              <div style={{ fontWeight: 700, fontSize: 13 }}>{SEAT_CATEGORY_META[vehicleCategory].displayName}</div>
              <div className="mt-muted" style={{ fontSize: 11 }}>
                {tripType} • ~{estimatedDistanceKm.toFixed(1)} km
              </div>
            </div>
          </div>

          <button
            type="submit"
            className="mt-btn-gold"
            disabled={submitting}
            data-testid="book-cab-now-button"
          >
            <CarTaxiFront size={19} />
            <span>{submitting ? 'CONFIRMING...' : strings.bookCabNowCta}</span>
          </button>
        </div>
      </form>

      {confirmedRef && (
        <div className="mt-overlay" role="dialog" aria-modal="true" data-testid="booking-confirmed-modal">
          <div className="mt-modal" style={{ textAlign: 'center' }}>
            <CheckCircle2 size={46} color="#00E676" style={{ marginBottom: 8 }} />
            <div className="mt-section-label">{strings.bookingConfirmedTitle}</div>
            <div className="mt-muted" style={{ marginBottom: 14 }}>{strings.bookingConfirmedBody}</div>
            <div
              style={{
                padding: '12px 16px',
                borderRadius: 14,
                background: 'rgba(255,193,7,0.14)',
                border: '1px solid var(--mt-gold)',
                marginBottom: 16
              }}
            >
              <div style={{ fontSize: 10.5, letterSpacing: 1.2, color: 'var(--mt-silver)', fontWeight: 700 }}>
                {strings.bookingRefLabel}
              </div>
              <div
                data-testid="confirmed-booking-ref"
                style={{ fontSize: 24, fontWeight: 800, color: 'var(--mt-gold)', fontFamily: "'Orbitron', sans-serif" }}
              >
                {confirmedRef}
              </div>
            </div>
            <div className="mt-grid-2">
              <button
                type="button"
                className="mt-btn-gold"
                style={{ minHeight: 44 }}
                onClick={() => {
                  setConfirmedRef(null);
                  onNavigateTrips();
                }}
              >
                {strings.viewMyTrips}
              </button>
              <button
                type="button"
                className="mt-btn-outline"
                onClick={() => {
                  setConfirmedRef(null);
                  onNavigateFleet();
                }}
              >
                {strings.openDispatchQueue}
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
};
