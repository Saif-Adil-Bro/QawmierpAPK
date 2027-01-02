package com.qawmierp.apk

import com.qawmierp.apk.core.network.dto.PushTestResultDto
import com.qawmierp.apk.core.network.dto.PushTokenStatusDto
import com.qawmierp.apk.core.push.PushManager
import com.qawmierp.apk.core.push.PushRegistrationFailure
import com.qawmierp.apk.core.push.PushTestOutcome
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/**
 * Attendance push is targeted by student_id server-side. At guardian login
 * the selected child is unknown, so the first token registration carries
 * student_id null; once the portal reveals the child the token MUST
 * re-register, or attendance push finds no token for the student.
 */
class PushRegistrationTest {

    @Test
    fun `guardian token registered without student re-registers once child known`() {
        assertTrue(
            PushManager.shouldRegister(
                force = false,
                userId = "guardian-1",
                registeredUserId = "guardian-1",
                studentId = "student-1",
                registeredStudentId = null
            )
        )
    }

    @Test
    fun `child switch re-registers`() {
        assertTrue(
            PushManager.shouldRegister(
                force = false,
                userId = "guardian-1",
                registeredUserId = "guardian-1",
                studentId = "student-2",
                registeredStudentId = "student-1"
            )
        )
    }

    @Test
    fun `same user and student already registered is a no-op`() {
        assertFalse(
            PushManager.shouldRegister(
                force = false,
                userId = "guardian-1",
                registeredUserId = "guardian-1",
                studentId = "student-1",
                registeredStudentId = "student-1"
            )
        )
        // Teacher/admin: no student either side, already registered.
        assertFalse(
            PushManager.shouldRegister(
                force = false,
                userId = "teacher-1",
                registeredUserId = "teacher-1",
                studentId = null,
                registeredStudentId = null
            )
        )
    }

    @Test
    fun `new user or forced login always registers`() {
        assertTrue(
            PushManager.shouldRegister(
                force = false,
                userId = "guardian-2",
                registeredUserId = "guardian-1",
                studentId = null,
                registeredStudentId = null
            )
        )
        assertTrue(
            PushManager.shouldRegister(
                force = true,
                userId = "guardian-1",
                registeredUserId = "guardian-1",
                studentId = "student-1",
                registeredStudentId = "student-1"
            )
        )
    }

    // ---- Push status/test (Settings screen) -------------------------------

    @Test
    fun `registration failure kind separates network from server`() {
        assertEquals(
            PushRegistrationFailure.NETWORK,
            PushManager.registrationFailureFor(IOException("offline"))
        )
        assertEquals(
            PushRegistrationFailure.SERVER_ERROR,
            PushManager.registrationFailureFor(IllegalStateException("boom"))
        )
    }

    @Test
    fun `server error detail shows real code and message`() {
        assertEquals(
            "DB_ERROR: pg 22P02: invalid input syntax for type uuid",
            PushManager.serverErrorDetail(
                """{"success":false,"message":"invalid input syntax for type uuid",""" +
                    """"code":"DB_ERROR","details":{"pgCode":"22P02"}}"""
            )
        )
        // Deploy-window HTML must not crash the parser.
        assertEquals(
            "502 Bad Gateway",
            PushManager.serverErrorDetail("<html><body>502 Bad Gateway</body></html>")
        )
        assertNull(PushManager.serverErrorDetail(null))
        assertNull(PushManager.serverErrorDetail("  "))
        // Only UUID-shaped student ids may be linked.
        assertTrue(
            PushManager.UUID_REGEX.matches("00000004-0000-4000-8000-000000000001")
        )
        assertFalse(PushManager.UUID_REGEX.matches("AHM-480001"))
    }

    @Test
    fun `test outcome maps server result to user meaning`() {
        // Sent wins when at least one device got it.
        assertEquals(
            PushTestOutcome.SENT,
            PushManager.pushTestOutcome(
                PushTestResultDto(
                    fcmConfigured = true, oauthOk = true,
                    tokenCount = 2, sent = 1, failed = 1
                )
            )
        )
        // No token on the server: nothing to send to.
        assertEquals(
            PushTestOutcome.NO_TOKEN,
            PushManager.pushTestOutcome(
                PushTestResultDto(
                    fcmConfigured = true, oauthOk = true, tokenCount = 0
                )
            )
        )
        // FCM not configured is the root cause even with zero tokens.
        assertEquals(
            PushTestOutcome.FCM_NOT_CONFIGURED,
            PushManager.pushTestOutcome(
                PushTestResultDto(fcmConfigured = false, tokenCount = 0)
            )
        )
        // Tokens exist, none sent, OAuth broken: FCM problem.
        assertEquals(
            PushTestOutcome.FCM_AUTH_ERROR,
            PushManager.pushTestOutcome(
                PushTestResultDto(
                    fcmConfigured = true, oauthOk = false,
                    oauthErrorCode = "invalid_grant",
                    tokenCount = 1, sent = 0, failed = 1
                )
            )
        )
        // OAuth fine but every send failed (e.g. stale tokens).
        assertEquals(
            PushTestOutcome.SEND_FAILED,
            PushManager.pushTestOutcome(
                PushTestResultDto(
                    fcmConfigured = true, oauthOk = true,
                    tokenCount = 1, sent = 0, failed = 1
                )
            )
        )
    }

    @Test
    fun `push status and test DTOs parse the server contract`() {
        val json = Json { ignoreUnknownKeys = true }
        val status = json.decodeFromString<PushTokenStatusDto>(
            """{"tokenCount":3,"withStudent":1,"fcmConfigured":true}"""
        )
        assertEquals(3, status.tokenCount)
        assertEquals(1, status.withStudent)
        assertTrue(status.fcmConfigured)

        // errors as strings…
        val test = json.decodeFromString<PushTestResultDto>(
            """{"fcmConfigured":true,"oauthOk":false,""" +
                """"oauthErrorCode":"invalid_grant","tokenCount":1,""" +
                """"sent":0,"failed":1,"errors":["UNREGISTERED"]}"""
        )
        assertEquals("invalid_grant", test.oauthErrorCode)
        assertEquals("UNREGISTERED", test.firstErrorText())

        // …and as objects must not break parsing either.
        val objectErrors = json.decodeFromString<PushTestResultDto>(
            """{"fcmConfigured":true,"oauthOk":true,"tokenCount":1,""" +
                """"sent":0,"failed":1,"errors":[{"code":"UNREGISTERED"}]}"""
        )
        assertTrue(objectErrors.firstErrorText()!!.contains("UNREGISTERED"))

        // Minimal payload: defaults fill the rest.
        val minimal = json.decodeFromString<PushTestResultDto>("{}")
        assertEquals(0, minimal.tokenCount)
        assertNull(minimal.firstErrorText())
    }
}
