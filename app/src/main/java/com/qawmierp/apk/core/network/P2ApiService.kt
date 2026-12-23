package com.qawmierp.apk.core.network

import com.qawmierp.apk.core.network.dto.*
import retrofit2.Response
import retrofit2.http.*

/**
 * Batch 22B bindings. Scope/permission is enforced server-side (teacher
 * class/subject scope, guardian linked-child, admin read); the client never
 * widens it and surfaces the server message on denial.
 */
interface P2ApiService {

    // Teacher: assignments / syllabus (metadata store, scope-guarded writes)
    @GET("assignments")
    suspend fun getAssignments(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
        @Query("search") search: String? = null
    ): Response<ApiResponse<List<AssignmentDto>>>

    @POST("assignments")
    suspend fun createAssignment(
        @Body request: AssignmentRequest
    ): Response<ApiResponse<AssignmentDto>>

    @PATCH("assignments/{id}")
    suspend fun updateAssignment(
        @Path("id") id: String,
        @Body request: AssignmentRequest
    ): Response<ApiResponse<AssignmentDto>>

    @GET("syllabus")
    suspend fun getSyllabuses(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
        @Query("search") search: String? = null
    ): Response<ApiResponse<List<SyllabusDto>>>

    @POST("syllabus")
    suspend fun createSyllabus(
        @Body request: SyllabusRequest
    ): Response<ApiResponse<SyllabusDto>>

    @PATCH("syllabus/{id}")
    suspend fun updateSyllabus(
        @Path("id") id: String,
        @Body request: SyllabusRequest
    ): Response<ApiResponse<SyllabusDto>>

    // Pickers for admin callers (teacher callers use the teacher portal).
    @GET("classes")
    suspend fun getClasses(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<ApiResponse<List<ClassDto>>>

    @GET("subjects")
    suspend fun getSubjects(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<ApiResponse<List<SubjectDto>>>

    // Teacher: marks entry (portalTeacher-scoped on the server)
    @POST("exam-results")
    suspend fun createExamResult(
        @Body request: CreateExamResultRequest
    ): Response<ApiResponse<ExamResultDto>>

    @PATCH("exam-results/{id}")
    suspend fun updateExamResult(
        @Path("id") id: String,
        @Body request: UpdateExamResultRequest
    ): Response<ApiResponse<ExamResultDto>>

    // Guardian: feedback submit + own status list (linked child only)
    @GET("parent-communication")
    suspend fun getParentFeedback(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<ApiResponse<List<ParentFeedbackDto>>>

    @POST("parent-communication")
    suspend fun createParentFeedback(
        @Body request: CreateParentFeedbackRequest
    ): Response<ApiResponse<ParentFeedbackDto>>

    // Guardian: own child's ID card / certificates (portal READ only)
    @GET("id-cards")
    suspend fun getIdCards(
        @Query("student_id") studentId: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<ApiResponse<List<IdCardDto>>>

    @GET("certificates")
    suspend fun getCertificates(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<ApiResponse<List<CertificateDto>>>

    // Noorani progress (no audio; asset decision is the director's)
    @GET("noorani")
    suspend fun getNoorani(
        @Query("student_id") studentId: String? = null
    ): Response<ApiResponse<NooraniResponseDto>>

    @POST("noorani")
    suspend fun saveNooraniProgress(
        @Body request: NooraniProgressRequest
    ): Response<ApiResponse<NooraniProgressDto>>

    // Admin read-only detail
    @GET("staff")
    suspend fun getStaff(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
        @Query("search") search: String? = null
    ): Response<ApiResponse<List<StaffDto>>>

    @GET("staff/{id}")
    suspend fun getStaffDetail(@Path("id") id: String): Response<ApiResponse<StaffDto>>

    @GET("sessions")
    suspend fun getSessions(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<ApiResponse<List<SessionDto>>>

    @GET("sessions/{id}")
    suspend fun getSessionDetail(@Path("id") id: String): Response<ApiResponse<SessionDto>>

    @GET("fee-structures")
    suspend fun getFeeStructures(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<ApiResponse<List<FeeStructureDto>>>

    @GET("fee-structures/{id}")
    suspend fun getFeeStructureDetail(
        @Path("id") id: String
    ): Response<ApiResponse<FeeStructureDto>>

    // Read only: POST fee-waivers is 409 CASHIER_APPROVAL_REQUIRED by design.
    @GET("fee-waivers")
    suspend fun getFeeWaivers(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<ApiResponse<List<FeeWaiverDto>>>
}
