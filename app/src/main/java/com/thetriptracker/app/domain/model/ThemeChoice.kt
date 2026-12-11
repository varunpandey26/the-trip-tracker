package com.thetriptracker.app.domain.model

/** Appearance chosen in Settings (ui-screens.md): follow the phone, or always light / dark. */
enum class ThemeChoice {
    SYSTEM, LIGHT, DARK;

    fun isDark(systemIsDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemIsDark
        LIGHT -> false
        DARK -> true
    }
}
