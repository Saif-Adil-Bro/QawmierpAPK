package com.qawmierp.apk.core.media

/**
 * Logo/photo URL hardening (director, 2027-01-02: the madrasa logo showed
 * nowhere on the phone). The server keeps the logo in several places and
 * may hand the app a relative path, a protocol-relative URL, an http://
 * URL (cleartext is blocked on Android), or a value with stray spaces.
 * Every image surface (drawer, top bar, login, marksheet, ID card) runs
 * the raw value through here first so they all behave the same.
 */
object ImageUrls {

    /** Production origin relative paths resolve against. */
    const val PRODUCTION_ORIGIN = "https://api.qawmierp.shop"

    private val junkValues = setOf("null", "undefined", "none", "-")

    /**
     * One clean absolute URL, or null when there is nothing loadable.
     * [baseUrl] is the API base (…/api/mobile/); only its origin is used
     * for relative paths, so "/uploads/logo.png" and "uploads/logo.png"
     * both land on the site root, never inside /api/mobile/.
     */
    fun normalize(raw: String?, baseUrl: String = PRODUCTION_ORIGIN): String? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (value.lowercase() in junkValues) return null
        val encoded = value.replace(" ", "%20")
        return when {
            encoded.startsWith("data:", ignoreCase = true) -> encoded
            encoded.startsWith("https://", ignoreCase = true) -> encoded
            encoded.startsWith("http://", ignoreCase = true) -> encoded
            encoded.startsWith("//") -> "https:$encoded"
            else -> originOf(baseUrl) + "/" + encoded.trimStart('/')
        }
    }

    /**
     * URLs to try in order: the normalized URL first, then one alternate
     * (http -> https) so a cleartext-blocked or scheme-mismatched logo
     * still gets a second chance before the mosque-icon fallback.
     */
    fun candidates(raw: String?, baseUrl: String = PRODUCTION_ORIGIN): List<String> {
        val primary = normalize(raw, baseUrl) ?: return emptyList()
        val alternate = if (primary.startsWith("http://", ignoreCase = true)) {
            "https://" + primary.substring("http://".length)
        } else {
            null
        }
        return listOfNotNull(primary, alternate).distinct()
    }

    private fun originOf(baseUrl: String): String {
        val base = baseUrl.trim().trimEnd('/')
        val schemeEnd = base.indexOf("://")
        if (schemeEnd < 0) return PRODUCTION_ORIGIN
        val pathStart = base.indexOf('/', schemeEnd + 3)
        return if (pathStart < 0) base else base.substring(0, pathStart)
    }
}
