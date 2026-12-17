package com.psyberition.arcessa.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.psyberition.arcessa.R
import com.psyberition.arcessa.data.IconPackInfo
import com.psyberition.arcessa.update.Distribution


/** Static facts about the app, shown in System > Arcessa Launcher. */
data class AppInfo(val name: String, val versionName: String, val versionCode: Long, val packageName: String)

private const val SPONSORS_URL = "https://github.com/sponsors/PSYberition"

private const val PRIVACY_POLICY_URL = "https://github.com/PSYberition/arcessa-launcher/blob/main/PRIVACY.md"

private const val SOURCE_URL = "https://github.com/PSYberition/arcessa-launcher"

private const val LICENSE_URL = "https://github.com/PSYberition/arcessa-launcher/blob/main/LICENSE"

private val Libraries = listOf(
    "AndroidX Jetpack Compose (UI, Foundation, Material 3)" to "Apache License 2.0",
    "AndroidX Core KTX, Activity, Lifecycle" to "Apache License 2.0",
    "Kotlin and kotlinx.coroutines" to "Apache License 2.0",
    "Material Symbols icons (search, menu, back)" to "Apache License 2.0",
)

/**
 * System > Arcessa Launcher (1.6): a context card with the version, credits, links and the open-source
 * libraries. It replaces the old navy Credits page and follows the Surface style like every window.
 */
@Composable
fun AboutWindow(app: AppInfo, onDismiss: () -> Unit) {
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    fun open(url: String) = try { uri.openUri(url) } catch (_: Exception) { }
    SettingsDialogFrame(title = app.name, onDismiss = onDismiss) {
        DialogNote("Version " + app.versionName + " (build " + app.versionCode + ")\n" + app.packageName + "\nMade by PSYberition  ·  © 2026 PSYberition")
        if (Distribution.SHOW_DONATE_LINK) {
            DialogOptionRow("Support / Donate", false, { open(SPONSORS_URL) }, subtitle = "github.com/sponsors/PSYberition") {}
        }
        DialogOptionRow("Privacy policy", false, { open(PRIVACY_POLICY_URL) }, subtitle = "Everything stays on your device") {}
        DialogOptionRow("Source code", false, { open(SOURCE_URL) }, subtitle = "github.com/PSYberition/arcessa-launcher") {}
        DialogOptionRow("License", false, { open(LICENSE_URL) }, subtitle = "GNU General Public License v3.0") {}
        DialogNote("Open-source libraries")
        for ((name, license) in Libraries) DialogOptionRow(name, false, {}, subtitle = license) {}
    }
}

/** Loads the installed icon packs off the main thread. */
@Composable
fun rememberIconPacks(
    refreshKey: Any?,
    cached: () -> List<IconPackInfo>?,
    load: suspend () -> List<IconPackInfo>,
): List<IconPackInfo>? {
    // The last list shows at once; a fresh one replaces it when the lookup finishes.
    val packs by produceState(initialValue = cached(), refreshKey) { value = load() }
    return packs
}
