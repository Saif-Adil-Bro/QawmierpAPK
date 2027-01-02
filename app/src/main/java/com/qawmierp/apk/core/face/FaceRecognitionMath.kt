package com.qawmierp.apk.core.face

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Pure-Kotlin (no Android) building blocks of on-device face attendance so
 * everything that decides "who is this" is JVM unit-testable:
 * embedding codec, vector math, MobileFaceNet input preprocessing,
 * quality policy, own-class matcher and frame confirmation.
 */

/** Tag stored with every template; templates of another engine are never compared. */
const val FACE_ENGINE_VERSION = "v2_mobilefacenet"

/** Side of the aligned square face chip fed to MobileFaceNet. */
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

/**
 * Pure-Kotlin MobileFaceNet input preprocessing: an aligned
 * [FACE_CHIP_SIZE]² RGB chip becomes a `size*size*3` FloatArray in RGB
 * order, each channel normalised to [-1, 1] as `(c - 127.5) / 128`.
 */
object FacePreprocess {
    fun bitmapPixelsToNormalizedRgb(
        pixels: IntArray,
        size: Int = FACE_CHIP_SIZE,
        flipHorizontal: Boolean = false
    ): FloatArray? {
        if (size <= 0 || pixels.size < size * size) return null
        val out = FloatArray(size * size * 3)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val srcX = if (flipHorizontal) size - 1 - x else x
                val p = pixels[y * size + srcX]
                val o = (y * size + x) * 3
                out[o] = (((p shr 16) and 0xFF) - 127.5f) / 128.0f
                out[o + 1] = (((p shr 8) and 0xFF) - 127.5f) / 128.0f
                out[o + 2] = ((p and 0xFF) - 127.5f) / 128.0f
            }
        }
        return out
    }

    /**
     * Packs per-image inputs into the model's fixed batch. The bundled
     * MobileFaceNet has a fixed batch of 2 (resize is rejected), so feeding
     * a single image makes every inference throw. Extra slots repeat the
     * last input; surplus inputs are dropped.
     */
    fun packBatch(inputs: List<FloatArray>, batch: Int): FloatArray? {
        if (inputs.isEmpty() || batch <= 0) return null
        val per = inputs[0].size
        if (per == 0 || inputs.any { it.size != per }) return null
        val out = FloatArray(batch * per)
        for (i in 0 until batch) {
            inputs[minOf(i, inputs.lastIndex)].copyInto(out, i * per)
        }
        return out
    }
}

enum class FaceReject { NO_FACE, MULTIPLE_FACES, TOO_SMALL, POSE, NO_LANDMARKS, ENGINE_ERROR }

object FaceQualityPolicy {
    const val MAX_YAW = 22f
    const val MAX_ROLL = 18f
    const val MAX_PITCH = 22f
    const val MIN_FACE_RATIO = 0.14f

    /** Still profile photos may hold a smaller face than a live frame. */
    const val MIN_FACE_RATIO_STILL = 0.10f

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
        val minRatio = if (strictPose) MIN_FACE_RATIO else MIN_FACE_RATIO_STILL
        if (imageWidth <= 0 || faceWidth.toFloat() / imageWidth < minRatio) return FaceReject.TOO_SMALL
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

data class FaceMatch(
    val studentId: String,
    val score: Float,
    val runnerUp: Float,
    val runnerUpStudentId: String? = null
)

/** Closest own-class students for a probe, whether or not the match is accepted. */
data class FaceRanking(
    val bestStudentId: String,
    val bestScore: Float,
    val runnerUpStudentId: String? = null,
    val runnerUpScore: Float = -1f
) {
    val margin: Float get() = bestScore - runnerUpScore

    fun acceptedMatch(
        minSimilarity: Float = FaceMatcher.MIN_SIMILARITY,
        minMargin: Float = FaceMatcher.MIN_MARGIN
    ): FaceMatch? {
        if (bestScore < minSimilarity) return null
        if (runnerUpStudentId != null && margin < minMargin) return null
        return FaceMatch(bestStudentId, bestScore, runnerUpScore, runnerUpStudentId)
    }
}

object FaceMatcher {
    const val MIN_SIMILARITY = 0.64f
    const val MIN_MARGIN = 0.05f

    /**
     * Ranks own-class students for [probe]. Templates of students outside
     * [ownStudentIds] (or of another engine) are dropped BEFORE any
     * comparison, so an outsider can never appear even with a perfect
     * vector. When [mirroredProbe] is supplied, each template is scored
     * against both orientations and the better score is kept; this covers
     * devices whose front-camera analysis frames are mirrored.
     */
    fun rank(
        probe: FloatArray,
        engineVersion: String,
        templates: List<FaceTemplate>,
        ownStudentIds: Set<String>,
        mirroredProbe: FloatArray? = null
    ): FaceRanking? {
        val best = HashMap<String, Float>()
        for (t in templates) {
            if (t.engineVersion != engineVersion || t.studentId !in ownStudentIds) continue
            var score = FaceVectorMath.cosine(probe, t.vector)
            if (mirroredProbe != null) {
                score = maxOf(score, FaceVectorMath.cosine(mirroredProbe, t.vector))
            }
            val prev = best[t.studentId]
            if (prev == null || score > prev) best[t.studentId] = score
        }
        if (best.isEmpty()) return null
        val sorted = best.entries.sortedByDescending { it.value }
        val top = sorted[0]
        val second = sorted.getOrNull(1)
        return FaceRanking(
            bestStudentId = top.key,
            bestScore = top.value,
            runnerUpStudentId = second?.key,
            runnerUpScore = second?.value ?: -1f
        )
    }

    /** Best own-class student, or null when nobody is clearly the same person. */
    fun match(
        probe: FloatArray,
        engineVersion: String,
        templates: List<FaceTemplate>,
        ownStudentIds: Set<String>,
        minSimilarity: Float = MIN_SIMILARITY,
        minMargin: Float = MIN_MARGIN,
        mirroredProbe: FloatArray? = null
    ): FaceMatch? = rank(probe, engineVersion, templates, ownStudentIds, mirroredProbe)
        ?.acceptedMatch(minSimilarity, minMargin)
}

/**
 * Confirms a student when they match in at least [requiredMatches] of the
 * last [recentFrames] analysed frames within [windowMs]. One unknown or
 * rejected frame therefore does not erase an otherwise consistent match.
 * A confirmed student is then ignored for [cooldownMs] so a face held in
 * front of the camera is submitted once.
 */
class RecentMatchTracker(
    private val requiredMatches: Int = 2,
    private val recentFrames: Int = 3,
    private val windowMs: Long = 2_500L,
    private val cooldownMs: Long = 8_000L
) {
    private data class FrameResult(val studentId: String?, val atMs: Long)

    private val recent = ArrayDeque<FrameResult>()
    private val confirmedAt = HashMap<String, Long>()

    /** Feed the frame result (null = no match). Returns a confirmed student id or null. */
    fun onFrame(studentId: String?, nowMs: Long): String? {
        while (recent.isNotEmpty() && nowMs - recent.first().atMs > windowMs) {
            recent.removeFirst()
        }
        if (studentId != null) {
            val last = confirmedAt[studentId]
            if (last != null && nowMs - last < cooldownMs) return null
        }
        recent.addLast(FrameResult(studentId, nowMs))
        while (recent.size > recentFrames.coerceAtLeast(1)) recent.removeFirst()
        if (studentId == null) return null
        if (recent.count { it.studentId == studentId } >= requiredMatches.coerceAtLeast(1)) {
            confirmedAt[studentId] = nowMs
            recent.clear()
            return studentId
        }
        return null
    }

    fun reset() {
        recent.clear()
        confirmedAt.clear()
    }
}

/**
 * Confirms a student after [requiredMatches] consecutive accepted frames,
 * tolerating up to [maxMissedFrames] dropped/rejected frames in between
 * (one unknown frame no longer erases the streak; two in a row do).
 * A confirmed student is ignored for [cooldownMs] so a face held in front
 * of the camera is submitted once.
 */
class ConsecutiveMatchTracker(
    private val requiredMatches: Int = 2,
    private val maxMissedFrames: Int = 1,
    private val cooldownMs: Long = 8_000L
) {
    private var candidate: String? = null
    private var count: Int = 0
    private var missedCount: Int = 0
    private val confirmedAt = HashMap<String, Long>()

    /** Feed the frame result (null = no match). Returns a confirmed student id or null. */
    fun onFrame(studentId: String?, nowMs: Long): String? {
        if (studentId == null) {
            missedCount++
            if (missedCount > maxMissedFrames) {
                candidate = null
                count = 0
            }
            return null
        }
        missedCount = 0
        val last = confirmedAt[studentId]
        if (last != null && nowMs - last < cooldownMs) return null
        if (candidate == studentId) count++ else {
            candidate = studentId
            count = 1
        }
        if (count >= requiredMatches.coerceAtLeast(1)) {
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
        missedCount = 0
        confirmedAt.clear()
    }
}
