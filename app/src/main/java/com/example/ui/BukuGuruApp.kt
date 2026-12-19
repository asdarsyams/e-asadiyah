package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FactCheck
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Class
import androidx.compose.material.icons.outlined.Grade
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Assessment
import com.example.data.CurriculumDoc
import com.example.data.CurriculumDocType
import com.example.data.DateUtilsId
import com.example.data.SchoolClass
import com.example.data.Student
import com.example.data.TeachingJournal
import com.example.data.TeachingSchedule
import com.example.ui.auth.signOut
import com.example.ui.components.AssessmentFormSheet
import com.example.ui.components.BulkStudentsSheet
import com.example.ui.components.ClassFormSheet
import com.example.ui.components.CurriculumDocFormSheet
import com.example.ui.components.DuplicateClassDialog
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.JournalFormSheet
import com.example.ui.components.LoadingStateView
import com.example.ui.components.ProfileSettingsSheet
import com.example.ui.components.ScheduleFormSheet
import com.example.ui.components.StudentFormSheet
import com.example.ui.screens.AttendanceScreen
import com.example.ui.screens.ClassesScreen
import com.example.ui.screens.CurriculumAiScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GradesScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.theme.ThemePreference
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.BukuGuruViewModel
import com.example.ui.viewmodel.UiEvent
import com.example.ui.viewmodel.UiState

private data class NavItem(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val navItems = listOf(
    NavItem(AppTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home),
    NavItem(AppTab.SCHEDULE, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    NavItem(AppTab.ATTENDANCE, Icons.AutoMirrored.Rounded.FactCheck, Icons.AutoMirrored.Outlined.FactCheck),
    NavItem(AppTab.GRADES, Icons.Rounded.Grade, Icons.Outlined.Grade),
    NavItem(AppTab.CLASSES, Icons.Rounded.Class, Icons.Outlined.Class),
)

@Composable
fun BukuGuruApp(
    viewModel: BukuGuruViewModel,
    themePreference: ThemePreference,
    onThemeChange: (ThemePreference) -> Unit,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val classesState by viewModel.classesState.collectAsStateWithLifecycle()
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val schedulesState by viewModel.schedulesState.collectAsStateWithLifecycle()
    val journalsState by viewModel.journalsState.collectAsStateWithLifecycle()
    val attendancesState by viewModel.attendancesState.collectAsStateWithLifecycle()
    val assessmentsState by viewModel.assessmentsState.collectAsStateWithLifecycle()
    val curriculumDocsState by viewModel.curriculumDocsState.collectAsStateWithLifecycle()
    val questionBanksState by viewModel.questionBanksState.collectAsStateWithLifecycle()

    val showCurriculumStudio by viewModel.showCurriculumStudio.collectAsStateWithLifecycle()
    val curriculumInitialTab by viewModel.curriculumInitialTab.collectAsStateWithLifecycle()
    val aiOutputState by viewModel.aiOutputState.collectAsStateWithLifecycle()
    val aiDraftState by viewModel.aiDraftState.collectAsStateWithLifecycle()
    val generatedQuizState by viewModel.generatedQuizState.collectAsStateWithLifecycle()

    val selectedScheduleDay by viewModel.selectedScheduleDay.collectAsStateWithLifecycle()
    val selectedAttendanceClassId by viewModel.selectedAttendanceClassId.collectAsStateWithLifecycle()
    val selectedAttendanceDateKey by viewModel.selectedAttendanceDateKey.collectAsStateWithLifecycle()
    val selectedGradesClassId by viewModel.selectedGradesClassId.collectAsStateWithLifecycle()
    val detailClassId by viewModel.detailClassId.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

    // Modal Sheet & Dialog States
    var showProfileSheet by remember { mutableStateOf(false) }
    var classSheetTarget by remember { mutableStateOf<Pair<Boolean, SchoolClass?>>(false to null) }
    var duplicateClassTarget by remember { mutableStateOf<SchoolClass?>(null) }
    var studentSheetTarget by remember { mutableStateOf<Triple<Boolean, String, Student?>>(Triple(false, "", null)) }
    var bulkStudentClassId by remember { mutableStateOf<String?>(null) }
    var scheduleSheetTarget by remember { mutableStateOf<Pair<Boolean, TeachingSchedule?>>(false to null) }
    var journalSheetTarget by remember { mutableStateOf<Triple<Boolean, TeachingSchedule?, TeachingJournal?>>(Triple(false, null, null)) }
    var assessmentSheetTarget by remember { mutableStateOf<Triple<Boolean, String, Assessment?>>(Triple(false, "", null)) }
    var curriculumSheetTarget by remember { mutableStateOf<Triple<Boolean, CurriculumDocType, CurriculumDoc?>>(Triple(false, CurriculumDocType.MODUL_AJAR, null)) }
    var confirmDelete by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Message -> snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val classes = (classesState as? UiState.Success)?.data.orEmpty()
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val schedules = (schedulesState as? UiState.Success)?.data.orEmpty()
    val journals = (journalsState as? UiState.Success)?.data.orEmpty()
    val attendances = (attendancesState as? UiState.Success)?.data.orEmpty()
    val assessments = (assessmentsState as? UiState.Success)?.data.orEmpty()
    val curriculumDocs = (curriculumDocsState as? UiState.Success)?.data.orEmpty()
    val questionBanks = (questionBanksState as? UiState.Success)?.data.orEmpty()

    val isLoadingInitial = classesState is UiState.Loading || studentsState is UiState.Loading
    val streamError = listOf(profileState, classesState, studentsState, schedulesState, journalsState, attendancesState, assessmentsState)
        .filterIsInstance<UiState.Error>()
        .firstOrNull()?.message

    if (showCurriculumStudio) {
        Box(modifier = Modifier.fillMaxSize()) {
            CurriculumAiScreen(
                initialTab = curriculumInitialTab,
                profile = profile,
                curriculumDocsState = curriculumDocsState,
                questionBanksState = questionBanksState,
                aiOutputState = aiOutputState,
                generatedQuizState = generatedQuizState,
                isSaving = isSaving,
                onBack = { viewModel.closeCurriculumStudio() },
                onAddDoc = { type ->
                    viewModel.clearAiDraftState()
                    curriculumSheetTarget = Triple(true, type, null)
                },
                onEditDoc = { doc ->
                    viewModel.clearAiDraftState()
                    curriculumSheetTarget = Triple(true, CurriculumDocType.fromRaw(doc.docType), doc)
                },
                onDuplicateDoc = { doc -> viewModel.duplicateCurriculumDoc(doc) },
                onDeleteDoc = { doc ->
                    confirmDelete = "Hapus perangkat ajar \"${doc.title}\"?" to {
                        viewModel.deleteCurriculumDoc(doc.id, doc.title)
                    }
                },
                onAskGemini = viewModel::askGemini,
                onClearAiOutput = viewModel::clearAiOutput,
                onSaveAiOutputAsDoc = { docType, title, subject, content ->
                    viewModel.saveCurriculumDoc(
                        docId = null,
                        docType = docType,
                        title = title,
                        subject = subject,
                        gradeLevel = "",
                        classId = "",
                        semester = profile?.semester ?: "Ganjil",
                        duration = "",
                        content = content,
                        source = "GEMINI",
                    )
                },
                onGenerateQuiz = viewModel::generateQuiz,
                onSaveQuizToBank = viewModel::saveGeneratedQuizToBank,
                onDeleteQuestionBank = { bank ->
                    confirmDelete = "Hapus bank soal \"${bank.title}\"?" to {
                        viewModel.deleteQuestionBank(bank.id, bank.title)
                    }
                },
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                )
            }
        }
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                        ) {
                            navItems.forEach { item ->
                                val selected = activeTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (item.tab == AppTab.CLASSES && activeTab == AppTab.CLASSES) {
                                            viewModel.openClassDetail(null)
                                        }
                                        viewModel.selectTab(item.tab)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.tab.label,
                                        )
                                    },
                                    label = { Text(item.tab.label, maxLines = 1) },
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            navItems.forEach { item ->
                                val selected = activeTab == item.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (item.tab == AppTab.CLASSES && activeTab == AppTab.CLASSES) {
                                            viewModel.openClassDetail(null)
                                        }
                                        viewModel.selectTab(item.tab)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.tab.label,
                                        )
                                    },
                                    label = { Text(item.tab.label, maxLines = 1) },
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        val contentModifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)

                        when {
                            streamError != null -> ErrorStateBanner(message = streamError)
                            isLoadingInitial -> LoadingStateView("Menyiapkan e-As'adiyah...")
                            else -> when (activeTab) {
                                AppTab.HOME -> DashboardScreen(
                                    profile = profile,
                                    fallbackName = viewModel.userDisplayName,
                                    classes = classes,
                                    students = students,
                                    schedules = schedules,
                                    journals = journals,
                                    attendances = attendances,
                                    assessments = assessments,
                                    curriculumDocCount = curriculumDocs.size,
                                    questionBankCount = questionBanks.size,
                                    onOpenSettings = { showProfileSheet = true },
                                    onOpenCurriculumStudio = { tab -> viewModel.openCurriculumStudio(tab) },
                                    onAddClass = { classSheetTarget = true to null },
                                    onAddSchedule = { scheduleSheetTarget = true to null },
                                    onOpenScheduleTab = { viewModel.selectTab(AppTab.SCHEDULE) },
                                    onJumpAttendance = { viewModel.jumpToAttendance(it) },
                                    onJumpGrades = { viewModel.jumpToGrades(it) },
                                    onOpenJournalForSchedule = { journalSheetTarget = Triple(true, it, null) },
                                    onOpenClassesTab = { viewModel.selectTab(AppTab.CLASSES) },
                                    modifier = contentModifier,
                                )

                                AppTab.SCHEDULE -> ScheduleScreen(
                                    selectedDay = selectedScheduleDay,
                                    onSelectDay = viewModel::selectScheduleDay,
                                    classes = classes,
                                    schedules = schedules,
                                    journals = journals,
                                    onAddSchedule = { scheduleSheetTarget = true to null },
                                    onEditSchedule = { scheduleSheetTarget = true to it },
                                    onDuplicateSchedule = { sch, day -> viewModel.duplicateSchedule(sch, day) },
                                    onOpenGeminiStudio = { viewModel.openCurriculumStudio(0) },
                                    onAddJournal = { journalSheetTarget = Triple(true, it, null) },
                                    onEditJournal = { journalSheetTarget = Triple(true, null, it) },
                                    onJumpAttendance = { viewModel.jumpToAttendance(it) },
                                    modifier = contentModifier,
                                )

                                AppTab.ATTENDANCE -> AttendanceScreen(
                                    classes = classes,
                                    students = students,
                                    attendances = attendances,
                                    selectedClassId = selectedAttendanceClassId,
                                    selectedDateKey = selectedAttendanceDateKey,
                                    isSaving = isSaving,
                                    onSelectClass = viewModel::selectAttendanceClass,
                                    onSelectDate = viewModel::selectAttendanceDate,
                                    onSaveAttendance = { cid, dk, rec, notes, topic, exists ->
                                        viewModel.saveAttendance(cid, dk, rec, notes, topic, exists)
                                    },
                                    onAddClass = { classSheetTarget = true to null },
                                    onAddStudentToClass = { cid -> studentSheetTarget = Triple(true, cid, null) },
                                    modifier = contentModifier,
                                )

                                AppTab.GRADES -> GradesScreen(
                                    profile = profile,
                                    classes = classes,
                                    students = students,
                                    assessments = assessments,
                                    selectedClassId = selectedGradesClassId,
                                    isSaving = isSaving,
                                    onSelectClass = viewModel::selectGradesClass,
                                    onAddClass = { classSheetTarget = true to null },
                                    onAddStudentToClass = { cid -> studentSheetTarget = Triple(true, cid, null) },
                                    onAddAssessment = { cid -> assessmentSheetTarget = Triple(true, cid, null) },
                                    onEditAssessment = { asm -> assessmentSheetTarget = Triple(true, asm.classId, asm) },
                                    onDuplicateAssessment = { asm -> viewModel.duplicateAssessment(asm) },
                                    onRequestRubricAi = { dom, subj, topic -> viewModel.generateRubricShortcut(dom, subj, topic) },
                                    onSaveScores = { asmId, scores, maxScore ->
                                        viewModel.saveAssessmentScores(asmId, scores, maxScore)
                                    },
                                    modifier = contentModifier,
                                )

                                AppTab.CLASSES -> ClassesScreen(
                                    profile = profile,
                                    classes = classes,
                                    students = students,
                                    attendances = attendances,
                                    assessments = assessments,
                                    detailClassId = detailClassId,
                                    onOpenDetail = viewModel::openClassDetail,
                                    onAddClass = { classSheetTarget = true to null },
                                    onEditClass = { classSheetTarget = true to it },
                                    onDuplicateClass = { duplicateClassTarget = it },
                                    onOpenCurriculumStudio = { viewModel.openCurriculumStudio(0) },
                                    onAddStudent = { cid -> studentSheetTarget = Triple(true, cid, null) },
                                    onBulkAddStudents = { cid -> bulkStudentClassId = cid },
                                    onEditStudent = { st -> studentSheetTarget = Triple(true, st.classId, st) },
                                    onJumpAttendance = { viewModel.jumpToAttendance(it) },
                                    onJumpGrades = { viewModel.jumpToGrades(it) },
                                    onOpenSettings = { showProfileSheet = true },
                                    modifier = contentModifier,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // --- BOTTOM SHEETS & DIALOGS ---
    if (showProfileSheet) {
        ProfileSettingsSheet(
            profile = profile,
            fallbackName = viewModel.userDisplayName,
            userEmail = viewModel.userEmail,
            themePreference = themePreference,
            isSaving = isSaving,
            onThemeChange = onThemeChange,
            onDismiss = { showProfileSheet = false },
            onSave = { name, nip, nuptk, school, phone, bio, photoBase64, homeroom, homeroomClass, subjects, year, sem, kkm, wT, wU, wUts, wUas, wP ->
                viewModel.saveProfile(
                    fullName = name,
                    nip = nip,
                    nuptk = nuptk,
                    schoolName = school,
                    phone = phone,
                    bio = bio,
                    photoBase64 = photoBase64,
                    homeroomTeacher = homeroom,
                    homeroomClassName = homeroomClass,
                    taughtSubjects = subjects,
                    academicYear = year,
                    semester = sem,
                    defaultKkm = kkm,
                    weightTugas = wT,
                    weightUh = wU,
                    weightUts = wUts,
                    weightUas = wUas,
                    weightProyek = wP,
                ) {
                    showProfileSheet = false
                }
            },
            onSignOut = {
                showProfileSheet = false
                signOut(credentialManager, scope, onSignedOut)
            },
        )
    }

    if (classSheetTarget.first) {
        val existing = classSheetTarget.second
        ClassFormSheet(
            existing = existing,
            defaultKkm = profile?.defaultKkm ?: 75L,
            defaultAcademicYear = profile?.academicYear ?: "2026/2027",
            defaultSemester = profile?.semester ?: "Ganjil",
            isSaving = isSaving,
            onDismiss = { classSheetTarget = false to null },
            onSave = { name, subject, room, year, sem, kkm, colorIdx ->
                viewModel.saveClass(existing?.id, name, subject, room, year, sem, kkm, colorIdx) {
                    classSheetTarget = false to null
                }
            },
            onDelete = existing?.let { cls ->
                {
                    classSheetTarget = false to null
                    confirmDelete = "Hapus kelas \"${cls.name}\" beserta seluruh siswa, absensi, dan nilainya?" to {
                        viewModel.deleteClass(cls.id, cls.name)
                    }
                }
            },
        )
    }

    duplicateClassTarget?.let { srcClass ->
        DuplicateClassDialog(
            sourceClass = srcClass,
            isSaving = isSaving,
            onDismiss = { duplicateClassTarget = null },
            onConfirm = { newName, copyStudents, copyAssessments ->
                viewModel.duplicateClass(srcClass, newName, copyStudents, copyAssessments) {
                    duplicateClassTarget = null
                }
            },
        )
    }

    if (studentSheetTarget.first) {
        val classId = studentSheetTarget.second
        val existing = studentSheetTarget.third
        val nextAbsen = (students.filter { it.classId == classId }.maxOfOrNull { it.absenNumber } ?: 0L) + 1L
        StudentFormSheet(
            existing = existing,
            defaultAbsen = nextAbsen,
            isSaving = isSaving,
            onDismiss = { studentSheetTarget = Triple(false, "", null) },
            onSave = { absen, nis, name, gender, contact, notes ->
                viewModel.saveStudent(existing?.id, classId, absen, nis, name, gender, contact, notes) {
                    studentSheetTarget = Triple(false, "", null)
                }
            },
            onDelete = existing?.let { st ->
                {
                    studentSheetTarget = Triple(false, "", null)
                    confirmDelete = "Hapus siswa \"${st.fullName}\" dari kelas?" to {
                        viewModel.deleteStudent(st.id, st.fullName)
                    }
                }
            },
        )
    }

    bulkStudentClassId?.let { cid ->
        val clsName = classes.firstOrNull { it.id == cid }?.name.orEmpty()
        val nextAbsen = (students.filter { it.classId == cid }.maxOfOrNull { it.absenNumber } ?: 0L) + 1L
        BulkStudentsSheet(
            className = clsName,
            isSaving = isSaving,
            onDismiss = { bulkStudentClassId = null },
            onSave = { lines ->
                viewModel.bulkAddStudents(cid, lines, nextAbsen) {
                    bulkStudentClassId = null
                }
            },
        )
    }

    if (scheduleSheetTarget.first) {
        val existing = scheduleSheetTarget.second
        ScheduleFormSheet(
            existing = existing,
            classes = classes,
            defaultDay = selectedScheduleDay,
            isSaving = isSaving,
            onDismiss = { scheduleSheetTarget = false to null },
            onSave = { cid, cName, subj, dow, period, start, end, room, topic, colorIdx ->
                viewModel.saveSchedule(existing?.id, cid, cName, subj, dow, period, start, end, room, topic, colorIdx) {
                    scheduleSheetTarget = false to null
                }
            },
            onDelete = existing?.let { sch ->
                {
                    scheduleSheetTarget = false to null
                    confirmDelete = "Hapus jadwal ${sch.subject} (${sch.className})?" to {
                        viewModel.deleteSchedule(sch.id)
                    }
                }
            },
        )
    }

    if (journalSheetTarget.first) {
        val sch = journalSheetTarget.second
        val existing = journalSheetTarget.third
        JournalFormSheet(
            schedule = sch,
            existing = existing,
            defaultDateKey = DateUtilsId.todayKey(),
            isSaving = isSaving,
            onDismiss = { journalSheetTarget = Triple(false, null, null) },
            onSave = { schId, cid, cName, subj, dk, topic, summary, st ->
                viewModel.saveJournal(existing?.id, schId, cid, cName, subj, dk, topic, summary, st) {
                    journalSheetTarget = Triple(false, null, null)
                }
            },
            onDelete = existing?.let { j ->
                {
                    journalSheetTarget = Triple(false, null, null)
                    confirmDelete = "Hapus catatan jurnal \"${j.topic}\"?" to {
                        viewModel.deleteJournal(j.id)
                    }
                }
            },
        )
    }

    if (assessmentSheetTarget.first) {
        val cid = assessmentSheetTarget.second
        val existing = assessmentSheetTarget.third
        AssessmentFormSheet(
            existing = existing,
            isSaving = isSaving,
            onDismiss = { assessmentSheetTarget = Triple(false, "", null) },
            onSave = { title, domain, cat, dk, maxScore, weight, desc ->
                viewModel.saveAssessment(existing?.id, cid, title, domain, cat, dk, maxScore, weight, desc) {
                    assessmentSheetTarget = Triple(false, "", null)
                }
            },
            onDelete = existing?.let { asm ->
                {
                    assessmentSheetTarget = Triple(false, "", null)
                    confirmDelete = "Hapus penilaian \"${asm.title}\" beserta semua nilai siswanya?" to {
                        viewModel.deleteAssessment(asm.id, asm.title)
                    }
                }
            },
        )
    }

    if (curriculumSheetTarget.first) {
        val defaultType = curriculumSheetTarget.second
        val existing = curriculumSheetTarget.third
        val defaultSubject = profile?.taughtSubjects?.firstOrNull().orEmpty().ifBlank { "Matematika" }
        CurriculumDocFormSheet(
            existing = existing,
            defaultDocType = defaultType,
            defaultSubject = defaultSubject,
            defaultSemester = profile?.semester ?: "Ganjil",
            aiDraftState = aiDraftState,
            isSaving = isSaving,
            onDismiss = {
                viewModel.clearAiDraftState()
                curriculumSheetTarget = Triple(false, CurriculumDocType.MODUL_AJAR, null)
            },
            onGenerateWithGemini = { docType, subj, grade, topic, dur, onAcc ->
                viewModel.generateCurriculumDraft(docType, subj, grade, topic, dur, onAcc)
            },
            onSave = { docType, title, subj, grade, sem, dur, content, source ->
                viewModel.saveCurriculumDoc(
                    docId = existing?.id,
                    docType = docType,
                    title = title,
                    subject = subj,
                    gradeLevel = grade,
                    classId = existing?.classId.orEmpty(),
                    semester = sem,
                    duration = dur,
                    content = content,
                    source = source,
                ) {
                    viewModel.clearAiDraftState()
                    curriculumSheetTarget = Triple(false, CurriculumDocType.MODUL_AJAR, null)
                }
            },
            onDelete = existing?.let { doc ->
                {
                    viewModel.clearAiDraftState()
                    curriculumSheetTarget = Triple(false, CurriculumDocType.MODUL_AJAR, null)
                    confirmDelete = "Hapus perangkat ajar \"${doc.title}\"?" to {
                        viewModel.deleteCurriculumDoc(doc.id, doc.title)
                    }
                }
            },
        )
    }

    confirmDelete?.let { (message, action) ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Konfirmasi Hapus") },
            text = { Text(message) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = null
                        action()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Ya, Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text("Batal") }
            },
        )
    }
}
