package com.qawmierp.apk.core.face

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.hypot

sealed class FaceExtraction {
    class Ok(val embedding: FloatArray) : FaceExtraction()
    class Rejected(val reason: FaceReject) : FaceExtraction()
}

/**
 * ML Kit (bundled model, works fully offline) face detection + landmark
 * alignment, then the pure [FaceDescriptorExtractor]. No network, no Play
 * Services model download.
 */
@Singleton
class OnDeviceFaceEngine @Inject constructor() {

    val engineVersion: String = FACE_ENGINE_VERSION

    private val liveDetector: FaceDetector by lazy {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .setMinFaceSize(0.15f)
                .build()
        )
    }

    private val stillDetector: FaceDetector by lazy {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .setMinFaceSize(0.1f)
                .build()
        )
    }

    /** Live camera frame (strict pose) or a still photo (relaxed pose). */
    suspend fun extract(bitmap: Bitmap, strictPose: Boolean, live: Boolean = strictPose): FaceExtraction {
        val detector = if (live) liveDetector else stillDetector
        val faces = detect(detector, bitmap) ?: return FaceExtraction.Rejected(FaceReject.NO_FACE)
        val face = faces.firstOrNull()
        val reject = FaceQualityPolicy.check(
            faceCount = faces.size,
            faceWidth = face?.boundingBox?.width() ?: 0,
            imageWidth = bitmap.width,
            yaw = face?.headEulerAngleY ?: 0f,
            roll = face?.headEulerAngleZ ?: 0f,
            pitch = face?.headEulerAngleX ?: 0f,
            strictPose = strictPose
        )
        if (reject != null || face == null) return FaceExtraction.Rejected(reject ?: FaceReject.NO_FACE)
        return embed(bitmap, face)
    }

    private fun embed(bitmap: Bitmap, face: Face): FaceExtraction {
        fun pt(type: Int): FacePoint? =
            face.getLandmark(type)?.position?.let { FacePoint(it.x, it.y) }

        val a = pt(FaceLandmark.LEFT_EYE)
        val b = pt(FaceLandmark.RIGHT_EYE)
        val nose = pt(FaceLandmark.NOSE_BASE)
        val mouthL = pt(FaceLandmark.MOUTH_LEFT)
        val mouthR = pt(FaceLandmark.MOUTH_RIGHT)
        val mouthB = pt(FaceLandmark.MOUTH_BOTTOM)
        if (a == null || b == null || nose == null || mouthL == null || mouthR == null || mouthB == null) {
            return FaceExtraction.Rejected(FaceReject.NO_LANDMARKS)
        }
        // Order by x so the result never depends on ML Kit's left/right convention.
        val (leftEye, rightEye) = if (a.x <= b.x) a to b else b to a
        val (mL, mR) = if (mouthL.x <= mouthR.x) mouthL to mouthR else mouthR to mouthL
        val geometry = FaceGeometry.features(leftEye, rightEye, nose, mL, mR, mouthB)
            ?: return FaceExtraction.Rejected(FaceReject.NO_LANDMARKS)

        val chip = alignedChip(bitmap, leftEye, rightEye)
        val pixels = IntArray(FACE_CHIP_SIZE * FACE_CHIP_SIZE)
        chip.getPixels(pixels, 0, FACE_CHIP_SIZE, 0, 0, FACE_CHIP_SIZE, FACE_CHIP_SIZE)
        chip.recycle()
        val vec = FaceDescriptorExtractor.extractFromChip(pixels, FACE_CHIP_SIZE, FACE_CHIP_SIZE, geometry)
            ?: return FaceExtraction.Rejected(FaceReject.NO_LANDMARKS)
        return FaceExtraction.Ok(vec)
    }

    /** Rotates/scales so the eyes are horizontal at a fixed position/distance in the chip. */
    private fun alignedChip(src: Bitmap, leftEye: FacePoint, rightEye: FacePoint): Bitmap {
        val cx = (leftEye.x + rightEye.x) / 2f
        val cy = (leftEye.y + rightEye.y) / 2f
        val dx = rightEye.x - leftEye.x
        val dy = rightEye.y - leftEye.y
        val eyeDist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        val scale = (FACE_CHIP_SIZE * 0.36f) / eyeDist
        val m = Matrix().apply {
            postTranslate(-cx, -cy)
            postRotate(-angleDeg)
            postScale(scale, scale)
            postTranslate(FACE_CHIP_SIZE / 2f, FACE_CHIP_SIZE * 0.40f)
        }
        val out = Bitmap.createBitmap(FACE_CHIP_SIZE, FACE_CHIP_SIZE, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(src, m, Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    private suspend fun detect(detector: FaceDetector, bitmap: Bitmap): List<Face>? =
        suspendCancellableCoroutine { cont ->
            detector.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
        }

    companion object {
        /** Upright bitmap from a CameraX analysis frame; null if it cannot be converted. */
        fun bitmapFromProxy(proxy: ImageProxy): Bitmap? = runCatching {
            val raw = proxy.toBitmap()
            val rotation = proxy.imageInfo.rotationDegrees
            if (rotation == 0) raw else {
                val m = Matrix().apply { postRotate(rotation.toFloat()) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
            }
        }.getOrNull()
    }
}
