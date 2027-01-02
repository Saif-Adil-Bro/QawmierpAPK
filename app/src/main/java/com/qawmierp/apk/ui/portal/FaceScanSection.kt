package com.qawmierp.apk.ui.portal

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import com.qawmierp.apk.core.face.ConsecutiveMatchTracker
import com.qawmierp.apk.core.face.FaceEnrollmentRepository
import com.qawmierp.apk.core.face.FaceExtraction
import com.qawmierp.apk.core.face.FaceMatcher
import com.qawmierp.apk.core.face.FaceReject
import com.qawmierp.apk.core.face.FaceTemplate
import com.qawmierp.apk.core.face.OnDeviceFaceEngine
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
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

enum class FaceHint { IDLE, NO_FACE, MULTIPLE, TOO_SMALL, POSE, NO_LANDMARKS, UNKNOWN, MATCHING, NO_TEMPLATES }

fun FaceReject.toHint(): FaceHint = when (this) {
    FaceReject.NO_FACE -> FaceHint.NO_FACE
    FaceReject.MULTIPLE_FACES -> FaceHint.MULTIPLE
    FaceReject.TOO_SMALL -> FaceHint.TOO_SMALL
    FaceReject.POSE -> FaceHint.POSE
    FaceReject.NO_LANDMARKS -> FaceHint.NO_LANDMARKS
}

@Composable
fun faceHintText(hint: FaceHint, detail: String?): String = when (hint) {
    FaceHint.IDLE -> stringResource(R.string.teacher_face_hint_idle)
    FaceHint.NO_FACE -> stringResource(R.string.teacher_face_hint_no_face)
    FaceHint.MULTIPLE -> stringResource(R.string.teacher_face_hint_multiple)
    FaceHint.TOO_SMALL -> stringResource(R.string.teacher_face_hint_too_small)
    FaceHint.POSE -> stringResource(R.string.teacher_face_hint_pose)
    FaceHint.NO_LANDMARKS -> stringResource(R.string.teacher_face_hint_no_landmarks)
    FaceHint.UNKNOWN -> stringResource(R.string.teacher_face_hint_unknown)
    FaceHint.MATCHING -> stringResource(R.string.teacher_face_hint_matching, detail.orEmpty())
    FaceHint.NO_TEMPLATES -> stringResource(R.string.teacher_face_hint_no_templates)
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
    val isSubmitting: Boolean = false,
    val lastResult: FaceScanResultUi? = null,
    val error: String? = null,
    val history: List<FaceScanResultUi> = emptyList(),
    val markedTick: Int = 0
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
        _state.update { it.copy(students = students) }
    }

    private suspend fun refreshTemplates() {
        templates = faceRepo.templates()
        val enrolled = templates.map { it.studentId }.toSet()
        _state.update { it.copy(enrolledCount = ownIds.count { id -> id in enrolled }) }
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
                val match = FaceMatcher.match(r.embedding, engine.engineVersion, tpl, ownIds)
                if (match == null) {
                    tracker.onFrame(null, now)
                    setHint(FaceHint.UNKNOWN)
                    return
                }
                val student = _state.value.students.firstOrNull { it.id == match.studentId }
                setHint(FaceHint.MATCHING, student?.displayName)
                val confirmed = tracker.onFrame(match.studentId, now)
                if (confirmed != null && student != null) submit(student, match.score)
            }
        }
    }

    private fun setHint(h: FaceHint, detail: String? = null) =
        _state.update { it.copy(hint = h, hintDetail = detail) }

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
                            history = (listOf(item) + it.history).take(20)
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
@Composable
fun FaceScanSection(
    hasCameraPermission: Boolean,
    onRequestPermission: () -> Unit,
    onAttendanceMarked: () -> Unit,
    onOpenEnroll: () -> Unit,
    viewModel: FaceScanViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var useFront by remember { mutableStateOf(false) }
    var cameraFailed by remember { mutableStateOf(false) }

    LaunchedEffect(state.markedTick) {
        if (state.markedTick > 0) onAttendanceMarked()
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
                            state.enrolledCount.toString(), state.students.size.toString()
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
                        paused = state.isSubmitting,
                        modifier = Modifier.fillMaxSize(),
                        onFrame = viewModel::onFrame,
                        onCameraError = { cameraFailed = true }
                    )
                    Canvas(Modifier.fillMaxSize()) {
                        val w = size.width * 0.56f
                        val h = size.height * 0.72f
                        drawRoundRect(
                            color = QawmiPalette.Brand400,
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
                    Text(
                        text = if (cameraFailed) stringResource(R.string.teacher_scan_camera_unavailable)
                        else faceHintText(state.hint, state.hintDetail),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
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
