package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceSession
import com.example.data.AttendanceStatus
import com.example.data.DateUtilsId
import com.example.data.SchoolClass
import com.example.data.Student
import com.example.ui.components.AttendanceStackedBar
import com.example.ui.components.ClassSelectorRow
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.attendanceStatusBgColor
import com.example.ui.components.attendanceStatusColor
import com.example.ui.components.sharePlainText
import com.example.ui.theme.MonoNumberStyle

@Composable
fun AttendanceScreen(
    classes: List<SchoolClass>,
    students: List<Student>,
    attendances: List<AttendanceSession>,
    selectedClassId: String?,
    selectedDateKey: String,
    isSaving: Boolean,
    onSelectClass: (String) -> Unit,
    onSelectDate: (String) -> Unit,
    onSaveAttendance: (classId: String, dateKey: String, records: Map<String, String>, notes: Map<String, String>, topic: String, exists: Boolean) -> Unit,
    onAddClass: () -> Unit,
    onAddStudentToClass: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Harian, 1 = Rekap

    val activeClass = classes.firstOrNull { it.id == selectedClassId } ?: classes.firstOrNull()
    val classStudents = remember(students, activeClass?.id) {
        students.filter { it.classId == activeClass?.id }.sortedWith(compareBy({ it.absenNumber }, { it.fullName }))
    }
    val classSessions = remember(attendances, activeClass?.id) {
        attendances.filter { it.classId == activeClass?.id }.sortedByDescending { it.dateKey }
    }
    val existingSession = remember(classSessions, selectedDateKey) {
        classSessions.firstOrNull { it.dateKey == selectedDateKey }
    }

    val draftRecords = remember { mutableStateMapOf<String, AttendanceStatus>() }
    val draftNotes = remember { mutableStateMapOf<String, String>() }
    var draftTopic by remember { mutableStateOf("") }
    var hasChanges by remember { mutableStateOf(false) }
    var noteDialogStudent by remember { mutableStateOf<Student?>(null) }

    LaunchedEffect(activeClass?.id, selectedDateKey, existingSession?.updatedAt, classStudents.size) {
        draftRecords.clear()
        draftNotes.clear()
        draftTopic = existingSession?.topic.orEmpty()
        classStudents.forEach { st ->
            val raw = existingSession?.records?.get(st.id)
            draftRecords[st.id] = if (raw != null) AttendanceStatus.fromRaw(raw) else AttendanceStatus.HADIR
            val note = existingSession?.notes?.get(st.id)
            if (!note.isNullOrBlank()) draftNotes[st.id] = note
        }
        hasChanges = existingSession == null && classStudents.isNotEmpty()
    }

    val counts = remember(classStudents, draftRecords.toMap()) {
        var h = 0; var i = 0; var s = 0; var a = 0
        classStudents.forEach { st ->
            when (draftRecords[st.id] ?: AttendanceStatus.HADIR) {
                AttendanceStatus.HADIR -> h++
                AttendanceStatus.IZIN -> i++
                AttendanceStatus.SAKIT -> s++
                AttendanceStatus.ALPHA -> a++
            }
        }
        listOf(h, i, s, a)
    }

    val recapSummaries = remember(classStudents, classSessions) {
        DateUtilsId.computeAttendanceSummaries(classStudents, classSessions)
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Absensi Harian", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = if (activeClass != null) "${activeClass.name} • ${classStudents.size} siswa" else "Pilih atau tambah kelas",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (activeClass != null && classStudents.isNotEmpty()) {
                IconButton(
                    onClick = {
                        val text = if (subTab == 0) {
                            buildDailyShareText(activeClass, selectedDateKey, classStudents, draftRecords, draftNotes)
                        } else {
                            buildRecapShareText(activeClass, classSessions.size, recapSummaries)
                        }
                        sharePlainText(context, "Absensi ${activeClass.name}", text)
                    },
                    modifier = Modifier.size(48.dp).testTag("attendance_share_button"),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Bagikan Rekap Absensi")
                }
            }
        }

        if (classes.isEmpty()) {
            EmptyStateView(
                title = "Belum Ada Kelas",
                description = "Buat kelas dan tambahkan siswa terlebih dahulu untuk mulai mencatat kehadiran harian.",
                actionLabel = "Tambah Kelas",
                onAction = onAddClass,
            )
            return
        }

        ClassSelectorRow(
            classes = classes,
            selectedClassId = activeClass?.id,
            onSelectClass = onSelectClass,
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
            ) { Text("Input Harian") }
            SegmentedButton(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
            ) { Text("Rekap (${classSessions.size} Sesi)") }
        }

        Spacer(Modifier.height(10.dp))

        if (activeClass == null || classStudents.isEmpty()) {
            EmptyStateView(
                title = "Kelas ${activeClass?.name.orEmpty()} Belum Punya Siswa",
                description = "Tambahkan nama siswa satu per satu atau tempel daftar sekaligus agar bisa langsung diabsen.",
                actionLabel = "Tambah Siswa",
                onAction = { activeClass?.id?.let(onAddStudentToClass) },
            )
            return
        }

        if (subTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Date Navigation Bar
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            IconButton(
                                onClick = { onSelectDate(DateUtilsId.shiftDays(selectedDateKey, -1)) },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Hari sebelumnya")
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectDate(DateUtilsId.todayKey()) },
                            ) {
                                Text(
                                    text = DateUtilsId.formatReadableDate(selectedDateKey),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = when {
                                        existingSession != null -> "Tersimpan • Ketuk untuk ubah"
                                        selectedDateKey == DateUtilsId.todayKey() -> "Hari ini • Belum disimpan"
                                        else -> "Belum ada catatan"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = if (existingSession != null) attendanceStatusColor(AttendanceStatus.HADIR) else MaterialTheme.colorScheme.secondary,
                                )
                            }
                            IconButton(
                                onClick = { onSelectDate(DateUtilsId.shiftDays(selectedDateKey, 1)) },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Hari berikutnya")
                            }
                            if (selectedDateKey != DateUtilsId.todayKey()) {
                                IconButton(
                                    onClick = { onSelectDate(DateUtilsId.todayKey()) },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Today, contentDescription = "Kembali ke hari ini", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                // Live Summary Bar Card
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AttendanceStackedBar(counts[0], counts[1], counts[2], counts[3])
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                AttendanceStatus.entries.forEachIndexed { idx, status ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = counts[idx].toString(),
                                            style = MaterialTheme.typography.titleMedium.merge(MonoNumberStyle),
                                            fontWeight = FontWeight.Bold,
                                            color = attendanceStatusColor(status),
                                        )
                                        Text(
                                            text = status.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        classStudents.forEach { draftRecords[it.id] = AttendanceStatus.HADIR }
                                        hasChanges = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.DoneAll, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Semua Hadir")
                                }
                                Button(
                                    onClick = {
                                        val recMap = classStudents.associate { st ->
                                            st.id to (draftRecords[st.id] ?: AttendanceStatus.HADIR).name
                                        }
                                        onSaveAttendance(
                                            activeClass.id,
                                            selectedDateKey,
                                            recMap,
                                            draftNotes.toMap(),
                                            draftTopic,
                                            existingSession != null,
                                        )
                                        hasChanges = false
                                    },
                                    enabled = !isSaving,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).testTag("save_attendance_button"),
                                ) {
                                    Icon(if (existingSession != null && !hasChanges) Icons.Rounded.CheckCircle else Icons.Rounded.Save, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isSaving) "Menyimpan..." else "Simpan")
                                }
                            }
                        }
                    }
                }

                // Topic Optional Field
                item {
                    OutlinedTextField(
                        value = draftTopic,
                        onValueChange = { draftTopic = it; hasChanges = true },
                        label = { Text("Pertemuan / Topik (Opsional)") },
                        placeholder = { Text("mis. Pertemuan 4 – Persamaan Linear") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Student Attendance Rows
                items(classStudents, key = { it.id }) { student ->
                    val status = draftRecords[student.id] ?: AttendanceStatus.HADIR
                    val note = draftNotes[student.id].orEmpty()

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            1.25.dp,
                            if (status != AttendanceStatus.HADIR) attendanceStatusColor(status).copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(attendanceStatusBgColor(status)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = student.absenNumber.toString(),
                                        style = MaterialTheme.typography.labelLarge.merge(MonoNumberStyle),
                                        fontWeight = FontWeight.Bold,
                                        color = attendanceStatusColor(status),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = student.fullName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = buildString {
                                            if (student.nis.isNotBlank()) append("NIS ${student.nis} • ")
                                            append(student.gender)
                                            if (note.isNotBlank()) append(" • $note")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (note.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                                        color = if (note.isNotBlank()) attendanceStatusColor(status) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = { noteDialogStudent = student },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.EditNote,
                                        contentDescription = "Catatan ${student.fullName}",
                                        tint = if (note.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AttendanceStatus.entries.forEach { option ->
                                    val selected = status == option
                                    val color = attendanceStatusColor(option)
                                    val bg = attendanceStatusBgColor(option)
                                    Surface(
                                        color = if (selected) color else bg.copy(alpha = 0.78f),
                                        shape = RoundedCornerShape(12.dp),
                                        border = if (selected) null else BorderStroke(1.dp, color.copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clickable {
                                                draftRecords[student.id] = option
                                                hasChanges = true
                                            },
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = option.code,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) Color.White else color,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Rekap Kehadiran View
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (classSessions.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "Belum Ada Riwayat Absensi",
                            description = "Simpan absensi harian minimal satu pertemuan untuk melihat rekap persentase tiap siswa.",
                            showIllustration = false,
                        )
                    }
                } else {
                    items(recapSummaries, key = { it.student.id }) { summary ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${summary.student.absenNumber}. ${summary.student.fullName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    StatusPill(
                                        text = "${summary.attendancePercent}% Hadir",
                                        textColor = if (summary.attendancePercent >= 80) attendanceStatusColor(AttendanceStatus.HADIR) else attendanceStatusColor(AttendanceStatus.ALPHA),
                                        containerColor = if (summary.attendancePercent >= 80) attendanceStatusBgColor(AttendanceStatus.HADIR) else attendanceStatusBgColor(AttendanceStatus.ALPHA),
                                    )
                                }
                                AttendanceStackedBar(summary.hadir, summary.izin, summary.sakit, summary.alpha)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("H: ${summary.hadir}", style = MaterialTheme.typography.labelSmall.merge(MonoNumberStyle), color = attendanceStatusColor(AttendanceStatus.HADIR))
                                    Text("I: ${summary.izin}", style = MaterialTheme.typography.labelSmall.merge(MonoNumberStyle), color = attendanceStatusColor(AttendanceStatus.IZIN))
                                    Text("S: ${summary.sakit}", style = MaterialTheme.typography.labelSmall.merge(MonoNumberStyle), color = attendanceStatusColor(AttendanceStatus.SAKIT))
                                    Text("A: ${summary.alpha}", style = MaterialTheme.typography.labelSmall.merge(MonoNumberStyle), color = attendanceStatusColor(AttendanceStatus.ALPHA))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    noteDialogStudent?.let { st ->
        var noteText by remember(st.id) { mutableStateOf(draftNotes[st.id].orEmpty()) }
        AlertDialog(
            onDismissRequest = { noteDialogStudent = null },
            title = { Text("Catatan Absensi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(st.fullName, style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { if (it.length <= 200) noteText = it },
                        label = { Text("Keterangan") },
                        placeholder = { Text("mis. Surat dokter, izin keluarga") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (noteText.isBlank()) draftNotes.remove(st.id) else draftNotes[st.id] = noteText.trim()
                    hasChanges = true
                    noteDialogStudent = null
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { noteDialogStudent = null }) { Text("Batal") }
            },
        )
    }
}

private fun buildDailyShareText(
    schoolClass: SchoolClass,
    dateKey: String,
    students: List<Student>,
    records: Map<String, AttendanceStatus>,
    notes: Map<String, String>,
): String = buildString {
    appendLine("REKAP ABSENSI HARIAN")
    appendLine("Kelas: ${schoolClass.name} (${schoolClass.subject})")
    appendLine("Tanggal: ${DateUtilsId.formatReadableDate(dateKey)}")
    appendLine("-----------------------------")
    val grouped = students.groupBy { records[it.id] ?: AttendanceStatus.HADIR }
    appendLine("Hadir: ${grouped[AttendanceStatus.HADIR]?.size ?: 0} | Izin: ${grouped[AttendanceStatus.IZIN]?.size ?: 0} | Sakit: ${grouped[AttendanceStatus.SAKIT]?.size ?: 0} | Alpha: ${grouped[AttendanceStatus.ALPHA]?.size ?: 0}")
    val absentList = students.filter { (records[it.id] ?: AttendanceStatus.HADIR) != AttendanceStatus.HADIR }
    if (absentList.isNotEmpty()) {
        appendLine()
        appendLine("Keterangan Tidak Hadir:")
        absentList.forEach { st ->
            val r = records[st.id] ?: AttendanceStatus.HADIR
            val n = notes[st.id]?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
            appendLine("- ${st.absenNumber}. ${st.fullName}: ${r.label}$n")
        }
    }
}

private fun buildRecapShareText(
    schoolClass: SchoolClass,
    sessionCount: Int,
    summaries: List<com.example.data.StudentAttendanceSummary>,
): String = buildString {
    appendLine("REKAP TOTAL KEHADIRAN")
    appendLine("Kelas: ${schoolClass.name} (${schoolClass.subject})")
    appendLine("Total Pertemuan: $sessionCount")
    appendLine("-----------------------------")
    summaries.forEach { s ->
        appendLine("${s.student.absenNumber}. ${s.student.fullName} — H:${s.hadir} I:${s.izin} S:${s.sakit} A:${s.alpha} (${s.attendancePercent}%)")
    }
}
