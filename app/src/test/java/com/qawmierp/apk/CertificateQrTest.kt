package com.qawmierp.apk

import com.qawmierp.apk.core.network.dto.CertificateDto
import com.qawmierp.apk.core.network.dto.CertificateSnapshotDto
import com.qawmierp.apk.core.network.dto.IdCardDto
import com.qawmierp.apk.core.network.dto.MadrasaDto
import com.qawmierp.apk.ui.p2.VerifyQr
import com.qawmierp.apk.ui.p2.certificateDisplayData
import com.qawmierp.apk.ui.p2.serverIdCardData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Certificate preview + QR verification (director, 2027-01-02:
 * "Certificate preview dekha jay na ar official id card e qr o show
 * korche na"). QR links must match the web paths exactly:
 * /verify/{verification_id} and /verify/certificate/{token}.
 */
class CertificateQrTest {

    private val prodBase = "https://api.qawmierp.shop/api/mobile/"
    private val token = "a1b2c3d4e5f6a7b8c9d0e1f2"

    @Test
    fun `id card qr url is web verify path on api origin`() {
        assertEquals(
            "https://api.qawmierp.shop/verify/$token",
            VerifyQr.idCardUrl(prodBase, token)
        )
    }

    @Test
    fun `certificate qr url is web verify certificate path`() {
        assertEquals(
            "https://api.qawmierp.shop/verify/certificate/cert_$token",
            VerifyQr.certificateUrl(prodBase, "cert_$token")
        )
    }

    @Test
    fun `staging base keeps staging origin`() {
        assertEquals(
            "https://qawmierp-staging.netlify.app/verify/$token",
            VerifyQr.idCardUrl("https://qawmierp-staging.netlify.app/api/mobile/", token)
        )
    }

    @Test
    fun `no token or short predictable value means no qr`() {
        assertNull(VerifyQr.idCardUrl(prodBase, null))
        assertNull(VerifyQr.idCardUrl(prodBase, ""))
        // /verify rejects anything under 16 chars (card/student numbers).
        assertNull(VerifyQr.idCardUrl(prodBase, "AHM-480001"))
        assertNull(VerifyQr.certificateUrl(prodBase, null))
        assertNull(VerifyQr.certificateUrl(prodBase, "  "))
    }

    @Test
    fun `blank base falls back to production origin`() {
        assertEquals(
            "https://api.qawmierp.shop/verify/$token",
            VerifyQr.idCardUrl("", token)
        )
        assertEquals(
            "https://api.qawmierp.shop/verify/$token",
            VerifyQr.idCardUrl(null, token)
        )
    }

    @Test
    fun `official id card carries verify url from server token`() {
        val data = serverIdCardData(
            IdCardDto(id = "1", card_number = "AHM-480001", verification_id = token),
            student = null,
            madrasa = MadrasaDto(id = "m1", name = "মাদ্রাসা"),
            baseUrl = prodBase
        )
        assertEquals("https://api.qawmierp.shop/verify/$token", data.verifyUrl)
    }

    @Test
    fun `certificate display data maps snapshot and statement placeholders`() {
        val cert = CertificateDto(
            id = "c1",
            certificate_type_title = "চারিত্রিক সনদপত্র",
            certificate_number = "CERT-480001",
            status = "ISSUED",
            issue_date = "2027-01-02",
            purpose = "উচ্চশিক্ষা / চাকরি",
            additional_statement = "{{student_name}}, পিতা: {{father_name}}, জামাত: {{class_name}}।",
            verification_token = "cert_$token",
            snapshot = CertificateSnapshotDto(
                student_name = "মোঃ দেলওয়ার হোসেন রাফী",
                student_id_code = "AHM-480001",
                father_name = "পিতার নাম",
                class_name = "হিফজ",
                session_name = "১৪৪৭-৪৮ হিজরি",
                madrasa_name = "আলহাজ্ব আবুল হোসেন হাফিজিয়া মাদ্রাসা",
                madrasa_address = "কাতিয়ারচর, কিশোরগঞ্জ"
            )
        )
        val data = certificateDisplayData(cert, student = null, madrasa = null, baseUrl = prodBase)
        assertEquals("চারিত্রিক সনদপত্র", data.typeTitle)
        assertEquals("মোঃ দেলওয়ার হোসেন রাফী", data.studentName)
        assertEquals("AHM-480001", data.studentId)
        assertEquals("CERT-480001", data.certificateNumber)
        assertEquals("2027-01-02", data.issueDate)
        assertEquals(
            "মোঃ দেলওয়ার হোসেন রাফী, পিতা: পিতার নাম, জামাত: হিফজ।",
            data.statement
        )
        assertEquals(
            "https://api.qawmierp.shop/verify/certificate/cert_$token",
            data.verifyUrl
        )
        // Madrasa identity falls back to the certificate snapshot.
        assertEquals("আলহাজ্ব আবুল হোসেন হাফিজিয়া মাদ্রাসা", data.madrasaName)
        assertTrue(data.madrasaAddress!!.contains("কিশোরগঞ্জ"))
    }

    @Test
    fun `certificate without token or statement shows neither`() {
        val data = certificateDisplayData(
            CertificateDto(id = "c2", certificate_type_title = "অধ্যয়নরত প্রত্যয়নপত্র"),
            student = null, madrasa = null, baseUrl = prodBase
        )
        assertNull(data.verifyUrl)
        assertNull(data.statement)
    }
}
