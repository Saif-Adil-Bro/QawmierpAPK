package com.qawmierp.apk

import com.qawmierp.apk.core.SCREEN_LOAD_TTL_MS
import com.qawmierp.apk.core.isWithinLoadTtl
import com.qawmierp.apk.ui.navigation.Routes
import com.qawmierp.apk.ui.navigation.shouldShowBottomNav
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Batch 27 A3: pins which routes show the single outer bottom nav. */
class NavVisibilityTest {

    @Test
    fun `nav hidden on splash login register and unknown route`() {
        assertFalse(shouldShowBottomNav(Routes.SPLASH))
        assertFalse(shouldShowBottomNav(Routes.LOGIN))
        assertFalse(shouldShowBottomNav(Routes.REGISTER))
        assertFalse(shouldShowBottomNav(null))
    }

    @Test
    fun `nav shown on portal dashboard and main screens`() {
        assertTrue(shouldShowBottomNav(Routes.TEACHER_PORTAL))
        assertTrue(shouldShowBottomNav(Routes.STUDENT_PORTAL))
        assertTrue(shouldShowBottomNav(Routes.ADMIN_DASHBOARD))
        assertTrue(shouldShowBottomNav(Routes.ATTENDANCE))
        assertTrue(shouldShowBottomNav(Routes.HIFZ_KITAB))
        assertTrue(shouldShowBottomNav(Routes.STUDENTS))
        assertTrue(shouldShowBottomNav(Routes.FEES))
        assertTrue(shouldShowBottomNav(Routes.SETTINGS))
        assertTrue(shouldShowBottomNav(Routes.NOTIFICATIONS))
    }

    @Test
    fun `messaging list keeps nav but open thread hides it`() {
        assertTrue(shouldShowBottomNav(Routes.MESSAGES, messagingThreadOpen = false))
        assertFalse(shouldShowBottomNav(Routes.MESSAGES, messagingThreadOpen = true))
    }

    @Test
    fun `thread flag does not hide nav on other routes`() {
        assertTrue(shouldShowBottomNav(Routes.TEACHER_PORTAL, messagingThreadOpen = true))
        assertTrue(shouldShowBottomNav(Routes.STUDENT_PORTAL, messagingThreadOpen = true))
    }
}

/** Batch 27 B2: 60s screen-load TTL boundaries. */
class LoadTtlTest {

    @Test
    fun `never loaded is not within ttl`() {
        assertFalse(isWithinLoadTtl(0L, 1_000_000L))
    }

    @Test
    fun `fresh load is within ttl and stale load is not`() {
        val loadedAt = 1_000_000L
        assertTrue(isWithinLoadTtl(loadedAt, loadedAt))
        assertTrue(isWithinLoadTtl(loadedAt, loadedAt + SCREEN_LOAD_TTL_MS - 1))
        assertFalse(isWithinLoadTtl(loadedAt, loadedAt + SCREEN_LOAD_TTL_MS))
        assertFalse(isWithinLoadTtl(loadedAt, loadedAt + SCREEN_LOAD_TTL_MS + 60_000L))
    }

    @Test
    fun `clock skew backwards is not within ttl`() {
        assertFalse(isWithinLoadTtl(2_000_000L, 1_000_000L))
    }
}
