package com.qawmierp.apk.ui.p2

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.i18n.filterDecimalInput
import com.qawmierp.apk.core.i18n.filterIntegerInput
import com.qawmierp.apk.core.i18n.parseFlexibleDouble
import com.qawmierp.apk.core.i18n.parseFlexibleInt
import com.qawmierp.apk.core.network.dto.AssignmentDto
import com.qawmierp.apk.core.network.dto.AssignmentRequest
import com.qawmierp.apk.core.network.dto.CreateExamResultRequest
import com.qawmierp.apk.core.network.dto.ExamResultDto
import com.qawmierp.apk.core.network.dto.NooraniProgressRequest
import com.qawmierp.apk.core.network.dto.NooraniStatusNormalizer
import com.qawmierp.apk.core.network.dto.SyllabusDto
import com.qawmierp.apk.core.network.dto.SyllabusRequest

private val assignmentTypes get() = listOf(
    "HOMEWORK" to AppStrings.get(R.string.p2_assignment_type_homework),
    "TODAY_LESSON" to AppStrings.get(R.string.p2_assignment_type_today_lesson),
    "TOMORROW_LESSON" to AppStrings.get(R.string.p2_assignment_type_tomorrow_lesson),
    "MEMORIZATION" to AppStrings.get(R.string.p2_assignment_type_memorization),
    "EXAM_REVISION" to AppStrings.get(R.string.p2_assignment_type_exam_revision),
    "KIDS_DIARY" to AppStrings.get(R.string.p2_assignment_type_kids_diary),
    "OTHER" to AppStrings.get(R.string.p2_assignment_type_other)
)

private fun statusBn(status: String?): String = when (status?.uppercase()) {
    "ACTIVE" -> AppStrings.get(R.string.p2_status_active)
    "COMPLETED" -> AppStrings.get(R.string.p2_status_completed)
    "ARCHIVED" -> AppStrings.get(R.string.p2_status_archived)
    "DRAFT" -> AppStrings.get(R.string.p2_status_draft)
    else -> status ?: "-"
}

// --------------------------------------------------------------- assignments

@Composable
fun TeacherAssignmentsScreen(
    onBack: () -> Unit,
    viewModel: AssignmentsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<AssignmentDto?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("HOMEWORK") }
    var targetType by remember { mutableStateOf("CLASS") }
    var classId by remember { mutableStateOf<String?>(null) }
    var studentId by remember { mutableStateOf<String?>(null) }
    var subjectName by remember { mutableStateOf("") }
    var assignedDate by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("ACTIVE") }

    LaunchedEffect(Unit) { viewModel.load() }

    fun openForm(item: AssignmentDto?) {
        editing = item
        title = item?.title ?: ""
        description = item?.description ?: ""
        type = item?.type ?: "HOMEWORK"
        targetType = item?.target_type ?: "CLASS"
        classId = item?.class_id
        studentId = item?.student_id
        subjectName = item?.subject_name ?: ""
        assignedDate = item?.assigned_date ?: ""
        dueDate = item?.due_date ?: ""
        status = item?.status ?: "ACTIVE"
        showForm = true
    }

    P2Frame(
        title = stringResource(R.string.p2_assignments),
        onBack = onBack,
        isLoading = state.isLoading || state.isSaving,
        error = state.error,
        message = state.message,
        notice = state.notice,
        onRetry = { viewModel.load() }
    ) {
        item {
            P2SaveButton(
                text = if (showForm) stringResource(R.string.p2_close_form) else stringResource(R.string.p2_new_assignment),
                enabled = true
            ) { if (showForm) showForm = false else openForm(null) }
        }
        if (showForm) {
            item {
                P2Card {
                    P2SectionTitle(
                        if (editing == null) stringResource(R.string.p2_new_assignment) else stringResource(R.string.p2_edit_assignment)
                    )
                    P2TextField(stringResource(R.string.p2_title), title, { title = it })
                    P2TextField(stringResource(R.string.p2_description), description, { description = it }, singleLine = false)
                    P2Dropdown(stringResource(R.string.p2_type), assignmentTypes, type, { type = it })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            modifier = Modifier.heightIn(min = 48.dp),
                            selected = targetType == "CLASS",
                            onClick = { targetType = "CLASS" },
                            label = { Text(stringResource(R.string.p2_whole_class), style = MaterialTheme.typography.labelMedium) }
                        )
                        FilterChip(
                            modifier = Modifier.heightIn(min = 48.dp),
                            selected = targetType == "STUDENT",
                            onClick = { targetType = "STUDENT" },
                            label = { Text(stringResource(R.string.p2_one_student), style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                    P2Dropdown(
                        stringResource(R.string.p2_class),
                        state.classes.map { it.id to it.name },
                        classId,
                        { classId = it; studentId = null }
                    )
                    if (targetType == "STUDENT") {
                        P2Dropdown(
                            stringResource(R.string.p2_student),
                            state.students
                                .filter { classId == null || it.class_id == classId }
                                .map { it.id to it.displayName },
                            studentId,
                            { studentId = it }
                        )
                    }
                    if (state.subjectNames.isNotEmpty()) {
                        P2Dropdown(
                            stringResource(R.string.p2_subject),
                            state.subjectNames.map { it to it },
                            subjectName.ifBlank { null },
                            { subjectName = it }
                        )
                    } else {
                        P2TextField(stringResource(R.string.p2_subject), subjectName, { subjectName = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        P2DateField(stringResource(R.string.p2_start_date), assignedDate, { assignedDate = it }, Modifier.weight(1f))
                        P2DateField(stringResource(R.string.p2_due_date), dueDate, { dueDate = it }, Modifier.weight(1f))
                    }
                    P2Dropdown(
                        stringResource(R.string.p2_status),
                        listOf("ACTIVE", "COMPLETED", "ARCHIVED").map { it to statusBn(it) },
                        status, { status = it }
                    )
                    P2SaveButton(
                        text = if (editing == null) stringResource(R.string.p2_create) else stringResource(R.string.p2_update),
                        enabled = !state.isSaving
                    ) {
                        viewModel.save(
                            editing?.id,
                            AssignmentRequest(
                                title = title.trim(),
                                description = description.trim().ifBlank { null },
                                type = type,
                                target_type = targetType,
                                class_id = classId ?: "",
                                student_id = if (targetType == "STUDENT") studentId else null,
                                subject_name = subjectName.trim().ifBlank { null },
                                assigned_date = assignedDate.ifBlank { null },
                                due_date = dueDate.ifBlank { null },
                                status = status
                            )
                        )
                    }
                }
            }
        }
        item { P2SectionTitle(stringResource(R.string.p2_assignment_list)) }
        if (!state.isLoading && state.error == null && state.items.isEmpty()) {
            p2Empty(AppStrings.get(R.string.p2_no_assignments))
        }
        items(state.items, key = { it.id }) { item ->
            P2Card {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        item.title, Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                    )
                    P2Pill(statusBn(item.status))
                }
                val sub = listOfNotNull(
                    item.type_bangla,
                    item.class_name,
                    item.subject_name,
                    item.student_name,
                    item.due_date?.let { stringResource(R.string.p2_due_value, bnDigits(it)) }
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                item.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                TextButton(onClick = { openForm(item) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.p2_edit)) }
            }
        }
    }
}

// ------------------------------------------------------------------- syllabus

@Composable
fun TeacherSyllabusScreen(
    onBack: () -> Unit,
    viewModel: SyllabusViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<SyllabusDto?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var bookName by remember { mutableStateOf("") }
    var classId by remember { mutableStateOf<String?>(null) }
    var subjectId by remember { mutableStateOf<String?>(null) }
    var description by remember { mutableStateOf("") }
    var totalPages by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf("") }
    var endDate by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("ACTIVE") }

    LaunchedEffect(Unit) { viewModel.load() }

    fun openForm(item: SyllabusDto?) {
        editing = item
        title = item?.title ?: ""
        bookName = item?.book_name ?: ""
        classId = item?.class_id
        subjectId = item?.subject_id
        description = item?.description ?: ""
        totalPages = item?.total_pages?.toString() ?: ""
        startDate = item?.start_date ?: ""
        endDate = item?.end_date ?: ""
        status = item?.status ?: "ACTIVE"
        showForm = true
    }

    P2Frame(
        title = stringResource(R.string.p2_syllabus),
        onBack = onBack,
        isLoading = state.isLoading || state.isSaving,
        error = state.error,
        message = state.message,
        onRetry = { viewModel.load() }
    ) {
        item {
            P2SaveButton(
                text = if (showForm) stringResource(R.string.p2_close_form) else stringResource(R.string.p2_new_syllabus),
                enabled = true
            ) { if (showForm) showForm = false else openForm(null) }
        }
        if (showForm) {
            item {
                P2Card {
                    P2SectionTitle(if (editing == null) stringResource(R.string.p2_new_syllabus) else stringResource(R.string.p2_edit_syllabus))
                    P2TextField(stringResource(R.string.p2_title), title, { title = it })
                    P2TextField(stringResource(R.string.p2_book_name), bookName, { bookName = it })
                    P2Dropdown(
                        stringResource(R.string.p2_class),
                        state.classes.map { it.id to it.name },
                        classId, { classId = it }
                    )
                    P2Dropdown(
                        stringResource(R.string.p2_subject),
                        state.subjects.map { it.id to it.name },
                        subjectId, { subjectId = it }
                    )
                    P2TextField(stringResource(R.string.p2_total_pages), totalPages, { totalPages = filterIntegerInput(it) })
                    P2TextField(stringResource(R.string.p2_description), description, { description = it }, singleLine = false)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        P2DateField(stringResource(R.string.p2_start_date), startDate, { startDate = it }, Modifier.weight(1f))
                        P2DateField(stringResource(R.string.p2_end_date), endDate, { endDate = it }, Modifier.weight(1f))
                    }
                    P2Dropdown(
                        stringResource(R.string.p2_status),
                        listOf("ACTIVE", "COMPLETED", "ARCHIVED", "DRAFT").map { it to statusBn(it) },
                        status, { status = it }
                    )
                    P2SaveButton(
                        text = if (editing == null) stringResource(R.string.p2_create) else stringResource(R.string.p2_update),
                        enabled = !state.isSaving
                    ) {
                        viewModel.save(
                            editing?.id,
                            SyllabusRequest(
                                title = title.trim(),
                                book_name = bookName.trim().ifBlank { null },
                                class_id = classId,
                                class_name = state.classes.firstOrNull { it.id == classId }?.name,
                                subject_id = subjectId,
                                subject_name = state.subjects.firstOrNull { it.id == subjectId }?.name,
                                start_date = startDate.ifBlank { null },
                                end_date = endDate.ifBlank { null },
                                status = status,
                                total_pages = parseFlexibleInt(totalPages),
                                description = description.trim().ifBlank { null }
                            )
                        )
                    }
                }
            }
        }
        item { P2SectionTitle(stringResource(R.string.p2_syllabus_list)) }
        if (!state.isLoading && state.error == null && state.items.isEmpty()) {
            p2Empty(AppStrings.get(R.string.p2_no_syllabus))
        }
        items(state.items, key = { it.id }) { item ->
            P2Card {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        item.displayTitle, Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                    )
                    P2Pill(statusBn(item.status))
                }
                val sub = listOfNotNull(
                    item.book_name,
                    item.class_name,
                    item.subject_name,
                    item.total_pages?.let { stringResource(R.string.p2_pages_value, bnDigits(it.toString())) },
                    if (item.chapters.isNotEmpty())
                        stringResource(R.string.p2_chapters_value, bnDigits(item.chapters.size.toString())) else null
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                item.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                TextButton(onClick = { openForm(item) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.p2_edit)) }
            }
        }
    }
}

// ---------------------------------------------------------------------- marks

@Composable
fun TeacherMarksScreen(
    onBack: () -> Unit,
    onOpenSummary: (() -> Unit)? = null,
    onOpenExamRoutine: (() -> Unit)? = null,
    onMarksChanged: () -> Unit = {},
    viewModel: MarksViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<ExamResultDto?>(null) }
    var examId by remember { mutableStateOf<String?>(null) }
    var studentId by remember { mutableStateOf<String?>(null) }
    var subjectName by remember { mutableStateOf("") }
    var marks by remember { mutableStateOf("") }
    var totalMarks by remember { mutableStateOf("100") }
    var remarks by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.load() }

    val selectedExam = remember(state.exams, examId) {
        state.exams.firstOrNull { it.id == examId }
    }
    val isSelectedExamLocked = selectedExam?.isFrozen == true

    // Subjects configured for the chosen exam (and the student's class when known).
    val studentClassId = remember(state.students, studentId) {
        state.students.firstOrNull { it.id == studentId }?.class_id
    }
    val subjectOptions = remember(state.examSubjects, examId, studentClassId) {
        state.examSubjects
            .filter { examId == null || it.exam_id == null || it.exam_id == examId }
            .filter { studentClassId == null || it.class_id == null || it.class_id == studentClassId }
            .distinctBy { it.subject_name }
    }

    P2Frame(
        title = stringResource(R.string.p2_marks_entry),
        onBack = onBack,
        isLoading = state.isLoading || state.isSaving,
        error = state.error,
        message = state.message,
        notice = state.notice,
        onRetry = { viewModel.load() }
    ) {
        if (onOpenSummary != null || onOpenExamRoutine != null) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    onOpenSummary?.let { openSummary ->
                        OutlinedButton(
                            onClick = openSummary,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(
                                stringResource(R.string.teacher_marks_summary),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                    onOpenExamRoutine?.let { openRoutine ->
                        OutlinedButton(
                            onClick = openRoutine,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(
                                stringResource(R.string.teacher_exam_routine),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        item {
            P2Card {
                P2SectionTitle(if (editing == null) stringResource(R.string.p2_new_marks_entry) else stringResource(R.string.p2_edit_marks))
                P2Dropdown(
                    stringResource(R.string.p2_exam),
                    state.exams.map { exam ->
                        val suffix = if (exam.isFrozen) " (${AppStrings.get(R.string.teacher_exam_locked)})" else ""
                        exam.id to "${exam.displayName}$suffix"
                    },
                    examId, { examId = it }
                )
                if (isSelectedExamLocked) {
                    Text(
                        stringResource(R.string.teacher_marks_exam_locked_hint),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                P2Dropdown(
                    stringResource(R.string.p2_student),
                    state.students.map { it.id to it.displayName },
                    studentId, { studentId = it }
                )
                if (subjectOptions.isNotEmpty()) {
                    P2Dropdown(
                        stringResource(R.string.p2_subject),
                        subjectOptions.map { it.subject_name to it.subject_name },
                        subjectName.ifBlank { null },
                        { name ->
                            subjectName = name
                            subjectOptions.firstOrNull { it.subject_name == name }
                                ?.total_marks?.let { totalMarks = fmtPlain(it) }
                        }
                    )
                } else {
                    P2TextField(stringResource(R.string.p2_subject_name), subjectName, { subjectName = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    P2TextField(
                        stringResource(R.string.p2_marks_obtained), marks,
                        { marks = filterDecimalInput(it) },
                        Modifier.weight(1f)
                    )
                    P2TextField(
                        stringResource(R.string.p2_total_marks), totalMarks,
                        { totalMarks = filterDecimalInput(it) },
                        Modifier.weight(1f)
                    )
                }
                P2TextField(stringResource(R.string.p2_remarks), remarks, { remarks = it })
                P2SaveButton(
                    text = if (editing == null) stringResource(R.string.p2_submit_marks) else stringResource(R.string.p2_update),
                    enabled = !state.isSaving && !isSelectedExamLocked
                ) {
                    viewModel.save(
                        editing?.id,
                        CreateExamResultRequest(
                            exam_id = examId ?: "",
                            student_id = studentId ?: "",
                            subject_name = subjectName.trim(),
                            marks_obtained = parseFlexibleDouble(marks) ?: -1.0,
                            total_marks = parseFlexibleDouble(totalMarks) ?: 0.0,
                            remarks = remarks.trim().ifBlank { null }
                        ),
                        onSaved = {
                            editing = null
                            marks = ""
                            remarks = ""
                            onMarksChanged()
                        }
                    )
                }
                if (editing != null) {
                    TextButton(onClick = { editing = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.p2_cancel_editing)) }
                }
            }
        }
        item { P2SectionTitle(stringResource(R.string.p2_entered_marks)) }
        if (!state.isLoading && state.error == null && state.results.isEmpty()) {
            p2Empty(AppStrings.get(R.string.p2_no_marks_entries))
        }
        items(state.results, key = { it.id }) { result ->
            val rowLocked = state.exams.firstOrNull { it.id == result.exam_id }?.isFrozen == true
            P2Card {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        result.displayStudentName, Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                    )
                    P2Pill("${fmtNum(result.marks_obtained)} / ${fmtNum(result.total_marks)}")
                }
                val sub = listOfNotNull(
                    result.displayExamTitle,
                    result.subject_name,
                    result.students?.rollText?.let { stringResource(R.string.p2_roll_value, bnDigits(it)) },
                    result.remarks
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (rowLocked) {
                    P2Pill(stringResource(R.string.teacher_exam_locked))
                } else {
                    TextButton(modifier = Modifier.heightIn(min = 48.dp), onClick = {
                        editing = result
                        examId = result.exam_id
                        studentId = result.student_id
                        subjectName = result.subject_name ?: ""
                        marks = fmtPlain(result.marks_obtained)
                        totalMarks = fmtPlain(result.total_marks)
                        remarks = result.remarks ?: ""
                    }) { Text(stringResource(R.string.p2_edit)) }
                }
            }
        }
    }
}

private fun fmtPlain(v: Double): String =
    if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()

// --------------------------------------------------------------------- noorani

private fun evaluationBn(status: String?): String = when (status?.trim()?.uppercase()) {
    "BEGINNER" -> AppStrings.get(R.string.p2_evaluation_beginner)
    "IN_PROGRESS", "PROGRESSING" -> AppStrings.get(R.string.p2_status_active)
    "READY_FOR_NAZERA", "READY_FOR_QURAN" -> AppStrings.get(R.string.p2_evaluation_ready_for_nazera)
    "COMPLETED", "EXCELLENT" -> AppStrings.get(R.string.p2_status_completed)
    else -> status ?: AppStrings.get(R.string.p2_evaluation_none)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NooraniProgressScreen(
    onBack: () -> Unit,
    viewModel: NooraniViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    val selectedId = state.selectedStudentId
    val progress = selectedId?.let { state.progressMap[it] }
    var currentTakhti by remember(selectedId, progress) {
        mutableStateOf(progress?.resolvedCurrentTakhtiId?.toString())
    }
    var evaluation by remember(selectedId, progress) {
        mutableStateOf(progress?.normalizedEvaluationStatus ?: "BEGINNER")
    }
    var notes by remember(selectedId, progress) {
        mutableStateOf(progress?.resolvedTeacherNotes ?: "")
    }
    var completed by remember(selectedId, progress) {
        mutableStateOf(progress?.resolvedCompletedTakhtis?.toSet() ?: emptySet())
    }
    var weaknesses by remember(selectedId, progress) {
        mutableStateOf(progress?.resolvedMakhrajWeaknesses?.toSet() ?: emptySet())
    }

    P2Frame(
        title = stringResource(R.string.p2_noorani_progress),
        onBack = onBack,
        isLoading = state.isLoading || state.isSaving,
        error = state.error,
        message = state.message,
        onRetry = { viewModel.load() }
    ) {
        item {
            P2Card {
                P2Dropdown(
                    stringResource(R.string.p2_student),
                    state.students.map { it.id to it.displayName },
                    selectedId,
                    { viewModel.selectStudent(it) }
                )
                if (selectedId != null && progress == null && !state.isLoading) {
                    Text(
                        stringResource(R.string.p2_noorani_not_recorded),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                progress?.let {
                    Text(
                        stringResource(
                            R.string.p2_noorani_current_takhti_fragment,
                            bnDigits((it.resolvedCurrentTakhtiId ?: 0).toString())
                        ) +
                            stringResource(
                                R.string.p2_noorani_completed_fragment,
                                bnDigits(it.resolvedCompletedTakhtis.size.toString())
                            ) +
                            evaluationBn(it.normalizedEvaluationStatus),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        if (selectedId != null) {
            item {
                P2Card {
                    P2SectionTitle(stringResource(R.string.p2_update_progress))
                    P2Dropdown(
                        stringResource(R.string.p2_current_takhti),
                        state.curriculum.takhtis.map {
                            it.id.toString() to
                                "${it.numberBangla ?: bnDigits(it.id.toString())}. ${it.title}"
                        },
                        currentTakhti,
                        { currentTakhti = it }
                    )
                    P2Dropdown(
                        stringResource(R.string.p2_evaluation),
                        NooraniStatusNormalizer.API_STATUSES.map { it to evaluationBn(it) },
                        evaluation, { evaluation = it }
                    )
                    Text(stringResource(R.string.p2_completed_takhtis_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.curriculum.takhtis.forEach { takhti ->
                            FilterChip(
                                modifier = Modifier.heightIn(min = 48.dp),
                                selected = takhti.id in completed,
                                onClick = {
                                    completed = if (takhti.id in completed)
                                        completed - takhti.id else completed + takhti.id
                                },
                                label = {
                                    Text(
                                        takhti.numberBangla ?: bnDigits(takhti.id.toString()),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                        }
                    }
                    Text(stringResource(R.string.p2_makhraj_weakness_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.curriculum.makharij.forEach { makhraj ->
                            FilterChip(
                                modifier = Modifier.heightIn(min = 48.dp),
                                selected = makhraj.id in weaknesses,
                                onClick = {
                                    weaknesses = if (makhraj.id in weaknesses)
                                        weaknesses - makhraj.id else weaknesses + makhraj.id
                                },
                                label = { Text(makhraj.name, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                    P2TextField(stringResource(R.string.p2_teacher_remarks), notes, { notes = it }, singleLine = false)
                    P2SaveButton(stringResource(R.string.p2_save), enabled = !state.isSaving) {
                        viewModel.save(
                            NooraniProgressRequest(
                                student_id = selectedId,
                                currentTakhtiId = parseFlexibleInt(currentTakhti),
                                completedTakhtis = completed.sorted(),
                                makhrajWeaknesses = weaknesses.sorted(),
                                evaluationStatus = NooraniStatusNormalizer.normalizeForApi(evaluation),
                                teacherNotes = notes.trim()
                            )
                        )
                    }
                }
            }
        }
        item { P2SectionTitle(stringResource(R.string.p2_takhti_list)) }
        if (!state.isLoading && state.error == null && state.curriculum.takhtis.isEmpty()) {
            p2Empty(AppStrings.get(R.string.p2_no_takhtis))
        }
        items(state.curriculum.takhtis, key = { it.id }) { takhti ->
            P2Card {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        "${takhti.numberBangla ?: bnDigits(takhti.id.toString())}. ${takhti.title}",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                    )
                    if (takhti.id in completed) P2Pill(stringResource(R.string.p2_status_completed))
                }
                takhti.arabicExample?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                }
                takhti.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { P2SectionTitle(stringResource(R.string.p2_makhraj_list)) }
        items(state.curriculum.makharij, key = { it.id }) { makhraj ->
            P2Card {
                Text(
                    makhraj.name,
                    style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface
                )
                val sub = listOfNotNull(
                    makhraj.lettersArabic,
                    makhraj.organ,
                    makhraj.description
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
