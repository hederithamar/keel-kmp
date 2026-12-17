#!/usr/bin/env python3
"""Creates another app of the project from the same code: its own name, id, colors and modules, the same version.

    python3 -I tools/new_app.py shop --name "Shop" --id com.example.shop
    python3 -I tools/new_app.py kids --name "Kids" --id com.example.kids --color "#3A2D6B" --accent "#FFC94D"

It leaves, copied from the base's app (`app`), which stays as it is:
  apps/shop-shared/app.properties   what sets it apart: name, id, colors and `app.modules` (the modules it carries)
  apps/shop-shared, -android, -desktop   its graph and its entry points, now the project's: change them freely
  iosApp/Shop                       its icons and launch screen (the Swift code, iosApp/Shared, is shared)

settings.gradle.kts finds it on its own (`:apps:shop-android:installDebug`); tools/ios.sh build shop builds it for
iOS. Each app is another app in the stores and in Firebase: register its id there (docs/recipes.md › Another app).
"""
import argparse
import pathlib
import re
import shutil
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tools"))
from apps import App, apps  # noqa: E402

NAME = re.compile(r"^[a-z][a-z0-9]*(-[a-z0-9]+)*$")
ID = re.compile(r"^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$")
COLOR = re.compile(r"^#[0-9A-Fa-f]{6}$")
SKIP = shutil.ignore_patterns("build", ".gradle", ".kotlin")


def camel(name: str) -> str:
    head, *rest = name.split("-")
    return head + "".join(part.capitalize() for part in rest)


def main() -> None:
    parser = argparse.ArgumentParser(description="Creates another app of the project from the same code.")
    parser.add_argument("app", help="the folder name: apps/<app>-shared (lowercase, with dashes: shop, shop-mx)")
    parser.add_argument("--name", required=True, help="what the app is called on the phone")
    parser.add_argument("--id", required=True, help="its id in the stores, like com.example.shop")
    parser.add_argument("--color", help="its brand background, #RRGGBB (without it, the project's)")
    parser.add_argument("--accent", help="its logo color over the brand, #RRGGBB (without it, the project's)")
    args = parser.parse_args()

    if not NAME.match(args.app) or args.app in {"app", "shell"}:
        sys.exit(f"{args.app}: the name goes in lowercase, with dashes (shop, shop-mx), and is not app or shell")
    if not ID.match(args.id):
        sys.exit(f"{args.id}: the id goes like com.example.shop (lowercase, with a dot)")
    for color in (args.color, args.accent):
        if color and not COLOR.match(color):
            sys.exit(f"{color}: a color goes like #1E2128")
    if any(app.values.get("app.id") == args.id for app in apps()):
        sys.exit(f"{args.id}: another app of the project already has that id")
    app = App(args.app, {})
    base = App("app", {})
    for folder in (app.shared, app.android, app.desktop, app.ios):
        if folder.exists():
            sys.exit(f"{folder.relative_to(ROOT)} already exists")

    shutil.copytree(base.shared, app.shared, ignore=SKIP)
    lines = [
        f"# What sets {args.name} apart from the project's other apps; the rest comes from identity.properties.",
        "# The base reads it (build, tools/apps.py, tools/brand.py, tools/ios.sh); see docs/recipes.md › Another app.",
        f"app.name={args.name}",
        f"app.id={args.id}",
    ]
    if args.color:
        lines.append(f"brand.color={args.color.upper()}")
    if args.accent:
        lines.append(f"brand.accent={args.accent.upper()}")
    lines += [
        "# The project's modules this app carries, like project.properties › app.modules (without this line, the same).",
        "# app.modules=:feature:orders:api, :feature:orders:impl",
    ]
    (app.shared / "app.properties").write_text("\n".join(lines) + "\n", encoding="utf-8")

    accessor = f"projects.apps.{camel(args.app)}Shared"
    for source, target in ((base.android, app.android), (base.desktop, app.desktop)):
        if not source.exists():
            continue
        shutil.copytree(source, target, ignore=SKIP)
        build = target / "build.gradle.kts"
        build.write_text(build.read_text(encoding="utf-8").replace("projects.apps.appShared", accessor), encoding="utf-8")

    if (base.ios / "Assets.xcassets").exists():
        shutil.copytree(base.ios / "Assets.xcassets", app.ios / "Assets.xcassets")

    # Its icons in its colors (the images only on macOS).
    subprocess.run([sys.executable, "-I", str(ROOT / "tools/brand.py")], check=True)

    print(f"""
{args.name} is ready in apps/{args.app}-*. Next:
  ./gradlew :apps:{args.app}-android:installDebug      on Android
  tools/ios.sh run {args.app}                            on iOS
  apps/{args.app}-shared: what it carries (its build.gradle.kts and app.modules in app.properties) and its home
  (KeelApp.kt, AppScreens.kt). Register {args.id} in Firebase and the stores: docs/recipes.md › Another app.""")


if __name__ == "__main__":
    main()
