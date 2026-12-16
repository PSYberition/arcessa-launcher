package com.psyberition.arcessa.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Whether the finger that opened an item's menu by a long-press is still down (#92). While it is, the menu's
 * window lets touches through, so that finger's moves and release still reach the item: moving past the
 * touch slop closes the menu and starts the drag, and letting go keeps the menu open.
 */
object MenuHold {
    var fingerDown by mutableStateOf(false)
}
