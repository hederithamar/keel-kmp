package dev.keel.foundation.sdui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.keel.foundation.sdui.home.HomeSection
import dev.keel.foundation.sdui.home.InfoRowSection
import dev.keel.foundation.sdui.home.SduiParsing
import dev.keel.foundation.sdui.home.without
import dev.keel.foundation.sdui.home.SectionKind
import dev.keel.foundation.sdui.home.SectionKinds
import dev.keel.foundation.sdui.home.SectionStyle
import dev.keel.foundation.sdui.home.ChipRowSection
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.jsonArray

@Serializable
@SerialName("countdown")
private data class CountdownSection(override val id: String, val days: Int) : HomeSection

private object CountdownKind : SectionKind<CountdownSection>(CountdownSection::class, CountdownSection.serializer()) {
    @Composable
    override fun Content(section: CountdownSection, onAction: (String) -> Unit, modifier: Modifier) = Unit

    override fun without(section: CountdownSection, hidden: (String) -> Boolean) = section.takeUnless { hidden("countdown") }
}

/** A section that wants to replace a base type: it must not. */
@Serializable
@SerialName("info_row")
private data class FakeInfoRow(override val id: String) : HomeSection

private object FakeInfoRowKind : SectionKind<FakeInfoRow>(FakeInfoRow::class, FakeInfoRow.serializer()) {
    @Composable
    override fun Content(section: FakeInfoRow, onAction: (String) -> Unit, modifier: Modifier) = Unit

    override fun without(section: FakeInfoRow, hidden: (String) -> Boolean) = section
}

/** The project's way of drawing a base info row. */
private object PlainInfoRow : SectionStyle<InfoRowSection>(InfoRowSection::class) {
    @Composable
    override fun Content(section: InfoRowSection, onAction: (String) -> Unit, modifier: Modifier, base: @Composable (Modifier) -> Unit) = Unit
}

class SectionKindsTest {
    @AfterTest fun reset() {
        SectionKinds.install(emptyList())
        SectionKinds.installStyles(emptyList())
    }

    private val json = """[
        {"type":"info_row","id":"row","row":{"title":"Hola"}},
        {"type":"countdown","id":"days","days":3}
    ]"""

    private fun parse(): Pair<List<HomeSection>, List<String>> {
        val skipped = mutableListOf<String>()
        return SduiParsing.parseSections(SduiParsing.json.parseToJsonElement(json).jsonArray, skipped) to skipped
    }

    @Test
    fun withoutTheKindAProjectTypeIsSkippedLikeAnyUnknownOne() {
        val (sections, skipped) = parse()
        assertEquals(listOf("row"), sections.map { it.id })
        assertEquals(listOf("section countdown/days"), skipped)
    }

    @Test
    fun anInstalledKindReadsItsTypeNextToTheBaseOnes() {
        SectionKinds.install(listOf(CountdownKind))
        val (sections, skipped) = parse()
        assertEquals(emptyList(), skipped)
        assertIs<InfoRowSection>(sections[0])
        assertEquals(CountdownSection("days", 3), sections[1])
        assertSame<Any?>(CountdownKind, SectionKinds.of(sections[1]))
        assertEquals("countdown", CountdownKind.name)
    }

    @Test
    fun aProjectTypeCannotReplaceABaseOne() {
        SectionKinds.install(listOf(FakeInfoRowKind))
        val (sections, _) = parse()
        assertIs<InfoRowSection>(sections[0])
        assertNull(SectionKinds.of(FakeInfoRow("x")))
    }

    @Test
    fun aStyleDressesOnlyItsBaseType() {
        val (sections, _) = parse()
        val row = sections.first() as InfoRowSection
        assertNull(SectionKinds.styleOf(row))
        SectionKinds.installStyles(listOf(PlainInfoRow))
        assertSame<Any?>(PlainInfoRow, SectionKinds.styleOf(row))
        assertNull(SectionKinds.styleOf(ChipRowSection("chips", items = emptyList())))
    }

    @Test
    fun aProjectTypeDecidesWhatIsLeftOfItWhenSomethingIsHidden() {
        SectionKinds.install(listOf(CountdownKind))
        val (sections, _) = parse()
        assertEquals(listOf("row", "days"), sections.without { it == "other" }.map { it.id })
        assertEquals(listOf("row"), sections.without { it == "countdown" }.map { it.id })
    }
}
