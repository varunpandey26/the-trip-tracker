package com.thetriptracker.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thetriptracker.app.domain.model.Category
import com.thetriptracker.app.ui.theme.Shapes
import com.thetriptracker.app.ui.theme.Trip
import com.thetriptracker.app.ui.theme.TripIcons
import com.thetriptracker.app.ui.theme.TripType

/** The category's icon in a round chip of its colour. */
@Composable
fun CategoryBadge(category: Category, size: Dp = 40.dp) {
    val colors = Trip.colors.categories[category.colorKey]
    Box(Modifier.size(size).background(colors.chip, CircleShape), contentAlignment = Alignment.Center) {
        Icon(TripIcons.category(category.iconKey), contentDescription = null, tint = colors.chipText, modifier = Modifier.size(size * 0.5f))
    }
}

/** A selectable category chip: its own colours when picked, quiet when not. */
@Composable
fun CategoryChip(category: Category, selected: Boolean, onClick: () -> Unit) {
    val c = Trip.colors
    val colors = c.categories[category.colorKey]
    ChipBase(
        text = category.name,
        icon = TripIcons.category(category.iconKey),
        background = if (selected) colors.chip else c.surface,
        content = if (selected) colors.chipText else c.secondary,
        iconTint = if (selected) colors.chipText else colors.pin,
        border = if (selected) colors.pin else c.hairline,
        selected = selected,
        onClick = onClick,
    )
}

/**
 * A "split among" chip (brand.md): selected = teal fill with dark text; unselected = hairline fill,
 * muted text, struck through. Filters use it with [strikeWhenOff] = false.
 */
@Composable
fun PersonChip(name: String, selected: Boolean, enabled: Boolean = true, strikeWhenOff: Boolean = true, onClick: () -> Unit) {
    val c = Trip.colors
    ChipBase(
        text = name,
        icon = null,
        background = if (selected) c.primary else c.hairline,
        content = if (selected) c.onPrimary else c.secondary,
        iconTint = Color.Unspecified,
        border = if (selected) c.primary else c.hairline,
        selected = selected,
        strike = strikeWhenOff && !selected,
        onClick = if (enabled) onClick else ({}),
    )
}

@Composable
fun ChipBase(
    text: String,
    icon: ImageVector?,
    background: Color,
    content: Color,
    iconTint: Color,
    border: Color,
    selected: Boolean,
    strike: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .heightIn(min = 40.dp)
            .background(background, Shapes.pill)
            .border(1.dp, border, Shapes.pill)
            .clickable(role = Role.Checkbox, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        Text(
            text,
            style = TripType.label.copy(textDecoration = if (strike) TextDecoration.LineThrough else null),
            color = content,
        )
    }
}
