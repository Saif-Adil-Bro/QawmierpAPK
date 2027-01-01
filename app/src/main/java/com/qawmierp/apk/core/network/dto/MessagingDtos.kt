package com.qawmierp.apk.core.network.dto

import kotlinx.serialization.Serializable

// Batch 25B-2 (APK messaging) shapes, matched to web FOLLOWUP167/168
// lib/messaging/types.ts + app/api/mobile/conversations routes.
// Privacy: no phone/email field is modelled anywhere here — the server
// never returns them for messaging, and the APK cannot send them.
// Identity (sender/madrasa/role) is server-derived; requests carry only
// the ids/body below. No offline queue: a failed send is shown as error.

@Serializable
data class ConversationParticipantDto(
    val user_id: String = "",
    val role: String = "",
    val name: String = "",
    val last_read_message_id: String? = null,
    val last_read_at: String? = null,
    val muted_at: String? = null
)

@Serializable
data class ConversationDto(
    val id: String = "",
    val student_id: String = "",
    val student_name: String = "",
    val student_roll: String? = null,
    val class_id: String? = null,
    val class_name: String = "",
    /** GUARDIAN_TEACHER | GUARDIAN_OFFICE */
    val type: String = "",
    val teacher_user_id: String? = null,
    val subject: String? = null,
    val last_message_id: String? = null,
    val last_message_at: String? = null,
    val last_message_preview: String? = null,
    val unread_count: @Serializable(with = FlexibleIntDefaultSerializer::class) Int = 0,
    val participants: List<ConversationParticipantDto> = emptyList(),
    val created_at: String = "",
    val updated_at: String = ""
) {
    val isOffice: Boolean get() = type == "GUARDIAN_OFFICE"

    /** Other party's display name for [myUserId]; office threads say অফিস। */
    fun counterpartName(myUserId: String?): String {
        if (isOffice) return "মাদরাসা অফিস"
        return participants.firstOrNull { it.user_id != myUserId }?.name
            ?.takeIf { it.isNotBlank() }
            ?: student_name
    }
}

/** Teacher picker row: user_id + name + role only, never phone/email. */
@Serializable
data class EligibleTeacherDto(
    val user_id: String = "",
    val name: String = "",
    val role: String = "",
    val role_label: String = ""
)

@Serializable
data class MessageDto(
    val id: String = "",
    val conversation_id: String = "",
    val sender_id: String = "",
    val sender_name: String = "",
    val sender_role: String? = null,
    val client_message_id: String? = null,
    val body: String = "",
    val attachment_url: String? = null,
    val edited_at: String? = null,
    val deleted_at: String? = null,
    val created_at: String = ""
)

/**
 * Create/find thread. The server requires the exact conversation type:
 * GUARDIAN_TEACHER when a teacher is chosen, GUARDIAN_OFFICE for the
 * office (teacher_user_id absent). Sending no type was rejected with
 * "কথোপকথনের ধরন সঠিক নয়" (2027-01-02).
 */
@Serializable
data class CreateConversationRequest(
    val student_id: String,
    /** GUARDIAN_TEACHER | GUARDIAN_OFFICE */
    val type: String,
    val teacher_user_id: String? = null
) {
    companion object {
        const val TYPE_GUARDIAN_TEACHER = "GUARDIAN_TEACHER"
        const val TYPE_GUARDIAN_OFFICE = "GUARDIAN_OFFICE"

        fun of(studentId: String, teacherUserId: String?): CreateConversationRequest =
            if (teacherUserId.isNullOrBlank()) {
                CreateConversationRequest(
                    student_id = studentId,
                    type = TYPE_GUARDIAN_OFFICE,
                    teacher_user_id = null
                )
            } else {
                CreateConversationRequest(
                    student_id = studentId,
                    type = TYPE_GUARDIAN_TEACHER,
                    teacher_user_id = teacherUserId
                )
            }
    }
}

/** Send: body + client uuid for server idempotency. Nothing else. */
@Serializable
data class SendMessageRequest(
    val body: String,
    val client_message_id: String
)

@Serializable
data class MarkReadRequest(
    val last_read_message_id: String? = null
)

/** Server lists messages newest-first; thread UI shows oldest-first. Pure for tests. */
fun messagesOldestFirst(messages: List<MessageDto>): List<MessageDto> =
    messages.sortedWith(compareBy({ it.created_at }, { it.id }))

/** Merge a polled page into shown messages, de-duped by id. Pure for tests. */
fun mergeMessages(
    existing: List<MessageDto>,
    incoming: List<MessageDto>
): List<MessageDto> {
    val byId = LinkedHashMap<String, MessageDto>()
    (existing + incoming).forEach { byId[it.id] = it }
    return messagesOldestFirst(byId.values.toList())
}
