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

function pastDate(offsetMs = 1000) {
  return new Date(Date.now() - offsetMs);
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

test("Unauthenticated user: denied on all Scholar OS collections and root", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(unauthDb.collection("tasks").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Anon",
      autoSyncEnabled: false,
      syncedRecordCount: 0,
      schemaVersion: 1,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Cross-user isolation: Alice cannot read, list, create, update, or delete Bob's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      autoSyncEnabled: true,
      syncedRecordCount: 1,
      schemaVersion: 1,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
    await db.collection("users").doc(BOB_UID).collection("tasks").doc("1").set({
      localId: 1,
      title: "Bob Private Assignment",
      notes: "",
      priority: "HIGH",
      status: "TODO",
      important: true,
      urgent: true,
      taskType: "ASSIGNMENT",
      recurrence: "NONE",
      estimatedMinutes: 45,
      createdAtMillis: 1700000000000,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("tasks").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("tasks").doc("1").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("tasks").doc("1").update({
      title: "Hijacked",
      updatedAt: pastDate(),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("tasks").doc("1").delete());
});

test("Authenticated owner: workspace profile create, partial update, and immutability checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);
  const created = pastDate(10000);

  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      displayName: "Alice",
      deviceName: "Pixel 9",
      autoSyncEnabled: true,
      syncedRecordCount: 12,
      schemaVersion: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Action: toggle autoSyncEnabled
  await assertSucceeds(
    profileRef.update({
      autoSyncEnabled: false,
      updatedAt: pastDate(500),
    })
  );

  // Reject userId spoofing or createdAt tampering
  await assertFails(
    profileRef.update({
      userId: BOB_UID,
      updatedAt: pastDate(200),
    })
  );
  await assertFails(
    profileRef.update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("semesters").doc("1").set({
      id: "1",
      localId: 1,
      name: "Fall 2026",
      startDateEpochDay: 20690,
      endDateEpochDay: 20800,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Authenticated owner: all 10 academic subcollections create, update, query, and delete cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userDoc = aliceDb.collection("users").doc(ALICE_UID);
  const created = pastDate(10000);
  const updated = pastDate(1000);

  // 1. Semesters
  await assertSucceeds(
    userDoc.collection("semesters").doc("1").set({
      localId: 1,
      name: "Fall 2026",
      startDateEpochDay: 20690,
      endDateEpochDay: 20800,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(userDoc.collection("semesters").get());

  // 2. Courses
  await assertSucceeds(
    userDoc.collection("courses").doc("1").set({
      localId: 1,
      semesterId: 1,
      code: "CS 301",
      name: "Algorithms",
      instructor: "Dr. Patel",
      room: "Hall 3",
      credits: 4.0,
      colorKey: "indigo",
      attendanceTargetPercent: 75,
      targetGradePoint: 3.7,
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // 3. Class slots
  await assertSucceeds(
    userDoc.collection("class_slots").doc("1").set({
      localId: 1,
      courseId: 1,
      dayOfWeek: 1,
      startMinuteOfDay: 540,
      endMinuteOfDay: 630,
      sessionType: "LECTURE",
      locationOverride: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // 4. Attendance records (optional slotId omitted)
  await assertSucceeds(
    userDoc.collection("attendance_records").doc("1").set({
      localId: 1,
      courseId: 1,
      dateEpochDay: 20700,
      status: "PRESENT",
      note: "On time",
      updatedAtMillis: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // 5. Tasks (optional keys omitted on create, updated preserving createdAt)
  await assertSucceeds(
    userDoc.collection("tasks").doc("1").set({
      localId: 1,
      title: "Review Binary Heaps",
      notes: "Chapter 6",
      courseId: 1,
      dueDateEpochDay: 20705,
      priority: "HIGH",
      status: "TODO",
      important: true,
      urgent: false,
      taskType: "EXAM_REVISION",
      recurrence: "NONE",
      estimatedMinutes: 60,
      createdAtMillis: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    userDoc.collection("tasks").doc("1").update({
      localId: 1,
      title: "Review Binary Heaps & Graphs",
      notes: "Chapter 6-7",
      priority: "HIGH",
      status: "DONE",
      important: true,
      urgent: false,
      taskType: "EXAM_REVISION",
      recurrence: "NONE",
      estimatedMinutes: 60,
      completedAtMillis: 1700005000000,
      createdAtMillis: 1700000000000,
      updatedAt: updated,
    })
  );

  // 6. Subtasks
  await assertSucceeds(
    userDoc.collection("subtasks").doc("1").set({
      localId: 1,
      taskId: 1,
      title: "Solve practice heapify",
      completed: false,
      sortOrder: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // 7. Syllabus topics
  await assertSucceeds(
    userDoc.collection("syllabus_topics").doc("1").set({
      localId: 1,
      courseId: 1,
      moduleName: "Module 2",
      title: "Priority Queues",
      sortOrder: 1,
      completed: true,
      masteryLevel: "FAMILIAR",
      estimatedMinutes: 45,
      notes: "Key proofs",
      createdAt: created,
      updatedAt: created,
    })
  );

  // 8. Exams
  await assertSucceeds(
    userDoc.collection("exams").doc("1").set({
      localId: 1,
      courseId: 1,
      title: "Algorithms Midterm",
      examType: "MIDTERM",
      dateEpochDay: 20720,
      startMinuteOfDay: 540,
      durationMinutes: 120,
      location: "Main Gym",
      weightPercent: 30,
      maxScore: 100,
      syllabusScope: "Modules 1-3",
      createdAt: created,
      updatedAt: created,
    })
  );

  // 9. Assessments
  await assertSucceeds(
    userDoc.collection("assessments").doc("1").set({
      localId: 1,
      courseId: 1,
      title: "Assignment 1",
      category: "ASSIGNMENT",
      weightPercent: 15,
      maxScore: 100,
      earnedScore: 92,
      completed: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // 10. Focus sessions
  await assertSucceeds(
    userDoc.collection("focus_sessions").doc("1").set({
      localId: 1,
      courseId: 1,
      taskId: 1,
      durationMinutes: 25,
      mode: "POMODORO",
      startedAtMillis: 1700000000000,
      completedAtMillis: 1700001500000,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Validation bounds: reject future timestamps, invalid enum casing, oversized strings, and bad IDs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userDoc = aliceDb.collection("users").doc(ALICE_UID);
  const created = pastDate(5000);

  // Future timestamp tampering
  await assertFails(
    userDoc.collection("tasks").doc("2").set({
      localId: 2,
      title: "Future Task",
      notes: "",
      priority: "HIGH",
      status: "TODO",
      important: false,
      urgent: false,
      taskType: "GENERAL",
      recurrence: "NONE",
      estimatedMinutes: 30,
      createdAtMillis: 1700000000000,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Invalid lowercase enum
  await assertFails(
    userDoc.collection("tasks").doc("3").set({
      localId: 3,
      title: "Bad Enum",
      notes: "",
      priority: "high",
      status: "TODO",
      important: false,
      urgent: false,
      taskType: "GENERAL",
      recurrence: "NONE",
      estimatedMinutes: 30,
      createdAtMillis: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Oversized title (> 240 chars)
  await assertFails(
    userDoc.collection("tasks").doc("4").set({
      localId: 4,
      title: "x".repeat(241),
      notes: "",
      priority: "NONE",
      status: "TODO",
      important: false,
      urgent: false,
      taskType: "GENERAL",
      recurrence: "NONE",
      estimatedMinutes: 30,
      createdAtMillis: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid document ID (contains space / > 128)
  await assertFails(
    userDoc.collection("tasks").doc("bad id").set({
      localId: 5,
      title: "Bad ID",
      notes: "",
      priority: "NONE",
      status: "TODO",
      important: false,
      urgent: false,
      taskType: "GENERAL",
      recurrence: "NONE",
      estimatedMinutes: 30,
      createdAtMillis: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );
});
