#!/usr/bin/env python3
"""Generates the plan catalog (what the app sells) from config/plans.toml.

    python3 -I tools/plans.py           # writes PlanCatalog.kt (extras/purchases) and plans.json (server)
    python3 -I tools/plans.py --check   # fails if what is generated is not up to date (for CI)
"""
import json
import pathlib
import re
import sys
import tomllib

ROOT = pathlib.Path(__file__).resolve().parent.parent
SOURCE = ROOT / "config" / "plans.toml"
KOTLIN = ROOT / "extras/purchases/src/commonMain/kotlin/dev/keel/extras/purchases/KeelPlans.kt"
SERVER = ROOT / "backend/firebase/functions/plans.json"
KINDS = ("subscription", "credits")
ID = re.compile(r"[a-z][a-z0-9-]*")
HEADER = "// Generated from config/plans.toml (python3 -I tools/plans.py): do not edit by hand.\n"


def load(source=SOURCE) -> dict:
    """The plans, already checked: {id: {"kind", "amount", "products"}}, in the order of the file."""
    plans, seen = {}, {}
    for plan_id, raw in tomllib.loads(pathlib.Path(source).read_text(encoding="utf-8")).items():
        where = f"config/plans.toml [{plan_id}]"
        if not isinstance(raw, dict) or not ID.fullmatch(plan_id):
            sys.exit(f"{where}: a plan's name uses lowercase letters, numbers and hyphens, and it is a table.")
        unknown = set(raw) - {"kind", "amount", "products"}
        if unknown:
            sys.exit(f"{where}: unknown {', '.join(sorted(unknown))} (there are: kind, amount, products).")
        kind = raw.get("kind")
        if kind not in KINDS:
            sys.exit(f"{where}: `kind` is \"subscription\" or \"credits\".")
        amount = raw.get("amount")
        if kind == "credits" and not (isinstance(amount, int) and not isinstance(amount, bool) and amount > 0):
            sys.exit(f"{where}: a credits plan says how many it gives (`amount`, greater than zero).")
        if kind == "subscription" and amount is not None:
            sys.exit(f"{where}: `amount` only goes in credits plans.")
        products = raw.get("products")
        if not (isinstance(products, list) and products and all(isinstance(p, str) and p.strip() == p and p for p in products)):
            sys.exit(f"{where}: `products` is the list of product ids in the stores (at least one).")
        for product in products:
            # Google Play names a subscription as "id:base-plan"; only the id goes here.
            if ":" in product or "/" in product:
                sys.exit(f"{where}: the product \"{product}\" goes without \":\" or \"/\" (only the store id).")
            if product in seen:
                sys.exit(f"{where}: the product \"{product}\" is already in [{seen[product]}]; a product goes in one plan only.")
            seen[product] = plan_id
        plans[plan_id] = {"kind": kind, "amount": amount or 0, "products": products}
    return plans


def kt(value: str) -> str:
    return json.dumps(value, ensure_ascii=False).replace("$", "\\$")


def kotlin(plans: dict) -> str:
    lines = [HEADER, "package dev.keel.extras.purchases\n", "/** This project's plans (config/plans.toml). */"]
    if not plans:
        return "\n".join(lines) + "\nval KeelPlans: PlanCatalog = PlanCatalog(emptyList())\n"
    lines.append("val KeelPlans: PlanCatalog = PlanCatalog(\n    listOf(")
    for plan_id, plan in plans.items():
        effect = "PlanEffect.Subscription" if plan["kind"] == "subscription" else f"PlanEffect.Credits({plan['amount']})"
        products = ", ".join(kt(p) for p in plan["products"])
        lines.append(f"        CatalogPlan(Plan({kt(plan_id)}, {effect}), listOf({products})),")
    lines.append("    ),\n)")
    return "\n".join(lines) + "\n"


def server(plans: dict) -> str:
    return json.dumps({"plans": plans}, ensure_ascii=False, indent=2) + "\n"


def main() -> None:
    plans = load()
    files = {KOTLIN: kotlin(plans), SERVER: server(plans)}
    if "--check" in sys.argv:
        stale = [p.name for p, text in files.items() if not p.exists() or p.read_text(encoding="utf-8") != text]
        if stale:
            sys.exit("Not up to date with config/plans.toml: " + ", ".join(stale) + ". Run: python3 -I tools/plans.py")
        print("The plan catalog is up to date.")
        return
    for path, text in files.items():
        path.write_text(text, encoding="utf-8")
        print("wrote", path.relative_to(ROOT))


if __name__ == "__main__":
    main()
