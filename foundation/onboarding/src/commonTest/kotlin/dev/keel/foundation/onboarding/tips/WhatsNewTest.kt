package dev.keel.foundation.onboarding.tips

import dev.keel.foundation.common.SpanishCalendar
import dev.keel.foundation.common.Texts
import dev.keel.foundation.content.HostedAppUpdates
import kotlin.test.Test
import kotlin.test.assertEquals

class WhatsNewTest {
    private val today = HostedAppUpdates.epochDay("2026-12-03")!!

    @Test
    fun contentShowsOnlyInsideItsDays() {
        val catalog = ContentCatalog.parse(
            """{"schemaVersion":1,"contenido":[
              {"id":"contenido:guia:a","title":"A","line":"Guía · 8 pasos","action":"screen/a","from":"2026-11-28","until":"2026-12-28"},
              {"id":"contenido:promos:2027-01","title":"Promociones de enero","action":"screen/promos","from":"2027-01-01","until":"2027-01-31"},
              {"id":"contenido:sin-accion","title":"Sin acción","from":"2026-11-28"}]}""",
        )!!
        val shown = TipsPlanner.content(catalog, today).map { it.id }
        assertEquals(listOf("contenido:guia:a"), shown)
        assertEquals(NewsKind.Content, TipsPlanner.news(TipsPlanner.content(catalog, today).single()).kind)
    }

    @Test
    fun groupsByThisWeekAndMonth() {
        fun item(id: String, date: String, kind: NewsKind) =
            WhatsNewItem(News(id, id, "", null, "x", null, null, kind = kind, date = date), unseen = true)
        val groups = groupWhatsNew(
            listOf(item("f1", "2026-12-01", NewsKind.Feature), item("c1", "2026-11-28", NewsKind.Content), item("f2", "2026-11-20", NewsKind.Feature)),
            today,
        )
        assertEquals(listOf(Texts.Onboarding.thisWeek, SpanishCalendar.MONTHS[10].replaceFirstChar { it.uppercase() }), groups.map { it.label })
        assertEquals(listOf("f1"), groups[0].features.map { it.news.id })
        assertEquals(listOf("c1"), groups[0].content.map { it.news.id })
        assertEquals(listOf("f2"), groups[1].features.map { it.news.id })
    }

    @Test
    fun featureKeepsStepsAndButton() {
        val dto = NewsDto(id = "n", title = "T", text = "x", action = "services", steps = listOf("a", "b", "c", "d"), button = "Armar un programa")
        val news = TipsPlanner.news(dto)
        assertEquals(3, news.steps.size)
        assertEquals("Armar un programa", news.button)
    }
}
