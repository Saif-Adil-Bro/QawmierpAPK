package com.qawmierp.apk.ui.portal

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.qawmierp.apk.R
import com.qawmierp.apk.core.face.FaceEnrollmentRepository
import com.qawmierp.apk.core.face.FaceExtraction
import com.qawmierp.apk.core.face.OnDeviceFaceEngine
import com.qawmierp.apk.core.face.ProfilePhotoSyncSummary
import com.qawmierp.apk.core.face.TeacherRosterSource
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.dto.StudentDto
import com.qawmierp.apk.ui.components.PersonAvatar
import com.qawmierp.apk.ui.components.QawmiBadge
import com.qawmierp.apk.ui.components.QawmiCard
import com.qawmierp.apk.ui.components.QawmiPrimaryButton
import com.qawmierp.apk.ui.components.QawmiSecondaryButton
import com.qawmierp.apk.ui.components.QawmiTint
import com.qawmierp.apk.ui.components.QawmiTopBar
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

data class FaceEnrollUiState(
    val students: List<StudentDto> = emptyList(),
    val loading: Boolean = true,
    val loadError: String? = null,
    val profileCount: Map<String, Int> = emptyMap(),
    val cameraCount: Map<String, Int> = emptyMap(),
    val capturingId: String? = null,
    val hint: FaceHint = FaceHint.IDLE,
    val hintDetail: String? = null,
    val savedSamples: Int = 0,
    val syncing: Boolean = false,
    val syncSummary: ProfilePhotoSyncSummary? = null
)

@HiltViewModel
class FaceEnrollViewModel @Inject constructor(
    private val roster: TeacherRosterSource,
    private val repo: FaceEnrollmentRepository,
    private val engine: OnDeviceFaceEngine,
    @ApplicationContext private val context: Context
) : ViewModel() {
    private val _state = MutableStateFlow(FaceEnrollUiState())
    val state: StateFlow<FaceEnrollUiState> = _state.asStateFlow()

    private val wantCapture = AtomicBoolean(false)
    private val busy = AtomicBoolean(false)

    init {
        loadRoster()
    }

    fun loadRoster() {
        _state.update { it.copy(loading = true, loadError = null) }
        viewModelScope.launch {
            roster.cached()?.let { dto -> _state.update { it.copy(students = dto.students) } }
            when (val res = roster.freshResult()) {
                is com.qawmierp.apk.core.network.ApiResult.Success ->
                    _state.update { it.copy(students = res.data.students, loading = false, loadError = null) }
                is com.qawmierp.apk.core.network.ApiResult.Error ->
                    _state.update { it.copy(loading = false, loadError = res.message) }
            }
        }
    }

    init {
        viewModelScope.launch {
            repo.enrolledFlow().collect { list ->
                val profile = list.filter { it.source == FaceEnrollmentRepository.SOURCE_PROFILE }
                    .groupingBy { it.studentId }.eachCount()
                val camera = list.filter { it.source == FaceEnrollmentRepository.SOURCE_CAMERA }
                    .groupingBy { it.studentId }.eachCount()
                _state.update { it.copy(profileCount = profile, cameraCount = camera) }
            }
        }
    }

    fun syncPhotos() {
        if (_state.value.syncing) return
        _state.update { it.copy(syncing = true, syncSummary = null) }
        viewModelScope.launch {
            // Never report an all-zero sync just because the roster had not
            // loaded yet (or the first fetch failed): fetch it first.
            if (_state.value.students.isEmpty()) {
                (roster.freshResult() as? com.qawmierp.apk.core.network.ApiResult.Success)?.let { res ->
                    _state.update { it.copy(students = res.data.students, loading = false, loadError = null) }
                }
            }
            val summary = runCatching { repo.syncFromProfilePhotos(_state.value.students) }.getOrNull()
            _state.update { it.copy(syncing = false, syncSummary = summary) }
        }
    }

    fun startCapture(studentId: String) {
        wantCapture.set(false)
        _state.update {
            it.copy(capturingId = studentId, hint = FaceHint.IDLE, hintDetail = null, savedSamples = it.cameraCount[studentId] ?: 0)
        }
    }

    fun stopCapture() {
        wantCapture.set(false)
        _state.update { it.copy(capturingId = null, hint = FaceHint.IDLE, hintDetail = null) }
    }

    fun requestCapture() {
        wantCapture.set(true)
    }

    fun clear(studentId: String) {
        viewModelScope.launch { repo.clearStudent(studentId) }
    }

    /** Called from the camera analyzer thread; this function owns (recycles) [bmp]. */
    fun onFrame(bmp: Bitmap) {
        val id = _state.value.capturingId
        if (id == null || !wantCapture.get() || !busy.compareAndSet(false, true)) {
            bmp.recycle()
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            try {
                when (val r = engine.extract(bmp, strictPose = true)) {
                    is FaceExtraction.Rejected ->
                        _state.update { it.copy(hint = r.reason.toHint(), hintDetail = null) }
                    is FaceExtraction.Ok -> {
                        wantCapture.set(false)
                        val n = repo.saveCameraSample(id, r.embedding)
                        _state.update { it.copy(hint = FaceHint.IDLE, hintDetail = null, savedSamples = n) }
                    }
                }
            } finally {
                bmp.recycle()
                busy.set(false)
            }
        }
    }
}

@Composable
fun TeacherFaceEnrollScreen(
    onBack: () -> Unit,
    viewModel: FaceEnrollViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var hasCamera by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasCamera = it }
    var query by remember { mutableStateOf("") }
    var useFront by remember { mutableStateOf(false) }
    var cameraFailed by remember { mutableStateOf(false) }

    val filtered = remember(state.students, query) {
        val q = query.trim()
        if (q.isEmpty()) state.students
        else state.students.filter {
            it.displayName.contains(q, ignoreCase = true) ||
                (it.roll_number ?: "").contains(q, ignoreCase = true) ||
                (it.displayId ?: "").contains(q, ignoreCase = true)
        }
    }
    val capturing = state.students.firstOrNull { it.id == state.capturingId }

    Scaffold(
        topBar = {
            QawmiTopBar(
                title = stringResource(R.string.teacher_face_enroll_title),
                subtitle = stringResource(R.string.teacher_face_enroll_subtitle),
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                QawmiCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            stringResource(R.string.teacher_face_enroll_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        QawmiSecondaryButton(
                            text = if (state.syncing) stringResource(R.string.teacher_face_syncing)
                            else stringResource(R.string.teacher_face_sync_photos),
                            onClick = { if (!state.syncing) viewModel.syncPhotos() }
                        )
                        state.syncSummary?.let { s ->
                            Text(
                                AppStrings.get(
                                    R.string.teacher_face_sync_result,
                                    s.newlyEnrolled, s.alreadyEnrolled, s.noFace, s.downloadFailed, s.noPhoto
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (capturing != null) {
                item {
                    QawmiCard {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                AppStrings.get(R.string.teacher_face_capturing_for, capturing.full_name),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!hasCamera) {
                                Text(
                                    stringResource(R.string.teacher_face_camera_permission_desc),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                QawmiPrimaryButton(
                                    text = stringResource(R.string.teacher_scan_allow_camera),
                                    onClick = { launcher.launch(Manifest.permission.CAMERA) }
                                )
                            } else if (cameraFailed) {
                                Text(
                                    stringResource(R.string.teacher_scan_camera_unavailable),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().height(300.dp)
                                ) {
                                    FaceCameraView(
                                        useFront = useFront,
                                        paused = false,
                                        modifier = Modifier.fillMaxSize(),
                                        onFrame = viewModel::onFrame,
                                        onCameraError = { cameraFailed = true }
                                    )
                                }
                                Text(
                                    faceHintText(state.hint, state.hintDetail),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    AppStrings.get(
                                        R.string.teacher_face_samples_saved,
                                        state.savedSamples,
                                        FaceEnrollmentRepository.MAX_CAMERA_SAMPLES
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    QawmiPrimaryButton(
                                        text = stringResource(R.string.teacher_face_capture),
                                        onClick = { viewModel.requestCapture() },
                                        modifier = Modifier.weight(1f)
                                    )
                                    QawmiSecondaryButton(
                                        text = stringResource(R.string.teacher_face_flip_camera),
                                        onClick = { useFront = !useFront }
                                    )
                                }
                            }
                            QawmiSecondaryButton(
                                text = stringResource(R.string.teacher_face_stop),
                                onClick = { viewModel.stopCapture() }
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.teacher_face_search)) }
                )
            }

            if (filtered.isEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            when {
                                state.loading && state.students.isEmpty() ->
                                    stringResource(R.string.teacher_face_loading_roster)
                                state.students.isEmpty() && state.loadError != null ->
                                    state.loadError ?: ""
                                state.students.isEmpty() ->
                                    stringResource(R.string.teacher_face_no_assignment)
                                else -> stringResource(R.string.teacher_face_no_students)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.students.isEmpty() && !state.loading) {
                            QawmiSecondaryButton(
                                text = stringResource(R.string.teacher_face_retry),
                                onClick = { viewModel.loadRoster() }
                            )
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { s ->
                val profile = state.profileCount[s.id] ?: 0
                val camera = state.cameraCount[s.id] ?: 0
                val enrolled = profile + camera > 0
                QawmiCard {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PersonAvatar(name = s.full_name, photoUrl = s.photo_url, size = 44.dp)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    s.full_name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                s.roll_number?.takeIf { it.isNotBlank() }?.let {
                                    Text(
                                        AppStrings.get(R.string.misc_roll_colon, it),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            QawmiBadge(
                                text = if (enrolled) stringResource(R.string.teacher_face_enrolled)
                                else stringResource(R.string.teacher_face_not_enrolled),
                                tint = if (enrolled) QawmiTint.Emerald else QawmiTint.Amber
                            )
                        }
                        if (enrolled) {
                            val parts = buildList {
                                if (profile > 0) add(AppStrings.get(R.string.teacher_face_source_profile))
                                if (camera > 0) add(AppStrings.get(R.string.teacher_face_source_camera, camera))
                            }
                            Text(
                                parts.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QawmiSecondaryButton(
                                text = stringResource(R.string.teacher_face_capture_open),
                                onClick = { cameraFailed = false; viewModel.startCapture(s.id) }
                            )
                            if (enrolled) {
                                QawmiSecondaryButton(
                                    text = stringResource(R.string.teacher_face_clear),
                                    onClick = { viewModel.clear(s.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
