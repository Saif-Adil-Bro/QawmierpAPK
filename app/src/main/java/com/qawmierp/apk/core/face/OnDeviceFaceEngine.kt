package com.qawmierp.apk.core.face

import android.content.Context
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
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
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
 * ML Kit (bundled model, works fully offline) face detection + eye-landmark
 * alignment, then the bundled MobileFaceNet TFLite model for the embedding.
 * No network, no Play Services model download, no cloud API.
 */
@Singleton
class OnDeviceFaceEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {

    val engineVersion: String = FACE_ENGINE_VERSION

    private val liveDetector: FaceDetector by lazy {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .setMinFaceSize(0.10f)
                .build()
        )
    }

    private val stillDetector: FaceDetector by lazy {
        FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .setMinFaceSize(0.08f)
                .build()
        )
    }

    private val interpreterLock = Any()

    private val interpreter: Interpreter by lazy {
        val fd = context.assets.openFd(MODEL_ASSET)
        val mapped = FileInputStream(fd.fileDescriptor).use { input ->
            input.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
        }
        Interpreter(mapped, Interpreter.Options().apply { setNumThreads(2) })
    }

    /** Output embedding dimension read from the model itself (192 or 512). */
    private val embeddingDim: Int by lazy {
        synchronized(interpreterLock) {
            interpreter.getOutputTensor(0).shape().last()
        }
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

        // Only the two eyes are required for alignment; nose/mouth landmarks
        // are often missing on classroom cameras and must not reject a face.
        val a = pt(FaceLandmark.LEFT_EYE)
        val b = pt(FaceLandmark.RIGHT_EYE)
        if (a == null || b == null) return FaceExtraction.Rejected(FaceReject.NO_LANDMARKS)
        // Order by x so the result never depends on ML Kit's left/right convention.
        val (leftEye, rightEye) = if (a.x <= b.x) a to b else b to a

        val chip = alignedChip(bitmap, leftEye, rightEye)
        val pixels = IntArray(FACE_CHIP_SIZE * FACE_CHIP_SIZE)
        chip.getPixels(pixels, 0, FACE_CHIP_SIZE, 0, 0, FACE_CHIP_SIZE, FACE_CHIP_SIZE)
        chip.recycle()

        // Average the embedding of the chip and its mirror image: the result
        // is invariant to front-camera mirroring and slightly more accurate.
        val normal = FacePreprocess.bitmapPixelsToNormalizedRgb(pixels, flipHorizontal = false)
            ?: return FaceExtraction.Rejected(FaceReject.NO_LANDMARKS)
        val flipped = FacePreprocess.bitmapPixelsToNormalizedRgb(pixels, flipHorizontal = true)
            ?: return FaceExtraction.Rejected(FaceReject.NO_LANDMARKS)
        val v1 = runModel(normal) ?: return FaceExtraction.Rejected(FaceReject.NO_LANDMARKS)
        val v2 = runModel(flipped) ?: return FaceExtraction.Rejected(FaceReject.NO_LANDMARKS)
        val vec = FaceVectorMath.average(listOf(v1, v2))
            ?: return FaceExtraction.Rejected(FaceReject.NO_LANDMARKS)
        return FaceExtraction.Ok(vec)
    }

    private fun runModel(input: FloatArray): FloatArray? = runCatching {
        val buffer = ByteBuffer.allocateDirect(input.size * 4).order(ByteOrder.nativeOrder())
        buffer.asFloatBuffer().put(input)
        val output = Array(1) { FloatArray(embeddingDim) }
        synchronized(interpreterLock) {
            interpreter.run(buffer, output)
        }
        output[0]
    }.getOrNull()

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
        private const val MODEL_ASSET = "mobilefacenet.tflite"

        /**
         * Upright bitmap from a CameraX analysis frame; null if it cannot be
         * converted. Front-camera frames are un-mirrored when
         * [mirrorHorizontal] is set so they match profile photos.
         */
        fun bitmapFromProxy(proxy: ImageProxy, mirrorHorizontal: Boolean = false): Bitmap? = runCatching {
            val raw = proxy.toBitmap()
            val rotation = proxy.imageInfo.rotationDegrees
            if (rotation == 0 && !mirrorHorizontal) raw else {
                val m = Matrix().apply {
                    postRotate(rotation.toFloat())
                    if (mirrorHorizontal) postScale(-1f, 1f)
                }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
            }
        }.getOrNull()
    }
}
