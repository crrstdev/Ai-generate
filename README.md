# Infoku AI Studio

**Infoku AI Studio** adalah aplikasi Android studio produksi video AI otomatis untuk **TikTok, YouTube Shorts, Instagram Reels, dan Facebook Reels**. Aplikasi ini 100% gratis tanpa API berbayar, tanpa sistem kredit, dan tanpa langganan, serta dioptimalkan untuk perangkat Android RAM **4–8 GB** (termasuk **Samsung Galaxy S24 FE**).

---

## Arsitektur & Struktur Project

```
app/src/main/java/com/example/
├── InfokuApplication.kt        # AppContainer DI (Room, AI, TTS, Media3, Model Manager)
├── MainActivity.kt             # Edge-to-edge Compose host
├── ai/
│   ├── HybridAiEngine.kt       # Generator judul, hook, naskah, 5–10 scene, deskripsi & hashtag
│   ├── ImageStudioEngine.kt    # Engine visual hybrid (Open FLUX / HF / Grafis Studio Offline)
│   ├── ModelCompatibilityChecker.kt # Pemeriksa RAM, ARM64, penyimpanan, ONNX & llama.cpp
│   └── ModelDownloadManager.kt # Pengunduh & manajer bobot GGUF / ONNX dari Hugging Face
├── data/
│   ├── local/                  # Room Database (ProjectEntity, SceneEntity, ExportedVideo, ModelAsset)
│   ├── model/                  # Template konten, katalog model open-source, opsi editor
│   └── repository/             # ProjectRepository & DataStore preferences
├── feature/models/
│   └── AiModelsScreen.kt       # Halaman AI Models, status runtime & kompatibilitas
├── media/
│   ├── Media3VideoRenderer.kt  # Pipeline Jetpack Media3 Transformer (9:16, 16:9, 1:1, 720p/1080p)
│   ├── ProceduralBgmGenerator.kt # Generator musik latar WAV offline (tanpa hak cipta)
│   ├── TtsVoiceEngine.kt       # Android TextToSpeech sintesis WAV & waveform PCM
│   └── VideoExportWorker.kt    # WorkManager worker untuk export latar belakang
├── system/
│   └── DeviceTelemetry.kt      # Monitor RAM, CPU, penyimpanan & pembersih cache
└── ui/
    ├── navigation/             # Type-safe Navigation Compose routes
    ├── screens/                # Splash, Home, Create, Storyboard, Image, Video Editor, Voice, Projects, Settings
    ├── theme/                  # Dark Neon Obsidian theme, Space Grotesk & Plus Jakarta Sans
    └── viewmodel/              # StudioViewModel dengan StateFlow & Semaphore pembatas task RAM
```

---

## Fitur Utama

1. **5 Navigasi Utama**: `Home`, `Create`, `Projects`, `AI Models`, `Settings`.
2. **AI Prompt Generator**:
   - Satu prompt langsung menghasilkan **Judul**, **Hook**, **Naskah**, **5–10 Scene**, **Prompt Visual per Scene**, **Deskripsi**, dan **Hashtag Otomatis**.
   - Pilihan rasio `9:16`, `16:9`, `1:1`, dukungan Keyframe Awal/Akhir dari Android Photo Picker, dan 9 template konten (*Berita Indonesia, Berita Teknologi, Edukasi, Sejarah, Dokumenter, Cerita Horor, Fakta Unik, Viral TikTok, Promosi Produk*).
3. **Storyboard Scene Editor**:
   - Edit individual tiap scene, ubah urutan, duplikasi, hapus, generate ulang gambar/suara, tambah scene baru, serta salin cepat deskripsi & hashtag.
4. **Video Editor & Media3 Export MP4**:
   - Timeline multi-scene + grafik kurva animasi (Ken Burns, Zoom In/Out, Pan Left/Right, Fade In, Neon Pulse).
   - Mixer volume narasi + musik latar sintesis offline atau file audio lokal.
   - Subtitle animasi, watermark opsional, render **720p / 1080p (24 / 30 FPS)** ke MP4, simpan otomatis ke `Movies/InfokuAI`, serta pembersih cache otomatis.
5. **Voice Generator**:
   - Android Text-to-Speech Bahasa Indonesia/Inggris dengan pilihan suara perangkat, pengatur kecepatan & pitch, serta waveform PCM.

---

## Ekosistem AI Gratis & Dokumentasi Model

Aplikasi ini tidak bergantung pada OpenAI API, Gemini berbayar, Runway, Kling, atau Pika:

- **Lokal On-Device (100% Offline)**: Engine naskah terstruktur, grafis studio prosedural, Android TTS, BGM sintesis, dan render Media3 berjalan penuh di perangkat tanpa internet.
- **Katalog Model Open-Source (Tab `AI Models`)**:
  - `Qwen 2.5 0.5B Instruct (Q4_K_M)` — GGUF (Min RAM 4 GB)
  - `Llama 3.2 1B Instruct (Q4_K_M)` — GGUF (Min RAM 6 GB, optimal di Galaxy S24 FE 8 GB)
  - `TinyLlama 1.1B Chat v1.0 (Q4_K_M)` — GGUF (Min RAM 4 GB)
  - `All-MiniLM-L6-v2 (INT8)` — ONNX Runtime (Min RAM 4 GB)
  - `Qwen 2.5 0.5B Instruct (ONNX)` — ONNX Runtime (Min RAM 4 GB)
- **Pemeriksa Kompatibilitas Jujur (`ModelCompatibilityChecker`)**:
  - Mengevaluasi RAM perangkat, arsitektur ARM64, ruang penyimpanan bebas, serta mendeteksi ada/tidaknya modul native **ONNX Runtime** atau **llama.cpp (JNI)** secara nyata. Jika modul native belum terpasang, UI secara transparan menampilkan status opsional dan menggunakan fallback lokal / Ollama / Hugging Face gratis.
- **Ollama Lokal / LAN Server**:
  - Hubungkan server Ollama (`GET /api/tags` dan `POST /api/chat`) lewat tab **Settings** atau **AI Models**:
    ```bash
    OLLAMA_HOST=0.0.0.0:11434 ollama serve
    ollama pull qwen2.5:3b
    ```

---

## Cara Menggunakan Secara Offline

1. Buka tab **Create**, pilih template atau tulis prompt video.
2. Aktifkan opsi **Lokal / Offline** (atau pilih mode **Offline Lokal** di **Settings**).
3. Tekan **Generate** untuk membuat judul, naskah, 5–10 scene, ilustrasi studio offline, narasi TTS perangkat, dan subtitle.
4. Edit di **Storyboard** atau **Video Editor**, lalu tekan **Render** untuk menghasilkan file MP4 siap unggah langsung di HP tanpa internet, tanpa VPS, dan tanpa Docker.

---

## Build APK & GitHub Actions CI/CD

### 1. Build Lokal via Terminal / Android Studio
Prasyarat: **JDK 21+** dan Android SDK (Compile SDK 37, Min SDK 24).

```bash
# Jalankan unit test
./gradlew :app:testDebugUnitTest

# Build Debug APK
./gradlew :app:assembleDebug

# Build Release APK
./gradlew :app:assembleRelease
```
Lokasi file APK hasil build:
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK: `app/build/outputs/apk/release/app-release.apk`

### 2. Build Otomatis di GitHub Actions
Workflow tersedia di `.github/workflows/android-build.yml`:
- Berjalan otomatis saat **push ke `main`** atau manual lewat **Actions → Build Infoku AI Studio APK → Run workflow**.
- Menjalankan `:app:testDebugUnitTest`, `:app:assembleDebug`, dan `:app:assembleRelease` (menggunakan secret `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD` jika tersedia, atau keystore sementara otomatis agar build selalu menghasilkan APK siap uji).
- Mengunggah artefak **`Infoku-AI-Studio-APK`** yang berisi Debug & Release APK.

### 3. Cara Install APK di HP Android (Samsung Galaxy S24 FE)
- **Via File Manager (Sideload)**: Unduh `app-debug.apk` (atau `app-release.apk`) dari GitHub Actions Artifacts → pindahkan ke HP → buka file APK → izinkan *Install unknown apps* → pasang.
- **Via ADB**:
  ```bash
  adb install -r app/build/outputs/apk/debug/app-debug.apk
  ```
