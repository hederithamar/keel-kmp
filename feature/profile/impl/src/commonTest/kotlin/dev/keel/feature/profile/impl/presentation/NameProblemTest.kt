package dev.keel.feature.profile.impl.presentation

import dev.keel.core.common.Texts
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NameProblemTest {
    @Test
    fun aNormalNameIsFine() = assertNull(ProfileViewModel.nameProblem("Ana López"))

    @Test
    fun emptyOrOneLetterAsksForTheName() {
        assertEquals(Texts.Profile.Name.empty, ProfileViewModel.nameProblem("   "))
        assertEquals(Texts.Profile.Name.empty, ProfileViewModel.nameProblem("A"))
    }

    @Test
    fun tooLongSaysTheLimit() =
        assertEquals(Texts.Profile.Name.tooLong(ProfileViewModel.NAME_MAX), ProfileViewModel.nameProblem("a".repeat(ProfileViewModel.NAME_MAX + 1)))
}

/** What Profile decides in its state and the texts it tells the person. */
class ProfileStateTest {
    @Test
    fun theDeletingWaitOnlyCoversEverythingWhenConfirmationIsNoLongerAsked() {
        kotlin.test.assertFalse(ProfileUiState().showDeleting)
        kotlin.test.assertTrue(ProfileUiState(deleting = true).showDeleting)
        // Confirming who they are: the wait goes on the dialog, not on top of everything.
        kotlin.test.assertFalse(ProfileUiState(deleting = true, reauth = "password").showDeleting)
    }

    @Test
    fun theNameIsSavedWithoutExtraSpaces() =
        assertEquals("Ana María López", ProfileViewModel.cleanName("  Ana   María \t López "))

    @Test
    fun eachFailureOnConfirmingSaysWhatToDo() {
        assertEquals(Texts.Profile.Reauth.wrongPassword, ProfileViewModel.reauthProblem(dev.keel.core.common.AppError.InvalidCredentials))
        assertEquals(Texts.Profile.Reauth.wrongAccount, ProfileViewModel.reauthProblem(dev.keel.core.common.AppError.WrongAccount))
        assertEquals(Texts.Common.Errors.network, ProfileViewModel.reauthProblem(dev.keel.core.common.AppError.Network))
        assertEquals(Texts.Profile.Reauth.failed, ProfileViewModel.reauthProblem(dev.keel.core.common.AppError.RecentLoginRequired(null)))
    }
}
