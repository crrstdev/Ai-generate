package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class AspectRatioOption(
    val label: String,
    val ratioFloat: Float,
    val width720: Int,
    val height720: Int,
    val width1080: Int,
    val height1080: Int,
    val platformHint: String,
) {
    PORTRAIT_9_16("9:16", 9f / 16f, 720, 1280, 1080, 1920, "TikTok / Reels / Shorts"),
    LANDSCAPE_16_9("16:9", 16f / 9f, 1280, 720, 1920, 1080, "YouTube / Presentasi"),
    SQUARE_1_1("1:1", 1f, 720, 720, 1080, 1080, "Feed IG / Facebook"),
}

@Serializable
enum class ResolutionOption(val label: String, val badge: String) {
    HD_720P("720p", "Hemat RAM"),
    FHD_1080P("1080p", "Ultra Tajam"),
}

@Serializable
enum class FpsOption(val fps: Int, val label: String) {
    FPS_24(24, "24 FPS (Sinematik)"),
    FPS_30(30, "30 FPS (Halus)"),
}

@Serializable
enum class SceneTransition(val label: String) {
    ZOOM_IN("Zoom In"),
    ZOOM_OUT("Zoom Out"),
    PAN_LEFT("Geser Kiri"),
    PAN_RIGHT("Geser Kanan"),
    KEN_BURNS("Ken Burns"),
    FADE_IN("Fade Transisi"),
    PULSE("Neon Pulse"),
}

@Serializable
enum class SubtitleStyle(val label: String) {
    VIRAL_YELLOW("Kuning Viral"),
    NEON_CYBER("Neon Cyber"),
    MINIMAL_WHITE("Minimalis Putih"),
    NEWS_TICKER("Ticker Berita"),
}

@Serializable
enum class SubtitleAnimation(val label: String) {
    POP("Pop Dinamis"),
    FADE("Fade Halus"),
    HIGHLIGHT("Sorot Kata"),
    TYPEWRITER("Ketik Cepat"),
}

@Serializable
enum class BgmPreset(val label: String, val mood: String) {
    NONE("Tanpa Musik", "Hanya narasi suara"),
    CYBER_PULSE("Cyber Pulse", "Teknologi & futuristik"),
    NEWS_TENSION("News Tension", "Investigasi & berita"),
    CINEMATIC_AMBIENT("Cinematic Ambient", "Dokumenter & sejarah"),
    VIRAL_BEAT("Viral Beat", "Energi TikTok & promo"),
    DARK_HORROR("Dark Horror", "Misteri & mencekam"),
    CUSTOM_FILE("Audio Perangkat", "Pilih file audio lokal"),
}

@Serializable
enum class AiProviderMode(val label: String, val subtitle: String) {
    HYBRID_AUTO("Hybrid Auto", "Ollama / HF jika aktif, otomatis lokal offline"),
    LOCAL_ON_DEVICE("Lokal Perangkat", "100% offline, hemat RAM, tanpa internet"),
    OLLAMA_SERVER("Ollama Server", "Model LLM lokal / jaringan LAN (Gratis)"),
    HUGGING_FACE("Hugging Face", "Model open-source HF gratis"),
}

enum class AiPipelineStage(val label: String, val progress: Float) {
    IDLE("Siap memproduksi", 0f),
    GENERATING_TITLE("1/7 Membuat judul & hook...", 0.14f),
    GENERATING_SCRIPT("2/7 Menyusun naskah lengkap...", 0.28f),
    SPLITTING_SCENES("3/7 Membagi 5–10 scene otomatis...", 0.42f),
    CREATING_VISUAL_PROMPTS("4/7 Merancang prompt gambar tiap scene...", 0.56f),
    GENERATING_IMAGES("5/7 Menghasilkan ilustrasi visual...", 0.72f),
    GENERATING_VOICE("6/7 Mensintesis narasi suara TTS...", 0.86f),
    GENERATING_SUBTITLES("7/7 Menyusun subtitle & timeline...", 0.96f),
    COMPLETED("Produksi selesai!", 1f),
}
