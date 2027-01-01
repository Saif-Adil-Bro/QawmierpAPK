package com.qawmierp.apk.core.storage

import java.net.URI

/**
 * Allowlist for the developer "server settings" override.
 *
 * The override is reachable from the login screen, so without this a user
 * could be talked into pointing the app (and their credentials) at an
 * attacker's server. Only our own hosts are accepted, https only:
 * production `*.qawmierp.shop` and the staging Netlify site.
 */
object ServerUrlPolicy {
    fun isAllowed(raw: String?): Boolean {
        val url = raw?.trim().orEmpty()
        if (url.isEmpty()) return false
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        return host == "qawmierp.shop" ||
            host.endsWith(".qawmierp.shop") ||
            host == "qawmierp-staging.netlify.app"
    }
}
