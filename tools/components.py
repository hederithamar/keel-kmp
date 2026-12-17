#!/usr/bin/env python3
"""The component documentation, with the same tree as the code: one page per file in
foundation/designsystem/.../component, built from its KDoc, its signature and its catalog sample.

    python3 -I tools/components.py           # writes docs/components/
    python3 -I tools/components.py --check   # fails if it is not up to date with the code (tools/verify.sh runs it)

What each page says comes from the KDoc: to fix a page, fix the KDoc. What has no KDoc is marked as such.
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
SOURCE = ROOT / "foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component"
CATALOG = ROOT / "foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/catalog/KeelCatalog.kt"
SNAPSHOTS = "foundation/designsystem/src/jvmTest/snapshots"
OUT = ROOT / "docs" / "components"
START = re.compile(r"^(?:@Composable\s+)?(?:(public|internal|private)\s+)?(?:inline\s+)?fun\s+(?:<[^>]+>\s+)?(?:[\w.<>?, ]+\.)?(\w+)\s*\(", re.M)
ENTRY = re.compile(r'CatalogEntry\("([^"]+)",\s*"([^"]+)",\s*"([^"]+)"\)')


def kdoc_before(text: str, at: int) -> str:
    """The KDoc attached to the declaration that starts at [at] (skipping its annotations)."""
    head = text[:at].rstrip()
    while True:
        line_start = head.rfind("\n") + 1
        if head[line_start:].lstrip().startswith("@"):
            head = head[:line_start].rstrip()
        else:
            break
    if not head.endswith("*/"):
        return ""
    body = head[head.rfind("/**") + 3:-2]
    lines = [re.sub(r"^\s*\* ?", "", line) for line in body.splitlines()]
    return "\n".join(lines).strip()


def signature(text: str, open_at: int) -> str:
    depth = 0
    for i in range(open_at, len(text)):
        depth += text[i] in "(<{[" and text[i] != "<"
        depth -= text[i] in ")}]"
        if depth == 0:
            return text[open_at + 1:i]
    return ""


def parameters(sig: str) -> list:
    parts, depth, current = [], 0, ""
    for ch in sig:
        if ch in "(<[{":
            depth += 1
        elif ch in ")>]}" and not current.endswith("-"):
            depth -= 1
        if ch == "," and depth == 0:
            parts.append(current)
            current = ""
        else:
            current += ch
    parts.append(current)
    out = []
    for part in parts:
        part = " ".join(part.split())
        part = re.sub(r"^(?:@\w+(?:\([^)]*\))?\s+)*(?:noinline |crossinline |vararg )*", "", part)
        if ":" not in part:
            continue
        name, rest = part.split(":", 1)
        kind, _, default = rest.partition(" = ")
        out.append((name.strip(), kind.strip(), default.strip()))
    return out


def composables(path: pathlib.Path) -> list:
    text = path.read_text(encoding="utf-8")
    found = []
    for match in START.finditer(text):
        line_start = text.rfind("\n", 0, match.start()) + 1
        before = text[:line_start].rstrip().splitlines()[-1:] or [""]
        composable = "@Composable" in match.group(0) or before[0].strip().startswith("@Composable") or "@Composable" in "\n".join(text[:line_start].rstrip().splitlines()[-3:])
        if match.group(1) in ("internal", "private") or not composable:
            continue
        found.append((match.group(2), kdoc_before(text, line_start), parameters(signature(text, match.end() - 1))))
    return found


def cell(value: str) -> str:
    return "`" + value.replace("|", "\\|") + "`" if value else ""


def page(path: pathlib.Path, items: list, samples: dict) -> str:
    rel = path.relative_to(ROOT)
    name = path.stem
    lines = [f"# {name}", "", f"<!-- Generated from {rel} (python3 -I tools/components.py): do not edit by hand; fix the KDoc. -->", "",
             f"Code: [`{rel}`](../../{rel})", ""]
    shown = [(sample, group) for title, (sample, group) in samples.items() if any(re.search(rf"\b{re.escape(n)}\b", title) for n, _, _ in items)]
    for sample, group in shown:
        lines += [f"Catalog sample \"{sample}\" ({group}), in light and in dark:", "",
                  f"![{sample}, light](../../{SNAPSHOTS}/{sample}-light.png) ![{sample}, dark](../../{SNAPSHOTS}/{sample}-dark.png)", ""]
    for fun, doc, params in items:
        lines += [f"## {fun}", "", doc or "*No KDoc yet.*", ""]
        if params:
            lines += ["| Parameter | Type | Default |", "| --- | --- | --- |"]
            lines += [f"| `{n}` | {cell(k)} | {cell(d) or 'required'} |" for n, k, d in params]
            lines.append("")
    return "\n".join(lines).rstrip("\n") + "\n"


def build() -> dict:
    samples = {title: (sample, group) for sample, group, title in ENTRY.findall(CATALOG.read_text(encoding="utf-8"))}
    files, index = {}, []
    for path in sorted(SOURCE.glob("*.kt")):
        items = composables(path)
        if not items:
            continue
        files[OUT / f"{path.stem}.md"] = page(path, items, samples)
        first = (items[0][1].split("\n\n")[0].replace("\n", " ") if items[0][1] else "")
        index.append(f"| [{path.stem}]({path.stem}.md) | {', '.join(f'`{n}`' for n, _, _ in items)} | {first[:160] + ('…' if len(first) > 160 else '')} |")
    files[OUT / "README.md"] = "\n".join([
        "# Components", "",
        "<!-- Generated (python3 -I tools/components.py): do not edit by hand. -->", "",
        "One page per file in `foundation/designsystem/.../component`, with the same name: what it says comes from the KDoc, the",
        "parameters from the signature, and the image from its sample in the catalog (`KeelCatalog`). `tools/verify.sh`",
        "fails if a page is not up to date with its code.", "",
        "## How to extend one", "",
        "- **Colors, shapes and type** are not written in the component: they come from `KeelTheme` (`colors`, `shapes`,",
        "  `typography`). A new color is a new token in `theme/`, not a `Color(0x…)` in the screen.",
        "- **A variant** (another button style, another card tone) is one more value in its model (`ButtonStyle`,",
        "  `ColorFamily`), not a copied component.",
        "- **A new one** goes in `component/` with its KDoc, its sample in `KeelCatalog` and its snapshot",
        "  (`KEEL_SNAPSHOTS_RECORD=1 ./gradlew :foundation:designsystem:jvmTest --tests \"*CatalogSnapshotTest*\"`); its page",
        "  shows up here when you run `python3 -I tools/components.py`.",
        "- **Motion** respects `KeelTheme.motion` (full, reduced or off): use its `tween`/`gentle`, not",
        "  loose durations.",
        "- In a project, a component of your own goes in your feature or in a module of yours; only what serves any app",
        "  goes into `foundation/designsystem`.", "",
        "Why things are the way they are: [decisions](../decisions/README.md).", "",
        "| File | Provides | What it is |", "| --- | --- | --- |", *index]) + "\n"
    return files


def main() -> None:
    files = build()
    if "--check" in sys.argv:
        stale = [str(p.relative_to(ROOT)) for p, text in files.items() if not p.exists() or p.read_text(encoding="utf-8") != text]
        extra = [str(p.relative_to(ROOT)) for p in OUT.glob("*.md") if p not in files] if OUT.exists() else []
        if stale or extra:
            sys.exit("docs/components is not up to date with the code (run python3 -I tools/components.py):\n  " + "\n  ".join(stale + extra))
        print(f"components: {len(files) - 1} pages, up to date")
        return
    OUT.mkdir(parents=True, exist_ok=True)
    for old in OUT.glob("*.md"):
        if old not in files:
            old.unlink()
    for path, text in files.items():
        path.write_text(text, encoding="utf-8")
    print(f"components: {len(files) - 1} pages in docs/components/")


if __name__ == "__main__":
    main()
