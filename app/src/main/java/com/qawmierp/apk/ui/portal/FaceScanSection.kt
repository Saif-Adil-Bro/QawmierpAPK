package com.qawmierp.apk.ui.portal

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import com.qawmierp.apk.R
import com.qawmierp.apk.core.face.FaceEnrollmentRepository
import com.qawmierp.apk.core.face.FaceExtraction
import com.qawmierp.apk.core.face.FaceMatcher
import com.qawmierp.apk.core.face.FaceReject
import com.qawmierp.apk.core.face.FaceTemplate
import com.qawmierp.apk.core.face.OnDeviceFaceEngine
import com.qawmierp.apk.core.face.ConsecutiveMatchTracker
import com.qawmierp.apk.core.face.TeacherRosterSource
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.AttendanceDto
import com.qawmierp.apk.core.network.dto.BulkAttendanceRecordDto
import com.qawmierp.apk.core.network.dto.BulkAttendanceRequest
import com.qawmierp.apk.core.network.dto.ScanAttendanceRequest
import com.qawmierp.apk.core.network.dto.StudentDto
import com.qawmierp.apk.core.network.safeApiCall
import com.qawmierp.apk.core.storage.AttendanceSyncWorker
import com.qawmierp.apk.core.storage.PendingAttendanceDao
import com.qawmierp.apk.core.storage.PendingAttendanceEntity
import com.qawmierp.apk.core.storage.QueuePolicy
import com.qawmierp.apk.ui.components.PersonAvatar
import com.qawmierp.apk.ui.components.QawmiBadge
import com.qawmierp.apk.ui.components.QawmiCard
import com.qawmierp.apk.ui.components.QawmiIconTile
import com.qawmierp.apk.ui.components.QawmiPrimaryButton
import com.qawmierp.apk.ui.components.QawmiSecondaryButton
import com.qawmierp.apk.ui.components.QawmiSectionHeader
import com.qawmierp.apk.ui.components.QawmiTint
import com.qawmierp.apk.ui.theme.QawmiPalette
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

enum class FaceHint { IDLE, NO_FACE, MULTIPLE, TOO_SMALL, POSE, NO_LANDMARKS, UNKNOWN, MATCHING, NO_TEMPLATES, ENGINE_ERROR }

fun FaceReject.toHint(): FaceHint = when (this) {
    FaceReject.NO_FACE -> FaceHint.NO_FACE
    FaceReject.MULTIPLE_FACES -> FaceHint.MULTIPLE
    FaceReject.TOO_SMALL -> FaceHint.TOO_SMALL
    FaceReject.POSE -> FaceHint.POSE
    FaceReject.NO_LANDMARKS -> FaceHint.NO_LANDMARKS
    FaceReject.ENGINE_ERROR -> FaceHint.ENGINE_ERROR
}

@Composable
fun faceHintText(hint: FaceHint, detail: String?): String = when (hint) {
    // AppStrings (not stringResource): the enroll bottom sheet is a dialog
    // whose context follows the system locale, so stringResource showed
    // English hints inside an otherwise Bangla sheet.
    FaceHint.IDLE -> AppStrings.get(R.string.teacher_face_hint_idle)
    FaceHint.NO_FACE -> AppStrings.get(R.string.teacher_face_hint_no_face)
    FaceHint.MULTIPLE -> AppStrings.get(R.string.teacher_face_hint_multiple)
    FaceHint.TOO_SMALL -> AppStrings.get(R.string.teacher_face_hint_too_small)
    FaceHint.POSE -> AppStrings.get(R.string.teacher_face_hint_pose)
    FaceHint.NO_LANDMARKS -> AppStrings.get(R.string.teacher_face_hint_no_landmarks)
    FaceHint.UNKNOWN -> AppStrings.get(R.string.teacher_face_hint_unknown)
    FaceHint.MATCHING -> AppStrings.get(R.string.teacher_face_hint_matching, detail.orEmpty())
    FaceHint.NO_TEMPLATES -> AppStrings.get(R.string.teacher_face_hint_no_templates)
    FaceHint.ENGINE_ERROR -> AppStrings.get(R.string.teacher_face_hint_engine_error)
}

data class FaceScanResultUi(
    val id: String,
    val studentName: String,
    val className: String?,
    val rollNumber: String?,
    val photoUrl: String?,
    val status: String,
    val alreadyMarked: Boolean,
    val offlineQueued: Boolean,
    val confidencePct: Int,
    val scannedAt: String
)

data class FaceScanUiState(
    val students: List<StudentDto> = emptyList(),
    val enrolledCount: Int = 0,
    val loading: Boolean = true,
    val syncing: Boolean = false,
    val syncMessage: String? = null,
    val hint: FaceHint = FaceHint.IDLE,
    val hintDetail: String? = null,
    val liveBestName: String? = null,
    val liveBestScorePct: Int? = null,
    val liveRunnerUpName: String? = null,
    val liveRunnerUpScorePct: Int? = null,
    val isSubmitting: Boolean = false,
    val lastResult: FaceScanResultUi? = null,
    val error: String? = null,
    val history: List<FaceScanResultUi> = emptyList(),
    val markedTick: Int = 0,
    val availableClasses: List<String> = emptyList(),
    val selectedClass: String? = null,
    val todayMarkedCount: Int = 0
)

@HiltViewModel
class FaceScanViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val apiService: QawmiApiService,
    private val json: Json,
    private val faceRepo: FaceEnrollmentRepository,
    private val engine: OnDeviceFaceEngine,
    private val roster: TeacherRosterSource,
    private val pendingAttendanceDao: PendingAttendanceDao
) : ViewModel() {

    private val _state = MutableStateFlow(FaceScanUiState())
    val state: StateFlow<FaceScanUiState> = _state.asStateFlow()

    @Volatile private var templates: List<FaceTemplate> = emptyList()
    @Volatile private var ownIds: Set<String> = emptySet()
    @Volatile private var todayMarked: Set<String> = emptySet()
    private val tracker = ConsecutiveMatchTracker()
    private val busy = AtomicBoolean(false)
    private var lastFrameAt = 0L
    private val today: String get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    init {
        // Live Room sync: enrollment done on the enroll screen is picked up
        // immediately on return, with no manual reload.
        viewModelScope.launch {
            faceRepo.enrolledFlow().collect { entities ->
                templates = entities
                    .filter { it.engineVersion == engine.engineVersion }
                    .mapNotNull { e ->
                        com.qawmierp.apk.core.face.FaceEmbeddingCodec.decode(e.vectorJson)
                            ?.let { FaceTemplate(e.studentId, it, e.engineVersion) }
                    }
                updateCounts()
            }
        }
        viewModelScope.launch {
            roster.cached()?.let { applyRoster(it.students, it.attendance) }
            refreshTemplates()
            val fresh = roster.fresh()
            if (fresh != null) {
                applyRoster(fresh.students, fresh.attendance)
                _state.update { it.copy(loading = false) }
                syncPhotos()
            } else {
                _state.update { it.copy(loading = false) }
            }
        }
    }

    private fun applyRoster(students: List<StudentDto>, attendance: List<AttendanceDto>) {
        ownIds = students.map { it.id }.filter { it.isNotBlank() }.toSet()
        val t = today
        todayMarked = attendance.filter { it.date.startsWith(t) && it.student_id in ownIds }
            .map { it.student_id }.toSet()
        val classes = students.mapNotNull { it.displayClassName?.trim()?.takeIf { c -> c.isNotEmpty() } }
            .distinct().sorted()
        _state.update {
            it.copy(
                students = students,
                availableClasses = classes,
                selectedClass = it.selectedClass?.takeIf { c -> c in classes }
            )
        }
        updateCounts()
    }

    /** Own-class ids narrowed to the selected jamat (isolation preserved). */
    private fun scopedOwnIds(): Set<String> {
        val selected = _state.value.selectedClass ?: return ownIds
        return _state.value.students
            .filter { it.displayClassName?.trim() == selected }
            .map { it.id }.filter { it.isNotBlank() }.toSet()
    }

    private fun updateCounts() {
        val scoped = scopedOwnIds()
        val enrolled = templates.map { it.studentId }.toSet()
        _state.update {
            it.copy(
                enrolledCount = scoped.count { id -> id in enrolled },
                todayMarkedCount = scoped.count { id -> id in todayMarked }
            )
        }
    }

    fun selectClass(className: String?) {
        _state.update { it.copy(selectedClass = className) }
        tracker.reset()
        updateCounts()
    }

    private suspend fun refreshTemplates() {
        templates = faceRepo.templates()
        updateCounts()
        tracker.reset()
    }

    fun syncPhotos() {
        if (_state.value.syncing) return
        viewModelScope.launch {
            _state.update { it.copy(syncing = true, syncMessage = null) }
            val s = faceRepo.syncFromProfilePhotos(_state.value.students)
            refreshTemplates()
            _state.update {
                it.copy(
                    syncing = false,
                    syncMessage = AppStrings.get(
                        R.string.teacher_face_sync_result,
                        s.newlyEnrolled, s.alreadyEnrolled, s.noFace, s.downloadFailed, s.noPhoto
                    )
                )
            }
        }
    }

    fun reloadTemplates() {
        viewModelScope.launch { refreshTemplates() }
    }

    fun clearError() = _state.update { it.copy(error = null) }

    /** Analyzer thread entry: cheap gate, heavy work on Default. Owns [bmp]. */
    fun onFrame(bmp: Bitmap) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastFrameAt < FRAME_GAP_MS || _state.value.isSubmitting || !busy.compareAndSet(false, true)) {
            bmp.recycle()
            return
        }
        lastFrameAt = now
        viewModelScope.launch(Dispatchers.Default) {
            try {
                process(bmp)
            } finally {
                bmp.recycle()
                busy.set(false)
            }
        }
    }

    private suspend fun process(bmp: Bitmap) {
        val tpl = templates
        if (tpl.isEmpty()) {
            setHint(FaceHint.NO_TEMPLATES)
            return
        }
        val now = SystemClock.elapsedRealtime()
        when (val r = engine.extract(bmp, strictPose = true)) {
            is FaceExtraction.Rejected -> {
                tracker.onFrame(null, now)
                setHint(r.reason.toHint())
            }
            is FaceExtraction.Ok -> {
                val ranking = FaceMatcher.rank(
                    probe = r.embedding,
                    engineVersion = engine.engineVersion,
                    templates = tpl,
                    ownStudentIds = scopedOwnIds()
                )
                if (ranking == null) {
                    tracker.onFrame(null, now)
                    setHint(FaceHint.NO_TEMPLATES)
                    return
                }
                val studentsById = _state.value.students.associateBy { it.id }
                val bestStudent = studentsById[ranking.bestStudentId]
                val runnerUpStudent = ranking.runnerUpStudentId?.let { studentsById[it] }
                val match = ranking.acceptedMatch()
                if (match == null) {
                    tracker.onFrame(null, now)
                    setHint(
                        hint = FaceHint.UNKNOWN,
                        liveBestName = bestStudent?.displayName ?: ranking.bestStudentId,
                        liveBestScorePct = scorePct(ranking.bestScore),
                        liveRunnerUpName = runnerUpStudent?.displayName ?: ranking.runnerUpStudentId,
                        liveRunnerUpScorePct = ranking.runnerUpStudentId?.let { scorePct(ranking.runnerUpScore) }
                    )
                    return
                }
                setHint(
                    hint = FaceHint.MATCHING,
                    detail = bestStudent?.displayName,
                    liveBestName = bestStudent?.displayName ?: ranking.bestStudentId,
                    liveBestScorePct = scorePct(ranking.bestScore),
                    liveRunnerUpName = runnerUpStudent?.displayName ?: ranking.runnerUpStudentId,
                    liveRunnerUpScorePct = ranking.runnerUpStudentId?.let { scorePct(ranking.runnerUpScore) }
                )
                val confirmed = tracker.onFrame(match.studentId, now)
                if (confirmed != null && bestStudent != null) submit(bestStudent, match.score)
            }
        }
    }

    private fun setHint(
        hint: FaceHint,
        detail: String? = null,
        liveBestName: String? = null,
        liveBestScorePct: Int? = null,
        liveRunnerUpName: String? = null,
        liveRunnerUpScorePct: Int? = null
    ) = _state.update {
        it.copy(
            hint = hint,
            hintDetail = detail,
            liveBestName = liveBestName,
            liveBestScorePct = liveBestScorePct,
            liveRunnerUpName = liveRunnerUpName,
            liveRunnerUpScorePct = liveRunnerUpScorePct
        )
    }

    private fun scorePct(score: Float): Int = kotlin.math.round(score * 100f).toInt()

    private suspend fun submit(student: StudentDto, score: Float) {
        _state.update { it.copy(isSubmitting = true, error = null) }
        val pct = (score * 100).toInt().coerceIn(0, 100)
        val nowTime = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
        when (val res = safeApiCall(json) {
            apiService.scanTeacherAttendance(ScanAttendanceRequest.forFace(student.id, score.toDouble()))
        }) {
            is ApiResult.Success -> {
                val d = res.data
                val sv = d.student
                val item = FaceScanResultUi(
                    id = "${student.id}_${System.currentTimeMillis()}",
                    studentName = sv?.full_name?.takeIf { it.isNotBlank() } ?: student.displayName,
                    className = sv?.class_name ?: student.displayClassName,
                    rollNumber = sv?.roll_number ?: student.roll_number,
                    photoUrl = sv?.photo_url ?: student.photo_url,
                    status = d.status,
                    alreadyMarked = d.already_marked,
                    offlineQueued = false,
                    confidencePct = pct,
                    scannedAt = nowTime
                )
                if (!d.already_marked) todayMarked = todayMarked + student.id
                updateCounts()
                _state.update {
                    it.copy(
                        isSubmitting = false, lastResult = item, error = null,
                        history = (listOf(item) + it.history).take(20),
                        markedTick = if (d.already_marked) it.markedTick else it.markedTick + 1
                    )
                }
            }
            is ApiResult.Error -> {
                if (QueuePolicy.shouldQueue(res.isNetworkError)) {
                    val already = student.id in todayMarked
                    if (!already) {
                        val req = BulkAttendanceRequest(
                            today,
                            listOf(BulkAttendanceRecordDto(student.id, "Present", "Face scan (offline)"))
                        )
                        pendingAttendanceDao.insert(
                            PendingAttendanceEntity(date = today, payloadJson = json.encodeToString(req))
                        )
                        enqueueSync()
                        todayMarked = todayMarked + student.id
                        updateCounts()
                    }
                    val item = FaceScanResultUi(
                        id = "${student.id}_${System.currentTimeMillis()}",
                        studentName = student.displayName,
                        className = student.displayClassName,
                        rollNumber = student.roll_number,
                        photoUrl = student.photo_url,
                        status = "Present",
                        alreadyMarked = already,
                        offlineQueued = !already,
                        confidencePct = pct,
                        scannedAt = nowTime
                    )
                    _state.update {
                        it.copy(
                            isSubmitting = false, lastResult = item, error = null,
                            history = (listOf(item) + it.history).take(20),
                            markedTick = if (already) it.markedTick else it.markedTick + 1
                        )
                    }
                } else {
                    // Server rejection (scope / inactive / already handled): show it, never queue.
                    _state.update { it.copy(isSubmitting = false, lastResult = null, error = res.message) }
                }
            }
        }
    }

    private fun enqueueSync() {
        val req = OneTimeWorkRequest.Builder(AttendanceSyncWorker::class.java)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(appContext)
            .enqueueUniqueWork("sync_attendance", ExistingWorkPolicy.APPEND_OR_REPLACE, req)
    }

    private companion object {
        const val FRAME_GAP_MS = 350L
    }
}

@Composable
private fun faceStatusLabel(status: String): String = when (status.trim().lowercase()) {
    "present" -> stringResource(R.string.misc_present)
    "absent" -> stringResource(R.string.misc_absent)
    "late" -> stringResource(R.string.misc_late)
    "leave" -> stringResource(R.string.misc_leave)
    else -> status
}

/** Face-scan half of the scan-hajira screen (QR half stays untouched). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FaceScanSection(
    hasCameraPermission: Boolean,
    onRequestPermission: () -> Unit,
    onAttendanceMarked: () -> Unit,
    onOpenEnroll: () -> Unit,
    paused: Boolean = false,
    torchEnabled: Boolean = false,
    onFlashAvailable: (Boolean) -> Unit = {},
    viewModel: FaceScanViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var useFront by remember { mutableStateOf(false) }
    var cameraFailed by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    var bannerResult by remember { mutableStateOf<FaceScanResultUi?>(null) }
    var lastMarkedAt by remember { mutableLongStateOf(0L) }

    LaunchedEffect(state.markedTick) {
        if (state.markedTick > 0) {
            onAttendanceMarked()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            runCatching {
                ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
                    .startTone(ToneGenerator.TONE_PROP_ACK, 150)
            }
            bannerResult = state.lastResult
            lastMarkedAt = SystemClock.elapsedRealtime()
            delay(2_500L)
            bannerResult = null
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        QawmiCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QawmiIconTile(Icons.Default.Face, QawmiTint.Emerald)
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(
                            R.string.teacher_face_enrolled_count,
                            state.enrolledCount.toString(),
                            state.students.count {
                                state.selectedClass == null ||
                                    it.displayClassName?.trim() == state.selectedClass
                            }.toString()
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        stringResource(R.string.teacher_face_enroll_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (state.loading || state.syncing) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.syncMessage?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QawmiSecondaryButton(
                    text = stringResource(R.string.teacher_face_sync_photos),
                    onClick = { viewModel.syncPhotos() }
                )
                QawmiPrimaryButton(
                    text = stringResource(R.string.teacher_face_enroll_open),
                    onClick = onOpenEnroll,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.availableClasses.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.selectedClass == null,
                    onClick = { viewModel.selectClass(null) },
                    label = { Text(stringResource(R.string.teacher_face_all_classes)) }
                )
                state.availableClasses.forEach { className ->
                    FilterChip(
                        selected = state.selectedClass == className,
                        onClick = { viewModel.selectClass(className) },
                        label = { Text(className) }
                    )
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Text(
                stringResource(
                    R.string.teacher_face_today_progress,
                    state.todayMarkedCount.toString(),
                    state.students.count {
                        state.selectedClass == null ||
                            it.displayClassName?.trim() == state.selectedClass
                    }.toString()
                ),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        if (hasCameraPermission) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF0B1410),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().height(320.dp)
            ) {
                Box(Modifier.fillMaxSize()) {
                    FaceCameraView(
                        useFront = useFront,
                        paused = paused || state.isSubmitting,
                        modifier = Modifier.fillMaxSize(),
                        torchEnabled = torchEnabled,
                        onFlashAvailable = onFlashAvailable,
                        onFrame = viewModel::onFrame,
                        onCameraError = { cameraFailed = true }
                    )
                    val recentMatch = bannerResult != null &&
                        SystemClock.elapsedRealtime() - lastMarkedAt < 2_000L
                    val ovalColor = when {
                        recentMatch -> QawmiPalette.Brand400
                        state.hint == FaceHint.MATCHING -> Color(0xFF22D3EE)
                        state.hint in listOf(
                            FaceHint.TOO_SMALL, FaceHint.POSE, FaceHint.MULTIPLE,
                            FaceHint.NO_LANDMARKS, FaceHint.UNKNOWN, FaceHint.ENGINE_ERROR
                        ) -> Color(0xFFFBBF24)
                        else -> Color.White.copy(alpha = 0.65f)
                    }
                    Canvas(Modifier.fillMaxSize()) {
                        val w = size.width * 0.56f
                        val h = size.height * 0.72f
                        drawRoundRect(
                            color = ovalColor,
                            topLeft = Offset((size.width - w) / 2f, (size.height - h) / 2f - 8.dp.toPx()),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(w / 2f, w / 2f),
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                    IconButton(
                        onClick = { useFront = !useFront },
                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)
                    ) {
                        Icon(
                            Icons.Default.FlipCameraAndroid,
                            contentDescription = stringResource(R.string.teacher_face_flip_camera),
                            tint = Color.White
                        )
                    }
                    bannerResult?.let { r ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.Black.copy(alpha = 0.72f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 84.dp, start = 16.dp, end = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PersonAvatar(name = r.studentName, photoUrl = r.photoUrl, size = 40.dp)
                                Text(
                                    r.studentName,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                QawmiBadge(
                                    text = faceStatusLabel(r.status),
                                    tint = if (r.alreadyMarked || r.offlineQueued) QawmiTint.Amber
                                    else QawmiTint.Emerald
                                )
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (cameraFailed) stringResource(R.string.teacher_scan_camera_unavailable)
                            else faceHintText(state.hint, state.hintDetail),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (!cameraFailed && state.liveBestName != null && state.liveBestScorePct != null) {
                            Text(
                                text = stringResource(
                                    R.string.teacher_face_live_best,
                                    state.liveBestName!!,
                                    state.liveBestScorePct!!.toString()
                                ),
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (!cameraFailed && state.liveRunnerUpName != null && state.liveRunnerUpScorePct != null) {
                            Text(
                                text = stringResource(
                                    R.string.teacher_face_live_runner_up,
                                    state.liveRunnerUpName!!,
                                    state.liveRunnerUpScorePct!!.toString()
                                ),
                                color = Color.White.copy(alpha = 0.82f),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        } else {
            QawmiCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QawmiIconTile(Icons.Default.CameraAlt, QawmiTint.Emerald, size = 40.dp, iconSize = 22.dp)
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.teacher_scan_camera_permission_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            stringResource(R.string.teacher_face_camera_permission_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                QawmiPrimaryButton(
                    text = stringResource(R.string.teacher_scan_allow_camera),
                    onClick = onRequestPermission
                )
            }
        }

        if (state.isSubmitting) LinearProgressIndicator(Modifier.fillMaxWidth())

        state.error?.let { err ->
            QawmiCard(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.ErrorOutline, null, Modifier.size(22.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.teacher_scan_failed_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(err, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        state.lastResult?.let { r ->
            val amber = r.alreadyMarked || r.offlineQueued
            QawmiCard(
                containerColor = if (amber) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.primaryContainer,
                contentColor = if (amber) MaterialTheme.colorScheme.onSecondaryContainer
                else MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PersonAvatar(name = r.studentName, photoUrl = r.photoUrl, size = 48.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(r.studentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        val meta = listOfNotNull(
                            r.className?.takeIf { it.isNotBlank() },
                            r.rollNumber?.takeIf { it.isNotBlank() }
                                ?.let { stringResource(R.string.misc_roll_colon, it) },
                            stringResource(R.string.teacher_face_confidence, r.confidencePct.toString())
                        ).joinToString(" • ")
                        Text(meta, style = MaterialTheme.typography.bodySmall)
                    }
                    QawmiBadge(
                        text = faceStatusLabel(r.status),
                        tint = if (amber) QawmiTint.Amber else QawmiTint.Emerald
                    )
                }
                Text(
                    stringResource(
                        when {
                            r.offlineQueued -> R.string.teacher_face_marked_offline
                            r.alreadyMarked -> R.string.teacher_scan_already_marked
                            else -> R.string.teacher_scan_marked_present
                        }
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (state.history.isNotEmpty()) {
            QawmiSectionHeader(
                title = stringResource(R.string.teacher_scan_recent_title),
                icon = Icons.Default.Info,
                iconTint = QawmiTint.Emerald
            )
            state.history.forEach { row ->
                QawmiCard {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val amber = row.alreadyMarked || row.offlineQueued
                        QawmiIconTile(
                            icon = if (row.offlineQueued) Icons.Default.CloudQueue
                            else if (row.alreadyMarked) Icons.Default.Info else Icons.Default.CheckCircle,
                            tint = if (amber) QawmiTint.Amber else QawmiTint.Emerald
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                row.studentName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                listOfNotNull(row.className?.takeIf { it.isNotBlank() }, row.scannedAt)
                                    .joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        QawmiBadge(
                            text = faceStatusLabel(row.status),
                            tint = if (amber) QawmiTint.Amber else QawmiTint.Emerald
                        )
                    }
                }
            }
        }
    }
}
