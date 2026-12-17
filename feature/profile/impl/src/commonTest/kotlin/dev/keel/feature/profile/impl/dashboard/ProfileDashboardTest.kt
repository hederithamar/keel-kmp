package dev.keel.feature.profile.impl.dashboard

import dev.keel.foundation.common.AppVersion
import dev.keel.foundation.common.AppIdentity
import dev.keel.foundation.common.Texts
import dev.keel.foundation.dashboard.HubChrome
import dev.keel.foundation.dashboard.ScreenLayoutParser
import dev.keel.foundation.designsystem.component.KeelIcons
import dev.keel.foundation.designsystem.model.OptionModel
import dev.keel.foundation.onboarding.ProfileShortcut
import dev.keel.foundation.sdui.home.OptionGroupSection
import dev.keel.foundation.sdui.home.SlotSection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Profile assembled by the server: the packaged layout is read whole and each group paints what it should. */
class ProfileDashboardTest {

    private val all = ProfileCapabilities.Capabilities(saved = true, news = true, roles = true, steps = true, hidden = true)

    private val shortcuts = listOf(
        "branch" to ProfileShortcut("Tu sucursal", "Centro", "pin"),
        "groups" to ProfileShortcut("Tus grupos", "Sin elegir", "people", chosen = false),
        "notices" to ProfileShortcut("Avisos", "Todos", "bell"),
        "animaciones" to ProfileShortcut("Animaciones", "Automáticas", "sliders"),
    )

    private fun group(group: String, can: ProfileCapabilities.Capabilities = all, unseen: Int? = 3, saved: Int = 0) =
        ProfileOptionsSlot.optionSections("s", mapOf("group" to group), can, shortcuts, unseen, saved, "2026.12.06")
            .filterIsInstance<OptionGroupSection>().singleOrNull()

    @Test
    fun bundledLayoutParsesWithTheNameInTheTopBarAndTheGroupsInOrder() {
        val vars = mapOf("user.name" to "Ana López", "user.initial" to "A", "user.email" to "ana@ejemplo.test", "user.branch.name" to "Centro")
        val result = ScreenLayoutParser.parse(ProfileDashboard.LAYOUT, vars)
        val layout = assertNotNull(result.layout)
        assertEquals(emptyList(), result.skipped)
        val chrome = layout.chrome as HubChrome
        // without a title; on top the usual bar and the segments with none chosen (the avatar
        // carries the ring). The hero says "Your profile", your name and "Change name".
        assertNull(chrome.title)
        val hero = assertNotNull(chrome.hero)
        assertEquals("Ana López", hero.title)
        assertNull(hero.ctaLabel)
        assertEquals(ProfileOptionsSlot.ACTION_NAME, hero.secondaryAction)
        // On top, your branch; under your name, what you chose (`profile.lead`), if any.
        assertEquals("Centro", chrome.location?.label)
        assertEquals("Centro · Ventas", ScreenLayoutParser.parse(ProfileDashboard.LAYOUT, vars + ("profile.lead" to "Centro · Ventas")).layout?.chrome?.let { (it as HubChrome).hero?.subtitle })
        assertEquals(listOf("inicio"), chrome.nav.map { it.id })
        assertEquals("tu", chrome.navSelected)
        assertTrue(chrome.navOverHero)
        // Order of relevance: what is yours, your branch, your role, notices, the app and, last, the account.
        val slots = layout.sections.map { it as SlotSection }
        assertTrue(slots.all { it.slot == ProfileOptionsSlot.SLOT })
        assertEquals(listOf("yours", "branch", "service", "notices", "app", "account"), slots.map { it.params["group"] })
        // With no name, the hero says "Your profile".
        assertEquals(Texts.Common.yourProfile, (ScreenLayoutParser.parse(ProfileDashboard.LAYOUT, emptyMap()).layout?.chrome as HubChrome).hero?.title)
    }

    @Test
    fun eachGroupTakesItsShortcutsAndShortValuesGoInAPill() {
        val branch = assertNotNull(group("branch"))
        assertEquals(listOf("Tu sucursal", "Tus grupos"), branch.items.map { it.title })
        // A name (your branch, your groups) goes as data even if short; "All" fits in the pill.
        assertEquals("Centro", branch.items[0].subtitle)
        assertNull(branch.items[0].value)
        assertEquals("profile/step/groups", branch.items[1].action)
        val notices = assertNotNull(group("notices"))
        assertEquals(listOf("Avisos"), notices.items.map { it.title })
        assertEquals("Todos", notices.items.single().value)
        // What is not from the branch nor notices goes to "The app", before hidden, help and privacy.
        val app = assertNotNull(group("app"))
        assertEquals(listOf("Animaciones", Texts.Profile.Hidden.title, Texts.Profile.Options.help, Texts.Profile.Options.privacy, Texts.Profile.Options.exportData), app.items.map { it.title })
        assertEquals(listOf("profile.content-hidden", "profile.help", "profile.privacy", "profile.download-data"), app.items.drop(1).map { it.tag })
        (branch.items + notices.items + app.items).forEach { assertNotNull(KeelIcons.named(it.icon), it.title) }
    }

    @Test
    fun yoursAreTilesWithTheUnseenCount() {
        val yours = assertNotNull(group("yours", saved = 2))
        assertEquals("tiles", yours.layout)
        assertEquals(listOf("profile.saved", "profile.whats-new"), yours.items.map { it.tag })
        assertEquals(Texts.Profile.Saved.tileSummary(2), yours.items[0].subtitle)
        assertEquals(3, yours.items[1].count)
        // With no news current, "What's new" does not show.
        assertEquals(1, assertNotNull(group("yours", unseen = null)).items.size)
    }

    @Test
    fun whatTheAppDoesNotOpenDoesNotShow() {
        val none = ProfileCapabilities.Capabilities()
        assertNull(group("yours", can = none))
        assertNull(group("service", can = none))
        assertNull(group("branch", can = none))
        assertEquals(OptionModel.STYLE_FEATURED, assertNotNull(group("service")).items.single().style)
        // The account always: sign out, delete (last, in red), and the version.
        val account = assertNotNull(group("account", can = none))
        assertEquals(listOf("profile.sign-out", "profile.delete-account"), account.items.map { it.tag })
        assertEquals(listOf(OptionModel.STYLE_BUTTON, OptionModel.STYLE_DANGER), account.items.map { it.style })
        assertEquals(Texts.Profile.Options.versionWithContent(AppIdentity.NAME, AppVersion.label, "2026.12.06"), account.footer)
    }
}
