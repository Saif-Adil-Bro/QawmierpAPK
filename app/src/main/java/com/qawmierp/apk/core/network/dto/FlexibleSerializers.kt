package com.qawmierp.apk.core.network.dto

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.listSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

/**
 * Server fields are not always the type the DTO expects: kitab page_from is
 * free text on the web ("মদ্দে লাযীম"), amounts can arrive as numeric strings,
 * rolls as numbers. One such field must never break a whole portal snapshot,
 * so these serializers accept number / numeric-string / text / null.
 * Bengali digits are normalised before numeric parsing.
 */
private fun String.toAsciiDigits(): String =
    map { ch -> if (ch in '০'..'৯') '0' + (ch - '০') else ch }.joinToString("")

private fun JsonElement?.asPrimitive(): JsonPrimitive? = this as? JsonPrimitive

private fun JsonElement?.textOrNull(): String? {
    val p = asPrimitive() ?: return null
    if (p is JsonNull) return null
    return p.contentOrNull?.takeIf { it.isNotBlank() }
}

private fun JsonElement?.intOrNullFlexible(): Int? {
    val p = asPrimitive() ?: return null
    if (p is JsonNull) return null
    p.intOrNull?.let { return it }
    val text = p.contentOrNull?.trim()?.toAsciiDigits() ?: return null
    return text.toIntOrNull() ?: text.toDoubleOrNull()?.toInt()
}

private fun JsonElement?.longOrNullFlexible(): Long? {
    val p = asPrimitive() ?: return null
    if (p is JsonNull) return null
    p.longOrNull?.let { return it }
    val text = p.contentOrNull?.trim()?.toAsciiDigits() ?: return null
    return text.toLongOrNull() ?: text.toDoubleOrNull()?.toLong()
}

private fun JsonElement?.doubleOrNullFlexible(): Double? {
    val p = asPrimitive() ?: return null
    if (p is JsonNull) return null
    p.doubleOrNull?.let { return it }
    val text = p.contentOrNull?.trim()?.toAsciiDigits()?.replace(",", "") ?: return null
    return text.toDoubleOrNull()
}

/** String? that also accepts numbers/booleans and keeps free text as-is. */
object FlexibleStringSerializer : KSerializer<String?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleString", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String? {
        val input = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeString() }.getOrNull()
        return input.decodeJsonElement().textOrNull()
    }

    override fun serialize(encoder: Encoder, value: String?) {
        if (value == null) encoder.encodeNull() else encoder.encodeString(value)
    }
}

/** Int? that accepts numeric strings; free text becomes null. */
object FlexibleIntSerializer : KSerializer<Int?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleInt", PrimitiveKind.INT)

    override fun deserialize(decoder: Decoder): Int? {
        val input = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeInt() }.getOrNull()
        return input.decodeJsonElement().intOrNullFlexible()
    }

    override fun serialize(encoder: Encoder, value: Int?) {
        if (value == null) encoder.encodeNull() else encoder.encodeInt(value)
    }
}

/** Non-null Int; anything unparseable becomes 0 instead of failing. */
object FlexibleIntDefaultSerializer : KSerializer<Int> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleIntDefault", PrimitiveKind.INT)

    override fun deserialize(decoder: Decoder): Int {
        val input = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeInt() }.getOrDefault(0)
        return input.decodeJsonElement().intOrNullFlexible() ?: 0
    }

    override fun serialize(encoder: Encoder, value: Int) = encoder.encodeInt(value)
}

/** Long with a fallback (auth expiry fields). */
class FlexibleLongSerializer(private val fallback: Long = 0L) : KSerializer<Long> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleLong", PrimitiveKind.LONG)

    override fun deserialize(decoder: Decoder): Long {
        val input = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeLong() }.getOrDefault(fallback)
        return input.decodeJsonElement().longOrNullFlexible() ?: fallback
    }

    override fun serialize(encoder: Encoder, value: Long) = encoder.encodeLong(value)
}

/** Double? that accepts numeric strings; free text becomes null. */
object FlexibleDoubleSerializer : KSerializer<Double?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleDouble", PrimitiveKind.DOUBLE)

    override fun deserialize(decoder: Decoder): Double? {
        val input = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeDouble() }.getOrNull()
        return input.decodeJsonElement().doubleOrNullFlexible()
    }

    override fun serialize(encoder: Encoder, value: Double?) {
        if (value == null) encoder.encodeNull() else encoder.encodeDouble(value)
    }
}

/** Non-null Double; anything unparseable becomes 0.0 instead of failing. */
object FlexibleDoubleDefaultSerializer : KSerializer<Double> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleDoubleDefault", PrimitiveKind.DOUBLE)

    override fun deserialize(decoder: Decoder): Double {
        val input = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeDouble() }.getOrDefault(0.0)
        return input.decodeJsonElement().doubleOrNullFlexible() ?: 0.0
    }

    override fun serialize(encoder: Encoder, value: Double) = encoder.encodeDouble(value)
}

/**
 * List that drops elements which fail to parse instead of failing the whole
 * snapshot — one malformed row must not blank the portal.
 */
class TolerantListSerializer<T>(private val element: KSerializer<T>) : KSerializer<List<T>> {
    override val descriptor: SerialDescriptor = listSerialDescriptor(element.descriptor)

    override fun deserialize(decoder: Decoder): List<T> {
        val input = decoder as? JsonDecoder ?: return emptyList()
        val array = input.decodeJsonElement() as? JsonArray ?: return emptyList()
        return array.mapNotNull { item ->
            if (item is JsonNull) null
            else runCatching { input.json.decodeFromJsonElement(element, item) }.getOrNull()
        }
    }

    override fun serialize(encoder: Encoder, value: List<T>) {
        val output = encoder as? kotlinx.serialization.json.JsonEncoder
        if (output != null) {
            output.encodeJsonElement(
                JsonArray(value.map { output.json.encodeToJsonElement(element, it) })
            )
        } else {
            encoder.encodeSerializableValue(
                kotlinx.serialization.builtins.ListSerializer(element), value
            )
        }
    }
}

/** Tolerant list serializers for portal snapshot rows. */
object StudentListSerializer : KSerializer<List<StudentDto>> by TolerantListSerializer(StudentDto.serializer())
object AttendanceListSerializer : KSerializer<List<AttendanceDto>> by TolerantListSerializer(AttendanceDto.serializer())
object StudentFeeListSerializer : KSerializer<List<StudentFeeDto>> by TolerantListSerializer(StudentFeeDto.serializer())
object FeeInvoiceListSerializer : KSerializer<List<FeeInvoiceDto>> by TolerantListSerializer(FeeInvoiceDto.serializer())
object ExamSummaryListSerializer : KSerializer<List<ExamSummaryDto>> by TolerantListSerializer(ExamSummaryDto.serializer())
object ExamResultSummaryListSerializer : KSerializer<List<ExamResultSummaryDto>> by TolerantListSerializer(ExamResultSummaryDto.serializer())
object HifzLogListSerializer : KSerializer<List<HifzLogDto>> by TolerantListSerializer(HifzLogDto.serializer())
object KitabLogListSerializer : KSerializer<List<KitabLogDto>> by TolerantListSerializer(KitabLogDto.serializer())
object RoutineListSerializer : KSerializer<List<RoutineDto>> by TolerantListSerializer(RoutineDto.serializer())
object AssignmentListSerializer : KSerializer<List<AssignmentDto>> by TolerantListSerializer(AssignmentDto.serializer())
object AcademicHolidayListSerializer : KSerializer<List<AcademicHolidayDto>> by TolerantListSerializer(AcademicHolidayDto.serializer())
object NoticeListSerializer : KSerializer<List<NoticeDto>> by TolerantListSerializer(NoticeDto.serializer())
object SubjectSummaryListSerializer : KSerializer<List<SubjectSummaryDto>> by TolerantListSerializer(SubjectSummaryDto.serializer())
object ClassListSerializer : KSerializer<List<ClassDto>> by TolerantListSerializer(ClassDto.serializer())
