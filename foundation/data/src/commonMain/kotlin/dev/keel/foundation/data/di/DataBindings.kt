package dev.keel.foundation.data.di

import dev.keel.foundation.data.cache.CachedResource
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.data.firestore.FirestoreRest
import dev.keel.foundation.data.local.ProfileLocalDataSource
import dev.keel.foundation.data.local.SettingsDeviceStore
import dev.keel.foundation.data.local.platformSettings
import dev.keel.foundation.domain.StoreMigration
import dev.keel.foundation.domain.StoreMigrator
import dev.keel.foundation.data.local.SecureStore
import dev.keel.foundation.data.local.forgetSessionIfBackendChanged
import dev.keel.foundation.data.local.SessionLocalDataSource
import dev.keel.foundation.data.remote.FakeAuthRemoteDataSource
import dev.keel.foundation.data.repository.DemoRoles
import dev.keel.foundation.data.repository.FirestoreRoleGrants
import dev.keel.foundation.domain.NoRoleGrants
import dev.keel.foundation.domain.MyBranchRepository
import dev.keel.foundation.domain.NoRemoteFlags
import dev.keel.foundation.domain.RemoteFlags
import dev.keel.foundation.data.repository.FirestoreRemoteFlags
import dev.keel.foundation.domain.RoleGrants
import dev.keel.foundation.data.remote.FirebaseAuthRemoteDataSource
import dev.keel.foundation.data.remote.FirestoreUserProfileDataSource
import dev.keel.foundation.data.remote.KtorAuthRemoteDataSource
import dev.keel.foundation.data.repository.DefaultAuthRepository
import dev.keel.foundation.data.repository.DefaultUserProfileRepository
import dev.keel.foundation.domain.AccessRepository
import dev.keel.foundation.domain.AccessTokenProvider
import dev.keel.foundation.domain.AccountRepository
import dev.keel.foundation.data.repository.FirestoreAccessRepository
import dev.keel.foundation.data.repository.FirestoreAccountRepository
import dev.keel.foundation.data.repository.FirestoreRolesRepository
import dev.keel.foundation.domain.NoRoles
import dev.keel.foundation.domain.RolesRepository
import dev.keel.foundation.data.repository.LocalAccountRepository
import dev.keel.foundation.data.repository.OpenAccess
import dev.keel.foundation.domain.AuthRepository
import dev.keel.foundation.domain.SessionRepository
import dev.keel.foundation.domain.UserProfileRepository
import com.russhwolf.settings.Settings
import dev.keel.foundation.data.repository.PERSON_KEYS
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Multibinds
import dev.zacsweers.metro.Provider
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import io.ktor.client.HttpClient

/**
 * What foundation:data contributes to the app graph. It joins on its own by being on the
 * app's classpath. The details (data sources, DTOs) remain internal.
 * The [SecureStore] is provided by each app when it creates its graph (it depends on the platform).
 */
@BindingContainer
@ContributesTo(AppScope::class)
interface DataBindings {

    @Binds val DefaultAuthRepository.bindAuthRepository: AuthRepository

    @Binds val DefaultAuthRepository.bindSessionRepository: SessionRepository

    @Binds val DefaultAuthRepository.bindAccessTokenProvider: AccessTokenProvider

    @Binds val DefaultUserProfileRepository.bindUserProfileRepository: UserProfileRepository

    /** Changes to the shape of what is stored on the phone; the Set exists even if nobody contributes any. */
    @Multibinds(allowEmpty = true)
    val storeMigrations: Set<StoreMigration>

    companion object {
        /**
         * The phone preferences, already up to date: what an earlier version of the app stored is migrated here, before
         * anyone reads it (everyone asks the graph for [Settings] or `DeviceStore`, and both come from this one).
         */
        @Provides
        @SingleIn(AppScope::class)
        fun provideSettings(migrations: Set<StoreMigration>): Settings =
            platformSettings().also { StoreMigrator(SettingsDeviceStore(it), migrations).migrate() }

        /**
         * Sign-in backend: the fake one (no configuration), Firebase Auth (with `keel.firebase.apiKey`)
         * or a custom REST backend. The HttpClient is requested as a Provider so it is not created for the fake one.
         */
        @Provides
        @SingleIn(AppScope::class)
        fun provideAuthRepository(
            config: AppConfig,
            settings: Settings,
            secureStore: SecureStore,
            httpClient: Provider<HttpClient>,
        ): DefaultAuthRepository {
            val firebaseApiKey = config.firebaseApiKey
            val remote = when {
                config.useFakeBackend -> FakeAuthRemoteDataSource()
                firebaseApiKey != null -> FirebaseAuthRemoteDataSource(httpClient(), firebaseApiKey)
                else -> KtorAuthRemoteDataSource(httpClient())
            }
            // Only happens in a test build, when switching backend in Profile › Debug.
            forgetSessionIfBackendChanged(secureStore, settings, demo = config.useFakeBackend)
            return DefaultAuthRepository(
                remote = remote,
                local = SessionLocalDataSource(secureStore, legacy = settings),
                onLogout = {
                    ProfileLocalDataSource(secureStore).clear()
                    // What was read from Firestore and stored on the phone (notices, roles…): gone on sign-out.
                    CachedResource.forgetAll(settings)
                    // What belongs to whoever signs out and does not carry their uid in the key.
                    PERSON_KEYS.forEach(settings::remove)
                },
            )
        }

        /** Profile in Firestore with `keel.firebase.projectId`; without it, the sign-in's one, on the device only. */
        @Provides
        @SingleIn(AppScope::class)
        fun provideUserProfileRepository(
            config: AppConfig,
            secureStore: SecureStore,
            tokens: AccessTokenProvider,
            session: SessionRepository,
            firestore: Provider<FirestoreRest>,
        ): DefaultUserProfileRepository = DefaultUserProfileRepository(
            remote = config.firebaseProjectId?.let { FirestoreUserProfileDataSource(firestore()) },
            local = ProfileLocalDataSource(secureStore),
            tokens = tokens,
            session = session,
        )

        /** What the server says about the feature flags (see [RemoteFlags]); without Firebase, nothing. */
        @Provides
        @SingleIn(AppScope::class)
        internal fun provideRemoteFlags(config: AppConfig, settings: Settings, firestore: Provider<FirestoreRest>): RemoteFlags =
            config.firebaseProjectId?.let { FirestoreRemoteFlags(firestore(), settings) } ?: NoRemoteFlags

        /** Closed beta (see [AccessRepository]); without Firebase, everyone gets in. */
        @Provides
        @SingleIn(AppScope::class)
        fun provideAccessRepository(
            config: AppConfig,
            tokens: AccessTokenProvider,
            session: SessionRepository,
            settings: Settings,
            firestore: Provider<FirestoreRest>,
        ): AccessRepository = config.firebaseProjectId?.let { FirestoreAccessRepository(firestore(), tokens, session, settings) } ?: OpenAccess

        /** Roles with the fake backend: just one, because what is granted and what is held live together in memory. */
        @Provides
        @SingleIn(AppScope::class)
        internal fun provideDemoRoles(myBranch: MyBranchRepository): DemoRoles = DemoRoles(myBranch = myBranch)

        /** The person's roles (see [RolesRepository]): from Firestore, demo, or, with neither, none. */
        @Provides
        @SingleIn(AppScope::class)
        internal fun provideRolesRepository(
            config: AppConfig,
            session: SessionRepository,
            settings: Settings,
            firestore: Provider<FirestoreRest>,
            demo: Provider<DemoRoles>,
        ): RolesRepository = when {
            config.firebaseProjectId != null -> FirestoreRolesRepository(firestore(), session, settings)
            config.useFakeBackend -> demo()
            else -> NoRoles
        }

        /** Grant, redeem and revoke roles (see [RoleGrants]). */
        @Provides
        @SingleIn(AppScope::class)
        internal fun provideRoleGrants(
            config: AppConfig,
            session: SessionRepository,
            roles: RolesRepository,
            myBranch: MyBranchRepository,
            firestore: Provider<FirestoreRest>,
            demo: Provider<DemoRoles>,
        ): RoleGrants = when {
            config.firebaseProjectId != null -> FirestoreRoleGrants(firestore(), session, roles, myBranch = myBranch)
            config.useFakeBackend -> demo()
            else -> NoRoleGrants
        }

        @Provides
        @SingleIn(AppScope::class)
        fun provideAccountRepository(
            config: AppConfig,
            tokens: AccessTokenProvider,
            session: SessionRepository,
            auth: AuthRepository,
            settings: Settings,
            httpClient: Provider<HttpClient>,
            firestore: Provider<FirestoreRest>,
        ): AccountRepository {
            val projectId = config.firebaseProjectId
            val apiKey = config.firebaseApiKey
            return if (projectId != null && apiKey != null) {
                FirestoreAccountRepository(httpClient(), firestore(), apiKey, tokens, session, auth, settings)
            } else {
                LocalAccountRepository(auth, settings, session)
            }
        }
    }
}
