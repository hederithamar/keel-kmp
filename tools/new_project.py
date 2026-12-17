#!/usr/bin/env python3
"""Sets up a new project from this base.

    python3 -I tools/new_project.py ~/projects/my-app --name "My App" --id com.mycompany.myapp
    python3 -I tools/new_project.py ~/projects/my-app --name "My App" --id com.mycompany.myapp --extras purchases,revenuecat

What it asks, what it writes, what it moves and what it leaves is in config/setup.toml: this script only carries it
out. It copies the base into the folder (with its history, so you can bring in what is new later), leaves the base as
the `base` remote and saves everything in one commit. It does not touch this folder or push anything anywhere. What
is not passed keeps the sample value.
"""
import argparse
import json
import pathlib
import re
import subprocess
import sys
import tomllib

ROOT = pathlib.Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tools"))
import combinations  # noqa: E402  (a neighbor of this script)

MANIFEST = ROOT / "config" / "setup.toml"
FORMS = {
    "id": (re.compile(r"^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$"), "must be like com.mycompany.myapp (lowercase, with a dot)"),
    "color": (re.compile(r"^#[0-9A-Fa-f]{6}$"), "must be a color like #1E2128"),
    "hours": (re.compile(r"^-?\d{1,2}$"), "is whole hours, like -6"),
}


def run(*command, cwd):
    subprocess.run(command, cwd=cwd, check=True)


def check(manifest: dict, values: dict) -> list:
    """Checks what was passed before creating anything; returns the optional modules asked for."""
    for field in manifest["field"]:
        value, form = values.get(field["option"]), field.get("form")
        if value and form and not FORMS[form][0].match(value):
            sys.exit(f"--{field['option']} {FORMS[form][1]}")
    if any("\n" in v for v in values.values() if v):
        sys.exit("Values go on a single line")
    extras = [name.strip() for name in (values.get(manifest["optional_modules"]["option"]) or "").split(",") if name.strip()]
    wrong = combinations.problems(extras, combinations.load(), combinations.available())
    if wrong:
        sys.exit("--" + manifest["optional_modules"]["option"] + ": " + "; ".join(wrong))
    return extras


def write_identity(path: pathlib.Path, by_key: dict) -> None:
    """Changes only the value of each key: the file's comments stay as they are."""
    lines = path.read_text(encoding="utf-8").splitlines()
    for i, line in enumerate(lines):
        key = line.split("=", 1)[0].strip()
        if "=" in line and not line.lstrip().startswith("#") and key in by_key:
            lines[i] = f"{key}={by_key.pop(key)}"
    if by_key:
        sys.exit(f"{path.name} does not have: " + ", ".join(by_key))
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")


def main() -> None:
    manifest = tomllib.loads(MANIFEST.read_text(encoding="utf-8"))
    stray = [key for table in manifest.get("template", []) + manifest.get("move", []) for key in table if key in ("generate", "next_steps", "identity")]
    if stray or not manifest.get("generate"):
        sys.exit("config/setup.toml: `identity`, `generate` and `next_steps` go at the top, before the first table")
    parser = argparse.ArgumentParser(description="Sets up a new project from this base.")
    parser.add_argument("target", help="the new project's folder (it must not exist)")
    for field in manifest["field"]:
        parser.add_argument(f"--{field['option']}", help=field["help"], required=field.get("required", False))
    for text in manifest.get("text", []):
        parser.add_argument(f"--{text['option']}", help=text["help"])
    parser.add_argument(f"--{manifest['optional_modules']['option']}", help=manifest["optional_modules"]["help"])
    values = vars(parser.parse_args())
    target = pathlib.Path(values.pop("target")).expanduser().resolve()
    extras = check(manifest, values)
    if target.exists():
        sys.exit(f"{target} already exists: pick a new folder")
    if subprocess.run(["git", "status", "--porcelain"], cwd=ROOT, capture_output=True, text=True, check=True).stdout.strip():
        sys.exit("The base has uncommitted changes: the project is created from its last commit. Commit them or discard them.")

    run("git", "clone", "--quiet", str(ROOT), str(target), cwd=ROOT)
    # The base stays as `base` (what is new comes from there); `origin` is set once the project has its repository.
    base = subprocess.run(["git", "remote", "get-url", "origin"], cwd=ROOT, capture_output=True, text=True).stdout.strip()
    run("git", "remote", "rename", "origin", "base", cwd=target)
    if base:
        run("git", "remote", "set-url", "base", base, cwd=target)
    # The base is pull only: a push by mistake must not reach it.
    run("git", "remote", "set-url", "--push", "base", "no-push-to-the-base", cwd=target)

    by_key = {field["key"]: values[field["option"]] for field in manifest["field"] if values.get(field["option"])}
    write_identity(target / manifest["identity"], {**by_key, **manifest.get("fixed", {})})
    for text in manifest.get("text", []):
        if values.get(text["option"]):
            said = json.dumps(values[text["option"]], ensure_ascii=False)
            each = ", ".join(f"{language} = {said}" for language in text["languages"])
            (target / text["file"]).write_text(f"# {text['comment']}\n{text['key']} = {{ {each} }}\n", encoding="utf-8")
    for move in manifest.get("move", []):
        run("git", "mv", move["from"], move["to"], cwd=target)
    filled = {**{k: v or "" for k, v in values.items()}, "extras": ",".join(extras), "modules": ", ".join(f":extras:{name}" for name in extras)}
    for template in manifest.get("template", []):
        text = (target / template["from"]).read_text(encoding="utf-8")
        for name, value in filled.items():
            text = text.replace("{{" + name + "}}", value)
        (target / template["to"]).write_text(text, encoding="utf-8")
    for command in manifest.get("generate", []):
        run(sys.executable, "-I", *command, cwd=target)
    run("git", "add", "-A", cwd=target)
    run("git", "commit", "--quiet", "-m", f"{values['name']}: the project's identity", cwd=target)

    print(f"\nDone: {values['name']} ({values['id']}) in {target}\n\nWhat comes next, in that folder:")
    for number, step in enumerate(manifest.get("next_steps", []), 1):
        print(f"  {number}. {step}")
    notes = combinations.load().get("optional", {})
    if extras:
        print("\nThe optional modules you turned on:")
        for name in extras:
            print(f"  {name}: {notes[name]['note']}")
    print("\nTo bring in what is new in the base later: tools/update_base.sh <version>  (what each one brings: CHANGELOG.md)\n")


if __name__ == "__main__":
    main()
