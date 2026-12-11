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
    val Users = stroke(
        "Users",
        circle(9f, 7f, 4f),
        "M3 21v-2a4 4 0 0 1 4-4h4a4 4 0 0 1 4 4v2",
        "M16 3.13a4 4 0 0 1 0 7.75",
        "M21 21v-2a4 4 0 0 0-3-3.85",
    )
    val Lock = stroke(
        "Lock",
        "M5 13a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2z",
        "M8 11V7a4 4 0 1 1 8 0v4",
    )
    val Share = stroke(
        "Share",
        circle(6f, 12f, 3f),
        circle(18f, 6f, 3f),
        circle(18f, 18f, 3f),
        "M8.7 10.7l6.6-3.4",
        "M8.7 13.3l6.6 3.4",
    )
    val Edit = stroke("Edit", "M4 20h4l10.5-10.5a2.828 2.828 0 1 0-4-4L4 16v4", "M13.5 6.5l4 4")
    val Trash = stroke(
        "Trash",
        "M4 7h16", "M10 11v6", "M14 11v6",
        "M5 7l1 12a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2l1-12",
        "M9 7V4a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v3",
    )
    val Pin = stroke("Pin", circle(12f, 11f, 3f), "M17.657 16.657l-4.243 4.243a2 2 0 0 1-2.827 0l-4.244-4.243a8 8 0 1 1 11.314 0z")
    val Clock = stroke("Clock", circle(12f, 12f, 9f), "M12 7v5l3 3")
    val Close = stroke("Close", "M18 6L6 18", "M6 6l12 12")

    // Category icons (brand.md): the six defaults and the ten custom-category icons.
    private val categoryIcons: Map<String, ImageVector> = mapOf(
        "fuel" to stroke(
            "Fuel",
            "M14 11h1a2 2 0 0 1 2 2v3a1.5 1.5 0 0 0 3 0v-7l-3-3",
            "M4 20V6a2 2 0 0 1 2-2h6a2 2 0 0 1 2 2v14",
            "M3 20h12", "M18 7v1a1 1 0 0 0 1 1h1", "M4 11h10",
        ),
        "food" to stroke("Food", "M19 3v12h-5c-.023-3.681.184-7.406 5-12z", "M19 15v6h-1v-3", "M8 4v17", "M5 4v3a3 3 0 1 0 6 0V4"),
        "stay" to stroke("Stay", circle(7f, 9f, 2f), "M22 17v-3H2", "M2 8v9", "M12 14h10v-2a3 3 0 0 0-3-3h-7z"),
        "fun" to stroke(
            "Fun",
            "M15 5v2", "M15 11v2", "M15 17v2",
            "M5 5h14a2 2 0 0 1 2 2v3a2 2 0 0 0 0 4v3a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-3a2 2 0 0 0 0-4V7a2 2 0 0 1 2-2",
        ),
        "transport" to stroke("Transport", "M4 19L8 5", "M16 5l4 14", "M12 8V6", "M12 13v-2", "M12 18v-2"),
        "other" to stroke("Other", circle(5f, 12f, 1f), circle(12f, 12f, 1f), circle(19f, 12f, 1f)),
        "bag" to stroke(
            "Bag",
            "M6.331 8h11.339a2 2 0 0 1 1.977 2.304l-1.255 8.152a3 3 0 0 1-2.966 2.544H8.574a3 3 0 0 1-2.965-2.544l-1.255-8.152A2 2 0 0 1 6.331 8z",
            "M9 11V6a3 3 0 0 1 6 0v5",
        ),
        "coffee" to stroke(
            "Coffee",
            "M8 3a2.4 2.4 0 0 0-1 2a2.4 2.4 0 0 0 1 2", "M12 3a2.4 2.4 0 0 0-1 2a2.4 2.4 0 0 0 1 2",
            "M3 10h14v5a6 6 0 0 1-6 6H9a6 6 0 0 1-6-6z", "M16.746 16.726a3 3 0 1 0 .252-5.555",
        ),
        "gift" to stroke(
            "Gift",
            "M4 8h16a1 1 0 0 1 1 1v2a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V9a1 1 0 0 1 1-1z", "M12 8v13",
            "M19 12v7a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-7",
            "M7.5 8a2.5 2.5 0 0 1 0-5A4.8 8 0 0 1 12 8a4.8 8 0 0 1 4.5-5a2.5 2.5 0 0 1 0 5",
        ),
        "firstaid" to stroke(
            "FirstAid",
            "M8 8V6a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2",
            "M5 8h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2z",
            "M10 14h4", "M12 12v4",
        ),
        "camera" to stroke(
            "Camera",
            "M5 7h1a2 2 0 0 0 2-2a1 1 0 0 1 1-1h6a1 1 0 0 1 1 1a2 2 0 0 0 2 2h1a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2",
            circle(12f, 13f, 3f),
        ),
        "plane" to stroke("Plane", "M16 10h4a2 2 0 0 1 0 4h-4l-4 7H9l2-7H7l-2 2H2l2-4l-2-4h3l2 2h4L9 3h3z"),
        "shirt" to stroke("Shirt", "M15 4l6 2v5h-3v8a1 1 0 0 1-1 1H7a1 1 0 0 1-1-1v-8H3V6l6-2a3 3 0 0 0 6 0"),
        "drink" to stroke("Drink", "M8 21h8", "M12 15v6", "M17 3l1 7c0 3.012-2.686 5-6 5s-6-1.988-6-5l1-7z", "M6 10a5 5 0 0 1 6 0a5 5 0 0 0 6 0"),
        "parking" to stroke("Parking", "M6 4h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z", "M9 16V8h4a2 2 0 0 1 0 4H9"),
        "sparkle" to stroke(
            "Sparkle",
            "M16 18a2 2 0 0 1 2 2a2 2 0 0 1 2-2a2 2 0 0 1-2-2a2 2 0 0 1-2 2z",
            "M16 6a2 2 0 0 1 2 2a2 2 0 0 1 2-2a2 2 0 0 1-2-2a2 2 0 0 1-2 2z",
            "M9 18a6 6 0 0 1 6-6a6 6 0 0 1-6-6a6 6 0 0 1-6 6a6 6 0 0 1 6 6z",
        ),
    )

    /** The icon for a category's icon key; unknown keys show the Other icon. */
    fun category(iconKey: String): ImageVector = categoryIcons[iconKey] ?: categoryIcons.getValue("other")
}
