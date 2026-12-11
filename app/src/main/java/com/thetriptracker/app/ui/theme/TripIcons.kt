package com.thetriptracker.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * App icons in the Tabler style used by the mockups: 24px grid, 2px round stroke.
 * Tint with `Icon(tint = …)`. Add icons here as screens need them.
 */
object TripIcons {

    private fun stroke(name: String, vararg paths: String, width: Float = 2f): ImageVector {
        val builder = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        for (d in paths) {
            builder.addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return builder.build()
    }

    private fun circle(cx: Float, cy: Float, r: Float) =
        "M${cx - r},$cy a$r,$r 0 1,0 ${2 * r},0 a$r,$r 0 1,0 ${-2 * r},0"

    val Dashboard = stroke(
        "Dashboard",
        "M5 4h4a1 1 0 0 1 1 1v6a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1z",
        "M15 4h4a1 1 0 0 1 1 1v2a1 1 0 0 1-1 1h-4a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1z",
        "M5 16h4a1 1 0 0 1 1 1v2a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1v-2a1 1 0 0 1 1-1z",
        "M15 12h4a1 1 0 0 1 1 1v6a1 1 0 0 1-1 1h-4a1 1 0 0 1-1-1v-6a1 1 0 0 1 1-1z",
    )
    val Map = stroke("Map", "M3 7l6-3 6 3 6-3v13l-6 3-6-3-6 3z", "M9 4v13M15 7v13")
    val Plus = stroke("Plus", "M12 5v14M5 12h14", width = 2.6f)
    val Balances = stroke("Balances", "M7 20h10M12 4v16M5 7h14", "M5 7l-3 6a3 3 0 0 0 6 0z", "M19 7l-3 6a3 3 0 0 0 6 0z")
    val Activity = stroke("Activity", circle(12f, 12f, 9f), "M12 7v5l3 2")
    val Settings = stroke(
        "Settings",
        "M4 6h8M16 6h4M4 12h2M10 12h10M4 18h11M19 18h1",
        circle(14f, 6f, 2f), circle(8f, 12f, 2f), circle(17f, 18f, 2f),
    )
    val Back = stroke("Back", "M15 6l-6 6 6 6")
    val Check = stroke("Check", "M5 12l5 5L20 7")
    val CloudOff = stroke("CloudOff", "M3 3l18 18", "M18 18H7a5 5 0 0 1-.9-9.9M9.6 5.6A6 6 0 0 1 18 9a4.5 4.5 0 0 1 2.4 7.6")
}
