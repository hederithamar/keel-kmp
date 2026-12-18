package dev.keel.foundation.sdui

import dev.keel.foundation.common.AppLanguage
import dev.keel.foundation.designsystem.model.OptionModel
import dev.keel.foundation.designsystem.model.Tone
import dev.keel.foundation.sdui.home.ArticleCarouselSection
import dev.keel.foundation.sdui.home.BannerCarouselSection
import dev.keel.foundation.sdui.home.CardListSection
import dev.keel.foundation.sdui.home.HomeSection
import dev.keel.foundation.sdui.home.InfoRowSection
import dev.keel.foundation.sdui.home.LiveCardSection
import dev.keel.foundation.sdui.home.NoticeStripSection
import dev.keel.foundation.sdui.home.OptionGroupSection
import dev.keel.foundation.sdui.home.SduiParsing
import dev.keel.foundation.sdui.home.SearchPromptSection
import dev.keel.foundation.sdui.home.ShortcutCardsSection
import dev.keel.foundation.sdui.home.StreamListSection
import dev.keel.foundation.sdui.home.TabsSection
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.jsonArray

class SectionsParsingTest {
    // The texts it compares come out in the app's language: fixed, so the result does not depend on the device's.
    @BeforeTest fun english() { AppLanguage.chosen = "en" }
    @AfterTest fun reset() { AppLanguage.chosen = null }


    private fun parse(sectionsJson: String, variables: Map<String, String> = emptyMap()): Pair<List<HomeSection>, List<String>> {
        val resolved = SduiParsing.resolveVariables(sectionsJson, variables)
        val skipped = mutableListOf<String>()
        val sections = SduiParsing.parseSections(SduiParsing.json.parseToJsonElement(resolved).jsonArray, skipped)
        return sections to skipped
    }

    @Test
    fun brokenUnknownOrRepeatedSectionsAreSkippedAndTheRestSurvives() {
        val (sections, skipped) = parse(
            """[
                {"type":"info_row","id":"ok","row":{"title":"Hola"}},
                {"type":"store_carousel","id":"broken"},
                {"type":"story_row","id":"stories","items":[]},
                {"type":"info_row","id":"ok","row":{"title":"Repetida"}},
                {"type":"info_row","id":"extra","row":{"title":"Nueva","futureField":1},"futureField":true}
            ]""",
        )
        assertEquals(listOf("ok", "extra"), sections.map { it.id })
        assertEquals(listOf("section store_carousel/broken", "section story_row/stories", "duplicate id: ok"), skipped)
    }

    @Test
    fun editorialSectionsParseWithDefaults() {
        val (sections, skipped) = parse(
            """[
                {"type":"article_carousel","id":"a","items":[{"id":"x","title":"Cinco ideas para tu semana"}]},
                {"type":"notice_strip","id":"n","strip":{"eyebrow":"Centro","title":"Cerramos temprano el viernes"}},
                {"type":"search_prompt","id":"s","prompt":{"eyebrow":"Catálogo","title":"¿Qué buscas?","hint":"Un producto o su número","action":"screen/catalogo"}},
                {"type":"banner_carousel","id":"b","items":[{"id":"c","title":"Temporada","tone":"accent"},{"id":"d","title":"Otro","tone":"futuro"}]}
            ]""",
        )
        assertEquals(listOf("a", "n", "s", "b"), sections.map { it.id })
        assertEquals(emptyList(), skipped)
        assertEquals(null, (sections[0] as ArticleCarouselSection).layout)
        assertEquals(false, (sections[1] as NoticeStripSection).strip.urgent)
        assertEquals("¿Qué buscas?", (sections[2] as SearchPromptSection).prompt.title)
        val banners = (sections[3] as BannerCarouselSection).items
        assertEquals(Tone.Accent, banners[0].tone)
        // A tone the app does not know falls back to the brand one, without losing the banner.
        assertEquals(Tone.Brand, banners[1].tone)
    }

    @Test
    fun variablesAreEscaped() {
        val (sections, _) = parse(
            """[{"type":"info_row","id":"a","row":{"title":"Hola {{user.firstName}}"}}]""",
            mapOf("user.firstName" to "Ana \"La Jefa\""),
        )
        assertEquals("Hola Ana \"La Jefa\"", (sections.single() as InfoRowSection).row.title)
    }

    @Test
    fun cardListParsesWithActions() {
        val (sections, _) = parse(
            """[{"type":"card_list","id":"c","header":{"title":"Pasillos"},
                "items":[{"title":"Lácteos","leading":"🧀","action":"market/aisle/dairy"},{"title":"Pan"}]}]""",
        )
        val list = sections.single() as CardListSection
        assertEquals("Pasillos", list.header?.title)
        assertEquals(listOf("market/aisle/dairy", null), list.items.map { it.action })
    }

    @Test
    fun shortcutCardsParseWithAndWithoutRecent() {
        val (sections, skipped) = parse(
            """[{"type":"shortcut_cards","id":"accesos","header":{"title":"A la mano"},
                "items":[
                    {"title":"Pedidos","subtitle":"12 este mes","icon":"list","action":"screen/pedidos",
                     "recent":{"badge":"234","text":"Entrega en Centro","action":"screen/pedido-234"}},
                    {"title":"Catálogo","icon":"book","action":"screen/catalogo","hint":"Busca por número"}
                ],
                "lead":{"eyebrow":"Hoy","title":"Entregas del día","action":"screen/hoy"}}]""",
        )
        assertEquals(emptyList(), skipped)
        val cards = sections.single() as ShortcutCardsSection
        assertEquals("A la mano", cards.header?.title)
        assertEquals("screen/hoy", cards.lead?.action)
        assertEquals("screen/pedido-234", cards.items[0].recent?.action)
        assertEquals(null, cards.items[1].recent)
        assertEquals("Busca por número", cards.items[1].hint)
    }

    @Test
    fun liveCardParsesWithItsDefaults() {
        val (sections, skipped) = parse(
            """[
                {"type":"live_card","id":"vivo","card":{"title":"Presentación de temporada","meta":"desde las 11:02","platforms":["youtube","facebook"],"platformsLabel":"YouTube y Facebook","action":"screen/en-vivo"}}
            ]""",
        )
        assertEquals(emptyList(), skipped)
        val card = (sections[0] as LiveCardSection).card
        assertEquals("Presentación de temporada", card.title)
        assertEquals(listOf("youtube", "facebook"), card.platforms)
        assertEquals("Watch now", card.ctaLabel)
        assertEquals("Live", card.liveLabel)
    }

    @Test
    fun streamListParsesWithItsRows() {
        val (sections, skipped) = parse(
            """[{"type":"stream_list","id":"anteriores","header":{"title":"Transmisiones anteriores"},
                "items":[{"title":"Presentación de temporada","meta":"28 nov · 1 h 42 min","platforms":["youtube"],"action":"screen/anterior-1"},
                         {"title":"Oculta","muted":true}]}]""",
        )
        assertEquals(emptyList(), skipped)
        val list = sections.single() as StreamListSection
        assertEquals("Transmisiones anteriores", list.header?.title)
        assertEquals(listOf("youtube"), list.items[0].platforms)
        assertEquals(true, list.items[1].muted)
        assertEquals(null, list.layout)
    }

    @Test
    fun streamListCanAskForACarousel() {
        val (sections, skipped) = parse(
            """[{"type":"stream_list","id":"previous","layout":"carousel",
                "items":[{"title":"Season opener","meta":"Nov 28","duration":"1 h 42 min","action":"screen/previous-1"}]}]""",
        )
        assertEquals(emptyList(), skipped)
        assertEquals(StreamListSection.LAYOUT_CAROUSEL, (sections.single() as StreamListSection).layout)
    }

    @Test
    fun tabsReadTheirSectionsWithTheSameTolerance() {
        val (sections, skipped) = parse(
            """[
                {"type":"tabs","id":"t","tabs":[
                    {"id":"a","label":"A","sections":[
                        {"type":"info_row","id":"a1","row":{"title":"Hola"}},
                        {"type":"hologram","id":"a2"},
                        {"type":"card_list","id":"a3","items":[{"title":"Card"}]}
                    ]},
                    {"id":"a","label":"Repetida"},
                    {"id":"b","label":"B","sections":[{"type":"info_row","id":"a1","row":{"title":"Id repetido"}}]}
                ]}
            ]""",
        )
        val tabs = sections.single() as TabsSection
        assertEquals(listOf("a", "b"), tabs.tabs.map { it.id })
        assertEquals(listOf(InfoRowSection::class, CardListSection::class), tabs.tabs[0].sections.map { it::class })
        assertEquals(emptyList(), tabs.tabs[1].sections)
        assertEquals(listOf("section hologram/a2", "duplicate id: a1"), skipped)
    }

    @Test
    fun tabsWithoutTabsAreSkipped() {
        val (sections, skipped) = parse("""[{"type":"tabs","id":"t","tabs":[]}]""")
        assertEquals(emptyList(), sections)
        assertEquals(listOf("section tabs/t"), skipped)
    }

    @Test
    fun variablesUseTheirDefaultWhenMissingOrBlank() {
        val text = SduiParsing.resolveVariables(
            """{{user.address.label|Tu dirección}} · {{user.firstName|amigo}} · {{user.tier}} · {{ user.name }}""",
            mapOf("user.firstName" to "Ana", "user.address.label" to " ", "user.name" to "Ana López"),
        )
        assertEquals("Tu dirección · Ana ·  · Ana López", text)
    }

    @Test
    fun optionGroupReadsRowsTilesAndStyles() {
        val (sections, skipped) = parse(
            """[
                {"type":"option_group","id":"tuyo","title":"Lo tuyo","layout":"tiles",
                 "items":[{"title":"Lo nuevo","tag":"profile.whats-new","count":8,"icon":"gift","tone":"streak","action":"profile/news"}]},
                {"type":"option_group","id":"cuenta","footer":"Keel 1.1.0",
                 "items":[{"title":"Avisos","value":"Todos","action":"profile/step/notices"},
                          {"title":"Cerrar sesión","style":"button","action":"profile/logout","futuro":1}]}
            ]""",
        )
        assertEquals(emptyList(), skipped)
        val tiles = sections[0] as OptionGroupSection
        assertEquals("tiles", tiles.layout)
        assertEquals(8, tiles.items.single().count)
        assertEquals("profile.whats-new", tiles.items.single().tag)
        val account = sections[1] as OptionGroupSection
        assertEquals("Keel 1.1.0", account.footer)
        assertEquals(listOf(null, OptionModel.STYLE_BUTTON), account.items.map { it.style })
        assertEquals("Todos", account.items.first().value)
    }
}
