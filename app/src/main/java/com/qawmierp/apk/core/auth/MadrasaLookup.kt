package com.qawmierp.apk.core.auth

import kotlinx.serialization.Serializable

/**
 * Madrasa lookup contract — the ONE place that knows the assumed server
 * shape for the login redesign (ছবক-style madrasa pick before login).
 * The web endpoint is being built in parallel; if its final shape differs,
 * change only this file (plus the two Retrofit declarations that reference
 * [MadrasaLookupContract.PATH]).
 *
 * Assumed shape (relative to the mobile base URL, e.g.
 * https://api.qawmierp.shop/api/mobile/; x-api-key header is added by
 * AuthInterceptor exactly like every other mobile call):
 *
 *   GET madrasa-lookup?slug=demo
 *     -> 200 { "success": true,
 *              "data": { "name": "...", "logoUrl": "https://...", "slug": "demo" } }
 *     -> 404 when no madrasa has that slug
 *
 *   GET madrasa-lookup?search=<name>
 *     -> 200 { "success": true,
 *              "data": [ { "name": "...", "logoUrl": "...", "slug": "demo" }, ... ] }
 *              (at most [MadrasaLookupContract.MAX_SEARCH_RESULTS] items)
 *
 * `logo_url` (snake_case, the convention of the rest of the mobile API) is
 * also accepted as a fallback so either spelling from the web side works.
 *
 * Tenant safety: the picked slug is DISPLAY ONLY. It never changes the base
 * URL and is never sent with the login request — the server resolves the
 * real tenant from the login identifier (email / prefixed student ID).
 */
object MadrasaLookupContract {
    /** Endpoint path relative to the mobile base URL. */
    const val PATH = "madrasa-lookup"

    /** Shown next to the slug input and under search results. */
    const val DOMAIN_SUFFIX = ".qawmierp.shop"

    /** Server is expected to cap search results; the client caps too. */
    const val MAX_SEARCH_RESULTS = 10
}

/** One madrasa as returned by the lookup endpoint. */
@Serializable
data class MadrasaLookupDto(
    val name: String = "",
    val logoUrl: String? = null,
    // Snake_case fallback (rest of the mobile API uses logo_url).
    val logo_url: String? = null,
    val slug: String = ""
) {
    val logo: String? get() = logoUrl?.takeIf { it.isNotBlank() } ?: logo_url?.takeIf { it.isNotBlank() }

    /** e.g. demo.qawmierp.shop — display only, never used as a host. */
    val displayDomain: String get() = slug + MadrasaLookupContract.DOMAIN_SUFFIX
}

/** Which login tab a madrasa was picked from. Admins use the teacher tab. */
enum class LoginKind(val storageValue: String) {
    TEACHER("teacher"),
    GUARDIAN("guardian");

    companion object {
        fun fromStorage(value: String?): LoginKind =
            entries.firstOrNull { it.storageValue == value } ?: TEACHER

        /** Server role -> tab, used after a direct (no-pick) login. */
        fun forRole(role: String?): LoginKind =
            if (role?.lowercase() in setOf("student", "parent", "guardian")) GUARDIAN else TEACHER
    }
}

/**
 * The madrasa the user picked on the login screen, persisted across app
 * restarts AND logout (name/logo/slug only — no credentials), so the next
 * visit goes straight to that madrasa's login form, ছবক-style. Cleared only
 * when the user explicitly taps "change madrasa".
 */
@Serializable
data class SelectedMadrasa(
    val name: String,
    val slug: String? = null,
    val logoUrl: String? = null,
    val kind: String = LoginKind.TEACHER.storageValue
) {
    val loginKind: LoginKind get() = LoginKind.fromStorage(kind)

    /** e.g. demo.qawmierp.shop, or null when the slug is not known. */
    val displayDomain: String?
        get() = slug?.takeIf { it.isNotBlank() }?.plus(MadrasaLookupContract.DOMAIN_SUFFIX)

    companion object {
        fun fromLookup(dto: MadrasaLookupDto, kind: LoginKind): SelectedMadrasa =
            SelectedMadrasa(
                name = dto.name,
                slug = dto.slug.takeIf { it.isNotBlank() },
                logoUrl = dto.logo,
                kind = kind.storageValue
            )
    }
}

/**
 * After a successful login the server response is the truth about which
 * madrasa the identifier belongs to. If it matches the picked madrasa the
 * slug is kept; if the identifier belonged to a different madrasa (or there
 * was no pick — direct prefixed-ID login), the stored pick is replaced with
 * the server's name/logo and no slug (unknown), so the next visit never
 * shows the wrong madrasa.
 */
fun mergeSelectedMadrasaAfterLogin(
    previous: SelectedMadrasa?,
    serverName: String?,
    serverLogoUrl: String?,
    role: String?
): SelectedMadrasa? {
    val kind = LoginKind.forRole(role)
    val name = serverName?.trim().orEmpty()
    if (name.isEmpty()) {
        // Server sent no madrasa block: keep the pick, just fix the tab.
        return previous?.copy(kind = kind.storageValue)
    }
    val sameMadrasa = previous != null &&
        previous.name.trim().equals(name, ignoreCase = true)
    return SelectedMadrasa(
        name = name,
        slug = if (sameMadrasa) previous?.slug else null,
        logoUrl = serverLogoUrl?.takeIf { it.isNotBlank() }
            ?: if (sameMadrasa) previous?.logoUrl else null,
        kind = kind.storageValue
    )
}

/** Slug input handling for the teacher tab. */
object MadrasaSlug {

    private val VALID = Regex("^[a-z0-9]([a-z0-9-]*[a-z0-9])?$")

    /**
     * Accepts what people actually type/paste: "demo", "Demo",
     * "demo.qawmierp.shop", "https://demo.qawmierp.shop/" -> "demo".
     */
    fun normalize(raw: String): String {
        var value = raw.trim().lowercase()
        value = value.removePrefix("https://").removePrefix("http://")
        value = value.substringBefore('/')
        value = value.removeSuffix(MadrasaLookupContract.DOMAIN_SUFFIX)
        return value.trim().trim('.')
    }

    fun isValid(slug: String): Boolean =
        slug.length in 2..63 && VALID.matches(slug)
}

/** Why a lookup failed, mapped to a Bengali/English message in the UI layer. */
enum class LookupErrorKind { NOT_FOUND, NETWORK, UNAVAILABLE }

fun lookupErrorKind(httpCode: Int?, isNetworkError: Boolean): LookupErrorKind = when {
    isNetworkError -> LookupErrorKind.NETWORK
    httpCode == 404 -> LookupErrorKind.NOT_FOUND
    else -> LookupErrorKind.UNAVAILABLE
}
