package com.qawmierp.apk.core.network

import com.qawmierp.apk.core.network.dto.AuthorizedPickupsDto
import com.qawmierp.apk.core.network.dto.CreateGatePassRequest
import com.qawmierp.apk.core.network.dto.GatePassCheckoutRequest
import com.qawmierp.apk.core.network.dto.GatePassDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Batch 23B gate-duty bindings (web FOLLOWUP165). Scope is enforced
 * server-side: guardian/student roles are fully closed (403), restricted
 * teachers see only their class scope. Authorized-pickup WRITE stays
 * web/admin this batch, so no POST binding exists here at all — masked
 * phone values can never be sent back from the APK.
 */
interface GateApiService {

    @GET("gate-passes")
    suspend fun getTodayGatePasses(
        @Query("student_id") studentId: String? = null,
        @Query("class_id") classId: String? = null,
        @Query("status") status: String? = null
    ): Response<ApiResponse<List<GatePassDto>>>

    @POST("gate-passes")
    suspend fun createGatePass(
        @Body request: CreateGatePassRequest
    ): Response<ApiResponse<GatePassDto>>

    /** Wrong codes count toward the server lockout — never auto-retry. */
    @POST("gate-passes/checkout")
    suspend fun checkoutGatePass(
        @Body request: GatePassCheckoutRequest
    ): Response<ApiResponse<GatePassDto>>

    @GET("gate-passes/authorized-pickups")
    suspend fun getAuthorizedPickups(
        @Query("student_id") studentId: String
    ): Response<ApiResponse<AuthorizedPickupsDto>>
}
