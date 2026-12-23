package com.qawmierp.apk.core.network.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class StudentPortalDto(
    val students: List<StudentDto> = emptyList(),
    val active_student: StudentDto? = null,
    val attendance: List<AttendanceDto> = emptyList(),
    /** Payment rows (amount = total_amount_received) — NOT invoices. */
    val fees: List<StudentFeeDto> = emptyList(),
    val fee_invoices: List<FeeInvoiceDto> = emptyList(),
    val total_paid: Double = 0.0,
    val total_due: Double = 0.0,
    val exam_results: List<ExamResultSummaryDto> = emptyList(),
    val hifz_logs: List<HifzLogDto> = emptyList(),
    val kitab_logs: List<KitabLogDto> = emptyList(),
    val routines: List<RoutineDto> = emptyList(),
    val assignments: List<AssignmentDto> = emptyList(),
    val holidays: List<AcademicHolidayDto> = emptyList(),
    val notices: List<NoticeDto> = emptyList()
)

@Serializable
data class TeacherPortalDto(
    val teacher: TeacherDto? = null,
    val students: List<StudentDto> = emptyList(),
    val assigned_subjects: List<SubjectSummaryDto> = emptyList(),
    val routines: List<RoutineDto> = emptyList(),
    val classes: List<ClassDto> = emptyList(),
    val attendance: List<AttendanceDto> = emptyList(),
    val hifz_logs: List<HifzLogDto> = emptyList(),
    val kitab_logs: List<KitabLogDto> = emptyList(),
    val notices: List<NoticeDto> = emptyList(),
    // Shapes not pinned by contract fixtures yet — keep raw so a shape
    // change cannot break the whole portal parse.
    val exams: List<JsonElement> = emptyList(),
    val holidays: List<AcademicHolidayDto> = emptyList(),
    val assignments: List<AssignmentDto> = emptyList(),
    val in_charge_classes: List<JsonElement> = emptyList(),
    val exam_results: List<JsonElement> = emptyList(),
    val exam_subjects: List<JsonElement> = emptyList()
)

@Serializable
data class ExamResultSummaryDto(
    val id: String = "",
    val exam_name: String? = null,
    val subject_name: String? = null,
    val marks_obtained: Double? = null,
    val total_marks: Double? = null,
    val grade: String? = null
)

@Serializable
data class SubjectSummaryDto(
    val id: String = "",
    val name: String = "",
    val class_name: String? = null
)

@Serializable
data class RoutineDto(
    val id: String = "",
    val day_of_week: String? = null,
    val start_time: String? = null,
    val end_time: String? = null,
    val subject_name: String? = null,
    val class_name: String? = null,
    val class_id: String? = null,
    val display_title: String? = null,
    val display_subtitle: String? = null,
    val room_number: String? = null,
    val clean_room: String? = null
) {
    val title: String get() = subject_name ?: display_title ?: "-"
}

/** Web AssignmentItem shape (lib/assignmentTypes.ts). */
@Serializable
data class AssignmentDto(
    val id: String = "",
    val title: String = "",
    val type: String? = null,
    val type_bangla: String? = null,
    val target_type: String? = null,
    val class_id: String? = null,
    val class_name: String? = null,
    val student_id: String? = null,
    val student_name: String? = null,
    val student_roll: String? = null,
    val subject_id: String? = null,
    val subject_name: String? = null,
    val description: String? = null,
    val assigned_date: String? = null,
    val due_date: String? = null,
    val teacher_name: String? = null,
    val status: String? = null,
    val page_from: String? = null,
    val page_to: String? = null,
    val notes: String? = null
)

/** Web AcademicHoliday shape (lib/holidays.ts). */
@Serializable
data class AcademicHolidayDto(
    val id: String = "",
    val title: String = "",
    val category: String? = null,
    val start_date: String? = null,
    val end_date: String? = null,
    val total_days: Int? = null,
    val reopen_date: String? = null,
    val reopen_time: String? = null,
    val description: String? = null
)

@Serializable
data class NoticeDto(
    val id: String = "",
    val title: String = "",
    val content: String? = null,
    val created_at: String? = null
)
