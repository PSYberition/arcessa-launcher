package com.psyberition.arcessa.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.editableText
import androidx.compose.ui.semantics.textSelectionRange
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import com.psyberition.arcessa.R
import com.psyberition.arcessa.data.Rename

/**
 * A name that is tapped to rename it in place (#65). While a custom name is shown, a small restore
 * button on the side away from the thumb (like the unlink X on link rows) brings [original] back.
 * TalkBack reads the name as editable ("Rename" as its action). The keyboard's Done, or leaving the
 * field, commits; a blank input falls back to [original]; Back cancels the edit.
 *
 * [fillWidth]: the row spans its parent, the name taking the space left by the restore button and
 * following [textAlign]; otherwise the row wraps the name.
 */
@Composable
internal fun InlineRenameName(
    name: String,
    original: String,
    onCommit: (String) -> Unit,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center,
    maxLines: Int = 2,
    fillWidth: Boolean = true,
    /**
     * When set, a tap on the name calls this instead of editing in place (#106: a contact's name opens
     * the name picker). [editRequests] going up starts editing, as Custom in that picker does.
     */
    onTap: (() -> Unit)? = null,
    editRequests: Int = 0,
) {
    var editing by remember { mutableStateOf(false) }
    var hadFocus by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(TextFieldValue(name)) }
    LaunchedEffect(editRequests) {
        if (editRequests > 0) {
            draft = TextFieldValue(name, TextRange(0, name.length))
            hadFocus = false
            editing = true
        }
    }
    val focus = remember { FocusRequester() }
    val leftHanded = LocalHandedness.current == Handedness.Left
    val restoreLeft = Rename.restoreOnLeft(leftHanded).let {
        if (LocalLayoutDirection.current == LayoutDirection.Rtl) !it else it
    }
    val showRestore = Rename.showsRestore(name, original) && !editing

    fun commit() {
        if (!editing) return
        editing = false
        onCommit(draft.text)
    }

    BackHandler(enabled = editing) { editing = false }

    @Composable
    fun Restore() {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClickLabel = "Restore default name") { onCommit("") },
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painterResource(R.drawable.ic_refresh),
                contentDescription = "Restore default name ($original)",
                colorFilter = ColorFilter.tint(LocalSurface.current.contentMuted),
                modifier = Modifier.size(20.dp),
            )
        }
    }

    Row(
        if (fillWidth) modifier.fillMaxWidth() else modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showRestore && restoreLeft) {
            Restore()
            Spacer(Modifier.width(4.dp))
        } else if (fillWidth && restoreLeft) {
            // Keeps the name where it was before the restore button appeared.
            Spacer(Modifier.width(44.dp))
        }
        val fieldModifier = if (fillWidth) Modifier.weight(1f) else Modifier
        if (editing) {
            LaunchedEffect(Unit) { focus.requestFocus() }
            BasicTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = fieldModifier
                    .focusRequester(focus)
                    .onFocusChanged {
                        if (it.isFocused) hadFocus = true else if (hadFocus) commit()
                    },
                singleLine = true,
                textStyle = style.copy(color = color, textAlign = textAlign),
                cursorBrush = SolidColor(color),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { commit() }),
            )
        } else {
            Text(
                name,
                fieldModifier
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                    // No Role.Button: with the editable text below, TalkBack announces an edit field.
                    .clickable(onClickLabel = if (onTap != null) "Choose name" else "Rename") {
                        if (onTap != null) return@clickable onTap()
                        draft = TextFieldValue(name, TextRange(0, name.length))
                        hadFocus = false
                        editing = true
                    }
                    .semantics {
                        // Announced as an editable field holding the name ("edit box" in TalkBack).
                        editableText = AnnotatedString(name)
                        textSelectionRange = TextRange(name.length, name.length)
                        onClick(label = if (onTap != null) "Choose name" else "Rename") {
                            if (onTap != null) return@onClick onTap().let { true }
                            draft = TextFieldValue(name, TextRange(0, name.length))
                            hadFocus = false
                            editing = true
                            true
                        }
                    },
                color = color,
                style = style,
                textAlign = textAlign,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showRestore && !restoreLeft) {
            Spacer(Modifier.width(4.dp))
            Restore()
        } else if (fillWidth && !restoreLeft) {
            Spacer(Modifier.width(44.dp))
        }
    }
}

/** The default text style of a dialog title, for a title that can be renamed. */
@Composable
internal fun dialogTitleStyle(): TextStyle =
    MaterialTheme.typography.titleLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
