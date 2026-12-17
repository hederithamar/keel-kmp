# KeelStreakBackdrop

<!-- Generated from foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelStreakBackdrop.kt (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->

Code: [`foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelStreakBackdrop.kt`](../../foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/KeelStreakBackdrop.kt)

## KeelStreakBackdrop

The background of a screen with a streak. While today does not count, it is the usual background; when
[lit] becomes true (today was already met), a golden glow
([dev.keel.foundation.designsystem.token.KeelColors.streak]) comes out of what is marked with `streakOrigin()` (the flame), grows and fades toward the background: the background does not change
color, the flame lights up what is around it. It follows the flame when scrolling and only shows while the streak is on screen.
If it was already met on opening, it appears lit. Reduced: a fade; off: direct ([rememberReveal]).

What is inside (the top bar included) goes with a transparent background so the background shows.

| Parameter | Type | Default |
| --- | --- | --- |
| `lit` | `Boolean` | required |
| `modifier` | `Modifier` | `Modifier` |
| `content` | `@Composable StreakBackdropScope.() -> Unit` | required |
