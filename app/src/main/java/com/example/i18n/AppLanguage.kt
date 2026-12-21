package com.example.i18n

import androidx.compose.runtime.compositionLocalOf

enum class AppLanguage(val code: String, val shortLabel: String, val displayName: String) {
    EN("en", "EN", "English"),
    HI("hi", "हि", "हिन्दी")
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.EN }

/** Bilingual inline helper returning Hindi or English UI label without hiding user-written notes. */
fun bi(lang: AppLanguage, en: String, hi: String): String = when (lang) {
    AppLanguage.EN -> en
    AppLanguage.HI -> hi
}
