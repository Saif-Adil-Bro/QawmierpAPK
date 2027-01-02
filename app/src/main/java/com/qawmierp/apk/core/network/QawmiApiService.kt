package com.qawmierp.apk.core.network

import com.qawmierp.apk.core.auth.MadrasaLookupContract
import com.qawmierp.apk.core.auth.MadrasaLookupDto
import com.qawmierp.apk.core.network.dto.*
import kotlinx.serialization.json.JsonElement
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface QawmiApiService {

    // 1. Auth
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<ApiResponse<AuthDataDto>>

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<ApiResponse<AuthDataDto>>

    // Kept intentionally: bare-client token refresh contract (TokenAuthenticator
    // currently refreshes via its own bare OkHttp call; this pins the shape).
    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshRequest): Response<ApiResponse<RefreshDataDto>>

    @GET("auth/me")
    suspend fun getMe(): Response<ApiResponse<MeDataDto>>

    // ResponseBody avoids reflecting on an unused generic DTO under R8 full mode
    // (previously erased ApiResponse<LogoutDataDto> -> ApiResponse<Object>).
    @POST("auth/logout")
    suspend fun logout(): Response<ResponseBody>

    // Batch B (FCM push): register this device's FCM token.
    // AuthInterceptor adds x-api-key + Bearer JWT, as for every other call.
    // ResponseBody uses Retrofit's built-in converter so R8 full mode can never
    // erase an unused DTO into ApiResponse<java.lang.Object> and block registration.
    @POST("push-tokens")
    suspend fun registerPushToken(
        @Body request: PushTokenRequest
    ): Response<ResponseBody>

    // Push status/test for the Settings screen: how many tokens the server
    // holds for this user, and a test send to them.
    @GET("push-tokens")
    suspend fun getPushTokenStatus(): Response<ApiResponse<PushTokenStatusDto>>

    @POST("push-tokens/test")
    suspend fun sendPushTest(): Response<ApiResponse<PushTestResultDto>>

    // Login redesign: madrasa pick before login (display only — the slug
    // never selects the tenant; see MadrasaLookupContract for the assumed
    // shape). Public like auth/login: x-api-key only, no JWT.
    @GET(MadrasaLookupContract.PATH)
    suspend fun lookupMadrasaBySlug(
        @Query("slug") slug: String
    ): Response<ApiResponse<MadrasaLookupDto>>

    @GET(MadrasaLookupContract.PATH)
    suspend fun searchMadrasas(
        @Query("search") query: String
    ): Response<ApiResponse<List<MadrasaLookupDto>>>

    // JsonElement stays tolerant to { changed: true } / minimal payloads and
    // never erases an unused DTO to Object under R8 full mode.
    @POST("auth/change-password")
    suspend fun changePassword(
        @Body request: ChangePasswordRequest
    ): Response<ApiResponse<JsonElement>>

    // 2. Dashboard & Search
    @GET("dashboard")
    suspend fun getDashboard(): Response<ApiResponse<DashboardDto>>

    @GET("search")
    suspend fun search(@Query("q") query: String): Response<ApiResponse<UniversalSearchDto>>

    // 3. Role Portals
    @GET("portal/student")
    suspend fun getStudentPortal(
        @Query("student_id") studentId: String? = null
    ): Response<ApiResponse<StudentPortalDto>>

    @GET("portal/teacher")
    suspend fun getTeacherPortal(): Response<ApiResponse<TeacherPortalDto>>

    @POST("portal/teacher")
    suspend fun submitTeacherHifz(
        @Body request: HifzPortalSubmitRequest
    ): Response<ApiResponse<List<HifzLogDto>>>

    // Teacher leave, own-only portal route (FOLLOWUP160)
    @GET("portal/teacher/leaves")
    suspend fun getTeacherLeaves(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<ApiResponse<List<LeaveDto>>>

    @POST("portal/teacher/leaves")
    suspend fun createTeacherLeave(
        @Body request: CreateLeaveRequest
    ): Response<ApiResponse<LeaveDto>>

    // Teacher scan hajira (ID-card QR -> own-class today Present + guardian push)
    @POST("portal/teacher/scan-attendance")
    suspend fun scanTeacherAttendance(
        @Body request: ScanAttendanceRequest
    ): Response<ApiResponse<ScanAttendanceResponseDto>>

    // Version check, x-api-key only (no JWT, no tenant data)
    @GET("app-version")
    suspend fun getAppVersion(): Response<ApiResponse<AppVersionDto>>

    // 4. Students (admin list)
    @GET("students")
    suspend fun getStudents(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
        @Query("search") search: String? = null,
        @Query("class_id") classId: String? = null,
        @Query("status") status: String? = null
    ): Response<ApiResponse<List<StudentDto>>>

    // 5. Attendance, Hifz, Kitab
    // Admin-only attendance list (portal teachers read today's rows from portal/teacher).
    @GET("attendance")
    suspend fun getAttendance(
        @Query("date") date: String? = null,
        @Query("student_id") studentId: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 500
    ): Response<ApiResponse<List<AttendanceDto>>>

    @POST("attendance/bulk")
    suspend fun submitBulkAttendance(
        @Body request: BulkAttendanceRequest
    ): Response<ApiResponse<BulkAttendanceResultDto>>

    @GET("hifz")
    suspend fun getHifzLogs(
        @Query("student_id") studentId: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<ApiResponse<List<HifzLogDto>>>

    @POST("hifz")
    suspend fun createHifzLog(@Body request: CreateHifzLogRequest): Response<ApiResponse<HifzLogDto>>

    @GET("kitab")
    suspend fun getKitabLogs(
        @Query("student_id") studentId: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<ApiResponse<List<KitabLogDto>>>

    @POST("kitab")
    suspend fun createKitabLog(@Body request: CreateKitabLogRequest): Response<ApiResponse<KitabLogDto>>

    // 6. Fees & Notifications
    @GET("student-fees")
    suspend fun getStudentFees(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
        @Query("student_id") studentId: String? = null
    ): Response<ApiResponse<List<StudentFeeDto>>>

    @GET("notifications")
    suspend fun getNotifications(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<ApiResponse<List<NotificationDto>>>

    @PATCH("notifications")
    suspend fun markNotifications(
        @Body request: MarkNotificationRequest
    ): Response<ApiResponse<com.qawmierp.apk.core.network.dto.MarkReadResultDto>>

}
