package dev.keel.foundation.dashboard

/**
 * How much the hub bar ([dev.keel.foundation.designsystem.component.KeelHubMorphBar]) has rearranged according to how much
 * of the cover is covered ([covered], 0 to 1): it starts once [MORPH_FROM] is covered and ends when it is fully covered,
 * following the finger.
 */
fun hubBarMorph(covered: Float): Float = ((covered - MORPH_FROM) / (1f - MORPH_FROM)).coerceIn(0f, 1f)

/** What the last stretch of the cover travels while the bar rearranges: around 70 dp of scroll. */
private const val MORPH_FROM = 0.75f
