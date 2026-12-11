package com.thetriptracker.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Colour tokens, mirroring docs/brand.md. If this file and brand.md ever disagree, fix this file.
 * Light-only extras (hairline, card border, muted, track, text on teal) are in brand.md, "Other light-theme tokens".
 */
@Immutable
data class CategoryColors(val chip: Color, val chipText: Color, val pin: Color)

/** Category colours by colour key: the six defaults and the six custom-category colours (brand.md). */
@Immutable
class CategoryPalette(private val byKey: Map<String, CategoryColors>) {
    /** Unknown keys fall back to Other. */
    operator fun get(colorKey: String): CategoryColors = byKey[colorKey] ?: byKey.getValue("other")
}

@Immutable
data class TripColors(
    val isDark: Boolean,
    /** App background. */
    val background: Color,
    /** Cards and the bottom bar. */
    val surface: Color,
    /** Sheets and inputs. */
    val raised: Color,
    /** Borders, dividers, unselected chips. */
    val hairline: Color,
    val cardBorder: Color,
    /** Primary text. */
    val ink: Color,
    /** Secondary text. */
    val secondary: Color,
    /** Placeholders and metadata. */
    val muted: Color,
    /** Brand teal: active states, links, selected chips. */
    val primary: Color,
    /** Text on a teal fill. */
    val onPrimary: Color,
    /** The one orange action per screen. */
    val cta: Color,
    /** Navy label and icon on the orange action, in both themes (brand rule 1). */
    val onCta: Color,
    /** The total-spent card. */
    val totalCard: Color,
    val onTotalCard: Color,
    val owed: Color,
    val owe: Color,
    val warning: Color,
    val pending: Color,
    val progressTrack: Color,
    val categories: CategoryPalette,
)

private val Navy = Color(0xFF12263A)
private val Orange = Color(0xFFFF7A45)

val LightTripColors = TripColors(
    isDark = false,
    background = Color(0xFFF6F1E7),
    surface = Color(0xFFFFFFFF),
    raised = Color(0xFFFFFFFF),
    hairline = Color(0xFFE4DDCF),
    cardBorder = Color(0xFFEDE7DA),
    ink = Navy,
    secondary = Color(0xFF5B6B7B),
    muted = Color(0xFF7A8896),
    primary = Color(0xFF0E9F8E),
    onPrimary = Color(0xFF06222A), // dark text: white on teal fails contrast
    cta = Orange,
    onCta = Navy,
    totalCard = Navy,
    onTotalCard = Color(0xFFF6F1E7),
    owed = Color(0xFF1F9D57),
    owe = Color(0xFFE5484D),
    warning = Color(0xFFF5A524),
    pending = Color(0xFF8A97A5),
    progressTrack = Color(0x2412263A), // navy at 14%
    categories = CategoryPalette(
        mapOf(
            "fuel" to CategoryColors(Color(0xFFFDEBC8), Color(0xFF7A4A06), Color(0xFFBA7517)),
            "food" to CategoryColors(Color(0xFFFFE0D6), Color(0xFF8A2F12), Color(0xFFD85A30)),
            "stay" to CategoryColors(Color(0xFFE4E1FB), Color(0xFF3C3489), Color(0xFF534AB7)),
            "fun" to CategoryColors(Color(0xFFFBE0EC), Color(0xFF72243E), Color(0xFFD4537E)),
            "transport" to CategoryColors(Color(0xFFDCEBFA), Color(0xFF0C447C), Color(0xFF378ADD)),
            "other" to CategoryColors(Color(0xFFE8E6DF), Color(0xFF444441), Color(0xFF888780)),
            "green" to CategoryColors(Color(0xFFDDF1E4), Color(0xFF1E5E37), Color(0xFF2E9B5A)),
            "brown" to CategoryColors(Color(0xFFEFE3D6), Color(0xFF5C3D1E), Color(0xFF8C6239)),
            "cyan" to CategoryColors(Color(0xFFD6F0F5), Color(0xFF0F5866), Color(0xFF1D93A8)),
            "lime" to CategoryColors(Color(0xFFEEF4CF), Color(0xFF4D5A0F), Color(0xFF8A9B1E)),
            "violet" to CategoryColors(Color(0xFFF3DDF7), Color(0xFF5F2468), Color(0xFF9C3FAE)),
            "slate" to CategoryColors(Color(0xFFE1E6EE), Color(0xFF2E3D52), Color(0xFF5B6F8C)),
        ),
    ),
)

val DarkTripColors = TripColors(
    isDark = true,
    background = Color(0xFF0B1722),
    surface = Navy,
    raised = Color(0xFF1A3350),
    hairline = Color(0xFF24415A),
    cardBorder = Color(0xFF1C3550),
    ink = Color(0xFFF3EFE6),
    secondary = Color(0xFFA9B6C3),
    muted = Color(0xFF7B8A99),
    primary = Color(0xFF2BC3AF),
    onPrimary = Color(0xFF06222A),
    cta = Orange,
    onCta = Navy,
    totalCard = Color(0xFF1A3350),
    onTotalCard = Color(0xFFF3EFE6),
    owed = Color(0xFF3DD68C),
    owe = Color(0xFFFF6B70),
    warning = Color(0xFFFFB84D),
    pending = Color(0xFF9AA8B6),
    progressTrack = Color(0x24FFFFFF),
    categories = CategoryPalette(
        mapOf(
            "fuel" to CategoryColors(Color(0xFF3A2C10), Color(0xFFFAC775), Color(0xFFEF9F27)),
            "food" to CategoryColors(Color(0xFF3D2018), Color(0xFFF5C4B3), Color(0xFFF0724A)),
            "stay" to CategoryColors(Color(0xFF29254F), Color(0xFFCECBF6), Color(0xFF8E86E8)),
            "fun" to CategoryColors(Color(0xFF3F1D2E), Color(0xFFF4C0D1), Color(0xFFE86B96)),
            "transport" to CategoryColors(Color(0xFF14304D), Color(0xFFB5D4F4), Color(0xFF4D9BE8)),
            "other" to CategoryColors(Color(0xFF2B3036), Color(0xFFD3D1C7), Color(0xFF9AA0A6)),
            "green" to CategoryColors(Color(0xFF163626), Color(0xFFB4E5C6), Color(0xFF4CC27E)),
            "brown" to CategoryColors(Color(0xFF33261A), Color(0xFFE3CDB5), Color(0xFFB98A5E)),
            "cyan" to CategoryColors(Color(0xFF123540), Color(0xFFADE3EE), Color(0xFF3FB6CC)),
            "lime" to CategoryColors(Color(0xFF2E3312), Color(0xFFDCE7A3), Color(0xFFB3C53A)),
            "violet" to CategoryColors(Color(0xFF33193A), Color(0xFFE6C2EE), Color(0xFFC06FD2)),
            "slate" to CategoryColors(Color(0xFF222C3A), Color(0xFFC9D3E2), Color(0xFF8FA3BF)),
        ),
    ),
)
