package dev.keel.foundation.auth

import kotlin.test.Test
import kotlin.test.assertEquals

/** What shows on the access screen: the campaign within its dates, otherwise today's message, otherwise the usual text. */
class AuthMessageTest {
    private val daily = Triple("Today · Thursday, November 26", "We are open until eight", "Downtown branch")
    private val campaign = AuthCampaign(eyebrow = "2026 Anniversary", title = "«Firm in hope»", from = "2026-03-01", until = "2026-03-15")

    // 2026-03-10 12:00 in the app's time zone (UTC−6) (18:00 UTC).
    private val during = 1_773_165_600_000L
    // 2026-03-16 12:00 in the app's time zone (UTC−6).
    private val after = during + 6 * 86_400_000L

    @Test
    fun theCampaignOnlyShowsBetweenItsDates() {
        assertEquals("«Firm in hope»", resolveMessage(campaign, daily, during).title)
        assertEquals("«We are open until eight»", resolveMessage(campaign, daily, after).title)
    }

    @Test
    fun withoutDailyOrCampaignTheUsualText() {
        assertEquals(AuthMessage.Default, resolveMessage(null, null, during))
        assertEquals("Today · Thursday, November 26", resolveMessage(null, daily, during).eyebrow)
    }

    @Test
    fun aCampaignWithoutDatesIsIgnored() {
        assertEquals("«We are open until eight»", resolveMessage(campaign.copy(from = null, until = null), daily, during).title)
    }
}
