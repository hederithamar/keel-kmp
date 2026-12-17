# 009 · Project code goes in files the base doesn't ship

**Status:** in force.

## Context

A project pulls in what's new from the base with a merge ([001](001-the-base-comes-through-git.md)). If the project
and the base edit the same file, it conflicts; if that happens on every update, nobody updates.

## Decision

What a project adds or chooses goes in files the base **doesn't have** or **doesn't touch again**:

- `project.properties`: its optional modules (`extras`) and the modules that go into the app (`app.modules`).
- `apps/app-shared/.../ProjectScreens.kt`: its screens and their names for analytics.
- `gradle/project.versions.toml`: its libraries (the `projectLibs` catalog).
- `config/texts/project/`, `backend/firebase/rules/90-project.rules`, `tools/templates/project/`, `README.md`.

What is generated (role catalog, rules, texts, icons) is never resolved by hand: it is generated again. The full table
is in [Who owns each file](../ownership.md).

## Why

- Git can't conflict on a file that only one side touches.
- It's clear where to look: what is in those files belongs to the project; the rest came from the base.

## What it costs

- There is one more hop (the app reads `app.modules` instead of having the dependencies in plain view in its
  `build.gradle.kts`).
- Not everything has a seam: `KeelApp.kt`, `AppGraph.kt` or the `AndroidManifest.xml` belong to the base and a project
  that changes them may have to resolve a conflict.
