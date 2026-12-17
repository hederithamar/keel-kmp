# 002 · Roles and permissions come from a file, not from code

**Status:** in force.

## Context

Every line of business has its own roles (owner, manager, customer…) and its permissions. If they live in `if`s
scattered through the app and in server rules written separately, sooner or later they say different things.

## Decision

`config/roles.toml` is the only place that declares them: which roles exist, at what level (organization → branch →
group), what each can do and who can grant it. From there `tools/roles.py` generates the app's catalog
(`RoleCatalog.kt`, `Permissions.kt`) and `tools/rules.py` the Firestore rules.

## Why

- The app and the server can't drift apart: they come from the same file and `tools/verify.sh` fails if what is
  generated isn't up to date.
- Changing a project's model is editing one file, not hunting for `if`s through the code.
- Code asks about the permission (`can(Permissions.X)`), never about a role's name.

## What it costs

- What doesn't fit the model (a permission that depends on a field of the document) is written by hand in
  `backend/firebase/rules/90-project.rules`.
