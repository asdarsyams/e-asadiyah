package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.INDONESIAN_SUBJECTS
import com.example.data.SchoolClass
import com.example.data.Student
import com.example.data.TeacherProfile
import com.example.ui.theme.ClassAccentColors
import com.example.ui.theme.ThemePreference
import com.example.util.PhotoUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassFormSheet(
    existing: SchoolClass?,
    defaultKkm: Long,
    defaultAcademicYear: String,
    defaultSemester: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, subject: String, room: String, academicYear: String, semester: String, kkm: Long, colorIndex: Long) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var subject by remember { mutableStateOf(existing?.subject.orEmpty()) }
    var room by remember { mutableStateOf(existing?.room.orEmpty()) }
    var academicYear by remember { mutableStateOf(existing?.academicYear?.ifBlank { defaultAcademicYear } ?: defaultAcademicYear) }
    var semester by remember { mutableStateOf(existing?.semester ?: defaultSemester) }
    var kkmText by remember { mutableStateOf((existing?.kkm ?: defaultKkm).toString()) }
    var colorIndex by remember { mutableLongStateOf(existing?.colorIndex ?: 0L) }
    var showError by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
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
                    text = if (existing == null) "Tambah Kelas Baru" else "Ubah Kelas",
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

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; showError = false },
                label = { Text("Nama Kelas *") },
                placeholder = { Text("mis. VII-A, X MIPA 1") },
                isError = showError && name.isBlank(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it; showError = false },
                label = { Text("Mata Pelajaran *") },
                placeholder = { Text("mis. Matematika, Bahasa Indonesia") },
                isError = showError && subject.isBlank(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Ruang") },
                    placeholder = { Text("R. 101") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = kkmText,
                    onValueChange = { if (it.length <= 3) kkmText = it.filter { c -> c.isDigit() } },
                    label = { Text("KKM / KKTP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.75f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = academicYear,
                    onValueChange = { academicYear = it },
                    label = { Text("Tahun Ajaran") },
                    placeholder = { Text("2026/2027") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Semester",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Ganjil", "Genap").forEach { sem ->
                            FilterChip(
                                selected = semester == sem,
                                onClick = { semester = sem },
                                label = { Text(sem) },
                            )
                        }
                    }
                }
            }

            Text(
                text = "Warna Label Kelas",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ClassAccentColors.forEachIndexed { idx, color ->
                    val selected = colorIndex.toInt() == idx
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { colorIndex = idx.toLong() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            if (showError) {
                Text(
                    text = "Mohon lengkapi nama kelas dan mata pelajaran.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = {
                    if (name.isBlank() || subject.isBlank()) {
                        showError = true
                    } else {
                        val kkm = kkmText.toLongOrNull()?.coerceIn(0L, 100L) ?: 75L
                        onSave(name, subject, room, academicYear, semester, kkm, colorIndex)
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(if (isSaving) "Menyimpan..." else if (existing == null) "Simpan Kelas" else "Perbarui Kelas")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentFormSheet(
    existing: Student?,
    defaultAbsen: Long,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (absenNumber: Long, nis: String, fullName: String, gender: String, parentContact: String, notes: String) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var absenText by remember { mutableStateOf((existing?.absenNumber ?: defaultAbsen).toString()) }
    var nis by remember { mutableStateOf(existing?.nis.orEmpty()) }
    var fullName by remember { mutableStateOf(existing?.fullName.orEmpty()) }
    var gender by remember { mutableStateOf(existing?.gender ?: "L") }
    var parentContact by remember { mutableStateOf(existing?.parentContact.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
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
                    text = if (existing == null) "Tambah Siswa" else "Ubah Data Siswa",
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

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; showError = false },
                label = { Text("Nama Lengkap Siswa *") },
                isError = showError && fullName.isBlank(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = absenText,
                    onValueChange = { if (it.length <= 3) absenText = it.filter { c -> c.isDigit() } },
                    label = { Text("No. Absen") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.65f),
                )
                OutlinedTextField(
                    value = nis,
                    onValueChange = { nis = it },
                    label = { Text("NIS / NISN") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "Jenis Kelamin",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = gender == "L",
                    onClick = { gender = "L" },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text("Laki-laki (L)") }
                SegmentedButton(
                    selected = gender == "P",
                    onClick = { gender = "P" },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text("Perempuan (P)") }
            }

            OutlinedTextField(
                value = parentContact,
                onValueChange = { parentContact = it },
                label = { Text("No. HP Orang Tua / Wali") },
                placeholder = { Text("opsional") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Catatan Khusus") },
                placeholder = { Text("opsional, mis. perhatian belajar") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            if (showError) {
                Text(
                    text = "Nama lengkap siswa wajib diisi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = {
                    if (fullName.isBlank()) {
                        showError = true
                    } else {
                        val absen = absenText.toLongOrNull()?.coerceIn(1L, 200L) ?: 1L
                        onSave(absen, nis, fullName, gender, parentContact, notes)
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Text(if (isSaving) "Menyimpan..." else "Simpan Siswa")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkStudentsSheet(
    className: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (rawLines: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by remember { mutableStateOf("") }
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
            Text("Tambah Banyak Siswa ($className)", style = MaterialTheme.typography.headlineSmall)
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(
                    text = "Satu baris per siswa. Format yang didukung:\n• Nama Lengkap\n• NIS, Nama Lengkap\n• NIS, Nama Lengkap, P/L",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp),
                )
            }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it; showError = false },
                label = { Text("Daftar Siswa") },
                placeholder = { Text("26001, Ahmad Fauzi, L\n26002, Siti Rahma, P") },
                minLines = 6,
                maxLines = 10,
                isError = showError && text.isBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    if (text.isBlank()) showError = true else onSave(text)
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Text(if (isSaving) "Menambahkan..." else "Tambahkan Semua Siswa")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsSheet(
    profile: TeacherProfile?,
    fallbackName: String,
    userEmail: String,
    themePreference: ThemePreference,
    isSaving: Boolean,
    onThemeChange: (ThemePreference) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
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
        wTugas: Long,
        wUh: Long,
        wUts: Long,
        wUas: Long,
        wProyek: Long,
    ) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var fullName by remember { mutableStateOf(profile?.fullName?.ifBlank { fallbackName } ?: fallbackName) }
    var nip by remember { mutableStateOf(profile?.nip.orEmpty()) }
    var nuptk by remember { mutableStateOf(profile?.nuptk.orEmpty()) }
    var schoolName by remember { mutableStateOf(profile?.schoolName.orEmpty()) }
    var phone by remember { mutableStateOf(profile?.phone.orEmpty()) }
    var bio by remember { mutableStateOf(profile?.bio.orEmpty()) }
    var photoBase64 by remember { mutableStateOf(profile?.photoBase64.orEmpty()) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var homeroomTeacher by remember { mutableStateOf(profile?.homeroomTeacher ?: false) }
    var homeroomClassName by remember { mutableStateOf(profile?.homeroomClassName.orEmpty()) }
    var selectedSubjects by remember { mutableStateOf(profile?.taughtSubjects?.toSet() ?: emptySet()) }
    var customSubject by remember { mutableStateOf("") }

    var academicYear by remember { mutableStateOf(profile?.academicYear ?: "2026/2027") }
    var semester by remember { mutableStateOf(profile?.semester ?: "Ganjil") }
    var kkmText by remember { mutableStateOf((profile?.defaultKkm ?: 75L).toString()) }
    var wTugas by remember { mutableStateOf((profile?.weightTugas ?: 20L).toString()) }
    var wUh by remember { mutableStateOf((profile?.weightUh ?: 20L).toString()) }
    var wUts by remember { mutableStateOf((profile?.weightUts ?: 25L).toString()) }
    var wUas by remember { mutableStateOf((profile?.weightUas ?: 25L).toString()) }
    var wProyek by remember { mutableStateOf((profile?.weightProyek ?: 10L).toString()) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = PhotoUtils.encodeUriToBase64(context, uri)
                if (encoded != null) {
                    photoBase64 = encoded
                    photoError = null
                } else {
                    photoError = "Ukuran foto terlalu besar atau format tidak didukung. Pilih gambar lain."
                }
            }
        }
    }

    val allSubjectsPool = remember(selectedSubjects) {
        (INDONESIAN_SUBJECTS + selectedSubjects).distinct()
    }
    val totalWeight = (wTugas.toIntOrNull() ?: 0) + (wUh.toIntOrNull() ?: 0) +
        (wUts.toIntOrNull() ?: 0) + (wUas.toIntOrNull() ?: 0) + (wProyek.toIntOrNull() ?: 0)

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
            Text("Profil Guru & Pengaturan", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = userEmail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Photo picker card
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    TeacherAvatar(
                        name = fullName.ifBlank { fallbackName },
                        photoBase64 = photoBase64,
                        size = 68.dp,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Foto Profil Guru",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (photoBase64.isBlank()) "Pilih Foto" else "Ganti")
                            }
                            if (photoBase64.isNotBlank()) {
                                TextButton(
                                    onClick = { photoBase64 = "" },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                ) {
                                    Text("Hapus")
                                }
                            }
                        }
                        if (!photoError.isNullOrBlank()) {
                            Text(
                                text = photoError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Nama Lengkap & Gelar") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = nip,
                    onValueChange = { nip = it },
                    label = { Text("NIP") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = nuptk,
                    onValueChange = { nuptk = it },
                    label = { Text("NUPTK") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = schoolName,
                onValueChange = { schoolName = it },
                label = { Text("Nama Sekolah / Instansi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("No. HP / WhatsApp") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(300) },
                label = { Text("Bio / Catatan Singkat Guru") },
                placeholder = { Text("mis. Koordinator Literasi / Wali Kelas VII-A") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            // Wali Kelas & Multi/All Subject Selector
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Guru Wali Kelas",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "Aktifkan untuk memilih beberapa atau semua mata pelajaran yang diampu",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Switch(
                            checked = homeroomTeacher,
                            onCheckedChange = { homeroomTeacher = it },
                        )
                    }
                    if (homeroomTeacher) {
                        OutlinedTextField(
                            value = homeroomClassName,
                            onValueChange = { homeroomClassName = it },
                            label = { Text("Kelas Binaan (Wali Kelas)") },
                            placeholder = { Text("mis. VII-A atau 5 SD") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Mapel yang Diampu (${selectedSubjects.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { selectedSubjects = allSubjectsPool.toSet() }) {
                        Icon(Icons.Rounded.SelectAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pilih Semua")
                    }
                    if (selectedSubjects.isNotEmpty()) {
                        TextButton(onClick = { selectedSubjects = emptySet() }) {
                            Text("Reset")
                        }
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                allSubjectsPool.forEach { subj ->
                    val active = subj in selectedSubjects
                    FilterChip(
                        selected = active,
                        onClick = {
                            selectedSubjects = if (active) selectedSubjects - subj else selectedSubjects + subj
                        },
                        label = { Text(subj, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = customSubject,
                    onValueChange = { customSubject = it },
                    label = { Text("Tambah mapel lain") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        val trimmed = customSubject.trim()
                        if (trimmed.isNotEmpty() && selectedSubjects.size < 35) {
                            selectedSubjects = selectedSubjects + trimmed
                            customSubject = ""
                        }
                    },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Tambah mata pelajaran")
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = academicYear,
                    onValueChange = { academicYear = it },
                    label = { Text("Tahun Ajaran") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = kkmText,
                    onValueChange = { if (it.length <= 3) kkmText = it.filter { c -> c.isDigit() } },
                    label = { Text("KKM Default") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.75f),
                )
            }
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = semester == "Ganjil",
                    onClick = { semester = "Ganjil" },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text("Semester Ganjil") }
                SegmentedButton(
                    selected = semester == "Genap",
                    onClick = { semester = "Genap" },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text("Semester Genap") }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Bobot Nilai Akhir (%)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                StatusPill(
                    text = "Total: $totalWeight%",
                    textColor = if (totalWeight == 100) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                    containerColor = if (totalWeight == 100) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                WeightField("Tugas", wTugas, { wTugas = it }, Modifier.weight(1f))
                WeightField("UH", wUh, { wUh = it }, Modifier.weight(1f))
                WeightField("UTS", wUts, { wUts = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                WeightField("UAS", wUas, { wUas = it }, Modifier.weight(1f))
                WeightField("Proyek", wProyek, { wProyek = it }, Modifier.weight(1f))
                Spacer(Modifier.weight(1f))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("Tema Tampilan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ThemePreference.entries.forEachIndexed { idx, pref ->
                    SegmentedButton(
                        selected = themePreference == pref,
                        onClick = { onThemeChange(pref) },
                        shape = SegmentedButtonDefaults.itemShape(idx, ThemePreference.entries.size),
                    ) { Text(pref.label, maxLines = 1) }
                }
            }

            Button(
                onClick = {
                    onSave(
                        fullName.ifBlank { fallbackName },
                        nip,
                        nuptk,
                        schoolName,
                        phone,
                        bio,
                        photoBase64,
                        homeroomTeacher,
                        homeroomClassName,
                        selectedSubjects.toList(),
                        academicYear,
                        semester,
                        kkmText.toLongOrNull()?.coerceIn(0L, 100L) ?: 75L,
                        wTugas.toLongOrNull()?.coerceIn(0L, 100L) ?: 20L,
                        wUh.toLongOrNull()?.coerceIn(0L, 100L) ?: 20L,
                        wUts.toLongOrNull()?.coerceIn(0L, 100L) ?: 25L,
                        wUas.toLongOrNull()?.coerceIn(0L, 100L) ?: 25L,
                        wProyek.toLongOrNull()?.coerceIn(0L, 100L) ?: 10L,
                    )
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Text(if (isSaving) "Menyimpan..." else "Simpan Profil & Pengaturan")
            }

            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Keluar dari Akun Google")
            }
        }
    }
}

@Composable
fun DuplicateClassDialog(
    sourceClass: SchoolClass,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (newName: String, copyStudents: Boolean, copyAssessments: Boolean) -> Unit,
) {
    var newName by remember { mutableStateOf("${sourceClass.name} (Salinan)") }
    var copyStudents by remember { mutableStateOf(true) }
    var copyAssessments by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
        title = { Text("Salin Kelas \"${sourceClass.name}\"") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Buat kelas baru dengan mapel, KKM, dan pengaturan yang sama. Anda bisa memilih bagian mana yang ikut disalin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nama Kelas Baru *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { copyStudents = !copyStudents },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = copyStudents, onCheckedChange = { copyStudents = it })
                    Spacer(Modifier.width(4.dp))
                    Text("Salin daftar siswa", style = MaterialTheme.typography.bodyMedium)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { copyAssessments = !copyAssessments },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = copyAssessments, onCheckedChange = { copyAssessments = it })
                    Spacer(Modifier.width(4.dp))
                    Text("Salin format penilaian (skor direset 0)", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (newName.isNotBlank()) onConfirm(newName.trim(), copyStudents, copyAssessments) },
                enabled = !isSaving && newName.isNotBlank(),
            ) {
                Text(if (isSaving) "Menyalin..." else "Salin Kelas")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    )
}

@Composable
private fun WeightField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= 3) onValueChange(it.filter { c -> c.isDigit() }) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier,
    )
}
