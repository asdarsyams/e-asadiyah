package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AssessmentDomain
import com.example.data.CurriculumDoc
import com.example.data.CurriculumDocType
import com.example.data.QuestionBank
import com.example.data.TeacherProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateBanner
import com.example.ui.components.LoadingStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.copyToClipboard
import com.example.ui.components.domainAccentColor
import com.example.ui.components.domainBgColor
import com.example.ui.components.sharePlainText
import com.example.ui.viewmodel.AiOutputState
import com.example.ui.viewmodel.GeneratedQuizResult
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurriculumAiScreen(
    initialTab: Int,
    profile: TeacherProfile?,
    curriculumDocsState: UiState<List<CurriculumDoc>>,
    questionBanksState: UiState<List<QuestionBank>>,
    aiOutputState: AiOutputState,
    generatedQuizState: UiState<GeneratedQuizResult?>,
    isSaving: Boolean,
    onBack: () -> Unit,
    onAddDoc: (CurriculumDocType) -> Unit,
    onEditDoc: (CurriculumDoc) -> Unit,
    onDuplicateDoc: (CurriculumDoc) -> Unit,
    onDeleteDoc: (CurriculumDoc) -> Unit,
    onAskGemini: (String) -> Unit,
    onClearAiOutput: () -> Unit,
    onSaveAiOutputAsDoc: (docType: CurriculumDocType, title: String, subject: String, content: String) -> Unit,
    onGenerateQuiz: (
        subject: String,
        gradeLevel: String,
        topic: String,
        questionType: String,
        difficulty: String,
        count: Int,
        domain: AssessmentDomain,
    ) -> Unit,
    onSaveQuizToBank: (GeneratedQuizResult) -> Unit,
    onDeleteQuestionBank: (QuestionBank) -> Unit,
) {
    BackHandler { onBack() }

    var activeSubTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val defaultSubject = profile?.taughtSubjects?.firstOrNull().orEmpty().ifBlank { "Matematika" }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Perangkat & Gemini AI",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
        floatingActionButton = {
            if (activeSubTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = { onAddDoc(CurriculumDocType.MODUL_AJAR) },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Tambah Perangkat") },
                    modifier = Modifier.testTag("add_curriculum_fab"),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 840.dp),
        ) {
            PrimaryTabRow(
                selectedTabIndex = activeSubTab,
                containerColor = MaterialTheme.colorScheme.background,
            ) {
                Tab(
                    selected = activeSubTab == 0,
                    onClick = { activeSubTab = 0 },
                    text = { Text("Modul & CP", fontWeight = FontWeight.SemiBold, maxLines = 1) },
                )
                Tab(
                    selected = activeSubTab == 1,
                    onClick = { activeSubTab = 1 },
                    text = { Text("Bank Soal", fontWeight = FontWeight.SemiBold, maxLines = 1) },
                )
                Tab(
                    selected = activeSubTab == 2,
                    onClick = { activeSubTab = 2 },
                    text = { Text("Tanya Gemini", fontWeight = FontWeight.SemiBold, maxLines = 1) },
                )
            }

            when (activeSubTab) {
                0 -> CurriculumDocsTab(
                    docsState = curriculumDocsState,
                    onAddDoc = onAddDoc,
                    onEditDoc = onEditDoc,
                    onDuplicateDoc = onDuplicateDoc,
                    onDeleteDoc = onDeleteDoc,
                )
                1 -> QuestionBankTab(
                    defaultSubject = defaultSubject,
                    questionBanksState = questionBanksState,
                    generatedQuizState = generatedQuizState,
                    isSaving = isSaving,
                    onGenerateQuiz = onGenerateQuiz,
                    onSaveQuizToBank = onSaveQuizToBank,
                    onDeleteQuestionBank = onDeleteQuestionBank,
                )
                2 -> AskGeminiTab(
                    defaultSubject = defaultSubject,
                    aiOutputState = aiOutputState,
                    isSaving = isSaving,
                    onAskGemini = onAskGemini,
                    onClearAiOutput = onClearAiOutput,
                    onSaveAsDoc = onSaveAiOutputAsDoc,
                )
            }
        }
    }
}

@Composable
private fun CurriculumDocsTab(
    docsState: UiState<List<CurriculumDoc>>,
    onAddDoc: (CurriculumDocType) -> Unit,
    onEditDoc: (CurriculumDoc) -> Unit,
    onDuplicateDoc: (CurriculumDoc) -> Unit,
    onDeleteDoc: (CurriculumDoc) -> Unit,
) {
    val context = LocalContext.current
    var filterType by remember { mutableStateOf<CurriculumDocType?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = filterType == null,
                onClick = { filterType = null },
                label = { Text("Semua") },
            )
            CurriculumDocType.entries.forEach { type ->
                FilterChip(
                    selected = filterType == type,
                    onClick = { filterType = type },
                    label = { Text(type.shortLabel) },
                )
            }
        }

        when (docsState) {
            is UiState.Loading -> LoadingStateView("Memuat perangkat ajar...")
            is UiState.Error -> ErrorStateBanner(docsState.message)
            is UiState.Success -> {
                val filtered = remember(docsState.data, filterType) {
                    if (filterType == null) docsState.data
                    else docsState.data.filter { CurriculumDocType.fromRaw(it.docType) == filterType }
                }
                if (filtered.isEmpty()) {
                    EmptyStateView(
                        title = if (filterType == null) "Belum Ada Perangkat Ajar" else "Belum Ada ${filterType!!.shortLabel}",
                        description = "Simpan Materi, CP, TP, ATP, dan Modul Ajar di sini. Gunakan Gemini AI di formulir untuk menyusun otomatis.",
                        actionLabel = "Buat ${filterType?.shortLabel ?: "Modul Ajar"}",
                        onAction = { onAddDoc(filterType ?: CurriculumDocType.MODUL_AJAR) },
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp, top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(filtered, key = { it.id }) { doc ->
                            val type = CurriculumDocType.fromRaw(doc.docType)
                            var expanded by remember(doc.id) { mutableStateOf(false) }
                            val fullText = remember(doc) {
                                "${type.label}: ${doc.title}\nMapel: ${doc.subject} | ${doc.gradeLevel} | Semester ${doc.semester}\n\n${doc.content}"
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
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
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            StatusPill(
                                                text = type.shortLabel,
                                                textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            )
                                            if (doc.source == "GEMINI") {
                                                StatusPill(
                                                    text = "Gemini",
                                                    textColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                )
                                            }
                                        }
                                        Row {
                                            IconButton(onClick = { onDuplicateDoc(doc) }, modifier = Modifier.size(48.dp)) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplikat dokumen", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { onEditDoc(doc) }, modifier = Modifier.size(48.dp)) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Ubah dokumen", modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { onDeleteDoc(doc) }, modifier = Modifier.size(48.dp)) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Hapus dokumen",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = doc.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            doc.subject,
                                            doc.gradeLevel.takeIf { it.isNotBlank() },
                                            "Sem. ${doc.semester}",
                                            doc.duration.takeIf { it.isNotBlank() },
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )

                                    if (doc.content.isNotBlank()) {
                                        SelectionContainer {
                                            Text(
                                                text = doc.content,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = if (expanded) Int.MAX_VALUE else 4,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (doc.content.length > 180) {
                                            TextButton(onClick = { expanded = !expanded }) {
                                                Text(if (expanded) "Ringkas" else "Baca Lengkap")
                                            }
                                        }
                                        Spacer(Modifier.weight(1f))
                                        TextButton(
                                            onClick = { copyToClipboard(context, doc.title, fullText, "Isi dokumen disalin") },
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Salin Teks")
                                        }
                                        TextButton(
                                            onClick = { sharePlainText(context, doc.title, fullText) },
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Bagikan")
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
}

@Composable
private fun QuestionBankTab(
    defaultSubject: String,
    questionBanksState: UiState<List<QuestionBank>>,
    generatedQuizState: UiState<GeneratedQuizResult?>,
    isSaving: Boolean,
    onGenerateQuiz: (
        subject: String,
        gradeLevel: String,
        topic: String,
        questionType: String,
        difficulty: String,
        count: Int,
        domain: AssessmentDomain,
    ) -> Unit,
    onSaveQuizToBank: (GeneratedQuizResult) -> Unit,
    onDeleteQuestionBank: (QuestionBank) -> Unit,
) {
    val context = LocalContext.current
    var subject by remember { mutableStateOf(defaultSubject) }
    var gradeLevel by remember { mutableStateOf("Kelas VII / Fase D") }
    var topic by remember { mutableStateOf("") }
    var domain by remember { mutableStateOf(AssessmentDomain.KOGNITIF) }
    var questionType by remember { mutableStateOf("Pilihan Ganda") }
    var difficulty by remember { mutableStateOf("Sedang") }
    var countText by remember { mutableStateOf("5") }

    val typeOptions = listOf("Pilihan Ganda", "Esai", "Praktik", "Observasi Sikap")
    val difficultyOptions = listOf("Mudah", "Sedang", "HOTS / Sulit")

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Pembuat Soal Otomatis (Gemini)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Mapel") },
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

                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Materi / Topik Soal *") },
                        placeholder = { Text("mis. Persamaan Linear Satu Variabel") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("quiz_topic_input"),
                    )

                    Text("Ranah Penilaian", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AssessmentDomain.entries.forEachIndexed { idx, dom ->
                            SegmentedButton(
                                selected = domain == dom,
                                onClick = { domain = dom },
                                shape = SegmentedButtonDefaults.itemShape(idx, AssessmentDomain.entries.size),
                            ) { Text(dom.label, maxLines = 1) }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        typeOptions.forEach { t ->
                            FilterChip(selected = questionType == t, onClick = { questionType = t }, label = { Text(t) })
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            difficultyOptions.forEach { d ->
                                FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(d) })
                            }
                        }
                        OutlinedTextField(
                            value = countText,
                            onValueChange = { countText = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Jml") },
                            singleLine = true,
                            modifier = Modifier.width(68.dp),
                        )
                    }

                    Button(
                        onClick = {
                            onGenerateQuiz(
                                subject,
                                gradeLevel,
                                topic,
                                questionType,
                                difficulty,
                                countText.toIntOrNull()?.coerceIn(1, 15) ?: 5,
                                domain,
                            )
                        },
                        enabled = generatedQuizState !is UiState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("generate_quiz_button"),
                    ) {
                        if (generatedQuizState is UiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Membuat soal dengan Gemini...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Buat Soal dengan Gemini")
                        }
                    }
                }
            }
        }

        // Generated preview
        when (generatedQuizState) {
            is UiState.Error -> item { ErrorStateBanner(generatedQuizState.message) }
            is UiState.Success -> {
                val quiz = generatedQuizState.data
                if (quiz != null) {
                    item {
                        val formatted = remember(quiz) { quiz.toFormattedText() }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = quiz.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${quiz.questions.size} soal • ${quiz.questionType} • ${quiz.difficulty}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                SelectionContainer {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        quiz.questions.forEach { q ->
                                            Surface(
                                                color = MaterialTheme.colorScheme.surface,
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Text(
                                                        text = "${q.number}. ${q.question}",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    q.options.forEach { opt ->
                                                        Text(
                                                            text = opt,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.padding(start = 10.dp),
                                                        )
                                                    }
                                                    if (q.answer.isNotBlank()) {
                                                        Text(
                                                            text = "Kunci: ${q.answer}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.primary,
                                                        )
                                                    }
                                                    if (q.explanation.isNotBlank()) {
                                                        Text(
                                                            text = "Pembahasan: ${q.explanation}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { onSaveQuizToBank(quiz) },
                                        enabled = !isSaving,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Simpan Bank")
                                    }
                                    OutlinedButton(
                                        onClick = { copyToClipboard(context, quiz.title, formatted, "Paket soal disalin") },
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Salin")
                                    }
                                    IconButton(
                                        onClick = { sharePlainText(context, quiz.title, formatted) },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Bagikan soal")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            is UiState.Loading -> Unit
        }

        item {
            Text(
                text = "Bank Soal Tersimpan",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        when (questionBanksState) {
            is UiState.Loading -> item { LoadingStateView("Memuat bank soal...") }
            is UiState.Error -> item { ErrorStateBanner(questionBanksState.message) }
            is UiState.Success -> {
                if (questionBanksState.data.isEmpty()) {
                    item {
                        Text(
                            text = "Belum ada soal tersimpan. Buat soal menggunakan generator Gemini di atas lalu simpan ke Bank Soal.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(questionBanksState.data, key = { it.id }) { bank ->
                        val dom = AssessmentDomain.fromRaw(bank.domain)
                        var expanded by remember(bank.id) { mutableStateOf(false) }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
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
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(dom.label, domainAccentColor(dom), domainBgColor(dom))
                                        StatusPill(
                                            "${bank.questionCount} soal",
                                            MaterialTheme.colorScheme.onSecondaryContainer,
                                            MaterialTheme.colorScheme.secondaryContainer,
                                        )
                                    }
                                    IconButton(onClick = { onDeleteQuestionBank(bank) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus bank soal", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                Text(bank.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${bank.subject} • ${bank.gradeLevel} • ${bank.questionType} • ${bank.difficulty}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                SelectionContainer {
                                    Text(
                                        text = bank.contentText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = if (expanded) Int.MAX_VALUE else 4,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { expanded = !expanded }) {
                                        Text(if (expanded) "Ringkas" else "Lihat Semua")
                                    }
                                    Spacer(Modifier.weight(1f))
                                    TextButton(onClick = { copyToClipboard(context, bank.title, bank.contentText, "Bank soal disalin") }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Salin")
                                    }
                                    TextButton(onClick = { sharePlainText(context, bank.title, bank.contentText) }) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Bagikan")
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
private fun AskGeminiTab(
    defaultSubject: String,
    aiOutputState: AiOutputState,
    isSaving: Boolean,
    onAskGemini: (String) -> Unit,
    onClearAiOutput: () -> Unit,
    onSaveAsDoc: (docType: CurriculumDocType, title: String, subject: String, content: String) -> Unit,
) {
    val context = LocalContext.current
    var prompt by remember { mutableStateOf("") }
    var lastTitle by remember { mutableStateOf("Catatan Gemini AI") }
    val quickPrompts = listOf(
        "Cari Materi" to "Carikan ringkasan materi ajar Kurikulum Merdeka tentang ",
        "CP / TP / ATP" to "Buatkan CP, TP, dan ATP Kurikulum Merdeka untuk mata pelajaran $defaultSubject topik ",
        "Modul Ajar" to "Susun Modul Ajar lengkap (tujuan, kegiatan, asesmen, refleksi) untuk $defaultSubject tentang ",
        "Rubrik Sikap" to "Buatkan rubrik penilaian Sikap (skor 0-100 dengan konversi A/B/C/D Sangat Baik s.d. Perlu Bimbingan) untuk pembelajaran ",
        "Rubrik Psikomotorik" to "Buatkan rubrik penilaian Psikomotorik / praktik proyek lengkap dengan rentang skor angka 0-100 untuk ",
        "Ide Remedial" to "Berikan strategi remedial dan pengayaan kreatif bagi siswa yang belum mencapai KKTP pada materi ",
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Asisten Gemini untuk Guru",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Cari materi, susun CP/TP/ATP/Modul Ajar, atau minta rubrik penilaian langsung dari aplikasi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quickPrompts.forEach { (label, template) ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            prompt = template
                            lastTitle = "$label - $defaultSubject"
                        },
                        leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(label) },
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Tulis kebutuhan mengajar Anda...") },
                placeholder = { Text("Contoh: Jelaskan cara mengajar pecahan dengan permainan kelompok untuk kelas 7") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth().testTag("gemini_prompt_input"),
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        if (lastTitle.startsWith("Catatan")) {
                            lastTitle = prompt.trim().take(60).ifBlank { "Catatan Gemini AI" }
                        }
                        onAskGemini(prompt)
                    },
                    enabled = prompt.isNotBlank() && aiOutputState !is AiOutputState.Loading && aiOutputState !is AiOutputState.Streaming,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("ask_gemini_button"),
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Kirim ke Gemini")
                }
                if (aiOutputState !is AiOutputState.Idle) {
                    OutlinedButton(
                        onClick = onClearAiOutput,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("Bersihkan")
                    }
                }
            }
        }

        item {
            when (aiOutputState) {
                is AiOutputState.Idle -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Pilih salah satu tombol cepat di atas atau ketik pertanyaan sendiri. Hasil bisa langsung disimpan ke tab Modul & CP atau disalin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                is AiOutputState.Loading -> {
                    LoadingStateView("Gemini sedang menyiapkan jawaban...")
                }
                is AiOutputState.Error -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ErrorStateBanner(aiOutputState.message)
                        if (prompt.isNotBlank()) {
                            OutlinedButton(onClick = { onAskGemini(prompt) }) {
                                Text("Coba Lagi")
                            }
                        }
                    }
                }
                is AiOutputState.Streaming, is AiOutputState.Success -> {
                    val text = if (aiOutputState is AiOutputState.Streaming) aiOutputState.text else (aiOutputState as AiOutputState.Success).text
                    val isStreaming = aiOutputState is AiOutputState.Streaming
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (isStreaming) "Gemini sedang menulis..." else "Jawaban Gemini",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            SelectionContainer {
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            if (!isStreaming) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            val inferredType = when {
                                                lastTitle.contains("Modul", true) -> CurriculumDocType.MODUL_AJAR
                                                lastTitle.contains("CP", true) -> CurriculumDocType.CP
                                                lastTitle.contains("TP", true) -> CurriculumDocType.TP
                                                lastTitle.contains("ATP", true) -> CurriculumDocType.ATP
                                                else -> CurriculumDocType.MATERI
                                            }
                                            onSaveAsDoc(inferredType, lastTitle, defaultSubject, text)
                                        },
                                        enabled = !isSaving,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Simpan Perangkat")
                                    }
                                    OutlinedButton(
                                        onClick = { copyToClipboard(context, lastTitle, text, "Jawaban Gemini disalin") },
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Salin")
                                    }
                                    IconButton(
                                        onClick = { sharePlainText(context, lastTitle, text) },
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Bagikan jawaban")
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
