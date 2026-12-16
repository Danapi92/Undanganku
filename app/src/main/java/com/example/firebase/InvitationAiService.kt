package com.example.firebase

import android.util.Log
import com.example.BuildConfig
import com.example.model.InvitationCategory
import com.example.model.InvitationLanguage
import com.example.model.InvitationProject
import com.example.model.TemplateCatalog
import com.example.model.TemplateFolder
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "InvitationAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val REST_ATTEMPT_TIMEOUT_MS = 18_000L
private const val REST_TOTAL_TIMEOUT_MS = 55_000L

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
    "deadline exceeded"
)

private val CANDIDATE_GEMINI_MODELS = listOf(
    "gemini-3.5-flash-lite",
    "gemini-3.8-flash",
    "gemini-4-hydrogen",
    "gemini-2.5-flash",
    "gemini-2.5-flash-lite"
)

data class AiGeneratedInvitationCopy(
    val openingGreeting: String,
    val bodyText: String,
    val prayerText: String,
    val closingText: String,
    val recommendedTemplateId: String,
    val recommendationReason: String
)

data class InvitationGap(
    val fieldKey: String,
    val label: String,
    val detail: String,
    val isOptional: Boolean = false
)

data class AiCompletedInvitationResult(
    val categoryId: String,
    val subCategory: String,
    val title: String,
    val honoredPersonName: String,
    val binBinti: String,
    val hostFamilyName: String,
    val eventDateText: String,
    val eventTimeText: String,
    val eventAgendaText: String = "",
    val venueName: String,
    val venueAddress: String,
    val openingGreeting: String,
    val bodyText: String,
    val prayerText: String,
    val closingText: String,
    val additionalNotes: String,
    val recommendedTemplateId: String,
    val addedSummary: String
)

data class AiRecipientAssistResult(
    val suggestedListName: String,
    val recipients: List<String>,
    val summary: String
)

class InvitationAiService {

    private val copySchema = Schema.obj(
        properties = mapOf(
            "openingGreeting" to Schema.string(description = "Salam pembuka yang sopan dan sesuai acara"),
            "bodyText" to Schema.string(description = "Paragraf utama undangan yang rapi, hangat, dan informatif"),
            "prayerText" to Schema.string(description = "Doa yang tulus dan otentik tanpa mengarang ayat/hadits palsu"),
            "closingText" to Schema.string(description = "Ucapan terima kasih dan salam penutup"),
            "recommendedTemplateId" to Schema.string(description = "ID template yang paling cocok dari daftar yang tersedia"),
            "recommendationReason" to Schema.string(description = "Alasan singkat pemilihan gaya desain")
        )
    )

    private val completionSchema = Schema.obj(
        properties = mapOf(
            "categoryId" to Schema.string(description = "Salah satu ID kategori resmi"),
            "subCategory" to Schema.string(description = "Judul acara / perihal yang lengkap"),
            "title" to Schema.string(description = "Judul proyek ringkas"),
            "honoredPersonName" to Schema.string(description = "Nama tokoh/anak/pasangan/penceramah/penandatangan"),
            "binBinti" to Schema.string(description = "Bin/binti, orang tua, jabatan, atau keterangan"),
            "hostFamilyName" to Schema.string(description = "Nama keluarga/masjid/kop/panitia pengundang"),
            "eventDateText" to Schema.string(description = "Hari dan tanggal acara"),
            "eventTimeText" to Schema.string(description = "Jam/waktu acara"),
            "eventAgendaText" to Schema.string(description = "Teks singkat untuk baris 'Acara :' di kotak jadwal (misal: Kumpulan Desa), tanpa kata awalan 'Acara :'"),
            "venueName" to Schema.string(description = "Nama tempat acara"),
            "venueAddress" to Schema.string(description = "Alamat lengkap lokasi acara"),
            "openingGreeting" to Schema.string(description = "Salam pembuka"),
            "bodyText" to Schema.string(description = "Isi utama undangan termasuk bagian yang ditambahkan/dilengkapi"),
            "prayerText" to Schema.string(description = "Doa/imbauan/harapan sesuai acara"),
            "closingText" to Schema.string(description = "Ucapan terima kasih dan salam penutup"),
            "additionalNotes" to Schema.string(description = "Catatan tambahan seperti turut mengundang, dresscode, atau info khusus"),
            "recommendedTemplateId" to Schema.string(description = "ID template paling sesuai dari daftar folder"),
            "addedSummary" to Schema.string(description = "Ringkasan singkat kekurangan apa saja yang berhasil dilengkapi/ditambahkan")
        )
    )

    private val recipientSchema = Schema.obj(
        properties = mapOf(
            "suggestedListName" to Schema.string(description = "Nama daftar tamu yang rapi"),
            "recipients" to Schema.array(
                items = Schema.string(description = "Nama tamu beserta sapaan sopan")
            ),
            "summary" to Schema.string(description = "Penjelasan singkat penyusunan daftar penerima")
        )
    )

    private fun buildConfigWithSchema(schema: Schema, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun executeJsonPrompt(
        prompt: String,
        restSchemaJson: JSONObject,
        firebaseSchema: Schema
    ): String {
        val secretApiKey = sanitizeApiKey(BuildConfig.GEMINI_API_KEY)

        if (hasConfiguredApiKey(secretApiKey)) {
            return try {
                generateViaGeminiRest(secretApiKey, prompt, restSchemaJson)
            } catch (restError: GeminiRestException) {
                Log.w(TAG, "Gemini REST error (${restError.httpCode}): ${restError.message}", restError)
                if (restError.httpCode in listOf(401, 403)) {
                    val firebaseResult = runCatching { generateViaFirebaseAiLogic(prompt, firebaseSchema) }
                    if (firebaseResult.isSuccess) return firebaseResult.getOrThrow()
                }
                throw IllegalStateException(formatUserFacingRestError(restError), restError)
            }
        }

        return generateViaFirebaseAiLogic(prompt, firebaseSchema)
    }

    suspend fun generateInvitationCopy(project: InvitationProject): AiGeneratedInvitationCopy {
        val prompt = buildInvitationPrompt(project)
        val jsonString = executeJsonPrompt(
            prompt = prompt,
            restSchemaJson = copyResponseSchemaJson(),
            firebaseSchema = copySchema
        )
        return parseAiResponseJson(jsonString, project)
    }

    suspend fun completeMissingParts(
        project: InvitationProject,
        userInstruction: String = ""
    ): AiCompletedInvitationResult {
        val gaps = detectMissingParts(project)
        val prompt = buildCompletionPrompt(project, userInstruction, gaps)
        val jsonString = executeJsonPrompt(
            prompt = prompt,
            restSchemaJson = completionResponseSchemaJson(),
            firebaseSchema = completionSchema
        )
        val parsed = parseCompletedInvitationJson(jsonString, fallbackProject = project)
        return enforceTargetedCompletionRules(
            base = project,
            result = parsed,
            userInstruction = userInstruction
        )
    }

    suspend fun createFromNaturalPrompt(
        userPrompt: String,
        preferredLanguage: InvitationLanguage = InvitationLanguage.ID,
        preferredFolder: TemplateFolder? = null
    ): AiCompletedInvitationResult {
        val prompt = buildQuickCreatePrompt(userPrompt, preferredLanguage, preferredFolder)
        val jsonString = executeJsonPrompt(
            prompt = prompt,
            restSchemaJson = completionResponseSchemaJson(),
            firebaseSchema = completionSchema
        )
        val defaultCat = preferredFolder?.let { folder ->
            InvitationCategory.entries.firstOrNull { it.folder() == folder }
        } ?: InvitationCategory.CUSTOM
        val fallback = TemplateCatalog.buildDefaultProject(
            category = defaultCat,
            language = preferredLanguage
        )
        return parseCompletedInvitationJson(jsonString, fallbackProject = fallback)
    }

    suspend fun assistRecipientList(
        instructionOrRawNames: String,
        existingNames: List<String> = emptyList()
    ): AiRecipientAssistResult {
        val prompt = buildRecipientPrompt(instructionOrRawNames, existingNames)
        val jsonString = executeJsonPrompt(
            prompt = prompt,
            restSchemaJson = recipientResponseSchemaJson(),
            firebaseSchema = recipientSchema
        )
        return parseRecipientAssistJson(jsonString)
    }

    private suspend fun generateViaFirebaseAiLogic(
        prompt: String,
        firebaseSchema: Schema
    ): String {
        val primary = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfigWithSchema(firebaseSchema, ThinkingLevel.LOW)
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfigWithSchema(firebaseSchema, ThinkingLevel.MINIMAL)
        )
        val jsonString = try {
            runWithFallback(primary, fallback) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || "403" in msg) {
                throw IllegalStateException(
                    "Token App Check Firebase tidak valid di APK debug ini dan GEMINI_API_KEY belum ikut terkemas. " +
                        "Pastikan GEMINI_API_KEY dari Google AI Studio tersimpan di panel Secrets lalu build APK dari AI Studio.",
                    e
                )
            }
            throw e
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI tidak mengembalikan jawaban.")
        }
        return jsonString
    }

    private suspend fun generateViaGeminiRest(
        apiKey: String,
        prompt: String,
        responseSchemaJson: JSONObject
    ): String =
        withTimeout(REST_TOTAL_TIMEOUT_MS) {
            val genLangError: GeminiRestException = try {
                return@withTimeout tryEndpointWithModels(
                    apiKey = apiKey,
                    prompt = prompt,
                    useVertexExpress = false,
                    responseSchemaJson = responseSchemaJson
                )
            } catch (e: GeminiRestException) {
                e
            }

            if (genLangError.httpCode in listOf(401, 403)) {
                try {
                    return@withTimeout withTimeout(REST_ATTEMPT_TIMEOUT_MS) {
                        callGeminiRestSingle(
                            apiKey = apiKey,
                            modelName = CANDIDATE_GEMINI_MODELS.first(),
                            prompt = prompt,
                            useVertexExpress = false,
                            includeResponseSchema = true,
                            useQueryParamOnGenLang = true,
                            responseSchemaJson = responseSchemaJson
                        )
                    }
                } catch (_: GeminiRestException) {
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                }
            }

            if (isVertexExpressKey(apiKey) && genLangError.httpCode in listOf(400, 401, 403, 404)) {
                try {
                    return@withTimeout tryEndpointWithModels(
                        apiKey = apiKey,
                        prompt = prompt,
                        useVertexExpress = true,
                        responseSchemaJson = responseSchemaJson
                    )
                } catch (vertexError: GeminiRestException) {
                    Log.w(TAG, "Vertex Express fallback also failed (${vertexError.httpCode}): ${vertexError.message}")
                }
            }

            throw genLangError
        }

    private suspend fun tryEndpointWithModels(
        apiKey: String,
        prompt: String,
        useVertexExpress: Boolean,
        responseSchemaJson: JSONObject
    ): String {
        var lastError: GeminiRestException? = null
        var triedModelDiscovery = false

        val queue = CANDIDATE_GEMINI_MODELS.toMutableList()
        val visited = mutableSetOf<String>()

        var idx = 0
        while (idx < queue.size) {
            val modelName = queue[idx++]
            if (!visited.add(modelName)) continue

            try {
                return withTimeout(REST_ATTEMPT_TIMEOUT_MS) {
                    callGeminiRestSingle(
                        apiKey = apiKey,
                        modelName = modelName,
                        prompt = prompt,
                        useVertexExpress = useVertexExpress,
                        includeResponseSchema = true,
                        useQueryParamOnGenLang = false,
                        responseSchemaJson = responseSchemaJson
                    )
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "REST model $modelName timed out; trying next candidate", e)
                lastError = GeminiRestException(408, "Waktu tunggu model $modelName habis.", true, e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: GeminiRestException) {
                lastError = e
                Log.w(TAG, "REST model $modelName (vertex=$useVertexExpress) failed HTTP ${e.httpCode}: ${e.message}")

                if (e.httpCode == 400 && isSchemaUnsupportedError(e.message)) {
                    try {
                        return withTimeout(REST_ATTEMPT_TIMEOUT_MS) {
                            callGeminiRestSingle(
                                apiKey = apiKey,
                                modelName = modelName,
                                prompt = prompt,
                                useVertexExpress = useVertexExpress,
                                includeResponseSchema = false,
                                useQueryParamOnGenLang = false,
                                responseSchemaJson = responseSchemaJson
                            )
                        }
                    } catch (schemaRetryEx: GeminiRestException) {
                        lastError = schemaRetryEx
                        if (!schemaRetryEx.isModelOrTransientRetryable) throw schemaRetryEx
                    }
                } else if (!e.isModelOrTransientRetryable) {
                    throw e
                }

                if (!useVertexExpress && !triedModelDiscovery && e.httpCode == 404 && idx >= 2) {
                    triedModelDiscovery = true
                    val discovered = runCatching { discoverAvailableModels(apiKey) }.getOrDefault(emptyList())
                    discovered.forEach { candidate ->
                        if (candidate !in visited && candidate !in queue) {
                            queue.add(idx, candidate)
                        }
                    }
                }
            }
        }

        throw lastError ?: GeminiRestException(-1, "Semua model Gemini gagal merespons.", false)
    }

    private suspend fun discoverAvailableModels(apiKey: String): List<String> = withContext(Dispatchers.IO) {
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("x-goog-api-key", apiKey)
        }
        try {
            if (conn.responseCode !in 200..299) return@withContext emptyList()
            val body = conn.inputStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            pickBestDiscoveredModels(body)
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun callGeminiRestSingle(
        apiKey: String,
        modelName: String,
        prompt: String,
        useVertexExpress: Boolean,
        includeResponseSchema: Boolean,
        useQueryParamOnGenLang: Boolean,
        responseSchemaJson: JSONObject
    ): String = withContext(Dispatchers.IO) {
        val encodedKey = java.net.URLEncoder.encode(apiKey, "UTF-8")
        val endpointUrl = when {
            useVertexExpress ->
                "https://aiplatform.googleapis.com/v1/publishers/google/models/$modelName:generateContent?key=$encodedKey"
            useQueryParamOnGenLang ->
                "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$encodedKey"
            else ->
                "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent"
        }
        val endpoint = URL(endpointUrl)
        val conn = (endpoint.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 25_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            if (!useVertexExpress && !useQueryParamOnGenLang) {
                setRequestProperty("x-goog-api-key", apiKey)
            }
        }

        try {
            val payload = buildRestRequestBody(prompt, includeResponseSchema, responseSchemaJson)
            conn.outputStream.use { os ->
                os.write(payload.toByteArray(Charsets.UTF_8))
            }

            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (status !in 200..299) {
                val errMsg = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrDefault("").ifBlank { "HTTP $status dari Gemini API" }
                val lower = errMsg.lowercase()
                val retryable = status in listOf(404, 429, 500, 503, 504) ||
                    (status == 400 && ("not found" in lower || "not supported" in lower || "model" in lower))
                throw GeminiRestException(
                    httpCode = status,
                    message = errMsg,
                    isModelOrTransientRetryable = retryable
                )
            }

            extractTextFromRestResponse(body)
        } catch (e: IOException) {
            throw GeminiRestException(
                httpCode = -1,
                message = e.localizedMessage ?: "Gagal terhubung ke Gemini API.",
                isModelOrTransientRetryable = true,
                cause = e
            )
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        fun sanitizeApiKey(raw: String?): String =
            raw.orEmpty().trim().trim('"', '\'').trim()

        fun hasConfiguredApiKey(key: String?): Boolean {
            val trimmed = sanitizeApiKey(key)
            return trimmed.isNotEmpty() && trimmed != "MY_GEMINI_API_KEY"
        }

        fun isVertexExpressKey(apiKey: String): Boolean = sanitizeApiKey(apiKey).startsWith("AQ.")

        fun isSchemaUnsupportedError(message: String): Boolean {
            val lower = message.lowercase()
            return "schema" in lower || "responseschema" in lower || "unknown name" in lower
        }

        fun formatUserFacingRestError(e: GeminiRestException): String {
            val msg = e.message
            val lower = msg.lowercase()
            return when {
                e.httpCode == 403 && ("disabled" in lower || "has not been used" in lower || "blocked" in lower) ->
                    "API Key di panel Secrets belum mendapat akses Generative Language API (generativelanguage.googleapis.com). " +
                        "Pastikan 'Generative Language API' aktif di proyek Cloud Anda atau buat kunci baru di aistudio.google.com/apikey.\nDetail: $msg"
                e.httpCode == 401 ->
                    "API Key ditolak oleh server Gemini (HTTP 401). Jika Anda memakai kunci format 'AQ.' dari Cloud Console, pastikan pembatasan API di Google Cloud mengizinkan 'Generative Language API'.\nDetail: $msg"
                e.httpCode == 400 && ("api key not valid" in lower || "api_key_invalid" in lower) ->
                    "GEMINI_API_KEY di panel Secrets tidak valid. Periksa kembali kunci API dari Google AI Studio.\nDetail: $msg"
                else -> msg
            }
        }

        fun pickBestDiscoveredModels(modelsResponseJson: String): List<String> {
            val root = runCatching { JSONObject(modelsResponseJson) }.getOrNull() ?: return emptyList()
            val array = root.optJSONArray("models") ?: return emptyList()
            val validNames = mutableListOf<String>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val methods = obj.optJSONArray("supportedGenerationMethods") ?: continue
                var supportsGenerate = false
                for (m in 0 until methods.length()) {
                    if (methods.optString(m) == "generateContent") {
                        supportsGenerate = true
                        break
                    }
                }
                if (!supportsGenerate) continue
                val shortName = obj.optString("name").removePrefix("models/").trim()
                val lower = shortName.lowercase()
                if (shortName.isEmpty()) continue
                if ("embedding" in lower || "aqa" in lower || "tts" in lower || "image" in lower || "robotics" in lower) {
                    continue
                }
                if ("gemini" in lower) {
                    validNames.add(shortName)
                }
            }
            return validNames.sortedWith(
                compareByDescending<String> { it.contains("flash-lite") }
                    .thenByDescending { it.contains("flash") }
                    .thenByDescending { it.contains("hydrogen") }
                    .thenByDescending { it }
            ).take(4)
        }

        fun detectMissingParts(project: InvitationProject): List<InvitationGap> {
            val category = InvitationCategory.fromId(project.categoryId)
            val gaps = mutableListOf<InvitationGap>()

            if (project.subCategory.isBlank()) {
                gaps += InvitationGap(
                    fieldKey = "subCategory",
                    label = if (category == InvitationCategory.DESA) "Perihal surat kosong" else "Jenis/judul acara kosong",
                    detail = "Perlu judul acara agar undangan jelas (misal: Acara Khitan, Tahlil, Rapat)"
                )
            }
            if (category == InvitationCategory.PERNIKAHAN) {
                if (project.couplePartnerOneName().isBlank() || project.couplePartnerTwoName().isBlank()) {
                    gaps += InvitationGap(
                        fieldKey = "honoredPersonName",
                        label = "Nama kedua mempelai belum lengkap",
                        detail = "Lengkapi nama mempelai 1 dan mempelai 2"
                    )
                }
            } else if (project.honoredPersonName.isBlank()) {
                val roleLabel = when (category) {
                    InvitationCategory.TAHLIL -> "Nama almarhum/ah kosong"
                    InvitationCategory.KHITAN -> "Nama anak khitan/aqiqah kosong"
                    InvitationCategory.MASJID -> "Tema/penceramah pengajian kosong"
                    InvitationCategory.DESA -> "Nama penandatangan kepala desa kosong"
                    InvitationCategory.RAPAT_ORGANISASI -> "Agenda rapat kosong"
                    else -> "Nama tokoh/acara utama kosong"
                }
                gaps += InvitationGap("honoredPersonName", roleLabel, "Isi tokoh atau agenda utama acara")
            }
            if ((category == InvitationCategory.TAHLIL || category == InvitationCategory.KHITAN) && project.binBinti.isBlank()) {
                gaps += InvitationGap(
                    fieldKey = "binBinti",
                    label = if (category == InvitationCategory.TAHLIL) "Bin/Binti almarhum kosong" else "Keterangan putra/putri kosong",
                    detail = "Tambahkan nama orang tua / bin-binti agar lebih santun"
                )
            }
            if (project.hostFamilyName.isBlank()) {
                gaps += InvitationGap(
                    fieldKey = "hostFamilyName",
                    label = "Nama pengundang / tuan rumah kosong",
                    detail = "Cantumkan keluarga, panitia, masjid, atau instansi pengundang"
                )
            }
            if (project.eventDateText.isBlank()) {
                gaps += InvitationGap("eventDateText", "Hari & tanggal kosong", "Tambahkan hari dan tanggal pelaksanaan")
            }
            if (project.eventTimeText.isBlank()) {
                gaps += InvitationGap("eventTimeText", "Waktu / jam kosong", "Tambahkan jam mulai hingga selesai")
            }
            if (project.venueName.isBlank()) {
                gaps += InvitationGap("venueName", "Tempat acara kosong", "Isi gedung, rumah, masjid, atau balai desa")
            }
            if (!project.isDesaOfficialLetter() && project.venueAddress.isBlank()) {
                gaps += InvitationGap("venueAddress", "Alamat lengkap kosong", "Tambahkan jalan, RT/RW, atau patokan lokasi")
            }
            if (project.openingGreeting.isBlank()) {
                gaps += InvitationGap("openingGreeting", "Salam pembuka kosong", "Tambahkan Assalamu'alaikum atau Dengan hormat")
            }
            if (project.cleanBodyText().length < 25) {
                gaps += InvitationGap("bodyText", "Isi undangan belum lengkap", "Perlu kalimat ajakan resmi yang rapi dan santun")
            }
            if (project.prayerText.isBlank()) {
                gaps += InvitationGap("prayerText", "Doa / imbauan kosong", "Tambahkan doa restu atau imbauan kehadiran")
            }
            if (project.closingText.isBlank()) {
                gaps += InvitationGap("closingText", "Penutup undangan kosong", "Tambahkan ucapan terima kasih & salam penutup")
            }
            if (project.eventAgendaText.isBlank()) {
                gaps += InvitationGap(
                    fieldKey = "eventAgendaText",
                    label = "Baris 'Acara :' di kotak jadwal kosong (opsional)",
                    detail = "Opsional: misal 'Kumpulan Desa', 'Rapat Koordinasi', atau 'Walimatul Khitan'",
                    isOptional = true
                )
            }
            if (!project.isDesaOfficialLetter() && project.additionalNotes.isBlank()) {
                gaps += InvitationGap(
                    fieldKey = "additionalNotes",
                    label = "Catatan tambahan / Turut mengundang kosong",
                    detail = "Opsional: bisa ditambah dresscode, turut mengundang, atau catatan acara",
                    isOptional = true
                )
            }
            return gaps
        }

        fun normalizeAgendaValue(raw: String): String =
            raw.trim()
                .replace(Regex("^(?:acara|agenda)\\s*:\\s*", RegexOption.IGNORE_CASE), "")
                .trim('"', '\'', ' ', '.', ',', ';')
                .take(200)

        fun isTargetedAgendaOnlyInstruction(instruction: String): Boolean {
            val raw = instruction.trim()
            if (raw.isEmpty()) return false
            val lower = raw.lowercase()
            if (!Regex("\\b(?:acara|agenda)\\b").containsMatchIn(lower)) return false

            val hasExplicitColon = Regex("\\b(?:acara|agenda)(?:\\s+(?:saja|hanya|yakni|yaitu|berupa))?\\s*:").containsMatchIn(lower)
            val hasMinimalMarker = Regex("\\b(?:saja|hanya|cuma|cukup|kotak|baris|tidak minta lebih|jangan ubah)\\b")
                .containsMatchIn(lower)
            val startsWithAgendaEdit = Regex(
                "^(?:tolong\\s+)?(?:tambah(?:kan)?|isi(?:kan)?|masukkan|ubah|ganti)\\s+(?:baris\\s+)?(?:acara|agenda)\\b"
            ).containsMatchIn(lower)

            val broadCeremonyOrMultiFieldTerms = listOf(
                "khitan", "aqiqah", "walimatul", "pernikahan", "menikah", "mempelai",
                "tahlil", "pengajian", "maulid", "syukuran", "ulang tahun",
                "putra kami", "putri kami", "almarhum",
                "turut mengundang", "dresscode", "lengkapi semua", "seluruh",
                "tanggal", "waktu", "jam ", "tempat", "alamat", "kop surat", "penandatangan", "template"
            )
            if (broadCeremonyOrMultiFieldTerms.any { it in lower }) return false

            return hasExplicitColon || hasMinimalMarker || startsWithAgendaEdit
        }

        fun extractAgendaFromInstruction(instruction: String): String {
            val trimmed = instruction.trim()
            if (trimmed.isEmpty()) return ""

            val colonMatches = Regex(
                "(?:acara|agenda)(?:\\s+(?:saja|hanya|yakni|yaitu|berupa))?\\s*:\\s*([^\\n]+)",
                RegexOption.IGNORE_CASE
            ).findAll(trimmed).toList()
            if (colonMatches.isNotEmpty()) {
                val value = colonMatches.last().groupValues[1]
                    .substringBefore('\n')
                    .replace(Regex("\\s+(?:contoh seperti ini|saja|di kotak(?: itu)?)\\s*$", RegexOption.IGNORE_CASE), "")
                return normalizeAgendaValue(value)
            }

            val stripped = trimmed
                .substringBefore('\n')
                .replace(
                    Regex(
                        "^(?:tolong\\s+)?(?:saya\\s+(?:tidak minta lebih\\s+)?(?:hanya|cuma)\\s+)?(?:diperbaiki\\s+)?(?:tambah(?:kan)?|isi(?:kan)?|masukkan|ubah|ganti)\\s+(?:baris\\s+)?(?:acara|agenda)\\s*(?:saja|nya)?\\s*(?:di\\s+kotak(?:\\s+itu)?\\s*)?(?:misal(?:kan|nya)?|seperti|yaitu|yakni|adalah|berupa)?\\s*:?\\s*",
                        RegexOption.IGNORE_CASE
                    ),
                    ""
                )
                .replace(Regex("\\s+(?:saja|di kotak(?: itu)?|contoh seperti ini)\\s*$", RegexOption.IGNORE_CASE), "")
            return normalizeAgendaValue(stripped)
        }

        fun enforceTargetedCompletionRules(
            base: InvitationProject,
            result: AiCompletedInvitationResult,
            userInstruction: String
        ): AiCompletedInvitationResult {
            if (!isTargetedAgendaOnlyInstruction(userInstruction)) return result

            val extracted = extractAgendaFromInstruction(userInstruction)
            val fromAi = normalizeAgendaValue(result.eventAgendaText)
            val resolvedAgenda = when {
                fromAi.isNotBlank() && !fromAi.equals(base.normalizedEventAgenda(), ignoreCase = true) -> fromAi
                extracted.isNotBlank() -> extracted
                else -> fromAi.ifBlank { base.normalizedEventAgenda() }
            }.ifBlank { extracted }

            return AiCompletedInvitationResult(
                categoryId = base.categoryId,
                subCategory = base.subCategory,
                title = base.title,
                honoredPersonName = base.honoredPersonName,
                binBinti = base.binBinti,
                hostFamilyName = base.hostFamilyName,
                eventDateText = base.eventDateText,
                eventTimeText = base.eventTimeText,
                eventAgendaText = resolvedAgenda,
                venueName = base.venueName,
                venueAddress = base.venueAddress,
                openingGreeting = base.openingGreeting,
                bodyText = base.cleanBodyText(),
                prayerText = base.prayerText,
                closingText = base.closingText,
                additionalNotes = base.additionalNotes,
                recommendedTemplateId = base.templateId,
                addedSummary = if (resolvedAgenda.isNotBlank()) {
                    "Menambahkan baris 'Acara : $resolvedAgenda' ke kotak jadwal tanpa mengubah data undangan lainnya."
                } else {
                    result.addedSummary
                }
            )
        }

        private val MERGED_GREETING_PREFIX_REGEX = Regex(
            "^((?:Assalamu['’]?alaikum(?:\\s+Warahmatullahi\\s+Wabarakatuh|\\s+Wr\\.?\\s*Wb\\.?)?|Dengan\\s+hormat\\s*,?|Salam\\s+sejahtera[^.\\n]*\\.?))\\s+(.+)$",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )

        fun sanitizeGreetingAndBody(
            rawGreeting: String,
            rawBody: String,
            fallbackGreeting: String = "",
            fallbackBody: String = ""
        ): Pair<String, String> {
            var greeting = rawGreeting.trim()
            var body = InvitationProject.stripDuplicateScheduleFromBody(rawBody)

            if (body.isBlank() && greeting.isNotBlank()) {
                val match = MERGED_GREETING_PREFIX_REGEX.matchEntire(greeting)
                if (match != null) {
                    val splitGreeting = match.groupValues[1].trim()
                    val splitBody = InvitationProject.stripDuplicateScheduleFromBody(match.groupValues[2])
                    if (splitGreeting.isNotBlank() && splitBody.isNotBlank()) {
                        greeting = splitGreeting
                        body = splitBody
                    }
                }
            }

            if (greeting.isBlank()) {
                greeting = fallbackGreeting.trim()
            }
            if (body.isBlank()) {
                body = InvitationProject.stripDuplicateScheduleFromBody(fallbackBody)
            }
            return greeting to body
        }

        private fun categoryListText(): String =
            InvitationCategory.entries.joinToString("\n") {
                "- ${it.id} (${it.label}; folder ${it.folder().id}; contoh: ${it.subCategories.take(4).joinToString(", ")})"
            }

        private fun allFolderTemplatesSummary(preferredFolder: TemplateFolder? = null): String {
            val folders = if (preferredFolder != null) listOf(preferredFolder) else TemplateFolder.entries
            return folders.joinToString("\n") { folder ->
                val list = TemplateCatalog.templatesInFolder(folder).take(4)
                    .joinToString(", ") { "${it.id} (${it.name})" }
                "Folder ${folder.id}: $list"
            }
        }

        fun buildInvitationPrompt(project: InvitationProject): String {
            val category = InvitationCategory.fromId(project.categoryId)
            val lang = InvitationLanguage.fromId(project.language)
            val availableTemplates = TemplateCatalog.templatesInFolder(category.folder())
                .take(10)
                .joinToString(", ") { "${it.id} (${it.name} - ${it.styleGroup.label})" }

            val langInstruction = if (lang == InvitationLanguage.JV) {
                "Gunakan Bahasa Jawa Krama Inggil yang halus, santun, dan baku untuk acara masyarakat Jawa."
            } else {
                "Gunakan Bahasa Indonesia yang santun, elegan, jelas, dan profesional."
            }

            val styleRule = when (category) {
                InvitationCategory.DESA ->
                    "Ini adalah SURAT RESMI PEMERINTAH DESA (Kop Surat Resmi). Gunakan `openingGreeting` singkat seperti 'Dengan hormat,', `bodyText` resmi ('Sehubungan dengan ... maka dengan ini kami mengundang Bapak/Ibu untuk hadir pada :'), `prayerText` berisi catatan koordinasi peserta (misalnya membawa data/hadir tepat waktu), dan `closingText` penutup surat resmi ('Demikian surat undangan ini kami sampaikan...'). JANGAN memakai format doa tahlil/pernikahan."
                InvitationCategory.PERNIKAHAN ->
                    "Ini adalah undangan Walimatul Ursy / Pernikahan islami dan hangat. JANGAN mengarang ayat Al-Qur'an atau hadits palsu; gunakan doa restu pernikahan sakinah mawaddah warahmah dalam bahasa Indonesia/Jawa yang santun. Akhiri `bodyText` sebelum penyebutan nama kedua mempelai (misal '...dalam acara Walimatul Ursy putra-putri kami :')."
                InvitationCategory.KELUARGA ->
                    "Ini adalah undangan acara keluarga seperti ulang tahun, wisuda, reuni, atau arisan. Gunakan bahasa yang hangat, akrab, ceria namun tetap sopan sesuai acara."
                InvitationCategory.RAPAT_ORGANISASI ->
                    "Ini adalah undangan resmi rapat warga, komite sekolah, kantor, seminar, atau komunitas. Gunakan bahasa resmi yang lugas, jelas, dan profesional tanpa doa keagamaan khusus kecuali diperlukan."
                InvitationCategory.CUSTOM ->
                    "Ini adalah undangan custom umum yang fleksibel. Susun kalimat pembuka, isi, harapan/keterangan, dan penutup sesuai jenis acara yang tertera pada data."
                else ->
                    "JANGAN mengarang atau memalsukan ayat Al-Qur'an, surat/ayat, atau hadits. Untuk doa, gunakan doa umum berbahasa Indonesia/Jawa yang tulus dan benar secara adab."
            }

            val honoredDisplay = project.honoredPersonName.replace('\n', ' ').trim().let {
                if (project.hasTwoPartners()) "${project.couplePartnerOneName()} & ${project.couplePartnerTwoName()}" else it
            }
            val lineageDisplay = project.binBinti.replace('\n', ' ').trim().let {
                if (project.hasTwoPartners()) "${project.couplePartnerOneLineage()} / ${project.couplePartnerTwoLineage()}" else it
            }

            return """
                Anda adalah asisten penulis undangan profesional Indonesia untuk aplikasi UNDANGAN KITA AI.
                Tugas: Susun teks undangan yang rapi, hangat, dan siap cetak berdasarkan data berikut.

                ATURAN PENTING:
                1. $langInstruction
                2. $styleRule
                3. `openingGreeting` HANYA berisi salam pembuka singkat (misal "Assalamu'alaikum Warahmatullahi Wabarakatuh" atau "Dengan hormat,"). JANGAN menggabungkan kalimat ajakan undangan ke dalam `openingGreeting`.
                4. `bodyText` HANYA berisi kalimat pembuka/ajakan acara. DILARANG KERAS menuliskan daftar jadwal (`Hari/Tanggal:`, `Waktu:`, `Pukul:`, `Jam:`, `Tempat:`, `Alamat:`, `Acara:`) atau kalimat pengantar jadwal terpisah (`Acara tersebut insyaAllah akan diselenggarakan pada:`) di dalam `bodyText`, karena kartu undangan sudah mencetak kotak jadwal resmi tepat di bawahnya!
                5. Pastikan teks ringkas dan proporsional agar tidak terpotong di ukuran kertas ${project.paperSize}.
                6. Pilih `recommendedTemplateId` persis salah satu ID dari daftar berikut yang paling sesuai suasana acara: $availableTemplates
                7. Balas HANYA dengan objek JSON valid berisi field: openingGreeting, bodyText, prayerText, closingText, recommendedTemplateId, recommendationReason.

                DATA ACARA:
                - Kategori: ${category.label}
                - Jenis Acara / Perihal: ${project.subCategory}
                - Tokoh / Penandatangan / Pasangan: $honoredDisplay
                - Keterangan / Jabatan: $lineageDisplay
                - Nomor Surat / Hari: ${project.tahlilDayLabel}
                - Pengundang / Kop Instansi: ${project.hostFamilyName}
                - Hari & Tanggal: ${project.eventDateText}
                - Waktu: ${project.eventTimeText}
                - Tempat: ${project.venueName}
                - Alamat: ${project.venueAddress}
                - Catatan Tambahan: ${project.additionalNotes}
            """.trimIndent()
        }

        fun buildCompletionPrompt(
            project: InvitationProject,
            userInstruction: String,
            gaps: List<InvitationGap>
        ): String {
            val category = InvitationCategory.fromId(project.categoryId)
            val lang = InvitationLanguage.fromId(project.language)
            val langInstruction = if (lang == InvitationLanguage.JV) {
                "Gunakan Bahasa Jawa Krama Inggil yang halus dan santun."
            } else {
                "Gunakan Bahasa Indonesia yang santun, rapi, dan jelas."
            }
            val gapsText = if (gaps.isEmpty()) {
                "Tidak ada kolom kosong utama; periksa kualitas isi dan penuhi permintaan tambahan pengguna."
            } else {
                gaps.joinToString("\n") { "- [${it.fieldKey}] ${it.label}: ${it.detail}" }
            }
            val effectiveInstruction = userInstruction.trim().ifEmpty {
                "Periksa seluruh isi undangan ini. Jika ada bagian, keterangan acara, jadwal, alamat, doa, penutup, atau catatan yang masih kurang, tolong lengkapi semuanya dengan rapi tanpa menghapus data yang sudah benar."
            }
            val targetedAgendaOnly = isTargetedAgendaOnlyInstruction(userInstruction)
            val templateChoices = allFolderTemplatesSummary()
            val modeRule = if (targetedAgendaOnly) {
                "MODE EDIT MINIMAL AKTIF: Pengguna HANYA meminta menambahkan baris 'Acara :' di kotak jadwal. WAJIB isi `eventAgendaText` dengan agenda yang diminta (tanpa awalan 'Acara :'), dan SALIN PERSIS semua field lainnya (`categoryId`, `subCategory`, `title`, `honoredPersonName`, `binBinti`, `hostFamilyName`, `eventDateText`, `eventTimeText`, `venueName`, `venueAddress`, `openingGreeting`, `bodyText`, `prayerText`, `closingText`, `additionalNotes`, `recommendedTemplateId`) dari DATA UNDANGAN SAAT INI tanpa mengubah satu huruf pun!"
            } else {
                "PERTAHANKAN seluruh informasi yang sudah benar pada DATA UNDANGAN SAAT INI (kop surat, tanggal, waktu, tempat, nama, penandatangan, isi) KECUALI bagian yang memang kosong atau secara jelas diminta untuk diubah/ditambahkan pengguna. JANGAN pernah mengarang tanggal, kelurahan, atau pengurus baru jika sudah terisi."
            }

            return """
                Anda adalah Asisten Penyempurna Undangan AI pada aplikasi UNDANGAN KITA AI.
                Tugas Anda adalah mematuhi perintah pengguna dengan tepat saat melengkapi atau menambahkan bagian yang kurang ke dalam undangan yang sudah ada.

                PERMINTAAN PENGGUNA:
                "$effectiveInstruction"

                KEKURANGAN YANG TERDETEKSI OTOMATIS SAAT INI:
                $gapsText

                ATURAN WAJIB:
                1. $langInstruction
                2. $modeRule
                3. `openingGreeting` HANYA berisi salam pembuka singkat (misal "Assalamu'alaikum Warahmatullahi Wabarakatuh"). `bodyText` HANYA kalimat ajakan; DILARANG KERAS menulis ulang daftar jadwal (`Hari/Tanggal:`, `Waktu:`, `Pukul:`, `Tempat:`, `Alamat:`) atau penutup `Hormat kami` di dalam `bodyText` karena kartu sudah menampilkan blok jadwal terpisah tepat di bawahnya!
                4. Kolom `eventAgendaText` adalah baris `Acara : ...` di dalam kotak jadwal (`Hari`, `Tanggal`, `Waktu`, `Tempat`, `Acara`). Jika pengguna meminta menambahkan baris Acara (misal: "Acara : kumpulan Desa"), isi `eventAgendaText` HANYA dengan nama acaranya (misal `"Kumpulan Desa"`).
                5. Jika pengguna meminta menambahkan acara besar baru pada undangan sosial (contoh: kurang "acara khitan" pada syukuran), barulah gabungkan dengan mulus ke `subCategory`, `bodyText`, `honoredPersonName`/`binBinti`, dan `prayerText` sesuai permintaan.
                6. Bila tidak diminta mengganti jenis acara/desain, pertahankan `categoryId` = "${category.id}" dan `recommendedTemplateId` = "${project.templateId}".
                7. Untuk PERNIKAHAN dengan dua mempelai, pisahkan nama Mempelai 1 dan Mempelai 2 dengan baris baru (\n) pada `honoredPersonName`, serta orang tua dengan (\n) pada `binBinti`. Untuk DESA, pertahankan 3 baris Kop Surat pada `hostFamilyName` dipisah (\n).
                8. JANGAN mengarang ayat Al-Qur'an atau hadits palsu. Pastikan teks proporsional untuk cetak ${project.paperSize}.
                9. Pilih `categoryId` dari daftar kategori berikut:
                ${categoryListText()}
                10. Pilih `recommendedTemplateId` dari daftar berikut sesuai folder kategorinya:
                $templateChoices
                11. Pada `addedSummary`, jelaskan singkat (1 kalimat) apa yang ditambahkan sesuai perintah pengguna.

                DATA UNDANGAN SAAT INI:
                - categoryId: ${project.categoryId}
                - subCategory: ${project.subCategory}
                - title: ${project.title}
                - honoredPersonName: ${project.honoredPersonName.replace("\n", " | ")}
                - binBinti: ${project.binBinti.replace("\n", " | ")}
                - hostFamilyName: ${project.hostFamilyName.replace("\n", " | ")}
                - eventDateText: ${project.eventDateText}
                - eventTimeText: ${project.eventTimeText}
                - eventAgendaText: ${project.eventAgendaText}
                - venueName: ${project.venueName}
                - venueAddress: ${project.venueAddress}
                - openingGreeting: ${project.openingGreeting}
                - bodyText: ${project.cleanBodyText()}
                - prayerText: ${project.prayerText}
                - closingText: ${project.closingText}
                - additionalNotes: ${project.additionalNotes}
                - templateId saat ini: ${project.templateId}
            """.trimIndent()
        }

        fun buildQuickCreatePrompt(
            userPrompt: String,
            language: InvitationLanguage,
            preferredFolder: TemplateFolder? = null
        ): String {
            val langInstruction = if (language == InvitationLanguage.JV) {
                "Gunakan Bahasa Jawa Krama Inggil yang halus dan santun."
            } else {
                "Gunakan Bahasa Indonesia yang santun, rapi, dan siap cetak."
            }
            val folderHint = if (preferredFolder != null) {
                "Utamakan kategori yang masuk folder ${preferredFolder.id} (${preferredFolder.label}) bila sesuai permintaan."
            } else {
                "Pilih kategori paling tepat sesuai isi permintaan."
            }

            return """
                Anda adalah Asisten Pembuat Undangan Pintar UNDANGAN KITA AI.
                Buat undangan LENGKAP dari deskripsi singkat pengguna di bawah ini:
                "${userPrompt.trim()}"

                ATURAN:
                1. $langInstruction
                2. $folderHint
                3. Isi seluruh kolom (subCategory, title, honoredPersonName, binBinti, hostFamilyName, eventDateText, eventTimeText, eventAgendaText, venueName, venueAddress, openingGreeting, bodyText, prayerText, closingText, additionalNotes). Jika acara spesifik perlu baris 'Acara :' di jadwal, isi `eventAgendaText`, jika tidak perlu boleh string kosong "". Jika tanggal/alamat belum disebut pengguna, isi contoh wajar yang mudah diedit.
                4. `openingGreeting` hanya berisi salam singkat; `bodyText` hanya berisi kalimat ajakan pembuka (JANGAN tulis ulang jadwal `Hari/Tanggal:`, `Waktu:`, `Pukul:`, `Tempat:`, `Alamat:` di dalam `bodyText` karena sudah ditampilkan pada tabel jadwal tersendiri).
                5. Untuk PERNIKAHAN dua mempelai, pisahkan dua nama mempelai dengan `\n` di `honoredPersonName` dan orang tua dengan `\n` di `binBinti`. Untuk DESA, tulis Kop 3 baris pada `hostFamilyName` dipisah `\n`.
                6. Pilih `categoryId` tepat salah satu dari:
                ${categoryListText()}
                7. Pilih `recommendedTemplateId` tepat salah satu dari daftar sesuai foldernya:
                ${allFolderTemplatesSummary(preferredFolder)}
                8. Pada `addedSummary`, tulis ringkasan singkat undangan dan desain yang dipilih.
            """.trimIndent()
        }

        fun buildRecipientPrompt(
            instructionOrRawNames: String,
            existingNames: List<String>
        ): String {
            val currentList = if (existingNames.isEmpty()) "(kosong)" else existingNames.take(50).joinToString(", ")
            return """
                Anda adalah asisten penyusun daftar tamu undangan di Indonesia.
                Tugas: Rapikan, lengkapi sapaan sopan (seperti Bapak / Ibu / Saudara / Ustadz / Keluarga), hilangkan duplikat, atau buat contoh daftar nama tamu sesuai permintaan pengguna.

                PERMINTAAN / DATA MENTAH PENGGUNA:
                "${instructionOrRawNames.trim()}"

                DAFTAR YANG SUDAH ADA SAAT INI:
                $currentList

                ATURAN:
                1. Balas HANYA dengan objek JSON valid berisi: suggestedListName, recipients (array string maksimal 80 nama), summary.
                2. Setiap nama harus rapi huruf kapitalnya, siap dicetak di kotak "Kepada Yth.".
            """.trimIndent()
        }

        private fun copyResponseSchemaJson(): JSONObject {
            val properties = JSONObject().apply {
                put("openingGreeting", JSONObject().put("type", "STRING"))
                put("bodyText", JSONObject().put("type", "STRING"))
                put("prayerText", JSONObject().put("type", "STRING"))
                put("closingText", JSONObject().put("type", "STRING"))
                put("recommendedTemplateId", JSONObject().put("type", "STRING"))
                put("recommendationReason", JSONObject().put("type", "STRING"))
            }
            val required = JSONArray(
                listOf(
                    "openingGreeting",
                    "bodyText",
                    "prayerText",
                    "closingText",
                    "recommendedTemplateId",
                    "recommendationReason"
                )
            )
            return JSONObject().apply {
                put("type", "OBJECT")
                put("properties", properties)
                put("required", required)
            }
        }

        private fun completionResponseSchemaJson(): JSONObject {
            val fields = listOf(
                "categoryId",
                "subCategory",
                "title",
                "honoredPersonName",
                "binBinti",
                "hostFamilyName",
                "eventDateText",
                "eventTimeText",
                "eventAgendaText",
                "venueName",
                "venueAddress",
                "openingGreeting",
                "bodyText",
                "prayerText",
                "closingText",
                "additionalNotes",
                "recommendedTemplateId",
                "addedSummary"
            )
            val properties = JSONObject().apply {
                fields.forEach { put(it, JSONObject().put("type", "STRING")) }
            }
            return JSONObject().apply {
                put("type", "OBJECT")
                put("properties", properties)
                put("required", JSONArray(fields))
            }
        }

        private fun recipientResponseSchemaJson(): JSONObject {
            val properties = JSONObject().apply {
                put("suggestedListName", JSONObject().put("type", "STRING"))
                put(
                    "recipients",
                    JSONObject().apply {
                        put("type", "ARRAY")
                        put("items", JSONObject().put("type", "STRING"))
                    }
                )
                put("summary", JSONObject().put("type", "STRING"))
            }
            return JSONObject().apply {
                put("type", "OBJECT")
                put("properties", properties)
                put("required", JSONArray(listOf("suggestedListName", "recipients", "summary")))
            }
        }

        fun buildRestRequestBody(
            prompt: String,
            includeResponseSchema: Boolean = true,
            responseSchemaJson: JSONObject = copyResponseSchemaJson()
        ): String {
            val generationConfig = JSONObject().apply {
                put("responseMimeType", "application/json")
                if (includeResponseSchema) {
                    put("responseSchema", responseSchemaJson)
                }
                put("maxOutputTokens", 4096)
            }
            val contents = JSONArray().put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                }
            )
            return JSONObject().apply {
                put("contents", contents)
                put("generationConfig", generationConfig)
            }.toString()
        }

        fun extractTextFromRestResponse(responseJson: String): String {
            val root = JSONObject(responseJson)
            val candidates = root.optJSONArray("candidates")
                ?: throw IllegalStateException("Respons Gemini API kosong.")
            if (candidates.length() == 0) {
                throw IllegalStateException("Gemini tidak mengembalikan kandidat jawaban.")
            }
            val parts = candidates.getJSONObject(0)
                .optJSONObject("content")
                ?.optJSONArray("parts")
                ?: throw IllegalStateException("Konten jawaban Gemini tidak ditemukan.")
            val textBuilder = StringBuilder()
            for (i in 0 until parts.length()) {
                textBuilder.append(parts.getJSONObject(i).optString("text"))
            }
            val raw = textBuilder.toString().trim()
            if (raw.isBlank()) throw IllegalStateException("Teks respons Gemini kosong.")
            return raw
        }

        private fun extractJsonObject(raw: String): JSONObject =
            runCatching { JSONObject(raw) }.getOrElse {
                val start = raw.indexOf('{')
                val end = raw.lastIndexOf('}')
                if (start in 0 until end) {
                    JSONObject(raw.substring(start, end + 1))
                } else {
                    throw it
                }
            }

        fun parseAiResponseJson(jsonString: String, project: InvitationProject): AiGeneratedInvitationCopy {
            val category = InvitationCategory.fromId(project.categoryId)
            val json = extractJsonObject(jsonString)
            val rawTemplateId = json.optString("recommendedTemplateId", project.templateId)
            val folderTemplates = TemplateCatalog.templatesInFolder(category.folder())
            val validTemplateId = folderTemplates.firstOrNull { it.id == rawTemplateId }?.id
                ?: TemplateCatalog.defaultTemplateForCategory(category).id
            val (cleanGreeting, cleanBody) = sanitizeGreetingAndBody(
                rawGreeting = json.optString("openingGreeting", project.openingGreeting),
                rawBody = json.optString("bodyText", project.bodyText),
                fallbackGreeting = project.openingGreeting,
                fallbackBody = project.cleanBodyText()
            )

            return AiGeneratedInvitationCopy(
                openingGreeting = cleanGreeting,
                bodyText = cleanBody,
                prayerText = json.optString("prayerText", project.prayerText),
                closingText = json.optString("closingText", project.closingText),
                recommendedTemplateId = validTemplateId,
                recommendationReason = json.optString(
                    "recommendationReason",
                    "Desain direkomendasikan sesuai tema acara."
                )
            )
        }

        fun parseCompletedInvitationJson(
            jsonString: String,
            fallbackProject: InvitationProject
        ): AiCompletedInvitationResult {
            val json = extractJsonObject(jsonString)
            val requestedCategoryId = json.optString("categoryId", fallbackProject.categoryId).trim().uppercase()
            val resolvedCategory = InvitationCategory.entries.firstOrNull { it.id == requestedCategoryId }
                ?: InvitationCategory.fromId(fallbackProject.categoryId)

            val folderTemplates = TemplateCatalog.templatesInFolder(resolvedCategory.folder())
            val rawTemplateId = json.optString("recommendedTemplateId", fallbackProject.templateId).trim()
            val validTemplateId = folderTemplates.firstOrNull { it.id == rawTemplateId }?.id
                ?: folderTemplates.firstOrNull { it.id == fallbackProject.templateId }?.id
                ?: TemplateCatalog.defaultTemplateForCategory(resolvedCategory).id

            fun nonBlankOr(key: String, fallback: String): String =
                json.optString(key, "").trim().ifEmpty { fallback }

            val rawAgenda = json.optString("eventAgendaText", fallbackProject.eventAgendaText)
            val normalizedAgenda = normalizeAgendaValue(rawAgenda).ifEmpty { fallbackProject.normalizedEventAgenda() }
            val (cleanGreeting, cleanBody) = sanitizeGreetingAndBody(
                rawGreeting = json.optString("openingGreeting", fallbackProject.openingGreeting),
                rawBody = json.optString("bodyText", fallbackProject.bodyText),
                fallbackGreeting = fallbackProject.openingGreeting,
                fallbackBody = fallbackProject.cleanBodyText()
            )

            return AiCompletedInvitationResult(
                categoryId = resolvedCategory.id,
                subCategory = nonBlankOr("subCategory", fallbackProject.subCategory),
                title = nonBlankOr("title", fallbackProject.title),
                honoredPersonName = nonBlankOr("honoredPersonName", fallbackProject.honoredPersonName),
                binBinti = json.optString("binBinti", fallbackProject.binBinti).trim(),
                hostFamilyName = nonBlankOr("hostFamilyName", fallbackProject.hostFamilyName),
                eventDateText = nonBlankOr("eventDateText", fallbackProject.eventDateText),
                eventTimeText = nonBlankOr("eventTimeText", fallbackProject.eventTimeText),
                eventAgendaText = normalizedAgenda,
                venueName = nonBlankOr("venueName", fallbackProject.venueName),
                venueAddress = json.optString("venueAddress", fallbackProject.venueAddress).trim(),
                openingGreeting = cleanGreeting,
                bodyText = cleanBody,
                prayerText = json.optString("prayerText", fallbackProject.prayerText).trim(),
                closingText = nonBlankOr("closingText", fallbackProject.closingText).trim(),
                additionalNotes = json.optString("additionalNotes", fallbackProject.additionalNotes).trim(),
                recommendedTemplateId = validTemplateId,
                addedSummary = nonBlankOr(
                    "addedSummary",
                    "Bagian yang kurang berhasil dilengkapi oleh AI."
                )
            )
        }

        fun parseRecipientAssistJson(jsonString: String): AiRecipientAssistResult {
            val json = extractJsonObject(jsonString)
            val arr = json.optJSONArray("recipients") ?: JSONArray()
            val names = buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotBlank()) add(item)
                }
            }.distinct().take(200)
            return AiRecipientAssistResult(
                suggestedListName = json.optString("suggestedListName", "Daftar Tamu AI").trim().ifEmpty { "Daftar Tamu AI" },
                recipients = names,
                summary = json.optString("summary", "Berhasil menyusun ${names.size} nama penerima.")
            )
        }
    }
}

class GeminiRestException(
    val httpCode: Int,
    override val message: String,
    val isModelOrTransientRetryable: Boolean,
    cause: Throwable? = null
) : Exception(message, cause)
