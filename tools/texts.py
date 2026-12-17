#!/usr/bin/env python3
"""The app's texts, in its languages: `Texts.kt` (foundation:common) comes from config/texts/*.toml.

    python3 -I tools/texts.py            # regenerates Texts.kt
    python3 -I tools/texts.py --check    # (verify.sh) Texts.kt up to date, languages complete and no loose text in the code
    python3 -I tools/texts.py --loose    # only lists the texts written in the code that should be here

Each file in config/texts is a section (`login.toml` → `Texts.Login`) and each key a text in its languages:

    title = { en = "Welcome back", es = "Qué bueno verte" }
    hello = { en = "Hello, {name}", es = "Hola, {name}" }           # → Texts.Login.hello(name)
    [members]                                                        # with a number: → Texts.Roles.members(count)
    en = { one = "{count} person", other = "{count} people" }
    es = { one = "{count} persona", other = "{count} personas" }

A hole is `{name}`, with a single brace; `{{like this}}` is left as is (those are the templates of the screens the
server builds). A table that is not a text is a group (`[errors]` → `Texts.Login.Errors`). English is the fallback
language: every key has it. The base's languages (BASE) are complete; one that a project adds can be partial and
what is missing comes out in English.

What belongs to the project goes in config/texts/project/*.toml, with the same format: it adds sections and keys,
changes the wording of one of the base's texts (same section and key) or adds a language to it. The base does not touch
that folder, so updating it does not clash.

A project that speaks fewer languages than the base says which in config/texts/project/languages.toml:

    only = ["es"]                                                    # the first one is the fallback

Then Texts.kt, the iOS and Android language lists and the server's texts carry only those, and the project's own texts
only need the first one. The parameters of each text still follow the holes of the base's English, so a call written
against the base passes them in the same order. A platform whose folder the project does not have is left out.
"""
import json
import pathlib
import re
import sys
import tomllib

ROOT = pathlib.Path(__file__).resolve().parent.parent
SOURCE = ROOT / "config/texts"
OUTPUT = ROOT / "foundation/common/src/commonMain/kotlin/dev/keel/foundation/common/Texts.kt"
IOS = ROOT / "iosApp/Shared"
ANDROID_LOCALES = ROOT / "apps/app-android/src/main/res/xml/locales_config.xml"
# What iOS says on the app's behalf (Info.plist) and which text it comes from: "section.key".
PLIST = {"NSCameraUsageDescription": "system.cameraUsage"}
# The sections the server uses (its notices): they also come out as JSON for the Cloud Functions.
SERVER = ROOT / "backend/firebase/functions/texts.json"
SERVER_SECTIONS = ("push",)
FALLBACK = "en"
BASE = ("en", "es")
# The languages the project keeps (config/texts/project/languages.toml); None = all of them.
ONLY = None
LANGUAGE = re.compile(r"^[a-z]{2,3}$")
KEY = re.compile(r"^[a-z][A-Za-z0-9]*$")
PLURAL = {"zero", "one", "other"}
HOLE = re.compile(r"(?<!\{)\{([a-z][A-Za-z0-9]*)\}(?!\})")
KEYWORDS = set("as break class continue do else false for fun if in interface is null object package return super this throw true try typealias typeof val var when while".split())
RESERVED = KEYWORDS | {"languages", "languageNames", "count"}


def is_text(node) -> bool:
    return isinstance(node, dict) and bool(node) and all(LANGUAGE.match(k) for k in node) and all(
        isinstance(v, str) or (isinstance(v, dict) and set(v) <= PLURAL and all(isinstance(x, str) for x in v.values())) for v in node.values()
    )


def merge(into: dict, extra: dict) -> None:
    for key, value in extra.items():
        if isinstance(value, dict) and isinstance(into.get(key), dict):
            merge(into[key], value)
        else:
            into[key] = value


def load():
    """The sections (the base's and, on top, the project's) and the format errors."""
    global FALLBACK, ONLY
    sections, errors = {}, []
    chosen = SOURCE / "project/languages.toml"
    if chosen.exists():
        try:
            only = tomllib.loads(chosen.read_text(encoding="utf-8")).get("only")
        except tomllib.TOMLDecodeError as e:
            only, errors = None, [f"{chosen.relative_to(ROOT)}: {e}"]
        if not only or not isinstance(only, list) or not all(isinstance(l, str) and LANGUAGE.match(l) for l in only):
            errors.append(f"{chosen.relative_to(ROOT)}: it goes like only = [\"es\"], with the languages the app keeps")
        else:
            ONLY, FALLBACK = list(only), only[0]
    for folder, own in ((SOURCE, False), (SOURCE / "project", True)):
        for path in sorted(folder.glob("*.toml")):
            name = path.stem
            if own and name == "languages":
                continue
            if not KEY.match(name):
                errors.append(f"{path.relative_to(ROOT)}: the file name is the section; it goes like \"login\" or \"myOrders\"")
                continue
            try:
                data = tomllib.loads(path.read_text(encoding="utf-8"))
            except tomllib.TOMLDecodeError as e:
                errors.append(f"{path.relative_to(ROOT)}: {e}")
                continue
            if not own:
                check_base(data, name, errors)
            merge(sections.setdefault(name, {}), data)
    for name, data in sections.items():
        check(data, name, errors)
    return sections, errors


def check_base(node: dict, where: str, errors: list) -> None:
    for key, value in node.items():
        if is_text(value):
            missing = [l for l in BASE if l not in value]
            if missing:
                errors.append(f"{where}.{key}: missing in {', '.join(missing)} (the base's languages are complete)")
        elif isinstance(value, dict):
            check_base(value, f"{where}.{key}", errors)


def holes(value) -> set:
    texts = value.values() if isinstance(value, dict) else [value]
    return {h for t in texts for h in HOLE.findall(t)}


def check(node: dict, where: str, errors: list) -> None:
    for key, value in node.items():
        here = f"{where}.{key}"
        if not KEY.match(key) or key in RESERVED:
            errors.append(f"{here}: the key goes like \"title\" or \"signInWithGoogle\", and cannot be a Kotlin keyword")
        if is_text(value):
            if FALLBACK not in value:
                errors.append(f"{here}: missing in {FALLBACK}, which is the fallback language")
                continue
            plural = isinstance(value[FALLBACK], dict)
            expected = holes(value[FALLBACK]) - ({"count"} if plural else set())
            for language, text in value.items():
                if isinstance(text, dict) != plural:
                    errors.append(f"{here}: in {language} and in {FALLBACK} it must be the same kind (with a number or without)")
                elif plural and "other" not in text:
                    errors.append(f"{here}: in {language} \"other\" is missing")
                elif holes(text) - ({"count"} if plural else set()) != expected:
                    errors.append(f"{here}: in {language} the holes {{…}} are not the same as in {FALLBACK}")
            if not plural and "count" in expected:
                errors.append(f"{here}: \"count\" is the hole of texts with a number (one/other); use another name")
        elif isinstance(value, dict):
            check(value, here, errors)
        else:
            errors.append(f"{here}: it is neither a text (en = …, es = …) nor a group")


def literal(text: str) -> str:
    """[text] as a Kotlin string, with its holes as templates."""
    out, i = [], 0
    while i < len(text):
        m = HOLE.match(text, i)
        if m:
            out.append("${" + m.group(1) + "}"); i = m.end(); continue
        c = text[i]
        out.append({"\\": "\\\\", '"': '\\"', "$": "\\$", "\n": "\\n", "\t": "\\t"}.get(c, c)); i += 1
    return '"' + "".join(out) + '"'


def expression(value) -> str:
    if isinstance(value, str):
        return literal(value)
    parts = []
    if "zero" in value:
        parts.append(f"if (count == 0) {literal(value['zero'])} else")
    if "one" in value:
        parts.append(f"if (count == 1) {literal(value['one'])} else")
    return " ".join(parts + [literal(value["other"])])


def render(node: dict, languages: list, depth: int) -> list:
    pad, lines = "    " * depth, []
    for key, value in node.items():
        if is_text(value):
            english = value[FALLBACK]
            # The parameters follow the base's English even when the project leaves it out, so that a call written
            # against the base passes them in the same order.
            order = value.get("en", english)
            sample = english if isinstance(english, str) else english["other"]
            lines.append(f"{pad}/** {' '.join(sample.split()).replace('*/', '* /')} */")
            branches = [f"{languages.index(l)} -> {expression(value[l])}" for l in languages if l != FALLBACK and l in value]
            body = expression(english) if not branches else "when (l) { " + "; ".join(branches) + f"; else -> {expression(english)} }}"
            params = (["count: Int"] if isinstance(english, dict) else []) + [f"{h}: Any" for h in ordered_holes(order)]
            lines.append(f"{pad}fun {key}({', '.join(params)}): String = {body}" if params else f"{pad}val {key}: String get() = {body}")
        else:
            lines += [f"{pad}object {key[0].upper() + key[1:]} {{", *render(value, languages, depth + 1), f"{pad}}}", ""]
    while lines and lines[-1] == "":
        lines.pop()
    return lines


def ordered_holes(english) -> list:
    text = english if isinstance(english, str) else " ".join(english.values())
    seen = []
    for h in HOLE.findall(text):
        if h not in seen and not (isinstance(english, dict) and h == "count"):
            seen.append(h)
    return seen


def all_languages(node: dict, found: set) -> set:
    for value in node.values():
        if is_text(value):
            found |= set(value)
        elif isinstance(value, dict):
            all_languages(value, found)
    return found


def generate(sections: dict) -> str:
    languages = languages_of(sections)
    names = sections.get("common", {}).get("languageName", {})
    lines = [
        "// Generated from config/texts (python3 -I tools/texts.py): do not edit by hand.",
        '@file:Suppress("all")',
        "",
        "package dev.keel.foundation.common",
        "",
        "/**",
        " * The app's texts, in the person's language ([AppLanguage]). Each section is a file in `config/texts`;",
        f" * the comment on each text is what it says in {'English' if FALLBACK == 'en' else FALLBACK}, so you can find it.",
        " */",
        "object Texts {",
        "    /** The languages the app has. The first one is the fallback: what another one is missing comes out in it. */",
        "    val languages: List<String> = listOf(" + ", ".join(f'"{l}"' for l in languages) + ")",
        "    /** What each one is called, said in that language (common.languageName), in the same order. */",
        "    val languageNames: List<String> = listOf(" + ", ".join(literal(names.get(l, l.upper())) for l in languages) + ")",
        "    private val l: Int get() = AppLanguage.index(languages)",
        "",
    ]
    for name in sorted(sections):
        lines += [f"    object {name[0].upper() + name[1:]} {{", *render(sections[name], languages, 2), "    }", ""]
    lines.pop()
    return "\n".join(lines + ["}"]) + "\n"


def languages_of(sections: dict) -> list:
    if ONLY:
        return list(ONLY)
    return [FALLBACK] + sorted(all_languages(sections, set(BASE)) - {FALLBACK})


def outputs(sections: dict) -> dict:
    """Everything that comes from config/texts: the code, and what each platform needs to know about the languages."""
    languages, files = languages_of(sections), {OUTPUT: generate(sections)}
    for language in languages if IOS.is_dir() else []:
        lines = ["/* Generated from config/texts (python3 -I tools/texts.py): do not edit by hand. */"]
        for key, where in PLIST.items():
            section, name = where.split(".")
            text = sections.get(section, {}).get(name)
            if text is None:
                sys.exit(f"tools/texts.py › PLIST names \"{where}\", which is not in config/texts")
            said = text.get(language, text[FALLBACK]).replace("\\", "\\\\").replace('"', '\\"')
            lines.append(f'"{key}" = "{said}";')
        files[IOS / f"{language}.lproj/InfoPlist.strings"] = "\n".join(lines) + "\n"
    # Android 13+: with this the person picks the app's language in the phone's settings.
    if ANDROID_LOCALES.parent.parent.is_dir():
        files[ANDROID_LOCALES] = "\n".join(
            ['<?xml version="1.0" encoding="utf-8"?>', "<!-- Generated from config/texts (python3 -I tools/texts.py): do not edit by hand. -->",
             '<locale-config xmlns:android="http://schemas.android.com/apk/res/android">']
            + [f'    <locale android:name="{l}" />' for l in languages] + ["</locale-config>"]) + "\n"
    if SERVER.parent.is_dir():
        server = {name: {key: only_kept(value) for key, value in sections.get(name, {}).items() if is_text(value)} for name in SERVER_SECTIONS}
        files[SERVER] = json.dumps({"languages": languages, **server}, ensure_ascii=False, indent=2) + "\n"
    return files


def dropped(sections: dict) -> list:
    """The iOS language files this tool wrote for a language the app no longer has (languages.toml left it out)."""
    if not IOS.is_dir():
        return []
    keep = set(languages_of(sections))
    return [f for f in sorted(IOS.glob("*.lproj/InfoPlist.strings"))
            if f.parent.stem not in keep and f.read_text(encoding="utf-8").startswith("/* Generated from config/texts")]


def only_kept(text: dict) -> dict:
    """[text] with only the languages the project keeps."""
    return {l: v for l, v in text.items() if not ONLY or l in ONLY}


# --- Loose texts: what was left written in the code and should be in config/texts ---

STRING = re.compile(r'"((?:[^"\\]|\\.)*)"')
WORDS = re.compile(r"[A-Za-zÁÉÍÓÚÜÑáéíóúüñ]{2,}[,.:;!?]? +[A-Za-zÁÉÍÓÚÜÑáéíóúüñ¿¡]{2,}")
ACCENT = re.compile(r"[áéíóúñÁÉÍÓÚÑ¿¡]")
SHOWN = re.compile(r'(?:\bText\(|\b(?:text|label|title|subtitle|message|placeholder|contentDescription|hint) = )"([^"$]*[A-Za-z]{3}[^"]*)"')
# For whoever writes the code, not for the person: programming errors, logging and technical names.
DEVELOPER = re.compile(r"\b(error|require|requireNotNull|check|checkNotNull|TODO|println|assert\w*|fail)\(|\b(?:Log|log|logger)\.|Exception\(|testTag\(")
FIXED = "fixed-text"
SKIP = ("/build/", "/commonTest/", "/jvmTest/", "/androidUnitTest/", "/iosTest/", "/test/", "/androidTest/", "build-logic/", "/foundation/testing/", "/tools/", "/designsystem/catalog/", "/impl/debug/", "/domain/FeatureFlags.kt")


def loose() -> list:
    found = []
    for path in sorted(ROOT.rglob("*.kt")):
        rel = path.relative_to(ROOT).as_posix()
        if path == OUTPUT or any(s in "/" + rel for s in SKIP) or rel.startswith(("build/", ".")):
            continue
        comment, source = False, path.read_text(encoding="utf-8")
        if source.startswith("// Generated"):
            continue
        for number, line in enumerate(source.splitlines(), 1):
            stripped = line.strip()
            if comment or stripped.startswith("/*"):
                comment = "*/" not in stripped
                continue
            if stripped.startswith(("//", "*", "import ", "package ", "@")) or FIXED in line or DEVELOPER.search(line):
                continue
            code = line.split(" // ")[0]
            texts = [m.group(1) for m in STRING.finditer(code)]
            hits = [t for t in texts if (WORDS.search(t) and re.match(r"\s*[A-ZÁÉÍÓÚ¿¡«]", t)) or ACCENT.search(t)]
            hits += [m.group(1) for m in SHOWN.finditer(code) if m.group(1) not in hits]
            for text in hits:
                found.append(f"{rel}:{number}: {text[:90]}")
    return found


def main() -> None:
    args = sys.argv[1:]
    if args == ["--loose"]:
        found = loose()
        print("\n".join(found))
        print(f"{len(found)} loose texts in {len({f.split(':')[0] for f in found})} files.")
        return
    sections, errors = load()
    if errors:
        sys.exit("config/texts:\n  - " + "\n  - ".join(errors))
    files = outputs(sections)
    text = files[OUTPUT]
    if args == ["--check"]:
        stale = [p.relative_to(ROOT).as_posix() for p, content in files.items() if not p.exists() or p.read_text(encoding="utf-8") != content]
        stale += [p.relative_to(ROOT).as_posix() for p in dropped(sections)]
        if stale:
            sys.exit("Out of date with config/texts: " + ", ".join(stale) + ". Run: python3 -I tools/texts.py")
        found = loose()
        if found:
            sys.exit("There are texts written in the code. Move them to config/texts (or, if it is not for the person, mark it with\n"
                     f"a comment \"// {FIXED}: why\" on that line):\n  " + "\n  ".join(found))
        print("The texts are up to date and there are none loose in the code.")
    elif not args:
        for path, content in files.items():
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(content, encoding="utf-8")
        for path in dropped(sections):
            path.unlink()
            if not any(path.parent.iterdir()):
                path.parent.rmdir()
        print(f"Texts.kt: {text.count(' get() = ') + text.count('    fun ')} texts in {len(sections)} sections.")
    else:
        sys.exit(__doc__)


if __name__ == "__main__":
    main()
