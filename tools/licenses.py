#!/usr/bin/env python3
"""The licenses of what reaches the app, against the allowed list (config/licenses.toml).

    python3 -I tools/licenses.py --check   # fails if a dependency carries a license that is not allowed
    python3 -I tools/licenses.py           # also lists each license and how many dependencies carry it

Gradle (the Licensee plugin, in apps/app-shared and apps/app-android) lists the dependencies of Android, iOS and
desktop with the license each one declares; this script decides. In the base it is checked with every optional module
connected to the app; in a project, with its own (project.properties).
"""
import collections
import json
import os
import pathlib
import subprocess
import sys
import tomllib

ROOT = pathlib.Path(__file__).resolve().parent.parent
SOURCE = ROOT / "config" / "licenses.toml"
TASKS = [":apps:app-shared:licensee", ":apps:app-android:licenseeAndroidRelease"]


def reports() -> list:
    extras = sorted(p.name for p in (ROOT / "extras").iterdir() if (p / "build.gradle.kts").exists())
    # The base does not use its optional modules: here they are all connected, so a new license in one also shows up.
    flags = [] if (ROOT / "project.toml").exists() else ["-Pkeel.extras=all", "-Pkeel.app.modules=" + ",".join(f":extras:{e}" for e in extras)]
    for old in ROOT.glob("apps/*/build/reports/licensee/*/artifacts.json"):
        old.unlink()
    done = subprocess.run(["./gradlew", *flags, *TASKS, "-q"], cwd=ROOT, env=os.environ, capture_output=True, text=True)
    if done.returncode != 0:
        sys.exit(done.stdout + done.stderr)
    found = sorted(ROOT.glob("apps/*/build/reports/licensee/*/artifacts.json"))
    if not found:
        sys.exit("Licensee left no report in apps/*/build/reports/licensee")
    return found


def main() -> None:
    policy = tomllib.loads(SOURCE.read_text(encoding="utf-8"))
    allowed = set(policy.get("allowed", []))
    terms = {t["url"] for t in policy.get("terms", [])}
    excepted = {e["dependency"] for e in policy.get("exception", [])}
    missing = [x for x in policy.get("terms", []) + policy.get("exception", []) if not x.get("why")]
    if missing or not allowed:
        sys.exit("config/licenses.toml: `allowed` cannot be empty and every [[terms]] and [[exception]] has its `why`")

    by_license, problems, names, used = collections.Counter(), {}, set(), set()
    files = reports()
    for path in files:
        for artifact in json.loads(path.read_text(encoding="utf-8")):
            name = f"{artifact['groupId']}:{artifact['artifactId']}"
            if name in names:
                continue
            names.add(name)
            ids = [x["identifier"] for x in artifact.get("spdxLicenses", [])]
            urls = [x.get("url") or x.get("name") or "?" for x in artifact.get("unknownLicenses", [])]
            for label in ids + urls or ["no declared license"]:
                by_license[label] += 1
            if name in excepted:
                used.add(name)
            # With several licenses to choose from, one allowed is enough.
            elif not (any(i in allowed for i in ids) or any(u in terms for u in urls)):
                problems[name] = ", ".join(ids + urls) or "no declared license"
    if "--check" not in sys.argv:
        for label, count in by_license.most_common():
            mark = " " if label in allowed or label in terms else "!"
            print(f" {mark} {count:4}  {label}")
    if problems:
        lines = [f"{name}: {why}" for name, why in sorted(problems.items())]
        sys.exit("Dependencies with a license that config/licenses.toml does not allow:\n  " + "\n  ".join(lines)
                 + "\nRemove the dependency, or accept its license there (allowed, [[terms]] or [[exception]]) with its reason.")
    stale = sorted(excepted - used)
    note = f"\nWARNING: exceptions that are no longer needed: {', '.join(stale)}" if stale else ""
    print(f"licenses: {len(names)} dependencies across {len(files)} platforms, all allowed" + note)


if __name__ == "__main__":
    main()
