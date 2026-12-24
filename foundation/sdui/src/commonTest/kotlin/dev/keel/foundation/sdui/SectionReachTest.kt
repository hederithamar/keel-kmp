package dev.keel.foundation.sdui

import dev.keel.foundation.sdui.home.HomeSection
import dev.keel.foundation.sdui.home.SduiParsing
import dev.keel.foundation.sdui.home.ShortcutCardsSection
import dev.keel.foundation.sdui.home.TabsSection
import dev.keel.foundation.sdui.home.TileGridSection
import dev.keel.foundation.sdui.home.TopicCardSection
import dev.keel.foundation.sdui.home.without
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.serialization.json.jsonArray

/** What is hidden goes away piece by piece: what it lives next to stays. */
class SectionReachTest {
    private fun read(json: String): HomeSection =
        SduiParsing.parseSections(SduiParsing.json.parseToJsonElement("[$json]").jsonArray, mutableListOf()).single()

    private fun hide(vararg actions: String): (String) -> Boolean = { it in actions }

    @Test
    fun aTitleOnlyLosesItsLink() {
        val grid = read("""{"type":"tile_grid","id":"g","header":{"title":"Shop","action":"shop"},"tiles":[{"title":"Orders","action":"orders"}]}""")
        val left = assertIs<TileGridSection>(grid.without(hide("shop")))
        assertEquals("Shop" to null, left.header?.let { it.title to it.action })
        assertEquals(1, left.tiles.size)
        assertNull(grid.without(hide("orders")))
    }

    @Test
    fun aCardKeepsItsOtherRows() {
        val card = read("""{"type":"topic_card","id":"t","card":{"title":"Help","linkLabel":"All","action":"help","chips":[{"label":"Returns","action":"returns"}]}}""")
        val left = assertIs<TopicCardSection>(card.without(hide("help")))
        assertNull(left.card.action)
        assertNull(left.card.linkLabel)
        assertEquals(listOf("Returns"), left.card.chips.map { it.label })
        assertNull(card.without(hide("help", "returns")))
    }

    @Test
    fun whatYouLastOpenedAndWhatGoesFirstAreSeparateThings() {
        val cards = read("""{"type":"shortcut_cards","id":"s","lead":{"eyebrow":"Today","title":"Delivery","action":"delivery"},
            "items":[{"title":"Orders","action":"orders","recent":{"badge":"7","text":"Shoes","action":"order/7"}}]}""")
        val left = assertIs<ShortcutCardsSection>(cards.without(hide("order/7")))
        assertNull(left.items.single().recent)
        assertEquals("Delivery", assertIs<ShortcutCardsSection>(cards.without(hide("orders"))).lead?.title)
        assertNull(cards.without(hide("orders", "delivery")))
    }

    @Test
    fun aTabWithNothingLeftGoesAway() {
        val tabs = read("""{"type":"tabs","id":"t","tabs":[
            {"id":"a","label":"A","sections":[{"type":"info_row","id":"r","row":{"title":"R","action":"r"}}]},
            {"id":"b","label":"B","sections":[{"type":"info_row","id":"s","row":{"title":"S","action":"s"}}]}]}""")
        assertEquals(listOf("b"), assertIs<TabsSection>(tabs.without(hide("r"))).tabs.map { it.id })
        assertNull(tabs.without(hide("r", "s")))
    }

    @Test
    fun whatOpensNothingIsNeverHidden() {
        val row = read("""{"type":"info_row","id":"r","row":{"title":"Just text"}}""")
        assertEquals<HomeSection?>(row, row.without { true })
    }
}
