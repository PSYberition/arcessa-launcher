package com.psyberition.arcessa.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.psyberition.arcessa.R
import com.psyberition.arcessa.data.HiddenAppsLock
import com.psyberition.arcessa.data.HiddenLockMode
import com.psyberition.arcessa.data.PinHash
import com.psyberition.arcessa.data.PinResult
import com.psyberition.arcessa.data.PinThrottle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * What the hidden-apps page (lock picker and Unhide all) needs from the activity to change or check the lock.
 * [mode] is the lock that applies right now (see [HiddenAppsLock.effectiveMode]).
 */
class HiddenLockActions(
    val mode: HiddenLockMode,
    val deviceSecure: Boolean,
    /** Asks for the current lock (the device prompt or the PIN dialog) and reports the result. */
    val verifyCurrent: (subtitle: String, onResult: (Boolean) -> Unit) -> Unit,
    val setNone: () -> Unit,
    val setDevice: () -> Unit,
    val setPin: suspend (String) -> Unit,
    /** Opens Android's settings to add a screen lock. */
    val setUpDeviceLock: () -> Unit,
    /** Unhides every app and removes the lock, after the lock was passed when one is set. */
    val unhideAll: () -> Unit,
    /** Whether Unhide all has to pass the lock first (see [com.psyberition.arcessa.data.HiddenAppsLock.unhideAllNeedsLock]). */
    val needsLockForUnhideAll: Boolean = false,
)

/** The lock picker: Device, Custom PIN or None. */
@Composable
fun LockPickerDialog(
    current: HiddenLockMode,
    deviceSecure: Boolean,
    onPick: (HiddenLockMode) -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsDialogFrame(title = "Hidden apps lock", onDismiss = onDismiss) {
        DialogOptionRow(
            label = "Device",
            selected = current == HiddenLockMode.Device,
            onClick = { onPick(HiddenLockMode.Device) },
            subtitle = if (deviceSecure) "Fingerprint, face, PIN, pattern or password" else "No screen lock yet. Tap to set one up",
        ) { LockGlyph(R.drawable.ic_lock) }
        DialogOptionRow(
            label = "Custom PIN",
            selected = current == HiddenLockMode.Pin,
            onClick = { onPick(HiddenLockMode.Pin) },
            subtitle = if (current == HiddenLockMode.Pin) "Tap to change the PIN" else "A PIN used only in Arcessa",
        ) { LockGlyph(R.drawable.ic_lock) }
        DialogOptionRow(
            label = "None",
            selected = current == HiddenLockMode.None,
            onClick = { onPick(HiddenLockMode.None) },
        ) { LockGlyph(R.drawable.ic_lock_open) }
        DialogNote(HiddenAppsLock.PIN_BACKUP_NOTE)
        DialogNote(HiddenAppsLock.FORGOT_PIN_NOTE)
    }
}

@Composable
private fun LockGlyph(iconRes: Int) {
    Image(
        painter = painterResource(iconRes),
        contentDescription = null,
        colorFilter = ColorFilter.tint(LocalSurface.current.content),
        modifier = Modifier.size(24.dp),
    )
}

/**
 * Asks for the saved PIN. [verify] checks it (off the main thread). With a device lock on the phone,
 * "Use device lock" is the way back in after a forgotten PIN; without one, the note says what is left.
 */
@Composable
fun PinEntryDialog(
    message: String,
    deviceFallback: Boolean,
    verify: suspend (String) -> PinResult,
    /** Time left, in ms, before a PIN can be tried again (0 when it can). */
    waitMs: () -> Long,
    onSuccess: () -> Unit,
    onUseDeviceLock: () -> Unit,
    onDismiss: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    // After too many wrong PINs the dialog counts the wait down; the PIN isn't checked until it is over.
    var waitLeft by remember { mutableLongStateOf(waitMs()) }
    LaunchedEffect(waitLeft > 0L) {
        while (waitLeft > 0L) {
            delay(500)
            waitLeft = waitMs()
        }
    }
    val submit = {
        if (!busy && waitLeft <= 0L && pin.isNotEmpty()) {
            busy = true
            scope.launch {
                val result = verify(pin)
                busy = false
                if (result.ok) {
                    onSuccess()
                } else {
                    wrong = true
                    pin = ""
                    waitLeft = result.waitMs
                }
            }
        }
    }
    LauncherDialog(onDismiss) {
        DialogTitle("Enter PIN")
        DialogNote(message)
        Row(Modifier.padding(horizontal = 16.dp)) {
            DialogTextField(
                value = pin,
                onValueChange = { next -> pin = next.filter { it in '0'..'9' }.take(PinHash.MAX_LENGTH); wrong = false },
                hint = "PIN",
                modifier = Modifier.focusRequester(focus),
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Done,
                onDone = { submit() },
                visualTransformation = PasswordVisualTransformation(),
            )
        }
        if (waitLeft > 0L) {
            PinError("Too many wrong PINs. Try again in ${PinThrottle.waitText(waitLeft)}.")
        } else if (wrong) {
            PinError("Wrong PIN")
        }
        if (!deviceFallback) DialogNote(HiddenAppsLock.FORGOT_PIN_NOTE)
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, LocalHandedness.current.horizontalAlignment),
        ) {
            if (deviceFallback) PillButton("Use device lock", onUseDeviceLock)
            PillButton("Cancel", onDismiss)
            PillButton("OK", { submit() }, primary = true, enabled = pin.isNotEmpty() && !busy && waitLeft <= 0L)
        }
    }
}

/** Sets a new Custom PIN: enter it twice. [onSave] stores it (hashing off the main thread). */
@Composable
fun NewPinDialog(
    changing: Boolean,
    onSave: suspend (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val problem = when {
        pin.isEmpty() -> null
        pin.length < PinHash.MIN_LENGTH -> "Use at least ${PinHash.MIN_LENGTH} digits"
        again.isNotEmpty() && again != pin -> "The PINs don't match"
        else -> null
    }
    val ready = PinHash.isValid(pin) && pin == again && !busy
    val save = {
        if (ready) {
            busy = true
            scope.launch {
                onSave(pin)
                onDismiss()
            }
        }
    }
    LauncherDialog(onDismiss) {
        DialogTitle(if (changing) "New PIN" else "Set a PIN")
        DialogNote("${PinHash.MIN_LENGTH} to ${PinHash.MAX_LENGTH} digits. " + HiddenAppsLock.PIN_BACKUP_NOTE)
        Row(Modifier.padding(horizontal = 16.dp)) {
            DialogTextField(
                value = pin,
                onValueChange = { next -> pin = next.filter { it in '0'..'9' }.take(PinHash.MAX_LENGTH) },
                hint = "PIN",
                modifier = Modifier.focusRequester(focus),
                keyboardType = KeyboardType.NumberPassword,
                visualTransformation = PasswordVisualTransformation(),
            )
        }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            DialogTextField(
                value = again,
                onValueChange = { next -> again = next.filter { it in '0'..'9' }.take(PinHash.MAX_LENGTH) },
                hint = "Repeat PIN",
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Done,
                onDone = { save() },
                visualTransformation = PasswordVisualTransformation(),
            )
        }
        if (problem != null) PinError(problem)
        DialogNote(HiddenAppsLock.FORGOT_PIN_NOTE)
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, LocalHandedness.current.horizontalAlignment),
        ) {
            PillButton("Cancel", onDismiss)
            PillButton("Save", { save() }, primary = true, enabled = ready)
        }
    }
}

@Composable
private fun PinError(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
        color = Color(0xFFFF8A80),
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** Asks before Unhide all, from the unlocked Hidden apps page. [lockSet] adds that the lock goes with it. */
@Composable
fun UnhideAllDialog(count: Int, lockSet: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    LauncherDialog(onDismiss) {
        DialogTitle("Unhide all apps?")
        DialogNote(
            (if (count == 1) "The 1 hidden app" else "All $count hidden apps") +
                " will show in the drawer, search and history again. " +
                if (lockSet) "The hidden apps lock is removed too." else "Hide them again any time from an app's long-press menu.",
        )
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, LocalHandedness.current.horizontalAlignment),
        ) {
            PillButton("Cancel", onDismiss)
            PillButton("Unhide all", onConfirm, primary = true)
        }
    }
}
