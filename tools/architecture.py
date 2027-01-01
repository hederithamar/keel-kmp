#!/usr/bin/env python3
"""Does new code repeat plumbing that already has a place? The architecture rules detekt does not see.

    python3 -I tools/architecture.py            # checks; fails if a file that is not in the debt breaks a rule
    python3 -I tools/architecture.py --update   # takes out of the debt what is already paid (it never adds)
    python3 -I tools/architecture.py --debt     # how much debt is left, by rule
    python3 -I tools/architecture.py --start    # once, in a project that already had code: saves what breaks today as its debt

The debt is the files that broke a rule before it existed. The base's is in tools/architecture_debt.json; a project's, in
config/architecture-debt.json (the base does not ship it, so they never conflict). It only goes down: adding a file by
hand is deciding not to follow the rule, and the commit says why.

What detekt already sees (Material components, provider SDKs, size, Compose) stays in config/detekt/detekt.yml.
A mistake found by reading that can be seen in the text becomes a rule here, with its test (tools/test_architecture.py),
in the same commit that fixes it (docs/testing.md, "Every finding becomes a rule").
"""
import argparse
import json
import pathlib
import re
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
# The folders with modules. If settings.gradle.kts adds another, the test of this tool asks for it here.
ROOTS = ("apps", "foundation", "core", "feature", "extras")
BASE_DEBT = "tools/architecture_debt.json"
PROJECT_DEBT = "config/architecture-debt.json"
TEST = re.compile(r"/src/\w*[tT]est/")
DOC = re.compile(r"(?<![\w/.-])((?:docs|tools|backend|%s)/[\w./-]+\.md)\b" % "|".join(ROOTS))


def kotlin(path):
    return path.endswith(".kt")


def common(path):
    return kotlin(path) and "/commonMain/" in path


def product(path):
    """What is written on top of the base: features and shared modules."""
    return common(path) and path.startswith(("feature/", "core/"))


def gradle(path):
    return path.endswith("build.gradle.kts")


def missing_document(text):
    return any(not (ROOT / doc).exists() for doc in DOC.findall(text))


# rule: (which files it looks at, what breaks it, what to do instead)
RULES = {
    "firestore-address": (
        # foundation:network only recognizes the host (App Check, the emulator); it does not open calls.
        lambda f: kotlin(f) and not f.endswith("foundation/data/firestore/FirestoreRest.kt") and not f.startswith("foundation/network/"),
        re.compile(r"firestore\.googleapis\.com"),
        "Firestore has a single client: read, query and write with FirestoreRest (foundation:data).",
    ),
    "firestore-fields": (
        lambda f: kotlin(f) and "/foundation/data/firestore/" not in f,
        re.compile(r'"(?:string|integer|boolean|timestamp|map|array|double|null)Value"'),
        "Firestore fields are written and read with the codec in foundation:data (FirestoreValue, `fields.string(\"x\")`…), not by hand.",
    ),
    "network-by-hand": (
        product, re.compile(r"^import io\.ktor\.", re.M),
        "A feature does not open HTTP calls: use FirestoreRest, HostedContent or a repository of foundation:data.",
    ),
    "run-catching": (
        common, re.compile(r"(?<![\w.])runCatching\s*[<{]"),
        "Shared code uses attempt { } (foundation:common): runCatching swallows cancellation.",
    ),
    "viewmodel-in-its-file": (
        common, re.compile(r"\A(?=.*^\s*@Composable\b)(?=.*^(?:internal |private )?class \w+ViewModel\b)", re.M | re.S),
        "A ViewModel goes in its own file, with its state; this one also paints (@Composable).",
    ),
    "layers-backwards": (
        lambda f: kotlin(f) and ("/presentation/" in f or "/data/" in f), re.compile(r"^import [\w.]+\.impl\.(?:\w+\.)*ui\.", re.M),
        "Inside a feature it goes data, presentation, ui: state and data use nothing from ui/. Move what they share.",
    ),
    "animation-by-hand": (
        product,
        re.compile(r"^import androidx\.compose\.animation\.(?:AnimatedVisibility|AnimatedContent|Crossfade|animate\w+"
                   r"|core\.(?:animate\w*|Animatable|rememberInfiniteTransition))$", re.M),
        "Animate with the pieces in foundation/designsystem/…/motion (appearIn, popIn, KeelCrossfade…): they respect the "
        "person's motion level. If one is missing, it is added there.",
    ),
    "state-with-function": (
        common,
        re.compile(r"^(?:internal |private )?data class \w+(?:UiState|State)\((?:(?!^\)).)*?\bval \w+: (?:suspend )?\([^)]*\) ->", re.M | re.S),
        "A state holds data, not functions: with a lambda two equal states stop being equal and the screen repaints for nothing.",
    ),
    "cache-by-hand": (
        product, re.compile(r"\A(?!.*CachedResource)(?=.*(?:FirestoreRest|[rR]emote\.))(?=.*decodeFromString)(?=.*putString)", re.S),
        "What is read from the server and kept on the phone goes through CachedResource (foundation:data): it joins two reads "
        "and an old one does not erase what is new.",
    ),
    "back-arrow": (
        lambda f: kotlin(f) and not f.endswith("designsystem/component/Icons.kt"),
        re.compile(r"\.(?:ArrowBack|ArrowBackIos|ArrowBackIosNew|KeyboardArrowLeft|ChevronLeft)\b"),
        "Going back carries each platform's icon: IconToken.Back.imageVector, or KeelTopBar, which already brings it.",
    ),
    "sheet-in-a-dialog": (
        kotlin, re.compile(r"\A(?=.*DialogSceneStrategy\.dialog\()(?=.*\bKeelSheet\()", re.S),
        "A KeelSheet is already a window: register its screen with NavScreens.sheet<Route>. Inside a dialog, on iOS closing it "
        "leaves the app without touch.",
    ),
    "bars-after-startup": (
        kotlin, re.compile(r"\A(?=.*setOnExitAnimationListener)(?=.*\benableEdgeToEdge\()(?!.*\brestoreBarIcons\()", re.S),
        "When the system's startup screen leaves, Android repaints the bars: after enableEdgeToEdge, window.restoreBarIcons() gives "
        "them back the icons the first screen asked for.",
    ),
    "exposed-sdk": (
        # They exist to hand the SDK over: the HTTP client, the test doubles and the database driver.
        lambda f: gradle(f) and not f.startswith(("foundation/network/", "foundation/testing/", "extras/database/")),
        re.compile(r"\bapi\(libs\.(?:ktor|firebase|multiplatform\.settings|androidx\.credentials|coil|revenuecat|sqldelight)"),
        "An SDK comes in with implementation(...): with api(...) everyone who uses the module sees it.",
    ),
    "base-with-extras": (
        lambda f: gradle(f) and f.startswith(("foundation/", "apps/shell/", "feature/")) and is_base(f),
        re.compile(r"projects\.extras\.|[\"']:extras:"),
        "foundation/, apps/shell and the base's features depend on no optional module (extras/README.md).",
    ),
    "design-nobody-sees": (
        kotlin,
        re.compile(r"@IntoSet\b(?:\s+@\w+(?:\([^)]*\))?)*\s+(?:internal |private )?fun \w+\([^)]*\):\s*(?!ScreenDesign\b)\w+Design\b"
                   r"|binding<(?!ScreenDesign>)\w+Design>"),
        "A screen of your own is contributed as what the shell collects: `: ScreenDesign = LoginDesign { … }`. With its own type it "
        "compiles and the base's screen is still the one that shows.",
    ),
    "missing-document": (
        kotlin, missing_document,
        "A comment points to a .md that is not in the repo: write it or fix the path.",
    ),
}
# Without `home`: it is an example, and a project replaces its content (docs/ownership.md).
BASE_FEATURES = ("startup", "login", "register", "access", "profile", "roles")


def is_base(path):
    return not path.startswith("feature/") or path.split("/")[1] in BASE_FEATURES


def sources():
    globs = [f"{root}/{what}" for root in ROOTS for what in ("*.kt", "*build.gradle.kts")]
    out = subprocess.run(["git", "-C", str(ROOT), "ls-files", "--cached", "--others", "--exclude-standard", "--", *globs],
                         capture_output=True, text=True, check=True).stdout
    return [f for f in out.splitlines() if not TEST.search(f) and (ROOT / f).exists()]


def breaks(rule, path, text):
    applies, pattern, _ = RULES[rule]
    return applies(path) and bool(pattern(text) if callable(pattern) else pattern.search(text))


def scan():
    found = {rule: set() for rule in RULES}
    for path in sources():
        text = (ROOT / path).read_text(encoding="utf-8")
        for rule in RULES:
            if breaks(rule, path, text):
                found[rule].add(path)
    return found


def load(name):
    file = ROOT / name
    raw = json.loads(file.read_text(encoding="utf-8")) if file.exists() else {}
    return {rule: set(raw.get(rule, [])) for rule in RULES}


def save(name, debt):
    kept = {rule: sorted(files) for rule, files in debt.items() if files}
    (ROOT / name).write_text(json.dumps(kept, indent=2) + "\n", encoding="utf-8")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    group = parser.add_mutually_exclusive_group()
    for option in ("update", "debt", "start"):
        group.add_argument(f"--{option}", action="store_true")
    args = parser.parse_args()

    # In a project born from the base (it has project.toml) the base's debt is not its own to touch.
    own = PROJECT_DEBT if (ROOT / "project.toml").exists() else BASE_DEBT
    debt = {name: load(name) for name in dict.fromkeys((BASE_DEBT, own))}
    known = {rule: set().union(*(d[rule] for d in debt.values())) for rule in RULES}
    if args.debt:
        for rule in RULES:
            print(f"{len(known[rule]):4}  {rule}")
        return 0

    found = scan()
    if args.start:
        if (ROOT / own).exists():
            print(f"architecture: {own} already exists, and the debt only goes down (--update)")
            return 1
        save(own, {rule: found[rule] - known[rule] for rule in RULES})
        print(f"architecture: debt saved in {own}")
        return 0

    paid = sum(len(debt[own][rule] - found[rule]) for rule in RULES)
    if args.update and paid:
        save(own, {rule: debt[own][rule] & found[rule] for rule in RULES})
        print(f"architecture: {paid} out of the debt ({own})")
    elif paid:
        print(f"architecture: {paid} no longer break their rule: python3 -I tools/architecture.py --update")

    failed = False
    for rule, (_, _, instead) in RULES.items():
        new = sorted(found[rule] - known[rule])
        if new:
            failed = True
            print(f"architecture: {rule}. {instead}")
            print("\n".join(f"    {path}" for path in new))
    if not failed:
        print(f"architecture: nothing new breaks the rules ({sum(len(known[r] & found[r]) for r in RULES)} in the debt)")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
