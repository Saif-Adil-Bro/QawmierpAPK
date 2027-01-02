@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.qawmierp.apk.core.network.dto

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.listSerialDescriptor
import kotlinx.serialization.descriptors.mapSerialDescriptor
import kotlinx.serialization.descriptors.nullable
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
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
 * rolls as numbers, booleans as 0/1/"true", PostgREST joins as single-element
 * arrays. One such field must never break a whole portal snapshot, so these
 * serializers accept number / numeric-string / text / null tolerantly.
 * Bengali digits are normalised before numeric parsing.
 */
private fun String.toAsciiDigits(): String =
    map { ch ->
        when (ch) {
            in '০'..'৯' -> '0' + (ch - '০')
            in '٠'..'٩' -> '0' + (ch - '٠')
            else -> ch
        }
    }.joinToString("")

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
    val text = p.contentOrNull?.trim()?.toAsciiDigits()?.replace(",", "") ?: return null
    return text.toIntOrNull() ?: text.toDoubleOrNull()?.toInt()
}

private fun JsonElement?.longOrNullFlexible(): Long? {
    val p = asPrimitive() ?: return null
    if (p is JsonNull) return null
    p.longOrNull?.let { return it }
    val text = p.contentOrNull?.trim()?.toAsciiDigits()?.replace(",", "") ?: return null
    return text.toLongOrNull() ?: text.toDoubleOrNull()?.toLong()
}

private fun JsonElement?.doubleOrNullFlexible(): Double? {
    val p = asPrimitive() ?: return null
    if (p is JsonNull) return null
    p.doubleOrNull?.let { return it }
    val text = p.contentOrNull?.trim()?.toAsciiDigits()?.replace(",", "") ?: return null
    return text.toDoubleOrNull()
}

private fun JsonElement?.booleanOrNullFlexible(): Boolean? {
    val p = asPrimitive() ?: return null
    if (p is JsonNull) return null
    p.booleanOrNull?.let { return it }
    return when (p.contentOrNull?.trim()?.lowercase()) {
        "true", "1", "yes" -> true
        "false", "0", "no" -> false
        else -> null
    }
}

/** String? that also accepts numbers/booleans and keeps free text as-is. */
object FlexibleStringSerializer : KSerializer<String?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleString", PrimitiveKind.STRING).nullable

    override fun deserialize(decoder: Decoder): String? {
        val input = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeString() }.getOrNull()
        return input.decodeJsonElement().textOrNull()
    }

    override fun serialize(encoder: Encoder, value: String?) {
        if (value == null) encoder.encodeNull() else encoder.encodeString(value)
    }
}

/**
 * Non-null String that accepts strings, numbers, booleans, and null (becomes "").
 * Structural arrays/objects still fail so TolerantListSerializer skips corrupt rows
 * instead of silently turning them into blank ghost entries.
 */
object FlexibleStringDefaultSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleStringDefault", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String {
        val input = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeString() }.getOrDefault("")
        return when (val element = input.decodeJsonElement()) {
            is JsonNull -> ""
            is JsonPrimitive -> element.contentOrNull ?: ""
            else -> throw kotlinx.serialization.SerializationException(
                "Expected primitive or null for string field, found ${element::class.simpleName}"
            )
        }
    }

    override fun serialize(encoder: Encoder, value: String) = encoder.encodeString(value)
}

/** Boolean? that accepts true/false, "true"/"false", 1/0. */
object FlexibleBooleanSerializer : KSerializer<Boolean?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleBoolean", PrimitiveKind.BOOLEAN).nullable

    override fun deserialize(decoder: Decoder): Boolean? {
        val input = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeBoolean() }.getOrNull()
        return input.decodeJsonElement().booleanOrNullFlexible()
    }

    override fun serialize(encoder: Encoder, value: Boolean?) {
        if (value == null) encoder.encodeNull() else encoder.encodeBoolean(value)
    }
}

/** Non-null Boolean; unparseable/null becomes false. */
object FlexibleBooleanDefaultSerializer : KSerializer<Boolean> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleBooleanDefault", PrimitiveKind.BOOLEAN)

    override fun deserialize(decoder: Decoder): Boolean {
        val input = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeBoolean() }.getOrDefault(false)
        return input.decodeJsonElement().booleanOrNullFlexible() ?: false
    }

    override fun serialize(encoder: Encoder, value: Boolean) = encoder.encodeBoolean(value)
}

/** Int? that accepts numeric strings; free text becomes null. */
object FlexibleIntSerializer : KSerializer<Int?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleInt", PrimitiveKind.INT).nullable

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
open class FlexibleLongSerializer(private val fallback: Long = 0L) : KSerializer<Long> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleLong", PrimitiveKind.LONG)

    override fun deserialize(decoder: Decoder): Long {
        val input = decoder as? JsonDecoder
            ?: return runCatching { decoder.decodeLong() }.getOrDefault(fallback)
        return input.decodeJsonElement().longOrNullFlexible() ?: fallback
    }

    override fun serialize(encoder: Encoder, value: Long) = encoder.encodeLong(value)
}

object FlexibleLongDefaultSerializer : FlexibleLongSerializer(0L)
object FlexibleLong3600Serializer : FlexibleLongSerializer(3600L)

/** Double? that accepts numeric strings; free text becomes null. */
object FlexibleDoubleSerializer : KSerializer<Double?> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleDouble", PrimitiveKind.DOUBLE).nullable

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

/** List<Int> that accepts numeric strings / Bengali digits and drops nulls/garbage. */
object FlexibleIntListSerializer : KSerializer<List<Int>> {
    override val descriptor: SerialDescriptor = listSerialDescriptor(Int.serializer().descriptor)

    override fun deserialize(decoder: Decoder): List<Int> {
        val input = decoder as? JsonDecoder ?: return emptyList()
        val array = input.decodeJsonElement() as? JsonArray ?: return emptyList()
        return array.mapNotNull { it.intOrNullFlexible() }
    }

    override fun serialize(encoder: Encoder, value: List<Int>) {
        encoder.encodeSerializableValue(ListSerializer(Int.serializer()), value)
    }
}

/** List<String> that converts primitives to strings and drops nulls/objects. */
object FlexibleStringListSerializer : KSerializer<List<String>> {
    override val descriptor: SerialDescriptor = listSerialDescriptor(String.serializer().descriptor)

    override fun deserialize(decoder: Decoder): List<String> {
        val input = decoder as? JsonDecoder ?: return emptyList()
        val array = input.decodeJsonElement() as? JsonArray ?: return emptyList()
        return array.mapNotNull { it.textOrNull() }
    }

    override fun serialize(encoder: Encoder, value: List<String>) {
        encoder.encodeSerializableValue(ListSerializer(String.serializer()), value)
    }
}

/** List<JsonElement> that turns null / non-array into emptyList(). */
object TolerantJsonElementListSerializer : KSerializer<List<JsonElement>> {
    override val descriptor: SerialDescriptor = listSerialDescriptor(JsonElement.serializer().descriptor)

    override fun deserialize(decoder: Decoder): List<JsonElement> {
        val input = decoder as? JsonDecoder ?: return emptyList()
        return (input.decodeJsonElement() as? JsonArray)?.toList() ?: emptyList()
    }

    override fun serialize(encoder: Encoder, value: List<JsonElement>) {
        val output = encoder as? JsonEncoder
        if (output != null) output.encodeJsonElement(JsonArray(value))
        else encoder.encodeSerializableValue(ListSerializer(JsonElement.serializer()), value)
    }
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
        val output = encoder as? JsonEncoder
        if (output != null) {
            output.encodeJsonElement(
                JsonArray(value.map { output.json.encodeToJsonElement(element, it) })
            )
        } else {
            encoder.encodeSerializableValue(ListSerializer(element), value)
        }
    }
}

/**
 * Nullable tolerant list: preserves explicit JSON null as null (so callers can
 * distinguish "field absent / null on an older server" from "server sent []"),
 * while tolerantly skipping malformed items in a JSON array.
 */
class TolerantNullableListSerializer<T>(private val element: KSerializer<T>) : KSerializer<List<T>?> {
    override val descriptor: SerialDescriptor = listSerialDescriptor(element.descriptor).nullable

    override fun deserialize(decoder: Decoder): List<T>? {
        val input = decoder as? JsonDecoder ?: return null
        val elem = input.decodeJsonElement()
        if (elem is JsonNull) return null
        val array = elem as? JsonArray ?: return null
        return array.mapNotNull { item ->
            if (item is JsonNull) null
            else runCatching { input.json.decodeFromJsonElement(element, item) }.getOrNull()
        }
    }

    override fun serialize(encoder: Encoder, value: List<T>?) {
        if (value == null) {
            encoder.encodeNull()
            return
        }
        val output = encoder as? JsonEncoder
        if (output != null) {
            output.encodeJsonElement(
                JsonArray(value.map { output.json.encodeToJsonElement(element, it) })
            )
        } else {
            encoder.encodeSerializableValue(ListSerializer(element), value)
        }
    }
}

/**
 * Map<String, V> that drops malformed/null entries instead of failing the whole
 * response (e.g. Noorani progress_map with legacy or null student entries).
 */
class TolerantMapSerializer<V>(private val valueSerializer: KSerializer<V>) : KSerializer<Map<String, V>> {
    override val descriptor: SerialDescriptor =
        mapSerialDescriptor(String.serializer().descriptor, valueSerializer.descriptor)

    override fun deserialize(decoder: Decoder): Map<String, V> {
        val input = decoder as? JsonDecoder ?: return emptyMap()
        val obj = input.decodeJsonElement() as? JsonObject ?: return emptyMap()
        val out = LinkedHashMap<String, V>(obj.size)
        for ((k, v) in obj) {
            if (v is JsonNull) continue
            runCatching { input.json.decodeFromJsonElement(valueSerializer, v) }
                .getOrNull()
                ?.let { out[k] = it }
        }
        return out
    }

    override fun serialize(encoder: Encoder, value: Map<String, V>) {
        val output = encoder as? JsonEncoder
        if (output != null) {
            output.encodeJsonElement(
                JsonObject(value.mapValues { (_, v) -> output.json.encodeToJsonElement(valueSerializer, v) })
            )
        } else {
            encoder.encodeSerializableValue(MapSerializer(String.serializer(), valueSerializer), value)
        }
    }
}

/**
 * Tolerant single-object serializer for PostgREST joins that may arrive as an
 * object `{...}`, a single-element array `[{...}]`, an empty array `[]`, or
 * `null`. Never crashes the parent row if the join has an unexpected shape.
 */
class SingleOrFirstObjectSerializer<T>(private val element: KSerializer<T>) : KSerializer<T?> {
    override val descriptor: SerialDescriptor = element.descriptor.nullable

    override fun deserialize(decoder: Decoder): T? {
        val input = decoder as? JsonDecoder ?: return null
        return when (val raw = input.decodeJsonElement()) {
            is JsonNull -> null
            is JsonObject -> runCatching { input.json.decodeFromJsonElement(element, raw) }.getOrNull()
            is JsonArray -> raw.firstOrNull { it is JsonObject }?.let { first ->
                runCatching { input.json.decodeFromJsonElement(element, first) }.getOrNull()
            }
            else -> null
        }
    }

    override fun serialize(encoder: Encoder, value: T?) {
        if (value == null) encoder.encodeNull()
        else encoder.encodeSerializableValue(element, value)
    }
}

/** Tolerant list, map, and join-object serializers for portal & API DTOs. */
object StudentListSerializer : KSerializer<List<StudentDto>> by TolerantListSerializer(StudentDto.serializer())
object AttendanceListSerializer : KSerializer<List<AttendanceDto>> by TolerantListSerializer(AttendanceDto.serializer())
object StudentFeeListSerializer : KSerializer<List<StudentFeeDto>> by TolerantListSerializer(StudentFeeDto.serializer())
object FeeInvoiceListSerializer : KSerializer<List<FeeInvoiceDto>> by TolerantListSerializer(FeeInvoiceDto.serializer())
object ExamSummaryListSerializer : KSerializer<List<ExamSummaryDto>> by TolerantListSerializer(ExamSummaryDto.serializer())
object ExamResultSummaryListSerializer : KSerializer<List<ExamResultSummaryDto>> by TolerantListSerializer(ExamResultSummaryDto.serializer())
object HifzLogListSerializer : KSerializer<List<HifzLogDto>> by TolerantListSerializer(HifzLogDto.serializer())
object KitabLogListSerializer : KSerializer<List<KitabLogDto>> by TolerantListSerializer(KitabLogDto.serializer())
object RoutineListSerializer : KSerializer<List<RoutineDto>> by TolerantListSerializer(RoutineDto.serializer())
object NullableRoutineListSerializer : KSerializer<List<RoutineDto>?> by TolerantNullableListSerializer(RoutineDto.serializer())
object AssignmentListSerializer : KSerializer<List<AssignmentDto>> by TolerantListSerializer(AssignmentDto.serializer())
object AcademicHolidayListSerializer : KSerializer<List<AcademicHolidayDto>> by TolerantListSerializer(AcademicHolidayDto.serializer())
object NoticeListSerializer : KSerializer<List<NoticeDto>> by TolerantListSerializer(NoticeDto.serializer())
object SubjectSummaryListSerializer : KSerializer<List<SubjectSummaryDto>> by TolerantListSerializer(SubjectSummaryDto.serializer())
object ClassListSerializer : KSerializer<List<ClassDto>> by TolerantListSerializer(ClassDto.serializer())
object TeacherMarksSummaryListSerializer : KSerializer<List<TeacherMarksSummaryDto>> by TolerantListSerializer(TeacherMarksSummaryDto.serializer())
object TeacherExamRoutineListSerializer : KSerializer<List<TeacherExamRoutineDto>> by TolerantListSerializer(TeacherExamRoutineDto.serializer())
object ConversationParticipantListSerializer : KSerializer<List<ConversationParticipantDto>> by TolerantListSerializer(ConversationParticipantDto.serializer())
object AuthorizedPickupListSerializer : KSerializer<List<AuthorizedPickupDto>> by TolerantListSerializer(AuthorizedPickupDto.serializer())
object SyllabusChapterListSerializer : KSerializer<List<SyllabusChapterDto>> by TolerantListSerializer(SyllabusChapterDto.serializer())
object SyllabusTopicListSerializer : KSerializer<List<SyllabusTopicDto>> by TolerantListSerializer(SyllabusTopicDto.serializer())
object FeeStructureItemListSerializer : KSerializer<List<FeeStructureItemDto>> by TolerantListSerializer(FeeStructureItemDto.serializer())
object NooraniTakhtiListSerializer : KSerializer<List<NooraniTakhtiDto>> by TolerantListSerializer(NooraniTakhtiDto.serializer())
object NooraniMakhrajListSerializer : KSerializer<List<NooraniMakhrajDto>> by TolerantListSerializer(NooraniMakhrajDto.serializer())
object NooraniProgressMapSerializer : KSerializer<Map<String, NooraniProgressDto>> by TolerantMapSerializer(NooraniProgressDto.serializer())

object ClassJoinSerializer : KSerializer<ClassDto?> by SingleOrFirstObjectSerializer(ClassDto.serializer())
object ExamRefJoinSerializer : KSerializer<ExamRefDto?> by SingleOrFirstObjectSerializer(ExamRefDto.serializer())
object StudentRefJoinSerializer : KSerializer<StudentRefDto?> by SingleOrFirstObjectSerializer(StudentRefDto.serializer())
object SubjectJoinSerializer : KSerializer<SubjectDto?> by SingleOrFirstObjectSerializer(SubjectDto.serializer())
object FeeTypeRefJoinSerializer : KSerializer<FeeTypeRefDto?> by SingleOrFirstObjectSerializer(FeeTypeRefDto.serializer())
