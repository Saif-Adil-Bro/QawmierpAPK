package com.qawmierp.apk

import com.qawmierp.apk.core.auth.RoleRouter
import com.qawmierp.apk.core.network.dto.UserDto
import com.qawmierp.apk.ui.navigation.Routes
import com.qawmierp.apk.ui.navigation.bottomTabsFor
import com.qawmierp.apk.ui.navigation.resolveHomeRouteForUser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoleRouterTest {

    @Test
    fun `every known role routes to its own home`() {
        val table = mapOf(
            "parent" to Routes.STUDENT_PORTAL,
            "guardian" to Routes.STUDENT_PORTAL,
            "student" to Routes.STUDENT_PORTAL,
            "guardian_student" to Routes.STUDENT_PORTAL,
            "teacher" to Routes.TEACHER_PORTAL,
            "ustad" to Routes.TEACHER_PORTAL,
            "hifz_teacher" to Routes.TEACHER_PORTAL,
            "hifz_supervisor" to Routes.TEACHER_PORTAL,
            "super_admin" to Routes.ADMIN_DASHBOARD,
            "admin" to Routes.ADMIN_DASHBOARD,
            "muhtamim" to Routes.ADMIN_DASHBOARD,
            "accountant" to Routes.ADMIN_DASHBOARD,
            "staff" to Routes.ADMIN_DASHBOARD,
            "office_staff" to Routes.ADMIN_DASHBOARD,
            "exam_manager" to Routes.ADMIN_DASHBOARD,
            "librarian" to Routes.ADMIN_DASHBOARD,
            "attendance_manager" to Routes.ADMIN_DASHBOARD,
            "hr_manager" to Routes.ADMIN_DASHBOARD
        )
        for ((role, home) in table) {
            assertEquals(role, home, RoleRouter.homeRoute(role))
            assertEquals(role, home, resolveHomeRouteForUser(UserDto(id = "1", role = role)))
        }
    }

    @Test
    fun `roles are normalized before routing`() {
        assertEquals(Routes.STUDENT_PORTAL, RoleRouter.homeRoute("  Guardian_Student "))
        assertEquals(Routes.TEACHER_PORTAL, RoleRouter.homeRoute(" HIFZ_TEACHER"))
        assertEquals(Routes.ADMIN_DASHBOARD, RoleRouter.homeRoute(" Muhtamim "))
    }

    @Test
    fun `unknown or missing role is never admin`() {
        for (role in listOf(null, "", "  ", "something_new", "principal")) {
            assertEquals(Routes.STUDENT_PORTAL, RoleRouter.homeRoute(role))
            assertFalse(RoleRouter.isAdmin(role))
            assertFalse(RoleRouter.canSeeDeveloperOptions(role))
            assertFalse(bottomTabsFor(role).contains(Routes.ADMIN_DASHBOARD))
            assertFalse(bottomTabsFor(role).contains(Routes.FINANCE))
        }
    }

    @Test
    fun `guardian_student keeps student tabs on every route`() {
        val expected = listOf(
            Routes.STUDENT_PORTAL, Routes.FEES, Routes.STUDENT_EXAMS,
            Routes.MESSAGES, Routes.SETTINGS
        )
        val everyRoute = listOf(
            Routes.STUDENT_PORTAL, Routes.FEES, Routes.STUDENT_EXAMS,
            Routes.MESSAGES, Routes.SETTINGS, Routes.STUDENT_ATTENDANCE,
            Routes.ADMIN_DASHBOARD, Routes.FINANCE, Routes.ATTENDANCE, null
        )
        for (route in everyRoute) {
            assertEquals("route=$route", expected, bottomTabsFor("guardian_student", route))
        }
    }

    @Test
    fun `teacher and admin tab sets`() {
        assertEquals(
            listOf(
                Routes.TEACHER_PORTAL, Routes.ATTENDANCE, Routes.HIFZ_KITAB,
                Routes.MESSAGES, Routes.SETTINGS
            ),
            bottomTabsFor("hifz_supervisor", Routes.MESSAGES)
        )
        assertEquals(
            listOf(
                Routes.ADMIN_DASHBOARD, Routes.STUDENTS, Routes.ATTENDANCE,
                Routes.FINANCE, Routes.SETTINGS
            ),
            bottomTabsFor("accountant", Routes.STUDENT_PORTAL)
        )
    }

    @Test
    fun `route guard sends portal roles home from admin and teacher routes`() {
        for (route in listOf(
            Routes.ADMIN_DASHBOARD, Routes.FINANCE, Routes.STUDENTS,
            Routes.ATTENDANCE, Routes.HIFZ_KITAB, Routes.EXAMS,
            Routes.TEACHER_PORTAL, Routes.ADMIN_STAFF
        )) {
            assertEquals(route, Routes.STUDENT_PORTAL, RoleRouter.guardRedirect("guardian_student", route))
        }
        assertNull(RoleRouter.guardRedirect("guardian_student", Routes.FEES))
        assertNull(RoleRouter.guardRedirect("guardian_student", Routes.STUDENT_EXAMS))
        assertEquals(Routes.TEACHER_PORTAL, RoleRouter.guardRedirect("teacher", Routes.ADMIN_DASHBOARD))
        assertNull(RoleRouter.guardRedirect("teacher", Routes.ATTENDANCE))
        assertNull(RoleRouter.guardRedirect("muhtamim", Routes.FINANCE))
        assertNull(RoleRouter.guardRedirect(null, Routes.LOGIN))
    }

    @Test
    fun `developer options are admin and staff only`() {
        assertTrue(RoleRouter.canSeeDeveloperOptions("super_admin"))
        assertTrue(RoleRouter.canSeeDeveloperOptions("office_staff"))
        assertFalse(RoleRouter.canSeeDeveloperOptions("teacher"))
        assertFalse(RoleRouter.canSeeDeveloperOptions("guardian_student"))
    }

    @Test
    fun `new teacher portal routes are guarded strictly to teacher and admin`() {
        val newTeacherRoutes = listOf(
            Routes.TEACHER_SCAN_ATTENDANCE,
            Routes.TEACHER_MARKS_SUMMARY,
            Routes.TEACHER_EXAM_ROUTINE,
            Routes.TEACHER_NOTICES,
            Routes.TEACHER_FACE_ENROLL
        )
        for (route in newTeacherRoutes) {
            assertNull("teacher allowed: $route", RoleRouter.guardRedirect("teacher", route))
            assertNull("hifz_teacher allowed: $route", RoleRouter.guardRedirect("hifz_teacher", route))
            assertNull("admin allowed: $route", RoleRouter.guardRedirect("muhtamim", route))
            assertEquals("guardian blocked: $route", Routes.STUDENT_PORTAL, RoleRouter.guardRedirect("guardian_student", route))
            assertEquals("student blocked: $route", Routes.STUDENT_PORTAL, RoleRouter.guardRedirect("student", route))
            assertEquals("unknown blocked: $route", Routes.STUDENT_PORTAL, RoleRouter.guardRedirect("unknown_role", route))
        }
    }
}
