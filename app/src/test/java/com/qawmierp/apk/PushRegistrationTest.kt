package com.qawmierp.apk

import com.qawmierp.apk.core.push.PushManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
