package com.psyberition.indexium.update

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import com.psyberition.indexium.ui.SettingEntry

/** Demo flavor: no update check, so a release prompt never covers a screenshot. */
object Updaters {
    @Suppress("UNUSED_PARAMETER")
    fun get(context: Context): AppUpdater = NoOpUpdater
}

private object NoOpUpdater : AppUpdater {
    override fun onResume() = Unit

    @Composable
    override fun settingRows(): List<SettingEntry> = emptyList()

    override fun onSettingClick(id: String): Boolean = false

    @Composable
    override fun Prompt(bottomClearance: Dp) = Unit
}
