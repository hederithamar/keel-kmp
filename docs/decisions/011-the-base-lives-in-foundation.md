# 011 · The base's modules live in `foundation/`; `core/` is the project's

**Status:** in force.

## Context

The base shipped its shared modules in `core/`, and `core/` belonged to the base ([009](009-project-code-in-its-own-files.md)).
A real project also has modules that several of its features share (a study engine, a Bible reader). It had nowhere to
put them: `feature/` is for one feature, and a module added to `core/` looks like part of the base, so nobody can tell
by the folder what is safe to edit.

## Decision

- The base's shared modules live in `foundation/` (`:foundation:*`, package `dev.keel.foundation.*`).
- `core/` is left to the project: its shared modules go there (`:core:*`), are discovered by folder like the rest and
  the base never ships one, so they can't clash on update.
- The build enforces the direction: `foundation` doesn't depend on `core`, `feature` or `apps`; an `extras` module
  doesn't depend on the project's modules; `core` doesn't depend on `feature` or `apps`.

## Why

- Ownership is read from the folder: what is in `foundation/` comes from the base and isn't edited in a project.
- An app that already has its own `core/` (the first project to adopt the base does) keeps it where it is.
- Renaming was cheap now: no project used the base yet.

## What it costs

- "core" is the usual word for shared code, and the base gives it up; its documentation says `foundation` everywhere.
