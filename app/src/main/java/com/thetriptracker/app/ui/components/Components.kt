package com.thetriptracker.app.ui.components

import androidx.compose.foundation.BorderStroke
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
