package com.qawmierp.apk.core.network.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class StudentPortalDto(
    val madrasa: MadrasaDto? = null,
    val students: @Serializable(with = StudentListSerializer::class) List<StudentDto> = emptyList(),
    val active_student: StudentDto? = null,
    /** Nigran/jimmadar ustad of the active student's class, if assigned. */
    val class_teacher: ClassTeacherDto? = null,
    val attendance: @Serializable(with = AttendanceListSerializer::class) List<AttendanceDto> = emptyList(),
    /** Payment rows (amount = total_amount_received) — NOT invoices. */
    val fees: @Serializable(with = StudentFeeListSerializer::class) List<StudentFeeDto> = emptyList(),
    val fee_invoices: @Serializable(with = FeeInvoiceListSerializer::class) List<FeeInvoiceDto> = emptyList(),
    val total_paid: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double = 0.0,
    val total_due: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double = 0.0,
    val exam_results: @Serializable(with = ExamResultSummaryListSerializer::class) List<ExamResultSummaryDto> = emptyList(),
    /** Per-exam totals / grade / merit position from the server. */
    val exam_summaries: @Serializable(with = ExamSummaryListSerializer::class) List<ExamSummaryDto> = emptyList(),
    val hifz_logs: @Serializable(with = HifzLogListSerializer::class) List<HifzLogDto> = emptyList(),
    val kitab_logs: @Serializable(with = KitabLogListSerializer::class) List<KitabLogDto> = emptyList(),
    val routines: @Serializable(with = RoutineListSerializer::class) List<RoutineDto> = emptyList(),
    val assignments: @Serializable(with = AssignmentListSerializer::class) List<AssignmentDto> = emptyList(),
    val holidays: @Serializable(with = AcademicHolidayListSerializer::class) List<AcademicHolidayDto> = emptyList(),
    val notices: @Serializable(with = NoticeListSerializer::class) List<NoticeDto> = emptyList()
)

@Serializable
data class ClassTeacherDto(
    val name: String? = null,
    val designation: String? = null
)

@Serializable
data class TeacherPortalDto(
    val madrasa: MadrasaDto? = null,
    val teacher: TeacherDto? = null,
    val students: @Serializable(with = StudentListSerializer::class) List<StudentDto> = emptyList(),
    val assigned_subjects: @Serializable(with = SubjectSummaryListSerializer::class) List<SubjectSummaryDto> = emptyList(),
    val routines: @Serializable(with = RoutineListSerializer::class) List<RoutineDto> = emptyList(),
    val classes: @Serializable(with = ClassListSerializer::class) List<ClassDto> = emptyList(),
    val attendance: @Serializable(with = AttendanceListSerializer::class) List<AttendanceDto> = emptyList(),
    val hifz_logs: @Serializable(with = HifzLogListSerializer::class) List<HifzLogDto> = emptyList(),
    val kitab_logs: @Serializable(with = KitabLogListSerializer::class) List<KitabLogDto> = emptyList(),
    val notices: @Serializable(with = NoticeListSerializer::class) List<NoticeDto> = emptyList(),
    // Shapes not pinned by contract fixtures yet — keep raw so a shape
    // change cannot break the whole portal parse.
    val exams: List<JsonElement> = emptyList(),
    val holidays: @Serializable(with = AcademicHolidayListSerializer::class) List<AcademicHolidayDto> = emptyList(),
    val assignments: @Serializable(with = AssignmentListSerializer::class) List<AssignmentDto> = emptyList(),
    val in_charge_classes: List<JsonElement> = emptyList(),
    val exam_results: List<JsonElement> = emptyList(),
    val exam_subjects: List<JsonElement> = emptyList()
)

@Serializable
data class ExamResultSummaryDto(
    val id: String = "",
    val exam_id: String? = null,
    val exam_name: String? = null,
    val subject_name: String? = null,
    /** Routine serial of the subject; null on older payloads. */
    val subject_serial: @Serializable(with = FlexibleIntSerializer::class) Int? = null,
    val marks_obtained: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val total_marks: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val grade: String? = null
)

/**
 * One exam's summary (server exam_summaries): totals, percentage,
 * overall grade and merit position. Every field nullable/tolerant —
 * position is shown only when the server actually sends it.
 */
@Serializable
data class ExamSummaryDto(
    val id: String = "",
    val exam_id: String? = null,
    val exam_title: String? = null,
    val exam_name: String? = null,
    val exam_year: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val session_name: String? = null,
    val has_marks: Boolean? = null,
    val total_obtained: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val total_max: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val percentage: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val gpa: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val grade_label: String? = null,
    val position: @Serializable(with = FlexibleIntSerializer::class) Int? = null,
    val merit_position: @Serializable(with = FlexibleIntSerializer::class) Int? = null,
    val total_candidates: @Serializable(with = FlexibleIntSerializer::class) Int? = null
) {
    val displayTitle: String? get() = exam_title?.takeIf { it.isNotBlank() }
        ?: exam_name?.takeIf { it.isNotBlank() }
    val displayPosition: Int? get() = position ?: merit_position
}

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
    val clean_room: String? = null,
    /** Subject/class teacher for this slot; absent on older payloads. */
    val teacher_name: String? = null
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
    val student_roll: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val subject_id: String? = null,
    val subject_name: String? = null,
    val description: String? = null,
    val assigned_date: String? = null,
    val due_date: String? = null,
    val teacher_name: String? = null,
    val status: String? = null,
    val page_from: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val page_to: @Serializable(with = FlexibleStringSerializer::class) String? = null,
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
    val total_days: @Serializable(with = FlexibleIntSerializer::class) Int? = null,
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
