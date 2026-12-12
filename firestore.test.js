const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const WORKSPACE_ID = "maxtrack_dgl_phase1_trial_9f29afcc";
const OTHER_WORKSPACE_ID = "unauthorized_workspace_999";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validBookingPayload(workspaceId = WORKSPACE_ID, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    workspaceId,
    bookingRef: "MT-DGL-8842",
    customerName: "Arun Prakash",
    customerMobile: "9842188210",
    pickupLocation: "Dindigul Bus Stand",
    dropLocation: "Palani Murugan Temple",
    tripType: "OUTSTATION",
    journeyDate: "12 Dec 2026",
    journeyDateEpochDay: 20800,
    pickupTime: "09:30 AM",
    passengerCount: 4,
    vehicleCategory: "SEATER_4",
    status: "PENDING",
    assignedVehicleId: "",
    assignedVehicleReg: "",
    assignedDriverName: "",
    assignedDriverMobile: "",
    estimatedDistanceKm: 58.0,
    estimatedFareInr: 1240,
    finalFareInr: 0,
    etaMinutes: 12,
    progressPercent: 0,
    notes: "AC required",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validVehiclePayload(workspaceId = WORKSPACE_ID, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    workspaceId,
    regNumber: "TN 57 AB 4501",
    modelName: "Maruti Dzire Tour S",
    category: "SEDAN",
    fleetTier: "OWN",
    seatCapacity: 4,
    driverName: "Senthil Kumar",
    driverMobile: "9842145001",
    driverLicense: "TN57-20180011201",
    availabilityStatus: "AVAILABLE",
    onDuty: true,
    currentTripRef: "",
    currentLocationName: "Dindigul Bus Stand",
    latitude: 10.3673,
    longitude: 77.9803,
    speedKmh: 0,
    routeName: "Palani Road Corridor",
    gpsActive: false,
    gpsLastUpdatedMillis: 0,
    insuranceExpiry: "18 Oct 2027",
    permitExpiry: "22 Nov 2027",
    fitnessExpiry: "15 Sep 2027",
    nextServiceDue: "15 Jan 2027",
    serviceAlert: false,
    totalTripsCount: 148,
    totalRevenueInr: 214500,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validTariffPayload(workspaceId = WORKSPACE_ID, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    workspaceId,
    category: "SEATER_4",
    title: "4 Seater • Prime Sedan",
    subtitle: "Maruti Dzire, Toyota Etios",
    baseFareInr: 250,
    baseKmIncluded: 5,
    perKmRateInr: 16,
    outstationPerKmInr: 14,
    driverBattaInr: 400,
    waitingChargePerHourInr: 120,
    airportFlatFareInr: 1650,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validProfilePayload(workspaceId = WORKSPACE_ID, role = "OWNER", overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    workspaceId,
    role,
    fullName: "Max Track Proprietor",
    phone: "0451-2 888 777",
    email: "owner@maxtrackdindigul.in",
    addressOrBranch: "Palani Main Rd, Dindigul",
    badgeOrLicense: "OWNER-MASTER-CONTROL",
    assignedVehicleReg: "All Fleet Tiers",
    photoUri: "",
    notes: "Phase 1 Operational Trial",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validExpansionPayload(workspaceId = WORKSPACE_ID, overrides = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    workspaceId,
    ownFleetEnabled: true,
    partnerFleetEnabled: false,
    independentFleetEnabled: false,
    unlimitedBookingsEnabled: true,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Global default-deny: rejects root paths, workspace enumeration, and non-trial workspaces", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("trial_workspaces").get());
  await assertFails(db.collection("trial_workspaces").doc(WORKSPACE_ID).get());
  await assertFails(db.collection("trial_workspaces").doc(OTHER_WORKSPACE_ID).collection("bookings").get());
  await assertFails(
    db.collection("trial_workspaces").doc(OTHER_WORKSPACE_ID).collection("bookings").doc("bk_1").set(validBookingPayload(OTHER_WORKSPACE_ID))
  );
  await assertFails(db.collection("arbitrary_collection").doc("doc_1").set({ hello: "world" }));
});

test("Booking lifecycle: create, list, assign, start, progress, complete, and terminal lock", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const bkRef = db.collection("trial_workspaces").doc(WORKSPACE_ID).collection("bookings").doc("bk_100");

  await assertSucceeds(bkRef.set(validBookingPayload()));
  await assertSucceeds(db.collection("trial_workspaces").doc(WORKSPACE_ID).collection("bookings").get());

  // Cannot start trip before assigning a vehicle
  await assertFails(
    bkRef.update({
      status: "ACTIVE",
      etaMinutes: 20,
      progressPercent: 15,
      updatedAt: new Date(Date.now() - 1200),
    })
  );

  // Assign vehicle & driver
  await assertSucceeds(
    bkRef.update({
      status: "ASSIGNED",
      assignedVehicleId: "veh_tn57_01",
      assignedVehicleReg: "TN 57 AB 4501",
      assignedDriverName: "Senthil Kumar",
      assignedDriverMobile: "9842145001",
      etaMinutes: 10,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Start trip
  await assertSucceeds(
    bkRef.update({
      status: "ACTIVE",
      etaMinutes: 25,
      progressPercent: 15,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Complete trip
  await assertSucceeds(
    bkRef.update({
      status: "COMPLETED",
      finalFareInr: 1320,
      etaMinutes: 0,
      progressPercent: 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal lock: cannot mutate COMPLETED booking
  await assertFails(
    bkRef.update({
      status: "CANCELLED",
      etaMinutes: 0,
      notes: "Tampered after completion",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Hard delete prohibited
  await assertFails(bkRef.delete());
});

test("Booking security bounds: reject shadow fields, @DocumentId 'id', future timestamps, and workspace spoofing", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const col = db.collection("trial_workspaces").doc(WORKSPACE_ID).collection("bookings");

  await assertFails(col.doc("bk_shadow").set(validBookingPayload(WORKSPACE_ID, { isAdmin: true })));
  await assertFails(col.doc("bk_id").set(validBookingPayload(WORKSPACE_ID, { id: "bk_id" })));
  await assertFails(col.doc("bk_future").set(validBookingPayload(WORKSPACE_ID, { createdAt: new Date(Date.now() + 60000) })));
  await assertFails(col.doc("bk_spoof").set(validBookingPayload(OTHER_WORKSPACE_ID)));
});

test("FleetVehicle lifecycle: create, duty toggle, live GPS update, details edit, compliance update, and immutable regNumber", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const vehRef = db.collection("trial_workspaces").doc(WORKSPACE_ID).collection("vehicles").doc("veh_tn57_01");

  await assertSucceeds(vehRef.set(validVehiclePayload()));
  await assertSucceeds(db.collection("trial_workspaces").doc(WORKSPACE_ID).collection("vehicles").get());

  // Duty toggle
  await assertSucceeds(
    vehRef.update({
      onDuty: false,
      availabilityStatus: "OFFLINE",
      speedKmh: 0,
      gpsActive: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Live Android GPS telemetry update
  await assertSucceeds(
    vehRef.update({
      latitude: 10.3715,
      longitude: 77.9682,
      speedKmh: 48,
      currentLocationName: "Near Dindigul Rockfort (Live GPS)",
      routeName: "Malaikottai",
      onDuty: true,
      gpsActive: true,
      gpsLastUpdatedMillis: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Edit vehicle & driver details
  await assertSucceeds(
    vehRef.update({
      modelName: "Maruti Dzire ZXi",
      category: "SEDAN",
      fleetTier: "OWN",
      seatCapacity: 4,
      driverName: "Senthil Kumar M",
      driverMobile: "9842145099",
      driverLicense: "TN57-20180011299",
      availabilityStatus: "AVAILABLE",
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // Reject mutating immutable regNumber
  await assertFails(
    vehRef.update({
      regNumber: "TN 99 ZZ 0000",
      onDuty: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("TariffPlan, UserProfileRecord, and FleetExpansionConfig rules", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const ws = db.collection("trial_workspaces").doc(WORKSPACE_ID);

  // Tariff
  const tarRef = ws.collection("tariffs").doc("tariff_seater_4");
  await assertSucceeds(tarRef.set(validTariffPayload()));
  await assertSucceeds(
    tarRef.update({
      baseFareInr: 280,
      baseKmIncluded: 5,
      perKmRateInr: 18,
      outstationPerKmInr: 15,
      driverBattaInr: 450,
      waitingChargePerHourInr: 140,
      airportFlatFareInr: 1750,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(tarRef.update({ category: "SEATER_7", updatedAt: new Date(Date.now() - 300) }));

  // User profiles
  const profRef = ws.collection("profiles").doc("profile_owner");
  await assertSucceeds(profRef.set(validProfilePayload(WORKSPACE_ID, "OWNER")));
  await assertSucceeds(
    profRef.update({
      fullName: "Max Track Managing Director",
      phone: "0451-2 888 777",
      email: "md@maxtrackdindigul.in",
      addressOrBranch: "Palani Main Rd HQ",
      badgeOrLicense: "OWNER-01",
      assignedVehicleReg: "All Fleet",
      photoUri: "content://media/picker/0/photo_1",
      notes: "Updated profile",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(profRef.update({ role: "DRIVER", updatedAt: new Date(Date.now() - 200) }));

  // Fleet expansion config
  const cfgRef = ws.collection("config").doc("fleet_expansion");
  await assertSucceeds(cfgRef.set(validExpansionPayload()));
  await assertSucceeds(
    cfgRef.update({
      ownFleetEnabled: true,
      partnerFleetEnabled: true,
      independentFleetEnabled: false,
      unlimitedBookingsEnabled: true,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  // Reject listing config or writing unauthorized config doc
  await assertFails(ws.collection("config").get());
  await assertFails(ws.collection("config").doc("other_cfg").set(validExpansionPayload()));
});
