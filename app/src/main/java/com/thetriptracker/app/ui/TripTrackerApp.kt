package com.thetriptracker.app.ui

import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.thetriptracker.app.domain.model.Categories
import com.thetriptracker.app.domain.model.TripState
import com.thetriptracker.app.ui.activity.ActivityScreen
import com.thetriptracker.app.ui.expense.ExpenseDetailSheet
import com.thetriptracker.app.ui.expense.ExpenseFormViewModel
import com.thetriptracker.app.ui.expense.ExpenseSheet
import com.thetriptracker.app.ui.screens.BalancesScreen
import com.thetriptracker.app.ui.screens.MapScreen
import com.thetriptracker.app.ui.session.DriveAccessScreen
import com.thetriptracker.app.ui.session.LoadingScreen
import com.thetriptracker.app.ui.session.Session
import com.thetriptracker.app.ui.session.SessionViewModel
import com.thetriptracker.app.ui.session.SignInScreen
import com.thetriptracker.app.ui.settings.SettingsScreen
import com.thetriptracker.app.ui.components.BannerTone
import com.thetriptracker.app.ui.components.StatusBanner
import com.thetriptracker.app.domain.model.OutboxEntry
import com.thetriptracker.app.domain.model.OutboxKind
import com.thetriptracker.app.domain.model.TripInfo
import com.thetriptracker.app.ui.format.formatMoney
import com.thetriptracker.app.ui.theme.Trip
import com.thetriptracker.app.ui.theme.TripIcons
import com.thetriptracker.app.ui.trip.MembersScreen
import com.thetriptracker.app.ui.trip.TripDashboard
import com.thetriptracker.app.ui.trip.TripViewModel
import com.thetriptracker.app.ui.trips.CreateTripScreen
import com.thetriptracker.app.ui.trips.TripListScreen
import kotlinx.serialization.Serializable

// Top-level routes.
@Serializable object TripListRoute
@Serializable object CreateTripRoute
@Serializable data class TripRoute(val tripId: String)
@Serializable data class MembersRoute(val tripId: String)
@Serializable object SettingsRoute

// Tabs inside an open trip.
@Serializable object DashboardRoute
@Serializable object MapRoute
@Serializable object BalancesRoute
@Serializable object ActivityRoute

private fun Tab.route(): Any = when (this) {
    Tab.DASHBOARD -> DashboardRoute
    Tab.MAP -> MapRoute
    Tab.BALANCES -> BalancesRoute
    Tab.ACTIVITY -> ActivityRoute
}

/** The app's top level: sign-in and the Drive gate first, then the trips. */
@Composable
fun TripTrackerApp(session: SessionViewModel = hiltViewModel()) {
    val ui by session.ui.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        session.onDriveConsent(it.data)
    }

    when (val s = ui.session) {
        Session.Loading -> LoadingScreen()
        Session.SignedOut -> SignInScreen(
            busy = ui.busy,
            error = ui.error,
            configured = session.isConfigured,
            onSignIn = { activity?.let(session::signIn) },
        )
        is Session.NeedsDrive -> DriveAccessScreen(
            error = ui.error,
            onAllow = { consent.launch(IntentSenderRequest.Builder(s.consent.intentSender).build()) },
            onSignOut = session::signOut,
        )
        is Session.Ready -> MainNavigation()
    }
}

@Composable
private fun MainNavigation() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = TripListRoute, modifier = Modifier.background(Trip.colors.background)) {
        composable<TripListRoute> {
            TripListScreen(
                onCreate = { nav.navigate(CreateTripRoute) },
                onOpenTrip = { nav.navigate(TripRoute(it)) },
                onOpenSettings = { nav.navigate(SettingsRoute) },
            )
        }
        composable<CreateTripRoute> {
            CreateTripScreen(
                onBack = { nav.popBackStack() },
                onCreated = { tripId -> nav.navigate(TripRoute(tripId)) { popUpTo<TripListRoute>() } },
            )
        }
        composable<TripRoute> {
            val trip: TripViewModel = hiltViewModel()
            val form: ExpenseFormViewModel = hiltViewModel()
            TripShell(
                trip = trip,
                form = form,
                onBack = { nav.popBackStack() },
                onMembers = { nav.navigate(MembersRoute(trip.tripId)) },
            )
        }
        composable<MembersRoute> { MembersScreen(onBack = { nav.popBackStack() }) }
        composable<SettingsRoute> { SettingsScreen(onBack = { nav.popBackStack() }) }
    }
}

/** "Couldn't add Fuel (₹500). The trip has already ended." (docs/ui-screens.md, "Banners"). */
internal fun rejectedMessage(entry: OutboxEntry, categoryName: String, trip: TripInfo): String {
    val what = "${entry.note.ifBlank { categoryName }} (${formatMoney(entry.amountMinor, trip.currency)})"
    val action = when (entry.kind) {
        OutboxKind.ADD -> "Couldn't add $what."
        OutboxKind.EDIT -> "Couldn't save your change to $what."
        OutboxKind.DELETE -> "Couldn't delete $what."
    }
    val reason = if (trip.state != TripState.ACTIVE) "The trip has already ended." else "The server didn't accept it."
    return "$action $reason"
}

/** Offline and waiting-to-sync strips (docs/offline-and-sync.md). Nothing shows when all is synced. */
@Composable
private fun SyncBanners(online: Boolean, pending: Int) {
    val waiting = if (pending == 1) "1 change waiting to sync" else "$pending changes waiting to sync"
    when {
        !online && pending > 0 -> StatusBanner(TripIcons.CloudOff, "You're offline. $waiting.")
        !online -> StatusBanner(TripIcons.CloudOff, "You're offline. Changes sync when you're back.")
        pending > 0 -> StatusBanner(TripIcons.Clock, waiting.replaceFirstChar { it.uppercase() } + ".")
    }
}

/** An open trip: its tabs, the bottom bar, the add/edit expense sheet and the expense details. */
@Composable
private fun TripShell(trip: TripViewModel, form: ExpenseFormViewModel, onBack: () -> Unit, onMembers: () -> Unit) {
    val tripInfo by trip.trip.collectAsStateWithLifecycle()
    val members by trip.members.collectAsStateWithLifecycle()
    val expenses by trip.expenses.collectAsStateWithLifecycle()
    val categories by trip.categories.collectAsStateWithLifecycle()
    val summary by trip.summary.collectAsStateWithLifecycle()
    val formState by form.form.collectAsStateWithLifecycle()
    val online by trip.online.collectAsStateWithLifecycle()
    val pending by trip.pendingCount.collectAsStateWithLifecycle()
    val rejected by trip.rejected.collectAsStateWithLifecycle()
    val uploadingReceipts by trip.uploadingReceipts.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val destination = entry?.destination
    val currentTab = Tab.entries.firstOrNull { tab -> destination?.hasRoute(tab.route()::class) == true } ?: Tab.DASHBOARD
    var openExpenseId by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = Trip.colors.background,
        contentColor = Trip.colors.ink,
        bottomBar = {
            BottomBar(
                current = currentTab,
                onSelect = { tab ->
                    nav.navigate(tab.route()) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                onAdd = { form.startNew(members) },
            )
        },
    ) { padding ->
        // The banners sit under the status bar; the screens below then skip their own status bar padding.
        Column(Modifier.fillMaxSize().background(Trip.colors.background).padding(bottom = padding.calculateBottomPadding()).statusBarsPadding()) {
            SyncBanners(online = online, pending = pending)
            tripInfo?.let { t ->
                rejected.forEach { r ->
                    StatusBanner(
                        icon = TripIcons.Close,
                        text = rejectedMessage(r, Categories.find(r.categoryId, categories).name, t),
                        tone = BannerTone.WARNING,
                        action = "Dismiss",
                        onAction = { trip.dismissRejected(r) },
                    )
                }
            }
            Box(Modifier.weight(1f)) {
            NavHost(navController = nav, startDestination = DashboardRoute) {
                composable<DashboardRoute> {
                    TripDashboard(
                        trip = tripInfo,
                        summary = summary,
                        members = members,
                        expenses = expenses,
                        categories = categories,
                        myUid = trip.myUid,
                        onBack = onBack,
                        onMembers = onMembers,
                        onOpenExpense = { openExpenseId = it.id },
                        uploadingReceipts = uploadingReceipts,
                    )
                }
                composable<MapRoute> { MapScreen() }
                composable<BalancesRoute> { BalancesScreen() }
                composable<ActivityRoute> {
                    val activity by trip.activity.collectAsStateWithLifecycle()
                    ActivityScreen(activity, members, categories, tripInfo?.currency ?: "INR", trip.myUid)
                }
            }
            }
        }
    }

    val t = tripInfo
    val open = expenses?.firstOrNull { it.id == openExpenseId && !it.deleted }
    if (t != null && open != null && !formState.open) {
        ExpenseDetailSheet(
            expense = open,
            category = Categories.find(open.categoryId, categories),
            members = members,
            myUid = trip.myUid,
            currency = t.currency,
            canChange = open.paidBy == trip.myUid && t.state == TripState.ACTIVE,
            onEdit = { form.startEdit(open, t.currency) },
            onDelete = {
                form.delete(open)
                openExpenseId = null
            },
            onDismiss = { openExpenseId = null },
            receiptUploading = open.id in uploadingReceipts,
        )
    }
    if (t != null && formState.open) {
        ExpenseSheet(viewModel = form, trip = t, members = members, categories = categories, myUid = trip.myUid)
    }
}
