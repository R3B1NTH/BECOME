const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_01";
const BOB = "bob_uid_02";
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied all access", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("users").doc(ALICE).collection("goals").get());
  await assertFails(
    db.collection("users").doc(ALICE).collection("goals").doc("g1").set({
      userId: ALICE,
      title: "Learn Linux",
      category: "Cybersecurity",
      status: "In progress",
      progress: 20,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE).collection("journalEntries").doc("j1").set({
      userId: ALICE,
      title: "Private Thought",
      content: "For my eyes only",
      category: "Daily journal",
      dateKey: "2026-12-22",
      createdAt: now,
      updatedAt: now,
    });
  });
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE).collection("journalEntries").doc("j1").get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("journalEntries").get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("journalEntries").doc("j1").delete());
});

test("Owner can create, update, and list profile and core collections", async () => {
  const db = testEnv.authenticatedContext(ALICE).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    db.collection("users").doc(ALICE).set({
      userId: ALICE,
      displayName: "Amara",
      currency: "KES",
      themeMode: "LIGHT",
      dailyStepGoal: 8000,
      waterGoalMl: 2500,
      onboardingCompleted: true,
      notificationsEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE).update({
      vision2027: "Become a confident cybersecurity analyst.",
      updatedAt: updated,
    })
  );
  await assertFails(
    db.collection("users").doc(ALICE).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE).collection("goals").doc("goal_1").set({
      userId: ALICE,
      title: "Earn CompTIA Security+",
      category: "Cybersecurity",
      status: "In progress",
      progress: 35,
      milestones: ["Networking basics", "Practice exams"],
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE).collection("goals").doc("goal_1").update({
      progress: 50,
      updatedAt: updated,
    })
  );
  await assertSucceeds(db.collection("users").doc(ALICE).collection("goals").get());
  await assertSucceeds(
    db.collection("users").doc(ALICE).collection("transactions").doc("tx_1").set({
      userId: ALICE,
      title: "Monthly Salary",
      amount: 85000,
      txType: "INCOME",
      category: "Business",
      dateKey: "2026-12-22",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE).collection("habits").doc("hab_1").set({
      userId: ALICE,
      name: "Morning Prayer",
      category: "Spirituality",
      completedDates: ["2026-12-22"],
      streakCount: 1,
      bestStreak: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE).collection("cyberItems").doc("lab_1").set({
      userId: ALICE,
      itemType: "LAB",
      title: "Linux Fundamentals Part 1",
      subtitle: "TryHackMe",
      status: "Learning",
      progress: 60,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE).collection("dailyWins").doc("win_1").set({
      userId: ALICE,
      dateKey: "2026-12-22",
      title: "Finish TryHackMe room",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE).collection("focusSessions").doc("foc_1").set({
      userId: ALICE,
      taskTitle: "Network study",
      category: "Cybersecurity",
      durationMinutes: 25,
      completed: true,
      dateKey: "2026-12-22",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE).collection("reminders").doc("rem_1").set({
      userId: ALICE,
      title: "Evening Routine",
      message: "Time to wind down and reflect.",
      category: "Habits",
      timeText: "21:00",
      enabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE).collection("wellnessLogs").doc("wel_1").set({
      userId: ALICE,
      dateKey: "2026-12-22",
      logKind: "STEPS",
      steps: 6420,
      waterMl: 1500,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(ALICE).collection("calendarEvents").doc("evt_1").set({
      userId: ALICE,
      title: "Cybersecurity Study Block",
      category: "STUDY",
      dateKey: "2026-12-22",
      startTime: "18:00",
      endTime: "19:30",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Invalid payloads and future timestamps are rejected", async () => {
  const db = testEnv.authenticatedContext(ALICE).firestore();
  const future = new Date(Date.now() + 120000);
  const now = new Date(Date.now() - 1000);

  await assertFails(
    db.collection("users").doc(ALICE).collection("goals").doc("bad_1").set({
      userId: BOB, // spoofed user
      title: "Spoof",
      category: "Finances",
      status: "In progress",
      progress: 10,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    db.collection("users").doc(ALICE).collection("goals").doc("bad_2").set({
      userId: ALICE,
      title: "Future Goal",
      category: "Finances",
      status: "In progress",
      progress: 10,
      createdAt: future,
      updatedAt: future,
    })
  );
  await assertFails(
    db.collection("users").doc(ALICE).collection("goals").doc("bad_3").set({
      userId: ALICE,
      title: "Over 100%",
      category: "Finances",
      status: "In progress",
      progress: 150,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    db.collection("users").doc(ALICE).collection("transactions").doc("bad_tx").set({
      userId: ALICE,
      title: "Negative",
      amount: -500,
      txType: "EXPENSE",
      category: "Food",
      dateKey: "2026-12-22",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    db.collection("users").doc(ALICE).set({
      userId: ALICE,
      displayName: "Amara",
      currency: "KES",
      themeMode: "LIGHT",
      extraAdminField: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("All remaining collections support owner CRUD and reject cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 5000);

  // Vision items
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("visionItems").doc("vis_1").set({
      userId: ALICE,
      boardCategory: "Career and cybersecurity",
      title: "First Security Analyst Role",
      quoteText: "Prepared and poised.",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Savings goals & budgets
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("savingsGoals").doc("sav_1").set({
      userId: ALICE,
      name: "Emergency Fund",
      targetAmount: 100000,
      currentAmount: 25000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("budgets").doc("bud_1").set({
      userId: ALICE,
      category: "Food",
      monthlyLimit: 15000,
      monthKey: "2026-12",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Journal entries
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("journalEntries").doc("jrn_1").set({
      userId: ALICE,
      title: "Gratitude note",
      content: "Proud of showing up today.",
      category: "Gratitude",
      dateKey: "2026-12-22",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Spiritual entries
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("spiritualEntries").doc("spi_1").set({
      userId: ALICE,
      entryType: "PRAYER",
      title: "Wisdom for 2027",
      content: "Guide my steps.",
      answered: false,
      dateKey: "2026-12-22",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Relationships
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("relationships").doc("rel_1").set({
      userId: ALICE,
      personName: "Mom",
      relation: "Family",
      eventTitle: "Birthday Dinner",
      eventType: "Birthday",
      dateKey: "2027-03-14",
      done: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  // AI reflections
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("aiReflections").doc("air_1").set({
      userId: ALICE,
      kind: "ANNUAL_REVIEW",
      prompt: "2027 Reflection",
      responseText: "Steady growth every quarter.",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user isolation checks
  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("savingsGoals").doc("sav_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("aiReflections").doc("air_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("relationships").doc("rel_1").delete());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("visionItems").doc("vis_1").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("aiReflections").doc("air_1").delete());

  // Reject blank journal content and zero budget
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("journalEntries").doc("bad_jrn").set({
      userId: ALICE,
      title: "Empty",
      content: "",
      category: "Daily journal",
      dateKey: "2026-12-22",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("budgets").doc("bad_bud").set({
      userId: ALICE,
      category: "Food",
      monthlyLimit: 0,
      monthKey: "2026-12",
      createdAt: now,
      updatedAt: now,
    })
  );
});

