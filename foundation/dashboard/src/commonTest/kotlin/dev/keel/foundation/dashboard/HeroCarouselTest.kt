package dev.keel.foundation.dashboard

import dev.keel.foundation.common.CivilDate
import dev.keel.foundation.designsystem.model.CampaignHeroModel
import dev.keel.foundation.designsystem.model.MediaModel
import kotlin.test.Test
import kotlin.test.assertEquals

class HeroCarouselTest {
    private fun hero(id: String, from: String? = null, until: String? = null, action: String? = "screen/$id") =
        CampaignHeroModel(id = id, media = MediaModel(), title = id, action = action, from = from, until = until)

    private val cover = hero("portada", action = "screen/portada")
    private fun day(iso: String) = CivilDate.epochDayOf(iso)!!

    @Test
    fun theCoverGoesFirstAndThenWhatIsCurrent() {
        val chrome = HubChrome(hero = cover, featured = listOf(hero("evento", "2026-12-12", "2027-01-11")))
        assertEquals(listOf("portada", "evento"), chrome.featuredOn(day("2026-12-12")).heroes.map { it.id })
        assertEquals(listOf("portada", "evento"), chrome.featuredOn(day("2027-01-11")).heroes.map { it.id })
    }

    @Test
    fun beforeOrAfterItsDatesOnlyTheCover() {
        val chrome = HubChrome(hero = cover, featured = listOf(hero("evento", "2026-12-12", "2027-01-11")))
        assertEquals(listOf("portada"), chrome.featuredOn(day("2026-12-11")).heroes.map { it.id })
        assertEquals(listOf("portada"), chrome.featuredOn(day("2027-01-12")).heroes.map { it.id })
    }

    @Test
    fun withoutTheCoverTheFeaturedOnesContinue() {
        assertEquals(listOf("evento"), HubChrome(featured = listOf(hero("evento"))).heroes.map { it.id })
    }

    @Test
    fun atMostThreeFeatured() {
        val chrome = HubChrome(hero = cover, featured = (1..5).map { hero("c$it") })
        assertEquals(1 + MAX_FEATURED, chrome.featuredOn(day("2026-12-12")).heroes.size)
    }

    @Test
    fun whatTheAppMarksGoesAfterTheLayoutWithoutRepeating() {
        val merged = withAppFeatured(listOf(hero("evento")), listOf(hero("evento-app", action = "screen/evento"), hero("campana")))
        assertEquals(listOf("evento", "campana"), merged.map { it.id })
    }

    @Test
    fun carouselGoesAroundBothWays() {
        val carousel = HeroCarousel(0)
        carousel.next(2); assertEquals(1, carousel.page)
        carousel.next(2); assertEquals(0, carousel.page)
        carousel.previous(2); assertEquals(1, carousel.page)
    }

    /** Whoever features something knows whether the home layout already features it, only while it is current. */
    @Test
    fun layoutFeaturedReadsWhatIsCurrentOnHome() {
        val raw = """{"chrome": {"type": "hub", "hero": {"id": "v", "title": "Portada", "media": {"type": "image"}},
            "featured": [{"id": "d", "title": "Evento", "media": {"type": "image"}, "action": "screen/evento-de-invierno",
            "from": "2026-12-12", "until": "2027-01-11"}]}, "sections": []}"""
        assertEquals(listOf("screen/evento-de-invierno"), layoutFeatured(raw, CivilDate.epochDayOf("2026-12-20")!!).map { it.action })
        assertEquals(emptyList(), layoutFeatured(raw, CivilDate.epochDayOf("2027-01-12")!!))
        assertEquals(emptyList(), layoutFeatured("no es json", CivilDate.epochDayOf("2026-12-20")!!))
    }
}
