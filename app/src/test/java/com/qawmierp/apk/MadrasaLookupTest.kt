package com.qawmierp.apk

import com.qawmierp.apk.core.auth.LoginKind
import com.qawmierp.apk.core.auth.LookupErrorKind
import com.qawmierp.apk.core.auth.MadrasaLookupDto
import com.qawmierp.apk.core.auth.MadrasaSlug
import com.qawmierp.apk.core.auth.SelectedMadrasa
import com.qawmierp.apk.core.auth.lookupErrorKind
import com.qawmierp.apk.core.auth.mergeSelectedMadrasaAfterLogin
import com.qawmierp.apk.core.network.ApiResponse
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the assumed madrasa-lookup contract (see MadrasaLookupContract)
 * and the slug/persist logic of the login redesign.
 */
class MadrasaLookupTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun `slug normalize accepts what people type or paste`() {
        assertEquals("demo", MadrasaSlug.normalize("demo"))
        assertEquals("demo", MadrasaSlug.normalize("  Demo  "))
        assertEquals("demo", MadrasaSlug.normalize("demo.qawmierp.shop"))
        assertEquals("demo", MadrasaSlug.normalize("https://demo.qawmierp.shop/"))
        assertEquals("my-madrasa", MadrasaSlug.normalize("http://my-madrasa.qawmierp.shop/login"))
    }

    @Test
    fun `slug validation rejects junk before any API call`() {
        assertTrue(MadrasaSlug.isValid("demo"))
        assertTrue(MadrasaSlug.isValid("a1"))
        assertTrue(MadrasaSlug.isValid("my-madrasa-2"))
        assertFalse(MadrasaSlug.isValid(""))
        assertFalse(MadrasaSlug.isValid("a"))
        assertFalse(MadrasaSlug.isValid("-demo"))
        assertFalse(MadrasaSlug.isValid("demo-"))
        assertFalse(MadrasaSlug.isValid("demo madrasa"))
        assertFalse(MadrasaSlug.isValid("ডেমো"))
        assertFalse(MadrasaSlug.isValid("demo.qawmierp.shop.evil.com"))
    }

    @Test
    fun `assumed slug lookup shape parses`() {
        val raw = """{ "success": true, "data": {
            "name": "Demo Madrasa", "logoUrl": "https://cdn.example/logo.png", "slug": "demo" } }"""
        val parsed = json.decodeFromString(
            ApiResponse.serializer(MadrasaLookupDto.serializer()), raw
        )
        assertTrue(parsed.success)
        assertEquals("Demo Madrasa", parsed.data?.name)
        assertEquals("https://cdn.example/logo.png", parsed.data?.logo)
        assertEquals("demo.qawmierp.shop", parsed.data?.displayDomain)
    }

    @Test
    fun `assumed search shape parses and snake_case logo also works`() {
        val raw = """{ "success": true, "data": [
            { "name": "Demo Madrasa", "logo_url": "https://cdn.example/a.png", "slug": "demo" },
            { "name": "No Logo Madrasa", "logoUrl": null, "slug": "no-logo" } ] }"""
        val parsed = json.decodeFromString(
            ApiResponse.serializer(
                kotlinx.serialization.builtins.ListSerializer(MadrasaLookupDto.serializer())
            ), raw
        )
        assertEquals(2, parsed.data?.size)
        assertEquals("https://cdn.example/a.png", parsed.data?.get(0)?.logo)
        assertNull(parsed.data?.get(1)?.logo)
    }

    @Test
    fun `lookup errors map to not-found network or unavailable`() {
        assertEquals(LookupErrorKind.NOT_FOUND, lookupErrorKind(404, false))
        assertEquals(LookupErrorKind.NETWORK, lookupErrorKind(null, true))
        assertEquals(LookupErrorKind.UNAVAILABLE, lookupErrorKind(500, false))
        assertEquals(LookupErrorKind.UNAVAILABLE, lookupErrorKind(null, false))
    }

    @Test
    fun `selected madrasa survives a persistence round trip`() {
        val selected = SelectedMadrasa.fromLookup(
            MadrasaLookupDto(name = "Demo Madrasa", logoUrl = "https://x/logo.png", slug = "demo"),
            LoginKind.GUARDIAN
        )
        val restored = json.decodeFromString(
            SelectedMadrasa.serializer(),
            json.encodeToString(SelectedMadrasa.serializer(), selected)
        )
        assertEquals(selected, restored)
        assertEquals(LoginKind.GUARDIAN, restored.loginKind)
        assertEquals("demo.qawmierp.shop", restored.displayDomain)
    }

    @Test
    fun `login to the picked madrasa keeps its slug`() {
        val picked = SelectedMadrasa("Demo Madrasa", slug = "demo", kind = "teacher")
        val merged = mergeSelectedMadrasaAfterLogin(picked, "Demo Madrasa", null, "teacher")
        assertEquals("demo", merged?.slug)
        assertEquals(LoginKind.TEACHER, merged?.loginKind)
    }

    @Test
    fun `login to a different madrasa replaces the pick without a slug`() {
        val picked = SelectedMadrasa("Demo Madrasa", slug = "demo", kind = "teacher")
        val merged = mergeSelectedMadrasaAfterLogin(
            picked, "Other Madrasa", "https://x/other.png", "student"
        )
        assertEquals("Other Madrasa", merged?.name)
        assertNull(merged?.slug)
        assertNull(merged?.displayDomain)
        assertEquals(LoginKind.GUARDIAN, merged?.loginKind)
    }

    @Test
    fun `direct prefixed-id login remembers the madrasa from the server`() {
        val merged = mergeSelectedMadrasaAfterLogin(null, "Demo Madrasa", null, "guardian")
        assertEquals("Demo Madrasa", merged?.name)
        assertEquals(LoginKind.GUARDIAN, merged?.loginKind)
    }

    @Test
    fun `missing madrasa block keeps the existing pick`() {
        val picked = SelectedMadrasa("Demo Madrasa", slug = "demo", kind = "guardian")
        val merged = mergeSelectedMadrasaAfterLogin(picked, null, null, "super_admin")
        assertEquals("demo", merged?.slug)
        assertEquals(LoginKind.TEACHER, merged?.loginKind)
        assertNull(mergeSelectedMadrasaAfterLogin(null, null, null, "teacher"))
    }
}
