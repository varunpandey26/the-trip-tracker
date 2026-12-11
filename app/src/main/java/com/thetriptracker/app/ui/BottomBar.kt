package com.thetriptracker.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thetriptracker.app.ui.theme.Trip
import com.thetriptracker.app.ui.theme.TripIcons
import com.thetriptracker.app.ui.theme.TripType

enum class Tab(val label: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", TripIcons.Dashboard),
    MAP("Map", TripIcons.Map),
    BALANCES("Balances", TripIcons.Balances),
    ACTIVITY("Activity", TripIcons.Activity),
}

/** Bottom bar: Dashboard, Map, the raised orange Add button, Balances, Activity (ui-screens.md). */
@Composable
fun BottomBar(current: Tab?, onSelect: (Tab) -> Unit, onAdd: () -> Unit) {
    val c = Trip.colors
    Column(Modifier.fillMaxWidth().background(c.surface).navigationBarsPadding()) {
        HorizontalDivider(color = c.hairline, thickness = 1.dp)
        Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
            TabItem(Tab.DASHBOARD, current, onSelect)
            TabItem(Tab.MAP, current, onSelect)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .offset(y = (-14).dp)
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(c.cta)
                        .clickable(role = Role.Button, onClick = onAdd)
                        .semantics { contentDescription = "Add expense" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(TripIcons.Plus, contentDescription = null, tint = c.onCta, modifier = Modifier.size(28.dp))
                }
            }
            TabItem(Tab.BALANCES, current, onSelect)
            TabItem(Tab.ACTIVITY, current, onSelect)
        }
    }
}

@Composable
private fun RowScope.TabItem(tab: Tab, current: Tab?, onSelect: (Tab) -> Unit) {
    val active = tab == current
    val color = if (active) Trip.colors.primary else Trip.colors.secondary
    Column(
        Modifier
            .weight(1f)
            .height(64.dp)
            .clickable(role = Role.Tab) { onSelect(tab) }
            .semantics { selected = active }
            .padding(top = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(tab.icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        Text(tab.label, style = TripType.small, color = color)
    }
}
