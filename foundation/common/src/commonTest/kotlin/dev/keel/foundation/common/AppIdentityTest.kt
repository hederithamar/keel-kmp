package dev.keel.foundation.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppIdentityTest {
    @Test
    fun thePrivacyPolicyLivesOnTheSiteUnderItsPath() {
        assertTrue(AppIdentity.PRIVACY_PATH.endsWith("/"))
        assertEquals(AppIdentity.SITE_URL + AppIdentity.PRIVACY_PATH, PrivacyPolicy.URL)
    }

    @Test
    fun withoutSayingItThePolicyIsUnderPrivacyAndThereIsNoOtherSource() {
        // The base's identity.properties leaves both keys out.
        assertEquals("privacy/", AppIdentity.PRIVACY_PATH)
        assertEquals("", AppIdentity.SOURCE_SITE)
    }
}
