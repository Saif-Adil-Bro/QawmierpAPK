package com.qawmierp.apk

import com.qawmierp.apk.core.network.dto.ExamResultSummaryDto
import com.qawmierp.apk.core.network.dto.StudentPortalDto
import com.qawmierp.apk.ui.portal.ExamResultLogic
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Exam marksheet contract (2027-01-02): subject_serial order, server
 * grade with web-scale fallback only when missing, merit position
 * from exam_summaries, tolerant DTO parsing.
 */
class ExamMarksheetContractTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private fun row(
        name: String,
        serial: Int?,
        obtained: Double? = 90.0,
        total: Double? = 100.0,
        grade: String? = null
    ) = ExamResultSummaryDto(
        id = name, subject_name = name, subject_serial = serial,
        marks_obtained = obtained, total_marks = total, grade = grade
    )

    @Test
    fun `subjects sort by serial, null serial keeps server order last`() {
        val sorted = ExamResultLogic.sortedBySubjectSerial(
            listOf(
                row("কিতাব", 3), row("প্রাক্টিকাল", 1),
                row("অন্যান্য", null), row("হিফজ", 2), row("আরবি", null)
            )
        )
        assertEquals(
            listOf("প্রাক্টিকাল", "হিফজ", "কিতাব", "অন্যান্য", "আরবি"),
            sorted.map { it.subject_name }
        )
    }

    @Test
    fun `no serials keeps server order untouched`() {
        val rows = listOf(row("খ", null), row("ক", null))
        assertEquals(rows, ExamResultLogic.sortedBySubjectSerial(rows))
    }

    @Test
    fun `server grade wins over fallback`() {
        assertEquals(
            "বিশেষ গ্রেড",
            ExamResultLogic.gradeLabel("বিশেষ গ্রেড", 95.0, 100.0)
        )
    }

    @Test
    fun `missing grade falls back to web scale`() {
        // The reported case: practical 95/100 had no grade.
        assertEquals("মুমতাজ (A+)", ExamResultLogic.gradeLabel(null, 95.0, 100.0))
        assertEquals("মুমতাজ (A+)", ExamResultLogic.gradeLabel("", 80.0, 100.0))
        assertEquals(
            "জায়্যিদ জিদ্দান (A)", ExamResultLogic.gradeLabel(null, 70.0, 100.0)
        )
        assertEquals("জায়্যিদ (B)", ExamResultLogic.gradeLabel(null, 60.0, 100.0))
        assertEquals("মাকবুল (C)", ExamResultLogic.gradeLabel(null, 45.0, 100.0))
        assertEquals("উত্তীর্ণ (D)", ExamResultLogic.gradeLabel(null, 33.0, 100.0))
        assertEquals("রাসিব (Fail)", ExamResultLogic.gradeLabel(null, 32.0, 100.0))
        assertNull(ExamResultLogic.gradeLabel(null, null, 100.0))
        assertNull(ExamResultLogic.gradeLabel(null, 50.0, null))
        assertNull(ExamResultLogic.gradeLabel(null, 50.0, 0.0))
    }

    @Test
    fun `position text in bangla digits, never fabricated`() {
        assertEquals("৩ / ২৫", ExamResultLogic.positionText(3, 25))
        assertEquals("৩", ExamResultLogic.positionText(3, null))
        assertNull(ExamResultLogic.positionText(null, 25))
        assertNull(ExamResultLogic.positionText(0, 25))
    }

    @Test
    fun `exam summaries and subject serial parse tolerantly`() {
        val raw = """
        {
          "exam_results": [
            {"id":"r1","exam_id":"e1","exam_name":"বার্ষিক পরীক্ষা",
             "subject_name":"প্রাক্টিকাল","subject_serial":1,
             "marks_obtained":95,"total_marks":100,"grade":null},
            {"id":"r2","exam_id":"e1","exam_name":"বার্ষিক পরীক্ষা",
             "subject_name":"হিফজ","subject_serial":"2",
             "marks_obtained":"88.5","total_marks":100,"grade":"মুমতাজ (A+)"}
          ],
          "exam_summaries": [
            {"id":"s1_e1","exam_id":"e1","exam_title":"বার্ষিক পরীক্ষা",
             "exam_year":2026,"session_name":"১৪৪৭-৪৮","has_marks":true,
             "total_obtained":183.5,"total_max":200,"percentage":"91.75",
             "gpa":5.0,"grade_label":"মুমতাজ (A+)",
             "merit_position":3,"total_candidates":25}
          ]
        }
        """.trimIndent()
        val parsed = json.decodeFromString(StudentPortalDto.serializer(), raw)
        assertEquals(1, parsed.exam_results[0].subject_serial)
        assertEquals(2, parsed.exam_results[1].subject_serial)
        assertEquals(
            "মুমতাজ (A+)", ExamResultLogic.gradeLabel(parsed.exam_results[0])
        )
        val summary = parsed.exam_summaries.single()
        assertEquals(3, summary.displayPosition)
        assertEquals(25, summary.total_candidates)
        assertEquals("৩ / ২৫", ExamResultLogic.positionText(summary))
        assertEquals("বার্ষিক পরীক্ষা", summary.displayTitle)
        assertEquals(
            summary,
            ExamResultLogic.summaryFor(parsed.exam_summaries, "e1", null)
        )
        assertEquals(
            summary,
            ExamResultLogic.summaryFor(parsed.exam_summaries, null, "বার্ষিক পরীক্ষা")
        )
    }

    @Test
    fun `older payload without summaries or serial still parses`() {
        val raw = """
        {"exam_results":[{"id":"r1","exam_name":"পরীক্ষা",
          "subject_name":"হিফজ","marks_obtained":90,"total_marks":100}]}
        """.trimIndent()
        val parsed = json.decodeFromString(StudentPortalDto.serializer(), raw)
        assertEquals(emptyList<Any>(), parsed.exam_summaries)
        assertNull(parsed.exam_results.single().subject_serial)
    }
}
