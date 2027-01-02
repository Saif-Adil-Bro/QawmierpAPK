package com.qawmierp.apk.core.auth

import com.qawmierp.apk.ui.navigation.Routes

/**
 * The ONE role -> portal decision for the whole app.
 *
 * Before this, every screen kept its own role set and the bottom nav's
 * `else` branch was the ADMIN tabs: a guardian whose server role is
 * `guardian_student` (not in the old {student,parent,guardian} set) got
 * the admin navigation, the admin dashboard as "home", and a server 403
 * ("পোর্টালের নির্দিষ্ট API ব্যবহার করুন।") on every tab.
 *
 * Rules:
 * - Roles are normalized (trim + lowercase) before any decision.
 * - An unknown / missing role is NEVER admin (least privilege): it gets
 *   the student portal, where the server still scopes every read.
 * - Home route, bottom tabs, route guard and push deep links all read
 *   from here so they can never disagree again.
 */
object RoleRouter {

    enum class Kind { STUDENT, TEACHER, ADMIN, UNKNOWN }

    val studentRoles = setOf("parent", "guardian", "student", "guardian_student")
    val teacherRoles = setOf("teacher", "ustad", "hifz_teacher", "hifz_supervisor")
    val adminRoles = setOf(
        "super_admin", "admin", "muhtamim", "accountant", "staff",
        "office_staff", "exam_manager", "librarian", "attendance_manager",
        "hr_manager"
    )

    fun normalize(role: String?): String = role?.trim()?.lowercase().orEmpty()

    fun kind(role: String?): Kind = when (normalize(role)) {
        in studentRoles -> Kind.STUDENT
        in teacherRoles -> Kind.TEACHER
        in adminRoles -> Kind.ADMIN
        else -> Kind.UNKNOWN
    }

    fun isStudent(role: String?): Boolean = kind(role) == Kind.STUDENT
    fun isTeacher(role: String?): Boolean = kind(role) == Kind.TEACHER
    fun isAdmin(role: String?): Boolean = kind(role) == Kind.ADMIN

    /** Developer options / API-key fields: admin & staff only. */
    fun canSeeDeveloperOptions(role: String?): Boolean = isAdmin(role)

    fun homeRoute(role: String?): String = when (kind(role)) {
        Kind.TEACHER -> Routes.TEACHER_PORTAL
        Kind.ADMIN -> Routes.ADMIN_DASHBOARD
        // STUDENT and UNKNOWN alike: least privilege, never admin.
        else -> Routes.STUDENT_PORTAL
    }

    /**
     * Bottom-nav tab routes for [role]. Pure: the current route never
     * widens the tab set (that was the leak — being ON the student
     * portal kept student tabs only until the first tab change, then
     * the unknown role fell into the admin `else`).
     */
    fun bottomTabRoutes(role: String?, currentRoute: String? = null): List<String> =
        when (kind(role)) {
            Kind.TEACHER -> listOf(
                Routes.TEACHER_PORTAL, Routes.ATTENDANCE, Routes.HIFZ_KITAB,
                Routes.MESSAGES, Routes.SETTINGS
            )
            Kind.ADMIN -> listOf(
                Routes.ADMIN_DASHBOARD, Routes.STUDENTS, Routes.ATTENDANCE,
                Routes.FINANCE, Routes.SETTINGS
            )
            else -> listOf(
                Routes.STUDENT_PORTAL, Routes.FEES, Routes.STUDENT_EXAMS,
                Routes.MESSAGES, Routes.SETTINGS
            )
        }

    // Routes each kind may open. Shared screens (settings, notices,
    // messages, fees) are listed per kind on purpose: a guardian must
    // never land on the admin/teacher attendance, hifz or exams screen.
    private val studentRoutes = setOf(
        Routes.STUDENT_PORTAL, Routes.STUDENT_ATTENDANCE, Routes.STUDENT_ACADEMIC,
        Routes.STUDENT_EXAMS, Routes.STUDENT_ROUTINE, Routes.STUDENT_ASSIGNMENTS,
        Routes.STUDENT_HOLIDAYS, Routes.GUARDIAN_FEEDBACK, Routes.GUARDIAN_DOCUMENTS,
        Routes.FEES, Routes.MESSAGES, Routes.NOTIFICATIONS, Routes.SETTINGS
    )
    private val teacherRoutes = setOf(
        Routes.TEACHER_PORTAL, Routes.ATTENDANCE, Routes.HIFZ_KITAB, Routes.STUDENTS,
        Routes.TEACHER_LEAVE, Routes.TEACHER_ROUTINE, Routes.TEACHER_ASSIGNMENTS,
        Routes.TEACHER_SYLLABUS, Routes.TEACHER_MARKS, Routes.NOORANI_PROGRESS,
        Routes.TEACHER_GATE_DUTY, Routes.TEACHER_SCAN_ATTENDANCE,
        Routes.TEACHER_MARKS_SUMMARY, Routes.TEACHER_EXAM_ROUTINE,
        Routes.TEACHER_NOTICES, Routes.TEACHER_FACE_ENROLL, Routes.MESSAGES,
        Routes.NOTIFICATIONS, Routes.SETTINGS
    )
    private val adminRoutes = setOf(
        Routes.ADMIN_DASHBOARD, Routes.STUDENTS, Routes.ATTENDANCE, Routes.HIFZ_KITAB,
        Routes.FEES, Routes.EXAMS, Routes.FINANCE, Routes.OPERATIONS,
        Routes.NOTIFICATIONS, Routes.SETTINGS, Routes.NOORANI_PROGRESS,
        Routes.ADMIN_STAFF, Routes.ADMIN_SESSIONS, Routes.ADMIN_FEE_STRUCTURES,
        Routes.ADMIN_FEE_WAIVERS,
        // Admin preview of both portals stays available.
        Routes.TEACHER_PORTAL, Routes.STUDENT_PORTAL, Routes.STUDENT_ATTENDANCE,
        Routes.STUDENT_ACADEMIC, Routes.STUDENT_EXAMS, Routes.STUDENT_ROUTINE,
        Routes.STUDENT_ASSIGNMENTS, Routes.STUDENT_HOLIDAYS,
        Routes.GUARDIAN_FEEDBACK, Routes.GUARDIAN_DOCUMENTS, Routes.MESSAGES,
        Routes.TEACHER_LEAVE, Routes.TEACHER_ROUTINE, Routes.TEACHER_ASSIGNMENTS,
        Routes.TEACHER_SYLLABUS, Routes.TEACHER_MARKS, Routes.TEACHER_GATE_DUTY,
        Routes.TEACHER_SCAN_ATTENDANCE, Routes.TEACHER_MARKS_SUMMARY,
        Routes.TEACHER_EXAM_ROUTINE, Routes.TEACHER_NOTICES, Routes.TEACHER_FACE_ENROLL
    )
    private val publicRoutes = setOf(Routes.SPLASH, Routes.LOGIN, Routes.REGISTER)

    fun canAccess(role: String?, route: String?): Boolean {
        if (route == null || route in publicRoutes) return true
        return when (kind(role)) {
            Kind.STUDENT -> route in studentRoutes
            Kind.TEACHER -> route in teacherRoutes
            Kind.ADMIN -> route in adminRoutes
            // Unknown role: student-portal scope only, never admin/teacher.
            Kind.UNKNOWN -> route in studentRoutes
        }
    }

    /**
     * Route guard: returns the route to redirect to when [route] is not
     * for [role] (their own home), or null when access is fine.
     */
    fun guardRedirect(role: String?, route: String?): String? =
        if (canAccess(role, route)) null else homeRoute(role)
}
