#!/usr/bin/env python3
"""Every feature comes in with its tests: one per flow (docs/testing.md).

    python3 -I tools/flows.py           # lists the tested flows of each feature
    python3 -I tools/flows.py --check   # fails if a feature has no tests at all, or an end-to-end flow has no header

A flow is what the person does from start to finish ("signs in with their email", "redeems a code"): each `@Test` in
`feature/<name>/impl` counts as one. The features a project adds also go through here.
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
TEST = re.compile(r"@Test\s+(?:@\w+(?:\([^)]*\))?\s+)*fun\s+(`[^`]+`|\w+)")


def flows(feature: pathlib.Path) -> list:
    found = []
    for source in sorted((feature / "impl" / "src").glob("*Test/**/*.kt")):
        found += [(source.name, name.strip("`")) for name in TEST.findall(source.read_text(encoding="utf-8"))]
    return found


def headerless() -> list:
    """The end-to-end flows (.maestro/) that do not start by saying which flow they are and what they intend."""
    missing = []
    for flow in sorted((ROOT / ".maestro").rglob("*.yaml")):
        head = flow.read_text(encoding="utf-8").split("\n---", 1)[0].splitlines()
        if not (head and head[0].startswith("# Flow: ") and any(line.startswith("# Intent: ") for line in head)):
            missing.append(str(flow.relative_to(ROOT)))
    return missing


def main() -> None:
    features = sorted(p for p in (ROOT / "feature").iterdir() if (p / "impl" / "build.gradle.kts").exists())
    by_feature = {f.name: flows(f) for f in features}
    empty = [name for name, tests in by_feature.items() if not tests]
    if "--check" in sys.argv:
        if empty:
            sys.exit("Features with no tests at all (each one comes in with one per flow, docs/testing.md): " + ", ".join(empty))
        if headerless():
            sys.exit("End-to-end flows without their header (`# Flow: …` on the first line and `# Intent: …`): " + ", ".join(headerless()))
        end_to_end = len(list((ROOT / ".maestro").glob("*.yaml")))
        print(f"flows: {len(by_feature)} features, {sum(map(len, by_feature.values()))} tested flows, {end_to_end} end to end")
        return
    for name, tests in by_feature.items():
        print(f"{name} ({len(tests)})")
        for source, test in tests:
            print(f"  {test}  — {source}")
    if empty:
        print("\nNO TESTS: " + ", ".join(empty))


if __name__ == "__main__":
    main()
