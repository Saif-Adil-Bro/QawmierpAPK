package com.qawmierp.apk.core.network.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

// Batch 22B (APK P2) shapes, matched to web main ee9cbd3 routes/guards and
// tests/fixtures/mobile-contract/*.json. Unknown keys are ignored by the
// shared Json config; sensitive server fields (verification tokens, salary,
// bank data) are deliberately not modelled, so they are never displayed.

private fun JsonElement?.textOrNull(): String? =
    (this as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

// ---------------------------------------------------------------- syllabus

@Serializable
data class SyllabusTopicDto(
    val id: String = "",
    val name: String = "",
    val progress_percentage: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val status: String? = null
)

@Serializable
data class SyllabusChapterDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val name: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val order: @Serializable(with = FlexibleIntSerializer::class) Int? = null,
    val topics: @Serializable(with = SyllabusTopicListSerializer::class) List<SyllabusTopicDto> = emptyList()
)

/** Metadata-store syllabus row (lib/syllabus.ts Syllabus + route title). */
@Serializable
data class SyllabusDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val title: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val book_name: String? = null,
    val class_id: String? = null,
    val class_name: String? = null,
    val subject_id: String? = null,
    val subject_name: String? = null,
    val session_id: String? = null,
    val academic_year: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val teacher_id: String? = null,
    val teacher_name: String? = null,
    val start_date: String? = null,
    val end_date: String? = null,
    val status: String? = null,
    val total_pages: @Serializable(with = FlexibleIntSerializer::class) Int? = null,
    val description: String? = null,
    val chapters: @Serializable(with = SyllabusChapterListSerializer::class) List<SyllabusChapterDto> = emptyList()
) {
    val displayTitle: String get() = title.ifBlank { book_name ?: "-" }
}

/** Only SYLLABUS_ALLOWED_FIELDS keys; nulls are omitted on encode. */
@Serializable
data class SyllabusRequest(
    val title: String,
    val book_name: String? = null,
    val class_id: String? = null,
    val class_name: String? = null,
    val subject_id: String? = null,
    val subject_name: String? = null,
    val start_date: String? = null,
    val end_date: String? = null,
    val status: String? = null,
    val total_pages: @Serializable(with = FlexibleIntSerializer::class) Int? = null,
    val description: String? = null
)

// -------------------------------------------------------------- assignment

/** Only ASSIGNMENT_ALLOWED_FIELDS keys. Teacher identity is server-derived,
 * so teacher_name/teacher_id are never sent. */
@Serializable
data class AssignmentRequest(
    val title: String,
    val description: String? = null,
    val type: String = "HOMEWORK",
    val target_type: String = "CLASS",
    val class_id: String,
    val student_id: String? = null,
    val subject_name: String? = null,
    val assigned_date: String? = null,
    val due_date: String? = null,
    val status: String? = null,
    val page_from: String? = null,
    val page_to: String? = null,
    val notes: String? = null
)

// ------------------------------------------------------------------- marks

@Serializable
data class ExamSubjectDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val exam_id: String? = null,
    val class_id: String? = null,
    val subject_name: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val total_marks: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val pass_marks: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null
)

/** RESULT_ALLOWED_FIELDS keys only. */
@Serializable
data class CreateExamResultRequest(
    val exam_id: String,
    val student_id: String,
    val subject_name: String,
    val marks_obtained: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double,
    val total_marks: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double,
    val remarks: String? = null
)

@Serializable
data class UpdateExamResultRequest(
    val marks_obtained: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double,
    val total_marks: @Serializable(with = FlexibleDoubleDefaultSerializer::class) Double,
    val remarks: String? = null
)

// ------------------------------------------------------- guardian feedback

/** Fixture parent-feedback-guardian.json: exactly these request keys.
 * Guardian identity/name/phone are server-derived and never sent. */
@Serializable
data class CreateParentFeedbackRequest(
    val student_id: String,
    val subject: String,
    val description: String,
    val action_type: String = "GENERAL",
    val urgency: String = "Normal"
)

@Serializable
data class ParentFeedbackDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val action_type: String? = null,
    val type_bangla: String? = null,
    val category: String? = null,
    val subject: String? = null,
    val description: String? = null,
    val student_id: String? = null,
    val student_name: String? = null,
    val class_name: String? = null,
    val guardian_name: String? = null,
    val urgency: String? = null,
    val urgency_bangla: String? = null,
    val status: String? = null,
    val status_bangla: String? = null,
    val official_response: String? = null,
    val responded_by: String? = null,
    val created_at: String? = null
)

// ------------------------------------------------------------ id card/cert

@Serializable
data class IdCardSnapshotDto(
    val student_name: String? = null,
    val student_id_code: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val roll_number: JsonElement? = null,
    val class_name: String? = null,
    val session_name: String? = null
) {
    val rollText: String? get() = roll_number.textOrNull()
}

/**
 * Fixture id-card-portal.json plus the current StudentIDCard shape.
 * [verification_id] is the unguessable token web encodes in the card QR
 * (`{origin}/verify/{verification_id}`); without it there is no QR —
 * /verify never accepts a predictable card/student number.
 */
@Serializable
data class IdCardDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val student_id: String? = null,
    val session_id: String? = null,
    val card_number: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val student_number: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val status: String? = null,
    val issue_date: String? = null,
    val expiry_date: String? = null,
    val verification_id: String? = null,
    val snapshot: IdCardSnapshotDto? = null
)

@Serializable
data class CertificateSnapshotDto(
    val student_name: String? = null,
    val student_id_code: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val father_name: String? = null,
    val mother_name: String? = null,
    val guardian_name: String? = null,
    val class_name: String? = null,
    val roll_number: JsonElement? = null,
    val session_name: String? = null,
    val madrasa_name: String? = null,
    val madrasa_address: String? = null,
    val photo_url: String? = null
) {
    val rollText: String? get() = roll_number.textOrNull()
}

/** Fixture certificate-portal.json (flat legacy keys) plus the current
 * StudentCertificate shape (certificate_number/type title/snapshot). */
@Serializable
data class CertificateDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val student_id: String? = null,
    val student_name: String? = null,
    val type: String? = null,
    val certificate_type_title: String? = null,
    val certificate_no: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val certificate_number: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val status: String? = null,
    val issue_date: String? = null,
    val expiry_date: String? = null,
    val purpose: String? = null,
    val additional_statement: String? = null,
    /** Unguessable token web encodes in the certificate QR
     *  (`{origin}/verify/certificate/{verification_token}`). */
    val verification_token: String? = null,
    val snapshot: CertificateSnapshotDto? = null
) {
    val displayStudentName: String? get() = student_name ?: snapshot?.student_name
    val displayType: String? get() = certificate_type_title ?: type
    val displayNumber: String? get() = certificate_number ?: certificate_no
}

// ----------------------------------------------------------------- noorani

/**
 * Web `NooraniMakhrajTracker` stores evaluationStatus values
 * `BEGINNER | PROGRESSING | EXCELLENT | READY_FOR_QURAN`, while the mobile
 * API (`POST /api/mobile/noorani`) validates
 * `BEGINNER | IN_PROGRESS | READY_FOR_NAZERA | COMPLETED`.
 * Normalizing here keeps web-written records editable from mobile without 400s.
 */
object NooraniStatusNormalizer {
    val API_STATUSES: List<String> = listOf(
        "BEGINNER", "IN_PROGRESS", "READY_FOR_NAZERA", "COMPLETED"
    )

    fun normalizeForApi(raw: String?): String = when (raw?.trim()?.uppercase()) {
        "BEGINNER" -> "BEGINNER"
        "IN_PROGRESS", "PROGRESSING" -> "IN_PROGRESS"
        "READY_FOR_NAZERA", "READY_FOR_QURAN" -> "READY_FOR_NAZERA"
        "COMPLETED", "EXCELLENT" -> "COMPLETED"
        else -> "BEGINNER"
    }
}

@Serializable
data class NooraniTakhtiDto(
    val id: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val numberBangla: String? = null,
    val title: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val arabicExample: String? = null,
    val description: String? = null,
    val totalSubLessons: @Serializable(with = FlexibleIntSerializer::class) Int? = null
)

@Serializable
data class NooraniMakhrajDto(
    val id: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val numberBangla: String? = null,
    val name: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val letters: @Serializable(with = FlexibleStringListSerializer::class) List<String> = emptyList(),
    val lettersArabic: String? = null,
    val organ: String? = null,
    val description: String? = null
)

@Serializable
data class NooraniCurriculumDto(
    val takhtis: @Serializable(with = NooraniTakhtiListSerializer::class) List<NooraniTakhtiDto> = emptyList(),
    val makharij: @Serializable(with = NooraniMakhrajListSerializer::class) List<NooraniMakhrajDto> = emptyList()
)

/**
 * Supports both web camelCase (`studentId`, `updatedAt`, `currentTakhtiId`, ...)
 * and mobile/legacy snake_case aliases (`student_id`, `updated_at`,
 * `current_takhti_id`, `completed_takhtis`, `makhraj_weaknesses`,
 * `evaluation_status`, `teacher_notes`) plus tolerant int-list parsing.
 */
@Serializable
data class NooraniProgressDto(
    val student_id: String? = null,
    val studentId: String? = null,
    val currentTakhtiId: @Serializable(with = FlexibleIntSerializer::class) Int? = null,
    val current_takhti_id: @Serializable(with = FlexibleIntSerializer::class) Int? = null,
    val completedTakhtis: @Serializable(with = FlexibleIntListSerializer::class) List<Int> = emptyList(),
    val completed_takhtis: @Serializable(with = FlexibleIntListSerializer::class) List<Int> = emptyList(),
    val makhrajWeaknesses: @Serializable(with = FlexibleIntListSerializer::class) List<Int> = emptyList(),
    val makhraj_weaknesses: @Serializable(with = FlexibleIntListSerializer::class) List<Int> = emptyList(),
    val evaluationStatus: String? = null,
    val evaluation_status: String? = null,
    val teacherNotes: String? = null,
    val teacher_notes: String? = null,
    val updated_at: String? = null,
    val updatedAt: String? = null
) {
    val resolvedStudentId: String? get() = student_id?.takeIf { it.isNotBlank() } ?: studentId?.takeIf { it.isNotBlank() }
    val resolvedCurrentTakhtiId: Int? get() = currentTakhtiId ?: current_takhti_id
    val resolvedCompletedTakhtis: List<Int> get() = completedTakhtis.ifEmpty { completed_takhtis }
    val resolvedMakhrajWeaknesses: List<Int> get() = makhrajWeaknesses.ifEmpty { makhraj_weaknesses }
    val resolvedEvaluationStatus: String? get() = evaluationStatus?.takeIf { it.isNotBlank() } ?: evaluation_status?.takeIf { it.isNotBlank() }
    val normalizedEvaluationStatus: String get() = NooraniStatusNormalizer.normalizeForApi(resolvedEvaluationStatus)
    val resolvedTeacherNotes: String get() = teacherNotes ?: teacher_notes ?: ""
    val resolvedUpdatedAt: String? get() = updated_at?.takeIf { it.isNotBlank() } ?: updatedAt?.takeIf { it.isNotBlank() }
}

/** GET noorani: {curriculum, progress} or {curriculum, progress_map}. */
@Serializable
data class NooraniResponseDto(
    val curriculum: NooraniCurriculumDto = NooraniCurriculumDto(),
    val progress: NooraniProgressDto? = null,
    val progress_map: @Serializable(with = NooraniProgressMapSerializer::class) Map<String, NooraniProgressDto> = emptyMap()
)

/** NOORANI_ALLOWED_KEYS only. */
@Serializable
data class NooraniProgressRequest(
    val student_id: String,
    val currentTakhtiId: @Serializable(with = FlexibleIntSerializer::class) Int? = null,
    val completedTakhtis: List<Int>? = null,
    val makhrajWeaknesses: List<Int>? = null,
    val evaluationStatus: String? = null,
    val teacherNotes: String? = null
)

// ------------------------------------------------------------- admin read

/** presentMobileStaffRow output; salary/bank/nid/token are not modelled. */
@Serializable
data class StaffDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val full_name: String? = null,
    val name: String? = null,
    val phone: String? = null,
    val designation: String? = null,
    val department: String? = null,
    val category: String? = null,
    val status: String? = null
) {
    val displayName: String get() = full_name ?: name ?: "-"
}

@Serializable
data class SessionDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val name: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val code: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val hijri_year: JsonElement? = null,
    val start_date: String? = null,
    val end_date: String? = null,
    val status: String? = null,
    val is_active: @Serializable(with = FlexibleBooleanSerializer::class) Boolean? = null
) {
    val hijriYearText: String? get() = hijri_year.textOrNull()
}

@Serializable
data class FeeTypeRefDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val name: String? = null
)

@Serializable
data class FeeStructureItemDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val fee_type_id: String? = null,
    val fee_type_name: String? = null,
    val amount: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val frequency: String? = null,
    val fee_types: @Serializable(with = FeeTypeRefJoinSerializer::class) FeeTypeRefDto? = null
) {
    val displayName: String get() = fee_types?.name ?: fee_type_name ?: "-"
}

@Serializable
data class FeeStructureDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val name: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val class_id: String? = null,
    val class_name: String? = null,
    val session_id: String? = null,
    val student_category: String? = null,
    val total_monthly_amount: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val total_onetime_amount: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val fee_structure_items: @Serializable(with = FeeStructureItemListSerializer::class) List<FeeStructureItemDto> = emptyList()
)

/** Read-only; creating a waiver via mobile returns 409 by design. */
@Serializable
data class FeeWaiverDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val student_id: String? = null,
    val session_id: String? = null,
    val fee_type_id: String? = null,
    val discount_type: String? = null,
    val value: @Serializable(with = FlexibleDoubleSerializer::class) Double? = null,
    val reason: String? = null,
    val status: String? = null,
    val created_at: String? = null
)

@Serializable
data class SubjectDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val name: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val code: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val description: String? = null
)
