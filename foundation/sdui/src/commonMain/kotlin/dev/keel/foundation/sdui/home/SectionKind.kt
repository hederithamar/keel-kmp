package dev.keel.foundation.sdui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.keel.foundation.designsystem.component.KeelCardListSkeleton
import kotlin.reflect.KClass
import kotlinx.serialization.KSerializer

/**
 * A section type of the project's own, next to the ones the base brings ([BaseSection]). The project writes its class
 * (`@Serializable @SerialName("my_type") data class MySection(...) : HomeSection`), says how it is drawn here and
 * contributes it to the app's graph:
 *
 * ```
 * @ContributesIntoSet(AppScope::class, binding = binding<SectionKind<*>>())
 * @Inject
 * class MySectionKind : SectionKind<MySection>(MySection::class, MySection.serializer()) {
 *     @Composable
 *     override fun Content(section: MySection, onAction: (String) -> Unit, modifier: Modifier) { ... }
 *
 *     override fun without(section: MySection, hidden: (String) -> Boolean) = section.takeUnless { hidden.covers(it.action) }
 * }
 * ```
 *
 * The server sends it like any other section, with its "type". Apps that do not have it installed omit it, as with any
 * unknown type. A project type cannot take the name of a base one: the base one wins.
 */
abstract class SectionKind<T : HomeSection>(val type: KClass<T>, val serializer: KSerializer<T>) {
    /** The JSON "type": the class's @SerialName. */
    val name: String get() = serializer.descriptor.serialName

    /** Its rows enter one after another on their own; then the section does not appear as a whole. */
    open val cascadesInside: Boolean get() = false

    /** How much it takes up, roughly, when the screen is split in two columns: 1 a row, 2 a card or carousel, 3 a list. */
    open val columnWeight: Int get() = 2

    /**
     * The [section] without what opens something [hidden]; null if nothing is left. Piece by piece, never the whole card
     * because of one of its rows (`SectionReach.kt`, with `covers` and `keep` for the usual cases).
     */
    abstract fun without(section: T, hidden: (action: String) -> Boolean): T?

    /** Draws the section. [onAction] receives the opaque action of the tapped element. */
    @Composable
    abstract fun Content(section: T, onAction: (String) -> Unit, modifier: Modifier)

    /** What shows while it loads, with the same shape. */
    @Composable
    open fun Skeleton(section: T, modifier: Modifier) {
        KeelCardListSkeleton(modifier)
    }
}

/**
 * Another way to draw one of the base's section types ([BaseSection]) in this project: the same section, with what
 * the server already publishes, dressed in its own way. [Content] gets [base], which draws the base's: the project
 * uses it for whatever does not change (a `layout` that is not its own). It is contributed like a [SectionKind]:
 *
 * ```
 * @ContributesIntoSet(AppScope::class, binding = binding<SectionStyle<*>>())
 * @Inject
 * class MyCarousel : SectionStyle<ArticleCarouselSection>(ArticleCarouselSection::class) {
 *     @Composable
 *     override fun Content(section: ArticleCarouselSection, onAction: (String) -> Unit, modifier: Modifier, base: @Composable (Modifier) -> Unit) {
 *         if (section.layout == "mine") { ... } else base(modifier)
 *     }
 * }
 * ```
 */
abstract class SectionStyle<T : BaseSection>(val type: KClass<T>) {
    @Composable
    abstract fun Content(section: T, onAction: (String) -> Unit, modifier: Modifier, base: @Composable (Modifier) -> Unit)
}

/**
 * The project's section types the app has installed. The app fills it when it opens
 * (`foundation:dashboard` › `SectionKindsInitializer`, with every [SectionKind] of the graph); the parser and the renderer
 * read it. A test or a preview installs what it needs with [install].
 */
object SectionKinds {
    @kotlin.concurrent.Volatile
    private var byName: Map<String, SectionKind<*>> = emptyMap()

    /** The base's own types, which a project type cannot replace. */
    private val baseNames: Set<String> by lazy {
        val descriptor = BaseSection.serializer().descriptor
        // A sealed serializer's second element lists its subclasses by their serial name.
        val subclasses = descriptor.getElementDescriptor(1)
        (0 until subclasses.elementsCount).map { subclasses.getElementName(it) }.toSet()
    }

    @kotlin.concurrent.Volatile
    private var styles: List<SectionStyle<*>> = emptyList()

    /** Replaces the installed types with [kinds]. */
    fun install(kinds: Collection<SectionKind<*>>) {
        byName = kinds.filter { it.name !in baseNames }.associateBy { it.name }
    }

    /** Replaces the project's ways of drawing the base's types with [styles] (one per type: the first one wins). */
    fun installStyles(styles: Collection<SectionStyle<*>>) {
        this.styles = styles.distinctBy { it.type }
    }

    /** The type that reads the JSON "type" [name], if the project installed one. */
    internal fun named(name: String?): SectionKind<*>? = name?.let { byName[it] }

    /** The type of [section], if it is one of the project's. */
    @Suppress("UNCHECKED_CAST")
    fun of(section: HomeSection): SectionKind<HomeSection>? =
        byName.values.firstOrNull { it.type.isInstance(section) } as SectionKind<HomeSection>?

    /** The project's own way to draw [section], one of the base's types, if it installed one. */
    @Suppress("UNCHECKED_CAST")
    fun styleOf(section: BaseSection): SectionStyle<BaseSection>? =
        styles.firstOrNull { it.type.isInstance(section) } as SectionStyle<BaseSection>?
}
