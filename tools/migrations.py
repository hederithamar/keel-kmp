#!/usr/bin/env python3
"""The base's migrations (config/migrations.toml) and the project's state (project.toml).

    python3 -I tools/migrations.py --check           # the migrations file is well formed (for verify.sh)
    python3 -I tools/migrations.py born              # (new_project.py calls it) records which version the project is born from
    python3 -I tools/migrations.py before <ref>      # (update_base.sh calls it) applies the pending renames
    python3 -I tools/migrations.py after <ref> <v>   # records the version and the migrations, and says what is manual

`project.toml` belongs to the project: the base does not have it, so it never clashes when updating. Do not edit it
by hand.
"""
import datetime
import json
import pathlib
import subprocess
import sys
import tomllib

ROOT = pathlib.Path(__file__).resolve().parent.parent
SOURCE = "config/migrations.toml"
STATE = ROOT / "project.toml"
REQUIRED = ("id", "version", "title", "why")
ALLOWED = set(REQUIRED) | {"renames", "manual"}


def git(*args: str, check: bool = True) -> str:
    return subprocess.run(["git", *args], cwd=ROOT, capture_output=True, text=True, check=check).stdout.strip()


def parse(text: str) -> list:
    """The migrations in [text], in order; fails if any of them is badly written."""
    items = tomllib.loads(text).get("migration", [])
    errors, seen = [], set()
    for i, m in enumerate(items, 1):
        name = m.get("id", f"number {i}")
        for key in REQUIRED:
            if not isinstance(m.get(key), str) or not m[key].strip():
                errors.append(f"{name}: `{key}` is missing")
        for key in m:
            if key not in ALLOWED:
                errors.append(f"{name}: `{key}` is not a field (allowed: {', '.join(sorted(ALLOWED))})")
        if m.get("id") in seen:
            errors.append(f"{name}: the id is repeated")
        seen.add(m.get("id"))
        for pair in m.get("renames", []):
            ok = isinstance(pair, list) and len(pair) == 2 and all(isinstance(p, str) and p.strip() for p in pair)
            if not ok:
                errors.append(f"{name}: each rename is a [from, to] pair")
            elif any(p.startswith("/") or ".." in pathlib.PurePosixPath(p).parts for p in pair):
                errors.append(f"{name}: the paths of a rename are relative to the root and do not leave it")
    if errors:
        sys.exit(f"{SOURCE}:\n  - " + "\n  - ".join(errors))
    return items


def at(ref: str) -> list:
    """The migrations as they are at [ref] (a version of the base that has not been pulled yet)."""
    shown = subprocess.run(["git", "show", f"{ref}:{SOURCE}"], cwd=ROOT, capture_output=True, text=True)
    return parse(shown.stdout) if shown.returncode == 0 else []


def state() -> dict:
    return tomllib.loads(STATE.read_text(encoding="utf-8")).get("base", {}) if STATE.exists() else {}


def write_state(version: str, commit: str, done: list) -> None:
    lines = [
        "# Which version of the base this project comes from and which of its migrations it already has. Written by",
        "# tools/new_project.py and tools/update_base.sh: do not edit by hand. It is yours: the base does not have this file.",
        "[base]",
        f"version = {json.dumps(version)}",
        f"commit = {json.dumps(commit)}",
        f"updated = {json.dumps(datetime.date.today().isoformat())}",
        "migrations = [" + ", ".join(json.dumps(i) for i in done) + "]",
    ]
    STATE.write_text("\n".join(lines) + "\n", encoding="utf-8")


def pending(ref: str) -> list:
    done = set(state().get("migrations", []))
    return [m for m in at(ref) if m["id"] not in done]


def before(ref: str) -> None:
    """The pending renames, before the merge: this way what the project had at the old path reaches the new one."""
    moved = []
    for m in pending(ref):
        for src, dst in m.get("renames", []):
            if (ROOT / src).exists() and not (ROOT / dst).exists():
                (ROOT / dst).parent.mkdir(parents=True, exist_ok=True)
                git("mv", src, dst)
                moved.append(f"{src} → {dst}")
    if moved:
        git("commit", "--quiet", "-m", "Before updating the base: move what the base moved\n\n" + "\n".join(moved))
        print("Moved, as in the base:\n  " + "\n  ".join(moved))


def after(ref: str, version: str) -> None:
    todo = pending(ref)
    for m in todo:
        print(f"\nMigration {m['id']} ({m['version']}): {m['title']}\n  Why: {m['why']}")
        if m.get("manual"):
            print(f"  MANUAL: {m['manual']}")
    write_state(version, git("rev-parse", "--short", ref + "^{commit}"), [m["id"] for m in at(ref)])
    git("add", "--", STATE.name)


def born() -> None:
    described = git("describe", "--tags", "--exact-match", "HEAD", check=False) or "untagged"
    write_state(described, git("rev-parse", "--short", "HEAD"), [m["id"] for m in parse((ROOT / SOURCE).read_text(encoding="utf-8"))])


def main() -> None:
    args = sys.argv[1:]
    if args == ["--check"]:
        count = len(parse((ROOT / SOURCE).read_text(encoding="utf-8")))
        print(f"The migrations are well formed ({count}).")
    elif args == ["born"]:
        born()
    elif len(args) == 2 and args[0] == "before":
        before(args[1])
    elif len(args) == 3 and args[0] == "after":
        after(args[1], args[2])
    else:
        sys.exit(__doc__)


if __name__ == "__main__":
    main()
