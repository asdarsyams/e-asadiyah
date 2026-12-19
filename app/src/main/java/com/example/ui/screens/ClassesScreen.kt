package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Assessment
import com.example.data.AttendanceSession
import com.example.data.DateUtilsId
import com.example.data.SchoolClass
import com.example.data.Student
import com.example.data.TeacherProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.classAccentColor
import com.example.ui.theme.MonoNumberStyle

@Composable
fun ClassesScreen(
    profile: TeacherProfile?,
    classes: List<SchoolClass>,
    students: List<Student>,
    attendances: List<AttendanceSession>,
    assessments: List<Assessment>,
    detailClassId: String?,
    onOpenDetail: (String?) -> Unit,
    onAddClass: () -> Unit,
    onEditClass: (SchoolClass) -> Unit,
    onDuplicateClass: (SchoolClass) -> Unit,
    onOpenCurriculumStudio: () -> Unit,
    onAddStudent: (classId: String) -> Unit,
    onBulkAddStudents: (classId: String) -> Unit,
    onEditStudent: (Student) -> Unit,
    onJumpAttendance: (classId: String) -> Unit,
    onJumpGrades: (classId: String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val detailClass = classes.firstOrNull { it.id == detailClassId }

    if (detailClass != null) {
        BackHandler { onOpenDetail(null) }
        ClassDetailView(
            schoolClass = detailClass,
            profile = profile,
            students = students.filter { it.classId == detailClass.id }.sortedWith(compareBy({ it.absenNumber }, { it.fullName })),
            attendances = attendances.filter { it.classId == detailClass.id },
            assessments = assessments.filter { it.classId == detailClass.id },
            onBack = { onOpenDetail(null) },
            onEditClass = { onEditClass(detailClass) },
            onDuplicateClass = { onDuplicateClass(detailClass) },
            onOpenCurriculumStudio = onOpenCurriculumStudio,
            onAddStudent = { onAddStudent(detailClass.id) },
            onBulkAddStudents = { onBulkAddStudents(detailClass.id) },
            onEditStudent = onEditStudent,
            onJumpAttendance = { onJumpAttendance(detailClass.id) },
            onJumpGrades = { onJumpGrades(detailClass.id) },
            modifier = modifier,
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Kelas & Siswa", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "${classes.size} kelas • ${students.size} total siswa",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan Profil & Bobot")
                    }
                    FilledTonalButton(onClick = onAddClass, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Kelas")
                    }
                }
            }
        }

        if (classes.isEmpty()) {
            item {
                EmptyStateView(
                    title = "Belum Ada Kelas Terdaftar",
                    description = "Tambahkan rombongan belajar yang Anda ampu beserta KKM dan mata pelajarannya.",
                    actionLabel = "Tambah Kelas Pertama",
                    onAction = onAddClass,
                )
            }
        } else {
            items(classes, key = { it.id }) { cls ->
                val accent = classAccentColor(cls.colorIndex)
                val studentCount = students.count { it.classId == cls.id }
                val asmCount = assessments.count { it.classId == cls.id }
                val sessionCount = attendances.count { it.classId == cls.id }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDetail(cls.id) },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = cls.name.take(4),
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "${cls.name} • ${cls.subject}",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = listOfNotNull(
                                    cls.room.takeIf { it.isNotBlank() },
                                    "Sem. ${cls.semester}",
                                    "KKM ${cls.kkm}",
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(
                                    text = "$studentCount siswa",
                                    textColor = accent,
                                    containerColor = accent.copy(alpha = 0.12f),
                                )
                                StatusPill(
                                    text = "$sessionCount absen • $asmCount nilai",
                                    textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                )
                            }
                        }
                        IconButton(onClick = { onDuplicateClass(cls) }, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = "Salin ${cls.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "Buka ${cls.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassDetailView(
    schoolClass: SchoolClass,
    profile: TeacherProfile?,
    students: List<Student>,
    attendances: List<AttendanceSession>,
    assessments: List<Assessment>,
    onBack: () -> Unit,
    onEditClass: () -> Unit,
    onDuplicateClass: () -> Unit,
    onOpenCurriculumStudio: () -> Unit,
    onAddStudent: () -> Unit,
    onBulkAddStudents: () -> Unit,
    onEditStudent: (Student) -> Unit,
    onJumpAttendance: () -> Unit,
    onJumpGrades: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val filteredStudents = remember(students, query) {
        if (query.isBlank()) students
        else students.filter {
            it.fullName.contains(query, ignoreCase = true) || it.nis.contains(query, ignoreCase = true)
        }
    }
    val accent = classAccentColor(schoolClass.colorIndex)
    val gradeSummaries = remember(students, assessments, schoolClass.kkm, profile) {
        DateUtilsId.computeWeightedGradeSummary(students, assessments, schoolClass.kkm, profile)
    }
    val classAvg = gradeSummaries.mapNotNull { it.finalScore }.takeIf { it.isNotEmpty() }?.average()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali ke Daftar Kelas")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("${schoolClass.name} • ${schoolClass.subject}", style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(schoolClass.room.takeIf { it.isNotBlank() }, "KKM ${schoolClass.kkm}", "Sem. ${schoolClass.semester}").joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDuplicateClass, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin Kelas")
                }
                IconButton(onClick = onEditClass, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Ubah Kelas")
                }
            }
        }

        // Class Overview Card
        item {
            Surface(
                color = accent,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Siswa", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            Text(students.size.toString(), style = MaterialTheme.typography.headlineMedium.merge(MonoNumberStyle), color = Color.White)
                        }
                        Column {
                            Text("Sesi Absen", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            Text(attendances.size.toString(), style = MaterialTheme.typography.headlineMedium.merge(MonoNumberStyle), color = Color.White)
                        }
                        Column {
                            Text("Rata Nilai", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            Text(DateUtilsId.formatScore(classAvg), style = MaterialTheme.typography.headlineMedium.merge(MonoNumberStyle), color = Color.White)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = onJumpAttendance,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.FactCheck, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Absen", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = onJumpGrades,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Grade, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Nilai", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = onOpenCurriculumStudio,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Modul", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Student Actions
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onAddStudent, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.PersonAdd, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tambah Siswa")
                }
                FilledTonalButton(onClick = onBulkAddStudents, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.GroupAdd, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Impor Daftar")
                }
            }
        }

        if (students.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Cari nama atau NIS siswa...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (filteredStudents.isEmpty()) {
            item {
                EmptyStateView(
                    title = if (students.isEmpty()) "Daftar Siswa Masih Kosong" else "Siswa Tidak Ditemukan",
                    description = if (students.isEmpty()) "Gunakan tombol Tambah Siswa atau Impor Daftar untuk menempel banyak nama sekaligus." else "Coba kata kunci pencarian lain.",
                    showIllustration = false,
                )
            }
        } else {
            items(filteredStudents, key = { it.id }) { st ->
                val gs = gradeSummaries.firstOrNull { it.student.id == st.id }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditStudent(st) },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = st.absenNumber.toString(),
                                style = MaterialTheme.typography.titleSmall.merge(MonoNumberStyle),
                                color = accent,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(st.fullName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                buildString {
                                    if (st.nis.isNotBlank()) append("NIS ${st.nis} • ")
                                    append(if (st.gender == "P") "Perempuan" else "Laki-laki")
                                    if (st.parentContact.isNotBlank()) append(" • ${st.parentContact}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (gs?.finalScore != null) {
                            StatusPill(
                                text = DateUtilsId.formatScore(gs.finalScore),
                                textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                            )
                        }
                        Icon(Icons.Rounded.Edit, contentDescription = "Ubah ${st.fullName}", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
