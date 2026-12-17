package dev.keel.foundation.designsystem.token

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlin.jvm.JvmInline

/**
 * A color as data (ARGB), without depending on Compose.
 * In JSON it travels as "#RRGGBB" or "#AARRGGBB", which is how a server would send it.
 */
@JvmInline
@Serializable(with = ColorValueSerializer::class)
value class ColorValue(val argb: Long) {

    /** "#0F2D56" if opaque; "#AARRGGBB" if it has transparency. */
    val hex: String
        get() {
            val full = (argb and 0xFFFFFFFFL).toString(16).padStart(8, '0').uppercase()
            return if (full.startsWith("FF")) "#" + full.substring(2) else "#$full"
        }

    /** The same color with another opacity (0..1). Used to derive glass tints from the palette. */
    /** This color mixed with [other]: 0 is this one, 1 is the other. It keeps this one's transparency. */
    fun mix(other: ColorValue, amount: Float): ColorValue {
        val t = amount.coerceIn(0f, 1f)
        fun channel(shift: Int): Long {
            val a = (argb shr shift) and 0xFF
            val b = (other.argb shr shift) and 0xFF
            return (a + (b - a) * t + 0.5f).toLong()
        }
        return ColorValue((argb and 0xFF000000L) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0))
    }

    fun withAlpha(alpha: Float): ColorValue {
        val a = (alpha.coerceIn(0f, 1f) * 255 + 0.5f).toLong()
        return ColorValue((a shl 24) or (argb and 0x00FFFFFFL))
    }

    companion object {
        val Transparent = ColorValue(0x00000000L)

        /** Returns null if the text is not a valid color. */
        fun parse(raw: String): ColorValue? {
            val digits = raw.trim().removePrefix("#")
            if (digits.isEmpty() || !digits.all { it in '0'..'9' || it.lowercaseChar() in 'a'..'f' }) return null
            val value = digits.toLongOrNull(16) ?: return null
            return when (digits.length) {
                6 -> ColorValue(0xFF000000L or value)
                8 -> ColorValue(value)
                else -> null
            }
        }
    }
}

object ColorValueSerializer : KSerializer<ColorValue> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("dev.keel.foundation.designsystem.ColorValue", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: ColorValue) = encoder.encodeString(value.hex)

    override fun deserialize(decoder: Decoder): ColorValue {
        val raw = decoder.decodeString()
        return ColorValue.parse(raw) ?: throw SerializationException("Invalid color: $raw")
    }
}
