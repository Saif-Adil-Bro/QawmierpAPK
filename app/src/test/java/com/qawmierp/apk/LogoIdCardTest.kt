package com.qawmierp.apk

import com.qawmierp.apk.core.media.ImageUrls
import com.qawmierp.apk.core.network.dto.IdCardDto
import com.qawmierp.apk.core.network.dto.IdCardSnapshotDto
import com.qawmierp.apk.core.network.dto.MadrasaDto
import com.qawmierp.apk.core.network.dto.StudentDto
import com.qawmierp.apk.core.storage.mergeMadrasaIdentity
import com.qawmierp.apk.ui.p2.generatedIdCardData
import com.qawmierp.apk.ui.p2.serverIdCardData
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Logo URL hardening + ID card mapping (director, 2027-01-02). */
class LogoIdCardTest {

    // ------------------------------------------------------------ logo URL

    @Test
    fun `blank and junk logo values are not loadable`() {
        assertNull(ImageUrls.normalize(null))
        assertNull(ImageUrls.normalize(""))
        assertNull(ImageUrls.normalize("   "))
        assertNull(ImageUrls.normalize("null"))
        assertNull(ImageUrls.normalize("undefined"))
        assertTrue(ImageUrls.candidates(null).isEmpty())
    }

    @Test
    fun `absolute https logo passes through trimmed`() {
        assertEquals(
            "https://cdn.example/logo.png",
            ImageUrls.normalize("  https://cdn.example/logo.png  ")
        )
        assertEquals(
            listOf("https://cdn.example/logo.png"),
            ImageUrls.candidates("https://cdn.example/logo.png")
        )
    }

    @Test
    fun `relative logo resolves against production origin not api path`() {
        assertEquals(
            "https://api.qawmierp.shop/uploads/logo.png",
            ImageUrls.normalize("/uploads/logo.png")
        )
        assertEquals(
            "https://api.qawmierp.shop/uploads/logo.png",
            ImageUrls.normalize("uploads/logo.png")
        )
        // Even when the API base carries /api/mobile/, root stays root.
        assertEquals(
            "https://api.qawmierp.shop/uploads/logo.png",
            ImageUrls.normalize(
                "/uploads/logo.png", "https://api.qawmierp.shop/api/mobile/"
            )
        )
    }

    @Test
    fun `protocol relative logo becomes https`() {
        assertEquals(
            "https://cdn.example/logo.png",
            ImageUrls.normalize("//cdn.example/logo.png")
        )
    }

    @Test
    fun `http logo retries once over https`() {
        assertEquals(
            listOf("http://cdn.example/logo.png", "https://cdn.example/logo.png"),
            ImageUrls.candidates("http://cdn.example/logo.png")
        )
    }

    @Test
    fun `spaces in logo url are encoded`() {
        assertEquals(
            "https://cdn.example/my%20logo.png",
            ImageUrls.normalize("https://cdn.example/my logo.png")
        )
    }

    // ------------------------------------------------- session logo repair

    @Test
    fun `portal logo fills a blank stored logo`() {
        val stored = MadrasaDto(id = "m1", name = "মাদ্রাসা", logo_url = null)
        val portal = MadrasaDto(
            id = "m1", name = "মাদ্রাসা", address = "ঢাকা",
            logo_url = "https://cdn.example/logo.png"
        )
        val merged = mergeMadrasaIdentity(stored, portal)
        assertEquals("https://cdn.example/logo.png", merged?.logo_url)
        assertEquals("ঢাকা", merged?.address)
    }

    @Test
    fun `blank incoming logo never erases a known logo`() {
        val stored = MadrasaDto(
            id = "m1", name = "মাদ্রাসা", logo_url = "https://cdn.example/logo.png"
        )
        val incoming = MadrasaDto(id = "m1", name = "মাদ্রাসা", logo_url = "")
        assertEquals(
            "https://cdn.example/logo.png",
            mergeMadrasaIdentity(stored, incoming)?.logo_url
        )
        assertEquals(stored, mergeMadrasaIdentity(stored, null))
    }

    @Test
    fun `different madrasa snapshot replaces stored identity`() {
        val stored = MadrasaDto(
            id = "m1", name = "পুরনো", logo_url = "https://cdn.example/old.png"
        )
        val incoming = MadrasaDto(id = "m2", name = "নতুন", logo_url = null)
        val merged = mergeMadrasaIdentity(stored, incoming)
        assertEquals("m2", merged?.id)
        assertNull(merged?.logo_url)
    }

    // ------------------------------------------------------------ ID card

    private val madrasa = MadrasaDto(
        id = "m1", name = "দারুল উলুম মাদ্রাসা", address = "ঢাকা",
        logo_url = "https://cdn.example/logo.png"
    )
    private val student = StudentDto(
        id = "s1", full_name = "আহমাদ আব্দুল্লাহ", roll_number = "5",
        student_id_formatted = "MM-480001", class_name = "হিফজ",
        session_name = "1447-48", photo_url = "https://cdn.example/p.jpg"
    )

    @Test
    fun `generated card uses student and madrasa data with no invented number`() {
        val data = generatedIdCardData(student, madrasa)
        assertTrue(data.isAppGenerated)
        assertEquals("দারুল উলুম মাদ্রাসা", data.madrasaName)
        assertEquals("ঢাকা", data.madrasaAddress)
        assertEquals("https://cdn.example/logo.png", data.logoUrl)
        assertEquals("আহমাদ আব্দুল্লাহ", data.studentName)
        assertEquals("MM-480001", data.studentId)
        assertEquals("5", data.roll)
        assertEquals("হিফজ", data.className)
        assertEquals("1447-48", data.sessionName)
        // Nothing fabricated: no card number, dates or status.
        assertNull(data.cardNumber)
        assertNull(data.issueDate)
        assertNull(data.expiryDate)
        assertNull(data.status)
    }

    @Test
    fun `server card prefers snapshot and keeps card number and dates`() {
        val card = IdCardDto(
            id = "c1", student_id = "s1", card_number = "CARD-100",
            status = "active", issue_date = "2026-01-01T00:00:00Z",
            expiry_date = "2027-01-01",
            snapshot = IdCardSnapshotDto(
                student_name = "আহমাদ আব্দুল্লাহ",
                student_id_code = "MM-480001",
                roll_number = JsonPrimitive(5),
                class_name = "হিফজ", session_name = "1447-48"
            )
        )
        val data = serverIdCardData(card, student, madrasa)
        assertFalse(data.isAppGenerated)
        assertEquals("CARD-100", data.cardNumber)
        assertEquals("MM-480001", data.studentId)
        assertEquals("5", data.roll)
        assertEquals("2026-01-01", data.issueDate)
        assertEquals("2027-01-01", data.expiryDate)
        assertEquals("active", data.status)
        assertEquals("https://cdn.example/p.jpg", data.photoUrl)
    }

    @Test
    fun `server card with thin snapshot falls back to student row`() {
        val card = IdCardDto(id = "c2", student_id = "s1", card_number = "CARD-101")
        val data = serverIdCardData(card, student, madrasa)
        assertEquals("আহমাদ আব্দুল্লাহ", data.studentName)
        assertEquals("MM-480001", data.studentId)
        assertEquals("হিফজ", data.className)
        assertEquals("CARD-101", data.cardNumber)
    }
}
