package com.qawmierp.apk.core.face

import com.qawmierp.apk.core.network.ApiResult
import com.qawmierp.apk.core.network.QawmiApiService
import com.qawmierp.apk.core.network.dto.TeacherPortalDto
import com.qawmierp.apk.core.network.safeApiCall
import com.qawmierp.apk.core.storage.PortalCacheDao
import com.qawmierp.apk.core.storage.SessionManager
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The teacher's OWN-class roster: the same scoped portal snapshot (and the
 * same per-user offline cache key) the portal home uses — never the
 * generic whole-madrasa student list.
 */
@Singleton
class TeacherRosterSource @Inject constructor(
    private val apiService: QawmiApiService,
    private val portalCacheDao: PortalCacheDao,
    private val sessionManager: SessionManager,
    private val json: Json
) {
    suspend fun cached(): TeacherPortalDto? {
        val entity = portalCacheDao.get("teacher_portal_${sessionManager.cacheScope()}") ?: return null
        return runCatching { json.decodeFromString<TeacherPortalDto>(entity.payloadJson) }.getOrNull()
    }

    /** Null when offline / failed (caller keeps the cached roster). */
    suspend fun fresh(): TeacherPortalDto? =
        (freshResult() as? ApiResult.Success)?.data

    /** Full result so screens can show why the roster is empty instead of guessing. */
    suspend fun freshResult(): ApiResult<TeacherPortalDto> =
        safeApiCall(json) { apiService.getTeacherPortal() }
}
