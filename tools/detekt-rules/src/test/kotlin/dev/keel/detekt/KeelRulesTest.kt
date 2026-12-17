package dev.keel.detekt

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What Keel's rules flag and what they let through. */
class KeelRulesTest {
    private val replacements = pairs(MaterialOutsideDesignSystem.DefaultComponents)
    private val designSystem = listOf("/foundation/designsystem/")
    private val screen = "/repo/feature/profile/impl/src/commonMain/kotlin/ProfileScreen.kt"

    @Test
    fun aWrappedMaterialComponentInAScreenPointsToTheKeelOne() {
        assertEquals("KeelButton", materialReplacement("androidx.compose.material3.Button", screen, replacements, designSystem))
        assertEquals("KeelDialog", materialReplacement("androidx.compose.material3.AlertDialog", screen, replacements, designSystem))
    }

    @Test
    fun insideTheDesignSystemMaterialIsFine() {
        val file = "/repo/foundation/designsystem/src/commonMain/kotlin/KeelButton.kt"
        assertNull(materialReplacement("androidx.compose.material3.Button", file, replacements, designSystem))
    }

    @Test
    fun materialWithoutAKeelVersionIsFine() {
        assertNull(materialReplacement("androidx.compose.material3.Text", screen, replacements, designSystem))
        assertNull(materialReplacement("androidx.compose.material3.Scaffold", screen, replacements, designSystem))
    }

    @Test
    fun somethingElseWithTheSameNameIsNotMaterial() {
        assertNull(materialReplacement("dev.keel.foundation.designsystem.model.Card", screen, replacements, designSystem))
        assertNull(materialReplacement("Button", screen, replacements, designSystem))
    }

    @Test
    fun aBadlyWrittenPairIsIgnored() {
        assertEquals(mapOf("Button" to "KeelButton"), pairs(listOf("Button = KeelButton", "noEquals")))
    }

    private val firebase = mapOf("com.google.firebase" to listOf("/foundation/analytics/", "/apps/*-android/"))

    @Test
    fun aProviderSdkOutsideItsModuleIsMarked() {
        assertEquals("com.google.firebase", providerOutOfPlace("com.google.firebase.analytics.FirebaseAnalytics", screen, firebase))
    }

    @Test
    fun inItsModuleTheProviderSdkIsFine() {
        val file = "/repo/foundation/analytics/src/androidMain/kotlin/FirebaseAnalyticsTracker.android.kt"
        assertNull(providerOutOfPlace("com.google.firebase.analytics.FirebaseAnalytics", file, firebase))
    }

    @Test
    fun aStarStandsForAnyNameInsideOneFolder() {
        val firebaseImport = "com.google.firebase.appcheck.FirebaseAppCheck"
        assertNull(providerOutOfPlace(firebaseImport, "/repo/apps/app-android/src/main/kotlin/AppCheckSetup.kt", firebase))
        assertNull(providerOutOfPlace(firebaseImport, "/repo/apps/shop-mx-android/src/main/kotlin/AppCheckSetup.kt", firebase))
        assertEquals("com.google.firebase", providerOutOfPlace(firebaseImport, "/repo/apps/shop-shared/src/commonMain/kotlin/A.kt", firebase))
        assertEquals("com.google.firebase", providerOutOfPlace(firebaseImport, "/repo/apps/x/y-android/A.kt", firebase))
    }

    @Test
    fun aPackageThatOnlyStartsAlikeIsNotTheProvider() {
        assertNull(providerOutOfPlace("com.google.firebaseui.Auth", screen, firebase))
        assertNull(providerOutOfPlace("dev.keel.foundation.domain.Profile", screen, firebase))
    }
}
