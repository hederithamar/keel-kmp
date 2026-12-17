package dev.keel.foundation.common

import kotlin.random.Random

/**
 * The 6-letter codes for joining something with others (a group, a meeting): without letters that get
 * confused (O/0, I/1), so they can be read aloud or copied from a message. The QR carries the same code.
 */
object InviteCode {
    const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val LENGTH = 6

    fun new(random: Random = SecureRandom): String = (1..LENGTH).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("")

    /** What the person typed ("abc 234", "abc-234") as a code; null if it does not have the right form. */
    fun normalize(input: String): String? =
        input.uppercase().filter { it.isLetterOrDigit() }.takeIf { it.length == LENGTH && it.all { c -> c in ALPHABET } }

    /**
     * The code from what the camera read: the code alone, the site link (`…/meeting/?c=K7MP4Q`, `…/group/?c=…`) or
     * the app's (`com.mycompany.myapp://meeting/K7MP4Q`). With [route] ("group", "meeting") only that route's link counts:
     * a meeting's QR is not looked up as a group. Null if the QR is something else.
     */
    fun fromScan(text: String, route: String? = null): String? {
        val clean = text.trim()
        if (clean.length <= LENGTH + 2) return normalize(clean)
        val path = clean.substringBefore('?').trimEnd('/').split('/')
        val param = Regex("[?&]c=([A-Za-z0-9]+)").find(clean)?.groupValues?.get(1)
        // In the path, only if it already comes as a code (uppercase): "…/search" is not one.
        val inPath = path.last().takeIf { param == null && it.all { c -> c in ALPHABET } }
        val code = (param ?: inPath)?.let(::normalize) ?: return null
        // The route is the link's folder (`…/group/?c=`) or the one before the code (`…://group/ABC234`).
        val linkRoute = if (param != null) path.last() else path.getOrNull(path.size - 2)
        return code.takeIf { route == null || linkRoute == route }
    }
}
