package com.qawmierp.apk.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class ClassDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val name: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val department: String? = null
)

@Serializable
data class StudentDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val madrasa_id: String? = null,
    val full_name: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val first_name: String? = null,
    val last_name: String? = null,
    val roll_number: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val student_id_code: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val student_id_formatted: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val class_id: String? = null,
    val guardian_name: String? = null,
    val parent_phone: String? = null,
    val photo_url: String? = null,
    val status: String? = null,
    val gender: String? = null,
    val classes: @Serializable(with = ClassJoinSerializer::class) ClassDto? = null,
    val class_name: String? = null,
    // Admission details (guardian hero bottom sheet). All nullable:
    // older server payloads simply omit them.
    val admission_date: String? = null,
    val session_name: String? = null,
    val father_name: String? = null,
    val mother_name: String? = null,
    val guardian_relation: String? = null,
    val address: String? = null,
    val residential_status: String? = null,
    val previous_madrasa: String? = null
) {
    /** Portal rows carry full_name; generic students rows first/last name. */
    val displayName: String
        get() = full_name.ifBlank {
            listOfNotNull(first_name, last_name).joinToString(" ").trim()
        }.ifBlank { id }

    /** Prefixed student ID (MM-480001) when the server computed one. */
    val displayId: String?
        get() = student_id_formatted?.takeIf { it.isNotBlank() }
            ?: student_id_code?.takeIf { it.isNotBlank() }

    /** Portal rows carry class_name; generic rows carry the classes join. */
    val displayClassName: String?
        get() = classes?.name?.takeIf { it.isNotBlank() }
            ?: class_name?.takeIf { it.isNotBlank() }
}

@Serializable
data class TeacherDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val full_name: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val name: String? = null,
    val first_name: String? = null,
    val last_name: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val designation: String? = null,
    val status: String? = null,
    val photo_url: String? = null
) {
    /** Snapshot rows carry name/full_name; generic rows first/last name. */
    val displayName: String
        get() = full_name.ifBlank { name ?: "" }.ifBlank {
            listOfNotNull(first_name, last_name).joinToString(" ").trim()
        }.ifBlank { id }
}

@Serializable
data class AttendanceDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val student_id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val date: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val status: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "present",
    val notes: String? = null,
    val remarks: String? = null
) {
    val displayNote: String? get() = notes?.takeIf { it.isNotBlank() }
        ?: remarks?.takeIf { it.isNotBlank() }
}

@Serializable
data class BulkAttendanceRecordDto(
    val student_id: String,
    val status: String,
    val remarks: String? = null
)

@Serializable
data class BulkAttendanceResultDto(
    val savedCount: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val date: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val records: @Serializable(with = AttendanceListSerializer::class) List<AttendanceDto> = emptyList()
)

@Serializable
data class BulkAttendanceRequest(
    val date: String,
    val records: List<BulkAttendanceRecordDto>
)

@Serializable
data class HifzLogDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val student_id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val date: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val log_date: String? = null,
    val sabak: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val sabqi: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val manzil: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val sabak_para: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val sabak_page: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val saboki_para: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val amukhta_para: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    // Free-text daily-record fields (teacher portal write contract);
    // the row itself has no sabak/sabqi/manzil columns.
    val sabak_lines: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val saboki_pages: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val amukhta_amount: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val status: String? = null,
    val remarks: String? = null,
    val notes: String? = null
) {
    val displayDate: String get() = log_date ?: date

    /** Free-text sabak when present; UI falls back to para/page. */
    val sabakText: String? get() = sabak?.takeIf { it.isNotBlank() }
        ?: sabak_lines?.takeIf { it.isNotBlank() }
    val sabqiText: String? get() = sabqi?.takeIf { it.isNotBlank() }
        ?: saboki_pages?.takeIf { it.isNotBlank() }
    val manzilText: String? get() = manzil?.takeIf { it.isNotBlank() }
        ?: amukhta_amount?.takeIf { it.isNotBlank() }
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
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val student_id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val date: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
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

