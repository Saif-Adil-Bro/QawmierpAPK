package com.qawmierp.apk.core.push

import com.qawmierp.apk.core.auth.RoleRouter
import com.qawmierp.apk.ui.navigation.Routes

/**
 * Batch B (FCM push): maps a push data payload (`type` / `screen` / `route`)
 * to an existing in-app route. Unknown values fall back to the caller's home
 * route so a tap never dead-ends. Role decides teacher vs guardian screens
 * where both exist (result, attendance, assignment, routine).
 */
object PushDeepLink {

    /** Intent-extra keys written by QawmiMessagingService / read by MainActivity. */
    const val EXTRA_TYPE = "push_type"
    const val EXTRA_SCREEN = "push_screen"

    private val knownRoutes = setOf(
        Routes.ADMIN_DASHBOARD, Routes.TEACHER_PORTAL, Routes.STUDENT_PORTAL,
        Routes.STUDENTS, Routes.ATTENDANCE, Routes.HIFZ_KITAB, Routes.FEES,
        Routes.EXAMS, Routes.FINANCE, Routes.OPERATIONS, Routes.NOTIFICATIONS,
        Routes.SETTINGS, Routes.STUDENT_ATTENDANCE, Routes.STUDENT_ACADEMIC,
        Routes.STUDENT_EXAMS, Routes.TEACHER_LEAVE, Routes.TEACHER_ROUTINE,
        Routes.STUDENT_ROUTINE, Routes.STUDENT_ASSIGNMENTS, Routes.STUDENT_HOLIDAYS,
        Routes.TEACHER_ASSIGNMENTS, Routes.TEACHER_SYLLABUS, Routes.TEACHER_MARKS,
        Routes.NOORANI_PROGRESS, Routes.GUARDIAN_FEEDBACK, Routes.GUARDIAN_DOCUMENTS,
        Routes.TEACHER_GATE_DUTY, Routes.TEACHER_SCAN_ATTENDANCE,
        Routes.TEACHER_MARKS_SUMMARY, Routes.TEACHER_EXAM_ROUTINE,
        Routes.TEACHER_NOTICES, Routes.MESSAGES
    )

    fun resolve(type: String?, screen: String?, role: String?, homeRoute: String): String {
        val teacher = RoleRouter.isTeacher(role)
        // An explicit screen naming a real route wins (server may send e.g.
        // screen=student_exams) — but only when this role may open it: a
        // guardian push naming admin_dashboard/finance lands on their
        // own home instead. Auth routes are never a push target.
        val explicit = screen?.trim()?.lowercase()?.replace('-', '_')
        if (explicit != null && explicit in knownRoutes) {
            return if (RoleRouter.canAccess(role, explicit)) explicit else homeRoute
        }

        val key = (type ?: screen)?.trim()?.lowercase()?.replace('-', '_') ?: return homeRoute
        return when (key) {
            "notice", "notices" -> if (teacher) Routes.TEACHER_NOTICES else Routes.NOTIFICATIONS
            "announcement", "notification", "notifications",
            "early_warning", "health", "health_alert", "subscription" -> Routes.NOTIFICATIONS
            "message", "messages", "messaging", "chat", "conversation" -> Routes.MESSAGES
            "fee", "fees", "fee_due", "due", "payment", "invoice" -> Routes.FEES
            "exam_routine", "exam_routines" ->
                if (teacher) Routes.TEACHER_EXAM_ROUTINE else Routes.STUDENT_EXAMS
            "marks_summary", "result_summary" ->
                if (teacher) Routes.TEACHER_MARKS_SUMMARY else Routes.STUDENT_EXAMS
            "result", "results", "exam", "exams", "marks", "result_publish" ->
                if (teacher) Routes.TEACHER_MARKS else Routes.STUDENT_EXAMS
            "scan_attendance", "scan_hajira" ->
                if (teacher) Routes.TEACHER_SCAN_ATTENDANCE else homeRoute
            "attendance", "absent", "absence" ->
                if (teacher) Routes.ATTENDANCE else Routes.STUDENT_ATTENDANCE
            "assignment", "assignments", "homework" ->
                if (teacher) Routes.TEACHER_ASSIGNMENTS else Routes.STUDENT_ASSIGNMENTS
            "routine" -> if (teacher) Routes.TEACHER_ROUTINE else Routes.STUDENT_ROUTINE
            "leave" -> if (teacher) Routes.TEACHER_LEAVE else homeRoute
            "gate", "gate_pass", "gate_duty" -> if (teacher) Routes.TEACHER_GATE_DUTY else homeRoute
            "holiday", "holidays" -> Routes.STUDENT_HOLIDAYS
            "document", "documents", "certificate" -> Routes.GUARDIAN_DOCUMENTS
            "feedback" -> Routes.GUARDIAN_FEEDBACK
            "hifz", "kitab", "sabak", "noorani" ->
                if (teacher) Routes.HIFZ_KITAB else Routes.STUDENT_ACADEMIC
            "home", "portal", "dashboard" -> homeRoute
            else -> homeRoute
        }.let { target ->
            // Final role filter for type-mapped targets too (e.g. a
            // teacher fee push, a guardian gate-duty push).
            if (RoleRouter.canAccess(role, target)) target else homeRoute
        }
    }
}
