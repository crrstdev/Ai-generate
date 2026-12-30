package com.example.ai

import com.example.data.local.StudioSettings
import com.example.data.model.AiProviderMode
import com.example.data.model.ContentTemplate
import com.example.data.model.SceneTransition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

@Serializable
data class GeneratedSceneDraft(
    val title: String,
    val narration: String,
    val subtitle: String,
    val imagePrompt: String,
    val durationMs: Long = 4500L,
    val transition: String = SceneTransition.KEN_BURNS.name,
)

@Serializable
data class GeneratedVideoPlan(
    val title: String,
    val hookLine: String,
    val description: String = "",
    val hashtags: String = "",
    val fullScript: String,
    val scenes: List<GeneratedSceneDraft>,
    val engineUsed: String,
)

data class OllamaProbeResult(
    val reachable: Boolean,
    val models: List<String>,
    val message: String,
)

class HybridAiEngine(private val httpClient: OkHttpClient) {

    private val jsonParser = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val aiClient: OkHttpClient by lazy {
        httpClient.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    suspend fun probeOllama(baseUrl: String): OllamaProbeResult = withContext(Dispatchers.IO) {
        val normalized = baseUrl.trim().trimEnd('/')
        if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
            return@withContext OllamaProbeResult(false, emptyList(), "URL harus diawali http:// atau https://")
        }
        runCatching {
            val req = Request.Builder().url("$normalized/api/tags").get().build()
            aiClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext OllamaProbeResult(false, emptyList(), "Server merespons HTTP ${resp.code}")
                }
                val body = resp.body?.string().orEmpty()
                val root = JSONObject(body)
                val arr = root.optJSONArray("models") ?: JSONArray()
                val names = buildList {
                    for (i in 0 until arr.length()) {
                        val name = arr.optJSONObject(i)?.optString("name").orEmpty()
                        if (name.isNotBlank()) add(name)
                    }
                }
                if (names.isEmpty()) {
                    OllamaProbeResult(true, emptyList(), "Terhubung ke Ollama, namun belum ada model terpasang.")
                } else {
                    OllamaProbeResult(true, names, "Terhubung! ${names.size} model lokal siap digunakan.")
                }
            }
        }.getOrElse { err ->
            OllamaProbeResult(
                reachable = false,
                models = emptyList(),
                message = "Ollama tidak terdeteksi (${err.localizedMessage ?: "cek IP/port 11434"}).",
            )
        }
    }

    suspend fun generateVideoPlan(
        prompt: String,
        template: ContentTemplate,
        sceneCount: Int,
        settings: StudioSettings,
        languageCode: String = "id",
    ): GeneratedVideoPlan = withContext(Dispatchers.IO) {
        val clampedCount = sceneCount.coerceIn(5, 10)
        val cleanPrompt = prompt.trim().ifBlank { template.samplePrompt }

        when (settings.aiProviderMode) {
            AiProviderMode.LOCAL_ON_DEVICE -> {
                generateOnDevicePlan(cleanPrompt, template, clampedCount, languageCode)
            }
            AiProviderMode.OLLAMA_SERVER -> {
                tryOllamaPlan(cleanPrompt, template, clampedCount, settings, languageCode)
                    ?: generateOnDevicePlan(cleanPrompt, template, clampedCount, languageCode, fallbackReason = "Ollama offline -> Lokal")
            }
            AiProviderMode.HUGGING_FACE -> {
                tryHuggingFacePlan(cleanPrompt, template, clampedCount, settings, languageCode)
                    ?: generateOnDevicePlan(cleanPrompt, template, clampedCount, languageCode, fallbackReason = "HF sibuk -> Lokal")
            }
            AiProviderMode.HYBRID_AUTO -> {
                tryOllamaPlan(cleanPrompt, template, clampedCount, settings, languageCode)
                    ?: tryHuggingFacePlan(cleanPrompt, template, clampedCount, settings, languageCode)
                    ?: generateOnDevicePlan(cleanPrompt, template, clampedCount, languageCode)
            }
        }
    }

    private fun buildStructuredInstruction(
        prompt: String,
        template: ContentTemplate,
        sceneCount: Int,
        languageCode: String,
    ): String {
        val langLabel = if (languageCode == "en") "English" else "Bahasa Indonesia yang natural, engaging, dan cocok untuk voice-over TikTok/Reels/Shorts"
        return """
Anda adalah sutradara video AI di Infoku AI Studio.
Buat rencana produksi video pendek kategori "${template.name}" dari topik: "$prompt".
Gunakan bahasa: $langLabel.
Balas HANYA JSON valid tanpa markdown dengan struktur persis:
{
  "title": "Judul singkat menarik maks 60 karakter",
  "hookLine": "Kalimat pembuka 3 detik pertama yang memancing rasa ingin tahu",
  "description": "Deskripsi caption menarik 1-2 kalimat untuk TikTok/Reels/Shorts",
  "hashtags": "#infokuaistudio #fyp #kontenai #trending",
  "scenes": [
    {
      "title": "Judul scene singkat",
      "narration": "Narasi voice-over 1-2 kalimat padat (10-20 kata)",
      "subtitle": "Teks subtitle ringkas siap tampil di layar",
      "imagePrompt": "Detailed English visual prompt for cinematic illustration, ${template.visualTag}",
      "durationMs": 4500
    }
  ]
}
Wajib tepat $sceneCount objek di dalam array "scenes".
        """.trimIndent()
    }

    private fun tryOllamaPlan(
        prompt: String,
        template: ContentTemplate,
        sceneCount: Int,
        settings: StudioSettings,
        languageCode: String,
    ): GeneratedVideoPlan? {
        val baseUrl = settings.ollamaUrl.trim().trimEnd('/')
        if (baseUrl.isBlank()) return null
        return runCatching {
            val payload = JSONObject().apply {
                put("model", settings.ollamaModel.ifBlank { "qwen2.5:3b" })
                put("stream", false)
                put("format", "json")
                put(
                    "messages",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put("content", buildStructuredInstruction(prompt, template, sceneCount, languageCode))
                        }
                    )
                )
            }
            val body = payload.toString().toRequestBody("application/json".toMediaType())
            val req = Request.Builder().url("$baseUrl/api/chat").post(body).build()
            aiClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val raw = resp.body?.string() ?: return null
                val messageContent = JSONObject(raw).optJSONObject("message")?.optString("content").orEmpty()
                parsePlanJson(messageContent, template, sceneCount, "Ollama (${settings.ollamaModel})")
            }
        }.getOrNull()
    }

    private fun tryHuggingFacePlan(
        prompt: String,
        template: ContentTemplate,
        sceneCount: Int,
        settings: StudioSettings,
        languageCode: String,
    ): GeneratedVideoPlan? {
        if (settings.huggingFaceToken.isBlank()) return null
        return runCatching {
            val model = settings.huggingFaceTextModel.ifBlank { "Qwen/Qwen2.5-7B-Instruct" }
            val payload = JSONObject().apply {
                put("model", model)
                put(
                    "messages",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put("content", buildStructuredInstruction(prompt, template, sceneCount, languageCode))
                        }
                    )
                )
                put("max_tokens", 1400)
                put("temperature", 0.7)
            }
            val body = payload.toString().toRequestBody("application/json".toMediaType())
            val req = Request.Builder()
                .url("https://router.huggingface.co/v1/chat/completions")
                .addHeader("Authorization", "Bearer ${settings.huggingFaceToken}")
                .post(body)
                .build()
            aiClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val raw = resp.body?.string() ?: return null
                val content = JSONObject(raw)
                    .optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    .orEmpty()
                parsePlanJson(content, template, sceneCount, "Hugging Face ($model)")
            }
        }.getOrNull()
    }

    private fun parsePlanJson(
        rawContent: String,
        template: ContentTemplate,
        targetCount: Int,
        engineName: String,
    ): GeneratedVideoPlan? {
        val start = rawContent.indexOf('{')
        val end = rawContent.lastIndexOf('}')
        if (start == -1 || end <= start) return null
        val jsonSlice = rawContent.substring(start, end + 1)
        val obj = JSONObject(jsonSlice)
        val title = obj.optString("title").ifBlank { "${template.name}: Sorotan Utama" }
        val hook = obj.optString("hookLine").ifBlank { template.hookFormula }
        val arr = obj.optJSONArray("scenes") ?: return null
        if (arr.length() == 0) return null

        val transitions = SceneTransition.entries
        val scenes = buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val narration = item.optString("narration").trim()
                if (narration.isBlank()) continue
                val subtitle = item.optString("subtitle").ifBlank { narration }
                val imgPrompt = item.optString("imagePrompt").ifBlank {
                    "${template.visualTag}, scene ${i + 1}, dramatic neon studio lighting"
                }
                val duration = item.optLong("durationMs", 4500L).coerceIn(2500L, 12000L)
                add(
                    GeneratedSceneDraft(
                        title = item.optString("title").ifBlank { "Scene ${i + 1}" },
                        narration = narration,
                        subtitle = subtitle,
                        imagePrompt = imgPrompt,
                        durationMs = duration,
                        transition = transitions[i % transitions.size].name,
                    )
                )
            }
        }.take(targetCount)

        if (scenes.isEmpty()) return null
        val fullScript = scenes.joinToString("\n\n") { "[${it.title}] ${it.narration}" }
        val desc = obj.optString("description").ifBlank { "$title — $hook" }
        val tags = obj.optString("hashtags").ifBlank { buildHashtags(title, template) }
        return GeneratedVideoPlan(
            title = title,
            hookLine = hook,
            description = desc,
            hashtags = tags,
            fullScript = fullScript,
            scenes = scenes,
            engineUsed = engineName,
        )
    }

    /**
     * Deterministic, offline-ready Indonesian/English creative synthesis engine.
     * Extracts topic phrases and builds coherent multi-beat storyboard scenes so the app
     * works completely offline with zero paid APIs or subscriptions.
     */
    fun generateOnDevicePlan(
        prompt: String,
        template: ContentTemplate,
        sceneCount: Int,
        languageCode: String,
        fallbackReason: String? = null,
    ): GeneratedVideoPlan {
        val topic = prompt.trim().removeSuffix(".")
        val keywords = extractKeywords(topic)
        val mainSubject = keywords.take(3).joinToString(" ").ifBlank { topic.take(36) }
        val shortTitle = buildTitle(topic, template)
        val transitions = SceneTransition.entries

        val isEn = languageCode == "en"
        val beats: List<Triple<String, String, String>> = if (isEn) {
            listOf(
                Triple("Hook Pembuka", "Stop scrolling! Here is what you need to know about $topic right now.", "Opening close-up cinematic shot about $mainSubject, ${template.visualTag}, high contrast"),
                Triple("Latar Belakang", "It all started when $mainSubject rapidly reshaped how people react and adapt.", "Wide establishing digital landscape depicting $mainSubject, atmospheric depth, ${template.visualTag}"),
                Triple("Fakta Utama", "Data reveals a critical turning point: $topic is accelerating faster than expected.", "Glowing futuristic data HUD visualizing $mainSubject trends, electric blue and purple"),
                Triple("Mekanisme & Proses", "Behind the scenes, key triggers around $mainSubject create a chain reaction across systems.", "Detailed isometric breakdown diagram of $mainSubject, glowing nodes, studio lighting"),
                Triple("Dampak Nyata", "For everyday users and creators, the impact of $topic can be felt immediately.", "Human perspective editorial scene showing impact of $mainSubject, warm and neon rim light"),
                Triple("Sisi Tersembunyi", "Yet few realize there is a crucial detail hidden inside $mainSubject that changes everything.", "Dramatic silhouette spotlight revealing hidden insight about $mainSubject, moody fog"),
                Triple("Studi Kasus", "Look closely at recent real-world developments around $topic as clear proof.", "Editorial newsroom projection screen displaying $mainSubject case study, ultra sharp"),
                Triple("Strategi & Solusi", "The smartest step right now is preparing early and staying informed about $mainSubject.", "Futuristic shield and clarity beam symbolizing smart strategy for $mainSubject"),
                Triple("Prediksi Mendatang", "In the coming months, $topic will define new standards across digital culture.", "Horizon sunrise over cyber skyline representing future of $mainSubject"),
                Triple("Kesimpulan & CTA", "Save this video, share your thoughts in the comments, and follow for more updates!", "Bold minimalist studio end-card glow with neon purple and electric blue waves"),
            )
        } else {
            when (template.id) {
                "berita_teknologi" -> listOf(
                    Triple("Breaking Hook", "Waspada! Perkembangan terbaru mengenai $topic kini menjadi sorotan utama pakar keamanan dan teknologi.", "Cybersecurity alert command center visualizing $mainSubject, neon purple and electric blue glow"),
                    Triple("Kronologi Awal", "Fenomena $mainSubject bermula dari celah sistem modern yang dimanfaatkan secara cepat dalam skala luas.", "Digital network nodes with glowing pulse waves representing $mainSubject, dark obsidian studio"),
                    Triple("Cara Kerja Teknis", "Secara teknis, proses pada $mainSubject menyasar titik krusial yang sering luput dari pemantauan pengguna.", "Isometric holographic server architecture showing $mainSubject mechanism, crisp lighting"),
                    Triple("Skala Dampak", "Akibatnya, berbagai layanan digital dan operasional harian menghadapi tekanan serius dalam waktu singkat.", "Futuristic global connectivity map with highlighted impact zones for $mainSubject"),
                    Triple("Fakta Lapangan", "Laporan terbaru menunjukkan bahwa kesiapan sistem menjadi pembeda utama saat menghadapi $mainSubject.", "Modern tech analyst desk with dual holographic telemetry displays, editorial realism"),
                    Triple("Risiko Pengguna", "Bagi pengguna perangkat harian, kelengahan kecil dapat membuka peluang risiko yang merugikan data pribadi.", "Smartphone security shield hologram floating over dark studio surface, glowing edges"),
                    Triple("Langkah Mitigasi", "Para ahli menyarankan pembaruan rutin, verifikasi berlapis, dan pencadangan data offline secara berkala.", "Glowing neon padlock and encrypted backup vault concept art, clean futuristic style"),
                    Triple("Inovasi Pertahanan", "Di sisi lain, teknologi AI lokal kini mulai dipakai untuk mendeteksi anomali lebih cepat dan mandiri.", "Neural AI core orb scanning data streams in real time, electric blue light trails"),
                    Triple("Proyeksi Ke Depan", "Ke depan, ketahanan digital di sekitar $mainSubject akan menentukan standar baru ekosistem teknologi.", "Panoramic cyber city horizon with bright volumetric beams, ultra detailed"),
                    Triple("Penutup & Diskusi", "Bagaimana menurutmu soal isu ini? Tulis pendapatmu di kolom komentar dan bagikan agar makin banyak yang waspada!", "Sleek dark studio outro frame with glowing neon wave and subtle light flares"),
                )
                "cerita_horor" -> listOf(
                    Triple("Atmosfer Pembuka", "Jangan lewatkan kisah ini jika kamu berani: semua berawal dari kejadian ganjil tentang $topic.", "Eerie midnight mist over shadowy silhouette related to $mainSubject, dark horror cinema"),
                    Triple("Suasana Awal", "Malam itu udara terasa jauh lebih dingin dari biasanya, dan suasana sekitar mendadak sunyi senyap.", "Abandoned lantern path in dense fog, moody deep purple and cold blue rim lighting"),
                    Triple("Pertanda Aneh", "Tepat ketika waktu menunjukkan lewat tengah malam, tanda-tanda aneh di sekitar $mainSubject mulai muncul.", "Dimly lit corridor with subtle distortion shadows and eerie moonlight reflection"),
                    Triple("Ketegangan Meningkat", "Langkah kaki terdengar pelan dari arah belakang, padahal tidak ada seorang pun di lokasi tersebut.", "Dramatic silhouette looking back into dark forest mist, suspenseful volumetric light"),
                    Triple("Titik Puncak", "Saat senter diarahkan lebih dekat, sesuatu yang tak terduga tentang $mainSubject tersingkap di depan mata.", "Intense spotlight beam cutting through darkness revealing mysterious figure silhouette"),
                    Triple("Kesaksian", "Warga sekitar mengaku kejadian serupa bukan pertama kalinya terjadi setiap kabut tebal turun.", "Old weathered wooden sign in mist, atmospheric documentary horror composition"),
                    Triple("Misteri Terungkap", "Di balik cerita itu, tersimpan jejak peristiwa lama yang selama ini sengaja tidak diceritakan.", "Vintage faded journal and glowing dust particles in dark room, mysterious tone"),
                    Triple("Pelarian", "Tanpa berpikir panjang, mereka segera menjauh sebelum suara itu kembali mendekat.", "Fast motion blur night path with cold blue moonlight through trees"),
                    Triple("Refleksi Akhir", "Hingga hari ini, kisah tentang $mainSubject masih menyisakan tanda tanya besar bagi siapa pun yang mendengarnya.", "Still haunting landscape at dawn mist, cinematic deep shadows"),
                    Triple("Penutup Misteri", "Berani datang ke tempat seperti itu? Bagikan cerita ini ke temanmu yang suka uji nyali!", "Minimalist dark horror outro frame with glowing violet smoke"),
                )
                else -> listOf(
                    Triple("Hook 3 Detik", "${template.hookFormula} Kali ini kita bahas tuntas soal $topic.", "High-impact opening hero frame for $mainSubject, ${template.visualTag}, dramatic studio lighting"),
                    Triple("Konteks Utama", "Banyak orang melihat permukaannya saja, padahal $mainSubject menyimpan detail penting yang jarang disadari.", "Wide atmospheric scene introducing $mainSubject, ${template.visualTag}, depth of field"),
                    Triple("Poin Pertama", "Pertama, pahami dulu akar persoalan dari $topic agar kita bisa melihat gambaran besarnya secara jernih.", "Clean conceptual illustration highlighting key aspect of $mainSubject, neon accents"),
                    Triple("Poin Kedua", "Kedua, ada pola menarik di balik $mainSubject yang membuat topik ini relevan untuk dibahas hari ini.", "Dynamic layered infographic visual symbolizing $mainSubject connections"),
                    Triple("Bukti & Ilustrasi", "Jika kita perhatikan lebih dekat, dampak nyata dari $topic terlihat langsung dalam aktivitas sehari-hari.", "Realistic editorial close-up scene representing $mainSubject in action"),
                    Triple("Sudut Pandang Baru", "Hal yang paling mengejutkan adalah bagaimana perubahan kecil pada $mainSubject dapat menghasilkan efek berantai.", "Striking contrast visual with glowing electric blue focal beam on $mainSubject"),
                    Triple("Contoh Nyata", "Sebagai gambaran, penerapan konsep terkait $topic sudah mulai mengubah cara kerja banyak orang.", "Modern creator workspace or real-world showcase of $mainSubject, crisp lighting"),
                    Triple("Rangkuman Inti", "Intinya, memahami $mainSubject lebih awal memberi kita keunggulan besar untuk melangkah lebih siap.", "Minimalist glowing prism emblem summarizing $mainSubject insight"),
                    Triple("Arah Masa Depan", "Tren ini diprediksi terus berkembang pesat dan membuka peluang baru di waktu mendatang.", "Futuristic horizon landscape with glowing purple and cyan pathways"),
                    Triple("Ajakan Bertindak", "Simpan video ini sebagai referensi, tulis pendapatmu di komentar, dan follow untuk konten berikutnya!", "Premium AI studio outro card with glowing neon gradient waves"),
                )
            }
        }

        val selectedBeats = selectEvenly(beats, sceneCount)
        val scenes = selectedBeats.mapIndexed { index, (beatTitle, narration, visualPrompt) ->
            val wordCount = narration.split(Regex("\\s+")).size
            val estimatedDuration = (wordCount * 360L).coerceIn(3500L, 8500L)
            GeneratedSceneDraft(
                title = beatTitle,
                narration = narration,
                subtitle = narration,
                imagePrompt = visualPrompt,
                durationMs = estimatedDuration,
                transition = transitions[index % transitions.size].name,
            )
        }

        val engineLabel = if (fallbackReason != null) {
            "Lokal On-Device ($fallbackReason)"
        } else {
            "Lokal On-Device Engine (Gratis & Offline)"
        }

        val description = if (isEn) {
            "$shortTitle — Watch the full breakdown in seconds. Save & share this insight!"
        } else {
            "$shortTitle — Simak ringkasan lengkapnya dalam hitungan detik. Simpan & bagikan ke temanmu!"
        }
        val hashtags = buildHashtags(topic, template)

        return GeneratedVideoPlan(
            title = shortTitle,
            hookLine = scenes.first().narration,
            description = description,
            hashtags = hashtags,
            fullScript = scenes.joinToString("\n\n") { "[${it.title}] ${it.narration}" },
            scenes = scenes,
            engineUsed = engineLabel,
        )
    }

    private fun buildHashtags(topic: String, template: ContentTemplate): String {
        val kwTags = extractKeywords(topic)
            .take(3)
            .map { "#$it" }
        val catTag = "#" + template.id.replace("_", "")
        return (listOf(catTag, "#infokuaistudio", "#fyp", "#reels", "#shorts") + kwTags)
            .distinct()
            .joinToString(" ")
    }

    private fun selectEvenly(
        beats: List<Triple<String, String, String>>,
        targetCount: Int,
    ): List<Triple<String, String, String>> {
        if (targetCount >= beats.size) return beats
        if (targetCount <= 1) return listOf(beats.first())
        val result = mutableListOf<Triple<String, String, String>>()
        for (i in 0 until targetCount) {
            val idx = ((i.toFloat() / (targetCount - 1)) * (beats.size - 1)).toInt().coerceIn(0, beats.lastIndex)
            result.add(beats[idx])
        }
        return result
    }

    private fun extractKeywords(text: String): List<String> {
        val stopWords = setOf(
            "tentang", "yang", "dan", "di", "ke", "dari", "untuk", "pada", "dengan",
            "adalah", "ini", "itu", "terbaru", "berita", "cara", "fakta", "unik",
            "konten", "viral", "cerita", "promosi", "about", "the", "and", "for", "with",
        )
        return text.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length > 2 && it !in stopWords }
            .distinct()
    }

    private fun buildTitle(topic: String, template: ContentTemplate): String {
        val cleaned = topic.replaceFirstChar { it.uppercase() }
        return if (cleaned.length <= 54) cleaned else "${cleaned.take(51)}..."
    }
}
