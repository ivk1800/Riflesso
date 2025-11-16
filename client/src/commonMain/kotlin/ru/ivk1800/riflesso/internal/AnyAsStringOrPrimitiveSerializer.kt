package ru.ivk1800.riflesso.internal

import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.descriptors.buildSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.long
import kotlinx.serialization.json.longOrNull

/**
 * A custom [KSerializer] for handling properties of type [Any].
 *
 * This serializer attempts to preserve primitive types during serialization and deserialization.
 * Primitives like `Int`, `Long`, `Double`, `Boolean`, and `String` are serialized as their corresponding
 * JSON primitive types. All other types are serialized as their `toString()` representation.
 *
 * During deserialization, it tries to decode a JSON primitive into the most specific Kotlin type
 * possible (e.g., a JSON number without a decimal point becomes an `Int` or `Long`).
 */
internal object AnyAsStringOrPrimitiveSerializer : KSerializer<Any> {
    @OptIn(InternalSerializationApi::class)
    override val descriptor: SerialDescriptor = buildSerialDescriptor("AnyValue", SerialKind.CONTEXTUAL)

    override fun serialize(encoder: Encoder, value: Any) {
        when (value) {
            is String -> encoder.encodeString(value)
            is Int -> encoder.encodeInt(value)
            is Long -> encoder.encodeLong(value)
            is Double -> encoder.encodeDouble(value)
            is Float -> encoder.encodeFloat(value)
            is Boolean -> encoder.encodeBoolean(value)
            else -> encoder.encodeString(value.toString())
        }
    }

    override fun deserialize(decoder: Decoder): Any {
        val input = decoder as? JsonDecoder
            ?: error("AnyAsStringOrPrimitiveSerializer can be used only with JSON")

        val element = input.decodeJsonElement()
        if (element !is JsonPrimitive) return element.toString()

        return when {
            element.isString -> element.content
            element.booleanOrNull != null -> element.boolean
            element.intOrNull != null -> element.int
            element.longOrNull != null -> element.long
            element.doubleOrNull != null -> element.double
            else -> element.toString()
        }
    }
}
