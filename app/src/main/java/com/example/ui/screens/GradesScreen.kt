package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Assessment
import com.example.data.AssessmentCategory
import com.example.data.AssessmentDomain
import com.example.data.AttendanceStatus
import com.example.data.DateUtilsId
import com.example.data.SchoolClass
import com.example.data.Student
import com.example.data.StudentGradeSummary
import com.example.data.TeacherProfile
import com.example.ui.components.ClassSelectorRow
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.attendanceStatusBgColor
import com.example.ui.components.attendanceStatusColor
import com.example.ui.components.domainAccentColor
import com.example.ui.components.domainBgColor
import com.example.ui.components.sharePlainText
import com.example.ui.theme.MonoNumberStyle

@Composable
fun GradesScreen(
    profile: TeacherProfile?,
    classes: List<SchoolClass>,
    students: List<Student>,
    assessments: List<Assessment>,
    selectedClassId: String?,
    isSaving: Boolean,
    onSelectClass: (String) -> Unit,
    onAddClass: () -> Unit,
    onAddStudentToClass: (String) -> Unit,
    onAddAssessment: (classId: String) -> Unit,
    onEditAssessment: (Assessment) -> Unit,
    onDuplicateAssessment: (Assessment) -> Unit,
    onRequestRubricAi: (domain: AssessmentDomain, subject: String, topic: String) -> Unit,
    onSaveScores: (assessmentId: String, scores: Map<String, Double>, maxScore: Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Daftar Penilaian, 1 = Rekap Akhir
    var domainFilter by remember { mutableStateOf<AssessmentDomain?>(null) }
    var categoryFilter by remember { mutableStateOf<AssessmentCategory?>(null) }
    var activeAssessmentId by remember { mutableStateOf<String?>(null) }

    val activeClass = classes.firstOrNull { it.id == selectedClassId } ?: classes.firstOrNull()
    val classStudents = remember(students, activeClass?.id) {
        students.filter { it.classId == activeClass?.id }.sortedWith(compareBy({ it.absenNumber }, { it.fullName }))
    }
    val classAssessments = remember(assessments, activeClass?.id) {
        assessments.filter { it.classId == activeClass?.id }
    }
    val filteredAssessments = remember(classAssessments, domainFilter, categoryFilter) {
        classAssessments.filter { asm ->
            val matchDom = domainFilter == null || AssessmentDomain.fromRaw(asm.domain) == domainFilter
            val matchCat = categoryFilter == null || AssessmentCategory.fromRaw(asm.category) == categoryFilter
            matchDom && matchCat
        }
    }
    val activeAssessment = remember(classAssessments, activeAssessmentId) {
        classAssessments.firstOrNull { it.id == activeAssessmentId }
    }

    val summaries = remember(classStudents, classAssessments, activeClass?.kkm, profile) {
        DateUtilsId.computeWeightedGradeSummary(classStudents, classAssessments, activeClass?.kkm ?: 75L, profile)
    }

    // Score Editor Mode when an assessment is tapped
    if (activeAssessment != null && activeClass != null) {
        ScoreEntryView(
            schoolClass = activeClass,
            assessment = activeAssessment,
            students = classStudents,
            isSaving = isSaving,
            onBack = { activeAssessmentId = null },
            onEditAssessment = { onEditAssessment(activeAssessment) },
            onRequestRubricAi = {
                onRequestRubricAi(
                    AssessmentDomain.fromRaw(activeAssessment.domain),
                    activeClass.subject,
                    activeAssessment.title,
                )
            },
            onSaveScores = { map -> onSaveScores(activeAssessment.id, map, activeAssessment.maxScore) },
            modifier = modifier,
        )
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Nilai Siswa", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = if (activeClass != null) "${activeClass.name} • KKM ${activeClass.kkm} • 3 Ranah" else "Kognitif, Psikomotorik & Sikap",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (activeClass != null) {
                    IconButton(
                        onClick = {
                            onRequestRubricAi(
                                domainFilter ?: AssessmentDomain.SIKAP,
                                activeClass.subject,
                                activeClass.name,
                            )
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = "Buat Rubrik dengan Gemini",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (activeClass != null && subTab == 1 && summaries.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            sharePlainText(
                                context,
                                "Rekap Nilai ${activeClass.name}",
                                buildGradeShareText(activeClass, summaries),
                            )
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Bagikan Rekap Nilai")
                    }
                }
                if (activeClass != null) {
                    FilledTonalButton(
                        onClick = { onAddAssessment(activeClass.id) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("add_assessment_button"),
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Nilai")
                    }
                }
            }
        }

        if (classes.isEmpty()) {
            EmptyStateView(
                title = "Belum Ada Kelas",
                description = "Tambahkan kelas dan siswa terlebih dahulu untuk mulai menginput nilai.",
                actionLabel = "Tambah Kelas",
                onAction = onAddClass,
            )
            return
        }

        ClassSelectorRow(
            classes = classes,
            selectedClassId = activeClass?.id,
            onSelectClass = {
                activeAssessmentId = null
                onSelectClass(it)
            },
        )

        Spacer(Modifier.height(10.dp))

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            SegmentedButton(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
            ) { Text("Daftar Penilaian (${classAssessments.size})") }
            SegmentedButton(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
            ) { Text("Rekap Akhir") }
        }

        Spacer(Modifier.height(10.dp))

        if (activeClass == null || classStudents.isEmpty()) {
            EmptyStateView(
                title = "Belum Ada Siswa di Kelas Ini",
                description = "Tambahkan siswa terlebih dahulu agar nilai tugas dan ujian dapat dicatat.",
                actionLabel = "Tambah Siswa",
                onAction = { activeClass?.id?.let(onAddStudentToClass) },
            )
            return
        }

        if (subTab == 0) {
            // Domain filter chips (Kognitif, Psikomotorik, Sikap)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = domainFilter == null,
                    onClick = { domainFilter = null },
                    label = { Text("Semua Ranah", fontWeight = FontWeight.SemiBold) },
                )
                AssessmentDomain.entries.forEach { dom ->
                    FilterChip(
                        selected = domainFilter == dom,
                        onClick = { domainFilter = if (domainFilter == dom) null else dom },
                        label = { Text(dom.label, fontWeight = FontWeight.SemiBold) },
                    )
                }
            }

            // Category filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = categoryFilter == null,
                    onClick = { categoryFilter = null },
                    label = { Text("Semua Kategori") },
                )
                AssessmentCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                        label = { Text(cat.shortLabel) },
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (filteredAssessments.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "Belum Ada Penilaian",
                            description = "Buat penilaian Kognitif, Psikomotorik, atau Sikap (angka 0–100 dengan predikat huruf otomatis).",
                            actionLabel = "Buat Penilaian Baru",
                            onAction = { onAddAssessment(activeClass.id) },
                            showIllustration = false,
                        )
                    }
                } else {
                    items(filteredAssessments, key = { it.id }) { asm ->
                        val dom = AssessmentDomain.fromRaw(asm.domain)
                        val cat = AssessmentCategory.fromRaw(asm.category)
                        val gradedCount = classStudents.count { asm.scores.containsKey(it.id) }
                        val avg = classStudents.mapNotNull { asm.scores[it.id] }.takeIf { it.isNotEmpty() }?.average()
                        val attAvgPair = if (dom == AssessmentDomain.SIKAP && avg != null) {
                            val norm = if (asm.maxScore > 0) (avg / asm.maxScore) * 100.0 else avg
                            DateUtilsId.attitudeGradeFromScore(norm)
                        } else null

                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { activeAssessmentId = asm.id },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(domainBgColor(dom)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = if (avg != null) DateUtilsId.formatScore(avg) else "-",
                                            style = MaterialTheme.typography.titleMedium.merge(MonoNumberStyle),
                                            fontWeight = FontWeight.Bold,
                                            color = domainAccentColor(dom),
                                        )
                                        if (attAvgPair != null) {
                                            Text(
                                                text = attAvgPair.first,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = domainAccentColor(dom),
                                            )
                                        }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(dom.label, domainAccentColor(dom), domainBgColor(dom))
                                        StatusPill(
                                            text = cat.shortLabel,
                                            textColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        )
                                    }
                                    Text(
                                        asm.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "$gradedCount/${classStudents.size} siswa • ${DateUtilsId.formatReadableDate(asm.dateKey, false)} • Maks ${asm.maxScore.toInt()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(onClick = { onDuplicateAssessment(asm) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin Penilaian", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onEditAssessment(asm) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Ubah Penilaian", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Rekap Nilai Akhir
            val validFinals = summaries.mapNotNull { it.finalScore }
            val classAvg = validFinals.takeIf { it.isNotEmpty() }?.average()
            val tuntasCount = summaries.count { it.passed }
            val remedialCount = summaries.count { it.finalScore != null && !it.passed }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            RecapStat("Rata-rata", DateUtilsId.formatScore(classAvg), MaterialTheme.colorScheme.primary)
                            RecapStat("Tuntas", tuntasCount.toString(), attendanceStatusColor(AttendanceStatus.HADIR))
                            RecapStat("Remedial", remedialCount.toString(), attendanceStatusColor(AttendanceStatus.ALPHA))
                            RecapStat("KKM", activeClass.kkm.toString(), MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }

                items(summaries, key = { it.student.id }) { s ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "${s.student.absenNumber}. ${s.student.fullName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (s.finalScore != null) {
                                    StatusPill(
                                        text = if (s.passed) "Tuntas (${s.predicate})" else "Remedial (${s.predicate})",
                                        textColor = if (s.passed) attendanceStatusColor(AttendanceStatus.HADIR) else attendanceStatusColor(AttendanceStatus.ALPHA),
                                        containerColor = if (s.passed) attendanceStatusBgColor(AttendanceStatus.HADIR) else attendanceStatusBgColor(AttendanceStatus.ALPHA),
                                    )
                                }
                                Text(
                                    text = DateUtilsId.formatScore(s.finalScore),
                                    style = MaterialTheme.typography.titleMedium.merge(MonoNumberStyle),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            if (s.domainAverages.isNotEmpty() || s.attitudeGrade != null) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    s.domainAverages[AssessmentDomain.KOGNITIF]?.let { v ->
                                        StatusPill("Kognitif: ${DateUtilsId.formatScore(v)}", domainAccentColor(AssessmentDomain.KOGNITIF), domainBgColor(AssessmentDomain.KOGNITIF))
                                    }
                                    s.domainAverages[AssessmentDomain.PSIKOMOTORIK]?.let { v ->
                                        StatusPill("Psikomotorik: ${DateUtilsId.formatScore(v)}", domainAccentColor(AssessmentDomain.PSIKOMOTORIK), domainBgColor(AssessmentDomain.PSIKOMOTORIK))
                                    }
                                    s.domainAverages[AssessmentDomain.SIKAP]?.let { v ->
                                        val pair = s.attitudeGrade ?: DateUtilsId.attitudeGradeFromScore(v)
                                        StatusPill("Sikap: ${DateUtilsId.formatScore(v)} (${pair.first} - ${pair.second})", domainAccentColor(AssessmentDomain.SIKAP), domainBgColor(AssessmentDomain.SIKAP))
                                    }
                                }
                            }
                            if (s.categoryAverages.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    s.categoryAverages.forEach { (cat, avg) ->
                                        Text(
                                            text = "${cat.shortLabel}: ${DateUtilsId.formatScore(avg)}",
                                            style = MaterialTheme.typography.labelSmall.merge(MonoNumberStyle),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreEntryView(
    schoolClass: SchoolClass,
    assessment: Assessment,
    students: List<Student>,
    isSaving: Boolean,
    onBack: () -> Unit,
    onEditAssessment: () -> Unit,
    onRequestRubricAi: () -> Unit,
    onSaveScores: (Map<String, Double>) -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.activity.compose.BackHandler(onBack = onBack)

    val domain = AssessmentDomain.fromRaw(assessment.domain)
    val isSikap = domain == AssessmentDomain.SIKAP
    val scoreTexts = remember(assessment.id) { mutableStateMapOf<String, String>() }
    LaunchedEffect(assessment.id, assessment.scores) {
        scoreTexts.clear()
        students.forEach { st ->
            val v = assessment.scores[st.id]
            scoreTexts[st.id] = if (v != null) DateUtilsId.formatScore(v).replace(",", ".") else ""
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(assessment.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${schoolClass.name} • ${domain.label} • Maks ${assessment.maxScore.toInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onRequestRubricAi, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "Minta Rubrik Gemini", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onEditAssessment, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Ubah Penilaian")
                }
            }
        }

        if (isSikap) {
            Surface(
                color = domainBgColor(AssessmentDomain.SIKAP),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "Konversi Otomatis Nilai Sikap: 90–100 = A (Sangat Baik) • 80–89 = B (Baik) • 70–79 = C (Cukup) • <70 = D (Perlu Bimbingan)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = domainAccentColor(AssessmentDomain.SIKAP),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(students, key = { it.id }) { student ->
                val rawText = scoreTexts[student.id].orEmpty()
                val parsed = rawText.replace(",", ".").toDoubleOrNull()
                val normalized = if (parsed != null && assessment.maxScore > 0) (parsed / assessment.maxScore) * 100.0 else null
                val passed = normalized != null && normalized >= schoolClass.kkm.toDouble()
                val autoAttitude = if (normalized != null) DateUtilsId.attitudeGradeFromScore(normalized) else null

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(domainBgColor(domain)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                student.absenNumber.toString(),
                                style = MaterialTheme.typography.labelMedium.merge(MonoNumberStyle),
                                fontWeight = FontWeight.Bold,
                                color = domainAccentColor(domain),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(student.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (isSikap && autoAttitude != null) {
                                Text(
                                    text = "Otomatis: ${autoAttitude.first} (${autoAttitude.second})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = domainAccentColor(AssessmentDomain.SIKAP),
                                )
                            } else if (normalized != null) {
                                Text(
                                    text = if (passed) "Tuntas (${DateUtilsId.gradePredicate(normalized, schoolClass.kkm)})" else "Remedial (${DateUtilsId.gradePredicate(normalized, schoolClass.kkm)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (passed) attendanceStatusColor(AttendanceStatus.HADIR) else attendanceStatusColor(AttendanceStatus.ALPHA),
                                )
                            }
                        }
                        if (autoAttitude != null) {
                            StatusPill(
                                text = if (isSikap) autoAttitude.first else DateUtilsId.gradePredicate(normalized, schoolClass.kkm),
                                textColor = domainAccentColor(domain),
                                containerColor = domainBgColor(domain),
                            )
                        }
                        OutlinedTextField(
                            value = rawText,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() || it == '.' || it == ',' }.take(6)
                                scoreTexts[student.id] = filtered
                            },
                            placeholder = { Text("0") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.merge(MonoNumberStyle),
                            modifier = Modifier.width(84.dp),
                        )
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Button(
                onClick = {
                    val map = mutableMapOf<String, Double>()
                    scoreTexts.forEach { (id, text) ->
                        val v = text.replace(",", ".").toDoubleOrNull()
                        if (v != null) map[id] = v.coerceIn(0.0, assessment.maxScore)
                    }
                    onSaveScores(map)
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(50.dp)
                    .testTag("save_scores_button"),
            ) {
                Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isSaving) "Menyimpan..." else "Simpan Semua Nilai")
            }
        }
    }
}

@Composable
private fun RecapStat(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge.merge(MonoNumberStyle), fontWeight = FontWeight.Bold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun buildGradeShareText(
    schoolClass: SchoolClass,
    summaries: List<StudentGradeSummary>,
): String = buildString {
    appendLine("REKAP NILAI AKHIR (3 RANAH)")
    appendLine("Kelas: ${schoolClass.name} (${schoolClass.subject})")
    appendLine("KKM: ${schoolClass.kkm}")
    appendLine("-----------------------------")
    summaries.forEach { s ->
        val status = when {
            s.finalScore == null -> "Belum lengkap"
            s.passed -> "Tuntas (${s.predicate})"
            else -> "Remedial (${s.predicate})"
        }
        val kog = s.domainAverages[AssessmentDomain.KOGNITIF]?.let { "Kog ${DateUtilsId.formatScore(it)}" }
        val psi = s.domainAverages[AssessmentDomain.PSIKOMOTORIK]?.let { "Psi ${DateUtilsId.formatScore(it)}" }
        val sik = s.domainAverages[AssessmentDomain.SIKAP]?.let { v ->
            val pair = s.attitudeGrade ?: DateUtilsId.attitudeGradeFromScore(v)
            "Sikap ${DateUtilsId.formatScore(v)} (${pair.first} - ${pair.second})"
        }
        val details = listOfNotNull(kog, psi, sik).joinToString(" | ")
        appendLine("${s.student.absenNumber}. ${s.student.fullName}: ${DateUtilsId.formatScore(s.finalScore)} — $status")
        if (details.isNotBlank()) appendLine("   $details")
    }
}
