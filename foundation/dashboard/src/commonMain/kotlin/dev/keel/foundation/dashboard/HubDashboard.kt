package dev.keel.foundation.dashboard

import dev.keel.foundation.designsystem.layout.ScrollToTopEffect
import dev.keel.foundation.common.Texts
import dev.keel.foundation.sdui.home.HomeSection

import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.heading
import dev.keel.foundation.designsystem.model.IconToken
import dev.keel.foundation.designsystem.component.imageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import dev.keel.foundation.designsystem.model.CampaignHeroModel
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import dev.keel.foundation.designsystem.layout.windowSize
import dev.keel.foundation.sdui.render.homeSectionsInColumns
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import dev.keel.foundation.designsystem.motion.keelSharedBounds
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.keel.foundation.designsystem.component.VerticalRowExpandedHeight
import dev.keel.foundation.designsystem.component.VerticalRowCollapsedHeight
import dev.keel.foundation.designsystem.component.KeelVerticalMorphRow
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.gestures.Orientation
import dev.keel.foundation.designsystem.component.KeelCampaignHero
import dev.keel.foundation.designsystem.component.heroGradient
import dev.keel.foundation.designsystem.component.KeelGlassSurface
import dev.keel.foundation.designsystem.component.KeelSkeleton
import dev.keel.foundation.designsystem.component.rememberGlassState
import dev.keel.foundation.designsystem.component.LightStatusBarIcons
import dev.keel.foundation.designsystem.layout.KeelContentWidth
import dev.keel.foundation.designsystem.layout.contentInset
import dev.keel.foundation.designsystem.layout.contentWidth
import dev.keel.foundation.model.ActionUri
import dev.keel.foundation.designsystem.component.KeelHubSegments
import dev.keel.foundation.designsystem.component.KeelHubMorphBar
import dev.keel.foundation.designsystem.component.KeelHubTopBar
import dev.keel.foundation.designsystem.model.SearchBarModel
import dev.keel.foundation.designsystem.model.VerticalItemModel
import dev.keel.foundation.designsystem.theme.KeelTheme
import dev.keel.foundation.designsystem.theme.Spacing
import dev.keel.foundation.designsystem.theme.color
import dev.keel.foundation.sdui.render.homeSections
import dev.keel.foundation.designsystem.component.tipAnchor
import dev.keel.foundation.designsystem.component.TipReveal
import dev.keel.foundation.sdui.render.sectionSkeletons
import kotlinx.coroutines.launch

/** Space left at the bottom by the floating notice and search. */

/** Height of the campaign hero (including the status bar) and how much the content sheet covers it from the start. */
private val HeroHeight = 360.dp

/** The hero of a hub with a title (Profile): shorter, with no empty space above the person. */
private val TitledHeroHeight = 300.dp

/** What the segments take up over the hero (with their breathing room). */
private val SegmentsHeight = 56.dp

/** What the content-fitted hero leaves spare, so the title never has to shrink because of rounding. */
private val HeroFitMargin = 4.dp

/** The top bar's height (with or without segments over the hero) the last time it was measured: the first frame uses it. */
private val LastTopBarPx = mutableMapOf<Boolean, Int>()
private val SheetOverlap = 24.dp
private val SheetCorner = 24.dp
private val SheetShape = RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner)
private const val VERTICALS_KEY = "verticals"
private const val BOTTOM_SPACE_KEY = "bottom-space"

/** In `nav`: `after: "end"` enters on reaching the end (then all the missing ones enter); `action: "top"` goes back to the top. */
private const val NAV_TOP = "top"

/** The «Tú» destination (your profile): not a segment; `navSelected: "tu"` marks the avatar with its ring (Profile). */
private const val NAV_PROFILE = "tu"

/** The [Crossfade] state of the hero while loading (no hero yet). */
private const val HERO_LOADING = "cargando"


/** From which point of the transformation the top bar goes from glass to solid color. */
private const val SOLID_FROM = 0.4f

/** Shadow of the already-pinned top bar: it shows that the content passes underneath. */
private val TopBarShadow = 6.dp

/** Height of the bottom blur: from the middle of the search (52dp) to the edge. */

/** While the server does not send a search. */
private val DefaultSearch: SearchBarModel get() = SearchBarModel(hints = listOf(Texts.Dashboard.searchHint))

/**
 * `hub` chrome: the main feed-style home, in layers (back to front):
 * 1. Edge-to-edge campaign hero, pinned. It blurs as the content sheet covers it.
 * 2. The list: a transparent space the height of the hero (tapping it opens the campaign), the sheet with the
 *    large verticals (rounded corners) and the server's sections, all with an opaque background.
 * 3. Pinned top bar: location and avatar (in pills while they are over the hero).
 * 4. The verticals row, on top of everything: it rises with the sheet, anchors under the top bar and, tied to the
 *    scroll, collapses from large cards to the compact row (see `KeelVerticalMorphRow`). On the way back it expands again.
 * 5. At the bottom, pinned and glass: notice, animated search and "Volver arriba".
 */
@Composable
internal fun HubDashboard(
    chrome: HubChrome,
    state: DashboardUiState,
    snackbar: SnackbarHostState,
    onAction: (String) -> Unit,
    onSelectTab: (sectionId: String, tabId: String) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    /** Same as [onAction], saying where from for analytics: nav, more, topbar, search_bar, verticals. */
    onActionFrom: (action: String, from: String) -> Unit = { action, _ -> onAction(action) },
    /** With [HubChrome.title]: the top bar's "←" arrow (null = no arrow). */
    onBack: (() -> Unit)? = null,
) {
    val glass = rememberGlassState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val background = KeelTheme.colors.background.color
    // In a wide window the background reaches the edge and the content is centered (see KeelContentWidth).
    val inset = contentInset(KeelContentWidth.Wide)
    // The tallest the bar has been (with its two rows): the covered part of the cover is counted up to there. The compact
    // row's height, which is lower, would make the bar grow again when it compacts.
    var fullBarPx by remember { mutableIntStateOf(0) }
    // 0 = hero uncovered; 1 = the sheet has already covered it.
    val heroCovered by rememberHeroCover(listState) { fullBarPx }
    val carousel = rememberHeroCarousel(chrome.heroes.size, chrome.heroes.firstOrNull()?.id) { heroCovered }
    // The home carousel: the hero and the current featured items rotate in the same space (HeroCarousel.kt).
    val heroes = chrome.heroes
    val heroCount = heroes.size
    val hero = heroes.getOrNull(carousel.page) ?: chrome.hero
    // While loading, the hero's space is reserved (with a skeleton) so that nothing jumps when the data arrives.
    val hasHero = hero != null || state.isLoading
    val showSkeletons = state.showSkeletons
    var headerPx by remember { mutableIntStateOf(0) }
    // Height of the whole top bar (with the navigation, if visible): a section counts as "passed" when it ends up below it.
    // It starts with what the last identical bar measured (with or without segments over the hero): in the first frame it
    // has not been measured yet, and with 0 the hero with segments laid out its text as if there were no bar, shrank too
    // much and the text came out small only to grow afterwards.
    var topBarPx by remember { mutableIntStateOf(LastTopBarPx[chrome.navOverHero] ?: 0) }
    // Without a hero, the list starts below the whole top bar (with the navigation, if visible).
    // with the segments over the hero, the hero grows by what they take up, so that they do not
    // cover the title.
    val segmentsOverHero = chrome.navOverHero && chrome.nav.isNotEmpty()
    val fullHeroHeight = (if (chrome.title != null) TitledHeroHeight else HeroHeight) + if (segmentsOverHero) SegmentsHeight else 0.dp
    // And if its content is short, the hero measures only what it needs: no empty blue between the segments and the
    // text. The margin prevents the title from having to shrink because of rounding.
    var heroNaturalPx by rememberSaveable { mutableIntStateOf(0) }
    // With a carousel, all the covers have the same height (the full height): home does not jump when changing.
    val heroHeight = if (segmentsOverHero && heroNaturalPx > 0 && heroCount < 2) {
        minOf(fullHeroHeight, with(density) { heroNaturalPx.toDp() } + HeroFitMargin)
    } else fullHeroHeight
    val heroSpace = if (hasHero) heroHeight - SheetOverlap else with(density) { maxOf(headerPx, topBarPx).toDp() } + Spacing.s

    // The verticals row: where it would be inside the sheet (rowTop), where it anchors (pinTop) and how much it collapsed.
    // Everything is computed from the list on every read (no derived states kept between compositions): when returning to
    // the hub from another screen, a value saved from the previous visit left the row frozen while the list scrolled.
    val rowTopPadding = if (hasHero) SheetCorner + Spacing.xs else Spacing.m
    val rowTopPaddingPx = with(density) { rowTopPadding.roundToPx() }
    val pinPaddingPx = with(density) { Spacing.xs.roundToPx() }
    val morphDistancePx = with(density) { (VerticalRowExpandedHeight - VerticalRowCollapsedHeight).toPx() }
    val geometry = remember(listState) { RowGeometry(listState) }
    // Where the hero's round button (share) is, so that the list, which sits on top, passes its touch through.
    var secondaryBounds by remember { mutableStateOf<Rect?>(null) }
    geometry.rowTopPaddingPx = rowTopPaddingPx
    geometry.pinPaddingPx = pinPaddingPx
    geometry.headerPx = headerPx
    // 0 = large verticals in the sheet; 1 = they are already the top bar's compact row.
    // With the new navigation (chrome.nav) there is no verticals row: the top bar turns solid when the sheet covers the hero.
    // With a title (Profile) there are no verticals either: it behaves the same, just without the navigation.
    val navMode = chrome.nav.isNotEmpty() || chrome.title != null
    // With no verticals row to draw (a single-section app, with no navigation), no space is reserved for it either.
    val noRow = navMode || chrome.verticals.isEmpty()
    val collapse by remember(geometry, morphDistancePx, noRow) {
        derivedStateOf {
            if (noRow) heroCovered else ((geometry.pinTop() - geometry.rowTop()).toFloat() / morphDistancePx).coerceIn(0f, 1f)
        }
    }
    val pinned by remember(geometry, noRow) { derivedStateOf { !noRow && geometry.rowTop() <= geometry.pinTop() } }
    HubTips(navMode, listState, state.sections)
    // With a hero, the navigation appears when the hero leaves; without a hero, or with `navOverHero`, from the start.
    val navOverHero = chrome.navOverHero
    val showNav by remember(navMode, hasHero, navOverHero) { derivedStateOf { chrome.nav.isNotEmpty() && (!hasHero || navOverHero || heroCovered >= 1f) } }
    // 0 = glass; 1 = solid color, no transparency (the verticals are already pinned at the top).
    val solid by remember(geometry) { derivedStateOf { ((collapse - SOLID_FROM) / (1f - SOLID_FROM)).coerceIn(0f, 1f) } }
    // Status bar icons light over the dark banner; once the top bar turns solid, the app's own.
    val overDark by remember(hasHero) { derivedStateOf { hasHero && solid < 0.5f } }
    LightStatusBarIcons(enabled = overDark)
    // the segments (without «Tú»: your profile lives in the avatar), all from the start.
    val navItems = remember(chrome.nav) { chrome.nav.filter { it.id != NAV_PROFILE }.map { it.copy(after = null) } }
    // Once the hero is covered (or with no hero), a single pinned row with the segments, the bell and your avatar.
    // How much the bar has rearranged: 0 = the title on top and the segments below; 1 = a single row.
    val barMorph by remember(hasHero) { derivedStateOf { if (hasHero) hubBarMorph(collapse) else 1f } }
    val onNav: (dev.keel.foundation.designsystem.model.HubNavItemModel) -> Unit = { nav ->
        when (val action = nav.action) {
            NAV_TOP -> scope.launch { listState.animateScrollToItem(0) }
            null -> Unit
            else -> onActionFrom(action, "nav")
        }
    }
    // Swiping sideways changes segment, and from the last one it continues to your profile (and back); not on screens with a title.
    val swipeable = chrome.title == null && navItems.isNotEmpty()
    val onSwipe by rememberUpdatedState<(Boolean) -> Unit> { forward ->
        neighborSegment(swipeSegments(navItems, NAV_PROFILE), chrome.navSelected ?: navItems.firstOrNull()?.id, forward)?.let(onNav)
    }
    val onVertical: (VerticalItemModel) -> Unit = { item -> onActionFrom(item.action ?: ActionUri.vertical(item.id), "verticals") }

    // The frame of all hubs (HubScaffold): glass, swiping and what floats at the bottom; here, the hero, the list and the bar.
    HubScaffold(
        listState = listState,
        glass = glass,
        snackbar = snackbar,
        onSwipe = if (swipeable) { forward -> onSwipe(forward) } else null,
        notice = chrome.bottomBar.notice?.let { n -> HubNotice(n) { n.action?.let(onAction) } },
        // With a title (Profile) there is no search at the bottom: it would cover the last item (delete the account).
        search = if (chrome.title == null && chrome.searchBar) (chrome.bottomBar.search ?: DefaultSearch).let { s ->
            HubSearch(s, onClick = { onActionFrom(s.action ?: ActionUri.SEARCH, "search_bar") }, modifier = Modifier.tipAnchor("home:search"))
        } else null,
        content = {
            // It fades only when the hero changes (or when going from the skeleton to the hero), not every time a piece of data of
            // the same one arrives: in Profile the name and the numbers arrive later and the whole hero faded over the light
            // background (a white flash when arriving by swiping).
            // Carousel: while one cover fades out and the other fades in, both are half-way and the light background showed
            // through (a white flash). Behind it goes the gradient of the cover being shown.
            if (heroCount > 1) {
                Box(Modifier.fillMaxWidth().height(heroHeight).background(Brush.verticalGradient(heroGradient(hero))))
            }
            Crossfade(targetState = hero?.id ?: HERO_LOADING.takeIf { state.isLoading }, label = "hero") { key -> // fixed-text: animation name for the tooling, it is not shown
                val current = hero?.takeIf { it.id == key }
                when {
                    current != null -> KeelCampaignHero(
                        model = current,
                        onClick = { current.action?.let(onAction) },
                        scrollProgress = { heroCovered },
                        modifier = Modifier.height(heroHeight).keelSharedBounds(current.action),
                        bottomInset = SheetOverlap,
                        // The hero's text does not rise past the top bar.
                        // The full bar: when scrolling down it shrinks, and the hero must not rearrange its text on every frame.
                        topInset = with(density) { maxOf(topBarPx, fullBarPx).toDp() },
                        onSecondaryClick = { current.secondaryAction?.let(onAction) },
                        onSecondaryBounds = { secondaryBounds = it },
                        // Without the measured bar, what the hero measures is useless (it does not know how much covers it at the top).
                        onNaturalHeight = { if (segmentsOverHero && topBarPx > 0) heroNaturalPx = it },
                        page = heroes.indexOf(current).coerceAtLeast(0),
                        pages = heroCount,
                    )
                    key == HERO_LOADING -> KeelSkeleton(Modifier.fillMaxWidth().height(heroHeight), RectangleShape)
                }
            }
            val twoColumns = windowSize().twoPane
            ScrollToTopEffect(listState)
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                item(key = "hero-space", contentType = "hero-space") {
                    // Transparent: lets the hero show. The list sits on top, so the touch is handled here.
                    // If the touch lands on the hero's round button (share), it is the button's; otherwise, it opens the hero.
                    var spaceOrigin by remember { mutableStateOf(Offset.Zero) }
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(heroSpace)
                            .onGloballyPositioned { spaceOrigin = it.positionInWindow() }
                            // The list covers the hero and accessibility only reads what is not covered: here it says what the hero shows
                            // and its two buttons are offered (TalkBack, VoiceOver and the tests).
                            .then(if (hero != null) Modifier.heroSemantics(hero, onAction, carousel.page, heroCount) { carousel.hold(); carousel.next(heroCount) } else Modifier)
                            .heroSwipe(carousel, heroCount)
                            .pointerInput(hero?.action, hero?.secondaryAction) {
                                detectTapGestures { tap ->
                                    val inWindow = tap + spaceOrigin
                                    val secondary = hero?.secondaryAction
                                    if (secondary != null && secondaryBounds?.inflate(8f)?.contains(inWindow) == true) onAction(secondary)
                                    else hero?.action?.let(onAction)
                                }
                            },
                    )
                }
                if (noRow) {
                    item(key = "sheet-top", contentType = "sheet-top") {
                        Box(Modifier.fillMaxWidth().background(background, if (hasHero) SheetShape else RectangleShape).height(Spacing.m))
                    }
                } else item(key = VERTICALS_KEY, contentType = "verticals") {
                    // It only reserves the place in the sheet: the row is drawn on top (layer 4) so that it can anchor and collapse.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(background, if (hasHero) SheetShape else RectangleShape)
                            .padding(top = rowTopPadding, bottom = Spacing.s),
                    ) {
                        Spacer(Modifier.fillMaxWidth().height(VerticalRowExpandedHeight))
                    }
                }
                val sectionModifier = Modifier.fillMaxWidth().background(background).padding(horizontal = inset, vertical = Spacing.s + Spacing.xs)
                if (showSkeletons) {
                    // Same shape as the bundled layout's sections; animateItem does the fade on arrival.
                    sectionSkeletons(state.placeholder, itemModifier = sectionModifier)
                }
                // Large screens: the sections in two columns.
                if (twoColumns) homeSectionsInColumns(
                    sections = state.sections,
                    onAction = onAction,
                    modifier = sectionModifier,
                    selectedTabs = state.selectedTabs,
                    onSelectTab = onSelectTab,
                ) else homeSections(
                    // No spring when settling: if the hero changes height, the whole sheet moves at once, together,
                    // without jumping or letting the blue show between the edge and the first section.
                    animatePlacement = false,
                    sections = state.sections,
                    onAction = onAction,
                    itemModifier = sectionModifier,
                    selectedTabs = state.selectedTabs,
                    onSelectTab = onSelectTab,
                )
                item(key = BOTTOM_SPACE_KEY, contentType = "bottom-space") {
                    Spacer(Modifier.fillMaxWidth().height(HubBottomSpace).background(background))
                }
            }
        },
        topBar = {
        // Top bar: transparent over the hero, glass while the verticals blend in and solid (with a soft shadow)
        // once they are pinned. The solid color goes behind and the glass fades out on top.
        KeelGlassSurface(
            glass = glass,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                // Between segments (and Profile, which follows when swiping) the bar stays still:
                // only the content changes.
                .keelSharedBounds(HUB_BAR_KEY.takeIf { chrome.title == null && navItems.isNotEmpty() })
                .graphicsLayer {
                    shadowElevation = TopBarShadow.toPx() * solid
                    shape = RectangleShape
                    clip = false
                }
                .drawBehind { drawRect(background.copy(alpha = solid)) }
                .onSizeChanged {
                    topBarPx = it.height
                                        if (it.height > fullBarPx) fullBarPx = it.height.also { h -> LastTopBarPx[chrome.navOverHero] = h }
                },
            opacity = { (if (hero == null) 1f else collapse) * (1f - solid) },
        ) {
            val title = chrome.title
            if (title != null) TitleHeader(
                title = title,
                onBack = onBack,
                overMedia = { if (hero != null) 1f - collapse else 0f },
                modifier = Modifier
                    .onSizeChanged { headerPx = it.height }
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = inset, vertical = Spacing.xs),
            ) else {
                // with the navigation, a single bar that rearranges following the finger: the title fades and
                // the segments rise to the bell and your avatar's row (KeelHubMorphBar), with no jump.
                if (navMode && showNav) {
                    // The same bar carries the title, the bell and your avatar: the walkthrough marks it twice (the
                    // navigation and «Tu cuenta»). Without the second, the walkthrough skipped its last step.
                    Box(Modifier.tipAnchor("home:navigation").tipAnchor("home:account")) {
                        KeelHubMorphBar(
                            title = chrome.location?.label,
                            items = navItems,
                            selectedId = chrome.navSelected ?: navItems.firstOrNull()?.id,
                            userName = state.userName,
                            onTitleClick = chrome.location?.action?.let { action -> { onActionFrom(action, "topbar") } },
                            onSelect = onNav,
                            onProfileClick = { onActionFrom(ActionUri.PROFILE, "topbar") },
                            progress = { barMorph },
                            overMedia = if (hero != null) (1f - collapse) * (1f - barMorph) else 0f,
                            segmentsOverMedia = if (hero != null) (1f - solid) * (1f - barMorph) else 0f,
                            onInboxClick = state.inbox?.let { (action, _) -> { onActionFrom(action, "topbar") } },
                            unread = state.inbox?.second ?: 0,
                            profileSelected = chrome.navSelected == NAV_PROFILE,
                            inboxKey = state.inbox?.first,
                            profileNews = state.profileNews,
                            onSearchClick = { onActionFrom(ActionUri.SEARCH, "topbar") },
                            modifier = Modifier
                                .onSizeChanged { headerPx = it.height }
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .padding(horizontal = inset),
                        )
                    }
                } else {
                KeelHubTopBar(
                    title = chrome.location?.label,
                    userName = state.userName,
                    onTitleClick = chrome.location?.action?.let { action -> { onActionFrom(action, "topbar") } },
                    onProfileClick = { onActionFrom(ActionUri.PROFILE, "topbar") },
                    overMedia = if (hero != null) 1f - collapse else 0f,
                    onInboxClick = state.inbox?.let { (action, _) -> { onActionFrom(action, "topbar") } },
                    unread = state.inbox?.second ?: 0,
                    profileSelected = chrome.navSelected == NAV_PROFILE,
                    inboxKey = state.inbox?.first,
                    profileNews = state.profileNews,
                    onSearchClick = { onActionFrom(ActionUri.SEARCH, "topbar") },
                    modifier = Modifier
                        .onSizeChanged { headerPx = it.height }
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = inset, vertical = Spacing.xs)
                        .tipAnchor("home:account"),
                )
                // While the row is anchored, the top bar grows to sit behind it (and shrinks with it).
                PinnedRowSpace(pinned = { pinned }, collapse = { collapse })
                // Over the hero: the glass segments below the title.
                if (showNav) Box(Modifier.tipAnchor("home:navigation")) {
                    KeelHubSegments(
                        items = navItems,
                        selectedId = chrome.navSelected ?: navItems.firstOrNull()?.id,
                        onSelect = onNav,
                        overMedia = if (hero != null) 1f - solid else 0f,
                        modifier = Modifier.padding(start = inset + Spacing.m, end = inset + Spacing.m, top = Spacing.xs, bottom = Spacing.s + 2.dp),
                    )
                }
                }
            }
        }

        // Layer 4: the verticals row. It follows the sheet until it reaches the top bar; there it stays and collapses.
        // Vertical drags over it move the list (otherwise the row would "cover" the scroll).
        if (!noRow) VerticalsLayer(
            items = chrome.verticals,
            collapse = { collapse },
            onClick = onVertical,
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .offset { IntOffset(0, maxOf(geometry.pinTop(), geometry.rowTop())) }
                .padding(horizontal = inset)
                .scrollable(listState, Orientation.Vertical, reverseDirection = true),
        )

        },
    )
}

/**
 * Where the verticals row goes, read straight from the list every time. The measurement values (padding, top bar
 * height) are state so that whoever reads them (the position, the progress) updates when they change.
 */
private class RowGeometry(private val listState: LazyListState) {
    var rowTopPaddingPx by mutableIntStateOf(0)
    var pinPaddingPx by mutableIntStateOf(0)
    var headerPx by mutableIntStateOf(0)

    /** Above the row inside the sheet, in screen px; far above or far below if its place is not visible. */
    fun rowTop(): Int {
        val info = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == VERTICALS_KEY }
        return when {
            info != null -> info.offset + rowTopPaddingPx
            listState.firstVisibleItemIndex >= 1 -> Int.MIN_VALUE / 2
            else -> Int.MAX_VALUE / 2
        }
    }

    /** Where it anchors: right below the top bar's location. */
    fun pinTop(): Int = headerPx + pinPaddingPx
}

/**
 * Space in the top bar below the location while the verticals row is anchored: the row's height
 * (which collapses) plus its margin. It is read here so that only this recomposes during the transformation.
 */
@Composable
private fun PinnedRowSpace(pinned: () -> Boolean, collapse: () -> Float) {
    val height = if (pinned()) lerp(VerticalRowExpandedHeight, VerticalRowCollapsedHeight, collapse()) + Spacing.xs + Spacing.s else 0.dp
    Spacer(Modifier.fillMaxWidth().height(height))
}

/** The row that collapses; it reads the progress here so that only it recomposes while it changes. */
@Composable
private fun VerticalsLayer(
    items: List<VerticalItemModel>,
    collapse: () -> Float,
    onClick: (VerticalItemModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    KeelVerticalMorphRow(items = items, progress = collapse(), onClick = onClick, modifier = modifier)
}

/** What the hero shows, for whoever cannot see it: its texts, its main button and the second as an action. */
private fun Modifier.heroSemantics(
    hero: CampaignHeroModel,
    onAction: (String) -> Unit,
    page: Int,
    pages: Int,
    onNext: () -> Unit,
): Modifier = testTag("hub.hero.${hero.id}").semantics {
    contentDescription = (listOf(hero.eyebrow, hero.title, hero.subtitle) + hero.details.map { it.text } + listOf(if (pages > 1) Texts.Design.progress(page + 1, pages) else null))
        .filterNot { it.isNullOrBlank() }
        .joinToString(". ")
    hero.action?.takeIf { it.isNotBlank() }?.let { action -> onClick(label = hero.ctaLabel) { onAction(action); true } }
    val second = hero.secondaryAction?.takeIf { it.isNotBlank() }
    val label = hero.secondaryLabel?.takeIf { it.isNotBlank() } ?: if (hero.secondaryIcon == "share") Texts.Design.share else null
    customActions = listOfNotNull(
        if (second != null && label != null) CustomAccessibilityAction(label) { onAction(second); true } else null,
        if (pages > 1) CustomAccessibilityAction(Texts.Dashboard.nextHero) { onNext(); true } else null,
    )
}

/**
 * The top bar of a hub with a title (Profile): "←" and the title, which appears as the hero gets covered (over the
 * hero it already reads large). [overMedia] (1 = over the hero): the arrow is light in a pill; once solid, the usual one.
 */
@Composable
private fun TitleHeader(title: String, onBack: (() -> Unit)?, overMedia: () -> Float, modifier: Modifier = Modifier) {
    val colors = KeelTheme.colors
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = Spacing.xs, end = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("hub.back")) {
                Icon(
                    IconToken.Back.imageVector,
                    contentDescription = Texts.Common.back,
                    tint = androidx.compose.ui.graphics.lerp(colors.textPrimary.color, colors.onBrand.color, overMedia().coerceIn(0f, 1f)),
                )
            }
        }
        Text(
            title,
            style = KeelTheme.typography.titleLarge,
            color = colors.textPrimary.color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).graphicsLayer { alpha = (1f - overMedia() * 1.5f).coerceIn(0f, 1f) }.semantics { heading() },
        )
    }
}

/**
 * Scrolls the list down little by little until [shown] (the section has already composed); if it reaches the end
 * without seeing it, it goes back to the top and looks for it again (it may have been left above). With no motion,
 * it jumps without animating.
 */
private suspend fun revealSection(listState: LazyListState, animates: Boolean, shown: () -> Boolean) {
    if (shown()) return
    suspend fun step() {
        val by = listState.layoutInfo.viewportSize.height * 0.6f
        if (animates) listState.animateScrollBy(by) else listState.scrollBy(by)
    }
    for (pass in 0..1) {
        if (pass == 1) { if (animates) listState.animateScrollToItem(0) else listState.scrollToItem(0) }
        var steps = 0
        while (!shown() && listState.canScrollForward && steps++ < REVEAL_STEPS) step()
        if (shown()) return
    }
}

private const val REVEAL_STEPS = 20

/**
 * What the walkthrough and the what's-new items mark in the hub: the navigation (it scrolls to the end, so that all
 * its destinations enter, and returns right below the hero), your account at the top, and each section even if it is
 * further down and not composed.
 */
@Composable
private fun HubTips(navMode: Boolean, listState: LazyListState, sections: List<HomeSection>) {
    // The walkthrough marks the navigation with all its destinations: it scrolls to the end (so all of them enter, as when
    // using home) and returns right below the hero, where the row is already visible. With no motion, it jumps without animating.
    if (navMode) {
        val animates = dev.keel.foundation.designsystem.theme.KeelTheme.motion.animates
        TipReveal("home:navigation") {
            val last = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
            if (animates) listState.animateScrollToItem(last) else listState.scrollToItem(last)
            if (animates) listState.animateScrollToItem(1) else listState.scrollToItem(1)
        }
        // When scrolling down, the compact bar covers the top one: the walkthrough returns all the way to the top to mark it.
        TipReveal("home:account") {
            if (animates) listState.animateScrollToItem(0) else listState.scrollToItem(0)
        }
    }
    // A section that the walkthrough or a what's-new item marks may be further down, not composed (the list is lazy):
    // it scrolls until it appears and TipAnchors finishes settling it with room for the bars.
    val tipAnchors = dev.keel.foundation.designsystem.component.LocalTipAnchors.current
    if (tipAnchors != null) {
        val animates = dev.keel.foundation.designsystem.theme.KeelTheme.motion.animates
        sections.forEach { section ->
            androidx.compose.runtime.key(section.id) {
                val id = "section:${section.id}"
                TipReveal(id) { revealSection(listState, animates) { tipAnchors.boundsOf(id) != null } }
            }
        }
    }
}
