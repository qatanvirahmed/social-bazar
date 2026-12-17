package com.socialbazar.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.util.Locale

/**
 * Normalizes any Facebook page URL into a deterministic O(1) lookup key
 * used as the document ID in Firestore `page_slugs/{normalizedFbKey}`.
 */
object FacebookUrlNormalizer {

    private val TRACKING_PARAMS = setOf("fbclid", "ref", "mibextid", "locale", "paipv", "eav")

    fun normalizeToKey(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""

        val withScheme = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }

        val uri = try {
            Uri.parse(withScheme)
        } catch (_: Exception) {
            return ""
        }

        val host = uri.host?.lowercase(Locale.US)
            ?.removePrefix("www.")
            ?.removePrefix("m.")
            ?.removePrefix("web.")
            ?.removePrefix("mobile.")
            ?: return ""

        if (host != "facebook.com" && host != "fb.com" && host != "fb.me") {
            return ""
        }

        val path = uri.path?.trim('/') ?: return ""

        // Preserve numeric ID for profile.php?id=...
        if (path.equals("profile.php", ignoreCase = true)) {
            val id = uri.getQueryParameter("id")?.filter { it.isDigit() }
            return if (!id.isNullOrEmpty()) "id_$id" else ""
        }

        // Ignore tracking query params and take canonical slug segments
        val cleanSegments = path.split("/")
            .filter { it.isNotBlank() && it !in TRACKING_PARAMS }
            .map { it.lowercase(Locale.US) }

        if (cleanSegments.isEmpty()) return ""

        // Convert to Firestore-safe document ID (no slashes)
        return cleanSegments.joinToString("_")
            .replace(Regex("[^a-z0-9._-]"), "")
            .take(120)
    }

    fun isValidFacebookUrl(rawUrl: String): Boolean = normalizeToKey(rawUrl).isNotEmpty()

    /**
     * Opens the Facebook page in the native Facebook app if installed,
     * falling back gracefully to an external browser intent.
     */
    fun openFacebookPage(context: Context, fbUrl: String) {
        val normalizedUrl = if (fbUrl.startsWith("http://", true) || fbUrl.startsWith("https://", true)) {
            fbUrl
        } else {
            "https://$fbUrl"
        }
        val webUri = Uri.parse(normalizedUrl)
        val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse("fb://facewebmodal/f?href=$normalizedUrl")).apply {
            setPackage("com.facebook.katana")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            if (appIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(appIntent)
                return
            }
        } catch (_: Exception) {
            // Fall through to browser
        }

        val browserIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(browserIntent)
    }

    fun dialPhone(context: Context, phone: String) {
        val cleanPhone = phone.filter { it.isDigit() || it == '+' }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openWhatsApp(context: Context, phone: String) {
        val digits = phone.filter { it.isDigit() }
        val uri = Uri.parse("https://wa.me/$digits")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
