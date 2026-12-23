package com.qawmierp.apk.ui.p2

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.qawmierp.apk.core.network.dto.AssignmentDto
import com.qawmierp.apk.core.network.dto.AssignmentRequest
import com.qawmierp.apk.core.network.dto.CreateExamResultRequest
import com.qawmierp.apk.core.network.dto.ExamResultDto
import com.qawmierp.apk.core.network.dto.NooraniProgressRequest
import com.qawmierp.apk.core.network.dto.SyllabusDto
import com.qawmierp.apk.core.network.dto.SyllabusRequest
import com.qawmierp.apk.ui.portal.WebColors

private val assignmentTypes = listOf(
    "HOMEWORK" to "হোমওয়ার্ক",
    "TODAY_LESSON" to "আজকের পড়া",
    "TOMORROW_LESSON" to "আগামীকালের পড়া",
    "MEMORIZATION" to "হিফজ সবক ও মুখস্থ",
    "EXAM_REVISION" to "পরীক্ষার প্রস্তুতি ও রিভিশন",
    "KIDS_DIARY" to "ছোটদের দৈনিক ডায়েরি",
    "OTHER" to "অন্যান্য"
)

private fun statusBn(status: String?): String = when (status?.uppercase()) {
    "ACTIVE" -> "চলমান"
    "COMPLETED" -> "সম্পন্ন"
    "ARCHIVED" -> "সংরক্ষিত"
    "DRAFT" -> "খসড়া"
    else -> status ?: "-"
}

// --------------------------------------------------------------- assignments

@Composable
fun TeacherAssignmentsScreen(
    onBack: () -> Unit,
    viewModel: AssignmentsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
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
        title = "অ্যাসাইনমেন্ট",
        onBack = onBack,
        isLoading = state.isLoading || state.isSaving,
        error = state.error,
        message = state.message,
        notice = state.notice,
        onRetry = { viewModel.load() }
    ) {
        item {
            P2SaveButton(
                text = if (showForm) "ফর্ম বন্ধ করুন" else "নতুন অ্যাসাইনমেন্ট",
                enabled = true
            ) { if (showForm) showForm = false else openForm(null) }
        }
        if (showForm) {
            item {
                P2Card {
                    P2SectionTitle(
                        if (editing == null) "নতুন অ্যাসাইনমেন্ট" else "অ্যাসাইনমেন্ট সম্পাদনা"
                    )
                    P2TextField("শিরোনাম", title, { title = it })
                    P2TextField("বিবরণ", description, { description = it }, singleLine = false)
                    P2Dropdown("ধরন", assignmentTypes, type, { type = it })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = targetType == "CLASS",
                            onClick = { targetType = "CLASS" },
                            label = { Text("পুরো জামাত", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = targetType == "STUDENT",
                            onClick = { targetType = "STUDENT" },
                            label = { Text("একজন শিক্ষার্থী", fontSize = 11.sp) }
                        )
                    }
                    P2Dropdown(
                        "জামাত",
                        state.classes.map { it.id to it.name },
                        classId,
                        { classId = it; studentId = null }
                    )
                    if (targetType == "STUDENT") {
                        P2Dropdown(
                            "শিক্ষার্থী",
                            state.students
                                .filter { classId == null || it.class_id == classId }
                                .map { it.id to it.displayName },
                            studentId,
                            { studentId = it }
                        )
                    }
                    if (state.subjectNames.isNotEmpty()) {
                        P2Dropdown(
                            "বিষয়",
                            state.subjectNames.map { it to it },
                            subjectName.ifBlank { null },
                            { subjectName = it }
                        )
                    } else {
                        P2TextField("বিষয়", subjectName, { subjectName = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        P2DateField("শুরুর তারিখ", assignedDate, { assignedDate = it }, Modifier.weight(1f))
                        P2DateField("জমার তারিখ", dueDate, { dueDate = it }, Modifier.weight(1f))
                    }
                    P2Dropdown(
                        "অবস্থা",
                        listOf("ACTIVE", "COMPLETED", "ARCHIVED").map { it to statusBn(it) },
                        status, { status = it }
                    )
                    P2SaveButton(
                        text = if (editing == null) "তৈরি করুন" else "হালনাগাদ করুন",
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
        item { P2SectionTitle("অ্যাসাইনমেন্ট তালিকা") }
        if (!state.isLoading && state.error == null && state.items.isEmpty()) {
            p2Empty("কোনো অ্যাসাইনমেন্ট নেই।")
        }
        items(state.items, key = { it.id }) { item ->
            P2Card {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        item.title, Modifier.weight(1f),
                        fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WebColors.Slate900
                    )
                    P2Pill(statusBn(item.status))
                }
                val sub = listOfNotNull(
                    item.type_bangla,
                    item.class_name,
                    item.subject_name,
                    item.student_name,
                    item.due_date?.let { "জমা: ${bnDigits(it)}" }
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, fontSize = 11.sp, color = WebColors.Slate500)
                item.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, fontSize = 12.sp, color = WebColors.Slate800)
                }
                TextButton(onClick = { openForm(item) }) { Text("সম্পাদনা করুন") }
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
    val state by viewModel.state.collectAsState()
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
        title = "সিলেবাস",
        onBack = onBack,
        isLoading = state.isLoading || state.isSaving,
        error = state.error,
        message = state.message,
        onRetry = { viewModel.load() }
    ) {
        item {
            P2SaveButton(
                text = if (showForm) "ফর্ম বন্ধ করুন" else "নতুন সিলেবাস",
                enabled = true
            ) { if (showForm) showForm = false else openForm(null) }
        }
        if (showForm) {
            item {
                P2Card {
                    P2SectionTitle(if (editing == null) "নতুন সিলেবাস" else "সিলেবাস সম্পাদনা")
                    P2TextField("শিরোনাম", title, { title = it })
                    P2TextField("কিতাব / বইয়ের নাম", bookName, { bookName = it })
                    P2Dropdown(
                        "জামাত",
                        state.classes.map { it.id to it.name },
                        classId, { classId = it }
                    )
                    P2Dropdown(
                        "বিষয়",
                        state.subjects.map { it.id to it.name },
                        subjectId, { subjectId = it }
                    )
                    P2TextField("মোট পৃষ্ঠা", totalPages, { totalPages = it.filter { c -> c.isDigit() } })
                    P2TextField("বিবরণ", description, { description = it }, singleLine = false)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        P2DateField("শুরুর তারিখ", startDate, { startDate = it }, Modifier.weight(1f))
                        P2DateField("শেষের তারিখ", endDate, { endDate = it }, Modifier.weight(1f))
                    }
                    P2Dropdown(
                        "অবস্থা",
                        listOf("ACTIVE", "COMPLETED", "ARCHIVED", "DRAFT").map { it to statusBn(it) },
                        status, { status = it }
                    )
                    P2SaveButton(
                        text = if (editing == null) "তৈরি করুন" else "হালনাগাদ করুন",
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
                                total_pages = totalPages.toIntOrNull(),
                                description = description.trim().ifBlank { null }
                            )
                        )
                    }
                }
            }
        }
        item { P2SectionTitle("সিলেবাস তালিকা") }
        if (!state.isLoading && state.error == null && state.items.isEmpty()) {
            p2Empty("কোনো সিলেবাস নেই।")
        }
        items(state.items, key = { it.id }) { item ->
            P2Card {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        item.displayTitle, Modifier.weight(1f),
                        fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WebColors.Slate900
                    )
                    P2Pill(statusBn(item.status))
                }
                val sub = listOfNotNull(
                    item.book_name,
                    item.class_name,
                    item.subject_name,
                    item.total_pages?.let { "পৃষ্ঠা: ${bnDigits(it.toString())}" },
                    if (item.chapters.isNotEmpty())
                        "অধ্যায়: ${bnDigits(item.chapters.size.toString())}" else null
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, fontSize = 11.sp, color = WebColors.Slate500)
                item.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, fontSize = 12.sp, color = WebColors.Slate800)
                }
                TextButton(onClick = { openForm(item) }) { Text("সম্পাদনা করুন") }
            }
        }
    }
}

// ---------------------------------------------------------------------- marks

@Composable
fun TeacherMarksScreen(
    onBack: () -> Unit,
    viewModel: MarksViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var editing by remember { mutableStateOf<ExamResultDto?>(null) }
    var examId by remember { mutableStateOf<String?>(null) }
    var studentId by remember { mutableStateOf<String?>(null) }
    var subjectName by remember { mutableStateOf("") }
    var marks by remember { mutableStateOf("") }
    var totalMarks by remember { mutableStateOf("100") }
    var remarks by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.load() }

    // Subjects configured for the chosen exam (and the student's class when known).
    val studentClassId = state.students.firstOrNull { it.id == studentId }?.class_id
    val subjectOptions = state.examSubjects
        .filter { examId == null || it.exam_id == null || it.exam_id == examId }
        .filter { studentClassId == null || it.class_id == null || it.class_id == studentClassId }
        .distinctBy { it.subject_name }

    P2Frame(
        title = "নম্বর এন্ট্রি",
        onBack = onBack,
        isLoading = state.isLoading || state.isSaving,
        error = state.error,
        message = state.message,
        notice = state.notice,
        onRetry = { viewModel.load() }
    ) {
        item {
            P2Card {
                P2SectionTitle(if (editing == null) "নতুন নম্বর এন্ট্রি" else "নম্বর সম্পাদনা")
                P2Dropdown(
                    "পরীক্ষা",
                    state.exams.map { it.id to it.displayName },
                    examId, { examId = it }
                )
                P2Dropdown(
                    "শিক্ষার্থী",
                    state.students.map { it.id to it.displayName },
                    studentId, { studentId = it }
                )
                if (subjectOptions.isNotEmpty()) {
                    P2Dropdown(
                        "বিষয়",
                        subjectOptions.map { it.subject_name to it.subject_name },
                        subjectName.ifBlank { null },
                        { name ->
                            subjectName = name
                            subjectOptions.firstOrNull { it.subject_name == name }
                                ?.total_marks?.let { totalMarks = fmtPlain(it) }
                        }
                    )
                } else {
                    P2TextField("বিষয়ের নাম", subjectName, { subjectName = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    P2TextField(
                        "প্রাপ্ত নম্বর", marks,
                        { marks = it.filter { c -> c.isDigit() || c == '.' } },
                        Modifier.weight(1f)
                    )
                    P2TextField(
                        "মোট নম্বর", totalMarks,
                        { totalMarks = it.filter { c -> c.isDigit() || c == '.' } },
                        Modifier.weight(1f)
                    )
                }
                P2TextField("মন্তব্য", remarks, { remarks = it })
                P2SaveButton(
                    text = if (editing == null) "নম্বর জমা দিন" else "হালনাগাদ করুন",
                    enabled = !state.isSaving
                ) {
                    viewModel.save(
                        editing?.id,
                        CreateExamResultRequest(
                            exam_id = examId ?: "",
                            student_id = studentId ?: "",
                            subject_name = subjectName.trim(),
                            marks_obtained = marks.toDoubleOrNull() ?: -1.0,
                            total_marks = totalMarks.toDoubleOrNull() ?: 0.0,
                            remarks = remarks.trim().ifBlank { null }
                        )
                    )
                }
                if (editing != null) {
                    TextButton(onClick = { editing = null }) { Text("সম্পাদনা বাতিল করুন") }
                }
            }
        }
        item { P2SectionTitle("এন্ট্রি করা নম্বর") }
        if (!state.isLoading && state.error == null && state.results.isEmpty()) {
            p2Empty("কোনো নম্বর এন্ট্রি নেই।")
        }
        items(state.results, key = { it.id }) { result ->
            P2Card {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        result.displayStudentName, Modifier.weight(1f),
                        fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WebColors.Slate900
                    )
                    P2Pill("${fmtNum(result.marks_obtained)} / ${fmtNum(result.total_marks)}")
                }
                val sub = listOfNotNull(
                    result.displayExamTitle,
                    result.subject_name,
                    result.students?.rollText?.let { "রোল: ${bnDigits(it)}" },
                    result.remarks
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, fontSize = 11.sp, color = WebColors.Slate500)
                TextButton(onClick = {
                    editing = result
                    examId = result.exam_id
                    studentId = result.student_id
                    subjectName = result.subject_name ?: ""
                    marks = fmtPlain(result.marks_obtained)
                    totalMarks = fmtPlain(result.total_marks)
                    remarks = result.remarks ?: ""
                }) { Text("সম্পাদনা করুন") }
            }
        }
    }
}

private fun fmtPlain(v: Double): String =
    if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()

// --------------------------------------------------------------------- noorani

private fun evaluationBn(status: String?): String = when (status?.uppercase()) {
    "BEGINNER" -> "শুরু পর্যায়"
    "IN_PROGRESS" -> "চলমান"
    "READY_FOR_NAZERA" -> "নাজেরার জন্য প্রস্তুত"
    "COMPLETED" -> "সম্পন্ন"
    else -> status ?: "মূল্যায়ন হয়নি"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NooraniProgressScreen(
    onBack: () -> Unit,
    viewModel: NooraniViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.load() }

    val selectedId = state.selectedStudentId
    val progress = selectedId?.let { state.progressMap[it] }
    var currentTakhti by remember(selectedId, progress?.currentTakhtiId) {
        mutableStateOf(progress?.currentTakhtiId?.toString())
    }
    var evaluation by remember(selectedId, progress?.evaluationStatus) {
        mutableStateOf(progress?.evaluationStatus ?: "BEGINNER")
    }
    var notes by remember(selectedId, progress?.teacherNotes) {
        mutableStateOf(progress?.teacherNotes ?: "")
    }
    var completed by remember(selectedId, progress?.completedTakhtis) {
        mutableStateOf(progress?.completedTakhtis?.toSet() ?: emptySet())
    }
    var weaknesses by remember(selectedId, progress?.makhrajWeaknesses) {
        mutableStateOf(progress?.makhrajWeaknesses?.toSet() ?: emptySet())
    }

    P2Frame(
        title = "নূরানী অগ্রগতি",
        onBack = onBack,
        isLoading = state.isLoading || state.isSaving,
        error = state.error,
        message = state.message,
        onRetry = { viewModel.load() }
    ) {
        item {
            P2Card {
                P2Dropdown(
                    "শিক্ষার্থী",
                    state.students.map { it.id to it.displayName },
                    selectedId,
                    { viewModel.selectStudent(it) }
                )
                if (selectedId != null && progress == null && !state.isLoading) {
                    Text(
                        "এই শিক্ষার্থীর নূরানী অগ্রগতি এখনো রেকর্ড হয়নি।",
                        fontSize = 12.sp, color = WebColors.Slate500
                    )
                }
                progress?.let {
                    Text(
                        "বর্তমান তখতি: ${bnDigits((it.currentTakhtiId ?: 0).toString())} • " +
                            "সম্পন্ন: ${bnDigits(it.completedTakhtis.size.toString())}টি • " +
                            evaluationBn(it.evaluationStatus),
                        fontSize = 12.sp, color = WebColors.Slate800
                    )
                }
            }
        }
        if (selectedId != null) {
            item {
                P2Card {
                    P2SectionTitle("অগ্রগতি হালনাগাদ")
                    P2Dropdown(
                        "বর্তমান তখতি",
                        state.curriculum.takhtis.map {
                            it.id.toString() to
                                "${it.numberBangla ?: bnDigits(it.id.toString())}. ${it.title}"
                        },
                        currentTakhti,
                        { currentTakhti = it }
                    )
                    P2Dropdown(
                        "মূল্যায়ন",
                        listOf("BEGINNER", "IN_PROGRESS", "READY_FOR_NAZERA", "COMPLETED")
                            .map { it to evaluationBn(it) },
                        evaluation, { evaluation = it }
                    )
                    Text("সম্পন্ন তখতি (ছুঁয়ে বেছে নিন)", fontSize = 12.sp, color = WebColors.Slate500)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.curriculum.takhtis.forEach { takhti ->
                            FilterChip(
                                selected = takhti.id in completed,
                                onClick = {
                                    completed = if (takhti.id in completed)
                                        completed - takhti.id else completed + takhti.id
                                },
                                label = {
                                    Text(
                                        takhti.numberBangla ?: bnDigits(takhti.id.toString()),
                                        fontSize = 11.sp
                                    )
                                }
                            )
                        }
                    }
                    Text("মাখরাজ দুর্বলতা (ছুঁয়ে বেছে নিন)", fontSize = 12.sp, color = WebColors.Slate500)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.curriculum.makharij.forEach { makhraj ->
                            FilterChip(
                                selected = makhraj.id in weaknesses,
                                onClick = {
                                    weaknesses = if (makhraj.id in weaknesses)
                                        weaknesses - makhraj.id else weaknesses + makhraj.id
                                },
                                label = { Text(makhraj.name, fontSize = 11.sp) }
                            )
                        }
                    }
                    P2TextField("শিক্ষকের মন্তব্য", notes, { notes = it }, singleLine = false)
                    P2SaveButton("সংরক্ষণ করুন", enabled = !state.isSaving) {
                        viewModel.save(
                            NooraniProgressRequest(
                                student_id = selectedId,
                                currentTakhtiId = currentTakhti?.toIntOrNull(),
                                completedTakhtis = completed.sorted(),
                                makhrajWeaknesses = weaknesses.sorted(),
                                evaluationStatus = evaluation,
                                teacherNotes = notes.trim()
                            )
                        )
                    }
                }
            }
        }
        item { P2SectionTitle("তখতি তালিকা") }
        if (!state.isLoading && state.error == null && state.curriculum.takhtis.isEmpty()) {
            p2Empty("কোনো তখতি পাওয়া যায়নি।")
        }
        items(state.curriculum.takhtis, key = { it.id }) { takhti ->
            P2Card {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        "${takhti.numberBangla ?: bnDigits(takhti.id.toString())}. ${takhti.title}",
                        Modifier.weight(1f),
                        fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WebColors.Slate900
                    )
                    if (takhti.id in completed) P2Pill("সম্পন্ন")
                }
                takhti.arabicExample?.takeIf { it.isNotBlank() }?.let {
                    Text(it, fontSize = 14.sp, color = WebColors.Slate800)
                }
                takhti.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, fontSize = 11.sp, color = WebColors.Slate500)
                }
            }
        }
        item { P2SectionTitle("মাখরাজ তালিকা") }
        items(state.curriculum.makharij, key = { it.id }) { makhraj ->
            P2Card {
                Text(
                    makhraj.name,
                    fontWeight = FontWeight.Bold, fontSize = 13.sp, color = WebColors.Slate900
                )
                val sub = listOfNotNull(
                    makhraj.lettersArabic,
                    makhraj.organ,
                    makhraj.description
                ).joinToString(" • ")
                if (sub.isNotBlank()) Text(sub, fontSize = 11.sp, color = WebColors.Slate500)
            }
        }
    }
}
