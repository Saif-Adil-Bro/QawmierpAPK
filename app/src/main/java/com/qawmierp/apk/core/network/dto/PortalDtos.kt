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
data class TeacherHomeKpiDto(
    val date: String? = null,
    val total_students: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val present: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val absent: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val late: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val leave: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val marked: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val unmarked: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val attendance_percentage: @Serializable(with = FlexibleIntSerializer::class) Int? = null
)

@Serializable
data class TeacherHomePendingDto(
    val marks_entry_pending: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val leave_pending: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val attendance_unmarked: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0
)

@Serializable
data class TeacherHomeDto(
    val date: String? = null,
    val day_of_week: String? = null,
    val madrasa: MadrasaDto? = null,
    val teacher: TeacherDto? = null,
    val today_routine: @Serializable(with = NullableRoutineListSerializer::class) List<RoutineDto>? = null,
    val kpi: TeacherHomeKpiDto? = null,
    val pending: TeacherHomePendingDto? = null
)

@Serializable
data class TeacherMarksSummaryDto(
    val exam_id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val exam_name: String? = null,
    val exam_status: String? = null,
    val is_published: @Serializable(with = FlexibleBooleanDefaultSerializer::class) Boolean = false,
    val is_locked: @Serializable(with = FlexibleBooleanDefaultSerializer::class) Boolean = false,
    val class_id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val class_name: String? = null,
    val subject_name: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val total_marks: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double = 100.0,
    val pass_marks: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val total_students: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val entered_count: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val pending_count: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val average_marks: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val highest_marks: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val lowest_marks: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val pass_count: @Serializable(with = FlexibleIntSerializer::class) Int? = null
)

@Serializable
data class TeacherExamRoutineDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val exam_id: String? = null,
    val exam_name: String? = null,
    val class_id: String? = null,
    val class_name: String? = null,
    val subject_id: String? = null,
    val subject_name: String? = null,
    val exam_date: String? = null,
    val start_time: String? = null,
    val end_time: String? = null,
    val room_number: @Serializable(with = FlexibleStringSerializer::class) String? = null
)

/**
 * Scan hajira request. QR mode: raw scanned ID-card QR or bare token
 * (`qr_payload` only — default-null fields are omitted from the JSON).
 * Face mode: `mode = "face"` + the student id matched on device; the server
 * re-checks own-class/tenant scope and never trusts the client's match.
 * Status is never client-supplied (always Present).
 */
@Serializable
data class ScanAttendanceRequest(
    val qr_payload: String? = null,
    val mode: String? = null,
    val student_id: String? = null,
    val confidence: Double? = null
) {
    companion object {
        fun forQr(payload: String) = ScanAttendanceRequest(qr_payload = payload)
        fun forFace(studentId: String, confidence: Double? = null) =
            ScanAttendanceRequest(mode = "face", student_id = studentId, confidence = confidence)
    }
}

@Serializable
data class ScanAttendanceStudentDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val full_name: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val roll_number: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val class_id: String? = null,
    val class_name: String? = null,
    val photo_url: String? = null,
    val student_id_code: @Serializable(with = FlexibleStringSerializer::class) String? = null
)

@Serializable
data class ScanAttendanceResponseDto(
    val already_marked: @Serializable(with = FlexibleBooleanDefaultSerializer::class) Boolean = false,
    val date: String? = null,
    val status: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "Present",
    val student: ScanAttendanceStudentDto? = null,
    val attendance: AttendanceDto? = null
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
    // Teacher home DTOs (web 19a74ab): nullable/defaulted so older servers stay compatible.
    val home: TeacherHomeDto? = null,
    val today_routine: @Serializable(with = NullableRoutineListSerializer::class) List<RoutineDto>? = null,
    val kpi: TeacherHomeKpiDto? = null,
    val marks_summary: @Serializable(with = TeacherMarksSummaryListSerializer::class) List<TeacherMarksSummaryDto> = emptyList(),
    val result_summary: @Serializable(with = TeacherMarksSummaryListSerializer::class) List<TeacherMarksSummaryDto> = emptyList(),
    val exam_routines: @Serializable(with = TeacherExamRoutineListSerializer::class) List<TeacherExamRoutineDto> = emptyList(),
    // Raw JsonElement lists stay tolerant to null/non-array payloads.
    val exams: @Serializable(with = TolerantJsonElementListSerializer::class) List<JsonElement> = emptyList(),
    val holidays: @Serializable(with = AcademicHolidayListSerializer::class) List<AcademicHolidayDto> = emptyList(),
    val assignments: @Serializable(with = AssignmentListSerializer::class) List<AssignmentDto> = emptyList(),
    val in_charge_classes: @Serializable(with = TolerantJsonElementListSerializer::class) List<JsonElement> = emptyList(),
    val exam_results: @Serializable(with = TolerantJsonElementListSerializer::class) List<JsonElement> = emptyList(),
    val exam_subjects: @Serializable(with = TolerantJsonElementListSerializer::class) List<JsonElement> = emptyList()
) {
    val resolvedMadrasa: MadrasaDto? get() = home?.madrasa ?: madrasa
    val resolvedTeacher: TeacherDto? get() = home?.teacher ?: teacher
    val resolvedMarksSummary: List<TeacherMarksSummaryDto>
        get() = marks_summary.ifEmpty { result_summary }

    /** Server-provided today KPI, or derived from own roster + today's attendance on older servers. */
    fun resolvedKpi(todayYmd: String): TeacherHomeKpiDto {
        (home?.kpi ?: kpi)?.let { return it }
        val roster = students.map { it.id }.filter { it.isNotBlank() }.toSet()
        val byStudent = LinkedHashMap<String, String>()
        for (row in attendance) {
            if (!row.date.startsWith(todayYmd)) continue
            if (row.student_id !in roster || row.student_id in byStudent) continue
            byStudent[row.student_id] = row.status.trim().lowercase()
        }
        val present = byStudent.values.count { it == "present" }
        val absent = byStudent.values.count { it == "absent" }
        val late = byStudent.values.count { it == "late" }
        val leave = byStudent.values.count { it == "leave" }
        val marked = present + absent + late + leave
        val counted = present + absent + late
        val pct = if (counted > 0) kotlin.math.round(((present + late) * 100.0) / counted).toInt() else null
        return TeacherHomeKpiDto(
            date = todayYmd,
            total_students = roster.size,
            present = present,
            absent = absent,
            late = late,
            leave = leave,
            marked = marked,
            unmarked = (roster.size - marked).coerceAtLeast(0),
            attendance_percentage = pct
        )
    }

    /** Server-provided pending counters, or derived fallback on older servers. */
    fun resolvedPending(todayYmd: String): TeacherHomePendingDto {
        home?.pending?.let { return it }
        return TeacherHomePendingDto(
            marks_entry_pending = resolvedMarksSummary
                .filterNot { it.is_locked }
                .sumOf { it.pending_count.coerceAtLeast(0) },
            leave_pending = 0,
            attendance_unmarked = resolvedKpi(todayYmd).unmarked
        )
    }
}

@Serializable
data class ExamResultSummaryDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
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
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val exam_id: String? = null,
    val exam_title: String? = null,
    val exam_name: String? = null,
    val exam_year: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val session_name: String? = null,
    val has_marks: @Serializable(with = FlexibleBooleanSerializer::class) Boolean? = null,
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
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val name: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val subject_name: String? = null,
    val class_name: String? = null
) {
    val displayName: String get() = name.ifBlank { subject_name ?: "" }
}

@Serializable
data class RoutineDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val day_of_week: String? = null,
    val start_time: String? = null,
    val end_time: String? = null,
    val subject_id: String? = null,
    val subject_name: String? = null,
    val class_name: String? = null,
    val class_id: String? = null,
    val display_title: String? = null,
    val display_subtitle: String? = null,
    val room_number: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val clean_room: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    /** Present on `home.today_routine` slots (already stripped of BREAK:/CUSTOM:). */
    val room: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val item_type: String? = null,
    /** Subject/class teacher for this slot; absent on older payloads. */
    val teacher_name: String? = null
) {
    val title: String get() = subject_name?.takeIf { it.isNotBlank() }
        ?: display_title?.takeIf { it.isNotBlank() }
        ?: "-"

    val displayRoom: String? get() = clean_room?.takeIf { it.isNotBlank() }
        ?: room?.takeIf { it.isNotBlank() }
        ?: room_number?.takeIf { it.isNotBlank() }
}

/** Web AssignmentItem shape (lib/assignmentTypes.ts). */
@Serializable
data class AssignmentDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val title: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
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
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val title: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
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
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val title: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val content: String? = null,
    val target_audience: String? = null,
    val class_id: String? = null,
    val class_name: String? = null,
    val is_active: @Serializable(with = FlexibleBooleanSerializer::class) Boolean? = null,
    val created_at: String? = null
)
