package com.qawmierp.apk.ui.p2

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.qawmierp.apk.R
import com.qawmierp.apk.core.network.dto.CertificateDto
import com.qawmierp.apk.core.network.dto.MadrasaDto
import com.qawmierp.apk.core.network.dto.StudentDto
import com.qawmierp.apk.ui.components.MadrasaLogoImage
import com.qawmierp.apk.ui.components.PersonAvatar
import com.qawmierp.apk.ui.portal.loadBitmap
import com.qawmierp.apk.ui.portal.saveMarksheetToGallery
import com.qawmierp.apk.ui.portal.shareMarksheet
import kotlinx.coroutines.launch

/**
 * Certificate preview (director, 2027-01-02: tapping a certificate showed
 * nothing). Same pattern as the marksheet / ID card: a paper-style
 * preview in the template emerald + Hind Siliguri, rendered to a PNG
 * for save/share. Only fields the web certificate carries are shown —
 * snapshot first, live student/madrasa rows as filler, nothing invented.
 * The QR encodes the web verification link
 * (`{origin}/verify/certificate/{verification_token}`) when the server
 * issued a token.
 */
data class CertificateDisplayData(
    val madrasaName: String?,
    val madrasaAddress: String?,
    val logoUrl: String?,
    val typeTitle: String,
    val studentName: String,
    val photoUrl: String?,
    val studentId: String?,
    val fatherName: String?,
    val motherName: String?,
    val className: String?,
    val roll: String?,
    val sessionName: String?,
    val certificateNumber: String?,
    val issueDate: String?,
    val purpose: String?,
    val status: String?,
    /** additional_statement with web {{placeholders}} filled, if any. */
    val statement: String?,
    val verifyUrl: String?
)

private fun String?.cleanCert(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

fun certificateDisplayData(
    cert: CertificateDto,
    student: StudentDto?,
    madrasa: MadrasaDto?,
    baseUrl: String? = null
): CertificateDisplayData {
    val snap = cert.snapshot
    val studentName = snap?.student_name.cleanCert()
        ?: cert.displayStudentName.cleanCert()
        ?: student?.displayName ?: "-"
    val studentId = snap?.student_id_code.cleanCert() ?: student?.displayId.cleanCert()
    val father = snap?.father_name.cleanCert() ?: student?.father_name.cleanCert()
    val mother = snap?.mother_name.cleanCert() ?: student?.mother_name.cleanCert()
    val className = snap?.class_name.cleanCert() ?: student?.displayClassName.cleanCert()
    val roll = snap?.rollText.cleanCert() ?: student?.roll_number.cleanCert()
    val session = snap?.session_name.cleanCert() ?: student?.session_name.cleanCert()
    return CertificateDisplayData(
        madrasaName = madrasa?.name.cleanCert() ?: snap?.madrasa_name.cleanCert(),
        madrasaAddress = madrasa?.address.cleanCert() ?: snap?.madrasa_address.cleanCert(),
        logoUrl = madrasa?.logo_url.cleanCert(),
        typeTitle = cert.displayType.cleanCert() ?: "",
        studentName = studentName,
        photoUrl = snap?.photo_url.cleanCert() ?: student?.photo_url.cleanCert(),
        studentId = studentId,
        fatherName = father,
        motherName = mother,
        className = className,
        roll = roll,
        sessionName = session,
        certificateNumber = cert.displayNumber.cleanCert(),
        issueDate = cert.issue_date.cleanCert()?.take(10),
        purpose = cert.purpose.cleanCert(),
        status = cert.status.cleanCert(),
        statement = interpolateStatement(
            cert.additional_statement, studentName, studentId, father, mother,
            className, roll, session
        ),
        verifyUrl = VerifyQr.certificateUrl(baseUrl, cert.verification_token)
    )
}

/** Fill the same {{placeholders}} web's interpolateCertificateBody knows. */
internal fun interpolateStatement(
    template: String?,
    studentName: String,
    studentId: String?,
    fatherName: String?,
    motherName: String?,
    className: String?,
    roll: String?,
    sessionName: String?
): String? {
    val raw = template.cleanCert() ?: return null
    val values = mapOf(
        "student_name" to studentName,
        "student_id" to (studentId ?: ""),
        "father_name" to (fatherName ?: ""),
        "mother_name" to (motherName ?: ""),
        "class_name" to (className ?: ""),
        "roll" to (roll ?: ""),
        "session_name" to (sessionName ?: "")
    )
    var out = raw
    for ((key, value) in values) out = out.replace("{{$key}}", value)
    // Drop placeholders we have no real value for rather than showing braces.
    out = out.replace(Regex("\\{\\{[a-z_]+}}"), "").replace(Regex(" {2,}"), " ").trim()
    return out.takeIf { it.isNotEmpty() }
}

private val CertWhite = Color(0xFFFFFFFF)
private val CertEmeraldDeep = Color(0xFF065F46)
private val CertEmerald = Color(0xFF059669)
private val CertEmeraldTint = Color(0xFFECFDF5)
private val CertInk = Color(0xFF0F172A)
private val CertMuted = Color(0xFF64748B)
private val CertAmber = Color(0xFFFDE68A)

/** Full-screen certificate preview with Save-to-gallery and Share. */
@Composable
fun CertificateDialog(data: CertificateDisplayData, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val savedMsg = stringResource(R.string.portal_marksheet_saved)
    val saveFailMsg = stringResource(R.string.p2_certificate_save_failed)
    val shareFailMsg = stringResource(R.string.p2_certificate_share_failed)

    fun fileName(): String {
        val safe = data.studentName.replace(Regex("[^\\p{L}\\p{N}]+"), "_").trim('_')
        return "certificate_${safe.ifBlank { "student" }}_${System.currentTimeMillis()}.png"
    }

    fun save() {
        if (busy) return
        busy = true
        scope.launch {
            val ok = runCatching {
                saveMarksheetToGallery(context, renderCertificateBitmap(context, data), fileName())
            }.getOrDefault(false)
            busy = false
            Toast.makeText(context, if (ok) savedMsg else saveFailMsg, Toast.LENGTH_LONG).show()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) save()
        else Toast.makeText(context, saveFailMsg, Toast.LENGTH_LONG).show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.p2_certificate_preview_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f).padding(start = 8.dp)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.portal_close)
                        )
                    }
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    CertificatePreview(data)
                }
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT < 29 &&
                                ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.WRITE_EXTERNAL_STORAGE
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                permissionLauncher.launch(
                                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                                )
                            } else {
                                save()
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null,
                            modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.portal_save_image))
                    }
                    Button(
                        onClick = {
                            if (!busy) {
                                busy = true
                                scope.launch {
                                    val ok = runCatching {
                                        shareMarksheet(
                                            context,
                                            renderCertificateBitmap(context, data),
                                            fileName()
                                        )
                                    }.getOrDefault(false)
                                    busy = false
                                    if (!ok) {
                                        Toast.makeText(
                                            context, shareFailMsg, Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null,
                            modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.portal_share))
                    }
                }
            }
        }
    }
}

@Composable
private fun CertificatePreview(data: CertificateDisplayData) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(CertWhite)
            .border(2.dp, CertEmeraldDeep.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(6.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .border(1.dp, CertEmerald.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MadrasaLogoImage(
                name = data.madrasaName,
                logoUrl = data.logoUrl,
                size = 72.dp,
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                data.madrasaName ?: "",
                color = CertEmeraldDeep, fontSize = 20.sp, lineHeight = 26.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
            )
            data.madrasaAddress?.let {
                Text(
                    it, color = CertMuted, fontSize = 12.5.sp,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                data.typeTitle.ifBlank { stringResource(R.string.p2_certificate) },
                color = CertEmeraldDeep, fontSize = 19.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.clip(RoundedCornerShape(50))
                    .background(CertAmber)
                    .padding(horizontal = 18.dp, vertical = 6.dp)
            )
            Spacer(Modifier.height(16.dp))
            PersonAvatar(
                name = data.studentName,
                photoUrl = data.photoUrl,
                size = 88.dp,
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                data.studentName, color = CertInk, fontSize = 19.sp, lineHeight = 25.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))

            val fields = listOfNotNull(
                data.studentId?.let {
                    stringResource(R.string.p2_id_card_student_id_value, bnDigits(it))
                },
                data.fatherName?.let { stringResource(R.string.p2_certificate_father_value, it) },
                data.motherName?.let { stringResource(R.string.p2_certificate_mother_value, it) },
                data.className?.let { stringResource(R.string.p2_id_card_jamaat_value, it) },
                data.roll?.let { stringResource(R.string.p2_roll_value, bnDigits(it)) },
                data.sessionName?.let {
                    stringResource(R.string.p2_id_card_session_value, bnDigits(it))
                },
                data.purpose?.let { stringResource(R.string.p2_certificate_purpose_value, it) }
            )
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(CertEmeraldTint).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                fields.forEach {
                    Text(it, color = CertInk, fontSize = 14.sp, lineHeight = 19.sp)
                }
            }
            data.statement?.let {
                Spacer(Modifier.height(14.dp))
                Text(
                    it, color = CertInk, fontSize = 14.5.sp, lineHeight = 22.sp,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    data.certificateNumber?.let {
                        Text(
                            stringResource(R.string.p2_certificate_number_value, bnDigits(it)),
                            color = CertEmeraldDeep, fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    data.issueDate?.let {
                        Text(
                            stringResource(R.string.p2_issue_value, bnDigits(it)),
                            color = CertMuted, fontSize = 13.sp
                        )
                    }
                    data.status?.let {
                        Text(
                            stringResource(R.string.p2_id_card_status_value, it),
                            color = CertMuted, fontSize = 13.sp
                        )
                    }
                }
                data.verifyUrl?.let { VerifyQrBlock(it, size = 92.dp) }
            }
        }
    }
}

/** Render the certificate as a 1240x1754 (A4-ratio) PNG, Hind Siliguri. */
suspend fun renderCertificateBitmap(
    context: Context,
    data: CertificateDisplayData
): Bitmap {
    val logo = loadBitmap(context, data.logoUrl)
    val photo = loadBitmap(context, data.photoUrl)
    val regular = ResourcesCompat.getFont(context, R.font.hind_siliguri_regular)
        ?: Typeface.DEFAULT
    val bold = ResourcesCompat.getFont(context, R.font.hind_siliguri_bold)
        ?: Typeface.DEFAULT_BOLD

    val width = 1240
    val height = 1754
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)

    fun paint(
        size: Float,
        color: Int,
        typeface: Typeface = regular,
        align: Paint.Align = Paint.Align.LEFT
    ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        this.typeface = typeface
        textAlign = align
    }

    val emeraldDeep = android.graphics.Color.rgb(6, 95, 70)
    val emerald = android.graphics.Color.rgb(5, 150, 105)
    val emeraldTint = android.graphics.Color.rgb(236, 253, 245)
    val ink = android.graphics.Color.rgb(15, 23, 42)
    val muted = android.graphics.Color.rgb(100, 116, 139)
    val cx = width / 2f

    // Double ornate border like the web certificate.
    val outer = paint(1f, emeraldDeep).apply { style = Paint.Style.STROKE; strokeWidth = 7f }
    canvas.drawRoundRect(RectF(36f, 36f, width - 36f, height - 36f), 42f, 42f, outer)
    val inner = paint(1f, emerald).apply { style = Paint.Style.STROKE; strokeWidth = 3f }
    canvas.drawRoundRect(RectF(58f, 58f, width - 58f, height - 58f), 34f, 34f, inner)

    fun centered(text: String, y: Float, maxW: Float, p: Paint) {
        val original = p.textSize
        while (p.measureText(text) > maxW && p.textSize > 22f) p.textSize -= 2f
        canvas.drawText(text, cx, y, p)
        p.textSize = original
    }

    var y = 120f
    // Logo, fitted on white.
    if (logo != null) {
        val box = 190f
        val scale = minOf(box / logo.width, box / logo.height)
        val w = logo.width * scale
        val h = logo.height * scale
        canvas.drawBitmap(
            logo, null,
            RectF(cx - w / 2, y, cx + w / 2, y + h),
            paint(1f, ink)
        )
        y += h + 56f
    } else {
        y += 30f
    }
    centered(
        data.madrasaName ?: "", y, width - 220f,
        paint(60f, emeraldDeep, bold, Paint.Align.CENTER)
    )
    y += 56f
    data.madrasaAddress?.let {
        centered(it, y, width - 220f, paint(38f, muted, regular, Paint.Align.CENTER))
        y += 54f
    }
    // Title pill.
    val title = data.typeTitle.ifBlank { context.getString(R.string.p2_certificate) }
    val titlePaint = paint(52f, emeraldDeep, bold, Paint.Align.CENTER)
    while (titlePaint.measureText(title) > width - 360f && titlePaint.textSize > 28f) {
        titlePaint.textSize -= 2f
    }
    val pillW = titlePaint.measureText(title) + 110f
    val pill = RectF(cx - pillW / 2, y, cx + pillW / 2, y + 92f)
    canvas.drawRoundRect(
        pill, 46f, 46f,
        paint(1f, android.graphics.Color.rgb(253, 230, 138))
    )
    canvas.drawText(title, cx, pill.centerY() + 19f, titlePaint)
    y = pill.bottom + 64f

    // Photo.
    val photoSize = 250f
    val photoRect = RectF(cx - photoSize / 2, y, cx + photoSize / 2, y + photoSize)
    if (photo != null) {
        canvas.save()
        val path = android.graphics.Path().apply {
            addRoundRect(photoRect, 36f, 36f, android.graphics.Path.Direction.CW)
        }
        canvas.clipPath(path)
        val scale = maxOf(photoRect.width() / photo.width, photoRect.height() / photo.height)
        val w = photo.width * scale
        val h = photo.height * scale
        canvas.drawBitmap(
            photo, null,
            RectF(
                photoRect.centerX() - w / 2, photoRect.centerY() - h / 2,
                photoRect.centerX() + w / 2, photoRect.centerY() + h / 2
            ),
            paint(1f, ink)
        )
        canvas.restore()
    } else {
        canvas.drawRoundRect(photoRect, 36f, 36f, paint(1f, emeraldTint))
        val initial = data.studentName.trim().firstOrNull()?.toString() ?: "?"
        canvas.drawText(
            initial, photoRect.centerX(), photoRect.centerY() + 46f,
            paint(140f, emeraldDeep, bold, Paint.Align.CENTER)
        )
    }
    y = photoRect.bottom + 78f
    centered(data.studentName, y, width - 220f, paint(58f, ink, bold, Paint.Align.CENTER))
    y += 66f

    // Fields box.
    val fields = listOfNotNull(
        data.studentId?.let {
            context.getString(R.string.p2_id_card_student_id_value, bnDigits(it))
        },
        data.fatherName?.let { context.getString(R.string.p2_certificate_father_value, it) },
        data.motherName?.let { context.getString(R.string.p2_certificate_mother_value, it) },
        data.className?.let { context.getString(R.string.p2_id_card_jamaat_value, it) },
        data.roll?.let { context.getString(R.string.p2_roll_value, bnDigits(it)) },
        data.sessionName?.let {
            context.getString(R.string.p2_id_card_session_value, bnDigits(it))
        },
        data.purpose?.let { context.getString(R.string.p2_certificate_purpose_value, it) }
    )
    val boxLeft = 150f
    val boxRight = width - 150f
    val lineH = 62f
    val boxH = fields.size * lineH + 44f
    canvas.drawRoundRect(
        RectF(boxLeft, y, boxRight, y + boxH), 30f, 30f,
        paint(1f, emeraldTint)
    )
    var fy = y + 66f
    for (line in fields) {
        val p = paint(42f, ink)
        while (p.measureText(line) > boxRight - boxLeft - 80f && p.textSize > 24f) {
            p.textSize -= 2f
        }
        canvas.drawText(line, boxLeft + 44f, fy, p)
        fy += lineH
    }
    y += boxH + 64f

    // Statement, wrapped.
    data.statement?.let { statement ->
        val p = paint(42f, ink, regular, Paint.Align.CENTER)
        val maxW = width - 280f
        val words = statement.split(Regex("\\s+")).filter { it.isNotEmpty() }
        var line = ""
        for (word in words) {
            val trial = if (line.isEmpty()) word else "$line $word"
            if (p.measureText(trial) > maxW && line.isNotEmpty()) {
                canvas.drawText(line, cx, y, p)
                y += 60f
                line = word
            } else {
                line = trial
            }
        }
        if (line.isNotEmpty()) {
            canvas.drawText(line, cx, y, p)
            y += 60f
        }
    }

    // Footer: number/issue/status left, QR right, anchored to the bottom.
    val footerY = height - 330f
    var ly = footerY
    val footerLines = listOfNotNull(
        data.certificateNumber?.let {
            context.getString(R.string.p2_certificate_number_value, bnDigits(it))
        },
        data.issueDate?.let { context.getString(R.string.p2_issue_value, bnDigits(it)) },
        data.status?.let { context.getString(R.string.p2_id_card_status_value, it) }
    )
    for (line in footerLines) {
        canvas.drawText(line, 150f, ly, paint(40f, emeraldDeep, bold))
        ly += 58f
    }
    data.verifyUrl?.let { url ->
        VerifyQr.bitmap(url, 512)?.let { qr ->
            val qrSize = 240f
            val qrRect = RectF(
                width - 150f - qrSize, footerY - 60f,
                width - 150f, footerY - 60f + qrSize
            )
            canvas.drawBitmap(qr, null, qrRect, paint(1f, ink))
            canvas.drawText(
                context.getString(R.string.p2_qr_verify_caption),
                qrRect.centerX(), qrRect.bottom + 46f,
                paint(34f, muted, bold, Paint.Align.CENTER)
            )
        }
    }
    return bitmap
}
