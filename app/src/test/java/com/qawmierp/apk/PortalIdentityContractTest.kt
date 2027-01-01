package com.qawmierp.apk

import com.qawmierp.apk.core.network.dto.StudentPortalDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Madrasa identity + admission contract (2027-01-02): portal madrasa
 * carries address, routines carry teacher_name, the student portal
 * carries a top-level class_teacher, and active_student carries the
 * admission-detail fields. All nullable — older payloads without them
 * must still parse (tolerant parsing).
 */
class PortalIdentityContractTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun `new identity admission and teacher fields parse`() {
        val raw = """
        {
          "madrasa": {"id":"m1","name":"দারুল উলুম মাদ্রাসা",
                      "address":"মিরপুর, ঢাকা",
                      "logo_url":"https://cdn.example/logo.png"},
          "active_student": {
            "id":"s1","full_name":"আহমেদ আব্দুল্লাহ","roll_number":7,
            "student_id_formatted":"MM-480001","class_name":"হিফজ",
            "guardian_name":"মোঃ রফিক","parent_phone":"01700000000",
            "admission_date":"2026-01-05","session_name":"১৪৪৭-৪৮",
            "father_name":"মোঃ রফিক","mother_name":"ফাতেমা বেগম",
            "guardian_relation":"পিতা","address":"মিরপুর, ঢাকা",
            "residential_status":"আবাসিক","previous_madrasa":"নূরানী মাদ্রাসা"
          },
          "class_teacher": {"name":"মাওলানা আব্দুল্লাহ","designation":"নিগরান উস্তাদ"},
          "routines": [
            {"id":"r1","day_of_week":"Saturday","start_time":"08:00",
             "end_time":"09:00","subject_name":"হিফজ","class_name":"হিফজ",
             "teacher_name":"মাওলানা আব্দুল্লাহ"}
          ]
        }
        """.trimIndent()
        val parsed = json.decodeFromString(StudentPortalDto.serializer(), raw)
        assertEquals("মিরপুর, ঢাকা", parsed.madrasa?.address)
        assertEquals("মাওলানা আব্দুল্লাহ", parsed.class_teacher?.name)
        assertEquals("নিগরান উস্তাদ", parsed.class_teacher?.designation)
        assertEquals("মাওলানা আব্দুল্লাহ", parsed.routines.single().teacher_name)
        val st = parsed.active_student!!
        assertEquals("2026-01-05", st.admission_date)
        assertEquals("১৪৪৭-৪৮", st.session_name)
        assertEquals("মোঃ রফিক", st.father_name)
        assertEquals("ফাতেমা বেগম", st.mother_name)
        assertEquals("পিতা", st.guardian_relation)
        assertEquals("মিরপুর, ঢাকা", st.address)
        assertEquals("আবাসিক", st.residential_status)
        assertEquals("নূরানী মাদ্রাসা", st.previous_madrasa)
    }

    @Test
    fun `explicit nulls parse as null`() {
        val raw = """
        {
          "madrasa": {"id":"m1","name":"মাদ্রাসা","address":null,"logo_url":null},
          "active_student": {"id":"s1","full_name":"আহমেদ",
            "admission_date":null,"session_name":null,"father_name":null,
            "mother_name":null,"guardian_relation":null,"address":null,
            "residential_status":null,"previous_madrasa":null},
          "class_teacher": null,
          "routines": [{"id":"r1","teacher_name":null}]
        }
        """.trimIndent()
        val parsed = json.decodeFromString(StudentPortalDto.serializer(), raw)
        assertNull(parsed.madrasa?.address)
        assertNull(parsed.class_teacher)
        assertNull(parsed.routines.single().teacher_name)
        assertNull(parsed.active_student?.admission_date)
        assertNull(parsed.active_student?.previous_madrasa)
    }

    @Test
    fun `older payload without new fields still parses`() {
        val raw = """
        {
          "madrasa": {"id":"m1","name":"মাদ্রাসা","logo_url":null},
          "active_student": {"id":"s1","full_name":"আহমেদ"},
          "routines": [{"id":"r1","subject_name":"হিফজ"}]
        }
        """.trimIndent()
        val parsed = json.decodeFromString(StudentPortalDto.serializer(), raw)
        assertNull(parsed.madrasa?.address)
        assertNull(parsed.class_teacher)
        assertNull(parsed.routines.single().teacher_name)
        assertNull(parsed.active_student?.father_name)
    }
}
