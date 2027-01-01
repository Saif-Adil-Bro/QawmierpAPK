package com.qawmierp.apk.core

/**
 * Batch 27 B2: screen-load TTL. Within [SCREEN_LOAD_TTL_MS] of the last
 * successful load, re-entering a screen reuses the data already shown
 * instead of hitting the network again. Manual refresh always bypasses
 * the TTL (forceRefresh), and badge counts are refreshed separately.
 */
const val SCREEN_LOAD_TTL_MS: Long = 60_000L

/** True when [lastLoadedAtMs] is set and younger than [ttlMs] at [nowMs]. */
fun isWithinLoadTtl(
    lastLoadedAtMs: Long,
    nowMs: Long,
    ttlMs: Long = SCREEN_LOAD_TTL_MS
): Boolean = lastLoadedAtMs > 0L && nowMs - lastLoadedAtMs in 0 until ttlMs
