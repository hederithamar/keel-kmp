package dev.keel.foundation.data

import dev.keel.foundation.common.Outcome
import dev.keel.foundation.data.repository.DemoRoles
import dev.keel.foundation.domain.GrantOption
import dev.keel.foundation.domain.RoleKinds
import dev.keel.foundation.domain.RoleRequestState
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.testing.FakeMyBranch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/** Without a server, requests can be tried from both sides. */
class DemoRoleRequestsTest {
    private val demo = DemoRoles(myBranch = FakeMyBranch(BranchRef("centro", "Centro", "ejemplo")))

    @Test
    fun theDemoOwnerAnswersARequest() = runTest {
        val options = demo.options()
        val request = demo.toReview(options).single()
        assertIs<Outcome.Success<*>>(demo.approve(request))
        assertTrue(demo.members(request.place).any { it.uid == request.uid && it.kind == RoleKinds.STAFF })
        assertTrue(demo.toReview(options).isEmpty())
        assertIs<Outcome.Failure>(demo.reject(request))
    }

    @Test
    fun whoIsNoLongerTheOwnerRequestsARoleInTheirBranch() = runTest {
        assertTrue(demo.requestable().isEmpty())
        val customer = demo.options().map { it.place }.distinct().flatMap { demo.members(it) }.single { it.kind == RoleKinds.CLIENT }
        demo.change(customer, RoleKinds.OWNER)
        demo.leave(demo.roles().held.single())

        val option = demo.requestable().single()
        assertEquals(RoleKinds.STAFF to "centro", option.kind to option.place.id)
        assertIs<Outcome.Success<*>>(demo.request(GrantOption(option.kind, option.place), "Hola"))
        val request = demo.requests().single()
        assertEquals("Hola", request.note)
        assertIs<Outcome.Success<*>>(demo.withdraw(request))
        assertEquals(RoleRequestState.WITHDRAWN, demo.requests().single().state)
        assertIs<Outcome.Failure>(demo.request(option, ""), "the wait applies here too")
    }
}
