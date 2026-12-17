package dev.keel.detekt

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What Keel's rules flag and what they let through. */
class KeelRulesTest {
    private val replacements = pairs(MaterialOutsideDesignSystem.DefaultComponents)
    private val designSystem = listOf("/core/designsystem/")
    private val screen = "/repo/feature/profile/impl/src/commonMain/kotlin/ProfileScreen.kt"

    @Test
    fun aWrappedMaterialComponentInAScreenPointsToTheKeelOne() {
        assertEquals("KeelButton", materialReplacement("androidx.compose.material3.Button", screen, replacements, designSystem))
        assertEquals("KeelDialog", materialReplacement("androidx.compose.material3.AlertDialog", screen, replacements, designSystem))
    }

    @Test
    fun insideTheDesignSystemMaterialIsFine() {
        val file = "/repo/core/designsystem/src/commonMain/kotlin/KeelButton.kt"
        assertNull(materialReplacement("androidx.compose.material3.Button", file, replacements, designSystem))
    }

    @Test
    fun materialWithoutAKeelVersionIsFine() {
        assertNull(materialReplacement("androidx.compose.material3.Text", screen, replacements, designSystem))
        assertNull(materialReplacement("androidx.compose.material3.Scaffold", screen, replacements, designSystem))
    }

    @Test
    fun somethingElseWithTheSameNameIsNotMaterial() {
        assertNull(materialReplacement("dev.keel.core.designsystem.model.Card", screen, replacements, designSystem))
        assertNull(materialReplacement("Button", screen, replacements, designSystem))
    }

    @Test
    fun aBadlyWrittenPairIsIgnored() {
        assertEquals(mapOf("Button" to "KeelButton"), pairs(listOf("Button = KeelButton", "noEquals")))
    }

    private val firebase = mapOf("com.google.firebase" to listOf("/core/analytics/", "/apps/app-android/"))

    @Test
    fun aProviderSdkOutsideItsModuleIsMarked() {
        assertEquals("com.google.firebase", providerOutOfPlace("com.google.firebase.analytics.FirebaseAnalytics", screen, firebase))
    }

    @Test
    fun inItsModuleTheProviderSdkIsFine() {
        val file = "/repo/core/analytics/src/androidMain/kotlin/FirebaseAnalyticsTracker.android.kt"
        assertNull(providerOutOfPlace("com.google.firebase.analytics.FirebaseAnalytics", file, firebase))
    }

    @Test
    fun aPackageThatOnlyStartsAlikeIsNotTheProvider() {
        assertNull(providerOutOfPlace("com.google.firebaseui.Auth", screen, firebase))
        assertNull(providerOutOfPlace("dev.keel.core.domain.Profile", screen, firebase))
    }
}
