package dev.keel.foundation.dashboard

import dev.keel.foundation.designsystem.model.TileLayout
import dev.keel.foundation.designsystem.model.TileModel
import dev.keel.foundation.sdui.home.TileGridSection
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals

/** «Lo que más usas» on the «Todo» screen and the filter. */
class UsageTest {
    private fun tile(title: String, action: String) = TileModel(title = title, action = action)

    private val layout = ScreenLayout(
        schemaVersion = 1,
        chrome = SimpleChrome(title = "Todo", filter = "Filtra"),
        sections = listOf(
            TileGridSection(id = "mas-usadas", tiles = listOf(tile("Pedidos", "orders"), tile("Avisos", "notices")), layout = TileLayout.Apps, usage = true),
            TileGridSection(id = "compras", tiles = listOf(tile("Pedidos", "orders"), tile("Ofertas", "offers"))),
            TileGridSection(id = "servicios", tiles = listOf(tile("Catálogo", "vertical/catalogo"), tile("Atención", "vertical/atencion"))),
        ),
    )

    @Test
    fun aNewPersonSeesTheDefaultsAndThenWhatTheyOpenMost() {
        assertEquals(listOf("orders", "notices"), layout.withUsage(emptyMap()).usageActions())
        val counts = mapOf("vertical/atencion" to 5, "offers" to 2, "otra-cosa" to 9)
        // The most used on this screen first; the defaults fill in, without repeating; up to 4.
        assertEquals(listOf("vertical/atencion", "offers", "orders", "notices"), layout.withUsage(counts).usageActions())
    }

    @Test
    fun theCounterRemembersOnThePhone() {
        val counter = SettingsUsageCounter(MapSettings())
        repeat(3) { counter.count("offers") }
        counter.count("orders")
        assertEquals(mapOf("offers" to 3, "orders" to 1), counter.counts())
    }

    @Test
    fun theFilterIgnoresAccentsAndHidesMostUsed() {
        val found = filterTiles(layout.sections, "atencion")
        assertEquals(listOf("servicios"), found.map { it.id })
        assertEquals(listOf("Atención"), (found.single() as TileGridSection).tiles.map { it.title })
        assertEquals(layout.sections, filterTiles(layout.sections, "  "))
    }

    private fun ScreenLayout.usageActions() = (sections.first() as TileGridSection).tiles.map { it.action }
}
