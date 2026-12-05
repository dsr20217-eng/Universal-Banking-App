const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated users are denied across all CoreLens collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("relayEndpoints").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("watchAddresses").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("algoFlows").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("dispatchLogs").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("aiInsights").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("customConnectors").get());
});

test("Authenticated owner can create/update profile and manage synced CoreLens collections", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Profile create + partial update (immutable uid/createdAt enforced, list denied)
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice Operator",
      email: "alice@example.com",
      preferredFiat: "USD",
      activeEnvironmentId: "mainnet_local",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      preferredFiat: "EUR",
      updatedAt: updated,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );
  await assertFails(alice.collection("users").get());

  // Relay Endpoint create, partial update, list, shadow-field & future-timestamp denial
  const relayRef = alice.collection("users").doc(ALICE_UID).collection("relayEndpoints").doc("relay_btc_1");
  await assertSucceeds(
    relayRef.set({
      userId: ALICE_UID,
      name: "Mempool.space Bitcoin Mainnet",
      chainName: "Bitcoin",
      ticker: "BTC",
      protocolType: "REST_GET",
      endpointUrl: "https://mempool.space/api",
      probeMethod: "GET /v1/fees/recommended",
      lastStatus: "HTTP 200 OK",
      latencyMs: 142,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    relayRef.update({
      lastStatus: "HTTP 200 OK",
      latencyMs: 98,
      updatedAt: updated,
    })
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("relayEndpoints").get());

  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("relayEndpoints").doc("relay_shadow").set({
      id: "relay_shadow", // forbidden @DocumentId field in doc body
      userId: ALICE_UID,
      name: "Shadow Relay",
      chainName: "Bitcoin",
      ticker: "BTC",
      protocolType: "REST_GET",
      endpointUrl: "https://mempool.space/api",
      probeMethod: "GET /",
      lastStatus: "OK",
      latencyMs: 10,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("relayEndpoints").doc("relay_future").set({
      userId: ALICE_UID,
      name: "Future Relay",
      chainName: "Bitcoin",
      ticker: "BTC",
      protocolType: "REST_GET",
      endpointUrl: "https://mempool.space/api",
      probeMethod: "GET /",
      lastStatus: "OK",
      latencyMs: 10,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Watch Address create, update & list
  const addrRef = alice.collection("users").doc(ALICE_UID).collection("watchAddresses").doc("addr_1");
  await assertSucceeds(
    addrRef.set({
      userId: ALICE_UID,
      label: "Cold Vault",
      chainName: "Bitcoin",
      ticker: "BTC",
      address: "bc1qxy2kgdygjrsqtzq2n0yrf2493p83kkfjhx0wlh",
      formatClassification: "Bech32 P2WPKH",
      confirmedSatoshis: 125000,
      txCount: 4,
      notes: "Treasury watch",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    addrRef.update({
      confirmedSatoshis: 150000,
      txCount: 5,
      updatedAt: updated,
    })
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("watchAddresses").get());

  // AlgoFlow create, update & list
  const flowRef = alice.collection("users").doc(ALICE_UID).collection("algoFlows").doc("flow_1");
  await assertSucceeds(
    flowRef.set({
      userId: ALICE_UID,
      name: "Fee Spike Sentinel",
      description: "Monitors mainnet mempool fee surges",
      category: "ORACLE",
      stepsCsv: "FETCH_ORACLE,EVAL_MATH,DISPATCH_WEBHOOK",
      mathFormula: "fastestFee > 40",
      triggerMode: "AUTO_60S",
      enabled: true,
      lastRunStatus: "SUCCESS",
      executionCount: 3,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    flowRef.update({
      enabled: false,
      executionCount: 4,
      updatedAt: updated,
    })
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("algoFlows").get());

  // Dispatch Log & AI Insight immutable creates + update rejection
  const logRef = alice.collection("users").doc(ALICE_UID).collection("dispatchLogs").doc("log_1");
  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      boxType: "OUTBOX",
      subject: "Deploy Webhook Notification",
      recipientEmail: "genisisexodusleviticus@gmail.com",
      targetWebhookUrl: "https://example.com/api/deploy",
      status: "DELIVERED_WEBHOOK",
      httpStatusCode: 200,
      createdAt: created,
    })
  );
  await assertFails(logRef.update({ status: "FAILED" }));

  const aiRef = alice.collection("users").doc(ALICE_UID).collection("aiInsights").doc("ai_1");
  await assertSucceeds(
    aiRef.set({
      userId: ALICE_UID,
      topic: "Mempool Fee & Node Readiness",
      promptSummary: "Analyze live Bitcoin Mainnet telemetry",
      modelName: "gemini-4-hydrogen",
      responseMarkdown: "Mainnet RPC and fee oracle healthy.",
      createdAt: created,
    })
  );
  await assertFails(aiRef.update({ topic: "Tampered" }));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("aiInsights").get());

  // CustomConnector create, update, list & invalid type/future timestamp rejection
  const connRef = alice.collection("users").doc(ALICE_UID).collection("customConnectors").doc("conn_1");
  await assertSucceeds(
    connRef.set({
      userId: ALICE_UID,
      name: "Treasury Cold Safe",
      connectorType: "DAPP",
      endpointOrAddress: "https://app.safe.global",
      authHeaderName: "X-API-Key",
      chainOrNetwork: "Ethereum",
      statusLabel: "Linked",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    connRef.update({
      statusLabel: "Verified HTTP 200",
      updatedAt: updated,
    })
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("customConnectors").get());
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("customConnectors").doc("conn_bad").set({
      userId: ALICE_UID,
      name: "Invalid",
      connectorType: "UNKNOWN_TYPE",
      endpointOrAddress: "https://example.com",
      authHeaderName: "",
      chainOrNetwork: "ETH",
      statusLabel: "Linked",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user isolation blocks Bob from reading or writing Alice's documents", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      preferredFiat: "USD",
      activeEnvironmentId: "mainnet_local",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("relayEndpoints").doc("relay_1").set({
      userId: ALICE_UID,
      name: "Alice Node",
      chainName: "Bitcoin",
      ticker: "BTC",
      protocolType: "JSON_RPC",
      endpointUrl: "http://127.0.0.1:8332",
      probeMethod: "getblockchaininfo",
      lastStatus: "OK",
      latencyMs: 12,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("relayEndpoints").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("relayEndpoints").doc("relay_1").get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("relayEndpoints").doc("relay_1").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("aiInsights").doc("ai_bob").set({
      userId: BOB_UID,
      topic: "Spoof",
      promptSummary: "Spoof",
      modelName: "gemini-4-hydrogen",
      responseMarkdown: "Spoof",
      createdAt: created,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("customConnectors").get());
});
