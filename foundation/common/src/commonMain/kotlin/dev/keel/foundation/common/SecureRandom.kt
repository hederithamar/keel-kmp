package dev.keel.foundation.common

import kotlin.random.Random
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Unguessable randomness, for the codes that give entry to something (groups, meetings, role invitations).
 * `Random.Default` is not suitable for that: with a few codes seen, the next ones can be calculated.
 *
 * It comes from each platform's cryptographic generator through `Uuid.random()` (SecureRandom on Android and desktop,
 * SecRandomCopyBytes on iPhone, `crypto.getRandomValues` on the web), so it needs no per-platform code. From
 * each UUID only the first 4 bytes are used, which are all random (the version and variant come after).
 *
 * Tests that need a fixed code pass their own `Random(seed)`; the app uses this one.
 */
object SecureRandom : Random() {
    @OptIn(ExperimentalUuidApi::class)
    override fun nextBits(bitCount: Int): Int {
        val b = Uuid.random().toByteArray()
        val value = (b[0].toInt() and BYTE shl 24) or (b[1].toInt() and BYTE shl 16) or (b[2].toInt() and BYTE shl 8) or (b[3].toInt() and BYTE)
        // The high bits, as kotlin.random does (0 bits → 0).
        return value.ushr(Int.SIZE_BITS - bitCount) and (-bitCount).shr(Int.SIZE_BITS - 1)
    }

    private const val BYTE = 0xFF
}
