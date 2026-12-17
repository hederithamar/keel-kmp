// Generated from config/brand.toml (python3 -I tools/brand.py): do not edit by hand.
package dev.keel.foundation.designsystem.component

/** A filled shape of the logo: its path (SVG syntax, 120 box) and how solid it is. */
internal class BrandShape(val path: String, val alpha: Float)

/** The shapes of the project logo, in the order the loading light travels over them. */
internal object BrandMarkShapes {
    val all: List<BrandShape> = listOf(
        BrandShape("M33 24H47A9 9 0 0 1 56 33V47A9 9 0 0 1 47 56H33A9 9 0 0 1 24 47V33A9 9 0 0 1 33 24Z", 0.45f),
        BrandShape("M64 40A16 16 0 1 1 96 40A16 16 0 1 1 64 40Z", 1f),
        BrandShape("M73 64H87A9 9 0 0 1 96 73V87A9 9 0 0 1 87 96H73A9 9 0 0 1 64 87V73A9 9 0 0 1 73 64Z", 0.45f),
        BrandShape("M33 64H47A9 9 0 0 1 56 73V87A9 9 0 0 1 47 96H33A9 9 0 0 1 24 87V73A9 9 0 0 1 33 64Z", 0.45f),
    )
}
