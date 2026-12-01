package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(
    val code: String,
    val amharicLabel: String,
    val englishLabel: String,
    val shortLabel: String
) {
    AMHARIC("am", "አማርኛ", "Amharic", "አማ"),
    ENGLISH("en", "English", "English", "EN");

    fun pick(amharic: String, english: String): String =
        if (this == ENGLISH) english else amharic
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.AMHARIC }

@Composable
fun bilingual(amharic: String, english: String): String =
    LocalAppLanguage.current.pick(amharic, english)
