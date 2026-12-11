package com.thetriptracker.app.ui.session

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thetriptracker.app.R
import com.thetriptracker.app.ui.components.PrimaryButton
import com.thetriptracker.app.ui.components.QuietButton
import com.thetriptracker.app.ui.theme.Space
import com.thetriptracker.app.ui.theme.Trip
import com.thetriptracker.app.ui.theme.TripIcons
import com.thetriptracker.app.ui.theme.TripType

/** The brand pin on its teal circle (the launcher icon artwork). */
@Composable
fun Logo(size: Dp = 88.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(Color(0xFF0E9F8E)), contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, modifier = Modifier.size(size * 1.5f))
    }
}

@Composable
private fun CenteredPage(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Trip.colors.background).safeDrawingPadding().padding(Space.l),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        content = content,
    )
}

@Composable
fun LoadingScreen() = CenteredPage {
    CircularProgressIndicator(color = Trip.colors.primary)
}

/** Google sign-in is the only login (docs/product-overview.md). */
@Composable
fun SignInScreen(busy: Boolean, error: String?, configured: Boolean, onSignIn: () -> Unit) = CenteredPage {
    Logo()
    Spacer(Modifier.height(Space.l))
    Text("The Trip Tracker", style = TripType.screenTitle, color = Trip.colors.ink)
    Spacer(Modifier.height(Space.xs))
    Text("Split the trip. Keep the friends.", style = TripType.body, color = Trip.colors.secondary)
    Spacer(Modifier.height(Space.xl))
    if (!configured) {
        Message("Sign-in isn't set up in this build. Add google.webClientId to local.properties.")
    } else {
        PrimaryButton(if (busy) "Signing in…" else "Continue with Google", onClick = onSignIn, enabled = !busy, modifier = Modifier.fillMaxWidth())
    }
    Spacer(Modifier.height(Space.m))
    Text(
        "You'll also be asked to let the app save a copy of your trips in your Google Drive.",
        style = TripType.small,
        color = Trip.colors.muted,
        textAlign = TextAlign.Center,
    )
    if (error != null) {
        Spacer(Modifier.height(Space.m))
        Message(error)
    }
}

/** The full-screen block when Drive access is missing (ui-screens.md, "Banners"). */
@Composable
fun DriveAccessScreen(error: String?, onAllow: () -> Unit, onSignOut: () -> Unit) = CenteredPage {
    Icon(TripIcons.Lock, contentDescription = null, tint = Trip.colors.warning, modifier = Modifier.size(40.dp))
    Spacer(Modifier.height(Space.m))
    Text("Drive access needed", style = TripType.screenTitle, color = Trip.colors.ink)
    Spacer(Modifier.height(Space.s))
    Text(
        "The Trip Tracker keeps a copy of each trip in your own Google Drive, so it's never lost. " +
            "It can only see the files it creates.",
        style = TripType.body,
        color = Trip.colors.secondary,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(Space.l))
    PrimaryButton("Allow access", onClick = onAllow, modifier = Modifier.fillMaxWidth())
    QuietButton("Sign out", onClick = onSignOut)
    if (error != null) {
        Spacer(Modifier.height(Space.s))
        Message(error)
    }
}

@Composable
private fun Message(text: String) {
    Text(text, style = TripType.label, color = Trip.colors.owe, textAlign = TextAlign.Center)
}
