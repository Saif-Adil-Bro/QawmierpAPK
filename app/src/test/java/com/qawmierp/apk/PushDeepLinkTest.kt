package com.qawmierp.apk

import com.qawmierp.apk.core.push.PushDeepLink
import com.qawmierp.apk.ui.navigation.Routes
import org.junit.Assert.assertEquals
import org.junit.Test

/** Batch B (FCM push): pins push type/screen -> route mapping. */
class PushDeepLinkTest {

    @Test
    fun `guardian types map to guardian screens`() {
        assertEquals(Routes.NOTIFICATIONS, PushDeepLink.resolve("notice", null, "guardian", Routes.STUDENT_PORTAL))
        assertEquals(Routes.MESSAGES, PushDeepLink.resolve("message", null, "guardian", Routes.STUDENT_PORTAL))
        assertEquals(Routes.FEES, PushDeepLink.resolve("fee_due", null, "guardian", Routes.STUDENT_PORTAL))
        assertEquals(Routes.STUDENT_EXAMS, PushDeepLink.resolve("result", null, "guardian", Routes.STUDENT_PORTAL))
        assertEquals(Routes.STUDENT_ATTENDANCE, PushDeepLink.resolve("absent", null, "student", Routes.STUDENT_PORTAL))
    }

    @Test
    fun `teacher types map to teacher screens`() {
        assertEquals(Routes.TEACHER_MARKS, PushDeepLink.resolve("result", null, "teacher", Routes.TEACHER_PORTAL))
        assertEquals(Routes.ATTENDANCE, PushDeepLink.resolve("attendance", null, "ustad", Routes.TEACHER_PORTAL))
        assertEquals(Routes.TEACHER_GATE_DUTY, PushDeepLink.resolve("gate_pass", null, "teacher", Routes.TEACHER_PORTAL))
        assertEquals(Routes.MESSAGES, PushDeepLink.resolve(null, "messaging", "teacher", Routes.TEACHER_PORTAL))
    }

    @Test
    fun `explicit known screen wins and unknown falls back home`() {
        assertEquals(Routes.STUDENT_EXAMS, PushDeepLink.resolve("notice", "student-exams", "guardian", Routes.STUDENT_PORTAL))
        assertEquals(Routes.STUDENT_PORTAL, PushDeepLink.resolve("something_new", null, "guardian", Routes.STUDENT_PORTAL))
        assertEquals(Routes.TEACHER_PORTAL, PushDeepLink.resolve(null, null, "teacher", Routes.TEACHER_PORTAL))
        // Auth routes are never a push target.
        assertEquals(Routes.STUDENT_PORTAL, PushDeepLink.resolve(null, "login", "guardian", Routes.STUDENT_PORTAL))
    }

    @Test
    fun `explicit admin route is blocked for portal roles`() {
        // A guardian push naming an admin/teacher screen lands home.
        for (screen in listOf("admin_dashboard", "finance", "students", "attendance", "exams", "teacher_portal")) {
            assertEquals(
                screen, Routes.STUDENT_PORTAL,
                PushDeepLink.resolve(null, screen, "guardian_student", Routes.STUDENT_PORTAL)
            )
        }
        assertEquals(
            Routes.TEACHER_PORTAL,
            PushDeepLink.resolve(null, "finance", "hifz_teacher", Routes.TEACHER_PORTAL)
        )
        // Unknown role: least privilege, never admin.
        assertEquals(
            Routes.STUDENT_PORTAL,
            PushDeepLink.resolve(null, "admin_dashboard", null, Routes.STUDENT_PORTAL)
        )
        // Admin may open admin screens; guardian_student types stay guardian.
        assertEquals(
            Routes.FINANCE,
            PushDeepLink.resolve(null, "finance", "muhtamim", Routes.ADMIN_DASHBOARD)
        )
        assertEquals(
            Routes.STUDENT_EXAMS,
            PushDeepLink.resolve("result", null, "guardian_student", Routes.STUDENT_PORTAL)
        )
        assertEquals(
            Routes.FEES,
            PushDeepLink.resolve("fee_due", null, "guardian_student", Routes.STUDENT_PORTAL)
        )
        // New teacher screens are strictly blocked for guardians and allowed for teachers.
        for (screen in listOf("teacher_scan_attendance", "teacher_marks_summary", "teacher_exam_routine", "teacher_notices")) {
            assertEquals(
                "guardian blocked $screen",
                Routes.STUDENT_PORTAL,
                PushDeepLink.resolve(null, screen, "guardian_student", Routes.STUDENT_PORTAL)
            )
        }
        assertEquals(
            Routes.TEACHER_NOTICES,
            PushDeepLink.resolve("notice", null, "teacher", Routes.TEACHER_PORTAL)
        )
        assertEquals(
            Routes.TEACHER_SCAN_ATTENDANCE,
            PushDeepLink.resolve(null, "scan_attendance", "teacher", Routes.TEACHER_PORTAL)
        )
        assertEquals(
            Routes.TEACHER_MARKS_SUMMARY,
            PushDeepLink.resolve(null, "marks_summary", "teacher", Routes.TEACHER_PORTAL)
        )
        assertEquals(
            Routes.TEACHER_EXAM_ROUTINE,
            PushDeepLink.resolve(null, "exam_routine", "teacher", Routes.TEACHER_PORTAL)
        )
    }
}
