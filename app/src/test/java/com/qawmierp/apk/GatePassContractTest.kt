package com.qawmierp.apk

import com.qawmierp.apk.core.network.dto.AuthorizedPickupsDto
import com.qawmierp.apk.core.network.dto.CreateGatePassRequest
import com.qawmierp.apk.core.network.dto.GatePassCheckoutRequest
import com.qawmierp.apk.core.network.dto.GatePassDto
import com.qawmierp.apk.core.network.dto.sortGatePassesWaitingFirst
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Batch 23B pins: web fixtures gate-pass-record / gate-pass-checkout /
 * gate-pass-authorized-pickups (FOLLOWUP165). The APK sends only
 * student_id + authorized_pickup_id to generate and pass_code to
 * checkout — no override, no free-text pickup, no client identity,
 * and masked phone values are never sent back.
 */
class GatePassContractTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun `generate request carries only student and authorized pickup ids`() {
        val request = json.encodeToString(
            CreateGatePassRequest(
                student_id = "stu-demo-1",
                authorized_pickup_id = "ap-demo-1"
            )
        )
        assertTrue(request.contains("\"student_id\":\"stu-demo-1\""))
        assertTrue(request.contains("\"authorized_pickup_id\":\"ap-demo-1\""))
        // No override UI / free-text pickup / client identity, ever.
        for (key in listOf(
            "pickup_person", "override", "stepUpToken", "step_up_token",
            "studentName", "student_name", "studentRoll", "className",
            "teacherName", "verifiedByTeacher", "phone"
        )) {
            assertFalse("must not send $key", request.contains(key))
        }
    }

    @Test
    fun `checkout request carries only pass_code`() {
        val request = json.encodeToString(GatePassCheckoutRequest(pass_code = "GP-4821"))
        assertEquals("""{"pass_code":"GP-4821"}""", request)
        for (key in listOf("teacherName", "verifiedByTeacher", "actorName")) {
            assertFalse(request.contains(key))
        }
    }

    @Test
    fun `gate pass record fixture parses with masked phone`() {
        val parsed = json.decodeFromString(
            GatePassDto.serializer(),
            """{"id":"pass-1766300000000-ab12","studentId":"stu-demo-1",
                "studentName":"আহমদ হোসাইন","studentRoll":"1",
                "className":"হিফজ বিভাগ","date":"2026-01-15",
                "passCode":"GP-4821","pickupPersonName":"আব্দুর রহমান",
                "pickupPersonRelation":"পিতা","pickupPersonPhone":"017****344",
                "status":"WAITING"}"""
        )
        assertEquals("আহমদ হোসাইন", parsed.studentName)
        assertEquals("GP-4821", parsed.passCode)
        // Masked value is kept exactly as returned.
        assertEquals("017****344", parsed.pickupPersonPhone)
        assertTrue(parsed.isWaiting)
        assertEquals("অপেক্ষমান", parsed.statusBangla)
    }

    @Test
    fun `checkout response fixture and status labels parse`() {
        val pickedUp = json.decodeFromString(
            GatePassDto.serializer(),
            """{"id":"pass-1","studentId":"stu-demo-1","studentName":"আহমদ হোসাইন",
                "passCode":"GP-4821","pickupPersonName":"আব্দুর রহমান",
                "pickupPersonPhone":"017****344","status":"PICKED_UP",
                "pickedUpAt":"১০:৩০ AM","verifiedByTeacher":"ডেমো উস্তাদ"}"""
        )
        assertEquals("PICKED_UP", pickedUp.status)
        assertFalse(pickedUp.isWaiting)
        assertEquals("নিয়ে গেছেন", pickedUp.statusBangla)
        assertEquals("ডেমো উস্তাদ", pickedUp.verifiedByTeacher)

        val cancelled = json.decodeFromString(
            GatePassDto.serializer(),
            """{"id":"pass-2","status":"CANCELLED"}"""
        )
        assertEquals("বাতিল", cancelled.statusBangla)

        // Unknown server status passes through, never invented.
        val unknown = json.decodeFromString(
            GatePassDto.serializer(),
            """{"id":"pass-3","status":"SOMETHING_NEW"}"""
        )
        assertEquals("SOMETHING_NEW", unknown.statusBangla)
    }

    @Test
    fun `authorized pickups fixture parses masked and read-only`() {
        val parsed = json.decodeFromString(
            AuthorizedPickupsDto.serializer(),
            """{"student_id":"stu-demo-1","student_name":"আহমদ হোসাইন",
                "student_roll":"1","class_name":"হিফজ বিভাগ",
                "authorized_pickups":[
                  {"id":"ap-demo-1","name":"আব্দুর রহমান","relation":"পিতা",
                   "phone":"017****344","isPrimaryEmergency":true}]}"""
        )
        assertEquals(1, parsed.authorized_pickups.size)
        assertEquals("ap-demo-1", parsed.authorized_pickups[0].id)
        assertEquals("017****344", parsed.authorized_pickups[0].phone)
        assertEquals(true, parsed.authorized_pickups[0].isPrimaryEmergency)
    }

    @Test
    fun `waiting passes sort first and order is otherwise stable`() {
        val passes = listOf(
            GatePassDto(id = "a", status = "PICKED_UP"),
            GatePassDto(id = "b", status = "WAITING"),
            GatePassDto(id = "c", status = "CANCELLED"),
            GatePassDto(id = "d", status = "WAITING")
        )
        assertEquals(
            listOf("b", "d", "a", "c"),
            sortGatePassesWaitingFirst(passes).map { it.id }
        )
        assertTrue(sortGatePassesWaitingFirst(emptyList()).isEmpty())
    }
}
