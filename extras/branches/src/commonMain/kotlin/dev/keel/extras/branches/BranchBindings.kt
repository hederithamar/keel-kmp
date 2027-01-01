package dev.keel.extras.branches

import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.data.cache.CachedResources
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.domain.BranchDirectory
import dev.keel.foundation.domain.MyBranchRepository
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.onboarding.OnboardingStep
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.IntoSet
import dev.zacsweers.metro.Provider
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

/** Just by depending on this module, the app asks for the person's branch and any feature can ask for [BranchDirectory]. */
@ContributesTo(AppScope::class)
interface BranchBindings {
    companion object {
        @Provides
        @SingleIn(AppScope::class)
        internal fun provideBranches(
            config: AppConfig,
            session: SessionRepository,
            firestore: Provider<FirestoreRest>,
            caches: Provider<CachedResources>,
        ): Branches = when {
            config.firebaseProjectId != null -> FirestoreBranches(firestore(), session, caches())
            config.useFakeBackend -> DemoBranches
            else -> NoBranches
        }

        @Provides
        internal fun provideBranchDirectory(branches: Branches): BranchDirectory = SearchedBranches(branches)

        @Provides
        @IntoSet
        internal fun provideBranchStep(branches: Branches, myBranch: MyBranchRepository, session: SessionRepository): OnboardingStep =
            BranchStep(branches, myBranch, session)
    }
}
