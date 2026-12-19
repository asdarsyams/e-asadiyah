package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Assessment
import com.example.data.AssessmentCategory
import com.example.data.AssessmentDomain
import com.example.data.AttendanceSession
import com.example.data.BukuGuruRepository
import com.example.data.CurriculumDoc
import com.example.data.CurriculumDocType
import com.example.data.DateUtilsId
import com.example.data.GeminiTeacherService
import com.example.data.GeneratedQuestion
import com.example.data.JournalStatus
import com.example.data.QuestionBank
import com.example.data.SchoolClass
import com.example.data.Student
import com.example.data.TeacherProfile
import com.example.data.TeachingJournal
import com.example.data.TeachingSchedule
import com.example.data.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiOutputState {
    data object Idle : AiOutputState
    data object Loading : AiOutputState
    data class Streaming(val text: String) : AiOutputState
    data class Success(val text: String) : AiOutputState
    data class Error(val message: String) : AiOutputState
}

data class GeneratedQuizResult(
    val title: String,
    val subject: String,
    val gradeLevel: String,
    val domain: AssessmentDomain,
    val difficulty: String,
    val questionType: String,
    val questions: List<GeneratedQuestion>,
) {
    fun toFormattedText(): String = buildString {
        appendLine(title)
        appendLine("Mapel: $subject | Kelas/Fase: $gradeLevel | Ranah: ${domain.label}")
        appendLine("Tipe: $questionType | Kesulitan: $difficulty | Jumlah: ${questions.size} soal")
        appendLine()
        questions.forEach { q ->
            appendLine("${q.number}. ${q.question}")
            q.options.forEach { opt -> appendLine("   $opt") }
            if (q.answer.isNotBlank()) appendLine("   Kunci/Rubrik: ${q.answer}")
            if (q.explanation.isNotBlank()) appendLine("   Pembahasan: ${q.explanation}")
            appendLine()
        }
    }.trim()
}

enum class AppTab(val label: String) {
    HOME("Beranda"),
    SCHEDULE("Jadwal"),
    ATTENDANCE("Absensi"),
    GRADES("Nilai"),
    CLASSES("Kelas"),
}

sealed interface UiEvent {
    data class Message(val text: String, val isError: Boolean = false) : UiEvent
}

class BukuGuruViewModel(
    private val repository: BukuGuruRepository,
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String,
    val userPhotoUrl: String?,
    private val geminiService: GeminiTeacherService = GeminiTeacherService(),
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(tag, "Error observing stream", rootError)
                emit(UiState.Error(friendlyFirestoreMessage(rootError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading,
            )

    val profileState: StateFlow<UiState<TeacherProfile?>> =
        repository.observeProfile(currentUserId).toUiState("ProfileFlow")

    val classesState: StateFlow<UiState<List<SchoolClass>>> =
        repository.observeClasses(currentUserId).toUiState("ClassesFlow")

    val studentsState: StateFlow<UiState<List<Student>>> =
        repository.observeStudents(currentUserId).toUiState("StudentsFlow")

    val schedulesState: StateFlow<UiState<List<TeachingSchedule>>> =
        repository.observeSchedules(currentUserId).toUiState("SchedulesFlow")

    val journalsState: StateFlow<UiState<List<TeachingJournal>>> =
        repository.observeJournals(currentUserId).toUiState("JournalsFlow")

    val attendancesState: StateFlow<UiState<List<AttendanceSession>>> =
        repository.observeAttendances(currentUserId).toUiState("AttendancesFlow")

    val assessmentsState: StateFlow<UiState<List<Assessment>>> =
        repository.observeAssessments(currentUserId).toUiState("AssessmentsFlow")

    val curriculumDocsState: StateFlow<UiState<List<CurriculumDoc>>> =
        repository.observeCurriculumDocs(currentUserId).toUiState("CurriculumDocsFlow")

    val questionBanksState: StateFlow<UiState<List<QuestionBank>>> =
        repository.observeQuestionBanks(currentUserId).toUiState("QuestionBanksFlow")

    private val _activeTab = MutableStateFlow(AppTab.HOME)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _selectedScheduleDay = MutableStateFlow(DateUtilsId.dayOfWeekFromDate().coerceIn(1, 6))
    val selectedScheduleDay: StateFlow<Int> = _selectedScheduleDay.asStateFlow()

    private val _selectedAttendanceClassId = MutableStateFlow<String?>(null)
    val selectedAttendanceClassId: StateFlow<String?> = _selectedAttendanceClassId.asStateFlow()

    private val _selectedAttendanceDateKey = MutableStateFlow(DateUtilsId.todayKey())
    val selectedAttendanceDateKey: StateFlow<String> = _selectedAttendanceDateKey.asStateFlow()

    private val _selectedGradesClassId = MutableStateFlow<String?>(null)
    val selectedGradesClassId: StateFlow<String?> = _selectedGradesClassId.asStateFlow()

    private val _detailClassId = MutableStateFlow<String?>(null)
    val detailClassId: StateFlow<String?> = _detailClassId.asStateFlow()

    private val _showCurriculumStudio = MutableStateFlow(false)
    val showCurriculumStudio: StateFlow<Boolean> = _showCurriculumStudio.asStateFlow()

    private val _curriculumInitialTab = MutableStateFlow(0)
    val curriculumInitialTab: StateFlow<Int> = _curriculumInitialTab.asStateFlow()

    private val _aiOutputState = MutableStateFlow<AiOutputState>(AiOutputState.Idle)
    val aiOutputState: StateFlow<AiOutputState> = _aiOutputState.asStateFlow()

    private val _aiDraftState = MutableStateFlow<AiOutputState>(AiOutputState.Idle)
    val aiDraftState: StateFlow<AiOutputState> = _aiDraftState.asStateFlow()

    private val _generatedQuizState = MutableStateFlow<UiState<GeneratedQuizResult?>>(UiState.Success(null))
    val generatedQuizState: StateFlow<UiState<GeneratedQuizResult?>> = _generatedQuizState.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var aiChatJob: Job? = null
    private var aiDraftJob: Job? = null
    private var aiQuizJob: Job? = null

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun selectScheduleDay(day: Int) {
        _selectedScheduleDay.value = day.coerceIn(1, 7)
    }

    fun selectAttendanceClass(classId: String) {
        _selectedAttendanceClassId.value = classId
    }

    fun selectAttendanceDate(dateKey: String) {
        _selectedAttendanceDateKey.value = dateKey
    }

    fun selectGradesClass(classId: String) {
        _selectedGradesClassId.value = classId
    }

    fun openClassDetail(classId: String?) {
        _detailClassId.value = classId
    }

    fun openCurriculumStudio(tab: Int = 0) {
        _curriculumInitialTab.value = tab.coerceIn(0, 2)
        _showCurriculumStudio.value = true
    }

    fun closeCurriculumStudio() {
        _showCurriculumStudio.value = false
    }

    fun jumpToAttendance(classId: String, dateKey: String = DateUtilsId.todayKey()) {
        _selectedAttendanceClassId.value = classId
        _selectedAttendanceDateKey.value = dateKey
        _activeTab.value = AppTab.ATTENDANCE
    }

    fun jumpToGrades(classId: String) {
        _selectedGradesClassId.value = classId
        _activeTab.value = AppTab.GRADES
    }

    fun currentProfileOrNull(): TeacherProfile? =
        (profileState.value as? UiState.Success)?.data

    // --- GEMINI AI ---
    fun askGemini(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        aiChatJob?.cancel()
        aiChatJob = viewModelScope.launch {
            _aiOutputState.value = AiOutputState.Loading
            try {
                val finalText = geminiService.streamText(clean) { accumulated ->
                    _aiOutputState.value = AiOutputState.Streaming(accumulated)
                }
                if (finalText.isBlank()) {
                    _aiOutputState.value = AiOutputState.Error("Gemini tidak menghasilkan teks. Coba perjelas pertanyaan.")
                } else {
                    _aiOutputState.value = AiOutputState.Success(finalText)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("BukuGuruAI", "askGemini failed", e)
                _aiOutputState.value = AiOutputState.Error(geminiService.friendlyAiError(e))
            }
        }
    }

    fun generateRubricShortcut(domain: AssessmentDomain, subject: String, topic: String) {
        openCurriculumStudio(2)
        val prompt = """
            Buatkan rubrik penilaian ranah ${domain.label} (${domain.description}) untuk:
            - Mata Pelajaran: ${subject.ifBlank { "Umum" }}
            - Materi / Kegiatan: ${topic.ifBlank { "Pembelajaran harian" }}
            Sertakan indikator, rentang skor angka 0-100, serta konversi predikat huruf:
            A (90-100) Sangat Baik, B (80-89) Baik, C (70-79) Cukup, D (<70) Perlu Bimbingan.
            Format dalam teks rapi yang mudah disalin guru.
        """.trimIndent()
        askGemini(prompt)
    }

    fun generateCurriculumDraft(
        docType: CurriculumDocType,
        subject: String,
        gradeLevel: String,
        topic: String,
        duration: String,
        onAccumulated: (String) -> Unit,
    ) {
        val safeSubject = subject.trim().ifBlank { "Mata Pelajaran" }
        val safeTopic = topic.trim().ifBlank { "Topik Pembelajaran" }
        val safeGrade = gradeLevel.trim().ifBlank { "Kelas VII / Fase D" }
        val prompt = when (docType) {
            CurriculumDocType.CP ->
                "Susun Capaian Pembelajaran (CP) Kurikulum Merdeka yang lengkap dan operasional untuk $safeSubject ($safeGrade) tentang $safeTopic."
            CurriculumDocType.TP ->
                "Susun Tujuan Pembelajaran (TP) yang terukur (menggunakan kata kerja operasional ABCD) untuk $safeSubject ($safeGrade), materi $safeTopic. Sertakan indikator ketercapaian."
            CurriculumDocType.ATP ->
                "Susun Alur Tujuan Pembelajaran (ATP) secara berurutan dan logis untuk $safeSubject ($safeGrade), topik $safeTopic${if (duration.isNotBlank()) " alokasi waktu $duration" else ""}. Sertakan estimasi JP dan asesmen."
            CurriculumDocType.MODUL_AJAR ->
                "Susun Modul Ajar Kurikulum Merdeka lengkap untuk $safeSubject ($safeGrade), topik $safeTopic${if (duration.isNotBlank()) ", durasi $duration" else ""}. Wajib memuat: Identitas, Tujuan Pembelajaran, Pemahaman Bermakna, Pertanyaan Pemantik, Kegiatan Pembelajaran (Pendahuluan, Inti, Penutup), Asesmen (Kognitif, Psikomotorik, Sikap dengan skor angka & predikat A-D), serta Remedial & Pengayaan."
            CurriculumDocType.MATERI ->
                "Susun ringkasan Materi Ajar yang jelas, akurat, kontekstual, dan mudah dipahami siswa untuk $safeSubject ($safeGrade) tentang $safeTopic. Sertakan contoh konkret dan latihan refleksi singkat."
        }
        aiDraftJob?.cancel()
        aiDraftJob = viewModelScope.launch {
            _aiDraftState.value = AiOutputState.Loading
            try {
                val finalText = geminiService.streamText(prompt) { acc ->
                    _aiDraftState.value = AiOutputState.Streaming(acc)
                    onAccumulated(acc)
                }
                if (finalText.isBlank()) {
                    _aiDraftState.value = AiOutputState.Error("Respons kosong dari Gemini.")
                } else {
                    _aiDraftState.value = AiOutputState.Success(finalText)
                    onAccumulated(finalText)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("BukuGuruAI", "generateCurriculumDraft failed", e)
                val msg = geminiService.friendlyAiError(e)
                _aiDraftState.value = AiOutputState.Error(msg)
                _events.tryEmit(UiEvent.Message(msg, true))
            }
        }
    }

    fun clearAiDraftState() {
        aiDraftJob?.cancel()
        _aiDraftState.value = AiOutputState.Idle
    }

    fun clearAiOutput() {
        aiChatJob?.cancel()
        _aiOutputState.value = AiOutputState.Idle
    }

    fun generateQuiz(
        subject: String,
        gradeLevel: String,
        topic: String,
        questionType: String,
        difficulty: String,
        count: Int,
        domain: AssessmentDomain,
    ) {
        val safeSubject = subject.trim().ifBlank { "Umum" }
        val safeTopic = topic.trim()
        if (safeTopic.isEmpty()) {
            _events.tryEmit(UiEvent.Message("Masukkan materi/topik soal terlebih dahulu.", true))
            return
        }
        aiQuizJob?.cancel()
        aiQuizJob = viewModelScope.launch {
            _generatedQuizState.value = UiState.Loading
            try {
                val (title, questions) = geminiService.generateQuestions(
                    subject = safeSubject,
                    gradeLevel = gradeLevel.trim().ifBlank { "Fase D" },
                    topic = safeTopic,
                    questionType = questionType,
                    difficulty = difficulty,
                    count = count,
                    domain = domain,
                )
                if (questions.isEmpty()) {
                    _generatedQuizState.value = UiState.Error("Soal tidak berhasil dibuat. Coba ubah topik atau jumlah soal.")
                } else {
                    _generatedQuizState.value = UiState.Success(
                        GeneratedQuizResult(
                            title = title,
                            subject = safeSubject,
                            gradeLevel = gradeLevel.trim().ifBlank { "Fase D" },
                            domain = domain,
                            difficulty = difficulty,
                            questionType = questionType,
                            questions = questions,
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("BukuGuruAI", "generateQuiz failed", e)
                _generatedQuizState.value = UiState.Error(geminiService.friendlyAiError(e))
            }
        }
    }

    // --- MUTATIONS: PROFILE ---
    fun saveProfile(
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
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val exists = currentProfileOrNull() != null
            val res = repository.saveProfile(
                userId = currentUserId,
                fullName = fullName,
                nip = nip,
                nuptk = nuptk,
                schoolName = schoolName,
                phone = phone,
                bio = bio,
                photoBase64 = photoBase64,
                homeroomTeacher = homeroomTeacher,
                homeroomClassName = homeroomClassName,
                taughtSubjects = taughtSubjects,
                academicYear = academicYear,
                semester = semester,
                defaultKkm = defaultKkm,
                weightTugas = weightTugas,
                weightUh = weightUh,
                weightUts = weightUts,
                weightUas = weightUas,
                weightProyek = weightProyek,
                exists = exists,
            )
            _isSaving.value = false
            res.fold(
                onSuccess = {
                    _events.tryEmit(UiEvent.Message("Profil guru berhasil disimpan."))
                    onDone()
                },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    // --- MUTATIONS: CLASSES ---
    fun saveClass(
        classId: String?,
        name: String,
        subject: String,
        room: String,
        academicYear: String,
        semester: String,
        kkm: Long,
        colorIndex: Long,
        onDone: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveClass(
                userId = currentUserId,
                classId = classId,
                name = name,
                subject = subject,
                room = room,
                academicYear = academicYear,
                semester = semester,
                kkm = kkm,
                colorIndex = colorIndex,
            )
            _isSaving.value = false
            res.fold(
                onSuccess = { savedId ->
                    if (_selectedAttendanceClassId.value == null) _selectedAttendanceClassId.value = savedId
                    if (_selectedGradesClassId.value == null) _selectedGradesClassId.value = savedId
                    _events.tryEmit(UiEvent.Message(if (classId == null) "Kelas \"$name\" ditambahkan." else "Kelas diperbarui."))
                    onDone(savedId)
                },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    fun duplicateClass(
        sourceClass: SchoolClass,
        newName: String,
        copyStudents: Boolean,
        copyAssessments: Boolean,
        onDone: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.duplicateClass(
                userId = currentUserId,
                sourceClass = sourceClass,
                newName = newName,
                copyStudents = copyStudents,
                copyAssessments = copyAssessments,
            )
            _isSaving.value = false
            res.fold(
                onSuccess = { newId ->
                    val detail = buildString {
                        append("Kelas \"$newName\" disalin")
                        if (copyStudents && copyAssessments) append(" (+siswa & format nilai)")
                        else if (copyStudents) append(" (+siswa)")
                        else if (copyAssessments) append(" (+format nilai)")
                        append(".")
                    }
                    _events.tryEmit(UiEvent.Message(detail))
                    onDone(newId)
                },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    fun deleteClass(classId: String, className: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.deleteClass(currentUserId, classId)
            _isSaving.value = false
            res.fold(
                onSuccess = {
                    if (_detailClassId.value == classId) _detailClassId.value = null
                    if (_selectedAttendanceClassId.value == classId) _selectedAttendanceClassId.value = null
                    if (_selectedGradesClassId.value == classId) _selectedGradesClassId.value = null
                    _events.tryEmit(UiEvent.Message("Kelas \"$className\" beserta datanya dihapus."))
                },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    // --- MUTATIONS: STUDENTS ---
    fun saveStudent(
        studentId: String?,
        classId: String,
        absenNumber: Long,
        nis: String,
        fullName: String,
        gender: String,
        parentContact: String,
        notes: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveStudent(
                userId = currentUserId,
                studentId = studentId,
                classId = classId,
                absenNumber = absenNumber,
                nis = nis,
                fullName = fullName,
                gender = gender,
                parentContact = parentContact,
                notes = notes,
            )
            _isSaving.value = false
            res.fold(
                onSuccess = {
                    _events.tryEmit(UiEvent.Message(if (studentId == null) "Siswa ditambahkan." else "Data siswa diperbarui."))
                    onDone()
                },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    fun bulkAddStudents(
        classId: String,
        rawLines: String,
        startingAbsen: Long,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.bulkAddStudents(currentUserId, classId, rawLines, startingAbsen)
            _isSaving.value = false
            res.fold(
                onSuccess = { count ->
                    _events.tryEmit(UiEvent.Message("$count siswa berhasil ditambahkan."))
                    onDone()
                },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    fun deleteStudent(studentId: String, studentName: String) {
        viewModelScope.launch {
            val res = repository.deleteStudent(currentUserId, studentId)
            res.fold(
                onSuccess = { _events.tryEmit(UiEvent.Message("Siswa \"$studentName\" dihapus.")) },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    // --- MUTATIONS: SCHEDULES ---
    fun saveSchedule(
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
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveSchedule(
                userId = currentUserId,
                scheduleId = scheduleId,
                classId = classId,
                className = className,
                subject = subject,
                dayOfWeek = dayOfWeek,
                periodLabel = periodLabel,
                startTime = startTime,
                endTime = endTime,
                room = room,
                topic = topic,
                colorIndex = colorIndex,
            )
            _isSaving.value = false
            res.fold(
                onSuccess = {
                    _selectedScheduleDay.value = dayOfWeek.toInt().coerceIn(1, 7)
                    _events.tryEmit(UiEvent.Message(if (scheduleId == null) "Jadwal ditambahkan." else "Jadwal diperbarui."))
                    onDone()
                },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    fun duplicateSchedule(source: TeachingSchedule, targetDay: Long = source.dayOfWeek) {
        viewModelScope.launch {
            val res = repository.duplicateSchedule(currentUserId, source, targetDay)
            res.fold(
                onSuccess = {
                    _selectedScheduleDay.value = targetDay.toInt().coerceIn(1, 7)
                    _events.tryEmit(UiEvent.Message("Jadwal disalin ke hari ${DateUtilsId.dayName(targetDay.toInt())}."))
                },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    fun deleteSchedule(scheduleId: String) {
        viewModelScope.launch {
            val res = repository.deleteSchedule(currentUserId, scheduleId)
            res.fold(
                onSuccess = { _events.tryEmit(UiEvent.Message("Jadwal dihapus.")) },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    // --- MUTATIONS: JOURNALS ---
    fun saveJournal(
        journalId: String?,
        scheduleId: String,
        classId: String,
        className: String,
        subject: String,
        dateKey: String,
        topic: String,
        summary: String,
        status: JournalStatus,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveJournal(
                userId = currentUserId,
                journalId = journalId,
                scheduleId = scheduleId,
                classId = classId,
                className = className,
                subject = subject,
                dateKey = dateKey,
                topic = topic,
                summary = summary,
                status = status,
            )
            _isSaving.value = false
            res.fold(
                onSuccess = {
                    _events.tryEmit(UiEvent.Message("Jurnal mengajar disimpan."))
                    onDone()
                },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    fun deleteJournal(journalId: String) {
        viewModelScope.launch {
            val res = repository.deleteJournal(currentUserId, journalId)
            res.fold(
                onSuccess = { _events.tryEmit(UiEvent.Message("Jurnal dihapus.")) },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    // --- MUTATIONS: ATTENDANCE ---
    fun saveAttendance(
        classId: String,
        dateKey: String,
        records: Map<String, String>,
        notes: Map<String, String>,
        topic: String,
        exists: Boolean,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveAttendance(
                userId = currentUserId,
                classId = classId,
                dateKey = dateKey,
                records = records,
                notes = notes,
                topic = topic,
                exists = exists,
            )
            _isSaving.value = false
            res.fold(
                onSuccess = {
                    _events.tryEmit(UiEvent.Message("Absensi ${DateUtilsId.formatReadableDate(dateKey, false)} tersimpan."))
                    onDone()
                },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    // --- MUTATIONS: ASSESSMENTS ---
    fun saveAssessment(
        assessmentId: String?,
        classId: String,
        title: String,
        domain: AssessmentDomain,
        category: AssessmentCategory,
        dateKey: String,
        maxScore: Double,
        weight: Double,
        description: String,
        onDone: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveAssessment(
                userId = currentUserId,
                assessmentId = assessmentId,
                classId = classId,
                title = title,
                domain = domain,
                category = category,
                dateKey = dateKey,
                maxScore = maxScore,
                weight = weight,
                description = description,
            )
            _isSaving.value = false
            res.fold(
                onSuccess = { id ->
                    _events.tryEmit(UiEvent.Message(if (assessmentId == null) "Penilaian \"$title\" dibuat." else "Penilaian diperbarui."))
                    onDone(id)
                },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    fun duplicateAssessment(source: Assessment, targetClassId: String = source.classId, newTitle: String = "${source.title} (Salinan)") {
        viewModelScope.launch {
            val res = repository.duplicateAssessment(currentUserId, source, targetClassId, newTitle)
            res.fold(
                onSuccess = { _events.tryEmit(UiEvent.Message("Penilaian disalin ke \"$newTitle\".")) },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    fun saveAssessmentScores(
        assessmentId: String,
        scores: Map<String, Double>,
        maxScore: Double,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveAssessmentScores(currentUserId, assessmentId, scores, maxScore)
            _isSaving.value = false
            res.fold(
                onSuccess = {
                    _events.tryEmit(UiEvent.Message("Nilai siswa berhasil disimpan."))
                    onDone()
                },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    fun deleteAssessment(assessmentId: String, title: String) {
        viewModelScope.launch {
            val res = repository.deleteAssessment(currentUserId, assessmentId)
            res.fold(
                onSuccess = { _events.tryEmit(UiEvent.Message("Penilaian \"$title\" dihapus.")) },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    // --- MUTATIONS: CURRICULUM DOCS ---
    fun saveCurriculumDoc(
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
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveCurriculumDoc(
                userId = currentUserId,
                docId = docId,
                docType = docType,
                title = title,
                subject = subject,
                gradeLevel = gradeLevel,
                classId = classId,
                semester = semester,
                duration = duration,
                content = content,
                source = source,
            )
            _isSaving.value = false
            res.fold(
                onSuccess = {
                    _events.tryEmit(UiEvent.Message(if (docId == null) "${docType.shortLabel} tersimpan." else "${docType.shortLabel} diperbarui."))
                    onDone()
                },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    fun duplicateCurriculumDoc(source: CurriculumDoc) {
        viewModelScope.launch {
            val res = repository.duplicateCurriculumDoc(currentUserId, source)
            res.fold(
                onSuccess = { _events.tryEmit(UiEvent.Message("${CurriculumDocType.fromRaw(source.docType).shortLabel} berhasil disalin.")) },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    fun deleteCurriculumDoc(docId: String, title: String) {
        viewModelScope.launch {
            val res = repository.deleteCurriculumDoc(currentUserId, docId)
            res.fold(
                onSuccess = { _events.tryEmit(UiEvent.Message("\"$title\" dihapus.")) },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    // --- MUTATIONS: QUESTION BANKS ---
    fun saveGeneratedQuizToBank(quiz: GeneratedQuizResult) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveQuestionBank(
                userId = currentUserId,
                title = quiz.title,
                subject = quiz.subject,
                gradeLevel = quiz.gradeLevel,
                domain = quiz.domain,
                difficulty = quiz.difficulty,
                questionType = quiz.questionType,
                contentText = quiz.toFormattedText(),
                questionCount = quiz.questions.size.toLong(),
            )
            _isSaving.value = false
            res.fold(
                onSuccess = { _events.tryEmit(UiEvent.Message("Bank soal \"${quiz.title}\" tersimpan.")) },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    fun deleteQuestionBank(bankId: String, title: String) {
        viewModelScope.launch {
            val res = repository.deleteQuestionBank(currentUserId, bankId)
            res.fold(
                onSuccess = { _events.tryEmit(UiEvent.Message("Bank soal \"$title\" dihapus.")) },
                onFailure = { _events.tryEmit(UiEvent.Message(friendlyFirestoreMessage(it), true)) }
            )
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }
}
