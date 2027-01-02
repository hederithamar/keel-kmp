#!/usr/bin/env python3
"""Generates the app's role catalog from config/roles.toml.

    python3 -I tools/roles.py           # writes RoleCatalog.kt, Permissions.kt, the rules and the server's catalog
    python3 -I tools/roles.py --check   # fails if what is generated is not up to date (for CI)
"""
import json
import pathlib
import sys
import tomllib

ROOT = pathlib.Path(__file__).resolve().parent.parent
SOURCE = ROOT / "config" / "roles.toml"
OUT = ROOT / "foundation" / "domain" / "src" / "commonMain" / "kotlin" / "dev" / "keel" / "foundation" / "domain"
SCOPES = {"app": "APP", "organization": "ORGANIZATION", "branch": "BRANCH", "group": "GROUP"}
RULES = ROOT / "backend" / "firebase" / "rules" / "31-catalog.rules"
FUNCTIONS = ROOT / "backend" / "firebase" / "functions" / "catalog.json"
# An app role lives in app/all/roles: the app is a single place.
COLLECTIONS = {"app": "app", "organization": "organizations", "branch": "branches", "group": "groups"}
ORDER = list(SCOPES)  # from widest to narrowest
HEADER = "// Generated from config/roles.toml (python3 -I tools/roles.py): do not edit by hand.\n"


def kt(value: str) -> str:
    """A Kotlin string (JSON quotes work; `$` is escaped)."""
    return json.dumps(value, ensure_ascii=False).replace("$", "\\$")


def kt_list(values) -> str:
    return "listOf(" + ", ".join(kt(v) for v in values) + ")" if values else "emptyList()"


FALLBACK = "en"
TEXTS = ("name", "summary", "short", "tagline")
# A project that speaks fewer languages says which in config/texts/project/languages.toml (see tools/texts.py): its
# roles only need the first one, and the catalog only carries those.
ONLY = None
_chosen = ROOT / "config" / "texts" / "project" / "languages.toml"
if _chosen.exists():
    ONLY = list(tomllib.loads(_chosen.read_text(encoding="utf-8")).get("only") or []) or None
    if ONLY:
        FALLBACK = ONLY[0]


def said(value, language: str) -> str:
    """A catalog text in [language]: it comes in a single language ("Owner") or in several ({ en = "Owner", es = "Dueño" })."""
    return value if isinstance(value, str) else value.get(language, value[FALLBACK])


def by_language(value, langs) -> dict:
    return {language: said(value, language) for language in langs}


def languages(roles) -> list:
    """The languages the catalog names its roles in; the fallback (English, unless languages.toml says otherwise) first."""
    if ONLY:
        return list(ONLY)
    found = set()
    for r in roles:
        for value in [r[k] for k in TEXTS] + list(r["can"]):
            if isinstance(value, dict):
                found |= set(value)
    return [FALLBACK] + sorted(found - {FALLBACK}) if found else [FALLBACK]


def const(permission: str) -> str:
    return permission.upper().replace(".", "_").replace("-", "_")


def load():
    data = tomllib.loads(SOURCE.read_text(encoding="utf-8"))
    table = data["permissions"]
    admin_only = table.pop("admin_only")
    roles = data["role"]
    waits = data.get("requests", {})
    waits = {"again": waits.get("wait_days", 1), "rejected": waits.get("wait_after_rejection_days", 30)}
    kinds = [r["kind"] for r in roles]
    errors = []
    if len(set(kinds)) != len(kinds):
        errors.append("there are roles with the same `kind`")
    for p in admin_only:
        if p not in table:
            errors.append(f"admin_only names a permission that does not exist: {p}")
    for r in roles:
        kind = r["kind"]
        for key, value in [(k, r[k]) for k in TEXTS] + [("can", v) for v in r["can"]]:
            if isinstance(value, dict):
                if FALLBACK not in value or not all(isinstance(v, str) for v in value.values()):
                    errors.append(f"{kind}: `{key}` in several languages has at least {FALLBACK} ({{ {FALLBACK} = \"…\" }})")
            elif not isinstance(value, str):
                errors.append(f"{kind}: `{key}` is a text, or a table of texts by language")
        if r["scope"] not in SCOPES:
            errors.append(f"{kind}: unknown scope \"{r['scope']}\" (allowed: {', '.join(SCOPES)})")
        for p in r["allows"]:
            if p not in table:
                errors.append(f"{kind}: allows a permission that does not exist: {p}")
            if p in admin_only:
                errors.append(f"{kind}: allows \"{p}\", which is admin only")
        for key in ("granted_by", "revoked_by"):
            for actor in r[key]:
                if actor not in ("admin", "self") and actor not in kinds:
                    errors.append(f"{kind}: {key} names \"{actor}\", which is not admin, self or a role")
    scope_of = {r["kind"]: r["scope"] for r in roles if r["scope"] in SCOPES}
    for r in roles:
        kind = r["kind"]
        if kind not in scope_of:
            continue
        for key in ("granted_by", "revoked_by"):
            for actor in r[key]:
                # Whoever grants or revokes a role holds theirs in that place or higher: otherwise the rules would not know where to look for it.
                if actor in scope_of and ORDER.index(scope_of[actor]) > ORDER.index(scope_of[kind]):
                    errors.append(f"{kind}: {key} names \"{actor}\", which lives lower ({scope_of[actor]}) than {kind} ({scope_of[kind]})")
        if not isinstance(r.get("handover", False), bool):
            errors.append(f"{kind}: handover is true or false")
        if r.get("handover") and "self" in r["granted_by"]:
            errors.append(f"{kind}: with handover it makes no sense for the person to give it to themselves (granted_by says self)")
        if r["requestable"] and r["scope"] == "group":
            errors.append(f"{kind}: a group role is not requested from the app (it is given with a code)")
        if r["requestable"] and r["scope"] == "app":
            errors.append(f"{kind}: an app role is not requested from the app (it is given with a code)")
        if r["scope"] == "app" and any("{" in said(r["tagline"], l) for l in languages([r])):
            errors.append(f"{kind}: an app role has no place, so its tagline names none")
        if r["requestable"] and not [a for a in r["granted_by"] if a != "self"]:
            errors.append(f"{kind}: requestable but nobody approves it (granted_by only says self)")
    granted = {p for r in roles for p in r["allows"]}
    for p in table:
        if p not in granted and p not in admin_only:
            errors.append(f"the permission \"{p}\" is not carried by any role and is not in admin_only")
    for key, value in waits.items():
        if not isinstance(value, int) or isinstance(value, bool) or value < 0:
            errors.append("[requests]: the waits are whole days, 0 or more")
    if errors:
        sys.exit("config/roles.toml:\n  - " + "\n  - ".join(errors))
    return table, admin_only, roles, waits


def permissions_kt(table) -> str:
    lines = [HEADER, "package dev.keel.foundation.domain\n", "/** The permissions of the role catalog (`[permissions]` in config/roles.toml). */", "object Permissions {"]
    for name, text in table.items():
        lines.append(f"    /** {text} */")
        lines.append(f"    const val {const(name)} = {kt(name)}")
    lines.append("")
    lines.append("    val all: List<String> = listOf(" + ", ".join(const(p) for p in table) + ")")
    lines.append("}")
    return "\n".join(lines) + "\n"


def catalog_kt(admin_only, roles, waits) -> str:
    langs = languages(roles)
    out = [
        HEADER, "package dev.keel.foundation.domain\n", "import dev.keel.foundation.common.AppLanguage\n", "object RoleCatalog {",
        "    /** The languages the catalog names its roles in; the first one is the fallback. */",
        "    val languages: List<String> = " + kt_list(langs),
        "",
        "    private val byLanguage: List<List<RoleSpec>> = listOf(",
    ]
    for language in langs:
        out.append(f"        listOf( // {language}")
        for r in roles:
            out += [
                "            RoleSpec(",
                f"                kind = {kt(r['kind'])},",
                f"                name = {kt(said(r['name'], language))},",
                f"                summary = {kt(said(r['summary'], language))},",
                f"                short = {kt(said(r['short'], language))},",
                f"                phrase = {kt(said(r['tagline'], language))},",
                f"                scope = RoleScope.{SCOPES[r['scope']]},",
                f"                grantedBy = {kt_list(r['granted_by'])},",
                f"                revokedBy = {kt_list(r['revoked_by'])},",
                f"                handover = {'true' if r.get('handover') else 'false'},",
                f"                months = {int(r['months'])},",
                f"                requestable = {'true' if r['requestable'] else 'false'},",
                f"                permissions = {kt_list(r['allows'])},",
                f"                abilities = {kt_list([said(v, language) for v in r['can']])},",
                "            ),",
            ]
        out.append("        ),")
    out += [
        "    )",
        "",
        "    /** The roles, named in the person's language. */",
        "    val all: List<RoleSpec> get() = byLanguage[AppLanguage.index(languages)]",
        "",
        "    /** The permissions no role carries: admin only (`admin_only` in the catalog). */",
        f"    val adminOnly: List<String> = {kt_list(admin_only)}",
        "",
        "    /** Days before requesting a role again (`[requests]` in the catalog): after any request, and after a rejection. */",
        f"    const val REQUEST_WAIT_DAYS: Int = {waits['again']}",
        f"    const val REJECTED_WAIT_DAYS: Int = {waits['rejected']}",
        "",
        "    fun of(kind: String): RoleSpec? = all.firstOrNull { it.kind == kind }",
        "}",
    ]
    return "\n".join(out) + "\n"


def rs(value: str) -> str:
    """A Firestore rules string."""
    return "'" + value.replace("\\", "\\\\").replace("'", "\\'") + "'"


def rs_list(values) -> str:
    return "[" + ", ".join(rs(v) for v in values) + "]"


def rs_map(pairs) -> str:
    return "{" + ", ".join(f"{rs(k)}: {v}" for k, v in pairs) + "}"


def actors_rule(roles, key: str) -> str:
    """Who grants (or revokes) each role, besides the admin: `(kind == 'staff' && has('owner', p))`."""
    lines = []
    for r in roles:
        actors = [a for a in r[key] if a not in ("admin", "self")]
        if actors:
            who = " || ".join(f"has({rs(a)}, p)" for a in actors)
            lines.append(f"    || (kind == {rs(r['kind'])} && ({who}))")
    return "\n".join(lines)


def rules(roles, waits) -> str:
    """The rules that come from the catalog: which roles there are, where each one lives, who grants them and what they allow."""
    kinds = [r["kind"] for r in roles]
    can = [f"    || (perm in {rs_list(r['allows'])} && has({rs(r['kind'])}, p))" for r in roles if r["allows"]]
    out = [
        "// Generated from config/roles.toml (python3 -I tools/roles.py): do not edit by hand.",
        "// `p` is a place: { org, branch, group } (see place() in 30-roles.rules); an app role counts in all of them. The",
        "// admin can do everything.",
        "",
        "function roleKinds() {",
        f"  return {rs_list(kinds)};",
        "}",
        "",
        "// The collection each role lives in: the one of its scope.",
        "function roleColl(kind) {",
        "  return " + rs_map((r["kind"], rs(COLLECTIONS[r["scope"]])) for r in roles) + "[kind];",
        "}",
        "",
        "// How many days it lasts at most (0: it does not expire).",
        "function roleDays(kind) {",
        "  return " + rs_map((r["kind"], str(int(r["months"]) * 31)) for r in roles) + "[kind];",
        "}",
        "",
        "// The ones the person gives themselves.",
        "function selfGrantedRole(kind) {",
        f"  return kind in {rs_list([r['kind'] for r in roles if 'self' in r['granted_by']])};",
        "}",
        "",
        "// The ones requested from the app that someone approves.",
        "function requestableRole(kind) {",
        f"  return kind in {rs_list([r['kind'] for r in roles if r['requestable']])};",
        "}",
        "",
        "// The ones that are not left without a handover: to leave it, another person must hold it, still valid, in that place.",
        "function handoverRole(kind) {",
        f"  return kind in {rs_list([r['kind'] for r in roles if r.get('handover')])};",
        "}",
        "",
        "// Days to wait before requesting a role again, and if it was rejected.",
        "function requestWaitDays() {",
        f"  return {waits['again']};",
        "}",
        "",
        "function rejectedWaitDays() {",
        f"  return {waits['rejected']};",
        "}",
        "",
        "// Who grants it (with a code or by approving whoever requests it).",
        "function grantsRole(kind, p) {",
        "  return isAdmin()",
        actors_rule(roles, "granted_by") + ";",
        "}",
        "",
        "// Who revokes it, besides the person themselves.",
        "function revokesRole(kind, p) {",
        "  return isAdmin()",
        actors_rule(roles, "revoked_by") + ";",
        "}",
        "",
        "// Can whoever is asking do [perm] in that place? What no role carries is admin only.",
        "function can(perm, p) {",
        "  return isAdmin()",
        "\n".join(can) + ";",
        "}",
    ]
    return "\n".join(out) + "\n"


def functions_json(roles) -> str:
    """What the Cloud Functions need from the catalog: what each role is called, in each language, and who grants it."""
    langs = languages(roles)
    data = {
        r["kind"]: {"name": by_language(r["name"], langs), "tagline": by_language(r["tagline"], langs), "scope": r["scope"], "granted_by": r["granted_by"]}
        for r in roles
    }
    return json.dumps(data, ensure_ascii=False, indent=2) + "\n"


def main() -> None:
    table, admin_only, roles, waits = load()
    files = {
        OUT / "Permissions.kt": permissions_kt(table),
        OUT / "RoleCatalog.kt": catalog_kt(admin_only, roles, waits),
        RULES: rules(roles, waits),
        FUNCTIONS: functions_json(roles),
    }
    if "--check" in sys.argv:
        stale = [p.name for p, text in files.items() if not p.exists() or p.read_text(encoding="utf-8") != text]
        if stale:
            sys.exit("Not up to date with config/roles.toml: " + ", ".join(stale) + ". Run: python3 -I tools/roles.py")
        print("The role catalog is up to date.")
        return
    for path, text in files.items():
        path.write_text(text, encoding="utf-8")
        print("wrote", path.relative_to(ROOT))


if __name__ == "__main__":
    main()
