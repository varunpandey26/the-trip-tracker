package com.thetriptracker.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.thetriptracker.app.ui.components.EmptyState
import com.thetriptracker.app.ui.components.Pill
import com.thetriptracker.app.ui.components.TripCard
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
fun DashboardScreen(onOpenSettings: () -> Unit) {
    ScreenScaffold(
        title = "Dashboard",
        action = {
            IconButton(onClick = onOpenSettings) {
                Icon(TripIcons.Settings, contentDescription = "Settings", tint = Trip.colors.ink)
            }
        },
    ) {
        // A sample of the total-spent card, to check the theme in light and dark.
        TripCard(Modifier.fillMaxWidth(), color = Trip.colors.totalCard) {
            Text("Total spent", style = TripType.label, color = Trip.colors.onTotalCard.copy(alpha = 0.75f))
            Text("₹0", style = TripType.amountLarge, color = Trip.colors.onTotalCard)
            Spacer(Modifier.height(Space.s))
            LinearProgressIndicator(
                progress = { 0f },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = Trip.colors.primary,
                trackColor = Trip.colors.onTotalCard.copy(alpha = 0.14f),
                strokeCap = StrokeCap.Round,
                drawStopIndicator = {},
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            val cat = Trip.colors.categories
            Pill("Fuel", cat.fuel.chip, cat.fuel.chipText)
            Pill("Food", cat.food.chip, cat.food.chipText)
            Pill("Stay", cat.stay.chip, cat.stay.chipText)
            Pill("Fun", cat.fun_.chip, cat.fun_.chipText)
        }
        EmptyState("No expenses yet", "Tap the plus to add the first one.")
    }
}

@Composable
fun MapScreen() = ScreenScaffold(title = "Trip map") {
    EmptyState("No pins yet", "Expenses show up here with where they happened.")
}

@Composable
fun BalancesScreen() = ScreenScaffold(title = "Balances") {
    EmptyState("You're all square", "Nobody owes anybody.")
}

@Composable
fun ActivityScreen() = ScreenScaffold(title = "Activity") {
    EmptyState("Nothing here yet", "Every expense, edit and settlement shows up here.")
}

@Composable
fun AddExpensePlaceholder() {
    Text("Add expense", style = TripType.screenTitle, color = Trip.colors.ink)
    Text("Adding expenses arrives in Phase 3.", style = TripType.body, color = Trip.colors.secondary)
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.CenterVertically) {
        Icon(TripIcons.CloudOff, contentDescription = null, tint = Trip.colors.pending, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(2.dp))
        Text("Works offline too.", style = TripType.small, color = Trip.colors.muted)
    }
}
