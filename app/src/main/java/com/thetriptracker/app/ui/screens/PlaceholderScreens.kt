package com.thetriptracker.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thetriptracker.app.ui.components.EmptyState
import com.thetriptracker.app.ui.theme.Space
import com.thetriptracker.app.ui.theme.Trip
import com.thetriptracker.app.ui.theme.TripIcons
import com.thetriptracker.app.ui.theme.TripType

/** Page layout shared by the screens: a title row (with optional back and action) and scrolling content. */
@Composable
fun ScreenScaffold(
    title: String,
    onBack: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = if (onBack == null) Space.l else Space.s, end = Space.s, top = Space.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(TripIcons.Back, contentDescription = "Back", tint = Trip.colors.ink)
                }
            }
            Text(title, style = TripType.screenTitle, color = Trip.colors.ink, modifier = Modifier.weight(1f))
            action?.invoke()
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.m),
            content = content,
        )
    }
}

/*
 * Placeholder screens for the navigation shell (Phase 0). Each is replaced by the real screen in
 * its phase (see docs/development-plan.md).
 */

@Composable
fun MapScreen() = ScreenScaffold(title = "Trip map") {
    EmptyState("No pins yet", "Expenses show up here with where they happened.")
}

@Composable
fun BalancesScreen() = ScreenScaffold(title = "Balances") {
    EmptyState("You're all square", "Nobody owes anybody.")
}
