#!/usr/bin/env python3
"""Builds backend/firebase/firestore.rules from the files in backend/firebase/rules/, in name order.

    python3 -I tools/rules.py           # writes firestore.rules
    python3 -I tools/rules.py --check   # fails if it is not up to date (for CI)

Firestore asks for a single rules file. Keeping them in parts lets a project add its own in a file of its own
without touching the base's: bringing in the base's improvements does not clash with what belongs to the project.
"""
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
PARTS = ROOT / "backend" / "firebase" / "rules"
OUT = ROOT / "backend" / "firebase" / "firestore.rules"
HEADER = """rules_version = '2';

// Built from rules/*.rules (python3 -I tools/rules.py): do not edit by hand.
service cloud.firestore {
  match /databases/{database}/documents {
"""
FOOTER = """
    // What no rule names is neither read nor written.
    match /{document=**} {
      allow read, write: if false;
    }
  }
}
"""


def build() -> str:
    parts = sorted(PARTS.glob("*.rules"))
    if not parts:
        sys.exit("There are no rules in backend/firebase/rules/")
    body = []
    for part in parts:
        lines = part.read_text(encoding="utf-8").rstrip("\n").split("\n")
        body.append(f"    // ===== rules/{part.name} =====")
        body += [("    " + line).rstrip() for line in lines]
        body.append("")
    return HEADER + "\n".join(body).rstrip("\n") + "\n" + FOOTER


def main() -> None:
    text = build()
    if "--check" in sys.argv:
        if not OUT.exists() or OUT.read_text(encoding="utf-8") != text:
            sys.exit("firestore.rules is not up to date with rules/. Run: python3 -I tools/rules.py")
        print("The rules are up to date.")
        return
    OUT.write_text(text, encoding="utf-8")
    print("wrote", OUT.relative_to(ROOT))


if __name__ == "__main__":
    main()
