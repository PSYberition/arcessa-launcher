package com.psyberition.arcessa.data

/** Custom labels of shortcuts and custom links, which can't be renamed any more (#106). */
object LinkLabels {
    /** Whether a custom-name key belongs to a shortcut or a custom link. */
    fun isLinkLabel(key: String): Boolean = ItemKeys.isShortcut(key) || ItemKeys.isCustom(key)
}
