package com.example.i18n

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val isRtl: Boolean
) {
    AR_EG("ar-EG", "المصرية", "Egyptian Arabic", true),
    AR("ar", "العربية الفصحى", "Arabic", true),
    EN("en", "English", "English", false),
    FR("fr", "Français", "French", false),
    ES("es", "Español", "Spanish", false),
    DE("de", "Deutsch", "German", false),
    IT("it", "Italiano", "Italian", false),
    PT("pt", "Português", "Portuguese", false),
    TR("tr", "Türkçe", "Turkish", false),
    RU("ru", "Русский", "Russian", false),
    HI("hi", "हिन्दी", "Hindi", false),
    ZH("zh", "中文", "Chinese", false),
    JA("ja", "日本語", "Japanese", false);

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: AR_EG
        }
    }
}
