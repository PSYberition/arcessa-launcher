package com.psyberition.arcessa.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.psyberition.arcessa.R

/**
 * One Android system settings page that search can open. [actions] are the intent actions to try, in
 * order; the first one this device can open is used. [synonyms] are other words people type for it.
 * [ownPackage] adds this app's package as the intent data (the App info page of Arcessa itself).
 */
data class DeviceSetting(
    val id: String,
    val label: String,
    val actions: List<String>,
    val synonyms: List<String> = emptyList(),
    val ownPackage: Boolean = false,
) {
    /** The card key, like a shortcut's or a contact's. */
    val key: String = ItemKeys.DEVICE_SETTING + id
}

/**
 * Device settings search (off by default). Android has no public API to search its own settings, so
 * this is a curated table of Settings.ACTION_* pages. What a device can't open is filtered out at
 * runtime by [DeviceSettingsSource.available].
 */
object DeviceSettings {
    /** One letter would match half the table, so search starts at two. */
    const val MIN_QUERY_LENGTH = 2

    /** Not in the public Settings class on every compile target; Settings handles them when it has them. */
    private const val ACTION_NOTIFICATIONS_ALL_APPS = "android.settings.ALL_APPS_NOTIFICATION_SETTINGS"
    private const val ACTION_NOTIFICATIONS = "android.settings.NOTIFICATION_SETTINGS"

    val catalog: List<DeviceSetting> = listOf(
        DeviceSetting("wifi", "Wi-Fi", listOf(Settings.ACTION_WIFI_SETTINGS), listOf("wifi", "wireless", "network", "internet", "hotspot")),
        DeviceSetting("bluetooth", "Bluetooth", listOf(Settings.ACTION_BLUETOOTH_SETTINGS), listOf("pair", "headphones", "earbuds", "wireless")),
        DeviceSetting("mobile_data", "Mobile data", listOf(Settings.ACTION_DATA_ROAMING_SETTINGS, Settings.ACTION_NETWORK_OPERATOR_SETTINGS), listOf("cellular", "mobile network", "roaming", "sim", "carrier", "data")),
        DeviceSetting("airplane", "Airplane mode", listOf(Settings.ACTION_AIRPLANE_MODE_SETTINGS), listOf("flight", "aeroplane", "offline", "wireless")),
        DeviceSetting("nfc", "NFC", listOf(Settings.ACTION_NFC_SETTINGS), listOf("tap to pay", "contactless", "near field")),
        DeviceSetting("vpn", "VPN", listOf(Settings.ACTION_VPN_SETTINGS), listOf("virtual private network", "network")),
        DeviceSetting("display", "Display", listOf(Settings.ACTION_DISPLAY_SETTINGS), listOf("screen", "brightness", "dark mode", "theme", "font size", "screen timeout", "rotation")),
        DeviceSetting("sound", "Sound", listOf(Settings.ACTION_SOUND_SETTINGS), listOf("volume", "ringtone", "vibration", "silent", "audio", "do not disturb")),
        DeviceSetting("notifications", "Notifications", listOf(ACTION_NOTIFICATIONS_ALL_APPS, ACTION_NOTIFICATIONS), listOf("alerts", "app notifications")),
        DeviceSetting("notification_access", "Notification access", listOf(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS), listOf("notifications", "listener")),
        DeviceSetting("dnd", "Do Not Disturb access", listOf(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS), listOf("dnd", "notifications", "silent", "focus")),
        DeviceSetting("battery", "Battery", listOf(Settings.ACTION_BATTERY_SAVER_SETTINGS), listOf("battery saver", "power", "power saving", "charging")),
        DeviceSetting("battery_optimization", "Battery optimization", listOf(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS), listOf("battery", "background", "doze", "unrestricted")),
        DeviceSetting("storage", "Storage", listOf(Settings.ACTION_INTERNAL_STORAGE_SETTINGS), listOf("space", "memory", "free up", "files")),
        DeviceSetting("location", "Location", listOf(Settings.ACTION_LOCATION_SOURCE_SETTINGS), listOf("gps", "maps", "position")),
        DeviceSetting("date_time", "Date & time", listOf(Settings.ACTION_DATE_SETTINGS), listOf("clock", "time zone", "timezone", "date and time", "24 hour")),
        DeviceSetting("accessibility", "Accessibility", listOf(Settings.ACTION_ACCESSIBILITY_SETTINGS), listOf("talkback", "screen reader", "magnification", "captions", "color correction")),
        DeviceSetting("language", "Language", listOf(Settings.ACTION_LOCALE_SETTINGS), listOf("languages", "locale", "region", "system language")),
        DeviceSetting("keyboard", "Keyboard", listOf(Settings.ACTION_INPUT_METHOD_SETTINGS), listOf("input", "typing", "language and input", "spellcheck")),
        DeviceSetting("apps", "Apps", listOf(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS, Settings.ACTION_APPLICATION_SETTINGS), listOf("applications", "all apps", "installed", "uninstall", "permissions")),
        DeviceSetting("default_apps", "Default apps", listOf(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS), listOf("browser", "dialer", "sms", "assistant", "apps")),
        DeviceSetting("home_app", "Default home app", listOf(Settings.ACTION_HOME_SETTINGS), listOf("launcher", "home screen", "default launcher", "home")),
        DeviceSetting("app_info", "App info", listOf(Settings.ACTION_APPLICATION_DETAILS_SETTINGS), listOf("arcessa", "this app", "app details", "permissions", "clear data", "force stop"), ownPackage = true),
        DeviceSetting("security", "Security", listOf(Settings.ACTION_SECURITY_SETTINGS), listOf("screen lock", "lock screen", "fingerprint", "face unlock", "password", "pin", "pattern", "encryption")),
        DeviceSetting("privacy", "Privacy", listOf(Settings.ACTION_PRIVACY_SETTINGS), listOf("permissions", "data", "ads", "dashboard")),
        DeviceSetting("accounts", "Accounts", listOf(Settings.ACTION_SYNC_SETTINGS), listOf("sync", "google account", "backup", "users")),
        DeviceSetting("developer", "Developer options", listOf(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS), listOf("developer", "debugging", "usb debugging", "adb", "build number")),
        DeviceSetting("about", "About phone", listOf(Settings.ACTION_DEVICE_INFO_SETTINGS), listOf("about device", "about tablet", "device info", "android version", "model", "build number", "imei", "system update")),
        DeviceSetting("cast", "Cast", listOf(Settings.ACTION_CAST_SETTINGS), listOf("screen mirroring", "miracast", "wireless display", "tv")),
    )

    /**
     * The entries of [settings] matching [query]: every typed word is a part of the label or of a
     * synonym, ignoring case, so "blue" finds Bluetooth and "wifi" finds Wi-Fi. Entries whose label
     * starts with the first word come first. Nothing for a blank or one-letter query.
     */
    fun search(settings: List<DeviceSetting>, query: String): List<DeviceSetting> {
        if (query.trim().length < MIN_QUERY_LENGTH) return emptyList()
        return filterByLabel(settings, query, { it.label }, { it.synonyms })
    }
}

/** Resolves and opens the pages of [DeviceSettings.catalog] on this device. */
class DeviceSettingsSource(context: Context) {
    private val appContext = context.applicationContext

    private fun intent(setting: DeviceSetting, action: String): Intent =
        Intent(action).apply {
            if (setting.ownPackage) data = Uri.fromParts("package", appContext.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    /** The first of the setting's intents that some installed activity can handle, or null. */
    private fun resolve(setting: DeviceSetting): Intent? =
        setting.actions.map { intent(setting, it) }.firstOrNull {
            appContext.packageManager.resolveActivity(it, PackageManager.MATCH_DEFAULT_ONLY) != null
        }

    /** The catalog entries this device can open. Do it off the main thread. */
    fun available(): List<DeviceSetting> = DeviceSettings.catalog.filter { resolve(it) != null }

    /** Opens the page; false when it can't be opened. */
    fun start(setting: DeviceSetting): Boolean {
        val intent = resolve(setting) ?: return false
        return runCatching { appContext.startActivity(intent) }.isSuccess
    }

    /** The picture on every device-settings card: a gear on a grey square, shaped by the icon style. */
    fun icon(): Drawable? {
        val gear = ContextCompat.getDrawable(appContext, R.drawable.ic_settings)?.mutate() ?: return null
        return LayerDrawable(arrayOf(ColorDrawable(0xFF3C4043.toInt()), InsetDrawable(gear, 0.26f)))
    }
}
