package com.qawmierp.apk.ui.p2

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.qawmierp.apk.R
import com.qawmierp.apk.core.media.ImageUrls

/**
 * QR verification, web parity (director, 2027-01-02: the official ID
 * card showed no QR). Web encodes `{origin}/verify/{verification_id}`
 * on the ID card and `{origin}/verify/certificate/{verification_token}`
 * on the certificate, where origin is the madrasa subdomain. The app
 * only knows its API base, so the origin is taken from there
 * (api.qawmierp.shop in production, the staging host in staging): the
 * /verify pages resolve the token across madrasas and serve on any of
 * our hosts, so the scanned link lands on the same verification page.
 * No token, no QR — /verify rejects predictable card/student numbers,
 * so the app never invents a verification link.
 */
object VerifyQr {

    /** `{origin}/verify/{verification_id}`, or null without a real token. */
    fun idCardUrl(baseUrl: String?, verificationId: String?): String? {
        val token = verificationId?.trim()?.takeIf { it.length >= 16 } ?: return null
        return originOf(baseUrl) + "/verify/" + token
    }

    /** `{origin}/verify/certificate/{verification_token}`, or null. */
    fun certificateUrl(baseUrl: String?, verificationToken: String?): String? {
        val token = verificationToken?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return originOf(baseUrl) + "/verify/certificate/" + token
    }

    /** Origin of the API base (…/api/mobile/ -> scheme://host). */
    fun originOf(baseUrl: String?): String {
        val base = baseUrl?.trim()?.trimEnd('/').orEmpty()
        val schemeEnd = base.indexOf("://")
        if (schemeEnd < 0) return ImageUrls.PRODUCTION_ORIGIN
        val pathStart = base.indexOf('/', schemeEnd + 3)
        return if (pathStart < 0) base else base.substring(0, pathStart)
    }

    /** QR bitmap for [content], emerald-dark modules on white like web. */
    fun bitmap(content: String, sizePx: Int = 512): Bitmap? = runCatching {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val dark = android.graphics.Color.rgb(6, 78, 59)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            for (x in 0 until sizePx) {
                pixels[y * sizePx + x] =
                    if (matrix[x, y]) dark else android.graphics.Color.WHITE
            }
        }
        Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }.getOrNull()
}

/** QR image with the "scan to verify" caption, white tile for contrast. */
@Composable
fun VerifyQrBlock(url: String, size: Dp = 84.dp, captionColor: Color = Color(0xFF64748B)) {
    val bitmap = remember(url) { VerifyQr.bitmap(url) } ?: return
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = stringResource(R.string.p2_qr_verify_caption),
            modifier = Modifier.size(size).clip(RoundedCornerShape(10.dp))
                .background(Color.White).padding(4.dp)
        )
        Text(
            stringResource(R.string.p2_qr_verify_caption),
            color = captionColor, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold
        )
    }
}
