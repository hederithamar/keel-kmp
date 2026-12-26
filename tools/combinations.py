#!/usr/bin/env python3
"""The optional modules (extras/) and the sets that are tested together (config/combinations.toml).

    python3 -I tools/combinations.py --check           # the file is complete and this project's optional modules fit together
    python3 -I tools/combinations.py --test            # configures each set; the `thorough` ones are compiled connected to the app
    python3 -I tools/combinations.py --test payments   # only that set

Other scripts use it as a module: `load()` and `problems(extras)` (this is how a project setup checks what it is asked for).
"""
import os
import pathlib
import subprocess
import sys
import tomllib

ROOT = pathlib.Path(__file__).resolve().parent.parent
SOURCE = ROOT / "config" / "combinations.toml"
OWN = ROOT / "project.properties"


def load(root: pathlib.Path = ROOT) -> dict:
    return tomllib.loads((root / "config" / "combinations.toml").read_text(encoding="utf-8"))


def available(root: pathlib.Path = ROOT) -> list:
    return sorted(p.name for p in (root / "extras").iterdir() if (p / "build.gradle.kts").exists())


def problems(extras: list, data: dict, existing: list) -> list:
    """Why [extras] cannot be a project's set (empty = it is fine)."""
    out = [f"\"{name}\" does not exist in extras/ (there are: {', '.join(existing)})" for name in extras if name not in existing]
    for name in extras:
        for needed in data.get("optional", {}).get(name, {}).get("requires", []):
            if needed not in extras:
                out.append(f"\"{name}\" needs \"{needed}\": add it too")
    for pair in data.get("incompatible", []):
        if all(name in extras for name in pair["extras"]):
            out.append(f"{' and '.join(pair['extras'])} do not go together: {pair['why']}")
    return out


def own_extras(root: pathlib.Path = ROOT) -> list:
    """The optional modules that project.properties names (`extras=`); empty in the base."""
    path = root / "project.properties"
    if not path.exists():
        return []
    for line in path.read_text(encoding="utf-8").splitlines():
        if line.split("=", 1)[0].strip() == "extras" and "=" in line:
            return [name.strip() for name in line.split("=", 1)[1].split(",") if name.strip()]
    return []


def check() -> None:
    data, existing = load(), available()
    declared = data.get("optional", {})
    errors = [f"extras/{name} is not in [optional.{name}]" for name in existing if name not in declared]
    errors += [f"[optional.{name}] does not exist in extras/" for name in declared if name not in existing]
    errors += [f"[optional.{name}] needs its `note`" for name, entry in declared.items() if not entry.get("note")]
    names = [c.get("name") for c in data.get("combination", [])]
    errors += [f"the combination \"{n}\" is repeated" for n in set(names) if names.count(n) > 1]
    for combo in data.get("combination", []):
        errors += [f"combination \"{combo.get('name')}\": {why}" for why in problems(combo.get("extras", []), data, existing)]
    tested = {name for combo in data.get("combination", []) for name in combo.get("extras", [])}
    errors += [f"\"{name}\" is not in any [[combination]]: it is not tested with anything" for name in existing if name not in tested]
    for pair in data.get("incompatible", []):
        if len(pair.get("extras", [])) != 2 or not pair.get("why"):
            errors.append("[[incompatible]] has `extras` (a pair) and `why`")
    mine = own_extras()
    errors += [f"project.properties: {why}" for why in problems(mine, data, existing)]
    if errors:
        sys.exit("config/combinations.toml:\n  " + "\n  ".join(errors))
    known = {tuple(sorted(c.get("extras", []))) for c in data.get("combination", [])}
    note = "" if not mine or tuple(sorted(mine)) in known else f"\nWARNING: your set ({', '.join(mine)}) is not in any [[combination]]: add it so it gets tested."
    print(f"combinations: {len(existing)} optional modules, {len(names)} tested sets" + note)


def gradle(*args: str) -> None:
    done = subprocess.run(["./gradlew", *args, "-q"], cwd=ROOT, env=os.environ, capture_output=True, text=True)
    if done.returncode != 0:
        sys.exit(done.stdout + done.stderr)


def test(only: list) -> None:
    data = load()
    combos = [c for c in data.get("combination", []) if not only or c["name"] in only]
    if only and len(combos) != len(only):
        sys.exit("There is no combination with that name. The ones there are: " + ", ".join(c["name"] for c in data.get("combination", [])))
    for combo in combos:
        extras = combo.get("extras", [])
        modules = ",".join(f":extras:{name}" for name in extras)
        flags = [f"-Pkeel.extras={','.join(extras)}", f"-Pkeel.app.modules={modules}"]
        deep = combo.get("thorough", False)
        print(f"   {combo['name']}: {', '.join(extras) or 'no optional modules'}" + (" (thorough)" if deep else ""), flush=True)
        if deep:
            # Connected to the app: Metro builds the graph with what each one contributes, the desktop tests see it whole, and
            # their tests run.
            gradle(*flags, ":apps:app-shared:compileKotlinJvm", ":apps:app-desktop:compileTestKotlin", *[f":extras:{name}:jvmTest" for name in extras])
        else:
            # Cheap: have Gradle configure every module with that set (dependencies that do not exist fail here).
            gradle(*flags, "help")
    print(f"combinations: {len(combos)} sets pass")


if __name__ == "__main__":
    if "--test" in sys.argv:
        test([arg for arg in sys.argv[1:] if not arg.startswith("--")])
    else:
        check()
