# 012 · Several apps from the same code

**Status:** in force.

## Context

A real project ends up with more than one app: the main one and others for a single audience (a game, a school, a
region), each with its own name, id in the stores, colors and set of features, but the same accounts, the same server
and the same version. The base built one app, with one identity.

## Decision

- An app is a set of folders: `apps/<app>-shared` (its graph and what it carries) and its entry points
  `apps/<app>-android` and `apps/<app>-desktop`. The build finds them by folder. The base's is `app`.
- What sets an app apart goes in `apps/<app>-shared/app.properties`: `app.name`, `app.id`, `brand.color`,
  `brand.accent` and `app.modules`. What it leaves out comes from `identity.properties` and `project.properties`.
- The version is one for every app (`identity.properties` › `app.version`): they are released together.
- The name, id and colors are the app's at runtime too: each app installs its own as the first thing it does
  (`installThisApp()`, generated), and `AppIdentity` hands them out to the whole base. Until then, and in tests, they
  are the project's.
- On iOS each app is a target of the same Xcode project, made from the `KeelApp` template: the Swift code is shared and
  each one has its folder (`iosApp/<Target>`) with its icons and its `GoogleService-Info.plist`.
- `tools/new_app.py` creates one by copying the base's; from then on the copy is the project's.

## Why

- Copying the base's app keeps every app a normal app: nothing new to learn, and each one changes what it needs.
- One file per app with only what differs: the rest is said once.
- A single version keeps the server and the apps in step: no matrix of versions to support.

## What it costs

- The copies don't receive what's new in the base's `apps/app-*` on update: whoever has several apps brings it over by
  hand (the CHANGELOG says when an update touches those files).
- The logo is the same for every app (`config/brand.toml`); only the colors change.
