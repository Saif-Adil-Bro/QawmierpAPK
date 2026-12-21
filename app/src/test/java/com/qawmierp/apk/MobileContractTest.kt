package com.qawmierp.apk

import com.qawmierp.apk.core.network.ApiResponse
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.dto.BulkAttendanceResultDto
import com.qawmierp.apk.core.network.dto.ChangePasswordResultDto
import com.qawmierp.apk.core.network.dto.MarkReadResultDto
import com.qawmierp.apk.core.network.dto.StudentPortalDto
import com.qawmierp.apk.core.network.dto.TeacherPortalDto
import com.qawmierp.apk.core.network.safeApiCall
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/**
 * Pins the APK DTOs to the web contract fixtures
 * (QawmiERP-V2.0 tests/fixtures/mobile-contract/, FOLLOWUP158).
 * If the server shape changes, these tests must break first.
 */
class MobileContractTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun `attendance bulk fixture shape parses`() {
        val raw = """{ "savedCount": 2, "date": "2026-01-15", "records": [
          { "id": "att-1", "student_id": "stu-1", "date": "2026-01-15", "status": "present" },
          { "id": "att-2", "student_id": "stu-2", "date": "2026-01-15", "status": "absent" } ] }"""
        val parsed = json.decodeFromString(BulkAttendanceResultDto.serializer(), raw)
        assertEquals(2, parsed.savedCount)
        assertEquals("2026-01-15", parsed.date)
        assertEquals(2, parsed.records.size)
        assertEquals("absent", parsed.records[1].status)
    }

    @Test
    fun `guardian fees fixture shape parses into portal dto`() {
        val raw = """{ "fee_invoices": [ { "id": "fee-1", "billing_period": "2026-01",
          "payable_amount": 1000, "due_amount": 400 } ], "total_paid": 600, "total_due": 400 }"""
        val parsed = json.decodeFromString(StudentPortalDto.serializer(), raw)
        assertEquals(1, parsed.fee_invoices.size)
        assertEquals(1000.0, parsed.fee_invoices[0].payable_amount, 0.01)
        assertEquals(400.0, parsed.fee_invoices[0].due_amount, 0.01)
        assertEquals(600.0, parsed.total_paid, 0.01)
        assertEquals(400.0, parsed.total_due, 0.01)
    }

    @Test
    fun `notifications mark-read fixture shape parses`() {
        val parsed = json.decodeFromString(MarkReadResultDto.serializer(), """{ "updated": true }""")
        assertTrue(parsed.updated)
    }

    @Test
    fun `teacher snapshot fixture keys parse into portal dto`() {
        val raw = """{ "students": [], "classes": [], "routines": [], "notices": [],
          "exams": [], "attendance": [], "kitab_logs": [], "holidays": [],
          "assignments": [], "assigned_subjects": [], "in_charge_classes": [],
          "exam_results": [], "exam_subjects": [] }"""
        val parsed = json.decodeFromString(TeacherPortalDto.serializer(), raw)
        assertTrue(parsed.students.isEmpty())
        assertTrue(parsed.classes.isEmpty())
        assertTrue(parsed.notices.isEmpty())
    }

    @Test
    fun `teacher portal keeps own students and notice text`() {
        val raw = """{
          "students": [ { "id": "stu-1", "full_name": "Demo Student", "class_id": "cls-1" } ],
          "classes": [ { "id": "cls-1", "name": "Demo Class" } ],
          "notices": [ { "id": "n-1", "title": "Notice", "content": "Body text" } ]
        }"""
        val parsed = json.decodeFromString(TeacherPortalDto.serializer(), raw)
        assertEquals("Demo Student", parsed.students[0].full_name)
        assertEquals("Body text", parsed.notices[0].content)
    }

    @Test
    fun `change password result parses`() {
        val parsed = json.decodeFromString(ChangePasswordResultDto.serializer(), """{ "changed": true }""")
        assertTrue(parsed.changed)
    }

    @Test
    fun `network failure is flagged for offline queue, http error is not`() = runTest {
        val network = safeApiCall<BulkAttendanceResultDto>(json) { throw IOException("offline") }
        assertTrue(network is ApiResult.Error && network.isNetworkError)

        val http = safeApiCall<BulkAttendanceResultDto>(json) {
            Response.error(
                403,
                """{"success":false,"message":"Forbidden"}"""
                    .toResponseBody("application/json".toMediaType())
            )
        }
        assertTrue(http is ApiResult.Error)
        assertFalse((http as ApiResult.Error).isNetworkError)
        assertEquals(403, http.httpCode)
    }
}
