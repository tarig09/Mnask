package com.example.i18n

enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val isRtl: Boolean,
    val ttsLanguageTag: String
) {
    AR("ar", "العربية", true, "ar-SA"),
    EN("en", "English", false, "en-US"),
    FR("fr", "Français", false, "fr-FR"),
    UR("ur", "اردو", true, "ur-PK");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: AR
    }
}
