package dev.keel.foundation.dashboard

import dev.keel.foundation.designsystem.model.MediaType
import dev.keel.foundation.sdui.home.InfoRowSection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ScreenLayoutParserTest {

    @Test
    fun simpleChromeWithHeroAndVariables() {
        val layout = assertNotNull(
            ScreenLayoutParser.parse(
                """{"chrome":{"type":"simple","title":"Mercado","hero":{"title":"Mercado","eyebrow":"Hola, {{user.firstName}}"}},
                    "sections":[{"type":"info_row","id":"i","row":{"title":"Hola"}},{"type":"nuevo","id":"x"}]}""",
                mapOf("user.firstName" to "Ana"),
            ).layout,
        )
        val chrome = layout.chrome as SimpleChrome
        assertEquals("Mercado", chrome.title)
        assertEquals("Hola, Ana", chrome.hero?.eyebrow)
        assertEquals(listOf(InfoRowSection::class), layout.sections.map { it::class })
    }

    @Test
    fun whatRequiresABranchIsRemovedWithoutOne() {
        val raw = """{"sections":[{"type":"info_row","id":"a","row":{"title":"Para todos"}},
            {"type":"info_row","id":"b","requires":"branch","row":{"title":"De tu sucursal"}}]}"""
        assertEquals(listOf("a"), ScreenLayoutParser.parse(raw, has = emptySet()).layout?.sections?.map { it.id })
        assertEquals(listOf("a", "b"), ScreenLayoutParser.parse(raw).layout?.sections?.map { it.id })
        // Also inside (a tile of the grid).
        val tiles = ScreenLayoutParser.prune(
            kotlinx.serialization.json.Json.parseToJsonElement("""{"tiles":[{"title":"Catálogo"},{"title":"Horario","requires":"branch"}]}"""),
            emptySet(),
        )
        assertEquals("""{"tiles":[{"title":"Catálogo"}]}""", tiles.toString())
    }

    @Test
    fun whatOpensAHiddenSectionIsRemoved() {
        val raw = """{"sections":[{"type":"info_row","id":"a","row":{"title":"Pedidos","action":"orders"}},
            {"type":"tile_grid","id":"b","tiles":[{"title":"Catálogo","action":"screen/catalogo"},{"title":"Ofertas","action":"offers/semana"}]}]}"""
        val hidden = { action: String -> action.startsWith("offers/semana") || action == "orders" }
        val layout = ScreenLayoutParser.parse(raw, hidden = hidden).layout
        assertEquals(listOf("b"), layout?.sections?.map { it.id })
        val tiles = ScreenLayoutParser.prune(
            kotlinx.serialization.json.Json.parseToJsonElement("""{"tiles":[{"title":"Catálogo","action":"screen/catalogo"},{"title":"Ofertas","action":"offers/semana"}]}"""),
            setOf(ScreenLayoutParser.BRANCH),
            hidden,
        )
        assertEquals("""{"tiles":[{"title":"Catálogo","action":"screen/catalogo"}]}""", tiles.toString())
    }

    @Test
    fun missingChromeIsSimpleWithoutTitle() {
        assertEquals(SimpleChrome(title = ""), ScreenLayoutParser.parse("{}").layout?.chrome)
    }

    @Test
    fun unknownChromeNewerSchemaOrInvalidJsonAreRejected() {
        assertNull(ScreenLayoutParser.parse("""{"chrome":{"type":"immersive"}}""").layout)
        assertNull(ScreenLayoutParser.parse("""{"schemaVersion":2}""").layout)
        assertNull(ScreenLayoutParser.parse("no es json").layout)
    }

    @Test
    fun hubChromeReadsHeroVerticalsAndBottomBar() {
        val chrome = ScreenLayoutParser.parse(
            """{"chrome":{"type":"hub",
                "hero":{"id":"h","media":{"type":"gif","url":null,"artwork":"🍕"},"action":"promo/x"},
                "location":{"label":"Casa","address":"Reforma 123"},
                "verticals":[{"id":"food","title":"Restaurantes","background":"#FDE7DC","action":"vertical/food"}],
                "bottomBar":{"search":{"hints":["Busca"]},"notice":{"title":"Aviso","count":3}}}}""",
        ).layout?.chrome as HubChrome
        assertEquals(MediaType.Gif, chrome.hero?.media?.type)
        assertEquals("promo/x", chrome.hero?.action)
        assertEquals("Casa", chrome.location?.label)
        assertEquals("#FDE7DC", chrome.verticals.single().background?.hex)
        assertEquals(listOf("Busca"), chrome.bottomBar.search?.hints)
        assertEquals(3, chrome.bottomBar.notice?.count)
    }

    @Test
    fun hubHeroIsOptionalAndUnknownMediaFallsBackToImage() {
        val withHero = ScreenLayoutParser.parse("""{"chrome":{"type":"hub","hero":{"id":"h","media":{"type":"hologram","url":"x"}}}}""")
        assertEquals(MediaType.Image, (withHero.layout?.chrome as HubChrome).hero?.media?.type)
        assertNull((ScreenLayoutParser.parse("""{"chrome":{"type":"hub"}}""").layout?.chrome as HubChrome).hero)
    }

    @Test
    fun hubWithTitleKeepsTheNameAndTheHeroBringsAvatarAndChips() {
        val chrome = ScreenLayoutParser.parse(
            """{"chrome":{"type":"hub","title":"{{user.name|Perfil}}",
                "hero":{"id":"perfil","media":{"type":"image"},"avatar":"{{user.initial|}}","title":"{{user.name|}}",
                "details":[{"icon":"pin","text":"Centro"}],"detailsStyle":"chips"}}}""",
            mapOf("user.name" to "Ana López", "user.initial" to "A"),
        ).layout?.chrome as HubChrome
        assertEquals("Ana López", chrome.title)
        assertEquals("A", chrome.hero?.avatar)
        assertEquals("chips", chrome.hero?.detailsStyle)
        // Without a title, the usual hub (the location).
        assertNull((ScreenLayoutParser.parse("""{"chrome":{"type":"hub"}}""").layout?.chrome as HubChrome).title)
    }
}
