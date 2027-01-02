package com.qawmierp.apk.ui.portal

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import coil.ImageLoader
import coil.request.ImageRequest
import com.qawmierp.apk.R
import com.qawmierp.apk.core.i18n.toBanglaNumber
import com.qawmierp.apk.core.media.ImageUrls
import com.qawmierp.apk.core.network.dto.ExamResultSummaryDto
import com.qawmierp.apk.core.network.dto.ExamSummaryDto
import com.qawmierp.apk.core.network.dto.MadrasaDto
import com.qawmierp.apk.core.network.dto.StudentDto
import com.qawmierp.apk.ui.components.MadrasaLogoImage
import com.qawmierp.apk.ui.components.PersonAvatar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/** Everything one marksheet needs; rows already in subject-serial order. */
data class MarksheetData(
    val madrasa: MadrasaDto?,
    val student: StudentDto?,
    val examTitle: String,
    val sessionName: String?,
    val rows: List<ExamResultSummaryDto>,
    val summary: ExamSummaryDto?,
    val classTeacherName: String?,
    val classTeacherDesignation: String?
) {
    val totalObtained: Double
        get() = summary?.total_obtained ?: rows.sumOf { it.marks_obtained ?: 0.0 }
    val totalMax: Double
        get() = summary?.total_max ?: rows.sumOf { it.total_marks ?: 0.0 }
    val percentage: Double?
        get() = summary?.percentage
            ?: if (totalMax > 0) totalObtained / totalMax * 100.0 else null
    val overallGrade: String?
        get() = summary?.grade_label?.takeIf { it.isNotBlank() }
            ?: ExamResultLogic.gradeLabel(null, totalObtained, totalMax)
    val positionText: String? get() = ExamResultLogic.positionText(summary)
}

private val PaperWhite = Color(0xFFFFFFFF)
private val EmeraldDeep = Color(0xFF065F46)
private val EmeraldMain = Color(0xFF059669)
private val EmeraldTint = Color(0xFFECFDF5)
private val InkDark = Color(0xFF0F172A)
private val InkMuted = Color(0xFF64748B)
private val AmberDeep = Color(0xFFB45309)

/**
 * Full-screen marksheet preview (template emerald, Hind Siliguri) with
 * Save-to-gallery and Share. The saved/shared image is rendered on a
 * high-resolution Canvas with the same design and font.
 */
@Composable
fun MarksheetDialog(data: MarksheetData, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val savedMsg = stringResource(R.string.portal_marksheet_saved)
    val saveFailMsg = stringResource(R.string.portal_marksheet_save_failed)
    val shareFailMsg = stringResource(R.string.portal_marksheet_share_failed)

    fun save() {
        if (busy) return
        busy = true
        scope.launch {
            val ok = runCatching {
                val bitmap = renderMarksheetBitmap(context, data)
                saveMarksheetToGallery(context, bitmap, marksheetFileName(data))
            }.getOrDefault(false)
            busy = false
            Toast.makeText(
                context, if (ok) savedMsg else saveFailMsg, Toast.LENGTH_LONG
            ).show()
        }
    }

    // Android 9 and below need the storage permission for the gallery;
    // API 29+ goes through MediaStore with no permission at all.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) save() else {
            Toast.makeText(context, saveFailMsg, Toast.LENGTH_LONG).show()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.portal_marksheet_title),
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
                    MarksheetPreview(data)
                }
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT < 29 &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.WRITE_EXTERNAL_STORAGE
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
                                    val bitmap =
                                        renderMarksheetBitmap(context, data)
                                    shareMarksheet(
                                        context, bitmap, marksheetFileName(data)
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
private fun MarksheetPreview(data: MarksheetData) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(PaperWhite)
            .border(1.dp, EmeraldMain.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        // Header: logo + madrasa name/address on emerald.
        Column(
            Modifier.fillMaxWidth().background(EmeraldDeep)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MadrasaLogoImage(
                name = data.madrasa?.name,
                logoUrl = data.madrasa?.logo_url,
                size = 56.dp,
                shape = CircleShape
            )
            Spacer(Modifier.height(8.dp))
            Text(
                data.madrasa?.name?.takeIf { it.isNotBlank() } ?: "",
                color = Color.White,
                fontSize = 19.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            data.madrasa?.address?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it, color = Color(0xFFA7F3D0), fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.portal_marksheet_title),
                color = EmeraldDeep,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(50))
                    .background(Color(0xFFFDE68A))
                    .padding(horizontal = 16.dp, vertical = 5.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                listOfNotNull(
                    data.examTitle.takeIf { it.isNotBlank() },
                    data.sessionName?.takeIf { it.isNotBlank() }?.let {
                        stringResource(R.string.portal_session) + ": " + it
                    }
                ).joinToString(" • "),
                color = Color.White, fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
            )
        }

        // Student identity.
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PersonAvatar(
                name = data.student?.displayName,
                photoUrl = data.student?.photo_url,
                size = 60.dp,
                shape = RoundedCornerShape(14.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(
                    data.student?.displayName ?: "-",
                    color = InkDark, fontSize = 17.sp, lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold, maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val line = listOfNotNull(
                    data.student?.displayClassName?.let {
                        stringResource(R.string.portal_jamaat) + ": " + it
                    },
                    data.student?.roll_number?.takeIf { it.isNotBlank() }?.let {
                        stringResource(R.string.portal_roll) + ": " +
                            toBanglaNumber(it)
                    },
                    data.student?.displayId?.let {
                        stringResource(R.string.portal_student_id_label) + ": " +
                            toBanglaNumber(it)
                    }
                ).joinToString(" • ")
                if (line.isNotBlank()) {
                    Text(line, color = InkMuted, fontSize = 12.sp)
                }
            }
        }

        // Merit position, big.
        data.positionText?.let { position ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFFFBEB))
                    .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Default.EmojiEvents, contentDescription = null,
                    tint = AmberDeep, modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.portal_merit_position_value, position),
                    color = AmberDeep, fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        // Subject table.
        Column(Modifier.padding(horizontal = 16.dp)) {
            TableRow(
                cells = listOf(
                    stringResource(R.string.portal_serial),
                    stringResource(R.string.portal_subject),
                    stringResource(R.string.portal_full_marks),
                    stringResource(R.string.portal_obtained_marks),
                    stringResource(R.string.portal_grade)
                ),
                header = true
            )
            data.rows.forEachIndexed { index, row ->
                TableRow(
                    cells = listOf(
                        toBanglaNumber((index + 1).toString()),
                        row.subject_name ?: "-",
                        ExamResultLogic.marksText(row.total_marks),
                        ExamResultLogic.marksText(row.marks_obtained),
                        ExamResultLogic.gradeLabel(row) ?: "-"
                    ),
                    zebra = index % 2 == 1
                )
            }
            TableRow(
                cells = listOf(
                    "",
                    stringResource(R.string.portal_total_marks, "", "")
                        .trim().trimEnd(':').trim(),
                    ExamResultLogic.marksText(data.totalMax),
                    ExamResultLogic.marksText(data.totalObtained),
                    data.overallGrade ?: "-"
                ),
                total = true
            )
        }

        // Summary + nigran ustad.
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val summaryLine = listOfNotNull(
                data.percentage?.let {
                    stringResource(R.string.portal_percentage) + ": " +
                        ExamResultLogic.marksText(
                            kotlin.math.round(it * 10) / 10.0
                        ) + "%"
                },
                data.overallGrade?.let {
                    stringResource(R.string.portal_grade) + ": " + it
                },
                data.positionText?.let {
                    stringResource(R.string.portal_merit_position) + ": " + it
                }
            ).joinToString("   •   ")
            if (summaryLine.isNotBlank()) {
                Text(
                    summaryLine, color = EmeraldDeep, fontSize = 14.sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            data.classTeacherName?.takeIf { it.isNotBlank() }?.let { name ->
                Text(
                    stringResource(R.string.portal_class_teacher) + ": " + name +
                        (data.classTeacherDesignation
                            ?.takeIf { it.isNotBlank() }
                            ?.let { " ($it)" } ?: ""),
                    color = InkMuted, fontSize = 12.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun TableRow(
    cells: List<String>,
    header: Boolean = false,
    zebra: Boolean = false,
    total: Boolean = false
) {
    val weights = listOf(0.10f, 0.36f, 0.16f, 0.18f, 0.20f)
    Row(
        Modifier.fillMaxWidth()
            .background(
                when {
                    header -> EmeraldMain
                    total -> EmeraldTint
                    zebra -> Color(0xFFF8FAFC)
                    else -> PaperWhite
                }
            )
            .border(0.5.dp, Color(0xFFE2E8F0))
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        cells.forEachIndexed { i, cell ->
            Text(
                cell,
                color = when {
                    header -> Color.White
                    total -> EmeraldDeep
                    else -> InkDark
                },
                fontSize = if (i == 1) 13.sp else 12.5.sp,
                lineHeight = 17.sp,
                fontWeight = if (header || total || i == 3) {
                    FontWeight.Bold
                } else {
                    FontWeight.Medium
                },
                textAlign = if (i == 1) TextAlign.Start else TextAlign.Center,
                modifier = Modifier.weight(weights[i])
            )
        }
    }
}

private fun marksheetFileName(data: MarksheetData): String {
    val safe = (data.student?.displayName ?: "student")
        .replace(Regex("[^\\p{L}\\p{N}]+"), "_").trim('_')
    return "marksheet_${safe.ifBlank { "student" }}_${System.currentTimeMillis()}.png"
}

// ---------------------------------------------------------------- image

/** Normalized URL, one http->https retry — same rules as the preview. */
suspend fun loadBitmap(context: Context, url: String?): Bitmap? {
    for (candidate in ImageUrls.candidates(url)) {
        val bitmap = loadBitmapOnce(context, candidate)
        if (bitmap != null) return bitmap
    }
    return null
}

private suspend fun loadBitmapOnce(context: Context, url: String): Bitmap? {
    return runCatching {
        val result = ImageLoader(context).execute(
            ImageRequest.Builder(context).data(url).allowHardware(false).build()
        )
        val drawable = result.drawable ?: return null
        if (drawable is BitmapDrawable) {
            drawable.bitmap
        } else {
            val bmp = Bitmap.createBitmap(
                drawable.intrinsicWidth.coerceAtLeast(1),
                drawable.intrinsicHeight.coerceAtLeast(1),
                Bitmap.Config.ARGB_8888
            )
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp
        }
    }.getOrNull()
}

/**
 * Render the marksheet as a high-resolution PNG bitmap (1240px wide,
 * A4-like) on Canvas with the bundled Hind Siliguri typefaces, so
 * Bengali shaping matches the preview exactly.
 */
suspend fun renderMarksheetBitmap(
    context: Context,
    data: MarksheetData
): Bitmap = withContext(Dispatchers.IO) {
    val logo = loadBitmap(context, data.madrasa?.logo_url)
    val photo = loadBitmap(context, data.student?.photo_url)
    val regular = ResourcesCompat.getFont(context, R.font.hind_siliguri_regular)
        ?: Typeface.DEFAULT
    val bold = ResourcesCompat.getFont(context, R.font.hind_siliguri_bold)
        ?: Typeface.DEFAULT_BOLD

    val width = 1240
    val margin = 72f
    val contentW = width - margin * 2
    val rowH = 76f
    val headerH = 430f
    val studentH = 210f
    val positionH = if (data.positionText != null) 130f else 24f
    val tableH = rowH * (data.rows.size + 2)
    val summaryH = 240f
    val height = (headerH + studentH + positionH + tableH + summaryH + 80)
        .toInt()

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

    fun drawCentered(text: String, y: Float, p: Paint) {
        canvas.drawText(text, width / 2f, y, p)
    }

    fun drawFitted(
        text: String, x: Float, y: Float, maxW: Float, p: Paint
    ) {
        val original = p.textSize
        while (p.measureText(text) > maxW && p.textSize > 22f) {
            p.textSize -= 2f
        }
        canvas.drawText(text, x, y, p)
        p.textSize = original
    }

    val emeraldDeep = android.graphics.Color.rgb(6, 95, 70)
    val emerald = android.graphics.Color.rgb(5, 150, 105)
    val emeraldTint = android.graphics.Color.rgb(236, 253, 245)
    val ink = android.graphics.Color.rgb(15, 23, 42)
    val muted = android.graphics.Color.rgb(100, 116, 139)
    val amber = android.graphics.Color.rgb(180, 83, 9)

    // Header band.
    canvas.drawRect(0f, 0f, width.toFloat(), headerH, paint(1f, emeraldDeep))
    val logoSize = 150f
    val logoRect = RectF(
        width / 2f - logoSize / 2, 44f,
        width / 2f + logoSize / 2, 44f + logoSize
    )
    if (logo != null) {
        // White disc + Fit: a transparent/wide logo stays whole and
        // visible on the emerald header, matching the preview.
        canvas.drawOval(logoRect, paint(1f, android.graphics.Color.WHITE))
        val inset = logoSize * 0.08f
        val avail = logoSize - inset * 2
        val scale = minOf(avail / logo.width, avail / logo.height)
        val w = logo.width * scale
        val h = logo.height * scale
        val dest = RectF(
            width / 2f - w / 2, 44f + logoSize / 2 - h / 2,
            width / 2f + w / 2, 44f + logoSize / 2 + h / 2
        )
        canvas.drawBitmap(logo, null, dest, paint(1f, ink))
    } else {
        canvas.drawOval(logoRect, paint(1f, emerald))
    }
    var y = 44f + logoSize + 64f
    drawCentered(
        data.madrasa?.name ?: "", y,
        paint(52f, android.graphics.Color.WHITE, bold, Paint.Align.CENTER)
    )
    data.madrasa?.address?.takeIf { it.isNotBlank() }?.let {
        y += 46f
        drawCentered(
            it, y,
            paint(34f, android.graphics.Color.rgb(167, 243, 208),
                regular, Paint.Align.CENTER)
        )
    }
    y += 62f
    val title = context.getString(R.string.portal_marksheet_title)
    val titlePaint = paint(40f, emeraldDeep, bold, Paint.Align.CENTER)
    val titleW = titlePaint.measureText(title) + 72f
    canvas.drawRoundRect(
        RectF(width / 2f - titleW / 2, y - 48f, width / 2f + titleW / 2, y + 22f),
        36f, 36f, paint(1f, android.graphics.Color.rgb(253, 230, 138))
    )
    drawCentered(title, y, titlePaint)
    y += 58f
    drawCentered(
        listOfNotNull(
            data.examTitle.takeIf { it.isNotBlank() },
            data.sessionName?.takeIf { it.isNotBlank() }?.let {
                context.getString(R.string.portal_session) + ": " + it
            }
        ).joinToString(" • "),
        y, paint(38f, android.graphics.Color.WHITE, bold, Paint.Align.CENTER)
    )

    // Student identity.
    var top = headerH + 44f
    val photoSize = 150f
    val photoRect = RectF(margin, top, margin + photoSize, top + photoSize)
    if (photo != null) {
        canvas.save()
        val path = android.graphics.Path().apply {
            addRoundRect(photoRect, 28f, 28f, android.graphics.Path.Direction.CW)
        }
        canvas.clipPath(path)
        canvas.drawBitmap(photo, null, photoRect, paint(1f, ink))
        canvas.restore()
    } else {
        canvas.drawRoundRect(photoRect, 28f, 28f, paint(1f, emeraldTint))
        val initial = data.student?.displayName?.trim()?.firstOrNull()
            ?.toString() ?: "?"
        canvas.drawText(
            initial, photoRect.centerX(), photoRect.centerY() + 26f,
            paint(72f, emeraldDeep, bold, Paint.Align.CENTER)
        )
    }
    val nameX = margin + photoSize + 40f
    drawFitted(
        data.student?.displayName ?: "-", nameX, top + 62f,
        width - margin - nameX, paint(50f, ink, bold)
    )
    val identityLine = listOfNotNull(
        data.student?.displayClassName?.let {
            context.getString(R.string.portal_jamaat) + ": " + it
        },
        data.student?.roll_number?.takeIf { it.isNotBlank() }?.let {
            context.getString(R.string.portal_roll) + ": " + toBanglaNumber(it)
        },
        data.student?.displayId?.let {
            context.getString(R.string.portal_student_id_label) + ": " +
                toBanglaNumber(it)
        }
    ).joinToString(" • ")
    if (identityLine.isNotBlank()) {
        drawFitted(
            identityLine, nameX, top + 122f, width - margin - nameX,
            paint(36f, muted)
        )
    }
    top += studentH

    // Merit position, big.
    data.positionText?.let { position ->
        val rect = RectF(margin, top, width - margin, top + 104f)
        canvas.drawRoundRect(
            rect, 28f, 28f,
            paint(1f, android.graphics.Color.rgb(255, 251, 235))
        )
        val borderPaint = paint(1f, android.graphics.Color.rgb(245, 158, 11))
            .apply { style = Paint.Style.STROKE; strokeWidth = 3f }
        canvas.drawRoundRect(rect, 28f, 28f, borderPaint)
        drawCentered(
            context.getString(R.string.portal_merit_position_value, position),
            top + 70f, paint(54f, amber, bold, Paint.Align.CENTER)
        )
        top += positionH
    } ?: run { top += positionH }

    // Subject table.
    val colX = floatArrayOf(
        margin, margin + contentW * 0.10f, margin + contentW * 0.46f,
        margin + contentW * 0.62f, margin + contentW * 0.80f
    )
    val colW = floatArrayOf(
        contentW * 0.10f, contentW * 0.36f, contentW * 0.16f,
        contentW * 0.18f, contentW * 0.20f
    )

    fun tableRow(cells: List<String>, rowTop: Float, bg: Int, fg: Int, boldRow: Boolean) {
        canvas.drawRect(margin, rowTop, width - margin, rowTop + rowH, paint(1f, bg))
        val stroke = paint(1f, android.graphics.Color.rgb(226, 232, 240))
            .apply { style = Paint.Style.STROKE; strokeWidth = 2f }
        canvas.drawRect(margin, rowTop, width - margin, rowTop + rowH, stroke)
        cells.forEachIndexed { i, cell ->
            val p = paint(
                36f, fg, if (boldRow) bold else regular,
                if (i == 1) Paint.Align.LEFT else Paint.Align.CENTER
            )
            val x = if (i == 1) colX[i] + 16f else colX[i] + colW[i] / 2
            drawFitted(cell, x, rowTop + rowH / 2 + 13f, colW[i] - 24f, p)
        }
    }

    tableRow(
        listOf(
            context.getString(R.string.portal_serial),
            context.getString(R.string.portal_subject),
            context.getString(R.string.portal_full_marks),
            context.getString(R.string.portal_obtained_marks),
            context.getString(R.string.portal_grade)
        ),
        top, emerald, android.graphics.Color.WHITE, true
    )
    top += rowH
    data.rows.forEachIndexed { index, row ->
        tableRow(
            listOf(
                toBanglaNumber((index + 1).toString()),
                row.subject_name ?: "-",
                ExamResultLogic.marksText(row.total_marks),
                ExamResultLogic.marksText(row.marks_obtained),
                ExamResultLogic.gradeLabel(row) ?: "-"
            ),
            top,
            if (index % 2 == 1) android.graphics.Color.rgb(248, 250, 252)
            else android.graphics.Color.WHITE,
            ink, false
        )
        top += rowH
    }
    tableRow(
        listOf(
            "",
            context.getString(R.string.portal_total_marks, "", "")
                .trim().trimEnd(':').trim(),
            ExamResultLogic.marksText(data.totalMax),
            ExamResultLogic.marksText(data.totalObtained),
            data.overallGrade ?: "-"
        ),
        top, emeraldTint, emeraldDeep, true
    )
    top += rowH + 64f

    // Summary + nigran ustad.
    val summaryLine = listOfNotNull(
        data.percentage?.let {
            context.getString(R.string.portal_percentage) + ": " +
                ExamResultLogic.marksText(kotlin.math.round(it * 10) / 10.0) + "%"
        },
        data.overallGrade?.let {
            context.getString(R.string.portal_grade) + ": " + it
        },
        data.positionText?.let {
            context.getString(R.string.portal_merit_position) + ": " + it
        }
    ).joinToString("   •   ")
    if (summaryLine.isNotBlank()) {
        drawCentered(
            summaryLine, top,
            paint(42f, emeraldDeep, bold, Paint.Align.CENTER)
        )
        top += 62f
    }
    data.classTeacherName?.takeIf { it.isNotBlank() }?.let { name ->
        drawCentered(
            context.getString(R.string.portal_class_teacher) + ": " + name +
                (data.classTeacherDesignation?.takeIf { it.isNotBlank() }
                    ?.let { " ($it)" } ?: ""),
            top, paint(36f, muted, regular, Paint.Align.CENTER)
        )
    }
    bitmap
}

/** Save into the gallery (MediaStore on API 29+, no permission needed). */
suspend fun saveMarksheetToGallery(
    context: Context,
    bitmap: Bitmap,
    fileName: String
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/QawmiERP"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
            ) ?: return@runCatching false
            val written = resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: false
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            written
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_PICTURES
                ), "QawmiERP"
            )
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            MediaScannerConnection.scanFile(
                context, arrayOf(file.absolutePath), arrayOf("image/png"), null
            )
            true
        }
    }.getOrDefault(false)
}

/** Share via the Android share sheet from a cache file (FileProvider). */
suspend fun shareMarksheet(
    context: Context,
    bitmap: Bitmap,
    fileName: String
): Boolean {
    val file = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "marksheet").apply { mkdirs() }
            File(dir, fileName).also { f ->
                FileOutputStream(f).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }
        }.getOrNull()
    } ?: return false
    return runCatching {
        val uri = FileProvider.getUriForFile(
            context, context.packageName + ".fileprovider", file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(
                intent, context.getString(R.string.portal_share)
            ).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
        true
    }.getOrDefault(false)
}
