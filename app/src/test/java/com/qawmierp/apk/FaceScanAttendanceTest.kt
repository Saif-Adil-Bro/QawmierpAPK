package com.qawmierp.apk

import com.qawmierp.apk.core.face.ConsecutiveMatchTracker
import com.qawmierp.apk.core.face.FACE_CHIP_SIZE
import com.qawmierp.apk.core.face.FaceDescriptorExtractor
import com.qawmierp.apk.core.face.FaceEmbeddingCodec
import com.qawmierp.apk.core.face.FaceMatcher
import com.qawmierp.apk.core.face.FaceQualityPolicy
import com.qawmierp.apk.core.face.FaceReject
import com.qawmierp.apk.core.face.FaceTemplate
import com.qawmierp.apk.core.face.FaceVectorMath
import com.qawmierp.apk.core.network.dto.ScanAttendanceRequest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.sqrt

class FaceScanAttendanceTest {
    private val engine = "test_engine"

    private fun vec(vararg v: Float) = FaceVectorMath.l2Normalize(floatArrayOf(*v))

    private fun chip(seed: Long): IntArray {
        val r = Random(seed)
        return IntArray(FACE_CHIP_SIZE * FACE_CHIP_SIZE) {
            val g = r.nextInt(256)
            (0xFF shl 24) or (g shl 16) or (g shl 8) or g
        }
    }

    private val geometry = FloatArray(5) { 0.5f + it * 0.05f }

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
    fun `descriptor is deterministic and unit length`() {
        val px = chip(1)
        val a = FaceDescriptorExtractor.extractFromChip(px, FACE_CHIP_SIZE, FACE_CHIP_SIZE, geometry)
        val b = FaceDescriptorExtractor.extractFromChip(px, FACE_CHIP_SIZE, FACE_CHIP_SIZE, geometry)
        assertNotNull(a)
        assertNotNull(b)
        assertEquals(FaceDescriptorExtractor.DIMENSION, a!!.size)
        assertEquals(a.toList(), b!!.toList())
        val norm = sqrt(a.fold(0.0) { acc, x -> acc + x * x })
        assertEquals(1.0, norm, 1e-3)
        assertEquals(1.0f, FaceVectorMath.cosine(a, b), 1e-4f)
    }

    @Test
    fun `descriptor rejects wrong chip size or geometry`() {
        assertNull(FaceDescriptorExtractor.extractFromChip(IntArray(10), 2, 5, geometry))
        assertNull(FaceDescriptorExtractor.extractFromChip(chip(2), FACE_CHIP_SIZE, FACE_CHIP_SIZE, FloatArray(2)))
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
    fun `matcher enforces similarity threshold`() {
        val templates = listOf(FaceTemplate("a", vec(1f, 0f), engine))
        assertNull(FaceMatcher.match(vec(0f, 1f), engine, templates, setOf("a")))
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
    fun `tracker needs consecutive agreeing frames then cools down`() {
        val t = ConsecutiveMatchTracker(requiredFrames = 2, windowMs = 2_000L, cooldownMs = 5_000L)
        assertNull(t.onFrame("a", 0L))
        assertEquals("a", t.onFrame("a", 300L))
        assertNull(t.onFrame("a", 600L))
        assertNull(t.onFrame("a", 900L))
        assertNull(t.onFrame("a", 6_000L))
        assertEquals("a", t.onFrame("a", 6_300L))
    }

    @Test
    fun `tracker resets on interruption or a different student`() {
        val t = ConsecutiveMatchTracker(requiredFrames = 2, windowMs = 2_000L, cooldownMs = 5_000L)
        assertNull(t.onFrame("a", 0L))
        assertNull(t.onFrame(null, 100L))
        assertNull(t.onFrame("a", 200L))
        assertNull(t.onFrame("b", 300L))
        assertEquals("b", t.onFrame("b", 400L))
    }

    @Test
    fun `quality policy rejects unusable frames`() {
        fun check(n: Int, w: Int, yaw: Float = 0f, roll: Float = 0f, pitch: Float = 0f, strict: Boolean = true) =
            FaceQualityPolicy.check(n, w, 1000, yaw, roll, pitch, strict)
        assertEquals(FaceReject.NO_FACE, check(0, 400))
        assertEquals(FaceReject.MULTIPLE_FACES, check(2, 400))
        assertEquals(FaceReject.TOO_SMALL, check(1, 50))
        assertEquals(FaceReject.POSE, check(1, 400, yaw = 40f))
        assertEquals(FaceReject.POSE, check(1, 400, roll = 40f))
        assertEquals(FaceReject.POSE, check(1, 400, pitch = 40f))
        assertNull(check(1, 400, yaw = 40f, strict = false))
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
