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
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateUtilsId
import com.example.data.JournalStatus
import com.example.data.SchoolClass
import com.example.data.TeachingJournal
import com.example.data.TeachingSchedule
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.classAccentColor
import com.example.ui.theme.MonoNumberStyle

@Composable
fun ScheduleScreen(
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    classes: List<SchoolClass>,
    schedules: List<TeachingSchedule>,
    journals: List<TeachingJournal>,
    onAddSchedule: () -> Unit,
    onEditSchedule: (TeachingSchedule) -> Unit,
    onDuplicateSchedule: (TeachingSchedule, Long) -> Unit,
    onOpenGeminiStudio: () -> Unit,
    onAddJournal: (TeachingSchedule?) -> Unit,
    onEditJournal: (TeachingJournal) -> Unit,
    onJumpAttendance: (classId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var viewMode by remember { mutableIntStateOf(0) } // 0 = Harian, 1 = Mingguan, 2 = Jurnal
    val todayDow = remember { DateUtilsId.dayOfWeekFromDate() }

    val daySchedules = remember(schedules, selectedDay) {
        schedules.filter { it.dayOfWeek.toInt() == selectedDay }.sortedBy { it.startTime }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Jadwal Mengajar", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "${schedules.size} sesi terjadwal per minggu",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenGeminiStudio, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "Perangkat & Gemini AI", tint = MaterialTheme.colorScheme.primary)
                    }
                    FilledTonalButton(
                        onClick = { if (viewMode == 2) onAddJournal(null) else onAddSchedule() },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (viewMode == 2) "Jurnal" else "Jadwal")
                    }
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Harian", "Mingguan", "Jurnal").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = viewMode == idx,
                        onClick = { viewMode = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, 3),
                    ) { Text(label) }
                }
            }
        }

        when (viewMode) {
            0 -> {
                // Day Strip
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        (1..6).forEach { day ->
                            val isSelected = selectedDay == day
                            val isToday = todayDow == day
                            val count = schedules.count { it.dayOfWeek.toInt() == day }
                            Surface(
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    width = if (isToday && !isSelected) 1.5.dp else 1.dp,
                                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(66.dp)
                                    .clickable { onSelectDay(day) },
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = DateUtilsId.dayShort(day),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> Color.White.copy(alpha = 0.22f)
                                                    count > 0 -> MaterialTheme.colorScheme.primaryContainer
                                                    else -> Color.Transparent
                                                }
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = if (count > 0) count.toString() else "-",
                                            style = MaterialTheme.typography.labelSmall.merge(MonoNumberStyle),
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (daySchedules.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "Belum Ada Jadwal Hari ${DateUtilsId.dayName(selectedDay)}",
                            description = "Tambahkan jam mengajar untuk memudahkan absensi dan pencatatan jurnal harian.",
                            actionLabel = "Tambah Jadwal ${DateUtilsId.dayName(selectedDay)}",
                            onAction = onAddSchedule,
                        )
                    }
                } else {
                    items(daySchedules, key = { it.id }) { slot ->
                        ScheduleSlotCard(
                            slot = slot,
                            classes = classes,
                            onEdit = { onEditSchedule(slot) },
                            onDuplicateToDay = { day -> onDuplicateSchedule(slot, day) },
                            onJournal = { onAddJournal(slot) },
                            onJumpAttendance = onJumpAttendance,
                        )
                    }
                }
            }

            1 -> {
                // Weekly overview grouped by day
                (1..6).forEach { day ->
                    val list = schedules.filter { it.dayOfWeek.toInt() == day }.sortedBy { it.startTime }
                    if (list.isNotEmpty()) {
                        item(key = "hdr_$day") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = DateUtilsId.dayName(day),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (day == todayDow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                )
                                StatusPill(
                                    text = "${list.size} sesi",
                                    textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                )
                            }
                        }
                        items(list, key = { "w_${it.id}" }) { slot ->
                            val accent = classAccentColor(slot.colorIndex)
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onEditSchedule(slot) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "${slot.startTime}\n${slot.endTime}",
                                        style = MaterialTheme.typography.labelSmall.merge(MonoNumberStyle),
                                        color = accent,
                                    )
                                    Box(Modifier.width(3.dp).height(34.dp).clip(RoundedCornerShape(50)).background(accent))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${slot.subject} • ${slot.className}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            listOfNotNull(slot.periodLabel.takeIf { it.isNotBlank() }, slot.room.takeIf { it.isNotBlank() }).joinToString(" • ").ifBlank { "-" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Icon(Icons.Rounded.Edit, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                if (schedules.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "Jadwal Mingguan Kosong",
                            description = "Susun seluruh jadwal mengajar Senin–Sabtu Anda agar mudah dipantau.",
                            actionLabel = "Tambah Jadwal Pertama",
                            onAction = onAddSchedule,
                        )
                    }
                }
            }

            2 -> {
                if (journals.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "Belum Ada Jurnal Mengajar",
                            description = "Catat materi yang sudah diajarkan, refleksi kelas, dan status pertemuan di sini.",
                            actionLabel = "Tulis Jurnal Baru",
                            onAction = { onAddJournal(null) },
                        )
                    }
                } else {
                    items(journals, key = { it.id }) { journal ->
                        val st = JournalStatus.fromRaw(journal.status)
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditJournal(journal) },
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = DateUtilsId.formatReadableDate(journal.dateKey),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    StatusPill(
                                        text = st.label,
                                        textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    )
                                }
                                Text("${journal.className} • ${journal.subject}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(journal.topic, style = MaterialTheme.typography.titleMedium)
                                if (journal.summary.isNotBlank()) {
                                    Text(
                                        journal.summary,
                                        style = MaterialTheme.typography.bodySmall,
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

@Composable
private fun ScheduleSlotCard(
    slot: TeachingSchedule,
    classes: List<SchoolClass>,
    onEdit: () -> Unit,
    onDuplicateToDay: (Long) -> Unit,
    onJournal: () -> Unit,
    onJumpAttendance: (classId: String) -> Unit,
) {
    val accent = classAccentColor(slot.colorIndex)
    val targetClassId = slot.classId.ifBlank { classes.firstOrNull { it.name == slot.className }?.id.orEmpty() }
    var showCopyMenu by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(56.dp)) {
                    Text(
                        slot.startTime,
                        style = MaterialTheme.typography.titleSmall.merge(MonoNumberStyle),
                        fontWeight = FontWeight.Bold,
                        color = accent,
                    )
                    Text(
                        slot.endTime,
                        style = MaterialTheme.typography.labelSmall.merge(MonoNumberStyle),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (slot.periodLabel.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        StatusPill(
                            text = slot.periodLabel,
                            textColor = accent,
                            containerColor = accent.copy(alpha = 0.14f),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(58.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accent)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(slot.subject, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = listOfNotNull("Kelas ${slot.className}", slot.room.takeIf { it.isNotBlank() }).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (slot.topic.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.MenuBook, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                            Text(slot.topic, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                }
                Box {
                    IconButton(onClick = { showCopyMenu = true }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin Jadwal", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = showCopyMenu, onDismissRequest = { showCopyMenu = false }) {
                        (1..6).forEach { day ->
                            DropdownMenuItem(
                                text = { Text("Salin ke ${DateUtilsId.dayName(day)}") },
                                onClick = {
                                    showCopyMenu = false
                                    onDuplicateToDay(day.toLong())
                                },
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (targetClassId.isNotBlank()) {
                    TextButton(
                        onClick = { onJumpAttendance(targetClassId) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.FactCheck, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Absensi")
                    }
                }
                TextButton(
                    onClick = onJournal,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.EditNote, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Catat Jurnal")
                }
            }
        }
    }
}
