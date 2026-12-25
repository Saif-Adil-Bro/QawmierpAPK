package com.qawmierp.apk

import com.qawmierp.apk.core.network.dto.AssignmentDto
import com.qawmierp.apk.core.network.dto.AssignmentRequest
import com.qawmierp.apk.core.network.dto.CertificateDto
import com.qawmierp.apk.core.network.dto.CreateExamResultRequest
import com.qawmierp.apk.core.network.dto.CreateParentFeedbackRequest
import com.qawmierp.apk.core.network.dto.ExamDto
import com.qawmierp.apk.core.network.dto.ExamResultDto
import com.qawmierp.apk.core.network.dto.FeeStructureDto
import com.qawmierp.apk.core.network.dto.FeeWaiverDto
import com.qawmierp.apk.core.network.dto.IdCardDto
import com.qawmierp.apk.core.network.dto.NooraniProgressRequest
import com.qawmierp.apk.core.network.dto.NooraniResponseDto
import com.qawmierp.apk.core.network.dto.ParentFeedbackDto
import com.qawmierp.apk.core.network.dto.SessionDto
import com.qawmierp.apk.core.network.dto.StaffDto
import com.qawmierp.apk.core.network.dto.SyllabusDto
import com.qawmierp.apk.core.network.dto.SyllabusRequest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 22B pins: web contract fixtures (exam-result-permissions,
 * parent-feedback-guardian, id-card-portal, certificate-portal) and the
 * route/guard shapes for assignments, syllabus, noorani and admin reads.
 */
class P2ContractTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun `exam result nested students and exams shape parses`() {
        val raw = """{
          "id": "res-1", "exam_id": "exam-1", "student_id": "stu-1",
          "subject_name": "আরবি", "marks_obtained": 85, "total_marks": 100,
          "written_marks": 60, "oral_marks": 25, "remarks": "ভালো",
          "exams": {"id": "exam-1", "title": "বার্ষিক পরীক্ষা"},
          "students": {"id": "stu-1", "first_name": "ডেমো", "last_name": "শিক্ষার্থী",
                       "roll_number": 7}
        }"""
        val parsed = json.decodeFromString(ExamResultDto.serializer(), raw)
        assertEquals("ডেমো শিক্ষার্থী", parsed.displayStudentName)
        assertEquals("বার্ষিক পরীক্ষা", parsed.displayExamTitle)
        assertEquals("7", parsed.students?.rollText)
        assertEquals(85.0, parsed.marks_obtained, 0.0)

        val exam = json.decodeFromString(
            ExamDto.serializer(),
            """{"id":"exam-1","title":"বার্ষিক পরীক্ষা","year":"2026","status":"Ongoing"}"""
        )
        assertEquals("বার্ষিক পরীক্ষা", exam.displayName)

        // Create request carries only RESULT_ALLOWED_FIELDS keys.
        val request = json.encodeToString(
            CreateExamResultRequest("exam-1", "stu-1", "আরবি", 85.0, 100.0)
        )
        assertTrue(request.contains("\"subject_name\":\"আরবি\""))
        assertFalse(request.contains("grade"))
        assertFalse(request.contains("remarks"))
    }

    @Test
    fun `guardian feedback fixture request and response shape`() {
        val request = json.encodeToString(
            CreateParentFeedbackRequest(
                student_id = "stu-demo-1",
                subject = "ছুটির আবেদন",
                description = "আগামীকাল ছুটি চাই",
                action_type = "COMPLAINT",
                urgency = "Urgent"
            )
        )
        // Exactly the fixture request_keys; ignored_client_keys never sent.
        // (GENERAL/Normal are the DTO defaults and are omitted on encode;
        // the server defaults them the same way.)
        for (key in listOf("student_id", "subject", "description", "action_type", "urgency")) {
            assertTrue(request.contains("\"$key\""))
        }
        for (key in listOf(
            "guardian_name", "parent_name", "student_name", "guardian_phone", "class_name"
        )) {
            assertFalse(request.contains(key))
        }

        val raw = """{
          "id": "fb-1", "madrasa_id": "demo", "action_type": "GENERAL",
          "type_bangla": "সাধারণ আবেদন", "subject": "ছুটির আবেদন",
          "description": "আগামীকাল ছুটি চাই", "student_id": "stu-demo-1",
          "student_name": "ডেমো শিক্ষার্থী", "class_name": "হিফজ",
          "guardian_name": "ডেমো অভিভাবক", "status": "PENDING",
          "status_bangla": "অপেক্ষমান", "urgency": "Normal",
          "official_response": null, "created_at": "2026-01-15T04:00:00.000Z"
        }"""
        val parsed = json.decodeFromString(ParentFeedbackDto.serializer(), raw)
        assertEquals("ডেমো অভিভাবক", parsed.guardian_name)
        assertEquals("PENDING", parsed.status)
        assertEquals("stu-demo-1", parsed.student_id)
    }

    @Test
    fun `id card and certificate portal fixtures parse`() {
        val card = json.decodeFromString(
            IdCardDto.serializer(),
            """{"id":"idc_demo_1","student_id":"stu-demo-1","session_id":"default",
                "card_number":"QM-26-0001","status":"ACTIVE",
                "issue_date":"2026-01-15","expiry_date":"2027-01-15",
                "verification_token":"must-not-be-modelled",
                "snapshot":{"student_name":"ডেমো শিক্ষার্থী","class_name":"হিফজ",
                            "roll_number":"7"}}"""
        )
        assertEquals("QM-26-0001", card.card_number)
        assertEquals("ডেমো শিক্ষার্থী", card.snapshot?.student_name)
        assertEquals("7", card.snapshot?.rollText)

        val cert = json.decodeFromString(
            CertificateDto.serializer(),
            """{"id":"cert_demo_1","student_id":"stu-demo-1",
                "student_name":"ডেমো শিক্ষার্থী","type":"TESTIMONIAL",
                "certificate_no":"CERT-2026-001"}"""
        )
        assertEquals("CERT-2026-001", cert.displayNumber)
        assertEquals("TESTIMONIAL", cert.displayType)
        assertEquals("ডেমো শিক্ষার্থী", cert.displayStudentName)

        val current = json.decodeFromString(
            CertificateDto.serializer(),
            """{"id":"cert-2","student_id":"stu-1","certificate_number":"CERT-2026-000125",
                "certificate_type_title":"প্রশংসাপত্র","status":"ISSUED",
                "snapshot":{"student_name":"ডেমো","class_name":"হিফজ"}}"""
        )
        assertEquals("CERT-2026-000125", current.displayNumber)
        assertEquals("প্রশংসাপত্র", current.displayType)
    }

    @Test
    fun `assignment and syllabus shapes and allowed request keys`() {
        val assignment = json.decodeFromString(
            AssignmentDto.serializer(),
            """{"id":"asg_1","title":"হোমওয়ার্ক","type":"HOMEWORK",
                "type_bangla":"হোমওয়ার্ক","target_type":"CLASS","class_id":"cls-1",
                "class_name":"হিফজ","subject_name":"আরবি","status":"ACTIVE",
                "assigned_date":"2026-01-15","due_date":"2026-01-16",
                "teacher_name":"ডেমো উস্তাদ"}"""
        )
        assertEquals("হিফজ", assignment.class_name)

        val request = json.encodeToString(
            AssignmentRequest(
                title = "হোমওয়ার্ক", class_id = "cls-1",
                subject_name = "আরবি", due_date = "2026-01-16"
            )
        )
        assertTrue(request.contains("\"class_id\":\"cls-1\""))
        // Server-derived author fields are never sent.
        assertFalse(request.contains("teacher_name"))
        assertFalse(request.contains("teacher_id"))
        assertFalse(request.contains("student_id"))

        val syllabus = json.decodeFromString(
            SyllabusDto.serializer(),
            """{"id":"syl_1","title":"আরবি সিলেবাস","book_name":"কিতাব",
                "class_id":"cls-1","class_name":"হিফজ","subject_name":"আরবি",
                "status":"ACTIVE","total_pages":120,
                "chapters":[{"id":"ch-1","name":"অধ্যায় ১","order":1,
                             "topics":[{"id":"t-1","name":"পাঠ ১",
                                        "progress_percentage":50}]}]}"""
        )
        assertEquals(120, syllabus.total_pages)
        assertEquals(1, syllabus.chapters.size)
        assertEquals("পাঠ ১", syllabus.chapters[0].topics[0].name)

        val syllabusRequest = json.encodeToString(
            SyllabusRequest(title = "আরবি সিলেবাস", class_id = "cls-1", status = "ACTIVE")
        )
        assertFalse(syllabusRequest.contains("teacher_id"))
        assertFalse(syllabusRequest.contains("chapters"))
    }

    @Test
    fun `noorani curriculum and progress map parse without audio`() {
        val raw = """{
          "curriculum": {
            "takhtis": [{"id":1,"numberBangla":"১","title":"মুফরাদাত",
                         "arabicExample":"ا ب ت","description":"হরফ পরিচয়",
                         "learningObjectives":["হরফ চেনা"],"totalSubLessons":4}],
            "makharij": [{"id":1,"numberBangla":"১","name":"হালক",
                          "letters":["ء"],"lettersArabic":"ء","organ":"হালক (কণ্ঠনালী)",
                          "description":"কণ্ঠনালীর শেষ"}]
          },
          "progress_map": {
            "stu-1": {"student_id":"stu-1","currentTakhtiId":2,
                      "completedTakhtis":[1],"makhrajWeaknesses":[1],
                      "evaluationStatus":"IN_PROGRESS","teacherNotes":"ভালো"}
          }
        }"""
        val parsed = json.decodeFromString(NooraniResponseDto.serializer(), raw)
        assertEquals(1, parsed.curriculum.takhtis.size)
        assertEquals(2, parsed.progress_map["stu-1"]?.currentTakhtiId)
        assertEquals(listOf(1), parsed.progress_map["stu-1"]?.completedTakhtis)

        val request = json.encodeToString(
            NooraniProgressRequest(
                student_id = "stu-1", currentTakhtiId = 2,
                completedTakhtis = listOf(1), evaluationStatus = "IN_PROGRESS"
            )
        )
        assertTrue(request.contains("\"currentTakhtiId\":2"))
        assertFalse(request.contains("audio"))
    }

    @Test
    fun `admin read shapes parse`() {
        val staff = json.decodeFromString(
            StaffDto.serializer(),
            """{"id":"stf_1","full_name":"ডেমো উস্তাদ","phone":"01xxxxxxxxx",
                "designation":"শিক্ষক","category":"TEACHER","status":"ACTIVE",
                "salary":{"basic":10000},"personal":{"nid_number":"hidden"}}"""
        )
        assertEquals("ডেমো উস্তাদ", staff.displayName)
        assertEquals("শিক্ষক", staff.designation)

        val session = json.decodeFromString(
            SessionDto.serializer(),
            """{"id":"ses-1","name":"২০২৬ শিক্ষাবর্ষ","code":"2026",
                "hijri_year":"1447","start_date":"2026-01-01",
                "end_date":"2026-12-31","status":"ACTIVE","is_active":true}"""
        )
        assertEquals("1447", session.hijriYearText)
        assertEquals(true, session.is_active)

        val structure = json.decodeFromString(
            FeeStructureDto.serializer(),
            """{"id":"fs-1","name":"হিফজ ফি","class_name":"হিফজ",
                "student_category":"ALL","total_monthly_amount":1500,
                "total_onetime_amount":500,
                "fee_structure_items":[
                  {"id":"item-1","fee_type_id":"ft-1","amount":1000,
                   "frequency":"MONTHLY","fee_types":{"id":"ft-1","name":"বেতন"}},
                  {"id":"item-2","fee_type_name":"খাবার","amount":500,
                   "frequency":"MONTHLY"}]}"""
        )
        assertEquals(1500.0, structure.total_monthly_amount!!, 0.0)
        assertEquals("বেতন", structure.fee_structure_items[0].displayName)
        assertEquals("খাবার", structure.fee_structure_items[1].displayName)

        val waiver = json.decodeFromString(
            FeeWaiverDto.serializer(),
            """{"id":"wv-1","student_id":"stu-1","discount_type":"PERCENT",
                "value":50,"reason":"এতিম","status":"APPROVED",
                "created_at":"2026-01-15T04:00:00.000Z"}"""
        )
        assertEquals("APPROVED", waiver.status)
        assertEquals(50.0, waiver.value!!, 0.0)
    }
}
