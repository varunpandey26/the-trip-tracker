package com.thetriptracker.app.ui.theme

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.thetriptracker.app.R

@OptIn(ExperimentalTextApi::class)
private fun jakarta(weight: Int) = Font(
    resId = R.font.plus_jakarta_sans,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

/** Headings, buttons, big numbers (brand.md). Variable font; only 400 and 500 are used. */
val PlusJakartaSans = FontFamily(jakarta(400), jakarta(500))

@OptIn(ExperimentalTextApi::class)
private fun inter(weight: Int) = Font(
    resId = R.font.inter,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

/** Body, labels, lists (brand.md). Inter v4.1 variable font (OFL, docs/licenses/Inter-OFL.txt). */
val Inter = FontFamily(inter(400), inter(500))

/** Type scale. Two weights only (regular 400, medium 500); money uses tabular figures. */
object TripType {
    private val heading = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Medium)
    private val text = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal)
    private const val TABULAR = "tnum"

    /** The total on the dashboard and the amount being typed. */
    val amountHero = heading.copy(fontSize = 40.sp, lineHeight = 46.sp, fontFeatureSettings = TABULAR)
    val amountLarge = heading.copy(fontSize = 32.sp, lineHeight = 38.sp, fontFeatureSettings = TABULAR)
    val amount = heading.copy(fontSize = 18.sp, lineHeight = 24.sp, fontFeatureSettings = TABULAR)
    val screenTitle = heading.copy(fontSize = 26.sp, lineHeight = 32.sp)
    val sheetTitle = heading.copy(fontSize = 22.sp, lineHeight = 28.sp)
    val title = heading.copy(fontSize = 17.sp, lineHeight = 22.sp)
    val button = heading.copy(fontSize = 15.sp, lineHeight = 20.sp)
    val body = text.copy(fontSize = 15.sp, lineHeight = 21.sp)
    val bodyStrong = body.copy(fontWeight = FontWeight.Medium)
    val label = text.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
    val small = text.copy(fontSize = 12.sp, lineHeight = 16.sp)
    val money = body.copy(fontFeatureSettings = TABULAR)
}
