package com.qawmierp.apk.core.network.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.contentOrNull

// --- Exams, Admissions, Leaves & Certificates ---

/** exams table row: title/year (not name); end_date kept for older rows. */
@Serializable
data class ExamDto(
    val id: String = "",
    val title: String? = null,
    val name: String? = null,
    val year: String? = null,
    val exam_type: String? = null,
    val start_date: String? = null,
    val end_date: String? = null,
    val status: String? = null
) {
    val displayName: String get() = title ?: name ?: "-"
}

@Serializable
data class ExamRefDto(
    val id: String = "",
    val title: String? = null
)

@Serializable
data class StudentRefDto(
    val id: String = "",
    val first_name: String? = null,
    val last_name: String? = null,
    val roll_number: kotlinx.serialization.json.JsonElement? = null
) {
    val fullName: String
        get() = listOfNotNull(first_name, last_name).joinToString(" ").trim()
    val rollText: String?
        get() = (roll_number as? kotlinx.serialization.json.JsonPrimitive)
            ?.contentOrNull
            ?.takeIf { it.isNotBlank() }
}

/** exam-results select: *, exams(id, title), students(id, first_name,
 * last_name, roll_number) — names are nested, not flat. Flat keys kept
 * optional for older cached rows. */
@Serializable
data class ExamResultDto(
    val id: String = "",
    val exam_id: String? = null,
    val student_id: String? = null,
    val subject_id: String? = null,
    val subject_name: String? = null,
    val marks_obtained: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double = 0.0,
    val total_marks: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double = 100.0,
    val written_marks: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val oral_marks: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val tutorial_marks: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val attendance_marks: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val remarks: String? = null,
    val grade: String? = null,
    val student_name: String? = null,
    val exams: ExamRefDto? = null,
    val students: StudentRefDto? = null
) {
    val displayStudentName: String
        get() = students?.fullName?.takeIf { it.isNotBlank() }
            ?: student_name ?: student_id ?: "-"
    val displayExamTitle: String? get() = exams?.title
}

@Serializable
data class ExamRoutineDto(
    val id: String = "",
    val exam_id: String? = null,
    val class_name: String? = null,
    val subject_name: String? = null,
    val exam_date: String? = null,
    val start_time: String? = null,
    val end_time: String? = null
)

@Serializable
data class AdmissionDto(
    val id: String = "",
    val applicant_name: String = "",
    val guardian_name: String? = null,
    val phone: String? = null,
    val applied_class: String? = null,
    val status: String = "pending"
)

@Serializable
data class LeaveDto(
    val id: String = "",
    val applicant_id: String? = null,
    val applicant_user_id: String? = null,
    val applicant_name: String? = null,
    val type: String? = null,
    val reason: String? = null,
    val from_date: String? = null,
    val to_date: String? = null,
    val start_date: String? = null,
    val end_date: String? = null,
    val total_days: @Serializable(with = FlexibleIntSerializer::class) Int? = null,
    val status: String = "PENDING",
    val created_at: String? = null
) {
    val displayFrom: String? get() = from_date ?: start_date
    val displayTo: String? get() = to_date ?: end_date
}

@Serializable
data class CreateLeaveRequest(
    val reason: String,
    val from_date: String,
    val to_date: String,
    val type: String = "CASUAL"
)

@Serializable
data class HolidayDto(
    val id: String = "",
    val title: String = "",
    val start_date: String? = null,
    val end_date: String? = null
)

// --- Finance, Accounting, Zakat & Fundraising ---

@Serializable
data class ExpenseDto(
    val id: String = "",
    val title: String = "",
    val category: String? = null,
    val amount: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double = 0.0,
    val expense_date: String? = null,
    val remarks: String? = null
)

@Serializable
data class CreateExpenseRequest(
    val title: String,
    val category: String? = null,
    val amount: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double,
    val expense_date: String,
    val remarks: String? = null
)

@Serializable
data class FundDto(
    val id: String = "",
    val name: String = "",
    val fund_type: String? = null,
    val balance: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double = 0.0,
    val description: String? = null
)

@Serializable
data class DonorDto(
    val id: String = "",
    val full_name: String = "",
    val phone: String? = null,
    val address: String? = null,
    val total_donated: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null
)

@Serializable
data class DonationDto(
    val id: String = "",
    val donor_id: String? = null,
    val donor_name: String? = null,
    val fund_id: String? = null,
    val amount: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double = 0.0,
    val donation_date: String? = null,
    val payment_method: String? = null
)

@Serializable
data class CreateDonationRequest(
    val donor_name: String,
    val amount: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double,
    val donation_date: String,
    val fund_id: String? = null,
    val payment_method: String = "cash"
)

@Serializable
data class FundraisingDto(
    val id: String = "",
    val title: String = "",
    val event_date: String? = null,
    val target_amount: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double = 0.0,
    val collected_amount: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double = 0.0,
    val location: String? = null
)
