package com.qawmierp.apk

import com.qawmierp.apk.core.network.dto.StudentPortalDto
import com.qawmierp.apk.core.network.dto.TeacherPortalDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Fixtures shaped like the REAL web portal snapshot
 * (lib/portal/snapshot.ts + identity.ts), not the shape the APK once
 * wished for: students carry first/last name + full_name alias,
 * student_id_formatted/student_id_code, hifz rows carry numeric
 * sabak_para/sabak_page/saboki_para/amukhta_para (no sabak text),
 * exam rows carry the joined exam_name/grade, and both portals carry
 * madrasa {id,name,logo_url}.
 */
class PortalContractFixtureTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun `student portal snapshot fixture parses with name id photo logo hifz exam`() {
        val raw = """
        {
          "version": 1, "portal": "student", "is_admin_preview": false,
          "profile": {"id":"u1","madrasa_id":"m1","role":"guardian_student","full_name":"অভিভাবক"},
          "madrasa": {"id":"m1","name":"দারুল উলুম মাদ্রাসা","logo_url":"https://cdn.example/logo.png"},
          "students": [
            {"id":"s1","madrasa_id":"m1","first_name":"আহমেদ","last_name":"আব্দুল্লাহ",
             "full_name":"আহমেদ আব্দুল্লাহ","roll_number":7,
             "student_id_formatted":"MM-480001","student_id_code":"MM-480001",
             "class_id":"c1","class_name":"হিফজ","classes":{"id":"c1","name":"হিফজ"},
             "photo_url":"https://cdn.example/s1.jpg"},
            {"id":"s2","madrasa_id":"m1","first_name":"ফাতেমা","last_name":null,
             "full_name":"ফাতেমা","roll_number":3,
             "student_id_formatted":"MM-480002","student_id_code":"MM-480002",
             "class_id":"c1","class_name":"হিফজ","classes":{"id":"c1","name":"হিফজ"},
             "photo_url":null}
          ],
          "active_student": {"id":"s1","madrasa_id":"m1","first_name":"আহমেদ","last_name":"আব্দুল্লাহ",
            "full_name":"আহমেদ আব্দুল্লাহ","roll_number":7,"class_id":"c1",
            "student_id":"MM-480001","student_id_formatted":"MM-480001","student_id_code":"MM-480001",
            "photo_url":"https://cdn.example/s1.jpg","classes":{"id":"c1","name":"হিফজ"}},
          "attendance": [
            {"id":"a1","student_id":"s1","date":"2027-01-01","status":"Present"},
            {"id":"a2","student_id":"s1","date":"2027-01-02","status":"Leave"}
          ],
          "hifz_logs": [
            {"id":"h1","student_id":"s1","log_date":"2027-01-01","sabak_para":19,
             "sabak_page":4,"saboki_para":18,"amukhta_para":10,
             "performance_rating":"Excellent","notes":"মাশাআল্লাহ"}
          ],
          "exam_results": [
            {"id":"r1","student_id":"s1","exam_id":"e1","subject_name":"তাজবীদ",
             "marks_obtained":85,"total_marks":100,
             "exam_name":"বার্ষিক পরীক্ষা ২০২৬","grade":"মুমতায"}
          ],
          "exam_summaries": [{"id":"s1_e1","exam_title":"বার্ষিক পরীক্ষা ২০২৬","grade_label":"মুমতায"}],
          "fee_invoices": [], "total_paid": 0, "total_due": 0,
          "routines": [], "assignments": [], "holidays": [], "notices": [], "kitab_logs": []
        }"""
        val parsed = json.decodeFromString(StudentPortalDto.serializer(), raw)
        assertEquals("দারুল উলুম মাদ্রাসা", parsed.madrasa?.name)
        assertEquals("https://cdn.example/logo.png", parsed.madrasa?.logo_url)
        assertEquals("আহমেদ আব্দুল্লাহ", parsed.students[0].displayName)
        assertEquals("MM-480001", parsed.students[0].displayId)
        assertEquals("https://cdn.example/s1.jpg", parsed.students[0].photo_url)
        assertEquals("ফাতেমা", parsed.students[1].displayName)
        assertEquals("আহমেদ আব্দুল্লাহ", parsed.active_student?.displayName)
        assertEquals("MM-480001", parsed.active_student?.displayId)
        val hifz = parsed.hifz_logs[0]
        assertEquals("19", hifz.sabak_para)
        assertEquals("4", hifz.sabak_page)
        assertEquals("18", hifz.saboki_para)
        assertEquals("10", hifz.amukhta_para)
        assertEquals("বার্ষিক পরীক্ষা ২০২৬", parsed.exam_results[0].exam_name)
        assertEquals("মুমতায", parsed.exam_results[0].grade)
    }

    @Test
    fun `teacher portal snapshot fixture parses with teacher and student aliases`() {
        val raw = """
        {
          "version": 1, "portal": "teacher",
          "madrasa": {"id":"m1","name":"দারুল উলুম মাদ্রাসা","logo_url":"https://cdn.example/logo.png"},
          "teacher": {"id":"t1","first_name":"মাওলানা","last_name":"রফিক",
            "name":"মাওলানা রফিক","full_name":"মাওলানা রফিক",
            "designation":"হিফজ উস্তাদ","photo_url":"https://cdn.example/t1.jpg"},
          "students": [
            {"id":"s1","madrasa_id":"m1","first_name":"আহমেদ","last_name":"আব্দুল্লাহ",
             "full_name":"আহমেদ আব্দুল্লাহ","class_id":"c1","class_name":"হিফজ",
             "classes":{"id":"c1","name":"হিফজ"},"roll_number":7,
             "student_id":"MM-480001","student_id_formatted":"MM-480001","student_id_code":"MM-480001",
             "photo_url":"https://cdn.example/s1.jpg"}
          ],
          "classes": [{"id":"c1","name":"হিফজ"}],
          "routines": [], "notices": [], "attendance": [], "hifz_logs": [],
          "kitab_logs": [], "holidays": [], "assignments": [],
          "assigned_subjects": [], "in_charge_classes": [],
          "exam_results": [], "exam_subjects": [], "exams": []
        }"""
        val parsed = json.decodeFromString(TeacherPortalDto.serializer(), raw)
        assertEquals("https://cdn.example/logo.png", parsed.madrasa?.logo_url)
        assertEquals("মাওলানা রফিক", parsed.teacher?.displayName)
        assertEquals("https://cdn.example/t1.jpg", parsed.teacher?.photo_url)
        assertEquals("আহমেদ আব্দুল্লাহ", parsed.students[0].displayName)
        assertEquals("MM-480001", parsed.students[0].displayId)
    }

    @Test
    fun `generic students and teachers rows without full_name still display`() {
        // Generic mobile list rows: first/last only (full_name alias may
        // be absent on an older server) — displayName must not be blank.
        val raw = """{"students":[{"id":"s9","first_name":"ইউসুফ","last_name":"আলী","class_id":"c1"}]}"""
        val parsed = json.decodeFromString(StudentPortalDto.serializer(), raw)
        assertEquals("ইউসুফ আলী", parsed.students[0].displayName)
    }
}
