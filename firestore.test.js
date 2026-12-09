const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_rd_01";
const BOB_UID = "bob_rd_02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function buildValidServicePayload(uid, overrides = {}) {
  const nowPast = new Date(Date.now() - 5000);
  return {
    userId: uid,
    providerName: "Carlos Méndez",
    title: "Instalación y mantenimiento de inversor y paneles",
    category: "ELECTRICIDAD",
    city: "Santo Domingo",
    description: "Electricista certificado con 10 años de experiencia en inversores, breakers y cableado residencial.",
    businessWhatsapp: "18095551234",
    priceFromDop: 1500,
    priceUnit: "POR_SERVICIO",
    visibility: "PUBLIC",
    ratingAvg: 0,
    reviewCount: 0,
    verified: false,
    featured: false,
    experienceYears: 10,
    responseTime: "Responde en 15 min",
    createdAt: nowPast,
    updatedAt: nowPast,
    ...overrides,
  };
}

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("services").where("visibility", "==", "PUBLIC").get());
  await assertFails(
    unauthDb.collection("services").doc("srv_1").set(buildValidServicePayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("favorites").get());
});

test("Authenticated owner: valid service create, partial update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("services").doc("srv_alice_1").set(buildValidServicePayload(ALICE_UID))
  );

  // Partial update preserving immutable fields (userId, createdAt, verified, featured)
  await assertSucceeds(
    aliceDb.collection("services").doc("srv_alice_1").update({
      title: "Electricista residencial 24 horas en Santo Domingo",
      priceFromDop: 1800,
      visibility: "PRIVATE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("services").doc("srv_alice_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject privilege escalation (verified/featured)
  await assertFails(
    aliceDb.collection("services").doc("srv_alice_1").update({
      verified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(aliceDb.collection("services").doc("srv_alice_1").delete());
});

test("Service creation rejects @DocumentId 'id' field, privilege spoofing, and invalid category", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(
    aliceDb.collection("services").doc("srv_bad_id").set(
      buildValidServicePayload(ALICE_UID, { id: "srv_bad_id" })
    )
  );
  await assertFails(
    aliceDb.collection("services").doc("srv_spoof").set(
      buildValidServicePayload(ALICE_UID, { verified: true })
    )
  );
  await assertFails(
    aliceDb.collection("services").doc("srv_cat").set(
      buildValidServicePayload(ALICE_UID, { category: "INVALID_CAT" })
    )
  );
  await assertFails(
    aliceDb.collection("services").doc("srv_future").set(
      buildValidServicePayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );
});

test("Marketplace queries: PUBLIC list query succeeds, unfiltered query fails when private docs exist", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("services").doc("srv_public").set(
      buildValidServicePayload(BOB_UID, { visibility: "PUBLIC" })
    );
    await adminDb.collection("services").doc("srv_private").set(
      buildValidServicePayload(BOB_UID, { visibility: "PRIVATE" })
    );
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Matches Kotlin repository: .whereEqualTo("visibility", "PUBLIC")
  await assertSucceeds(
    aliceDb.collection("services").where("visibility", "==", "PUBLIC").get()
  );

  // Matches Kotlin repository: .whereEqualTo("userId", uid)
  await assertSucceeds(
    aliceDb.collection("services").where("userId", "==", ALICE_UID).get()
  );

  // Unfiltered query exposes Bob's PRIVATE service -> must be denied
  await assertFails(aliceDb.collection("services").get());

  // Cross-user update/delete must be denied
  await assertFails(
    aliceDb.collection("services").doc("srv_public").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("services").doc("srv_public").delete());
});

test("User profile, favorites, and contracts enforce strict owner isolation and terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const nowPast = new Date(Date.now() - 5000);

  // Profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Santana",
      city: "Santiago",
      createdAt: nowPast,
      updatedAt: nowPast,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Favorites
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("seed_plomero_1").set({
      serviceId: "seed_plomero_1",
      title: "Destape de tuberías",
      providerName: "Juan Pérez",
      category: "PLOMERIA",
      city: "Santo Domingo",
      priceFromDop: 1200,
      createdAt: nowPast,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );

  // Contracts + terminal COMPLETED lock
  const contractRef = aliceDb.collection("users").doc(ALICE_UID).collection("contracts").doc("ctr_1");
  await assertSucceeds(
    contractRef.set({
      serviceId: "seed_plomero_1",
      serviceTitle: "Destape de tuberías",
      providerName: "Juan Pérez",
      category: "PLOMERIA",
      city: "Santo Domingo",
      businessWhatsapp: "18095559999",
      priceFromDop: 1200,
      status: "CONTACTED",
      createdAt: nowPast,
      updatedAt: nowPast,
    })
  );
  await assertSucceeds(
    contractRef.update({
      status: "HIRED",
      notes: "Cita confirmada para mañana 9:00 AM",
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    contractRef.update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Terminal state lock: once COMPLETED, status cannot be reverted
  await assertFails(
    contractRef.update({
      status: "HIRED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
