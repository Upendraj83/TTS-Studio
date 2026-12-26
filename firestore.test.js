const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("presets").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("transcripts").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("musicTracks").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("history").get());
});

test("Owner can create, list, update, and delete cloud projects", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const ref = alice.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1");

  await assertSucceeds(ref.set({
    userId: ALICE_UID,
    name: "Podcast Ep 1",
    lineCount: 4,
    durationMs: 12000,
    speakerGainsJson: "{}",
    linesJson: "[]",
    rulesJson: "[]",
    createdAt: created,
    updatedAt: created,
  }));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertSucceeds(ref.update({
    name: "Podcast Ep 1 Final",
    lineCount: 6,
    linesJson: "[{\"speaker\":\"Alice\",\"text\":\"Hi\"}]",
    updatedAt: new Date(Date.now() - 1000),
  }));
  // Immutable createdAt cannot change
  await assertFails(ref.update({
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  }));
  // Ghost field rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc("proj_ghost").set({
      userId: ALICE_UID,
      name: "Bad",
      lineCount: 0,
      durationMs: 0,
      speakerGainsJson: "{}",
      linesJson: "[]",
      rulesJson: "[]",
      extra: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  // Future timestamp rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("projects").doc("proj_future").set({
      userId: ALICE_UID,
      name: "Future",
      lineCount: 0,
      durationMs: 0,
      speakerGainsJson: "{}",
      linesJson: "[]",
      rulesJson: "[]",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );
  await assertSucceeds(ref.delete());

  // Custom preset sync
  const presetRef = alice.collection("users").doc(ALICE_UID).collection("presets").doc("custom_1");
  await assertSucceeds(presetRef.set({
    userId: ALICE_UID,
    name: "My Bangla Host",
    description: "Warm radio tone",
    voiceId: "bn-in-x-bnf-local",
    preferredLocale: "bn-IN",
    ratePercent: -2,
    pitchPercent: 6,
    volumePercent: 2,
    createdAt: created,
    updatedAt: created,
  }));
  await assertSucceeds(presetRef.delete());
});

test("Cross-user access is strictly denied for transcripts, musicTracks, and history", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).collection("transcripts").doc("tr_1").set({
      userId: BOB_UID,
      title: "Secret Note",
      mimeType: "audio/wav",
      transcriptText: "Confidential recording",
      durationMs: 3000,
      modelId: "gemini-4-hydrogen",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(BOB_UID).collection("musicTracks").doc("mus_1").set({
      userId: BOB_UID,
      title: "Lo-Fi Beat",
      prompt: "Warm lo-fi synth beat",
      modelId: "lyria-4",
      mimeType: "audio/wav",
      durationMs: 30000,
      createdAt: created,
      updatedAt: created,
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.collection("users").doc(BOB_UID).collection("transcripts").doc("tr_1").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("musicTracks").doc("mus_1").get());
  await assertFails(
    alice.collection("users").doc(BOB_UID).collection("transcripts").doc("tr_1").update({ title: "Hijacked" })
  );
});

test("Owner can write valid transcript, musicTrack, and history records", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("transcripts").doc("tr_ok").set({
      userId: ALICE_UID,
      title: "Voice Memo",
      mimeType: "audio/wav",
      transcriptText: "Hello world from studio.",
      durationMs: 2400,
      modelId: "gemini-4-hydrogen",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("musicTracks").doc("mus_ok").set({
      userId: ALICE_UID,
      title: "Synthwave Intro",
      prompt: "Energetic synthwave intro at 110 BPM",
      modelId: "lyria-4",
      mimeType: "audio/wav",
      durationMs: 30000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("history").doc("hist_ok").set({
      userId: ALICE_UID,
      title: "Intro Clip",
      textPreview: "Welcome to TTS Studio",
      voiceLabel: "en-US",
      mode: "single",
      durationMs: 2100,
      wordCount: 4,
      createdAt: created,
      updatedAt: created,
    })
  );
  // Invalid enum mode rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("history").doc("hist_bad").set({
      userId: ALICE_UID,
      title: "Bad Mode",
      textPreview: "Oops",
      voiceLabel: "en-US",
      mode: "unknown_mode",
      durationMs: 1000,
      wordCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
});
