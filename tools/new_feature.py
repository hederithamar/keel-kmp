#!/usr/bin/env python3
"""Creates a new feature, ready to compile: its route, its screen, its ViewModel, its texts and its test.

    python3 -I tools/new_feature.py orders --title "Orders" --title-es "Pedidos"

It leaves:
  feature/orders/api    the route (`OrdersRoute`): the only thing other modules see
  feature/orders/impl   `ordersScreen(onBack)`, the screen, the ViewModel and its test
  config/texts/…        its texts (in a project, in config/texts/project/orders.toml)

It does not connect it to the app: that is three lines in apps/app-shared, which it tells you at the end. This way a
half-done feature breaks nothing. settings.gradle.kts finds it on its own.
"""
import argparse
import pathlib
import re
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
NAME = re.compile(r"^[a-z][a-z0-9]{1,23}$")
RESERVED = {"api", "impl", "build", "common", "project", "class", "object", "package", "interface", "fun", "val", "var"}


TEMPLATES = ROOT / "tools/templates/feature"
OWN_TEMPLATES = ROOT / "tools/templates/project/feature"
SUFFIX = ".tmpl"


def templates() -> pathlib.Path:
    """The project's templates if it has them (tools/templates/project/feature); otherwise, the base's."""
    return OWN_TEMPLATES if OWN_TEMPLATES.is_dir() else TEMPLATES


def files(name: str, title: str, title_es: str) -> dict:
    """Path → content of each file of the feature, from the templates (tools/templates/feature/README.md)."""
    cls = name[0].upper() + name[1:]
    quoted = lambda text: '"' + text.replace("\\", "\\\\").replace('"', '\\"') + '"'
    values = {
        "name": name, "Name": cls, "title": title, "title_es": title_es,
        "title_quoted": quoted(title), "title_es_quoted": quoted(title_es),
    }
    texts = "config/texts/project" if (ROOT / "project.toml").exists() else "config/texts"
    source = templates()
    made = {}
    for template in sorted(source.rglob("*" + SUFFIX)):
        rel = template.relative_to(source).as_posix()[: -len(SUFFIX)].replace("__name__", name).replace("__Name__", cls)
        if rel.startswith("texts/"):
            rel = texts + rel[len("texts"):]
        content = template.read_text(encoding="utf-8")
        unknown = set(re.findall(r"\{\{(\w+)\}\}", content)) - values.keys()
        if unknown:
            sys.exit(f"{template.relative_to(ROOT)}: unknown {', '.join(sorted('{{' + u + '}}' for u in unknown))} (see tools/templates/feature/README.md)")
        made[rel] = re.sub(r"\{\{(\w+)\}\}", lambda m: values[m.group(1)], content)
    if not made:
        sys.exit(f"There are no templates in {source.relative_to(ROOT)}.")
    return made


def main() -> None:
    parser = argparse.ArgumentParser(description="Creates a new feature, ready to compile.")
    parser.add_argument("name", help="lowercase, one word: orders, agenda, catalog")
    parser.add_argument("--title", required=True, help="the screen's title, in English")
    parser.add_argument("--title-es", dest="title_es", help="the title in Spanish (if missing, the same one)")
    parser.add_argument("--dry-run", dest="dry_run", action="store_true", help="only says which files it would create")
    args = parser.parse_args()
    name = args.name
    if not NAME.match(name) or name in RESERVED:
        sys.exit("The name is lowercase, a single word with no hyphens or accents (orders, agenda), and not a reserved word.")
    if (ROOT / "feature" / name).exists():
        sys.exit(f"feature/{name} already exists.")
    made = files(name, args.title, args.title_es or args.title)
    taken = [path for path in made if (ROOT / path).exists()]
    if taken:
        sys.exit("Already exists: " + ", ".join(taken))
    if args.dry_run:
        print(f"With the templates in {templates().relative_to(ROOT)}, {len(made)} files would be created:")
        for path in made:
            print("  " + path)
        return
    for path, content in made.items():
        (ROOT / path).parent.mkdir(parents=True, exist_ok=True)
        (ROOT / path).write_text(content, encoding="utf-8")
    subprocess.run([sys.executable, "-I", "tools/texts.py"], cwd=ROOT, check=True)
    cls = name[0].upper() + name[1:]
    print(f"""
Done: feature/{name} ({len(made)} files). It compiles and tests on its own:
  ./gradlew :feature:{name}:impl:jvmTest

To connect it to the app, in three places that are yours (the base does not touch them when updating):
  1. project.properties, in `app.modules` (comma-separated):
       :feature:{name}:api, :feature:{name}:impl
  2. apps/app-shared/.../ProjectScreens.kt, in projectScreens:
       {name}Screen(onBack = {{ navigator.back() }})
     and wherever you want to open it:  navigator.go({cls}Route)
  3. The same file, in projectScreenNames, its name for analytics:
       screen<{cls}Route>("{name}")
(In the base itself they go in apps/app-shared/build.gradle.kts, KeelApp.kt and AppScreens.kt.)

Its texts: {[p for p in made if p.endswith('.toml')][0]}  (after editing them: python3 -I tools/texts.py)""")


if __name__ == "__main__":
    main()
