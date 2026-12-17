package com.psyberition.arcessa.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * The placed home screen widgets (#139), in a preferences file of their own. Widget ids belong to this
 * device's widget service, so the file is left out of settings Import/Export (it isn't one of
 * [SettingsBackup.FILES]) and of Android's backup and device transfer (see backup_rules.xml).
 */
class WidgetStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val _widgets = MutableStateFlow(
        // Widgets saved on the History home (1.6.0-beta.1) are dropped, since widgets are Grid-only now. Their ids
        // are then no longer kept, so the widget host gives them back to the system (cleanOrphans).
        WidgetLayout.withoutLegacy(WidgetLayout.decode(prefs.getString(PREF_WIDGETS, null))).also { kept ->
            val stored = prefs.getString(PREF_WIDGETS, null)
            if (stored != null && WidgetLayout.decode(stored).size != kept.size) {
                prefs.edit().putString(PREF_WIDGETS, WidgetLayout.encode(kept)).apply()
            }
        },
    )

    val widgets: StateFlow<List<HomeWidget>> = _widgets

    fun change(transform: (List<HomeWidget>) -> List<HomeWidget>) {
        val before = _widgets.value
        _widgets.update(transform)
        if (_widgets.value != before) prefs.edit().putString(PREF_WIDGETS, WidgetLayout.encode(_widgets.value)).apply()
    }

    companion object {
        const val FILE = "arcessa_widgets"
        private const val PREF_WIDGETS = "widgets"
    }
}
