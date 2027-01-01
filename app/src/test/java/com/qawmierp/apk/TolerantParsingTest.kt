package com.qawmierp.apk

import com.qawmierp.apk.core.network.dto.StudentPortalDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Regression: kitab page_from is free text on the web ("মদ্দে লাযীম").
 * One such field must not break the whole guardian portal snapshot.
 */
class TolerantParsingTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun `kitab page free text keeps portal parseable and text visible`() {
        val raw = """{
          "students": [], "attendance": [], "fees": [], "fee_invoices": [],
          "total_paid": "৬০০", "total_due": 400,
          "exam_results": [
            { "id": "e1", "exam_name": "পরীক্ষা", "subject_name": "তাজবীদ",
              "marks_obtained": "85", "total_marks": 100, "grade": "A" }
          ],
          "hifz_logs": [
            { "id": "h1", "student_id": "s1", "log_date": "2027-01-01",
              "sabak_para": "পারা ৫", "sabak_page": 12 }
          ],
          "kitab_logs": [
            { "id": "k1", "student_id": "s1", "log_date": "2027-01-01",
              "kitab_name": "তাজবীদ", "page_from": "মদ্দে লাযীম", "page_to": null },
            { "id": "k2", "student_id": "s1", "log_date": "2027-01-01",
              "kitab_name": "হেদায়া", "page_from": 10, "page_to": "১২" }
          ],
          "routines": [], "assignments": [
            { "id": "a1", "title": "কাজ", "page_from": 5, "page_to": "পৃষ্ঠা ৯" }
          ],
          "holidays": [
            { "id": "hd1", "title": "ছুটি", "total_days": "৩" }
          ],
          "notices": []
        }"""
        val parsed = json.decodeFromString(StudentPortalDto.serializer(), raw)
        assertEquals("মদ্দে লাযীম", parsed.kitab_logs[0].page_from)
        assertNull(parsed.kitab_logs[0].page_to)
        assertEquals("10", parsed.kitab_logs[1].page_from)
        assertEquals("১২", parsed.kitab_logs[1].page_to)
        assertEquals("পারা ৫", parsed.hifz_logs[0].sabak_para)
        assertEquals("12", parsed.hifz_logs[0].sabak_page)
        assertEquals(600.0, parsed.total_paid, 0.01)
        assertEquals(85.0, parsed.exam_results[0].marks_obtained!!, 0.01)
        assertEquals("5", parsed.assignments[0].page_from)
        assertEquals(3, parsed.holidays[0].total_days)
    }

    @Test
    fun `one malformed row does not blank the portal`() {
        val raw = """{
          "kitab_logs": [
            { "id": "bad", "student_id": ["not", "a", "string"] },
            { "id": "k1", "student_id": "s1", "kitab_name": "তাজবীদ",
              "page_from": "মদ্দে লাযীম" }
          ],
          "notices": [ { "id": "n1", "title": "নোটিশ" } ]
        }"""
        val parsed = json.decodeFromString(StudentPortalDto.serializer(), raw)
        assertEquals(1, parsed.kitab_logs.size)
        assertEquals("k1", parsed.kitab_logs[0].id)
        assertEquals(1, parsed.notices.size)
    }
}
