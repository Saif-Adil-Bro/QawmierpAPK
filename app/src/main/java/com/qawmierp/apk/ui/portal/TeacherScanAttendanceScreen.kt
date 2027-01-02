package com.qawmierp.apk.ui.portal

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.AppStrings
import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.ScanAttendanceRequest
import com.qawmierp.apk.core.network.dto.ScanAttendanceResponseDto
import com.qawmierp.apk.core.network.safeApiCall
import com.qawmierp.apk.ui.components.PersonAvatar
import com.qawmierp.apk.ui.components.QawmiBadge
import com.qawmierp.apk.ui.components.QawmiCard
import com.qawmierp.apk.ui.components.QawmiHeaderIconButton
import com.qawmierp.apk.ui.components.QawmiIconTile
import com.qawmierp.apk.ui.components.QawmiPrimaryButton
import com.qawmierp.apk.ui.components.QawmiSecondaryButton
import com.qawmierp.apk.ui.components.QawmiSectionHeader
import com.qawmierp.apk.ui.components.QawmiTint
import com.qawmierp.apk.ui.components.QawmiTopBar
import com.qawmierp.apk.ui.theme.QawmiPalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.net.URLDecoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.EnumMap
import java.util.Locale
import java.util.concurrent.Executors
import javax.inject.Inject

/**
 * Pure ID-card QR parser matching web `lib/portal/teacher-home.ts#parseIdCardQrToken`.
 *
 * Accepts `{origin}/verify/{verification_id}` or a bare verification token (>=16 chars).
 * Rejects certificate QRs (`/verify/certificate/...`), arbitrary URLs, and short card numbers.
 */
object ScanAttendanceQrParser {
    private val VERIFY_REGEX = Regex("""/verify/([^/?#\s]+)""", RegexOption.IGNORE_CASE)
    private val HTTP_PREFIX = Regex("""^https?://""", RegexOption.IGNORE_CASE)
    private val INVALID_CHARS = Regex("""[\s/\\]""")

    fun extractToken(payload: String?): String? {
        val raw = payload?.trim().orEmpty()
        if (raw.isEmpty() || raw.length > 2048) return null

        val match = VERIFY_REGEX.find(raw)
        if (match != null) {
            val segment = match.groupValues[1]
            if (segment.equals("certificate", ignoreCase = true)) return null
            return cleanToken(segment)
        }
        if (HTTP_PREFIX.containsMatchIn(raw)) return null
        return cleanToken(raw)
    }

    private fun cleanToken(value: String): String? {
        val trimmed = value.trim()
        // URLDecoder converts '+' to space; preserve literal '+' like JS decodeURIComponent.
        val decoded = runCatching {
            URLDecoder.decode(trimmed.replace("+", "%2B"), "UTF-8")
        }.getOrNull() ?: return null
        val token = decoded.substringBefore('?').substringBefore('#').trimEnd('/')
        if (token.length !in 16..128) return null
        if (INVALID_CHARS.containsMatchIn(token)) return null
        return token
    }
}

/**
 * Decodes QR payloads from CameraX YUV_420_888 luminance frames using ZXing.
 * Pure byte-array helper keeps frame decoding lightweight and crash-safe.
 */
internal object QrFrameDecoder {
    private val hints: Map<DecodeHintType, Any> = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
        put(DecodeHintType.POSSIBLE_FORMATS, listOf(BarcodeFormat.QR_CODE))
        put(DecodeHintType.TRY_HARDER, true)
    }

    fun decodeImageProxy(image: ImageProxy): String? {
        val plane = image.planes.firstOrNull() ?: return null
        val width = image.width
        val height = image.height
        if (width <= 0 || height <= 0) return null

        val buffer = plane.buffer
        buffer.rewind()
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride

        val yBytes: ByteArray = if (pixelStride == 1 && rowStride == width) {
            ByteArray(buffer.remaining()).also { buffer.get(it) }
        } else {
            // Repack strided Y plane into tightly packed luminance rows.
            val packed = ByteArray(width * height)
            val rowBuffer = ByteArray(rowStride)
            var dstOffset = 0
            for (row in 0 until height) {
                val remaining = buffer.remaining()
                if (remaining <= 0) break
                val toRead = minOf(rowStride, remaining)
                buffer.get(rowBuffer, 0, toRead)
                if (pixelStride == 1) {
                    System.arraycopy(rowBuffer, 0, packed, dstOffset, minOf(width, toRead))
                } else {
                    var col = 0
                    var srcIdx = 0
                    while (col < width && srcIdx < toRead) {
                        packed[dstOffset + col] = rowBuffer[srcIdx]
                        col++
                        srcIdx += pixelStride
                    }
                }
                dstOffset += width
            }
            packed
        }

        return decodeLuminance(yBytes, width, height)
    }

    fun decodeLuminance(yBytes: ByteArray, width: Int, height: Int): String? {
        if (yBytes.size < width * height) return null
        val source = PlanarYUVLuminanceSource(
            yBytes, width, height, 0, 0, width, height, false
        )
        val reader = QRCodeReader()
        return runCatching {
            reader.decode(BinaryBitmap(HybridBinarizer(source)), hints).text
        }.getOrElse {
            reader.reset()
            runCatching {
                reader.decode(BinaryBitmap(GlobalHistogramBinarizer(source)), hints).text
            }.getOrNull()
        }
    }
}

data class ScanHistoryItem(
    val id: String,
    val studentName: String,
    val className: String?,
    val rollNumber: String?,
    val status: String,
    val alreadyMarked: Boolean,
    val scannedAt: String
)

data class ScanAttendanceUiState(
    val isSubmitting: Boolean = false,
    val lastResult: ScanAttendanceResponseDto? = null,
    val lastMessage: String? = null,
    val error: String? = null,
    val history: List<ScanHistoryItem> = emptyList()
)

@HiltViewModel
class ScanAttendanceViewModel @Inject constructor(
    private val apiService: QawmiApiService,
    private val json: Json
) : ViewModel() {

    private val _state = MutableStateFlow(ScanAttendanceUiState())
    val state: StateFlow<ScanAttendanceUiState> = _state.asStateFlow()

    fun clearFeedback() {
        _state.value = _state.value.copy(error = null)
    }

    fun submitQrPayload(
        rawPayload: String,
        onAttendanceMarked: () -> Unit = {}
    ) {
        val trimmed = rawPayload.trim()
        if (_state.value.isSubmitting) return
        if (trimmed.isEmpty()) {
            _state.value = _state.value.copy(
                error = AppStrings.get(R.string.teacher_scan_enter_code_error)
            )
            return
        }
        val token = ScanAttendanceQrParser.extractToken(trimmed)
        if (token == null) {
            _state.value = _state.value.copy(
                lastResult = null,
                lastMessage = null,
                error = AppStrings.get(R.string.teacher_scan_invalid_qr)
            )
            return
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(isSubmitting = true, error = null)
            when (val res = safeApiCall(json) {
                apiService.scanTeacherAttendance(ScanAttendanceRequest(qr_payload = trimmed))
            }) {
                is ApiResult.Success -> {
                    val data = res.data
                    val student = data.student
                    val nowTime = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
                    val item = ScanHistoryItem(
                        id = "${student?.id ?: token}_${System.currentTimeMillis()}",
                        studentName = student?.full_name?.takeIf { it.isNotBlank() }
                            ?: AppStrings.get(R.string.p2_student),
                        className = student?.class_name,
                        rollNumber = student?.roll_number,
                        status = data.status,
                        alreadyMarked = data.already_marked,
                        scannedAt = nowTime
                    )
                    val msg = res.message?.takeIf { it.isNotBlank() } ?: if (data.already_marked) {
                        AppStrings.get(R.string.teacher_scan_already_marked)
                    } else {
                        AppStrings.get(R.string.teacher_scan_marked_present)
                    }
                    _state.value = _state.value.copy(
                        isSubmitting = false,
                        lastResult = data,
                        lastMessage = msg,
                        error = null,
                        history = (listOf(item) + _state.value.history).take(20)
                    )
                    if (!data.already_marked) {
                        onAttendanceMarked()
                    }
                }
                is ApiResult.Error -> {
                    _state.value = _state.value.copy(
                        isSubmitting = false,
                        lastResult = null,
                        lastMessage = null,
                        error = res.message
                    )
                }
            }
        }
    }
}

private fun localizedScanStatus(status: String): String = when (status.trim().lowercase()) {
    "present" -> AppStrings.get(R.string.misc_present)
    "absent" -> AppStrings.get(R.string.misc_absent)
    "late" -> AppStrings.get(R.string.misc_late)
    "leave" -> AppStrings.get(R.string.misc_leave)
    else -> status
}

enum class ScanMode { QR, FACE }

@Composable
fun TeacherScanAttendanceScreen(
    onBack: () -> Unit,
    onAttendanceMarked: () -> Unit = {},
    onOpenFaceEnroll: () -> Unit = {},
    viewModel: ScanAttendanceViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    var mode by remember { mutableStateOf(ScanMode.QR) }
    var scannerPaused by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var hasFlash by remember { mutableStateOf(false) }
    var typedCode by remember { mutableStateOf("") }

    // Duplicate cooldown so holding an ID card doesn't re-submit every frame.
    var lastDetectedPayload by remember { mutableStateOf<String?>(null) }
    var lastDetectedAtMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            QawmiTopBar(
                title = stringResource(R.string.teacher_scan_hajira),
                subtitle = stringResource(R.string.teacher_scan_hajira_subtitle),
                onBack = onBack,
                actions = {
                    if (hasCameraPermission && hasFlash) {
                        QawmiHeaderIconButton(
                            icon = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = stringResource(R.string.teacher_scan_toggle_flash),
                            onClick = { torchEnabled = !torchEnabled }
                        )
                    }
                    if (hasCameraPermission) {
                        QawmiHeaderIconButton(
                            icon = if (scannerPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = stringResource(
                                if (scannerPaused) R.string.teacher_scan_resume else R.string.teacher_scan_pause
                            ),
                            onClick = { scannerPaused = !scannerPaused }
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (mode == ScanMode.QR) {
                        QawmiPrimaryButton(text = stringResource(R.string.teacher_face_mode_qr), onClick = {}, modifier = Modifier.weight(1f))
                        QawmiSecondaryButton(text = stringResource(R.string.teacher_face_mode_face), onClick = { mode = ScanMode.FACE })
                    } else {
                        QawmiSecondaryButton(text = stringResource(R.string.teacher_face_mode_qr), onClick = { mode = ScanMode.QR })
                        QawmiPrimaryButton(text = stringResource(R.string.teacher_face_mode_face), onClick = {}, modifier = Modifier.weight(1f))
                    }
                }
            }
            if (mode == ScanMode.QR) {
            // ---- Camera QR Scanner ----
            item {
                if (hasCameraPermission) {
                    CameraScannerCard(
                        paused = scannerPaused || state.isSubmitting,
                        torchEnabled = torchEnabled,
                        onFlashAvailable = { hasFlash = it },
                        onQrDetected = { raw ->
                            val now = SystemClock.elapsedRealtime()
                            if (raw == lastDetectedPayload && now - lastDetectedAtMs < 3_000L) {
                                return@CameraScannerCard
                            }
                            lastDetectedPayload = raw
                            lastDetectedAtMs = now
                            viewModel.submitQrPayload(raw, onAttendanceMarked)
                        },
                        onTogglePause = { scannerPaused = !scannerPaused }
                    )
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
                                    stringResource(R.string.teacher_scan_camera_permission_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        QawmiPrimaryButton(
                            text = stringResource(R.string.teacher_scan_allow_camera),
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                        )
                    }
                }
            }

            if (state.isSubmitting) {
                item {
                    LinearProgressIndicator(
                        Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // ---- Last Scan Result / Error ----
            state.error?.let { err ->
                item {
                    QawmiCard(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(22.dp)
                            )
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
            }

            state.lastResult?.let { result ->
                item {
                    val already = result.already_marked
                    val student = result.student
                    val containerColor = if (already) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                    val contentColor = if (already) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                    QawmiCard(
                        containerColor = containerColor,
                        contentColor = contentColor
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PersonAvatar(
                                name = student?.full_name ?: "",
                                photoUrl = student?.photo_url,
                                size = 48.dp
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    student?.full_name?.takeIf { it.isNotBlank() }
                                        ?: stringResource(R.string.p2_student),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                val meta = listOfNotNull(
                                    student?.class_name?.takeIf { it.isNotBlank() },
                                    student?.roll_number?.takeIf { it.isNotBlank() }
                                        ?.let { stringResource(R.string.misc_roll_colon, it) },
                                    student?.student_id_code?.takeIf { it.isNotBlank() }
                                ).joinToString(" • ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = contentColor.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            QawmiBadge(
                                text = localizedScanStatus(result.status),
                                tint = if (already) QawmiTint.Amber else QawmiTint.Emerald
                            )
                        }
                        state.lastMessage?.let { msg ->
                            Text(
                                msg,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // ---- Typed Code Fallback ----
            item {
                QawmiCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QawmiIconTile(Icons.Default.Keyboard, QawmiTint.Teal)
                        Column {
                            Text(
                                stringResource(R.string.teacher_scan_manual_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                stringResource(R.string.teacher_scan_manual_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedTextField(
                        value = typedCode,
                        onValueChange = {
                            typedCode = it
                            if (state.error != null) viewModel.clearFeedback()
                        },
                        label = { Text(stringResource(R.string.teacher_scan_code_label)) },
                        placeholder = { Text(stringResource(R.string.teacher_scan_code_placeholder)) },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QawmiPrimaryButton(
                            text = if (state.isSubmitting) {
                                stringResource(R.string.teacher_scan_verifying)
                            } else {
                                stringResource(R.string.teacher_scan_submit_code)
                            },
                            enabled = !state.isSubmitting && typedCode.isNotBlank(),
                            onClick = {
                                val payload = typedCode
                                viewModel.submitQrPayload(payload) {
                                    typedCode = ""
                                    onAttendanceMarked()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (typedCode.isNotBlank()) {
                            QawmiSecondaryButton(
                                text = stringResource(R.string.teacher_scan_clear),
                                onClick = { typedCode = "" }
                            )
                        }
                    }
                }
            }

            // ---- Recent Session Scan History ----
            if (state.history.isNotEmpty()) {
                item {
                    QawmiSectionHeader(
                        title = stringResource(R.string.teacher_scan_recent_title),
                        icon = Icons.Default.History,
                        iconTint = QawmiTint.Emerald
                    )
                }
                items(state.history, key = { it.id }) { row ->
                    QawmiCard {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QawmiIconTile(
                                icon = if (row.alreadyMarked) Icons.Default.Info else Icons.Default.CheckCircle,
                                tint = if (row.alreadyMarked) QawmiTint.Amber else QawmiTint.Emerald
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    row.studentName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sub = listOfNotNull(
                                    row.className?.takeIf { it.isNotBlank() },
                                    row.rollNumber?.takeIf { it.isNotBlank() }
                                        ?.let { stringResource(R.string.misc_roll_colon, it) },
                                    row.scannedAt
                                ).joinToString(" • ")
                                if (sub.isNotBlank()) {
                                    Text(
                                        sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            QawmiBadge(
                                text = localizedScanStatus(row.status),
                                tint = if (row.alreadyMarked) QawmiTint.Amber else QawmiTint.Emerald
                            )
                        }
                    }
                }
            }
            } else {
                item {
                    FaceScanSection(
                        hasCameraPermission = hasCameraPermission,
                        onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        onAttendanceMarked = onAttendanceMarked,
                        onOpenEnroll = onOpenFaceEnroll,
                        paused = scannerPaused,
                        torchEnabled = torchEnabled,
                        onFlashAvailable = { hasFlash = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraScannerCard(
    paused: Boolean,
    torchEnabled: Boolean,
    onFlashAvailable: (Boolean) -> Unit,
    onQrDetected: (String) -> Unit,
    onTogglePause: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val latestPaused by rememberUpdatedState(paused)
    val latestOnQrDetected by rememberUpdatedState(onQrDetected)
    var camera by remember { mutableStateOf<Camera?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(camera, torchEnabled) {
        val cam = camera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit()) {
            runCatching { cam.cameraControl.enableTorch(torchEnabled) }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
            analyzerExecutor.shutdown()
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0B1410),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().height(270.dp)
    ) {
        Box(Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                    providerFuture.addListener({
                        runCatching {
                            val provider = providerFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                            analysis.setAnalyzer(analyzerExecutor) { proxy ->
                                try {
                                    if (!latestPaused) {
                                        val decoded = QrFrameDecoder.decodeImageProxy(proxy)
                                        if (!decoded.isNullOrBlank()) {
                                            ContextCompat.getMainExecutor(ctx).execute {
                                                latestOnQrDetected(decoded)
                                            }
                                        }
                                    }
                                } finally {
                                    proxy.close()
                                }
                            }
                            provider.unbindAll()
                            val bound = provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                analysis
                            )
                            camera = bound
                            onFlashAvailable(bound.cameraInfo.hasFlashUnit())
                        }.onFailure { err ->
                            cameraError = err.localizedMessage
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                }
            )

            // Emerald scanning reticle overlay
            Canvas(Modifier.fillMaxSize()) {
                val frameSide = minOf(size.width, size.height) * 0.64f
                val left = (size.width - frameSide) / 2f
                val top = (size.height - frameSide) / 2f
                drawRoundRect(
                    color = QawmiPalette.Brand400,
                    topLeft = Offset(left, top),
                    size = Size(frameSide, frameSide),
                    cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                    style = Stroke(width = 3.dp.toPx())
                )
            }

            if (cameraError != null) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        stringResource(R.string.teacher_scan_camera_unavailable),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.52f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        stringResource(
                            if (paused) R.string.teacher_scan_paused_hint
                            else R.string.teacher_scan_frame_hint
                        ),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onTogglePause,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            stringResource(
                                if (paused) R.string.teacher_scan_resume else R.string.teacher_scan_pause
                            ),
                            color = QawmiPalette.Brand300,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
