package dev.keel.feature.profile.impl.dashboard

import dev.keel.foundation.common.Texts
import dev.keel.foundation.model.ActionUri
import dev.keel.foundation.onboarding.tips.News
import dev.keel.foundation.onboarding.tips.NewsNotice
import kotlin.test.Test
import kotlin.test.assertEquals

class NewsNoticeSlotTest {
    private val catalog = News("catalogo", "Tu catálogo de temporada", "Míralo antes que nadie", icon = "book", action = "screen/catalogo", anchor = null, dateLabel = null)

    @Test
    fun oneNewsItemSaysWhichItIsAndOpensItOnHome() {
        val strip = NewsNoticeSlot.strip(NewsNotice(catalog, 1))
        assertEquals(Texts.Profile.News.stripOne("tu catálogo de temporada"), strip.title)
        assertEquals("Míralo antes que nadie", strip.subtitle)
        assertEquals("news/show/catalogo", strip.action)
        assertEquals(NewsNoticeSlot.DISMISS, strip.dismissAction)
    }

    @Test
    fun severalSayHowManyAndLeadToWhatsNew() {
        val strip = NewsNoticeSlot.strip(NewsNotice(catalog, 3))
        assertEquals(Texts.Profile.News.stripMany(3), strip.title)
        assertEquals(Texts.Profile.News.stripMore(2, "Tu catálogo de temporada"), strip.subtitle)
        assertEquals(ActionUri.WHATS_NEW, strip.action)
    }
}
