package com.qawmierp.apk.core.network

import com.qawmierp.apk.core.network.dto.ConversationDto
import com.qawmierp.apk.core.network.dto.CreateConversationRequest
import com.qawmierp.apk.core.network.dto.EligibleTeacherDto
import com.qawmierp.apk.core.network.dto.MarkReadRequest
import com.qawmierp.apk.core.network.dto.MessageDto
import com.qawmierp.apk.core.network.dto.SendMessageRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Batch 25B-2 messaging bindings (web FOLLOWUP167/168). Scope is enforced
 * server-side: guardian linked-child only, teacher own-class/assigned
 * threads, cross-tenant impossible. The picker returns name+role only —
 * no phone/email binding exists here at all. Sends are live calls with a
 * client_message_id uuid; there is no offline queue and no silent retry.
 */
interface MessagingApiService {

    @GET("conversations")
    suspend fun getConversations(
        @Query("student_id") studentId: String? = null,
        @Query("limit") limit: Int = 30,
        @Query("cursor") cursor: String? = null
    ): Response<ApiResponse<List<ConversationDto>>>

    @GET("conversations/teachers")
    suspend fun getEligibleTeachers(
        @Query("student_id") studentId: String
    ): Response<ApiResponse<List<EligibleTeacherDto>>>

    /** type GUARDIAN_TEACHER (teacher chosen) or GUARDIAN_OFFICE (office). */
    @POST("conversations")
    suspend fun createConversation(
        @Body request: CreateConversationRequest
    ): Response<ApiResponse<ConversationDto>>

    @GET("conversations/{id}/messages")
    suspend fun getMessages(
        @Path("id") conversationId: String,
        @Query("limit") limit: Int = 50,
        @Query("cursor") cursor: String? = null
    ): Response<ApiResponse<List<MessageDto>>>

    @POST("conversations/{id}/messages")
    suspend fun sendMessage(
        @Path("id") conversationId: String,
        @Body request: SendMessageRequest
    ): Response<ApiResponse<MessageDto>>

    @POST("conversations/{id}/read")
    suspend fun markRead(
        @Path("id") conversationId: String,
        @Body request: MarkReadRequest = MarkReadRequest()
    ): Response<ApiResponse<MarkReadResultDto>>
}

/** markConversationRead result shape (ids/counts only). */
@kotlinx.serialization.Serializable
data class MarkReadResultDto(
    val conversation_id: String? = null,
    val last_read_message_id: String? = null,
    val unread_count: @kotlinx.serialization.Serializable(with = com.qawmierp.apk.core.network.dto.FlexibleIntSerializer::class) Int? = null
)
