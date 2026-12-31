package com.ytmrs.android.voice

data class VoiceModelFile(
    val id: String,
    val urlName: String,
    val installedName: String,
    val compressedBytes: Long,
    val sha256: String,
    val languages: List<String>,
)

data class VoiceLanguageSpec(
    val presetTag: String,
    val languageCode: String,
    val languageLabel: String,
    val pack: VoiceModelFile,
)

const val VOICE_MODELS_BASE_URL =
    "https://huggingface.co/TelegramMessenger/TinyASR/resolve/0b8ad96c026b90e3d47e20fa2b3d7b0c87a68239/models/"

val VOICE_VAD_FILE = VoiceModelFile(
    id = "vad",
    urlName = "silero_vad.onnx.gz",
    installedName = "vad/silero_vad.onnx",
    compressedBytes = 1_936_861L,
    sha256 = "4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13",
    languages = emptyList(),
)

val VOICE_LID_FILE = VoiceModelFile(
    id = "lid",
    urlName = "tinylid.bin.gz",
    installedName = "lid/tinylid.bin",
    compressedBytes = 3_877_996L,
    sha256 = "40237963d6012b31ac8a62a3efe887f0a1a1a07ed6dd99bf0b3e48b739029876",
    languages = emptyList(),
)

val VOICE_PACKS: List<VoiceModelFile> = listOf(
    VoiceModelFile(
        id = "en-es-it-pt",
        urlName = "en-es-it-pt.tzf.gz",
        installedName = "packs/en-es-it-pt.tzf",
        compressedBytes = 32_201_841L,
        sha256 = "7f2dcfcf16abd076769291aff538afa48ae08697c1ec69b90c7b9896f28b2e20",
        languages = listOf("en", "es", "it", "pt"),
    ),
    VoiceModelFile(
        id = "vi",
        urlName = "vi.tzf.gz",
        installedName = "packs/vi.tzf",
        compressedBytes = 36_794_068L,
        sha256 = "57435cb0ccc03aabd571b15fe550dcb5474f7abc75d4e7f541aaa7d5cf6d25fe",
        languages = listOf("vi"),
    ),
    VoiceModelFile(
        id = "ja",
        urlName = "ja.tzf.gz",
        installedName = "packs/ja.tzf",
        compressedBytes = 38_764_152L,
        sha256 = "a45ae9ceefd835f445129186d305162ee40a2c7603b2c8bd762e4a51cbb303d7",
        languages = listOf("ja"),
    ),
    VoiceModelFile(
        id = "ko",
        urlName = "ko.tzf.gz",
        installedName = "packs/ko.tzf",
        compressedBytes = 37_771_646L,
        sha256 = "90628502ceb88b0d06f7d47a0d01f2a2c5be7ff5df940050c8a58837396a24f0",
        languages = listOf("ko"),
    ),
    VoiceModelFile(
        id = "zh",
        urlName = "zh.tzf.gz",
        installedName = "packs/zh.tzf",
        compressedBytes = 37_248_441L,
        sha256 = "87a92276ab44577626e144665c61dcf3b3d750315ee6575c52ce40e12e4fb6ac",
        languages = listOf("zh"),
    ),
    VoiceModelFile(
        id = "fr-de",
        urlName = "fr-de.tzf.gz",
        installedName = "packs/fr-de.tzf",
        compressedBytes = 32_274_593L,
        sha256 = "bad824503ae2250abab9004e36e863746e540209e01200a2294314e185a6b226",
        languages = listOf("fr", "de"),
    ),
)

internal val VOICE_MODEL_CATALOG: List<VoiceModelFile> = VOICE_PACKS + VOICE_VAD_FILE + VOICE_LID_FILE

private fun voicePack(id: String): VoiceModelFile = VOICE_PACKS.first { it.id == id }

val VOICE_LANGUAGE_SPECS: List<VoiceLanguageSpec> = listOf(
    VoiceLanguageSpec("en-US", "en", "English", voicePack("en-es-it-pt")),
    VoiceLanguageSpec("vi-VN", "vi", "Tiếng Việt", voicePack("vi")),
    VoiceLanguageSpec("ja-JP", "ja", "日本語", voicePack("ja")),
    VoiceLanguageSpec("ko-KR", "ko", "한국어", voicePack("ko")),
    VoiceLanguageSpec("zh-CN", "zh", "中文", voicePack("zh")),
    VoiceLanguageSpec("es-ES", "es", "Español", voicePack("en-es-it-pt")),
    VoiceLanguageSpec("fr-FR", "fr", "Français", voicePack("fr-de")),
)

val VOICE_AUTO_CANDIDATES: List<String> = listOf("en", "vi", "ja", "ko", "zh", "es", "fr")

fun voiceSpecForPreset(tag: String?): VoiceLanguageSpec? {
    val normalized = tag?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return VOICE_LANGUAGE_SPECS.firstOrNull { it.presetTag == normalized }
}

fun voiceSpecForLanguage(code: String): VoiceLanguageSpec? {
    val normalized = code.trim().lowercase()
    if (normalized.isEmpty()) return null
    return VOICE_LANGUAGE_SPECS.firstOrNull { it.languageCode == normalized }
}

fun voiceModelUrl(file: VoiceModelFile): String = VOICE_MODELS_BASE_URL + file.urlName

fun missingFilesForDetectionSetup(isInstalled: (String) -> Boolean): List<VoiceModelFile> =
    listOf(VOICE_VAD_FILE, VOICE_LID_FILE).filterNot { isInstalled(it.id) }

fun missingFilesForPinnedLanguage(
    spec: VoiceLanguageSpec,
    isInstalled: (String) -> Boolean,
): List<VoiceModelFile> =
    listOf(VOICE_VAD_FILE, spec.pack).filterNot { isInstalled(it.id) }

fun missingFilesForLanguage(code: String, isInstalled: (String) -> Boolean): List<VoiceModelFile> {
    val spec = voiceSpecForLanguage(code) ?: return emptyList()
    return listOf(VOICE_VAD_FILE, spec.pack).filterNot { isInstalled(it.id) }
}
