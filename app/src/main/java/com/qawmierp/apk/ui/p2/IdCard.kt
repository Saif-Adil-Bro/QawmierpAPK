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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.qawmierp.apk.R
import com.qawmierp.apk.core.network.dto.IdCardDto
import com.qawmierp.apk.core.network.dto.MadrasaDto
import com.qawmierp.apk.core.network.dto.StudentDto
import com.qawmierp.apk.ui.components.MadrasaLogoImage
import com.qawmierp.apk.ui.components.PersonAvatar
import com.qawmierp.apk.ui.portal.loadBitmap
import com.qawmierp.apk.ui.portal.saveMarksheetToGallery
import com.qawmierp.apk.ui.portal.shareMarksheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * One ID card as displayed, whether the server issued it or the app
 * generated it from student + madrasa data (director, 2027-01-02: no
 * more "this student has no ID card" dead end). An app-generated card
 * is labelled as such and carries NO invented card number, issue/expiry
 * or verification — the student ID is the identity on it.
 */
data class IdCardDisplayData(
    val madrasaName: String?,
    val madrasaAddress: String?,
    val logoUrl: String?,
    val studentName: String,
    val photoUrl: String?,
    val studentId: String?,
    val roll: String?,
    val className: String?,
    val sessionName: String?,
    val cardNumber: String?,
    val issueDate: String?,
    val expiryDate: String?,
    val status: String?,
    val isAppGenerated: Boolean,
    /** Web-parity QR verification link; null when the server card has
     *  no verification token (app-generated cards never carry one). */
    val verifyUrl: String? = null
)

private fun String?.clean(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

/** Server-issued card: snapshot fields first, live student row as filler. */
fun serverIdCardData(
    card: IdCardDto,
    student: StudentDto?,
    madrasa: MadrasaDto?,
    baseUrl: String? = null
): IdCardDisplayData = IdCardDisplayData(
    madrasaName = madrasa?.name.clean(),
    madrasaAddress = madrasa?.address.clean(),
    logoUrl = madrasa?.logo_url.clean(),
    studentName = card.snapshot?.student_name.clean()
        ?: student?.displayName ?: "-",
    photoUrl = student?.photo_url.clean(),
    studentId = card.snapshot?.student_id_code.clean()
        ?: student?.displayId.clean()
        ?: card.student_number.clean(),
    roll = card.snapshot?.rollText.clean() ?: student?.roll_number.clean(),
    className = card.snapshot?.class_name.clean() ?: student?.displayClassName.clean(),
    sessionName = card.snapshot?.session_name.clean() ?: student?.session_name.clean(),
    cardNumber = card.card_number.clean(),
    issueDate = card.issue_date.clean()?.take(10),
    expiryDate = card.expiry_date.clean()?.take(10),
    status = card.status.clean(),
    isAppGenerated = false,
    verifyUrl = VerifyQr.idCardUrl(baseUrl, card.verification_id)
)

/** No server card: build the same card from what the portal already knows. */
fun generatedIdCardData(
    student: StudentDto,
    madrasa: MadrasaDto?
): IdCardDisplayData = IdCardDisplayData(
    madrasaName = madrasa?.name.clean(),
    madrasaAddress = madrasa?.address.clean(),
    logoUrl = madrasa?.logo_url.clean(),
    studentName = student.displayName,
    photoUrl = student.photo_url.clean(),
    studentId = student.displayId.clean(),
    roll = student.roll_number.clean(),
    className = student.displayClassName.clean(),
    sessionName = student.session_name.clean(),
    cardNumber = null,
    issueDate = null,
    expiryDate = null,
    status = null,
    isAppGenerated = true
)

private val CardWhite = Color(0xFFFFFFFF)
private val EmeraldDeep = Color(0xFF065F46)
private val EmeraldMain = Color(0xFF059669)
private val EmeraldTint = Color(0xFFECFDF5)
private val InkDark = Color(0xFF0F172A)
private val InkMuted = Color(0xFF64748B)
private val AmberBadge = Color(0xFFFDE68A)

/** Card preview + save/share image buttons (marksheet pattern). */
@Composable
fun IdCardBlock(data: IdCardDisplayData) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val savedMsg = stringResource(R.string.portal_marksheet_saved)
    val saveFailMsg = stringResource(R.string.p2_id_card_save_failed)
    val shareFailMsg = stringResource(R.string.p2_id_card_share_failed)

    fun fileName(): String {
        val safe = data.studentName.replace(Regex("[^\\p{L}\\p{N}]+"), "_").trim('_')
        return "id_card_${safe.ifBlank { "student" }}_${System.currentTimeMillis()}.png"
    }

    fun save() {
        if (busy) return
        busy = true
        scope.launch {
            val ok = runCatching {
                saveMarksheetToGallery(context, renderIdCardBitmap(context, data), fileName())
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

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        IdCardPreview(data)
        if (data.isAppGenerated) {
            Text(
                stringResource(R.string.p2_id_card_app_generated_note),
                color = InkMuted, fontSize = 12.5.sp, lineHeight = 17.sp
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (Build.VERSION.SDK_INT < 29 &&
                        ContextCompat.checkSelfPermission(
                            context, Manifest.permission.WRITE_EXTERNAL_STORAGE
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else {
                        save()
                    }
                },
                enabled = !busy,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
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
                                    context, renderIdCardBitmap(context, data), fileName()
                                )
                            }.getOrDefault(false)
                            busy = false
                            if (!ok) {
                                Toast.makeText(context, shareFailMsg, Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                },
                enabled = !busy,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.portal_share))
            }
        }
    }
}

@Composable
private fun IdCardPreview(data: IdCardDisplayData) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(CardWhite)
            .border(1.dp, EmeraldMain.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
    ) {
        // Header: logo + madrasa name/address + official/app badge.
        Row(
            Modifier.fillMaxWidth().background(EmeraldDeep)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MadrasaLogoImage(
                name = data.madrasaName,
                logoUrl = data.logoUrl,
                size = 52.dp,
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    data.madrasaName ?: "",
                    color = Color.White, fontSize = 17.sp, lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold, maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                data.madrasaAddress?.let {
                    Text(
                        it, color = Color(0xFFA7F3D0), fontSize = 12.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                stringResource(
                    if (data.isAppGenerated) R.string.p2_id_card_app_generated
                    else R.string.p2_id_card_official
                ),
                color = EmeraldDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(50))
                    .background(AmberBadge)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        // Body: photo + identity fields.
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PersonAvatar(
                name = data.studentName,
                photoUrl = data.photoUrl,
                size = 84.dp,
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.width(16.dp))
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    data.studentName, color = InkDark, fontSize = 18.sp,
                    lineHeight = 23.sp, fontWeight = FontWeight.Bold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                data.studentId?.let {
                    FieldLine(stringResource(R.string.p2_id_card_student_id_value, bnDigits(it)))
                }
                data.className?.let {
                    FieldLine(stringResource(R.string.p2_id_card_jamaat_value, it))
                }
                data.roll?.let {
                    FieldLine(stringResource(R.string.p2_roll_value, bnDigits(it)))
                }
                data.sessionName?.let {
                    FieldLine(stringResource(R.string.p2_id_card_session_value, bnDigits(it)))
                }
            }
            data.verifyUrl?.let { url ->
                Spacer(Modifier.width(12.dp))
                VerifyQrBlock(url, size = 80.dp)
            }
        }

        // Footer: card number / dates / status — official cards only
        // carry a number; a generated card shows the student ID instead.
        val footer = listOfNotNull(
            data.cardNumber?.let { stringResource(R.string.p2_card_number_value, bnDigits(it)) },
            data.issueDate?.let { stringResource(R.string.p2_issue_value, bnDigits(it)) },
            data.expiryDate?.let { stringResource(R.string.p2_expiry_value, bnDigits(it)) },
            data.status?.let { stringResource(R.string.p2_id_card_status_value, it) }
        ).joinToString("   •   ")
        if (footer.isNotBlank()) {
            Box(
                Modifier.fillMaxWidth().background(EmeraldTint)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    footer, color = EmeraldDeep, fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun FieldLine(text: String) {
    Text(text, color = InkMuted, fontSize = 13.sp, lineHeight = 17.sp)
}

/** Render the card as a 1240x780 PNG bitmap, Hind Siliguri, like the marksheet. */
suspend fun renderIdCardBitmap(
    context: Context,
    data: IdCardDisplayData
): Bitmap = withContext(Dispatchers.IO) {
    val logo = loadBitmap(context, data.logoUrl)
    val photo = loadBitmap(context, data.photoUrl)
    val regular = ResourcesCompat.getFont(context, R.font.hind_siliguri_regular)
        ?: Typeface.DEFAULT
    val bold = ResourcesCompat.getFont(context, R.font.hind_siliguri_bold)
        ?: Typeface.DEFAULT_BOLD

    val width = 1240
    val height = 780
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

    fun fitted(text: String, x: Float, y: Float, maxW: Float, p: Paint) {
        val original = p.textSize
        while (p.measureText(text) > maxW && p.textSize > 20f) p.textSize -= 2f
        canvas.drawText(text, x, y, p)
        p.textSize = original
    }

    val emeraldDeep = android.graphics.Color.rgb(6, 95, 70)
    val emerald = android.graphics.Color.rgb(5, 150, 105)
    val emeraldTint = android.graphics.Color.rgb(236, 253, 245)
    val ink = android.graphics.Color.rgb(15, 23, 42)
    val muted = android.graphics.Color.rgb(100, 116, 139)

    // Header band.
    val headerH = 230f
    canvas.drawRect(0f, 0f, width.toFloat(), headerH, paint(1f, emeraldDeep))
    val logoRect = RectF(56f, 48f, 56f + 134f, 48f + 134f)
    if (logo != null) {
        canvas.drawRoundRect(logoRect, 30f, 30f, paint(1f, android.graphics.Color.WHITE))
        val avail = 134f * 0.86f
        val scale = minOf(avail / logo.width, avail / logo.height)
        val w = logo.width * scale
        val h = logo.height * scale
        canvas.drawBitmap(
            logo, null,
            RectF(
                logoRect.centerX() - w / 2, logoRect.centerY() - h / 2,
                logoRect.centerX() + w / 2, logoRect.centerY() + h / 2
            ),
            paint(1f, ink)
        )
    } else {
        canvas.drawRoundRect(logoRect, 30f, 30f, paint(1f, emerald))
    }
    fitted(
        data.madrasaName ?: "", 228f, 118f, width - 228f - 56f,
        paint(54f, android.graphics.Color.WHITE, bold)
    )
    data.madrasaAddress?.let {
        fitted(
            it, 228f, 172f, width - 228f - 56f,
            paint(36f, android.graphics.Color.rgb(167, 243, 208))
        )
    }
    // Official / app-generated badge, top-right under the name block end.
    val badge = context.getString(
        if (data.isAppGenerated) R.string.p2_id_card_app_generated
        else R.string.p2_id_card_official
    )
    val badgePaint = paint(32f, emeraldDeep, bold, Paint.Align.CENTER)
    val badgeW = badgePaint.measureText(badge) + 56f
    val badgeRect = RectF(width - 56f - badgeW, headerH - 64f, width - 56f, headerH - 14f)
    canvas.drawRoundRect(
        badgeRect, 26f, 26f,
        paint(1f, android.graphics.Color.rgb(253, 230, 138))
    )
    canvas.drawText(badge, badgeRect.centerX(), badgeRect.centerY() + 12f, badgePaint)

    // Photo.
    val photoRect = RectF(56f, headerH + 56f, 56f + 300f, headerH + 56f + 300f)
    if (photo != null) {
        canvas.save()
        val path = android.graphics.Path().apply {
            addRoundRect(photoRect, 36f, 36f, android.graphics.Path.Direction.CW)
        }
        canvas.clipPath(path)
        // Center-crop fill.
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
            initial, photoRect.centerX(), photoRect.centerY() + 44f,
            paint(130f, emeraldDeep, bold, Paint.Align.CENTER)
        )
    }

    // Verification QR (official cards with a token), right of the fields.
    val qrSize = 250f
    val qrBitmap = data.verifyUrl?.let { VerifyQr.bitmap(it, 512) }
    if (qrBitmap != null) {
        val qrRect = RectF(
            width - 56f - qrSize, headerH + 56f,
            width - 56f, headerH + 56f + qrSize
        )
        canvas.drawBitmap(qrBitmap, null, qrRect, paint(1f, ink))
        canvas.drawText(
            context.getString(R.string.p2_qr_verify_caption),
            qrRect.centerX(), qrRect.bottom + 44f,
            paint(32f, muted, bold, Paint.Align.CENTER)
        )
    }
    val fieldRight = if (qrBitmap != null) width - 56f - qrSize - 36f else width - 56f

    // Identity fields.
    val x = 56f + 300f + 52f
    var y = headerH + 118f
    fitted(data.studentName, x, y, fieldRight - x, paint(58f, ink, bold))
    val lines = listOfNotNull(
        data.studentId?.let {
            context.getString(R.string.p2_id_card_student_id_value, bnDigits(it))
        },
        data.className?.let { context.getString(R.string.p2_id_card_jamaat_value, it) },
        data.roll?.let { context.getString(R.string.p2_roll_value, bnDigits(it)) },
        data.sessionName?.let {
            context.getString(R.string.p2_id_card_session_value, bnDigits(it))
        }
    )
    for (line in lines) {
        y += 64f
        fitted(line, x, y, fieldRight - x, paint(40f, muted))
    }

    // Footer strip.
    val footer = listOfNotNull(
        data.cardNumber?.let {
            context.getString(R.string.p2_card_number_value, bnDigits(it))
        },
        data.issueDate?.let { context.getString(R.string.p2_issue_value, bnDigits(it)) },
        data.expiryDate?.let { context.getString(R.string.p2_expiry_value, bnDigits(it)) },
        data.status?.let { context.getString(R.string.p2_id_card_status_value, it) }
    ).joinToString("   •   ")
    if (footer.isNotBlank()) {
        canvas.drawRect(0f, height - 96f, width.toFloat(), height.toFloat(), paint(1f, emeraldTint))
        fitted(footer, 56f, height - 36f, width - 112f, paint(38f, emeraldDeep, bold))
    }
    bitmap
}
