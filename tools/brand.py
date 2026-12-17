#!/usr/bin/env python3
"""Hands out the project logo (config/brand.toml) to the app and to the Android, iOS and desktop icons.

    python3 -I tools/brand.py           # writes BrandMarkShapes.kt and the Android, iOS and desktop icons
    python3 -I tools/brand.py --check   # fails if what is generated is not up to date (for CI; it does not check the images)

The icons that are images (desktop and iOS) are only drawn on macOS (it uses swift, sips and iconutil); on another
system they are skipped and it says so. The colors come from identity.properties and, for each of the project's
other apps, from its apps/<app>-shared/app.properties: every app gets the same logo in its own colors.
"""
import hashlib
import pathlib
import re
import shutil
import subprocess
import sys
import tempfile
import tomllib

ROOT = pathlib.Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tools"))
from apps import apps  # noqa: E402
SOURCE = ROOT / "config" / "brand.toml"
IDENTITY = ROOT / "identity.properties"
KOTLIN = ROOT / "foundation/designsystem/src/commonMain/kotlin/dev/keel/foundation/designsystem/component/BrandMarkShapes.kt"
DUSK = "#1B1D22"  # the theme's dark surface (KeelPalette.Dusk): the launch screen at night
NOTE = "Generated from config/brand.toml (python3 -I tools/brand.py): do not edit by hand."
PLATE = "M27 0H93A27 27 0 0 1 120 27V93A27 27 0 0 1 93 120H27A27 27 0 0 1 0 93V27A27 27 0 0 1 27 0Z"
# What the base is born with: the id, the fingerprint of the sample logo and its colors. They are used to warn a
# project that still has them (`factory`); if the base changes its sample logo, `--check` says the fingerprint needs
# updating.
FACTORY_ID = "dev.keel.app"
FACTORY_LOGO = "98e32ab1af81b077"
FACTORY_COLORS = ("#1E2128", "#8AB4FF")
PATH = re.compile(r"^[MmLlHhVvCcSsQqTtAaZz0-9eE .,+-]+$")

# Each Android icon: file, what it is, side, scale and offset of the 120 box, color and whether it has the background.
# The launch one is the same size as the logo on the app's splash (SplashMarkSize, 84 dp on Android's 288 dp canvas)
# and, like it, is centered: when the splash takes over it does not jump. The icon ones fit in the safe zone (66 of 108).
ANDROID = [
    ("drawable/splash_icon.xml", "The system launch logo, exactly the size of the one on the app's splash", 108, 0.3491, 33.05, "@color/keel_splash_mark", False),
    ("drawable/ic_launcher_foreground.xml", "Foreground layer of the adaptive icon: the logo inside the safe zone", 108, 0.62, 16.8, "@color/keel_splash_mark", False),
    ("drawable/ic_launcher_monochrome.xml", "Monochrome layer of the icon (themed icons on Android 13+)", 108, 0.62, 16.8, "#FFFFFF", False),
    ("drawable/ic_stat_keel.xml", "Notification icon: the logo in white (Android tints it)", 24, 0.2667, -4.0, "#FFFFFF", False),
    ("mipmap/ic_launcher.xml", "Icon for Android 7 (no adaptive icon): the brand box with the logo", 120, 1, 0, "@color/keel_splash_mark", True),
]


def load_comet():
    """The optional loading comet: its path in segments (only the first starts with M) and each one's speed."""
    comet = tomllib.loads(SOURCE.read_text(encoding="utf-8")).get("comet", {})
    segments = []
    for i, seg in enumerate(comet.get("segment", []), 1):
        d = " ".join(str(seg.get("d", "")).split())
        speed = seg.get("speed", 1)
        if not d or not PATH.match(d) or (d[0] in "Mm") != (i == 1):
            sys.exit(f"config/brand.toml: comet segment {i} needs `d`; only the first starts with M (it is a single path)")
        if isinstance(speed, bool) or not isinstance(speed, (int, float)) or speed <= 0:
            sys.exit(f"config/brand.toml: `speed` of comet segment {i} is a positive number")
        segments.append((d, float(speed)))
    head = comet.get("head", "#FFFFFF")
    if not re.match(r"^#[0-9A-Fa-f]{6}$", head):
        sys.exit("config/brand.toml: the comet's `head` is a #RRGGBB color")
    return segments, head


def load():
    shapes = tomllib.loads(SOURCE.read_text(encoding="utf-8")).get("shape", [])
    if not shapes:
        sys.exit("config/brand.toml: at least one [[shape]] is needed")
    out = []
    for i, shape in enumerate(shapes, 1):
        d = " ".join(str(shape.get("d", "")).split())
        alpha = shape.get("alpha", 1)
        if not d or not PATH.match(d) or d[0] not in "Mm":
            sys.exit(f"config/brand.toml: shape {i} needs `d` with an SVG path (it starts with M)")
        if isinstance(alpha, bool) or not isinstance(alpha, (int, float)) or not 0 < alpha <= 1:
            sys.exit(f"config/brand.toml: `alpha` of shape {i} goes from 0 to 1")
        out.append((d, float(alpha)))
    return out


def num(value: float) -> str:
    return f"{value:g}"


def kotlin(shapes) -> str:
    rows = "\n".join(f'        BrandShape("{d}", {num(a)}f),' for d, a in shapes)
    segments, head = load_comet()
    comet = "".join(f'        CometSegment("{d}", {num(v)}f),\n' for d, v in segments)
    return (
        f"// {NOTE}\npackage dev.keel.foundation.designsystem.component\n\n"
        "/** A filled shape of the logo: its path (SVG syntax, 120 box) and how solid it is. */\n"
        "internal class BrandShape(val path: String, val alpha: Float)\n\n"
        "/** A piece of the loading comet's path: its path (it continues the previous one) and its speed (1 = normal). */\n"
        "internal class CometSegment(val path: String, val speed: Float)\n\n"
        "/**\n * The shapes of the project logo, in the order the loading light travels over them, and the comet that runs\n"
        " * over it instead while loading (without segments: the light).\n */\n"
        "internal object BrandMarkShapes {\n    val all: List<BrandShape> = listOf(\n" + rows + "\n    )\n\n"
        "    val comet: List<CometSegment> = listOf(\n" + comet + "    )\n\n"
        f"    const val COMET_HEAD = 0xFF{head[1:].upper()}\n}}\n"
    )


def android(shapes, what, side, scale, shift, color, plate) -> str:
    def path(d, alpha):
        extra = "" if alpha == 1 else f' android:fillAlpha="{num(alpha)}"'
        return f'        <path android:pathData="{d}" android:fillColor="{color}"{extra} />'
    body = "\n".join(path(d, a) for d, a in shapes)
    back = f'    <path android:pathData="{PLATE}" android:fillColor="@color/keel_brand" />\n' if plate else ""
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        f"<!-- {what}. {NOTE} -->\n"
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        f'    android:width="{min(side, 108)}dp"\n    android:height="{min(side, 108)}dp"\n'
        f'    android:viewportWidth="{side}"\n    android:viewportHeight="{side}">\n{back}'
        f'    <group android:scaleX="{num(scale)}" android:scaleY="{num(scale)}" android:translateX="{num(shift)}" android:translateY="{num(shift)}">\n'
        f"{body}\n    </group>\n</vector>\n"
    )


def brand_colors(app=None):
    """The colors of an app (the project's if none is given)."""
    values = app.values if app else next(a for a in apps() if a.name == "app").values
    return values["brand.color"].strip(), values["brand.accent"].strip()


def identity_id() -> str:
    for line in IDENTITY.read_text(encoding="utf-8").splitlines():
        if line.startswith("app.id="):
            return line.split("=", 1)[1].strip()
    return ""


def fingerprint(shapes) -> str:
    return hashlib.sha256(repr(shapes).encode()).hexdigest()[:16]


def factory(shapes) -> list:
    """What a project still keeps of the base's sample brand (empty in the base itself or if it is already its own)."""
    if identity_id() == FACTORY_ID:
        return []
    left = []
    if fingerprint(shapes) == FACTORY_LOGO:
        left.append("the factory logo (draw yours in config/brand.toml)")
    if tuple(c.upper() for c in brand_colors()) == FACTORY_COLORS:
        left.append("the factory colors (brand.color and brand.accent in identity.properties)")
    return left


def warn(shapes) -> None:
    for what in factory(shapes):
        print("WARNING: the project still has " + what)


def ios_text(shapes, app) -> dict:
    """The iOS parts that are text: the launch logo (the size of the one on the splash, 84 pt) and its background color."""
    brand, accent = brand_colors(app)
    ios = app.ios / "Assets.xcassets"
    marks = "".join(f'<path d="{d}" fill="{accent}" fill-opacity="{num(a)}"/>' for d, a in shapes)
    mark = f'<svg xmlns="http://www.w3.org/2000/svg" width="84" height="84" viewBox="15 15 90 90">{marks}</svg>\n'

    def color(value, dark=False):
        look = '"appearances" : [ { "appearance" : "luminosity", "value" : "dark" } ],\n      ' if dark else ""
        parts = ", ".join(f'"{k}" : "0x{value[i:i + 2]}"' for k, i in (("red", 1), ("green", 3), ("blue", 5)))
        return f'    {{ {look}"color" : {{ "color-space" : "srgb", "components" : {{ {parts}, "alpha" : "1.000" }} }}, "idiom" : "universal" }}'
    colorset = '{\n  "colors" : [\n' + color(brand) + ",\n" + color(DUSK, dark=True) + '\n  ],\n  "info" : { "author" : "xcode", "version" : 1 }\n}\n'
    return {ios / "LaunchMark.imageset/LaunchMark.svg": mark, ios / "LaunchBackground.colorset/Contents.json": colorset}


def render(svg: str, png: pathlib.Path, work: pathlib.Path) -> None:
    source = work / (png.stem + ".svg")
    source.write_text(svg, encoding="utf-8")
    subprocess.run(["swift", str(ROOT / "tools" / "brand_png.swift"), str(source), str(png)], check=True)


def images(shapes, app) -> str:
    """The icons that are images: the desktop one (the brand box with the margin macOS asks for, 100 of 1024) and
    the iOS one (the full box, with no corners or transparency: iOS crops them)."""
    if sys.platform != "darwin" or not all(shutil.which(tool) for tool in ("swift", "sips", "iconutil")):
        return "the desktop and iOS icons were not drawn (macOS with swift, sips and iconutil is needed)"
    brand, accent = brand_colors(app)
    icons, ios = app.desktop / "icons", app.ios / "Assets.xcassets"
    margin = 120 * 100 / 824
    box = f"{-margin:.3f} {-margin:.3f} {120 + 2 * margin:.3f} {120 + 2 * margin:.3f}"
    marks = "".join(f'<path d="{d}" fill="{accent}" fill-opacity="{num(a)}"/>' for d, a in shapes)
    head = '<svg xmlns="http://www.w3.org/2000/svg" width="1024" height="1024" viewBox='
    with tempfile.TemporaryDirectory() as tmp:
        work = pathlib.Path(tmp)
        drawn = []
        if icons.exists():
            drawn.append(f"{icons.relative_to(ROOT)}/keel.png and keel.icns")
        else:
            icons = work
        png = icons / "keel.png"
        render(f'{head}"{box}"><path d="{PLATE}" fill="{brand}"/>{marks}</svg>', png, work)
        iconset = work / "keel.iconset"
        iconset.mkdir()
        for side in (16, 32, 128, 256, 512):
            for factor, suffix in ((1, ""), (2, "@2x")):
                target = iconset / f"icon_{side}x{side}{suffix}.png"
                subprocess.run(["sips", "-z", str(side * factor), str(side * factor), str(png), "--out", str(target)], check=True, capture_output=True)
        subprocess.run(["iconutil", "-c", "icns", str(iconset), "-o", str(icons / "keel.icns")], check=True)
        if (ios / "AppIcon.appiconset").exists():
            render(f'{head}"0 0 120 120"><rect width="120" height="120" fill="{brand}"/>{marks}</svg>', ios / "AppIcon.appiconset/AppIcon-1024.png", work)
            drawn.append(f"{ios.relative_to(ROOT)}/AppIcon.appiconset/AppIcon-1024.png")
    return f"icons of {app.name}: " + (", ".join(drawn) or "none (it has no desktop or iOS folder)")


def main() -> None:
    shapes = load()
    files = {KOTLIN: kotlin(shapes)}
    for app in apps():
        # The Android icons take the colors from the app's resources (keel_brand, keel_splash_mark): the same files.
        if app.android.exists():
            for name, *rest in ANDROID:
                files[app.android / "src/main/res" / name] = android(shapes, *rest)
        if (app.ios / "Assets.xcassets").exists():
            files.update(ios_text(shapes, app))
    if "--check" in sys.argv:
        stale = [str(p.relative_to(ROOT)) for p, text in files.items() if not p.exists() or p.read_text(encoding="utf-8") != text]
        if stale:
            sys.exit("Not up to date with config/brand.toml (run python3 -I tools/brand.py):\n  " + "\n  ".join(stale))
        if identity_id() == FACTORY_ID and fingerprint(shapes) != FACTORY_LOGO:
            sys.exit(f"The base's sample logo changed: set FACTORY_LOGO = \"{fingerprint(shapes)}\" in tools/brand.py")
        print(f"brand: {len(shapes)} shapes, up to date")
        warn(shapes)
        return
    for path, text in files.items():
        path.write_text(text, encoding="utf-8")
    print(f"brand: {len(shapes)} shapes → BrandMarkShapes.kt, the Android icons and the iOS launch screen of {len(apps())} app(s)")
    for app in apps():
        print(images(shapes, app))
    warn(shapes)


if __name__ == "__main__":
    main()
