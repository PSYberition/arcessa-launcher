package com.psyberition.arcessa.data

/**
 * Tap-to-rename (#65): the name on a contact card, a linked item on it, or a context menu's title is
 * tapped to edit it in place, and a small restore button brings the default name back. Custom names
 * live in the existing custom app names store, keyed by the item's link key (apps keep [AppEntry.key]).
 */
object Rename {
    /**
     * Whether a long-press menu title can rename [key]: apps and contacts (not settings pages).
     * Shortcuts and custom links can't be renamed by any route (#106); a stored custom label is still shown.
     */
    fun canRename(key: String): Boolean =
        ItemKeys.isContact(key) || key.startsWith(ItemKeys.APP) || (!key.contains(':') && !ItemKeys.isShortcut(key) && !ItemKeys.isCustom(key))

    /** Whether the restore button shows: only while a custom name is in use. */
    fun showsRestore(shown: String, original: String): Boolean = shown != original

    /**
     * The name a committed edit leaves shown: the typed name tidied, or [original] when it is blank
     * (an empty input falls back to the default) or the same as the default.
     */
    fun committedName(typed: String, original: String): String = cleanAppName(typed, original) ?: original

    /** Whether a contact's photo goes on the physical right: the thumb side, so the right unless left-handed. */
    fun contactPhotoOnRight(leftHanded: Boolean): Boolean = HandOrder.mirrored(leftHanded)

    /** Whether the restore button goes on the physical left: the side away from the thumb, like the unlink X. */
    fun restoreOnLeft(leftHanded: Boolean): Boolean = HandOrder.destructiveOnLeft(leftHanded)

    /** What an open rename title shows: the live [label] and whether the restore button is shown. */
    data class TitleState(val label: String, val showRestore: Boolean)

    /** The title state for a live [label] whose default is [original]. */
    fun titleState(label: String, original: String) = TitleState(label, showsRestore(label, original))

    /**
     * Whether an app with [appKey] ([AppEntry.key]) and [appLinkKey] ([AppEntry.linkKey], "app:" + key)
     * is the one [key] names: menu items pass the plain key, linked app chips the link key.
     */
    fun matchesApp(key: String, appKey: String, appLinkKey: String): Boolean = key == appKey || key == appLinkKey
}
