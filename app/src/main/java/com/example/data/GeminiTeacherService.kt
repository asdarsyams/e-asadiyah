package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiTeacherService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GeneratedQuestion(
    val number: Int,
    val question: String,
    val options: List<String>,
    val answer: String,
    val explanation: String,
)

class GeminiTeacherService {

    private val systemPrompt = content {
        text(
            "Anda adalah asisten pendidik profesional di Indonesia yang ahli Kurikulum Merdeka " +
                "(CP, TP, ATP, Modul Ajar, asesmen diagnostik/formatif/sumatif, serta penilaian " +
                "Kognitif, Psikomotorik, dan Sikap). Jawab selalu dalam Bahasa Indonesia yang jelas, " +
                "terstruktur, praktis, dan siap digunakan guru di kelas."
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val questionsSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Judul paket soal"),
            "questions" to Schema.array(
                description = "Daftar butir soal",
                items = Schema.obj(
                    properties = mapOf(
                        "number" to Schema.integer(description = "Nomor urut soal"),
                        "question" to Schema.string(description = "Teks pertanyaan lengkap"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Pilihan jawaban A-D jika pilihan ganda, kosong jika esai"
                        ),
                        "answer" to Schema.string(description = "Kunci jawaban singkat atau rubrik inti"),
                        "explanation" to Schema.string(description = "Pembahasan atau kriteria penskoran"),
                    )
                )
            )
        )
    )

    private fun createQuizModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = questionsSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryQuizModel by lazy {
        createQuizModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackQuizModel by lazy {
        createQuizModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamText(
        prompt: String,
        onChunk: (accumulated: String) -> Unit,
    ): String {
        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
    }

    suspend fun generateQuestions(
        subject: String,
        gradeLevel: String,
        topic: String,
        questionType: String,
        difficulty: String,
        count: Int,
        domain: AssessmentDomain,
    ): Pair<String, List<GeneratedQuestion>> {
        val safeCount = count.coerceIn(1, 15)
        val prompt = """
            Buat $safeCount soal $questionType tingkat kesulitan $difficulty untuk:
            - Mata Pelajaran: $subject
            - Kelas / Fase: $gradeLevel
            - Materi / Topik: $topic
            - Ranah Penilaian: ${domain.label} (${domain.description})

            Pastikan setiap soal jelas, kontekstual, sesuai Kurikulum Merdeka, memiliki kunci jawaban akurat,
            dan pembahasan/kriteria penskoran singkat. Jika tipe esai atau praktik/observasi, kosongkan array options.
        """.trimIndent()

        val jsonString = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini mengembalikan respons kosong. Silakan coba lagi.")
        }

        val root = JSONObject(jsonString)
        val title = root.optString("title", "Paket Soal $subject - $topic")
        val arr = root.optJSONArray("questions") ?: JSONArray()
        val list = (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            val optsArr = obj.optJSONArray("options") ?: JSONArray()
            val opts = (0 until optsArr.length()).map { optsArr.optString(it) }.filter { it.isNotBlank() }
            GeneratedQuestion(
                number = obj.optInt("number", idx + 1),
                question = obj.optString("question", "").trim(),
                options = opts,
                answer = obj.optString("answer", "").trim(),
                explanation = obj.optString("explanation", "").trim(),
            )
        }.filter { it.question.isNotBlank() }

        return title to list
    }

    fun friendlyAiError(error: Throwable): String {
        val msg = error.message.orEmpty()
        return when {
            error is TimeoutCancellationException ->
                "Waktu koneksi ke Gemini habis. Periksa internet Anda dan coba lagi."
            msg.contains("403", ignoreCase = true) || msg.contains("app check", ignoreCase = true) ->
                "Verifikasi App Check gagal (HTTP 403). Pastikan aplikasi berjalan dari build terbaru."
            msg.contains("quota", ignoreCase = true) || msg.contains("429", ignoreCase = true) ->
                "Batas permintaan Gemini tercapai sementara. Tunggu sebentar lalu coba lagi."
            else -> error.localizedMessage ?: "Gagal terhubung ke Gemini."
        }
    }
}
