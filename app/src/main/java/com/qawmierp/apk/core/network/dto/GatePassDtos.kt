package com.qawmierp.apk.core.network.dto

import kotlinx.serialization.Serializable

// Batch 23B (APK gate-duty) shapes, matched to web main a60bc3f
// (FOLLOWUP165) routes and tests/fixtures/mobile-contract/gate-pass-*.json.
// Child-safety: pickup phone arrives masked for teachers and is displayed
// exactly as returned — never unmasked client-side, never sent back.
// No override / free-text pickup fields are modelled: the APK cannot send
// them, so unauthorized pickup can only be rejected by the server.

/** Fixture gate-pass-record.json / gate-pass-checkout.json record shape. */
@Serializable
data class GatePassDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val studentId: String? = null,
    val studentName: String? = null,
    val studentRoll: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val className: String? = null,
    val date: String? = null,
    val passCode: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val pickupPersonName: String? = null,
    val pickupPersonRelation: String? = null,
    val pickupPersonPhone: String? = null,
    val status: String? = null,
    val pickedUpAt: String? = null,
    val verifiedByTeacher: String? = null
) {
    val isWaiting: Boolean get() = status == "WAITING"

    /** Bengali status label; unknown server values pass through unchanged. */
    val statusBangla: String
        get() = when (status) {
            "WAITING" -> "অপেক্ষমান"
            "PICKED_UP" -> "নিয়ে গেছেন"
            "CANCELLED" -> "বাতিল"
            else -> status ?: "-"
        }
}

/**
 * Generate request: exactly student_id + authorized_pickup_id.
 * Student name/roll/class and actor identity are server-derived;
 * pickup_person / override / stepUpToken are deliberately absent.
 */
@Serializable
data class CreateGatePassRequest(
    val student_id: String,
    val authorized_pickup_id: String
)

/** Checkout request: pass_code only. Actor identity is server-derived. */
@Serializable
data class GatePassCheckoutRequest(
    val pass_code: String
)

/** Fixture gate-pass-authorized-pickups.json read shape. Phone may be masked. */
@Serializable
data class AuthorizedPickupDto(
    val id: @Serializable(with = FlexibleStringDefaultSerializer::class) String = "",
    val name: String? = null,
    val relation: String? = null,
    val phone: String? = null,
    val isPrimaryEmergency: @Serializable(with = FlexibleBooleanSerializer::class) Boolean? = null
)

@Serializable
data class AuthorizedPickupsDto(
    val student_id: String? = null,
    val student_name: String? = null,
    val student_roll: @Serializable(with = FlexibleStringSerializer::class) String? = null,
    val class_name: String? = null,
    val authorized_pickups: @Serializable(with = AuthorizedPickupListSerializer::class) List<AuthorizedPickupDto> = emptyList()
)

/** WAITING first, then the rest; stable within each group. Pure for tests. */
fun sortGatePassesWaitingFirst(passes: List<GatePassDto>): List<GatePassDto> =
    passes.sortedBy { if (it.isWaiting) 0 else 1 }
