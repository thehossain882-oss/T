const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_UID = "student_alice";
const OTHER_UID = "student_bob";
const ADMIN_UID = "admin_teacher";
const DELEGATED_ADMIN_UID = "admin_delegated";
const ADMIN_EMAIL = "thehossain882@gmail.com";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("studyMaterials").where("published", "==", true).get());
  await assertFails(unauth.collection("notices").where("published", "==", true).get());
  await assertFails(unauth.collection("pdfLibrary").where("published", "==", true).get());
  await assertFails(unauth.collection("videos").where("published", "==", true).get());
  await assertFails(unauth.collection("learningContent").where("published", "==", true).get());
  await assertFails(unauth.collection("users").doc(STUDENT_UID).get());
  await assertFails(unauth.collection("admins").doc(ADMIN_UID).get());
});

test("Student can create own profile with matching email, cannot spoof email, escalate role, or read another profile", async () => {
  const now = new Date(Date.now() - 1000);
  const studentDb = testEnv.authenticatedContext(STUDENT_UID, { email: "alice@example.com", email_verified: true }).firestore();

  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      displayName: "Alice Rahman",
      email: "alice@example.com",
      studentClass: "class_8",
      language: "bn",
      role: "student",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).update({
      displayName: "Alice R.",
      studentClass: "class_9",
      language: "en",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).update({
      email: ADMIN_EMAIL,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  const otherDb = testEnv.authenticatedContext(OTHER_UID, { email: "bob@example.com", email_verified: true }).firestore();
  await assertFails(
    otherDb.collection("users").doc(OTHER_UID).set({
      userId: OTHER_UID,
      displayName: "Bob",
      email: ADMIN_EMAIL,
      studentClass: "class_7",
      language: "en",
      role: "student",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    otherDb.collection("users").doc(OTHER_UID).set({
      userId: OTHER_UID,
      displayName: "Bob",
      email: "bob@example.com",
      studentClass: "class_7",
      language: "en",
      role: "admin",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(otherDb.collection("users").doc(STUDENT_UID).get());
  await assertFails(otherDb.collection("users").get());
});

test("Email spoofing with unverified admin email is rejected; mixed-case verified admin email succeeds", async () => {
  const now = new Date(Date.now() - 1000);
  const spoofDb = testEnv.authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  await assertFails(
    spoofDb.collection("notices").doc("notice_1").set({
      title: "Fake Notice",
      description: "Spoofed",
      category: "Exam",
      important: true,
      publishedDateLabel: "2026-12-31",
      authorName: "Spoofer",
      authorId: "spoof_uid",
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  const upperAdminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "TheHossain882@gmail.com", email_verified: true }).firestore();
  await assertSucceeds(
    upperAdminDb.collection("notices").doc("notice_2").set({
      title: "Official Notice",
      description: "Verified uppercase email admin.",
      category: "Exam",
      important: true,
      publishedDateLabel: "2026-12-31",
      authorName: "Admin",
      authorId: ADMIN_UID,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Admin records enforce docId == userId and grant delegated admin permissions", async () => {
  const now = new Date(Date.now() - 1000);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const delegatedDb = testEnv.authenticatedContext(DELEGATED_ADMIN_UID, { email: "teacher@example.com", email_verified: true }).firestore();

  await assertFails(
    studentDb.collection("admins").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      email: "alice@example.com",
      createdAt: now,
    })
  );

  await assertFails(
    adminDb.collection("admins").doc(DELEGATED_ADMIN_UID).set({
      userId: STUDENT_UID,
      email: "teacher@example.com",
      createdAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("admins").doc(DELEGATED_ADMIN_UID).set({
      userId: DELEGATED_ADMIN_UID,
      email: "teacher@example.com",
      createdAt: now,
    })
  );

  await assertSucceeds(delegatedDb.collection("admins").doc(DELEGATED_ADMIN_UID).get());
  await assertSucceeds(
    delegatedDb.collection("notices").doc("notice_delegated").set({
      title: "Teacher Notice",
      description: "Published by delegated admin.",
      category: "Class",
      important: false,
      publishedDateLabel: "31 Dec 2026",
      authorName: "Teacher",
      authorId: DELEGATED_ADMIN_UID,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(studentDb.collection("admins").get());
});

test("Verified admin can publish content and drafts; students can only query published content", async () => {
  const now = new Date(Date.now() - 1000);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();

  await assertSucceeds(
    adminDb.collection("studyMaterials").doc("mat_1").set({
      classId: "class_8",
      subjectId: "geography",
      subjectName: "Geography",
      title: "Atmosphere Layers",
      chapter: "Chapter 1",
      summary: "Summary note",
      content: "Admin authored geography note.",
      language: "bn",
      authorName: "Admin",
      authorId: ADMIN_UID,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("studyMaterials").doc("mat_draft").set({
      classId: "class_8",
      subjectId: "geography",
      subjectName: "Geography",
      title: "Draft Note",
      chapter: "Chapter 2",
      content: "Unpublished draft.",
      language: "en",
      authorName: "Admin",
      authorId: ADMIN_UID,
      published: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(studentDb.collection("studyMaterials").doc("mat_draft").get());
  await assertFails(
    studentDb.collection("studyMaterials").doc("mat_1").update({
      title: "Tampered",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(studentDb.collection("studyMaterials").doc("mat_1").delete());

  await assertSucceeds(adminDb.collection("studyMaterials").get());
  await assertSucceeds(studentDb.collection("studyMaterials").where("published", "==", true).get());
  await assertFails(studentDb.collection("studyMaterials").get());

  await assertFails(
    adminDb.collection("pdfLibrary").doc("pdf_bad").set({
      classId: "class_8",
      subjectId: "geography",
      subjectName: "Geography",
      title: "Bad URL PDF",
      chapter: "Ch 1",
      pdfUrl: "https://example.com/file with space.pdf",
      authorId: ADMIN_UID,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Student bookmarks and progress are isolated per user with immutability and score bounds", async () => {
  const now = new Date(Date.now() - 1000);
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).collection("bookmarks").doc("material_mat_1").set({
      userId: STUDENT_UID,
      itemId: "mat_1",
      itemType: "material",
      title: "Atmosphere Layers",
      subtitle: "Geography",
      classId: "class_8",
      subjectName: "Geography",
      createdAt: now,
    })
  );

  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).collection("bookmarks").doc("material_mat_1").update({
      itemId: "mat_other",
      itemType: "pdf",
    })
  );

  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).collection("studentProgress").doc("quiz_lesson_1").set({
      userId: STUDENT_UID,
      itemId: "lesson_1",
      itemType: "quiz",
      title: "Geography Chapter 1 Quiz",
      score: 4,
      totalQuestions: 5,
      completed: true,
      readNotice: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).collection("studentProgress").doc("quiz_lesson_bad").set({
      userId: STUDENT_UID,
      itemId: "lesson_bad",
      itemType: "quiz",
      title: "Invalid Score Quiz",
      score: 10,
      totalQuestions: 5,
      completed: true,
      readNotice: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(otherDb.collection("users").doc(STUDENT_UID).collection("bookmarks").get());
  await assertFails(otherDb.collection("users").doc(STUDENT_UID).collection("studentProgress").get());
  await assertFails(otherDb.collection("users").doc(STUDENT_UID).collection("bookmarks").doc("material_mat_1").delete());
});
