package com.thetriptracker.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.thetriptracker.app.ui.theme.Shapes
import com.thetriptracker.app.ui.theme.Space
import com.thetriptracker.app.ui.theme.Trip
import com.thetriptracker.app.ui.theme.TripType

/** A white (light) or midnight (dark) card with a 16px radius. Flat: no shadow. */
@Composable
fun TripCard(
    modifier: Modifier = Modifier,
    color: Color = Trip.colors.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .background(color, Shapes.card)
            .border(1.dp, Trip.colors.cardBorder, Shapes.card)
            .padding(Space.m),
        content = content,
    )
}

/** The one orange action per screen. Navy label in both themes (brand rule 1). */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = Shapes.pill,
        colors = ButtonDefaults.buttonColors(
            containerColor = Trip.colors.cta,
            contentColor = Trip.colors.onCta,
            disabledContainerColor = Trip.colors.hairline,
            disabledContentColor = Trip.colors.muted,
        ),
        contentPadding = PaddingValues(horizontal = Space.l, vertical = Space.s),
    ) { Text(text, style = TripType.button) }
}

/** A secondary action: teal outline pill. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Trip.colors.primary,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = Shapes.pill,
        border = BorderStroke(1.5.dp, color),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        contentPadding = PaddingValues(horizontal = Space.l, vertical = Space.s),
    ) { Text(text, style = TripType.button) }
}

/** A quiet text action such as "Cancel". */
@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp)) {
        Text(text, style = TripType.button, color = Trip.colors.secondary)
    }
}

/** A small rounded status label, e.g. "Active", "2 pending". */
@Composable
fun Pill(text: String, background: Color, content: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        style = TripType.small,
        color = content,
        modifier = modifier
            .background(background, Shapes.pill)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
fun TripTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    supportingText: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = TripType.label) },
        textStyle = TripType.body,
        singleLine = singleLine,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        enabled = enabled,
        supportingText = supportingText?.let { { Text(it, style = TripType.small) } },
        shape = Shapes.input,
        modifier = modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Trip.colors.raised,
            unfocusedContainerColor = Trip.colors.raised,
            focusedBorderColor = Trip.colors.primary,
            unfocusedBorderColor = Trip.colors.hairline,
            focusedLabelColor = Trip.colors.primary,
            unfocusedLabelColor = Trip.colors.secondary,
            cursorColor = Trip.colors.primary,
        ),
    )
}

enum class BannerKind { OFFLINE, NEUTRAL, WARNING, ERROR }

/** A full-width message bar: offline (grey), waiting to sync (neutral), warnings (amber), rejected (red). */
@Composable
fun Banner(text: String, kind: BannerKind, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val c = Trip.colors
    val accent = when (kind) {
        BannerKind.OFFLINE -> c.pending
        BannerKind.NEUTRAL -> c.secondary
        BannerKind.WARNING -> c.warning
        BannerKind.ERROR -> c.owe
    }
    Row(
        modifier
            .fillMaxWidth()
            .background(accent.copy(alpha = if (c.isDark) 0.18f else 0.14f), Shapes.input)
            .padding(horizontal = Space.m, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Text(text, style = TripType.label, color = c.ink)
    }
}

/** An empty state: an invitation with a short line (brand voice). */
@Composable
fun EmptyState(title: String, line: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(Space.l),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Text(title, style = TripType.title, color = Trip.colors.ink, textAlign = TextAlign.Center)
        Text(line, style = TripType.body, color = Trip.colors.secondary, textAlign = TextAlign.Center)
    }
}

/** A bottom sheet in the brand surface colour. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripBottomSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = Shapes.sheet,
        containerColor = Trip.colors.raised,
        contentColor = Trip.colors.ink,
    ) {
        Box(Modifier.navigationBarsPadding()) {
            Column(
                Modifier.fillMaxWidth().padding(start = Space.l, end = Space.l, bottom = Space.l),
                verticalArrangement = Arrangement.spacedBy(Space.m),
                content = content,
            )
        }
    }
}

/** A heading above a group of cards, with an optional text action on the right ("See all"). */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(top = Space.s), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = TripType.title, color = Trip.colors.ink, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(
                action,
                style = TripType.label,
                color = Trip.colors.primary,
                modifier = Modifier
                    .clip(Shapes.pill)
                    .clickable(onClick = onAction)
                    .padding(horizontal = Space.s, vertical = Space.xs),
            )
        }
    }
}

/** Initials in a soft teal circle: members, payers and "paid by". */
@Composable
fun Avatar(name: String, size: Dp = 40.dp, highlighted: Boolean = false) {
    val c = Trip.colors
    Box(
        Modifier.size(size).background(if (highlighted) c.primary else c.primary.copy(alpha = 0.16f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initials(name),
            style = if (size >= 40.dp) TripType.label else TripType.small,
            color = if (highlighted) c.onPrimary else c.primary,
        )
    }
}

fun initials(name: String): String =
    name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

/** A row of options in one pill, the chosen one filled teal (Activity filters). */
@Composable
fun SegmentedFilter(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Trip.colors
    Row(
        modifier
            .fillMaxWidth()
            .background(c.surface, Shapes.pill)
            .border(1.dp, c.cardBorder, Shapes.pill)
            .padding(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 36.dp)
                    .clip(Shapes.pill)
                    .background(if (on) c.primary else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(i) }
                    .semantics { this.selected = on },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = TripType.label, color = if (on) c.onPrimary else c.secondary, maxLines = 1)
            }
        }
    }
}

/** A thin rounded bar. [fraction] is clamped to 0..1. */
@Composable
fun Meter(fraction: Float, color: Color, track: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    Box(modifier.fillMaxWidth().height(height).clip(Shapes.pill).background(track)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(height).clip(Shapes.pill).background(color))
    }
}

/** A round icon button on a card-coloured circle, for header actions. */
@Composable
fun CircleIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val c = Trip.colors
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(c.surface)
            .border(1.dp, c.cardBorder, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = c.ink, modifier = Modifier.size(22.dp))
    }
}

enum class BannerTone { NEUTRAL, WARNING }

/**
 * A full-width strip under the status bar: offline, waiting to sync, refused entries
 * (docs/ui-screens.md, "Banners"). Grey for status, amber for something the person should know.
 */
@Composable
fun StatusBanner(icon: ImageVector, text: String, tone: BannerTone = BannerTone.NEUTRAL, action: String? = null, onAction: () -> Unit = {}) {
    val c = Trip.colors
    val (bg, fg) = when (tone) {
        BannerTone.NEUTRAL -> c.hairline to c.ink
        BannerTone.WARNING -> c.warning.copy(alpha = 0.18f) to c.ink
    }
    Row(
        Modifier.fillMaxWidth().background(bg).padding(horizontal = 20.dp, vertical = 10.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Icon(icon, contentDescription = null, tint = if (tone == BannerTone.WARNING) c.warning else c.secondary, modifier = Modifier.size(18.dp))
        Text(text, style = TripType.label, color = fg, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(
                action,
                style = TripType.label,
                color = c.primary,
                modifier = Modifier.clip(Shapes.pill).clickable(onClick = onAction).padding(horizontal = Space.s, vertical = Space.xs),
            )
        }
    }
}
