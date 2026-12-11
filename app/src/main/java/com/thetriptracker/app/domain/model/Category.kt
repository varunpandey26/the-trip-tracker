package com.thetriptracker.app.domain.model

/**
 * An expense category (docs/expenses-and-splits.md, "Categories"). The six defaults are built into
 * the app; custom ones live in trips/{tripId}/categories. [colorKey] and [iconKey] name a colour
 * and icon from docs/brand.md. Mirrors functions/src/rules.ts.
 */
data class Category(
    val id: String,
    val name: String,
    val colorKey: String,
    val iconKey: String,
    val custom: Boolean,
)

object Categories {
    val DEFAULTS: List<Category> = listOf(
        Category("fuel", "Fuel", "fuel", "fuel", custom = false),
        Category("food", "Food", "food", "food", custom = false),
        Category("stay", "Stay", "stay", "stay", custom = false),
        Category("fun", "Fun", "fun", "fun", custom = false),
        Category("transport", "Transport", "transport", "transport", custom = false),
        Category("other", "Other", "other", "other", custom = false),
    )

    /** One custom category per colour, so a trip has at most six. */
    val CUSTOM_COLORS = listOf("green", "brown", "cyan", "lime", "violet", "slate")
    val CUSTOM_ICONS = listOf("bag", "coffee", "gift", "firstaid", "camera", "plane", "shirt", "drink", "parking", "sparkle")
    const val MAX_NAME = 20

    /** Defaults first, then custom ones in the order they were added. */
    fun all(custom: List<Category>): List<Category> = DEFAULTS + custom

    /** The category for [id]; an unknown id (e.g. a custom one still loading) shows as Other. */
    fun find(id: String, all: List<Category>): Category =
        all.firstOrNull { it.id == id } ?: DEFAULTS.last().copy(id = id)

    fun freeColors(custom: List<Category>): List<String> = CUSTOM_COLORS - custom.map { it.colorKey }.toSet()

    fun freeIcons(custom: List<Category>): List<String> = CUSTOM_ICONS - custom.map { it.iconKey }.toSet()

    fun canAddMore(custom: List<Category>): Boolean = custom.size < CUSTOM_COLORS.size

    /** "Shopping   trips " → "Shopping trips". */
    fun cleanName(name: String): String = name.trim().replace(Regex("\\s+"), " ")

    /** Why [name] can't be used, or null if it can. The server checks the same. */
    fun nameProblem(name: String, custom: List<Category>): String? {
        val clean = cleanName(name)
        return when {
            clean.isEmpty() -> "Give the category a name."
            clean.length > MAX_NAME -> "Keep the name under $MAX_NAME characters."
            all(custom).any { it.name.equals(clean, ignoreCase = true) } -> "There is already a category with that name."
            else -> null
        }
    }
}
