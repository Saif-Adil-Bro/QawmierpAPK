package com.qawmierp.apk

import com.qawmierp.apk.core.network.ApiResponse
import com.qawmierp.apk.core.network.dto.ConversationDto
import com.qawmierp.apk.core.network.dto.CreateConversationRequest
import com.qawmierp.apk.core.network.dto.EligibleTeacherDto
import com.qawmierp.apk.core.network.dto.MessageDto
import com.qawmierp.apk.core.network.dto.SendMessageRequest
import com.qawmierp.apk.core.network.dto.mergeMessages
import com.qawmierp.apk.core.network.dto.messagesOldestFirst
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 25B-2 pins: web FOLLOWUP167/168 conversations API. Requests carry
 * only student/teacher ids or body+client uuid — no phone/email, no
 * client identity (sender/madrasa/role are server-derived), and DTOs
 * model no phone/email field at all.
 */
class MessagingContractTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun `teacher conversation sends exact GUARDIAN_TEACHER type`() {
        val request = json.encodeToString(
            CreateConversationRequest.of(studentId = "stu-1", teacherUserId = "usr-t1")
        )
        assertTrue(request.contains("\"student_id\":\"stu-1\""))
        assertTrue(request.contains("\"type\":\"GUARDIAN_TEACHER\""))
        assertTrue(request.contains("\"teacher_user_id\":\"usr-t1\""))
        for (key in listOf(
            "phone", "email", "sender_id", "madrasa_id", "role",
            "student_name", "guardian_name"
        )) {
            assertFalse("must not send $key", request.contains(key))
        }
    }

    @Test
    fun `office conversation sends exact GUARDIAN_OFFICE type and omits teacher`() {
        // Server rejects a missing type ("কথোপকথনের ধরন সঠিক নয়").
        val request = json.encodeToString(
            CreateConversationRequest.of(studentId = "stu-1", teacherUserId = null)
        )
        assertTrue(request.contains("\"type\":\"GUARDIAN_OFFICE\""))
        assertFalse(request.contains("teacher_user_id"))
        // Blank teacher id is office too, never an empty-string teacher.
        val blank = json.encodeToString(
            CreateConversationRequest.of(studentId = "stu-1", teacherUserId = "  ")
        )
        assertTrue(blank.contains("\"type\":\"GUARDIAN_OFFICE\""))
        assertFalse(blank.contains("teacher_user_id"))
    }

    @Test
    fun `send message carries only body and client uuid`() {
        val request = json.encodeToString(
            SendMessageRequest(body = "আসসালামু আলাইকুম", client_message_id = "uuid-1")
        )
        assertTrue(request.contains("\"client_message_id\":\"uuid-1\""))
        for (key in listOf(
            "phone", "email", "sender_id", "madrasa_id", "attachment_url", "role"
        )) {
            assertFalse("must not send $key", request.contains(key))
        }
    }

    @Test
    fun `conversation list envelope parses with totalUnread meta`() {
        val parsed = json.decodeFromString(
            ApiResponse.serializer(
                kotlinx.serialization.builtins.ListSerializer(ConversationDto.serializer())
            ),
            """{"success":true,"message":"Success",
                "meta":{"nextCursor":null,"hasMore":false,"totalUnread":3},
                "data":[{"id":"conv-1","madrasa_id":"m-1","student_id":"stu-1",
                  "student_name":"আহমেদ আবদুল্লাহ","student_roll":"480001",
                  "class_id":"cls-1","class_name":"হিফজ","type":"GUARDIAN_TEACHER",
                  "teacher_user_id":"usr-t1","subject":null,"last_message_id":"msg-9",
                  "last_message_at":"2026-12-27T04:30:00Z",
                  "last_message_preview":"আসসালামু আলাইকুম","unread_count":3,
                  "participants":[
                    {"user_id":"usr-g1","role":"guardian","name":"অভিভাবক"},
                    {"user_id":"usr-t1","role":"teacher","name":"মাওলানা হাবিবুর রহমান"}],
                  "created_at":"2026-12-26T10:00:00Z","updated_at":"2026-12-27T04:30:00Z"}]}"""
        )
        assertEquals(3, parsed.meta?.totalUnread)
        val conv = parsed.data!!.single()
        assertEquals(3, conv.unread_count)
        assertEquals("মাওলানা হাবিবুর রহমান", conv.counterpartName("usr-g1"))
        assertFalse(conv.isOffice)
    }

    @Test
    fun `office conversation counterpart is office`() {
        val conv = ConversationDto(
            id = "c2", student_name = "আহমেদ", type = "GUARDIAN_OFFICE"
        )
        assertTrue(conv.isOffice)
        assertEquals("মাদরাসা অফিস", conv.counterpartName("usr-g1"))
    }

    @Test
    fun `teacher picker row has name and role only`() {
        val parsed = json.decodeFromString(
            EligibleTeacherDto.serializer(),
            """{"user_id":"usr-t1","name":"মাওলানা হাবিবুর রহমান",
                "role":"class_teacher","role_label":"শ্রেণি শিক্ষক"}"""
        )
        assertEquals("শ্রেণি শিক্ষক", parsed.role_label)
        val encoded = json.encodeToString(parsed)
        assertFalse(encoded.contains("phone"))
        assertFalse(encoded.contains("email"))
    }

    @Test
    fun `messages sort oldest first and merge dedupes`() {
        val newer = MessageDto(id = "m2", body = "দুই", created_at = "2026-12-27T05:00:00Z")
        val older = MessageDto(id = "m1", body = "এক", created_at = "2026-12-27T04:00:00Z")
        assertEquals(
            listOf("m1", "m2"),
            messagesOldestFirst(listOf(newer, older)).map { it.id }
        )
        val merged = mergeMessages(listOf(older, newer), listOf(newer, older))
        assertEquals(listOf("m1", "m2"), merged.map { it.id })
    }
}
