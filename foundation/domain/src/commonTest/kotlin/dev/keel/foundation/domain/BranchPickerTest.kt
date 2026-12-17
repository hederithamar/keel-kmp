package dev.keel.foundation.domain

import dev.keel.foundation.model.BranchRef
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BranchPickerTest {
    private val all = listOf(
        BranchRef("centro", "Centro", "lili"),
        BranchRef("norte", "Norte", "lili"),
        BranchRef("otra", "Centro", "rival"),
    )

    private val directory = object : BranchDirectory {
        override suspend fun organizations() = listOf("lili", "rival")
        override suspend fun search(query: String, organization: String?, limit: Int) =
            all.filter { (organization == null || it.organization == organization) && it.name.contains(query, ignoreCase = true) }.take(limit)
    }

    @Test
    fun theAdminSearchesAllOrganizations() = runTest {
        val pick = directory.pickFor(Reach(everywhere = true))
        assertEquals(listOf("lili", "rival"), pick.organizations)
        assertEquals(null, pick.organization)
        assertEquals(2, directory.results(pick.copy(query = "centro")).size)
    }

    @Test
    fun theOwnerOnlySeesTheirOwnAndItIsAlreadyChosen() = runTest {
        val pick = directory.pickFor(Reach(organizations = listOf("lili")))
        assertEquals("lili", pick.organization)
        assertEquals(listOf("centro", "norte"), directory.results(pick).map { it.id })
    }

    @Test
    fun whoReachesNoOrganizationCannotPick() = runTest {
        val pick = directory.pickFor(Reach())
        assertFalse(pick.enabled)
        assertTrue(directory.results(pick).isEmpty())
    }
}
