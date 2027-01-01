package dev.keel.apps.shell

import dev.keel.foundation.designsystem.motion.themeCurtain
import dev.keel.foundation.model.SectionLock
import dev.keel.foundation.domain.SectionLocks

import dev.keel.feature.profile.impl.navigation.hiddenContentScreen
import dev.keel.feature.profile.api.HiddenContentRoute
import dev.keel.foundation.designsystem.component.KeelUnavailableSheet
import dev.keel.foundation.domain.AppVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import dev.keel.foundation.designsystem.motion.KeelNavTransitions
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.AnimatedContentTransitionScope
import dev.keel.foundation.designsystem.motion.KeelMotion
import dev.keel.foundation.designsystem.motion.KeelSharedOpen
import dev.keel.foundation.designsystem.motion.KeelSharedTransitions
import androidx.compose.animation.slideInVertically
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import dev.keel.foundation.designsystem.motion.LocalSegmentArrivals
import dev.keel.foundation.navigation.LocalScreenDesigns
import dev.keel.foundation.navigation.NavScreens
import dev.keel.foundation.navigation.ScreenDesigns
import dev.keel.foundation.navigation.Navigator
import dev.keel.foundation.navigation.route
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.fillMaxSize
import dev.keel.foundation.designsystem.layout.ProvideWindowWidth
import dev.keel.foundation.designsystem.layout.KeelWindowSize
import dev.keel.foundation.designsystem.layout.LocalSideNav
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.token.KeelThemeSpec
import dev.keel.foundation.domain.GuestModeRepository
import dev.keel.feature.access.api.AccessRoute
import dev.keel.feature.access.api.ExperienceRoute
import dev.keel.feature.access.impl.accessScreen
import dev.keel.feature.access.impl.VerifyToPublishHost
import dev.keel.feature.login.api.LoginRoute
import dev.keel.feature.login.impl.navigation.loginScreen
import dev.keel.feature.profile.api.ProfileRoute
import dev.keel.feature.profile.impl.navigation.profileScreen
import dev.keel.feature.register.api.RegisterRoute
import dev.keel.feature.register.impl.navigation.registerScreen
import dev.keel.feature.startup.api.StartupRoute
import dev.keel.feature.startup.impl.navigation.startupScreen
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map

/**
 * Common skeleton of all apps.
 *
 * It already brings the startup splash, login, sign-up, profile and the session gate. Flow:
 * open app → splash (AppLaunch [+ PostAuth if there is a session]) → home; the first time without a session, the login with
 * "Explore without an account" (guest mode, see [GuestModeRepository]); login/sign-up → splash (PostAuth) → home;
 * sign out → home as a guest. Profile without a session invites the person to sign in or create an account.
 *
 * Each app only says:
 * - [homeRoute]: where to go after signing in (the hub, or a vertical).
 * - [content]: which screens of its own it registers (`NavScreens`), with the [Navigator] for their exits.
 * - [themeSpec]: the theme as data, e.g. one that comes from the server. By default the one of the project's `AppLook`, or the
 *   brand palette if it contributes none.
 * - [onOpenRoles]: if the app has "My roles", how to open it from the profile.
 * - [closedBeta]: closed beta (the default). No guest mode: you must sign in, accept the privacy
 *   notice and have access (a code from an admin) before home ([AccessRoute]). On sign-out it goes back to login.
 */
@Composable
fun AppShell(
    graph: ShellGraph,
    homeRoute: NavKey,
    modifier: Modifier = Modifier,
    themeSpec: KeelThemeSpec? = null,
    onOpenRoles: ((Navigator) -> Unit)? = null,
    onOpenSavedItems: ((Navigator) -> Unit)? = null,
    /** Profile › What's new in Keel (the app registers the screen with `whatsNewScreen`). */
    onOpenWhatsNew: ((Navigator) -> Unit)? = null,
    /**
     * What Profile does not handle (the hub segments, your branch, the bell) is opened by the app;
     * returns true if it opened it.
     */
    onOpenAction: ((Navigator, String) -> Boolean)? = null,
    closedBeta: Boolean = true,
    /** What the app needs to listen to once navigation is ready (e.g. a notification's link). */
    onNavigationReady: @Composable (Navigator) -> Unit = {},
    /** Name of each app screen for analytics (`screen_view`); null = its route's. */
    screens: (NavKey) -> TrackedScreen? = { null },
    /**
     * The place of each hub segment (Home 0, the next 1…); null if the screen is not one. Between
     * two segments, the content enters from the side you are heading to instead of opening and going back (KeelNavTransitions).
     */
    hubSegment: (NavKey) -> Int? = { null },
    /**
     * Large screens: on which destinations the side bar ([sideNav]) goes when the window measures 840 or more (landscape tablet
     * and desktop). Outside them (startup, access, full-screen screens) the content takes everything.
     */
    sideNavAt: (NavKey) -> Boolean = { false },
    /** The app's side bar; `extended` = desktop (248, with names). */
    sideNav: @Composable (Navigator, extended: Boolean) -> Unit = { _, _ -> },
    content: NavScreens.(Navigator) -> Unit,
) {
    // Where each element that the tour or a news item can mark ended up (Modifier.tipAnchor).
    val tipAnchors = androidx.compose.runtime.remember { dev.keel.foundation.designsystem.component.TipAnchors() }
    CompositionLocalProvider(
        LocalMetroViewModelFactory provides graph.metroViewModelFactory,
        dev.keel.foundation.designsystem.component.LocalTipAnchors provides tipAnchors,
        dev.keel.foundation.designsystem.component.LocalSectionLocks provides graph.sectionLocks.locks,
        LocalScreenDesigns provides remember(graph) { ScreenDesigns(graph.screenDesigns) },
    ) {
        // Before any navigation (like `routeAction` in the app): a turned-off section does not open from anywhere.
        dev.keel.foundation.navigation.SectionGate.intercept = graph.sectionLocks::intercept
        dev.keel.foundation.navigation.SectionGate.hides = graph.sectionLocks::isHidden
        val motion by graph.motionSettings.preference.collectAsState()
        // The language the person chose in Profile (or the phone's). On changing it, the app is repainted in the new
        // language and the person stays on the screen they were on.
        val language by graph.languageSettings.chosen.collectAsState()
        // Profile › Appearance: light, dark or like the phone. The system finds out so its bars match.
        val theme by graph.themeSettings.preference.collectAsState()
        // The theme that is painted goes behind what was chosen for the instant the change curtain takes to fall.
        val flagChanges by graph.featureFlags.overrides.collectAsState()
        val curtain = dev.keel.foundation.designsystem.motion.rememberThemeCurtain(
            wanted = theme.dark ?: androidx.compose.foundation.isSystemInDarkTheme(),
            animated = remember(flagChanges) { graph.featureFlags.isOn(dev.keel.foundation.domain.Flags.ThemeCurtain) },
        )
        val dark = curtain.dark
        val openScreens = remember { OpenScreens(StartupRoute) }
        RepaintOnLanguageChange(language) {
        AppLookTheme(graph.appLooks, themeSpec, dark, motion) {
            dev.keel.foundation.designsystem.component.AppAppearance(dark = dark, forced = theme.dark != null)
            // In view or in the background (e.g. unread notices are reminded when leaving the app).
            val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
            androidx.compose.runtime.DisposableEffect(lifecycle) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    when (event) {
                        androidx.lifecycle.Lifecycle.Event.ON_START -> AppVisibility.set(true)
                        androidx.lifecycle.Lifecycle.Event.ON_STOP -> AppVisibility.set(false)
                        else -> Unit
                    }
                }
                lifecycle.addObserver(observer)
                onDispose { lifecycle.removeObserver(observer) }
            }
            val sessionRepository = graph.sessionRepository
            val guestMode = graph.guestModeRepository
            val navigator = remember { Navigator() }
            val enterAsGuest = {
                guestMode.markExplored()
                navigator.replaceAll(homeRoute)
            }

            // If the session ends (logout or expired token) it continues as a guest on home.
            LaunchedEffect(sessionRepository) {
                sessionRepository.currentUser
                    .map { it != null }
                    .distinctUntilChanged()
                    .drop(1)
                    .collect { loggedIn ->
                        if (!loggedIn) {
                            if (closedBeta) {
                                navigator.replaceAll(LoginRoute)
                            } else {
                                enterAsGuest()
                            }
                        }
                    }
            }

            // The screens: those of the frame and those the app registers. Registering one already notes how its route is saved.
            val navScreens = NavScreens().apply {
                startupScreen(
                    onFinish = { loggedIn ->
                        val next = when {
                            closedBeta -> if (loggedIn) AccessRoute else LoginRoute
                            loggedIn || guestMode.explored -> homeRoute
                            else -> LoginRoute
                        }
                        navigator.replaceAll(next)
                    },
                )
                // A "to get started" row of "All set" (StartSuggestions): home first, then its action.
                accessScreen(onGranted = { navigator.replaceAll(homeRoute) }, onClose = { navigator.back() }, onOpenAction = { onOpenAction?.invoke(navigator, it) })
                loginScreen(
                    onLoggedIn = { navigator.replaceAll(StartupRoute) },
                    onNavigateToRegister = { navigator.go(RegisterRoute) },
                    onExplore = if (closedBeta) null else enterAsGuest,
                )
                registerScreen(
                    onRegisterSuccess = { navigator.replaceAll(StartupRoute) },
                    onBack = { navigator.back() },
                )
                profileScreen(
                    onBack = { navigator.back() },
                    onSignIn = { navigator.go(LoginRoute) },
                    onRegister = { navigator.go(RegisterRoute) },
                    onOpenRoles = onOpenRoles?.let { open -> { open(navigator) } },
                    onOpenStep = { stepId -> navigator.go(ExperienceRoute(stepId)) },
                    onOpenSavedItems = onOpenSavedItems?.let { open -> { open(navigator) } },
                    onOpenWhatsNew = onOpenWhatsNew?.let { open -> { open(navigator) } },
                    onOpenHiddenItems = { navigator.go(HiddenContentRoute) },
                    onOpenAction = onOpenAction?.let { open -> { action -> open(navigator, action) } },
                )
                // In all apps: what is hidden from the "⋯" menu is undone here.
                hiddenContentScreen(onBack = { navigator.back() })

                content(navigator)
            }

            // On top of everything, what config/app.json says for this version (mandatory update or new version).
            androidx.compose.foundation.layout.Box(modifier.fillMaxSize().themeCurtain(curtain)) {
            // Large screens: the side bar on the left and the content in what remains.
            SideNavFrame(navigator, sideNavAt, sideNav) {
            // It measures the content area: screens center or distribute their content according to the width (KeelWindowSize).
            ProvideWindowWidth {
                // A single transition for the whole app, with direction (open / back) and according to the person's
                // motion level. The back gesture (Android 14+ and iOS) uses the back one.
                val motion = KeelTheme.motion
                // A reference tapped in any text (CitedText) opens like any action: its sheet.
                val citationOpener: ((String) -> Unit)? = remember(navigator, onOpenAction) {
                    onOpenAction?.let { open -> { action: String -> open(navigator, action); Unit } }
                }
                // The project's recognizer (a ReferenceLinker contributed with @IntoSet), if it has one.
                val linker = dev.keel.foundation.designsystem.component.LocalReferenceLinker provides graph.referenceLinkers.firstOrNull()
                CompositionLocalProvider(dev.keel.foundation.designsystem.component.LocalCitationOpener provides citationOpener, linker) {
                // The transition from the card (KeelSharedTransitions) needs to wrap all of the navigation.
                KeelSharedTransitions {
                AppNavDisplay(navigator, navScreens, motion, hubSegment, openScreens)
                }
                }
                onNavigationReady(navigator)
                TrackScreens(navigator, navScreens, graph.analytics, graph.activity, graph.activitySync::push, screens)
            }
            }
            AppUpdateGate(graph.appUpdates)
            // A section turned off from the server: on tapping it, from anywhere, its message appears (SectionLocks).
            UnavailableSectionSheet(graph.sectionLocks)
            // Publishing something others see asks for a confirmed email: if the server rejects it for that, it says so and lets it be resent.
            VerifyToPublishHost()
            }
        }
        }
    }
}


/**
 * The side bar ([sideNav]) on the left when the window measures 840 or more and the screen carries it ([sideNavAt]); the
 * content goes in what remains and knows whether the bar is in view ([LocalSideNav]).
 */
@Composable
private fun SideNavFrame(
    navigator: Navigator,
    sideNavAt: (NavKey) -> Boolean,
    sideNav: @Composable (Navigator, extended: Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val window = maxWidth
        val show = window >= KeelWindowSize.TabletLandscapeMin && navigator.current?.let(sideNavAt) == true
        androidx.compose.foundation.layout.Row(Modifier.fillMaxSize()) {
            androidx.compose.animation.AnimatedVisibility(
                visible = show,
                enter = androidx.compose.animation.expandHorizontally(),
                exit = androidx.compose.animation.shrinkHorizontally(),
            ) { sideNav(navigator, window >= KeelWindowSize.DesktopMin) }
            androidx.compose.foundation.layout.Box(Modifier.weight(1f).fillMaxSize()) {
                CompositionLocalProvider(LocalSideNav provides show, content = content)
            }
        }
    }
}

/**
 * Paints the screen on top of the stack and animates between one and another. The stack is saved and restored (rotation, or the
 * system closed the app in the background); the routes it knows how to save are those registered at startup.
 */
@Composable
private fun AppNavDisplay(navigator: Navigator, screens: NavScreens, motion: KeelMotion, hubSegment: (NavKey) -> Int?, open: OpenScreens) {
    val initial = remember { open.initial().toTypedArray() }
    val stack = rememberNavBackStack(remember { screens.configuration }, *initial)
    remember(stack) {
        open.follow(stack)
        navigator.attach(stack)
    }
    val navMotion = remember(motion, hubSegment) { NavMotion(motion, hubSegment) }
    CompositionLocalProvider(LocalSegmentArrivals provides rememberSegmentArrivals(navigator, hubSegment)) {
        NavDisplay(
            backStack = stack,
            // The system's back button and gesture: its own animation already ran.
            onBack = { navigator.pop() },
            entryDecorators = listOf(
                // What each screen remembers (`rememberSaveable`) and its ViewModels live while it is on the stack.
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
                rememberSettledDecorator(navigator),
            ),
            // What is registered as a sheet (`NavScreens.sheet`) or a dialog (`DialogSceneStrategy.dialog`) goes on top of the one that opened it.
            sceneStrategies = listOf(SheetSceneStrategy(), DialogSceneStrategy()),
            transitionSpec = { navMotion.forward(this) },
            popTransitionSpec = { navMotion.pop(this) },
            // The back gesture (Android 14+ and iOS) uses the back one.
            predictivePopTransitionSpec = { navMotion.pop(this) },
            entryProvider = screens.provider,
        )
    }
}

/** Your profile, from the avatar. If you are already on it, it does nothing: tapping the avatar several times does not stack profiles. */
fun Navigator.openProfile() {
    go(ProfileRoute)
}

/**
 * Tells the [navigator] when the screen in view finished appearing. Navigation 3 leaves each screen in
 * `RESUMED` only when its transition ended (and the app is in front): meanwhile, a second tap does not count.
 */
@Composable
private fun rememberSettledDecorator(navigator: Navigator): NavEntryDecorator<NavKey> = remember(navigator) {
    NavEntryDecorator { entry ->
        val state by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
        val resumed = state.isAtLeast(Lifecycle.State.RESUMED)
        // Only the top one counts: the one leaving also goes through here while it goes away.
        if (entry.route == navigator.current) androidx.compose.runtime.SideEffect { navigator.settled = resumed }
        entry.Content()
    }
}

/**
 * How many times you went back to a hub segment from another (from Profile to Home): with each one, Home rebuilds its
 * content so it enters in a cascade ([LocalSegmentArrivals]). Going back from something you opened from it does not count.
 */
@Composable
private fun rememberSegmentArrivals(navigator: Navigator, hubSegment: (NavKey) -> Int?): Int {
    val arrivals = remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val segment by androidx.compose.runtime.rememberUpdatedState(hubSegment)
    LaunchedEffect(navigator) {
        var before = navigator.stack.toList()
        snapshotFlow { navigator.stack.toList() }.collect { now ->
            val from = before.lastOrNull()?.let(segment)
            val to = now.lastOrNull()?.let(segment)
            if (now.size < before.size && from != null && to != null && from != to) arrivals.intValue++
            before = now
        }
    }
    return arrivals.intValue
}

/** The sheet of the turned-off section that was tapped, on top of everything. */
@Composable
private fun UnavailableSectionSheet(locks: SectionLocks) {
    val lock = remember { androidx.compose.runtime.mutableStateOf<SectionLock?>(null) }
    LaunchedEffect(locks) { locks.blocked.collect { lock.value = it } }
    lock.value?.let { KeelUnavailableSheet(it, onDismiss = { lock.value = null }) }
}

/*
 * The navigation transitions: a single one for the whole app, with direction, except the splash exit. What opens
 * a card grows from it on top of this (KeelSharedTransitions).
 */

/**
 * Which transition each navigation takes: between hub segments, sideways like a carousel; what grows from a card,
 * without moving sideways (the card does the movement, [KeelSharedOpen]); on leaving startup, the logo stays below
 * while what follows appears; the rest, open and back of [KeelNavTransitions].
 *
 * Navigation 3 asks for the transition of each change more than once (the entry, the exit and each frame of the back
 * gesture): so what is decided only once (whether it grew from a card) is remembered in [decided].
 */
private class NavMotion(private val motion: KeelMotion, private val hubSegment: (NavKey) -> Int?) {
    /** The screens that grew from a card: on going back they shrink into it without moving sideways. */
    private val grown = mutableSetOf<Any>()

    /** The latest forward change (from which to which) and whether it grew from a card. */
    private var decided: Triple<Any, Any, Boolean>? = null

    fun forward(scope: AnimatedContentTransitionScope<Scene<NavKey>>): ContentTransform = with(scope) {
        val from = initialState.route()
        val to = targetState.route()
        val segment = segmentForward(from, to)
        val grows = segment == null && grows(initialState, targetState)
        val enter = when {
            segment != null -> KeelNavTransitions.segmentEnter(motion, segment)
            grows -> KeelNavTransitions.growEnter(motion)
            // Access enters without a fade: it starts with the same brand splash as startup, so the handover goes unnoticed.
            to is AccessRoute -> EnterTransition.None
            // From the splash to the app: first the logo goes, then what follows rises a little on appearing.
            from.isSplash() && motion.moves -> fadeIn(tween(380, delayMillis = 140)) + slideInVertically(tween(460, delayMillis = 100)) { it / 14 }
            else -> KeelNavTransitions.enter(motion)
        }
        val exit = when {
            // The splash stays opaque underneath while what follows appears: cross-fading two screens at once over the window's
            // light background leaves a gray or white veil.
            from.isSplash() -> ExitTransition.KeepUntilTransitionsFinished
            segment != null -> KeelNavTransitions.segmentExit(motion, segment)
            grows -> KeelNavTransitions.growExit(motion)
            else -> KeelNavTransitions.exit(motion)
        }
        enter togetherWith exit
    }

    fun pop(scope: AnimatedContentTransitionScope<Scene<NavKey>>): ContentTransform = with(scope) {
        decided = null
        val segment = segmentForward(initialState.route(), targetState.route())
        val grew = initialState.key in grown
        when {
            segment != null -> KeelNavTransitions.segmentEnter(motion, segment) togetherWith KeelNavTransitions.segmentExit(motion, segment)
            grew -> KeelNavTransitions.growPopEnter(motion) togetherWith KeelNavTransitions.growPopExit(motion)
            else -> KeelNavTransitions.popEnter(motion) togetherWith KeelNavTransitions.popExit(motion)
        }
    }

    /** Whether [target] grows from the card tapped in [initial] (asked once per change). */
    private fun grows(initial: Scene<NavKey>, target: Scene<NavKey>): Boolean {
        decided?.let { (from, to, grows) -> if (from == initial.key && to == target.key) return grows }
        // Those no longer underneath stopped counting: the same screen can later be opened another way.
        grown.retainAll(target.previousEntries.map { it.contentKey }.toSet())
        val grows = KeelSharedOpen.take()
        if (grows) grown += target.key
        decided = Triple(initial.key, target.key, grows)
        return grows
    }

    /** Between two hub segments: true if the destination is to the right of the current one; null if either is not a segment. */
    private fun segmentForward(from: NavKey?, to: NavKey?): Boolean? {
        val a = from?.let(hubSegment) ?: return null
        val b = to?.let(hubSegment) ?: return null
        return if (a == b) null else b > a
    }
}

/** The route of the screen the scene shows (just one: the app does not use multi-screen scenes). */
private fun Scene<NavKey>.route(): NavKey? = entries.lastOrNull()?.route

private fun NavKey?.isSplash(): Boolean = this is StartupRoute || this is AccessRoute
