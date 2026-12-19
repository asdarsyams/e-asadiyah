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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Assessment
import com.example.data.AttendanceSession
import com.example.data.AttendanceStatus
import com.example.data.DateUtilsId
import com.example.data.JournalStatus
import com.example.data.SchoolClass
import com.example.data.Student
import com.example.data.TeacherProfile
import com.example.data.TeachingJournal
import com.example.data.TeachingSchedule
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KpiCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TeacherAvatar
import com.example.ui.components.attendanceStatusBgColor
import com.example.ui.components.attendanceStatusColor
import com.example.ui.components.classAccentColor
import com.example.ui.theme.MonoNumberStyle

@Composable
fun DashboardScreen(
    profile: TeacherProfile?,
    fallbackName: String,
    classes: List<SchoolClass>,
    students: List<Student>,
    schedules: List<TeachingSchedule>,
    journals: List<TeachingJournal>,
    attendances: List<AttendanceSession>,
    assessments: List<Assessment>,
    curriculumDocCount: Int,
    questionBankCount: Int,
    onOpenSettings: () -> Unit,
    onOpenCurriculumStudio: (tab: Int) -> Unit,
    onAddClass: () -> Unit,
    onAddSchedule: () -> Unit,
    onOpenScheduleTab: () -> Unit,
    onJumpAttendance: (classId: String) -> Unit,
    onJumpGrades: (classId: String) -> Unit,
    onOpenJournalForSchedule: (TeachingSchedule) -> Unit,
    onOpenClassesTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val todayDow = remember { DateUtilsId.dayOfWeekFromDate() }
    val todayKey = remember { DateUtilsId.todayKey() }
    val todayLabel = remember { DateUtilsId.formatLongDate() }
    val greeting = remember { DateUtilsId.greetingByHour() }

    val todaySchedules = remember(schedules, todayDow) {
        schedules.filter { it.dayOfWeek.toInt() == todayDow }.sortedBy { it.startTime }
    }

    val totalPresentPct = remember(attendances) {
        var hadir = 0; var total = 0
        attendances.forEach { session ->
            session.records.values.forEach { raw ->
                total++
                if (AttendanceStatus.fromRaw(raw) == AttendanceStatus.HADIR) hadir++
            }
        }
        if (total == 0) null else (hadir * 100) / total
    }

    val teacherName = profile?.fullName?.ifBlank { fallbackName } ?: fallbackName
    val schoolLine = listOfNotNull(
        profile?.schoolName?.takeIf { it.isNotBlank() },
        profile?.let { "Sem. ${it.semester} ${it.academicYear}" },
    ).joinToString(" • ").ifBlank { "Tahun Ajaran 2026/2027" }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Editorial Greeting Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    TeacherAvatar(
                        name = teacherName,
                        photoBase64 = profile?.photoBase64.orEmpty(),
                        size = 52.dp,
                        borderColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable(onClick = onOpenSettings),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "$greeting,",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = teacherName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = schoolLine,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (profile?.homeroomTeacher == true || (profile?.taughtSubjects?.isNotEmpty() == true)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (profile.homeroomTeacher) {
                                    StatusPill(
                                        text = "Wali Kelas ${profile.homeroomClassName.ifBlank { "" }}".trim(),
                                        textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    )
                                }
                                if (profile.taughtSubjects.isNotEmpty()) {
                                    StatusPill(
                                        text = "${profile.taughtSubjects.size} mapel",
                                        textColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    )
                                }
                            }
                        }
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dashboard_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Pengaturan Profil",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        // Hero Day Banner
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF063D3A),
                                    Color(0xFF0B5A56),
                                    Color(0xFF1A3466),
                                )
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = todayLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(50),
                            ) {
                                Text(
                                    text = "${todaySchedules.size} Jam Mengajar",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        if (todaySchedules.isNotEmpty()) {
                            val first = todaySchedules.first()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${first.subject} • ${first.className}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(Icons.Rounded.Schedule, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "${first.startTime} – ${first.endTime}",
                                            style = MaterialTheme.typography.bodySmall.merge(MonoNumberStyle),
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                        )
                                    }
                                    if (first.room.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(Icons.Rounded.LocationOn, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = first.room,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                val targetClassId = first.classId.ifBlank { classes.firstOrNull { it.name == first.className }?.id.orEmpty() }
                                Button(
                                    onClick = {
                                        if (targetClassId.isNotBlank()) onJumpAttendance(targetClassId)
                                        else onOpenClassesTab()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = Color(0xFF063D3A),
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.FactCheck, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Absen Sekarang", fontWeight = FontWeight.Bold)
                                }
                                FilledTonalButton(
                                    onClick = { onOpenJournalForSchedule(first) },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = Color.White.copy(alpha = 0.2f),
                                        contentColor = Color.White,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                ) {
                                    Icon(Icons.Rounded.EditNote, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Isi Jurnal")
                                }
                            }
                        } else {
                            Text(
                                text = "Tidak ada jadwal hari ini",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                            )
                            Text(
                                text = "Tambahkan jadwal mingguan atau siapkan rencana mengajar dan penilaian.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                            )
                            Button(
                                onClick = onAddSchedule,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF063D3A),
                                ),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tambah Jadwal", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // KPI Tiles Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KpiCard(
                    label = "Kelas",
                    value = classes.size.toString(),
                    icon = Icons.Rounded.Class,
                    accentColor = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    onClick = onOpenClassesTab,
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    label = "Siswa",
                    value = students.size.toString(),
                    icon = Icons.Rounded.Groups,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    onClick = onOpenClassesTab,
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    label = "Kehadiran",
                    value = if (totalPresentPct != null) "$totalPresentPct%" else "-",
                    icon = Icons.AutoMirrored.Rounded.FactCheck,
                    accentColor = attendanceStatusColor(AttendanceStatus.HADIR),
                    containerColor = attendanceStatusBgColor(AttendanceStatus.HADIR),
                    subtitle = "${attendances.size} sesi",
                    onClick = {
                        classes.firstOrNull()?.id?.let(onJumpAttendance) ?: onOpenClassesTab()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Quick Actions Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickActionCard(
                    title = "Tambah Kelas",
                    subtitle = "${assessments.size} penilaian",
                    icon = Icons.Rounded.Add,
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onAddClass,
                    modifier = Modifier.weight(1f),
                )
                QuickActionCard(
                    title = "Input Nilai",
                    subtitle = "Kog • Psi • Sik",
                    icon = Icons.Rounded.Grade,
                    tint = MaterialTheme.colorScheme.tertiary,
                    onClick = {
                        classes.firstOrNull()?.id?.let(onJumpGrades) ?: onOpenClassesTab()
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Perangkat Ajar & Gemini AI Studio Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenCurriculumStudio(0) }
                    .testTag("open_curriculum_studio_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Perangkat Ajar & Gemini AI",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "$curriculumDocCount dokumen (CP/TP/ATP/Modul) • $questionBankCount bank soal",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Buka studio perangkat",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = { onOpenCurriculumStudio(0) },
                            leadingIcon = { Icon(Icons.Rounded.Description, null, modifier = Modifier.size(16.dp)) },
                            label = { Text("CP/TP/ATP", fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onOpenCurriculumStudio(1) },
                            leadingIcon = { Icon(Icons.Rounded.Quiz, null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Buat Soal", fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)),
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onOpenCurriculumStudio(2) },
                            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Gemini", fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)),
                        )
                    }
                }
            }
        }

        // Today's Schedule List
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Jadwal Hari Ini (${DateUtilsId.dayName(todayDow)})",
                    style = MaterialTheme.typography.titleLarge,
                )
                TextButton(onClick = onOpenScheduleTab) {
                    Text("Semua")
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (todaySchedules.isEmpty()) {
            item {
                if (classes.isEmpty()) {
                    EmptyStateView(
                        title = "Mulai Siapkan e-As'adiyah Anda",
                        description = "Langkah pertama: buat kelas dan tambahkan daftar siswa agar jadwal, absensi, dan nilai terhubung otomatis.",
                        actionLabel = "Buat Kelas Pertama",
                        onAction = onAddClass,
                    )
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Hari ini kosong", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Total ${schedules.size} jadwal tercatat di minggu ini.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            items(todaySchedules, key = { it.id }) { slot ->
                val accent = classAccentColor(slot.colorIndex)
                val targetClassId = slot.classId.ifBlank { classes.firstOrNull { it.name == slot.className }?.id.orEmpty() }
                val hasAttendance = targetClassId.isNotBlank() && attendances.any { it.classId == targetClassId && it.dateKey == todayKey }
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .height(54.dp)
                                .clip(RoundedCornerShape(50))
                                .background(accent)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "${slot.startTime} – ${slot.endTime}",
                                    style = MaterialTheme.typography.labelMedium.merge(MonoNumberStyle),
                                    color = accent,
                                )
                                if (hasAttendance) {
                                    StatusPill(
                                        text = "Sudah Diabsen",
                                        textColor = attendanceStatusColor(AttendanceStatus.HADIR),
                                        containerColor = attendanceStatusBgColor(AttendanceStatus.HADIR),
                                    )
                                }
                            }
                            Text(
                                text = "${slot.subject} • ${slot.className}",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = listOfNotNull(
                                    slot.periodLabel.takeIf { it.isNotBlank() },
                                    slot.room.takeIf { it.isNotBlank() },
                                    slot.topic.takeIf { it.isNotBlank() },
                                ).joinToString(" • ").ifBlank { "Ketuk untuk mengisi absensi" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (targetClassId.isNotBlank()) {
                            IconButton(onClick = { onJumpAttendance(targetClassId) }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.FactCheck,
                                    contentDescription = "Absensi ${slot.className}",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Teaching Journals
        if (journals.isNotEmpty()) {
            item {
                Text(
                    text = "Jurnal Mengajar Terbaru",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            items(journals.take(3), key = { it.id }) { journal ->
                val status = JournalStatus.fromRaw(journal.status)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${journal.className} • ${journal.subject}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            StatusPill(
                                text = status.label,
                                textColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            )
                        }
                        Text(journal.topic, style = MaterialTheme.typography.titleSmall)
                        if (journal.summary.isNotBlank()) {
                            Text(
                                text = journal.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = DateUtilsId.formatReadableDate(journal.dateKey),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
