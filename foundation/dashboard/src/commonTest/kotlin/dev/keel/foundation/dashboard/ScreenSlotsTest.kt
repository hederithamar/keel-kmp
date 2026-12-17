package dev.keel.foundation.dashboard

import dev.keel.foundation.designsystem.model.CardModel
import dev.keel.foundation.designsystem.model.InfoRowModel
import dev.keel.foundation.sdui.home.CardListSection
import dev.keel.foundation.sdui.home.HomeSection
import dev.keel.foundation.sdui.home.InfoRowSection
import dev.keel.foundation.sdui.home.SlotSection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

class ScreenSlotsTest {
    private val orders = object : ScreenSlot {
        override val slot = "orders.mine"
        override val changes: Flow<Unit> = emptyFlow()
        override fun sections(sectionId: String): List<HomeSection> =
            listOf(CardListSection(id = sectionId, items = listOf(CardModel(title = "Pedido"))))
    }
    private val row = InfoRowSection(id = "hoy", row = InfoRowModel(title = "Hoy"))
    private val layout = ScreenLayout(
        chrome = SimpleChrome(title = ""),
        sections = listOf(row, SlotSection(id = "mis-pedidos", slot = "orders.mine"), SlotSection(id = "otro", slot = "nadie.lo.llena")),
    )

    @Test
    fun aSlotIsFilledByItsFeatureAndKeepsItsPlace() {
        val sections = layout.withSlots(setOf(orders)).sections
        assertEquals(listOf("hoy", "mis-pedidos"), sections.map { it.id })
        assertIs<CardListSection>(sections[1])
    }

    @Test
    fun aSlotReceivesItsParams() {
        val byGroup = object : ScreenSlot {
            override val slot = "orders.group"
            override val changes: Flow<Unit> = emptyFlow()
            override fun sections(sectionId: String): List<HomeSection> = emptyList()
            override fun sections(sectionId: String, params: Map<String, String>): List<HomeSection> =
                listOf(CardListSection(id = sectionId, items = listOf(CardModel(title = params.getValue("group")))))
        }
        val raw = """
            {"schemaVersion": 1, "chrome": {"type": "simple", "title": "Ventas"}, "sections": [
              {"type": "slot", "id": "del-grupo", "slot": "orders.group", "params": {"group": "ventas"}}
            ]}
        """.trimIndent()
        val parsed = assertNotNull(ScreenLayoutParser.parse(raw, emptyMap()).layout)
        val filled = parsed.withSlots(setOf(byGroup)).sections.single() as CardListSection
        assertEquals("ventas", filled.items.single().title)
    }

    @Test
    fun anAppWithoutTheFeatureJustSkipsTheSlot() {
        assertEquals(listOf("hoy"), layout.withSlots(emptySet()).sections.map { it.id })
    }

    @Test
    fun theLayoutReadsTheSlotInItsPlace() {
        val raw = """
            {"schemaVersion": 1, "chrome": {"type": "simple", "title": "Inicio"}, "sections": [
              {"type": "info_row", "id": "hoy", "row": {"title": "Hoy"}},
              {"type": "slot", "id": "mis-pedidos", "slot": "orders.mine"}
            ]}
        """.trimIndent()
        val parsed = assertNotNull(ScreenLayoutParser.parse(raw, emptyMap()).layout)
        assertEquals("Hoy", (parsed.sections[0] as InfoRowSection).row.title)
        assertEquals("orders.mine", (parsed.sections[1] as SlotSection).slot)
    }
}
