package com.thetriptracker.app.data.json

import com.thetriptracker.app.domain.model.ThemeChoice

/** JSON values <-> domain models. Unknown values fall back to a safe default. */

fun themeFromJson(value: String): ThemeChoice = when (value) {
    "light" -> ThemeChoice.LIGHT
    "dark" -> ThemeChoice.DARK
    else -> ThemeChoice.SYSTEM
}

fun ThemeChoice.toJson(): String = when (this) {
    ThemeChoice.SYSTEM -> "system"
    ThemeChoice.LIGHT -> "light"
    ThemeChoice.DARK -> "dark"
}
