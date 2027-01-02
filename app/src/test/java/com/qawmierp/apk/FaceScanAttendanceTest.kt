package com.qawmierp.apk

import com.qawmierp.apk.core.face.ConsecutiveMatchTracker
import com.qawmierp.apk.core.face.FACE_CHIP_SIZE
import com.qawmierp.apk.core.face.FACE_ENGINE_VERSION
import com.qawmierp.apk.core.face.FacePreprocess
import com.qawmierp.apk.core.face.FaceEmbeddingCodec
import com.qawmierp.apk.core.face.FaceMatcher
import com.qawmierp.apk.core.face.FaceQualityPolicy
import com.qawmierp.apk.core.face.FaceReject
import com.qawmierp.apk.core.face.FaceTemplate
import com.qawmierp.apk.core.face.FaceVectorMath
import com.qawmierp.apk.core.face.RecentMatchTracker
import com.qawmierp.apk.core.network.dto.ScanAttendanceRequest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

class FaceScanAttendanceTest {
    private val engine = "test_engine"

    private fun vec(vararg v: Float) = FaceVectorMath.l2Normalize(floatArrayOf(*v))

    /** Unit vector whose cosine similarity with (1, 0) is [cosine]. */
    private fun vecWithCosine(cosine: Float) =
        floatArrayOf(cosine, sqrt(1f - cosine * cosine))

    @Test
    fun `codec round trips and rejects malformed input`() {
        val v = floatArrayOf(0.25f, -1.5f, 3f)
        val back = FaceEmbeddingCodec.decode(FaceEmbeddingCodec.encode(v))
        assertNotNull(back)
        assertEquals(v.toList(), back!!.toList())
        assertNull(FaceEmbeddingCodec.decode(null))
        assertNull(FaceEmbeddingCodec.decode(""))
        assertNull(FaceEmbeddingCodec.decode("1.0,abc"))
        assertNull(FaceEmbeddingCodec.decode("1.0,NaN"))
    }

    @Test
    fun `packBatch fills the fixed model batch of two`() {
        // Bundled MobileFaceNet is fixed batch 2; a single-image feed throws
        // on every frame, which left enrollment stuck at 0 of 3 samples.
        val a = floatArrayOf(1f, 2f, 3f)
        val b = floatArrayOf(4f, 5f, 6f)
        assertEquals(listOf(1f, 2f, 3f, 4f, 5f, 6f), FacePreprocess.packBatch(listOf(a, b), 2)!!.toList())
        assertEquals(listOf(1f, 2f, 3f, 1f, 2f, 3f), FacePreprocess.packBatch(listOf(a), 2)!!.toList())
        assertEquals(listOf(1f, 2f, 3f), FacePreprocess.packBatch(listOf(a, b), 1)!!.toList())
        assertNull(FacePreprocess.packBatch(emptyList(), 2))
        assertNull(FacePreprocess.packBatch(listOf(a, floatArrayOf(1f)), 2))
    }

    @Test
    fun `engine version is mobilefacenet v2`() {
        assertEquals("v2_mobilefacenet", FACE_ENGINE_VERSION)
    }

    @Test
    fun `preprocess normalizes rgb to minus one to one`() {
        val px = IntArray(FACE_CHIP_SIZE * FACE_CHIP_SIZE) { (0xFF shl 24) or (255 shl 16) or (0 shl 8) or 128 }
        val out = FacePreprocess.bitmapPixelsToNormalizedRgb(px)
        assertNotNull(out)
        assertEquals(FACE_CHIP_SIZE * FACE_CHIP_SIZE * 3, out!!.size)
        assertEquals(127.5f / 128.0f, out[0], 1e-6f)
        assertEquals(-127.5f / 128.0f, out[1], 1e-6f)
        assertEquals(0.5f / 128.0f, out[2], 1e-6f)
        assertTrue(out.all { it in -1f..1f })
    }

    @Test
    fun `preprocess flip mirrors columns`() {
        val size = 4
        val px = IntArray(size * size) { i ->
            val x = i % size
            (0xFF shl 24) or ((x * 60) shl 16)
        }
        val normal = FacePreprocess.bitmapPixelsToNormalizedRgb(px, size = size)!!
        val flipped = FacePreprocess.bitmapPixelsToNormalizedRgb(px, size = size, flipHorizontal = true)!!
        for (y in 0 until size) {
            for (x in 0 until size) {
                assertEquals(
                    normal[(y * size + x) * 3],
                    flipped[(y * size + (size - 1 - x)) * 3],
                    0f
                )
            }
        }
        // Flipping twice restores the original ordering of red values.
        val twice = FacePreprocess.bitmapPixelsToNormalizedRgb(px, size = size, flipHorizontal = true)!!
        assertEquals(normal[0], twice[(size - 1) * 3], 0f)
    }

    @Test
    fun `preprocess rejects undersized input`() {
        assertNull(FacePreprocess.bitmapPixelsToNormalizedRgb(IntArray(10)))
        assertNull(FacePreprocess.bitmapPixelsToNormalizedRgb(IntArray(15), size = 4))
        assertNotNull(FacePreprocess.bitmapPixelsToNormalizedRgb(IntArray(16), size = 4))
    }

    @Test
    fun `matcher never matches a student outside the own class`() {
        val probe = vec(1f, 0f, 0f)
        val templates = listOf(FaceTemplate("outsider", probe.copyOf(), engine))
        assertNull(FaceMatcher.match(probe, engine, templates, setOf("mine")))
        val own = listOf(FaceTemplate("mine", probe.copyOf(), engine))
        assertEquals("mine", FaceMatcher.match(probe, engine, own, setOf("mine"))?.studentId)
    }

    @Test
    fun `matcher enforces tuned similarity threshold`() {
        assertEquals(0.64f, FaceMatcher.MIN_SIMILARITY, 0f)
        assertEquals(0.05f, FaceMatcher.MIN_MARGIN, 0f)
        val templates = listOf(FaceTemplate("a", vec(1f, 0f), engine))
        assertNull(FaceMatcher.match(vecWithCosine(0.63f), engine, templates, setOf("a")))
        assertEquals(
            "a",
            FaceMatcher.match(vecWithCosine(0.65f), engine, templates, setOf("a"))?.studentId
        )
    }

    @Test
    fun `matcher enforces tuned margin and ranking exposes runner up`() {
        val probe = vec(1f, 0f)
        val ambiguous = listOf(
            FaceTemplate("a", vecWithCosine(0.80f), engine),
            FaceTemplate("b", vecWithCosine(0.77f), engine)
        )
        val ranking = FaceMatcher.rank(probe, engine, ambiguous, setOf("a", "b"))
        assertNotNull(ranking)
        assertEquals("a", ranking!!.bestStudentId)
        assertEquals(0.80f, ranking.bestScore, 1e-4f)
        assertEquals("b", ranking.runnerUpStudentId)
        assertEquals(0.77f, ranking.runnerUpScore, 1e-4f)
        assertNull(ranking.acceptedMatch())

        val clear = listOf(
            FaceTemplate("a", vecWithCosine(0.80f), engine),
            FaceTemplate("b", vecWithCosine(0.74f), engine)
        )
        assertEquals("a", FaceMatcher.match(probe, engine, clear, setOf("a", "b"))?.studentId)
    }

    @Test
    fun `ranking is available below threshold for live diagnostics`() {
        val templates = listOf(
            FaceTemplate("a", vecWithCosine(0.42f), engine),
            FaceTemplate("b", vecWithCosine(0.30f), engine)
        )
        val ranking = FaceMatcher.rank(vec(1f, 0f), engine, templates, setOf("a", "b"))
        assertEquals("a", ranking?.bestStudentId)
        assertEquals("b", ranking?.runnerUpStudentId)
        assertNull(ranking?.acceptedMatch())
    }

    @Test
    fun `matcher rejects ambiguous top two and isolates engine versions`() {
        val probe = vec(1f, 0f)
        val twins = listOf(
            FaceTemplate("a", vec(1f, 0.01f), engine),
            FaceTemplate("b", vec(1f, 0.02f), engine)
        )
        assertNull(FaceMatcher.match(probe, engine, twins, setOf("a", "b")))
        val other = listOf(FaceTemplate("a", probe.copyOf(), "old_engine"))
        assertNull(FaceMatcher.match(probe, engine, other, setOf("a")))
    }

    @Test
    fun `matcher uses the best of multiple templates per student`() {
        val probe = vec(1f, 0f)
        val templates = listOf(
            FaceTemplate("a", vec(0f, 1f), engine),
            FaceTemplate("a", probe.copyOf(), engine),
            FaceTemplate("b", vec(-1f, 0f), engine)
        )
        assertEquals("a", FaceMatcher.match(probe, engine, templates, setOf("a", "b"))?.studentId)
    }

    @Test
    fun `tracker confirms two matches in last three frames then cools down`() {
        val t = RecentMatchTracker(requiredMatches = 2, recentFrames = 3, windowMs = 2_000L, cooldownMs = 5_000L)
        assertNull(t.onFrame("a", 0L))
        assertNull(t.onFrame(null, 300L))
        assertEquals("a", t.onFrame("a", 600L))
        assertNull(t.onFrame("a", 900L))
        assertNull(t.onFrame("a", 1_200L))
        assertNull(t.onFrame("a", 6_000L))
        assertEquals("a", t.onFrame("a", 6_300L))
    }

    @Test
    fun `tracker expires old frames and does not confirm scattered matches`() {
        val t = RecentMatchTracker(requiredMatches = 2, recentFrames = 3, windowMs = 2_000L, cooldownMs = 5_000L)
        assertNull(t.onFrame("a", 0L))
        assertNull(t.onFrame(null, 100L))
        assertNull(t.onFrame(null, 200L))
        assertNull(t.onFrame("a", 300L))

        val expired = RecentMatchTracker(requiredMatches = 2, recentFrames = 3, windowMs = 2_000L, cooldownMs = 5_000L)
        assertNull(expired.onFrame("a", 0L))
        assertNull(expired.onFrame(null, 1_000L))
        assertNull(expired.onFrame("a", 2_100L))
        assertEquals("a", expired.onFrame("a", 2_400L))
    }

    @Test
    fun `consecutive tracker tolerates one missed frame`() {
        val t = ConsecutiveMatchTracker(requiredMatches = 2, maxMissedFrames = 1, cooldownMs = 5_000L)
        assertNull(t.onFrame("a", 0L))
        assertNull(t.onFrame(null, 300L))
        assertEquals("a", t.onFrame("a", 600L))
        // Cooldown: same student not confirmed again immediately.
        assertNull(t.onFrame("a", 900L))
        assertNull(t.onFrame("a", 1_200L))
    }

    @Test
    fun `consecutive tracker resets on two missed frames`() {
        val t = ConsecutiveMatchTracker(requiredMatches = 2, maxMissedFrames = 1, cooldownMs = 5_000L)
        assertNull(t.onFrame("a", 0L))
        assertNull(t.onFrame(null, 300L))
        assertNull(t.onFrame(null, 600L))
        assertNull(t.onFrame("a", 900L))
        assertEquals("a", t.onFrame("a", 1_200L))
    }

    @Test
    fun `quality policy rejects unusable frames`() {
        fun check(n: Int, w: Int, yaw: Float = 0f, roll: Float = 0f, pitch: Float = 0f, strict: Boolean = true) =
            FaceQualityPolicy.check(n, w, 1000, yaw, roll, pitch, strict)
        assertEquals(FaceReject.NO_FACE, check(0, 400))
        assertEquals(FaceReject.MULTIPLE_FACES, check(2, 400))
        assertEquals(FaceReject.TOO_SMALL, check(1, 130))
        assertNull(check(1, 150))
        assertNull(check(1, 400, yaw = 22f, roll = 18f, pitch = 22f))
        assertEquals(FaceReject.POSE, check(1, 400, yaw = 23f))
        assertEquals(FaceReject.POSE, check(1, 400, yaw = 35f))
        assertEquals(FaceReject.POSE, check(1, 400, roll = 35f))
        assertEquals(FaceReject.POSE, check(1, 400, pitch = 35f))
        assertNull(check(1, 400, yaw = 40f, strict = false))
        // 0.11 face ratio: too small live, acceptable in a still profile photo.
        assertEquals(FaceReject.TOO_SMALL, check(1, 110, strict = true))
        assertNull(check(1, 110, strict = false))
        assertNull(check(1, 400))
    }

    @Test
    fun `face scan request carries mode and student id only`() {
        val json = Json
        val face = json.encodeToString(ScanAttendanceRequest.forFace("abc", 0.91))
        assertTrue(face.contains("\"mode\":\"face\""))
        assertTrue(face.contains("\"student_id\":\"abc\""))
        assertTrue(!face.contains("qr_payload"))
        val qr = json.encodeToString(ScanAttendanceRequest.forQr("PAYLOAD"))
        assertTrue(qr.contains("\"qr_payload\":\"PAYLOAD\""))
        assertTrue(!qr.contains("mode"))
    }
}
