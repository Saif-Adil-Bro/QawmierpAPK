package com.qawmierp.apk

import com.qawmierp.apk.core.i18n.filterDecimalInput
import com.qawmierp.apk.core.i18n.filterIntegerInput
import com.qawmierp.apk.core.i18n.parseFlexibleDouble
import com.qawmierp.apk.core.i18n.parseFlexibleInt
import com.qawmierp.apk.core.network.ApiResponse
import com.qawmierp.apk.core.network.PaginationMeta
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.*
import com.qawmierp.apk.core.storage.AttendanceSyncCoordinator
import com.qawmierp.apk.core.storage.PendingAttendanceDao
import com.qawmierp.apk.core.storage.PendingAttendanceEntity
import com.qawmierp.apk.core.storage.SessionManager
import com.qawmierp.apk.ui.academic.AttendancePrefill
import com.qawmierp.apk.ui.portal.RoutineDays
import com.qawmierp.apk.ui.portal.ScanAttendanceQrParser
import com.qawmierp.apk.ui.portal.TeacherExamRoutineSorter
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class TeacherPortalFixTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    // --------------------------------------------------------- Teacher Home DTO

    @Test
    fun `teacher portal decodes home DTO, kpi, pending, marks_summary, exam_routines, and notice class_name`() {
        val raw = """{
          "home": {
            "date": "2027-01-02",
            "day_of_week": "Saturday",
            "madrasa": {
              "id": "m1",
              "name": "জামিয়া ইসলামিয়া",
              "address": "ঢাকা, বাংলাদেশ",
              "logo_url": "https://cdn.example.com/logo.png"
            },
            "teacher": {
              "id": "t1",
              "full_name": "মাওলানা আহমদ",
              "designation": "সিনিয়র মুহাদ্দিস",
              "photo_url": "https://cdn.example.com/t1.jpg"
            },
            "today_routine": [
              { "id": "r2", "day_of_week": "Saturday", "start_time": "10:00", "end_time": "10:45", "subject_name": "হেদায়া", "class_name": "জালালাইন", "room": "রুম ১০২" },
              { "id": "r1", "day_of_week": "Saturday", "start_time": "9:00", "end_time": "9:45", "subject_name": "মিশকাত", "class_name": "মিশকাত", "room": "রুম ১০১" }
            ],
            "kpi": {
              "date": "2027-01-02",
              "total_students": 40,
              "present": 34,
              "absent": 4,
              "late": 1,
              "leave": 1,
              "marked": 40,
              "unmarked": 0,
              "attendance_percentage": 90
            },
            "pending": {
              "marks_entry_pending": 12,
              "leave_pending": 2,
              "attendance_unmarked": 0
            }
          },
          "marks_summary": [
            {
              "exam_id": "ex1",
              "exam_name": "প্রথম সাময়িক ২০২৭",
              "is_published": "false",
              "is_locked": false,
              "class_id": "c1",
              "class_name": "মিযান",
              "subject_name": "নাহব",
              "total_marks": 100,
              "pass_marks": 33,
              "total_students": 20,
              "entered_count": 15,
              "pending_count": 5,
              "average_marks": 78.5,
              "highest_marks": 96,
              "lowest_marks": 42,
              "pass_count": 15
            }
          ],
          "exam_routines": [
            {
              "id": "er1",
              "exam_id": "ex1",
              "exam_name": "প্রথম সাময়িক ২০২৭",
              "class_id": "c1",
              "class_name": "মিযান",
              "subject_name": "নাহব",
              "exam_date": "2027-02-10",
              "start_time": "09:00",
              "end_time": "12:00",
              "room_number": 204
            }
          ],
          "notices": [
            {
              "id": "n1",
              "title": "বিশেষ নোটিশ",
              "content": "আগামীকাল সকাল ৮টায় উপস্থিত থাকুন।",
              "class_id": "c1",
              "class_name": "মিযান",
              "created_at": "2027-01-02T06:00:00Z"
            }
          ],
          "exams": [
            { "id": "ex1", "title": "প্রথম সাময়িক", "year": 2027, "is_published": true, "is_locked": true }
          ]
        }"""

        val dto = json.decodeFromString(TeacherPortalDto.serializer(), raw)
        assertEquals("জামিয়া ইসলামিয়া", dto.resolvedMadrasa?.name)
        assertEquals("ঢাকা, বাংলাদেশ", dto.resolvedMadrasa?.address)
        assertEquals("মাওলানা আহমদ", dto.resolvedTeacher?.displayName)
        assertEquals("সিনিয়র মুহাদ্দিস", dto.resolvedTeacher?.designation)

        val today = RoutineDays.resolveTeacherTodayRoutines(
            homeTodayRoutine = dto.home?.today_routine,
            topLevelTodayRoutine = dto.today_routine,
            allRoutines = dto.routines
        )
        assertEquals(listOf("r1", "r2"), today.map { it.id })
        assertEquals("রুম ১০১", today[0].displayRoom)

        val kpi = dto.resolvedKpi("2027-01-02")
        assertEquals(40, kpi.total_students)
        assertEquals(34, kpi.present)
        assertEquals(4, kpi.absent)
        assertEquals(90, kpi.attendance_percentage)

        val pending = dto.resolvedPending("2027-01-02")
        assertEquals(12, pending.marks_entry_pending)
        assertEquals(2, pending.leave_pending)
        assertEquals(0, pending.attendance_unmarked)

        assertEquals(1, dto.resolvedMarksSummary.size)
        assertEquals("নাহব", dto.resolvedMarksSummary[0].subject_name)
        assertEquals(5, dto.resolvedMarksSummary[0].pending_count)
        assertEquals("204", dto.exam_routines[0].room_number)
        assertEquals("মিযান", dto.notices[0].class_name)

        val exam = json.decodeFromJsonElement<ExamDto>(dto.exams[0])
        assertEquals("2027", exam.year)
        assertTrue(exam.isFrozen)
    }

    @Test
    fun `teacher portal derives kpi and respects explicit empty today_routine`() {
        val raw = """{
          "madrasa": { "id": "m1", "name": "পুরনো সার্ভার মাদ্রাসা" },
          "teacher": { "id": "t1", "first_name": "হাফেজ", "last_name": "করিম" },
          "home": { "today_routine": [] },
          "students": [
            { "id": "s1", "full_name": "আবদুল্লাহ" },
            { "id": "s2", "full_name": "ইব্রাহিম" },
            { "id": "s3", "full_name": "ইউসুফ" }
          ],
          "attendance": [
            { "id": "a1", "student_id": "s1", "date": "2027-01-02", "status": "present" },
            { "id": "a2", "student_id": "s2", "date": "2027-01-02", "status": "Absent" },
            { "id": "a3", "student_id": "s3", "date": "2027-01-01", "status": "Present" }
          ],
          "routines": [
            { "id": "r1", "day_of_week": "Saturday", "start_time": "08:00", "subject_name": "হিফজ" }
          ],
          "result_summary": [
            { "exam_id": "e1", "class_id": "c1", "subject_name": "কুরআন", "pending_count": 3, "is_locked": false }
          ]
        }"""
        val dto = json.decodeFromString(TeacherPortalDto.serializer(), raw)
        // Explicit empty home.today_routine (e.g. off-day) must NOT fall back to weekly routines.
        val today = RoutineDays.resolveTeacherTodayRoutines(
            homeTodayRoutine = dto.home?.today_routine,
            topLevelTodayRoutine = dto.today_routine,
            allRoutines = dto.routines,
            today = 0
        )
        assertTrue(today.isEmpty())

        val kpi = dto.resolvedKpi("2027-01-02")
        assertEquals(3, kpi.total_students)
        assertEquals(1, kpi.present)
        assertEquals(1, kpi.absent)
        assertEquals(2, kpi.marked)
        assertEquals(1, kpi.unmarked)
        assertEquals(50, kpi.attendance_percentage)

        val pending = dto.resolvedPending("2027-01-02")
        assertEquals(3, pending.marks_entry_pending)
        assertEquals(1, pending.attendance_unmarked)
    }

    // -------------------------------------------------------- Scan Hajira QR

    @Test
    fun `scan attendance qr parser accepts valid ID card URLs and bare tokens and rejects certificates or card numbers`() {
        val token = "v_0123456789abcdef0123456789abcdef"
        assertEquals(token, ScanAttendanceQrParser.extractToken("https://demo.qawmierp.shop/verify/$token"))
        assertEquals(token, ScanAttendanceQrParser.extractToken("https://demo.qawmierp.shop/verify/$token/?ref=card#top"))
        assertEquals(token, ScanAttendanceQrParser.extractToken("  $token  "))
        assertEquals("v_abc+def_1234567890", ScanAttendanceQrParser.extractToken("https://a.test/verify/v_abc+def_1234567890"))
        assertEquals("v_abc_123456789012", ScanAttendanceQrParser.extractToken("https://a.test/verify/v_abc%5F123456789012"))

        // Rejected payloads
        assertNull(ScanAttendanceQrParser.extractToken("https://demo.qawmierp.shop/verify/certificate/$token"))
        assertNull(ScanAttendanceQrParser.extractToken("https://demo.qawmierp.shop/students/123"))
        assertNull(ScanAttendanceQrParser.extractToken("MM-480001"))
        assertNull(ScanAttendanceQrParser.extractToken("123456789012345")) // 15 chars (<16)
        assertNull(ScanAttendanceQrParser.extractToken("invalid token with spaces 1234567"))
        assertNull(ScanAttendanceQrParser.extractToken(""))
        assertNull(ScanAttendanceQrParser.extractToken(null))
    }

    @Test
    fun `scan attendance request and response DTOs match server contract`() {
        val reqJson = json.encodeToString(ScanAttendanceRequest("https://m.qawmierp.shop/verify/v_0123456789abcdef"))
        assertTrue(reqJson.contains("qr_payload"))
        assertFalse(reqJson.contains("student_id"))
        assertFalse(reqJson.contains("status"))

        val resRaw = """{
          "already_marked": true,
          "date": "2027-01-02",
          "status": "Late",
          "student": {
            "id": "stu-9",
            "full_name": "মোহাম্মদ সালমান",
            "roll_number": 12,
            "class_id": "cls-1",
            "class_name": "হেদায়াতুন্নাহু",
            "student_id_code": "QI-1012"
          }
        }"""
        val res = json.decodeFromString(ScanAttendanceResponseDto.serializer(), resRaw)
        assertTrue(res.already_marked)
        assertEquals("Late", res.status)
        assertEquals("12", res.student?.roll_number)
        assertEquals("QI-1012", res.student?.student_id_code)
    }

    // --------------------------------------------------- Bengali digit parsing

    @Test
    fun `bengali and ascii digits parse accurately for marks and pages`() {
        assertEquals(85.5, parseFlexibleDouble("৮৫.৫")!!, 0.001)
        assertEquals(100.0, parseFlexibleDouble("১০০")!!, 0.001)
        assertEquals(72.25, parseFlexibleDouble("72.25")!!, 0.001)
        assertEquals(0.0, parseFlexibleDouble("০")!!, 0.001)
        assertNull(parseFlexibleDouble(""))
        assertNull(parseFlexibleDouble("abc"))

        assertEquals(12, parseFlexibleInt("১২"))
        assertEquals(405, parseFlexibleInt("৪০৫"))
        assertEquals(99, parseFlexibleInt("99"))
        assertNull(parseFlexibleInt("১২.৫"))

        assertEquals("৮৫.৫২", filterDecimalInput("৮৫.৫.২abc"))
        assertEquals("১২৩", filterIntegerInput("১২.৩xyz"))
    }

    // -------------------------------------------------- Routine time ordering

    @Test
    fun `routine slots sort chronologically across 12h, 24h, single-digit, and Bangla times`() {
        val slots = listOf(
            RoutineDto(id = "late", day_of_week = "Saturday", start_time = "02:00 PM"),
            RoutineDto(id = "missing", day_of_week = "Saturday", start_time = null),
            RoutineDto(id = "ten", day_of_week = "Saturday", start_time = "10:00"),
            RoutineDto(id = "nine_thirty_bn", day_of_week = "Saturday", start_time = "৯:৩০"),
            RoutineDto(id = "nine", day_of_week = "Saturday", start_time = "9:00"),
            RoutineDto(id = "early", day_of_week = "Saturday", start_time = "08:30 AM")
        )
        val ordered = RoutineDays.todayRoutines(slots, today = 0)
        assertEquals(
            listOf("early", "nine", "nine_thirty_bn", "ten", "late", "missing"),
            ordered.map { it.id }
        )

        val grouped = RoutineDays.groupByDay(slots)
        assertEquals(1, grouped.size)
        assertEquals(
            listOf("early", "nine", "nine_thirty_bn", "ten", "late", "missing"),
            grouped[0].second.map { it.id }
        )
    }

    @Test
    fun `exam routines deduplicate and sort by date then chronological start time`() {
        val rows = listOf(
            TeacherExamRoutineDto(id = "er3", exam_date = "2027-02-11", start_time = "09:00"),
            TeacherExamRoutineDto(id = "er2", exam_date = "2027-02-10", start_time = "10:30"),
            TeacherExamRoutineDto(id = "er1", exam_date = "2027-02-10", start_time = "9:00"),
            TeacherExamRoutineDto(id = "er1", exam_date = "2027-02-10", start_time = "9:00") // dup
        )
        val sorted = TeacherExamRoutineSorter.sortAndDedupe(rows)
        assertEquals(listOf("er1", "er2", "er3"), sorted.map { it.id })
    }

    // ----------------------------------- Attendance prefill & offline sync error

    @Test
    fun `attendance prefill extracts today rows with notes and overlays queued offline batches`() {
        val serverRows = listOf(
            AttendanceDto(student_id = "s1", date = "2027-01-02", status = "present", notes = "ঠিক সময়ে"),
            AttendanceDto(student_id = "s2", date = "2027-01-02", status = "ABSENT", remarks = "অসুস্থ"),
            AttendanceDto(student_id = "s3", date = "2027-01-01", status = "Present"), // yesterday -> ignored
            AttendanceDto(student_id = "s4", date = "2027-01-02", status = "unknown_val") // invalid -> ignored
        )
        val extracted = AttendancePrefill.extractTodayAttendance(serverRows, "2027-01-02")
        assertEquals(setOf("s1", "s2"), extracted.keys)
        assertEquals("Present", extracted["s1"]?.status)
        assertEquals("ঠিক সময়ে", extracted["s1"]?.displayNote)
        assertEquals("Absent", extracted["s2"]?.status)
        assertEquals("অসুস্থ", extracted["s2"]?.displayNote)

        val pending = listOf(
            BulkAttendanceRequest(
                date = "2027-01-02",
                records = listOf(
                    BulkAttendanceRecordDto("s2", "late", "দেরিতে এসেছে"),
                    BulkAttendanceRecordDto("s3", "Leave", "ছুটি")
                )
            ),
            BulkAttendanceRequest(
                date = "2027-01-01",
                records = listOf(BulkAttendanceRecordDto("s1", "Absent"))
            )
        )
        val merged = AttendancePrefill.mergePendingForDate(extracted, pending, "2027-01-02")
        assertEquals("Present", merged["s1"]?.status) // other date ignored
        assertEquals("Late", merged["s2"]?.status) // overlaid by today's offline queue
        assertEquals("দেরিতে এসেছে", merged["s2"]?.displayNote)
        assertEquals("Leave", merged["s3"]?.status)
    }

    @Test
    fun `offline attendance sync never silently drops permanent 4xx rejections or corrupt rows`() = runTest {
        val dao = FakePendingAttendanceDao()
        val api = mockk<QawmiApiService>()
        val session = mockk<SessionManager>(relaxed = true)
        val coordinator = AttendanceSyncCoordinator(dao, api, session, json)

        // 1. Permanent 403 rejection with server JSON message -> deleted AND error recorded.
        val validReq = BulkAttendanceRequest("2027-01-02", listOf(BulkAttendanceRecordDto("s1", "Present")))
        dao.insert(PendingAttendanceEntity(id = 1, date = "2027-01-02", payloadJson = json.encodeToString(validReq)))
        coEvery { api.submitBulkAttendance(validReq) } returns Response.error(
            403,
            """{"success":false,"message":"এই জামাতে আপনার হাজিরা দেওয়ার অনুমতি নেই"}"""
                .toResponseBody("application/json".toMediaType())
        )
        var recorded: String? = "unset"
        val permSummary = coordinator.syncPending { recorded = it }
        assertEquals(0, permSummary.syncedCount)
        assertEquals(1, permSummary.permanentFailureCount)
        assertEquals(0, dao.count())
        assertNotNull(recorded)
        assertTrue(recorded!!.contains("এই জামাতে আপনার হাজিরা দেওয়ার অনুমতি নেই"))

        // 2. Corrupt JSON payload -> deleted AND error recorded (never silent).
        dao.insert(PendingAttendanceEntity(id = 2, date = "2027-01-02", payloadJson = "{corrupt"))
        recorded = null
        val corruptSummary = coordinator.syncPending { recorded = it }
        assertEquals(1, corruptSummary.permanentFailureCount)
        assertEquals(0, dao.count())
        assertNotNull(recorded)

        // 3. Transient 500 -> stays queued AND error recorded.
        dao.insert(PendingAttendanceEntity(id = 3, date = "2027-01-02", payloadJson = json.encodeToString(validReq)))
        coEvery { api.submitBulkAttendance(validReq) } returns Response.error(
            500,
            """{"success":false,"message":"সার্ভার ব্যস্ত"}""".toResponseBody("application/json".toMediaType())
        )
        recorded = null
        val retrySummary = coordinator.syncPending { recorded = it }
        assertEquals(1, retrySummary.retryPendingCount)
        assertEquals(1, dao.count())
        assertEquals("সার্ভার ব্যস্ত", recorded)

        // 4. Subsequent 200 success -> drains queue AND clears error.
        coEvery { api.submitBulkAttendance(validReq) } returns Response.success(
            ApiResponse(success = true, data = BulkAttendanceResultDto(savedCount = 1, date = "2027-01-02"))
        )
        val okSummary = coordinator.syncPending { recorded = it }
        assertEquals(1, okSummary.syncedCount)
        assertEquals(0, dao.count())
        assertNull(recorded)
    }

    // ----------------------------------------- Noorani field mismatch & status

    @Test
    fun `noorani progress parses web camelCase, legacy snake_case, stringified int lists, and normalizes statuses`() {
        val raw = """{
          "curriculum": {
            "takhtis": [{ "id": "1", "numberBangla": "১", "title": "হরফ পরিচিতি" }],
            "makharij": [{ "id": 1, "name": "হলক", "letters": ["হ", "আ"] }]
          },
          "progress_map": {
            "stu-web": {
              "studentId": "stu-web",
              "currentTakhtiId": "5",
              "completedTakhtis": ["1", 2, "৩", "bad"],
              "makhrajWeaknesses": [4, "৭"],
              "evaluationStatus": "PROGRESSING",
              "teacherNotes": "মাখরাজে উন্নতি হয়েছে",
              "updatedAt": "2027-01-02T05:00:00Z"
            },
            "stu-legacy": {
              "student_id": "stu-legacy",
              "current_takhti_id": 12,
              "completed_takhtis": [1, 2, 3],
              "makhraj_weaknesses": [2],
              "evaluation_status": "READY_FOR_QURAN",
              "teacher_notes": "নাযেরার জন্য প্রস্তুত"
            },
            "stu-bad": "not-an-object"
          }
        }"""
        val res = json.decodeFromString(NooraniResponseDto.serializer(), raw)
        assertEquals(2, res.progress_map.size)

        val web = res.progress_map["stu-web"]!!
        assertEquals("stu-web", web.resolvedStudentId)
        assertEquals(5, web.resolvedCurrentTakhtiId)
        assertEquals(listOf(1, 2, 3), web.resolvedCompletedTakhtis)
        assertEquals(listOf(4, 7), web.resolvedMakhrajWeaknesses)
        assertEquals("IN_PROGRESS", web.normalizedEvaluationStatus)
        assertEquals("মাখরাজে উন্নতি হয়েছে", web.resolvedTeacherNotes)
        assertEquals("2027-01-02T05:00:00Z", web.resolvedUpdatedAt)

        val legacy = res.progress_map["stu-legacy"]!!
        assertEquals(12, legacy.resolvedCurrentTakhtiId)
        assertEquals("READY_FOR_NAZERA", legacy.normalizedEvaluationStatus)
        assertEquals("নাযেরার জন্য প্রস্তুত", legacy.resolvedTeacherNotes)

        assertEquals("COMPLETED", NooraniStatusNormalizer.normalizeForApi("EXCELLENT"))
        assertEquals("BEGINNER", NooraniStatusNormalizer.normalizeForApi("unknown"))
    }

    // ----------------------------------------- Teacher messaging create request

    @Test
    fun `teacher new conversation request uses GUARDIAN_TEACHER without leaking identity or contact fields`() {
        val req = CreateConversationRequest.forTeacher(studentId = "stu-42", subject = "  হাজিরা প্রসঙ্গে  ")
        assertEquals("stu-42", req.student_id)
        assertEquals(CreateConversationRequest.TYPE_GUARDIAN_TEACHER, req.type)
        assertNull(req.teacher_user_id)
        assertEquals("হাজিরা প্রসঙ্গে", req.subject)

        val serialized = json.encodeToString(req)
        assertTrue(serialized.contains("GUARDIAN_TEACHER"))
        assertFalse(serialized.contains("phone"))
        assertFalse(serialized.contains("email"))
        assertFalse(serialized.contains("madrasa_id"))
        assertFalse(serialized.contains("sender_id"))
    }

    // --------------------------------------------- Tolerant parsing gaps closed

    @Test
    fun `tolerant serializers handle array-wrapped joins and stringified booleans or numbers`() {
        val authRaw = """{
          "access_token": "tok",
          "refresh_token": "ref",
          "expires_in": "7200",
          "expires_at": "1800000000",
          "user": {
            "id": 99,
            "full_name": "উস্তাদ",
            "role": "teacher",
            "teacher_id": "t-99",
            "is_portal_user": "1",
            "is_default_password": "true",
            "designation": "মুহাদ্দিস"
          }
        }"""
        val auth = json.decodeFromString(AuthDataDto.serializer(), authRaw)
        assertEquals(7200L, auth.expires_in)
        assertEquals(1800000000L, auth.expires_at)
        assertTrue(auth.user.is_default_password)
        assertEquals("99", auth.user.id)
        assertEquals("t-99", auth.user.teacher_id)
        assertEquals(true, auth.user.is_portal_user)

        val metaRaw = """{"page":"2","limit":"20","total":"45","hasMore":"true","unread_count":"7","totalUnread":"3"}"""
        val meta = json.decodeFromString(PaginationMeta.serializer(), metaRaw)
        assertEquals(2, meta.page)
        assertEquals(7, meta.unread_count)
        assertEquals(3, meta.totalUnread)
        assertEquals(true, meta.hasMore)

        val examRoutineRaw = """{
          "id": 501,
          "exam_date": "2027-03-01",
          "start_time": "09:00",
          "room_number": 105,
          "exam": [{ "id": "ex-1", "title": "বার্ষিক", "year": 2027 }],
          "class": [{ "id": "cl-1", "name": "শরহে বেকায়া" }],
          "subject": [{ "id": "sb-1", "name": "ফিকহ" }]
        }"""
        val routine = json.decodeFromString(ExamRoutineDto.serializer(), examRoutineRaw)
        val mapped = routine.toTeacherExamRoutine()
        assertEquals("501", mapped.id)
        assertEquals("বার্ষিক", mapped.exam_name)
        assertEquals("শরহে বেকায়া", mapped.class_name)
        assertEquals("ফিকহ", mapped.subject_name)
        assertEquals("105", mapped.room_number)

        val studentRaw = """{
          "id": "s-1",
          "full_name": "যায়েদ",
          "roll_number": 3,
          "classes": [{ "id": "c-1", "name": "নাহবেমীর" }]
        }"""
        val student = json.decodeFromString(StudentDto.serializer(), studentRaw)
        assertEquals("নাহবেমীর", student.displayClassName)
        assertEquals("3", student.roll_number)
    }

    private class FakePendingAttendanceDao : PendingAttendanceDao {
        private val items = mutableListOf<PendingAttendanceEntity>()
        private val flow = MutableStateFlow(0)

        override suspend fun insert(item: PendingAttendanceEntity) {
            val id = if (item.id == 0L) (items.size + 1).toLong() else item.id
            items.add(item.copy(id = id))
            flow.value = items.size
        }

        override suspend fun getAll(): List<PendingAttendanceEntity> = items.toList()

        override suspend fun deleteById(id: Long) {
            items.removeAll { it.id == id }
            flow.value = items.size
        }

        override suspend fun deleteAll() {
            items.clear()
            flow.value = 0
        }

        override suspend fun count(): Int = items.size

        override fun countFlow(): Flow<Int> = flow
    }
}
