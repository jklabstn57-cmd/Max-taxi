import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { App } from '../App';
import { FakeMaxTrackDataSource } from './fakeDataSource';
import { Booking, currentEpochDay } from '../types/maxtrack';
import { PHASE1_TRIAL_WORKSPACE_ID } from '../data/seedData';

function createSampleBookings(today = currentEpochDay()): Booking[] {
  return [
    {
      id: 'bk_active_1',
      workspaceId: PHASE1_TRIAL_WORKSPACE_ID,
      bookingRef: 'MT-DGL-9012',
      customerName: 'Karthikeyan S',
      customerMobile: '9842112233',
      pickupLocation: 'Dindigul Bus Stand',
      dropLocation: 'Palani Murugan Temple',
      tripType: 'OUTSTATION',
      journeyDate: '12 Dec 2026',
      journeyDateEpochDay: today,
      pickupTime: '08:30 AM',
      passengerCount: 4,
      vehicleCategory: 'SEATER_4',
      status: 'ACTIVE',
      assignedVehicleId: 'veh_tn57_01',
      assignedVehicleReg: 'TN 57 AB 8801',
      assignedDriverName: 'Muthukumar R',
      assignedDriverMobile: '9842100001',
      estimatedDistanceKm: 58,
      estimatedFareInr: 1850,
      finalFareInr: 0,
      etaMinutes: 14,
      progressPercent: 45,
      notes: 'UPI preferred',
      createdAtMillis: 1000
    },
    {
      id: 'bk_pending_2',
      workspaceId: PHASE1_TRIAL_WORKSPACE_ID,
      bookingRef: 'MT-DGL-9024',
      customerName: 'Priya R',
      customerMobile: '9789001122',
      pickupLocation: 'Dindigul Railway Junction',
      dropLocation: 'Madurai Airport (IXM)',
      tripType: 'AIRPORT',
      journeyDate: '12 Dec 2026',
      journeyDateEpochDay: today,
      pickupTime: '11:00 AM',
      passengerCount: 2,
      vehicleCategory: 'SEATER_4',
      status: 'PENDING',
      assignedVehicleId: '',
      assignedVehicleReg: '',
      assignedDriverName: '',
      assignedDriverMobile: '',
      estimatedDistanceKm: 76,
      estimatedFareInr: 1650,
      finalFareInr: 0,
      etaMinutes: 20,
      progressPercent: 0,
      notes: '',
      createdAtMillis: 2000
    },
    {
      id: 'bk_done_3',
      workspaceId: PHASE1_TRIAL_WORKSPACE_ID,
      bookingRef: 'MT-DGL-8988',
      customerName: 'Arun M',
      customerMobile: '9443123456',
      pickupLocation: 'Dindigul Collectorate',
      dropLocation: 'Kodaikanal Hill Station',
      tripType: 'OUTSTATION',
      journeyDate: '12 Dec 2026',
      journeyDateEpochDay: today,
      pickupTime: '06:00 AM',
      passengerCount: 6,
      vehicleCategory: 'SEATER_7',
      status: 'COMPLETED',
      assignedVehicleId: 'veh_tn57_03',
      assignedVehicleReg: 'TN 57 CD 8803',
      assignedDriverName: 'Senthil Nathan',
      assignedDriverMobile: '9842100003',
      estimatedDistanceKm: 96,
      estimatedFareInr: 3200,
      finalFareInr: 3250,
      etaMinutes: 0,
      progressPercent: 100,
      notes: 'UPI settled',
      createdAtMillis: 500
    }
  ];
}

async function openRoleTrips(user: ReturnType<typeof userEvent.setup>) {
  await user.click(screen.getByTestId('nav-tab-fleet'));
  await user.click(screen.getByTestId('fleet-tile-mytrip'));
  await user.click(screen.getByTestId('tile1-mode-roles'));
}

describe('MAX TRACK Role-Tailored My Trips Views (inside Fleet Tile 1)', () => {
  it('Concept 1 (Passenger View): strictly shows only passenger bookings, active Mini Map + 4-digit OTP, and hides fleet/other customers', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    fake.bookings = createSampleBookings();
    render(<App dataSource={fake} startOnSplash={false} />);

    await openRoleTrips(user);
    expect(screen.getByTestId('my-trips-role-switcher')).toBeInTheDocument();
    expect(screen.getByTestId('passenger-trips-view')).toBeInTheDocument();

    // Active ride MT-DGL-9012 belongs to Karthikeyan S — shows Mini Map + 4-digit OTP
    expect(screen.getByTestId('passenger-active-ride-card')).toBeInTheDocument();
    expect(screen.getByTestId('passenger-mini-map')).toBeInTheDocument();
    expect(screen.getByTestId('passenger-ride-otp')).toHaveTextContent(/OTP \d{4}/);

    // Strictly isolated: other customers' bookings (MT-DGL-9024, MT-DGL-8988) and fleet/driver KPIs are hidden
    expect(screen.getByTestId('trip-card-MT-DGL-9012')).toBeInTheDocument();
    expect(screen.queryByTestId('trip-card-MT-DGL-9024')).not.toBeInTheDocument();
    expect(screen.queryByTestId('trip-card-MT-DGL-8988')).not.toBeInTheDocument();
    expect(screen.queryByTestId('driver-duty-metrics')).not.toBeInTheDocument();
    expect(screen.queryByTestId('management-kpi-bar')).not.toBeInTheDocument();

    // Invoice PDF & WhatsApp Receipt buttons present in Passenger history
    expect(screen.getByTestId('trip-invoice-MT-DGL-9012')).toBeInTheDocument();
    expect(screen.getByTestId('trip-whatsapp-MT-DGL-9012')).toBeInTheDocument();
  });

  it('Concept 1 (Passenger View No Active Ride): displays Last Completed Trip card with Gold Re-Book button that pre-fills Book tab', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    const completedOnly = createSampleBookings().filter((b) => b.bookingRef === 'MT-DGL-8988');
    fake.bookings = completedOnly;

    render(<App dataSource={fake} startOnSplash={false} />);
    await openRoleTrips(user);

    expect(screen.queryByTestId('passenger-active-ride-card')).not.toBeInTheDocument();
    expect(screen.getByTestId('passenger-last-completed-card')).toBeInTheDocument();

    await user.click(screen.getByTestId('passenger-rebook-btn'));
    // Navigates back to Book tab with pickup & drop pre-filled from last completed trip
    expect(screen.getByTestId('wizard-step-1')).toBeInTheDocument();
    expect(screen.getByTestId('pickup-input')).toHaveValue('Dindigul Collectorate');
    expect(screen.getByTestId('drop-input')).toHaveValue('Kodaikanal Hill Station');
  });

  it('Concept 2 (Driver View): displays 4-Metric Duty Strip, Opening/Closing KM inputs, End Trip completion, and chronological Today A-to-Z Ride Log', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    fake.bookings = createSampleBookings();
    // Mark veh_tn57_01 ON_TRIP matching bk_active_1
    fake.vehicles = fake.vehicles.map((v) =>
      v.id === 'veh_tn57_01' ? { ...v, availabilityStatus: 'ON_TRIP', currentTripRef: 'MT-DGL-9012' } : v
    );

    render(<App dataSource={fake} startOnSplash={false} />);

    await openRoleTrips(user);
    await user.click(screen.getByTestId('role-switch-driver'));

    expect(screen.getByTestId('driver-trips-view')).toBeInTheDocument();
    expect(screen.getByTestId('driver-duty-metrics')).toBeInTheDocument();
    expect(screen.getByTestId('driver-active-duty-card')).toBeInTheDocument();

    // Switch driver cab selector to veh_tn57_01 which has the active trip MT-DGL-9012
    await user.selectOptions(screen.getByTestId('driver-vehicle-selector'), 'veh_tn57_01');

    // Update Opening & Closing KM and switch payment mode to CASH, then End Trip
    const openInput = screen.getByTestId('driver-opening-km-input');
    const closeInput = screen.getByTestId('driver-closing-km-input');
    await user.clear(openInput);
    await user.type(openInput, '45000');
    await user.clear(closeInput);
    await user.type(closeInput, '45064');
    await user.click(screen.getByTestId('driver-pay-cash'));
    await user.click(screen.getByTestId('driver-end-trip-btn'));

    // Completed trip now appears in Today's A-to-Z Ride Log chronologically with KM, fare, and CASH badge
    const logCard = await screen.findByTestId('driver-atoz-ride-log');
    const row = await within(logCard).findByTestId('driver-log-row-MT-DGL-9012');
    expect(row).toHaveTextContent('#1');
    expect(row).toHaveTextContent('64 km');
    expect(row).toHaveTextContent('CASH');
    expect(screen.getByTestId('driver-kpi-km')).toHaveTextContent('64 km');
  });

  it('Concept 3 (Management View): displays 4-KPI Command Bar, 20-cab Car-Wise Live Performance table, and Completed Trip Invoices with PDF access', async () => {
    const user = userEvent.setup();
    const fake = new FakeMaxTrackDataSource();
    fake.bookings = createSampleBookings();
    fake.vehicles = fake.vehicles.map((v) =>
      v.id === 'veh_tn57_01' ? { ...v, availabilityStatus: 'ON_TRIP', currentTripRef: 'MT-DGL-9012' } : v
    );

    render(<App dataSource={fake} startOnSplash={false} />);

    await openRoleTrips(user);
    await user.click(screen.getByTestId('role-switch-management'));

    expect(screen.getByTestId('management-trips-view')).toBeInTheDocument();
    expect(screen.getByTestId('management-kpi-bar')).toBeInTheDocument();
    expect(screen.getByTestId('mgmt-kpi-running')).toHaveTextContent('1/20');

    // Car-Wise Live Performance table lists all 20 TN57 vehicles
    const table = screen.getByTestId('management-car-table');
    const rows = within(table).getAllByTestId(/^mgmt-car-row-veh_tn57_/);
    expect(rows).toHaveLength(20);

    // Quick access to completed trip invoices opens Invoice PDF modal
    await user.click(screen.getByTestId('mgmt-invoice-pdf-MT-DGL-8988'));
    expect(screen.getByTestId('invoice-modal')).toBeInTheDocument();
  });
});
