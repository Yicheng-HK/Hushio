package org.hushio.app.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

@Immutable
enum class HushioLanguage(
    val code: String,
    val nativeLabel: String,
    val locale: Locale,
    val isRtl: Boolean = false,
) {
    ZH("zh", "简体中文", Locale.SIMPLIFIED_CHINESE),
    EN("en", "English", Locale.ENGLISH),
    FR("fr", "Français", Locale.FRENCH),
    ES("es", "Español", Locale.forLanguageTag("es")),
    RU("ru", "Русский", Locale.forLanguageTag("ru")),
    AR("ar", "العربية", Locale.forLanguageTag("ar"), isRtl = true);

    val layoutDirection: LayoutDirection
        get() = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    companion object {
        const val SYSTEM_CODE = "system"

        val StoredOptions: List<String> = listOf(SYSTEM_CODE) + entries.map { it.code }

        fun resolve(storedCode: String): HushioLanguage = when (storedCode) {
            SYSTEM_CODE, "" -> fromLocale(Locale.getDefault())
            else -> entries.firstOrNull { it.code == storedCode } ?: fromLocale(Locale.getDefault())
        }

        fun fromLocale(locale: Locale): HushioLanguage = when (locale.language.lowercase(Locale.ROOT)) {
            "zh" -> ZH
            "fr" -> FR
            "es" -> ES
            "ru" -> RU
            "ar" -> AR
            else -> EN
        }
    }
}
