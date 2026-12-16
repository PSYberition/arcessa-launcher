package com.psyberition.arcessa.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.psyberition.arcessa.data.CallStep
import com.psyberition.arcessa.data.ContactCalls
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.psyberition.arcessa.R
import com.psyberition.arcessa.data.ContactDetails
import com.psyberition.arcessa.data.ContactEntry
import com.psyberition.arcessa.data.ContactPhotoOption
import com.psyberition.arcessa.data.ContactPhotos
import com.psyberition.arcessa.data.PhotoSource
import com.psyberition.arcessa.data.PictureChoice
import com.psyberition.arcessa.data.mergeContactDetails
import com.psyberition.arcessa.data.ActionOption
import com.psyberition.arcessa.data.ActionStep
import com.psyberition.arcessa.data.ContactAction
import com.psyberition.arcessa.data.ContactActionOptions
import com.psyberition.arcessa.data.LinkedShortcut
import com.psyberition.arcessa.data.HandOrder
import com.psyberition.arcessa.data.LinkedShortcuts
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.heightIn

/**
 * The mini contact card: a big picture and name, a call and a message button per number, the
 * email, postal addresses (tap the address to open it in maps), everything linked to the contact
 * as chips (tap to open, x to unlink), and Open in Contacts / Link / photo-chooser actions.
 * Rows and the linked chips lean to the preferred side like the rest of the launcher (see [Handedness]).
 * When the contact has linked items or several different photos, tapping the picture (or the small
 * button on it) opens [PhotoChooserDialog].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContactCardDialog(
    contact: ContactEntry,
    dir: Directory,
    vm: AppListViewModel,
    onDismiss: () -> Unit,
    onLink: () -> Unit,
    onChoosePhoto: () -> Unit,
) {
    val linked = dir.shownChildren(contact.key)
    val choice = dir.links.photoChoice[contact.key]?.takeIf { it in linked }
    val picks by vm.photoPicks.collectAsState()
    val pick = picks.picks[contact.key]
    // The photos of the contact's raw contacts (Google, WhatsApp, Signal...): with two different ones there is something to choose.
    val photoOptions by produceState(emptyList<ContactPhotoOption>(), contact.key) { value = vm.contactPhotoOptions(contact) }
    val canChoosePicture = linked.isNotEmpty() || ContactPhotos.hasChoice(photoOptions)

    // The contact's own numbers, emails and addresses, plus those of contacts linked to it, without repeats.
    val loadedDetails by produceState<ContactDetails?>(null, contact.key, linked) {
        val all = listOf(contact) + linked.mapNotNull { dir.contact(it) }
        val parts = ArrayList<ContactDetails>()
        for (c in all) parts += vm.contactDetails(c)
        value = mergeContactDetails(parts)
    }
    val details = loadedDetails ?: ContactDetails(emptyList(), emptyList())
    // The dialer and SMS app, to tell which linked shortcuts the Call and Message buttons already cover.
    val systemPackages by produceState<Map<ContactAction, String>?>(null) { value = vm.systemPackages() }

    // Direct calling: ACTION_CALL when CALL_PHONE is granted; otherwise ask once, and fall back to
    // the dialer if it's denied. The number waiting for the permission result.
    var pendingCall by remember(contact.key) { mutableStateOf<String?>(null) }
    val callPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val number = pendingCall
        pendingCall = null
        if (number != null) {
            when (ContactCalls.afterPermissionResult(granted)) {
                CallStep.PlaceDirect -> vm.placeCall(contact, number)
                else -> vm.openDialer(contact, number)
            }
            onDismiss()
        }
    }
    /** Returns true when the card can close now (false while the permission dialog is up). */
    fun call(number: String): Boolean = when (ContactCalls.onTap(vm.hasCallPermission())) {
        CallStep.PlaceDirect -> {
            vm.placeCall(contact, number)
            true
        }
        else -> {
            pendingCall = number
            callPermission.launch(android.Manifest.permission.CALL_PHONE)
            false
        }
    }

    /**
     * Runs [option] for [action]: a shortcut of an app, the direct-call flow, or the SMS app. Returns
     * true when the card can close now.
     */
    fun perform(option: ActionOption, action: ContactAction, number: String): Boolean = when {
        option.shortcutKey != null -> vm.launchContactShortcut(contact, option.shortcutKey)
        action == ContactAction.Call -> call(number)
        else -> vm.launchContactAction(contact, Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null)))
    }

    // The Call/Message chooser waiting for an answer, when the contact has more than one way to do it
    // and no saved default applies.
    var pendingChoice by remember(contact.key) { mutableStateOf<PendingChoice?>(null) }

    /** A tap on Call or Message: one option launches at once, a saved default launches, otherwise ask. */
    fun start(action: ContactAction, number: String): Boolean {
        val options = vm.contactActionOptions(action, dir, contact)
        return when (val step = ContactActionOptions.decide(options, vm.launcherDefaults.value.packageFor(action))) {
            is ActionStep.Launch -> perform(step.option, action, number)
            is ActionStep.Choose -> {
                pendingChoice = PendingChoice(action, number, step.options)
                false
            }
        }
    }

    pendingChoice?.let { pending ->
        ActionChooserSheet(
            title = if (pending.action == ContactAction.Call) "Call with" else "Message with",
            options = pending.options,
            vm = vm,
            onChoose = { option, always ->
                pendingChoice = null
                if (always) vm.setLauncherDefault(pending.action, option.packageName)
                if (perform(option, pending.action, pending.number)) onDismiss()
            },
            onDismiss = { pendingChoice = null },
        )
    }

    LauncherDialog(onDismiss) {
        val leftHanded = LocalHandedness.current == Handedness.Left
        // The photo sits on the thumb side, mirrored for left-handed (#65).
        val photoOnRight = com.psyberition.arcessa.data.Rename.contactPhotoOnRight(leftHanded).let {
            if (LocalLayoutDirection.current == LayoutDirection.Rtl) !it else it
        }
        Column(
            Modifier
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = if (photoOnRight) Alignment.CenterEnd else Alignment.CenterStart) {
            Box {
                Box(
                    Modifier
                        // A contact picture already carries the icon shape; a linked item's icon keeps its rounded box.
                        .then(if (choice == null) Modifier else Modifier.clip(RoundedCornerShape(24.dp)))
                        .then(if (canChoosePicture) Modifier.clickable(onClickLabel = "Choose picture", onClick = onChoosePhoto) else Modifier),
                ) {
                    BigPicture(contact, choice, pick, vm)
                }
                if (canChoosePicture) {
                    RoundIconButton(
                        iconRes = R.drawable.ic_image,
                        description = "Choose picture",
                        onClick = onChoosePhoto,
                        modifier = Modifier.align(Alignment.BottomEnd),
                        size = 34.dp,
                        iconSize = 18.dp,
                    )
                }
            }
            }
            Spacer(Modifier.size(12.dp))
            // Tap the name to choose the contact's name from a picker (#106).
            var pickerOpen by remember(contact.key) { mutableStateOf(false) }
            var editRequests by remember(contact.key) { mutableStateOf(0) }
            InlineRenameName(
                name = contact.name,
                original = contact.originalName,
                onCommit = { vm.renameItem(contact.key, it) },
                onTap = { pickerOpen = true },
                editRequests = editRequests,
                style = dialogTitleStyle(),
                color = LocalSurface.current.content,
                maxLines = 3,
            )
            if (pickerOpen) {
                ContactNamePicker(
                    contact = contact,
                    linked = linked,
                    dir = dir,
                    onPick = { vm.renameItem(contact.key, it); pickerOpen = false },
                    onCustom = { pickerOpen = false; editRequests++ },
                    onDismiss = { pickerOpen = false },
                )
            }

            Spacer(Modifier.size(12.dp))
            for (phone in details.phones) {
                ContactLine(
                    title = phone.number,
                    subtitle = phone.label,
                    actions = {
                        RoundIconButton(R.drawable.ic_call, "Call ${phone.number}", {
                            if (start(ContactAction.Call, phone.number)) onDismiss()
                        })
                        Spacer(Modifier.width(8.dp))
                        RoundIconButton(R.drawable.ic_sms, "Message ${phone.number}", {
                            if (start(ContactAction.Message, phone.number)) onDismiss()
                        })
                    },
                )
            }
            for (email in details.emails) {
                ContactLine(
                    title = email,
                    subtitle = "Email",
                    actions = {
                        RoundIconButton(R.drawable.ic_mail, "Email $email", {
                            if (vm.launchContactAction(contact, Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", email, null)))) onDismiss()
                        })
                    },
                )
            }
            for (address in details.addresses) {
                val open = {
                    if (vm.openContactAddress(contact, address.formatted)) onDismiss()
                }
                ContactLine(
                    title = address.formatted,
                    subtitle = address.label,
                    titleMaxLines = 4,
                    onClick = open,
                    actions = {
                        RoundIconButton(R.drawable.ic_place, "Open ${address.label} address in maps", open)
                    },
                )
            }

            val system = systemPackages
            // Wait for the numbers and the system apps, so nothing shows up and then disappears again.
            if (linked.isNotEmpty() && loadedDetails != null && system != null) {
                val split = remember(linked, system, details.phones.isNotEmpty(), dir) {
                    LinkedShortcuts.split(linked, { vm.linkedShortcut(dir, it) }, system, hasButtons = details.phones.isNotEmpty())
                }
                var showCovered by remember(contact.key) { mutableStateOf(false) }
                Spacer(Modifier.size(14.dp))
                val handedness = LocalHandedness.current
                Text(
                    "Linked",
                    Modifier.fillMaxWidth(),
                    color = LocalSurface.current.contentMuted,
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = handedness.textAlign,
                )
                Spacer(Modifier.size(6.dp))
                for (key in split.rows) {
                    val shortcut = vm.linkedShortcut(dir, key) ?: continue
                    LinkedShortcutRow(
                        key = key,
                        label = shortcut.label,
                        original = dir.originalLabelOf(key) ?: shortcut.label,
                        appLabel = shortcut.appLabel,
                        openDescription = LinkedShortcuts.openDescription(shortcut, contact.name),
                        unlinkDescription = LinkedShortcuts.unlinkDescription(shortcut, contact.name),
                        vm = vm,
                        onOpen = {
                            vm.openLinked(key, contact.key)
                            onDismiss()
                        },
                        onUnlink = { vm.unlink(key) },
                    )
                }
                if (split.chips.isNotEmpty()) {
                    LinkedChips(split.chips, contact, dir, vm, onDismiss)
                }
                if (split.covered.isNotEmpty()) {
                    val count = split.covered.size
                    val title = if (count == 1) "1 shortcut is covered by Call and Message" else "$count shortcuts are covered by Call and Message"
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClickLabel = if (showCovered) "Hide covered shortcuts" else "Show covered shortcuts") { showCovered = !showCovered }
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (handedness == Handedness.Right) Arrangement.End else Arrangement.Start,
                    ) {
                        Text(
                            if (showCovered) "$title: hide" else "$title: show",
                            color = LocalSurface.current.contentMuted,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = handedness.textAlign,
                        )
                    }
                    if (showCovered) LinkedChips(split.covered, contact, dir, vm, onDismiss)
                }
            }

            Spacer(Modifier.size(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                PillButton("Open in Contacts", {
                    if (vm.launchContactAction(contact, Intent(Intent.ACTION_VIEW, contact.lookupUri))) onDismiss()
                }, iconRes = R.drawable.ic_open_in_new)
                PillButton("Link", onLink, iconRes = R.drawable.ic_link)
            }
        }
    }
}

/** A Call or Message tap that needs the user to pick an app. */
private data class PendingChoice(val action: ContactAction, val number: String, val options: List<ActionOption>)

@Composable
private fun BigPicture(contact: ContactEntry, choice: String?, pick: PhotoSource?, vm: AppListViewModel) {
    if (choice != null) {
        KeyIcon(choice, vm, 96.dp, fallbackRes = R.drawable.ic_link)
        return
    }
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, contact.key, pick) {
        value = vm.contactBigAvatar(contact).asImageBitmap()
    }
    val shown = bitmap
    if (shown != null) {
        Image(shown, contentDescription = contact.name, modifier = Modifier.size(96.dp))
    } else {
        Spacer(Modifier.size(96.dp))
    }
}

/**
 * A number, email or address with its buttons. Right-handed: text first, buttons on the right edge.
 * Left-handed: mirrored, buttons on the left edge, so they are under the thumb either way.
 */
@Composable
private fun ContactLine(
    title: String,
    subtitle: String,
    titleMaxLines: Int = 1,
    onClick: (() -> Unit)? = null,
    actions: @Composable () -> Unit,
) {
    val rightHanded = LocalHandedness.current == Handedness.Right
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!rightHanded) actions()
        Column(
            Modifier
                .weight(1f)
                .padding(start = if (rightHanded) 0.dp else 8.dp, end = if (rightHanded) 8.dp else 0.dp)
                .then(
                    if (onClick != null) {
                        Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 2.dp)
                    } else {
                        Modifier
                    },
                ),
        ) {
            Text(
                title,
                color = LocalSurface.current.content,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
            Text(subtitle, color = LocalSurface.current.contentMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (rightHanded) actions()
    }
}

/** Linked items as small chips (tap to open, x to unlink): apps, contacts, custom links, other shortcuts. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinkedChips(keys: List<String>, contact: ContactEntry, dir: Directory, vm: AppListViewModel, onDismiss: () -> Unit) {
    val handedness = LocalHandedness.current
    FlowRow(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, handedness.horizontalAlignment),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val freeArrange = vm.homeMode.collectAsState().value == com.psyberition.arcessa.data.HomeMode.Grid
        val homeKeys by vm.homeKeys.collectAsState()
        for (key in keys) {
            // A custom link can stand on the home page by itself (Free arrange): the chip gets a Home button.
            val customItem = if (freeArrange) dir.custom(key)?.let(::CustomLinkItem) else null
            val onHome = customItem != null && vm.isOnHome(customItem, homeKeys)
            LinkedChip(
                key = key,
                label = dir.labelOf(key).orEmpty(),
                original = dir.originalLabelOf(key) ?: dir.labelOf(key).orEmpty(),
                vm = vm,
                onHome = customItem?.let { item ->
                    onHome to { if (onHome) vm.removeFromHome(item) else vm.addToHome(item) }
                },
                onOpen = {
                    vm.openLinked(key, contact.key)
                    onDismiss()
                },
                onUnlink = { vm.unlink(key) },
            )
        }
    }
}

/**
 * A per-person calling or messaging shortcut (a Discord DM, a chat of another app) as a full row like
 * [ContactLine]: the shortcut's icon, its name and the app's name, at least 48dp tall. Unlink is its
 * own 48dp button on the side away from the thumb, so it never shrinks the row. Right-handed: unlink on
 * the left edge, icon on the right (thumb) edge; left-handed: mirrored.
 */
@Composable
private fun LinkedShortcutRow(
    key: String,
    label: String,
    original: String,
    appLabel: String,
    openDescription: String,
    unlinkDescription: String,
    vm: AppListViewModel,
    onOpen: () -> Unit,
    onUnlink: () -> Unit,
) {
    val unlinkFirst = isUnlinkFirst()
    @Composable
    fun Unlink() = RoundIconButton(
        R.drawable.ic_close, unlinkDescription, onUnlink,
        modifier = Modifier.semantics { traversalIndex = 1f }, size = 48.dp, iconSize = 20.dp,
    )
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        if (unlinkFirst) {
            Unlink()
            Spacer(Modifier.width(8.dp))
        }
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(LocalSurface.current.control)
                .clickable(onClickLabel = openDescription, onClick = onOpen)
                // The row announces the action, the person and the app.
                // The linked name inside stays its own node, so TalkBack can reach it to rename it (#65).
                .semantics { contentDescription = openDescription; traversalIndex = 0f }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!unlinkFirst) {
                KeyIcon(key, vm, 36.dp, fallbackRes = R.drawable.ic_link)
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                // Linked labels don't rename on tap (#106); a long-press menu title still renames them.
                Text(
                    label,
                    color = LocalSurface.current.content,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    appLabel,
                    color = LocalSurface.current.contentMuted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (unlinkFirst) {
                Spacer(Modifier.width(12.dp))
                KeyIcon(key, vm, 36.dp, fallbackRes = R.drawable.ic_link)
            }
        }
        if (!unlinkFirst) {
            Spacer(Modifier.width(8.dp))
            Unlink()
        }
    }
}

@Composable
private fun LinkedChip(
    key: String,
    label: String,
    original: String,
    vm: AppListViewModel,
    onOpen: () -> Unit,
    onUnlink: () -> Unit,
    /** For a custom link while Home can hold it: whether it is on Home now, and the toggle. */
    onHome: Pair<Boolean, () -> Unit>? = null,
) {
    // The X goes on the side away from the thumb (left for right-handed), the icon leads from the thumb side.
    val unlinkFirst = isUnlinkFirst()
    Row(
        Modifier
            .clip(RoundedCornerShape(22.dp))
            .background(LocalSurface.current.control)
            .clickable(onClick = onOpen)
            .semantics { traversalIndex = 0f }
            .padding(
                start = if (unlinkFirst) 4.dp else 8.dp,
                top = 4.dp,
                bottom = 4.dp,
                end = if (unlinkFirst) 8.dp else 4.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        @Composable
        fun Unlink() {
            Box(
                Modifier.size(28.dp).clip(CircleShape)
                    .semantics { traversalIndex = 1f }
                    .clickable(onClick = onUnlink),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painterResource(R.drawable.ic_close), "Unlink $label",
                    colorFilter = ColorFilter.tint(LocalSurface.current.contentMuted), modifier = Modifier.size(16.dp),
                )
            }
        }
        if (unlinkFirst) {
            Unlink()
            Spacer(Modifier.width(4.dp))
        } else {
            KeyIcon(key, vm, 28.dp, fallbackRes = R.drawable.ic_link)
            Spacer(Modifier.width(8.dp))
        }
        // Linked labels don't rename on tap (#106).
        Text(
            label,
            Modifier.padding(end = 4.dp).widthIn(max = 140.dp),
            color = LocalSurface.current.content,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Start,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (onHome != null) {
            val (on, toggle) = onHome
            Box(
                Modifier.size(28.dp).clip(CircleShape).clickable(onClick = toggle),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painterResource(R.drawable.ic_home), if (on) "Remove $label from Home" else "Add $label to Home",
                    colorFilter = ColorFilter.tint(if (on) LocalSurface.current.content else LocalSurface.current.contentMuted),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        if (unlinkFirst) {
            Spacer(Modifier.width(8.dp))
            KeyIcon(key, vm, 28.dp, fallbackRes = R.drawable.ic_link)
        } else {
            Unlink()
        }
    }
}

/**
 * Whether the unlink X is a row's first child: it goes on the physical side away from the thumb
 * ([HandOrder.destructiveOnLeft]). A row's first child is drawn on the left, but on the right in RTL
 * layouts, so that is flipped there to keep the X on the same physical side.
 */
@Composable
private fun isUnlinkFirst(): Boolean {
    val onLeft = HandOrder.destructiveOnLeft(LocalHandedness.current == Handedness.Left)
    return if (LocalLayoutDirection.current == LayoutDirection.Rtl) !onLeft else onLeft
}

/**
 * Chooses the picture a contact shows: Default (the one Android picks), one of the contact's photos
 * when it has two or more different ones (one per account: Google, WhatsApp, Signal...), or the icon
 * of something linked to it. The choice is kept in the app only; the system contacts are not touched.
 */
@Composable
fun PhotoChooserDialog(
    contact: ContactEntry,
    dir: Directory,
    vm: AppListViewModel,
    onChoose: (PictureChoice) -> Unit,
    onDismiss: () -> Unit,
) {
    val linked = dir.shownChildren(contact.key)
    val linkedChoice = dir.links.photoChoice[contact.key]?.takeIf { it in linked }
    val picks by vm.photoPicks.collectAsState()
    // null until the contacts provider has answered.
    val options by produceState<List<ContactPhotoOption>?>(null, contact.key) { value = vm.contactPhotoOptions(contact) }
    val photos = options?.let(ContactPhotos::distinct).orEmpty().takeIf { it.size >= 2 }.orEmpty()
    val pickedPhoto = ContactPhotos.selectedIn(
        photos,
        picks.picks[contact.key]?.let { pick -> options?.let { ContactPhotos.resolve(pick, it) } },
    )
    SettingsDialogFrame(title = "Contact picture", onDismiss = onDismiss) {
        DialogOptionRow("Default", linkedChoice == null && pickedPhoto == null, { onChoose(PictureChoice.Default) }) {
            AvatarImage(contact.key + "default") { vm.contactDefaultAvatar(contact, 96) }
        }
        for (photo in photos) {
            DialogOptionRow(ContactPhotos.accountLabel(photo.source), linkedChoice == null && photo === pickedPhoto, { onChoose(PictureChoice.Photo(photo.source)) }) {
                AvatarImage(contact.key + photo.source) { vm.contactSourceAvatar(contact, photo.source, 96) }
            }
        }
        for (key in linked) {
            DialogOptionRow(dir.labelOf(key).orEmpty(), linkedChoice == key, { onChoose(PictureChoice.Linked(key)) }) {
                KeyIcon(key, vm, 32.dp, fallbackRes = R.drawable.ic_link)
            }
        }
    }
}

/** A contact avatar bitmap from [load] (off the main thread, already cut to the icon shape), shown at the size of a picker row's icon. */
@Composable
private fun AvatarImage(key: Any, load: suspend () -> android.graphics.Bitmap) {
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, key) { value = load().asImageBitmap() }
    val shown = bitmap
    if (shown != null) {
        Image(shown, contentDescription = null, modifier = Modifier.size(32.dp))
    } else {
        Spacer(Modifier.size(32.dp))
    }
}

/**
 * The contact card's name picker (#106): the contact's own name, the name of each linked item (a
 * linked shortcut's own label, such as the name a chat app gives the person), and Custom, which
 * opens the text field. Picking a name saves it right away. The current choice is marked.
 */
@Composable
private fun ContactNamePicker(
    contact: ContactEntry,
    linked: List<String>,
    dir: Directory,
    onPick: (String) -> Unit,
    onCustom: () -> Unit,
    onDismiss: () -> Unit,
) {
    val own = contact.originalName
    val options = linked.map { key -> Triple(key, dir.originalLabelOf(key) ?: dir.labelOf(key).orEmpty(), dir.shortcut(key)?.appLabel ?: dir.renameAppOf(key)?.label) }
    val linkedNames = options.map { it.second }.filter { it.isNotBlank() }
    val current = contact.name
    val customCurrent = current != own && current !in linkedNames
    SettingsDialogFrame(title = "Name", onDismiss = onDismiss) {
        DialogOptionRow(own, current == own, { onPick("") }, subtitle = "From Contacts") {}
        for ((key, name, app) in options) {
            DialogOptionRow(
                name.ifBlank { app ?: "Linked item" },
                name.isNotBlank() && current == name && current != own,
                { onPick(name) },
                subtitle = app,
                unavailableReason = if (name.isBlank()) "This link has no name to use" else null,
            ) {}
        }
        DialogOptionRow("Custom", customCurrent, onCustom, subtitle = "Type a name") {}
    }
}
