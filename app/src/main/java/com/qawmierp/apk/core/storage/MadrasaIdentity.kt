package com.qawmierp.apk.core.storage

import com.qawmierp.apk.core.network.dto.MadrasaDto

/**
 * Merge a fresh portal/auth madrasa snapshot into the stored session
 * identity. A non-blank incoming field wins; a blank incoming field
 * never erases a known one. This is what repairs an old session whose
 * saved logo_url is empty: the first portal load that carries a logo
 * writes it into the session, so drawer/top-bar/admin surfaces that
 * read the session start showing the logo without a re-login.
 * Returns null when there is nothing worth storing.
 */
fun mergeMadrasaIdentity(stored: MadrasaDto?, incoming: MadrasaDto?): MadrasaDto? {
    if (incoming == null) return stored
    if (stored == null) return incoming
    // Different madrasa (account switched): trust the fresh snapshot,
    // but still keep its blanks from wiping nothing — there is no
    // same-madrasa value to preserve.
    if (stored.id.isNotBlank() && incoming.id.isNotBlank() && stored.id != incoming.id) {
        return incoming
    }
    fun pick(new: String?, old: String?): String? =
        new?.takeIf { it.isNotBlank() } ?: old?.takeIf { it.isNotBlank() }
    return MadrasaDto(
        id = incoming.id.ifBlank { stored.id },
        name = pick(incoming.name, stored.name) ?: "",
        address = pick(incoming.address, stored.address),
        contact_phone = pick(incoming.contact_phone, stored.contact_phone),
        contact_email = pick(incoming.contact_email, stored.contact_email),
        logo_url = pick(incoming.logo_url, stored.logo_url)
    )
}
