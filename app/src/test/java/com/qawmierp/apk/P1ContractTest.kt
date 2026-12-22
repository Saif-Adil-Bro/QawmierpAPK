package com.qawmierp.apk

import com.qawmierp.apk.core.network.dto.AppVersionDto
import com.qawmierp.apk.core.network.dto.CreateKitabLogRequest
import com.qawmierp.apk.core.network.dto.CreateLeaveRequest
import com.qawmierp.apk.core.network.dto.HifzPortalRecordDto
import com.qawmierp.apk.core.network.dto.HifzPortalSubmitRequest
import com.qawmierp.apk.core.network.dto.LeaveDto
import com.qawmierp.apk.core.network.dto.NotificationDto
import com.qawmierp.apk.core.network.dto.RoutineDto
import com.qawmierp.apk.core.network.dto.StudentPortalDto
import com.qawmierp.apk.core.network.dto.TeacherPortalDto
import com.qawmierp.apk.core.storage.QueuePolicy
import com.qawmierp.apk.ui.portal.RoutineDays
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * Batch 21B pins: FOLLOWUP160 contract fixtures (leave-row,
 * notification-filtered, app-version), assignment/holiday snapshot
 * shapes, routine day grouping, and the offline-queue decision.
 */
class P1ContractTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun `leave row fixture parses with from and to dates`() {
        val raw = """{
          "id": "lv_1766300000000_ab12c", "madrasa_id": "demo-madrasa",
          "applicant_id": "staff-demo-1", "applicant_user_id": "user-demo-teacher",
          "applicant_name": "ডেমো উস্তাদ", "type": "CASUAL",
          "from_date": "2026-01-20", "to_date": "2026-01-21",
          "start_date": "2026-01-20", "end_date": "2026-01-21",
          "total_days": 2, "reason": "পারিবারিক কাজ", "status": "PENDING",
          "created_at": "2026-01-15T04:00:00.000Z"
        }"""
        val parsed = json.decodeFromString(LeaveDto.serializer(), raw)
        assertEquals("2026-01-20", parsed.displayFrom)
        assertEquals("2026-01-21", parsed.displayTo)
        assertEquals("PENDING", parsed.status)
        assertEquals(2, parsed.total_days)

        val request = json.encodeToString(
            CreateLeaveRequest("পারিবারিক কাজ", "2026-01-20", "2026-01-21", "CASUAL")
        )
        assertTrue(request.contains("\"from_date\":\"2026-01-20\""))
        assertTrue(request.contains("\"to_date\":\"2026-01-21\""))
        assertFalse(request.contains("start_date"))
    }

    @Test
    fun `filtered notification fixture parses without metadata`() {
        val raw = """{
          "id": "sys-notice-1", "category": "NOTICE", "title": "মাসিক সভা",
          "description": "শনিবার সকাল ১০টায় অভিভাবক সভা",
          "timestamp": "2026-01-15T04:00:00.000Z",
          "severity": "INFO", "is_read": false
        }"""
        val parsed = json.decodeFromString(NotificationDto.serializer(), raw)
        assertEquals("NOTICE", parsed.category)
        assertEquals("শনিবার সকাল ১০টায় অভিভাবক সভা", parsed.displayText)
        assertFalse(parsed.is_read)
    }

    @Test
    fun `app version fixture parses with null update url`() {
        val raw = """{ "min_supported_version_code": 1, "latest_version_code": 1,
          "update_url": null, "message_bn": "" }"""
        val parsed = json.decodeFromString(AppVersionDto.serializer(), raw)
        assertEquals(1, parsed.min_supported_version_code)
        assertEquals(1, parsed.latest_version_code)
        assertNull(parsed.update_url)
    }

    @Test
    fun `assignment and holiday snapshot shapes parse in both portals`() {
        val assignment = """{
          "id": "asg-1", "title": "সূরা মুলক মুখস্থ", "type": "MEMORIZATION",
          "type_bangla": "হিফজ সবক ও মুখস্থ", "target_type": "CLASS",
          "class_id": "cls-1", "class_name": "হিফজুল কুরআন",
          "subject_name": "হিফজ", "description": "প্রথম ৫ আয়াত",
          "assigned_date": "2026-01-15", "due_date": "2026-01-17",
          "teacher_name": "ডেমো উস্তাদ", "status": "ACTIVE"
        }"""
        val holiday = """{
          "id": "hol-1", "title": "ঈদুল ফিতর", "category": "eid_vacation",
          "start_date": "2026-03-20", "end_date": "2026-03-27",
          "total_days": 8, "reopen_date": "2026-03-28",
          "reopen_time": "সকাল ৮:০০ ঘটিকা", "description": "ঈদের ছুটি"
        }"""
        val student = json.decodeFromString(
            StudentPortalDto.serializer(),
            """{ "assignments": [$assignment], "holidays": [$holiday] }"""
        )
        assertEquals("সূরা মুলক মুখস্থ", student.assignments[0].title)
        assertEquals("2026-01-17", student.assignments[0].due_date)
        assertEquals(8, student.holidays[0].total_days)
        assertEquals("2026-03-28", student.holidays[0].reopen_date)

        val teacher = json.decodeFromString(
            TeacherPortalDto.serializer(),
            """{ "assignments": [$assignment], "holidays": [$holiday] }"""
        )
        assertEquals("হিফজ সবক ও মুখস্থ", teacher.assignments[0].type_bangla)
        assertEquals("eid_vacation", teacher.holidays[0].category)
    }

    @Test
    fun `hifz portal submit and kitab log_date serialize to server contract`() {
        val hifz = json.encodeToString(
            HifzPortalSubmitRequest(
                current_class_id = "class-demo-1",
                current_date = "2026-01-15",
                records = listOf(
                    HifzPortalRecordDto(
                        student_id = "stu-1",
                        sabak_lines = "সূরা মুলক ১-৫",
                        saboki_pages = "পারা ২৯",
                        amukhta_amount = "পারা ২৮"
                    )
                )
            )
        )
        assertTrue(hifz.contains("\"current_class_id\":\"class-demo-1\""))
        assertTrue(hifz.contains("\"current_date\":\"2026-01-15\""))
        assertTrue(hifz.contains("\"sabak_lines\""))

        val kitab = json.encodeToString(
            CreateKitabLogRequest(
                student_id = "stu-1", log_date = "2026-01-15",
                kitab_name = "হেদায়া", page_from = 10, page_to = 12
            )
        )
        assertTrue(kitab.contains("\"log_date\":\"2026-01-15\""))
        assertFalse(kitab.contains("\"date\""))
    }

    @Test
    fun `routine grouping accepts english and bangla, saturday first`() {
        val routines = listOf(
            RoutineDto(id = "1", day_of_week = "Monday", start_time = "08:00"),
            RoutineDto(id = "2", day_of_week = "শনিবার", start_time = "09:00"),
            RoutineDto(id = "3", day_of_week = "Saturday", start_time = "07:00"),
            RoutineDto(id = "4", day_of_week = "শুক্রবার", start_time = "10:00"),
            RoutineDto(id = "5", day_of_week = null, start_time = "11:00")
        )
        val grouped = RoutineDays.groupByDay(routines)
        assertEquals(
            listOf("শনিবার", "সোমবার", "শুক্রবার", "অন্যান্য"),
            grouped.map { it.first }
        )
        // Same day sorted by start time.
        assertEquals(listOf("3", "2"), grouped[0].second.map { it.id })

        assertEquals(0, RoutineDays.dayIndex("saturday"))
        assertEquals(0, RoutineDays.dayIndex("শনিবার"))
        assertEquals(6, RoutineDays.dayIndex("Friday"))
        assertEquals(-1, RoutineDays.dayIndex("Funday"))

        // Today filter: Saturday routines only.
        val saturday = RoutineDays.todayRoutines(routines, today = 0)
        assertEquals(listOf("3", "2"), saturday.map { it.id })
        assertEquals(0, RoutineDays.todayIndex(Calendar.SATURDAY))
        assertEquals(1, RoutineDays.todayIndex(Calendar.SUNDAY))
        assertEquals(6, RoutineDays.todayIndex(Calendar.FRIDAY))
    }

    @Test
    fun `queue decision network only, permanent 4xx dropped`() {
        assertTrue(QueuePolicy.shouldQueue(isNetworkError = true))
        assertFalse(QueuePolicy.shouldQueue(isNetworkError = false))

        assertTrue(QueuePolicy.isPermanentFailure(400))
        assertTrue(QueuePolicy.isPermanentFailure(403))
        assertTrue(QueuePolicy.isPermanentFailure(404))
        assertTrue(QueuePolicy.isPermanentFailure(409))
        assertFalse(QueuePolicy.isPermanentFailure(401))
        assertFalse(QueuePolicy.isPermanentFailure(408))
        assertFalse(QueuePolicy.isPermanentFailure(429))
        assertFalse(QueuePolicy.isPermanentFailure(500))
        assertFalse(QueuePolicy.isPermanentFailure(null))
    }
}
