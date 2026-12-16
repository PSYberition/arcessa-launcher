package com.psyberition.arcessa.data

import java.net.URLEncoder

/**
 * System > Send feedback (#76). Builds a prefilled GitHub bug report link and a mailto link. Arcessa
 * sends nothing itself: both open in another app, where the user sees everything before sending.
 */
object Feedback {
    const val EMAIL = "dev@berition.com"
    const val REPO_URL = "https://github.com/PSYberition/arcessa-launcher"
    const val TEMPLATE = "bug_report.yml"

    /** What a report carries: the app version, the build flavor, the Android version and the device model. */
    data class Details(val version: String, val flavor: String, val android: String, val device: String)

    /** The details as plain lines, for the email body. */
    fun summary(d: Details): String =
        "Arcessa version: " + d.version + "\nBuild: " + d.flavor + "\nAndroid: " + d.android + "\nDevice: " + d.device

    /** A new GitHub issue from the bug report template, with its fields prefilled (issue forms take field ids as query keys). */
    fun issueUrl(d: Details): String = REPO_URL + "/issues/new?" + query(
        "template" to TEMPLATE,
        "version" to d.version,
        "flavor" to d.flavor,
        "android" to d.android,
        "device" to d.device,
    )

    /** A mailto link to [EMAIL] with a subject and the details in the body. */
    fun mailto(d: Details): String = "mailto:" + EMAIL + "?" + query(
        "subject" to "Arcessa feedback (" + d.version + ")",
        "body" to "\n\n---\n" + summary(d),
    )

    private fun query(vararg pairs: Pair<String, String>): String =
        pairs.joinToString("&") { (k, v) -> k + "=" + encode(v) }

    /** URL-encodes [value] with %20 for spaces, which both browsers and mail apps read. */
    fun encode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
