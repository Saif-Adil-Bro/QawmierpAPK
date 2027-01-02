package com.qawmierp.apk.ui.navigation

import com.qawmierp.apk.core.auth.RoleRouter
import com.qawmierp.apk.core.network.dto.UserDto

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val ADMIN_DASHBOARD = "admin_dashboard"
    const val TEACHER_PORTAL = "teacher_portal"
    const val STUDENT_PORTAL = "student_portal"
    const val STUDENTS = "students"
    const val ATTENDANCE = "attendance"
    const val HIFZ_KITAB = "hifz_kitab"
    const val FEES = "fees"
    const val EXAMS = "exams"
    const val FINANCE = "finance"
    const val OPERATIONS = "operations"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
    const val STUDENT_ATTENDANCE = "student_attendance"
    const val STUDENT_ACADEMIC = "student_academic"
    const val STUDENT_EXAMS = "student_exams"
    const val TEACHER_LEAVE = "teacher_leave"
    const val TEACHER_ROUTINE = "teacher_routine"
    const val STUDENT_ROUTINE = "student_routine"
    const val STUDENT_ASSIGNMENTS = "student_assignments"
    const val STUDENT_HOLIDAYS = "student_holidays"
    // Batch 22B (APK P2)
    const val TEACHER_ASSIGNMENTS = "teacher_assignments"
    const val TEACHER_SYLLABUS = "teacher_syllabus"
    const val TEACHER_MARKS = "teacher_marks"
    const val NOORANI_PROGRESS = "noorani_progress"
    const val GUARDIAN_FEEDBACK = "guardian_feedback"
    const val GUARDIAN_DOCUMENTS = "guardian_documents"
    const val ADMIN_STAFF = "admin_staff"
    const val ADMIN_SESSIONS = "admin_sessions"
    const val ADMIN_FEE_STRUCTURES = "admin_fee_structures"
    const val ADMIN_FEE_WAIVERS = "admin_fee_waivers"
    // Batch 23B (APK gate duty, teacher only)
    const val TEACHER_GATE_DUTY = "teacher_gate_duty"
    // Batch 25B-2 (APK messaging, guardian + teacher portals only)
    const val MESSAGES = "messages"
    // Teacher portal dedicated screens (scan hajira, marks summary, exam routine, notices)
    const val TEACHER_SCAN_ATTENDANCE = "teacher_scan_attendance"
    const val TEACHER_MARKS_SUMMARY = "teacher_marks_summary"
    const val TEACHER_EXAM_ROUTINE = "teacher_exam_routine"
    const val TEACHER_NOTICES = "teacher_notices"
    const val TEACHER_FACE_ENROLL = "teacher_face_enroll"
}

fun resolveHomeRouteForUser(user: UserDto?): String =
    if (user == null) Routes.LOGIN else RoleRouter.homeRoute(user.role)

/**
 * Batch 27 A: the AppNavGraph NavigationBar is the ONLY bottom nav.
 * Hidden on splash/login/register, and while a messaging thread is open
 * (Messenger-style: the composer is the bottom bar there); the message
 * list keeps the nav. Pinned by NavVisibilityTest.
 */
fun shouldShowBottomNav(currentRoute: String?, messagingThreadOpen: Boolean = false): Boolean =
    currentRoute != null &&
        currentRoute !in setOf(Routes.SPLASH, Routes.LOGIN, Routes.REGISTER) &&
        !(currentRoute == Routes.MESSAGES && messagingThreadOpen)
