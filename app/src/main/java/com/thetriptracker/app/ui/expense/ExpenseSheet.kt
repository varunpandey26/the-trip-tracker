package com.thetriptracker.app.ui.expense

import android.content.ActivityNotFoundException
import android.graphics.BitmapFactory
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.core.net.toUri
import com.thetriptracker.app.ui.components.SecondaryButton
import android.Manifest
import com.thetriptracker.app.ui.components.Avatar
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.text.BasicTextField
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thetriptracker.app.domain.model.Categories
import com.thetriptracker.app.domain.model.Category
import com.thetriptracker.app.domain.model.TripInfo
import com.thetriptracker.app.domain.model.TripMember
import com.thetriptracker.app.domain.model.shortName
import com.thetriptracker.app.ui.components.CategoryChip
import com.thetriptracker.app.ui.components.ChipBase
import com.thetriptracker.app.ui.components.PersonChip
import com.thetriptracker.app.ui.components.PrimaryButton
import com.thetriptracker.app.ui.components.QuietButton
import com.thetriptracker.app.ui.components.TripBottomSheet
import com.thetriptracker.app.ui.components.TripTextField
import com.thetriptracker.app.ui.format.currencySymbol
import com.thetriptracker.app.ui.format.formatMoney
import com.thetriptracker.app.ui.theme.Shapes
import com.thetriptracker.app.ui.theme.Space
import com.thetriptracker.app.ui.theme.Trip
import com.thetriptracker.app.ui.theme.TripIcons
import com.thetriptracker.app.ui.theme.TripType

/**
 * Add or edit an expense (ui-screens.md, "Add expense"): amount, category, note, paid by you,
 * split among, and the automatic location. Saving never waits for the network or the GPS.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseSheet(
    viewModel: ExpenseFormViewModel,
    trip: TripInfo,
    members: List<TripMember>,
    categories: List<Category>,
    myUid: String?,
) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val newCategory by viewModel.newCategory.collectAsStateWithLifecycle()
    val c = Trip.colors
    val custom = categories.filter { it.custom }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        viewModel.onLocationPermissionResult()
    }
    LaunchedEffect(Unit) {
        if (viewModel.shouldAskForLocation()) {
            permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    TripBottomSheet(onDismiss = viewModel::close) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding(),
            verticalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (form.editing == null) "Add expense" else "Edit expense",
                    style = TripType.sheetTitle,
                    color = c.ink,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = viewModel::close) {
                    Icon(TripIcons.Close, contentDescription = "Close", tint = c.secondary)
                }
            }

            AmountField(form.amountText, trip.currency, viewModel::onAmount)

            FieldLabel("Category")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                categories.forEach { cat ->
                    CategoryChip(cat, selected = cat.id == form.categoryId, onClick = { viewModel.onCategory(cat.id) })
                }
                if (Categories.canAddMore(custom)) {
                    ChipBase(
                        text = "New",
                        icon = TripIcons.Plus,
                        background = c.surface,
                        content = c.primary,
                        iconTint = c.primary,
                        border = c.primary,
                        selected = false,
                        onClick = { viewModel.openNewCategory(custom) },
                    )
                }
            }

            TripTextField(
                value = form.note,
                onValueChange = viewModel::onNote,
                label = "Note",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            )

            FieldLabel("Paid by")
            val me = members.firstOrNull { it.uid == myUid }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                Avatar(me?.displayName ?: "You", size = 32.dp, highlighted = true)
                Text("You", style = TripType.bodyStrong, color = c.ink)
            }

            val pool = viewModel.eligible(members)
            val preview = viewModel.splitPreview(trip.currency, members)
            Row(verticalAlignment = Alignment.CenterVertically) {
                FieldLabel("Split among", Modifier.weight(1f))
                Text(splitLine(preview, trip.currency), style = TripType.label, color = c.primary)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                pool.forEach { m ->
                    val name = if (m.uid == myUid) "You" else m.shortName
                    PersonChip(name, selected = m.uid in form.selected, onClick = { viewModel.toggle(m.uid) })
                }
            }

            if (form.editing == null) ReceiptField(form, viewModel)

            LocationLine(form)

            form.error?.let { Text(it, style = TripType.label, color = c.owe) }
            PrimaryButton(
                if (form.editing == null) "Save expense" else "Save changes",
                onClick = { viewModel.save(trip, members) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (newCategory.open) NewCategoryDialog(newCategory, custom, viewModel)
}

/**
 * "Add receipt": take a photo or pick one (no storage permission needed). It is shrunk to about
 * 300 KB at once and uploads in the background after saving (docs/offline-and-sync.md).
 */
@Composable
private fun ReceiptField(form: ExpenseForm, viewModel: ExpenseFormViewModel) {
    val c = Trip.colors
    var cameraUri by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val uri = cameraUri?.toUri()
        if (taken && uri != null) viewModel.onPhoto(uri)
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { viewModel.onPhoto(it) }

    FieldLabel("Receipt")
    val draft = form.receiptDraft
    when {
        form.preparingReceipt -> Text("Preparing the photo…", style = TripType.label, color = c.secondary)
        draft != null -> {
            val thumb = remember(draft) {
                BitmapFactory.decodeFile(draft, BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap()
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                if (thumb != null) {
                    Image(
                        thumb,
                        contentDescription = "Receipt photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text("Photo attached", style = TripType.bodyStrong, color = c.ink)
                    Text("It uploads in the background after you save.", style = TripType.small, color = c.secondary)
                }
                QuietButton("Remove", onClick = viewModel::removeReceipt)
            }
        }
        else -> Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            SecondaryButton(
                "Take photo",
                onClick = {
                    val uri = viewModel.cameraUri()
                    cameraUri = uri.toString()
                    try {
                        camera.launch(uri)
                    } catch (_: ActivityNotFoundException) {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                },
                modifier = Modifier.weight(1f),
            )
            SecondaryButton(
                "Choose photo",
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private fun splitLine(p: SplitPreview, currency: String): String {
    val count = "${p.chosen} of ${p.of}"
    val low = p.lowShare ?: return count
    val each = if (low == p.highShare) formatMoney(low, currency) else "about ${formatMoney(low, currency)}"
    return "$count · $each each"
}

/** The amount, large and centred, with the currency symbol in front. */
@Composable
private fun AmountField(text: String, currency: String, onChange: (String) -> Unit) {
    val c = Trip.colors
    val focus = remember { FocusRequester() }
    Column(
        Modifier
            .fillMaxWidth()
            .background(c.surface, Shapes.card)
            .border(1.dp, c.cardBorder, Shapes.card)
            .padding(vertical = Space.m, horizontal = Space.m),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Amount", style = TripType.label, color = c.secondary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text(currencySymbol(currency), style = TripType.amountHero, color = if (text.isEmpty()) c.muted else c.secondary)
            Spacer(Modifier.width(Space.xs))
            BasicTextField(
                value = text,
                onValueChange = onChange,
                textStyle = TripType.amountHero.copy(color = c.ink),
                singleLine = true,
                cursorBrush = SolidColor(c.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.width(IntrinsicSize.Min).widthIn(min = 28.dp).focusRequester(focus).semantics { contentDescription = "Amount" },
                decorationBox = { inner ->
                    Box {
                        if (text.isEmpty()) Text("0", style = TripType.amountHero, color = c.muted)
                        inner()
                    }
                },
            )
        }
    }
    LaunchedEffect(Unit) { if (text.isEmpty()) focus.requestFocus() }
}

/** The automatic location (docs/location.md): shown, never editable. */
@Composable
private fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = TripType.label, color = Trip.colors.secondary, modifier = modifier.padding(top = Space.xs))
}

/** The automatic location (docs/location.md): shown, never editable. */
@Composable
private fun LocationLine(form: ExpenseForm) {
    val c = Trip.colors
    val editing = form.editing
    val text = when {
        editing != null -> editing.place ?: if (editing.location != null) "Location captured" else "Location not captured"
        form.fix != null -> form.place ?: "Location captured"
        form.lookingForLocation -> "Finding your location…"
        else -> "Location not captured · it saves without it"
    }
    val found = (editing?.location ?: form.fix) != null
    Row(
        Modifier.fillMaxWidth().background(if (found) c.primary.copy(alpha = 0.1f) else c.hairline.copy(alpha = 0.5f), Shapes.pill).padding(horizontal = Space.m, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Icon(TripIcons.Pin, contentDescription = null, tint = if (found) c.primary else c.muted, modifier = Modifier.size(18.dp))
        Text(text, style = TripType.label, color = if (found) c.ink else c.secondary, modifier = Modifier.weight(1f))
        Text("Auto", style = TripType.small, color = c.muted)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewCategoryDialog(state: NewCategoryForm, custom: List<Category>, viewModel: ExpenseFormViewModel) {
    val c = Trip.colors
    AlertDialog(
        onDismissRequest = viewModel::closeNewCategory,
        containerColor = c.raised,
        title = { Text("New category", style = TripType.title, color = c.ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
                TripTextField(
                    value = state.name,
                    onValueChange = viewModel::onCategoryName,
                    label = "Name",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                Text("Colour", style = TripType.label, color = c.secondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Categories.freeColors(custom).forEach { key ->
                        val pin = c.categories[key].pin
                        val picked = key == state.colorKey
                        Box(
                            Modifier
                                .size(36.dp)
                                .border(if (picked) 3.dp else 0.dp, if (picked) c.ink else pin, CircleShape)
                                .clickable(role = Role.RadioButton) { viewModel.onCategoryColor(key) }
                                .semantics { contentDescription = key }
                                .background(pin, CircleShape),
                        )
                    }
                }
                Text("Icon", style = TripType.label, color = c.secondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    val colors = c.categories[state.colorKey ?: "other"]
                    Categories.freeIcons(custom).forEach { key ->
                        val picked = key == state.iconKey
                        Box(
                            Modifier
                                .size(44.dp)
                                .background(if (picked) colors.chip else c.surface, CircleShape)
                                .border(1.dp, if (picked) colors.pin else c.hairline, CircleShape)
                                .clickable(role = Role.RadioButton) { viewModel.onCategoryIcon(key) }
                                .semantics { contentDescription = key },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(TripIcons.category(key), contentDescription = null, tint = if (picked) colors.chipText else c.secondary, modifier = Modifier.size(22.dp))
                        }
                    }
                }
                Text("Everyone on the trip gets it. Adding a category needs a connection.", style = TripType.small, color = c.muted)
                state.error?.let { Text(it, style = TripType.label, color = c.owe) }
            }
        },
        confirmButton = {
            PrimaryButton(if (state.busy) "Adding…" else "Add", onClick = { viewModel.addCategory(custom) }, enabled = !state.busy)
        },
        dismissButton = { QuietButton("Cancel", onClick = viewModel::closeNewCategory) },
    )
}
