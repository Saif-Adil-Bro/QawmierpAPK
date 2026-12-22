package com.qawmierp.apk.ui.navigation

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
}

fun resolveHomeRouteForUser(user: UserDto?): String {
    if (user == null) return Routes.LOGIN
    val role = user.role.lowercase()
    return when {
        role in setOf("super_admin", "admin", "muhtamim", "accountant", "staff") -> Routes.ADMIN_DASHBOARD
        role in setOf("teacher", "ustad") -> Routes.TEACHER_PORTAL
        else -> Routes.STUDENT_PORTAL
    }
}
