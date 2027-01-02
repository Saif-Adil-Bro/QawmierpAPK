package com.qawmierp.apk.core.face

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Pure-Kotlin (no Android) building blocks of on-device face attendance so
 * everything that decides "who is this" is JVM unit-testable:
 * embedding codec, vector math, descriptor extraction from an aligned face
 * chip, quality policy, own-class matcher and consecutive-frame confirmation.
 */

/** Tag stored with every template; templates of another engine are never compared. */
const val FACE_ENGINE_VERSION = "v1_mlkit_hog"

/** Side of the aligned square face chip fed to [FaceDescriptorExtractor]. */
const val FACE_CHIP_SIZE = 112

object FaceEmbeddingCodec {
    fun encode(v: FloatArray): String = v.joinToString(",") { it.toString() }

    fun decode(raw: String?): FloatArray? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split(',')
        val out = FloatArray(parts.size)
        for (i in parts.indices) {
            val f = parts[i].trim().toFloatOrNull() ?: return null
            if (f.isNaN() || f.isInfinite()) return null
            out[i] = f
        }
        return out
    }
}

object FaceVectorMath {
    fun l2Normalize(v: FloatArray): FloatArray {
        var sum = 0.0
        for (x in v) sum += x.toDouble() * x
        val norm = sqrt(sum)
        if (norm < 1e-9) return FloatArray(v.size)
        return FloatArray(v.size) { (v[it] / norm).toFloat() }
    }

    /** Cosine similarity; 0 for mismatched sizes / zero vectors. */
    fun cosine(a: FloatArray, b: FloatArray): Float {
        if (a.size != b.size || a.isEmpty()) return 0f
        var dot = 0.0
        var na = 0.0
        var nb = 0.0
        for (i in a.indices) {
            dot += a[i].toDouble() * b[i]
            na += a[i].toDouble() * a[i]
            nb += b[i].toDouble() * b[i]
        }
        if (na < 1e-12 || nb < 1e-12) return 0f
        return (dot / (sqrt(na) * sqrt(nb))).toFloat()
    }

    fun average(vectors: List<FloatArray>): FloatArray? {
        if (vectors.isEmpty()) return null
        val n = vectors[0].size
        if (vectors.any { it.size != n }) return null
        val out = FloatArray(n)
        for (v in vectors) for (i in 0 until n) out[i] += v[i]
        for (i in 0 until n) out[i] /= vectors.size
        return l2Normalize(out)
    }
}

data class FacePoint(val x: Float, val y: Float)

/** Facial landmark geometry (inter-ocular normalised, centred on nominal ratios). */
object FaceGeometry {
    const val FEATURE_COUNT = 5
    private const val SCALE = 3f

    private fun d(a: FacePoint, b: FacePoint) = hypot((a.x - b.x).toDouble(), (a.y - b.y).toDouble()).toFloat()

    fun features(
        leftEye: FacePoint, rightEye: FacePoint, nose: FacePoint,
        mouthLeft: FacePoint, mouthRight: FacePoint, mouthBottom: FacePoint
    ): FloatArray? {
        val eyeDist = d(leftEye, rightEye)
        if (eyeDist < 1f) return null
        val eyeMid = FacePoint((leftEye.x + rightEye.x) / 2f, (leftEye.y + rightEye.y) / 2f)
        val mouthMid = FacePoint((mouthLeft.x + mouthRight.x) / 2f, (mouthLeft.y + mouthRight.y) / 2f)
        return floatArrayOf(
            (d(eyeMid, nose) / eyeDist - 0.75f) * SCALE,
            (d(nose, mouthMid) / eyeDist - 0.55f) * SCALE,
            (d(mouthLeft, mouthRight) / eyeDist - 0.85f) * SCALE,
            (d(mouthMid, mouthBottom) / eyeDist - 0.25f) * SCALE,
            (d(eyeMid, mouthBottom) / eyeDist - 1.6f) * SCALE
        )
    }
}

/**
 * Builds a fixed-length, L2-normalised descriptor from an eye-aligned
 * [FACE_CHIP_SIZE]² RGB chip: 4x4 grid of 8-bin gradient-orientation
 * histograms (per-cell normalised, so largely lighting-invariant), mean
 * centred, plus landmark geometry.
 */
object FaceDescriptorExtractor {
    private const val GRID = 4
    private const val BINS = 8
    private const val MARGIN = 8
    const val DIMENSION = GRID * GRID * BINS + FaceGeometry.FEATURE_COUNT

    fun extractFromChip(pixels: IntArray, width: Int, height: Int, geometry: FloatArray): FloatArray? {
        if (width != FACE_CHIP_SIZE || height != FACE_CHIP_SIZE) return null
        if (pixels.size < width * height) return null
        if (geometry.size != FaceGeometry.FEATURE_COUNT) return null

        val gray = FloatArray(width * height)
        var mean = 0.0
        for (i in gray.indices) {
            val p = pixels[i]
            val g = 0.299f * ((p shr 16) and 0xFF) + 0.587f * ((p shr 8) and 0xFF) + 0.114f * (p and 0xFF)
            gray[i] = g
            mean += g
        }
        mean /= gray.size
        var variance = 0.0
        for (g in gray) variance += (g - mean) * (g - mean)
        val std = sqrt(variance / gray.size).coerceAtLeast(1.0)
        for (i in gray.indices) gray[i] = ((gray[i] - mean) / std).toFloat()

        val inner = width - 2 * MARGIN
        val cell = inner / GRID
        val hist = FloatArray(GRID * GRID * BINS)
        for (y in MARGIN until height - MARGIN) {
            for (x in MARGIN until width - MARGIN) {
                val gx = gray[y * width + x + 1] - gray[y * width + x - 1]
                val gy = gray[(y + 1) * width + x] - gray[(y - 1) * width + x]
                val mag = hypot(gx.toDouble(), gy.toDouble()).toFloat()
                if (mag <= 0f) continue
                var ang = atan2(gy.toDouble(), gx.toDouble())
                if (ang < 0) ang += Math.PI
                if (ang >= Math.PI) ang -= Math.PI
                val bin = ((ang / Math.PI) * BINS).toInt().coerceIn(0, BINS - 1)
                val cx = ((x - MARGIN) / cell).coerceIn(0, GRID - 1)
                val cy = ((y - MARGIN) / cell).coerceIn(0, GRID - 1)
                hist[(cy * GRID + cx) * BINS + bin] += mag
            }
        }
        // Per-cell L2 normalisation.
        for (c in 0 until GRID * GRID) {
            var s = 0.0
            for (b in 0 until BINS) s += hist[c * BINS + b].toDouble() * hist[c * BINS + b]
            val n = sqrt(s) + 1e-6
            for (b in 0 until BINS) hist[c * BINS + b] = (hist[c * BINS + b] / n).toFloat()
        }
        // Mean-centre so unrelated faces are not all "similar" through a shared offset.
        var hm = 0.0
        for (h in hist) hm += h
        hm /= hist.size
        val out = FloatArray(DIMENSION)
        for (i in hist.indices) out[i] = (hist[i] - hm).toFloat()
        for (i in geometry.indices) out[hist.size + i] = geometry[i]
        return FaceVectorMath.l2Normalize(out)
    }
}

enum class FaceReject { NO_FACE, MULTIPLE_FACES, TOO_SMALL, POSE, NO_LANDMARKS }

object FaceQualityPolicy {
    const val MAX_YAW = 18f
    const val MAX_ROLL = 15f
    const val MAX_PITCH = 20f
    const val MIN_FACE_RATIO = 0.18f

    /** Returns the reason a frame must be ignored, or null when it is usable. */
    fun check(
        faceCount: Int,
        faceWidth: Int,
        imageWidth: Int,
        yaw: Float,
        roll: Float,
        pitch: Float,
        strictPose: Boolean
    ): FaceReject? {
        if (faceCount <= 0) return FaceReject.NO_FACE
        if (faceCount > 1) return FaceReject.MULTIPLE_FACES
        if (imageWidth <= 0 || faceWidth.toFloat() / imageWidth < MIN_FACE_RATIO) return FaceReject.TOO_SMALL
        if (strictPose && (abs(yaw) > MAX_YAW || abs(roll) > MAX_ROLL || abs(pitch) > MAX_PITCH)) {
            return FaceReject.POSE
        }
        return null
    }
}

class FaceTemplate(
    val studentId: String,
    val vector: FloatArray,
    val engineVersion: String
)

data class FaceMatch(val studentId: String, val score: Float, val runnerUp: Float)

object FaceMatcher {
    const val MIN_SIMILARITY = 0.75f
    const val MIN_MARGIN = 0.06f

    /**
     * Best own-class student for [probe], or null when nobody is clearly
     * the same person. Templates of students outside [ownStudentIds] (or of
     * another engine) are dropped BEFORE any comparison, so an outsider can
     * never match even with a perfect vector.
     */
    fun match(
        probe: FloatArray,
        engineVersion: String,
        templates: List<FaceTemplate>,
        ownStudentIds: Set<String>,
        minSimilarity: Float = MIN_SIMILARITY,
        minMargin: Float = MIN_MARGIN
    ): FaceMatch? {
        val best = HashMap<String, Float>()
        for (t in templates) {
            if (t.engineVersion != engineVersion || t.studentId !in ownStudentIds) continue
            val s = FaceVectorMath.cosine(probe, t.vector)
            val prev = best[t.studentId]
            if (prev == null || s > prev) best[t.studentId] = s
        }
        if (best.isEmpty()) return null
        val sorted = best.entries.sortedByDescending { it.value }
        val top = sorted[0]
        val second = if (sorted.size > 1) sorted[1].value else -1f
        if (top.value < minSimilarity) return null
        if (sorted.size > 1 && top.value - second < minMargin) return null
        return FaceMatch(top.key, top.value, second)
    }
}

/**
 * Requires [requiredFrames] consecutive frames agreeing on the same student
 * within [windowMs] before confirming; a confirmed student is then ignored
 * for [cooldownMs] so a face held in front of the camera is submitted once.
 */
class ConsecutiveMatchTracker(
    private val requiredFrames: Int = 2,
    private val windowMs: Long = 2_500L,
    private val cooldownMs: Long = 8_000L
) {
    private var candidate: String? = null
    private var count = 0
    private var firstAt = 0L
    private val confirmedAt = HashMap<String, Long>()

    /** Feed the frame result (null = no match). Returns a confirmed student id or null. */
    fun onFrame(studentId: String?, nowMs: Long): String? {
        if (studentId == null) {
            candidate = null
            count = 0
            return null
        }
        val last = confirmedAt[studentId]
        if (last != null && nowMs - last < cooldownMs) return null
        if (candidate != studentId || nowMs - firstAt > windowMs) {
            candidate = studentId
            count = 1
            firstAt = nowMs
        } else {
            count++
        }
        if (count >= requiredFrames) {
            confirmedAt[studentId] = nowMs
            candidate = null
            count = 0
            return studentId
        }
        return null
    }

    fun reset() {
        candidate = null
        count = 0
        confirmedAt.clear()
    }
}
