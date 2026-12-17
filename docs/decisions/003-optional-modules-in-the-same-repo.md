# 003 · Optional modules live in the same repo, turned off

**Status:** in force.

## Context

There are finished, tested pieces that not every app needs (drawing, payments, local database). Leaving them in `foundation/`
puts them in everyone's binary; deleting them means redoing them; a separate repo or library falls behind when `foundation/`
changes.

## Decision

They live in `extras/`, each in its own module. They don't enter the build unless the project names them
(`extras=` in `project.properties`). The base's verification compiles and tests all of them, used or not.

## Why

- Turning one on is one line; whoever doesn't use it doesn't pay for it (neither in size nor in build time).
- They don't fall behind: if a change in `foundation/` breaks one, the verification says so that same day.
- The build rejects `foundation/` depending on `extras/`, so the base always compiles with none of them.

## What it costs

- There are combinations. The ones that are tested are in `config/combinations.toml`; one that isn't there hasn't been
  tested together.
