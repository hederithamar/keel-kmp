#!/usr/bin/env python3
"""Tests setting up and updating a project, for real and in temporary folders (it does not touch this one).

    python3 -I tools/test_setup.py              # quick: tools/verify.sh runs it
    python3 -I tools/test_setup.py --thorough   # also, the freshly created project passes its own full verification

It copies the base as it is now (including what is not committed), creates a project with another identity, publishes
in the copy a "version" that moves a file and declares it as a migration, and moves the project up to it. It checks
that the project is born with its identity and its state, that the update brings what is new, moves what the base
moved (also what the project had changed there), keeps what belongs to the project and records the version. It also
creates a feature in the project and connects it to the app, and checks that the base's id and name are not left where
they should not be. Without `--thorough` it does not compile.

It only tests the base: in a project born from it (it has `project.toml`) it says so and does nothing.
"""
import os
import pathlib
import re
import shutil
import subprocess
import sys
import tempfile
import tomllib

ROOT = pathlib.Path(__file__).resolve().parent.parent
ENV = {"GIT_AUTHOR_NAME": "Test", "GIT_AUTHOR_EMAIL": "test@example.com", "GIT_COMMITTER_NAME": "Test", "GIT_COMMITTER_EMAIL": "test@example.com"}
# After a commit git tidies the repository in the background, and a clone made meanwhile fails: it looks for objects that were just
# moved. Everything the test runs inherits this, also `new_project.py` and `update_base.sh`; the person's git is not touched.
ENV |= {"GIT_CONFIG_COUNT": "1", "GIT_CONFIG_KEY_0": "maintenance.auto", "GIT_CONFIG_VALUE_0": "false"}
MOVED = ("extras/README.md", "extras/GUIDE.md")
checks = 0


def run(*command, cwd, ok=True) -> subprocess.CompletedProcess:
    import os
    result = subprocess.run(command, cwd=cwd, capture_output=True, text=True, env={**os.environ, **ENV})
    if ok and result.returncode != 0:
        sys.exit(f"FAILED {' '.join(map(str, command))} in {cwd}:\n{result.stdout}{result.stderr}")
    return result


def check(what: str, condition: bool, detail: str = "") -> None:
    global checks
    checks += 1
    if not condition:
        sys.exit(f"DOES NOT PASS: {what}" + (f"\n{detail}" if detail else ""))


# Where the base's id may stay in a project: what compares against it to warn, the tests and the documentation.
BASE_ID = re.compile(r"dev\.keel\.app(?![\w.])")
BASE_NAME = re.compile(r'"Keel"|>Keel<')
MAY_NAME_THE_BASE = ("tools/brand.py", "tools/doctor.sh", "tools/test_setup.py", "apps/app-android/build.gradle.kts", "docs/")


def leftovers(project: pathlib.Path) -> list:
    """Where the base's id or name was left in what the project compiles, packages or shows the person."""
    found = []
    for name in run("git", "ls-files", cwd=project).stdout.splitlines():
        path = project / name
        if name.endswith(".md") or name.startswith(MAY_NAME_THE_BASE) or "Test/" in name or "/test" in name or not path.is_file():
            continue
        try:
            lines = path.read_text(encoding="utf-8").splitlines()
        except UnicodeDecodeError:
            continue  # an image or a database
        for number, line in enumerate(lines, 1):
            # A package or an import, also inside a template that generates Kotlin (`|package dev.keel.app`), is code
            # structure, not the id.
            code = not line.strip().lstrip("|").startswith(("package ", "import "))
            if code and (BASE_ID.search(line) or BASE_NAME.search(line)):
                found.append(f"{name}:{number}: {line.strip()[:90]}")
    return found


def snapshot(base: pathlib.Path) -> None:
    """The base as it is now: what git tracks and what is new and not ignored, in a repository of its own."""
    files = run("git", "ls-files", "--cached", "--others", "--exclude-standard", cwd=ROOT).stdout.splitlines()
    for name in files:
        src = ROOT / name
        if src.is_symlink():
            (base / name).parent.mkdir(parents=True, exist_ok=True)
            (base / name).symlink_to(src.readlink())
        elif src.is_file():
            (base / name).parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(src, base / name)
    run("git", "init", "--quiet", "-b", "main", cwd=base)
    run("git", "add", "-A", cwd=base)
    run("git", "commit", "--quiet", "-m", "The base", cwd=base)


def migrations(base: pathlib.Path) -> list:
    """The ids of the migrations the base declares right now."""
    return [m["id"] for m in tomllib.loads((base / "config/migrations.toml").read_text(encoding="utf-8")).get("migration", [])]


def main() -> None:
    # A project does not create other projects: its README and its license already moved to BASE.md and LICENSE-BASE.
    if (ROOT / "project.toml").exists():
        print("Setting up a project is tested in the base: nothing to test here.")
        return
    with tempfile.TemporaryDirectory(prefix="keel-setup-") as tmp:
        base, project = pathlib.Path(tmp) / "base", pathlib.Path(tmp) / "project"
        base.mkdir()
        snapshot(base)

        # It stays still in the base, or updating would change the version of the projects' apps.
        check("the base does not bump app.version", "\napp.version=0.1.0\n" in (base / "identity.properties").read_text(encoding="utf-8"))

        # --- The setup ---
        lonely = run(sys.executable, "-I", "tools/new_project.py", str(project), "--name", "X", "--id", "com.x.y", "--extras", "revenuecat", cwd=base, ok=False)
        check("an optional module without the one it needs is rejected before anything is created",
              lonely.returncode != 0 and 'needs "purchases"' in lonely.stderr and not project.exists(), lonely.stderr)
        bad = run(sys.executable, "-I", "tools/new_project.py", str(project), "--name", "X", "--id", "Bad Id", cwd=base, ok=False)
        check("a badly written id is rejected before anything is created", bad.returncode != 0 and not project.exists())
        run(sys.executable, "-I", "tools/new_project.py", str(project), "--name", "Tienda Sól 2", "--id", "com.example.shop", "--color", "#102030", "--tagline", "Your shop, \"at hand\".", "--extras", "purchases,revenuecat", cwd=base)
        identity = (project / "identity.properties").read_text(encoding="utf-8")
        check("the project has its name, its id and its color", all(x in identity for x in ("app.name=Tienda Sól 2", "app.id=com.example.shop", "brand.color=#102030")))
        check("and it starts its own version count", "app.version=0.1.0" in identity)
        check("it brings the guided walkthrough, in the skills folder the assistants share",
              (project / ".agents/skills/walkthrough/SKILL.md").exists() and (project / ".claude/skills/walkthrough/SKILL.md").exists())
        check("it keeps the base's license in LICENSE-BASE and its NOTICE, without giving the project a license",
              (project / "LICENSE-BASE").exists() and (project / "NOTICE").exists() and not (project / "LICENSE").exists())
        left = leftovers(project)
        check("the base's id and name are not left in what the project compiles or shows", not left, "\n".join(left))
        own = (project / "project.properties").read_text(encoding="utf-8")
        check("its optional modules are turned on and connected to the app, in a file the base does not have",
              "extras=purchases,revenuecat" in own and "app.modules=:extras:purchases, :extras:revenuecat" in own
              and not (base / "project.properties").exists())
        check("and they fit together", run(sys.executable, "-I", "tools/combinations.py", "--check", cwd=project, ok=False).returncode == 0)
        readme = (project / "README.md").read_text(encoding="utf-8")
        check("it has its own README, with its name and its id, and the base's stays in BASE.md",
              readme.startswith("# Tienda Sól 2\n") and "com.example.shop" in readme and "{{" not in readme
              and (project / "BASE.md").read_text(encoding="utf-8") == (base / "README.md").read_text(encoding="utf-8"))
        brand = run(sys.executable, "-I", "tools/brand.py", "--check", cwd=project).stdout
        check("it warns that it still has the factory logo, and not about the colors it already changed",
              "WARNING: the project still has the factory logo" in brand and "factory colors" not in brand, brand)
        check("the base itself does not get that warning", "WARNING" not in run(sys.executable, "-I", "tools/brand.py", "--check", cwd=base).stdout)
        texts = (project / "foundation/common/src/commonMain/kotlin/dev/keel/foundation/common/Texts.kt").read_text(encoding="utf-8")
        check("its sign-in tagline ends up in its texts, not in the base's", 'Your shop, \\"at hand\\".' in texts and "in one place" not in texts)
        state = tomllib.loads((project / "project.toml").read_text(encoding="utf-8"))["base"]
        check("it records which base it is born from", state["commit"] == run("git", "rev-parse", "--short", "HEAD", cwd=base).stdout.strip() and state["migrations"] == migrations(base))
        check("the base does not have project.toml (so it never clashes)", not (base / "project.toml").exists())
        check("the setup leaves everything in one commit", run("git", "status", "--porcelain", cwd=project).stdout == "")
        check("the base stays as a pull-only remote", "no-push-to-the-base" in run("git", "remote", "get-url", "--push", "base", cwd=project).stdout)
        run("git", "remote", "set-url", "base", str(base), cwd=project)
        inherited = run(sys.executable, "-I", "tools/test_setup.py", cwd=project, ok=False)
        check("its own verification does not try to set up a project from it", inherited.returncode == 0 and "tested in the base" in inherited.stdout,
              inherited.stdout + inherited.stderr)

        # --- A new feature in the project ---
        dry = run(sys.executable, "-I", "tools/new_feature.py", "orders", "--title", "Orders", "--dry-run", cwd=project)
        check("the dry run says what it would create and creates nothing", "OrdersRoute.kt" in dry.stdout and not (project / "feature/orders").exists())
        run(sys.executable, "-I", "tools/new_feature.py", "orders", "--title", "Orders", "--title-es", "Pedidos", cwd=project)
        check("the new feature brings its route, its screen and its test", all((project / f).exists() for f in (
            "feature/orders/api/src/commonMain/kotlin/dev/keel/feature/orders/api/OrdersRoute.kt",
            "feature/orders/impl/src/commonMain/kotlin/dev/keel/feature/orders/impl/OrdersScreen.kt",
            "feature/orders/impl/src/commonTest/kotlin/dev/keel/feature/orders/impl/OrdersViewModelTest.kt")))
        check("its texts go with the project's, not with the base's",
              (project / "config/texts/project/orders.toml").exists() and not (project / "config/texts/orders.toml").exists())
        texts = (project / "foundation/common/src/commonMain/kotlin/dev/keel/foundation/common/Texts.kt").read_text(encoding="utf-8")
        check("and they can already be used", "object Orders {" in texts and '"Pedidos"' in texts)
        shutil.copytree(project / "tools/templates/feature", project / "tools/templates/project/feature")
        own = project / "tools/templates/project/feature/feature/__name__/api/build.gradle.kts.tmpl"
        own.write_text("// From the project: {{name}}\n" + own.read_text(encoding="utf-8"), encoding="utf-8")
        run(sys.executable, "-I", "tools/new_feature.py", "agenda", "--title", "Agenda", cwd=project)
        check("if the project has its own templates, the generator uses them",
              (project / "feature/agenda/api/build.gradle.kts").read_text(encoding="utf-8").startswith("// From the project: agenda"))
        check("a repeated name is rejected", run(sys.executable, "-I", "tools/new_feature.py", "orders", "--title", "X", cwd=project, ok=False).returncode != 0)
        check("the project's texts are still well formed", run(sys.executable, "-I", "tools/texts.py", "--check", cwd=project, ok=False).returncode == 0)
        only = project / "config/texts/project/languages.toml"
        only.write_text('only = ["es"]\n', encoding="utf-8")
        run(sys.executable, "-I", "tools/texts.py", cwd=project)
        texts = (project / "foundation/common/src/commonMain/kotlin/dev/keel/foundation/common/Texts.kt").read_text(encoding="utf-8")
        locales = (project / "apps/app-android/src/main/res/xml/locales_config.xml").read_text(encoding="utf-8")
        check("a project that speaks only Spanish keeps only Spanish, with the base's order of parameters",
              'listOf("es")' in texts and "when (l)" not in texts and 'fun shortDate(month: Any, day: Any): String = "${day} ${month}"' in texts
              and 'android:name="en"' not in locales and not (project / "iosApp/Shared/en.lproj/InfoPlist.strings").exists())
        only.unlink()
        run(sys.executable, "-I", "tools/texts.py", cwd=project)

        # --- The feature is connected to the app with the project's files only (the base does not touch them when updating) ---
        own_file = project / "project.properties"
        own_file.write_text(own_file.read_text(encoding="utf-8").replace(
            "app.modules=:extras:purchases, :extras:revenuecat",
            "app.modules=:extras:purchases, :extras:revenuecat, :feature:orders:api, :feature:orders:impl"), encoding="utf-8")
        screens = project / "apps/app-shared/src/commonMain/kotlin/dev/keel/app/ProjectScreens.kt"
        code = screens.read_text(encoding="utf-8")
        code = code.replace("import dev.keel.foundation.navigation.Navigator\n",
                            "import dev.keel.foundation.navigation.Navigator\nimport dev.keel.feature.orders.api.OrdersRoute\n"
                            "import dev.keel.feature.orders.impl.ordersScreen\n")
        code = code.replace("internal fun NavScreens.projectScreens(navigator: Navigator) {\n",
                            "internal fun NavScreens.projectScreens(navigator: Navigator) {\n    ordersScreen(onBack = { navigator.back() })\n")
        code = code.replace("internal fun ScreenNames.Builder.projectScreenNames() {\n",
                            "internal fun ScreenNames.Builder.projectScreenNames() {\n    screen<OrdersRoute>(\"orders\")\n")
        screens.write_text(code, encoding="utf-8")
        check("the feature is connected to the app in the project's files",
              "ordersScreen(onBack" in code and 'screen<OrdersRoute>("orders")' in code and ":feature:orders:impl" in own_file.read_text(encoding="utf-8"))

        # --- Another app from the same code ---
        run(sys.executable, "-I", "tools/new_app.py", "kids", "--name", "Kids", "--id", "com.example.kids", "--color", "#3a2d6b", cwd=project)
        kids = (project / "apps/kids-shared/app.properties").read_text(encoding="utf-8")
        check("another app gets its folders and says only what sets it apart",
              all((project / f).exists() for f in ("apps/kids-shared/build.gradle.kts", "apps/kids-android/build.gradle.kts", "iosApp/Kids/Assets.xcassets"))
              and "app.name=Kids" in kids and "app.id=com.example.kids" in kids and "brand.color=#3A2D6B" in kids and "app.version" not in kids)
        check("its Android entry point uses its own graph", "projects.apps.kidsShared" in (project / "apps/kids-android/build.gradle.kts").read_text(encoding="utf-8"))
        listed = run(sys.executable, "-I", "tools/apps.py", cwd=project).stdout
        check("the project lists both apps, the base's first", listed.splitlines()[0].startswith("app: Tienda Sól 2") and "kids: Kids (com.example.kids), iOS target Kids" in listed, listed)
        run(sys.executable, "-I", "tools/apps.py", "--xcode", cwd=project)
        check("iOS gets a target for it", "  Kids:\n    templates: [KeelApp]" in (project / "iosApp/Apps.yml").read_text(encoding="utf-8"))
        check("its icons are up to date", run(sys.executable, "-I", "tools/brand.py", "--check", cwd=project, ok=False).returncode == 0)
        check("a repeated app or id is rejected",
              run(sys.executable, "-I", "tools/new_app.py", "kids", "--name", "K", "--id", "com.example.k2", cwd=project, ok=False).returncode != 0
              and run(sys.executable, "-I", "tools/new_app.py", "kids2", "--name", "K", "--id", "com.example.kids", cwd=project, ok=False).returncode != 0)
        if "--thorough" in sys.argv:
            kids_build = subprocess.run(["./gradlew", ":apps:kids-android:assembleDebug", ":apps:kids-desktop:compileKotlin", "-q"], cwd=project,
                                        capture_output=True, text=True, env={**os.environ, **ENV})
            check("the other app builds on Android and desktop", kids_build.returncode == 0, kids_build.stderr[-3000:])
            # The expensive part: the freshly created project, with its optional modules and its feature connected,
            # passes its own full verification (tests, Android, iOS and desktop). It takes as long as compiling
            # everything from scratch.
            inside = {**os.environ, **ENV}
            # What the setup tells whoever creates the project: with other colors, the catalog snapshots are recorded again.
            print("   thorough: recording the catalog snapshots with the project's brand…", flush=True)
            recorded = subprocess.run(["./gradlew", ":foundation:designsystem:jvmTest", "--tests", "*CatalogSnapshotTest*", "-q"], cwd=project,
                                      capture_output=True, text=True, env={**inside, "KEEL_SNAPSHOTS_RECORD": "1"})
            check("the catalog snapshots are recorded with the project's brand", recorded.returncode == 0, (recorded.stdout + recorded.stderr)[-3000:])
            print("   thorough: tools/verify.sh inside the freshly created project…", flush=True)
            done = subprocess.run(["tools/verify.sh"], cwd=project, capture_output=True, text=True, env=inside)
            failed = sorted({f"{path.relative_to(project).parts[0]}/{path.relative_to(project).parts[1]}: {case} — {why[:400]}"
                             for path in project.glob("**/build/test-results/**/*.xml")
                             for case, why in re.findall(r'<testcase name="([^"]+)"[^>]*>\s*<(?:failure|error) message="([^"]*)"', path.read_text(encoding="utf-8", errors="replace"))})
            tail = "\n".join((done.stdout + done.stderr).splitlines()[-40:] + ["Tests that failed:"] + failed)
            check("the freshly created project passes its own verification", done.returncode == 0 and "All passed." in done.stdout, tail)
        run("git", "add", "-A", cwd=project)
        run("git", "commit", "--quiet", "-m", "Orders, connected to the app", cwd=project)

        # --- The project does its own thing: it changes a file the base is going to move, and adds one of its own ---
        with (project / MOVED[0]).open("a", encoding="utf-8") as f:
            f.write("\nA note from the project.\n")
        (project / "NOTES.md").write_text("From the project.\n", encoding="utf-8")
        with (project / "README.md").open("a", encoding="utf-8") as f:
            f.write("\nWritten by the project.\n")
        run("git", "add", "-A", cwd=project)
        run("git", "commit", "--quiet", "-m", "The project's own work", cwd=project)

        # --- The base publishes a version: something new, and it moves that file, declaring it as a migration ---
        run("git", "mv", *MOVED, cwd=base)
        (base / "NEW-IN-THE-BASE.md").write_text("New.\n", encoding="utf-8")
        with (base / "README.md").open("a", encoding="utf-8") as f:
            f.write("\nThe base changed its README.\n")
        with (base / "config/migrations.toml").open("a", encoding="utf-8") as f:
            f.write('\n[[migration]]\nid = "test-moves-guide"\nversion = "v9.9.9"\ntitle = "The extras README becomes GUIDE"\n'
                    'why = "To test."\nrenames = [["extras/README.md", "extras/GUIDE.md"]]\nmanual = "Check your links."\n')
        run(sys.executable, "-I", "tools/migrations.py", "--check", cwd=base)
        run("git", "add", "-A", cwd=base)
        run("git", "commit", "--quiet", "-m", "v9.9.9", cwd=base)
        run("git", "tag", "v9.9.9", cwd=base)

        # --- The project moves up to that version ---
        dirty = project / "dirty.txt"
        dirty.write_text("x", encoding="utf-8")
        check("with uncommitted changes it does not update", run("tools/update_base.sh", "v9.9.9", cwd=project, ok=False).returncode != 0)
        dirty.unlink()
        update = run("tools/update_base.sh", "v9.9.9", cwd=project, ok=False)
        out = update.stdout + update.stderr
        check("the update finishes well", update.returncode == 0, out)
        check("it brings what is new in the base", (project / "NEW-IN-THE-BASE.md").exists())
        readme = (project / "README.md").read_text(encoding="utf-8")
        check("the project's README stays as it was, with no conflict",
              readme.startswith("# Tienda Sól 2\n") and "Written by the project." in readme and "The base changed" not in readme and "<<<<" not in readme)
        check("and BASE.md says what the new base brings", "The base changed its README." in (project / "BASE.md").read_text(encoding="utf-8"))
        moved = project / MOVED[1]
        check("it moves what the base moved", moved.exists() and not (project / MOVED[0]).exists())
        check("and keeps what the project had changed there", "A note from the project." in moved.read_text(encoding="utf-8"))
        check("it keeps what belongs to the project", (project / "NOTES.md").exists() and "app.id=com.example.shop" in (project / "identity.properties").read_text(encoding="utf-8"))
        check("it states the migration and what is manual", "The extras README becomes GUIDE" in out and "MANUAL: Check your links." in out, out)
        state = tomllib.loads((project / "project.toml").read_text(encoding="utf-8"))["base"]
        check("it records the version and the migration", state["version"] == "v9.9.9" and state["migrations"] == migrations(base) and "test-moves-guide" in state["migrations"], str(state))
        check("it leaves nothing half done", run("git", "status", "--porcelain", cwd=project).stdout == "")
        again = run("tools/update_base.sh", "v9.9.9", cwd=project, ok=False)
        check("running it again does nothing", again.returncode == 0 and "You were already on v9.9.9" in again.stdout, again.stdout + again.stderr)
    print(f"Setting up and updating a project pass ({checks} checks).")


if __name__ == "__main__":
    main()
