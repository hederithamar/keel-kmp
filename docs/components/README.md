# Components

<!-- Generated (python3 -I tools/components.py): do not edit by hand. -->

One page per file in `foundation/designsystem/.../component`, with the same name: what it says comes from the KDoc, the
parameters from the signature, and the image from its sample in the catalog (`KeelCatalog`). `tools/verify.sh`
fails if a page is not up to date with its code.

## How to extend one

- **Colors, shapes and type** are not written in the component: they come from `KeelTheme` (`colors`, `shapes`,
  `typography`). A new color is a new token in `theme/`, not a `Color(0x…)` in the screen.
- **A variant** (another button style, another card tone) is one more value in its model (`ButtonStyle`,
  `ColorFamily`), not a copied component.
- **A new one** goes in `component/` with its KDoc, its sample in `KeelCatalog` and its snapshot
  (`KEEL_SNAPSHOTS_RECORD=1 ./gradlew :foundation:designsystem:jvmTest --tests "*CatalogSnapshotTest*"`); its page
  shows up here when you run `python3 -I tools/components.py`.
- **Motion** respects `KeelTheme.motion` (full, reduced or off): use its `tween`/`gentle`, not
  loose durations.
- In a project, a component of your own goes in your feature or in a module of yours; only what serves any app
  goes into `foundation/designsystem`.

Why things are the way they are: [decisions](../decisions/README.md).

| File | Provides | What it is |
| --- | --- | --- |
| [CitedText](CitedText.md) | `CitedText` | A text with its references underlined and tappable: the project's [ReferenceLinker] finds them. For the screen reader each one is a link. Whatever is not recogn… |
| [ColorFamily](ColorFamily.md) | `isDarkTheme`, `KeelFamilyArt` | Whether the app is drawing its dark theme right now: for a project's own pieces that draw differently in the dark. |
| [Glass](Glass.md) | `rememberGlassState`, `KeelGlassSurface`, `progressiveBlur`, `KeelBottomBlur` | The glass state of a screen: shared by the content behind it (`glassSource`) and the bars that blur it. One per screen. |
| [HeroMotifs](HeroMotifs.md) | `rememberHeroMotifReveal` | How far a cover's motif has come out (0 to 1), just once on arrival. The sprout, the dots and the pieces come in slowly so you can see them grow; the others, wi… |
| [KeelActionCards](KeelActionCards.md) | `KeelActionCard`, `KeelMomentTile` | An invitation to create something that does not exist yet ("Build this Saturday's program"): a circle with "+", the title, the subtitle and the arrow, with a do… |
| [KeelAppIcon](KeelAppIcon.md) | `KeelAppIcon` | The icon of an app destination in launcher-style grids ("All"): a rounded square with a diagonal gradient of the destination's color (light at the top left, dar… |
| [KeelBranchPicker](KeelBranchPicker.md) | `KeelBranchPicker` | Choose another branch from the directory: the field to search by name or place; organizations as a filter ("All" and one per organization), not as a required st… |
| [KeelBrandSheet](KeelBrandSheet.md) | `KeelBrandSheet`, `KeelBackdrop` | The frame of the entry screens (sign-in, welcome and "All set"): at the top, over the background supplied by whoever uses it (the brand blue), the [hero]; below… |
| [KeelButton](KeelButton.md) | `KeelButton`, `KeelButtonStack` | DS button. Primary, secondary (outlined) or text, per [ButtonModel.style]. The text one (the soft way out: "Not now", "Better not", "Later") is the same size as… |
| [KeelCampaignHero](KeelCampaignHero.md) | `KeelCampaignHero`, `KeelHeroPageDots`, `KeelHeroGoldButton`, `KeelHeroGlassButton`, `KeelHeroStats`, `heroGradient`, `KeelMedia` | Edge-to-edge campaign hero (also behind the status bar). [scrollProgress] (0..1) is how much the content has covered it: the media blurs and the button fades, a… |
| [KeelCard](KeelCard.md) | `KeelCard` | DS card: icon/emoji on the left, title, subtitle and an optional arrow. |
| [KeelChip](KeelChip.md) | `KeelChip`, `KeelSegments`, `KeelSegmented` | DS selectable chip (filters, categories). [compact] makes it shorter (32dp) and with 12sp text, to fit many in few rows (the hub's groups). With `icon`, the lin… |
| [KeelCountdownRing](KeelCountdownRing.md) | `KeelCountdownRing` | A countdown of [seconds] seconds: a ring that empties backwards (counterclockwise, from the top) with the remaining second in the center. While [running], it co… |
| [KeelDialog](KeelDialog.md) | `KeelDialog` | Design system dialog on top of Material's AlertDialog: `surface`, radius 28, title in `headlineSmall`, text in `bodyMedium` and text actions on the right. |
| [KeelDirectory](KeelDirectory.md) | `KeelPeopleList`, `KeelContactCard`, `KeelResourceRow`, `KeelTileGrid`, `KeelTileCarousel`, `KeelTileCircles`, `KeelTileApps` | List of people on a card: initials (or photo), name, role and email or call buttons. |
| [KeelDivider](KeelDivider.md) | `KeelDivider` | Design system divider, with the palette's border color. [inset] lets it start further in: 64 below a [KeelListRow] with an icon, so the line starts where the te… |
| [KeelEditorial](KeelEditorial.md) | `KeelArticleCard`, `KeelQuoteCard`, `KeelRichBlock` | Article for a carousel: cropped image (or, without it, the quote with a design from [Designs]), category, title in Literata and date. |
| [KeelEyebrow](KeelEyebrow.md) | `KeelEyebrow` | Short line above a title: `eyebrow` style, in uppercase. By default it uses `textAccent`; over a brand background, pass `brandAccent`. |
| [KeelFastScroll](KeelFastScroll.md) | `KeelFastScroll` | The edge handle for moving through a long, ordered list (a catalog of hundreds of rows): you drag it and a bubble says where you are ([label]). It appears once … |
| [KeelFeed](KeelFeed.md) | `KeelLocationHeader`, `KeelInfoRow`, `KeelSectionTitle`, `KeelStoreCard`, `KeelPromoBanner`, `KeelCampaignBanner` | "Home Av. Reforma 123 ⌄" with the profile avatar on the right and, if the app has an inbox ([onInboxClick]), a bell with a dot when there is [unread] content. [… |
| [KeelFloatingBars](KeelFloatingBars.md) | `KeelSearchBar`, `KeelNoticePill`, `KeelScrollToTopButton` | The floating entry to Search: a button with rotating suggestions (vertical animation) and glass. It has the shape of [KeelSearchField] (height 48, 20 magnifier … |
| [KeelHero](KeelHero.md) | `KeelHero`, `KeelHero` | Entry banner of a screen: brand gradient with the background art and the texts on a glass panel that blurs that background. It is a single block per screen, nev… |
| [KeelHeroPage](KeelHeroPage.md) | `KeelHeroPage`, `KeelHeroBack`, `KeelTileRow`, `KeelTileRowDivider`, `KeelHeroStat`, `KeelSheetLabel` | A screen with a hero (onboarding, Notices, My roles): on top, the brand-blue hero with [top] (the back row or the progress), the gold motif ([motif], one of [He… |
| [KeelHubBar](KeelHubBar.md) | `KeelHubTopBar`, `KeelHubSegments` | The title on the left; the bell and your avatar on the right. [title] null: nothing goes on the left. With [onTitleClick] the title carries "⌄" and can be tappe… |
| [KeelHubMorphBar](KeelHubMorphBar.md) | `KeelHubMorphBar` | The hub bar that rearranges itself with scroll: with [progress] at 0, the title on top (with the bell and your avatar) and the segments below, full width; at 1,… |
| [KeelListRow](KeelListRow.md) | `KeelListRow`, `KeelListRowValue` | Design system list row: optional icon in its 36 box, title and subtitle, and at the end an arrow ([showChevron]) or whatever [trailing] passes (e.g. [KeelListRo… |
| [KeelLiveCard](KeelLiveCard.md) | `KeelLiveCard`, `LiveCta`, `KeelLivePill`, `KeelPlatformMark` | A live broadcast as an entry point: light card with a border; on top the red "LIVE" pill and the time; in the middle the title; below the platforms and the "Wat… |
| [KeelMark](KeelMark.md) | `KeelMarkIcon`, `KeelBrandSplash` | The logo in [color]. With [loading], a light runs through its shapes one after another (the faint ones light up and return to their tone), so it starts out the … |
| [KeelNoticeCard](KeelNoticeCard.md) | `KeelNoticeCard` | A notice as a small gradient card for a carousel: in the brand color, who publishes it in gold, the title in white and, if you have not opened it, a dot (red if… |
| [KeelNotices](KeelNotices.md) | `KeelNoticeStrip`, `KeelNoticeList` | A notice you have not opened yet, as a strip: accent on the left (gold; red if urgent), icon, who publishes it and the title. Once opened it stops showing. With… |
| [KeelOptionGroup](KeelOptionGroup.md) | `KeelOptionGroup` | A group of options (Profile): the title as a section title and its plain rows in a card with a border: the name on the left and, on the right, the value in gray… |
| [KeelPanel](KeelPanel.md) | `KeelPanel` | Design system panel: rounded surface (`large`) with `m` padding and its children in a column with `s` gap. [outlined] swaps the fill for a 1 border in `border`,… |
| [KeelProgressTrack](KeelProgressTrack.md) | `KeelProgressTrack` | Rounded progress bar: it fills on appearing (from [from]) and follows [fraction] when it changes. It is drawn, not re-measured. It takes whatever width it is gi… |
| [KeelReaction](KeelReaction.md) | `KeelContentEnd`, `KeelSeal`, `KeelStreakPath` | The end of a piece of content with "Love it": an "End of…" line (null if the content already closes with something of its own) and a 64 dp card with the stamp t… |
| [KeelSchedule](KeelSchedule.md) | `KeelDateBlock`, `KeelDayCell`, `KeelTimelineRow` | A date as a block: on top the day of the week ([weekday], "SAT") and below the number or the time ([day], "28" or "11:00"). In the brand blue; with [onBrand] (o… |
| [KeelSearchField](KeelSearchField.md) | `KeelSearchField` | The app's search field: everything that searches or filters uses this piece (Search, All, a directory, choosing a branch). To type a piece of data (a title, a n… |
| [KeelSearchPrompt](KeelSearchPrompt.md) | `KeelSearchPrompt` | The entry to a section that is used by searching, as a banner: brand block in one row with the eyebrow, the question in Literata, the hint ([SearchPromptModel.h… |
| [KeelSearchScaffold](KeelSearchScaffold.md) | `KeelSearchScaffold` | The cover of a section where the first thing is searching (a catalog, a directory): a brand-blue header with the title and the large search field ([field], a [K… |
| [KeelSectionHeader](KeelSectionHeader.md) | `KeelSectionHeader` | Section header: title, accent bar and optional subtitle. |
| [KeelShareCard](KeelShareCard.md) | `KeelShareCard`, `CardArt` | Something to share in a carousel (`article_carousel` with `layout` `"share"`, "To share" on home): its first image in vertical, just as it is shared ([art]; by … |
| [KeelSheet](KeelSheet.md) | `KeelSheet`, `KeelBottomActions` | Sheet that rises from the bottom (on top of `ModalBottomSheet`), always fully open: the handle, the [title] in the theme's serif and an "×" to close (without [t… |
| [KeelShortcutCards](KeelShortcutCards.md) | `KeelShortcutCards` | Shortcuts to what is used often, two by two (`shortcut_cards` section; e.g. the catalog and the orders). Each card: the destination's icon on the left with its … |
| [KeelSideNav](KeelSideNav.md) | `KeelSideNav` | The side bar for large screens: the brand on top, the hub's destinations ([items]: Home and the other segments) with the gold pill on the selected one and your … |
| [KeelSkeleton](KeelSkeleton.md) | `KeelSkeleton`, `KeelChipRowSkeleton`, `KeelInfoRowSkeleton`, `KeelStoreCarouselSkeleton`, `KeelBannerCarouselSkeleton`, `KeelCardListSkeleton`, `KeelShortcutCardsSkeleton`, `KeelCampaignBannerSkeleton`, `KeelTextLinesSkeleton`, `KeelDocumentSkeleton`, `KeelListSkeleton`, `KeelCoverListSkeleton`, `KeelCardsSkeleton`, `KeelVideoSkeleton` | Loading block with a shine that sweeps across the surface. The shine is read in drawBehind: it animates without recomposing. The skeletons below mimic the real … |
| [KeelSpinner](KeelSpinner.md) | `rememberSpinner`, `KeelSpinner`, `KeelSpinner` | Spins while [loading] is `true` and, when it ends, **closes its turn while braking** instead of stopping dead. With reduced motion it spins but goes away instan… |
| [KeelSpotlight](KeelSpotlight.md) | `TipReveal`, `KeelSpotlight`, `KeelTipCard` | How to show [id] when it is not on screen yet (home's navigation only exists when scrolling down): the walkthrough does not skip that mark, it calls [reveal] an… |
| [KeelStepProgress](KeelStepProgress.md) | `KeelStepProgress`, `KeelStepDot`, `KeelStepHeader` | Progress by steps. [current] is the index of the current step (0 = first). With [StepProgressStyle.Bar] the segments fill up to and including [current]; with [S… |
| [KeelStreakBackdrop](KeelStreakBackdrop.md) | `KeelStreakBackdrop` | The background of a screen with a streak. While today does not count, it is the usual background; when [lit] becomes true (today was already met), a golden glow… |
| [KeelStreamList](KeelStreamList.md) | `KeelStreamList`, `KeelStreamCarousel` | Previous broadcasts (`stream_list` section): a card with one row per broadcast, separated by a divider that starts after the thumbnail. Each row: thumbnail with… |
| [KeelTextField](KeelTextField.md) | `KeelTextField` | DS text field. With type = Password it adds the show/hide button. [trailing] puts something on the right, inside the field (e.g. a "Paste" action); it is not us… |
| [KeelTopBar](KeelTopBar.md) | `KeelTopBar` | DS top bar. With [glass] it is glass: content marked with [glassSource] looks blurred as it passes underneath (put the list behind it using the Scaffold padding… |
| [KeelTopics](KeelTopics.md) | `KeelTopicCard`, `KeelNumberedCard`, `KeelAccordion`, `KeelChipGroup`, `KeelHighlight`, `KeelNextLink` | Card that answers a question: eyebrow, title or big number, chips or rows, and a link. |
| [KeelTypeRow](KeelTypeRow.md) | `KeelTypeRow`, `KeelTypeRowDivider`, `KeelTypeRowCard` | A row with a cover. [family] gives the cover and the colors; without it, the cover is the square with [icon]. An [actionLabel] without "›" gets one appended; wi… |
| [KeelUnavailable](KeelUnavailable.md) | `rememberSectionLock`, `KeelLockBadge`, `KeelUnavailableNote`, `KeelUnavailableSheet` | What is switched off that [action] would open (updates by itself), or null. To draw an entry point as "Unavailable". |
| [KeelVerticalNav](KeelVerticalNav.md) | `KeelVerticalNav`, `KeelVerticalCard`, `KeelVerticalChip`, `KeelVerticalMorphRow` | Row of verticals. [compact] = false: large color cards with icon and name (top of the home). [compact] = true: icons with a name, for the fixed version under th… |
| [QuoteArt](QuoteArt.md) | `QuoteArt` | A quote with its [design]: the background, the drawing and the text in place, from [maxSize] down to whatever fits (never less than [minSize]). It is the same p… |
