package com.example.data.model

enum class ModelRuntimeType(val label: String) {
    LLAMA_CPP_GGUF("llama.cpp (GGUF)"),
    ONNX_RUNTIME("ONNX Runtime (.onnx)"),
}

data class OpenSourceModelCatalogItem(
    val id: String,
    val displayName: String,
    val category: String,
    val runtimeType: ModelRuntimeType,
    val fileName: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val minRamGb: Int,
    val description: String,
    val license: String,
)

object OpenSourceModelCatalog {
    val models: List<OpenSourceModelCatalogItem> = listOf(
        OpenSourceModelCatalogItem(
            id = "qwen25_05b_q4",
            displayName = "Qwen 2.5 0.5B Instruct (Q4_K_M)",
            category = "LLM Naskah Offline",
            runtimeType = ModelRuntimeType.LLAMA_CPP_GGUF,
            fileName = "qwen2.5-0.5b-instruct-q4_k_m.gguf",
            downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
            sizeBytes = 491_000_000L,
            minRamGb = 4,
            description = "Model open-source ultra ringan untuk perangkat RAM 4 GB. Cocok untuk generasi naskah cepat.",
            license = "Apache 2.0",
        ),
        OpenSourceModelCatalogItem(
            id = "llama32_1b_q4",
            displayName = "Llama 3.2 1B Instruct (Q4_K_M)",
            category = "LLM Naskah Offline",
            runtimeType = ModelRuntimeType.LLAMA_CPP_GGUF,
            fileName = "Llama-3.2-1B-Instruct-Q4_K_M.gguf",
            downloadUrl = "https://huggingface.co/bartowski/Llama-3.2-1B-Instruct-GGUF/resolve/main/Llama-3.2-1B-Instruct-Q4_K_M.gguf",
            sizeBytes = 808_000_000L,
            minRamGb = 6,
            description = "Keseimbangan akurasi naskah & hemat RAM untuk Samsung Galaxy S24 FE (8 GB RAM).",
            license = "Llama 3.2 Community",
        ),
        OpenSourceModelCatalogItem(
            id = "tinyllama_11b_q4",
            displayName = "TinyLlama 1.1B Chat v1.0 (Q4_K_M)",
            category = "LLM Ringan",
            runtimeType = ModelRuntimeType.LLAMA_CPP_GGUF,
            fileName = "tinyllama-1.1b-chat-v1.0.Q4_K_M.gguf",
            downloadUrl = "https://huggingface.co/TheBloke/TinyLlama-1.1B-Chat-v1.0-GGUF/resolve/main/tinyllama-1.1b-chat-v1.0.Q4_K_M.gguf",
            sizeBytes = 669_000_000L,
            minRamGb = 4,
            description = "Model komunitas open-source untuk pembuatan prompt visual & ringkasan scene.",
            license = "Apache 2.0",
        ),
        OpenSourceModelCatalogItem(
            id = "all_minilm_l6_onnx",
            displayName = "All-MiniLM-L6-v2 (ONNX)",
            category = "Semantic & Hashtag",
            runtimeType = ModelRuntimeType.ONNX_RUNTIME,
            fileName = "all-MiniLM-L6-v2.onnx",
            downloadUrl = "https://huggingface.co/Xenova/all-MiniLM-L6-v2/resolve/main/onnx/model_quantized.onnx",
            sizeBytes = 23_000_000L,
            minRamGb = 4,
            description = "Model ONNX Runtime super ringkas (~23 MB) untuk klasifikasi topik & pembagian scene.",
            license = "Apache 2.0",
        ),
        OpenSourceModelCatalogItem(
            id = "qwen25_05b_onnx",
            displayName = "Qwen 2.5 0.5B Instruct (ONNX INT4)",
            category = "LLM ONNX Mobile",
            runtimeType = ModelRuntimeType.ONNX_RUNTIME,
            fileName = "qwen2.5-0.5b-instruct-int4.onnx",
            downloadUrl = "https://huggingface.co/onnx-community/Qwen2.5-0.5B-Instruct/resolve/main/onnx/model_q4.onnx",
            sizeBytes = 520_000_000L,
            minRamGb = 6,
            description = "Versi terkuantisasi ONNX Runtime GenAI untuk akselerasi CPU/NNAPI Android.",
            license = "Apache 2.0",
        ),
    )
}
