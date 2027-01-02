package com.qawmierp.apk.core.face

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import com.qawmierp.apk.core.media.ImageUrls
import com.qawmierp.apk.core.network.dto.StudentDto
import com.qawmierp.apk.core.storage.FaceEmbeddingDao
import com.qawmierp.apk.core.storage.FaceEmbeddingEntity
import com.qawmierp.apk.core.storage.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

data class ProfilePhotoSyncSummary(
    val newlyEnrolled: Int = 0,
    val alreadyEnrolled: Int = 0,
    val noPhoto: Int = 0,
    val noFace: Int = 0,
    val downloadFailed: Int = 0
)

/**
 * Face templates live only in the local Room DB, keyed by the tenant+user
 * cache scope (same scope as the offline portal cache) and wiped on logout.
 */
@Singleton
class FaceEnrollmentRepository @Inject constructor(
    private val dao: FaceEmbeddingDao,
    private val engine: OnDeviceFaceEngine,
    private val sessionManager: SessionManager,
    @Named("BareClient") private val client: OkHttpClient
) {
    val engineVersion: String get() = engine.engineVersion

    fun enrolledFlow(): Flow<List<FaceEmbeddingEntity>> = dao.getByScopeFlow(sessionManager.cacheScope())

    suspend fun entities(): List<FaceEmbeddingEntity> = dao.getByScope(sessionManager.cacheScope())

    suspend fun templates(): List<FaceTemplate> =
        entities().filter { it.engineVersion == engine.engineVersion }.mapNotNull { e ->
            FaceEmbeddingCodec.decode(e.vectorJson)?.let { FaceTemplate(e.studentId, it, e.engineVersion) }
        }

    suspend fun syncFromProfilePhotos(students: List<StudentDto>): ProfilePhotoSyncSummary {
        val scope = sessionManager.cacheScope()
        val existing = dao.getByScope(scope)
        var enrolled = 0
        var already = 0
        var noPhoto = 0
        var noFace = 0
        var failed = 0
        for (s in students) {
            // Resolve relative / protocol-relative / spaced / http photo
            // values the same way every image surface does; data: URIs are
            // decoded locally in downloadBitmap.
            val candidates = ImageUrls.candidates(s.photo_url, sessionManager.getBaseUrl())
            if (s.id.isBlank() || candidates.isEmpty()) { noPhoto++; continue }
            // Hash the normalized primary URL so the same photo always
            // hashes the same, whatever raw form the server sent.
            val profileHash = profileSourceHash(candidates.first())
            val has = existing.any {
                it.studentId == s.id && it.source == SOURCE_PROFILE &&
                    it.sourceHash == profileHash && it.engineVersion == engine.engineVersion
            }
            if (has) { already++; continue }
            val bmp = downloadBitmap(candidates)
            if (bmp == null) { failed++; continue }
            val res = engine.extract(bmp, strictPose = false, live = false)
            bmp.recycle()
            if (res is FaceExtraction.Ok) {
                dao.deleteForStudentSource(scope, s.id, SOURCE_PROFILE)
                dao.insert(newEntity(scope, s.id, SOURCE_PROFILE, profileHash, res.embedding))
                enrolled++
            } else {
                noFace++
            }
        }
        return ProfilePhotoSyncSummary(enrolled, already, noPhoto, noFace, failed)
    }

    /** Keeps at most [MAX_CAMERA_SAMPLES] newest camera templates per student. */
    suspend fun saveCameraSample(studentId: String, embedding: FloatArray): Int {
        val scope = sessionManager.cacheScope()
        val cams = dao.getByScope(scope)
            .filter { it.studentId == studentId && it.source == SOURCE_CAMERA }
            .sortedBy { it.updatedAt }
        val overflow = cams.size - (MAX_CAMERA_SAMPLES - 1)
        if (overflow > 0) cams.take(overflow).forEach { dao.deleteById(it.id) }
        dao.insert(newEntity(scope, studentId, SOURCE_CAMERA, System.nanoTime().toString(), embedding))
        return dao.getByScope(scope).count { it.studentId == studentId && it.source == SOURCE_CAMERA }
    }

    suspend fun clearStudent(studentId: String) {
        dao.deleteForStudent(sessionManager.cacheScope(), studentId)
    }

    private fun newEntity(scope: String, studentId: String, source: String, hash: String, v: FloatArray) =
        FaceEmbeddingEntity(
            cacheScope = scope,
            studentId = studentId,
            source = source,
            sourceHash = hash,
            engineVersion = engine.engineVersion,
            vectorJson = FaceEmbeddingCodec.encode(v)
        )

    /**
     * Tries each candidate URL in order (normalized primary, then the
     * http->https alternate). A data: URI is Base64-decoded locally;
     * anything else is fetched. EXIF orientation is applied either way.
     */
    private suspend fun downloadBitmap(candidates: List<String>): Bitmap? = withContext(Dispatchers.IO) {
        for (url in candidates) {
            val bytes = runCatching {
                if (url.startsWith("data:", ignoreCase = true)) {
                    val payload = url.substringAfter(',', "")
                    if (payload.isEmpty()) null else Base64.decode(payload, Base64.DEFAULT)
                } else {
                    client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                        if (!resp.isSuccessful) return@use null
                        val body = resp.body ?: return@use null
                        if (body.contentLength() > MAX_PHOTO_BYTES) return@use null
                        body.bytes()
                    }
                }
            }.getOrNull()
            if (bytes == null || bytes.size > MAX_PHOTO_BYTES) continue
            decodeBitmapBytes(bytes)?.let { return@withContext it }
        }
        null
    }

    private fun decodeBitmapBytes(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        return applyExifOrientation(bytes, decoded)
    }

    /**
     * BitmapFactory does not apply EXIF orientation. Phone profile photos
     * are commonly stored sideways with an orientation tag; without this
     * correction ML Kit sees a rotated face and enrollment is wrong or
     * fails. Unsupported/corrupt EXIF leaves the decoded bitmap unchanged.
     */
    private fun applyExifOrientation(bytes: ByteArray, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ByteArrayInputStream(bytes).use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(90f)
                matrix.postScale(1f, -1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            else -> return bitmap
        }
        return runCatching {
            val corrected = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (corrected !== bitmap) bitmap.recycle()
            corrected
        }.getOrDefault(bitmap)
    }

    companion object {
        const val SOURCE_PROFILE = "profile_photo"
        const val SOURCE_CAMERA = "camera"
        const val MAX_CAMERA_SAMPLES = 3
        private const val MAX_PHOTO_BYTES = 8L * 1024 * 1024

        // Versioned so profile templates enrolled before EXIF correction
        // are refreshed once, without discarding camera samples.
        private fun profileSourceHash(url: String): String = "$url|exif1"
    }
}
