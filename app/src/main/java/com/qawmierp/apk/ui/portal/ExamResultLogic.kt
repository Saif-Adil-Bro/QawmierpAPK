package com.qawmierp.apk.ui.portal

import com.qawmierp.apk.core.i18n.toBanglaNumber
import com.qawmierp.apk.core.network.dto.ExamResultSummaryDto
import com.qawmierp.apk.core.network.dto.ExamSummaryDto

/**
 * Pure exam-result rules shared by the result list and the marksheet.
 *
 * Grade: the server grade always wins. The fallback below mirrors the
 * web DEFAULT_GRADE_RULES (lib/exam-grading.ts) exactly — মুমতাজ ৮০%+,
 * জায়্যিদ জিদ্দান ৭০%+, জায়্যিদ ৬০%+, মাকবুল ৪৫%+, উত্তীর্ণ ৩৩%+,
 * otherwise রাসিব — and is used only when the server sent no grade
 * (e.g. the practical subject row whose grade was missing), so the
 * app never runs a second, different scale.
 */
object ExamResultLogic {

    fun gradeLabel(
        serverGrade: String?,
        marksObtained: Double?,
        totalMarks: Double?
    ): String? {
        serverGrade?.takeIf { it.isNotBlank() }?.let { return it }
        if (marksObtained == null || totalMarks == null || totalMarks <= 0.0) {
            return null
        }
        val pct = marksObtained / totalMarks * 100.0
        return when {
            pct >= 80.0 -> "মুমতাজ (A+)"
            pct >= 70.0 -> "জায়্যিদ জিদ্দান (A)"
            pct >= 60.0 -> "জায়্যিদ (B)"
            pct >= 45.0 -> "মাকবুল (C)"
            pct >= 33.0 -> "উত্তীর্ণ (D)"
            else -> "রাসিব (Fail)"
        }
    }

    fun gradeLabel(row: ExamResultSummaryDto): String? =
        gradeLabel(row.grade, row.marks_obtained, row.total_marks)

    /**
     * Subject order by the server's subject_serial (routine serial).
     * Rows without a serial keep their server order after the serialled
     * rows; when no row has a serial the server order is untouched.
     */
    fun sortedBySubjectSerial(
        rows: List<ExamResultSummaryDto>
    ): List<ExamResultSummaryDto> {
        if (rows.none { it.subject_serial != null }) return rows
        return rows.withIndex()
            .sortedWith(
                compareBy<IndexedValue<ExamResultSummaryDto>> {
                    it.value.subject_serial ?: Int.MAX_VALUE
                }.thenBy { it.index }
            )
            .map { it.value }
    }

    /**
     * "৩ / ২৫" when both position and total candidates are known,
     * "৩" with position only, null when there is no position —
     * never a fabricated number.
     */
    fun positionText(position: Int?, totalCandidates: Int?): String? {
        if (position == null || position <= 0) return null
        val pos = toBanglaNumber(position.toString())
        return if (totalCandidates != null && totalCandidates > 0) {
            "$pos / ${toBanglaNumber(totalCandidates.toString())}"
        } else {
            pos
        }
    }

    fun positionText(summary: ExamSummaryDto?): String? =
        positionText(summary?.displayPosition, summary?.total_candidates)

    /** Match a summary to a result group by exam id, else by title. */
    fun summaryFor(
        summaries: List<ExamSummaryDto>,
        examId: String?,
        examTitle: String?
    ): ExamSummaryDto? {
        if (!examId.isNullOrBlank()) {
            summaries.firstOrNull { it.exam_id == examId }?.let { return it }
        }
        if (!examTitle.isNullOrBlank()) {
            summaries.firstOrNull { it.displayTitle == examTitle }
                ?.let { return it }
        }
        return null
    }

    /** Trim a trailing ".0" so 95.0 shows as ৯৫, 95.5 as ৯৫.৫. */
    fun marksText(value: Double?): String {
        if (value == null) return "-"
        val text = if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            value.toString()
        }
        return toBanglaNumber(text)
    }
}
