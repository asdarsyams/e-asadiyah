package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Assessment
import com.example.data.AssessmentCategory
import com.example.data.AssessmentDomain
import com.example.data.CurriculumDoc
import com.example.data.CurriculumDocType
import com.example.data.DateUtilsId
import com.example.data.JournalStatus
import com.example.data.SchoolClass
import com.example.data.TeachingJournal
import com.example.data.TeachingSchedule
import com.example.ui.viewmodel.AiOutputState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleFormSheet(
    existing: TeachingSchedule?,
    classes: List<SchoolClass>,
    defaultDay: Int,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedClassId by remember { mutableStateOf(existing?.classId.orEmpty()) }
    var className by remember { mutableStateOf(existing?.className.orEmpty()) }
    var subject by remember { mutableStateOf(existing?.subject.orEmpty()) }
    var dayOfWeek by remember { mutableIntStateOf((existing?.dayOfWeek?.toInt() ?: defaultDay).coerceIn(1, 7)) }
    var periodLabel by remember { mutableStateOf(existing?.periodLabel.orEmpty()) }
    var startTime by remember { mutableStateOf(existing?.startTime ?: "07:30") }
    var endTime by remember { mutableStateOf(existing?.endTime ?: "09:00") }
    var room by remember { mutableStateOf(existing?.room.orEmpty()) }
    var topic by remember { mutableStateOf(existing?.topic.orEmpty()) }
    var colorIndex by remember { mutableLongStateOf(existing?.colorIndex ?: 0L) }
    var showError by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (existing == null) "Tambah Jadwal Mengajar" else "Ubah Jadwal",
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (existing != null && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hapus")
                    }
                }
            }

            if (classes.isNotEmpty()) {
                Text("Pilih Kelas Terdaftar (Opsional)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    classes.forEach { cls ->
                        FilterChip(
                            selected = selectedClassId == cls.id,
                            onClick = {
                                selectedClassId = cls.id
                                className = cls.name
                                subject = cls.subject
                                if (room.isBlank()) room = cls.room
                                colorIndex = cls.colorIndex
                                showError = false
                            },
                            label = { Text("${cls.name} • ${cls.subject}") },
                        )
                    }
                }
            }

            Text("Hari Mengajar", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                (1..6).forEach { day ->
                    FilterChip(
                        selected = dayOfWeek == day,
                        onClick = { dayOfWeek = day },
                        label = { Text(DateUtilsId.dayShort(day)) },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = className,
                    onValueChange = { className = it; showError = false },
                    label = { Text("Kelas *") },
                    placeholder = { Text("VII-A") },
                    isError = showError && className.isBlank(),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f),
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it; showError = false },
                    label = { Text("Mata Pelajaran *") },
                    placeholder = { Text("Matematika") },
                    isError = showError && subject.isBlank(),
                    singleLine = true,
                    modifier = Modifier.weight(1.2f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = startTime,
                    onValueChange = { if (it.length <= 5) startTime = it },
                    label = { Text("Mulai (HH:mm)") },
                    placeholder = { Text("07:30") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = endTime,
                    onValueChange = { if (it.length <= 5) endTime = it },
                    label = { Text("Selesai (HH:mm)") },
                    placeholder = { Text("09:00") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            // Quick time presets
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("07:00" to "08:30", "08:30" to "10:00", "10:15" to "11:45", "13:00" to "14:30").forEach { (s, e) ->
                    FilterChip(
                        selected = startTime == s && endTime == e,
                        onClick = { startTime = s; endTime = e },
                        label = { Text("$s–$e") },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = periodLabel,
                    onValueChange = { periodLabel = it },
                    label = { Text("Jam Ke-") },
                    placeholder = { Text("Jam 1–2") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Ruang") },
                    placeholder = { Text("R. 101") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                label = { Text("Materi / Catatan KD (Opsional)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            if (showError) {
                Text("Kelas dan mata pelajaran wajib diisi.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    if (className.isBlank() || subject.isBlank()) {
                        showError = true
                    } else {
                        onSave(
                            selectedClassId,
                            className,
                            subject,
                            dayOfWeek.toLong(),
                            periodLabel,
                            startTime,
                            endTime,
                            room,
                            topic,
                            colorIndex,
                        )
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Text(if (isSaving) "Menyimpan..." else "Simpan Jadwal")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalFormSheet(
    schedule: TeachingSchedule?,
    existing: TeachingJournal?,
    defaultDateKey: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        scheduleId: String,
        classId: String,
        className: String,
        subject: String,
        dateKey: String,
        topic: String,
        summary: String,
        status: JournalStatus,
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var className by remember { mutableStateOf(existing?.className ?: schedule?.className.orEmpty()) }
    var subject by remember { mutableStateOf(existing?.subject ?: schedule?.subject.orEmpty()) }
    var dateKey by remember { mutableStateOf(existing?.dateKey ?: defaultDateKey) }
    var topic by remember { mutableStateOf(existing?.topic ?: schedule?.topic.orEmpty()) }
    var summary by remember { mutableStateOf(existing?.summary.orEmpty()) }
    var status by remember { mutableStateOf(JournalStatus.fromRaw(existing?.status)) }
    var showError by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (existing == null) "Catat Jurnal Mengajar" else "Ubah Jurnal Mengajar",
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (existing != null && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hapus")
                    }
                }
            }

            if (schedule != null) {
                StatusPill(
                    text = "${schedule.className} • ${schedule.subject} (${schedule.startTime}–${schedule.endTime})",
                    textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = className,
                        onValueChange = { className = it },
                        label = { Text("Kelas") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f),
                    )
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Mapel") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f),
                    )
                }
            }

            OutlinedTextField(
                value = dateKey,
                onValueChange = { if (it.length <= 10) dateKey = it },
                label = { Text("Tanggal (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it; showError = false },
                label = { Text("Materi / Topik Pembelajaran *") },
                isError = showError && topic.isBlank(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = summary,
                onValueChange = { summary = it },
                label = { Text("Catatan Kejadian / Refleksi Kelas") },
                placeholder = { Text("mis. Diskusi berjalan aktif, 2 siswa butuh pendampingan...") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )

            Text("Status Pertemuan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                JournalStatus.entries.forEachIndexed { idx, st ->
                    SegmentedButton(
                        selected = status == st,
                        onClick = { status = st },
                        shape = SegmentedButtonDefaults.itemShape(idx, JournalStatus.entries.size),
                    ) { Text(st.label, maxLines = 1) }
                }
            }

            if (showError) {
                Text("Topik pembelajaran wajib diisi.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    if (topic.isBlank()) {
                        showError = true
                    } else {
                        onSave(
                            existing?.scheduleId ?: schedule?.id.orEmpty(),
                            existing?.classId ?: schedule?.classId.orEmpty(),
                            className.ifBlank { "-" },
                            subject.ifBlank { "-" },
                            dateKey,
                            topic,
                            summary,
                            status,
                        )
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Text(if (isSaving) "Menyimpan..." else "Simpan Jurnal")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssessmentFormSheet(
    existing: Assessment?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, domain: AssessmentDomain, category: AssessmentCategory, dateKey: String, maxScore: Double, weight: Double, description: String) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var domain by remember { mutableStateOf(AssessmentDomain.fromRaw(existing?.domain)) }
    var category by remember { mutableStateOf(AssessmentCategory.fromRaw(existing?.category)) }
    var dateKey by remember { mutableStateOf(existing?.dateKey ?: DateUtilsId.todayKey()) }
    var maxScoreText by remember { mutableStateOf((existing?.maxScore?.toInt() ?: 100).toString()) }
    var weightText by remember { mutableStateOf((existing?.weight?.toInt() ?: 20).toString()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var showError by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (existing == null) "Buat Penilaian Baru" else "Ubah Penilaian",
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (existing != null && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hapus")
                    }
                }
            }

            Text("Ranah Penilaian", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                AssessmentDomain.entries.forEachIndexed { idx, dom ->
                    SegmentedButton(
                        selected = domain == dom,
                        onClick = {
                            domain = dom
                            if (existing == null) {
                                when (dom) {
                                    AssessmentDomain.SIKAP -> {
                                        category = AssessmentCategory.SIKAP
                                        weightText = "0"
                                    }
                                    AssessmentDomain.PSIKOMOTORIK -> {
                                        category = AssessmentCategory.PROYEK
                                        if (weightText == "0") weightText = "15"
                                    }
                                    AssessmentDomain.KOGNITIF -> {
                                        if (category == AssessmentCategory.SIKAP || category == AssessmentCategory.PROYEK) {
                                            category = AssessmentCategory.TUGAS
                                        }
                                        if (weightText == "0") weightText = "20"
                                    }
                                }
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(idx, AssessmentDomain.entries.size),
                    ) { Text(dom.label, maxLines = 1) }
                }
            }
            if (domain == AssessmentDomain.SIKAP) {
                Surface(
                    color = domainBgColor(AssessmentDomain.SIKAP),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Input skor angka 0–100. Aplikasi otomatis mengonversi ke predikat huruf: A (≥90 Sangat Baik), B (≥80 Baik), C (≥70 Cukup), D (<70 Perlu Bimbingan).",
                        style = MaterialTheme.typography.bodySmall,
                        color = domainAccentColor(AssessmentDomain.SIKAP),
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; showError = false },
                label = { Text("Judul Penilaian *") },
                placeholder = {
                    Text(
                        when (domain) {
                            AssessmentDomain.SIKAP -> "mis. Observasi Disiplin & Kerja Sama"
                            AssessmentDomain.PSIKOMOTORIK -> "mis. Praktik Presentasi / Proyek"
                            AssessmentDomain.KOGNITIF -> "mis. Tugas 1 Aljabar, UH Bab 2"
                        }
                    )
                },
                isError = showError && title.isBlank(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text("Kategori", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AssessmentCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = maxScoreText,
                    onValueChange = { maxScoreText = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("Skor Maks") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Bobot (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            OutlinedTextField(
                value = dateKey,
                onValueChange = { if (it.length <= 10) dateKey = it },
                label = { Text("Tanggal (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Indikator / Deskripsi") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            if (showError) {
                Text("Judul penilaian wajib diisi.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    if (title.isBlank()) {
                        showError = true
                    } else {
                        onSave(
                            title,
                            domain,
                            category,
                            dateKey,
                            maxScoreText.toDoubleOrNull()?.coerceIn(1.0, 1000.0) ?: 100.0,
                            weightText.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 20.0,
                            description,
                        )
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Text(if (isSaving) "Menyimpan..." else "Simpan Penilaian")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurriculumDocFormSheet(
    existing: CurriculumDoc?,
    defaultDocType: CurriculumDocType,
    defaultSubject: String,
    defaultSemester: String,
    aiDraftState: AiOutputState,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onGenerateWithGemini: (
        docType: CurriculumDocType,
        subject: String,
        gradeLevel: String,
        topic: String,
        duration: String,
        onAccumulated: (String) -> Unit,
    ) -> Unit,
    onSave: (
        docType: CurriculumDocType,
        title: String,
        subject: String,
        gradeLevel: String,
        semester: String,
        duration: String,
        content: String,
        source: String,
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var docType by remember { mutableStateOf(existing?.let { CurriculumDocType.fromRaw(it.docType) } ?: defaultDocType) }
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var subject by remember { mutableStateOf(existing?.subject?.ifBlank { defaultSubject } ?: defaultSubject) }
    var gradeLevel by remember { mutableStateOf(existing?.gradeLevel.orEmpty().ifBlank { "Kelas VII / Fase D" }) }
    var semester by remember { mutableStateOf(existing?.semester ?: defaultSemester) }
    var duration by remember { mutableStateOf(existing?.duration.orEmpty()) }
    var content by remember { mutableStateOf(existing?.content.orEmpty()) }
    var source by remember { mutableStateOf(existing?.source ?: "MANUAL") }
    var showError by remember { mutableStateOf(false) }

    val isGenerating = aiDraftState is AiOutputState.Loading || aiDraftState is AiOutputState.Streaming

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (existing == null) "Tambah Perangkat Ajar" else "Ubah Perangkat Ajar",
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (existing != null && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hapus")
                    }
                }
            }

            Text("Jenis Dokumen", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CurriculumDocType.entries.forEach { type ->
                    FilterChip(
                        selected = docType == type,
                        onClick = { docType = type },
                        label = { Text(type.shortLabel) },
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; showError = false },
                label = { Text("Judul / Topik Utama *") },
                placeholder = { Text("mis. Sistem Pencernaan Manusia") },
                isError = showError && title.isBlank(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it; showError = false },
                    label = { Text("Mata Pelajaran *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = gradeLevel,
                    onValueChange = { gradeLevel = it },
                    label = { Text("Kelas / Fase") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it },
                    label = { Text("Alokasi Waktu") },
                    placeholder = { Text("2 x 40 menit") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("Semester", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Ganjil", "Genap").forEach { sem ->
                            FilterChip(selected = semester == sem, onClick = { semester = sem }, label = { Text(sem) })
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    if (title.isBlank()) {
                        showError = true
                    } else {
                        source = "GEMINI"
                        onGenerateWithGemini(docType, subject, gradeLevel, title, duration) { generated ->
                            content = generated
                        }
                    }
                },
                enabled = !isGenerating,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Gemini sedang menyusun ${docType.shortLabel}...")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Susun Otomatis dengan Gemini AI")
                }
            }

            if (aiDraftState is AiOutputState.Error) {
                Text(
                    text = aiDraftState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Isi ${docType.label}") },
                placeholder = { Text("Tulis manual atau klik tombol Gemini AI di atas...") },
                minLines = 6,
                maxLines = 14,
                modifier = Modifier.fillMaxWidth(),
            )

            if (showError) {
                Text("Judul dan mata pelajaran wajib diisi.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                onClick = {
                    if (title.isBlank() || subject.isBlank()) {
                        showError = true
                    } else {
                        onSave(docType, title, subject, gradeLevel, semester, duration, content, source)
                    }
                },
                enabled = !isSaving && !isGenerating,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Text(if (isSaving) "Menyimpan..." else "Simpan ${docType.shortLabel}")
            }
        }
    }
}
