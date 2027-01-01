package com.qawmierp.apk.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class ClassDto(
    val id: String,
    val name: String = "",
    val department: String? = null
)

@Serializable
data class StudentDto(
    val id: String,
    val madrasa_id: String? = null,
    val full_name: String = "",
    val first_name: String? = null,
    val last_name: String? = null,
    val roll_number: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val student_id_code: String? = null,
    val class_id: String? = null,
    val guardian_name: String? = null,
    val parent_phone: String? = null,
    val photo_url: String? = null,
    val status: String? = null,
    val gender: String? = null,
    val classes: ClassDto? = null
) {
    /** Portal rows carry full_name; generic students rows first/last name. */
    val displayName: String
        get() = full_name.ifBlank {
            listOfNotNull(first_name, last_name).joinToString(" ").trim()
        }.ifBlank { id }
}

@Serializable
data class TeacherDto(
    val id: String,
    val full_name: String = "",
    val phone: String? = null,
    val email: String? = null,
    val designation: String? = null,
    val status: String? = null,
    val photo_url: String? = null
)

@Serializable
data class AttendanceDto(
    val id: String = "",
    val student_id: String = "",
    val date: String = "",
    val status: String = "present",
    val remarks: String? = null
)

@Serializable
data class BulkAttendanceRecordDto(
    val student_id: String,
    val status: String,
    val remarks: String? = null
)

@Serializable
data class BulkAttendanceResultDto(
    val savedCount: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val date: String = "",
    val records: List<AttendanceDto> = emptyList()
)

@Serializable
data class BulkAttendanceRequest(
    val date: String,
    val records: List<BulkAttendanceRecordDto>
)

@Serializable
data class HifzLogDto(
    val id: String = "",
    val student_id: String = "",
    val date: String = "",
    val log_date: String? = null,
    val sabak: String? = null,
    val sabqi: String? = null,
    val manzil: String? = null,
    val sabak_para: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val sabak_page: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val saboki_para: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val amukhta_para: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val status: String? = null,
    val remarks: String? = null,
    val notes: String? = null
) {
    val displayDate: String get() = log_date ?: date
}

@Serializable
data class CreateHifzLogRequest(
    val student_id: String,
    val date: String,
    val sabak: String,
    val sabqi: String? = null,
    val manzil: String? = null,
    val status: String = "completed"
)

/** Teacher portal hifz write (POST portal/teacher, roster-scoped writeHifz).
 * Free-text sabak/sabqi/manzil ride in sabak_lines/saboki_pages/amukhta_amount,
 * the text fields the server daily-record contract accepts. */
@Serializable
data class HifzPortalRecordDto(
    val student_id: String,
    val sabak_lines: String? = null,
    val saboki_pages: String? = null,
    val amukhta_amount: String? = null,
    val notes: String? = null
)

@Serializable
data class HifzPortalSubmitRequest(
    val current_class_id: String,
    val current_date: String,
    val records: List<HifzPortalRecordDto>
)

@Serializable
data class KitabLogDto(
    val id: String = "",
    val student_id: String = "",
    val date: String = "",
    val log_date: String? = null,
    val kitab_name: String? = null,
    // Web stores these as free text (e.g. "মদ্দে লাযীম"), not only page numbers.
    val page_from: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val page_to: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val performance_rating: String? = null,
    val remarks: String? = null,
    val notes: String? = null
) {
    val displayDate: String get() = log_date ?: date
}

@Serializable
data class CreateKitabLogRequest(
    val student_id: String,
    val log_date: String,
    val kitab_name: String,
    val page_from: Int? = null,
    val page_to: Int? = null,
    val remarks: String? = null
)

