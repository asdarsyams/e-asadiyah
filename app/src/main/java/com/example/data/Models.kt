package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

val INDONESIAN_SUBJECTS = listOf(
    "Matematika",
    "Bahasa Indonesia",
    "Bahasa Inggris",
    "IPA",
    "IPS",
    "Pendidikan Pancasila",
    "PAI & Budi Pekerti",
    "PJOK",
    "Seni Budaya",
    "Informatika",
    "Prakarya",
    "Bahasa Daerah",
    "Bimbingan Konseling",
    "IPAS",
    "Fisika",
    "Kimia",
    "Biologi",
    "Ekonomi",
    "Sosiologi",
    "Geografi",
    "Sejarah",
)

@Keep
@IgnoreExtraProperties
data class TeacherProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val nip: String = "",
    val nuptk: String = "",
    val schoolName: String = "",
    val phone: String = "",
    val bio: String = "",
    val photoBase64: String = "",
    val homeroomTeacher: Boolean = false,
    val homeroomClassName: String = "",
    val taughtSubjects: List<String> = emptyList(),
    val academicYear: String = "2026/2027",
    val semester: String = "Ganjil",
    val defaultKkm: Long = 75L,
    val weightTugas: Long = 20L,
    val weightUh: Long = 20L,
    val weightUts: Long = 25L,
    val weightUas: Long = 25L,
    val weightProyek: Long = 10L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SchoolClass(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val subject: String = "",
    val room: String = "",
    val academicYear: String = "2026/2027",
    val semester: String = "Ganjil",
    val kkm: Long = 75L,
    val colorIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val userId: String = "",
    val classId: String = "",
    val absenNumber: Long = 1L,
    val nis: String = "",
    val fullName: String = "",
    val gender: String = "L",
    val parentContact: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TeachingSchedule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val classId: String = "",
    val className: String = "",
    val subject: String = "",
    val dayOfWeek: Long = 1L, // 1=Senin .. 7=Minggu
    val periodLabel: String = "",
    val startTime: String = "07:30",
    val endTime: String = "09:00",
    val room: String = "",
    val topic: String = "",
    val colorIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TeachingJournal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val scheduleId: String = "",
    val classId: String = "",
    val className: String = "",
    val subject: String = "",
    val dateKey: String = "",
    val topic: String = "",
    val summary: String = "",
    val status: String = JournalStatus.SELESAI.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AttendanceSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val classId: String = "",
    val dateKey: String = "",
    val records: Map<String, String> = emptyMap(),
    val notes: Map<String, String> = emptyMap(),
    val topic: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Assessment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val classId: String = "",
    val title: String = "",
    val domain: String = AssessmentDomain.KOGNITIF.name,
    val category: String = AssessmentCategory.TUGAS.name,
    val dateKey: String = "",
    val maxScore: Double = 100.0,
    val weight: Double = 20.0,
    val description: String = "",
    val scores: Map<String, Double> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CurriculumDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val docType: String = CurriculumDocType.MATERI.name,
    val title: String = "",
    val subject: String = "",
    val gradeLevel: String = "",
    val classId: String = "",
    val semester: String = "Ganjil",
    val duration: String = "",
    val content: String = "",
    val source: String = "MANUAL",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class QuestionBank(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "",
    val gradeLevel: String = "",
    val domain: String = AssessmentDomain.KOGNITIF.name,
    val difficulty: String = "Sedang",
    val questionType: String = "Pilihan Ganda",
    val contentText: String = "",
    val questionCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class AttendanceStatus(val code: String, val label: String) {
    HADIR("H", "Hadir"),
    IZIN("I", "Izin"),
    SAKIT("S", "Sakit"),
    ALPHA("A", "Alpha");

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: HADIR
    }
}

enum class JournalStatus(val label: String) {
    SELESAI("Selesai"),
    BERLANGSUNG("Berlangsung"),
    TERTUNDA("Tertunda");

    companion object {
        fun fromRaw(raw: String?): JournalStatus =
            entries.firstOrNull { it.name == raw } ?: SELESAI
    }
}

enum class AssessmentDomain(val label: String, val description: String) {
    KOGNITIF("Kognitif", "Pengetahuan & pemahaman konsep"),
    PSIKOMOTORIK("Psikomotorik", "Keterampilan, praktik & produk"),
    SIKAP("Sikap", "Spiritual, sosial & perilaku");

    companion object {
        fun fromRaw(raw: String?): AssessmentDomain =
            entries.firstOrNull { it.name == raw } ?: KOGNITIF
    }
}

enum class AssessmentCategory(val label: String, val shortLabel: String) {
    TUGAS("Tugas", "Tugas"),
    UH("Ulangan Harian", "UH"),
    UTS("UTS / STS", "UTS"),
    UAS("UAS / SAS", "UAS"),
    PROYEK("Proyek / Praktik", "Proyek"),
    SIKAP("Observasi Sikap", "Sikap");

    companion object {
        fun fromRaw(raw: String?): AssessmentCategory =
            entries.firstOrNull { it.name == raw } ?: TUGAS
    }
}

enum class CurriculumDocType(val label: String, val shortLabel: String) {
    MATERI("Materi Ajar", "Materi"),
    CP("Capaian Pembelajaran (CP)", "CP"),
    TP("Tujuan Pembelajaran (TP)", "TP"),
    ATP("Alur Tujuan Pembelajaran (ATP)", "ATP"),
    MODUL_AJAR("Modul Ajar", "Modul");

    companion object {
        fun fromRaw(raw: String?): CurriculumDocType =
            entries.firstOrNull { it.name == raw } ?: MATERI
    }
}

data class StudentGradeSummary(
    val student: Student,
    val categoryAverages: Map<AssessmentCategory, Double>,
    val domainAverages: Map<AssessmentDomain, Double>,
    val finalScore: Double?,
    val predicate: String,
    val attitudeGrade: Pair<String, String>?, // letter to label
    val passed: Boolean,
    val gradedCount: Int,
)

data class StudentAttendanceSummary(
    val student: Student,
    val hadir: Int,
    val izin: Int,
    val sakit: Int,
    val alpha: Int,
) {
    val total: Int get() = hadir + izin + sakit + alpha
    val attendancePercent: Int
        get() = if (total == 0) 0 else ((hadir * 100.0) / total).toInt()
}

object DateUtilsId {
    private val localeId = Locale.forLanguageTag("id-ID")
    private val keyFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    val dayNamesShort = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    val dayNamesFull = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
    private val monthNames = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
        "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )
    private val monthNamesFull = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    fun todayKey(): String = keyFormatter.format(Date())

    fun parseKey(key: String): Date =
        try {
            keyFormatter.parse(key) ?: Date()
        } catch (_: Exception) {
            Date()
        }

    fun formatKey(date: Date): String = keyFormatter.format(date)

    fun shiftDays(dateKey: String, delta: Int): String {
        val cal = Calendar.getInstance()
        cal.time = parseKey(dateKey)
        cal.add(Calendar.DAY_OF_YEAR, delta)
        return keyFormatter.format(cal.time)
    }

    /** 1 = Senin .. 7 = Minggu */
    fun dayOfWeekFromDate(date: Date = Date()): Int {
        val cal = Calendar.getInstance()
        cal.time = date
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            else -> 7
        }
    }

    fun dayName(dayOfWeek: Int): String =
        dayNamesFull.getOrElse(dayOfWeek - 1) { "Senin" }

    fun dayShort(dayOfWeek: Int): String =
        dayNamesShort.getOrElse(dayOfWeek - 1) { "Sen" }

    fun formatReadableDate(dateKey: String, includeDay: Boolean = true): String {
        val date = parseKey(dateKey)
        val cal = Calendar.getInstance().apply { time = date }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = monthNames.getOrElse(cal.get(Calendar.MONTH)) { "" }
        val year = cal.get(Calendar.YEAR)
        return if (includeDay) {
            val dow = dayOfWeekFromDate(date)
            "${dayName(dow)}, $day $month $year"
        } else {
            "$day $month $year"
        }
    }

    fun formatLongDate(date: Date = Date()): String {
        val cal = Calendar.getInstance().apply { time = date }
        val dow = dayOfWeekFromDate(date)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = monthNamesFull.getOrElse(cal.get(Calendar.MONTH)) { "" }
        val year = cal.get(Calendar.YEAR)
        return "${dayName(dow)}, $day $month $year"
    }

    fun greetingByHour(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..10 -> "Selamat pagi"
            in 11..14 -> "Selamat siang"
            in 15..18 -> "Selamat sore"
            else -> "Selamat malam"
        }
    }

    fun formatScore(score: Double?): String {
        if (score == null) return "-"
        return if (score % 1.0 == 0.0) {
            score.toInt().toString()
        } else {
            String.format(localeId, "%.1f", score)
        }
    }

    fun gradePredicate(score: Double?, kkm: Long): String {
        if (score == null) return "-"
        val k = kkm.toDouble()
        return when {
            score >= (k + (100.0 - k) * 0.66) -> "A"
            score >= (k + (100.0 - k) * 0.33) -> "B"
            score >= k -> "C"
            else -> "D"
        }
    }

    /** Automatic letter grade + Indonesian label for Sikap (numeric 0..100). */
    fun attitudeGradeFromScore(score: Double?): Pair<String, String> {
        if (score == null) return "-" to "Belum dinilai"
        return when {
            score >= 90.0 -> "A" to "Sangat Baik"
            score >= 80.0 -> "B" to "Baik"
            score >= 70.0 -> "C" to "Cukup"
            else -> "D" to "Perlu Bimbingan"
        }
    }

    fun sanitizeTime(input: String): String {
        val digits = input.filter { it.isDigit() }
        val parts = if (digits.length >= 4) {
            val h = digits.substring(0, 2).toIntOrNull()?.coerceIn(0, 23) ?: 7
            val m = digits.substring(2, 4).toIntOrNull()?.coerceIn(0, 59) ?: 30
            h to m
        } else {
            7 to 30
        }
        return String.format(Locale.US, "%02d:%02d", parts.first, parts.second)
    }

    fun computeWeightedGradeSummary(
        students: List<Student>,
        assessments: List<Assessment>,
        kkm: Long,
        profile: TeacherProfile?,
    ): List<StudentGradeSummary> {
        val defaultWeights = mapOf(
            AssessmentCategory.TUGAS to (profile?.weightTugas ?: 20L).toDouble(),
            AssessmentCategory.UH to (profile?.weightUh ?: 20L).toDouble(),
            AssessmentCategory.UTS to (profile?.weightUts ?: 25L).toDouble(),
            AssessmentCategory.UAS to (profile?.weightUas ?: 25L).toDouble(),
            AssessmentCategory.PROYEK to (profile?.weightProyek ?: 10L).toDouble(),
            AssessmentCategory.SIKAP to 0.0,
        )
        return students.sortedWith(compareBy({ it.absenNumber }, { it.fullName })).map { student ->
            val byCategory = mutableMapOf<AssessmentCategory, MutableList<Double>>()
            val byDomain = mutableMapOf<AssessmentDomain, MutableList<Double>>()
            var gradedCount = 0
            for (assessment in assessments) {
                val raw = assessment.scores[student.id] ?: continue
                val normalized = if (assessment.maxScore > 0.0) {
                    (raw / assessment.maxScore) * 100.0
                } else raw
                val cat = AssessmentCategory.fromRaw(assessment.category)
                val dom = AssessmentDomain.fromRaw(assessment.domain)
                byCategory.getOrPut(cat) { mutableListOf() }.add(normalized)
                byDomain.getOrPut(dom) { mutableListOf() }.add(normalized)
                gradedCount++
            }
            val averages = byCategory.mapValues { (_, list) -> list.average() }
            val domainAverages = byDomain.mapValues { (_, list) -> list.average() }
            var weightedSum = 0.0
            var weightTotal = 0.0
            for ((cat, avg) in averages) {
                val w = defaultWeights[cat] ?: 0.0
                if (w > 0.0) {
                    weightedSum += avg * w
                    weightTotal += w
                }
            }
            val academicAvg = domainAverages.filterKeys { it != AssessmentDomain.SIKAP }
                .values.takeIf { it.isNotEmpty() }?.average()
            val finalScore = when {
                weightTotal > 0.0 -> weightedSum / weightTotal
                academicAvg != null -> academicAvg
                averages.isNotEmpty() -> averages.values.average()
                else -> null
            }
            val predicate = gradePredicate(finalScore, kkm)
            val attScore = domainAverages[AssessmentDomain.SIKAP]
            val attitudeGrade = if (attScore != null) attitudeGradeFromScore(attScore) else null
            val passed = finalScore != null && finalScore >= kkm.toDouble()
            StudentGradeSummary(
                student = student,
                categoryAverages = averages,
                domainAverages = domainAverages,
                finalScore = finalScore,
                predicate = predicate,
                attitudeGrade = attitudeGrade,
                passed = passed,
                gradedCount = gradedCount
            )
        }
    }

    fun computeAttendanceSummaries(
        students: List<Student>,
        sessions: List<AttendanceSession>,
    ): List<StudentAttendanceSummary> {
        return students.sortedWith(compareBy({ it.absenNumber }, { it.fullName })).map { student ->
            var h = 0; var i = 0; var s = 0; var a = 0
            for (session in sessions) {
                val raw = session.records[student.id] ?: continue
                when (AttendanceStatus.fromRaw(raw)) {
                    AttendanceStatus.HADIR -> h++
                    AttendanceStatus.IZIN -> i++
                    AttendanceStatus.SAKIT -> s++
                    AttendanceStatus.ALPHA -> a++
                }
            }
            StudentAttendanceSummary(student = student, hadir = h, izin = i, sakit = s, alpha = a)
        }
    }
}
