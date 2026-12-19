const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const TEACHER_A = "teacher_a_123";
const TEACHER_B = "teacher_b_456";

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

test("Unauthenticated user cannot read or write teacher data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(TEACHER_A).get());
  await assertFails(
    unauthDb.collection("users").doc(TEACHER_A).collection("classes").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(TEACHER_A).collection("classes").doc("c1").set({
      userId: TEACHER_A,
      name: "VII-A",
      subject: "Matematika",
      semester: "Ganjil",
      kkm: 75,
      colorIndex: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Owner can CRUD profile, classes, students, schedules, journals, attendances, assessments", async () => {
  const db = testEnv.authenticatedContext(TEACHER_A).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Profile
  await assertSucceeds(
    db.collection("users").doc(TEACHER_A).set({
      userId: TEACHER_A,
      fullName: "Budi Santoso",
      nip: "198501012010011001",
      schoolName: "SMPN 1 Nusantara",
      academicYear: "2026/2027",
      semester: "Ganjil",
      defaultKkm: 75,
      weightTugas: 20,
      weightUh: 20,
      weightUts: 25,
      weightUas: 25,
      weightProyek: 10,
      nuptk: "1234567890123456",
      phone: "081234567890",
      bio: "Guru Matematika dan Wali Kelas VII-A",
      photoBase64: "",
      homeroomTeacher: true,
      homeroomClassName: "VII-A",
      taughtSubjects: ["Matematika", "Informatika"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Class
  await assertSucceeds(
    db.collection("users").doc(TEACHER_A).collection("classes").doc("cls_1").set({
      userId: TEACHER_A,
      name: "VII-A",
      subject: "Matematika",
      room: "Ruang 101",
      academicYear: "2026/2027",
      semester: "Ganjil",
      kkm: 75,
      colorIndex: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(TEACHER_A).collection("classes").get()
  );

  // Student
  await assertSucceeds(
    db.collection("users").doc(TEACHER_A).collection("students").doc("stu_1").set({
      userId: TEACHER_A,
      classId: "cls_1",
      absenNumber: 1,
      nis: "26001",
      fullName: "Ani Wijaya",
      gender: "P",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Schedule
  await assertSucceeds(
    db.collection("users").doc(TEACHER_A).collection("schedules").doc("sch_1").set({
      userId: TEACHER_A,
      classId: "cls_1",
      className: "VII-A",
      subject: "Matematika",
      dayOfWeek: 1,
      periodLabel: "Jam 1-2",
      startTime: "07:30",
      endTime: "09:00",
      room: "Ruang 101",
      topic: "Bilangan Bulat",
      colorIndex: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Journal
  await assertSucceeds(
    db.collection("users").doc(TEACHER_A).collection("journals").doc("jrn_1").set({
      userId: TEACHER_A,
      scheduleId: "sch_1",
      classId: "cls_1",
      className: "VII-A",
      subject: "Matematika",
      dateKey: "2026-12-18",
      topic: "Operasi Bilangan Bulat",
      summary: "Siswa antusias mengerjakan latihan.",
      status: "SELESAI",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Attendance
  await assertSucceeds(
    db.collection("users").doc(TEACHER_A).collection("attendances").doc("cls_1_2026-12-18").set({
      userId: TEACHER_A,
      classId: "cls_1",
      dateKey: "2026-12-18",
      records: { stu_1: "HADIR" },
      notes: {},
      topic: "Pertemuan 1",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(TEACHER_A).collection("attendances").doc("cls_1_2026-12-18").update({
      records: { stu_1: "IZIN" },
      notes: { stu_1: "Acara keluarga" },
      updatedAt: updated,
    })
  );

  // Assessment
  await assertSucceeds(
    db.collection("users").doc(TEACHER_A).collection("assessments").doc("asm_1").set({
      userId: TEACHER_A,
      classId: "cls_1",
      title: "UH Bab 1",
      category: "UH",
      domain: "KOGNITIF",
      dateKey: "2026-12-18",
      maxScore: 100,
      weight: 20,
      scores: { stu_1: 88.5 },
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(TEACHER_A).collection("assessments").doc("asm_1").update({
      scores: { stu_1: 92 },
      updatedAt: updated,
    })
  );

  // Attitude Assessment (numeric score -> auto letter grade in app)
  await assertSucceeds(
    db.collection("users").doc(TEACHER_A).collection("assessments").doc("asm_sikap").set({
      userId: TEACHER_A,
      classId: "cls_1",
      title: "Observasi Kedisiplinan",
      category: "SIKAP",
      domain: "SIKAP",
      dateKey: "2026-12-18",
      maxScore: 100,
      weight: 10,
      scores: { stu_1: 92 },
      createdAt: created,
      updatedAt: created,
    })
  );

  // CurriculumDoc
  await assertSucceeds(
    db.collection("users").doc(TEACHER_A).collection("curriculumDocs").doc("doc_1").set({
      userId: TEACHER_A,
      docType: "CP",
      subject: "Matematika",
      gradeLevel: "VII / Fase D",
      title: "Bilangan Bulat & Rasional",
      content: "Peserta didik mampu memahami operasi bilangan bulat dan rasional.",
      tags: ["Bilangan", "Fase D"],
      aiGenerated: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(TEACHER_A).collection("curriculumDocs").doc("doc_1").update({
      title: "Bilangan Bulat & Rasional (Revisi)",
      updatedAt: updated,
    })
  );

  // QuestionBank
  await assertSucceeds(
    db.collection("users").doc(TEACHER_A).collection("questionBanks").doc("qb_1").set({
      userId: TEACHER_A,
      subject: "Matematika",
      gradeLevel: "VII",
      topic: "Bilangan Bulat",
      difficulty: "Sedang",
      questionType: "Pilihan Ganda",
      content: "1. Hasil dari -5 + 8 adalah...",
      questionCount: 5,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    db.collection("users").doc(TEACHER_A).collection("questionBanks").doc("qb_1").delete()
  );
});

test("Cross-user access and invalid payloads are strictly rejected", async () => {
  const teacherADb = testEnv.authenticatedContext(TEACHER_A).firestore();
  const teacherBDb = testEnv.authenticatedContext(TEACHER_B).firestore();
  const created = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 60000);

  await assertSucceeds(
    teacherADb.collection("users").doc(TEACHER_A).collection("classes").doc("cls_1").set({
      userId: TEACHER_A,
      name: "VII-A",
      subject: "Matematika",
      semester: "Ganjil",
      kkm: 75,
      colorIndex: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user read/write blocked
  await assertFails(
    teacherBDb.collection("users").doc(TEACHER_A).collection("classes").doc("cls_1").get()
  );
  await assertFails(
    teacherBDb.collection("users").doc(TEACHER_A).collection("classes").get()
  );
  await assertFails(
    teacherBDb.collection("users").doc(TEACHER_A).collection("classes").doc("cls_1").update({
      name: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Unexpected "id" field rejected
  await assertFails(
    teacherADb.collection("users").doc(TEACHER_A).collection("classes").doc("cls_2").set({
      id: "cls_2",
      userId: TEACHER_A,
      name: "VII-B",
      subject: "IPA",
      semester: "Ganjil",
      kkm: 75,
      colorIndex: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Future timestamp rejected
  await assertFails(
    teacherADb.collection("users").doc(TEACHER_A).collection("classes").doc("cls_3").set({
      userId: TEACHER_A,
      name: "VII-C",
      subject: "IPA",
      semester: "Ganjil",
      kkm: 75,
      colorIndex: 1,
      createdAt: future,
      updatedAt: future,
    })
  );

  // Immutable createdAt change rejected
  await assertFails(
    teacherADb.collection("users").doc(TEACHER_A).collection("classes").doc("cls_1").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user access to curriculumDocs and questionBanks blocked
  await assertSucceeds(
    teacherADb.collection("users").doc(TEACHER_A).collection("curriculumDocs").doc("doc_1").set({
      userId: TEACHER_A,
      docType: "MODUL_AJAR",
      subject: "Matematika",
      gradeLevel: "VII",
      title: "Modul Aljabar",
      content: "Isi modul ajar",
      tags: [],
      aiGenerated: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    teacherBDb.collection("users").doc(TEACHER_A).collection("curriculumDocs").doc("doc_1").get()
  );
  await assertFails(
    teacherBDb.collection("users").doc(TEACHER_A).collection("questionBanks").get()
  );

  // Invalid curriculumDoc type rejected
  await assertFails(
    teacherADb.collection("users").doc(TEACHER_A).collection("curriculumDocs").doc("doc_bad").set({
      userId: TEACHER_A,
      docType: "INVALID_TYPE",
      subject: "Matematika",
      gradeLevel: "VII",
      title: "Invalid",
      content: "Body",
      tags: [],
      aiGenerated: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});
