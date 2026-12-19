package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class BukuGuruRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Silakan masuk dengan akun Google terlebih dahulu.")
        if (expectedUid != null && uid != expectedUid) {
            throw IllegalStateException("Sesi akun berubah. Silakan muat ulang halaman.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun classesCol(uid: String) = userDoc(uid).collection("classes")
    private fun studentsCol(uid: String) = userDoc(uid).collection("students")
    private fun schedulesCol(uid: String) = userDoc(uid).collection("schedules")
    private fun journalsCol(uid: String) = userDoc(uid).collection("journals")
    private fun attendancesCol(uid: String) = userDoc(uid).collection("attendances")
    private fun assessmentsCol(uid: String) = userDoc(uid).collection("assessments")
    private fun curriculumDocsCol(uid: String) = userDoc(uid).collection("curriculumDocs")
    private fun questionBanksCol(uid: String) = userDoc(uid).collection("questionBanks")

    private fun <T> Flow<T>.logStreamErrors(uid: String, operationType: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, operationType, path)
            }
            throw error
        }

    // --- STREAMS ---
    fun observeProfile(userId: String): Flow<TeacherProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(TeacherProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logStreamErrors(uid, OperationType.GET, path)
        )
    }

    fun observeClasses(userId: String): Flow<List<SchoolClass>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/classes"
        emitAll(
            classesCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(SchoolClass::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .logStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeStudents(userId: String): Flow<List<Student>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/students"
        emitAll(
            studentsCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(Student::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.absenNumber }, { it.fullName.lowercase() }))
                }
                .logStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeSchedules(userId: String): Flow<List<TeachingSchedule>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/schedules"
        emitAll(
            schedulesCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(TeachingSchedule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.dayOfWeek }, { it.startTime }))
                }
                .logStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeJournals(userId: String): Flow<List<TeachingJournal>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/journals"
        emitAll(
            journalsCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(TeachingJournal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<TeachingJournal> { it.dateKey }.thenByDescending { it.createdAt?.seconds ?: 0L })
                }
                .logStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAttendances(userId: String): Flow<List<AttendanceSession>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/attendances"
        emitAll(
            attendancesCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(AttendanceSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
                .logStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAssessments(userId: String): Flow<List<Assessment>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/assessments"
        emitAll(
            assessmentsCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(Assessment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<Assessment> { it.dateKey }.thenBy { it.title.lowercase() })
                }
                .logStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeCurriculumDocs(userId: String): Flow<List<CurriculumDoc>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/curriculumDocs"
        emitAll(
            curriculumDocsCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(CurriculumDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logStreamErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeQuestionBanks(userId: String): Flow<List<QuestionBank>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/questionBanks"
        emitAll(
            questionBanksCol(uid).snapshots()
                .map { snap ->
                    snap.toObjects(QuestionBank::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logStreamErrors(uid, OperationType.LIST, path)
        )
    }

    // --- PROFILE ---
    suspend fun saveProfile(
        userId: String,
        fullName: String,
        nip: String,
        nuptk: String,
        schoolName: String,
        phone: String,
        bio: String,
        photoBase64: String,
        homeroomTeacher: Boolean,
        homeroomClassName: String,
        taughtSubjects: List<String>,
        academicYear: String,
        semester: String,
        defaultKkm: Long,
        weightTugas: Long,
        weightUh: Long,
        weightUts: Long,
        weightUas: Long,
        weightProyek: Long,
        exists: Boolean,
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeName = fullName.trim().take(100).ifBlank { "Guru" }
            val safeSemester = if (semester == "Genap") "Genap" else "Ganjil"
            val cleanPhoto = photoBase64.take(69_500)
            val cleanSubjects = taughtSubjects
                .map { it.trim().take(80) }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(35)
            val docRef = userDoc(uid)
            if (exists) {
                docRef.update(
                    mapOf(
                        "fullName" to safeName,
                        "nip" to nip.trim().take(40),
                        "nuptk" to nuptk.trim().take(40),
                        "schoolName" to schoolName.trim().take(120),
                        "phone" to phone.trim().take(40),
                        "bio" to bio.trim().take(300),
                        "photoBase64" to cleanPhoto,
                        "homeroomTeacher" to homeroomTeacher,
                        "homeroomClassName" to homeroomClassName.trim().take(60),
                        "taughtSubjects" to cleanSubjects,
                        "academicYear" to academicYear.trim().take(20),
                        "semester" to safeSemester,
                        "defaultKkm" to defaultKkm.coerceIn(0L, 100L),
                        "weightTugas" to weightTugas.coerceIn(0L, 100L),
                        "weightUh" to weightUh.coerceIn(0L, 100L),
                        "weightUts" to weightUts.coerceIn(0L, 100L),
                        "weightUas" to weightUas.coerceIn(0L, 100L),
                        "weightProyek" to weightProyek.coerceIn(0L, 100L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to safeName,
                        "nip" to nip.trim().take(40),
                        "nuptk" to nuptk.trim().take(40),
                        "schoolName" to schoolName.trim().take(120),
                        "phone" to phone.trim().take(40),
                        "bio" to bio.trim().take(300),
                        "photoBase64" to cleanPhoto,
                        "homeroomTeacher" to homeroomTeacher,
                        "homeroomClassName" to homeroomClassName.trim().take(60),
                        "taughtSubjects" to cleanSubjects,
                        "academicYear" to academicYear.trim().take(20),
                        "semester" to safeSemester,
                        "defaultKkm" to defaultKkm.coerceIn(0L, 100L),
                        "weightTugas" to weightTugas.coerceIn(0L, 100L),
                        "weightUh" to weightUh.coerceIn(0L, 100L),
                        "weightUts" to weightUts.coerceIn(0L, 100L),
                        "weightUas" to weightUas.coerceIn(0L, 100L),
                        "weightProyek" to weightProyek.coerceIn(0L, 100L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (exists) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- CLASSES ---
    suspend fun saveClass(
        userId: String,
        classId: String?,
        name: String,
        subject: String,
        room: String,
        academicYear: String,
        semester: String,
        kkm: Long,
        colorIndex: Long,
    ): Result<String> {
        var docPath = "users/$userId/classes"
        return try {
            val uid = requireUserId(userId)
            val safeName = name.trim().take(60)
            val safeSubject = subject.trim().take(80)
            require(safeName.isNotEmpty()) { "Nama kelas wajib diisi." }
            require(safeSubject.isNotEmpty()) { "Mata pelajaran wajib diisi." }
            val safeSemester = if (semester == "Genap") "Genap" else "Ganjil"
            val isNew = classId.isNullOrBlank()
            val docRef = if (isNew) classesCol(uid).document() else classesCol(uid).document(classId!!)
            docPath = docRef.path
            if (isNew) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to safeName,
                        "subject" to safeSubject,
                        "room" to room.trim().take(40),
                        "academicYear" to academicYear.trim().take(20),
                        "semester" to safeSemester,
                        "kkm" to kkm.coerceIn(0L, 100L),
                        "colorIndex" to colorIndex.coerceIn(0L, 7L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to safeName,
                        "subject" to safeSubject,
                        "room" to room.trim().take(40),
                        "academicYear" to academicYear.trim().take(20),
                        "semester" to safeSemester,
                        "kkm" to kkm.coerceIn(0L, 100L),
                        "colorIndex" to colorIndex.coerceIn(0L, 7L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (classId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteClass(userId: String, classId: String): Result<Unit> {
        val docPath = "users/$userId/classes/$classId"
        return try {
            val uid = requireUserId(userId)
            require(classId.isNotBlank())
            // Delete class doc; also clean up direct child students/attendances/assessments matching classId
            val batch = db.batch()
            batch.delete(classesCol(uid).document(classId))
            val studentsSnap = studentsCol(uid).whereEqualTo("classId", classId).get().await()
            studentsSnap.documents.forEach { batch.delete(it.reference) }
            val attSnap = attendancesCol(uid).whereEqualTo("classId", classId).get().await()
            attSnap.documents.forEach { batch.delete(it.reference) }
            val asmSnap = assessmentsCol(uid).whereEqualTo("classId", classId).get().await()
            asmSnap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun duplicateClass(
        userId: String,
        sourceClass: SchoolClass,
        newName: String,
        copyStudents: Boolean,
        copyAssessments: Boolean,
    ): Result<String> {
        var docPath = "users/$userId/classes"
        return try {
            val uid = requireUserId(userId)
            val safeName = newName.trim().take(60)
            require(safeName.isNotEmpty()) { "Nama kelas baru wajib diisi." }
            val newClassRef = classesCol(uid).document()
            docPath = newClassRef.path

            val batch = db.batch()
            batch.set(
                newClassRef,
                mapOf(
                    "userId" to uid,
                    "name" to safeName,
                    "subject" to sourceClass.subject.trim().take(80).ifBlank { "Umum" },
                    "room" to sourceClass.room.trim().take(40),
                    "academicYear" to sourceClass.academicYear.trim().take(20),
                    "semester" to if (sourceClass.semester == "Genap") "Genap" else "Ganjil",
                    "kkm" to sourceClass.kkm.coerceIn(0L, 100L),
                    "colorIndex" to ((sourceClass.colorIndex + 1L) % 8L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (copyStudents) {
                val studentsSnap = studentsCol(uid).whereEqualTo("classId", sourceClass.id).get().await()
                studentsSnap.documents.take(150).forEach { doc ->
                    val s = doc.toObject(Student::class.java) ?: return@forEach
                    val newStudentRef = studentsCol(uid).document()
                    batch.set(
                        newStudentRef,
                        mapOf(
                            "userId" to uid,
                            "classId" to newClassRef.id,
                            "absenNumber" to s.absenNumber.coerceIn(1L, 200L),
                            "nis" to s.nis.trim().take(30),
                            "fullName" to s.fullName.trim().take(100),
                            "gender" to if (s.gender == "P") "P" else "L",
                            "parentContact" to s.parentContact.trim().take(40),
                            "notes" to s.notes.trim().take(300),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }
            if (copyAssessments) {
                val asmSnap = assessmentsCol(uid).whereEqualTo("classId", sourceClass.id).get().await()
                asmSnap.documents.take(100).forEach { doc ->
                    val a = doc.toObject(Assessment::class.java) ?: return@forEach
                    val newAsmRef = assessmentsCol(uid).document()
                    batch.set(
                        newAsmRef,
                        mapOf(
                            "userId" to uid,
                            "classId" to newClassRef.id,
                            "title" to a.title.trim().take(100),
                            "domain" to AssessmentDomain.fromRaw(a.domain).name,
                            "category" to AssessmentCategory.fromRaw(a.category).name,
                            "dateKey" to DateUtilsId.todayKey(),
                            "maxScore" to a.maxScore.coerceIn(1.0, 1000.0),
                            "weight" to a.weight.coerceIn(0.0, 100.0),
                            "description" to a.description.trim().take(300),
                            "scores" to emptyMap<String, Double>(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(newClassRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- STUDENTS ---
    suspend fun saveStudent(
        userId: String,
        studentId: String?,
        classId: String,
        absenNumber: Long,
        nis: String,
        fullName: String,
        gender: String,
        parentContact: String,
        notes: String,
    ): Result<Unit> {
        var docPath = "users/$userId/students"
        return try {
            val uid = requireUserId(userId)
            val safeName = fullName.trim().take(100)
            require(classId.isNotBlank()) { "Pilih kelas terlebih dahulu." }
            require(safeName.isNotEmpty()) { "Nama siswa wajib diisi." }
            val safeGender = if (gender == "P") "P" else "L"
            val isNew = studentId.isNullOrBlank()
            val docRef = if (isNew) studentsCol(uid).document() else studentsCol(uid).document(studentId!!)
            docPath = docRef.path
            if (isNew) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "classId" to classId,
                        "absenNumber" to absenNumber.coerceIn(1L, 200L),
                        "nis" to nis.trim().take(30),
                        "fullName" to safeName,
                        "gender" to safeGender,
                        "parentContact" to parentContact.trim().take(40),
                        "notes" to notes.trim().take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "classId" to classId,
                        "absenNumber" to absenNumber.coerceIn(1L, 200L),
                        "nis" to nis.trim().take(30),
                        "fullName" to safeName,
                        "gender" to safeGender,
                        "parentContact" to parentContact.trim().take(40),
                        "notes" to notes.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (studentId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun bulkAddStudents(
        userId: String,
        classId: String,
        rawLines: String,
        startingAbsen: Long,
    ): Result<Int> {
        val docPath = "users/$userId/students"
        return try {
            val uid = requireUserId(userId)
            require(classId.isNotBlank()) { "Pilih kelas terlebih dahulu." }
            val lines = rawLines.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(100)
            require(lines.isNotEmpty()) { "Masukkan minimal satu nama siswa." }
            val batch = db.batch()
            var nextAbsen = startingAbsen.coerceIn(1L, 200L)
            var count = 0
            for (line in lines) {
                // Supports "Nama", "NIS, Nama", or "NIS; Nama" or "NIS, Nama, P"
                val parts = line.split(",", ";", "\t").map { it.trim() }.filter { it.isNotEmpty() }
                var nis = ""
                var name = line
                var gender = "L"
                if (parts.size >= 2 && parts[0].all { it.isDigit() || it == '-' || it == '.' }) {
                    nis = parts[0].take(30)
                    name = parts[1].take(100)
                    if (parts.size >= 3 && parts[2].uppercase().startsWith("P")) gender = "P"
                } else if (parts.size >= 2 && parts[1].uppercase() in listOf("L", "P")) {
                    name = parts[0].take(100)
                    gender = parts[1].uppercase()
                } else {
                    name = line.take(100)
                }
                if (name.isBlank()) continue
                val ref = studentsCol(uid).document()
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "classId" to classId,
                        "absenNumber" to nextAbsen.coerceIn(1L, 200L),
                        "nis" to nis,
                        "fullName" to name,
                        "gender" to gender,
                        "parentContact" to "",
                        "notes" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                nextAbsen++
                count++
            }
            require(count > 0) { "Tidak ada data siswa yang valid." }
            batch.commit().await()
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(userId: String, studentId: String): Result<Unit> {
        val docPath = "users/$userId/students/$studentId"
        return try {
            val uid = requireUserId(userId)
            studentsCol(uid).document(studentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- SCHEDULES ---
    suspend fun saveSchedule(
        userId: String,
        scheduleId: String?,
        classId: String,
        className: String,
        subject: String,
        dayOfWeek: Long,
        periodLabel: String,
        startTime: String,
        endTime: String,
        room: String,
        topic: String,
        colorIndex: Long,
    ): Result<Unit> {
        var docPath = "users/$userId/schedules"
        return try {
            val uid = requireUserId(userId)
            val safeClassName = className.trim().take(60)
            val safeSubject = subject.trim().take(80)
            require(safeClassName.isNotEmpty()) { "Nama kelas wajib diisi." }
            require(safeSubject.isNotEmpty()) { "Mata pelajaran wajib diisi." }
            val safeStart = DateUtilsId.sanitizeTime(startTime)
            val safeEnd = DateUtilsId.sanitizeTime(endTime)
            val isNew = scheduleId.isNullOrBlank()
            val docRef = if (isNew) schedulesCol(uid).document() else schedulesCol(uid).document(scheduleId!!)
            docPath = docRef.path
            if (isNew) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "classId" to classId.trim().take(128),
                        "className" to safeClassName,
                        "subject" to safeSubject,
                        "dayOfWeek" to dayOfWeek.coerceIn(1L, 7L),
                        "periodLabel" to periodLabel.trim().take(30),
                        "startTime" to safeStart,
                        "endTime" to safeEnd,
                        "room" to room.trim().take(40),
                        "topic" to topic.trim().take(200),
                        "colorIndex" to colorIndex.coerceIn(0L, 7L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "classId" to classId.trim().take(128),
                        "className" to safeClassName,
                        "subject" to safeSubject,
                        "dayOfWeek" to dayOfWeek.coerceIn(1L, 7L),
                        "periodLabel" to periodLabel.trim().take(30),
                        "startTime" to safeStart,
                        "endTime" to safeEnd,
                        "room" to room.trim().take(40),
                        "topic" to topic.trim().take(200),
                        "colorIndex" to colorIndex.coerceIn(0L, 7L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (scheduleId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSchedule(userId: String, scheduleId: String): Result<Unit> {
        val docPath = "users/$userId/schedules/$scheduleId"
        return try {
            val uid = requireUserId(userId)
            schedulesCol(uid).document(scheduleId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun duplicateSchedule(
        userId: String,
        source: TeachingSchedule,
        targetDay: Long,
    ): Result<Unit> {
        val docPath = "users/$userId/schedules"
        return try {
            val uid = requireUserId(userId)
            val docRef = schedulesCol(uid).document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "classId" to source.classId.trim().take(128),
                    "className" to source.className.trim().take(60),
                    "subject" to source.subject.trim().take(80),
                    "dayOfWeek" to targetDay.coerceIn(1L, 7L),
                    "periodLabel" to source.periodLabel.trim().take(30),
                    "startTime" to DateUtilsId.sanitizeTime(source.startTime),
                    "endTime" to DateUtilsId.sanitizeTime(source.endTime),
                    "room" to source.room.trim().take(40),
                    "topic" to source.topic.trim().take(200),
                    "colorIndex" to source.colorIndex.coerceIn(0L, 7L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- JOURNALS ---
    suspend fun saveJournal(
        userId: String,
        journalId: String?,
        scheduleId: String,
        classId: String,
        className: String,
        subject: String,
        dateKey: String,
        topic: String,
        summary: String,
        status: JournalStatus,
    ): Result<Unit> {
        var docPath = "users/$userId/journals"
        return try {
            val uid = requireUserId(userId)
            val safeTopic = topic.trim().take(200)
            require(safeTopic.isNotEmpty()) { "Topik/materi pembelajaran wajib diisi." }
            val safeClass = className.trim().take(60).ifBlank { "-" }
            val safeSubject = subject.trim().take(80).ifBlank { "-" }
            val safeDate = if (dateKey.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) dateKey else DateUtilsId.todayKey()
            val isNew = journalId.isNullOrBlank()
            val docRef = if (isNew) journalsCol(uid).document() else journalsCol(uid).document(journalId!!)
            docPath = docRef.path
            if (isNew) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "scheduleId" to scheduleId.trim().take(128),
                        "classId" to classId.trim().take(128),
                        "className" to safeClass,
                        "subject" to safeSubject,
                        "dateKey" to safeDate,
                        "topic" to safeTopic,
                        "summary" to summary.trim().take(1000),
                        "status" to status.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "scheduleId" to scheduleId.trim().take(128),
                        "classId" to classId.trim().take(128),
                        "className" to safeClass,
                        "subject" to safeSubject,
                        "dateKey" to safeDate,
                        "topic" to safeTopic,
                        "summary" to summary.trim().take(1000),
                        "status" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (journalId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteJournal(userId: String, journalId: String): Result<Unit> {
        val docPath = "users/$userId/journals/$journalId"
        return try {
            val uid = requireUserId(userId)
            journalsCol(uid).document(journalId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- ATTENDANCE ---
    suspend fun saveAttendance(
        userId: String,
        classId: String,
        dateKey: String,
        records: Map<String, String>,
        notes: Map<String, String>,
        topic: String,
        exists: Boolean,
    ): Result<Unit> {
        val docId = "${classId}_${dateKey}"
        val docPath = "users/$userId/attendances/$docId"
        return try {
            val uid = requireUserId(userId)
            require(classId.isNotBlank()) { "Pilih kelas terlebih dahulu." }
            val safeDate = if (dateKey.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) dateKey else DateUtilsId.todayKey()
            val cleanRecords = records.entries.take(200).associate { (k, v) ->
                k to AttendanceStatus.fromRaw(v).name
            }
            val cleanNotes = notes.entries
                .filter { it.value.isNotBlank() }
                .take(200)
                .associate { (k, v) -> k to v.trim().take(200) }
            val docRef = attendancesCol(uid).document(docId)
            if (exists) {
                docRef.update(
                    mapOf(
                        "records" to cleanRecords,
                        "notes" to cleanNotes,
                        "topic" to topic.trim().take(200),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "classId" to classId,
                        "dateKey" to safeDate,
                        "records" to cleanRecords,
                        "notes" to cleanNotes,
                        "topic" to topic.trim().take(200),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (exists) OperationType.UPDATE else OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- ASSESSMENTS & GRADES ---
    suspend fun saveAssessment(
        userId: String,
        assessmentId: String?,
        classId: String,
        title: String,
        domain: AssessmentDomain,
        category: AssessmentCategory,
        dateKey: String,
        maxScore: Double,
        weight: Double,
        description: String,
    ): Result<String> {
        var docPath = "users/$userId/assessments"
        return try {
            val uid = requireUserId(userId)
            val safeTitle = title.trim().take(100)
            require(classId.isNotBlank()) { "Pilih kelas terlebih dahulu." }
            require(safeTitle.isNotEmpty()) { "Judul penilaian wajib diisi." }
            val safeDate = if (dateKey.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) dateKey else DateUtilsId.todayKey()
            val safeMax = maxScore.coerceIn(1.0, 1000.0)
            val safeWeight = weight.coerceIn(0.0, 100.0)
            val isNew = assessmentId.isNullOrBlank()
            val docRef = if (isNew) assessmentsCol(uid).document() else assessmentsCol(uid).document(assessmentId!!)
            docPath = docRef.path
            if (isNew) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "classId" to classId,
                        "title" to safeTitle,
                        "domain" to domain.name,
                        "category" to category.name,
                        "dateKey" to safeDate,
                        "maxScore" to safeMax,
                        "weight" to safeWeight,
                        "description" to description.trim().take(300),
                        "scores" to emptyMap<String, Double>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to safeTitle,
                        "domain" to domain.name,
                        "category" to category.name,
                        "dateKey" to safeDate,
                        "maxScore" to safeMax,
                        "weight" to safeWeight,
                        "description" to description.trim().take(300),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (assessmentId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun duplicateAssessment(
        userId: String,
        source: Assessment,
        targetClassId: String,
        newTitle: String,
    ): Result<String> {
        var docPath = "users/$userId/assessments"
        return try {
            val uid = requireUserId(userId)
            val safeTitle = newTitle.trim().take(100).ifBlank { "${source.title} (Salinan)".take(100) }
            val docRef = assessmentsCol(uid).document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "classId" to targetClassId,
                    "title" to safeTitle,
                    "domain" to AssessmentDomain.fromRaw(source.domain).name,
                    "category" to AssessmentCategory.fromRaw(source.category).name,
                    "dateKey" to DateUtilsId.todayKey(),
                    "maxScore" to source.maxScore.coerceIn(1.0, 1000.0),
                    "weight" to source.weight.coerceIn(0.0, 100.0),
                    "description" to source.description.trim().take(300),
                    "scores" to emptyMap<String, Double>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveAssessmentScores(
        userId: String,
        assessmentId: String,
        scores: Map<String, Double>,
        maxScore: Double,
    ): Result<Unit> {
        val docPath = "users/$userId/assessments/$assessmentId"
        return try {
            val uid = requireUserId(userId)
            val safeMax = maxScore.coerceIn(1.0, 1000.0)
            val cleanScores = scores.entries.take(200).associate { (k, v) ->
                k to v.coerceIn(0.0, safeMax)
            }
            assessmentsCol(uid).document(assessmentId).update(
                mapOf(
                    "scores" to cleanScores,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAssessment(userId: String, assessmentId: String): Result<Unit> {
        val docPath = "users/$userId/assessments/$assessmentId"
        return try {
            val uid = requireUserId(userId)
            assessmentsCol(uid).document(assessmentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- CURRICULUM DOCS (Materi, CP, TP, ATP, Modul Ajar) ---
    suspend fun saveCurriculumDoc(
        userId: String,
        docId: String?,
        docType: CurriculumDocType,
        title: String,
        subject: String,
        gradeLevel: String,
        classId: String,
        semester: String,
        duration: String,
        content: String,
        source: String,
    ): Result<String> {
        var docPath = "users/$userId/curriculumDocs"
        return try {
            val uid = requireUserId(userId)
            val safeTitle = title.trim().take(140)
            val safeSubject = subject.trim().take(80).ifBlank { "Umum" }
            require(safeTitle.isNotEmpty()) { "Judul perangkat ajar wajib diisi." }
            val safeSemester = if (semester == "Genap") "Genap" else "Ganjil"
            val safeSource = if (source == "GEMINI") "GEMINI" else "MANUAL"
            val isNew = docId.isNullOrBlank()
            val docRef = if (isNew) curriculumDocsCol(uid).document() else curriculumDocsCol(uid).document(docId!!)
            docPath = docRef.path
            if (isNew) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "docType" to docType.name,
                        "title" to safeTitle,
                        "subject" to safeSubject,
                        "gradeLevel" to gradeLevel.trim().take(40),
                        "classId" to classId.trim().take(128),
                        "semester" to safeSemester,
                        "duration" to duration.trim().take(60),
                        "content" to content.trim().take(25_000),
                        "source" to safeSource,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "docType" to docType.name,
                        "title" to safeTitle,
                        "subject" to safeSubject,
                        "gradeLevel" to gradeLevel.trim().take(40),
                        "classId" to classId.trim().take(128),
                        "semester" to safeSemester,
                        "duration" to duration.trim().take(60),
                        "content" to content.trim().take(25_000),
                        "source" to safeSource,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (docId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun duplicateCurriculumDoc(userId: String, source: CurriculumDoc): Result<String> {
        return saveCurriculumDoc(
            userId = userId,
            docId = null,
            docType = CurriculumDocType.fromRaw(source.docType),
            title = "${source.title} (Salinan)".take(140),
            subject = source.subject,
            gradeLevel = source.gradeLevel,
            classId = source.classId,
            semester = source.semester,
            duration = source.duration,
            content = source.content,
            source = source.source,
        )
    }

    suspend fun deleteCurriculumDoc(userId: String, docId: String): Result<Unit> {
        val docPath = "users/$userId/curriculumDocs/$docId"
        return try {
            val uid = requireUserId(userId)
            curriculumDocsCol(uid).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- QUESTION BANKS ---
    suspend fun saveQuestionBank(
        userId: String,
        title: String,
        subject: String,
        gradeLevel: String,
        domain: AssessmentDomain,
        difficulty: String,
        questionType: String,
        contentText: String,
        questionCount: Long,
    ): Result<String> {
        var docPath = "users/$userId/questionBanks"
        return try {
            val uid = requireUserId(userId)
            val safeTitle = title.trim().take(140).ifBlank { "Paket Soal $subject".take(140) }
            val safeSubject = subject.trim().take(80).ifBlank { "Umum" }
            val safeContent = contentText.trim().take(35_000)
            require(safeContent.isNotEmpty()) { "Isi soal tidak boleh kosong." }
            val docRef = questionBanksCol(uid).document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "subject" to safeSubject,
                    "gradeLevel" to gradeLevel.trim().take(40),
                    "domain" to domain.name,
                    "difficulty" to difficulty.trim().take(30),
                    "questionType" to questionType.trim().take(40),
                    "contentText" to safeContent,
                    "questionCount" to questionCount.coerceIn(0L, 100L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteQuestionBank(userId: String, bankId: String): Result<Unit> {
        val docPath = "users/$userId/questionBanks/$bankId"
        return try {
            val uid = requireUserId(userId)
            questionBanksCol(uid).document(bankId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
